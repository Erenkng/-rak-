package com.eren.cirak.ui.oynatici

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eren.cirak.R
import com.eren.cirak.alan.IlerlemeDurumu
import com.eren.cirak.alan.IpucuKilidi
import com.eren.cirak.format.GirisKontrol
import com.eren.cirak.format.KesifKontrol
import com.eren.cirak.format.SenaryoKontrol
import com.eren.cirak.format.SoruKontrol
import com.eren.cirak.format.UygulamaKontrol
import com.eren.cirak.ui.bilesen.BosDurum
import com.eren.cirak.ui.bilesen.CihazCipi
import com.eren.cirak.ui.bilesen.KucukCip
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.SureCipi
import com.eren.cirak.ui.bilesen.UyariKutusu
import com.eren.cirak.ui.bilesen.ZenginMetin
import com.eren.cirak.ui.bilesen.geriSayimMetni
import com.eren.cirak.ui.bilesen.simgeVektoru
import com.eren.cirak.ui.bilesen.tarihMetni
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.ModulTemasi
import com.eren.cirak.veri.IlerlemeEntity
import com.eren.cirak.veri.SoruSonucu
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun OynaticiEkrani(
    gorevKey: String,
    geri: () -> Unit,
    baskaGoreveGec: (String) -> Unit,
    vm: OynaticiViewModel = konteynerViewModel(key = "oynatici:$gorevKey") { OynaticiViewModel(it, gorevKey) },
) {
    val veri by vm.veri.collectAsStateWithLifecycle()
    when (val v = veri) {
        VeriDurumu.Yukleniyor -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        VeriDurumu.Yok -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BosDurum(Icons.Outlined.AutoAwesome, stringResource(R.string.gorev_bulunamadi)) {
                TextButton(onClick = geri) { Text(stringResource(R.string.geri)) }
            }
        }
        is VeriDurumu.Hazir -> {
            val ilerleme by vm.ilerleme.collectAsStateWithLifecycle()
            val yerel by vm.yerel.collectAsStateWithLifecycle()
            val baskaGosterilsin by vm.baskaGosterilsin.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val snackbar = remember { SnackbarHostState() }
            LaunchedEffect(vm) {
                vm.olaylar.collect { olay ->
                    when (olay) {
                        is OynaticiOlayi.BaskaGorev -> baskaGoreveGec(olay.key)
                        is OynaticiOlayi.Mesaj -> snackbar.showSnackbar(context.getString(olay.metin))
                    }
                }
            }
            ModulTemasi(v.v.renk) { OynaticiIcerik(v.v, ilerleme, yerel, baskaGosterilsin, vm, geri, snackbar) }
        }
    }
}

/** Oynatıcının durumsuz içeriği: durum parametrelerle gelir, eylemler [OynaticiEylemleri]'ne gider. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OynaticiIcerik(
    v: GorevVerisi,
    ilerleme: IlerlemeEntity?,
    yerel: Yerel,
    baskaGosterilsin: Boolean,
    vm: OynaticiEylemleri,
    geri: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val kaydirma = rememberScrollState()

    LaunchedEffect(yerel.yeniTamamlandi) {
        if (yerel.yeniTamamlandi) {
            delay(250)
            kaydirma.animateScrollTo(kaydirma.maxValue)
        }
    }

    val bitti = OynaticiViewModel.bittiMi(ilerleme)
    val gonderildi = bitti || yerel.soruSonucu == SoruSonucu.YANLIS_BITTI || yerel.senaryoGecti != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(simgeVektoru(v.simge), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(v.modulAd, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = geri) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.geri)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(kaydirma)
                .padding(ic)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Başlık ve etiketler
            Text(v.gorev.baslik, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SureCipi(v.gorev.sureDk)
                v.cihaz.forEach { CihazCipi(it) }
                if (ilerleme?.durum == IlerlemeDurumu.TEKRAR.kod) {
                    KucukCip(stringResource(R.string.tekrar_zamani), Icons.Outlined.Replay, MaterialTheme.colorScheme.tertiary)
                }
            }
            if (bitti && !yerel.yeniTamamlandi) ilerleme?.bitis?.let { TamamlandiBandi(it) }
            TekrarBilgisi(ilerleme)
            if (baskaGosterilsin && !bitti && !gonderildi && (ilerleme?.deneme ?: 0) == 0) {
                TextButton(onClick = vm::baskaBirTane) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.baska_bir_tane))
                }
            }

            HedefKarti(v.gorev.hedef)
            v.gorev.uyari?.let { UyariKutusu(it) }

            if (v.kilitli) {
                KilitKarti(v.eksikOnkosullar)
            } else {
                if (v.adimlar.isNotEmpty()) AdimlarBolumu(v.adimlar)
                TurGirdisi(v, ilerleme, yerel, bitti, vm)
                if (v.ipuclari.isNotEmpty()) IpuclariBolumu(v.ipuclari, ilerleme, herkeseAcik = gonderildi, onAc = vm::ipucuAc)
                if (!gonderildi) GonderDugmesi(v, yerel, vm)
            }

            if (gonderildi && v.gorev.aciklama.isNotBlank()) NedenBoyleKarti(v.gorev.aciklama)

            AnimatedVisibility(
                visible = yerel.yeniTamamlandi,
                enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)),
            ) {
                KutlamaKarti(onBitir = geri)
            }
        }
    }
}

@Composable
private fun TurGirdisi(v: GorevVerisi, ilerleme: IlerlemeEntity?, yerel: Yerel, bitti: Boolean, vm: OynaticiEylemleri) {
    when (val k = v.kontrol) {
        is UygulamaKontrol -> UygulamaGirdisi(k, yerel, bitti, ilerleme?.notMetni, vm::isaretDegistir, vm::notDegistir)
        is SoruKontrol -> SoruGirdisi(k, yerel, bitti, ilerleme, v.ipuclari.isNotEmpty(), vm::secimDegistir)
        is GirisKontrol -> GirisGirdisi(k, yerel, bitti, ilerleme, vm::girisDegistir, vm::notDegistir)
        is KesifKontrol -> KesifGirdisi(k, yerel, bitti, ilerleme?.notMetni, vm::notDegistir)
        is SenaryoKontrol -> SenaryoBolumu(k, yerel, bitti, ilerleme?.puan, vm::senaryoSec)
    }
}

@Composable
private fun GonderDugmesi(v: GorevVerisi, yerel: Yerel, vm: OynaticiEylemleri) {
    val (etiket, etkin, eylem) = when (val k = v.kontrol) {
        is UygulamaKontrol -> Triple(
            R.string.bitirdim,
            yerel.isaretler.size >= k.liste.size && (!k.notZorunlu || yerel.not.isNotBlank()),
            vm::uygulamaBitir,
        )
        is SoruKontrol -> Triple(R.string.cevapla, yerel.secimler.isNotEmpty(), vm::cevapla)
        is GirisKontrol -> Triple(R.string.gonder, k.alanlar.all { yerel.girisler[it.id].orEmpty().isNotBlank() }, vm::girisGonder)
        is KesifKontrol -> Triple(R.string.gonder, yerel.not.trim().length >= k.enAzKarakter, vm::kesifGonder)
        is SenaryoKontrol -> return
    }
    Button(
        onClick = { eylem() },
        enabled = etkin && !yerel.mesgul,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(stringResource(etiket), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun HedefKarti(hedef: String) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Flag, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.hedef), style = MaterialTheme.typography.labelLarge)
                ZenginMetin(hedef, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun AdimlarBolumu(adimlar: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.adimlar), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        adimlar.forEachIndexed { i, adim ->
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                ZenginMetin(adim, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
private fun IpuclariBolumu(ipuclari: List<String>, ilerleme: IlerlemeEntity?, herkeseAcik: Boolean, onAc: (Int) -> Unit) {
    val simdi by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.ipuclari), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        ipuclari.forEachIndexed { i, ipucu ->
            val durum = if (herkeseAcik) {
                IpucuKilidi.Durum.Acik
            } else {
                IpucuKilidi.durum(i, ilerleme?.acilanIpucu ?: 0, ilerleme?.acilis, ilerleme?.deneme ?: 0, ilerleme?.sonIpucuAcilis, simdi)
            }
            IpucuKarti(i, ipucu, durum) { onAc(i) }
        }
    }
}

@Composable
private fun IpucuKarti(indeks: Int, metin: String, durum: IpucuKilidi.Durum, onAc: () -> Unit) {
    val acik = durum == IpucuKilidi.Durum.Acik
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (acik) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val simge = when (durum) {
                    IpucuKilidi.Durum.Acik -> Icons.Outlined.Lightbulb
                    IpucuKilidi.Durum.Acilabilir -> Icons.Outlined.LockOpen
                    else -> Icons.Outlined.Lock
                }
                Icon(
                    simge,
                    contentDescription = null,
                    tint = if (acik) CirakRenkleri.ek.yildiz else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.ipucu_n, indeks + 1), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (durum == IpucuKilidi.Durum.Acilabilir) {
                    FilledTonalButton(onClick = onAc, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.ipucu_ac)) }
                }
            }
            when (durum) {
                IpucuKilidi.Durum.Acik -> ZenginMetin(metin, style = MaterialTheme.typography.bodyMedium)
                is IpucuKilidi.Durum.Bekliyor -> {
                    Text(
                        stringResource(R.string.ipucu_bekle, geriSayimMetni(durum.kalanMs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (indeks == 0) {
                        Text(
                            stringResource(R.string.ipucu_once_dene),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IpucuKilidi.Durum.Sirada -> Text(
                    stringResource(R.string.ipucu_sirada),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IpucuKilidi.Durum.Acilabilir -> Unit
            }
        }
    }
}

@Composable
private fun NedenBoyleKarti(aciklama: String) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Psychology, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.neden_boyle), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            ZenginMetin(aciklama, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun KutlamaKarti(onBitir: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(CirakRenkleri.ek.yildiz.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CirakRenkleri.ek.yildiz, modifier = Modifier.size(36.dp))
            }
            Text(stringResource(R.string.defterine_eklendi), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Button(onClick = onBitir, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.bitti_don)) }
        }
    }
}

@Composable
private fun TamamlandiBandi(bitis: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = CirakRenkleri.ek.basari, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.tamamlandi_tarih, tarihMetni(bitis)), style = MaterialTheme.typography.bodyMedium, color = CirakRenkleri.ek.basari)
    }
}

@Composable
private fun TekrarBilgisi(ilerleme: IlerlemeEntity?) {
    val tarih = ilerleme?.takeIf { it.durum == IlerlemeDurumu.TEKRAR.kod }?.tekrarTarihi
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return
    if (!tarih.isAfter(LocalDate.now())) return
    Text(
        stringResource(R.string.tekrar_bekliyor, tarihMetni(tarih)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun KilitKarti(eksikler: List<String>) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.kilitli_baslik), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.kilitli_metin), style = MaterialTheme.typography.bodyMedium)
            eksikler.forEach { baslik ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ModulNoktasi(MaterialTheme.colorScheme.primary, 8.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(baslik, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
