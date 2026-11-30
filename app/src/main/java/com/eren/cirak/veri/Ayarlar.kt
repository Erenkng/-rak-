package com.eren.cirak.veri

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.eren.cirak.alan.BildirimAyari
import com.eren.cirak.format.Enerji
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime

enum class TemaSecimi(val kod: String) {
    KOYU("koyu"),
    ACIK("acik"),
    SISTEM("sistem");

    companion object {
        fun koddan(kod: String?) = entries.firstOrNull { it.kod == kod } ?: KOYU
    }
}

/** Bugün seçilen enerji ve ona göre seçilen görev. */
data class BugunkuSecim(val tarih: LocalDate, val enerji: Enerji, val gorevKey: String?)

/** Hafta sonu "Haftalık 1 saat" oturumu: o gün biten görevler ve toplam (planlanan) dakika. */
data class HaftalikOturum(val tarih: LocalDate, val bitenler: List<String>, val dakika: Int)

data class AyarDegerleri(
    val ad: String,
    val tema: TemaSecimi = TemaSecimi.KOYU,
    val bildirim: BildirimAyari = BildirimAyari(),
    val izinSoruldu: Boolean = false,
    val bekleyenKarsilama: String? = null,
    val secim: BugunkuSecim? = null,
    val baskaKullanimTarihi: LocalDate? = null,
    val oturum: HaftalikOturum? = null,
)

/**
 * Uygulama ayarları (DataStore Preferences). Süreçte tek bir örnek olmalı: [com.eren.cirak.Konteyner]
 * bunu bir kez oluşturur.
 */
class Ayarlar(context: Context, private val varsayilanAd: String) {
    private val ds: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.applicationContext.preferencesDataStoreFile("ayarlar") },
    )

    private object A {
        val AD = stringPreferencesKey("ad")
        val TEMA = stringPreferencesKey("tema")
        val AKSAM_ACIK = booleanPreferencesKey("aksam_acik")
        val AKSAM_DK = intPreferencesKey("aksam_dakika")
        val HAFTA_SONU_ACIK = booleanPreferencesKey("hafta_sonu_acik")
        val HAFTA_SONU_DK = intPreferencesKey("hafta_sonu_dakika")
        val IZIN_SORULDU = booleanPreferencesKey("izin_soruldu")
        val KARSILAMA = stringPreferencesKey("bekleyen_karsilama")
        val SECIM_TARIH = stringPreferencesKey("secim_tarih")
        val SECIM_ENERJI = stringPreferencesKey("secim_enerji")
        val SECIM_GOREV = stringPreferencesKey("secim_gorev")
        val BASKA_TARIH = stringPreferencesKey("baska_tarih")
        val OTURUM_TARIH = stringPreferencesKey("oturum_tarih")
        val OTURUM_BITENLER = stringPreferencesKey("oturum_bitenler")
        val OTURUM_DK = intPreferencesKey("oturum_dakika")
    }

    val degerler: Flow<AyarDegerleri> = ds.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map(::coz)

    suspend fun oku(): AyarDegerleri = degerler.first()

    private fun coz(p: Preferences): AyarDegerleri {
        val varsayilan = BildirimAyari()
        val secimTarihi = p[A.SECIM_TARIH]?.let(::tarih)
        val secimEnerji = Enerji.koddan(p[A.SECIM_ENERJI])
        val oturumTarihi = p[A.OTURUM_TARIH]?.let(::tarih)
        return AyarDegerleri(
            ad = p[A.AD]?.takeIf { it.isNotBlank() } ?: varsayilanAd,
            tema = TemaSecimi.koddan(p[A.TEMA]),
            bildirim = BildirimAyari(
                aksamAcik = p[A.AKSAM_ACIK] ?: varsayilan.aksamAcik,
                aksamSaati = p[A.AKSAM_DK]?.let(::saat) ?: varsayilan.aksamSaati,
                haftaSonuAcik = p[A.HAFTA_SONU_ACIK] ?: varsayilan.haftaSonuAcik,
                haftaSonuSaati = p[A.HAFTA_SONU_DK]?.let(::saat) ?: varsayilan.haftaSonuSaati,
            ),
            izinSoruldu = p[A.IZIN_SORULDU] ?: false,
            bekleyenKarsilama = p[A.KARSILAMA],
            secim = if (secimTarihi != null && secimEnerji != null) BugunkuSecim(secimTarihi, secimEnerji, p[A.SECIM_GOREV]) else null,
            baskaKullanimTarihi = p[A.BASKA_TARIH]?.let(::tarih),
            oturum = oturumTarihi?.let { HaftalikOturum(it, listeCoz(p[A.OTURUM_BITENLER]), p[A.OTURUM_DK] ?: 0) },
        )
    }

    suspend fun adYaz(ad: String) = yaz { it[A.AD] = ad.trim() }

    suspend fun temaYaz(tema: TemaSecimi) = yaz { it[A.TEMA] = tema.kod }

    suspend fun bildirimYaz(b: BildirimAyari) = yaz {
        it[A.AKSAM_ACIK] = b.aksamAcik
        it[A.AKSAM_DK] = b.aksamSaati.hour * 60 + b.aksamSaati.minute
        it[A.HAFTA_SONU_ACIK] = b.haftaSonuAcik
        it[A.HAFTA_SONU_DK] = b.haftaSonuSaati.hour * 60 + b.haftaSonuSaati.minute
    }

    suspend fun izinSoruldu() = yaz { it[A.IZIN_SORULDU] = true }

    suspend fun karsilamaBekliyor(paketId: String?) = yaz { if (paketId == null) it.remove(A.KARSILAMA) else it[A.KARSILAMA] = paketId }

    suspend fun secimYaz(secim: BugunkuSecim) = yaz {
        it[A.SECIM_TARIH] = secim.tarih.toString()
        it[A.SECIM_ENERJI] = secim.enerji.kod
        if (secim.gorevKey == null) it.remove(A.SECIM_GOREV) else it[A.SECIM_GOREV] = secim.gorevKey
    }

    suspend fun baskaKullanildi(tarih: LocalDate) = yaz { it[A.BASKA_TARIH] = tarih.toString() }

    suspend fun oturumYaz(oturum: HaftalikOturum) = yaz {
        it[A.OTURUM_TARIH] = oturum.tarih.toString()
        it[A.OTURUM_BITENLER] = listeJson(oturum.bitenler)
        it[A.OTURUM_DK] = oturum.dakika
    }

    private suspend fun yaz(blok: (MutablePreferences) -> Unit) {
        ds.edit { blok(it) }
    }

    private fun tarih(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()

    private fun saat(dk: Int): LocalTime = LocalTime.of((dk / 60).coerceIn(0, 23), (dk % 60).coerceIn(0, 59))
}
