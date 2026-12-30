package dev.astra.siri.animation

// Shared caustics for the Siri AI launch animation and the in-callout indicator.
// Each light sheet is bounded by two independent curves. A small offset between
// the red and blue masks refracts the edges without blurring the center.
internal const val GLASS = """
float strip(float y, float a, float b, float soft) {
    return smoothstep(min(a,b)-soft,min(a,b)+soft,y)
         - smoothstep(max(a,b)-soft,max(a,b)+soft,y);
}

// White light refracts into a cool and a warm edge. The folds meet out
// of phase, so the bright spot travels from one side of the lens to the other.
float3 glassWave(float2 p, float t, float height, float open, float aa) {
    float x = p.x, y = p.y;
    float env = exp(-sq(x)*mix(3.1,2.53,open))*(1.-smoothstep(.77,1.,abs(x)));
    float phase = t*3.86 - .54 + .18*sin(3.*t) + max(0.,t-1.78)*1.97;
    float h = env*height;
    float a = h*sin(phase + x*2.84);
    float b = h*sin(phase + 1.48 + x*3.36);
    float c = h*sin(phase - 1.64 - x*2.20);
    float mid = .5*(a+b);
    float spread = mix(.025,.009,open)+aa;
    float delta = (.014+.021*open)*env;
    float3 s = float3(strip(y+delta,a,b,spread),strip(y,a,b,spread),
                      strip(y-delta,a,b,spread));
    float3 f = float3(strip(y-delta,c,a,spread),strip(y,c,a,spread),
                      strip(y+delta,c,a,spread));
    float focus = exp(-sq(x-.18*sin(4.*t))*6.);
    float beam = exp(-sq((y-mid)/(.031+height*.24)));
    float3 tint = mix(float3(.34,.65,1.),float3(1.,.72,.36),smoothstep(-.055,.055,mid-y));
    float3 wave = s*(.81-.18*open) + f*(.086+.17*open);
    wave += strip(y,b,c,spread)*(.10+.13*open)*float3(.78,.81,.91);
    wave *= (env*.30 + focus*.69);
    wave += (.52-.06*open)*beam*focus*tint;
    wave += .195*env*exp(-sq((y-mid)*3.7)) + .108*exp(-sq(x*2.22)-sq(y*2.1));
    wave += .196*exp(-sq(x*3.5)-sq((y-mid)*8.));
    return wave;
}

float3 islandWave(float2 p, float t, float e) {
    float x = p.x, y = p.y;
    float env = exp(-sq(x)*3.82);
    float phase = t*4.8+.51*sin(2.*t);
    float mid = (.105+.04*e)*env*sin(phase+2.6*x);
    float bend = (.025+.118*e)*env*sin(phase*.86-3.3*x);
    float width = .018 + .067*env;
    float warm = exp(-sq((y-mid-bend)/width));
    float cool = exp(-sq((y-mid+bend)/width));
    float core = exp(-sq((y-mid)/(.044+.035*e)));
    float violet = .5+.5*sin(t*3.5+4.*x);
    float3 ruby = mix(float3(1.,.71,.44),float3(1.,.05,.07+.47*violet),e);
    float3 cyan = mix(float3(.43,.73,1.),float3(.03,.44+.31*violet,1.),e);
    float3 wave = (warm*ruby + cool*cyan)*(.8+.31*e);
    wave += exp(-sq((y-mid-bend*.49)/width)) * float3(.81,.55,.07) * e;
    wave += (.6-.36*e)*core;
    wave += .17*exp(-sq((y-mid)/.22));
    return wave * env*(1.-smoothstep(.76,1.,abs(x)));
}

float3 rim(float2 p, float d, float t, float aa) {
    float angle = atan(p.y,p.x);
    float sector = sin(angle*3.+t*.81);
    float3 refraction = mix(float3(.22,.56,1.),float3(1.,.61,.24),.5+.5*sector);
    float focus = sq(saturate1(.55+.58*sin(angle)*sin(3.42*t+.76)));
    float glint = exp(-sq(p.y+.079*sin(2.7*t+p.x))*48.);
    float amount = .11+.80*focus+.50*glint;
    float edge = exp(-abs(d)/(.007+aa*.48));
    return (refraction*edge*1.21 + (.37+refraction*.1)*exp(-abs(d)*15.))*amount
           + glint*exp(-abs(d+.042)*14.)*.28;
}
"""

internal const val ISLAND_SHADER = """
half4 main(float2 xy) {
    float t = motion.x;
    float e = sqrt(motion.y);
    float processing = smoothstep(.04,.95,motion.z);
    float entering = 1.-smoothstep(0.,.75,motion.w);
    float k = max(processing,entering);
    float unit = min(bounds.x*.285,bounds.y*.365);
    float aa = 1.12/unit;
    float2 p = (xy-.5*bounds)/unit;
    // The idle capsule and the longer processing capsule share the same top.
    float dy = max(.57*processing,.76*entering);
    p.y += dy;
    float rad = 1.-dy;
    float len = max(1.12*processing,.61*entering);
    float d = length(float2(max(0.,abs(p.x)-len),p.y))-rad;
    float mask = 1.-smoothstep(-aa,aa,d);
    if (mask==0.) return half4(0.);
    float lower = smoothstep(-.13,.83,p.y);
    float3 tint = float3(.019,.023,.036) + lower*float3(.081,.091,.107);
    float2 q = float2(p.x,p.y-.045);
    float3 wave = islandWave(q,t,e);
    float3 col = tint + (1.-smoothstep(.0,.44,k))*wave;
    col += rim(p,d,t,aa)*mix(.88,.31,k);
    // Six beads rotate around the leading end of the compressed island.
    if (processing>.48) {
        float2 local = turn(p + float2(len,0.),-t*3.35);
        float ang = atan(local.y,local.x);
        float v = mod(ang+.523599,1.047198)-.523599;
        float2 spot = length(local)*float2(cos(v),sin(v))-float2(.193,0.);
        float dotSize = .070+.014*sin(ang+t*8.);
        col += smoothstep(.48,.93,processing)*(1.-smoothstep(dotSize-aa,dotSize+aa,length(spot))
                 + .39*exp(-sq(length(spot)/.137)));
    }
    float alpha = (1.-.39*lower*(1.-k))*mask;
    float3 result = clamp(col,0.,1.)*mask;
    return half4(result,max(alpha,max(result.r,max(result.g,result.b))));
}
"""

internal const val PEARL_SHADER = """
half4 main(float2 xy) {
    float t = motion.x;
    float e = sqrt(motion.y);
    float k = motion.w;
    float rad = min(bounds.x,bounds.y)*(.318+.013*sin(t*3.)+.023*e);
    float2 p = xy-.5*bounds;
    // The glass zooms past the viewer, leaving the light ribbon in place.
    float unfold = 1.-sq(1.-k);
    float2 scale = float2(mix(rad,bounds.x*.495,unfold),rad*mix(1.,.78,unfold));
    float2 q = p/scale;
    float aa = 1./rad;
    float2 glass = p/(rad*(1.+4.75*k));
    float r = length(glass);
    if (r>1.1 && dot(q,q)>2.41) return half4(0.);
    float d = r-1.;
    float fade = 1.-smoothstep(.04,.77,k);
    float mask = (1.-smoothstep(-aa,aa,d))*fade;
    float3 reflection = rim(glass,d,t,aa);
    float3 interior = float3(.045,.044,.051) + .025*max(q.y,0.);
    float3 color = (reflection + interior)*mask;
    float height = mix(.128+.017*e,.205+.296*e,unfold);
    float3 wave = glassWave(q,t,height,k,aa);
    color += (wave + .051*exp(-dot(q,q)*1.44))*(1.-smoothstep(1.01,1.55,length(q)));
    float2 uv = abs(p)*2./bounds;
    float edge = 1.-smoothstep(.83,1.,max(uv.x,uv.y));
    color *= edge;
    color = clamp(color,0.,1.);
    float alpha = max(mask*edge,max(color.r,max(color.g,color.b)));
    return half4(color,alpha);
}
"""
