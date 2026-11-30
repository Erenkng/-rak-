package com.eren.cirak.bildirim

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.eren.cirak.alan.SonrakiBildirim
import com.eren.cirak.konteyner
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Alarm çalınca bildirimi gösterir ve bir sonrakini kurar. */
class AksamAlarmAlicisi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bekle = goAsync()
        val k = context.konteyner
        k.kapsam.launch {
            try {
                val bugun = LocalDate.now()
                // Bugün enerji zaten seçildiyse (uygulama kendiliğinden açıldıysa) rahatsız etme.
                if (!k.gorevDeposu.bugunEnerjiVarMi(bugun)) {
                    Bildirimler.goster(context, SonrakiBildirim.haftaSonuMu(bugun))
                }
                k.zamanlayici.yenidenZamanla()
            } finally {
                bekle.finish()
            }
        }
    }
}

/** Açılışta, saat ya da saat dilimi değişince ve uygulama güncellenince alarmı yeniden kurar. */
class YenidenZamanlaAlicisi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bekle = goAsync()
        val k = context.konteyner
        k.kapsam.launch {
            try {
                k.zamanlayici.yenidenZamanla()
            } finally {
                bekle.finish()
            }
        }
    }
}
