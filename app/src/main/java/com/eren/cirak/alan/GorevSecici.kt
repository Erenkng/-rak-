package com.eren.cirak.alan

import com.eren.cirak.format.Enerji
import java.time.LocalDate

/** Veritabanında saklanan ilerleme durumu. Kayıt yoksa görev [ACIK] sayılır. */
enum class IlerlemeDurumu(val kod: String) {
    ACIK("acik"),
    YARIM("yarim"),
    BITTI("bitti"),
    TEKRAR("tekrar");

    companion object {
        fun koddan(kod: String?): IlerlemeDurumu = entries.firstOrNull { it.kod == kod } ?: ACIK
    }
}

data class SecimAdayi(
    val key: String,
    val modulId: String,
    /** Paketin eklenme sırası (paket sırası). */
    val paketSirasi: Int,
    /** Görevin paket içindeki sırası. */
    val sira: Int,
    val enerji: Enerji,
    val sureDk: Int,
    val durum: IlerlemeDurumu,
    val tekrarTarihi: LocalDate?,
    val kilitli: Boolean,
)

sealed interface SecimSonucu {
    data class Secildi(val key: String, val tekrar: Boolean) : SecimSonucu

    /** Kalan görevler var ama hiçbiri bu enerjiye (ya da kalan süreye) uymuyor. */
    data object UygunYok : SecimSonucu

    data class HepsiBitti(val bekleyenTekrar: Int, val enYakinTekrar: LocalDate?) : SecimSonucu
}

/** CIRAK_BRIEF 4.1: akşam tek karar için görev seçme algoritması. */
object GorevSecici {

    /**
     * 1. Bugün tekrar zamanı gelmiş ve enerjiye uyan bir görev varsa o.
     * 2. Değilse kilidi açık, bitmemiş, enerjisi seçilene eşit görevler: önce yarım kalan modül, sonra paket sırası.
     * 3. Yoksa bir alt enerji seviyesi (enerjik → normal → yorgun).
     * 4. Hiç yoksa: tümü bitti (ya da yalnızca daha enerjik görevler kaldı).
     *
     * @param haric "Başka bir tane ver" için dışarıda bırakılacak görevler.
     * @param enFazlaSureDk Hafta sonu oturumunda kalan süre; bundan uzun görevler önerilmez.
     */
    fun sec(
        adaylar: List<SecimAdayi>,
        enerji: Enerji,
        bugun: LocalDate,
        haric: Set<String> = emptySet(),
        enFazlaSureDk: Int? = null,
    ): SecimSonucu {
        val gecerli = adaylar.filter { it.key !in haric }
        fun sureUyar(a: SecimAdayi) = enFazlaSureDk == null || a.sureDk <= enFazlaSureDk
        fun tekrarZamani(a: SecimAdayi) =
            a.durum == IlerlemeDurumu.TEKRAR && a.tekrarTarihi != null && !a.tekrarTarihi.isAfter(bugun)

        gecerli
            .filter { tekrarZamani(it) && it.enerji.seviye <= enerji.seviye && sureUyar(it) }
            .minWithOrNull(compareBy<SecimAdayi>({ it.tekrarTarihi }, { it.paketSirasi }, { it.sira }))
            ?.let { return SecimSonucu.Secildi(it.key, tekrar = true) }

        val yarimModuller = adaylar.groupBy { it.modulId }
            .filterValues { g -> g.any { it.durum == IlerlemeDurumu.BITTI } && g.any { it.durum != IlerlemeDurumu.BITTI } }
            .keys

        var seviye: Enerji? = enerji
        while (seviye != null) {
            val s = seviye
            gecerli
                .filter { !it.kilitli && it.durum.bitmemis && it.enerji == s && sureUyar(it) }
                .minWithOrNull(
                    compareBy<SecimAdayi>(
                        { if (it.durum == IlerlemeDurumu.YARIM) 0 else 1 },
                        { if (it.modulId in yarimModuller) 0 else 1 },
                        { it.paketSirasi },
                        { it.sira },
                    ),
                )
                ?.let { return SecimSonucu.Secildi(it.key, tekrar = false) }
            seviye = s.altSeviye
        }

        // Dışarıda bırakılan görev de "kalan" sayılır: o zaman cevap "hepsi bitti" değil "başka uygun yok"tur.
        val kalanVar = adaylar.any { it.durum.bitmemis || tekrarZamani(it) }
        if (kalanVar) return SecimSonucu.UygunYok
        val bekleyen = adaylar.filter { it.durum == IlerlemeDurumu.TEKRAR }
        return SecimSonucu.HepsiBitti(bekleyen.size, bekleyen.mapNotNull { it.tekrarTarihi }.minOrNull())
    }

    /**
     * Önkoşullardan biri bitmemişse görev kilitlidir. Arşivlenmiş ya da artık var olmayan önkoşullar
     * ve en az bir kez denenip tekrar kuyruğuna düşmüş görevler engel sayılmaz.
     */
    fun kilitliMi(onkosullar: List<String>, engelOlmayanlar: Set<String>, aktifGorevler: Set<String>): Boolean =
        onkosullar.any { it in aktifGorevler && it !in engelOlmayanlar }

    private val IlerlemeDurumu.bitmemis: Boolean
        get() = this == IlerlemeDurumu.ACIK || this == IlerlemeDurumu.YARIM
}
