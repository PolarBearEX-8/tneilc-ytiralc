#version 330 core
in vec2 vUV;
in vec4 vColor;
in vec2 vAux;
out vec4 fragColor;

uniform float uGlow;

float seg(vec2 p, vec2 a, vec2 b, float w) {
    vec2 q = p - a, d = b - a;
    return length(q - d * clamp(dot(q, d) / dot(d, d), 0.0, 1.0)) - w;
}

float head(vec2 p, vec2 c) {
    p -= c;
    float s = sin(0.42), k = cos(0.42);
    p = vec2(p.x * k + p.y * s, -p.x * s + p.y * k);
    vec2 r = vec2(0.235, 0.165);
    float l = length(p / r);
    return l * (l - 1.0) / max(length(p / (r * r)), 1e-3);
}

float bez(vec2 p, vec2 a, vec2 b, vec2 c, float w0, float w1) {
    float d = 1e3;
    vec2 prev = a;
    for (int i = 1; i <= 8; i++) {
        float t = float(i) / 8.0;
        vec2 q = mix(mix(a, b, t), mix(b, c, t), t);
        d = min(d, seg(p, prev, q, mix(w0, w1, t)));
        prev = q;
    }
    return d;
}

float note(vec2 p, int type) {
    if (type == 1) {
        float d = min(head(p, vec2(-0.36, -0.44)), head(p, vec2(0.30, -0.34)));
        d = min(d, min(seg(p, vec2(-0.155, -0.40), vec2(-0.155, 0.46), 0.036), seg(p, vec2(0.505, -0.30), vec2(0.505, 0.56), 0.036)));
        vec2 q = p - vec2(0.175, 0.45);
        q.y -= q.x * 0.1515;
        vec2 e = abs(q) - vec2(0.366, 0.085);
        return min(d, length(max(e, 0.0)) + min(max(e.x, e.y), 0.0));
    }
    float d = min(head(p, vec2(-0.14, -0.46)), seg(p, vec2(0.065, -0.42), vec2(0.065, 0.62), 0.036));
    d = min(d, bez(p, vec2(0.075, 0.60), vec2(0.14, 0.30), vec2(0.36, 0.02), 0.062, 0.018));
    if (type == 2) d = min(d, bez(p, vec2(0.075, 0.36), vec2(0.14, 0.08), vec2(0.35, -0.20), 0.055, 0.016));
    return d;
}

void main() {
    vec2 p = vUV * 1.25;
    float d = note(p, int(vAux.x + 0.5));
    float w = max(fwidth(d), 1e-4);
    float body = 1.0 - smoothstep(-w, w, d);
    float edge = smoothstep(1.25, 0.80, max(abs(p.x), abs(p.y)));
    float halo = (exp(-max(d, 0.0) * 13.0) * 0.55 + exp(-max(d, 0.0) * 4.2) * 0.26) * uGlow * edge * (1.0 - body);
    vec3 core = mix(vColor.rgb, vec3(1.0), 0.18 + 0.34 * smoothstep(0.0, -0.09, d) * min(uGlow, 1.0));
    float a = vColor.a;
    fragColor = vec4((core * body + vColor.rgb * halo) * a, (body + halo * 0.25) * a);
}
