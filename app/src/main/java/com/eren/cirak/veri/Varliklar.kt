package com.eren.cirak.veri

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// CIRAK_BRIEF bölüm 7. Şema değişirse sürüm artırılır ve Gocler.kt'ye migration eklenir.

@Entity(tableName = "paket")
data class PaketEntity(
    @PrimaryKey val id: String,
    val ad: String,
    val aciklama: String,
    val paketSurumu: Int,
    val yazar: String?,
    val karsilama: String?,
    val haftalikOdak: String?,
    /** İlk eklenme anı (epoch ms). Paket sırası buna göre belirlenir; güncellemede değişmez. */
    val eklenme: Long,
)

@Entity(tableName = "modul")
data class ModulEntity(
    @PrimaryKey val id: String,
    val ad: String,
    val renk: String,
    val simge: String?,
    val takimyildizAd: String?,
)

@Entity(tableName = "yildiz", primaryKeys = ["modulId", "gorevKey"])
data class YildizEntity(
    val modulId: String,
    val gorevKey: String,
    val x: Float,
    val y: Float,
)

@Entity(tableName = "cizgi", primaryKeys = ["modulId", "aKey", "bKey"])
data class CizgiEntity(
    val modulId: String,
    val aKey: String,
    val bKey: String,
)

@Entity(tableName = "gorev", indices = [Index("paketId"), Index("modulId")])
data class GorevEntity(
    /** "paket.id/gorev.id" */
    @PrimaryKey val key: String,
    val paketId: String,
    val modulId: String,
    val sira: Int,
    val baslik: String,
    val enerji: String,
    val sureDk: Int,
    val tur: String,
    val cihazJson: String,
    /** Önkoşullar tam anahtar olarak ("paket/gorev"). */
    val onkosulJson: String,
    val hedef: String,
    val uyari: String?,
    val adimlarJson: String,
    val ipuclariJson: String,
    val aciklama: String,
    /** Türe özel kontrol nesnesi; oynatıcıda türüne göre çözülür. */
    val kontrolJson: String,
    val kanitJson: String,
    val arsiv: Boolean,
)

@Entity(tableName = "ilerleme")
data class IlerlemeEntity(
    @PrimaryKey val gorevKey: String,
    /** "yarim" | "bitti" | "tekrar". Kayıt yoksa görev açık ya da kilitlidir. */
    val durum: String,
    val deneme: Int = 0,
    val acilanIpucu: Int = 0,
    val acilis: Long? = null,
    val bitis: Long? = null,
    val sureDk: Int? = null,
    val puan: Int? = null,
    val notMetni: String? = null,
    /** Yalnızca `saklanir: true` alanlar. */
    val girislerJson: String? = null,
    /** ISO tarih (yyyy-AA-gg). */
    val tekrarTarihi: String? = null,
    val tekrarSayisi: Int = 0,
    /** Son ipucunun açıldığı an; bir sonraki ipucu bundan 1 dakika sonra açılabilir. */
    val sonIpucuAcilis: Long? = null,
    /** Bu denemedeki yanlış cevap sayısı (soru türü). */
    val yanlisSayisi: Int = 0,
)

@Entity(tableName = "enerji_kaydi")
data class EnerjiKaydiEntity(
    /** ISO tarih (yyyy-AA-gg). */
    @PrimaryKey val tarih: String,
    val enerji: String,
)
