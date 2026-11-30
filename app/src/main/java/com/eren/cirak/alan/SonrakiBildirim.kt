package com.eren.cirak.alan

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class BildirimAyari(
    val aksamAcik: Boolean = true,
    val aksamSaati: LocalTime = LocalTime.of(18, 30),
    val haftaSonuAcik: Boolean = true,
    val haftaSonuSaati: LocalTime = LocalTime.of(11, 0),
)

/** Hafta içi akşam, hafta sonu öğleden önce tek bildirim (CIRAK_BRIEF 4.1, 9). */
object SonrakiBildirim {
    /** Pencere uzunluğu: 18:30–18:40. */
    const val PENCERE_MS = 10 * 60 * 1000L

    fun haftaSonuMu(tarih: LocalDate): Boolean =
        tarih.dayOfWeek == DayOfWeek.SATURDAY || tarih.dayOfWeek == DayOfWeek.SUNDAY

    /** [simdi]'den kesinlikle sonraki ilk bildirim anı; hiçbir bildirim açık değilse null. */
    fun hesapla(simdi: ZonedDateTime, ayar: BildirimAyari): ZonedDateTime? {
        for (gun in 0L..7L) {
            val tarih = simdi.toLocalDate().plusDays(gun)
            val saat = if (haftaSonuMu(tarih)) {
                if (!ayar.haftaSonuAcik) continue
                ayar.haftaSonuSaati
            } else {
                if (!ayar.aksamAcik) continue
                ayar.aksamSaati
            }
            val an = ZonedDateTime.of(tarih, saat, simdi.zone)
            if (an.isAfter(simdi)) return an
        }
        return null
    }
}
