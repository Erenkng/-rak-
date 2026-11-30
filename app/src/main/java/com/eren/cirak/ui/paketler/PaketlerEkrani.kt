package com.eren.cirak.ui.paketler

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.Pano
import com.eren.cirak.ui.bilesen.ZenginMetin
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.modulRengi
import com.eren.cirak.veri.PaketEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PaketOzeti(val paket: PaketEntity, val biten: Int, val toplam: Int, val modulRenkleri: List<String>)

class PaketlerViewModel(private val k: Konteyner) : ViewModel() {
    val paketler: StateFlow<List<PaketOzeti>?> = combine(
        k.paketDeposu.paketler,
        k.gorevDeposu.durumlar,
        k.gorevDeposu.moduller,
    ) { paketler, durumlar, moduller ->
        paketler.map { p ->
            val gorevler = durumlar.filter { it.gorev.paketId == p.id }
            PaketOzeti(
                paket = p,
                biten = gorevler.count { it.bitti },
                toplam = gorevler.size,
                modulRenkleri = gorevler.map { it.gorev.modulId }.distinct().mapNotNull { moduller[it]?.renk },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _olaylar = Channel<Int?>(Channel.BUFFERED)

    /** null: içe aktarma ekranına git; aksi halde gösterilecek mesaj. */
    val olaylar = _olaylar.receiveAsFlow()

    fun iceAktar(metin: String?) = viewModelScope.launch {
        if (metin.isNullOrBlank()) {
            _olaylar.send(R.string.pano_bos)
        } else {
            k.bekleyenIceAktarma.value = metin
            _olaylar.send(null)
        }
    }

    fun dosyadanOku(context: Context, uri: Uri) = viewModelScope.launch {
        val metin = withContext(Dispatchers.IO) { DosyaOkuyucu.oku(context, uri) }
        if (metin == null) _olaylar.send(R.string.ice_aktar_okunamadi) else iceAktar(metin)
    }
}

object DosyaOkuyucu {
    private const val EN_FAZLA_BAYT = 4 * 1024 * 1024

    /** İçerik URI'sinden metni okur; uzantıya değil içeriğe bakılır (CIRAK_BRIEF 6). */
    fun oku(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { akis ->
            val baytlar = akis.readNBytes(EN_FAZLA_BAYT + 1)
            if (baytlar.size > EN_FAZLA_BAYT) null else String(baytlar, Charsets.UTF_8)
        }
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaketlerEkrani(
    ayarlaraGit: () -> Unit,
    iceAktarmayaGit: () -> Unit,
    ekButonlar: @Composable () -> Unit = {},
    vm: PaketlerViewModel = konteynerViewModel { PaketlerViewModel(it) },
) {
    val paketler by vm.paketler.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val dosyaSecici = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.dosyadanOku(context, uri)
    }
    LaunchedEffect(vm) {
        vm.olaylar.collect { mesaj -> if (mesaj == null) iceAktarmayaGit() else snackbar.showSnackbar(context.getString(mesaj)) }
    }
    PaketlerIcerik(
        paketler = paketler,
        snackbar = snackbar,
        ayarlaraGit = ayarlaraGit,
        onDosya = { dosyaSecici.launch(arrayOf("*/*")) },
        onPanodan = { vm.iceAktar(Pano.oku(context)) },
        ekButonlar = ekButonlar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaketlerIcerik(
    paketler: List<PaketOzeti>?,
    snackbar: SnackbarHostState,
    ayarlaraGit: () -> Unit,
    onDosya: () -> Unit,
    onPanodan: () -> Unit,
    ekButonlar: @Composable () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_paketler)) },
                actions = {
                    IconButton(onClick = ayarlaraGit) { Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.ayarlar)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = ic.calculateTopPadding() + 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Text(
                    stringResource(R.string.paketler_aciklama),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(paketler.orEmpty(), key = { it.paket.id }) { PaketKarti(it) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    ekButonlar()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onDosya,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.dosyadan_ekle))
                        }
                        FilledTonalButton(
                            onClick = onPanodan,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.panodan_ekle_kisa))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaketKarti(o: PaketOzeti) {
    val karanlik = CirakRenkleri.ek.karanlik
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CirakRenkleri.ek.yildiz, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(o.paket.ad, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.paket_surum, o.paket.paketSurumu),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ZenginMetin(o.paket.aciklama, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(
                progress = { if (o.toplam == 0) 0f else o.biten.toFloat() / o.toplam },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    o.modulRenkleri.forEach { ModulNoktasi(modulRengi(it, karanlik).vurgu) }
                }
                Text(stringResource(R.string.paket_ilerleme, o.biten, o.toplam), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun IkincilEylem(metin: String, simge: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Button(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(simge, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(metin)
    }
}

/** Bileşenlerin içinde coroutine başlatmak için küçük yardımcı. */
@Composable
fun rememberKapsam() = rememberCoroutineScope()
