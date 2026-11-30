package com.eren.cirak.alan

import com.eren.cirak.format.Enerji
import com.eren.cirak.format.Enerji.ENERJIK
import com.eren.cirak.format.Enerji.NORMAL
import com.eren.cirak.format.Enerji.YORGUN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GorevSeciciTest {
    private val bugun = LocalDate.of(2026, 12, 7)

    private fun aday(
        key: String,
        enerji: Enerji,
        modul: String = "ag",
        paket: Int = 0,
        sira: Int = 0,
        durum: IlerlemeDurumu = IlerlemeDurumu.ACIK,
        tekrar: LocalDate? = null,
        kilitli: Boolean = false,
        sure: Int = 10,
    ) = SecimAdayi(key, modul, paket, sira, enerji, sure, durum, tekrar, kilitli)

    private fun secilen(sonuc: SecimSonucu) = (sonuc as SecimSonucu.Secildi).key

    @Test
    fun `ayni enerjideki ilk gorev paket sirasiyla secilir`() {
        val adaylar = listOf(
            aday("b/2", NORMAL, paket = 1, sira = 0),
            aday("a/2", NORMAL, paket = 0, sira = 2),
            aday("a/1", NORMAL, paket = 0, sira = 1),
            aday("a/0", YORGUN, paket = 0, sira = 0),
        )
        assertEquals("a/1", secilen(GorevSecici.sec(adaylar, NORMAL, bugun)))
    }

    @Test
    fun `tekrar zamani gelmis gorev once gelir`() {
        val adaylar = listOf(
            aday("a/1", NORMAL, sira = 1),
            aday("a/2", YORGUN, sira = 2, durum = IlerlemeDurumu.TEKRAR, tekrar = bugun),
        )
        val sonuc = GorevSecici.sec(adaylar, NORMAL, bugun)
        assertEquals(SecimSonucu.Secildi("a/2", tekrar = true), sonuc)
    }

    @Test
    fun `zamani gelmemis ya da enerjiye uymayan tekrar secilmez`() {
        val adaylar = listOf(
            aday("a/1", YORGUN, sira = 1),
            aday("a/2", YORGUN, sira = 2, durum = IlerlemeDurumu.TEKRAR, tekrar = bugun.plusDays(1)),
            aday("a/3", ENERJIK, sira = 3, durum = IlerlemeDurumu.TEKRAR, tekrar = bugun.minusDays(2)),
        )
        assertEquals("a/1", secilen(GorevSecici.sec(adaylar, YORGUN, bugun)))
    }

    @Test
    fun `yarim kalan modul onceliklidir`() {
        val adaylar = listOf(
            aday("p/ag-1", NORMAL, modul = "ag", sira = 0),
            aday("p/win-1", NORMAL, modul = "windows", sira = 5, durum = IlerlemeDurumu.BITTI),
            aday("p/win-2", NORMAL, modul = "windows", sira = 6),
        )
        assertEquals("p/win-2", secilen(GorevSecici.sec(adaylar, NORMAL, bugun)))
    }

    @Test
    fun `yarim birakilan gorev en once gelir`() {
        val adaylar = listOf(
            aday("p/1", YORGUN, sira = 1),
            aday("p/2", YORGUN, sira = 2, durum = IlerlemeDurumu.YARIM),
        )
        assertEquals("p/2", secilen(GorevSecici.sec(adaylar, YORGUN, bugun)))
    }

    @Test
    fun `kilitli ve bitmis gorevler secilmez`() {
        val adaylar = listOf(
            aday("p/1", NORMAL, sira = 1, kilitli = true),
            aday("p/2", NORMAL, sira = 2, durum = IlerlemeDurumu.BITTI),
            aday("p/3", NORMAL, sira = 3),
        )
        assertEquals("p/3", secilen(GorevSecici.sec(adaylar, NORMAL, bugun)))
    }

    @Test
    fun `uygun yoksa bir alt enerjiye inilir`() {
        val adaylar = listOf(aday("p/1", YORGUN, sira = 1), aday("p/2", NORMAL, sira = 2, durum = IlerlemeDurumu.BITTI))
        assertEquals("p/1", secilen(GorevSecici.sec(adaylar, ENERJIK, bugun)))
        val normalOnce = listOf(aday("p/1", YORGUN, sira = 1), aday("p/2", NORMAL, sira = 2))
        assertEquals("p/2", secilen(GorevSecici.sec(normalOnce, ENERJIK, bugun)))
    }

    @Test
    fun `yorgunken yalnizca enerjik gorev kaldiysa uygun yok denir`() {
        val adaylar = listOf(aday("p/1", ENERJIK), aday("p/2", YORGUN, durum = IlerlemeDurumu.BITTI))
        assertEquals(SecimSonucu.UygunYok, GorevSecici.sec(adaylar, YORGUN, bugun))
    }

    @Test
    fun `hepsi bittiyse bekleyen tekrarlar bildirilir`() {
        val adaylar = listOf(
            aday("p/1", YORGUN, durum = IlerlemeDurumu.BITTI),
            aday("p/2", NORMAL, durum = IlerlemeDurumu.TEKRAR, tekrar = bugun.plusDays(3)),
        )
        assertEquals(SecimSonucu.HepsiBitti(1, bugun.plusDays(3)), GorevSecici.sec(adaylar, ENERJIK, bugun))
        assertEquals(SecimSonucu.HepsiBitti(0, null), GorevSecici.sec(emptyList(), NORMAL, bugun))
    }

    @Test
    fun `baska bir tane ver mevcut gorevi disarida birakir`() {
        val adaylar = listOf(aday("p/1", NORMAL, sira = 1), aday("p/2", NORMAL, sira = 2))
        assertEquals("p/2", secilen(GorevSecici.sec(adaylar, NORMAL, bugun, haric = setOf("p/1"))))
        assertEquals(SecimSonucu.UygunYok, GorevSecici.sec(adaylar.take(1), NORMAL, bugun, haric = setOf("p/1")))
    }

    @Test
    fun `hafta sonu kalan sureye sigmayan gorev onerilmez`() {
        val adaylar = listOf(aday("p/1", NORMAL, sira = 1, sure = 30), aday("p/2", NORMAL, sira = 2, sure = 15))
        assertEquals("p/2", secilen(GorevSecici.sec(adaylar, NORMAL, bugun, enFazlaSureDk = 20)))
        assertEquals(SecimSonucu.UygunYok, GorevSecici.sec(adaylar, NORMAL, bugun, enFazlaSureDk = 10))
    }

    @Test
    fun `kilit kurali`() {
        val aktif = setOf("p/1", "p/2")
        assertTrue(GorevSecici.kilitliMi(listOf("p/1"), engelOlmayanlar = emptySet(), aktifGorevler = aktif))
        assertFalse(GorevSecici.kilitliMi(listOf("p/1"), engelOlmayanlar = setOf("p/1"), aktifGorevler = aktif))
        // Arşivlenmiş ya da silinmiş önkoşul engel değildir.
        assertFalse(GorevSecici.kilitliMi(listOf("p/9"), engelOlmayanlar = emptySet(), aktifGorevler = aktif))
    }
}
