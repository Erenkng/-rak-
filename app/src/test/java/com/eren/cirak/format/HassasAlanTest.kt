package com.eren.cirak.format

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HassasAlanTest {
    @Test
    fun `hassas alanlar taninir`() {
        listOf(
            "Modem şifresi", "modem_sifresi", "Wi-Fi Şifresi", "Parola", "password", "PIN kodu", "MAC adresi",
            "mac", "modem-mac", "Wi-Fi anahtarı", "WPA2 anahtarı", "IMEI", "Seri numarası", "seri no", "API key",
        ).forEach { assertTrue("Hassas sayılmalı: $it", HassasAlan.mi(it)) }
    }

    @Test
    fun `siradan alanlar hassas sayilmaz`() {
        listOf(
            "IP adresi", "pc_ip", "Varsayılan ağ geçidi", "ping_ms", "Ping süresi", "Ağ kartı", "macOS sürümü",
            "Klavye düzeni", "keyboard", "Bilgisayar adı (hostname)", "Windows sürümü", "DNS sunucusu", "passive",
        ).forEach { assertFalse("Hassas sayılmamalı: $it", HassasAlan.mi(it)) }
    }
}
