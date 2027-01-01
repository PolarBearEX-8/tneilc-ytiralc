uniform sampler2D uSkybox;
uniform float uSkyAspect;
uniform int   uFaceMask;

vec3 skyColor(vec3 dir, vec3 cdir) {
    vec3 d = normalize(cdir);
    vec3 a = abs(d);
    vec2 uv;
    int bit;
    if (a.x >= a.y && a.x >= a.z) {
        uv = vec2(d.x > 0.0 ? d.z : -d.z, d.y) / a.x;
        bit = d.x > 0.0 ? 1 : 2;
    } else if (a.z >= a.y) {
        uv = vec2(d.z > 0.0 ? -d.x : d.x, d.y) / a.z;
        bit = d.z > 0.0 ? 4 : 8;
    } else {
        uv = vec2(d.x, d.y > 0.0 ? -d.z : d.z) / a.y;
        bit = d.y > 0.0 ? 16 : 32;
    }

    vec3 base = vec3(0.004, 0.005, 0.008);
    if ((uFaceMask & bit) == 0) return base;

    vec2 fit = (uSkyAspect >= 1.0 ? vec2(1.0, 1.0 / uSkyAspect) : vec2(uSkyAspect, 1.0)) * 0.90;
    vec2 t = uv / fit * 0.5 + 0.5;
    if (t.x < 0.0 || t.x > 1.0 || t.y < 0.0 || t.y > 1.0) return base;

    vec4 s = texture(uSkybox, vec2(t.x, 1.0 - t.y));
    return mix(base, pow(s.rgb, vec3(2.2)), s.a) * uIntensity;
}
