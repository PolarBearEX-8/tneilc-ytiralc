#version 330 core
uniform mat4 uViewProj;
uniform vec3 uRight, uUp, uFwd;
uniform sampler2D uTex;
uniform int   uStyle;
uniform float uT, uLife, uSeed, uTime, uScale, uOpacity;
uniform vec3  uColor1, uColor2;
uniform vec3  uOrigin;
uniform float uHeight;
uniform int   uCount;
uniform vec4  uBC[6];
uniform vec4  uBX[6];
uniform vec4  uBY[6];
uniform vec4  uBZ[6];
uniform vec4  uBT[6];
uniform float uBD[6];
uniform vec4  uPush;
uniform float uTexSize, uPx;
uniform vec4  uArmO[6];
uniform vec4  uArmI[6];

out vec2 vLocal;
out vec3 vCol;
out vec3 vGlow;
out float vA;
out float vHard;

float hash13(vec3 p3) { p3 = fract(p3 * 0.1031); p3 += dot(p3, p3.zyx + 31.32); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}
float front3(vec3 l) { return vnoise3(l * 9.0 + uSeed * 31.0) * 0.6 + vnoise3(l * 23.0 + 5.3) * 0.4; }
float hnorm(vec3 l) { return l.y / max(uHeight, 0.5); }
float release3(vec3 l) {
    if (uStyle == 1) {
        float a = uSeed * 6.2831853;
        float s = dot(l.xz, vec2(cos(a), sin(a))) / 0.9 + 0.5;
        return 0.50 + clamp(0.6 * s + 0.4 * hnorm(l), 0.0, 1.0) * 1.50 + (front3(l) - 0.5) * 0.18;
    }
    if (uStyle == 2) {
        return 0.45 + clamp(hnorm(l), 0.0, 1.05) * 1.60 + (front3(l) - 0.5) * 0.55;
    }
    if (uStyle == 3) {
        vec3 cell = floor(l * 7.0 + uSeed * 13.0);
        return 0.85 + hash13(cell) * 0.22 + clamp(1.0 - hnorm(l), 0.0, 1.0) * 0.08;
    }
    if (uStyle == 4) {
        float a = uSeed * 6.2831853;
        float s = dot(l.xz, vec2(cos(a), sin(a))) / 0.8 + 0.5;
        return 0.40 + clamp(0.75 * s + 0.25 * (1.0 - hnorm(l)), 0.0, 1.0) * 1.75 + (front3(l) - 0.5) * 0.45;
    }
    if (uStyle == 5) {
        vec3 c = vec3(0.0, uHeight * 0.62, 0.0);
        float d = length((l - c) * vec3(1.0, 0.8, 1.0)) / max(uHeight * 0.6, 0.4);
        return 0.60 + clamp(1.0 - d, 0.0, 1.0) * 1.50 + (front3(l) - 0.5) * 0.20;
    }
    return 0.55 + clamp(hnorm(l), 0.0, 1.05) * 1.55 + (front3(l) - 0.5) * 0.24;
}

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec2 rot(vec2 p, float a) { float c = cos(a), s = sin(a); return vec2(c * p.x - s * p.y, s * p.x + c * p.y); }

vec2 armPx(int fi, float s, float t, vec2 o, float dx, float dy, float dz, bool mirror) {
    if (mirror) { s = 1.0 - s; if (fi == 2) fi = 3; else if (fi == 3) fi = 2; }
    if (fi == 0) return vec2(o.x + dz + s * dx, o.y + dz + t * dy);
    if (fi == 1) return vec2(o.x + 2.0 * dz + dx + s * dx, o.y + dz + t * dy);
    if (fi == 2) return vec2(o.x + s * dz, o.y + dz + t * dy);
    if (fi == 3) return vec2(o.x + dz + dx + s * dz, o.y + dz + t * dy);
    if (fi == 4) return vec2(o.x + dz + s * dx, o.y + t * dz);
    return vec2(o.x + dz + dx + s * dx, o.y + t * dz);
}

void cull() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vLocal = vec2(0.0); vCol = vec3(0.0); vGlow = vec3(0.0); vA = 0.0; vHard = 0.0; }

void main() {
    vec3 h = hash33(vec3(float(gl_InstanceID) * 0.618, uSeed * 97.0 + 3.0, float(gl_InstanceID) * 0.0137));
    vec3 h2 = hash33(h * 113.0 + 7.0);
    int b = 5;
    for (int i = 0; i < 6; i++) if (h.x <= uBZ[i].w) { b = i; break; }
    vec3 C = uBC[b].xyz, X = uBX[b].xyz, Y = uBY[b].xyz, Z = uBZ[b].xyz;
    vec3 hs = vec3(uBC[b].w, uBX[b].w, uBY[b].w);
    float dx = uBT[b].z, dy = uBT[b].w, dz = uBD[b];
    float aFB = dx * dy, aSide = dz * dy, aTB = dx * dz, tot = 2.0 * (aFB + aSide + aTB);
    float pick = h.y * tot;
    float s = h2.x, t = h2.y;
    vec3 f; vec2 px; vec3 N; int fi;
    float U = uBT[b].x, V = uBT[b].y;
    if (pick < aFB)                       { f = vec3(-1.0 + 2.0 * s, -1.0 + 2.0 * t, -1.0); px = vec2(U + dz + s * dx, V + dz + t * dy); N = -Z; fi = 0; }
    else if (pick < 2.0 * aFB)            { f = vec3(1.0 - 2.0 * s, -1.0 + 2.0 * t, 1.0);   px = vec2(U + 2.0 * dz + dx + s * dx, V + dz + t * dy); N = Z; fi = 1; }
    else if (pick < 2.0 * aFB + aSide)    { f = vec3(-1.0, -1.0 + 2.0 * t, 1.0 - 2.0 * s);  px = vec2(U + s * dz, V + dz + t * dy); N = -X; fi = 2; }
    else if (pick < 2.0 * (aFB + aSide))  { f = vec3(1.0, -1.0 + 2.0 * t, -1.0 + 2.0 * s);  px = vec2(U + dz + dx + s * dz, V + dz + t * dy); N = X; fi = 3; }
    else if (pick < 2.0 * (aFB + aSide) + aTB) { f = vec3(-1.0 + 2.0 * s, -1.0, 1.0 - 2.0 * t); px = vec2(U + dz + s * dx, V + t * dz); N = -Y; fi = 4; }
    else                                  { f = vec3(-1.0 + 2.0 * s, 1.0, -1.0 + 2.0 * t);  px = vec2(U + dz + dx + s * dx, V + t * dz); N = Y; fi = 5; }
    vec3 P0 = C + X * hs.x * f.x + Y * hs.y * f.y + Z * hs.z * f.z;
    vec3 l0 = P0 - uOrigin;
    float rel = release3(l0);
    if (uT < rel) { cull(); return; }
    float a = uT - rel;
    float ts = uTexSize > 0.0 ? uTexSize : 64.0;
    vec4 tx = textureLod(uTex, (floor(px) + 0.5) / ts, 0.0);
    float adx = (b == 2 || b == 3) ? 4.0 : dx;
    for (int k = 0; k < 2; k++) {
        vec4 A = k == 0 ? uArmO[b] : uArmI[b];
        if (A.x < 0.0) continue;
        vec4 at = textureLod(uTex, (floor(armPx(fi, s, t, A.xy, adx, dy, dz, A.w > 0.5)) + 0.5) / ts, 0.0);
        if (at.a > 0.5) { tx = at; P0 += N * A.z * uPx; break; }
    }
    if (tx.a < 0.1) { cull(); return; }
    vec3 base = tx.rgb;

    vec3 P; vec3 col; vec3 glow; float alpha; vec2 size = vec2(0.022) * uScale; float ang = 0.0; float hard = 0.0;
    if (uStyle == 2) {
        float sp = 0.6 + 0.8 * h2.z;
        float sway = sin(a * 4.0 + h.z * 20.0) * 0.09 * a;
        P = P0 + N * 0.03 + vec3(sway, (0.35 * a + 0.6 * a * a) * sp, cos(a * 3.3 + h.y * 17.0) * 0.09 * a);
        float flick = 0.7 + 0.3 * sin(uTime * 22.0 + h.z * 50.0);
        vec3 ember = mix(vec3(1.0, 0.95, 0.7), uColor1, smoothstep(0.0, 0.45, a));
        col = mix(ember, vec3(0.22), smoothstep(0.6, 1.3, a));
        glow = uColor1 * (1.0 - smoothstep(0.2, 1.0, a)) * flick * 0.9;
        alpha = 1.0 - smoothstep(1.0, 1.7 + 0.4 * h2.y, a);
        size *= 0.9 - 0.4 * smoothstep(0.3, 1.4, a);
        if (h2.y < 0.25) {
            P = P0 + N * 0.03 + vec3(sway * 1.6, 0.18 * a * sp, cos(a * 2.1 + h.x * 9.0) * 0.12 * a);
            col = mix(base * 0.25, vec3(0.18), 0.6); glow = uColor1 * exp(-a * 6.0) * 0.5;
            size = vec2(0.03, 0.022) * uScale; ang = a * (3.0 + 4.0 * h.z); hard = 1.0;
            alpha = 1.0 - smoothstep(1.2, 2.0, a);
        }
    } else if (uStyle == 3) {
        vec3 centre = uOrigin + vec3(0.0, uHeight * 0.55, 0.0);
        vec3 dir = normalize((P0 - centre) * vec3(1.0, 0.6, 1.0) + (h2 - 0.5) * 0.7 + vec3(0.0, 0.2, 0.0));
        float sp = 1.1 + 2.2 * h.z;
        vec3 v0 = dir * sp + vec3(0.0, 1.2, 0.0);
        vec3 p = P0 + v0 * a + vec3(0.0, -4.9 * a * a, 0.0);
        float yr = p.y - uOrigin.y;
        if (yr < 0.0) {
            p.y = uOrigin.y + min(-yr * 0.18, 0.25);
            p.xz = mix(p.xz, P0.xz + v0.xz * a * 0.55, 0.5);
        }
        P = p;
        vec3 ice = mix(uColor2, uColor1, h2.z);
        col = mix(base, ice, 0.65);
        float tw = step(0.8, fract(h.z * 13.0 + uTime * 3.0 + a * 2.0));
        glow = mix(uColor1, vec3(1.0), 0.5) * (0.15 + 0.9 * tw) * (1.0 - smoothstep(0.3, 1.2, a));
        alpha = 1.0 - smoothstep(1.3, 2.1 + 0.3 * h2.y, a);
        size = vec2(0.045, 0.028) * (0.6 + 0.9 * h2.x) * uScale;
        ang = h.y * 6.283 + a * (5.0 + 12.0 * h.z) * (yr < 0.0 ? 0.25 : 1.0);
        hard = 1.0;
    } else if (uStyle == 4) {
        float wa = uSeed * 6.2831853;
        vec2 wd = vec2(cos(wa), sin(wa));
        float sp = 0.6 + 0.8 * h2.z;
        P = P0 + vec3(wd.x, 0.0, wd.y) * (0.45 * a + 0.55 * a * a) * sp
               + vec3(0.0, 0.22 * a + 0.12 * a * a, 0.0)
               + vec3(sin(a * 3.0 + h.z * 9.0), cos(a * 2.3 + h.y * 7.0), cos(a * 3.1 + h.x * 5.0)) * 0.07 * a;
        col = mix(base, vec3(luma(base)) * 0.28, smoothstep(0.0, 0.5, a));
        glow = uColor2 * exp(-a * 5.0) * 0.6;
        alpha = 1.0 - smoothstep(1.0, 1.8 + 0.4 * h2.y, a);
        size = vec2(0.026, 0.02) * (0.7 + 0.6 * h2.x) * uScale;
        ang = a * (2.0 + 5.0 * h.z) + h.y * 6.283;
        hard = 1.0;
    } else if (uStyle == 5) {
        vec3 S = uOrigin + vec3(0.0, uHeight * 0.62 + 0.25, 0.0);
        vec3 r = P0 - S;
        float k = 1.0 - exp(-a * (1.8 + 1.2 * h2.z));
        float th = a * (4.0 + 7.0 * k) * (uSeed < 0.5 ? 1.0 : -1.0);
        r.xz = rot(r.xz, th);
        P = S + r * (1.0 - k);
        col = mix(base, uColor1, smoothstep(0.0, 0.35, a));
        col = mix(col, vec3(1.0), smoothstep(0.75, 0.97, k) * 0.7);
        glow = uColor1 * (0.3 + 0.9 * k);
        alpha = 1.0 - smoothstep(0.86, 0.985, k);
        size *= 1.0 - 0.7 * k;
    } else if (uStyle == 1) {
        vec3 rel3 = P0 - uOrigin;
        float r0 = length(rel3.xz);
        float th = atan(rel3.z, rel3.x) + a * (2.2 + 2.0 * h.z) * (uSeed < 0.5 ? 1.0 : -1.0);
        float rad = r0 + (0.15 + 0.5 * h2.z) * smoothstep(0.0, 1.0, a) + 0.25 * a;
        P = uOrigin + vec3(cos(th) * rad, rel3.y + (0.25 + 0.5 * h2.z) * a + 0.2 * a * a, sin(th) * rad);
        vec3 pal = mix(uColor1, uColor2, h2.z);
        col = mix(mix(base, pal, 0.8), vec3(1.0), step(0.86, h.z) * 0.8);
        glow = col * 0.8;
        alpha = (1.0 - smoothstep(0.9, 1.7, a)) * (0.55 + 0.45 * sin(uTime * 14.0 + h.z * 60.0));
        size *= 0.8 * (1.0 - 0.5 * smoothstep(0.5, 1.5, a));
    } else {
        vec3 light = mix(uColor1, vec3(1.0), 0.55);
        float sp = 0.7 + 0.6 * h2.z;
        float r = (0.04 + 0.10 * h.z) * a;
        P = P0 + N * 0.05 * smoothstep(0.0, 0.3, a)
               + vec3(0.0, (0.25 * a + 0.85 * a * a) * sp, 0.0)
               + vec3(cos(a * 3.0 + h.z * 6.283), 0.0, sin(a * 3.0 + h.z * 6.283)) * r;
        col = mix(base, light, smoothstep(0.0, 0.3, a));
        glow = light * (0.45 * exp(-a * 1.6) + 0.12);
        alpha = 1.0 - smoothstep(0.6, 1.3 + h2.y * 0.4, a);
        size *= 1.0 - 0.6 * smoothstep(0.4, 1.5, a);
        if (h2.y < 0.1) {
            float v = (0.25 + 1.7 * a) * sp;
            size = vec2(0.012, clamp(v * 0.09, 0.05, 0.35)) * uScale;
            col = light; glow = light * 1.3;
            alpha = 1.0 - smoothstep(0.4, 1.0, a);
        }
    }
    if (uPush.w > 0.0 && uStyle != 5) {
        float k = uPush.w * (0.55 + 0.9 * h2.z);
        vec3 pd = normalize(uPush.xyz + vec3(0.0, 0.25, 0.0) + (h - 0.5) * 0.5);
        float travel = (1.0 - exp(-a * 3.2)) * 1.1 * k;
        P += pd * travel * uScale;
        if (uStyle == 3) P.y = max(P.y, uOrigin.y + 0.02);
    }
    alpha *= uOpacity * (1.0 - smoothstep(uLife - 0.08, uLife, uT));
    if (alpha < 0.003) { cull(); return; }

    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    vec2 r2 = rot(c * size, ang);
    vec3 world = P + uRight * r2.x + uUp * r2.y;
    gl_Position = uViewProj * vec4(world, 1.0);
    vLocal = c;
    vHard = hard;
    vCol = col;
    vGlow = glow;
    vA = alpha;
}
