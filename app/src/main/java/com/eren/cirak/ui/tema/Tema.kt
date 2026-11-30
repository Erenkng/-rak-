package com.eren.cirak.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eren.cirak.format.Enerji
import com.eren.cirak.veri.TemaSecimi

// Material 3 Expressive: MaterialExpressiveTheme ve MotionScheme.expressive() material3 1.5.0'da
// stabil (opt-in gerektirmiyor). LoadingIndicator ve MaterialShapes hâlâ deneysel olduğu için
// uygulamada kullanılmadı; yerlerine standart CircularProgressIndicator ve Canvas çizimleri var.

/** Gece gökyüzü: çok koyu lacivert zemin. Nötr tonlar bu tohumdan üretilir. */
private const val GECE_TOHUMU = 0xFF1C2A66.toInt()

/** Aktif modül yokken kullanılan vurgu: yumuşak yıldız mavisi. */
const val VARSAYILAN_VURGU = "#8AA8FF"

private const val YILDIZ_SARISI = 0xFFFFE6A0.toInt()
private const val UYARI_TURUNCUSU = 0xFFFF9F43.toInt()
private const val BASARI_YESILI = 0xFF4FC38A.toInt()

private val ENERJI_TOHUMLARI = mapOf(
    Enerji.YORGUN to 0xFFA99BFF.toInt(),
    Enerji.NORMAL to 0xFF4FC3A1.toInt(),
    Enerji.ENERJIK to 0xFFFFB86B.toInt(),
)

@Immutable
data class EnerjiRengi(val vurgu: Color, val kap: Color, val kapIcerik: Color)

@Immutable
data class EkRenkler(
    val karanlik: Boolean,
    val yildiz: Color,
    val yildizSoluk: Color,
    val uyariZemin: Color,
    val uyariIcerik: Color,
    val uyariKenar: Color,
    val basari: Color,
    val enerji: Map<Enerji, EnerjiRengi>,
)

val LocalEkRenkler = staticCompositionLocalOf<EkRenkler> { error("CirakTemasi dışında") }

object CirakRenkleri {
    val ek: EkRenkler
        @Composable get() = LocalEkRenkler.current
}

/** Bir modül renginin temaya uygun tonları. */
@Immutable
data class ModulRengi(val vurgu: Color, val kap: Color, val kapIcerik: Color, val ham: Color)

fun modulRengi(hex: String, karanlik: Boolean): ModulRengi {
    val argb = RenkBilimi.hexArgb(hex)
    fun t(ton: Double) = Color(RenkBilimi.ton(argb, ton, enFazlaKroma = 70.0))
    return if (karanlik) ModulRengi(t(80.0), Color(RenkBilimi.ton(argb, 26.0, enFazlaKroma = 30.0)), t(92.0), Color(argb))
    else ModulRengi(t(40.0), Color(RenkBilimi.ton(argb, 92.0, enFazlaKroma = 30.0)), t(10.0), Color(argb))
}

fun renkSemasi(vurguHex: String, karanlik: Boolean): ColorScheme {
    val v = RenkBilimi.hexArgb(vurguHex)
    fun p(t: Double) = Color(RenkBilimi.ton(v, t, enFazlaKroma = 64.0))
    // Kaplar (container) daha düşük kromayla: geniş alanlarda renk bağırmasın.
    fun pk(t: Double) = Color(RenkBilimi.ton(v, t, enFazlaKroma = 30.0))
    fun tk(t: Double) = Color(RenkBilimi.ton(v, t, enFazlaKroma = 22.0, ozKaydir = 60.0))
    fun s(t: Double) = Color(RenkBilimi.ton(v, t, kromaCarpani = 0.35, enFazlaKroma = 22.0))
    fun te(t: Double) = Color(RenkBilimi.ton(v, t, enFazlaKroma = 40.0, ozKaydir = 60.0))
    fun n(t: Double) = Color(RenkBilimi.ton(GECE_TOHUMU, t, enFazlaKroma = 9.0))
    fun nv(t: Double) = Color(RenkBilimi.ton(GECE_TOHUMU, t, enFazlaKroma = 16.0))
    return if (karanlik) {
        darkColorScheme(
            primary = p(80.0), onPrimary = p(20.0), primaryContainer = pk(28.0), onPrimaryContainer = p(92.0),
            inversePrimary = p(40.0),
            secondary = s(80.0), onSecondary = s(20.0), secondaryContainer = s(28.0), onSecondaryContainer = s(90.0),
            tertiary = te(80.0), onTertiary = te(20.0), tertiaryContainer = tk(26.0), onTertiaryContainer = te(92.0),
            background = n(4.0), onBackground = n(92.0),
            surface = n(4.0), onSurface = n(92.0),
            surfaceVariant = nv(28.0), onSurfaceVariant = nv(80.0),
            surfaceTint = p(80.0),
            inverseSurface = n(90.0), inverseOnSurface = n(20.0),
            outline = nv(60.0), outlineVariant = nv(28.0),
            surfaceDim = n(4.0), surfaceBright = n(22.0),
            surfaceContainerLowest = n(2.0), surfaceContainerLow = n(8.0), surfaceContainer = n(11.0),
            surfaceContainerHigh = n(15.0), surfaceContainerHighest = n(20.0),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = p(40.0), onPrimary = Color.White, primaryContainer = pk(92.0), onPrimaryContainer = p(10.0),
            inversePrimary = p(80.0),
            secondary = s(40.0), onSecondary = Color.White, secondaryContainer = s(90.0), onSecondaryContainer = s(10.0),
            tertiary = te(40.0), onTertiary = Color.White, tertiaryContainer = tk(93.0), onTertiaryContainer = te(10.0),
            background = n(98.0), onBackground = n(10.0),
            surface = n(98.0), onSurface = n(10.0),
            surfaceVariant = nv(90.0), onSurfaceVariant = nv(30.0),
            surfaceTint = p(40.0),
            inverseSurface = n(20.0), inverseOnSurface = n(95.0),
            outline = nv(50.0), outlineVariant = nv(80.0),
            surfaceDim = n(87.0), surfaceBright = n(98.0),
            surfaceContainerLowest = Color.White, surfaceContainerLow = n(96.0), surfaceContainer = n(94.0),
            surfaceContainerHigh = n(92.0), surfaceContainerHighest = n(90.0),
            error = Color(0xFFBA1A1A), onError = Color.White,
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
            scrim = Color.Black,
        )
    }
}

private fun ekRenkler(karanlik: Boolean): EkRenkler {
    fun t(argb: Int, ton: Double, kroma: Double = 70.0) = Color(RenkBilimi.ton(argb, ton, enFazlaKroma = kroma))
    return EkRenkler(
        karanlik = karanlik,
        yildiz = if (karanlik) t(YILDIZ_SARISI, 92.0) else t(YILDIZ_SARISI, 70.0),
        yildizSoluk = if (karanlik) Color(0x55AFC2FF) else Color(0x557080B0),
        uyariZemin = if (karanlik) t(UYARI_TURUNCUSU, 18.0, 40.0) else t(UYARI_TURUNCUSU, 95.0, 30.0),
        uyariIcerik = if (karanlik) t(UYARI_TURUNCUSU, 88.0) else t(UYARI_TURUNCUSU, 25.0),
        uyariKenar = if (karanlik) t(UYARI_TURUNCUSU, 70.0) else t(UYARI_TURUNCUSU, 55.0),
        basari = if (karanlik) t(BASARI_YESILI, 80.0) else t(BASARI_YESILI, 40.0),
        enerji = ENERJI_TOHUMLARI.mapValues { (_, argb) ->
            if (karanlik) EnerjiRengi(t(argb, 82.0), t(argb, 18.0, 16.0), t(argb, 94.0, 12.0))
            else EnerjiRengi(t(argb, 40.0), t(argb, 94.0, 16.0), t(argb, 12.0, 20.0))
        },
    )
}

private val Sekiller = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun karanlikMi(tema: TemaSecimi): Boolean = when (tema) {
    TemaSecimi.KOYU -> true
    TemaSecimi.ACIK -> false
    TemaSecimi.SISTEM -> isSystemInDarkTheme()
}

/**
 * Uygulama teması. [vurgu] aktif modülün rengidir (#RRGGBB); verilmezse yıldız mavisi kullanılır.
 * Koyu tema varsayılandır.
 */
@Composable
fun CirakTemasi(
    karanlik: Boolean,
    vurgu: String? = null,
    content: @Composable () -> Unit,
) {
    val hex = vurgu ?: VARSAYILAN_VURGU
    val sema = remember(hex, karanlik) { renkSemasi(hex, karanlik) }
    val ek = remember(karanlik) { ekRenkler(karanlik) }
    CompositionLocalProvider(LocalEkRenkler provides ek) {
        MaterialExpressiveTheme(
            colorScheme = sema,
            motionScheme = MotionScheme.expressive(),
            shapes = Sekiller,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
}

/** İç içe kullanım: mevcut temanın karanlık/açık durumunu koruyup vurguyu değiştirir. */
@Composable
fun ModulTemasi(renk: String?, content: @Composable () -> Unit) {
    CirakTemasi(karanlik = CirakRenkleri.ek.karanlik, vurgu = renk, content = content)
}
