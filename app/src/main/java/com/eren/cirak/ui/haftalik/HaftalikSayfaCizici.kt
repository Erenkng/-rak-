package com.eren.cirak.ui.haftalik

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import androidx.core.graphics.createBitmap

data class PlanSatiri(val baslik: String, val meta: String, val hedef: String)

data class HaftalikSayfaVerisi(
    val odak: String,
    val tarihAraligi: String,
    val gorevler: List<PlanSatiri>,
    /** Pazartesi'den pazara: (gün kısaltması, o günün enerjisi ya da null). */
    val gunler: List<Pair<String, String?>>,
    val altBilgi: String,
)

data class SayfaMetinleri(
    val ustBaslik: String,
    val gorevlerBasligi: String,
    val enerjiBasligi: String,
    val notlarBasligi: String,
    val gorevYok: String,
)

/**
 * Haftalık A4 sayfa (CIRAK_BRIEF Faz 3): `haftalik_odak` başlığı, haftanın 5 önerilen görevi,
 * onay kutuları, o haftanın enerji kayıtları ve not satırları. Yazıcı dostu: siyah, gri ve beyaz.
 * Aynı çizim hem PDF'e hem ekrandaki önizlemeye kullanılır.
 */
object HaftalikSayfaCizici {
    const val A4_GENISLIK = 595
    const val A4_YUKSEKLIK = 842
    private const val KENAR = 48f
    private const val ICERIK = A4_GENISLIK - 2 * KENAR

    private val SIYAH = Color.rgb(17, 17, 17)
    private val KOYU_GRI = Color.rgb(51, 51, 51)
    private val GRI = Color.rgb(110, 110, 110)
    private val ACIK_GRI = Color.rgb(205, 205, 205)

    private fun yazi(boyut: Float, renk: Int = SIYAH, kalin: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = boyut
        color = renk
        typeface = if (kalin) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun cizgi(renk: Int, kalinlik: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = renk
        strokeWidth = kalinlik
        style = Paint.Style.STROKE
    }

    /** Metni [genislik] içinde kaydırarak çizer; çizilen yüksekliği döndürür. */
    private fun Canvas.metin(s: String, x: Float, y: Float, genislik: Float, p: TextPaint, enFazlaSatir: Int = 20): Float {
        val l = StaticLayout.Builder.obtain(s, 0, s.length, p, genislik.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.12f)
            .setMaxLines(enFazlaSatir)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        save()
        translate(x, y)
        l.draw(this)
        restore()
        return l.height.toFloat()
    }

    fun ciz(c: Canvas, v: HaftalikSayfaVerisi, m: SayfaMetinleri) {
        c.drawColor(Color.WHITE)
        var y = KENAR

        // Üst satır: küçük yıldız, "ÇIRAK · HAFTALIK SAYFA" ve tarih aralığı
        c.drawPath(yildiz(KENAR + 6f, y + 6f, 6.5f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = KOYU_GRI })
        val ust = yazi(8.5f, GRI, kalin = true).apply { letterSpacing = 0.14f }
        c.drawText(m.ustBaslik, KENAR + 18f, y + 9.5f, ust)
        val tarih = yazi(9.5f, GRI)
        c.drawText(v.tarihAraligi, A4_GENISLIK - KENAR - tarih.measureText(v.tarihAraligi), y + 9.5f, tarih)
        y += 30f

        // Haftanın odağı
        y += c.metin(v.odak, KENAR, y, ICERIK, yazi(20f, SIYAH, kalin = true), enFazlaSatir = 2) + 12f
        c.drawLine(KENAR, y, A4_GENISLIK - KENAR, y, cizgi(ACIK_GRI, 0.8f))
        y += 20f

        // Görevler
        y += c.metin(m.gorevlerBasligi, KENAR, y, ICERIK, yazi(12.5f, SIYAH, kalin = true)) + 10f
        if (v.gorevler.isEmpty()) {
            y += c.metin(m.gorevYok, KENAR, y, ICERIK, yazi(10.5f, KOYU_GRI)) + 12f
        }
        val kutu = cizgi(KOYU_GRI, 1.2f)
        v.gorevler.forEach { g ->
            c.drawRoundRect(RectF(KENAR, y + 1.5f, KENAR + 13f, y + 14.5f), 2.5f, 2.5f, kutu)
            val x = KENAR + 24f
            val w = ICERIK - 24f
            var h = c.metin(g.baslik, x, y, w, yazi(11.5f, SIYAH, kalin = true), enFazlaSatir = 2)
            h += 2f + c.metin(g.meta, x, y + h + 2f, w, yazi(8.8f, GRI), enFazlaSatir = 1)
            h += 3f + c.metin(g.hedef, x, y + h + 3f, w, yazi(9.5f, KOYU_GRI), enFazlaSatir = 2)
            y += h + 14f
        }
        y += 6f

        // Haftanın enerjisi: pazartesiden pazara yedi kutu
        y += c.metin(m.enerjiBasligi, KENAR, y, ICERIK, yazi(12.5f, SIYAH, kalin = true)) + 10f
        val aralik = 6f
        val kutuGenisligi = (ICERIK - aralik * 6) / 7
        val kutuYuksekligi = 44f
        v.gunler.forEachIndexed { i, (gun, enerji) ->
            val x = KENAR + i * (kutuGenisligi + aralik)
            c.drawRoundRect(RectF(x, y, x + kutuGenisligi, y + kutuYuksekligi), 6f, 6f, cizgi(ACIK_GRI, 0.9f))
            c.drawText(gun, x + 7f, y + 14f, yazi(8.5f, GRI, kalin = true))
            if (enerji != null) c.drawText(enerji, x + 7f, y + 33f, yazi(10f, SIYAH))
        }
        y += kutuYuksekligi + 24f

        // Notlar: sayfanın sonuna kadar çizgili satırlar
        y += c.metin(m.notlarBasligi, KENAR, y, ICERIK, yazi(12.5f, SIYAH, kalin = true)) + 4f
        val satir = cizgi(ACIK_GRI, 0.7f)
        val son = A4_YUKSEKLIK - KENAR - 18f
        var cy = y + 24f
        while (cy <= son) {
            c.drawLine(KENAR, cy, A4_GENISLIK - KENAR, cy, satir)
            cy += 24f
        }

        // Alt bilgi
        val alt = yazi(8f, GRI)
        c.drawText(v.altBilgi, KENAR, A4_YUKSEKLIK - KENAR + 14f, alt)
    }

    fun pdf(v: HaftalikSayfaVerisi, m: SayfaMetinleri): ByteArray {
        val belge = PdfDocument()
        try {
            val sayfa = belge.startPage(PdfDocument.PageInfo.Builder(A4_GENISLIK, A4_YUKSEKLIK, 1).create())
            ciz(sayfa.canvas, v, m)
            belge.finishPage(sayfa)
            return ByteArrayOutputStream().also { belge.writeTo(it) }.toByteArray()
        } finally {
            belge.close()
        }
    }

    /** Ekran önizlemesi: PDF'le birebir aynı çizim. */
    fun bitmap(v: HaftalikSayfaVerisi, m: SayfaMetinleri, olcek: Float = 2f): Bitmap {
        val bmp = createBitmap((A4_GENISLIK * olcek).toInt(), (A4_YUKSEKLIK * olcek).toInt())
        val c = Canvas(bmp)
        c.scale(olcek, olcek)
        ciz(c, v, m)
        return bmp
    }

    private fun yildiz(cx: Float, cy: Float, r: Float) = Path().apply {
        val k = r * 0.2f
        moveTo(cx, cy - r)
        quadTo(cx + k, cy - k, cx + r, cy)
        quadTo(cx + k, cy + k, cx, cy + r)
        quadTo(cx - k, cy + k, cx - r, cy)
        quadTo(cx - k, cy - k, cx, cy - r)
        close()
    }
}

/** Hazır PDF baytlarını yazıcıya verir (PrintManager; "PDF olarak kaydet" de buradan çalışır). */
class PdfYazdirmaAdaptoru(private val bayt: ByteArray, private val ad: String) : PrintDocumentAdapter() {
    override fun onLayout(
        eski: PrintAttributes?,
        yeni: PrintAttributes?,
        iptal: CancellationSignal?,
        geriBildirim: LayoutResultCallback,
        ekler: android.os.Bundle?,
    ) {
        if (iptal?.isCanceled == true) {
            geriBildirim.onLayoutCancelled()
            return
        }
        val bilgi = PrintDocumentInfo.Builder(ad)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        geriBildirim.onLayoutFinished(bilgi, true)
    }

    override fun onWrite(
        sayfalar: Array<out PageRange>?,
        hedef: ParcelFileDescriptor,
        iptal: CancellationSignal?,
        geriBildirim: WriteResultCallback,
    ) {
        try {
            FileOutputStream(hedef.fileDescriptor).use { it.write(bayt) }
            geriBildirim.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            geriBildirim.onWriteFailed(e.message)
        }
    }
}
