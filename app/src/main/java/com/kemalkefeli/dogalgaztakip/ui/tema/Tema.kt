package com.kemalkefeli.dogalgaztakip.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/*
 * Mavi tema ("Okyanus" taslağı, 2026-12-09): açıkta soft mavi, karanlıkta navy.
 * Dinamik renk (Android 12+ duvar kağıdı renkleri) bilerek kapalı: uygulamayı gri/siyah-beyaz yapıyordu.
 * Taslaklar: https://claude.ai/artifact/MSVWQWEE9xT2tFK3Z6VJHt
 */

/** Material şemasında olmayan, grafik ve vurgu kartı renkleri. */
@Immutable
data class GazRenkleri(
    /** Ana ekrandaki vurgu kartının gradyanı (üst-sol → alt-sağ). */
    val vurguBaslangic: Color,
    val vurguBitis: Color,
    /** Vurgu kartı üstündeki yazılar. */
    val vurguYazi: Color,
    val vurguYaziSoluk: Color,
    /** Vurgu kartındaki halka: iz ve dolgu gradyanı. */
    val halkaIz: Color,
    val halkaBaslangic: Color,
    val halkaBitis: Color,
    /** Kartlar üstündeki çizgi grafik. */
    val cizgi: Color,
    val izgara: Color,
    /** Kademe durumu: dikkat (%80+) ve aşım. Güvenli durum mavi kalır. */
    val dikkat: Color,
    val asim: Color,
) {
    val vurguGradyani: Brush get() = Brush.linearGradient(listOf(vurguBaslangic, vurguBitis))
}

private val AcikGaz = GazRenkleri(
    vurguBaslangic = Color(0xFF5AB0FF),
    vurguBitis = Color(0xFF2E6FE0),
    vurguYazi = Color.White,
    vurguYaziSoluk = Color(0xFFE4F0FF),
    halkaIz = Color(0x47FFFFFF),
    halkaBaslangic = Color.White,
    halkaBitis = Color(0xFFD6E8FF),
    cizgi = Color(0xFF2E6FE0),
    izgara = Color(0xFF9AAACB),
    dikkat = Color(0xFFFFB74D),
    asim = Color(0xFFFF6B6B),
)

private val KoyuGaz = GazRenkleri(
    vurguBaslangic = Color(0xFF1E4C9A),
    vurguBitis = Color(0xFF0D2354),
    vurguYazi = Color.White,
    vurguYaziSoluk = Color(0xFFC3D6F7),
    halkaIz = Color(0x29FFFFFF),
    halkaBaslangic = Color(0xFFA9CCFF),
    halkaBitis = Color(0xFF5B9BFF),
    cizgi = Color(0xFF5B9BFF),
    izgara = Color(0xFF5D7299),
    dikkat = Color(0xFFFFC46B),
    asim = Color(0xFFFF7A7A),
)

private val Acik = lightColorScheme(
    primary = Color(0xFF2E6FE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE9FC),
    onPrimaryContainer = Color(0xFF0B2F6B),
    secondary = Color(0xFF4A7FC1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE9FC),
    onSecondaryContainer = Color(0xFF0F2242),
    tertiary = Color(0xFF2B8FC7),
    background = Color(0xFFF2F7FE),
    onBackground = Color(0xFF0F2242),
    surface = Color(0xFFF2F7FE),
    onSurface = Color(0xFF0F2242),
    surfaceVariant = Color(0xFFE3ECF8),
    onSurfaceVariant = Color(0xFF56698A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF7FAFF),
    surfaceContainerHighest = Color(0xFFE9F1FC),
    outline = Color(0xFF8A9BB8),
    outlineVariant = Color(0xFFD5E0F0),
    error = Color(0xFFC62828),
)

private val Koyu = darkColorScheme(
    primary = Color(0xFF8DBBFF),
    onPrimary = Color(0xFF07122A),
    primaryContainer = Color(0xFF1C3A72),
    onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFF9DB9E8),
    onSecondary = Color(0xFF07122A),
    secondaryContainer = Color(0xFF1C3A72),
    onSecondaryContainer = Color(0xFFD7E6FF),
    tertiary = Color(0xFF7CC4F0),
    background = Color(0xFF07122A),
    onBackground = Color(0xFFE8F0FF),
    surface = Color(0xFF07122A),
    onSurface = Color(0xFFE8F0FF),
    surfaceVariant = Color(0xFF1A2F57),
    onSurfaceVariant = Color(0xFF9DB1D6),
    surfaceContainerLowest = Color(0xFF050E22),
    surfaceContainerLow = Color(0xFF0C1C3E),
    surfaceContainer = Color(0xFF10224A),
    surfaceContainerHigh = Color(0xFF152A55),
    surfaceContainerHighest = Color(0xFF1A3160),
    outline = Color(0xFF5D7299),
    outlineVariant = Color(0xFF23396A),
    error = Color(0xFFFF8A80),
)

private val YerelGazRenkleri = staticCompositionLocalOf { AcikGaz }

object Gaz {
    val renkler: GazRenkleri
        @Composable @ReadOnlyComposable get() = YerelGazRenkleri.current
}

/** Kademe durum rengi: güvenli < %80 (tema mavisi), dikkat %80–100, aşım > %100. */
object DurumRenkleri {
    @Composable
    @ReadOnlyComposable
    fun oranIcin(oran: Double, guvenli: Color = MaterialTheme.colorScheme.primary): Color = when {
        oran > 1.0 -> Gaz.renkler.asim
        oran >= 0.8 -> Gaz.renkler.dikkat
        else -> guvenli
    }
}

@Composable
fun DogalgazTema(
    koyu: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(YerelGazRenkleri provides if (koyu) KoyuGaz else AcikGaz) {
        MaterialTheme(colorScheme = if (koyu) Koyu else Acik, content = content)
    }
}
