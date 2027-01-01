#version 330 core
in vec2 uv;
out vec4 fragColor;

uniform sampler2D uMoon;
uniform sampler2D uClouds;
uniform vec2 uScale;
uniform vec2 uCentre;
uniform float uTime;
uniform float uEye;

float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }

void main() {
    vec2 d = (uv - uCentre) * uScale;
    float up = max(d.y, 0.0) / sqrt(1.0 + dot(d, d));
    vec3 c = mix(vec3(0.045, 0.054, 0.098), vec3(0.010, 0.012, 0.030), smoothstep(0.0, 0.42, up));

    vec2 g = d * 26.0, id = floor(g), f = fract(g) - 0.5;
    float r = hash(id), a = hash(id + 4.4) * 6.283, size = 0.020 + 0.018 * hash(id + 1.9);
    vec2 s = f - (vec2(hash(id + 3.1), hash(id + 7.7)) - 0.5) * 0.8;
    s = abs(mat2(cos(a), -sin(a), sin(a), cos(a)) * s);
    float aa = fwidth(g.x) * 0.6;
    float star = (1.0 - smoothstep(size - aa, size + aa, max(s.x, s.y))) * step(0.72, r);
    c += star * 0.55 * smoothstep(0.02, 0.16, up);

    vec2 at = vec2(uScale.x * 0.5 * 0.64, (1.0 - uCentre.y) * uScale.y * 0.76);
    vec2 m = (d - at) / 0.20;
    if (max(abs(m.x), abs(m.y)) < 1.0) c += texture(uMoon, vec2(m.x, -m.y) * 0.5 + 0.5).rgb;

    if (d.y > 0.015) {
        vec2 ground = vec2(d.x, -1.0) * (118.0 / d.y);
        vec2 t = (ground + vec2(uEye + uTime * 1.1 + 310.0, 70.0)) / 12.0 / 256.0;
        float cover = texture(uClouds, t).a;
        float fade = 1.0 - smoothstep(500.0, 1700.0, length(ground));
        c = mix(c, vec3(0.105, 0.112, 0.158), cover * 0.78 * fade);
    }
    c += (hash(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(c, 1.0);
}
