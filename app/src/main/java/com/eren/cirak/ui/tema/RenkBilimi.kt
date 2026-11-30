package com.eren.cirak.ui.tema

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Paketten gelen #RRGGBB rengini kontrast için ton ayarlayarak kullanır (CIRAK_BRIEF 8, "Görsel dil").
 *
 * Material 3'teki "ton", CIELAB L* değeridir. Renk LCh(ab) uzayına çevrilir; tonu (L*) hedef değere
 * çekilir, renk özü (hue) korunur, kroma ise sRGB sınırına sığana kadar azaltılır. Böylece aynı modül
 * rengi koyu temada açık (ton 80), açık temada koyu (ton 40) görünür ve metin kontrastı korunur.
 */
object RenkBilimi {
    private const val XN = 0.95047
    private const val YN = 1.0
    private const val ZN = 1.08883
    private const val EPS = 216.0 / 24389.0
    private const val KAPPA = 24389.0 / 27.0

    data class Lch(val l: Double, val c: Double, val h: Double)

    fun hexArgb(hex: String, varsayilan: Int = 0xFF8AA8FF.toInt()): Int {
        val s = hex.trim().removePrefix("#")
        if (s.length != 6) return varsayilan
        return s.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() } ?: varsayilan
    }

    fun lch(argb: Int): Lch {
        val r = dogrusal((argb shr 16 and 0xFF) / 255.0)
        val g = dogrusal((argb shr 8 and 0xFF) / 255.0)
        val b = dogrusal((argb and 0xFF) / 255.0)
        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b
        val fx = f(x / XN)
        val fy = f(y / YN)
        val fz = f(z / ZN)
        val l = 116.0 * fy - 16.0
        val a = 500.0 * (fx - fy)
        val bb = 200.0 * (fy - fz)
        val h = Math.toDegrees(atan2(bb, a)).let { if (it < 0) it + 360.0 else it }
        return Lch(l, sqrt(a * a + bb * bb), h)
    }

    /** LCh → ARGB; sRGB sınırı dışındaysa null. */
    fun argb(l: Double, c: Double, h: Double): Int? {
        val hr = Math.toRadians(h)
        val a = c * cos(hr)
        val b = c * sin(hr)
        val fy = (l + 16.0) / 116.0
        val fx = fy + a / 500.0
        val fz = fy - b / 200.0
        val x = XN * fTers(fx)
        val y = YN * (if (l > KAPPA * EPS) fy * fy * fy else l / KAPPA)
        val z = ZN * fTers(fz)
        val r = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z
        val g = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z
        val bl = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z
        val tol = 1e-4
        if (r !in -tol..1 + tol || g !in -tol..1 + tol || bl !in -tol..1 + tol) return null
        return (0xFF shl 24) or (kanal(r) shl 16) or (kanal(g) shl 8) or kanal(bl)
    }

    /**
     * [argb] renginin özünü koruyarak [ton] (L*, 0–100) tonunda bir renk üretir.
     * @param kromaCarpani kromayı ölçekler (ikincil renkler için daha soluk).
     * @param enFazlaKroma kromaya üst sınır (sakin bir arayüz için).
     * @param ozKaydir renk özünü derece cinsinden kaydırır (üçüncül renk için).
     */
    fun ton(
        argb: Int,
        ton: Double,
        kromaCarpani: Double = 1.0,
        enFazlaKroma: Double = 200.0,
        ozKaydir: Double = 0.0,
    ): Int {
        val k = lch(argb)
        val l = ton.coerceIn(0.0, 100.0)
        if (l <= 0.0) return 0xFF000000.toInt()
        if (l >= 100.0) return 0xFFFFFFFF.toInt()
        val h = (k.h + ozKaydir + 360.0) % 360.0
        val istenen = (k.c * kromaCarpani).coerceAtMost(enFazlaKroma)
        argb(l, istenen, h)?.let { return it }
        var alt = 0.0
        var ust = istenen
        repeat(24) {
            val orta = (alt + ust) / 2
            if (argb(l, orta, h) != null) alt = orta else ust = orta
        }
        return argb(l, alt, h) ?: argb(l, 0.0, h) ?: griTon(l)
    }

    fun lYildiz(argb: Int): Double = lch(argb).l

    private fun griTon(l: Double): Int {
        val y = if (l > KAPPA * EPS) ((l + 16) / 116).pow(3) else l / KAPPA
        val v = kanal(y)
        return (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }

    private fun dogrusal(c: Double) = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun kanal(dogrusal: Double): Int {
        val c = dogrusal.coerceIn(0.0, 1.0)
        val s = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return (s * 255.0).roundToInt().coerceIn(0, 255)
    }

    private fun f(t: Double) = if (t > EPS) cbrt(t) else (KAPPA * t + 16.0) / 116.0

    private fun fTers(f: Double): Double {
        val f3 = f * f * f
        return if (f3 > EPS) f3 else (116.0 * f - 16.0) / KAPPA
    }
}
