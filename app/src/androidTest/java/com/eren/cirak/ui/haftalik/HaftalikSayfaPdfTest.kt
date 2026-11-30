package com.eren.cirak.ui.haftalik

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Gerçek cihazda: haftalık sayfa tek sayfalık A4 PDF olarak üretilir ve geri okunabilir. */
@RunWith(AndroidJUnit4::class)
class HaftalikSayfaPdfTest {
    @Test
    fun tekSayfalikA4PdfUretilir() {
        val veri = HaftalikSayfaVerisi(
            odak = "Ev ağını tanı",
            tarihAraligi = "30.11.2026 – 06.12.2026",
            gorevler = listOf(PlanSatiri("Telefonunun IP adresini bul", "Ev Ağı · Yorgun · 10 dk", "Bu görevin sonunda…")),
            gunler = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").map { it to null },
            altBilgi = "Çırak",
        )
        val metinler = SayfaMetinleri("ÇIRAK · HAFTALIK SAYFA", "Bu haftanın 5 görevi", "Bu haftanın enerjisi", "Notlar", "Görev yok")
        val bayt = HaftalikSayfaCizici.pdf(veri, metinler)
        assertEquals("%PDF-", String(bayt.copyOf(5), Charsets.US_ASCII))

        val dosya = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "deneme.pdf").apply { writeBytes(bayt) }
        PdfRenderer(ParcelFileDescriptor.open(dosya, ParcelFileDescriptor.MODE_READ_ONLY)).use { r ->
            assertEquals(1, r.pageCount)
            r.openPage(0).use { sayfa ->
                assertEquals(HaftalikSayfaCizici.A4_GENISLIK, sayfa.width)
                assertEquals(HaftalikSayfaCizici.A4_YUKSEKLIK, sayfa.height)
            }
        }
    }
}
