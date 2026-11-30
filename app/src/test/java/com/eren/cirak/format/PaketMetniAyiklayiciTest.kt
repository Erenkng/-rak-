package com.eren.cirak.format

import org.junit.Assert.assertEquals
import org.junit.Test

class PaketMetniAyiklayiciTest {
    private val paket = """{"format": "cirak", "paket": {"id": "a-b"}}"""

    @Test
    fun `json citi ve etrafindaki metin temizlenir`() {
        val metin = "İşte yeni paketin:\n\n```json\n$paket\n```\n\nİyi çalışmalar! {selam}"
        assertEquals(paket, PaketMetniAyiklayici.ayikla(metin))
    }

    @Test
    fun `cirak citi temizlenir`() = assertEquals(paket, PaketMetniAyiklayici.ayikla("```cirak\n$paket\n```"))

    @Test
    fun `dil etiketsiz cit temizlenir`() = assertEquals(paket, PaketMetniAyiklayici.ayikla("```\n$paket\n```"))

    @Test
    fun `citsiz metinde ilk ve son suslu parantez alinir`() =
        assertEquals(paket, PaketMetniAyiklayici.ayikla("Paket şu: $paket bitti."))

    @Test
    fun `birden fazla citte suslu parantezli en uzunu secilir`() {
        val metin = "```bash\nadb install\n```\n```json\n{\"kisa\": 1}\n```\n```json\n$paket\n```"
        assertEquals(paket, PaketMetniAyiklayici.ayikla(metin))
    }

    @Test
    fun `kapanmamis cit de calisir`() = assertEquals(paket, PaketMetniAyiklayici.ayikla("```json\n$paket\n"))

    @Test
    fun `bom karakteri atlanir`() = assertEquals(paket, PaketMetniAyiklayici.ayikla("\uFEFF$paket"))

    @Test
    fun `suslu parantez yoksa metin oldugu gibi doner`() = assertEquals("merhaba", PaketMetniAyiklayici.ayikla("  merhaba \n"))
}
