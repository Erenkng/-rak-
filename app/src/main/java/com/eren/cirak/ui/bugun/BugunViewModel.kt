package com.eren.cirak.ui.bugun

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.alan.SonrakiBildirim
import com.eren.cirak.format.Enerji
import com.eren.cirak.veri.GorevDurumu
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.listeCoz
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class GorevKarti(
    val key: String,
    val baslik: String,
    val hedef: String,
    val modulAd: String,
    val renk: String,
    val simge: String?,
    val sureDk: Int,
    val cihaz: List<String>,
    val tekrar: Boolean,
    val baslandi: Boolean,
    val bitti: Boolean,
)

data class HaftalikDurum(val gorevSayisi: Int, val dakika: Int, val tamam: Boolean)

data class Karsilama(val paketAdi: String, val mesaj: String)

data class BugunDurumu(
    val ad: String,
    val enerjiAraliklari: Map<Enerji, IntRange?>,
    val bugunkuGorev: GorevKarti?,
    val baskaHakki: Boolean,
    val haftalik: HaftalikDurum?,
    val karsilama: Karsilama?,
)

sealed interface BugunOlayi {
    data class GorevAc(val key: String) : BugunOlayi
    data class Mesaj(@param:StringRes val metin: Int) : BugunOlayi
    data object IceAktarmaya : BugunOlayi
}

fun GorevDurumu.kart(moduller: Map<String, ModulEntity>): GorevKarti {
    val m = moduller[gorev.modulId]
    return GorevKarti(
        key = gorev.key,
        baslik = gorev.baslik,
        hedef = gorev.hedef,
        modulAd = m?.ad ?: gorev.modulId,
        renk = m?.renk ?: "#8AA8FF",
        simge = m?.simge,
        sureDk = gorev.sureDk,
        cihaz = listeCoz(gorev.cihazJson),
        tekrar = durum == IlerlemeDurumu.TEKRAR,
        baslandi = ilerleme?.acilis != null && !bitti,
        bitti = bitti,
    )
}

class BugunViewModel(private val k: Konteyner) : ViewModel() {
    /** Son seçim görev üretmediyse (hepsi bitti / uygun yok) burada durur. */
    val sonuc: StateFlow<SecimSonucu?> = k.gunlukAkis.sonSonuc

    private val _olaylar = Channel<BugunOlayi>(Channel.BUFFERED)
    val olaylar = _olaylar.receiveAsFlow()

    val durum: StateFlow<BugunDurumu?> = combine(
        k.ayarlar.degerler,
        k.gorevDeposu.durumlar,
        k.gorevDeposu.moduller,
        k.paketDeposu.paketler,
    ) { a, durumlar, moduller, paketler ->
        val bugun = LocalDate.now()
        val secim = a.secim?.takeIf { it.tarih == bugun }
        val gorev = secim?.gorevKey?.let { key -> durumlar.firstOrNull { it.gorev.key == key } }
        val acik = durumlar.filter { !it.kilitli && (it.durum == IlerlemeDurumu.ACIK || it.durum == IlerlemeDurumu.YARIM) }
        val haftalik = if (SonrakiBildirim.haftaSonuMu(bugun) && a.bildirim.haftaSonuAcik) {
            val o = a.oturum?.takeIf { it.tarih == bugun }
            val sayi = o?.bitenler?.size ?: 0
            val dk = o?.dakika ?: 0
            HaftalikDurum(sayi, dk, tamam = sayi >= 3 || dk >= 55)
        } else {
            null
        }
        BugunDurumu(
            ad = a.ad,
            enerjiAraliklari = Enerji.entries.associateWith { e ->
                acik.filter { it.enerji == e }.map { it.gorev.sureDk }.takeIf { it.isNotEmpty() }?.let { it.min()..it.max() }
            },
            bugunkuGorev = gorev?.kart(moduller),
            baskaHakki = a.baskaKullanimTarihi != bugun,
            haftalik = haftalik,
            karsilama = a.bekleyenKarsilama?.let { id ->
                paketler.firstOrNull { it.id == id }?.let { p -> p.karsilama?.let { Karsilama(p.ad, it) } }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun enerjiSec(enerji: Enerji) = viewModelScope.launch {
        val s = k.gunlukAkis.enerjiSec(enerji)
        sonucuIsle(s)
    }

    fun baskaBirTane() = viewModelScope.launch {
        when (val s = k.gunlukAkis.baskaBirTane()) {
            is SecimSonucu.Secildi -> _olaylar.send(BugunOlayi.Mesaj(R.string.bugun_gorev_hazir))
            else -> _olaylar.send(BugunOlayi.Mesaj(R.string.baska_yok))
        }
    }

    /** "Uygun yok" durumunda enerjiye bakmadan sıradaki görevi gösterir. */
    fun yineDeGoster() = viewModelScope.launch { sonucuIsle(k.gunlukAkis.yineDeBirTane()) }

    fun siradaki() = viewModelScope.launch {
        val s = k.gunlukAkis.siradaki() ?: SecimSonucu.UygunYok
        sonucuIsle(s)
    }

    fun sonucuTemizle() = k.gunlukAkis.sonSonucuTemizle()

    fun karsilamaKapat() = viewModelScope.launch { k.ayarlar.karsilamaBekliyor(null) }

    fun panodanEkle(metin: String?) = viewModelScope.launch {
        if (metin.isNullOrBlank()) {
            _olaylar.send(BugunOlayi.Mesaj(R.string.pano_bos))
        } else {
            k.bekleyenIceAktarma.value = metin
            _olaylar.send(BugunOlayi.IceAktarmaya)
        }
    }

    private suspend fun sonucuIsle(s: SecimSonucu) {
        if (s is SecimSonucu.Secildi) _olaylar.send(BugunOlayi.GorevAc(s.key))
    }
}
