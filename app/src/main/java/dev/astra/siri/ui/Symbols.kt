package dev.astra.siri.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.sin

internal enum class Symbol { Tune, Expand, Before, After, Play, Pause, Wave, Mic, Close, Restart }

@Composable
internal fun Glyph(
    icon: Symbol,
    modifier: Modifier,
    color: Color = Color.White,
    energy: (() -> Float)? = null,
) {
    Spacer(modifier.drawWithCache {
        val path = Path()
        val stroke = Stroke(width = 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val ratio = size.minDimension / 24f
        val bars = floatArrayOf(2f, 5f, 9f, 4f, 6.6f, 2f)
        with(path) {
            when (icon) {
                Symbol.Play -> {
                    moveTo(6f, 4.1f)
                    quadraticTo(6f, 1.85f, 8.1f, 3.05f)
                    lineTo(21f, 10.7f)
                    quadraticTo(23.1f, 12f, 21f, 13.3f)
                    lineTo(8.1f, 20.95f)
                    quadraticTo(6f, 22.15f, 6f, 19.9f)
                    close()
                }
                Symbol.Pause -> {
                    addRoundRect(RoundRect(Rect(5f, 3.5f, 10f, 20.5f), CornerRadius(1.5f)))
                    addRoundRect(RoundRect(Rect(14f, 3.5f, 19f, 20.5f), CornerRadius(1.5f)))
                }
                Symbol.Tune -> {
                    for (i in 0..2) {
                        val x = if (i == 1) 8f else 16f
                        val y = i * 7f + 5f
                        moveTo(2.7f, y)
                        lineTo(x - 2.35f, y)
                        moveTo(x + 2.35f, y)
                        lineTo(21.3f, y)
                        addOval(Rect(Offset(x, y), 2.35f))
                    }
                }
                Symbol.Expand -> {
                    moveTo(13.6f, 10.4f)
                    lineTo(20f, 4f)
                    moveTo(13.6f, 4f)
                    lineTo(20f, 4f)
                    lineTo(20f, 10.4f)
                    moveTo(10.4f, 13.6f)
                    lineTo(4f, 20f)
                    moveTo(4f, 13.6f)
                    lineTo(4f, 20f)
                    lineTo(10.4f, 20f)
                }
                Symbol.Close -> {
                    moveTo(6f, 6f)
                    lineTo(18f, 18f)
                    moveTo(6f, 18f)
                    lineTo(18f, 6f)
                }
                Symbol.Restart -> {
                    arcTo(Rect(3.5f, 4f, 20.5f, 21f), 185f, -282f, true)
                    moveTo(11.5f, 1f)
                    lineTo(8.3f, 4.5f)
                    lineTo(12f, 7.7f)
                }
                Symbol.Before, Symbol.After -> {
                    val dx = if (icon == Symbol.After) 1f else -1f
                    moveTo(12f - 3.7f * dx, 4.5f)
                    lineTo(12f + 3.7f * dx, 12f)
                    lineTo(12f - 3.7f * dx, 19.5f)
                }
                Symbol.Mic -> {
                    addRoundRect(RoundRect(Rect(8.2f, 1.65f, 15.8f, 14.7f), CornerRadius(3.8f)))
                    moveTo(4.6f, 10.3f)
                    arcTo(Rect(4.6f, 3.5f, 19.4f, 18.3f), 180f, -180f, false)
                    lineTo(19.4f, 10.3f)
                    moveTo(12f, 18.3f)
                    lineTo(12f, 22.3f)
                    moveTo(8.8f, 22.3f)
                    lineTo(15.2f, 22.3f)
                }
                Symbol.Wave -> Unit
            }
        }
        onDrawBehind {
            scale(ratio, Offset.Zero) {
                when (icon) {
                    Symbol.Play, Symbol.Pause -> drawPath(path, color)
                    Symbol.Wave -> {
                        val level = energy?.invoke() ?: 0f
                        for (i in bars.indices) {
                            val half = (bars[i] + level * 2.7f * sin(i * 2.1f + level * 5f)).coerceIn(1.2f, 11.5f)
                            drawRoundRect(color, Offset(1f + i * 3.94f, 12f - half),
                                Size(2.22f, 2f * half), CornerRadius(1.1f))
                        }
                    }
                    else -> drawPath(path, color, style = stroke)
                }
            }
        }
    })
}
