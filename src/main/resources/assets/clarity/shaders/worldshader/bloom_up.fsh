in vec2 uv;
out vec4 fragColor;
uniform sampler2D uSrc;
uniform vec2 uSrcTexel;
uniform float uWeight;

void main() {
    vec2 t = uSrcTexel;
    vec3 s = texture(uSrc, uv).rgb * 4.0;
    s += (texture(uSrc, uv + vec2(-t.x, 0.0)).rgb + texture(uSrc, uv + vec2(t.x, 0.0)).rgb
        + texture(uSrc, uv + vec2(0.0, -t.y)).rgb + texture(uSrc, uv + vec2(0.0, t.y)).rgb) * 2.0;
    s += texture(uSrc, uv + vec2(-t.x, -t.y)).rgb + texture(uSrc, uv + vec2(t.x, -t.y)).rgb
       + texture(uSrc, uv + vec2(-t.x, t.y)).rgb + texture(uSrc, uv + vec2(t.x, t.y)).rgb;
    fragColor = vec4(s / 16.0 * uWeight, 1.0);
}
