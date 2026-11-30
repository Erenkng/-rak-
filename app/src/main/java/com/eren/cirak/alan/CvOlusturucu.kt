package com.eren.cirak.alan

import java.text.Collator
import java.util.Locale

/** Biten bir görevin CV'ye katkısı. */
data class CvKaydi(val cvSatiri: String?, val beceriler: List<String>, val bitis: Long)

data class CvGrubu(val beceri: String, val satirlar: List<String>)

/**
 * CIRAK_BRIEF 4.4 "CV'm": bitmiş görevlerin `cv_satiri` değerleri tekilleştirilir ve `beceriler`
 * etiketine (ilk etikete) göre gruplanır.
 */
object CvOlusturucu {
    const val DIGER = "Diğer"
    private val TR = Locale.forLanguageTag("tr")

    /** Brief'teki gibi ASCII etiketler (ör. "ag-temelleri") için okunaklı Türkçe karşılıklar. */
    private val bilinenler = mapOf(
        "ag-temelleri" to "Ağ temelleri",
        "ag" to "Ağ",
        "android" to "Android",
        "windows" to "Windows",
        "komut-satiri" to "Komut satırı",
        "sorun-giderme" to "Sorun giderme",
        "musteri-iletisimi" to "Müşteri iletişimi",
        "destek-sureci" to "Destek süreci",
        "yazili-iletisim" to "Yazılı iletişim",
        "donanim" to "Donanım",
        "guvenlik" to "Güvenlik",
        "dns" to "DNS",
        "dhcp" to "DHCP",
        "modem" to "Modem",
        "yazici" to "Yazıcı",
        "e-posta" to "E-posta",
        "kullanici-hesaplari" to "Kullanıcı hesapları",
    )

    fun beceriAdi(etiket: String): String {
        val e = etiket.trim()
        bilinenler[e.lowercase(TR)]?.let { return it }
        if (' ' in e || '-' !in e) return e.replaceFirstChar { it.titlecase(TR) }
        return e.replace('-', ' ').replaceFirstChar { it.titlecase(TR) }
    }

    fun grupla(kayitlar: List<CvKaydi>): List<CvGrubu> {
        val gorulen = mutableSetOf<String>()
        val gruplar = linkedMapOf<String, MutableList<String>>()
        kayitlar.sortedBy { it.bitis }.forEach { k ->
            val satir = k.cvSatiri?.trim()?.removeSuffix(".")?.takeIf { it.isNotEmpty() } ?: return@forEach
            if (!gorulen.add(anahtar(satir))) return@forEach
            val beceri = k.beceriler.firstOrNull()?.let(::beceriAdi) ?: DIGER
            gruplar.getOrPut(beceri) { mutableListOf() } += satir
        }
        return gruplar.map { (beceri, satirlar) -> CvGrubu(beceri, satirlar) }
    }

    /** Tüm beceriler: önce kaç görevde geçtiğine, eşitlikte Türk alfabesine göre. */
    fun beceriler(kayitlar: List<CvKaydi>): List<String> {
        val harmanlayici = Collator.getInstance(TR)
        return kayitlar.flatMap { k -> k.beceriler.map(::beceriAdi).distinct() }
            .groupingBy { it }.eachCount()
            .entries.sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }.thenComparator { a, b -> harmanlayici.compare(a.key, b.key) },
            )
            .map { it.key }
    }

    /** Kopyalanabilir CV metni. */
    fun metin(gruplar: List<CvGrubu>, beceriler: List<String>, beceriBasligi: String): String = buildString {
        if (beceriler.isNotEmpty()) append(beceriBasligi).append(": ").append(beceriler.joinToString(", ")).append("\n\n")
        append(gruplar.joinToString("\n\n") { g -> g.beceri + "\n" + g.satirlar.joinToString("\n") { "• $it" } })
    }.trim()

    private fun anahtar(satir: String) = satir.lowercase(TR).replace(Regex("\\s+"), " ").trim()
}
