package com.eren.cirak.alan

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HikayeSablonuTest {
    private val tarih = LocalDate.of(2026, 12, 3)
    private val sablon = "{tarih} tarihinde telefonumun IP adresini ({giris.ip}) buldum. {not}"

    @Test
    fun `tum degiskenler doldurulur`() = assertEquals(
        "03.12.2026 tarihinde telefonumun IP adresini (192.168.1.35) buldum. Kolaydı.",
        HikayeSablonu.uret(sablon, tarih, "Kolaydı.", mapOf("ip" to "192.168.1.35")),
    )

    @Test
    fun `bos not ifadesi atlanir`() {
        val beklenen = "03.12.2026 tarihinde telefonumun IP adresini (192.168.1.35) buldum."
        assertEquals(beklenen, HikayeSablonu.uret(sablon, tarih, null, mapOf("ip" to "192.168.1.35")))
        assertEquals(beklenen, HikayeSablonu.uret(sablon, tarih, "   ", mapOf("ip" to "192.168.1.35")))
    }

    @Test
    fun `bos notla birlikte etiketi de atlanir`() = assertEquals(
        "03.12.2026 tarihinde ping attım.",
        HikayeSablonu.uret("{tarih} tarihinde ping attım. Gözlemim: {not}", tarih, ""),
    )

    @Test
    fun `saklanmayan alan gizli yazilir`() = assertEquals(
        "Şifre: (gizli).",
        HikayeSablonu.uret("Şifre: {giris.sifre}.", tarih, null, gizliAlanlar = setOf("sifre")),
    )

    @Test
    fun `bilinmeyen degisken oldugu gibi kalir`() = assertEquals(
        "{merhaba} {giris.yok} 2 puan",
        HikayeSablonu.uret("{merhaba} {giris.yok} {puan} puan", tarih, null, puan = 2),
    )

    @Test
    fun `nottaki ozel karakterler bozulmaz`() = assertEquals(
        "Not: \$1 ve \\n {tarih}",
        HikayeSablonu.uret("Not: {not}", tarih, "\$1 ve \\n {tarih}"),
    )

    @Test
    fun `cok satirli not korunur`() = assertEquals(
        "03.12.2026 tarihinde kayıt yazdım:\nSorun: internet yok\nSonraki adım: arıza kaydı",
        HikayeSablonu.uret("{tarih} tarihinde kayıt yazdım:\n{not}", tarih, "Sorun: internet yok\nSonraki adım: arıza kaydı"),
    )
}
