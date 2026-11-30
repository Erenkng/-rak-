package com.eren.cirak.ui

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.SecimSonucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.ui.ayarlar.AyarlarEkrani
import com.eren.cirak.ui.bugun.BugunEkrani
import com.eren.cirak.ui.defter.DefterEkrani
import com.eren.cirak.ui.harita.HaritaEkrani
import com.eren.cirak.ui.haftalik.HaftalikSayfaEkrani
import com.eren.cirak.ui.karsilama.IzinEkrani
import com.eren.cirak.ui.oynatici.OynaticiEkrani
import com.eren.cirak.ui.paketler.IceAktarmaEkrani
import com.eren.cirak.ui.paketler.IkincilEylem
import com.eren.cirak.ui.paketler.PaketlerEkrani
import com.eren.cirak.ui.ayarlar.Baslik
import com.eren.cirak.ui.paylasim.DefterVeClaudeBolumu
import com.eren.cirak.ui.paylasim.rememberClaudeIstegi
import androidx.compose.material.icons.outlined.AutoAwesome as YildizSimgesi
import com.eren.cirak.ui.tema.CirakTemasi
import com.eren.cirak.ui.tema.karanlikMi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Uygulamaya dışarıdan gelen istekler: bildirim düğmeleri, paylaşım, dosya açma. */
sealed interface GelenIstek {
    data class EnerjiSecildi(val enerji: Enerji, val kimlik: Long) : GelenIstek
    data class IceAktar(val kimlik: Long) : GelenIstek
    data object OkumaHatasi : GelenIstek
}

@Composable
fun CirakKoku(konteyner: Konteyner, gelen: StateFlow<GelenIstek?>, gelenIslendi: () -> Unit) {
    val ayarlar by konteyner.ayarlar.degerler.collectAsStateWithLifecycle(initialValue = null)
    val hazir by konteyner.hazir.collectAsStateWithLifecycle()
    val kapsam = rememberCoroutineScope()
    val a = ayarlar
    val karanlik = a?.let { karanlikMi(it.tema) } ?: true

    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(karanlik) {
        val stil = if (karanlik) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        activity?.enableEdgeToEdge(statusBarStyle = stil, navigationBarStyle = stil)
    }

    CirakTemasi(karanlik = karanlik) {
        when {
            a == null || !hazir -> Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            !a.izinSoruldu -> IzinEkrani(onBitti = { kapsam.launch { konteyner.ayarlar.izinSoruldu() } })
            else -> AnaIskelet(konteyner, gelen, gelenIslendi)
        }
    }
}

private data class Sekme(val rota: String, val etiket: Int, val simge: ImageVector, val seciliSimge: ImageVector)

private val SEKMELER = listOf(
    Sekme(Rota.BUGUN, R.string.nav_bugun, Icons.Outlined.WbTwilight, Icons.Filled.WbTwilight),
    Sekme(Rota.HARITA, R.string.nav_harita, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    Sekme(Rota.DEFTER, R.string.nav_defter, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    Sekme(Rota.PAKETLER, R.string.nav_paketler, Icons.Outlined.Inventory2, Icons.Filled.Inventory2),
)

private fun NavHostController.ustDuzeyeGit(rota: String) = navigate(rota) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun AnaIskelet(konteyner: Konteyner, gelen: StateFlow<GelenIstek?>, gelenIslendi: () -> Unit) {
    val nav = rememberNavController()
    val giris by nav.currentBackStackEntryAsState()
    val rota = giris?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val kapsam = rememberCoroutineScope()
    val context = LocalContext.current
    val istek by gelen.collectAsStateWithLifecycle()

    LaunchedEffect(istek) {
        when (val i = istek) {
            is GelenIstek.EnerjiSecildi -> {
                // gelenIslendi() en sonda: önce çağrılırsa anahtar değişir ve bu efekt seçim bitmeden iptal olur.
                val sonuc = konteyner.gunlukAkis.enerjiSec(i.enerji)
                // Gezinme her zaman ana iş parçacığında (seçim, DataStore'un iş parçacığında bitebilir).
                withContext(Dispatchers.Main.immediate) {
                    nav.ustDuzeyeGit(Rota.BUGUN)
                    if (sonuc is SecimSonucu.Secildi) nav.navigate(Rota.gorev(sonuc.key))
                    gelenIslendi()
                }
            }
            is GelenIstek.IceAktar -> {
                gelenIslendi()
                nav.navigate(Rota.ICE_AKTAR) { launchSingleTop = true }
            }
            GelenIstek.OkumaHatasi -> {
                snackbar.showSnackbar(context.getString(R.string.ice_aktar_okunamadi))
                gelenIslendi()
            }
            null -> Unit
        }
    }

    val gorevAc: (String) -> Unit = { key -> nav.navigate(Rota.gorev(key)) }
    val mesaj: (String) -> Unit = { m -> kapsam.launch { snackbar.showSnackbar(m) } }
    val claudeIstegi = rememberClaudeIstegi(mesaj)

    Scaffold(
        bottomBar = {
            if (rota in Rota.UST_DUZEY) {
                ShortNavigationBar {
                    SEKMELER.forEach { s ->
                        val secili = rota == s.rota
                        ShortNavigationBarItem(
                            selected = secili,
                            onClick = { nav.ustDuzeyeGit(s.rota) },
                            icon = { Icon(if (secili) s.seciliSimge else s.simge, contentDescription = null) },
                            label = { Text(stringResource(s.etiket)) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        NavHost(
            navController = nav,
            startDestination = Rota.BUGUN,
            modifier = Modifier.padding(ic).consumeWindowInsets(ic),
        ) {
            composable(Rota.BUGUN) {
                BugunEkrani(
                    gorevAc = gorevAc,
                    iceAktarmayaGit = { nav.navigate(Rota.ICE_AKTAR) { launchSingleTop = true } },
                    yeniPaketIste = claudeIstegi,
                )
            }
            composable(Rota.HARITA) { HaritaEkrani(gorevAc = gorevAc) }
            composable(Rota.DEFTER) { DefterEkrani(gorevAc = gorevAc, haftalikSayfa = { nav.navigate(Rota.HAFTALIK_SAYFA) }) }
            composable(Rota.HAFTALIK_SAYFA) { HaftalikSayfaEkrani(geri = { nav.popBackStack() }, mesaj = mesaj) }
            composable(Rota.PAKETLER) {
                PaketlerEkrani(
                    ayarlaraGit = { nav.navigate(Rota.AYARLAR) },
                    iceAktarmayaGit = { nav.navigate(Rota.ICE_AKTAR) { launchSingleTop = true } },
                    ekButonlar = { IkincilEylem(stringResource(R.string.yeni_paket_iste), Icons.Outlined.YildizSimgesi, claudeIstegi) },
                )
            }
            composable(Rota.AYARLAR) {
                AyarlarEkrani(
                    geri = { nav.popBackStack() },
                    veriBolumu = {
                        DefterVeClaudeBolumu(mesaj, haftalikSayfa = { nav.navigate(Rota.HAFTALIK_SAYFA) }) {
                            Baslik(stringResource(R.string.ayarlar_veri))
                        }
                    },
                )
            }
            composable(Rota.ICE_AKTAR) {
                IceAktarmaEkrani(
                    kapat = { nav.popBackStack() },
                    eklendi = { ad ->
                        nav.ustDuzeyeGit(Rota.BUGUN)
                        mesaj(context.getString(R.string.eklendi, ad))
                    },
                )
            }
            composable(Rota.GOREV, arguments = listOf(navArgument("key") { type = NavType.StringType })) { entry ->
                val key = entry.arguments?.getString("key").orEmpty()
                OynaticiEkrani(
                    gorevKey = key,
                    geri = { nav.popBackStack() },
                    baskaGoreveGec = { yeni ->
                        nav.navigate(Rota.gorev(yeni)) { popUpTo(Rota.GOREV) { inclusive = true } }
                    },
                )
            }
        }
    }
}
