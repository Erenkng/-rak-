package com.eren.cirak.ui

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.eren.cirak.MainActivity
import com.eren.cirak.bildirim.Bildirimler
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Uygulamayı gerçekten başlatıp uçtan uca kullanır (JVM'de, Robolectric ile). */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class UygulamaAkisiTest {
    @get:Rule
    val kural = createAndroidComposeRule<MainActivity>()

    private fun bekle(metin: String) = kural.waitUntilAtLeastOneExists(hasText(metin, substring = true), 15_000)

    @Test
    fun `ilk acilistan gorevi bitirip deftere kadar`() {
        bekle("Her akşam tek bir soru")
        kural.onNodeWithText("Şimdi değil").performClick()

        // İlk paketin karşılama mesajı bir kez gösterilir.
        bekle("Başlayalım")
        kural.onNodeWithText("Başlayalım").performClick()

        bekle("Bugün nasılsın?")
        kural.onNodeWithText("Yorgun").performClick()

        // Liste yok, seçim yok: doğrudan tek görev açılır.
        bekle("Telefonunun IP adresini bul")
        kural.onNodeWithText("Telefonunun IP adresi").performScrollTo().performTextInput("192.168.1.35")
        bekle("Biçim doğru görünüyor")
        kural.onNodeWithText("Gönder").performScrollTo().performClick()
        bekle("Neden böyle?")
        bekle("Defterine eklendi")

        kural.onNodeWithText("Bugüne dön").performScrollTo().performClick()
        bekle("Bugünkü görevin tamam")

        kural.onNodeWithText("Defter").performClick()
        bekle("ev ağındaki IP adresini (192.168.1.35) buldum")
    }
}

@RunWith(RobolectricTestRunner::class)
class BildirimDugmesiTest {
    @get:Rule
    val kural = createEmptyComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `bildirimdeki normal dugmesi dogrudan tek gorev acar`() {
        val niyet = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .setAction(Bildirimler.EYLEM_ENERJI)
            .putExtra(Bildirimler.EK_ENERJI, "normal")
        // Senaryo burada kapatılmaz: Robolectric test sonunda temizler (use{} yanlış iş parçacığından kapatıyor).
        ActivityScenario.launch<MainActivity>(niyet)
        kural.waitUntilAtLeastOneExists(hasText("Şimdi değil"), 15_000)
        kural.onNodeWithText("Şimdi değil").performClick()
        // İlk paketin ilk "normal" görevi doğrudan açılır.
        kural.waitUntilAtLeastOneExists(hasText("Bilgisayarında ipconfig çalıştır"), 15_000)
        kural.onNodeWithText("Hedef").assertExists()
    }
}
