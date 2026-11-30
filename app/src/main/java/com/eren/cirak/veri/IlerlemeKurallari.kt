package com.eren.cirak.veri

import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.TekrarKuyrugu
import java.time.LocalDate

enum class SoruSonucu { DOGRU, TEKRAR_DENE, YANLIS_BITTI }

/** İlerleme kaydının durum geçişleri (CIRAK_BRIEF 3.5, 4.2, 4.3). Saf fonksiyonlar. */
object IlerlemeKurallari {
    /** `.defter`'deki `sure_dk` 120 ile sınırlıdır. */
    const val EN_UZUN_SURE_DK = 120

    private val YARIM = IlerlemeDurumu.YARIM.kod
    private val BITTI = IlerlemeDurumu.BITTI.kod
    private val TEKRAR = IlerlemeDurumu.TEKRAR.kod

    /**
     * Görev açıldı. Tekrar kuyruğundaki bir görev açıldığında kuyruktan hemen çıkmaz;
     * yeni deneme döngüsü ilk cevapla başlar. Değişiklik yoksa null.
     */
    fun acildi(i: IlerlemeEntity?, key: String, simdi: Long): IlerlemeEntity? = when {
        i == null -> IlerlemeEntity(gorevKey = key, durum = YARIM, acilis = simdi)
        i.durum == TEKRAR -> i.copy(acilis = simdi)
        i.durum == YARIM && i.acilis == null -> i.copy(acilis = simdi)
        else -> null
    }

    fun ipucuAcildi(i: IlerlemeEntity, simdi: Long, ipucuSayisi: Int): IlerlemeEntity =
        if (i.acilanIpucu >= ipucuSayisi) i else i.copy(acilanIpucu = i.acilanIpucu + 1, sonIpucuAcilis = simdi)

    /** Geçersiz giriş gibi sonuçsuz bir deneme: ilk ipucunun kilidini açar. */
    fun denemeYapildi(i: IlerlemeEntity): IlerlemeEntity = i.copy(deneme = i.deneme + 1)

    /**
     * İlk yanlışta doğru cevap gösterilmez, 1. ipucu açılır. İkinci yanlışta görev tekrar kuyruğuna girer.
     * Puan: ilk denemede doğru 2, ikinci denemede doğru 1, yanlış 0.
     */
    fun soruCevaplandi(
        i: IlerlemeEntity,
        dogru: Boolean,
        simdi: Long,
        bugun: LocalDate,
        ipucuSayisi: Int,
    ): Pair<IlerlemeEntity, SoruSonucu> {
        val oncekiYanlis = if (i.durum == TEKRAR) 0 else i.yanlisSayisi
        val d = i.copy(deneme = i.deneme + 1)
        return when {
            dogru -> d.copy(
                durum = BITTI,
                puan = if (oncekiYanlis == 0) 2 else 1,
                bitis = simdi,
                sureDk = sure(i.acilis, simdi),
                tekrarTarihi = null,
                yanlisSayisi = oncekiYanlis,
            ) to SoruSonucu.DOGRU

            oncekiYanlis == 0 -> {
                val ipucuyla = if (ipucuSayisi > 0 && d.acilanIpucu == 0) d.copy(acilanIpucu = 1, sonIpucuAcilis = simdi) else d
                ipucuyla.copy(durum = YARIM, yanlisSayisi = 1, tekrarTarihi = null) to SoruSonucu.TEKRAR_DENE
            }

            else -> kuyruga(d, i.tekrarSayisi, simdi, bugun).copy(yanlisSayisi = 2, puan = 0) to SoruSonucu.YANLIS_BITTI
        }
    }

    /** Toplam puan geçme puanının altındaysa görev tekrar kuyruğuna girer. */
    fun senaryoBitti(i: IlerlemeEntity, puan: Int, gecmePuani: Int, simdi: Long, bugun: LocalDate): IlerlemeEntity {
        val d = i.copy(deneme = i.deneme + 1, puan = puan)
        return if (puan >= gecmePuani) {
            d.copy(durum = BITTI, bitis = simdi, sureDk = sure(i.acilis, simdi), tekrarTarihi = null)
        } else {
            kuyruga(d, i.tekrarSayisi, simdi, bugun)
        }
    }

    /** Uygulama, giriş ve keşif görevlerinin gönderilmesi. [girisler] yalnızca saklanan alanları içermeli. */
    fun tamamlandi(i: IlerlemeEntity, simdi: Long, not: String?, girisler: Map<String, String>?): IlerlemeEntity = i.copy(
        durum = BITTI,
        deneme = i.deneme + 1,
        bitis = simdi,
        sureDk = sure(i.acilis, simdi),
        notMetni = not?.trim()?.takeIf { it.isNotEmpty() },
        girislerJson = girisler?.takeIf { it.isNotEmpty() }?.let(::haritaJson),
        tekrarTarihi = null,
    )

    private fun kuyruga(d: IlerlemeEntity, oncekiTekrar: Int, simdi: Long, bugun: LocalDate): IlerlemeEntity {
        val sayi = oncekiTekrar + 1
        return d.copy(
            durum = TEKRAR,
            tekrarSayisi = sayi,
            tekrarTarihi = TekrarKuyrugu.sonrakiTarih(bugun, sayi).toString(),
            sureDk = sure(d.acilis, simdi),
            bitis = null,
        )
    }

    /** Açılıştan gönderime geçen dakika (yukarı yuvarlanır), 1–120 arası. */
    fun sure(acilis: Long?, simdi: Long): Int? {
        if (acilis == null) return null
        val dk = ((simdi - acilis).coerceAtLeast(0L) + 59_999L) / 60_000L
        return dk.toInt().coerceIn(1, EN_UZUN_SURE_DK)
    }
}
