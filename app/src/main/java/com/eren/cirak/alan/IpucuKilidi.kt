package com.eren.cirak.alan

/**
 * CIRAK_BRIEF 4.3 "Önce sen dene" kilidi.
 * İlk ipucu bir denemeden sonra ya da görev açıldıktan 3 dakika sonra; sonrakiler bir öncekinden
 * 1 dakika sonra açılabilir.
 */
object IpucuKilidi {
    const val ILK_BEKLEME_MS = 3 * 60 * 1000L
    const val ARA_BEKLEME_MS = 60 * 1000L

    sealed interface Durum {
        data object Acik : Durum
        data object Acilabilir : Durum
        data class Bekliyor(val kalanMs: Long) : Durum

        /** Önce bir önceki ipucu açılmalı. */
        data object Sirada : Durum
    }

    fun durum(
        indeks: Int,
        acilanSayisi: Int,
        acilis: Long?,
        denemeSayisi: Int,
        sonIpucuAn: Long?,
        simdi: Long,
    ): Durum {
        if (indeks < acilanSayisi) return Durum.Acik
        if (indeks > acilanSayisi) return Durum.Sirada
        val an = if (indeks == 0) {
            if (denemeSayisi > 0) return Durum.Acilabilir
            (acilis ?: simdi) + ILK_BEKLEME_MS
        } else {
            (sonIpucuAn ?: 0L) + ARA_BEKLEME_MS
        }
        return if (an <= simdi) Durum.Acilabilir else Durum.Bekliyor(an - simdi)
    }
}
