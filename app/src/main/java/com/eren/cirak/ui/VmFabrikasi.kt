package com.eren.cirak.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.eren.cirak.Konteyner
import com.eren.cirak.konteyner

/** Elle DI: ViewModel'leri konteynerden kurar. */
@Composable
inline fun <reified VM : ViewModel> konteynerViewModel(
    key: String? = null,
    crossinline olustur: (Konteyner) -> VM,
): VM {
    val konteyner = LocalContext.current.konteyner
    return viewModel(key = key, factory = viewModelFactory { initializer { olustur(konteyner) } })
}

object Rota {
    const val BUGUN = "bugun"
    const val HARITA = "harita"
    const val DEFTER = "defter"
    const val PAKETLER = "paketler"
    const val AYARLAR = "ayarlar"
    const val ICE_AKTAR = "ice-aktar"
    const val HAFTALIK_SAYFA = "haftalik-sayfa"
    const val GOREV = "gorev/{key}"

    fun gorev(key: String) = "gorev/" + android.net.Uri.encode(key)

    val UST_DUZEY = setOf(BUGUN, HARITA, DEFTER, PAKETLER)
}
