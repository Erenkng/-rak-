package com.eren.cirak.alan

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * `kanit.hikaye` şablonunu doldurur: {tarih}, {not}, {giris.<alan>}, {puan}.
 * Not boşsa {not} içeren ifade atlanır. Saklanmayan alanlar "(gizli)" yazılır.
 * Bilinmeyen değişkenler olduğu gibi bırakılır.
 */
object HikayeSablonu {
    const val GIZLI = "(gizli)"
    private val TARIH_BICIMI: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val DEGISKEN = Regex("\\{([^{}\\s]+)\\}")
    private const val NOT = "{not}"

    fun uret(
        sablon: String,
        tarih: LocalDate,
        not: String?,
        girisler: Map<String, String> = emptyMap(),
        gizliAlanlar: Set<String> = emptySet(),
        puan: Int? = null,
    ): String {
        var s = sablon.replace("\\n", "\n")
        val notMetni = not?.trim().orEmpty()
        if (notMetni.isEmpty()) s = notIfadesiniKaldir(s)
        s = DEGISKEN.replace(s) { m ->
            val ad = m.groupValues[1]
            when {
                ad == "tarih" -> tarih.format(TARIH_BICIMI)
                ad == "not" -> notMetni
                ad == "puan" -> puan?.toString().orEmpty()
                ad.startsWith("giris.") -> {
                    val alan = ad.removePrefix("giris.")
                    girisler[alan] ?: if (alan in gizliAlanlar) GIZLI else m.value
                }
                else -> m.value
            }
        }
        return duzelt(s)
    }

    /** {not} geçen cümleyi (önceki . ! ? ya da satır sonundan sonraki cümle sonuna kadar) siler. */
    private fun notIfadesiniKaldir(sablon: String): String {
        var s = sablon
        while (true) {
            val i = s.indexOf(NOT)
            if (i < 0) return s
            var bas = i
            while (bas > 0 && s[bas - 1] !in ".!?\n") bas--
            var son = i + NOT.length
            while (son < s.length && s[son] !in ".!?\n") son++
            if (son < s.length && s[son] in ".!?") son++
            s = s.removeRange(bas, son)
        }
    }

    private fun duzelt(s: String): String =
        s.lines()
            .joinToString("\n") { satir -> satir.replace(Regex(" {2,}"), " ").replace(Regex(" +([.,!?:;)])"), "$1").trimEnd() }
            .trim()
}
