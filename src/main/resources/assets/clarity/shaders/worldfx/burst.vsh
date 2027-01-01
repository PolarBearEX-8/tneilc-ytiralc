#version 330 core
uniform mat4  uViewProj;
uniform vec3  uRight, uUp;
uniform vec4  uBurst[32];
uniform vec4  uInfo[32];
uniform int   uPer;
uniform int   uStyle;
uniform float uSize;

out vec2 vUV;
out vec4 vData;

vec4 hash41(float p) { vec4 p4 = fract(vec4(p) * vec4(0.1031, 0.1030, 0.0973, 0.1099)); p4 += dot(p4, p4.wzxy + 33.33); return fract((p4.xxyz + p4.yzzw) * p4.zywx); }

vec3 fly(vec3 dir, float speed, float drag, float grav, float age) {
    float e = (1.0 - exp(-drag * age)) / drag;
    return dir * speed * e - vec3(0.0, 0.5 * grav * age * age, 0.0);
}
vec3 flyVel(vec3 dir, float speed, float drag, float grav, float age) {
    return dir * speed * exp(-drag * age) - vec3(0.0, grav * age, 0.0);
}

void main() {
    int b = gl_InstanceID / uPer;
    int k = gl_InstanceID - b * uPer;
    vec4 B = uBurst[b], I = uInfo[b];
    float age = B.w, life = I.z, t = age / life;
    vec2 c = vec2((gl_VertexID & 1) == 0 ? -1.0 : 1.0, (gl_VertexID & 2) == 0 ? -1.0 : 1.0);
    vUV = c;
    if (t >= 1.0 || t < 0.0) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vData = vec4(0.0); return; }

    vec4 h  = hash41(float(k) * 7.13 + I.x * 113.0);
    vec4 h2 = hash41(float(k) * 2.71 + I.x * 57.0 + 3.0);
    float sc = I.y;
    float z = h.x * 2.0 - 1.0, an = h.y * 6.2831853;
    vec3 dir = vec3(sqrt(1.0 - z * z) * cos(an), z, sqrt(1.0 - z * z) * sin(an));
    vec3 toCam = normalize(-B.xyz);

    vec3 pos, vel;
    float width = 0.02, lenK = 0.035, glowR = 0.0;
    float kind = 0.0;
    float myLife = 1.0;
    if (uStyle == 0) {
        dir.y = abs(dir.y) * 0.9 + 0.1;
        float sp = mix(2.5, 6.5, h.z) * sc;
        myLife = mix(0.45, 1.0, h.w);
        pos = fly(dir, sp, 3.0, 9.0, age); vel = flyVel(dir, sp, 3.0, 9.0, age);
        width = 0.012; lenK = 0.045;
    } else if (uStyle == 1) {
        float sp = mix(0.6, 1.6, h.z) * sc;
        dir.y = abs(dir.y) * 0.5;
        myLife = mix(0.55, 1.0, h.w);
        pos = fly(dir, sp, 2.2, -0.9, age);
        pos += vec3(sin(age * 3.1 + h.w * 20.0), 0.0, cos(age * 2.7 + h.y * 20.0)) * 0.06 * age;
        vel = vec3(0.0);
        glowR = mix(0.06, 0.11, h2.x);
    } else if (uStyle == 2) {
        dir.y = abs(dir.y) * 0.8 + 0.25;
        float sp = mix(1.4, 3.4, h.z) * sc;
        pos = fly(dir, sp, 2.0, 7.5, age);
        vel = vec3(0.0);
        glowR = mix(0.05, 0.09, h2.x);
    } else if (uStyle == 3) {
        dir.y = abs(dir.y) * 0.7 + 0.2;
        float sp = mix(1.2, 3.8, h.z) * sc;
        pos = fly(dir, sp, 1.6, 12.0, age); vel = flyVel(dir, sp, 1.6, 12.0, age);
        width = mix(0.016, 0.03, h2.x); lenK = 0.03;
    } else if (uStyle == 4) {
        float rr = (1.0 - exp(-2.2 * age)) * (0.45 + 0.75 * h.z) * sc;
        float aa = an + age * 4.0 * (h.w > 0.5 ? 1.0 : -1.0);
        pos = vec3(cos(aa) * rr, (h2.x - 0.3) * 0.5 * sc + age * (0.35 + 0.6 * h2.y) * sc, sin(aa) * rr);
        float da = 4.0 * (h.w > 0.5 ? 1.0 : -1.0);
        vel = vec3(-sin(aa) * rr * da, 0.4 * sc, cos(aa) * rr * da) * 0.5;
        width = 0.03; lenK = 0.06;
        myLife = mix(0.6, 1.0, h.w);
    } else {
        if (k == 0 || k == 1) {
            kind = k == 0 ? 1.0 : 2.0;
            float R = k == 0 ? (0.25 + 1.6 * (1.0 - pow(1.0 - t, 2.5))) * sc : (0.5 + 0.4 * t) * sc;
            vec3 world = B.xyz + (c.x * uRight + c.y * uUp) * R;
            vData = vec4(h.w, t, h2.x, kind);
            gl_Position = uViewProj * vec4(world, 1.0);
            return;
        }
        float sp = mix(4.0, 8.0, h.z) * sc;
        pos = fly(dir, sp, 6.0, 0.0, age); vel = flyVel(dir, sp, 6.0, 0.0, age);
        width = 0.01; lenK = 0.05;
    }
    float tt = t / myLife;
    if (tt >= 1.0) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); vData = vec4(0.0); return; }

    vec3 at = B.xyz + pos;
    vec3 world;
    float speed = length(vel);
    if (glowR > 0.0 || speed < 1e-3) {
        float r = (glowR > 0.0 ? glowR : 0.04) * uSize;
        float rot = h2.y * 6.2831853 + age * (uStyle == 2 ? 7.0 : 0.0) * (h2.z - 0.5) * 2.0;
        float cr = cos(rot), sr = sin(rot);
        vec2 rc = vec2(c.x * cr - c.y * sr, c.x * sr + c.y * cr);
        world = at + (rc.x * uRight + rc.y * uUp) * r * 1.6;
        vData = vec4(h.w, tt, h2.x, uStyle == 2 ? 3.0 + fract(age * (0.6 + h2.w) + h2.y) : 0.0);
    } else {
        vec3 axis = vel / speed;
        vec3 side = cross(axis, toCam);
        float sl = length(side);
        side = sl > 1e-4 ? side / sl : uRight;
        float len = clamp(speed * lenK, 0.02, 0.45) * uSize;
        world = at + side * c.x * width * uSize * 2.0 + axis * (c.y * 0.5 - 0.5) * len;
        vData = vec4(h.w, tt, h2.x, 0.0);
    }
    gl_Position = uViewProj * vec4(world, 1.0);
}
