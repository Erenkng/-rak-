package com.eren.cirak.ui.harita

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eren.cirak.R
import com.eren.cirak.ui.bilesen.BosDurum

/** Faz 2'de yıldız haritası buraya gelecek. */
@Composable
fun HaritaEkrani(@Suppress("UNUSED_PARAMETER") gorevAc: (String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.Center) {
            BosDurum(Icons.Outlined.AutoAwesome, stringResource(R.string.harita_bos))
        }
    }
}
