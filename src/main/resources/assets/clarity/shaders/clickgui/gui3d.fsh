#version 330 core
in vec2 uv;
out vec4 fragColor;
uniform sampler2D uTex;
uniform float uAlpha;
uniform vec2  uShadowOff;
uniform float uShadowRad;
uniform float uShadowA;
uniform float uAspect;

void main() {
    vec4 c = texture(uTex, uv);
    float sh = 0.0;
    if (uShadowA > 0.0) {
        vec2 r = vec2(uShadowRad, uShadowRad * uAspect);
        vec2 b = uv + uShadowOff;
        sh += texture(uTex, b).a * 0.25;
        sh += (texture(uTex, b + vec2(r.x, 0)).a + texture(uTex, b - vec2(r.x, 0)).a
             + texture(uTex, b + vec2(0, r.y)).a + texture(uTex, b - vec2(0, r.y)).a) * 0.125;
        sh += (texture(uTex, b + r).a + texture(uTex, b - r).a
             + texture(uTex, b + vec2(r.x, -r.y)).a + texture(uTex, b + vec2(-r.x, r.y)).a) * 0.0625;
        sh *= uShadowA * (1.0 - c.a);
    }
    fragColor = (c + vec4(0.0, 0.0, 0.0, sh)) * uAlpha;
}
