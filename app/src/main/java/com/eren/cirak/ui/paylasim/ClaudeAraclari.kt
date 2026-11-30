package com.eren.cirak.ui.paylasim

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.konteyner
import com.eren.cirak.ui.bilesen.Pano
import com.eren.cirak.veri.DefterOlusturucu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime

/** CIRAK_BRIEF 5 ve 5.1: `.defter` dışa aktarma ve "Claude'dan yeni paket iste". */
object ClaudeAraclari {
    const val YETKI_EKI = ".dosyalar"

    suspend fun defterJson(k: Konteyner): String {
        val paketler = k.paketDeposu.paketler.first()
        val durumlar = k.gorevDeposu.durumlar.first()
        val enerji = k.gorevDeposu.enerjiKayitlari.first()
        return DefterOlusturucu.json(DefterOlusturucu.olustur(paketler, durumlar, enerji, ZonedDateTime.now()))
    }

    /** Brief 5.1'deki istem: {SPEC} yerine format spesifikasyonu, {DEFTER} yerine defter JSON'u. */
    fun istem(context: Context, defter: String): String {
        val spec = context.assets.open(Konteyner.FORMAT_SPESIFIKASYONU).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return context.getString(R.string.claude_istem).replace("{SPEC}", spec.trim()).replace("{DEFTER}", defter)
    }

    fun dosyaAdi(context: Context): String = context.getString(R.string.defter_dosya_adi, LocalDate.now().toString())

    /** Paylaşım için önbellekte geçici dosya; FileProvider ile okunur. */
    fun paylasimDosyasi(context: Context, defter: String): Uri {
        val dizin = File(context.cacheDir, "paylasim").apply { mkdirs() }
        dizin.listFiles()?.forEach { it.delete() }
        val dosya = File(dizin, dosyaAdi(context)).apply { writeText(defter, Charsets.UTF_8) }
        return FileProvider.getUriForFile(context, context.packageName + YETKI_EKI, dosya)
    }

    fun paylas(context: Context, uri: Uri) {
        val niyet = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(uri.lastPathSegment, uri) }
        context.startActivity(Intent.createChooser(niyet, context.getString(R.string.claude_paylas_baslik)))
    }
}

/**
 * "Claude'dan yeni paket iste": istemi (spesifikasyon + defter) panoya kopyalar ve `.defter`
 * dosyasını paylaşım sayfasıyla paylaşır. Kullanıcı Claude'a hem dosyayı ekler hem istemi yapıştırır.
 */
@Composable
fun rememberClaudeIstegi(mesaj: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    return remember(context) {
        {
            kapsam.launch {
                val k = context.konteyner
                val defter = withContext(Dispatchers.Default) { ClaudeAraclari.defterJson(k) }
                val istem = withContext(Dispatchers.IO) { ClaudeAraclari.istem(context, defter) }
                Pano.yaz(context, "Çırak", istem)
                mesaj(context.getString(R.string.claude_istem_kopyalandi))
                val uri = withContext(Dispatchers.IO) { ClaudeAraclari.paylasimDosyasi(context, defter) }
                ClaudeAraclari.paylas(context, uri)
            }
        }
    }
}

/** "Defteri dışa aktar": kullanıcının seçtiği yere `.defter` dosyası kaydeder. */
@Composable
fun rememberDefterKaydetme(mesaj: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val kaydedici = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            val tamam = withContext(Dispatchers.IO) {
                runCatching {
                    val defter = ClaudeAraclari.defterJson(context.konteyner)
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(defter.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
            }
            mesaj(context.getString(if (tamam) R.string.defter_kaydedildi else R.string.defter_kaydedilemedi))
        }
    }
    return remember(kaydedici) { { kaydedici.launch(ClaudeAraclari.dosyaAdi(context)) } }
}

/** Ayarlar'daki "Defter ve Claude" bölümü. */
@Composable
fun DefterVeClaudeBolumu(mesaj: (String) -> Unit, haftalikSayfa: () -> Unit, baslik: @Composable () -> Unit) {
    val claudeIstegi = rememberClaudeIstegi(mesaj)
    val kaydet = rememberDefterKaydetme(mesaj)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        baslik()
        EylemSatiri(Icons.Outlined.AutoAwesome, R.string.yeni_paket_iste, R.string.ayarlar_yeni_paket_alt, claudeIstegi)
        EylemSatiri(Icons.Outlined.SaveAlt, R.string.ayarlar_defter_disa, R.string.ayarlar_defter_disa_alt, kaydet)
        EylemSatiri(Icons.Outlined.Print, R.string.ayarlar_haftalik_sayfa, R.string.ayarlar_haftalik_sayfa_alt, haftalikSayfa)
    }
}

@Composable
fun EylemSatiri(simge: ImageVector, baslik: Int, alt: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(simge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(androidx.compose.ui.res.stringResource(baslik), style = MaterialTheme.typography.bodyLarge)
                Text(androidx.compose.ui.res.stringResource(alt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
