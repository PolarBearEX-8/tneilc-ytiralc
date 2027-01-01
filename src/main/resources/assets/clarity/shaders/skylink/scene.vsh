#version 330 core
layout(location = 0) in vec3 Position;
uniform sampler2D uDepth;
uniform vec4 uSun;            // xy = sun on screen (0..1), z = strength, w = aspect (w/h)
out vec2 uv0;
flat out float vSunOpen;      // how much of the sun is unblocked, worked out once per frame here

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv0 = Position.xy * 0.5 + 0.5;
    float o = 0.0;
    if (uSun.z > 0.0) {
        for (int i = 0; i < 12; i++) {
            float a = float(i) * 2.39996, r = 0.022 * sqrt((float(i) + 0.5) / 12.0);
            vec2 p = uSun.xy + vec2(cos(a) / uSun.w, sin(a)) * r;
            if (p.x > 0.0 && p.x < 1.0 && p.y > 0.0 && p.y < 1.0) o += step(0.99999, (1.0 - textureLod(uDepth, p, 0.0).r));
        }
    }
    vSunOpen = o / 12.0;
}
