package dev.astra.siri.animation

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
            SiriStyle.Island -> GLASS + ISLAND_SHADER
            SiriStyle.Pearl -> GLASS + PEARL_SHADER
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
    return drawWithCache {
        shader.setFloatUniform("bounds", size.width, size.height)
        if (style == SiriStyle.Edge) {
            shader.setFloatUniform("radius", cornerRadius.toPx().coerceIn(0f, size.minDimension * .5f))
        }
        onDrawBehind {
            val f = frame()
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

// Positive distance is inside the rounded screen. The colored film, narrow line
// and much wider falloff share a contour, including through the four corners.
internal const val EDGE_SHADER = """
uniform float radius;

float3 spectrum(float v) {
    float3 c = mix(float3(.055,.66,1.),float3(.17,.40,1.),smoothstep(.04,.26,v));
    c = mix(c,float3(.69,.32,1.),smoothstep(.25,.48,v));
    c = mix(c,float3(1.,.24,.59),smoothstep(.47,.68,v));
    c = mix(c,float3(1.,.35,.18),smoothstep(.68,.88,v));
    return mix(c,float3(1.,.76,.20),smoothstep(.88,1.06,v));
}

half4 main(float2 xy) {
    float2 p = xy - .5*bounds;
    float base = min(bounds.x,bounds.y);
    float2 b = abs(p) - .5*bounds + radius;
    float d = radius - length(max(b,0.)) - min(max(b.x,b.y),0.);
    if (d > .15*base || d < -1.) return half4(0.);
    float t = motion.x;
    float e = motion.y;
    float2 uv = 2.*p/bounds;
    float a = atan(uv.y,uv.x);
    float drift = t*.82 + .23*sin(t*1.61);
    float hue = .52 + .39*sin(2.*a - drift + .28*sin(3.*a+t*.96))
                     + .17*sin(3.*a-t*1.35+.45) + .06*cos(5.*a+1.29*t);
    float lobe = .51+.27*cos(4.*a+2.75*t)+.22*sin(7.*a-3.45*t);
    float ripple = .5+.5*sin(11.*a+t*5.+sin(4.*a-2.*t));
    float pulse = .30+.47*lobe+e*(.46+.91*lobe+.26*ripple);
    float band = max(1.1,base*(.0021+.008*pulse));
    float x = max(0.,d);
    float core = exp(-sq(x/band)*.70);
    float glow = exp(-x/(base*(.009+.013*pulse)));
    float mist = exp(-sq(x/(base*(.021+.032*pulse))));
    float3 col = spectrum(hue+.047*glow);
    float3 light = mix(col,float3(1.),.19*core+.29*exp(-x/(.19*band)));
    float alpha = saturate1(.52*core + .50*glow + .215*mist) * smoothstep(-.55,.55,d);
    alpha *= 1.-smoothstep(.1,.15,x/base);
    // Follow the wake from the side key outward on activation.
    float distance = abs(atan(uv.y+.29,uv.x));
    float sweep = motion.w*3.62;
    float reveal = 1.-smoothstep(sweep-.42,sweep+.07,distance);
    alpha *= reveal*(1.-.16*motion.z);
    return half4(light*alpha,alpha);
}
"""
