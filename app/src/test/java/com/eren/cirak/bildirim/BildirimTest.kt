package com.eren.cirak.bildirim

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eren.cirak.MainActivity
import com.eren.cirak.konteyner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class BildirimTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `aksam alarmi on dakikalik pencereyle kurulur`() = runBlocking {
        val sonraki = context.konteyner.zamanlayici.yenidenZamanla()
        assertNotNull(sonraki)
        val alarm = shadowOf(context.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm()
        assertNotNull("Alarm kurulmalı", alarm)
        assertEquals(sonraki!!.toInstant().toEpochMilli(), alarm!!.triggerAtMs)
        assertEquals(10 * 60 * 1000L, alarm.windowLengthMs)
        assertTrue(sonraki.minute == 30 || sonraki.minute == 0)
    }

    @Test
    fun `bildirim uc enerji dugmesiyle gelir`() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Bildirimler.goster(context, haftaSonu = false)
        val nm = shadowOf(context.getSystemService(NotificationManager::class.java))
        val bildirim = nm.allNotifications.single()
        assertEquals("Eve hoş geldin. Bugün nasılsın?", bildirim.extras.getString("android.title"))
        assertEquals(listOf("Yorgun", "Normal", "Enerjik"), bildirim.actions.map { it.title.toString() })
        val niyetler = bildirim.actions.map { shadowOf(it.actionIntent).savedIntent }
        assertTrue(niyetler.all { it.action == Bildirimler.EYLEM_ENERJI && it.component?.className == MainActivity::class.java.name })
        assertEquals(listOf("yorgun", "normal", "enerjik"), niyetler.map { it.getStringExtra(Bildirimler.EK_ENERJI) })
    }
}
