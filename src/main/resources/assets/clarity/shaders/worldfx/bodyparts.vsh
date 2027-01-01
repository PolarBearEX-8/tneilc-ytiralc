#version 330 core

uniform mat4 uViewProj;
uniform vec3 uRight, uUp, uFwd;
uniform sampler2D uTex;
uniform vec2  uGrid;
uniform int   uStyle;
uniform float uT, uLife, uSeed, uTime, uScale, uOpacity;
uniform vec3  uColor1, uColor2;
uniform vec3  uO, uU, uV;
uniform vec2  uCenter, uBody, uQuad;
uniform float uFeetV, uGround;

out vec2 vLocal;
out vec2 vSrc;
out vec3 vCol;
out vec3 vGlow;
out float vA;
flat out int vShape;
flat out float vSeed;

float hash12(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }
vec3 hash33(vec3 p3) { p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973)); p3 += dot(p3, p3.yxz + 33.33); return fract((p3.xxy + p3.yxx) * p3.zyx); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x), mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y); }
float hfrac(vec2 uv) { vec3 P = uO + uU * uv.x + uV * uv.y; return (P.y - uGround) / max(uBody.y, 0.25); }
float sfrac(vec2 uv) { return (uv.x - uCenter.x) * uQuad.x / max(uBody.x * 1.7, 0.45) + 0.5; }
float frontNoise(vec2 uv) { return vnoise(uv * 24.0 + uSeed * 31.0) * 0.6 + vnoise(uv * 67.0 + 5.3) * 0.4; }
float relDis(vec2 uv)  { float d = clamp(0.62 * (1.0 - sfrac(uv)) + 0.38 * (1.0 - hfrac(uv)), 0.0, 1.0);
                         return 0.30 + d * 1.20 + (frontNoise(uv) - 0.5) * 0.30; }
float relInc(vec2 uv)  { return 0.28 + clamp(hfrac(uv), 0.0, 1.05) * 1.35 + (frontNoise(uv) - 0.5) * 0.30; }
float relSoul(vec2 uv) { return 0.80 + clamp(1.0 - hfrac(uv), 0.0, 1.0) * 1.40 + (frontNoise(uv) - 0.5) * 0.28; }

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec2 rot(vec2 p, float a) { float c = cos(a), s = sin(a); return vec2(c * p.x - s * p.y, s * p.x + c * p.y); }

void cull() {
    gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    vLocal = vec2(0.0); vSrc = vec2(0.0); vCol = vec3(0.0); vGlow = vec3(0.0); vA = 0.0; vShape = 0; vSeed = 0.0;
}

float release(vec2 uv, vec3 h) {
    if (uStyle == 0) return 0.95;
    if (uStyle == 1) return relDis(uv);
    if (uStyle == 2) return relInc(uv);
    if (uStyle == 3) return h.x < 0.07 ? 0.30 + h.y * 0.85 : -1.0;
    if (uStyle == 4) return 1.08;
    if (uStyle == 5) return h.x < 0.20 ? 1.42 + h.y * 0.05 : -1.0;
    if (uStyle == 6) return h.x < 0.05 ? 0.45 + h.y * 1.9 : -1.0;
    return relSoul(uv);
}

void main() {
    int gx = int(uGrid.x + 0.5);
    int ix = gl_InstanceID % gx, iy = gl_InstanceID / gx;
    vec2 cell = 1.0 / uGrid;
    vec2 cuv = (vec2(float(ix), float(iy)) + 0.5) * cell;
    vec4 tx = textureLod(uTex, cuv, 0.0);
    if (tx.a < 0.3) { cull(); return; }
    vec3 base = tx.rgb / tx.a;
    vec3 h = hash33(vec3(float(ix), float(iy), uSeed * 97.0 + 3.0));
    float rel = release(cuv, h);
    if (rel < 0.0 || uT < rel) { cull(); return; }
    float a = uT - rel;

    vec3 P0 = uO + uU * cuv.x + uV * cuv.y;
    vec3 C  = uO + uU * uCenter.x + uV * uCenter.y;
    float cw = length(uU) * cell.x;
    float ch = length(uV) * cell.y;
    vec3 P = P0;
    vec2 size = vec2(cw, ch) * 0.5;
    float ang = 0.0;
    vec3 col = base, glow = vec3(0.0);
    float alpha = 1.0;
    int shape = 0;
    vec3 vel = vec3(0.0);

    if (uStyle == 0) {
        vec3 rd = P0 - C + uFwd * (h.z - 0.5) * 0.7 + (h - 0.5) * 0.35 + vec3(0.0, 0.12, 0.0);
        vec3 dir = normalize(rd + vec3(1e-4));
        float sp = (2.4 + 6.5 * h.x * h.x) * uScale;
        float k = 2.3;
        float dist = sp * (1.0 - exp(-k * a)) / k;
        vel = dir * sp * exp(-k * a) + vec3(0.0, -6.0 * a, 0.0);
        P = P0 + dir * dist + vec3(0.0, -3.0 * a * a, 0.0);
        P.y = max(P.y, uGround + 0.02);
        float heat = exp(-a * 2.6);
        vec3 hot = mix(uColor1, vec3(1.0), 0.45);
        col = mix(base, hot, heat * 0.75);
        glow = hot * heat * heat * 0.9;
        alpha = 1.0 - smoothstep(0.65, 1.35, a);
        float sh = 1.0 - smoothstep(0.55, 1.4, a) * 0.7;
        size *= (1.0 + 0.35 * h.y) * sh;
        ang = (h.z - 0.5) * 10.0 * a;
        shape = 4;
        if (h.y < 0.2) {
            shape = 2;
            float len = clamp(length(vel) * 0.045, 0.04, 0.6);
            size = vec2(len, cw * 0.32);
            vec2 sv = vec2(dot(vel, uRight), dot(vel, uUp));
            ang = atan(sv.y, sv.x);
            col = hot; glow = hot * (1.2 * heat + 0.25);
            alpha = 1.0 - smoothstep(0.35, 0.9, a);
        }
    } else if (uStyle == 1) {
        vec3 side = normalize(vec3(uRight.x, 0.0, uRight.z) + vec3(1e-4));
        vec3 wind = side * 0.95 + vec3(0.0, 0.55, 0.0) - uFwd * 0.12;
        float v0 = 0.45 + 0.9 * h.x;
        P = P0 + wind * (v0 * a + 0.6 * a * a) * uScale
              + 0.22 * a * vec3(sin(a * 3.1 + h.y * 6.283), sin(a * 2.3 + h.z * 6.283) * 0.6, cos(a * 2.7 + h.x * 6.283));
        float e = exp(-a * 7.0);
        col = mix(mix(base, vec3(luma(base)) * 0.6, smoothstep(0.0, 0.45, a)), uColor1 * 1.5, e * 0.75);
        glow = uColor1 * e * 0.8;
        alpha = 1.0 - smoothstep(0.45, 1.15, a);
        size *= 1.15 * (1.0 - smoothstep(0.15, 1.2 + h.z * 0.3, a));
        ang = (h.z - 0.5) * 6.0 * a;
        shape = 0;
    } else if (uStyle == 2) {
        if (h.x < 0.42) {
            P = P0 + vec3(0.0, (0.8 + 1.4 * h.y) * a + 0.6 * a * a, 0.0)
                   + 0.25 * a * vec3(sin(a * 4.0 + h.z * 6.283), 0.0, cos(a * 3.3 + h.y * 6.283));
            float k = clamp(a * 1.6, 0.0, 1.0);
            col = mix(uColor2, uColor1, k) * (1.3 - k * 0.6);
            glow = col * 0.9;
            alpha = 1.0 - smoothstep(0.3, 0.72, a);
            size *= 0.85 * (1.0 - smoothstep(0.2, 0.75, a));
            shape = 1;
        } else {
            P = P0 + vec3(0.0, 0.25 * a, 0.0);
            col = base * 0.08;
            alpha = 1.0 - smoothstep(0.0, 0.18, a);
            shape = 0;
        }
    } else if (uStyle == 3) {
        float steps = floor(a * 14.0);
        P = P0 + uRight * (h.z < 0.5 ? -1.0 : 1.0) * steps * 0.055 * (0.5 + h.y) + uUp * (floor(a * 9.0) * 0.02 * (h.y - 0.4));
        float chn = floor(h.z * 3.0);
        col = chn < 0.5 ? vec3(base.r * 1.5, 0.0, 0.0) : chn < 1.5 ? vec3(0.0, base.g * 1.5, 0.0) : vec3(0.0, 0.0, base.b * 1.6);
        col = max(col, mix(uColor1, uColor2, h.y) * 0.35);
        alpha = step(0.3, hash12(vec2(floor(a * 20.0), h.y * 50.0))) * (1.0 - step(0.55, a));
        size *= 1.4;
        shape = 5;
    } else if (uStyle == 4) {
        vec3 dir = normalize(P0 - C + uFwd * (h.z - 0.5) * 0.5 + vec3(1e-4));
        vec3 v = dir * (0.9 + 1.8 * h.x) * uScale + vec3(0.0, 1.0 + 1.3 * h.y, 0.0);
        float g = 9.8;
        float y0 = P0.y - (uGround + 0.04);
        float tHit = (v.y + sqrt(max(v.y * v.y + 2.0 * g * max(y0, 0.0), 0.0))) / g;
        if (a < tHit) {
            P = P0 + v * a + vec3(0.0, -0.5 * g * a * a, 0.0);
            ang = h.z * 6.283 + (h.x - 0.5) * 10.0 * a;
        } else {
            float vb = abs(v.y - g * tHit) * 0.28;
            float ta = a - tHit;
            float slide = tHit + (1.0 - exp(-ta * 3.0)) / 3.0;
            P = vec3(P0.x + v.x * slide, uGround + 0.04 + max(0.0, vb * ta - 0.5 * g * ta * ta), P0.z + v.z * slide);
            ang = h.z * 6.283 + (h.x - 0.5) * 10.0 * tHit;
        }
        col = mix(base, uColor1, 0.45) + vec3(1.0) * pow(h.y, 8.0) * 0.8;
        glow = uColor2 * 0.08;
        alpha = 1.0 - smoothstep(1.0, 1.55, a);
        size *= 1.05;
        shape = 3;
    } else if (uStyle == 5) {
        vec3 dir = normalize(P0 - C + (h - 0.5) * 0.4 + vec3(1e-4));
        float sp = (5.0 + 6.0 * h.y) * uScale;
        vel = dir * sp * exp(-a * 3.0);
        P = C + dir * sp * (1.0 - exp(-a * 3.0)) / 3.0;
        shape = 2;
        float len = clamp(length(vel) * 0.04, 0.05, 0.5);
        size = vec2(len, cw * 0.3);
        vec2 sv = vec2(dot(vel, uRight), dot(vel, uUp));
        ang = atan(sv.y, sv.x);
        col = mix(uColor1, vec3(1.0), 0.5);
        glow = col * 1.1;
        alpha = 1.0 - smoothstep(0.2, 0.5, a);
    } else if (uStyle == 6) {
        float fallT = sqrt(2.0 * max(P0.y - uGround - 0.03, 0.0) / 7.0);
        if (a < fallT) {
            P = P0 + vec3(0.0, -3.5 * a * a, 0.0);
            size *= vec2(0.8, 1.3);
        } else {
            float ta = a - fallT;
            P = vec3(P0.x, uGround + 0.03, P0.z);
            size *= vec2(1.0 + ta * 3.0, 0.45);
            alpha = 1.0 - smoothstep(0.2, 0.7, ta);
        }
        col = mix(base, mix(uColor1, uColor2, 0.5), 0.4) * 0.9;
        shape = 1;
    } else {
        float r = 0.15 + 0.25 * h.x;
        P = P0 + vec3(0.0, (0.35 + 0.65 * h.y) * a + 0.25 * a * a, 0.0)
               + vec3(cos(a * 2.2 + h.z * 6.283), 0.0, sin(a * 2.2 + h.z * 6.283)) * r * a;
        col = mix(base, uColor1, 0.7) * 1.3;
        glow = mix(uColor1, uColor2, h.z) * 0.9;
        alpha = 1.0 - smoothstep(0.3, 0.8, a);
        size *= 1.4 * (1.0 - smoothstep(0.3, 0.8, a));
        shape = 1;
    }

    alpha *= uOpacity * (1.0 - smoothstep(uLife - 0.08, uLife, uT));
    if (alpha < 0.003 || max(size.x, size.y) < 1e-4) { cull(); return; }

    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    vec2 r = rot(c * size, ang);
    vec3 world = P + uRight * r.x + uUp * r.y;
    gl_Position = uViewProj * vec4(world, 1.0);
    vLocal = c;
    vSrc = cuv + c * cell * 0.5;
    vCol = col;
    vGlow = glow;
    vA = alpha;
    vShape = shape;
    vSeed = h.z;
}
