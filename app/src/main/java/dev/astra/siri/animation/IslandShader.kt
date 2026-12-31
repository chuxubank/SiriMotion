package dev.astra.siri.animation

internal const val ISLAND_SHADER = """
uniform float4 lens;
uniform float4 ray;
uniform float beads;

// Two counter-moving colored faces meet at a bright crease. At rest the
// dispersion is slight. A louder voice opens up the faces and separates hues.
float3 islandWave(float2 p, float t, float e, float aa) {
    float x = p.x;
    float y = p.y;
    float env = exp(-sq(x)*3.06)*(1.-smoothstep(.74,.99,abs(x)));
    float phase = ray.z;
    float slope = env*(.061+.053*e)*sin(phase+3.45*x);
    float bend = sin(phase+.69-2.9*x);
    float mid = y-slope;
    float height = .012+(.056+.194*e)*env*(.62+.38*sq(bend));
    float width = .026+aa+.06*height;
    float top = mid+height;
    float bottom = mid-height;
    float body = smoothstep(-width,width,top)*(1.-smoothstep(-width,width,bottom));
    float depth = mid/height;
    float prism = bend-.69*x+.085*sin(t*4.8);
    float warm = smoothstep(-.29,.29,depth*prism+.39*x);
    float spectrum = smoothstep(-.94,.91,sin(phase+3.4*x));
    float3 red = mix(float3(1.,.029,.36),float3(1.,.12,.018),spectrum);
    float3 blue = mix(float3(.26,.07,1.),float3(.02,.68,1.),spectrum);
    float3 tint = mix(blue,red,warm);
    float3 center = mix(float3(.05,.95,1.),float3(1.,.72,.07),warm);
    float saturation = smoothstep(.0,.81,e);
    float core = exp(-sq((depth-.27*cos(phase-4.56*x))*(1.31+1.64*e)));
    float3 color = mix(tint,center,1.-smoothstep(.19,1.,abs(depth)));
    color = mix(.64+.36*color,color,saturation);
    float glint = exp(-sq((x+.15*sin(3.36*t))*2.13));
    float3 light = (color*(.74+.26*env)+core*glint*(1.01-.56*e))*body;
    light += tint*.31*exp(-sq(mid/(height+.074)));
    light += .088*glint*exp(-sq(mid/.20));
    return light * sqrt(env);
}

float3 spinner(float2 p, float t, float aa) {
    float2 q = turn(p,-t*3.75);
    float theta = atan(q.y,q.x+.00001);
    float angle = mod(theta+.523599,1.047198)-.523599;
    float turnRadius = .205 + .018*sin(t*6.);
    float dist = length(length(q)*float2(cos(angle),sin(angle))-float2(turnRadius,0.));
    float pulse = .5+.5*cos(theta-2.7*t);
    float size = .061+.019*pulse;
    float bead = 1.-smoothstep(size-aa,size+aa,dist);
    return (.78+.22*pulse)*(float3(.98,.99,1.)*bead +
           float3(.72,.82,1.)*.48*exp(-sq(dist/.14))+.12*exp(-sq(dist/.26)));
}

half4 main(float2 xy) {
    float t = motion.x;
    float e = sqrt(motion.y);
    float unit = lens.x+lens.z;
    float aa = min(.15,.94/unit);
    float2 p = (xy-.5*bounds + float2(0.,lens.z))/unit;
    float rad = lens.x/unit;
    float stem = lens.y/unit;
    float2 normal = float2(max(abs(p.x)-stem,0.),p.y);
    float d = length(normal)-rad;
    if (d > aa) return half4(0.);
    float coverage = 1.-smoothstep(-aa,aa,d);
    float2 q = p*unit/ray.xy;
    float exposed = lens.w;
    float lower = smoothstep(-.035,.44,q.y)*exposed;
    float3 color = float3(.012,.016,.021);
    float3 wave = islandWave(float2(q.x,q.y-.134),t,e,aa);

    // A clear lower lens, an opaque sensor cap and a reflection that curves
    // around the inside bevel. Preserve the actual background through the lens.
    float fresnel = exp(12.*d);
    float2 lens = q*(1.-.36*fresnel);
    float3 left = float3(.22,.51,.87)*exp(-sq((lens.x+.58)*2.3));
    float3 right = float3(.89,.65,.54)*exp(-sq((lens.x-.47)*2.77));
    float caustic = exp(-sq((q.x+.30+.085*sin(t*3.))*2.46)-sq((q.y-1.)*4.4));
    float3 tint = mix(float3(.42,.72,1.),float3(1.,.80,.6),.5+.5*sin(p.x*3.+t*.94));
    float side = exp(-sq((q.y-.16)*3.8))*abs(q.x);
    color += exposed*(.079*exp(-sq((q.y-.08)*4.3))+.055*side);
    color += lower*((left+right)*(.14+.17*fresnel)+.021+.43*caustic);
    float line = exp(d/(.008+.4*aa));
    float echo = exp(-sq((d+.054)/.027));
    float glint = .28+.47*lower+.42*side+.38*caustic*lower;
    color += (.65+.35*exposed)*glint*(line*(.67+.62*tint)+.22*fresnel*tint);
    color += lower*(.105*echo+.28*line)*(.27+tint);
    color += wave*smoothstep(.06,.98,exposed);
    if (beads>0.) {
        color += spinner((p+float2(stem,0.))/(.5+.5*beads),t,aa)*beads;
    }
    float alpha = 1.-.76*lower;
    float3 col = clamp(color,0.,1.);
    return half4(col,max(alpha,max(col.r,max(col.g,col.b))))*coverage;
}
"""
