package com.eren.cirak.ui.oynatici

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eren.cirak.R
import com.eren.cirak.alan.GirisDenetimi
import com.eren.cirak.alan.HikayeSablonu
import com.eren.cirak.format.GirisKontrol
import com.eren.cirak.format.HassasAlan
import com.eren.cirak.format.KesifKontrol
import com.eren.cirak.format.SenaryoKontrol
import com.eren.cirak.format.SoruKontrol
import com.eren.cirak.format.UygulamaKontrol
import com.eren.cirak.ui.bilesen.ZenginMetin
import com.eren.cirak.ui.tema.CirakRenkleri
import com.eren.cirak.veri.IlerlemeEntity
import com.eren.cirak.veri.SoruSonucu
import com.eren.cirak.veri.haritaCoz

// ---------------------------------------------------------------- uygulama

@Composable
fun UygulamaGirdisi(
    k: UygulamaKontrol,
    yerel: Yerel,
    bitti: Boolean,
    kayitliNot: String?,
    onIsaret: (Int) -> Unit,
    onNot: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        k.liste.forEachIndexed { i, madde ->
            val isaretli = bitti || i in yerel.isaretler
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .toggleable(value = isaretli, enabled = !bitti, role = Role.Checkbox, onValueChange = { onIsaret(i) })
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = isaretli, onCheckedChange = null, enabled = !bitti)
                Spacer(Modifier.width(12.dp))
                ZenginMetin(madde, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (bitti) {
            kayitliNot?.let { NotGosterimi(it) }
        } else if (k.notIstemi != null || k.notZorunlu) {
            NotAlani(k.notIstemi, k.notZorunlu, yerel.not, onNot)
        }
    }
}

// ---------------------------------------------------------------- soru

@Composable
fun SoruGirdisi(
    k: SoruKontrol,
    yerel: Yerel,
    bitti: Boolean,
    ilerleme: IlerlemeEntity?,
    ipucuVar: Boolean,
    onSecim: (Int) -> Unit,
) {
    val cevapGorunsun = bitti || yerel.soruSonucu == SoruSonucu.YANLIS_BITTI
    val basari = CirakRenkleri.ek.basari
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ZenginMetin(k.soru, style = MaterialTheme.typography.titleMedium)
        if (k.coklu) {
            Text(stringResource(R.string.coklu_secim), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        k.secenekler.forEachIndexed { i, secenek ->
            val secili = i in yerel.secimler
            val dogru = i in k.dogru
            val (zemin, kenar) = when {
                cevapGorunsun && dogru -> basari.copy(alpha = 0.14f) to basari
                cevapGorunsun && secili -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                secili -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.outlineVariant
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = zemin,
                border = BorderStroke(1.dp, kenar),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .selectable(
                        selected = secili,
                        enabled = !cevapGorunsun && !yerel.mesgul,
                        role = if (k.coklu) Role.Checkbox else Role.RadioButton,
                        onClick = { onSecim(i) },
                    ),
            ) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (k.coklu) {
                        Checkbox(checked = secili, onCheckedChange = null, enabled = !cevapGorunsun)
                    } else {
                        RadioButton(selected = secili, onClick = null, enabled = !cevapGorunsun)
                    }
                    Spacer(Modifier.width(10.dp))
                    ZenginMetin(secenek, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (cevapGorunsun && dogru) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = basari)
                    if (cevapGorunsun && secili && !dogru) Icon(Icons.Outlined.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        when (yerel.soruSonucu) {
            SoruSonucu.TEKRAR_DENE -> Text(
                stringResource(if (ipucuVar) R.string.soru_yanlis_ilk else R.string.soru_yanlis_ilk_ipucsuz),
                style = MaterialTheme.typography.bodyLarge,
                color = CirakRenkleri.ek.uyariIcerik,
            )
            SoruSonucu.DOGRU -> Text(stringResource(R.string.soru_dogru), style = MaterialTheme.typography.titleMedium, color = basari)
            SoruSonucu.YANLIS_BITTI -> Text(stringResource(R.string.soru_yanlis_son), style = MaterialTheme.typography.bodyLarge)
            null -> Unit
        }
    }
}

// ---------------------------------------------------------------- giriş

@Composable
fun GirisGirdisi(
    k: GirisKontrol,
    yerel: Yerel,
    bitti: Boolean,
    ilerleme: IlerlemeEntity?,
    onDegistir: (String, String) -> Unit,
    onNot: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (bitti) {
            val kayitli = haritaCoz(ilerleme?.girislerJson)
            Text(stringResource(R.string.girdigin_degerler), style = MaterialTheme.typography.titleSmall)
            k.alanlar.forEach { a ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(a.etiket + ": ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        kayitli[a.id] ?: HikayeSablonu.GIZLI,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            ilerleme?.notMetni?.let { NotGosterimi(it) }
            return@Column
        }
        k.alanlar.forEach { a ->
            val deger = yerel.girisler[a.id].orEmpty()
            val sonuc = GirisDenetimi.denetle(a, deger)
            val hata = yerel.girisDenendi && sonuc != GirisDenetimi.Sonuc.UYGUN
            val destek: @Composable () -> Unit = {
                when {
                    sonuc == GirisDenetimi.Sonuc.UYGUN ->
                        Text(stringResource(R.string.bicim_dogru), color = CirakRenkleri.ek.basari)
                    sonuc == GirisDenetimi.Sonuc.UYMUYOR && (yerel.girisDenendi || deger.trim().length >= 4) ->
                        Text(a.ornek?.let { stringResource(R.string.bicim_yanlis, it) } ?: stringResource(R.string.bicim_yanlis_ornegsiz))
                    sonuc == GirisDenetimi.Sonuc.BOS && yerel.girisDenendi -> Text(stringResource(R.string.bicim_bos))
                    !a.saklanir -> Text(stringResource(R.string.gizli_alan))
                }
            }
            if (!a.saklanir && HassasAlan.mi(a)) {
                // Şifre gibi alanlar ekranda gizlenir; değer zaten hiçbir yere kaydedilmez.
                val durum = rememberTextFieldState(deger)
                LaunchedEffect(durum) { snapshotFlow { durum.text.toString() }.collect { onDegistir(a.id, it) } }
                OutlinedSecureTextField(
                    state = durum,
                    label = { Text(a.etiket) },
                    supportingText = destek,
                    isError = hata,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                OutlinedTextField(
                    value = deger,
                    onValueChange = { onDegistir(a.id, it) },
                    label = { Text(a.etiket) },
                    placeholder = a.ornek?.let { ornek -> { Text(ornek) } },
                    singleLine = true,
                    isError = hata,
                    supportingText = destek,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Text(
            stringResource(R.string.bicim_notu),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        k.notIstemi?.let { NotAlani(it, zorunlu = false, deger = yerel.not, onNot = onNot) }
    }
}

// ---------------------------------------------------------------- keşif

@Composable
fun KesifGirdisi(k: KesifKontrol, yerel: Yerel, bitti: Boolean, kayitliNot: String?, onNot: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ZenginMetin(k.notIstemi, style = MaterialTheme.typography.titleMedium)
        if (bitti) {
            kayitliNot?.let { NotGosterimi(it) }
        } else {
            val uzunluk = yerel.not.trim().length
            val yeterli = uzunluk >= k.enAzKarakter
            OutlinedTextField(
                value = yerel.not,
                onValueChange = onNot,
                minLines = 5,
                label = { Text(stringResource(R.string.not_zorunlu)) },
                supportingText = {
                    Text(
                        stringResource(R.string.karakter_sayaci, uzunluk, k.enAzKarakter),
                        color = if (yeterli) CirakRenkleri.ek.basari else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---------------------------------------------------------------- senaryo

@Composable
fun SenaryoBolumu(k: SenaryoKontrol, yerel: Yerel, bitti: Boolean, kayitliPuan: Int?, onSec: (Int) -> Unit) {
    val oturum = yerel.senaryo
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (bitti && (oturum == null || oturum.gecmis.isEmpty())) {
            SenaryoSonucKarti(gecti = true, puan = kayitliPuan)
            return@Column
        }
        oturum?.gecmis?.forEach { adim ->
            Balon(musteri = true, metin = adim.musteri)
            Balon(musteri = false, metin = adim.cevap)
            adim.geriBildirim?.let { GeriBildirim(it) }
        }
        val dugum = oturum?.dugumId?.let { id -> k.dugumler.firstOrNull { it.id == id } }
        if (dugum != null && yerel.senaryoGecti == null) {
            Balon(musteri = true, metin = dugum.musteri)
            dugum.secenekler.forEachIndexed { i, s ->
                Surface(
                    onClick = { onSec(i) },
                    enabled = !yerel.mesgul,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ZenginMetin(s.metin, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                }
            }
        }
        yerel.senaryoGecti?.let { gecti -> SenaryoSonucKarti(gecti, oturum?.puan) }
    }
}

@Composable
private fun Balon(musteri: Boolean, metin: String) {
    val kose = 20.dp
    val sekil = if (musteri) {
        RoundedCornerShape(topStart = 4.dp, topEnd = kose, bottomEnd = kose, bottomStart = kose)
    } else {
        RoundedCornerShape(topStart = kose, topEnd = 4.dp, bottomEnd = kose, bottomStart = kose)
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (musteri) Alignment.Start else Alignment.End,
    ) {
        Text(
            stringResource(if (musteri) R.string.senaryo_musteri else R.string.senaryo_sen),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
        Surface(
            shape = sekil,
            color = if (musteri) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (musteri) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            ZenginMetin(metin, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun GeriBildirim(metin: String) {
    ZenginMetin(
        metin,
        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Composable
private fun SenaryoSonucKarti(gecti: Boolean, puan: Int?) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (gecti) CirakRenkleri.ek.basari.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(if (gecti) R.string.senaryo_gecti else R.string.senaryo_kaldi),
                style = MaterialTheme.typography.titleMedium,
            )
            if (puan != null) {
                Text(stringResource(R.string.senaryo_puan, puan), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- notlar

@Composable
private fun NotAlani(istem: String?, zorunlu: Boolean, deger: String, onNot: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
        istem?.let { ZenginMetin(it, style = MaterialTheme.typography.bodyLarge) }
        OutlinedTextField(
            value = deger,
            onValueChange = onNot,
            minLines = 2,
            label = { Text(stringResource(if (zorunlu) R.string.not_zorunlu else R.string.not_istege_bagli)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NotGosterimi(not: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.notun), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(not, style = MaterialTheme.typography.bodyMedium, color = Color.Unspecified)
        }
    }
}
