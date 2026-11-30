package com.eren.cirak.veri

import com.eren.cirak.format.CirakJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DefterOlusturucuTest {
    private val bolge = ZoneId.of("Europe/Istanbul")
    private val simdi = ZonedDateTime.of(2026, 12, 14, 19, 2, 0, 0, bolge)

    private fun gorev(id: String, onkosul: String = "[]") = GorevEntity(
        "p/$id", "p", "ag", 0, "Başlık $id", "yorgun", 10, "giris", "[]", onkosul, "h", null, "[]", "[]", "", "{}", "{}", false,
    )

    @Test
    fun `brief bolum 5 bicimi`() {
        val bitis = ZonedDateTime.of(2026, 12, 3, 19, 10, 0, 0, bolge).toInstant().toEpochMilli()
        val durumlar = listOf(
            GorevDurumu(
                gorev("ag-03"),
                IlerlemeEntity("p/ag-03", "bitti", deneme = 2, acilanIpucu = 1, sureDk = 18, notMetni = "Kolaydı",
                    girislerJson = haritaJson(mapOf("pc_ip" to "192.168.1.20")), bitis = bitis),
                kilitli = false, paketSirasi = 0,
            ),
            GorevDurumu(gorev("ag-04", "[\"p/ag-05\"]"), null, kilitli = true, paketSirasi = 0),
            GorevDurumu(gorev("ag-05"), null, kilitli = false, paketSirasi = 0),
            GorevDurumu(gorev("ag-06"), IlerlemeEntity("p/ag-06", "tekrar", deneme = 2, tekrarSayisi = 1, puan = 0), kilitli = false, paketSirasi = 0),
        )
        val enerji = listOf(
            EnerjiKaydiEntity("2026-12-03", "yorgun"),
            EnerjiKaydiEntity("2026-12-01", "normal"),
            EnerjiKaydiEntity("2026-11-20", "yorgun"),
        )
        val paket = PaketEntity("p", "P", "a", 1, null, null, null, 0)
        val metin = DefterOlusturucu.json(DefterOlusturucu.olustur(listOf(paket), durumlar, enerji, simdi))
        val kok = CirakJson.parseToJsonElement(metin).jsonObject

        assertEquals("cirak-defter", kok["format"]!!.jsonPrimitive.content)
        assertEquals(1, kok["surum"]!!.jsonPrimitive.int)
        assertEquals("2026-12-14T19:02:00+03:00", kok["olusturulma"]!!.jsonPrimitive.content)
        val ozet = kok["ozet"]!!.jsonObject
        assertEquals(1, ozet["biten_gorev"]!!.jsonPrimitive.int)
        assertEquals(4, ozet["toplam_gorev"]!!.jsonPrimitive.int)
        assertEquals(2, ozet["enerji_dagilimi"]!!.jsonObject["yorgun"]!!.jsonPrimitive.int)
        assertEquals(0, ozet["enerji_dagilimi"]!!.jsonObject["enerjik"]!!.jsonPrimitive.int)
        // 01.12 ve 03.12 son 14 günde; 20.11 dışarıda.
        assertEquals(2, ozet["aktif_gun_son_14"]!!.jsonPrimitive.int)

        val g = kok["gorevler"]!!.jsonArray.map { it.jsonObject }
        assertEquals(listOf("bitti", "kilitli", "acik", "tekrar"), g.map { it["durum"]!!.jsonPrimitive.content })
        val ag03 = g[0]
        assertEquals("p/ag-03", ag03["id"]!!.jsonPrimitive.content)
        assertEquals(18, ag03["sure_dk"]!!.jsonPrimitive.int)
        assertEquals(JsonNull, ag03["puan"])
        assertEquals("192.168.1.20", ag03["girisler"]!!.jsonObject["pc_ip"]!!.jsonPrimitive.content)
        assertEquals("2026-12-03T19:10:00+03:00", ag03["bitis"]!!.jsonPrimitive.content)
        assertEquals(listOf("2026-11-20", "2026-12-01", "2026-12-03"), kok["enerji_kayitlari"]!!.jsonArray.map { it.jsonObject["tarih"]!!.jsonPrimitive.content })
        assertFalse(metin.contains("sifre"))
        assertEquals(LocalDate.of(2026, 12, 14), simdi.toLocalDate())
    }
}
