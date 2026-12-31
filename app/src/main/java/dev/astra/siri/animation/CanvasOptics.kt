package dev.astra.siri.animation

import android.animation.ValueAnimator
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
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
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
    val w = size.width
    val h = size.height
    val base = size.minDimension
    val shader = SweepGradient(w / 2f, h / 2f, intArrayOf(
        0xFF17BCFF.toInt(), 0xFF4046FF.toInt(), 0xFFF72993.toInt(), 0xFF9C22FF.toInt(),
        0xFFFF9E12.toInt(), 0xFFFF1B6C.toInt(), 0xFF703CFF.toInt(), 0xFFFF3EBA.toInt(), 0xFF17BCFF.toInt(),
    ), null)
    val brush = ShaderBrush(shader)
    val r = radius.toPx().coerceIn(0f, base / 2f)
    val corner = CornerRadius(r)
    val mask = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), corner)) }
    val origin = Offset(w, (.355f * h).coerceIn(r, h - r))
    val burst = Brush.radialGradient(listOf(Color(0xFFC4E1FF), Color.Transparent), origin, base * .74f)
    // Begin both arc-length traces at the side button. One runs clockwise,
    // the other traverses the last section of the same contour.
    val perimeter = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(w, h - r)
        if (r > 0f) arcTo(Rect(w - 2*r, h - 2*r, w, h), 0f, 90f, false)
        lineTo(r, h)
        if (r > 0f) arcTo(Rect(0f, h - 2*r, 2*r, h), 90f, 90f, false)
        lineTo(0f, r)
        if (r > 0f) arcTo(Rect(0f, 0f, 2*r, 2*r), 180f, 90f, false)
        lineTo(w - r, 0f)
        if (r > 0f) arcTo(Rect(w - 2*r, 0f, w, 2*r), 270f, 90f, false)
        close()
    }
    val trace = Path()
    val measure = PathMeasure().apply { setPath(perimeter, true) }
    val strokes = Array(14) { Stroke((it + 1f) * base * .012f) }
    val highlight = Stroke(base * .003f)
    onDrawBehind {
        val f = frame()
        val progress = f.reveal
        if (progress <= 0f) return@onDrawBehind
        val t = f.seconds
        matrix.setRotate(t * 55f + 12f * sin(t * 2.18f), center.x, center.y)
        matrix.postScale(w / base, h / base, center.x, center.y)
        shader.setLocalMatrix(matrix)
        val power = sqrt(f.level) * (1f - .74f * f.thinking)
        val reach = 1.52f * progress + .11f * sin(progress * PI.toFloat())
        val line = if (reach >= 1f) perimeter else {
            val length = measure.length
            val end = length * .5f * reach
            trace.rewind()
            measure.getSegment(0f, end, trace)
            measure.getSegment(length - end, length, trace)
            trace
        }
        val breath = .5f + .5f * sin(4.18f * t)
        val extent = 4.8f + 6.4f * power + (1.6f + 1.2f * power) * breath
        val intensity = ease(progress / .095f) * (1f - .22f * f.thinking)
        clipPath(mask) {
            for (i in min(extent.toInt(), strokes.lastIndex) downTo 1) {
                val falloff = 1f - i / extent
                drawPath(line, brush, alpha = (.195f * falloff + .16f / i) * falloff * intensity,
                    style = strokes[i])
            }
            drawPath(line, brush, alpha = (.81f + .15f * breath) * intensity, style = strokes[0])
            drawPath(line, Color.White, alpha = .075f * intensity, style = highlight)
            if (progress < .7f) {
                val flash = ease(progress / .18f) * (1f - ease((progress - .24f) / .46f))
                drawRect(burst, alpha = .77f * flash)
            }
        }
    }
}

private fun Modifier.canvasOrb(frame: () -> SiriFrame) = drawWithCache {
    val orb = OrbMotion()
    val disk = Path().apply { addOval(Rect(Offset.Zero, 1f)) }
    // Blend neighboring illuminations without allocating a gradient on each frame.
    val environment = Array(24) { i ->
        orb.update(SiriFrame(i * OrbMotion.PERIOD / 24f, 0f))
        fun color(i: Int) = Color(orb.lights[i], orb.lights[i + 1], orb.lights[i + 2])
        Brush.sweepGradient(listOf(color(3), color(6), color(9), color(0), color(3)), Offset.Zero)
    }
    val shade = Brush.radialGradient(
        0f to Color(0xDC0C0A17), .72f to Color(0x3B080B12), 1f to Color.Transparent,
        center = Offset.Zero, radius = 1f,
    )
    val focus = Brush.radialGradient(
        0f to Color.White, .22f to Color(0xEDFFFFFF), .48f to Color(0x6ACEDFFF),
        1f to Color.Transparent, center = Offset.Zero, radius = 1f,
    )
    val flare = Path().apply {
        moveTo(-.21f, .82f)
        cubicTo(-.13f, .19f, -.13f, -.23f, .10f, -.18f)
        cubicTo(.18f, .09f, -.10f, .51f, -.21f, .82f)
    }
    val stroke = Stroke(.011f)
    val halo = Brush.radialGradient(
        .74f to Color(0x6A9ABFE9), 1f to Color.Transparent, center = Offset.Zero, radius = 1.28f,
    )
    val glint = Brush.radialGradient(
        listOf(Color(0xB4F8F8FF), Color.Transparent), center = Offset(.68f, .73f), radius = .93f,
    )
    val facets = arrayOf(orb.rose, orb.mint, orb.azure)
    val colors = arrayOf(Color(0xFFFF2353), Color(0xFF06EDB5), Color(0xFF0679FF))
    val gradients = Array(3) { i ->
        Brush.horizontalGradient(
            listOf(colors[i].copy(alpha = .18f), colors[i].copy(alpha = .76f)), -.55f, .55f,
        )
    }
    val sheet = Path()
    val section = FloatArray(65) {
        val y = it / 32f - 1f
        sqrt((1f - y*y) / (1f + .39f*y))
    }
    onDrawBehind {
        val f = frame()
        orb.update(f, reducedMotion = !ValueAnimator.areAnimatorsEnabled())
        val r = size.minDimension * orb.scale
        if (r < .3f) return@onDrawBehind
        if (orb.discOpacity == 1f) {
            drawThinkingOrb(orb)
            return@onDrawBehind
        }
        val t = orb.lightTime
        val visible = 1f - orb.discOpacity
        val collapse = orb.sheetScale
        val power = orb.focus[2]
        val pos = orb.phase * environment.size
        val current = pos.toInt().coerceAtMost(environment.lastIndex)
        withTransform({ translate(center.x, center.y); scale(r, r, Offset.Zero) }) {
            drawCircle(halo, 1.28f, Offset.Zero, alpha = .42f * power * visible * orb.shellLight)
            rotate(-15f * sin(t * 4.6f) + 9.74f * cos(t * 2.3f), Offset.Zero) {
                drawCircle(environment[current], 1f, Offset.Zero, visible)
                drawCircle(environment[(current + 1) % environment.size], 1f, Offset.Zero, (pos - current) * visible)
            }
            drawCircle(shade, 1f, Offset.Zero, visible)
            rotate(-126f * t + 29f - 19.48f * sin(3.1f * t), Offset.Zero) {
                drawCircle(glint, 1f, Offset.Zero, alpha = .53f * visible, blendMode = BlendMode.Screen)
            }
            if (orb.shellLight < 1f) {
                drawCircle(Color(0xFF090A15), 1f, Offset.Zero, (1f - orb.shellLight) * visible)
            }
            withTransform({ clipPath(disk); scale(collapse, collapse, Offset.Zero) }) {
                for (i in facets.indices) {
                    val pose = facets[i]
                    sheet.rewind()
                    for (j in 0..128) {
                        val index = if (j <= 64) j else 128 - j
                        val y = index / 32f - 1f
                        val width = pose[2] * section[index]
                        val x = (if (j <= 64) width else -width) - pose[3] * (y*y - .31f) + .07f*y
                        if (j == 0) sheet.moveTo(x, -.84f) else sheet.lineTo(x, y * .84f)
                    }
                    sheet.close()
                    val tilt = kotlin.math.atan2(pose[1], pose[0]) * (180f / PI.toFloat())
                    rotate(-tilt, Offset.Zero) {
                        drawPath(sheet, gradients[i], alpha = (.61f + .26f * power) * visible, blendMode = BlendMode.Plus)
                    }
                }
                rotate(-115f * t - 129f + 7f * sin(t * 5f), Offset.Zero) {
                    drawPath(flare, Color(0x5BAAFBFF), alpha = visible, blendMode = BlendMode.Plus)
                    rotate(-143f - 39f * sin(t * 4.1f), Offset.Zero) {
                        drawPath(flare, Color(0x4178CEEF), alpha = visible, blendMode = BlendMode.Plus)
                    }
                }
                translate(orb.focus[0], orb.focus[1]) {
                    val zoom = (.22f + .59f * power) / (1f + orb.reply * (.27f - .38f * power))
                    scale(zoom, zoom, Offset.Zero) {
                        drawCircle(focus, 1f, Offset.Zero, alpha = visible, blendMode = BlendMode.Plus)
                    }
                }
            }
            drawCircle(Color.White, 1f, Offset.Zero, style = stroke, alpha = .26f * visible * orb.shellLight)
        }
        drawThinkingOrb(orb)
    }
}

/** Both renderers use the same six projected ovals over a translucent shell. */
internal fun DrawScope.drawThinkingOrb(orb: OrbMotion) {
    val opacity = orb.discOpacity
    val radius = size.minDimension * orb.scale
    if (opacity <= 0f || radius < .3f) return
    drawCircle(Color(0xB51B1C25), radius, center, opacity)
    for (disc in orb.discs) {
        val point = center + Offset(disc.x, disc.y) * radius
        val a = disc.major * radius
        val b = (disc.minor * radius).coerceAtLeast(.5f)
        rotate(disc.angle, point) {
            drawOval(Color(0xFFF4FCFF), point - Offset(a, b), Size(2f * a, 2f * b), opacity)
        }
    }
}
