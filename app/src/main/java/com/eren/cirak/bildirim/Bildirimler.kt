package com.eren.cirak.bildirim

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.eren.cirak.MainActivity
import com.eren.cirak.R
import com.eren.cirak.format.Enerji

object Bildirimler {
    const val KANAL_AKSAM = "aksam"
    const val BILDIRIM_ID = 1830
    const val EYLEM_ENERJI = "com.eren.cirak.ENERJI"
    const val EK_ENERJI = "enerji"

    fun kanalOlustur(context: Context) {
        val kanal = NotificationChannel(
            KANAL_AKSAM,
            context.getString(R.string.kanal_aksam_ad),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.kanal_aksam_aciklama) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(kanal)
    }

    fun izinVar(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** "Eve hoş geldin. Bugün nasılsın?" ve üç enerji düğmesi. Düğmeler doğrudan uygulamayı açar. */
    @SuppressLint("MissingPermission")
    fun goster(context: Context, haftaSonu: Boolean) {
        if (!izinVar(context)) return
        val bayraklar = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val ac = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            bayraklar,
        )

        fun eylem(enerji: Enerji, istekKodu: Int, etiket: Int) = NotificationCompat.Action.Builder(
            null,
            context.getString(etiket),
            PendingIntent.getActivity(
                context,
                istekKodu,
                Intent(context, MainActivity::class.java)
                    .setAction(EYLEM_ENERJI)
                    .putExtra(EK_ENERJI, enerji.kod)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                bayraklar,
            ),
        ).build()

        val bildirim = NotificationCompat.Builder(context, KANAL_AKSAM)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle(context.getString(if (haftaSonu) R.string.bildirim_hafta_sonu_baslik else R.string.bildirim_aksam_baslik))
            .setContentText(context.getString(if (haftaSonu) R.string.bildirim_hafta_sonu_metin else R.string.bildirim_aksam_metin))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(ac)
            .setAutoCancel(true)
            .addAction(eylem(Enerji.YORGUN, 1, R.string.enerji_yorgun))
            .addAction(eylem(Enerji.NORMAL, 2, R.string.enerji_normal))
            .addAction(eylem(Enerji.ENERJIK, 3, R.string.enerji_enerjik))
            .build()
        NotificationManagerCompat.from(context).notify(BILDIRIM_ID, bildirim)
    }

    fun kaldir(context: Context) = NotificationManagerCompat.from(context).cancel(BILDIRIM_ID)
}
