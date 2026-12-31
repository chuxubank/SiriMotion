package dev.astra.siri.animation

import android.animation.ValueAnimator
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp

@Composable
internal fun Modifier.opticalEffect(
    style: SiriStyle,
    cornerRadius: Dp,
    frame: () -> SiriFrame,
): Modifier {
    if (Build.VERSION.SDK_INT >= 33) {
        val shader = shaderEffect(style, cornerRadius, frame)
        if (shader != null) return shader
    }
    return canvasOptics(style, cornerRadius, frame)
}

@RequiresApi(33)
@Composable
private fun Modifier.shaderEffect(
    style: SiriStyle,
    cornerRadius: Dp,
    frame: () -> SiriFrame,
): Modifier? {
    val shader = remember(style) {
        val source = when (style) {
            SiriStyle.Orb -> ORB_SHADER
            SiriStyle.Edge -> EDGE_SHADER
            SiriStyle.Island -> ISLAND_SHADER
            SiriStyle.Pearl -> PEARL_SHADER
            else -> error("Not an optical effect")
        }
        try {
            RuntimeShader(UNIFORMS + source)
        } catch (failure: IllegalArgumentException) {
            Log.w("SiriAnimation", "Using Canvas for $style", failure)
            null
        }
    } ?: return null
    val brush = remember(shader) { ShaderBrush(shader) }
    val orb = remember(style) { if (style == SiriStyle.Orb) OrbMotion() else null }
    val lens = remember(style) {
        when (style) {
            SiriStyle.Island -> LensMotion(island = true)
            SiriStyle.Pearl -> LensMotion(island = false)
            else -> null
        }
    }
    return drawWithCache {
        shader.setFloatUniform("bounds", size.width, size.height)
        if (style == SiriStyle.Edge) {
            shader.setFloatUniform("radius", cornerRadius.toPx().coerceIn(0f, size.minDimension * .5f))
        }
        onDrawBehind {
            val f = frame()
            if (orb != null) {
                orb.update(f, reducedMotion = !ValueAnimator.areAnimatorsEnabled())
                if (orb.discOpacity < 1f) {
                    shader.setFloatUniform("lights", orb.lights)
                    shader.setFloatUniform("rose", orb.rose)
                    shader.setFloatUniform("mint", orb.mint)
                    shader.setFloatUniform("azure", orb.azure)
                    shader.setFloatUniform("focus", orb.focus)
                    shader.setFloatUniform("motion", orb.lightTime, orb.sheetScale, orb.shellLight, orb.reply)
                    drawRect(brush, alpha = 1f - orb.discOpacity)
                }
                drawThinkingOrb(orb)
                return@onDrawBehind
            }
            if (lens != null) {
                lens.update(f, size.width, size.height)
                shader.setFloatUniform("lens", lens.radius, lens.stem, lens.rise, lens.glass)
                shader.setFloatUniform("ray", lens.span, lens.height, lens.phase, lens.amplitude)
                if (style == SiriStyle.Island) shader.setFloatUniform("beads", lens.beads)
            }
            val transition = if (style == SiriStyle.Pearl) f.expansion else f.reveal
            shader.setFloatUniform("motion", f.seconds, f.level, f.thinking, transition)
            drawRect(brush)
        }
    }
}

private const val UNIFORMS = """
uniform float2 bounds;
uniform float4 motion;

float sq(float a) { return a * a; }
float saturate1(float a) { return clamp(a, 0., 1.); }
float2 turn(float2 p, float a) {
    float c = cos(a), s = sin(a);
    return float2(c*p.x - s*p.y, s*p.x + c*p.y);
}
"""
