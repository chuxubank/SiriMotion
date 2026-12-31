package dev.astra.siri.animation

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** Contours are expressed in lens radii. Keep the capsule pinned by its top edge. */
internal fun Modifier.canvasGlass(island: Boolean, frame: () -> SiriFrame) = drawWithCache {
    val lens = LensMotion(island)
    val rim = Brush.sweepGradient(
        listOf(Color(0xFF93C8FF), Color.White, Color(0xFFA8D7FF), Color(0xFFFFBD87),
            Color(0xFF242634), Color(0xFF365C92), Color(0xFF93C8FF)), Offset.Zero,
    )
    val background = if (island) Brush.verticalGradient(
        0f to Color(0xFF030405), .53f to Color(0xFF080B0E), .7f to Color(0x56273143),
        1f to Color(0xAE87878E), startY = -1f, endY = 1f,
    ) else Brush.radialGradient(
        listOf(Color(0xFF282832), Color(0xFF0E0E0F)), center = Offset.Zero, radius = 1f,
    )
    val bloom = Brush.radialGradient(
        listOf(Color(0x79FFFFFE), Color(0x2594AACD), Color.Transparent), center = Offset.Zero, radius = 1f,
    )
    val stroke = Stroke(.014f)
    val ringGlow = Stroke(.051f)
    val interior = Stroke(.133f)
    val wave = Path()
    val layers = Array(4) { FloatArray(97) }
    fun envelope(rate: Float) = FloatArray(97) {
        val x = it / 48f - 1f
        exp(-rate*x*x) * (1f - ease((kotlin.math.abs(x) - .76f) / .24f))
    }
    val closed = envelope(if (island) 3.06f else 1.8f)
    val wide = envelope(3.68f)
    fun beam(color: Color) = Brush.horizontalGradient(
        0f to Color.Transparent, .23f to color.copy(alpha = .20f), .5f to color,
        .77f to color.copy(alpha = .20f), 1f to Color.Transparent, startX = -1f, endX = 1f,
    )
    val hot = beam(if (island) Color(0xFFFF3411) else Color(0xFFFFB563))
    val cool = beam(if (island) Color(0xFF009DFF) else Color(0xFF57ACFF))
    val core = beam(Color.White)
    val fine = Stroke(if (island) .036f else .018f)
    val soft = Stroke(if (island) .105f else .068f)
    val broad = Stroke(if (island) .203f else .128f)
    fun contour(from: Int, to: Int = -1) {
        wave.rewind()
        wave.moveTo(-1f, layers[from][0])
        for (i in 1..96) wave.lineTo(i / 48f - 1f, layers[from][i])
        if (to != -1) {
            for (i in 96 downTo 0) wave.lineTo(i / 48f - 1f, layers[to][i])
            wave.close()
        }
    }
    onDrawBehind {
        val f = frame()
        val t = f.seconds
        val e = sqrt(f.level)
        lens.update(f, size.width, size.height)
        val unit = if (island) lens.radius + lens.rise else lens.span
        if (unit <= 0f) return@onDrawBehind
        val k = if (island) 0f else f.expansion
        val open = k * (2f - k)
        val stem = lens.stem / unit
        val rad = lens.radius / unit
        val opacity = if (island) ease((lens.glass - .06f) / .92f) else 1f
        withTransform({ translate(center.x, center.y - lens.rise); scale(unit, unit, Offset.Zero) }) {
            val fade = if (island) 1f else lens.glass
            if (fade > 0f) {
                val bounds = Size(2f * (rad + stem), 2f * rad)
                val start = Offset(-rad-stem, -rad)
                val corner = CornerRadius(rad)
                val shine = fade * (.25f + .75f * lens.glass)
                drawRoundRect(background, start, bounds, corner, alpha = fade)
                drawRoundRect(rim, start, bounds, corner, alpha = .088f * shine, style = interior)
                drawRoundRect(rim, start, bounds, corner, alpha = .16f * shine, style = ringGlow)
                drawRoundRect(rim, start, bounds, corner, alpha = .68f * shine, style = stroke)
            }
            if (lens.beads > 0f) {
                val turn = t * 3.75f
                val orbit = (.205f + .018f * sin(t * 6f)) * (.5f + .5f * lens.beads)
                val alpha = lens.beads
                for (i in 0..5) {
                    val a = i * (PI.toFloat() / 3f) + turn
                    val point = Offset(orbit * cos(a) - stem, orbit * sin(a))
                    drawCircle(Color.White, .124f, point, alpha = .11f * alpha)
                    drawCircle(Color.White, .0705f + .0095f * cos(a - turn - 2.7f*t), point, alpha)
                }
            }
            if (opacity == 0f) return@withTransform
            val sx = lens.span / unit
            val sy = lens.height / unit
            val phase = lens.phase
            val arc = .32f + 3.13f*t
            val twist = .33f * sin(t * 4f)
            for (i in closed.indices) {
                val x = i / 48f - 1f
                if (island) {
                    val mid = .134f + closed[i] * (.061f + .053f * e) * sin(phase + 3.45f*x)
                    val bend = sin(phase + .69f - 2.9f*x)
                    val h = .012f + (.056f + .194f*e) * closed[i] * (.62f + .38f*bend*bend)
                    layers[0][i] = mid - h
                    layers[1][i] = mid + h
                    layers[2][i] = mid + .27f * h * cos(phase - 4.56f*x)
                } else {
                    val mid = .034f + (.146f + .024f*e) * closed[i] * sin(arc + 1.19f*x)
                    val offset = mid * (1f - open) + .061f * open
                    val h = wide[i] * lens.amplitude * open
                    layers[0][i] = offset + h * sin(phase - .12f + 1.24f*x)
                    layers[1][i] = offset + h * sin(phase + 1.12f + 3.70f*x)
                    layers[2][i] = offset + h * sin(phase + 2.88f + 2.32f*x + twist)
                    layers[3][i] = offset + h * sin(phase - 1.46f - 2.47f*x)
                }
            }
            scale(sx, sy, Offset.Zero) {
                scale(.84f, .56f - .16f * open, Offset.Zero) {
                    drawCircle(bloom, 1f, Offset.Zero, alpha = opacity * .64f)
                }
                val warm = .5f + .5f * sin(phase + .69f)
                if (island) {
                    for (j in 0..1) {
                        val red = if (j == 0) 1f - warm else warm
                        contour(j, 2)
                        drawPath(wave, hot, opacity * red, blendMode = BlendMode.Plus)
                        drawPath(wave, cool, opacity * (1f - red), blendMode = BlendMode.Plus)
                        contour(j)
                        drawPath(wave, hot, opacity * red * .61f, style = soft, blendMode = BlendMode.Plus)
                        drawPath(wave, cool, opacity * (1f - red) * .61f, style = soft, blendMode = BlendMode.Plus)
                    }
                    contour(2)
                } else {
                    if (open > 0f) {
                        contour(1, 2)
                        drawPath(wave, core, .32f * open, blendMode = BlendMode.Plus)
                        contour(0, 3)
                        drawPath(wave, core, .18f * open, blendMode = BlendMode.Plus)
                        contour(0, 1)
                        drawPath(wave, core, .72f * open, blendMode = BlendMode.Plus)
                        contour(0)
                        drawPath(wave, cool, .42f * open, style = soft, blendMode = BlendMode.Plus)
                    }
                    contour(1)
                    drawPath(wave, hot, .46f, style = soft, blendMode = BlendMode.Plus)
                    drawPath(wave, cool, .27f, style = broad, blendMode = BlendMode.Plus)
                }
                drawPath(wave, core, .24f * opacity, style = broad, blendMode = BlendMode.Plus)
                drawPath(wave, core, .36f * opacity, style = soft, blendMode = BlendMode.Plus)
                drawPath(wave, core, .63f * opacity, style = fine, blendMode = BlendMode.Plus)
            }
        }
    }
}
