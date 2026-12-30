package dev.astra.siri.animation

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Canvas rendering path for Android 8–12L, including software-only hosts. */
internal fun Modifier.canvasOptics(
    style: SiriStyle,
    radius: Dp,
    frame: () -> SiriFrame,
): Modifier = when (style) {
    SiriStyle.Edge -> canvasEdge(radius, frame)
    SiriStyle.Orb -> canvasOrb(frame)
    else -> canvasGlass(style == SiriStyle.Island, frame)
}

private fun Modifier.canvasEdge(radius: Dp, frame: () -> SiriFrame) = drawWithCache {
    val matrix = Matrix()
    val shader = SweepGradient(size.width / 2f, size.height / 2f, intArrayOf(
        0xFFFF5573.toInt(), 0xFFFFAF32.toInt(), 0xFFFF3691.toInt(), 0xFFBA50FF.toInt(),
        0xFF3764FF.toInt(), 0xFF13BAFF.toInt(), 0xFF7652FF.toInt(), 0xFFFF5573.toInt(),
    ), null)
    val brush = ShaderBrush(shader)
    val corner = CornerRadius(radius.toPx().coerceIn(0f, size.minDimension / 2f))
    val mask = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), corner)) }
    val strokes = Array(13) { Stroke((it + 1f) * size.minDimension * .012f) }
    val highlight = Stroke(size.minDimension * .005f)
    val wedge = Path()
    val origin = Offset(size.width * .5f, size.height * .355f)
    val angles = Rect(origin, size.maxDimension)
    onDrawBehind {
        val f = frame()
        if (f.reveal <= 0f) return@onDrawBehind
        matrix.setRotate(f.seconds * 46f, center.x, center.y)
        shader.setLocalMatrix(matrix)
        val n = 4 + (f.level * 8).toInt()
        if (f.reveal < 1f) {
            val progress = f.reveal * 180f
            wedge.rewind()
            wedge.moveTo(origin.x, origin.y)
            wedge.arcTo(angles, -progress, progress * 2f, false)
            wedge.close()
        }
        clipPath(mask) {
            fun paintEdge() {
                for (i in n downTo 1) {
                    val falloff = 1f - i.toFloat() / (n + 1)
                    drawRoundRect(brush, cornerRadius = corner, alpha = (.2f * falloff + .17f / i) * falloff,
                        style = strokes[i])
                }
                drawRoundRect(brush, cornerRadius = corner, alpha = .89f, style = strokes[0])
                drawRoundRect(Color.White, cornerRadius = corner, alpha = .43f, style = highlight)
            }
            if (f.reveal < 1f) clipPath(wedge) { paintEdge() } else paintEdge()
        }
    }
}

private fun Modifier.canvasOrb(frame: () -> SiriFrame) = drawWithCache {
    val disk = Path().apply { addOval(Rect(Offset.Zero, 1f)) }
    val environment = Brush.sweepGradient(
        listOf(Color(0xFF186E54), Color(0xFF3ACBDD), Color(0xFF3D2464),
            Color(0xFF811335), Color(0xFF104386), Color(0xFF186E54)), Offset.Zero,
    )
    val shade = Brush.radialGradient(
        0f to Color(0x640B0A12), .82f to Color(0xB0100B21), 1f to Color.Transparent,
        center = Offset.Zero, radius = 1f,
    )
    val focus = Brush.radialGradient(
        0f to Color.White, .17f to Color.White, .4f to Color(0xADC6DFFF), 1f to Color.Transparent,
        center = Offset.Zero, radius = 1f,
    )
    val leaf = Path().apply {
        moveTo(0f, -.79f)
        cubicTo(.07f, -.52f, .65f, .11f, .09f, .23f)
        cubicTo(-.39f, .18f, -.12f, -.38f, 0f, -.79f)
    }
    val dyes = intArrayOf(0xFFFF2061.toInt(), 0xFF00F096.toInt(), 0xFF007EFF.toInt(), 0xFF24F4FF.toInt())
    val stroke = Stroke(.009f)
    val halo = Brush.radialGradient(
        .64f to Color(0xAA77ABFF), .83f to Color(0x3F5788B2), 1f to Color.Transparent,
        center = Offset.Zero, radius = 1.23f,
    )
    val glint = Brush.radialGradient(
        listOf(Color(0xA2C6F4FF), Color.Transparent), center = Offset(.68f, -.73f), radius = .92f,
    )
    val highlights = Array(dyes.size) { i ->
        val tint = Color(dyes[i])
        Brush.verticalGradient(listOf(tint, tint.copy(alpha = .64f), tint.copy(alpha = .24f)), -.82f, .76f)
    }
    onDrawBehind {
        val f = frame()
        val t = f.seconds
        val e = sqrt(f.level)
        val r = size.minDimension * (.318f + .091f * e + .008f * sin(3.1f * t) - .017f * f.thinking)
        withTransform({ translate(center.x, center.y); scale(r, r, Offset.Zero) }) {
            drawCircle(halo, 1.23f, Offset.Zero, alpha = .53f)
            rotate(t * 106f, Offset.Zero) { drawCircle(environment, 1f, Offset.Zero) }
            drawCircle(shade, 1f, Offset.Zero, alpha = 1f - .52f * e)
            rotate(t * -140f, Offset.Zero) {
                drawCircle(glint, 1f, Offset.Zero, alpha = .38f + .45f * e, blendMode = BlendMode.Screen)
            }
            clipPath(disk) {
                for (i in dyes.indices) {
                    val phase = t * 2.86f + 1.7f * i
                    val width = .45f + .17f * cos(phase)
                    rotate(t * 84f + i * 117f + 21f * sin(phase), Offset.Zero) {
                        drawOval(highlights[i], Offset(-width + .09f, -.78f), Size(width * 2, 1.42f),
                            alpha = .28f + .23f * e, blendMode = BlendMode.Plus)
                    }
                    rotate(t * -102f + i * 96f + 26f * cos(phase), Offset.Zero) {
                        drawPath(leaf, highlights[i], alpha = .34f, blendMode = BlendMode.Plus)
                    }
                }
                scale(.36f + .34f * e, Offset.Zero) {
                    translate(.16f * sin(t * 3.2f), .19f * cos(t * 3.72f)) {
                        drawCircle(focus, 1f, Offset.Zero, blendMode = BlendMode.Plus)
                    }
                }
            }
            drawCircle(Color.White, 1f, Offset.Zero, style = stroke, alpha = .28f)
        }
    }
}

private fun Modifier.canvasGlass(island: Boolean, frame: () -> SiriFrame) = drawWithCache {
    val rim = Brush.sweepGradient(
        listOf(Color(0xFF5288FF), Color.White, Color(0xFFC6D8E7), Color(0xFF6FB1FF),
            Color(0xFFFED397), Color(0xFF30323A), Color(0xFF5288FF)), Offset.Zero,
    )
    val background = Brush.verticalGradient(
        listOf(Color(0xFF06070A), Color(0xFF101115), if (island) Color(0xC5313442) else Color(0xFF18181A)),
        -1f, 1f,
    )
    val bloom = Brush.radialGradient(listOf(Color(0x78FFFFFF), Color(0x246787B6), Color.Transparent),
        center = Offset.Zero, radius = 1f)
    val stroke = Stroke(.009f)
    val ringGlow = Stroke(.032f)
    val interior = Stroke(.105f)
    val wave = Array(3) { Path() }
    val layers = Array(3) { FloatArray(97) }
    val falloff = FloatArray(97) {
        val x = it / 48f - 1f
        exp(-(if (island) 3.82f else 2.95f) * x * x) * (1f - ease((kotlin.math.abs(x) - .76f) / .24f))
    }
    val colors = if (island) arrayOf(Color(0xFFFF421E), Color(0xFF009CFF), Color(0xFFFFF5C8))
        else arrayOf(Color(0xFFCCE2FF), Color(0xFFFFDAAB), Color(0xFFF6FBFF))
    val light = Array(3) { i ->
        val color = colors[i]
        Brush.horizontalGradient(
            0f to Color.Transparent, .23f to color.copy(alpha = .35f), .5f to color,
            .77f to color.copy(alpha = .35f), 1f to Color.Transparent, startX = -1f, endX = 1f,
        )
    }
    val haze = arrayOf(Stroke(.044f), Stroke(.093f), Stroke(.16f))

    onDrawBehind {
        val f = frame()
        val expansion = if (island) 0f else f.expansion
        val t = f.seconds
        val e = sqrt(f.level)
        val r = if (island) min(size.width * .285f, size.height * .365f)
            else size.minDimension * (.318f + .013f * sin(t * 3f) + .023f * e)
        if (r <= 0f) return@onDrawBehind
        val processing = if (island) ease((f.thinking - .04f) / .91f) else 0f
        val entering = if (island) 1f - ease(f.reveal / .75f) else 0f
        val k = maxOf(processing, entering)
        val dy = maxOf(.57f * processing, .76f * entering)
        val len = maxOf(1.12f * processing, .61f * entering)
        val rad = 1f - dy + 4.75f * expansion
        val unfold = expansion * (2f - expansion)
        val extent = 1f + (size.width * .49f / r - 1f) * unfold
        withTransform({ translate(center.x, center.y - dy * r); scale(r, r, Offset.Zero) }) {
            val bounds = Size(2f * (rad + len), 2f * rad)
            val origin = Offset(-rad-len, -rad)
            val glass = 1f - ease((expansion - .04f) / .73f)
            drawRoundRect(background, origin, bounds, CornerRadius(rad), alpha = glass)
            val shine = glass * (1f - .71f * k)
            drawRoundRect(rim, origin, bounds, CornerRadius(rad), alpha = .063f * shine, style = interior)
            drawRoundRect(rim, origin, bounds, CornerRadius(rad), alpha = .10f * shine, style = ringGlow)
            drawRoundRect(rim, origin, bounds, CornerRadius(rad), alpha = .71f * shine, style = stroke)
            val opacity = 1f - ease(k / .56f)
            scale(extent, .28f + .24f * e, Offset.Zero) {
                drawCircle(bloom, 1f, Offset.Zero, alpha = .84f * opacity)
            }
            if (opacity > 0f) scale(extent, 1f - .22f * unfold, Offset.Zero) {
                val phase = if (island) t * 4.8f + .51f * sin(2f * t)
                    else t * 3.86f - .54f + .18f * sin(3f * t) + (t - 1.78f).coerceAtLeast(0f) * 1.97f
                val height = .128f + .017f * e + unfold * (.077f + .279f * e)
                for (j in falloff.indices) {
                    val x = j / 48f - 1f
                    val env = falloff[j]
                    if (island) {
                        val mid = (.105f + .04f * e) * env * sin(phase + 2.6f * x)
                        val bend = (.025f + .118f * e) * env * sin(phase * .86f - 3.3f * x)
                        layers[0][j] = mid + bend
                        layers[1][j] = mid - bend
                        layers[2][j] = mid
                    } else {
                        layers[0][j] = env * height * sin(phase + 2.84f * x)
                        layers[1][j] = env * height * sin(phase + 1.48f + 3.36f * x)
                        layers[2][j] = env * height * sin(phase - 1.64f - 2.2f * x)
                    }
                }
                for (i in wave.indices) {
                    val path = wave[i]
                    path.rewind()
                    path.moveTo(-1f, 0f)
                    for (j in 1..96) path.lineTo(j / 48f - 1f, layers[i][j])
                    if (island) {
                        for (j in haze.indices) {
                            drawPath(path, light[i], alpha = opacity * (.52f - .16f * j),
                                style = haze[j], blendMode = BlendMode.Plus)
                        }
                    } else {
                        for (j in 95 downTo 0) path.lineTo(j / 48f - 1f, layers[(i + 1) % 3][j])
                        path.close()
                        val alpha = if (i == 0) .89f else .25f
                        drawPath(path, light[i], alpha = alpha, blendMode = BlendMode.Plus)
                        drawPath(path, light[i], alpha = .19f, style = haze[0], blendMode = BlendMode.Plus)
                    }
                }
            }
            if (processing > .48f) {
                for (i in 0..5) {
                    val a = i * (PI.toFloat() / 3f) + f.seconds * 3.35f
                    drawCircle(Color.White, .07f, Offset(.193f * cos(a) - len, .193f * sin(a)),
                        alpha = ease((processing - .48f) / .45f))
                }
            }
        }
    }
}
