package com.eren.cirak.ui.defter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.ui.bilesen.BosDurum
import com.eren.cirak.ui.bilesen.ModulNoktasi
import com.eren.cirak.ui.bilesen.tarihMetni
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.modulRengi
import com.eren.cirak.veri.DefterKaydi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class DefterViewModel(k: Konteyner, varsayilanHikaye: String) : ViewModel() {
    val kayitlar: StateFlow<List<DefterKaydi>?> = k.gorevDeposu.defterKayitlari(varsayilanHikaye)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun DefterEkrani(gorevAc: (String) -> Unit) {
    val varsayilan = stringResource(R.string.varsayilan_hikaye)
    val vm = konteynerViewModel { DefterViewModel(it, varsayilan) }
    val kayitlar by vm.kayitlar.collectAsStateWithLifecycle()
    DefterIcerik(kayitlar, gorevAc)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefterIcerik(kayitlar: List<DefterKaydi>?, gorevAc: (String) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_defter)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        val liste = kayitlar ?: return@Scaffold
        if (liste.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(ic), verticalArrangement = Arrangement.Center) {
                BosDurum(Icons.AutoMirrored.Outlined.MenuBook, stringResource(R.string.defter_bos))
            }
        } else {
            KayitListesi(liste, PaddingValues(start = 16.dp, end = 16.dp, top = ic.calculateTopPadding() + 4.dp, bottom = 24.dp), gorevAc)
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
