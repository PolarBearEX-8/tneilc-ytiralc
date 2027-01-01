#version 330 core
uniform sampler2D uDepth;
uniform mat4 uInvViewProj;
uniform vec2 uTexel;
uniform vec4 uBox[24];
flat in int vPart;
out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy * uTexel;
    float d = texture(uDepth, uv).r;
    if (d >= 0.99999) discard;
    vec4 w = uInvViewProj * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    vec3 r = w.xyz / w.w - uBox[vPart * 4].xyz;
    vec3 e = abs(vec3(dot(r, uBox[vPart * 4 + 1].xyz), dot(r, uBox[vPart * 4 + 2].xyz), dot(r, uBox[vPart * 4 + 3].xyz)));
    vec3 h = vec3(uBox[vPart * 4 + 1].w, uBox[vPart * 4 + 2].w, uBox[vPart * 4 + 3].w) + 0.075;
    if (any(greaterThan(e, h))) discard;
    vec4 up = uBox[vPart * 4 + 2];
    if (vPart > 3 && dot(r, up.xyz) * (up.y < 0.0 ? -1.0 : 1.0) < 0.015 - up.w) discard;
    fragColor = vec4(0.0);
}
