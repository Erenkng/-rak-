package com.eren.cirak

import com.eren.cirak.format.Gorev
import com.eren.cirak.format.Paket
import com.eren.cirak.format.PaketOkuyucu
import com.eren.cirak.ui.oynatici.GorevVerisi
import com.eren.cirak.ui.oynatici.OynaticiEylemleri
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.varlik
import java.io.File

/** Önizlemeler gerçek ilk paketi (assets/ilk-paket.cirak) kullanır. */
object OrnekVeri {
    val metin: String by lazy {
        val adaylar = mutableListOf(File("src/main/assets/ilk-paket.cirak"), File("app/src/main/assets/ilk-paket.cirak"))
        var dizin: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dizin != null) {
            adaylar += File(dizin, "app/src/main/assets/ilk-paket.cirak")
            dizin = dizin.parentFile
        }
        adaylar.firstOrNull { it.exists() }?.readText() ?: error("ilk-paket.cirak bulunamadı")
    }

    val paket: Paket by lazy { PaketOkuyucu.oku(metin).paket!! }

    val modulVarliklari: Map<String, ModulEntity> by lazy {
        paket.moduller.associate { it.id to ModulEntity(it.id, it.ad, it.renk, it.simge, it.takimyildiz?.ad) }
    }

    fun gorev(id: String): Gorev = paket.gorevler.first { it.id == id }

    fun veri(id: String, kilitli: Boolean = false, eksik: List<String> = emptyList()): GorevVerisi {
        val i = paket.gorevler.indexOfFirst { it.id == id }
        val g = paket.gorevler[i]
        val m = paket.moduller.first { it.id == g.modul }
        return GorevVerisi(
            gorev = g.varlik(paket.bilgi.id, i),
            tur = g.tur,
            kontrol = g.kontrol,
            kanit = g.kanit,
            adimlar = g.adimlar,
            ipuclari = g.ipuclari,
            cihaz = g.cihaz,
            modulAd = m.ad,
            renk = m.renk,
            simge = m.simge,
            kilitli = kilitli,
            eksikOnkosullar = eksik,
        )
    }

    val bosEylemler = object : OynaticiEylemleri {
        override fun notDegistir(metin: String) = Unit
        override fun ipucuAc(indeks: Int) = Unit
        override fun baskaBirTane() = Unit
        override fun isaretDegistir(i: Int) = Unit
        override fun uygulamaBitir() = Unit
        override fun secimDegistir(i: Int) = Unit
        override fun cevapla() = Unit
        override fun girisDegistir(id: String, deger: String) = Unit
        override fun girisGonder() = Unit
        override fun kesifGonder() = Unit
        override fun senaryoSec(secenekIndeksi: Int) = Unit
    }
}
