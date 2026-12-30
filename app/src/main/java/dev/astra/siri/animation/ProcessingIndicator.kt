package dev.astra.siri.animation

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
    private val colors = arrayOf(Color(0xFFFF194E), Color(0xFF049AFF), Color(0xFF00EE99))
    private val bloom = Brush.radialGradient(
        0f to Color.White, .13f to Color.White, .36f to Color(0x99C5D8FF),
        1f to Color.Transparent, center = Offset.Zero, radius = .69f,
    )
    private val petal = Path().apply {
        moveTo(0f, 0f)
        cubicTo(-.62f, .43f, -.46f, -.82f, .06f, -.84f)
        cubicTo(.71f, -.86f, .92f, -.21f, .68f, .28f)
        quadraticTo(.28f, -.15f, 0f, 0f)
    }

    fun paint(scope: DrawScope, f: SiriFrame) = with(scope) {
        val appear = ease((f.thinking - .43f) / .53f)
        if (appear == 0f) return@with
        val scale = if (style == SiriStyle.Monochrome) 1f else .4f + .6f * appear
        val r = indicatorRadius(size) * scale
        withTransform({ translate(center.x, center.y); scale(r, r, Offset.Zero) }) {
            if (style == SiriStyle.Ribbon) {
                drawCircle(Color(0xFF0C1224), 1f, Offset.Zero, appear)
                for (i in colors.indices) {
                    rotate(120f * i + f.seconds * 178f, Offset.Zero) {
                        drawPath(petal, colors[i], alpha = appear * .72f, blendMode = BlendMode.Plus)
                    }
                }
                drawCircle(bloom, .69f, Offset.Zero, alpha = appear, blendMode = BlendMode.Plus)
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
