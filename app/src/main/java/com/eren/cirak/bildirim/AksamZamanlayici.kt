package com.eren.cirak.bildirim

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.eren.cirak.alan.SonrakiBildirim
import com.eren.cirak.veri.Ayarlar
import java.time.ZonedDateTime

/**
 * Akşam bildirimini AlarmManager.setWindow ile 10 dakikalık bir pencereye kurar (18:30–18:40).
 * Tam zamanlı alarm izni gerekmez (CIRAK_BRIEF 9).
 */
class AksamZamanlayici(private val context: Context, private val ayarlar: Ayarlar) {

    suspend fun yenidenZamanla(): ZonedDateTime? {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val istek = alarmIstegi()
        val sonraki = SonrakiBildirim.hesapla(ZonedDateTime.now(), ayarlar.oku().bildirim)
        if (sonraki == null) {
            alarm.cancel(istek)
            return null
        }
        alarm.setWindow(AlarmManager.RTC_WAKEUP, sonraki.toInstant().toEpochMilli(), SonrakiBildirim.PENCERE_MS, istek)
        return sonraki
    }

    private fun alarmIstegi(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, AksamAlarmAlicisi::class.java).setAction(EYLEM_ALARM),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val EYLEM_ALARM = "com.eren.cirak.AKSAM_ALARMI"
    }
}
