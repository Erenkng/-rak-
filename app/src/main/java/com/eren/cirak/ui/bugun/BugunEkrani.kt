package com.eren.cirak.ui.bugun

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eren.cirak.R
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.ui.bilesen.CihazCipi
import com.eren.cirak.ui.bilesen.KucukCip
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.Pano
import com.eren.cirak.ui.bilesen.SureCipi
import com.eren.cirak.ui.bilesen.YildizliArkaPlan
import com.eren.cirak.ui.bilesen.ZenginMetin
import com.eren.cirak.ui.bilesen.enerjiAdi
import com.eren.cirak.ui.bilesen.simgeVektoru
import com.eren.cirak.ui.bilesen.tarihMetni
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.ModulTemasi
import java.time.LocalTime

@Composable
fun BugunEkrani(
    gorevAc: (String) -> Unit,
    iceAktarmayaGit: () -> Unit,
    yeniPaketIste: () -> Unit,
    vm: BugunViewModel = konteynerViewModel { BugunViewModel(it) },
) {
    val durum by vm.durum.collectAsStateWithLifecycle()
    val sonuc by vm.sonuc.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var yenidenSec by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.olaylar.collect { olay ->
            when (olay) {
                is BugunOlayi.GorevAc -> {
                    yenidenSec = false
                    gorevAc(olay.key)
                }
                is BugunOlayi.Mesaj -> snackbar.showSnackbar(context.getString(olay.metin))
                BugunOlayi.IceAktarmaya -> iceAktarmayaGit()
            }
        }
    }

    durum?.let { d ->
        BugunIcerik(
            d = d,
            sonuc = sonuc,
            snackbar = snackbar,
            yenidenSec = yenidenSec,
            onYenidenSec = {
                vm.sonucuTemizle()
                yenidenSec = true
            },
            onEnerji = vm::enerjiSec,
            onBasla = gorevAc,
            onBaska = { vm.baskaBirTane() },
            onSiradaki = { vm.siradaki() },
            onYineDe = { vm.yineDeGoster() },
            onYeniPaket = yeniPaketIste,
            onPanodan = { vm.panodanEkle(Pano.oku(context)) },
        )
    }

    durum?.karsilama?.let { k ->
        AlertDialog(
            onDismissRequest = vm::karsilamaKapat,
            icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CirakRenkleri.ek.yildiz) },
            title = { Text(k.paketAdi) },
            text = { ZenginMetin(k.mesaj, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                Button(onClick = vm::karsilamaKapat, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.karsilama_basla)) }
            },
        )
    }
}

/** Bugün ekranının durumsuz içeriği (önizlemeler ve testler için ayrı). */
@Composable
fun BugunIcerik(
    d: BugunDurumu,
    sonuc: SecimSonucu?,
    snackbar: SnackbarHostState,
    yenidenSec: Boolean,
    onYenidenSec: () -> Unit,
    onEnerji: (Enerji) -> Unit,
    onBasla: (String) -> Unit,
    onBaska: () -> Unit,
    onSiradaki: () -> Unit,
    onYineDe: () -> Unit,
    onYeniPaket: () -> Unit,
    onPanodan: () -> Unit,
    saat: Int = LocalTime.now().hour,
) {
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = MaterialTheme.colorScheme.background) { ic ->
        Box(Modifier.fillMaxSize()) {
            YildizliArkaPlan()
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(ic)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val gorev = d.bugunkuGorev
                val mod = when {
                    gorev != null && !gorev.bitti && !yenidenSec -> 0
                    gorev != null && gorev.bitti && !yenidenSec -> 1
                    else -> 2
                }
                Selamlama(
                    d.ad,
                    saat,
                    when (mod) {
                        0 -> stringResource(R.string.bugun_gorev_hazir)
                        1 -> null
                        else -> stringResource(R.string.bugun_soru)
                    },
                )
                d.haftalik?.let { h ->
                    KucukCip(
                        stringResource(R.string.haftalik_baslik) + " · " + stringResource(R.string.haftalik_durum, h.gorevSayisi, h.dakika),
                        Icons.Outlined.AutoAwesome,
                        CirakRenkleri.ek.yildiz,
                    )
                }
                AnimatedContent(targetState = mod, label = "bugun") { m ->
                    when (m) {
                        0 -> GorevKartiBolumu(gorev!!, d.baskaHakki, onBasla = { onBasla(gorev.key) }, onBaska = onBaska)
                        1 -> TamamBolumu(haftalik = d.haftalik, onSiradaki = onSiradaki, onBirTaneDaha = onYenidenSec)
                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                stringResource(R.string.bugun_soru_alt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Enerji.entries.forEach { e -> EnerjiDugmesi(e, d.enerjiAraliklari[e]) { onEnerji(e) } }
                            SonucBolumu(sonuc, onYeniPaket = onYeniPaket, onYineDe = onYineDe)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onPanodan, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.panodan_ekle))
                }
            }
        }
    }
}

@Composable
private fun Selamlama(ad: String, saat: Int, altBaslik: String?) {
    val selam = when (saat) {
        in 5..10 -> R.string.selam_sabah
        in 11..16 -> R.string.selam_gun
        in 17..21 -> R.string.selam_aksam
        else -> R.string.selam_gece
    }
    Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
        Text(
            stringResource(selam, ad),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        altBaslik?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EnerjiDugmesi(enerji: Enerji, aralik: IntRange?, onClick: () -> Unit) {
    val renk = CirakRenkleri.ek.enerji.getValue(enerji)
    val etkilesim = remember { MutableInteractionSource() }
    val basili by etkilesim.collectIsPressedAsState()
    val olcek by animateFloatAsState(if (basili) 0.96f else 1f, label = "basma")
    val (simge, alt, varsayilan) = when (enerji) {
        Enerji.YORGUN -> Triple(Icons.Outlined.Bedtime, R.string.enerji_alt_yorgun, 5..10)
        Enerji.NORMAL -> Triple(Icons.Outlined.WbTwilight, R.string.enerji_alt_normal, 10..20)
        Enerji.ENERJIK -> Triple(Icons.Outlined.Bolt, R.string.enerji_alt_enerjik, 20..40)
    }
    val a = aralik ?: varsayilan
    val sureMetni = if (a.first == a.last) stringResource(R.string.sure_dk, a.first) else stringResource(R.string.sure_araligi, a.first, a.last)
    Surface(
        onClick = onClick,
        interactionSource = etkilesim,
        shape = MaterialTheme.shapes.extraLarge,
        color = renk.kap,
        contentColor = renk.kapIcerik,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .graphicsLayer {
                scaleX = olcek
                scaleY = olcek
            },
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(renk.vurgu.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(simge, contentDescription = null, tint = renk.vurgu, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(enerjiAdi(enerji), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(alt), style = MaterialTheme.typography.bodyMedium, color = renk.kapIcerik.copy(alpha = 0.75f))
            }
            Text(sureMetni, style = MaterialTheme.typography.labelLarge, color = renk.vurgu)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GorevKartiBolumu(gorev: GorevKarti, baskaHakki: Boolean, onBasla: () -> Unit, onBaska: () -> Unit) {
    ModulTemasi(gorev.renk) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.bugun_gorevin),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(simgeVektoru(gorev.simge), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(gorev.modulAd, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(gorev.baslik, style = MaterialTheme.typography.headlineSmall)
                ZenginMetin(gorev.hedef, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SureCipi(gorev.sureDk)
                    gorev.cihaz.forEach { CihazCipi(it) }
                    if (gorev.tekrar) KucukCip(stringResource(R.string.tekrar_zamani), Icons.Outlined.Replay, MaterialTheme.colorScheme.tertiary)
                }
                Button(
                    onClick = onBasla,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (gorev.baslandi) R.string.devam_et else R.string.basla), style = MaterialTheme.typography.titleMedium)
                }
                if (baskaHakki) {
                    TextButton(onClick = onBaska, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.baska_bir_tane))
                    }
                }
            }
        }
    }
}

@Composable
private fun TamamBolumu(haftalik: HaftalikDurum?, onSiradaki: () -> Unit, onBirTaneDaha: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CirakRenkleri.ek.yildiz, modifier = Modifier.size(40.dp))
            Text(stringResource(R.string.bugun_bitti_baslik), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.bugun_bitti_metin),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (haftalik != null) {
                if (haftalik.tamam) {
                    Text(stringResource(R.string.haftalik_tamam), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                } else {
                    Button(onClick = onSiradaki, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.haftalik_siradaki)) }
                }
            }
            TextButton(onClick = onBirTaneDaha) { Text(stringResource(R.string.bir_tane_daha)) }
        }
    }
}

@Composable
private fun SonucBolumu(sonuc: SecimSonucu?, onYeniPaket: () -> Unit, onYineDe: () -> Unit) {
    when (sonuc) {
        is SecimSonucu.HepsiBitti -> Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.hepsi_bitti_baslik), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.hepsi_bitti_metin), style = MaterialTheme.typography.bodyMedium)
                if (sonuc.bekleyenTekrar > 0 && sonuc.enYakinTekrar != null) {
                    Text(
                        stringResource(R.string.hepsi_bitti_tekrar, sonuc.bekleyenTekrar, tarihMetni(sonuc.enYakinTekrar)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = onYeniPaket, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.yeni_paket_iste)) }
            }
        }
        SecimSonucu.UygunYok -> Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ModulNoktasi(CirakRenkleri.ek.yildiz)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.uygun_yok_baslik), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.uygun_yok_metin), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onYineDe) { Text(stringResource(R.string.yine_de_goster)) }
            }
        }
        else -> Unit
    }
}
