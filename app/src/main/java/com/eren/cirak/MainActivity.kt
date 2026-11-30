package com.eren.cirak

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.eren.cirak.bildirim.Bildirimler
import com.eren.cirak.format.Enerji
import com.eren.cirak.ui.CirakKoku
import com.eren.cirak.ui.GelenIstek
import com.eren.cirak.ui.paketler.DosyaOkuyucu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val gelen = MutableStateFlow<GelenIstek?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) isle(intent)
        setContent {
            CirakKoku(konteyner = konteyner, gelen = gelen, gelenIslendi = { gelen.value = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isle(intent)
    }

    private fun isle(intent: Intent?) {
        when (intent?.action) {
            Bildirimler.EYLEM_ENERJI -> {
                Bildirimler.kaldir(this)
                Enerji.koddan(intent.getStringExtra(Bildirimler.EK_ENERJI))?.let {
                    gelen.value = GelenIstek.EnerjiSecildi(it, System.nanoTime())
                }
                // Bildirime dokunulunca bir sonraki gün yeniden zamanlanır.
                lifecycleScope.launch { konteyner.zamanlayici.yenidenZamanla() }
            }
            Intent.ACTION_SEND -> {
                val akis = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val metin = intent.getStringExtra(Intent.EXTRA_TEXT)
                when {
                    akis != null -> uridenOku(akis)
                    !metin.isNullOrBlank() -> iceAktar(metin)
                }
            }
            Intent.ACTION_VIEW -> intent.data?.let(::uridenOku)
        }
    }

    private fun uridenOku(uri: Uri) {
        lifecycleScope.launch {
            val metin = withContext(Dispatchers.IO) { DosyaOkuyucu.oku(this@MainActivity, uri) }
            if (metin == null) gelen.value = GelenIstek.OkumaHatasi else iceAktar(metin)
        }
    }

    private fun iceAktar(metin: String) {
        konteyner.bekleyenIceAktarma.value = metin
        gelen.value = GelenIstek.IceAktar(System.nanoTime())
    }
}
