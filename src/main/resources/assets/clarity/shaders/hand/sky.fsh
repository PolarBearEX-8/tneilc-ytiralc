#version 330 core
// SKY HANDS: 0 = Sky Glass, 1 = Sky Chrome.
// Real surface normals come from the hand's own depth, so reflections move correctly as the item turns.
in vec2 uv;
out vec4 outColor;

uniform sampler2D ColorTexture;        // the hand as the game drew it
uniform sampler2D DepthTexture;
uniform sampler2D Background;          // glass: the world behind
uniform sampler2D Height;              // blurred hand mask, gives the silhouette its rounded bevel
uniform samplerCube uSky;
uniform sampler2D   uProbe;            // EnvProbe, used when no Clarity sky is on
uniform int   uSkyOn;
uniform int   uMode;
uniform mat4  uInvProj;                // inverse of the hand projection
uniform mat4  uViewToWorld;            // camera rotation
uniform vec2  texel, heightTexel;
uniform float pxScale, time;
uniform vec3  uColor1, uColor2;        // linear
uniform float uStrength, uDetail, uBend, uEdge;

vec3 lin(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 srgb(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec2 octUV(vec3 r) {
    vec3 d = r / (abs(r.x) + abs(r.y) + abs(r.z));
    vec2 p = d.xz;
    if (d.y < 0.0) p = (1.0 - abs(p.yx)) * vec2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    return p * 0.5 + 0.5;
}
vec3 env(vec3 d, float lod) {
    if (uSkyOn == 1) return lin(textureLod(uSky, d, lod).rgb);
    vec2 t = octUV(d);
    vec4 a = textureLod(uProbe, t, lod + 1.0), b = textureLod(uProbe, t, 6.0), c = textureLod(uProbe, t, 9.0);
    vec3 far = c.rgb / max(c.a, 1e-4);
    vec3 fill = mix(far, b.rgb / max(b.a, 1e-4), smoothstep(0.0, 0.15, b.a));
    vec3 fall = srgb(mix(uColor2 * 0.10, mix(uColor2, uColor1, 0.6) * 0.45, smoothstep(-0.2, 0.9, d.y)));
    return lin(mix(fall, a.rgb + (1.0 - a.a) * fill, smoothstep(0.0, 0.04, c.a)));
}
float depthAt(vec2 p) { return (1.0 - textureLod(DepthTexture, p, 0.0).r); }
vec3 posAt(vec2 p, float d) { vec4 h = uInvProj * vec4(p * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); return h.xyz / h.w; }
vec3 normalAt(vec3 P, float d) {
    vec2 x = vec2(texel.x, 0.0), y = vec2(0.0, texel.y);
    float l = depthAt(uv - x), r = depthAt(uv + x), b = depthAt(uv - y), t = depthAt(uv + y);
    vec3 dx = abs(r - d) < abs(l - d) ? posAt(uv + x, r) - P : P - posAt(uv - x, l);
    vec3 dy = abs(t - d) < abs(b - d) ? posAt(uv + y, t) - P : P - posAt(uv - y, b);
    vec3 n = cross(dx, dy);
    float len = length(n);
    n = len > 1e-12 ? n / len : vec3(0.0, 0.0, 1.0);
    return dot(n, P) > 0.0 ? -n : n;
}
float hgt(vec2 p) { return textureLod(Height, p, 0.0).a; }
vec3 shoulder(vec3 c) { vec3 x = max(c - 0.6, 0.0); return min(c, vec3(0.6)) + x / (1.0 + x * 2.5); }

void main() {
    float d = depthAt(uv);
    if (d >= 0.99) discard;

    vec3 P = posAt(uv, d), rd = normalize(P), Nf = normalAt(P, d);

    // rounded silhouette
    vec2 e = heightTexel * 2.0;
    vec2 g = vec2(hgt(uv + vec2(e.x, 0.0)) - hgt(uv - vec2(e.x, 0.0)), hgt(uv + vec2(0.0, e.y)) - hgt(uv - vec2(0.0, e.y)));
    float h = clamp((hgt(uv) - 0.5) * 2.0, 0.0, 1.0);
    float rim = 1.0 - sqrt(h * (2.0 - h));
    vec2 outw = length(g) > 1e-5 ? -g / length(g) : vec2(0.0);

    // a slow swell in the surface, so flat faces never look like a flat mirror
    vec3 q = P * (uMode == 1 ? 6.5 : 9.0);
    vec3 swell = vec3(sin(q.y * 1.7 + time * 0.55 + sin(q.x * 1.3 + time * 0.31)), sin(q.x * 1.9 - time * 0.47 + sin(q.y * 1.1)), 0.0);
    float amp = uMode == 1 ? 0.21 : 0.13;
    vec3 N = normalize(Nf + swell * amp * uBend + vec3(outw, 0.25) * rim * 1.15 * uBend);
    float ndv = clamp(dot(N, -rd), 0.0, 1.0);
    float fr = pow(1.0 - ndv, 4.0);

    mat3 W = mat3(uViewToWorld);
    vec3 R = W * reflect(rd, N);
    vec3 tex = lin(textureLod(ColorTexture, uv, 0.0).rgb);
    float tl = luma(tex);
    float detail = mix(1.0, 0.55 + 1.5 * sqrt(tl), uDetail);
    vec3 hot = mix(uColor1, vec3(1.0), 0.55);
    vec3 col;

    if (uMode == 0) {
        vec2 off = (N.xy * 0.060 + outw * rim * 0.085) * uBend * vec2(texel.x / texel.y, 1.0);
        float ds = 0.10 + 0.25 * rim;
        vec3 bg;
        bg.r = lin(textureLod(Background, uv - off * (1.0 - ds), 0.0).rgb).r;
        bg.g = lin(textureLod(Background, uv - off, 0.0).rgb).g;
        bg.b = lin(textureLod(Background, uv - off * (1.0 + ds), 0.0).rgb).b;
        // How bright is it around here? Under a bright sky glass has to read by its dark edges and depth, not by adding more light.
        float avg = luma(env(vec3(0.0, 1.0, 0.0), 6.0)) * 0.4 + luma(env(W * vec3(0.0, 0.3, -1.0), 6.0)) * 0.3 + luma(env(W * vec3(0.0, 0.3, 1.0), 6.0)) * 0.3;
        float bright = smoothstep(0.09, 0.34, max(avg, luma(bg) * 0.8)), k = min(1.0, 0.085 / max(avg, 1e-3));
        vec3 tint = mix(vec3(1.0), mix(uColor2, uColor1, 0.7) * 1.15 + 0.25, 0.45);
        vec3 body = mix(uColor2, uColor1, 0.35);
        body /= max(max(body.r, body.g), max(body.b, 1e-3));
        col = bg * mix(tint, (body * 0.70 + 0.30) * 0.60, bright) * mix(1.0, detail, 0.75);       // thick coloured glass soaks light up
        col += tex * 0.10 * uDetail * (1.0 - 0.6 * bright);
        vec3 inner = env(W * reflect(rd, normalize(vec3(-N.xy, N.z))), 2.0) * k;                    // far wall seen through the near one
        vec3 front = env(R, 0.6), wide = env(R, 3.0) * k;
        float lf = luma(front), glint = smoothstep(max(0.10, avg * 1.35), max(0.45, avg * 3.2), lf);  // only what outshines the sky's own average
        col = col * 0.82 + inner * 0.38 * (1.0 - fr);
        col += (front * k * 0.42 + front * glint * mix(0.9, 0.6, bright)) * uStrength;
        col = mix(col, front * mix(1.4, 0.85, bright), clamp(0.88 * fr + rim * rim * 0.45, 0.0, 1.0) * uStrength);
        col += hot * (0.012 + 0.10 * luma(wide)) * (0.4 + tl) * (1.0 - 0.7 * bright);
        col *= 1.0 - mix(0.35, 0.62, bright) * smoothstep(0.30, 0.72, rim) * (1.0 - smoothstep(0.78, 1.0, rim));   // dark inner line of thick glass
        col += hot * smoothstep(0.80, 1.0, rim) * 0.22 * uEdge * (0.35 + min(luma(env(R, 2.0)), 0.4) * 2.5);
    } else {
        vec3 sharp = env(R, 0.4), wide = env(R, 3.5);
        vec3 refl = mix(wide, sharp, 0.80);
        refl = refl * (0.55 + 1.10 * smoothstep(0.02, 0.35, luma(refl)));                       // polished metal contrast
        vec3 F0 = mix(vec3(0.80), mix(uColor1, vec3(1.0), 0.5), 0.30);
        col = refl * mix(F0, vec3(1.0), fr) * detail * 1.25;
        col = mix(tex * (0.25 + 2.0 * luma(wide)), col, uStrength);
        col += hot * pow(rim, 3.0) * 0.16 * uEdge * (0.4 + 2.0 * luma(wide));
    }
    outColor = vec4(srgb(shoulder(col)), 1.0);
}
