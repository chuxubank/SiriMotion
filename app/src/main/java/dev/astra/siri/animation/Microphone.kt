package dev.astra.siri.animation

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.sin

// Coordinates are in a 192-unit square. The inner metal face is 130 units across.
internal fun Modifier.microphone(frame: () -> SiriFrame) = drawWithCache {
    val unit = size.minDimension / 192f
    val c = Offset(96f, 96f)
    val metal = Brush.sweepGradient(
        0f to Color(0xFFB9B8BA), .118f to Color(0xFF716B70), .22f to Color(0xFFD0CFD1),
        .37f to Color(0xFFF9F9FB), .47f to Color(0xFFCAC9CB), .60f to Color(0xFF606064),
        .70f to Color(0xFFAEADB0), .86f to Color(0xFFF9F9FB), 1f to Color(0xFFB9B8BA),
        center = c,
    )
    val bezel = Brush.sweepGradient(
        listOf(Color(0xFF161218), Color(0xFF100511), Color(0xFF373439), Color.Black,
            Color(0xFF050407), Color(0xFF45434A), Color(0xFF161218)), center = c,
    )
    val engraving = Brush.sweepGradient(
        listOf(Color(0xFF27232B), Color.Black, Color(0xFF666166), Color(0xFF07050A),
            Color.Black, Color(0xFF79747D), Color(0xFF27232B)), center = c,
    )
    val outerGlow = Brush.radialGradient(
        .66f to Color.Transparent, .78f to Color(0xFFBA8CFF),
        .82f to Color(0xB68D40FF), 1f to Color.Transparent, center = c, radius = 91f,
    )
    val arc = Brush.sweepGradient(
        0f to Color.Transparent, .58f to Color.Transparent, .84f to Color(0x88B897FF),
        .97f to Color.White, 1f to Color.Transparent, center = c,
    )
    val stand = Path().apply {
        moveTo(72.5f, 80f)
        lineTo(72.5f, 96f)
        arcTo(Rect(72.5f, 72.5f, 119.5f, 119.5f), 180f, -180f, false)
        lineTo(119.5f, 80f)
        moveTo(96f, 119f)
        lineTo(96f, 138.5f)
        moveTo(80f, 138.5f)
        lineTo(112f, 138.5f)
    }
    val standStroke = Stroke(5f)
    val socket = Path().apply {
        addRoundRect(RoundRect(Rect(81.6f, 48.7f, 110.4f, 111.2f), CornerRadius(14.4f)))
    }
    val reflection = Path().apply {
        moveTo(77f, 45f)
        lineTo(112f, 45f)
        lineTo(80f, 110f)
        close()
    }
    val grooves = Path().apply {
        if (unit > 1f) {
            for (i in 1..92) {
                val r = i * .7f
                addOval(Rect(c, r))
            }
        }
    }
    val hairline = Stroke(.29f)
    val rimStroke = Stroke(4.4f)
    val glowStroke = Stroke(10f)
    val enamel = Brush.verticalGradient(
        listOf(Color(0xFF130C32), Color(0xFF342054), Color(0xFF201237)), 47f, 113f,
    )
    val light = Brush.verticalGradient(
        0f to Color.Transparent, .14f to Color(0x985B3BFF), .23f to Color(0xFFC36AFF),
        .34f to Color(0xFFFF92FF), 1f to Color(0xFFB54CFA), startY = -18f, endY = 64f,
    )
    val spill = Brush.radialGradient(
        listOf(Color(0xEDFFEEFF), Color(0xAB994EFF), Color.Transparent), Offset.Zero, 28f,
    )
    val shadow = Brush.radialGradient(
        .76f to Color(0xB0000000), 1f to Color.Transparent, center = Offset(96f, 101f), radius = 89f,
    )

    onDrawBehind {
        val f = frame()
        val energy = f.level
        val top = 114f - energy * 66f
        withTransform({
            translate(center.x - 96f * unit, center.y - 96f * unit)
            scale(unit, unit, Offset.Zero)
        }) {
            drawCircle(shadow, 89f, Offset(96f, 101f))
            drawCircle(Color(0xFFCECBD2), 75.25f, c)
            drawCircle(metal, 74.6f, c)
            drawCircle(bezel, 70.2f, c)
            drawCircle(Color(0xFFFCFBFF), 65.25f, c)
            drawCircle(metal, 64.6f, Offset(96f, 96.4f))
            drawPath(grooves, Color(0x1A1C1722), style = hairline)
            translate(top = 1f) {
                drawPath(stand, Color.White, alpha = .85f, style = standStroke)
                drawRoundRect(Color.White, Offset(80f, 47f), Size(32f, 67f), CornerRadius(16f))
            }
            drawPath(stand, engraving, style = standStroke)
            drawRoundRect(Color(0xFF0D071B), Offset(80f, 47f), Size(32f, 66f), CornerRadius(16f))
            clipPath(socket) {
                drawPath(socket, enamel)
                translate(top = top) { drawRect(light, Offset(80f, -18f), Size(32f, 84f)) }
                if (unit > .35f) {
                    for (row in 0..14) for (column in 0..6) {
                        val x = 81.5f + column * 4.7f + (row % 2) * 2.35f
                        val y = 50f + row * 4.25f
                        val on = ease((y - top + 6f + 2f * sin(4f * row + column)) / 10f)
                        val intensity = .5f + .23f * sin(13f * f.seconds + column * 5f + row)
                        drawCircle(Color(0xFF8D4162), 1.42f, Offset(x, y), alpha = .24f)
                        drawCircle(Color(0xFFFFEDFF), 1.92f, Offset(x, y), alpha = on * intensity)
                    }
                }
                drawPath(reflection, Color(0x66EFEFFF))
            }
            translate(96f, (top + 4f).coerceAtMost(103f)) {
                drawCircle(spill, 28f, Offset.Zero, alpha = (energy * 2f).normalized(),
                    blendMode = BlendMode.Screen)
            }
            if (f.thinking > .005f) {
                drawCircle(outerGlow, 91f, c, alpha = .49f * f.thinking)
                rotate(f.seconds * 380f, c) {
                    drawCircle(arc, 70f, c, alpha = f.thinking, style = glowStroke)
                    drawCircle(arc, 72f, c, alpha = f.thinking, style = rimStroke)
                }
            }
        }
    }
}
