uniform sampler2D uScene;
uniform sampler2D uSunTex;
uniform sampler2D uBloomA;
uniform sampler2D uBloomB;
uniform vec2  uRes;
uniform vec2  uOrigin;
uniform vec2  uSceneTexel;
uniform float uScale;
uniform float uExposure;
uniform float uIntro;
uniform float uBars;
uniform float uBloom;
uniform float uCamPitch;
out vec4 fragColor;

float h21(vec2 p) { vec3 p3 = fract(vec3(p.xyx) * 0.1031); p3 += dot(p3, p3.yzx + 33.33); return fract((p3.x + p3.y) * p3.z); }

vec3 tonemap(vec3 x) {
    vec3 c = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
    float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
    return mix(c, vec3(l), smoothstep(0.75, 1.0, l) * 0.25);
}

vec3 precip(vec2 uv, float depth, vec3 col, vec3 lightCol, Env e) {
    float aspect = uRes.x / uRes.y;
    vec3 add = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        float D = i == 0 ? 1.6 : i == 1 ? 3.2 : i == 2 ? 6.5 : 13.0;
        if (depth < D) continue;
        float fi = float(i);
        vec2 s = vec2((uv.x - 0.5) * aspect, uv.y - 0.5 + uCamPitch * 0.4);
        if (uRain > 0.01) {
            float dens = 26.0 + fi * 22.0;
            vec2 q = s * vec2(dens, dens * 0.12) ;
            q.x += q.y * 0.9 + fi * 3.7;
            float column = floor(q.x);
            float r = h21(vec2(column, fi * 7.0));
            float fx = abs(fract(q.x) - 0.5);
            float speed = (2.2 + r) * (4.5 - fi * 0.8);
            float f = fract(q.y + uTime * speed * 0.12 + r * 9.0);
            float len = 0.28 - fi * 0.04;
            float streak = smoothstep(len, len * 0.5, f) * smoothstep(0.0, 0.05, f);
            float wdt = 0.045 + 0.025 * (3.0 - fi);
            float m = streak * smoothstep(wdt, wdt * 0.3, fx) * step(0.35, r);
            float a = m * uRain * (0.17 - fi * 0.03);
            add += (e.fogCol * 1.3 + lightCol * 2.5 + vec3(0.02)) * a;
        }
        if (uSnow > 0.01) {
            float dens = 9.0 + fi * 9.0;
            vec2 q = s * dens;
            q.y += uTime * (0.25 + 0.08 * (3.0 - fi));
            q.x += sin(uTime * 0.5 + fi + q.y * 0.6) * 0.25;
            vec2 cell = floor(q);
            float r = h21(cell + fi * 13.0);
            if (r < 0.55) {
                vec2 c = vec2(0.25) + 0.5 * vec2(h21(cell + 3.1), h21(cell + 7.7));
                vec2 d = abs(fract(q) - c);
                float sz = 0.035 + 0.03 * (3.0 - fi) / 3.0;
                float m = 1.0 - smoothstep(sz * 0.8, sz, max(d.x, d.y));
                add += (e.ambient * 2.0 + lightCol * 2.0 + vec3(0.05)) * m * uSnow * (0.75 - fi * 0.12);
            }
        }
    }
    return col + add;
}

void main() {
    vec2 uv = (gl_FragCoord.xy - uOrigin) / uRes;
    Env e = makeEnv();
    vec4 c0 = texture(uScene, uv);
    vec4 s0 = texture(uSunTex, uv);
    float d0 = c0.a;

    float sh = 0.0, wsum = 0.0;
    for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) {
        if (abs(i) + abs(j) > 3) continue;
        vec2 o = vec2(float(i), float(j)) * uSceneTexel * 1.5;
        vec4 sn = texture(uSunTex, uv + o);
        float dn = texture(uScene, uv + o).a;
        float w = exp(-abs(dn - d0) / (0.03 * d0 + 0.05)) * (1.0 - 0.12 * float(abs(i) + abs(j)));
        sh += sn.a * w; wsum += w;
    }
    sh = wsum > 0.0 ? sh / wsum : s0.a;
    vec3 col = c0.rgb + s0.rgb * sh;

    if (uScale < 0.99) {
        vec3 n4 = texture(uScene, uv + vec2(uSceneTexel.x, 0.0)).rgb + texture(uScene, uv - vec2(uSceneTexel.x, 0.0)).rgb
                + texture(uScene, uv + vec2(0.0, uSceneTexel.y)).rgb + texture(uScene, uv - vec2(0.0, uSceneTexel.y)).rgb;
        col += (c0.rgb - n4 * 0.25) * 0.45 * (1.0 - uScale);
        col = max(col, vec3(0.0));
    }

    vec3 bl = texture(uBloomA, uv).rgb * 0.6 + texture(uBloomB, uv).rgb * 0.8;
    col = precip(uv, d0, col, bl * 0.35, e);
    col += bl * uBloom * 0.12;

    col = tonemap(col * uExposure);
    float l = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(col, col * vec3(0.94, 0.98, 1.06), (1.0 - smoothstep(0.0, 0.4, l)) * 0.6);
    col = mix(vec3(l), col, 1.06);
    col = pow(max(col, 0.0), vec3(1.0 / 2.2));

    vec2 p = uv - 0.5;
    col *= 1.0 - 0.32 * smoothstep(0.35, 0.95, length(p * vec2(1.25, 1.0)));
    col *= uIntro;
    float n1 = h21(gl_FragCoord.xy + fract(uTime * 7.13) * 311.0), n2 = h21(gl_FragCoord.yx + fract(uTime * 3.71) * 173.0);
    col += (n1 + n2 - 1.0) * (1.6 / 255.0) + (n1 - 0.5) * 0.012 * (1.0 - l);
    if (uBars > 0.0 && (uv.y < uBars || uv.y > 1.0 - uBars)) col = vec3(0.0);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
