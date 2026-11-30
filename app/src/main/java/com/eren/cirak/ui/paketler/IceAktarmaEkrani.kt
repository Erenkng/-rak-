package com.eren.cirak.ui.paketler

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.format.Sorun
import com.eren.cirak.ui.bilesen.KucukCip
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.Pano
import com.eren.cirak.ui.bilesen.ZenginMetin
import com.eren.cirak.ui.bilesen.simgeVektoru
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.modulRengi
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.Onizleme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface IceAktarmaDurumu {
    data object Okunuyor : IceAktarmaDurumu
    data object Bos : IceAktarmaDurumu
    data class Hazir(val onizleme: Onizleme) : IceAktarmaDurumu
}

class IceAktarmaViewModel(private val k: Konteyner) : ViewModel() {
    private val _durum = MutableStateFlow<IceAktarmaDurumu>(
        if (k.bekleyenIceAktarma.value == null) IceAktarmaDurumu.Bos else IceAktarmaDurumu.Okunuyor,
    )
    val durum: StateFlow<IceAktarmaDurumu> = _durum.asStateFlow()

    private val _eklendi = Channel<String>(Channel.BUFFERED)
    val eklendi = _eklendi.receiveAsFlow()

    init {
        // Ekran açıkken yeni bir paket paylaşılırsa önizleme yenilenir.
        viewModelScope.launch {
            k.bekleyenIceAktarma.filterNotNull().collectLatest { metin ->
                _durum.value = IceAktarmaDurumu.Okunuyor
                _durum.value = IceAktarmaDurumu.Hazir(k.paketDeposu.onizle(metin))
            }
        }
    }

    fun ekle() = viewModelScope.launch {
        val o = (_durum.value as? IceAktarmaDurumu.Hazir)?.onizleme as? Onizleme.Hazir ?: return@launch
        if (k.paketDeposu.uygula(o.plan)) {
            if (o.plan.paket.karsilama != null) k.ayarlar.karsilamaBekliyor(o.plan.paket.id)
            k.bekleyenIceAktarma.value = null
            _eklendi.send(o.plan.paket.ad)
        } else {
            // Bu arada aynı paket yüklenmiş: önizlemeyi tazele.
            val metin = k.bekleyenIceAktarma.value ?: return@launch
            _durum.value = IceAktarmaDurumu.Hazir(k.paketDeposu.onizle(metin))
        }
    }

    fun vazgec() {
        k.bekleyenIceAktarma.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IceAktarmaEkrani(
    kapat: () -> Unit,
    eklendi: (String) -> Unit,
    vm: IceAktarmaViewModel = konteynerViewModel { IceAktarmaViewModel(it) },
) {
    val durum by vm.durum.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.eklendi.collect { eklendi(it) } }
    val vazgec = {
        vm.vazgec()
        kapat()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ice_aktar_baslik)) },
                navigationIcon = { IconButton(onClick = vazgec) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.kapat)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        Box(Modifier.fillMaxSize().padding(ic)) {
            when (val d = durum) {
                IceAktarmaDurumu.Okunuyor -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.ice_aktar_okunuyor), modifier = Modifier.padding(16.dp))
                }
                IceAktarmaDurumu.Bos -> Text(stringResource(R.string.ice_aktar_bos), modifier = Modifier.padding(24.dp))
                is IceAktarmaDurumu.Hazir -> OnizlemeIcerigi(d.onizleme, snackbar, onEkle = vm::ekle, onVazgec = vazgec)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnizlemeIcerigi(o: Onizleme, snackbar: SnackbarHostState, onEkle: () -> Unit, onVazgec: () -> Unit) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (o) {
            is Onizleme.Hatali -> {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.ice_aktar_hatalar), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        }
                        Text(stringResource(R.string.ice_aktar_hatalar_aciklama), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                SorunListesi(o.hatalar, hata = true)
                if (o.uyarilar.isNotEmpty()) {
                    Text(stringResource(R.string.ice_aktar_uyarilar), style = MaterialTheme.typography.titleSmall)
                    SorunListesi(o.uyarilar, hata = false)
                }
                val kopyalandi = stringResource(R.string.kopyalandi)
                val istem = stringResource(R.string.hatalar_claude_istem, (o.hatalar + o.uyarilar).joinToString("\n") { "- " + it.metin })
                Button(
                    onClick = {
                        Pano.yaz(context, "Çırak", istem)
                        kapsam.launch { snackbar.showSnackbar(kopyalandi) }
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.hatalari_kopyala))
                }
                OutlinedButton(onClick = onVazgec, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.kapat)) }
            }

            is Onizleme.ZatenYuklu -> {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Info, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.zaten_yuklu), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            stringResource(R.string.zaten_yuklu_ayrinti, o.plan.paketAdi, o.plan.yukluSurum, o.plan.gelenSurum),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                OutlinedButton(onClick = onVazgec, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.kapat)) }
            }

            is Onizleme.Hazir -> {
                val p = o.paket.bilgi
                Text(p.ad, style = MaterialTheme.typography.headlineSmall)
                ZenginMetin(p.aciklama, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    listOfNotNull(stringResource(R.string.paket_surum, p.paketSurumu), p.yazar, p.olusturulma).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                o.plan.eskiSurum?.let {
                    Text(stringResource(R.string.guncelleme_surum, it, p.paketSurumu), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (o.plan.yeniGorevSayisi > 0) KucukCip(stringResource(R.string.ice_aktar_yeni_gorev, o.plan.yeniGorevSayisi))
                    if (o.plan.guncellenenGorevSayisi > 0) KucukCip(stringResource(R.string.ice_aktar_guncellenen, o.plan.guncellenenGorevSayisi))
                    if (o.plan.arsivlenecek.isNotEmpty()) KucukCip(stringResource(R.string.ice_aktar_arsiv, o.plan.arsivlenecek.size))
                    if (o.paket.atlananGorevler.isNotEmpty()) {
                        KucukCip(stringResource(R.string.ice_aktar_desteklenmeyen, o.paket.atlananGorevler.size), renk = CirakRenkleri.ek.uyariIcerik)
                    }
                }
                if (o.plan.yeniModuller.isNotEmpty()) ModulListesi(stringResource(R.string.ice_aktar_yeni_moduller), o.plan.yeniModuller)
                if (o.plan.guncellenenModuller.isNotEmpty()) ModulListesi(stringResource(R.string.ice_aktar_guncellenen_moduller), o.plan.guncellenenModuller)
                if (o.uyarilar.isNotEmpty()) {
                    Text(stringResource(R.string.ice_aktar_uyarilar), style = MaterialTheme.typography.titleSmall)
                    SorunListesi(o.uyarilar, hata = false)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = onVazgec, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text(stringResource(R.string.vazgec)) }
                    Button(onClick = onEkle, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.ekle))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModulListesi(baslik: String, moduller: List<ModulEntity>) {
    val karanlik = CirakRenkleri.ek.karanlik
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(baslik, style = MaterialTheme.typography.titleSmall)
        moduller.forEach { m ->
            val renk = modulRengi(m.renk, karanlik)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ModulNoktasi(renk.vurgu, 12.dp)
                Spacer(Modifier.width(10.dp))
                Icon(simgeVektoru(m.simge), contentDescription = null, tint = renk.vurgu)
                Spacer(Modifier.width(8.dp))
                Text(m.ad, style = MaterialTheme.typography.bodyLarge)
                m.takimyildizAd?.let {
                    Text("  ·  $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SorunListesi(sorunlar: List<Sorun>, hata: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        sorunlar.forEach { s ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (hata) MaterialTheme.colorScheme.surfaceContainerHigh else CirakRenkleri.ek.uyariZemin,
                contentColor = if (hata) MaterialTheme.colorScheme.error else CirakRenkleri.ek.uyariIcerik,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    if (s.yol.isNotEmpty()) {
                        Text(s.yol, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                    }
                    Text(s.mesaj, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
