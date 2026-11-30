package com.eren.cirak.ui.haftalik

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

// Çizimin gerçekten piksel üretmesi için yerel grafik.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class HaftalikSayfaTest {
    private val veri = HaftalikSayfaVerisi(
        odak = "Ev ağını tanı",
        tarihAraligi = "30.11.2026 – 06.12.2026",
        gorevler = listOf(PlanSatiri("Telefonunun IP adresini bul", "Ev Ağı · Yorgun · 10 dk · Telefon", "Bu görevin sonunda…")),
        gunler = listOf("Pzt" to "Yorgun", "Sal" to null, "Çar" to null, "Per" to null, "Cum" to null, "Cmt" to null, "Paz" to null),
        altBilgi = "Çırak",
    )
    private val metinler = SayfaMetinleri("ÇIRAK · HAFTALIK SAYFA", "Bu haftanın 5 görevi", "Bu haftanın enerjisi", "Notlar", "Görev yok")

    // PDF'in kendisi (PdfDocument) Robolectric'te desteklenmez; cihaz testi:
    // app/src/androidTest/.../HaftalikSayfaPdfTest.kt. Çizim kodu PDF ile ortak olduğundan burada sınanır.

    @Test
    fun `onizleme a4 oraninda`() {
        val bmp = HaftalikSayfaCizici.bitmap(veri, metinler, olcek = 1f)
        assertEquals(595, bmp.width)
        assertEquals(842, bmp.height)
        // Gerçekten çizildi: beyaz zemin ve üstte koyu başlık pikselleri.
        assertEquals(android.graphics.Color.WHITE, bmp.getPixel(5, 5))
        assertTrue((0 until 595).any { x -> (60 until 110).any { y -> bmp.getPixel(x, y) != android.graphics.Color.WHITE } })
    }
}
