uniform sampler2D uSrc;
uniform sampler2D uSun;
uniform vec2 uTexel;
uniform vec2 uDir;
uniform int uMode;
out vec4 fragColor;

vec3 sceneAt(vec2 uv) {
    vec4 a = texture(uSrc, uv), b = texture(uSun, uv);
    return a.rgb + b.rgb * b.a;
}

void main() {
    vec2 uv = gl_FragCoord.xy / vec2(textureSize(uSrc, 0)) * (uMode == 2 ? 1.0 : 1.0);
    if (uMode == 0) {
        vec2 o = uTexel;
        vec2 base = gl_FragCoord.xy * 4.0 * uTexel;
        vec3 c = vec3(0.0);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++)
            c += sceneAt(base + (vec2(float(i), float(j)) * 2.0 - 1.0) * o);
        c *= 0.25;
        float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
        c *= smoothstep(0.35, 1.6, l);
        fragColor = vec4(min(c, vec3(40.0)), 1.0);
        return;
    }
    if (uMode == 1) {
        vec2 base = gl_FragCoord.xy * 2.0 * uTexel;
        vec3 c = texture(uSrc, base + vec2(-0.5, -0.5) * uTexel).rgb + texture(uSrc, base + vec2(0.5, -0.5) * uTexel).rgb
               + texture(uSrc, base + vec2(-0.5, 0.5) * uTexel).rgb + texture(uSrc, base + vec2(0.5, 0.5) * uTexel).rgb;
        fragColor = vec4(c * 0.25, 1.0);
        return;
    }
    vec2 p = gl_FragCoord.xy * uTexel;
    vec3 c = texture(uSrc, p).rgb * 0.2270270270;
    c += (texture(uSrc, p + uDir * uTexel * 1.3846153846).rgb + texture(uSrc, p - uDir * uTexel * 1.3846153846).rgb) * 0.3162162162;
    c += (texture(uSrc, p + uDir * uTexel * 3.2307692308).rgb + texture(uSrc, p - uDir * uTexel * 3.2307692308).rgb) * 0.0702702703;
    fragColor = vec4(c, 1.0);
}
