#version 330 core
uniform mat4  uViewProj;
uniform vec3  uRight, uUp, uFwd;
uniform int   uKind;
uniform float uTime;
uniform vec2  uBox;
uniform vec3  uCamMod;
uniform float uSpeed;
uniform vec2  uWind;
uniform float uSize, uFlutter, uSettle, uBounce, uEmbers;
uniform sampler2D uHeight;
uniform vec2  uHmOff;
uniform float uHmCamY;
uniform int   uUseHeight;
uniform int   uHmSize;
uniform vec4  uBolt;
uniform float uBoltAge;
uniform int   uSegs;

out vec2 vUV;
out vec4 vData;

vec4 hash41(float p) { vec4 p4 = fract(vec4(p) * vec4(0.1031, 0.1030, 0.0973, 0.1099)); p4 += dot(p4, p4.wzxy + 33.33); return fract((p4.xxyz + p4.yzzw) * p4.zywx); }

float groundAt(vec2 relXZ, float fallback) {
    if (uUseHeight == 0) return fallback;
    ivec2 hp = ivec2(floor(uHmOff + relXZ));
    if (hp.x < 0 || hp.y < 0 || hp.x >= uHmSize || hp.y >= uHmSize) return fallback;
    vec2 t = texelFetch(uHeight, hp, 0).rg;
    return t.r - uHmCamY - (t.g > 0.5 ? 0.11 : 0.0);
}

bool fluidAt(vec2 relXZ) {
    if (uUseHeight == 0) return false;
    ivec2 hp = ivec2(floor(uHmOff + relXZ));
    if (hp.x < 0 || hp.y < 0 || hp.x >= uHmSize || hp.y >= uHmSize) return false;
    return texelFetch(uHeight, hp, 0).g > 0.5;
}

void hide() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vUV = vec2(0.0); vData = vec4(0.0); }

vec2 wrapXZ(vec2 worldOff) { return mod(worldOff - uCamMod.xz, uBox.x) - uBox.x * 0.5; }

void billboard(vec3 p, vec2 c, float s, float rot) {
    float cr = cos(rot), sr = sin(rot);
    vec2 q = vec2(c.x * cr - c.y * sr, c.x * sr + c.y * cr);
    vec3 w = p + (uRight * q.x + uUp * q.y) * s;
    gl_Position = uViewProj * vec4(w, 1.0);
}

void bolt(vec2 c) {
    int i = gl_InstanceID;
    bool branch = i >= uSegs;
    int seg = branch ? i - uSegs : i;
    float n = float(uSegs);
    float top = uBolt.y + 95.0;
    vec3 base = vec3(uBolt.x, top, uBolt.z);
    vec3 p0 = base, p1 = base;
    vec3 cur = base;
    int fork = uSegs / 3;
    for (int k = 0; k <= 80; k++) {
        if (k > seg) break;
        vec4 h = hash41(uBolt.w * 13.7 + float(k) * 1.618 + (branch && k >= fork ? 57.0 : 0.0));
        float stepY = (top - uBolt.y) / n;
        vec3 jit = vec3(h.x - 0.5, 0.0, h.y - 0.5) * (branch && k >= fork ? 7.0 : 4.5);
        if (branch && k >= fork) jit += vec3(2.2, 0.0, 1.1);
        vec3 next = cur + vec3(jit.x, -stepY * (branch ? 0.55 : 1.0), jit.z);
        p0 = cur; p1 = next;
        cur = next;
    }
    if (branch && seg < fork) { hide(); return; }
    if (branch && seg > fork + uSegs / 3) { hide(); return; }
    vec3 axis = p1 - p0;
    vec3 mid = mix(p0, p1, c.y * 0.5 + 0.5);
    vec3 side = normalize(cross(axis, mid));
    float wid = uSize * (branch ? 0.35 : 0.7) * max(1.0, length(mid) * 0.012);
    vec3 w = mid + side * c.x * wid * 3.0;
    gl_Position = uViewProj * vec4(w, 1.0);
    vUV = c;
    float age = uBoltAge / 0.45;
    float flick = (1.0 - age) * (0.6 + 0.4 * step(0.5, fract(uBoltAge * 23.0 + uBolt.w)));
    vData = vec4(branch ? 4.0 : 3.0, age, flick, float(seg) / n);
}

void main() {
    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    if (uKind == 5) { bolt(c); return; }

    float id = float(gl_InstanceID);
    vec4 h = hash41(id * 1.37 + 0.5), h2 = hash41(id * 3.11 + 9.1);
    float W = uBox.x, H = uBox.y;
    vec2 seedXZ = h.xz * W;

    if (uKind == 3) {
        float t = uTime + h.y * 100.0;
        vec2 xz = wrapXZ(seedXZ + uWind * t * (0.75 + 0.5 * h.w));
        float g = groundAt(xz, -2.0);
        float lift = h2.x * h2.x * H * 0.8 + 0.15;
        float swirl = sin(t * (1.3 + h2.y) + h.w * 6.28) * 0.6 * uFlutter;
        vec3 p = vec3(xz.x, g + lift + swirl, xz.y);
        vec3 vel = vec3(uWind.x, cos(t * (1.3 + h2.y)) * 0.6, uWind.y);
        vec3 axis = normalize(vel);
        vec3 side = normalize(cross(axis, p));
        float len = uSize * (0.10 + 0.012 * length(vel)) * (0.6 + 0.8 * h2.z);
        float wid = uSize * 0.018 * (0.6 + 0.8 * h2.w) * max(1.0, length(p) * 0.03);
        float edge = 1.0 - smoothstep(0.44 * W, 0.5 * W, length(xz));
        gl_Position = uViewProj * vec4(p + side * c.x * wid + axis * c.y * len, 1.0);
        vUV = c;
        vData = vec4(0.0, 0.0, edge * smoothstep(0.4, 1.6, length(p)), h2.z);
        return;
    }

    bool ember = uKind == 4 && h2.w < uEmbers;
    float V = uSpeed * (0.75 + 0.5 * h.w) * (ember ? 0.45 : 1.0);
    float top = H * 0.62, bot = -H * 0.38;
    float flutA = uFlutter * (uKind == 2 ? 0.0 : 0.45) * (0.5 + h2.x);
    float flutF = 0.6 + 1.4 * h2.y;
    float y = mod(h.y * H - V * uTime - uCamMod.y - bot, H) + bot;
    float tau = (top - y) / V;
    float fade = smoothstep(top, top - 2.0, y) * smoothstep(bot, bot + 2.0, y);
    vec2 fl = vec2(sin(tau * flutF + h2.z * 6.28), cos(tau * flutF * 0.8 + h2.x * 6.28)) * flutA;
    vec2 xz = wrapXZ(seedXZ + uWind * tau + fl);
    float ground = groundAt(xz, bot - 1.0);

    if (y > ground) {
        vec3 p = vec3(xz.x, y, xz.y);
        float edge = 1.0 - smoothstep(0.44 * W, 0.5 * W, length(xz));
        float near = smoothstep(0.3, 1.2, length(p));
        if (edge * near * fade < 0.004) { hide(); return; }
        float s;
        if (uKind == 1) s = uSize * 0.05 * (0.6 + 0.8 * h2.z);
        else if (uKind == 2) s = uSize * 0.022 * (0.7 + 0.6 * h2.z);
        else s = uSize * (ember ? 0.018 : 0.045) * (0.6 + 0.8 * h2.z);
        s *= max(1.0, length(p) * 0.025);
        vec3 vel = vec3(uWind.x, -V, uWind.y);
        float stretch = uKind == 2 ? 2.2 : clamp(length(uWind) / 6.0, 0.0, 1.6);
        if (stretch > 0.2) {
            vec3 axis = normalize(vel);
            vec3 side = normalize(cross(axis, p));
            gl_Position = uViewProj * vec4(p + side * c.x * s + axis * c.y * s * (1.0 + stretch * 2.5), 1.0);
        } else {
            billboard(p, c, s, uTime * (0.6 + h.w) * (uKind == 4 ? 1.5 : 0.8) + h.x * 6.28);
        }
        vUV = c;
        vData = vec4(ember ? 2.0 : 0.0, 0.0, edge * near * fade, h2.z);
        return;
    }

    float rest = uKind == 2 ? 0.9 : uSettle;
    float since = (ground - y) / V;
    float age = since / max(rest, 0.01);
    if (rest <= 0.01 || age >= 1.0 || ember) { hide(); return; }
    float tl = tau - since;
    vec2 fl2 = vec2(sin(tl * flutF + h2.z * 6.28), cos(tl * flutF * 0.8 + h2.x * 6.28)) * flutA;
    vec2 landXZ = wrapXZ(seedXZ + uWind * tl + fl2);
    if (fluidAt(landXZ)) { hide(); return; }
    vec3 g = vec3(landXZ.x, groundAt(landXZ, ground) + 0.03, landXZ.y);
    float edge = 1.0 - smoothstep(0.44 * W, 0.5 * W, length(g.xz));
    if (uKind == 2) {
        float tb = since;
        float hop = abs(sin(tb * 9.0)) * exp(-tb * 4.5) * uBounce * 0.6;
        g += vec3(h2.x - 0.5, 0.0, h2.y - 0.5) * tb * uBounce * 0.8;
        g.y += hop;
        billboard(g + vec3(0.0, 0.03, 0.0), c, uSize * 0.022 * (0.7 + 0.6 * h2.z), 0.0);
        vUV = c;
        vData = vec4(1.0, age, edge, h2.z);
        return;
    }
    float s = 0.05 * uSize * (0.6 + 0.8 * h2.z) * 1.2;
    float r = h.x * 6.28, cr = cos(r), sr = sin(r);
    vec3 w = g + vec3((c.x * cr - c.y * sr) * s, 0.0, (c.x * sr + c.y * cr) * s);
    gl_Position = uViewProj * vec4(w, 1.0);
    vUV = c;
    vData = vec4(1.0, age, edge * smoothstep(0.3, 1.2, length(g)), h2.z);
}
