package com.eren.cirak.veri

import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.format.CirakJson
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** `.defter` v1 (CIRAK_BRIEF bölüm 5): ilerlemeyi Claude'a taşıyan dışa aktarma. */
@Serializable
data class Defter(
    val format: String = "cirak-defter",
    val surum: Int = 1,
    val olusturulma: String,
    val paketler: List<DefterPaketi>,
    val ozet: DefterOzeti,
    val gorevler: List<DefterGorevi>,
    @SerialName("enerji_kayitlari") val enerjiKayitlari: List<DefterEnerjisi>,
)

@Serializable
data class DefterPaketi(val id: String, @SerialName("paket_surumu") val paketSurumu: Int)

@Serializable
data class DefterOzeti(
    @SerialName("biten_gorev") val bitenGorev: Int,
    @SerialName("toplam_gorev") val toplamGorev: Int,
    @SerialName("enerji_dagilimi") val enerjiDagilimi: Map<String, Int>,
    @SerialName("aktif_gun_son_14") val aktifGunSon14: Int,
)

/**
 * Brief'teki alanlara ek olarak `baslik`, `modul`, `tur` ve `enerji` de yazılır: Claude yeni bir sohbette
 * görev id'lerinden konuyu çıkaramaz. Fazladan alanlar ileri uyumluluk kuralıyla zararsızdır.
 */
@Serializable
data class DefterGorevi(
    val id: String,
    val baslik: String,
    val modul: String,
    val tur: String,
    val enerji: String,
    val durum: String,
    val deneme: Int,
    @SerialName("acilan_ipucu") val acilanIpucu: Int,
    @SerialName("sure_dk") val sureDk: Int?,
    val puan: Int?,
    val not: String?,
    val girisler: Map<String, String>?,
    val bitis: String?,
    @SerialName("tekrar_sayisi") val tekrarSayisi: Int,
)

@Serializable
data class DefterEnerjisi(val tarih: String, val enerji: String)

object DefterOlusturucu {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json(CirakJson) {
        prettyPrint = true
        prettyPrintIndent = "  "
        explicitNulls = true
    }
    private val ZAMAN: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun olustur(
        paketler: List<PaketEntity>,
        durumlar: List<GorevDurumu>,
        enerjiKayitlari: List<EnerjiKaydiEntity>,
        simdi: ZonedDateTime,
    ): Defter {
        val bolge = simdi.zone
        val bugun = simdi.toLocalDate()
        val gorevler = durumlar.map { d -> gorevi(d, bolge) }
        val aktifGunler = buildSet {
            enerjiKayitlari.forEach { runCatching { add(LocalDate.parse(it.tarih)) } }
            durumlar.mapNotNull { it.ilerleme?.bitis }.forEach { add(Instant.ofEpochMilli(it).atZone(bolge).toLocalDate()) }
        }.count { !it.isAfter(bugun) && ChronoUnit.DAYS.between(it, bugun) < 14 }
        return Defter(
            olusturulma = simdi.truncatedTo(ChronoUnit.SECONDS).format(ZAMAN),
            paketler = paketler.map { DefterPaketi(it.id, it.paketSurumu) },
            ozet = DefterOzeti(
                bitenGorev = durumlar.count { it.bitti },
                toplamGorev = durumlar.size,
                enerjiDagilimi = listOf("yorgun", "normal", "enerjik").associateWith { e -> enerjiKayitlari.count { it.enerji == e } },
                aktifGunSon14 = aktifGunler,
            ),
            gorevler = gorevler,
            enerjiKayitlari = enerjiKayitlari.sortedBy { it.tarih }.map { DefterEnerjisi(it.tarih, it.enerji) },
        )
    }

    fun json(defter: Defter): String = json.encodeToString(Defter.serializer(), defter)

    private fun gorevi(d: GorevDurumu, bolge: ZoneId): DefterGorevi {
        val i = d.ilerleme
        val durum = when {
            i == null -> if (d.kilitli) "kilitli" else "acik"
            else -> IlerlemeDurumu.koddan(i.durum).kod
        }
        return DefterGorevi(
            id = d.gorev.key,
            baslik = d.gorev.baslik,
            modul = d.gorev.modulId,
            tur = d.gorev.tur,
            enerji = d.gorev.enerji,
            durum = durum,
            deneme = i?.deneme ?: 0,
            acilanIpucu = i?.acilanIpucu ?: 0,
            sureDk = i?.sureDk,
            puan = i?.puan,
            not = i?.notMetni,
            // Yalnızca saklanan alanlar veritabanında; saklanmayanlar buraya hiç ulaşmaz.
            girisler = i?.girislerJson?.let(::haritaCoz)?.takeIf { it.isNotEmpty() },
            bitis = i?.bitis?.let { Instant.ofEpochMilli(it).atZone(bolge).truncatedTo(ChronoUnit.SECONDS).format(ZAMAN) },
            tekrarSayisi = i?.tekrarSayisi ?: 0,
        )
    }
}
