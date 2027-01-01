in vec2 vUv;
out vec4 fragColor;
uniform float uPixel;

//@CODE

void main() {
    vec4 c = clamp(panel(vec2(vUv.x, 1.0 - vUv.y)), 0.0, 1.0);
    fragColor = vec4(c.rgb * c.a, c.a);
}
