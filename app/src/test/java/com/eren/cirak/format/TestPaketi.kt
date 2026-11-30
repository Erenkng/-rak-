package com.eren.cirak.format

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Testler için geçerli, beş görev türünü de içeren küçük bir paket ve yol ile değiştirme yardımcısı. */
object TestPaketi {
    val temel = """
    {
      "format": "cirak",
      "surum": 1,
      "paket": { "id": "test-paketi", "ad": "Test", "aciklama": "Deneme paketi", "paket_surumu": 1 },
      "moduller": [
        { "id": "ag", "ad": "Ağ", "renk": "#5B8CFF", "simge": "router",
          "takimyildiz": { "ad": "Kuşak",
            "yildizlar": [ { "gorev": "g-uygulama", "x": 0.1, "y": 0.2 }, { "gorev": "g-soru", "x": 0.5, "y": 0.5 } ],
            "cizgiler": [ ["g-uygulama", "g-soru"] ] } }
      ],
      "gorevler": [
        { "id": "g-uygulama", "modul": "ag", "baslik": "U", "enerji": "yorgun", "sure_dk": 5, "tur": "uygulama",
          "hedef": "h", "kontrol": { "liste": ["a", "b"] } },
        { "id": "g-soru", "modul": "ag", "baslik": "S", "enerji": "normal", "sure_dk": 5, "tur": "soru",
          "onkosul": ["g-uygulama"], "hedef": "h",
          "kontrol": { "soru": "?", "secenekler": ["a", "b", "c", "d"], "dogru": [1] } },
        { "id": "g-giris", "modul": "ag", "baslik": "G", "enerji": "normal", "sure_dk": 10, "tur": "giris", "hedef": "h",
          "kontrol": { "alanlar": [ { "id": "ip", "etiket": "IP", "desen": "^\\d+$", "ornek": "12" } ] },
          "kanit": { "beceriler": ["Ağ temelleri"], "cv_satiri": "IP bulma", "hikaye": "{tarih} {giris.ip} {not}" } },
        { "id": "g-kesif", "modul": "ag", "baslik": "K", "enerji": "enerjik", "sure_dk": 20, "tur": "kesif", "hedef": "h",
          "kontrol": { "not_istemi": "?", "en_az_karakter": 10 } },
        { "id": "g-senaryo", "modul": "ag", "baslik": "Sn", "enerji": "normal", "sure_dk": 10, "tur": "senaryo", "hedef": "h",
          "kontrol": { "baslangic": "d1", "gecme_puani": 2, "dugumler": [
            { "id": "d1", "musteri": "m", "secenekler": [
              { "metin": "iyi", "puan": 2, "sonraki": "d2" },
              { "metin": "kötü", "puan": 0, "sonraki": null } ] },
            { "id": "d2", "musteri": "m2", "secenekler": [ { "metin": "son", "puan": 1 } ] }
          ] } }
      ]
    }
    """.trimIndent()

    /** Silinecek alanlar için işaret. */
    object SIL

    /** Örn. `degistir("gorevler[2].kontrol.alanlar[0].desen" to "([a-z")`. Değer JSON metni de olabilir: `json("[1,2]")`. */
    fun degistir(vararg degisiklikler: Pair<String, Any?>): String {
        val kok = degistirilebilir(CirakJson.parseToJsonElement(temel))
        for ((yol, deger) in degisiklikler) ayarla(kok, yol, deger)
        return jsonla(kok).toString()
    }

    class Ham(val json: String)

    fun json(metin: String) = Ham(metin)

    private fun degistirilebilir(e: JsonElement): Any? = when (e) {
        is JsonObject -> LinkedHashMap<String, Any?>().apply { e.forEach { (k, v) -> put(k, degistirilebilir(v)) } }
        is JsonArray -> ArrayList<Any?>().apply { e.forEach { add(degistirilebilir(it)) } }
        else -> e
    }

    private fun jsonla(d: Any?): JsonElement = when (d) {
        null -> JsonNull
        is JsonElement -> d
        is Ham -> CirakJson.parseToJsonElement(d.json)
        is Map<*, *> -> JsonObject(d.entries.associate { (k, v) -> k as String to jsonla(v) })
        is List<*> -> JsonArray(d.map { jsonla(it) })
        is String -> JsonPrimitive(d)
        is Number -> JsonPrimitive(d)
        is Boolean -> JsonPrimitive(d)
        else -> error("desteklenmeyen değer: $d")
    }

    @Suppress("UNCHECKED_CAST")
    private fun ayarla(kok: Any?, yol: String, deger: Any?) {
        val parcalar = Regex("[^.\\[\\]]+|\\[\\d+]").findAll(yol).map { it.value }.toList()
        var dugum = kok
        for (p in parcalar.dropLast(1)) {
            dugum = if (p.startsWith("[")) (dugum as List<Any?>)[p.trim('[', ']').toInt()] else (dugum as Map<String, Any?>)[p]
        }
        val son = parcalar.last()
        if (son.startsWith("[")) {
            val liste = dugum as MutableList<Any?>
            val i = son.trim('[', ']').toInt()
            when {
                deger === SIL -> liste.removeAt(i)
                i == liste.size -> liste.add(deger)
                else -> liste[i] = deger
            }
        } else {
            val harita = dugum as MutableMap<String, Any?>
            if (deger === SIL) harita.remove(son) else harita[son] = deger
        }
    }
}
