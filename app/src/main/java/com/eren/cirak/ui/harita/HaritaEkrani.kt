package com.eren.cirak.ui.harita

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eren.cirak.Konteyner
import com.eren.cirak.R
import com.eren.cirak.ui.bilesen.BosDurum
import com.eren.cirak.ui.bilesen.YildizliArkaPlan
import com.eren.cirak.ui.bilesen.simgeVektoru
import com.eren.cirak.ui.konteynerViewModel
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.ui.tema.modulRengi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

class HaritaViewModel(k: Konteyner) : ViewModel() {
    val takimyildizlar: StateFlow<List<Takimyildizi>?> = combine(
        k.gorevDeposu.durumlar,
        k.gorevDeposu.moduller,
        k.gorevDeposu.yildizlar,
        k.gorevDeposu.cizgiler,
    ) { d, m, y, c -> HaritaOlusturucu.olustur(d, m, y, c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun HaritaEkrani(gorevAc: (String) -> Unit, vm: HaritaViewModel = konteynerViewModel { HaritaViewModel(it) }) {
    val liste by vm.takimyildizlar.collectAsStateWithLifecycle()
    HaritaIcerik(liste, gorevAc)
}

/** Koyu gece gökyüzü; takımyıldızlar kaydırılabilir yatay sayfalar halinde. */
@Composable
fun HaritaIcerik(liste: List<Takimyildizi>?, gorevAc: (String) -> Unit, parlama: Boolean = true) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            YildizliArkaPlan(yildizSayisi = 110, tohum = 37, parlaklik = 0.55f, parlakYildizlar = false)
            val l = liste ?: return@Box
            if (l.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    BosDurum(Icons.Outlined.AutoAwesome, stringResource(R.string.harita_bos))
                }
                return@Box
            }
            val sayfa = rememberPagerState { l.size }
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                HorizontalPager(state = sayfa, modifier = Modifier.weight(1f)) { i -> TakimyildizSayfasi(l[i], gorevAc, parlama) }
                SayfaNoktalari(l, sayfa.currentPage)
            }
        }
    }
}

@Composable
private fun TakimyildizSayfasi(t: Takimyildizi, gorevAc: (String) -> Unit, parlama: Boolean) {
    val ek = CirakRenkleri.ek
    val renk = modulRengi(t.renk, ek.karanlik)
    val yogunluk = LocalDensity.current
    val parilti by if (parlama) {
        rememberInfiniteTransition(label = "parilti").animateFloat(
            initialValue = 0.7f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2_400), RepeatMode.Reverse),
            label = "parilti",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }
    val durumMetinleri = mapOf(
        YildizDurumu.BITTI to stringResource(R.string.yildiz_bitti),
        YildizDurumu.TEKRAR to stringResource(R.string.yildiz_tekrar),
        YildizDurumu.YARIM to stringResource(R.string.yildiz_yarim),
        YildizDurumu.ACIK to stringResource(R.string.yildiz_acik),
        YildizDurumu.KILITLI to stringResource(R.string.yildiz_kilitli),
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(simgeVektoru(t.simge), contentDescription = null, tint = renk.vurgu, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(t.modulAd, style = MaterialTheme.typography.labelLarge, color = renk.vurgu)
        }
        Text(t.ad, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.harita_ilerleme, t.biten, t.yildizlar.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp)) {
            val bosluk = with(yogunluk) { 28.dp.toPx() }
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val konumlar = t.yildizlar.associate { y ->
                y.key to Offset(bosluk + y.x * (w - 2 * bosluk), bosluk + y.y * (h - 2 * bosluk))
            }
            val durumlar = t.yildizlar.associate { it.key to it.durum }
            Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                val dp1 = 1.dp.toPx()
                t.cizgiler.forEach { (a, b) ->
                    val pa = konumlar[a] ?: return@forEach
                    val pb = konumlar[b] ?: return@forEach
                    val ikisiBitti = durumlar[a] == YildizDurumu.BITTI && durumlar[b] == YildizDurumu.BITTI
                    drawLine(
                        color = if (ikisiBitti) renk.vurgu.copy(alpha = 0.85f) else ek.yildizSoluk.copy(alpha = 0.45f),
                        start = pa,
                        end = pb,
                        strokeWidth = if (ikisiBitti) 2 * dp1 else dp1,
                        pathEffect = if (ikisiBitti) null else PathEffect.dashPathEffect(floatArrayOf(5 * dp1, 6 * dp1)),
                    )
                }
                t.yildizlar.forEach { y ->
                    val c = konumlar.getValue(y.key)
                    when (y.durum) {
                        YildizDurumu.BITTI -> {
                            val hale = 26 * dp1
                            drawCircle(
                                Brush.radialGradient(listOf(renk.vurgu.copy(alpha = 0.55f * parilti), Color.Transparent), center = c, radius = hale),
                                radius = hale,
                                center = c,
                            )
                            drawPath(parilti(c, 11 * dp1), color = renk.vurgu)
                            drawCircle(Color.White.copy(alpha = 0.92f), radius = 2.2f * dp1, center = c)
                        }
                        YildizDurumu.TEKRAR -> {
                            drawCircle(ek.uyariKenar, radius = 7 * dp1, center = c, style = Stroke(1.5f * dp1))
                            drawCircle(ek.uyariKenar.copy(alpha = 0.8f), radius = 3 * dp1, center = c)
                        }
                        YildizDurumu.YARIM -> {
                            drawCircle(renk.vurgu.copy(alpha = 0.7f), radius = 7 * dp1, center = c, style = Stroke(1.5f * dp1))
                            drawCircle(renk.vurgu.copy(alpha = 0.7f), radius = 3 * dp1, center = c)
                        }
                        YildizDurumu.ACIK -> {
                            drawCircle(ek.yildizSoluk.copy(alpha = 0.35f), radius = 7 * dp1, center = c, style = Stroke(dp1))
                            drawCircle(ek.yildizSoluk.copy(alpha = 1f), radius = 3.2f * dp1, center = c)
                        }
                        YildizDurumu.KILITLI -> {
                            drawCircle(
                                ek.yildizSoluk.copy(alpha = 0.3f),
                                radius = 6 * dp1,
                                center = c,
                                style = Stroke(dp1, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * dp1, 2.5f * dp1))),
                            )
                            drawCircle(ek.yildizSoluk.copy(alpha = 0.6f), radius = 2.4f * dp1, center = c)
                        }
                    }
                }
            }
            // Dokunma hedefleri (≥48dp) ve TalkBack etiketleri.
            val yaricap = with(yogunluk) { 24.dp.toPx() }
            t.yildizlar.forEach { y ->
                val c = konumlar.getValue(y.key)
                val etiket = y.baslik + ", " + durumMetinleri.getValue(y.durum)
                Box(
                    Modifier
                        .offset { IntOffset((c.x - yaricap).roundToInt(), (c.y - yaricap).roundToInt()) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = etiket) { gorevAc(y.key) }
                        .semantics { contentDescription = etiket },
                )
            }
        }
        Text(
            stringResource(R.string.harita_ipucu),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SayfaNoktalari(liste: List<Takimyildizi>, secili: Int) {
    val karanlik = CirakRenkleri.ek.karanlik
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp).clearAndSetSemantics { },
        horizontalArrangement = Arrangement.Center,
    ) {
        liste.forEachIndexed { i, t ->
            val renk = modulRengi(t.renk, karanlik).vurgu
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(if (i == secili) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (i == secili) renk else renk.copy(alpha = 0.35f)),
            )
        }
    }
    Spacer(Modifier.height(4.dp))
}

/** Dört köşeli parıltı. */
private fun parilti(c: Offset, r: Float): Path = Path().apply {
    val k = r * 0.2f
    moveTo(c.x, c.y - r)
    quadraticTo(c.x + k, c.y - k, c.x + r, c.y)
    quadraticTo(c.x + k, c.y + k, c.x, c.y + r)
    quadraticTo(c.x - k, c.y + k, c.x - r, c.y)
    quadraticTo(c.x - k, c.y - k, c.x, c.y - r)
    close()
}
