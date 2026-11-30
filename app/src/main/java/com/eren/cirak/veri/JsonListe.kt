package com.eren.cirak.veri

import com.eren.cirak.format.CirakJson
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

private val listeSerilestirici = ListSerializer(String.serializer())
private val haritaSerilestirici = MapSerializer(String.serializer(), String.serializer())

fun listeJson(liste: List<String>): String = CirakJson.encodeToString(listeSerilestirici, liste)

fun listeCoz(json: String?): List<String> =
    if (json.isNullOrBlank()) emptyList() else runCatching { CirakJson.decodeFromString(listeSerilestirici, json) }.getOrDefault(emptyList())

fun haritaJson(harita: Map<String, String>): String = CirakJson.encodeToString(haritaSerilestirici, harita)

fun haritaCoz(json: String?): Map<String, String> =
    if (json.isNullOrBlank()) emptyMap() else runCatching { CirakJson.decodeFromString(haritaSerilestirici, json) }.getOrDefault(emptyMap())
