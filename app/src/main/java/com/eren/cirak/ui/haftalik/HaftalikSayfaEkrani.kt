package com.eren.cirak.ui.haftalik

import android.print.PrintAttributes
import android.print.PrintManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.alan.HaftalikPlan
import com.eren.cirak.alan.PlanAdayi
import com.eren.cirak.alan.ZenginMetinCozucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.ui.bilesen.tarihMetni
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.veri.GorevDurumu
import com.eren.cirak.veri.ModulEntity
import com.eren.cirak.veri.listeCoz
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Sayfanın dilden bağımsız içeriği; metinler arayüzde eklenir. */
data class HaftalikIcerik(
    val odak: String?,
    val haftaBasi: LocalDate,
    val gorevler: List<Pair<GorevDurumu, ModulEntity?>>,
    val enerjiler: Map<LocalDate, Enerji>,
)

class HaftalikSayfaViewModel(k: Konteyner) : ViewModel() {
    val icerik: StateFlow<HaftalikIcerik?> = combine(
        k.gorevDeposu.durumlar,
        k.paketDeposu.paketler,
        k.gorevDeposu.moduller,
        k.gorevDeposu.enerjiKayitlari,
    ) { durumlar, paketler, moduller, enerji ->
        val bugun = LocalDate.now()
        val adaylar = durumlar.map { d ->
            PlanAdayi(
                key = d.gorev.key,
                modulId = d.gorev.modulId,
                paketSirasi = d.paketSirasi,
                sira = d.gorev.sira,
                enerji = d.enerji,
                sureDk = d.gorev.sureDk,
                durum = d.durum,
                tekrarTarihi = d.tekrarTarihi,
                onkosul = listeCoz(d.gorev.onkosulJson),
                engelDegil = d.bitti || (d.ilerleme?.tekrarSayisi ?: 0) > 0,
            )
        }
        val secilenler = HaftalikPlan.oner(adaylar, bugun).mapNotNull { key -> durumlar.firstOrNull { it.gorev.key == key } }
        val ilkPaket = secilenler.firstOrNull()?.gorev?.paketId
        val haftaBasi = HaftalikPlan.haftaBasi(bugun)
        HaftalikIcerik(
            odak = paketler.firstOrNull { it.id == ilkPaket }?.haftalikOdak ?: paketler.lastOrNull { it.haftalikOdak != null }?.haftalikOdak,
            haftaBasi = haftaBasi,
            gorevler = secilenler.map { it to moduller[it.gorev.modulId] },
            enerjiler = enerji.mapNotNull { e ->
                val tarih = runCatching { LocalDate.parse(e.tarih) }.getOrNull() ?: return@mapNotNull null
                val en = Enerji.koddan(e.enerji) ?: return@mapNotNull null
                (tarih to en).takeIf { !tarih.isBefore(haftaBasi) && !tarih.isAfter(haftaBasi.plusDays(6)) }
            }.toMap(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun sayfaMetinleri() = SayfaMetinleri(
    ustBaslik = stringResource(R.string.haftalik_sayfa_ust).uppercase(Locale.forLanguageTag("tr")),
    gorevlerBasligi = stringResource(R.string.haftalik_sayfa_gorevler),
    enerjiBasligi = stringResource(R.string.haftalik_sayfa_enerji),
    notlarBasligi = stringResource(R.string.haftalik_sayfa_notlar),
    gorevYok = stringResource(R.string.haftalik_sayfa_gorev_yok),
)

/** Alan verisini yazdırılacak, yerelleştirilmiş sayfa verisine çevirir. */
@Composable
fun haftalikSayfaVerisi(i: HaftalikIcerik, bugun: LocalDate = LocalDate.now()): HaftalikSayfaVerisi {
    val tr = Locale.forLanguageTag("tr")
    val enerjiAdlari = mapOf(
        Enerji.YORGUN to stringResource(R.string.enerji_yorgun),
        Enerji.NORMAL to stringResource(R.string.enerji_normal),
        Enerji.ENERJIK to stringResource(R.string.enerji_enerjik),
    )
    val cihazAdlari = mapOf(
        "telefon" to stringResource(R.string.cihaz_telefon),
        "pc" to stringResource(R.string.cihaz_pc),
        "modem" to stringResource(R.string.cihaz_modem),
        "kagit" to stringResource(R.string.cihaz_kagit),
    )
    val dk = stringResource(R.string.sure_dk, 0).replace("0", "%d")
    return HaftalikSayfaVerisi(
        odak = i.odak ?: stringResource(R.string.haftalik_sayfa_odak_varsayilan),
        tarihAraligi = stringResource(R.string.haftalik_sayfa_tarih, tarihMetni(i.haftaBasi), tarihMetni(i.haftaBasi.plusDays(6))),
        gorevler = i.gorevler.map { (d, m) ->
            val meta = listOfNotNull(m?.ad ?: d.gorev.modulId, enerjiAdlari[d.enerji], dk.format(d.gorev.sureDk)) +
                listeCoz(d.gorev.cihazJson).map { cihazAdlari[it] ?: it }
            PlanSatiri(
                baslik = d.gorev.baslik,
                meta = meta.joinToString(" · "),
                hedef = ZenginMetinCozucu.coz(d.gorev.hedef).joinToString("") { it.metin },
            )
        },
        gunler = (0L..6L).map { g ->
            val gun = i.haftaBasi.plusDays(g)
            gun.dayOfWeek.getDisplayName(TextStyle.SHORT, tr) to i.enerjiler[gun]?.let { enerjiAdlari[it] }
        },
        altBilgi = stringResource(R.string.haftalik_sayfa_alt, tarihMetni(bugun)),
    )
}

@Composable
fun HaftalikSayfaEkrani(geri: () -> Unit, mesaj: (String) -> Unit, vm: HaftalikSayfaViewModel = konteynerViewModel { HaftalikSayfaViewModel(it) }) {
    val icerik by vm.icerik.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val metinler = sayfaMetinleri()
    val veri = icerik?.let { haftalikSayfaVerisi(it) }
    val onizleme by produceState<ImageBitmap?>(null, veri) {
        value = veri?.let { v -> withContext(Dispatchers.Default) { HaftalikSayfaCizici.bitmap(v, metinler, 2f).asImageBitmap() } }
    }
    val dosyaAdi = stringResource(R.string.haftalik_sayfa_dosya, LocalDate.now().toString())
    val kaydedildi = stringResource(R.string.haftalik_sayfa_kaydedildi)
    val kaydedilemedi = stringResource(R.string.defter_kaydedilemedi)
    val pdfKaydedici = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val v = veri
        if (uri == null || v == null) return@rememberLauncherForActivityResult
        kapsam.launch {
            val tamam = withContext(Dispatchers.IO) {
                runCatching {
                    val bayt = HaftalikSayfaCizici.pdf(v, metinler)
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bayt) }
                }.isSuccess
            }
            mesaj(if (tamam) kaydedildi else kaydedilemedi)
        }
    }
    val isAdi = stringResource(R.string.haftalik_sayfa_baslik)
    HaftalikSayfaIcerik(
        onizleme = onizleme,
        hazir = veri != null,
        geri = geri,
        onYazdir = {
            val v = veri ?: return@HaftalikSayfaIcerik
            kapsam.launch {
                val bayt = withContext(Dispatchers.Default) { HaftalikSayfaCizici.pdf(v, metinler) }
                context.getSystemService(PrintManager::class.java).print(
                    isAdi,
                    PdfYazdirmaAdaptoru(bayt, dosyaAdi),
                    PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
                )
            }
        },
        onPdf = { pdfKaydedici.launch(dosyaAdi) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaftalikSayfaIcerik(onizleme: ImageBitmap?, hazir: Boolean, geri: () -> Unit, onYazdir: () -> Unit, onPdf: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.haftalik_sayfa_baslik)) },
                navigationIcon = { IconButton(onClick = geri) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.geri)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { ic ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ic).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.ayarlar_haftalik_sayfa_alt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                color = Color.White,
                shape = MaterialTheme.shapes.extraSmall,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().aspectRatio(HaftalikSayfaCizici.A4_GENISLIK / HaftalikSayfaCizici.A4_YUKSEKLIK.toFloat()),
            ) {
                if (onizleme != null) {
                    Image(onizleme, contentDescription = stringResource(R.string.haftalik_sayfa_onizleme), modifier = Modifier.fillMaxSize())
                } else {
                    Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = onYazdir, enabled = hazir, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.haftalik_sayfa_yazdir))
                }
                Button(onClick = onPdf, enabled = hazir, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.haftalik_sayfa_pdf))
                }
            }
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }
}
