package com.eren.cirak.veri

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.konteyner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** "Haftalık 1 saat": cumartesi ve pazar en fazla 3 görev, toplam ~60 dk. */
@RunWith(RobolectricTestRunner::class)
class HaftaSonuTest {
    private val k = ApplicationProvider.getApplicationContext<Context>().konteyner
    private val cumartesi = LocalDate.of(2026, 12, 5)
    private val sali = LocalDate.of(2026, 12, 1)

    @Test
    fun `hafta sonu oturumu uc gorevde biter`() = runBlocking {
        k.hazir.first { it }
        val akis = GunlukAkis(k.gorevDeposu, k.ayarlar) { cumartesi }
        assertTrue(akis.haftaSonuModu())

        var sonuc = akis.enerjiSec(Enerji.NORMAL)
        val bitenler = mutableListOf<String>()
        repeat(3) {
            val key = (sonuc as SecimSonucu.Secildi).key
            val sure = k.gorevDeposu.durumlar.first().first { it.gorev.key == key }.gorev.sureDk
            k.gorevDeposu.acildi(key)
            k.gorevDeposu.tamamla(key, null, null)
            akis.gorevBitti(key, sure)
            bitenler += key
            if (it < 2) sonuc = akis.siradaki()!!
        }
        val oturum = akis.oturum()
        assertEquals(bitenler, oturum.bitenler)
        assertEquals(3, bitenler.distinct().size)
        assertTrue(oturum.dakika <= 60 + GunlukAkis.HAFTALIK_TOLERANS_DK)
        // Üç görevden sonra oturum kapanır: sıradaki önerilmez.
        assertNull(akis.haftalikKalanDakika())
        assertNull(akis.siradaki())
    }

    @Test
    fun `hafta ici oturum yoktur ve hafta sonu kapatilabilir`() = runBlocking {
        k.hazir.first { it }
        assertFalse(GunlukAkis(k.gorevDeposu, k.ayarlar) { sali }.haftaSonuModu())
        k.ayarlar.bildirimYaz(k.ayarlar.oku().bildirim.copy(haftaSonuAcik = false))
        assertFalse(GunlukAkis(k.gorevDeposu, k.ayarlar) { cumartesi }.haftaSonuModu())
    }
}
