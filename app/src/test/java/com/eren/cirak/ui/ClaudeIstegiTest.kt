package com.eren.cirak.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.eren.cirak.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class ClaudeIstegiTest {
    @get:Rule
    val kural = createAndroidComposeRule<MainActivity>()

    private fun bekle(metin: String) = kural.waitUntilAtLeastOneExists(hasText(metin, substring = true), 15_000)

    @Test
    fun `claudedan yeni paket iste istemi kopyalar ve defteri paylasir`() {
        bekle("Şimdi değil")
        kural.onNodeWithText("Şimdi değil").performClick()
        bekle("Başlayalım")
        kural.onNodeWithText("Başlayalım").performClick()
        kural.onNodeWithText("Paketler").performClick()
        bekle("Ev Ağını Tanı")
        kural.onNodeWithText("Claude'dan yeni paket iste").performScrollTo().performClick()
        bekle("İstem panoya kopyalandı")

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pano = context.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString()
        assertTrue(pano.startsWith("Çırak uygulamamdaki ilerlemem aşağıda (.defter)."))
        assertTrue(pano.contains("FORMAT SPESİFİKASYONU:\n# .cirak paket formatı — sürüm 1"))
        assertTrue(pano.contains("\"format\": \"cirak-defter\""))
        assertTrue(pano.contains("\"id\": \"ag-temelleri-1/ag-01\""))
        assertTrue(!pano.contains("{SPEC}") && !pano.contains("{DEFTER}"))

        val secici = shadowOf(kural.activity).nextStartedActivity
        assertNotNull("Paylaşım sayfası açılmalı", secici)
        assertEquals(Intent.ACTION_CHOOSER, secici.action)
        val paylasim = secici.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, paylasim.action)
        assertEquals("application/json", paylasim.type)
        val uri = paylasim.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)!!
        assertEquals("com.eren.cirak.dosyalar", uri.authority)
        assertTrue(uri.lastPathSegment!!.endsWith(".defter"))
        val icerik = context.contentResolver.openInputStream(uri)!!.bufferedReader().readText()
        assertTrue(icerik.contains("\"toplam_gorev\": 15"))
    }
}
