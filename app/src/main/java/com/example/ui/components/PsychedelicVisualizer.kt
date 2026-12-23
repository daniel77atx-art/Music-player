package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSpectrumFrame
import com.example.audio.VisualizerMode
import com.example.ui.theme.AcidLime
import com.example.ui.theme.CoralGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.Ultraviolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Full-screen subtle psychedelic aurora backdrop woven into the theme of every screen.
 * Reacts continuously to live bass, mid, and treble energy from the audio engine.
 */
@Composable
fun AmbientPsychedelicBackdrop(
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val transition = rememberInfiniteTransition(label = "ambient_drift")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(bg)
        val w = size.width
        val h = size.height
        val energy = if (isPlaying) 1f else 0.35f
        val bassBoost = spectrum.bassEnergy * 0.45f * energy
        val midBoost = spectrum.midEnergy * 0.35f * energy
        val trebleBoost = spectrum.trebleEnergy * 0.3f * energy

        val cyanCenter = Offset(
            x = w * (0.2f + 0.14f * cos(drift)),
            y = h * (0.18f + 0.08f * sin(drift * 1.3f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricCyan.copy(alpha = (0.16f + bassBoost * 0.22f).coerceIn(0f, 0.36f)),
                    Color.Transparent
                ),
                center = cyanCenter,
                radius = w * (0.68f + bassBoost * 0.25f)
            ),
            radius = w * (0.68f + bassBoost * 0.25f),
            center = cyanCenter
        )

        val magentaCenter = Offset(
            x = w * (0.82f + 0.12f * sin(drift * 0.9f)),
            y = h * (0.42f + 0.12f * cos(drift * 1.1f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    HyperMagenta.copy(alpha = (0.14f + midBoost * 0.22f).coerceIn(0f, 0.34f)),
                    Color.Transparent
                ),
                center = magentaCenter,
                radius = w * (0.62f + midBoost * 0.2f)
            ),
            radius = w * (0.62f + midBoost * 0.2f),
            center = magentaCenter
        )

        val limeCenter = Offset(
            x = w * (0.35f + 0.18f * sin(drift * 0.7f)),
            y = h * (0.86f + 0.06f * cos(drift * 1.2f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AcidLime.copy(alpha = (0.07f + trebleBoost * 0.16f).coerceIn(0f, 0.22f)),
                    Ultraviolet.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = limeCenter,
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = limeCenter
        )
    }
}

/**
 * Hero interactive psychedelic visualizer supporting four real-time modes:
 * Kaleidoscope, Liquid Aurora, Radial Spectrum, and Oscilloscope.
 */
@Composable
fun PsychedelicVisualizer(
    mode: VisualizerMode,
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "viz_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "viz_phase"
    )

    Canvas(modifier = modifier) {
        when (mode) {
            VisualizerMode.KALEIDOSCOPE -> drawKaleidoscope(spectrum, phase, isPlaying)
            VisualizerMode.LIQUID_AURORA -> drawLiquidAurora(spectrum, phase, isPlaying)
            VisualizerMode.RADIAL_SPECTRUM -> drawRadialSpectrum(spectrum, phase, isPlaying)
            VisualizerMode.OSCILLOSCOPE -> drawOscilloscope(spectrum, phase, isPlaying)
        }
    }
}

private fun DrawScope.drawKaleidoscope(
    spectrum: AudioSpectrumFrame,
    phase: Float,
    isPlaying: Boolean
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxR = min(size.width, size.height) * 0.48f
    val pulse = if (isPlaying) spectrum.beatPulse else 0.12f
    val bass = if (isPlaying) spectrum.bassEnergy else 0.15f
    val mid = if (isPlaying) spectrum.midEnergy else 0.15f
    val treble = if (isPlaying) spectrum.trebleEnergy else 0.15f

    // Outer resonant glow halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                HyperMagenta.copy(alpha = 0.25f + pulse * 0.22f),
                Ultraviolet.copy(alpha = 0.14f + mid * 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = maxR * (1.02f + pulse * 0.15f)
        ),
        radius = maxR * (1.02f + pulse * 0.15f),
        center = center
    )

    val layers = 3
    val colors = listOf(ElectricCyan, HyperMagenta, AcidLime)
    for (layer in 0 until layers) {
        val petals = 8 + layer * 4
        val direction = if (layer % 2 == 0) 1f else -1f
        val rotDeg = ((phase * direction * (1f + layer * 0.35f)) * 180f / PI.toFloat())
        val baseColor = colors[layer]
        val altColor = colors[(layer + 1) % colors.size]
        val radiusScale = 0.56f + layer * 0.18f + bass * 0.16f + pulse * 0.08f

        rotate(degrees = rotDeg, pivot = center) {
            val path = Path()
            val steps = petals * 8
            for (i in 0..steps) {
                val a = (i.toFloat() / steps) * 2f * PI.toFloat()
                val bandIdx = ((i * 2) % spectrum.bands.size)
                val bandVal = if (isPlaying) spectrum.bands[bandIdx] else 0.14f + 0.08f * sin(a * 4f + phase)
                val wave = 0.72f + 0.28f * sin(a * petals + layer * 0.9f)
                val r = maxR * radiusScale * wave * (0.76f + bandVal * 0.42f)
                val x = center.x + cos(a) * r
                val y = center.y + sin(a) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                brush = Brush.sweepGradient(
                    colors = listOf(baseColor, altColor, baseColor),
                    center = center
                ),
                style = Stroke(width = (3.5f - layer * 0.6f).dp.toPx(), join = StrokeJoin.Round),
                alpha = 0.85f - layer * 0.18f
            )
        }
    }

    // Orbiting treble stardust
    val dotCount = 24
    for (i in 0 until dotCount) {
        val angle = phase * (1.2f + (i % 3) * 0.2f) + i * (2f * PI.toFloat() / dotCount)
        val band = if (isPlaying) spectrum.bands[(i + 8) % spectrum.bands.size] else 0.1f
        val r = maxR * (0.82f + 0.16f * sin(angle * 3f + phase) + treble * 0.14f)
        val pos = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
        drawCircle(
            color = when (i % 3) {
                0 -> ElectricCyan
                1 -> AcidLime
                else -> SolarAmber
            },
            radius = (2f + band * 5f).dp.toPx(),
            center = pos,
            alpha = (0.45f + band * 0.55f).coerceIn(0f, 1f)
        )
    }
}

private fun DrawScope.drawRadialSpectrum(
    spectrum: AudioSpectrumFrame,
    phase: Float,
    isPlaying: Boolean
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseRadius = min(size.width, size.height) * 0.30f
    val maxBarLen = min(size.width, size.height) * 0.19f
    val pulse = if (isPlaying) spectrum.beatPulse else 0.1f
    val innerR = baseRadius * (1f + pulse * 0.08f)

    // Glowing vinyl halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ElectricCyan.copy(alpha = 0.28f + pulse * 0.2f),
                HyperMagenta.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = center,
            radius = innerR + maxBarLen * 1.15f
        ),
        radius = innerR + maxBarLen * 1.15f,
        center = center
    )

    val barCount = 64
    val rotOffset = phase * 0.45f
    for (i in 0 until barCount) {
        val angle = rotOffset + (i.toFloat() / barCount) * 2f * PI.toFloat()
        val symIdx = if (i < barCount / 2) i else barCount - 1 - i
        val bandIdx = (symIdx * spectrum.bands.size / (barCount / 2)).coerceIn(0, spectrum.bands.lastIndex)
        val rawAmp = if (isPlaying) spectrum.bands[bandIdx] else 0.16f + 0.1f * sin(phase * 2f + i * 0.3f)
        val amp = rawAmp.coerceIn(0.08f, 1f)
        val start = Offset(center.x + cos(angle) * innerR, center.y + sin(angle) * innerR)
        val end = Offset(
            center.x + cos(angle) * (innerR + maxBarLen * amp),
            center.y + sin(angle) * (innerR + maxBarLen * amp)
        )
        val color = when {
            amp > 0.72f -> AcidLime
            i % 2 == 0 -> ElectricCyan
            else -> HyperMagenta
        }
        drawLine(
            color = color,
            start = start,
            end = end,
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round,
            alpha = 0.9f
        )
    }

    // Concentric guide rings
    drawCircle(
        color = Ultraviolet.copy(alpha = 0.55f),
        radius = innerR - 4.dp.toPx(),
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawLiquidAurora(
    spectrum: AudioSpectrumFrame,
    phase: Float,
    isPlaying: Boolean
) {
    val w = size.width
    val h = size.height
    val midY = h * 0.52f
    val palettes = listOf(
        listOf(ElectricCyan, Ultraviolet, HyperMagenta),
        listOf(HyperMagenta, CoralGlow, SolarAmber),
        listOf(AcidLime, ElectricCyan, Ultraviolet)
    )

    for (layer in palettes.indices) {
        val path = Path()
        val steps = 40
        val layerAmp = h * (0.20f + layer * 0.06f)
        val energyScale = if (isPlaying) {
            when (layer) {
                0 -> 0.55f + spectrum.bassEnergy * 0.95f
                1 -> 0.50f + spectrum.midEnergy * 0.95f
                else -> 0.45f + spectrum.trebleEnergy * 1.1f
            }
        } else 0.35f

        for (i in 0..steps) {
            val xFrac = i.toFloat() / steps
            val x = xFrac * w
            val bandIdx = (xFrac * (spectrum.bands.size - 1)).toInt()
            val band = if (isPlaying) spectrum.bands[bandIdx] else 0.18f
            val env = sin(xFrac * PI.toFloat())
            val y = midY +
                sin(xFrac * 5.2f + phase * (1.2f + layer * 0.4f) + layer * 1.8f) * layerAmp * energyScale * env +
                cos(xFrac * 9.5f - phase * 1.8f + layer) * (band * h * 0.18f * env)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(palettes[layer]),
            style = Stroke(width = (6.5f - layer * 1.4f).dp.toPx(), cap = StrokeCap.Round),
            alpha = 0.85f - layer * 0.14f
        )
        // Soft outer glow duplicate
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(palettes[layer]),
            style = Stroke(width = (16f - layer * 3f).dp.toPx(), cap = StrokeCap.Round),
            alpha = 0.16f
        )
    }
}

private fun DrawScope.drawOscilloscope(
    spectrum: AudioSpectrumFrame,
    phase: Float,
    isPlaying: Boolean
) {
    val w = size.width
    val h = size.height
    val midY = h / 2f
    val samples = spectrum.waveform
    val pathMain = Path()
    val pathEcho = Path()

    for (i in samples.indices) {
        val xFrac = i.toFloat() / (samples.size - 1).coerceAtLeast(1)
        val x = xFrac * w
        val sample = if (isPlaying) samples[i] else 0.12f * sin(xFrac * 14f + phase * 3f)
        val y = midY + sample * (h * 0.36f)
        val yEcho = midY + sample * (h * 0.24f) + sin(xFrac * 10f + phase * 2f) * (h * 0.08f)
        if (i == 0) {
            pathMain.moveTo(x, y)
            pathEcho.moveTo(x, yEcho)
        } else {
            pathMain.lineTo(x, y)
            pathEcho.lineTo(x, yEcho)
        }
    }

    // Center zero line
    drawLine(
        color = Ultraviolet.copy(alpha = 0.35f),
        start = Offset(0f, midY),
        end = Offset(w, midY),
        strokeWidth = 1.dp.toPx()
    )

    drawPath(
        path = pathEcho,
        brush = Brush.horizontalGradient(listOf(HyperMagenta, Ultraviolet, SolarAmber)),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        alpha = 0.55f
    )
    drawPath(
        path = pathMain,
        brush = Brush.horizontalGradient(listOf(ElectricCyan, AcidLime, HyperMagenta)),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        alpha = 0.96f
    )
    drawPath(
        path = pathMain,
        brush = Brush.horizontalGradient(listOf(ElectricCyan, AcidLime, HyperMagenta)),
        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round),
        alpha = 0.18f
    )
}

/**
 * Compact 24-bar reactive mini spectrum strip shown inside headers and equalizer screen.
 */
@Composable
fun MiniSpectrumStrip(
    spectrum: AudioSpectrumFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 24
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val idx = (i * spectrum.bands.size / barCount).coerceIn(0, spectrum.bands.lastIndex)
            val amp = if (isPlaying) spectrum.bands[idx].coerceIn(0.08f, 1f) else 0.10f
            val h = size.height * amp
            val x = i * (barW + gap)
            val brush = Brush.verticalGradient(
                colors = listOf(AcidLime, ElectricCyan, HyperMagenta),
                startY = size.height - h,
                endY = size.height
            )
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, size.height - h),
                size = androidx.compose.ui.geometry.Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
