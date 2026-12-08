package com.kemalkefeli.dogalgaztakip.ui.tema

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Kademe durum renkleri: yeşil < %80, sarı %80–100, kırmızı > %100. */
object DurumRenkleri {
    val guvenli = Color(0xFF2E7D32)
    val dikkat = Color(0xFFF9A825)
    val asim = Color(0xFFC62828)

    fun oranIcin(oran: Double): Color = when {
        oran > 1.0 -> asim
        oran >= 0.8 -> dikkat
        else -> guvenli
    }
}

private val Acik = lightColorScheme(
    primary = Color(0xFF0D47A1),
    secondary = Color(0xFF00897B),
    tertiary = Color(0xFFEF6C00),
)

private val Koyu = darkColorScheme(
    primary = Color(0xFF90CAF9),
    secondary = Color(0xFF80CBC4),
    tertiary = Color(0xFFFFB74D),
)

@Composable
fun DogalgazTema(
    koyu: Boolean = isSystemInDarkTheme(),
    dinamikRenk: Boolean = true,
    content: @Composable () -> Unit,
) {
    val renkler = when {
        dinamikRenk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (koyu) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        koyu -> Koyu
        else -> Acik
    }
    MaterialTheme(colorScheme = renkler, content = content)
}
