in vec2 uv;
out vec4 fragColor;
uniform float uTime;

vec2 h22(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.xx + q.yz) * q.zy);
}

float net(vec2 p, float period, float t) {
    vec2 i = floor(p), f = fract(p);
    float best = 9.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = vec2(x, y);
        vec2 o = 0.5 + 0.42 * sin(t + 6.2832 * h22(mod(i + g, period) + period));
        vec2 r = g + o - f;
        best = min(best, dot(r, r));
    }
    return sqrt(best);
}

void main() {
    float a = net(uv * 8.0, 8.0, uTime), b = net(uv * 11.0, 11.0, -uTime * 0.8);
    float v = pow(min(a, b) * 1.25, 3.0) * 2.2 + pow(a * b, 2.0) * 2.0;
    fragColor = vec4(v, 0.0, 0.0, 1.0);
}
