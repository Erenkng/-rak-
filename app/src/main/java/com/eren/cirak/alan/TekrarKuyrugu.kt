package com.eren.cirak.alan

import java.time.LocalDate

/** CIRAK_BRIEF 4.2: yanlış cevaplanan sorular ve geçilemeyen senaryolar 3, sonra 7 gün sonra tekrar önerilir. */
object TekrarKuyrugu {
    const val ILK_ARALIK_GUN = 3L
    const val SONRAKI_ARALIK_GUN = 7L

    /** @param tekrarSayisi Bu başarısızlık dahil toplam başarısızlık sayısı (1, 2, …). */
    fun sonrakiTarih(bugun: LocalDate, tekrarSayisi: Int): LocalDate =
        bugun.plusDays(if (tekrarSayisi <= 1) ILK_ARALIK_GUN else SONRAKI_ARALIK_GUN)
}
