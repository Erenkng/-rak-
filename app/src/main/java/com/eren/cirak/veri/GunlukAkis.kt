package com.eren.cirak.veri

import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.alan.SonrakiBildirim
import com.eren.cirak.format.Enerji
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * "Akşam tek karar" akışı (CIRAK_BRIEF 4.1): enerji seçimi, görev seçimi, "Başka bir tane ver"
 * ve hafta sonu "Haftalık 1 saat" oturumu.
 */
class GunlukAkis(
    private val gorevDeposu: GorevDeposu,
    private val ayarlar: Ayarlar,
    private val bugun: () -> LocalDate = LocalDate::now,
) {
    companion object {
        const val HAFTALIK_GOREV = 3
        const val HAFTALIK_DAKIKA = 60

        /** "~60 dk": kalan süreyi birkaç dakika aşan görev yine önerilebilir. */
        const val HAFTALIK_TOLERANS_DK = 5
    }

    private val _sonSonuc = MutableStateFlow<SecimSonucu?>(null)

    /** Son seçim görev üretmediyse ("hepsi bitti", "uygun yok") Bugün ekranı bunu gösterir. */
    val sonSonuc: StateFlow<SecimSonucu?> = _sonSonuc.asStateFlow()

    fun sonSonucuTemizle() {
        _sonSonuc.value = null
    }

    private fun kaydet(sonuc: SecimSonucu): SecimSonucu {
        _sonSonuc.value = sonuc.takeIf { it !is SecimSonucu.Secildi }
        return sonuc
    }

    suspend fun haftaSonuModu(tarih: LocalDate = bugun()): Boolean =
        SonrakiBildirim.haftaSonuMu(tarih) && ayarlar.oku().bildirim.haftaSonuAcik

    suspend fun oturum(tarih: LocalDate = bugun()): HaftalikOturum {
        val o = ayarlar.oku().oturum
        return if (o != null && o.tarih == tarih) o else HaftalikOturum(tarih, emptyList(), 0)
    }

    /** Hafta sonu oturumunda yeni görev için kalan dakika; oturum bittiyse null. */
    suspend fun haftalikKalanDakika(): Int? {
        val o = oturum()
        if (o.bitenler.size >= HAFTALIK_GOREV) return null
        val kalan = HAFTALIK_DAKIKA - o.dakika
        return if (kalan < 5) null else kalan + HAFTALIK_TOLERANS_DK
    }

    /** Enerjiyi kaydeder ve tek bir görev seçer. */
    suspend fun enerjiSec(enerji: Enerji): SecimSonucu {
        val gun = bugun()
        gorevDeposu.enerjiKaydet(gun, enerji)
        val sonuc = if (haftaSonuModu(gun)) {
            val kalan = haftalikKalanDakika()
            if (kalan == null) SecimSonucu.UygunYok else gorevDeposu.sec(enerji, gun, enFazlaSureDk = kalan)
        } else {
            gorevDeposu.sec(enerji, gun)
        }
        ayarlar.secimYaz(BugunkuSecim(gun, enerji, (sonuc as? SecimSonucu.Secildi)?.key))
        return kaydet(sonuc)
    }

    /** "Uygun yok" durumunda enerjiye bakmadan sıradaki görevi seçer. */
    suspend fun yineDeBirTane(): SecimSonucu {
        val gun = bugun()
        val sonuc = gorevDeposu.sec(Enerji.ENERJIK, gun)
        if (sonuc is SecimSonucu.Secildi) {
            val enerji = ayarlar.oku().secim?.takeIf { it.tarih == gun }?.enerji ?: Enerji.ENERJIK
            ayarlar.secimYaz(BugunkuSecim(gun, enerji, sonuc.key))
        }
        return kaydet(sonuc)
    }

    suspend fun baskaHakkiVar(): Boolean = ayarlar.oku().baskaKullanimTarihi != bugun()

    /** "Başka bir tane ver": günde en fazla bir kez. Başka uygun görev yoksa hak harcanmaz. */
    suspend fun baskaBirTane(): SecimSonucu? {
        val gun = bugun()
        val a = ayarlar.oku()
        val secim = a.secim?.takeIf { it.tarih == gun } ?: return null
        if (a.baskaKullanimTarihi == gun) return null
        val haric = setOfNotNull(secim.gorevKey)
        val kalan = if (haftaSonuModu(gun)) haftalikKalanDakika() else null
        val sonuc = gorevDeposu.sec(secim.enerji, gun, haric = haric, enFazlaSureDk = kalan)
        if (sonuc is SecimSonucu.Secildi) {
            ayarlar.baskaKullanildi(gun)
            ayarlar.secimYaz(secim.copy(gorevKey = sonuc.key))
        }
        return sonuc
    }

    /** Görev bitince hafta sonu oturumuna işlenir. */
    suspend fun gorevBitti(key: String, sureDk: Int) {
        val gun = bugun()
        if (!haftaSonuModu(gun)) return
        val o = oturum(gun)
        if (key in o.bitenler) return
        ayarlar.oturumYaz(o.copy(bitenler = o.bitenler + key, dakika = o.dakika + sureDk))
    }

    /** Hafta sonu oturumunda sıradaki görevi seçer (aynı enerjiyle). */
    suspend fun siradaki(): SecimSonucu? {
        val gun = bugun()
        val secim = ayarlar.oku().secim?.takeIf { it.tarih == gun } ?: return null
        val kalan = haftalikKalanDakika() ?: return null
        val sonuc = gorevDeposu.sec(secim.enerji, gun, enFazlaSureDk = kalan)
        ayarlar.secimYaz(secim.copy(gorevKey = (sonuc as? SecimSonucu.Secildi)?.key))
        return kaydet(sonuc)
    }
}
