#version 330 core
uniform mat4  uViewProj;
uniform vec3  uRight, uUp;
uniform float uTime;
uniform vec2  uBox;
uniform vec3  uCamMod;
uniform int   uStyle;
uniform float uSize, uSpeed;
uniform sampler2D uHeight;
uniform vec2  uHmOff;
uniform float uHmCamY;
uniform int   uUseHeight;
uniform int   uHmSize;

out vec2 vUV;
out vec4 vData;

float hash11(float p) { p = fract(p * 0.1031); p *= p + 33.33; p *= p + p; return fract(p); }
vec4 hash41(float p) { vec4 p4 = fract(vec4(p) * vec4(0.1031, 0.1030, 0.0973, 0.1099)); p4 += dot(p4, p4.wzxy + 33.33); return fract((p4.xxyz + p4.yzzw) * p4.zywx); }

void main() {
    float id = float(gl_InstanceID);
    vec4 h  = hash41(id * 1.37 + 0.5);
    vec4 h2 = hash41(id * 3.11 + 9.1);
    vec2 c  = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    float W = uBox.x, H = uBox.y, t = uTime;

    float fall = 1.2, swayA = 0.5, swayF = 0.6, sz = 0.06, spin = 0.0;
    if (uStyle == 1) { fall = 16.0; swayA = 0.0; sz = 0.02; }
    else if (uStyle == 2) { fall = 1.1; swayA = 1.1; swayF = 0.8; sz = 0.10; spin = 1.8; }
    else if (uStyle == 3) { fall = -1.3; swayA = 0.5; swayF = 1.3; sz = 0.075; }
    else if (uStyle == 4) { fall = 0.0; swayA = 1.6; swayF = 0.25; sz = 0.11; }
    else if (uStyle == 5) { fall = 2.4; swayA = 0.15; sz = 0.13; spin = 0.6; }
    else if (uStyle == 6) { fall = 1.6; swayA = 1.3; swayF = 0.7; sz = 0.12; spin = 2.2; }
    else if (uStyle == 7) { fall = 0.9; swayA = 0.6; swayF = 0.5; sz = 0.09; spin = 0.4; }
    else if (uStyle == 8)  { fall = -0.9; swayA = 0.35; swayF = 1.4; sz = 0.09; }
    else if (uStyle == 9)  { fall = -0.25; swayA = 0.8; swayF = 0.3; sz = 0.14; }
    else if (uStyle == 10) { fall = 0.0; swayA = 0.0; sz = 0.07; }
    else if (uStyle == 11) { fall = 0.0; swayA = 0.25; swayF = 2.5; sz = 0.12; spin = 3.0; }
    else if (uStyle == 12) { fall = 0.0; swayA = 1.8; swayF = 0.45; sz = 0.11; }
    else if (uStyle == 13) { fall = 0.6; swayA = 0.9; swayF = 0.5; sz = 0.05; spin = 1.5; }
    else if (uStyle == 14) { fall = 4.0; swayA = 0.0; sz = 0.07; }
    else if (uStyle == 15) { fall = 0.7; swayA = 0.3; swayF = 0.7; sz = 0.09; spin = 1.0; }
    else if (uStyle == 16) { fall = -0.55; swayA = 0.55; swayF = 0.35; sz = 0.11; spin = 0.15; }
    else if (uStyle == 17) { fall = 2.2;  swayA = 0.05; swayF = 3.0;  sz = 0.22; spin = 0.0; }
    else if (uStyle == 18) { fall = -0.08; swayA = 2.8; swayF = 0.18; sz = 0.13; spin = 0.0; }
    sz *= uSize * (0.75 + 0.5 * h2.x);

    vec3 p = vec3(h.x * W, h.y * H, h.z * W);
    float ft = t * uSpeed * (0.75 + 0.5 * h.w);
    p.y -= fall * ft;
    float ph = h2.y * 6.2831853;
    p.x += sin(t * swayF * (0.7 + 0.6 * h2.z) + ph) * swayA;
    p.z += cos(t * swayF * 0.8 * (0.7 + 0.6 * h2.w) + ph * 1.3) * swayA;
    if (uStyle == 1) { p.x += ft * 1.2; }
    if (uStyle == 12) { p.y += sin(t * 1.3 * (0.6 + h2.z) + ph) * 0.6; }
    if (uStyle == 14) { p.y = floor(p.y * 6.0) / 6.0; }
    if (uStyle == 16) { p.y += sin(t * 0.55 * (0.6 + h2.w) + ph) * 0.22; }
    if (uStyle == 17) {
        float cdir = h.w * 6.2831853;
        p.x += cos(cdir) * ft * 2.8 * (0.5 + h2.z);
        p.z += sin(cdir) * ft * 2.8 * (0.5 + h2.z);
    }
    if (uStyle == 18) {
        p.x += sin(t * 0.22 * (0.4 + 0.6 * h2.z) + ph * 1.7) * 1.1;
        p.z += cos(t * 0.19 * (0.4 + 0.6 * h2.w) + ph * 2.1) * 1.1;
        p.y += sin(t * 0.31 * (0.4 + 0.6 * h2.x) + ph * 0.8) * 0.35;
    }

    vec3 rel;
    rel.xz = mod(p.xz - uCamMod.xz, W) - W * 0.5;
    rel.y  = mod(p.y - uCamMod.y, H) - H * 0.4;
    if (uStyle == 10) {
        float rad = (0.12 + 0.88 * sqrt(h.y)) * W * 0.42;
        float arm = floor(h2.w * 3.0) * 2.0943951;
        float ang = arm + rad * 0.45 + (h.x - 0.5) * 0.9 / (0.4 + rad * 0.15) + t * uSpeed * 0.12 * (1.2 - rad / W);
        rel = vec3(cos(ang) * rad, (h.z - 0.5) * (0.6 + 0.15 * rad) + 0.9 + sin(t * 0.7 + ph) * 0.08, sin(ang) * rad);
    }

    float alpha = 1.0 - smoothstep(0.44 * W, 0.5 * W, length(rel.xz));
    alpha *= smoothstep(-0.4 * H, -0.3 * H, rel.y) * (1.0 - smoothstep(0.48 * H, 0.6 * H, rel.y));
    alpha *= smoothstep(0.8, 2.2, length(rel));
    if (uStyle == 10) alpha = smoothstep(0.6, 1.6, length(rel.xz)) * (1.0 - smoothstep(0.44 * W, 0.5 * W, length(rel.xz)));

    if (uUseHeight == 1 && uStyle != 10) {
        ivec2 hp = ivec2(floor(uHmOff + rel.xz));
        if (hp.x >= 0 && hp.y >= 0 && hp.x < uHmSize && hp.y < uHmSize) {
            float ground = texelFetch(uHeight, hp, 0).r;
            alpha *= smoothstep(0.0, 0.5, rel.y + uHmCamY - ground);
        }
    }
    if (alpha < 0.004) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vUV = c; vData = vec4(0.0); return; }

    vec3 world;
    if (uStyle == 1) {
        vec3 axis = normalize(vec3(1.2, -fall, 0.0));
        vec3 side = normalize(cross(axis, rel));
        world = rel + side * (c.x * sz) + axis * (c.y * 0.32 * uSize);
    } else if (uStyle == 17) {
        float cdir = h.w * 6.2831853;
        vec3 travelDir = normalize(vec3(cos(cdir) * 2.8, -fall, sin(cdir) * 2.8));
        vec3 sideVec = normalize(cross(travelDir, uUp));
        float tailLen = sz * 3.5;
        world = rel + sideVec * (c.x * sz * 0.18) + travelDir * (c.y * tailLen);
    } else {
        float a = h2.z * 6.2831853 + t * spin * (h.w - 0.5) * 2.0;
        float ca = cos(a), sa = sin(a);
        vec2 rc = vec2(c.x * ca - c.y * sa, c.x * sa + c.y * ca);
        world = rel + (rc.x * uRight + rc.y * uUp) * sz;
    }
    vUV = c;
    vData = vec4(h.w, alpha, h2.x, h2.w);
    gl_Position = uViewProj * vec4(world, 1.0);
}
