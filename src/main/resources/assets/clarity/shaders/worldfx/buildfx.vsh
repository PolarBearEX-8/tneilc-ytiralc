#version 330 core
layout(location = 0) in vec4 aBox;
layout(location = 1) in vec4 aSize;
layout(location = 2) in vec4 aUv;

uniform mat4 uViewProj;
uniform vec3 uOrigin;
uniform vec3 uStand;
uniform float uTime;
uniform float uWave;

out vec2 vQ;
out vec3 vP;
out vec2 vCell;
flat out vec4 vUv;
flat out float vBack;
invariant gl_Position;
flat out vec2 vDim;
flat out vec4 vCrease;
flat out vec3 vNear;
flat out float vSpan;
flat out float vAge;
flat out float vSeed;
flat out int vFace;
flat out int vFill;
flat out int vShell;

const float LEAD = 0.55;
const float TAIL = 0.95;

void main() {
    int bits = int(aSize.w + 0.5);
    int face = bits & 7;
    int fill = (bits >> 3) & 1;
    int crease = bits >> 4 & 15;
    float age = uTime - aBox.w;
    vec3 mid = aBox.xyz + aSize.xyz * 0.5;
    float ring = length(mid - uStand);
#if VARIANT == 0
    bool on = fill == 1 && age > -0.44 && age < (bits > 255 ? 0.62 : 0.24);
#else
    bool on = age > -LEAD && age < TAIL || uWave > 0.0 && age > 0.05 && ring < uWave + 2.0 && ring > uWave - 9.0;
#endif
    if (!on) { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); return; }

    vec2 c = vec2(gl_VertexID & 1, gl_VertexID >> 1);
    int axis = face >> 1;
    float side = float(face & 1);
    vec3 p, n = vec3(0.0);
    vec2 dim;
    if (axis == 0) { p = vec3(side, c.y, c.x); dim = aSize.zy; n.x = side * 2.0 - 1.0; }
    else if (axis == 1) { p = vec3(c.x, side, c.y); dim = aSize.xz; n.y = side * 2.0 - 1.0; }
    else { p = vec3(c.x, c.y, side); dim = aSize.xy; n.z = side * 2.0 - 1.0; }
    vec4 edge = vec4(crease & 1, (crease >> 1) & 1, (crease >> 2) & 1, (crease >> 3) & 1);
    vec2 grow = mix(vec2(-edge.x, -edge.z), vec2(edge.y, edge.w), c);
    vec3 out3 = axis == 0 ? vec3(0.0, grow.y, grow.x) : axis == 1 ? vec3(grow.x, 0.0, grow.y) : vec3(grow, 0.0);
    p = aBox.xyz + p * aSize.xyz;

    float k = clamp((age + LEAD) / LEAD, 0.0, 1.0);
    vec3 w = p + uOrigin;
    w.y += 0.6 * (1.0 - k * k);
    float lift = 0.0015 + length(mid + uOrigin) * 0.0005;
    vBack = step(0.0, dot(n, w));
    w += (n + out3) * lift;

    vec3 lo = abs(aBox.xyz - uStand), hi = abs(aBox.xyz + aSize.xyz - uStand);
    vNear = min(lo, hi);
    vSpan = max(dot(abs(hi - lo), vec3(1.0)), 0.05);
    vQ = c * dim + grow * lift;
    vDim = dim;
    vP = p - uStand;
    vCrease = edge;
    vec3 cell = p - floor(mid);
    vec2 f = axis == 0 ? vec2(cell.z, 1.0 - cell.y) : axis == 1 ? cell.xz : vec2(cell.x, 1.0 - cell.y);
    vCell = f;
    vUv = aUv;
    vAge = age;
    vSeed = fract(sin(dot(floor(mid), vec3(12.9898, 78.233, 37.719))) * 43758.5453);
    vFace = face;
    vFill = fill;
    vShell = bits >> 8;
    gl_Position = uViewProj * vec4(w, 1.0);
}
