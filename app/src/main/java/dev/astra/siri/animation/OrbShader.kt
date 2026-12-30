package dev.astra.siri.animation

// The shell stays circular. Separate, bent sheets change apparent width and
// orientation inside it. All distances below are in units of the sphere radius.
internal const val ORB_SHADER = """
float3 sheet(float2 p, float angle, float tilt, float bow, float3 tint, float aa) {
    float2 v = turn(p,angle);
    float along = v.y/(.64 + .21*tilt);
    float crosswise = (v.x + bow*(along*along-.41) + .115*along) / tilt;
    float d = along*along + crosswise*crosswise*(1.+.38*along);
    float coverage = 1.-smoothstep(1.-aa,1.+aa,d);
    float lit = .50+.39*crosswise+.24*along + .11*d;
    return coverage * tint * max(.16,lit);
}

// One luminous fold with a pointed end and curved sides.
float3 fold(float2 p, float angle, float reach, float breadth, float bend,
            float3 tint, float aa) {
    float2 v = turn(p,angle);
    float y = v.y/reach;
    float dx = v.x + bend*y*(1.-y);
    float edge = (1.-y) * (breadth*sqrt(max(0.,y+.24)));
    float coverage = (1.-smoothstep(-aa,aa,abs(dx)-edge))*smoothstep(-.24,-.14,y);
    return tint*coverage*(.32+.38*y+.25*dx/max(.04,breadth));
}

half4 main(float2 xy) {
    float t = motion.x;
    float e = sqrt(motion.y);
    float think = motion.z;
    float size = min(bounds.x,bounds.y);
    float radius = size*(.318+.091*e+.008*sin(3.1*t)-.01*think);
    float2 p = (xy-.5*bounds)/radius;
    float r2 = dot(p,p);
    if (r2>2.85) return half4(0.);
    float r = sqrt(r2);
    float aa = min(.13,1.25/radius);
    float spin = 2.17*t + .45*sin(2.6*t) + .10*e;
    float2 uv = turn(p,-spin);
    float2 h = turn(uv,.61*sin(1.4*t));
    float3 rose = float3(1.,.074,.34);
    float3 aqua = float3(.012,1.,.986);
    float3 blue = float3(.013,.37,1.);
    float3 green = float3(.026,1.,.53);

    // Moving sources reflected in the glass.
    float redLight = sq(saturate1(-.84*uv.x-.31*uv.y+.24));
    float cyanLight = sq(saturate1(.88*h.y+.22*h.x+.26));
    float blueLight = sq(saturate1(-.83*uv.y+.31*uv.x+.24));
    float greenLight = sq(saturate1(.83*h.x+.20-.29*h.y));
    float3 env = redLight*rose*(.78+.27*sin(t*2.))
               + cyanLight*aqua*(.68+.32*cos(t*3.13))
               + blueLight*blue + greenLight*green*(.71+.42*sin(t*2.37));
    // Occlusion and reflected light move across the shell independently.
    float2 lamp = turn(p,3.1*t+.2*sin(t*4.));
    float glint = sq(saturate1(1.36*lamp.y-.31*lamp.x-.42));
    float shade = smoothstep(-.86,.05,lamp.y+.32*sin(t*3.));
    env *= .18+.82*shade;
    float3 rim = .12+env*.81+.74*glint;
    float outer = min(1.50, .499*size/radius);
    float halo = exp(-sq(max(0.,r-1.)*5.))*(1.-smoothstep(1.,outer,r));
    float4 outside = float4(rim*.37,.86)*halo*(.24+.42*e);
    if (r>1.+aa) return half4(outside);

    float z = sqrt(max(0.,1.-r2));
    float fresnel = 1.-z;
    float glaze = (.26+.41*e)*(.76+.24*sin(2.6*t+1.8*uv.y));
    float3 col = float3(.05,.043,.074) + env*(glaze+.15*fresnel);
    col += rim*(.27*sq(fresnel)+.12*exp(-sq((r-.988)*75.)));
    col += glint*(.20+.24*e)*(.58+.42*env);

    float2 q = p*(1.-.052*z) - (.045+.046*e)*float2(sin(t*2.31),cos(t*3.2));
    float3 layers = sheet(q,.80+spin,.43+.20*sin(3.*t),.24,rose,.012+2.*aa);
    layers += sheet(q,-.64+spin,.44+.21*cos(2.8*t),-.23,blue,.016+2.*aa);
    layers += sheet(q,-.41-spin*.62,.33+.22*sin(3.7*t),.21,green,.015+2.*aa);
    col += layers*(.49+.56*e)*(.47+.53*shade);

    float a = -spin*.79+.28*sin(t*4.);
    col += fold(q,a,.674+.14*cos(3.4*t),.33+.22*sin(2.7*t),-.34,aqua,aa);
    col += fold(q,a+2.81,.596+.20*sin(3.*t),.27+.16*cos(3.4*t),.30,rose,aa);
    col += fold(q,a+1.28+.55*sin(t*2.7),.60+.21*cos(2.7*t),.33+.24*sin(2.4*t),.33,
                mix(green,blue,.5+.5*cos(3.*t)),aa)*.69;
    col += fold(q,a+4.26+.81*cos(t*2.4),.524+.19*sin(3.8*t),.24+.17*cos(2.3*t),-.36,aqua,aa)*.65;

    // A concentrated white focus inside a softer, chromatically split bloom.
    float2 hot = q - (.037+.12*e)*float2(cos(t*3.63),sin(t*3.43));
    float2 v = turn(hot,-spin*.83);
    float3 tint = mix(rose,aqua,smoothstep(-.31,.26,v.x-.47*v.y));
    float l = (.94+.24*cos(t*3.))*sq(v.x)+1.26*sq(v.y+.13*sq(v.x));
    col += (.41+.49*e)*exp(-l/(.125+.16*e))*(.46+.54*tint);
    col += (1.12+.36*e)*exp(-l/sq(.122+.186*e));
    col += .12*exp(-sq((v.y-.19*v.x)/.043)-sq(v.x/.53));
    col += .12*exp(-sq((v.x+.17*v.y)/.055)-sq(v.y/.40));
    // Roll off each channel gradually to preserve the color in bright overlaps.
    float3 shoulder = max(col - float3(.62), 0.);
    col = min(col,.62) + .43*(1.-exp(-shoulder*2.45));
    col += .17*exp(-l/.018);
    float mask = 1.-smoothstep(1.-aa,1.+aa,r);
    return half4(mix(outside,float4(clamp(col,0.,1.),1.),mask));
}
"""
