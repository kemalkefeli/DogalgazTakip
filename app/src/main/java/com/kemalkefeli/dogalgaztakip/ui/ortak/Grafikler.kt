package com.kemalkefeli.dogalgaztakip.ui.ortak

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Kademe halkası: [oran] = Kademe-1 sınırının ne kadarı kullanıldı (0..1+), gradyanlı dolgu.
 * [tahminOrani] verilirse ay sonu tahmini halkanın üstünde ince bir çentikle gösterilir.
 * Halka 1'i geçerse dolgu [asimRengi]ne döner. Ortadaki içerik [icerik].
 */
@Composable
fun KademeHalkasi(
    oran: Float,
    tahminOrani: Float?,
    izRengi: Color,
    dolguRenkleri: List<Color>,
    centikRengi: Color,
    modifier: Modifier = Modifier,
    boyut: Dp = 200.dp,
    kalinlik: Dp = 16.dp,
    asimRengi: Color? = null,
    icerik: @Composable () -> Unit,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(oran) {
        anim.animateTo(oran.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing))
    }
    val tahmin by animateFloatAsState(
        targetValue = tahminOrani?.coerceIn(0f, 1f) ?: 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "tahmin",
    )
    Box(modifier.size(boyut), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(boyut)) {
            val k = kalinlik.toPx()
            val yay = Size(size.width - k, size.height - k)
            val sol = Offset(k / 2, k / 2)
            drawArc(izRengi, 0f, 360f, false, sol, yay, style = Stroke(k))
            val renkler = if (oran > 1f && asimRengi != null) listOf(asimRengi, asimRengi) else dolguRenkleri
            rotate(-90f) {
                // Sweep gradyanı 0°'den başlar; döndürülmüş tuvalde tepe noktası 0° olur.
                drawArc(
                    brush = Brush.sweepGradient(renkler + renkler.first()),
                    startAngle = 0f,
                    sweepAngle = 360f * anim.value,
                    useCenter = false,
                    topLeft = sol,
                    size = yay,
                    style = Stroke(k, cap = StrokeCap.Round),
                )
                if (tahminOrani != null && tahmin > 0f) {
                    drawArc(
                        color = centikRengi,
                        startAngle = 360f * tahmin - 1f,
                        sweepAngle = 2f,
                        useCenter = false,
                        topLeft = Offset(sol.x - k * 0.35f, sol.y - k * 0.35f),
                        size = Size(yay.width + k * 0.7f, yay.height + k * 0.7f),
                        style = Stroke(k * 1.7f),
                    )
                }
            }
        }
        icerik()
    }
}

/**
 * Yumuşak (Catmull-Rom → Bezier) çizgi grafik, altı dikey gradyanla dolu.
 * [esik] verilirse kesikli yatay çizgi (ör. Kademe-1 günlük limiti) çizilir; [vurgular] true olan
 * noktalar [vurguRengi] ile işaretlenir (ör. Kademe-2'ye düşen fatura).
 */
@Composable
fun GradyanCizgiGrafik(
    degerler: List<Double>,
    cizgiRengi: Color,
    izgaraRengi: Color,
    noktaIcRengi: Color,
    modifier: Modifier = Modifier,
    esik: Double? = null,
    vurgular: List<Boolean> = emptyList(),
    vurguRengi: Color = cizgiRengi,
    /** Noktaların yatay konumu (ör. gün sayısı); verilmezse eşit aralıklı dizilir. */
    xKonumlari: List<Double>? = null,
) {
    if (degerler.isEmpty()) return
    val ciz = remember { Animatable(0f) }
    LaunchedEffect(degerler) { ciz.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }

    Canvas(modifier) {
        val ust = 10.dp.toPx()
        val alt = 6.dp.toPx()
        val yan = 6.dp.toPx()
        val enBuyuk = (listOfNotNull(degerler.max(), esik).max() * 1.15).takeIf { it > 0 } ?: 1.0
        val enKucuk = 0.0
        val h = size.height - ust - alt
        val w = size.width - 2 * yan
        fun y(d: Double) = (ust + h - ((d - enKucuk) / (enBuyuk - enKucuk) * h)).toFloat()
        val xler = xKonumlari?.takeIf { it.size == degerler.size }
            ?: degerler.indices.map { it.toDouble() }
        val xMin = xler.min()
        val xAralik = xler.max() - xMin
        val noktalar = degerler.mapIndexed { i, d ->
            val x = if (xAralik <= 0.0) size.width / 2 else yan + (w * (xler[i] - xMin) / xAralik).toFloat()
            Offset(x, y(d))
        }

        // Ekrana soldan sağa açılarak gelir.
        val gorunenGenislik = size.width * ciz.value
        val cizgi = Path().apply {
            moveTo(noktalar[0].x, noktalar[0].y)
            for (i in 0 until noktalar.size - 1) {
                val p0 = noktalar.getOrElse(i - 1) { noktalar[i] }
                val p1 = noktalar[i]
                val p2 = noktalar[i + 1]
                val p3 = noktalar.getOrElse(i + 2) { p2 }
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                    p2.x, p2.y,
                )
            }
        }
        val alan = Path().apply {
            addPath(cizgi)
            lineTo(noktalar.last().x, size.height)
            lineTo(noktalar.first().x, size.height)
            close()
        }

        esik?.let {
            val ey = y(it)
            drawLine(
                izgaraRengi, Offset(0f, ey), Offset(size.width, ey), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        }
        clipRect(right = gorunenGenislik) {
            drawPath(
                alan,
                Brush.verticalGradient(
                    listOf(cizgiRengi.copy(alpha = 0.45f), cizgiRengi.copy(alpha = 0f)),
                    startY = ust,
                    endY = size.height,
                ),
            )
            drawPath(cizgi, cizgiRengi, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            noktalar.forEachIndexed { i, n ->
                val vurgu = vurgular.getOrElse(i) { false }
                // Her okuma aralığı bir nokta; son nokta ve vurgulular biraz daha büyük.
                val r = if (vurgu || i == noktalar.lastIndex) 5.dp.toPx() else 3.5.dp.toPx()
                drawCircle(noktaIcRengi, r, n)
                drawCircle(if (vurgu) vurguRengi else cizgiRengi, r, n, style = Stroke(2.5.dp.toPx()))
            }
        }
    }
}
