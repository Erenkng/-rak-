package com.eren.cirak.format

/**
 * Panodan ya da paylaşımdan gelen metinden paket JSON'unu çıkarır:
 * ``` / ```json / ```cirak kod çitlerini ve çitlerin dışındaki metni temizler,
 * ilk `{` ile son `}` arasını alır.
 */
object PaketMetniAyiklayici {
    private val citDeseni = Regex("```[A-Za-z0-9_+-]*[ \\t]*\\r?\\n(.*?)```", RegexOption.DOT_MATCHES_ALL)

    fun ayikla(metin: String): String {
        var s = metin.removePrefix("﻿")
        val citler = citDeseni.findAll(s).map { it.groupValues[1] }.filter { '{' in it }.toList()
        if (citler.isNotEmpty()) s = citler.maxBy { it.length }
        val bas = s.indexOf('{')
        val son = s.lastIndexOf('}')
        return if (bas >= 0 && son > bas) s.substring(bas, son + 1) else s.trim()
    }
}
