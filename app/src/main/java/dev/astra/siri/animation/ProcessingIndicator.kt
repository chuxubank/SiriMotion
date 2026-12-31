package dev.astra.siri.animation

import android.animation.ValueAnimator
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.min
import kotlin.math.sin

internal fun indicatorRadius(size: Size): Float = min(size.width * .075f, size.height * .4f)

/** The lower-center button that takes over as the waveform contracts. */
internal class ProcessingIndicator(private val style: SiriStyle) {
    private val capsule = Path().apply {
        addRoundRect(RoundRect(Rect(-.21f, -.6f, .21f, .19f), CornerRadius(.21f)))
    }
    private val stand = Path().apply {
        moveTo(-.34f, -.10f)
        arcTo(Rect(-.34f, -.26f, .34f, .42f), 180f, -180f, false)
        lineTo(.34f, -.1f)
        moveTo(0f, .43f)
        lineTo(0f, .64f)
        moveTo(-.19f, .64f)
        lineTo(.19f, .64f)
    }
    private val line = Stroke(.064f, cap = StrokeCap.Round)
    private val outline = Stroke(.034f, cap = StrokeCap.Round)
    private val petals = if (style == SiriStyle.Ribbon) {
        listOf(Color(0xFFFF2557), Color(0xFF23B4FF), Color(0xFF0AF3A7)).map { tint ->
            Brush.radialGradient(
                0f to Color.White, .33f to tint.copy(alpha = .95f),
                .7f to tint.copy(alpha = .63f), 1f to tint.copy(alpha = .16f),
                center = Offset.Zero, radius = .94f,
            )
        }
    } else emptyList()
    private val bloom = Brush.radialGradient(
        0f to Color.White, .13f to Color.White, .36f to Color(0x99C5D8FF),
        1f to Color.Transparent, center = Offset.Zero, radius = .69f,
    )
    private val petal = Path().apply {
        moveTo(-.4f, .75f)
        cubicTo(-.64f, -.37f, .21f, -1.17f, .67f, -.56f)
        cubicTo(.12f, -.94f, .46f, .05f, -.4f, .75f)
        close()
    }

    // On the early compact button, the wave only returns for the next question.
    fun progress(f: SiriFrame) = if (style == SiriStyle.Ribbon) {
        (f.thinking + f.responding).coerceAtMost(1f)
    } else f.thinking

    fun paint(scope: DrawScope, f: SiriFrame) = with(scope) {
        val appear = ease((progress(f) - .43f) / .53f)
        if (appear == 0f) return@with
        val scale = if (style == SiriStyle.Monochrome) 1f else .4f + .6f * appear
        val r = indicatorRadius(size) * scale
        withTransform({ translate(center.x, center.y); scale(r, r, Offset.Zero) }) {
            if (style == SiriStyle.Ribbon) {
                val t = if (ValueAnimator.areAnimatorsEnabled()) f.seconds else 0f
                val spoken = f.responding * f.level
                drawCircle(Color(0x99111626), 1f, Offset.Zero, appear)
                drawCircle(Color(0x29DBF5FF), .98f, Offset.Zero, appear, style = outline)
                for (i in petals.indices) {
                    val tilt = sin(t * 2.04f + i * 2.08f)
                    rotate(120f * i + t * 78f + 14f * tilt, Offset.Zero) {
                        scale(1f, .74f + .23f * tilt, Offset.Zero) {
                            drawPath(petal, petals[i], alpha = appear, blendMode = BlendMode.Plus)
                        }
                    }
                }
                val power = .71f + .43f * spoken
                scale(power, power, Offset.Zero) {
                    drawCircle(bloom, .69f, Offset.Zero, alpha = appear, blendMode = BlendMode.Plus)
                }
            } else {
                val light = appear * (.83f + .17f * sin(f.seconds * 7f))
                drawPath(capsule, Color.White, light)
                drawPath(stand, Color.White, light, style = line)
                if (style == SiriStyle.Monochrome) {
                    // Wait for the ends of the white waveform to meet before spinning.
                    val spin = ease((f.thinking - .78f) / .16f)
                    drawCircle(Color.White, .96f, Offset.Zero, spin * .52f, style = outline)
                    drawArc(Color.White, f.seconds * 270f, 136f, false,
                        Offset(-.96f, -.96f), Size(1.92f, 1.92f), spin, outline)
                }
            }
        }
    }
}
