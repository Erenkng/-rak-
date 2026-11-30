package com.eren.cirak.veri

import com.eren.cirak.format.Gorev
import com.eren.cirak.format.Paket
import com.eren.cirak.format.jsonMetni

/** Bir paketin veritabanına nasıl yazılacağı (CIRAK_BRIEF 3.7). Saf hesap; yazma işini [PaketDeposu] yapar. */
sealed interface IceAktarmaPlani {
    data class ZatenYuklu(val paketAdi: String, val yukluSurum: Int, val gelenSurum: Int) : IceAktarmaPlani

    data class Hazir(
        val paket: PaketEntity,
        val moduller: List<ModulEntity>,
        val yildizlar: List<YildizEntity>,
        val cizgiler: List<CizgiEntity>,
        val gorevler: List<GorevEntity>,
        /** Pakette artık bulunmayan görevler: silinmez, arşivlenir. */
        val arsivlenecek: List<String>,
        val yeniGorevSayisi: Int,
        val guncellenenGorevSayisi: Int,
        val yeniModuller: List<ModulEntity>,
        val guncellenenModuller: List<ModulEntity>,
        val eskiSurum: Int?,
    ) : IceAktarmaPlani {
        val guncelleme: Boolean get() = eskiSurum != null
    }
}

object IceAktarmaPlanlayici {
    /**
     * - Aynı `paket.id` ve daha yüksek `paket_surumu`: görevler güncellenir, ilerleme korunur
     *   (ilerleme görev anahtarına bağlıdır), pakette artık olmayan görevler arşivlenir.
     * - Aynı ya da daha düşük sürüm: "zaten yüklü".
     * - Aynı id'li modül: ad, renk ve simge güncellenir; yıldız ve çizgiler birleştirilir.
     */
    fun planla(
        paket: Paket,
        yuklu: PaketEntity?,
        eskiGorevler: List<GorevEntity>,
        mevcutModuller: Map<String, ModulEntity>,
        simdi: Long,
    ): IceAktarmaPlani {
        val b = paket.bilgi
        if (yuklu != null && yuklu.paketSurumu >= b.paketSurumu) {
            return IceAktarmaPlani.ZatenYuklu(yuklu.ad, yuklu.paketSurumu, b.paketSurumu)
        }
        val paketVarligi = PaketEntity(
            id = b.id,
            ad = b.ad,
            aciklama = b.aciklama,
            paketSurumu = b.paketSurumu,
            yazar = b.yazar,
            karsilama = b.karsilama,
            haftalikOdak = b.haftalikOdak,
            eklenme = yuklu?.eklenme ?: simdi,
        )
        val moduller = paket.moduller.map { m ->
            val eski = mevcutModuller[m.id]
            ModulEntity(
                id = m.id,
                ad = m.ad,
                renk = m.renk,
                simge = m.simge ?: eski?.simge,
                takimyildizAd = m.takimyildiz?.ad ?: eski?.takimyildizAd ?: m.ad,
            )
        }
        val yildizlar = paket.moduller.flatMap { m ->
            m.takimyildiz?.yildizlar.orEmpty().map { YildizEntity(m.id, gorevAnahtari(b.id, it.gorev), it.x, it.y) }
        }
        val cizgiler = paket.moduller.flatMap { m ->
            m.takimyildiz?.cizgiler.orEmpty().map { (a, c) -> CizgiEntity(m.id, gorevAnahtari(b.id, a), gorevAnahtari(b.id, c)) }
        }
        val gorevler = paket.gorevler.mapIndexed { i, g -> g.varlik(b.id, i) }
        val yeniAnahtarlar = gorevler.map { it.key }.toSet()
        val eskiAnahtarlar = eskiGorevler.map { it.key }.toSet()
        return IceAktarmaPlani.Hazir(
            paket = paketVarligi,
            moduller = moduller,
            yildizlar = yildizlar,
            cizgiler = cizgiler,
            gorevler = gorevler,
            arsivlenecek = eskiGorevler.filter { !it.arsiv && it.key !in yeniAnahtarlar }.map { it.key },
            yeniGorevSayisi = gorevler.count { it.key !in eskiAnahtarlar },
            guncellenenGorevSayisi = gorevler.count { it.key in eskiAnahtarlar },
            yeniModuller = moduller.filter { it.id !in mevcutModuller },
            guncellenenModuller = moduller.filter { it.id in mevcutModuller },
            eskiSurum = yuklu?.paketSurumu,
        )
    }
}

fun gorevAnahtari(paketId: String, gorevId: String) = "$paketId/$gorevId"

fun Gorev.varlik(paketId: String, sira: Int) = GorevEntity(
    key = gorevAnahtari(paketId, id),
    paketId = paketId,
    modulId = modul,
    sira = sira,
    baslik = baslik,
    enerji = enerji.kod,
    sureDk = sureDk,
    tur = tur.kod,
    cihazJson = listeJson(cihaz),
    onkosulJson = listeJson(onkosul.map { gorevAnahtari(paketId, it) }),
    hedef = hedef,
    uyari = uyari,
    adimlarJson = listeJson(adimlar),
    ipuclariJson = listeJson(ipuclari),
    aciklama = aciklama,
    kontrolJson = kontrol.jsonMetni(),
    kanitJson = kanit.jsonMetni(),
    arsiv = false,
)
