package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.render.worldfx.WorldFx;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CrystalModelFx {
    public static final String SHADER = "crystalglass";
    private static EndCrystalModel model;
    private static final EndCrystalRenderState STATE = new EndCrystalRenderState();
    private static final PoseStack PS = new PoseStack();
    private static final Vector3f V = new Vector3f();
    private static final Vector3f A = new Vector3f();
    private static final Vector3f B = new Vector3f();
    private static final Vector3f W = new Vector3f();
    private static final int[] TRI = new int[] {0, 1, 2, 0, 2, 3};
    private static final float[] LU = new float[] {0.0F, 1.0F, 1.0F, 0.0F};
    private static final float[] LV = new float[] {0.0F, 0.0F, 1.0F, 1.0F};
    private static final float[] PX = new float[4];
    private static final float[] PY = new float[4];
    private static final float[] PZ = new float[4];
    private static float[] cubeClass = new float[0];
    private static int visitIdx;
    private static float curK;
    private static float curGhost;
    private static float curSeed;
    private static CrystalModelFx.ObbSink sink;
    private static float centreY;

    private CrystalModelFx() {}

    private static float classOf(int i, String string) {
        if (i >= cubeClass.length) {
            float[] f = Arrays.copyOf(cubeClass, i + 1);
            f[i] =
                    string.contains("base")
                            ? -1.0F
                            : (string.contains("cube")
                                    ? 2.0F
                                    : (string.contains("inner") ? 1.0F : 0.0F));
            cubeClass = f;
        }

        return cubeClass[i];
    }

    private static void visitCube(Pose pose, String string, int p, Cube cube) {
        float f = classOf(visitIdx++, string);
        if (!(f < 0.0F)) {
            Matrix4f matrix4f = pose.pose();
            float g = (cube.minX + cube.maxX) * 0.5F;
            float h = (cube.minY + cube.maxY) * 0.5F;
            float i = (cube.minZ + cube.maxZ) * 0.5F;
            if (sink != null) {
                V.set(g * 0.0625F, h * 0.0625F, i * 0.0625F);
                matrix4f.transformPosition(V);
                matrix4f.transformDirection(A.set(1.0F, 0.0F, 0.0F));
                float k = A.length();
                A.div(k);
                matrix4f.transformDirection(B.set(0.0F, 1.0F, 0.0F));
                float l = B.length();
                B.div(l);
                matrix4f.transformDirection(W.set(0.0F, 0.0F, 1.0F));
                float m = W.length();
                W.div(m);
                sink.obb(
                        V.x,
                        V.y,
                        V.z,
                        A.x,
                        A.y,
                        A.z,
                        B.x,
                        B.y,
                        B.z,
                        W.x,
                        W.y,
                        W.z,
                        (cube.maxX - cube.minX) * 0.03125F * k,
                        (cube.maxY - cube.minY) * 0.03125F * l,
                        (cube.maxZ - cube.minZ) * 0.03125F * m,
                        (int) f);
            } else {
                for (Polygon polygon : cube.polygons) {
                    Vertex[] vertexs = polygon.vertices();
                    if (vertexs.length == 4) {
                        for (int j = 0; j < 4; j++) {
                            Vertex vertex = vertexs[j];
                            V.set(vertex.x() * 0.0625F, vertex.y() * 0.0625F, vertex.z() * 0.0625F);
                            matrix4f.transformPosition(V);
                            PX[j] = V.x;
                            PY[j] = V.y;
                            PZ[j] = V.z;
                        }

                        for (int n = 0; n < 6; n++) {
                            int o = TRI[n];
                            Vertex vertex1 = vertexs[o];
                            WorldFx.vertex(
                                    PX[o],
                                    PY[o],
                                    PZ[o],
                                    LU[o],
                                    LV[o],
                                    vertex1.u(),
                                    vertex1.v(),
                                    f,
                                    curK,
                                    curGhost,
                                    curSeed);
                        }
                    }
                }
            }
        }
    }

    private static EndCrystalModel model() {
        if (model == null) {
            model = new EndCrystalModel(EndCrystalModel.createBodyLayer().bakeRoot());
        }

        return model;
    }

    private static void walk(float f, float g, float h, float i, float j) {
        EndCrystalModel endCrystalModel = model();
        STATE.ageInTicks = i;
        STATE.showsBottom = false;
        endCrystalModel.setupAnim(STATE);
        if (j != 1.0F) {
            CrystalModelFx.ObbSink obbSink = sink;
            sink =
                    (m, k, n, o, p, q, r, s, t, u, v, w, x, y, z, l) -> {
                        if (l == 0) {
                            centreY = k;
                        }
                    };
            centreY = 1.2F;
            walk(0.0F, 0.0F, 0.0F, i, 1.0F);
            sink = obbSink;
        }

        visitIdx = 0;
        PS.pushPose();

        try {
            PS.translate(f, g, h);
            if (j != 1.0F) {
                PS.translate(0.0F, centreY, 0.0F);
                PS.scale(j, j, j);
                PS.translate(0.0F, -centreY, 0.0F);
            }

            PS.scale(2.0F, 2.0F, 2.0F);
            PS.translate(0.0F, -0.5F, 0.0F);
            endCrystalModel.root().visit(PS, CrystalModelFx::visitCube);
        } finally {
            PS.popPose();
        }
    }

    public static void emit(
            float f, float g, float h, float i, float j, float k, float l, float m) {
        if (!(j <= 0.002F) && !(k <= 0.01F)) {
            curK = j;
            curGhost = l;
            curSeed = m;
            walk(f, g, h, i, k);
        }
    }

    public static void boxes(
            float f, float g, float h, float i, float j, CrystalModelFx.ObbSink obbSink) {
        if (!(j <= 0.01F)) {
            sink = obbSink;

            try {
                walk(f, g, h, i, j);
            } finally {
                sink = null;
            }
        }
    }

    public interface ObbSink {
        void obb(
                float f,
                float g,
                float h,
                float i,
                float j,
                float k,
                float l,
                float m,
                float n,
                float o,
                float p,
                float q,
                float r,
                float s,
                float t,
                int u);
    }
}
