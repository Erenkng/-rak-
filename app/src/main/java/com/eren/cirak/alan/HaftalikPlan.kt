package com.eren.cirak.alan

import com.eren.cirak.format.Enerji
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class PlanAdayi(
    val key: String,
    val modulId: String,
    val paketSirasi: Int,
    val sira: Int,
    val enerji: Enerji,
    val sureDk: Int,
    val durum: IlerlemeDurumu,
    val tekrarTarihi: LocalDate?,
    /** Önkoşulların tam anahtarları. */
    val onkosul: List<String>,
    /** Bitmiş ya da bir kez denenip tekrar kuyruğuna düşmüş: sonrakilerin kilidini açar. */
    val engelDegil: Boolean,
)

/**
 * CIRAK_BRIEF Faz 3: haftalık sayfanın "haftanın 5 önerilen görevi".
 * Akşam seçim algoritmasının (4.1) önceliklerini enerjiden bağımsız uygular ve önerilen görevleri
 * yapılmış sayarak devam eder; böylece ag-02'den sonra kilidi açılan ag-03 de aynı haftaya girebilir.
 */
object HaftalikPlan {
    const val ADET = 5

    fun haftaBasi(tarih: LocalDate): LocalDate = tarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun oner(adaylar: List<PlanAdayi>, bugun: LocalDate, adet: Int = ADET): List<String> {
        val haftaSonu = haftaBasi(bugun).plusDays(6)
        val aktif = adaylar.map { it.key }.toSet()
        val engelDegil = adaylar.filter { it.engelDegil }.map { it.key }.toMutableSet()
        val secilen = mutableListOf<String>()
        val yarimModuller = adaylar.groupBy { it.modulId }
            .filterValues { g -> g.any { it.durum == IlerlemeDurumu.BITTI } && g.any { it.durum != IlerlemeDurumu.BITTI } }
            .keys

        while (secilen.size < adet) {
            val kalan = adaylar.filter { it.key !in secilen }
            // 1. Bu hafta içinde tekrar zamanı gelen görevler, tarih sırasıyla.
            val tekrar = kalan
                .filter { it.durum == IlerlemeDurumu.TEKRAR && it.tekrarTarihi != null && !it.tekrarTarihi.isAfter(haftaSonu) }
                .minWithOrNull(compareBy<PlanAdayi>({ it.tekrarTarihi }, { it.paketSirasi }, { it.sira }))
            val sonraki = tekrar ?: kalan
                .filter { (it.durum == IlerlemeDurumu.ACIK || it.durum == IlerlemeDurumu.YARIM) && !kilitli(it, engelDegil, aktif) }
                .minWithOrNull(
                    compareBy<PlanAdayi>(
                        { if (it.durum == IlerlemeDurumu.YARIM) 0 else 1 },
                        { if (it.modulId in yarimModuller) 0 else 1 },
                        { it.paketSirasi },
                        { it.sira },
                    ),
                )
                ?: break
            secilen += sonraki.key
            engelDegil += sonraki.key
        }
        return secilen
    }

    private fun kilitli(a: PlanAdayi, engelDegil: Set<String>, aktif: Set<String>) =
        GorevSecici.kilitliMi(a.onkosul, engelDegil, aktif)
}
