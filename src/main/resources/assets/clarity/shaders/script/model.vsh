layout(location = 0) in vec3 aPos;
layout(location = 1) in vec2 aUv;
layout(location = 2) in vec3 aNormal;
layout(location = 3) in vec4 aColor;
layout(location = 4) in vec4 aMat;

uniform mat4 uViewProj;
uniform mat4 uModel;
uniform mat3 uTurn;

out vec3 vWorld;
out vec3 vLocal;
out vec3 vNormal;
out vec3 vLocalNormal;
out vec2 vUv;
out vec4 vColor;
out vec4 vMat;

//@CODE

void main() {
    vec3 p = aPos, n = aNormal;
#ifdef CL_MOVE
    vec3 t = normalize(abs(n.y) < 0.9 ? cross(n, vec3(0.0, 1.0, 0.0)) : cross(n, vec3(1.0, 0.0, 0.0))), b = cross(n, t);
    p = move(aPos, aNormal, aUv);
    n = cross(move(aPos + t * 0.05, aNormal, aUv) - p, move(aPos + b * 0.05, aNormal, aUv) - p);
    n = dot(n, n) > 1e-12 ? normalize(n) : aNormal;
#endif
    vec4 w = uModel * vec4(p, 1.0);
    gl_Position = uViewProj * w;
    vWorld = w.xyz;
    vLocal = p;
    vNormal = uTurn * n;
    vLocalNormal = n;
    vUv = aUv;
    vColor = aColor;
    vMat = aMat;
}
