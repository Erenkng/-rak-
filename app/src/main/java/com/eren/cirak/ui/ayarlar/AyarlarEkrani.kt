package com.eren.cirak.ui.ayarlar

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.BuildConfig
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.BildirimAyari
import com.eren.cirak.alan.SonrakiBildirim
import com.eren.cirak.bildirim.Bildirimler
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.veri.AyarDegerleri
import com.eren.cirak.veri.TemaSecimi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class AyarlarViewModel(private val k: Konteyner) : ViewModel() {
    val ayarlar: StateFlow<AyarDegerleri?> = k.ayarlar.degerler.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _sonraki = MutableStateFlow<ZonedDateTime?>(null)
    val sonraki: StateFlow<ZonedDateTime?> = _sonraki.asStateFlow()

    init {
        viewModelScope.launch { _sonraki.value = SonrakiBildirim.hesapla(ZonedDateTime.now(), k.ayarlar.oku().bildirim) }
    }

    fun adYaz(ad: String) = viewModelScope.launch { k.ayarlar.adYaz(ad) }

    fun temaYaz(t: TemaSecimi) = viewModelScope.launch { k.ayarlar.temaYaz(t) }

    fun bildirimYaz(donustur: (BildirimAyari) -> BildirimAyari) = viewModelScope.launch {
        k.ayarlar.bildirimYaz(donustur(k.ayarlar.oku().bildirim))
        _sonraki.value = k.zamanlayici.yenidenZamanla()
    }
}

private val SAAT = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun AyarlarEkrani(
    geri: () -> Unit,
    veriBolumu: @Composable () -> Unit = {},
    vm: AyarlarViewModel = konteynerViewModel { AyarlarViewModel(it) },
) {
    val ayarlar by vm.ayarlar.collectAsStateWithLifecycle()
    val sonraki by vm.sonraki.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var izinVar by remember { mutableStateOf(Bildirimler.izinVar(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { izinVar = Bildirimler.izinVar(context) }
    val izinIste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izinVar = it }
    val a = ayarlar ?: return
    AyarlarIcerik(
        a = a,
        sonraki = sonraki,
        izinVar = izinVar,
        geri = geri,
        onIzinIste = { if (Build.VERSION.SDK_INT >= 33) izinIste.launch(Manifest.permission.POST_NOTIFICATIONS) },
        onAd = { vm.adYaz(it) },
        onTema = { vm.temaYaz(it) },
        onBildirim = { vm.bildirimYaz(it) },
        onDeneme = { Bildirimler.goster(context, haftaSonu = SonrakiBildirim.haftaSonuMu(LocalDate.now())) },
        onSistemAyarlari = {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        },
        veriBolumu = veriBolumu,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyarlarIcerik(
    a: AyarDegerleri,
    sonraki: ZonedDateTime?,
    izinVar: Boolean,
    geri: () -> Unit,
    onIzinIste: () -> Unit,
    onAd: (String) -> Unit,
    onTema: (TemaSecimi) -> Unit,
    onBildirim: ((BildirimAyari) -> BildirimAyari) -> Unit,
    onDeneme: () -> Unit,
    onSistemAyarlari: () -> Unit,
    veriBolumu: @Composable () -> Unit = {},
) {
    var saatSecimi by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ayarlar)) },
                navigationIcon = { IconButton(onClick = geri) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.geri)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ic).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            var ad by rememberSaveable { mutableStateOf(a.ad) }
            OutlinedTextField(
                value = ad,
                onValueChange = {
                    ad = it.take(40)
                    onAd(ad)
                },
                label = { Text(stringResource(R.string.ayarlar_ad)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Baslik(stringResource(R.string.ayarlar_tema))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TemaSecimi.KOYU to R.string.tema_koyu, TemaSecimi.ACIK to R.string.tema_acik, TemaSecimi.SISTEM to R.string.tema_sistem)
                    .forEach { (t, etiket) ->
                        FilterChip(selected = a.tema == t, onClick = { onTema(t) }, label = { Text(stringResource(etiket)) })
                    }
            }

            Baslik(stringResource(R.string.ayarlar_bildirimler))
            if (!izinVar) {
                Surface(shape = MaterialTheme.shapes.medium, color = CirakRenkleri.ek.uyariZemin, contentColor = CirakRenkleri.ek.uyariIcerik) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.ayarlar_izin_yok), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onIzinIste) { Text(stringResource(R.string.ayarlar_izin_ver)) }
                    }
                }
            }
            AnahtarSatiri(
                baslik = stringResource(R.string.ayarlar_aksam),
                alt = stringResource(R.string.ayarlar_saat, a.bildirim.aksamSaati.format(SAAT)),
                acik = a.bildirim.aksamAcik,
                onAcik = { acik -> onBildirim { it.copy(aksamAcik = acik) } },
                onTikla = { saatSecimi = "aksam" },
            )
            AnahtarSatiri(
                baslik = stringResource(R.string.ayarlar_hafta_sonu),
                alt = stringResource(R.string.ayarlar_saat, a.bildirim.haftaSonuSaati.format(SAAT)) + "\n" + stringResource(R.string.ayarlar_hafta_sonu_alt),
                acik = a.bildirim.haftaSonuAcik,
                onAcik = { acik -> onBildirim { it.copy(haftaSonuAcik = acik) } },
                onTikla = { saatSecimi = "hafta_sonu" },
            )
            sonraki?.let { s ->
                val gun = s.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr"))
                val metin = if (s.toLocalDate() == LocalDate.now()) s.format(SAAT) else "$gun ${s.format(SAAT)}"
                Text(stringResource(R.string.ayarlar_sonraki, metin), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onDeneme) { Text(stringResource(R.string.ayarlar_test)) }
                OutlinedButton(onClick = onSistemAyarlari) { Text(stringResource(R.string.ayarlar_bildirim_ayarlari)) }
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.BatterySaver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.ayarlar_gec_baslik), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.ayarlar_gec_metin), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            veriBolumu()

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Baslik(stringResource(R.string.ayarlar_hakkinda))
            Text(stringResource(R.string.ayarlar_hakkinda_metin), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.ayarlar_surum, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.padding(bottom = 24.dp))
        }

        saatSecimi?.let { hangisi ->
            val baslangic = if (hangisi == "aksam") a.bildirim.aksamSaati else a.bildirim.haftaSonuSaati
            SaatSecici(
                baslangic = baslangic,
                onSec = { saat ->
                    onBildirim { if (hangisi == "aksam") it.copy(aksamSaati = saat) else it.copy(haftaSonuSaati = saat) }
                    saatSecimi = null
                },
                onKapat = { saatSecimi = null },
            )
        }
    }
}

@Composable
fun Baslik(metin: String) {
    Text(
        metin,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun AnahtarSatiri(baslik: String, alt: String, acik: Boolean, onAcik: (Boolean) -> Unit, onTikla: () -> Unit) {
    Surface(onClick = onTikla, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(baslik, style = MaterialTheme.typography.bodyLarge)
                Text(alt, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = acik, onCheckedChange = onAcik)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaatSecici(baslangic: LocalTime, onSec: (LocalTime) -> Unit, onKapat: () -> Unit) {
    val durum = rememberTimePickerState(baslangic.hour, baslangic.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onKapat,
        title = { Text(stringResource(R.string.saat_sec)) },
        text = { TimePicker(state = durum) },
        confirmButton = { TextButton(onClick = { onSec(LocalTime.of(durum.hour, durum.minute)) }) { Text(stringResource(R.string.tamam)) } },
        dismissButton = { TextButton(onClick = onKapat) { Text(stringResource(R.string.vazgec)) } },
    )
}
