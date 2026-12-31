package dev.astra.siri.animation

internal const val PEARL_SHADER = """
uniform float4 lens;
uniform float4 ray;

float strip(float y, float a, float b, float soft) {
    return smoothstep(min(a,b)-soft,min(a,b)+soft,y)
         - smoothstep(max(a,b)-soft,max(a,b)+soft,y);
}

// The highlights slide along the rim as the central ray tilts. The sharp
// glints and the much softer reflection just inside the shell are separate.
float3 pearlShell(float2 p, float r, float t, float aa) {
    float d = abs(1.-r);
    float phase = sin(3.08*t+.57);
    float spot = exp(-sq((p.y-.076*sin(t*3.+2.*p.x))/.19));
    float band = sq(smoothstep(-.33,.9,p.y*phase-.21*p.x));
    float side = exp(-sq((p.y+.12*phase)*2.86))*sq(p.x);
    float3 gold = float3(1.,.59,.19);
    float3 sky = float3(.083,.43,1.);
    float3 tint = mix(sky,gold,smoothstep(-.48,.48,3.55*p.x*p.y+.26*phase));
    float thin = exp(-d/(.0046+.37*aa));
    float roll = exp(-d*14.);
    float caustic = exp(-sq((d-.047)*32.));
    float3 rim = (thin*(.072+1.23*tint)+.22*roll*(.72+.28*tint))*(.165+1.04*band+.53*side);
    rim += (.064+.69*band)*thin*(.83+.58*spot);
    rim += (.28*caustic+.44*roll)*side*(.44+.56*spot);
    rim += (.09*spot+.055*band)*thin + .06*spot*exp(-d*4.)+.011*exp(-sq(r/.79));
    return rim;
}

// A slow ray bends in the sphere. After the lens recedes it splits into two
// thin, intersecting surfaces. Dispersion is strongest at the crossing.
float3 pearlRay(float2 p, float t, float e, float open, float aa) {
    float x = p.x, y = p.y;
    float env = exp(-sq(x)*mix(1.8,3.68,open))*(1.-smoothstep(.79,1.,abs(x)));
    float closed = 3.13*t+.32;
    float arc = .034+(.146+.024*e)*env*sin(closed+1.19*x);
    float dist = y - arc;
    float spread = .022 + .029*env + .78*aa;
    float side = cos(closed+1.7*x);
    float3 ice = float3(.26,.66,1.);
    float3 fire = float3(1.,.62,.25);
    float3 fringe = mix(ice,fire,smoothstep(-.043,.043,-side*dist));
    float3 small = (.83*exp(-sq(dist/spread)) + .25*exp(-sq(dist/.137))) * (.31+.89*fringe);
    small += .101*exp(-sq(dist/.29))+.096*exp(-sq(y/.51));
    small *= env*exp(-sq(x)*1.36);
    small += .088*exp(-sq(dist/.062));
    if (open<=0.) return small;

    float phase = ray.z;
    float amplitude = ray.w*env;
    float a = amplitude*sin(phase-.12+1.24*x);
    float b = amplitude*sin(phase+1.12+3.70*x);
    float c = amplitude*sin(phase+2.88+2.32*x+.33*sin(t*4.));
    float tail = amplitude*sin(phase-1.46-2.47*x);
    float f = y-.061;
    float soft = .004+aa;
    float delta = .012*env;
    float center = exp(-sq(x-.078*sin(3.4*t))*8.1);
    float3 layer = float3(strip(f+delta,a,b,soft),strip(f,a,b,soft),strip(f-delta,a,b,soft));
    float3 back = float3(strip(f-delta,c,b,soft),strip(f,c,b,soft),strip(f+delta,c,b,soft));
    float3 white = float3(.88,.93,1.);
    float3 surface = (.40*layer+.151*back+.12*white*strip(f,a,tail,soft))*env;
    surface *= .75+.26*cos(phase-7.*x);
    float ridge = f-b;
    float3 split = mix(ice,fire,smoothstep(-.035,.035,(a-b)*6.*ridge));
    float beam = exp(-sq(ridge/(.009+.019*env)));
    float3 shine = (.53*beam+.43*exp(-sq(ridge/.054)))*split;
    float hub = f-.5*(a+b);
    shine += (.30+.51*white)*exp(-sq(hub/.061))*(.47+.32*exp(-sq((a-b)*7.)));
    float3 aura = mix(ice,fire,smoothstep(-.04,.04,(a-b)*(f-a)*6.));
    shine += .34*aura*exp(-sq((f-a)/.033));
    float seam = f-tail;
    float3 dispersed = mix(ice,fire,smoothstep(-.015,.015,seam));
    shine += .18*dispersed*exp(-sq(seam/.021)-sq((tail-a)/.16));
    shine += .16*exp(-sq(hub/.169)) + .12*exp(-sq(f/.35));
    return mix(small,surface + shine*center,open);
}

half4 main(float2 xy) {
    float2 p = xy-.5*bounds;
    float t = motion.x;
    float e = sqrt(motion.y);
    float k = motion.w;
    float open = k*(2.-k);
    float zoom = lens.x;
    float2 glass = p/zoom;
    float r = length(glass);
    float fade = lens.w;
    float2 uv = abs(p)*2./bounds;
    float edge = (1.-smoothstep(.77,1.,uv.x))*(1.-smoothstep(.68,1.,uv.y));
    float3 col = float3(0.);
    float alpha = 0.;
    if (fade>0. && r<=1.09) {
        float aa = .93/zoom;
        alpha = (1.-smoothstep(1.-aa,1.+aa,r))*fade;
        col = (.020+pearlShell(glass,r,t,aa))*alpha;
    }
    float2 scale = ray.xy;
    float2 q = p/scale;
    if (abs(q.x)<1. && abs(q.y)<1.1) {
        col += pearlRay(q,t,e,open,.77/scale.y)*(1.-smoothstep(.87,1.,abs(q.x)));
    }
    col += .026*exp(-dot(glass,glass)*.56)*fade;
    col = clamp(col,0.,1.);
    return half4(col,max(alpha,max(col.r,max(col.g,col.b))))*edge;
}
"""
