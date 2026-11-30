package com.eren.cirak.ui.bilesen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eren.cirak.R
import com.eren.cirak.alan.ZenginMetinCozucu
import com.eren.cirak.format.Enerji
import com.eren.cirak.ui.tema.CirakRenkleri
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/** Paket metinlerini `**kalın**` ve `` `kod` `` işaretleriyle gösterir. */
@Composable
fun ZenginMetin(
    metin: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    val kodZemin = MaterialTheme.colorScheme.surfaceContainerHighest
    val kodRenk = MaterialTheme.colorScheme.primary
    val annotated: AnnotatedString = remember(metin, kodZemin, kodRenk) {
        buildAnnotatedString {
            ZenginMetinCozucu.coz(metin).forEach { p ->
                val stil = SpanStyle(
                    fontWeight = if (p.kalin) FontWeight.SemiBold else null,
                    fontFamily = if (p.kod) FontFamily.Monospace else null,
                    background = if (p.kod) kodZemin else Color.Unspecified,
                    color = if (p.kod) kodRenk else Color.Unspecified,
                )
                withStyle(stil) { append(if (p.kod) " ${p.metin} " else p.metin) }
            }
        }
    }
    Text(annotated, modifier = modifier, style = style, color = color, textAlign = textAlign)
}

/** Turuncu uyarı kutusu ("hiçbir ayarı değiştirme" gibi). */
@Composable
fun UyariKutusu(metin: String, modifier: Modifier = Modifier) {
    val ek = CirakRenkleri.ek
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ek.uyariZemin,
        contentColor = ek.uyariIcerik,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, ek.uyariKenar.copy(alpha = 0.6f)),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ek.uyariKenar)
            Spacer(Modifier.width(12.dp))
            ZenginMetin(metin, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun KucukCip(metin: String, simge: ImageVector? = null, renk: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = renk) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (simge != null) {
                Icon(simge, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
            }
            Text(metin, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun SureCipi(dk: Int) = KucukCip(stringResource(R.string.sure_dk, dk), Icons.Outlined.Schedule)

@Composable
fun CihazCipi(cihaz: String) {
    val (metin, simge) = when (cihaz) {
        "telefon" -> stringResource(R.string.cihaz_telefon) to Icons.Outlined.PhoneAndroid
        "pc" -> stringResource(R.string.cihaz_pc) to Icons.Outlined.DesktopWindows
        "modem" -> stringResource(R.string.cihaz_modem) to Icons.Outlined.Router
        "kagit" -> stringResource(R.string.cihaz_kagit) to Icons.Outlined.EditNote
        else -> cihaz to Icons.AutoMirrored.Outlined.Label
    }
    KucukCip(metin, simge)
}

@Composable
fun ModulNoktasi(renk: Color, boyut: Dp = 10.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(boyut).clip(CircleShape).background(renk))
}

@Composable
fun enerjiAdi(enerji: Enerji): String = stringResource(
    when (enerji) {
        Enerji.YORGUN -> R.string.enerji_yorgun
        Enerji.NORMAL -> R.string.enerji_normal
        Enerji.ENERJIK -> R.string.enerji_enerjik
    },
)

/** Boş durumlar için ortalanmış, sakin bir mesaj. */
@Composable
fun BosDurum(simge: ImageVector, metin: String, modifier: Modifier = Modifier, altIcerik: @Composable () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(simge, contentDescription = null, modifier = Modifier.size(48.dp), tint = CirakRenkleri.ek.yildiz)
        Text(
            metin,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        altIcerik()
    }
}

/** Gece gökyüzü hissi için soluk, sabit tohumlu bir yıldız alanı. */
@Composable
fun YildizliArkaPlan(
    modifier: Modifier = Modifier,
    yildizSayisi: Int = 70,
    tohum: Int = 18_30,
    /** 0–1: haritada arka plan, görev yıldızlarıyla karışmasın diye söndürülür. */
    parlaklik: Float = 1f,
    parlakYildizlar: Boolean = true,
) {
    // Gündüz temasında yıldızlar beyaz zeminde toz gibi durur; yalnızca gece çizilir.
    if (!CirakRenkleri.ek.karanlik) return
    val renk = CirakRenkleri.ek.yildizSoluk
    val parlak = CirakRenkleri.ek.yildiz
    val yildizlar = remember(yildizSayisi, tohum) {
        val r = Random(tohum)
        List(yildizSayisi) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) }
    }
    Canvas(modifier.fillMaxSize().clearAndSetSemantics { }) {
        yildizlar.forEachIndexed { i, (x, y, b) ->
            val parlakMi = parlakYildizlar && i % 11 == 0
            drawCircle(
                color = if (parlakMi) parlak.copy(alpha = 0.55f * parlaklik) else renk.copy(alpha = renk.alpha * parlaklik),
                radius = (if (parlakMi) 1.8f else 0.6f + b * 1.1f) * density,
                center = Offset(x * size.width, y * size.height),
            )
        }
    }
}

private val TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun tarihMetni(epochMs: Long, bolge: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMs).atZone(bolge).toLocalDate().format(TARIH)

fun tarihMetni(tarih: LocalDate): String = tarih.format(TARIH)

/** 161000 ms → "2:41" */
fun geriSayimMetni(ms: Long): String {
    val sn = ((ms + 999) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sn / 60, sn % 60)
}

fun Modifier.erisimEtiketi(etiket: String): Modifier = semantics { contentDescription = etiket }

object Pano {
    fun oku(context: Context): String? {
        val pano = context.getSystemService(ClipboardManager::class.java) ?: return null
        val klip = pano.primaryClip ?: return null
        if (klip.itemCount == 0) return null
        return klip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    }

    fun yaz(context: Context, etiket: String, metin: String) {
        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(etiket, metin))
    }
}
