package com.eren.cirak.alan

import com.eren.cirak.format.GirisAlani
import org.junit.Assert.assertEquals
import org.junit.Test

class GirisDenetimiTest {
    private val ip = GirisAlani("ip", "IP", desen = "^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val sifre = GirisAlani("modem_sifresi", "Modem şifresi", saklanir = false)

    @Test
    fun `bicim denetimi`() {
        assertEquals(GirisDenetimi.Sonuc.UYGUN, GirisDenetimi.denetle(ip, " 192.168.1.35 "))
        assertEquals(GirisDenetimi.Sonuc.UYMUYOR, GirisDenetimi.denetle(ip, "192.168.1"))
        assertEquals(GirisDenetimi.Sonuc.BOS, GirisDenetimi.denetle(ip, "  "))
        assertEquals(GirisDenetimi.Sonuc.UYGUN, GirisDenetimi.denetle(sifre, "herhangi"))
    }

    @Test
    fun `saklanmayan alan hicbir zaman kaydedilmez`() = assertEquals(
        mapOf("ip" to "192.168.1.35"),
        GirisDenetimi.saklanacaklar(listOf(ip, sifre), mapOf("ip" to "192.168.1.35 ", "modem_sifresi" to "gizli123")),
    )
}
