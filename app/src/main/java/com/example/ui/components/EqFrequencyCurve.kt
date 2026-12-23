package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSpectrumFrame
import com.example.audio.EqCatalog
import com.example.audio.EqualizerSettings
import com.example.ui.theme.AcidLime
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.NebulaOutline
import com.example.ui.theme.Ultraviolet
import kotlin.math.log10
import kotlin.math.pow

/**
 * Studio-grade interactive frequency response curve showing the exact mathematical
 * combined magnitude transfer function of the 10-band biquad EQ chain (+ Bass Boost),
 * layered over a live reactive FFT spectrum silhouette.
 */
@Composable
fun EqFrequencyCurve(
    settings: EqualizerSettings,
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val padH = 12.dp.toPx()
        val usableH = h - padH * 2f
        val minFreqLog = log10(20f)
        val maxFreqLog = log10(20000f)

        fun dbToY(db: Float): Float {
            val norm = ((db + 15f) / 30f).coerceIn(0f, 1f)
            return padH + (1f - norm) * usableH
        }

        fun freqToX(freq: Float): Float {
            val norm = ((log10(freq.coerceIn(20f, 20000f)) - minFreqLog) / (maxFreqLog - minFreqLog))
            return norm * w
        }

        // Horizontal dB reference lines (+12, +6, 0, -6, -12)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        listOf(-12f, -6f, 0f, 6f, 12f).forEach { db ->
            val y = dbToY(db)
            drawLine(
                color = if (db == 0f) Ultraviolet.copy(alpha = 0.65f) else NebulaOutline.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (db == 0f) 1.5.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (db == 0f) null else dash
            )
        }

        // Background live FFT silhouette
        if (isPlaying) {
            val specPath = Path().apply {
                moveTo(0f, h)
                val count = spectrum.bands.size
                for (i in 0 until count) {
                    val x = (i.toFloat() / (count - 1)) * w
                    val y = h - spectrum.bands[i] * (h * 0.72f)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = specPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        HyperMagenta.copy(alpha = 0.24f),
                        ElectricCyan.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                )
            )
        }

        // Compute combined biquad EQ magnitude curve
        val samples = 72
        val curvePath = Path()
        val fillPath = Path()
        val zeroY = dbToY(0f)
        fillPath.moveTo(0f, zeroY)

        for (i in 0..samples) {
            val frac = i.toFloat() / samples
            val freq = 10f.pow(minFreqLog + frac * (maxFreqLog - minFreqLog))
            val db = EqCatalog.computeCombinedResponseDb(freq, settings)
            val x = frac * w
            val y = dbToY(db)
            if (i == 0) {
                curvePath.moveTo(x, y)
            } else {
                curvePath.lineTo(x, y)
            }
            fillPath.lineTo(x, y)
        }
        fillPath.lineTo(w, zeroY)
        fillPath.close()

        val activeAlpha = if (settings.enabled) 1f else 0.32f
        val curveGradient = Brush.horizontalGradient(
            colors = listOf(HyperMagenta, Ultraviolet, ElectricCyan, AcidLime)
        )

        drawPath(
            path = fillPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    HyperMagenta.copy(alpha = 0.22f * activeAlpha),
                    Ultraviolet.copy(alpha = 0.20f * activeAlpha),
                    ElectricCyan.copy(alpha = 0.24f * activeAlpha),
                    AcidLime.copy(alpha = 0.22f * activeAlpha)
                )
            )
        )
        // Outer glow stroke
        drawPath(
            path = curvePath,
            brush = curveGradient,
            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
            alpha = 0.22f * activeAlpha
        )
        // Crisp main line
        drawPath(
            path = curvePath,
            brush = curveGradient,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
            alpha = activeAlpha
        )

        // Plot nodes for each of the 10 bands
        EqCatalog.bands.forEachIndexed { idx, band ->
            val x = freqToX(band.frequencyHz)
            val gainDb = if (settings.enabled) settings.gainsDb.getOrElse(idx) { 0f } else 0f
            val y = dbToY(gainDb + if (settings.enabled) settings.preampDb else 0f)
            val nodeColor = when {
                idx <= 2 -> HyperMagenta
                idx <= 6 -> ElectricCyan
                else -> AcidLime
            }
            drawCircle(
                color = nodeColor.copy(alpha = 0.35f * activeAlpha),
                radius = 7.dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = nodeColor.copy(alpha = activeAlpha),
                radius = 3.5.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
