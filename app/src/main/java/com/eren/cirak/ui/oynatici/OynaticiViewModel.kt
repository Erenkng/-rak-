package com.eren.cirak.ui.oynatici

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.GirisDenetimi
import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.IpucuKilidi
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.GirisKontrol
import com.eren.cirak.format.GorevTuru
import com.eren.cirak.format.Kanit
import com.eren.cirak.format.KesifKontrol
import com.eren.cirak.format.Kontrol
import com.eren.cirak.format.SenaryoKontrol
import com.eren.cirak.format.SoruKontrol
import com.eren.cirak.format.UygulamaKontrol
import com.eren.cirak.format.kanitCoz
import com.eren.cirak.format.kontrolCoz
import com.eren.cirak.veri.GorevEntity
import com.eren.cirak.veri.IlerlemeEntity
import com.eren.cirak.veri.SoruSonucu
import com.eren.cirak.veri.listeCoz
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class GorevVerisi(
    val gorev: GorevEntity,
    val tur: GorevTuru,
    val kontrol: Kontrol,
    val kanit: Kanit,
    val adimlar: List<String>,
    val ipuclari: List<String>,
    val cihaz: List<String>,
    val modulAd: String,
    val renk: String,
    val simge: String?,
    val kilitli: Boolean,
    val eksikOnkosullar: List<String>,
)

sealed interface VeriDurumu {
    data object Yukleniyor : VeriDurumu
    data object Yok : VeriDurumu
    data class Hazir(val v: GorevVerisi) : VeriDurumu
}

data class SenaryoAdimi(val musteri: String, val cevap: String, val geriBildirim: String?)

data class SenaryoOturumu(val dugumId: String?, val gecmis: List<SenaryoAdimi>, val puan: Int)

/** Gönderilmemiş, ekranda tutulan geçici durum. */
data class Yerel(
    val isaretler: Set<Int> = emptySet(),
    val not: String = "",
    val secimler: Set<Int> = emptySet(),
    val soruSonucu: SoruSonucu? = null,
    val girisler: Map<String, String> = emptyMap(),
    val girisDenendi: Boolean = false,
    val senaryo: SenaryoOturumu? = null,
    val senaryoGecti: Boolean? = null,
    val yeniTamamlandi: Boolean = false,
    val mesgul: Boolean = false,
)

sealed interface OynaticiOlayi {
    data class BaskaGorev(val key: String) : OynaticiOlayi
    data class Mesaj(@param:StringRes val metin: Int) : OynaticiOlayi
}

/** Oynatıcının kullanıcı eylemleri; arayüz bunları bilir, ViewModel uygular. */
interface OynaticiEylemleri {
    fun notDegistir(metin: String)
    fun ipucuAc(indeks: Int)
    fun baskaBirTane()
    fun isaretDegistir(i: Int)
    fun uygulamaBitir()
    fun secimDegistir(i: Int)
    fun cevapla()
    fun girisDegistir(id: String, deger: String)
    fun girisGonder()
    fun kesifGonder()
    fun senaryoSec(secenekIndeksi: Int)
}

class OynaticiViewModel(private val k: Konteyner, val key: String) : ViewModel(), OynaticiEylemleri {
    private val depo = k.gorevDeposu

    val veri: StateFlow<VeriDurumu> = combine(depo.gorevAkis(key), depo.moduller, depo.durumlar) { g, moduller, durumlar ->
        if (g == null) return@combine VeriDurumu.Yok
        val tur = GorevTuru.koddan(g.tur) ?: return@combine VeriDurumu.Yok
        val kontrol = runCatching { kontrolCoz(tur, g.kontrolJson) }.getOrNull() ?: return@combine VeriDurumu.Yok
        val m = moduller[g.modulId]
        val buDurum = durumlar.firstOrNull { it.gorev.key == key }
        val engelOlmayan = durumlar.filter { it.bitti || (it.ilerleme?.tekrarSayisi ?: 0) > 0 }.map { it.gorev.key }.toSet()
        val eksikler = listeCoz(g.onkosulJson).mapNotNull { onKey ->
            durumlar.firstOrNull { it.gorev.key == onKey }?.takeIf { it.gorev.key !in engelOlmayan }?.gorev?.baslik
        }
        VeriDurumu.Hazir(
            GorevVerisi(
                gorev = g,
                tur = tur,
                kontrol = kontrol,
                kanit = runCatching { kanitCoz(g.kanitJson) }.getOrDefault(Kanit()),
                adimlar = listeCoz(g.adimlarJson),
                ipuclari = listeCoz(g.ipuclariJson),
                cihaz = listeCoz(g.cihazJson),
                modulAd = m?.ad ?: g.modulId,
                renk = m?.renk ?: "#8AA8FF",
                simge = m?.simge,
                kilitli = buDurum?.kilitli ?: false,
                eksikOnkosullar = eksikler,
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VeriDurumu.Yukleniyor)

    val ilerleme: StateFlow<IlerlemeEntity?> = depo.ilerlemeAkis(key)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** "Başka bir tane ver" bu görevde gösterilsin mi: bugünün görevi bu ve hak kullanılmadı. */
    val baskaGosterilsin: StateFlow<Boolean> = k.ayarlar.degerler.map { a ->
        val bugun = LocalDate.now()
        a.secim?.takeIf { it.tarih == bugun }?.gorevKey == key && a.baskaKullanimTarihi != bugun
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _yerel = MutableStateFlow(Yerel())
    val yerel: StateFlow<Yerel> = _yerel.asStateFlow()

    private val _olaylar = Channel<OynaticiOlayi>(Channel.BUFFERED)
    val olaylar = _olaylar.receiveAsFlow()

    init {
        viewModelScope.launch {
            val v = veri.filterIsInstance<VeriDurumu.Hazir>().first().v
            if (!v.kilitli) depo.acildi(key)
            val kontrol = v.kontrol
            if (kontrol is SenaryoKontrol) _yerel.update { it.copy(senaryo = SenaryoOturumu(kontrol.baslangic, emptyList(), 0)) }
        }
    }

    // ------------------------------------------------------------ ortak

    override fun notDegistir(metin: String) = _yerel.update { it.copy(not = metin.take(4_000)) }

    override fun ipucuAc(indeks: Int) = islem {
        val v = hazir() ?: return@islem
        val i = ilerleme.value ?: return@islem
        val durum = IpucuKilidi.durum(indeks, i.acilanIpucu, i.acilis, i.deneme, i.sonIpucuAcilis, System.currentTimeMillis())
        if (durum == IpucuKilidi.Durum.Acilabilir) depo.ipucuAc(key, v.ipuclari.size)
    }

    override fun baskaBirTane() = islem {
        when (val s = k.gunlukAkis.baskaBirTane()) {
            is SecimSonucu.Secildi -> _olaylar.send(OynaticiOlayi.BaskaGorev(s.key))
            else -> _olaylar.send(OynaticiOlayi.Mesaj(R.string.baska_yok))
        }
    }

    // ------------------------------------------------------------ uygulama

    override fun isaretDegistir(i: Int) = _yerel.update {
        it.copy(isaretler = if (i in it.isaretler) it.isaretler - i else it.isaretler + i)
    }

    override fun uygulamaBitir() = islem {
        val v = hazir() ?: return@islem
        val kontrol = v.kontrol as? UygulamaKontrol ?: return@islem
        val y = _yerel.value
        if (y.isaretler.size < kontrol.liste.size) return@islem
        if (kontrol.notZorunlu && y.not.isBlank()) return@islem
        depo.tamamla(key, y.not, null)
        tamamlandi(v)
    }

    // ------------------------------------------------------------ soru

    override fun secimDegistir(i: Int) {
        val kontrol = (veri.value as? VeriDurumu.Hazir)?.v?.kontrol as? SoruKontrol ?: return
        _yerel.update {
            val secimler = if (kontrol.coklu) (if (i in it.secimler) it.secimler - i else it.secimler + i) else setOf(i)
            it.copy(secimler = secimler, soruSonucu = it.soruSonucu.takeIf { s -> s != SoruSonucu.TEKRAR_DENE })
        }
    }

    override fun cevapla() = islem {
        val v = hazir() ?: return@islem
        val kontrol = v.kontrol as? SoruKontrol ?: return@islem
        val secimler = _yerel.value.secimler
        if (secimler.isEmpty()) return@islem
        val sonuc = depo.soruCevapla(key, secimler == kontrol.dogru.toSet(), v.ipuclari.size)
        _yerel.update { it.copy(soruSonucu = sonuc) }
        if (sonuc == SoruSonucu.DOGRU) tamamlandi(v)
    }

    // ------------------------------------------------------------ giriş

    override fun girisDegistir(id: String, deger: String) = _yerel.update { it.copy(girisler = it.girisler + (id to deger.take(200))) }

    override fun girisGonder() = islem {
        val v = hazir() ?: return@islem
        val kontrol = v.kontrol as? GirisKontrol ?: return@islem
        val y = _yerel.value
        val hepsiUygun = kontrol.alanlar.all { GirisDenetimi.denetle(it, y.girisler[it.id].orEmpty()) == GirisDenetimi.Sonuc.UYGUN }
        if (!hepsiUygun) {
            // Geçersiz giriş bir deneme sayılır ve ilk ipucunun kilidini açar.
            depo.denemeKaydet(key)
            _yerel.update { it.copy(girisDenendi = true) }
            return@islem
        }
        val saklanan = GirisDenetimi.saklanacaklar(kontrol.alanlar, y.girisler)
        depo.tamamla(key, y.not, saklanan)
        // Saklanmayan değerler bellekte de tutulmaz.
        val saklananIdler = saklanan.keys
        _yerel.update { it.copy(girisler = it.girisler.filterKeys { id -> id in saklananIdler }) }
        tamamlandi(v)
    }

    // ------------------------------------------------------------ keşif

    override fun kesifGonder() = islem {
        val v = hazir() ?: return@islem
        val kontrol = v.kontrol as? KesifKontrol ?: return@islem
        val not = _yerel.value.not
        if (not.trim().length < kontrol.enAzKarakter) return@islem
        depo.tamamla(key, not, null)
        tamamlandi(v)
    }

    // ------------------------------------------------------------ senaryo

    override fun senaryoSec(secenekIndeksi: Int) = islem {
        val v = hazir() ?: return@islem
        val kontrol = v.kontrol as? SenaryoKontrol ?: return@islem
        val oturum = _yerel.value.senaryo ?: return@islem
        val dugum = kontrol.dugumler.firstOrNull { it.id == oturum.dugumId } ?: return@islem
        val secenek = dugum.secenekler.getOrNull(secenekIndeksi) ?: return@islem
        val sonraki = secenek.sonraki?.takeIf { id -> kontrol.dugumler.any { it.id == id } }
        val yeni = SenaryoOturumu(
            dugumId = sonraki,
            gecmis = oturum.gecmis + SenaryoAdimi(dugum.musteri, secenek.metin, secenek.geriBildirim),
            puan = oturum.puan + secenek.puan,
        )
        _yerel.update { it.copy(senaryo = yeni) }
        if (sonraki == null) {
            val gecti = depo.senaryoBitir(key, yeni.puan, kontrol.gecmePuani)
            _yerel.update { it.copy(senaryoGecti = gecti) }
            if (gecti) tamamlandi(v)
        }
    }

    // ------------------------------------------------------------ yardımcılar

    private fun hazir(): GorevVerisi? = (veri.value as? VeriDurumu.Hazir)?.v?.takeIf { !it.kilitli }

    private suspend fun tamamlandi(v: GorevVerisi) {
        _yerel.update { it.copy(yeniTamamlandi = true) }
        k.gunlukAkis.gorevBitti(key, v.gorev.sureDk)
    }

    /** Çift dokunuşla iki kez gönderimi engeller. */
    private fun islem(blok: suspend () -> Unit) {
        if (_yerel.value.mesgul) return
        _yerel.update { it.copy(mesgul = true) }
        viewModelScope.launch {
            try {
                blok()
            } finally {
                _yerel.update { it.copy(mesgul = false) }
            }
        }
    }

    companion object {
        fun bittiMi(i: IlerlemeEntity?) = i?.durum == IlerlemeDurumu.BITTI.kod
    }
}
