in vec2 uv;
out vec4 fragColor;
uniform sampler2D uSrc;
uniform sampler2D uPrev;
uniform float uDt;
uniform float uKey;
uniform float uAdapt;
uniform vec2  uRange;
uniform int   uReset;

void main() {
    float acc = 0.0, wsum = 0.0;
    for (int j = 0; j < 7; j++) for (int i = 0; i < 9; i++) {
        vec2 p = vec2((float(i) + 0.5) / 9.0, (float(j) + 0.5) / 7.0);
        float l = dot(texture(uSrc, p).rgb, vec3(0.2126, 0.7152, 0.0722));
        vec2 c = (p - vec2(0.5, 0.45)) * vec2(1.6, 2.0);
        float w = exp(-dot(c, c) * 1.2) + 0.15;
        acc += log2(l + 1e-4) * w;
        wsum += w;
    }
    float avg = exp2(acc / wsum);
    float target = clamp(pow(uKey / max(avg, 1e-4), uAdapt), uRange.x, uRange.y);
    float prev = texelFetch(uPrev, ivec2(0), 0).r;
    if (uReset == 1 || !(prev > 0.0) || prev > 100.0) prev = target;
    float rate = target < prev ? 2.4 : 1.1;
    float e = prev + (target - prev) * (1.0 - exp(-uDt * rate));
    fragColor = vec4(e, avg, 0.0, 1.0);
}
