package dev.astra.siri.animation

internal const val ORB_SHADER = """
uniform float3 lights[4];
uniform float4 rose;
uniform float4 mint;
uniform float4 azure;
uniform float4 focus;

// A bowed, tilted disk. Width changes with depth, so a sheet can turn into
// a thin crescent without losing its rounded ends or its edge highlight.
float3 facet(float2 p, float4 pose, float3 start, float3 end, float aa) {
    float2 v = float2(dot(p,float2(pose.x,-pose.y)),dot(p,pose.yx));
    float y = (v.y+.034*pose.y)/.785;
    float x = (v.x + pose.w*(y*y-.31) - .07*y)/pose.z;
    float f = x*x*(1.+.39*y) + y*y;
    float coverage = 1.-smoothstep(1.-aa,1.+aa,f);
    float3 dye = mix(start,end,smoothstep(-.78,.70,y+.38*x));
    float back = saturate1(.49+.71*x-.26*y);
    // Light gathers along the tangent when a panel turns edge-on.
    float fold = exp(-abs(1.-f)*17.)*sq(back);
    float3 light = mix(dye,sqrt(dye),.16+.24*back);
    return coverage * (light*(.092+.54*back+.092*f) + fold*(.032+.127*dye));
}

float3 prism(float2 p, float spin, float skew, float3 tint, float aa) {
    float2 v = turn(p,spin);
    float y = v.y/.83;
    float width = (.062+.051*skew)*(1.-y)*(1.+.64*y);
    float x = v.x-.23*y*y+.035*y;
    float d = abs(x) - width;
    float fade = smoothstep(-.54,.15,y)*(1.-smoothstep(.57,1.,y));
    return tint * fade * (.43+.28*skew) * (1.-smoothstep(-aa,aa,d));
}

half4 main(float2 xy) {
    float t = motion.x;
    float power = focus.z;
    float radius = min(bounds.x,bounds.y)*focus.w;
    if (radius < .3) return half4(0.);
    float2 p = (xy-.5*bounds)/radius;
    float r2 = dot(p,p);
    if (r2 > 2.50) return half4(0.);
    float r = sqrt(r2);
    float aa = min(.12,.80/radius);
    float z = sqrt(max(0.,1.-r2));

    // Reflected light, with a moving shadow and a narrow rim at grazing angles.
    float2 u = turn(p,.26*sin(t*4.6)-.17*cos(t*2.3));
    float4 side = max(float4(-u.y,u.x,u.y,-u.x),0.);
    float4 w = side*side;
    float3 pool = (lights[0]*w.x + lights[1]*w.y + lights[2]*w.z + lights[3]*w.w)/max(.06,r2);
    float2 sun = turn(p,t*2.20-.51+.34*sin(t*3.1));
    float shine = sq(saturate1(.64*sun.x+.88*sun.y));
    float dark = smoothstep(.15,.98,-sun.y*.88+sun.x*.48);
    pool *= 1.01-.32*dark;
    float edge = exp(-max(0.,1.-r)*31.);
    float3 rim = saturate1(.19+shine) * (.61+.45*pool);
    float halo = exp(-sq(max(0.,r-1.)*4.8))*(1.-smoothstep(1.03,1.48,r));
    float4 outer = float4((pool*.18+.092*shine)*power,.38)*halo*motion.z;
    if (r > 1.+aa) return half4(outer);
    float3 color = mix(float3(.093,.081,.13),pool,.17+.83*smoothstep(.02,.95,r));
    float shadow = smoothstep(-.47,.56,sun.x*.84-sun.y*.43-.31*cos(t*4.62));
    color *= .98-.26*shadow*sq(1.-r);
    color += pool*(.11*edge+.09*(1.-z));
    color += rim*(.79*edge+.17*(1.-z));
    color += shine*(.073+.052*power);
    color *= motion.z;
    float2 q = p*(1.-.088*z)/motion.y - .25*focus.xy;
    q = turn(q,.23*z*sin(t*3.));
    q *= 1.+.083*dot(p,turn(float2(.8,.6),t*3.));
    q.y += .145*sq(q.x)*sin(3.57*t);
    q.x += .11*sq(q.y)*cos(4.47*t);
    float3 petals = facet(q,rose,float3(1.,.035,.154),float3(1.,.115,.35),aa*3.);
    petals += facet(q,mint,float3(.01,.85,.56),float3(.038,.91,.83),aa*3.);
    petals += facet(q,azure,float3(.014,.65,1.),float3(.05,.40,1.),aa*3.);
    float spin = 2.01*t + 2.25 - .13*sin(t*5.);
    petals += prism(q,spin,cos(t*4.18),float3(.31,.94,1.),aa);
    petals += prism(q,spin+2.50+.68*sin(t*4.1),sin(t*4.8),float3(.56,.83,1.),aa);
    float shade = smoothstep(-.15,.74,dot(pool,float3(.33,.5,.17))) * .48 + .57;
    float vignette = 1.-smoothstep(.78,.912,r);
    color += petals*(.73+.41*power)*shade*(1.-.19*shadow)*vignette;
    color *= 1.-.12*dark;

    // Broad light transmitted through the sheets, with a much smaller white
    // reflection. Keep the shaded side dark when the focus swings off-axis.
    float2 f = turn(p - focus.xy,spin*.84)/motion.y;
    f *= 1. + motion.w*(.27-.38*power);
    float light = dot(f,f*float2(1.09,.91));
    float3 tint = mix(float3(1.,.59,.69),float3(.35,.93,1.),smoothstep(-.58,.42,f.x+.38*f.y));
    color += (.49*power+.028)*exp(-light/.225)*(.3+.7*tint);
    color += .17*exp(-sq(f.y/.037)-sq(f.x/.474))+.105*exp(-sq(f.x/.052)-sq(f.y/.37));
    color += (.93*power+.32)*exp(-light/(.016+.082*power*power));
    float3 excess = max(color-.77,0.);
    color = min(color,.77)+.283*(1.-exp(-4.1*excess));
    float coverage = 1.-smoothstep(1.-aa,1.+aa,r);
    return half4(mix(outer,float4(min(color,1.),1.),coverage));
}
"""
