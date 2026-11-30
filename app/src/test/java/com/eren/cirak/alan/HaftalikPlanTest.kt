package com.eren.cirak.alan

import com.eren.cirak.format.Enerji
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HaftalikPlanTest {
    private val carsamba = LocalDate.of(2026, 12, 2)

    private fun a(
        key: String,
        sira: Int,
        durum: IlerlemeDurumu = IlerlemeDurumu.ACIK,
        onkosul: List<String> = emptyList(),
        tekrar: LocalDate? = null,
        modul: String = "ag",
    ) = PlanAdayi(key, modul, 0, sira, Enerji.NORMAL, 10, durum, tekrar, onkosul, engelDegil = durum == IlerlemeDurumu.BITTI || durum == IlerlemeDurumu.TEKRAR)

    @Test
    fun `hafta pazartesi baslar`() {
        assertEquals(LocalDate.of(2026, 11, 30), HaftalikPlan.haftaBasi(carsamba))
        assertEquals(LocalDate.of(2026, 11, 30), HaftalikPlan.haftaBasi(LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 11, 30), HaftalikPlan.haftaBasi(LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun `onerilen gorevler kilidi acilanlarla tutarli bir sira olusturur`() {
        val adaylar = listOf(
            a("p/01", 0),
            a("p/02", 1),
            a("p/03", 2, onkosul = listOf("p/02")),
            a("p/04", 3, onkosul = listOf("p/03")),
            a("p/05", 4, onkosul = listOf("p/99")), // arşivlenmiş önkoşul: engel değil
            a("p/06", 5),
            a("p/00", -1, durum = IlerlemeDurumu.BITTI),
        )
        assertEquals(listOf("p/01", "p/02", "p/03", "p/04", "p/05"), HaftalikPlan.oner(adaylar, carsamba))
    }

    @Test
    fun `bu hafta tekrar zamani gelenler once gelir`() {
        val adaylar = listOf(
            a("p/01", 0),
            a("p/t1", 5, durum = IlerlemeDurumu.TEKRAR, tekrar = LocalDate.of(2026, 12, 5)),
            a("p/t2", 6, durum = IlerlemeDurumu.TEKRAR, tekrar = LocalDate.of(2026, 12, 9)), // gelecek hafta
        )
        assertEquals(listOf("p/t1", "p/01"), HaftalikPlan.oner(adaylar, carsamba))
    }

    @Test
    fun `yarim gorev ve yarim modul onceliklidir`() {
        val adaylar = listOf(
            a("a/1", 0, modul = "ag"),
            a("w/1", 10, durum = IlerlemeDurumu.BITTI, modul = "win"),
            a("w/2", 11, modul = "win"),
            a("a/2", 1, durum = IlerlemeDurumu.YARIM, modul = "ag"),
        )
        assertEquals(listOf("a/2", "w/2", "a/1"), HaftalikPlan.oner(adaylar, carsamba))
    }
}
