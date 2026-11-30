package com.eren.cirak.ui.defter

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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.CvKaydi
import com.eren.cirak.alan.CvOlusturucu
import com.eren.cirak.ui.bilesen.BosDurum
import com.eren.cirak.ui.bilesen.KucukCip
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.Pano
import com.eren.cirak.ui.bilesen.tarihMetni
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.modulRengi
import com.eren.cirak.veri.DefterKaydi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DefterViewModel(k: Konteyner, varsayilanHikaye: String) : ViewModel() {
    val kayitlar: StateFlow<List<DefterKaydi>?> = k.gorevDeposu.defterKayitlari(varsayilanHikaye)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun DefterEkrani(gorevAc: (String) -> Unit, haftalikSayfa: (() -> Unit)? = null) {
    val varsayilan = stringResource(R.string.varsayilan_hikaye)
    val vm = konteynerViewModel { DefterViewModel(it, varsayilan) }
    val kayitlar by vm.kayitlar.collectAsStateWithLifecycle()
    DefterIcerik(kayitlar, gorevAc, haftalikSayfa = haftalikSayfa)
}

/** Kanıt Defteri (CIRAK_BRIEF 4.4): Kayıtlar · CV'm · Hikâyelerim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefterIcerik(
    kayitlar: List<DefterKaydi>?,
    gorevAc: (String) -> Unit,
    baslangicSekmesi: Int = 0,
    haftalikSayfa: (() -> Unit)? = null,
) {
    var sekme by rememberSaveable { mutableIntStateOf(baslangicSekmesi) }
    val snackbar = remember { SnackbarHostState() }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.nav_defter)) },
                    actions = {
                        if (haftalikSayfa != null) {
                            IconButton(onClick = haftalikSayfa) {
                                Icon(Icons.Outlined.Print, contentDescription = stringResource(R.string.ayarlar_haftalik_sayfa))
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
                PrimaryTabRow(selectedTabIndex = sekme, containerColor = MaterialTheme.colorScheme.background) {
                    listOf(R.string.sekme_kayitlar, R.string.sekme_cv, R.string.sekme_hikayeler).forEachIndexed { i, etiket ->
                        Tab(selected = sekme == i, onClick = { sekme = i }, text = { Text(stringResource(etiket)) })
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        val liste = kayitlar ?: return@Scaffold
        val bosluk = PaddingValues(start = 16.dp, end = 16.dp, top = ic.calculateTopPadding() + 8.dp, bottom = 24.dp)
        if (liste.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(ic), verticalArrangement = Arrangement.Center) {
                BosDurum(
                    when (sekme) {
                        1 -> Icons.Outlined.WorkOutline
                        2 -> Icons.Outlined.RecordVoiceOver
                        else -> Icons.AutoMirrored.Outlined.MenuBook
                    },
                    stringResource(
                        when (sekme) {
                            1 -> R.string.cv_bos
                            2 -> R.string.hikaye_bos
                            else -> R.string.defter_bos
                        },
                    ),
                )
            }
            return@Scaffold
        }
        when (sekme) {
            0 -> KayitListesi(liste, bosluk, gorevAc)
            1 -> CvSekmesi(liste, bosluk, snackbar)
            else -> HikayelerSekmesi(liste, bosluk, snackbar)
        }
    }
}

@Composable
fun KayitListesi(liste: List<DefterKaydi>, icBosluk: PaddingValues, gorevAc: (String) -> Unit) {
    LazyColumn(contentPadding = icBosluk, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        items(liste, key = { it.gorevKey }) { kayit -> KayitKarti(kayit) { gorevAc(kayit.gorevKey) } }
    }
}

@Composable
private fun KayitKarti(kayit: DefterKaydi, onClick: () -> Unit) {
    val renk = modulRengi(kayit.renk, CirakRenkleri.ek.karanlik)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ModulNoktasi(renk.vurgu)
                Spacer(Modifier.width(8.dp))
                Text(kayit.modulAd, style = MaterialTheme.typography.labelLarge, color = renk.vurgu, modifier = Modifier.weight(1f))
                Text(tarihMetni(kayit.bitis), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(kayit.baslik, style = MaterialTheme.typography.titleMedium)
            Text(kayit.hikaye, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CvSekmesi(liste: List<DefterKaydi>, icBosluk: PaddingValues, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val cvKayitlari = remember(liste) { liste.map { CvKaydi(it.cvSatiri, it.beceriler, it.bitis) } }
    val gruplar = remember(cvKayitlari) { CvOlusturucu.grupla(cvKayitlari) }
    val beceriler = remember(cvKayitlari) { CvOlusturucu.beceriler(cvKayitlari) }
    val beceriBasligi = stringResource(R.string.cv_beceriler)
    val kopyalandi = stringResource(R.string.kopyalandi)
    LazyColumn(contentPadding = icBosluk, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text(stringResource(R.string.cv_aciklama), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (beceriler.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(beceriBasligi, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        beceriler.forEach { KucukCip(it) }
                    }
                }
            }
        }
        items(gruplar, key = { it.beceri }) { g ->
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(g.beceri, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
                    g.satirlar.forEach { satir ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("•", style = MaterialTheme.typography.bodyLarge, color = CirakRenkleri.ek.yildiz)
                            Spacer(Modifier.width(10.dp))
                            Text(satir, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
        if (gruplar.isEmpty()) {
            item { BosDurum(Icons.Outlined.WorkOutline, stringResource(R.string.cv_bos)) }
        } else {
            item {
                Button(
                    onClick = {
                        Pano.yaz(context, "CV", CvOlusturucu.metin(gruplar, beceriler, beceriBasligi))
                        kapsam.launch { snackbar.showSnackbar(kopyalandi) }
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cv_kopyala))
                }
            }
        }
    }
}

@Composable
private fun HikayelerSekmesi(liste: List<DefterKaydi>, icBosluk: PaddingValues, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val kopyalandi = stringResource(R.string.kopyalandi)
    val kopyalaEtiketi = stringResource(R.string.hikaye_kopyala)
    // Modüller ilk tamamlanan göreve göre sıralanır; her modülde hikâyeler eskiden yeniye.
    val gruplar = remember(liste) { liste.sortedBy { it.bitis }.groupBy { it.modulId } }
    val karanlik = CirakRenkleri.ek.karanlik
    LazyColumn(contentPadding = icBosluk, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text(stringResource(R.string.hikaye_aciklama), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        gruplar.forEach { (modulId, kayitlar) ->
            val renk = modulRengi(kayitlar.first().renk, karanlik)
            item(key = "baslik-$modulId") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    ModulNoktasi(renk.vurgu, 12.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(kayitlar.first().modulAd, style = MaterialTheme.typography.titleMedium, color = renk.vurgu, modifier = Modifier.semantics { heading() })
                }
            }
            items(kayitlar, key = { "hikaye-${it.gorevKey}" }) { k ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(k.baslik, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(k.hikaye, style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = {
                            Pano.yaz(context, "Hikâye", k.hikaye)
                            kapsam.launch { snackbar.showSnackbar(kopyalandi) }
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = kopyalaEtiketi)
                        }
                    }
                }
            }
        }
    }
}
