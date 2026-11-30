package com.eren.cirak.format

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Paketlerde bilinmeyen alanlar yok sayılır (ileri uyumluluk). */
val CirakJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

enum class Enerji(val kod: String, val seviye: Int) {
    YORGUN("yorgun", 0),
    NORMAL("normal", 1),
    ENERJIK("enerjik", 2);

    /** Bir alt enerji seviyesi (enerjik → normal → yorgun). */
    val altSeviye: Enerji? get() = entries.firstOrNull { it.seviye == seviye - 1 }

    companion object {
        fun koddan(kod: String?): Enerji? = entries.firstOrNull { it.kod == kod }
    }
}

enum class GorevTuru(val kod: String) {
    UYGULAMA("uygulama"),
    SORU("soru"),
    GIRIS("giris"),
    KESIF("kesif"),
    SENARYO("senaryo");

    companion object {
        fun koddan(kod: String?): GorevTuru? = entries.firstOrNull { it.kod == kod }
    }
}

data class PaketBilgisi(
    val id: String,
    val ad: String,
    val aciklama: String,
    val paketSurumu: Int,
    val yazar: String? = null,
    val olusturulma: String? = null,
    val karsilama: String? = null,
    val haftalikOdak: String? = null,
)

data class Yildiz(val gorev: String, val x: Float, val y: Float)

data class Takimyildiz(
    /** Verilmezse null: daha önce yüklenmiş aynı modülün takımyıldız adı korunur. */
    val ad: String?,
    val yildizlar: List<Yildiz>,
    val cizgiler: List<Pair<String, String>>,
)

data class Modul(
    val id: String,
    val ad: String,
    val renk: String,
    val simge: String?,
    val takimyildiz: Takimyildiz?,
)

@Serializable
data class Kanit(
    val beceriler: List<String> = emptyList(),
    @SerialName("cv_satiri") val cvSatiri: String? = null,
    val hikaye: String? = null,
)

/** Türe özel `kontrol` nesneleri. Veritabanında JSON olarak saklanır, oynatıcıda türüne göre çözülür. */
sealed interface Kontrol

@Serializable
data class UygulamaKontrol(
    val liste: List<String>,
    @SerialName("not_istemi") val notIstemi: String? = null,
    @SerialName("not_zorunlu") val notZorunlu: Boolean = false,
) : Kontrol

@Serializable
data class SoruKontrol(
    val soru: String,
    val secenekler: List<String>,
    val dogru: List<Int>,
    val coklu: Boolean = false,
) : Kontrol

@Serializable
data class GirisAlani(
    val id: String,
    val etiket: String,
    val desen: String? = null,
    val ornek: String? = null,
    val saklanir: Boolean = true,
)

@Serializable
data class GirisKontrol(
    val alanlar: List<GirisAlani>,
    @SerialName("not_istemi") val notIstemi: String? = null,
) : Kontrol

@Serializable
data class KesifKontrol(
    @SerialName("not_istemi") val notIstemi: String,
    @SerialName("en_az_karakter") val enAzKarakter: Int = 1,
) : Kontrol

@Serializable
data class SenaryoSecenegi(
    val metin: String,
    val puan: Int = 0,
    @SerialName("geri_bildirim") val geriBildirim: String? = null,
    val sonraki: String? = null,
)

@Serializable
data class SenaryoDugumu(
    val id: String,
    val musteri: String,
    val secenekler: List<SenaryoSecenegi>,
)

@Serializable
data class SenaryoKontrol(
    val baslangic: String,
    @SerialName("gecme_puani") val gecmePuani: Int,
    val dugumler: List<SenaryoDugumu>,
) : Kontrol

data class Gorev(
    val id: String,
    val modul: String,
    val baslik: String,
    val enerji: Enerji,
    val sureDk: Int,
    val tur: GorevTuru,
    val cihaz: List<String>,
    val onkosul: List<String>,
    val hedef: String,
    val uyari: String?,
    val adimlar: List<String>,
    val ipuclari: List<String>,
    val aciklama: String,
    val kontrol: Kontrol,
    val kanit: Kanit,
)

data class Paket(
    val bilgi: PaketBilgisi,
    val moduller: List<Modul>,
    /** Yalnızca desteklenen türdeki görevler, paketteki sırayla. */
    val gorevler: List<Gorev>,
    /** Desteklenmeyen türü yüzünden atlanan görevlerin id'leri. */
    val atlananGorevler: List<String>,
)

/** `kontrol` nesnesini veritabanına yazılacak JSON'a çevirir. */
fun Kontrol.jsonMetni(): String = when (this) {
    is UygulamaKontrol -> CirakJson.encodeToString(UygulamaKontrol.serializer(), this)
    is SoruKontrol -> CirakJson.encodeToString(SoruKontrol.serializer(), this)
    is GirisKontrol -> CirakJson.encodeToString(GirisKontrol.serializer(), this)
    is KesifKontrol -> CirakJson.encodeToString(KesifKontrol.serializer(), this)
    is SenaryoKontrol -> CirakJson.encodeToString(SenaryoKontrol.serializer(), this)
}

/** Veritabanındaki `kontrolJson`'u görev türüne göre çözer. */
fun kontrolCoz(tur: GorevTuru, json: String): Kontrol = when (tur) {
    GorevTuru.UYGULAMA -> CirakJson.decodeFromString(UygulamaKontrol.serializer(), json)
    GorevTuru.SORU -> CirakJson.decodeFromString(SoruKontrol.serializer(), json)
    GorevTuru.GIRIS -> CirakJson.decodeFromString(GirisKontrol.serializer(), json)
    GorevTuru.KESIF -> CirakJson.decodeFromString(KesifKontrol.serializer(), json)
    GorevTuru.SENARYO -> CirakJson.decodeFromString(SenaryoKontrol.serializer(), json)
}

fun Kanit.jsonMetni(): String = CirakJson.encodeToString(Kanit.serializer(), this)

fun kanitCoz(json: String): Kanit = CirakJson.decodeFromString(Kanit.serializer(), json)
