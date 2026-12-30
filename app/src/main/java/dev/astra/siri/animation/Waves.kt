package dev.astra.siri.animation

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal fun Modifier.monochrome(frame: () -> SiriFrame) = drawWithCache {
    val width = size.width
    val axis = size.height / 2
    val count = samples(width)
    val path = Path()
    val factors = floatArrayOf(-.56f, -.46f, -.29f, .36f, .74f, 1f)
    val alpha = floatArrayOf(.23f, .31f, .39f, .57f, .78f, .99f)
    val strokes = Array(factors.size) { i ->
        Stroke((width / 320 * if (i == factors.lastIndex) 1.6f else 1.03f).coerceAtLeast(.95f))
    }
    val displacement = FloatArray(count + 1)
    val arcX = FloatArray(count + 1)
    val arcY = FloatArray(count + 1)
    val button = ProcessingIndicator(SiriStyle.Monochrome)

    onDrawBehind {
        val f = frame()
        val opacity = 1f - ease((f.thinking - .74f) / .22f)
        button.paint(this, f)
        if (opacity == 0f) return@onDrawBehind
        val curl = ease((f.thinking - .08f) / .70f)
        val height = min(axis * .88f, width * .122f) * (.021f + .979f * f.level) * (1f - curl)
        monochromeContour(displacement, f.seconds, height)
        val bending = curl > .0001f
        if (bending) {
            // Bend the baseline itself. It starts with a very large radius and
            // finishes at the microphone's outline, meeting at 12 o'clock.
            val angle = PI.toFloat() * curl
            val ring = indicatorRadius(size) * .96f
            val left = 1f - curl
            val radius = ring + width * left * left * left / (2f * angle)
            for (i in 0..count) {
                val a = (2f * i / count - 1f) * angle
                arcX[i] = width * .5f + radius * sin(a)
                arcY[i] = axis + curl * ring + radius * (cos(a) - 1f)
            }
        }
        for (j in factors.indices) {
            val strength = if (j == factors.lastIndex) opacity else opacity * (1f - curl)
            if (strength <= 0f) continue
            path.rewind()
            path.moveTo(if (bending) arcX[0] else 0f, if (bending) arcY[0] else axis)
            for (i in 1..count) {
                val x = if (bending) arcX[i] else width * i / count
                val y = if (bending) arcY[i] else axis
                path.lineTo(x, y - factors[j] * displacement[i])
            }
            drawPath(path, Color.White, alpha = alpha[j] * strength, style = strokes[j])
        }
    }
}

/** Six strokes share the same nodes, about 35% of the screen width apart. */
internal fun monochromeContour(y: FloatArray, time: Float, height: Float) {
    val phase = -time * 5.7f
    for (i in 0..y.lastIndex) {
        val x = 2f * i / y.lastIndex - 1f
        val taper = 1f - x * x
        y[i] = taper * taper * height * sin(4.5f * x + phase)
    }
}

private fun waveAlpha(f: SiriFrame) = 1f - ease((f.thinking - .37f) / .41f)

private fun samples(width: Float) = (width / 2f).toInt().coerceIn(80, 480)

internal fun Modifier.coloredWaves(style: SiriStyle, frame: () -> SiriFrame) = drawWithCache {
    val classic = style == SiriStyle.Spectrum
    val button = ProcessingIndicator(style)
    val width = size.width
    val axis = size.height / 2f
    val count = samples(width)
    val path = Path()
    val heights = FloatArray(count + 1)
    val baseline = Brush.horizontalGradient(
        0f to Color.Transparent, .16f to Color(0x93FFFFFF), .5f to Color.White,
        .84f to Color(0x93FFFFFF), 1f to Color.Transparent,
    )
    val colors = if (classic) {
        intArrayOf(0xFF197BEE.toInt(), 0xFFDB3053.toInt(), 0xFF3EC6A8.toInt())
    } else {
        intArrayOf(0xFFFF1744.toInt(), 0xFF00EF7A.toInt(), 0xFF0088FF.toInt())
    }
    val maxHeight = min(axis * .84f, width * if (classic) .089f else .048f)

    onDrawBehind {
        val f = frame()
        val opacity = waveAlpha(f)
        button.paint(this, f)
        if (opacity == 0f) return@onDrawBehind
        val t = f.seconds
        val energy = sqrt(f.level)
        val height = maxHeight * (.068f + .932f * energy)
        val fold = 1f - f.thinking * .88f
        val left = width * (1f - fold) / 2f
        val span = width * fold
        drawLine(baseline, Offset(left, axis), Offset(left + span, axis),
            (width / 450f).coerceAtLeast(1f), alpha = opacity)
        for (channel in colors.indices) {
            if (classic) {
                spectrum(heights, channel, t, energy)
            } else {
                ribbon(heights, channel, t, energy)
            }
            // Reflect a single contour. Exact symmetry also removes seams at the axis.
            path.rewind()
            path.moveTo(left, axis)
            for (i in 1 until count) {
                path.lineTo(left + span * i / count, axis - heights[i] * height)
            }
            path.lineTo(left + span, axis)
            for (i in count - 1 downTo 1) {
                path.lineTo(left + span * i / count, axis + heights[i] * height)
            }
            path.close()
            drawPath(path, Color(colors[channel]), alpha = opacity * if (classic) .92f else .88f,
                blendMode = if (classic) BlendMode.Screen else BlendMode.Plus)
        }
    }
}

/** Three interleaved standing waves, with different nodes, speeds and peak heights. */
internal fun spectrum(y: FloatArray, channel: Int, time: Float, energy: Float) {
    val phase = when (channel) {
        0 -> time * 3.32f
        1 -> time * -2.56f + 1.43f
        else -> time * 2.04f + .25f
    }
    val frequency = if (channel == 2) 9.65f else 10.47f
    val shift = .145f * sin(time * 2.1f + channel * 2.4f)
    val falloff = 7.4f - energy * 4.4f
    val modulation = 2.1f * time + channel * 2f
    for (i in 1 until y.lastIndex) {
        val x = 2f * i / y.lastIndex - 1f
        val d = x - shift
        val envelope = exp(-falloff * d * d) * (1f - x * x)
        val carrier = abs(cos(frequency * x + phase))
        y[i] = envelope * carrier * (.79f + .21f * cos(7f * x + modulation))
    }
}

/** Later iOS waves split into smaller, independently drifting packets. */
internal fun ribbon(y: FloatArray, channel: Int, time: Float, energy: Float) {
    val phase = time * (3.09f + .37f * channel) + 2.08f * channel
    val offset = sin(2.52f * time) * .07f + .123f * sin(phase)
    val side = .41f * cos(phase * .89f)
    val width = .126f + .068f * energy + .047f * sin(phase + .82f)
    val strength = .64f + .32f * sin(phase * 1.71f)
    val satellite = .25f + .15f * cos(phase)
    for (i in 1 until y.lastIndex) {
        val x = 2f * i / y.lastIndex - 1f
        val a = (x - offset) / width
        val b = (x - side) / .13f
        val taper = 1f - x * x
        y[i] = (strength * exp(-a * a) + satellite * exp(-b * b)) * taper * taper
    }
}
