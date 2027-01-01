#version 330 core
// SKY KILLS, body and puddle. uStyle: 0 = Dissolve, 1 = Meltdown, 2 = Singularity. Aux.x: 0 = body, 1 = puddle.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec2 Aux;

uniform mat4  uViewProj;
uniform int   uStyle;
uniform float uT, uSeed, uTime, uHeight;
uniform vec3  uOrigin;

out vec3 vPos, vL, vN;
out vec2 vUV, vAux;

float ss(float a, float b, float x) { return smoothstep(a, b, x); }

void main() {
    vec3 l = Position - uOrigin, N = normalize(Color.rgb * 2.0 - 1.0);
    vL = l; vUV = UV; vAux = Aux;
    if (Aux.x < 0.5) {
        float hn = clamp(l.y / max(uHeight, 0.5), 0.0, 1.1);
        if (uStyle == 1) {
            // sags from the feet up; what is above slides down over what has already gone soft
            float m = ss(0.20, 1.75, uT - 0.30 * hn);
            float a = atan(l.z, l.x), drip = 0.5 + 0.5 * sin(a * 2.0 + uSeed * 20.0);
            float y = l.y * pow(1.0 - m, 1.30 + 0.25 * drip);
            float foot = exp(-y * 2.6) * m;
            vec2 dir = normalize(l.xz + 1e-4);
            float r = length(l.xz);
            float round_ = mix(r, 0.17 + 0.05 * drip, ss(0.05, 0.55, m) * 0.85);        // limbs merge into one column
            r = round_ * (1.0 - 0.25 * m * ss(0.2, 0.8, hn)) + foot * foot * (0.42 + 0.20 * drip);
            l = vec3(dir.x * r, y, dir.y * r);
            l.xz += 0.02 * m * vec2(sin(uTime * 2.2 + l.y * 9.0), cos(uTime * 1.9 + l.y * 8.0));
            N = normalize(mix(N, normalize(vec3(dir.x, 0.25 + foot * 2.2, dir.y)), ss(0.0, 0.35, m)));
            l.y -= 0.10 * ss(0.80, 1.0, m);                                          // what is left sinks into the pool
        } else if (uStyle == 2) {
            vec3 c = vec3(0.0, uHeight * 0.58, 0.0), r = l - c;
            float far = length(r);
            float k = ss(0.15, 1.05, uT - 0.18 * clamp(1.0 - far, 0.0, 1.0));
            k = k * k * (3.0 - 2.0 * k);
            float an = k * k * (6.5 + 2.0 * far) * (uSeed < 0.5 ? 1.0 : -1.0);
            r.xz = mat2(cos(an), -sin(an), sin(an), cos(an)) * r.xz;
            N.xz = mat2(cos(an), -sin(an), sin(an), cos(an)) * N.xz;
            r.y *= 1.0 + 0.55 * sin(k * 3.14159) * (1.0 - k);                       // stretched on the way in
            l = c + r * (1.0 - k);
        }
    }
    vN = N;
    vPos = l + uOrigin;
    gl_Position = uViewProj * vec4(vPos, 1.0);
}
