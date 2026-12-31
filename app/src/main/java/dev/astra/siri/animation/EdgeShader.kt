package dev.astra.siri.animation

internal const val EDGE_SHADER = """
uniform float radius;

// Arc length on the nearest point of a rounded rectangle, in turns clockwise
// from the middle of the right edge. The two fronts travel at the same speed
// on a long side, around a corner and across a short side.
float perimeter(float2 p, float2 b, float quarter, float bend) {
    float s;
    if (b.y <= 0. && b.x > b.y) {
        s = abs(p.y);
    } else if (b.x <= 0.) {
        s = quarter - abs(p.x);
    } else {
        s = bounds.y*.5 - bend + bend*atan(b.y,b.x);
    }
    if (p.x < 0.) s = 2.*quarter - s;
    return (p.y < 0. ? -s : s)/max(4.*quarter,1.);
}

float3 spectrum(float v) {
    float3 c = mix(float3(.028,.71,1.),float3(.07,.32,1.),smoothstep(.04,.23,v));
    c = mix(c,float3(.53,.142,1.),smoothstep(.21,.40,v));
    c = mix(c,float3(.91,.19,.97),smoothstep(.39,.54,v));
    c = mix(c,float3(1.,.105,.43),smoothstep(.53,.68,v));
    c = mix(c,float3(1.,.29,.15),smoothstep(.68,.86,v));
    return mix(c,float3(1.,.68,.048),smoothstep(.82,.97,v));
}

half4 main(float2 xy) {
    float2 p = xy - .5*bounds;
    float base = min(bounds.x,bounds.y);
    float2 b = abs(p) - .5*bounds + radius;
    float d = radius - length(max(b,0.)) - min(max(b.x,b.y),0.);
    float progress = motion.w;
    if (progress <= 0. || d < -1. || (d > .17*base && progress >= 1.)) return half4(0.);
    // Deep inside the corner, round the projection too. Otherwise the
    // nearest side switches abruptly and cuts a diagonal seam in the flash.
    float bend = max(radius,min(base*.46,d+.072*base));
    float quarter = .5*(bounds.x+bounds.y) - .42920367*bend;
    float s = perimeter(p,b+(bend-radius),quarter,bend);
    float t = motion.x;
    float e = sqrt(motion.y)*(1.-.74*motion.z);
    float x = max(0.,d)/base;
    float a = s*6.2831853;

    // Bright segments slide past each other. Tint and thickness travel at
    // different rates and the glow trails the thin, saturated outer film.
    float warp = .35*sin(a*3.-2.12*t) + .19*cos(a*4.+2.87*t);
    float v = a + .11*warp + x*1.9;
    float cold = sin(v*2.+.91*t+.74*sin(2.31*t));
    float warm = cos(v*3.-1.68*t+.53*sin(1.36*t+.4));
    float hue = .501 - .265*cold - .215*warm + .15*sin(a-1.83*t-1.3);
    float lobe = .49+.28*sin(4.*a+4.18*t+warp)+.21*cos(7.*a-4.7*t);
    float strength = .29+.30*lobe + e*(.30+1.11*lobe);
    float band = max(.94/base,.0029+.0078*strength);
    float film = 1.-smoothstep(.34,1.64,x/band);
    float hot = exp(-x/(.005+.012*strength));
    float bloom = exp(-sq(x/(.017+.031*strength)));
    float fog = exp(-sq(x/(.039+.048*strength)));
    float3 color = spectrum(hue+.056*(1.-film));
    float3 light = mix(color,float3(1.),.038*film+.10*saturate1(strength-1.)*hot);
    float alpha = (.61*film+.36*hot+.27*bloom+.109*fog)*(1.-.22*motion.z);
    alpha *= 1.-smoothstep(.11,.17,x);

    if (progress < 1.) {
        float start = .145*bounds.y/(4.*quarter);
        float path = 2.*abs(fract(s+start+.5)-.5);
        float sweep = 1.52*progress + .11*sin(progress*3.141593);
        float passed = sweep - path;
        float front = smoothstep(-.065,.048,passed)*smoothstep(0.,.095,progress);
        float pulse = exp(-sq((passed-.09)*4.8))*(1.-smoothstep(.62,1.,progress));
        float2 key = (xy-float2(bounds.x,bounds.y*.355))/base;
        float flash = exp(-dot(key,key)*5.6) * smoothstep(0.,.18,progress)
                      * (1.-smoothstep(.24,.70,progress));
        float surge = pulse * exp(-sq(x/.175));
        float3 arrival = mix(float3(.18,.69,1.),float3(.99,.43,.87),
                             .5-.5*sin(2.*a+1.1));
        light = mix(light,arrival,.81*pulse);
        alpha = front*(alpha+.4*surge);
        float pulseAlpha = flash*.75;
        float combined = alpha*(1.-pulseAlpha)+pulseAlpha;
        float3 scatter = mix(float3(.45,.75,1.),float3(1.,.84,1.),smoothstep(-.03,.43,-key.y));
        light = mix(light,scatter,pulseAlpha / max(.0001,combined));
        alpha = combined;
    }
    alpha = saturate1(alpha)*smoothstep(-.55,.55,d);
    return half4(light*alpha,alpha);
}
"""
