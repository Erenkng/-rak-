package com.eren.cirak.ui.harita

import com.eren.cirak.veri.CizgiEntity
import com.eren.cirak.veri.GorevDurumu
import com.eren.cirak.veri.GorevEntity
import com.eren.cirak.veri.IlerlemeEntity
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.YildizEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class HaritaOlusturucuTest {
    private fun gorev(id: String, modul: String = "ag") =
        GorevEntity("p/$id", "p", modul, 0, id, "yorgun", 5, "kesif", "[]", "[]", "h", null, "[]", "[]", "", "{}", "{}", false)

    private fun d(id: String, durum: String? = null, kilitli: Boolean = false, modul: String = "ag") =
        GorevDurumu(gorev(id, modul), durum?.let { IlerlemeEntity("p/$id", it) }, kilitli, 0)

    @Test
    fun `durumlar ve cizgiler`() {
        val t = HaritaOlusturucu.olustur(
            durumlar = listOf(d("a", "bitti"), d("b", "tekrar"), d("c", kilitli = true), d("e", "yarim"), d("f"), d("w", modul = "win")),
            moduller = mapOf("ag" to ModulEntity("ag", "Ev Ağı", "#5B8CFF", "router", "Ağ Kuşağı")),
            yildizlar = listOf(YildizEntity("ag", "p/a", 0.1f, 0.2f), YildizEntity("ag", "p/b", 0.5f, 0.5f)),
            cizgiler = listOf(CizgiEntity("ag", "p/a", "p/b"), CizgiEntity("ag", "p/a", "p/arsivli"), CizgiEntity("win", "p/a", "p/b")),
        )
        assertEquals(listOf("ag", "win"), t.map { it.modulId })
        val ag = t[0]
        assertEquals("Ağ Kuşağı", ag.ad)
        assertEquals(
            listOf(YildizDurumu.BITTI, YildizDurumu.TEKRAR, YildizDurumu.KILITLI, YildizDurumu.YARIM, YildizDurumu.ACIK),
            ag.yildizlar.map { it.durum },
        )
        assertEquals(1, ag.biten)
        assertEquals(listOf("p/a" to "p/b"), ag.cizgiler)
        assertEquals("win", t[1].ad) // modül tanımı yoksa id gösterilir
    }

    @Test
    fun `yildizi olmayan gorevler carpismadan yerlesir`() {
        val dolu = mutableListOf(0.5f to 0.5f)
        repeat(12) { i ->
            val k = HaritaOlusturucu.otomatikKonum(i, dolu)
            assertTrue(k.first in 0f..1f && k.second in 0f..1f)
            assertTrue("Konum $k çok yakın", dolu.none { (x, y) -> hypot(x - k.first, y - k.second) < HaritaOlusturucu.EN_AZ_ARALIK })
            dolu += k
        }
    }
}
