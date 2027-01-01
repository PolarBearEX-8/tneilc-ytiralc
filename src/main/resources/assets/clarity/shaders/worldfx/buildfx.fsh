#version 330 core
in vec2 vQ;
in vec3 vP;
in vec2 vCell;
flat in vec4 vUv;
flat in float vBack;
flat in vec2 vDim;
flat in vec4 vCrease;
flat in vec3 vNear;
flat in float vSpan;
flat in float vAge;
flat in float vSeed;
flat in int vFace;
flat in int vFill;
flat in int vShell;
out vec4 fragColor;

uniform sampler2D uTex;
uniform float uAmbient;
uniform float uTime;
uniform float uWave;
uniform float uWaveGain;
uniform vec3 uHue;

const float LEAD = 0.55;
const float TAIL = 0.95;

float hash(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }

float along(vec3 p) { return clamp(dot(abs(p) - vNear, vec3(1.0)) / vSpan, 0.0, 1.0); }

float burn() {
    vec2 cell = floor(clamp(vQ, vec2(0.0), vDim - 0.001) * 16.0);
    float a = along(vP) ;
    float n = hash(cell + vSeed * 91.0 + float(vFace) * 17.0);
    float front = 1.12 * clamp((vAge + 0.44) / 0.44, 0.0, 1.0);
    return front - (a * 0.84 + n * 0.16);
}

float peel() {
    vec2 cell = floor(clamp(vQ, vec2(0.0), vDim - 0.001) * 16.0);
    float n = hash(cell + vSeed * 53.0 + float(vFace) * 29.0);
    return along(vP) * 0.8 + n * 0.2 - 1.05 * clamp((vAge - 0.06) / 0.54, 0.0, 1.0);
}

void main() {
#if VARIANT == 0
    if (vAge < 0.0 && burn() < 0.0) discard;
    if (vShell == 1 && peel() < 0.0) discard;
    vec4 t = textureLod(uTex, mix(vUv.xy, vUv.zw, fract(vCell)), 0.0);
    if (t.a < 0.1) discard;
    float shade = vFace == 3 ? 1.0 : vFace == 2 ? 0.5 : vFace < 2 ? 0.6 : 0.8;
    float a = vShell == 1 ? 1.0 : 1.0 - smoothstep(0.08, 0.24, vAge);
    fragColor = vec4(t.rgb * shade * uAmbient * a, a);
#else
    vec4 d = vec4(vQ.x, vDim.x - vQ.x, vQ.y, vDim.y - vQ.y);
    vec2 fw = max(fwidth(vQ), vec2(1e-5));
    vec4 px = fw.xxyy;
    const float W = 0.017;
    vec4 hw = max(vec4(W), px * 0.55);
    vec4 line = (1.0 - smoothstep(hw, hw + px, d)) * min(vec4(1.0), W / (px * 0.55));

    float a = along(vP);
    float grow = clamp((vAge + LEAD) / (LEAD * 0.72), 0.0, 1.0);
    float reach = 1.12 * grow * (2.0 - grow) - a;
    float drawn = smoothstep(0.0, 0.03, reach);
    float tip = drawn * exp(-reach * 13.0) * (1.0 - smoothstep(0.85, 1.0, grow));

    float land = vAge < 0.0 ? exp(vAge * 26.0) : exp(-vAge * 9.0);
    float gridLeft = 1.0 - smoothstep(0.0, 0.34, vAge);
    float edgeLeft = 1.0 - smoothstep(0.30, TAIL, vAge);
    vec4 keep = max(vec4(gridLeft * 0.5), vCrease * edgeLeft);
    float live = step(-LEAD, vAge) * step(vAge, TAIL);

    float path = dot(abs(vP), vec3(1.0));
    float behind = fract((uTime * 11.0 - path) / 7.0) * 7.0;
    float comet = exp(-behind * 1.5) * smoothstep(7.0, 6.88, behind) * smoothstep(-0.05, 0.12, vAge) * edgeLeft;

    vec4 on = line * keep;
    float core = max(max(on.x, on.y), max(on.z, on.w));
    float real = max(max(line.x * vCrease.x, line.y * vCrease.y), max(line.z * vCrease.z, line.w * vCrease.w));

    float seen = mix(1.0, 0.3, vBack);
    float body = core * drawn * live * (0.85 + 1.6 * land);
    float hot = core * live * (3.4 * tip + 1.5 * land) + live * comet * (3.0 * real + 1.6 * gridLeft * (1.0 - real) * max(max(line.x, line.y), max(line.z, line.w)));

    float near = max(0.0, min(min(d.x, d.y), min(d.z, d.w)));
    float sheen = exp(-near * 11.0) * 0.07 * drawn * gridLeft * live;

    float ember = 0.0;
    if (vFill == 1 && vAge < 0.0) {
        float b = burn();
        ember = b > 0.0 ? exp(-b * 15.0) * smoothstep(-0.44, -0.36, vAge) : 0.0;
        ember *= min(1.0, 0.0625 / max(fw.x, fw.y));
    }

    if (vShell == 1 && vAge > 0.06 && vAge < 0.62) {
        float b = peel();
        ember = b > 0.0 ? exp(-b * 15.0) * min(1.0, 0.0625 / max(fw.x, fw.y)) : 0.0;
    }

    float wave = 0.0;
    if (uWave > 0.0) {
        float landed = smoothstep(0.05, 0.2, vAge);
        float x = uWave - length(vP);
        float w = (x < 0.0 ? exp(-x * x * 14.0) : exp(-x * 0.7)) * landed;
        float y = uWave - length((floor(vP * 16.0) + 0.5) / 16.0);
        float band = exp(-y * y * (y < 0.0 ? 9.0 : 1.1)) * landed;
        float all = max(max(line.x, line.y), max(line.z, line.w));
        wave = uWaveGain * (w * (real * 2.4 + all * 0.2) + band * (mix(0.13, 0.32, smoothstep(3.0, 14.0, length(vP))) + all * 0.7));
        hot += real * uWaveGain * landed * (x < 0.0 ? w : exp(-x * 2.6)) * 2.4;
    }

    vec3 white = mix(uHue, vec3(1.0), 0.55);
    vec3 c = uHue * (body + sheen + wave + ember * 1.7) + white * (hot + ember * ember * ember * 0.7);
    c = min(c * seen, vec3(7.0));
    if (max(c.r, max(c.g, c.b)) < 0.002) discard;
    fragColor = vec4(c, 1.0);
#endif
}
