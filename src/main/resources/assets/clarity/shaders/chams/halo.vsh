#version 330 core

layout(location = 0) in vec3 Position;

out vec2 uv;

#if VARIANT == 3
uniform sampler2D uWide;
uniform vec2 uGrid;
uniform int uCount;
flat out vec4 share[6];
#endif

void main() {
    gl_Position = vec4(Position, 1.0);
    uv = (Position.xy + 1.0) / 2.0;
#if VARIANT == 3
    for (int i = 0; i < 6; i++) share[i] = vec4(0.0);
    int cols = int(uGrid.x);
    for (int i = 0; i < uCount; i++) {
        vec2 at = vec2(float(i % cols), float(i / cols));
        vec4 s = textureLod(uWide, (at + vec2(0.5)) / uGrid, 0.0) + textureLod(uWide, (at + vec2(0.5, 0.62)) / uGrid, 0.0)
               + textureLod(uWide, (at + vec2(0.5, 0.36)) / uGrid, 0.0);
        share[i >> 2][i & 3] = clamp(s.r / max(s.g, 0.01), 0.0, 1.0);
    }
#endif
}
