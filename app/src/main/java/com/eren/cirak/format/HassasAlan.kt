package com.eren.cirak.format

import java.util.Locale

/**
 * Şifre, PIN, Wi-Fi anahtarı, MAC adresi, seri numarası gibi değerler hiçbir zaman saklanmaz.
 * Paket `saklanir: true` dese bile bu tür alanlar adlarına bakılarak saklanmaz sayılır.
 */
object HassasAlan {
    private val tamKelimeler = setOf(
        "sifre", "parola", "password", "passwd", "pass", "pwd", "pin", "puk", "mac", "key",
        "wpa", "wpa2", "wpa3", "psk", "imei", "cvv", "iban", "tckn", "otp", "serial", "serino",
    )
    private val onEkler = listOf("sifre", "parola", "password", "anahtar", "passphrase", "imei")

    fun mi(alan: GirisAlani): Boolean = mi(alan.id) || mi(alan.etiket)

    fun mi(metin: String): Boolean {
        val kelimeler = kelimelereAyir(metin)
        if (kelimeler.any { it in tamKelimeler || onEkler.any { on -> it.startsWith(on) } }) return true
        // "seri numarası", "seri no"
        return kelimeler.zipWithNext().any { (a, b) -> a == "seri" && (b.startsWith("num") || b == "no") }
    }

    private fun kelimelereAyir(metin: String): List<String> =
        normallestir(metin).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

    fun normallestir(metin: String): String = buildString {
        for (c in metin) {
            append(
                when (c) {
                    'ı', 'I', 'İ', 'i' -> 'i'
                    'ş', 'Ş' -> 's'
                    'ğ', 'Ğ' -> 'g'
                    'ü', 'Ü' -> 'u'
                    'ö', 'Ö' -> 'o'
                    'ç', 'Ç' -> 'c'
                    else -> c.lowercaseChar()
                },
            )
        }
    }.lowercase(Locale.ROOT)
}
