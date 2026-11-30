package com.eren.cirak.ui.harita

import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.veri.CizgiEntity
import com.eren.cirak.veri.GorevDurumu
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.YildizEntity
import kotlin.math.floor
import kotlin.math.hypot

enum class YildizDurumu { BITTI, TEKRAR, YARIM, ACIK, KILITLI }

data class HaritaYildizi(val key: String, val baslik: String, val x: Float, val y: Float, val durum: YildizDurumu)

data class Takimyildizi(
    val modulId: String,
    val modulAd: String,
    val ad: String,
    val renk: String,
    val simge: String?,
    val yildizlar: List<HaritaYildizi>,
    val cizgiler: List<Pair<String, String>>,
) {
    val biten: Int get() = yildizlar.count { it.durum == YildizDurumu.BITTI }
}

/** CIRAK_BRIEF 4.5: her modül bir takımyıldızdır. Saf hesap; çizim [HaritaEkrani]'nda. */
object HaritaOlusturucu {
    /** Yıldızlar arası en küçük uzaklık (tuvale oranlı). */
    const val EN_AZ_ARALIK = 0.09f

    fun olustur(
        durumlar: List<GorevDurumu>,
        moduller: Map<String, ModulEntity>,
        yildizlar: List<YildizEntity>,
        cizgiler: List<CizgiEntity>,
    ): List<Takimyildizi> = durumlar.map { it.gorev.modulId }.distinct().map { modulId ->
        val gorevler = durumlar.filter { it.gorev.modulId == modulId }
        val konumlar = yildizlar.filter { it.modulId == modulId }.associateBy { it.gorevKey }
        val dolu = gorevler.mapNotNull { d -> konumlar[d.gorev.key]?.let { it.x to it.y } }.toMutableList()
        var otomatik = 0
        val sonuc = gorevler.map { d ->
            val k = konumlar[d.gorev.key]
            val (x, y) = if (k != null) k.x to k.y else otomatikKonum(otomatik++, dolu).also { dolu += it }
            HaritaYildizi(d.gorev.key, d.gorev.baslik, x, y, durum(d))
        }
        val anahtarlar = sonuc.map { it.key }.toSet()
        val m = moduller[modulId]
        Takimyildizi(
            modulId = modulId,
            modulAd = m?.ad ?: modulId,
            ad = m?.takimyildizAd ?: m?.ad ?: modulId,
            renk = m?.renk ?: "#8AA8FF",
            simge = m?.simge,
            yildizlar = sonuc,
            cizgiler = cizgiler
                .filter { it.modulId == modulId && it.aKey in anahtarlar && it.bKey in anahtarlar }
                .map { it.aKey to it.bKey }
                .distinct(),
        )
    }

    /**
     * Yıldızı tanımlanmamış görevler: iki boyutta düzgün dağılan R2 dizisinden, diğer yıldızlara
     * [EN_AZ_ARALIK]'tan yakın olmayan ilk nokta. Hiçbiri uymazsa en uzak nokta seçilir.
     */
    fun otomatikKonum(i: Int, dolu: List<Pair<Float, Float>>): Pair<Float, Float> {
        var enIyi = 0.5f to 0.5f
        var enIyiMesafe = -1f
        for (n in 0 until 400) {
            val t = (i * 37 + n).toDouble()
            val x = (0.1 + 0.8 * kesir(0.5 + t * 0.7548776662466927)).toFloat()
            val y = (0.12 + 0.76 * kesir(0.5 + t * 0.5698402909980532)).toFloat()
            val mesafe = dolu.minOfOrNull { (dx, dy) -> hypot(dx - x, dy - y) } ?: Float.MAX_VALUE
            if (mesafe >= EN_AZ_ARALIK) return x to y
            if (mesafe > enIyiMesafe) {
                enIyiMesafe = mesafe
                enIyi = x to y
            }
        }
        return enIyi
    }

    private fun kesir(v: Double) = v - floor(v)

    fun durum(d: GorevDurumu): YildizDurumu = when {
        d.bitti -> YildizDurumu.BITTI
        d.durum == IlerlemeDurumu.TEKRAR -> YildizDurumu.TEKRAR
        d.kilitli -> YildizDurumu.KILITLI
        d.durum == IlerlemeDurumu.YARIM -> YildizDurumu.YARIM
        else -> YildizDurumu.ACIK
    }
}
