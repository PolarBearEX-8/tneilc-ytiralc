package dev.clarity.modules.visual.playermodel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.modules.visual.EmoteModels;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.ThroughWalls;
import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class DokiRenderer {
    private static final float ARM_SWING = 0.3F;
    private static final float LEG_SWING = 0.38F;
    private static final float[] R = new float[54];
    private static final float[] TMP = new float[9];
    private static final float[] A = new float[9];
    private static final float[] B = new float[9];
    private static float drop;
    private static final float[] P3 = new float[3];

    private DokiRenderer() {}

    private static void identity(float[] f, int i) {
        for (int j = 0; j < 9; j++) {
            f[i + j] = 0.0F;
        }

        f[i] = f[i + 4] = f[i + 8] = 1.0F;
    }

    private static void rx(float[] f, float g) {
        float h = (float) Math.cos(g);
        float i = (float) Math.sin(g);
        f[0] = 1.0F;
        f[1] = 0.0F;
        f[2] = 0.0F;
        f[3] = 0.0F;
        f[4] = h;
        f[5] = -i;
        f[6] = 0.0F;
        f[7] = i;
        f[8] = h;
    }

    private static void ry(float[] f, float g) {
        float h = (float) Math.cos(g);
        float i = (float) Math.sin(g);
        f[0] = h;
        f[1] = 0.0F;
        f[2] = i;
        f[3] = 0.0F;
        f[4] = 1.0F;
        f[5] = 0.0F;
        f[6] = -i;
        f[7] = 0.0F;
        f[8] = h;
    }

    private static void rz(float[] f, float g) {
        float h = (float) Math.cos(g);
        float i = (float) Math.sin(g);
        f[0] = h;
        f[1] = -i;
        f[2] = 0.0F;
        f[3] = i;
        f[4] = h;
        f[5] = 0.0F;
        f[6] = 0.0F;
        f[7] = 0.0F;
        f[8] = 1.0F;
    }

    private static void mul(float[] f, float[] g, float[] h, int i) {
        for (int j = 0; j < 3; j++) {
            for (int k = 0; k < 3; k++) {
                TMP[j * 3 + k] =
                        f[j * 3] * g[k] + f[j * 3 + 1] * g[3 + k] + f[j * 3 + 2] * g[6 + k];
            }
        }

        System.arraycopy(TMP, 0, h, i, 9);
    }

    private static void pose(DokiModel dokiModel, float[] f) {
        for (int i = 0; i < 6; i++) {
            identity(R, i * 9);
        }

        drop = 0.0F;
        if (f != null) {
            float v = (float) Math.sin(f[0]) * f[1];
            float g = f[2];
            float h = f[3];
            float j = f[4];
            float k = f[5];
            float l = f[6];
            float m = l > 0.0F ? (float) Math.sin(l * Math.PI) : 0.0F;
            float n = 0.38F * v;
            float o = 0.3F * v;
            float p = n + 0.2F * g;
            float q = -n - 0.2F * g;
            ry(A, -j);
            rx(B, k + 0.15F * h);
            mul(A, B, R, 0);
            rz(A, -0.3F * g);
            rx(B, -(-o + 1.3F * m));
            mul(A, B, R, 18);
            rz(A, 0.3F * g);
            rx(B, -o);
            mul(A, B, R, 27);

            for (int r = 0; r < 2; r++) {
                if (PlayerModel.armOverride(f, r == 0, A)) {
                    int s = r == 0 ? 2 : 3;

                    for (int t = 0; t < 3; t++) {
                        for (int u = 0; u < 3; u++) {
                            B[t * 3 + u] = dokiModel.tilt[s * 9 + u * 3 + t];
                        }
                    }

                    mul(A, B, R, s * 9);
                }
            }

            rx(A, -p);
            System.arraycopy(A, 0, R, 36, 9);
            rx(A, -q);
            System.arraycopy(A, 0, R, 45, 9);
            boolean bl = false;

            for (int w = 0; w < 2; w++) {
                if (PlayerModel.legOverride(f, w == 0, A)) {
                    System.arraycopy(A, 0, R, (w == 0 ? 4 : 5) * 9, 9);
                    bl = true;
                }
            }

            if (!bl) {
                float x = Math.min(1.2F, Math.max(Math.abs(p), Math.abs(q)));
                drop = dokiModel.joints[13] * (1.0F - (float) Math.cos(x));
            }
        }
    }

    private static void skin(DokiModel dokiModel, float[][] f) {
        float[] g = dokiModel.joints;
        float[] h = dokiModel.pos;
        float[] i = dokiModel.nor;
        float[] j = dokiModel.skinPos;
        float[] k = dokiModel.skinNor;
        int l = 0;

        for (int m = dokiModel.vertCount; l < m; l++) {
            int n = l * 3;
            float o = h[n];
            float p = h[n + 1];
            float q = h[n + 2];
            float r = i[n];
            float s = i[n + 1];
            float t = i[n + 2];
            float u = 0.0F;
            float v = 0.0F;
            float w = 0.0F;
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;

            for (int ba = 0; ba < 2; ba++) {
                int bb = ba == 0 ? dokiModel.b0[l] : dokiModel.b1[l];
                float bc = ba == 0 ? dokiModel.wA[l] : dokiModel.wB[l];
                if (bb >= 0 && bb <= 5 && !(bc <= 0.0F)) {
                    int bd = bb * 9;
                    int be = bb * 3;
                    if (f != null) {
                        float[] bf = f[bb];
                        float bg = o - bf[12];
                        float bh = p - bf[13];
                        float bi = q - bf[14];
                        u += bc * (bf[0] * bg + bf[1] * bh + bf[2] * bi + bf[9]);
                        v += bc * (bf[3] * bg + bf[4] * bh + bf[5] * bi + bf[10]);
                        w += bc * (bf[6] * bg + bf[7] * bh + bf[8] * bi + bf[11]);
                        x += bc * (bf[0] * r + bf[1] * s + bf[2] * t);
                        y += bc * (bf[3] * r + bf[4] * s + bf[5] * t);
                        z += bc * (bf[6] * r + bf[7] * s + bf[8] * t);
                    } else {
                        float bk = o - g[be];
                        float bl = p - g[be + 1];
                        float bm = q - g[be + 2];
                        u += bc * (R[bd] * bk + R[bd + 1] * bl + R[bd + 2] * bm + g[be]);
                        v += bc * (R[bd + 3] * bk + R[bd + 4] * bl + R[bd + 5] * bm + g[be + 1]);
                        w += bc * (R[bd + 6] * bk + R[bd + 7] * bl + R[bd + 8] * bm + g[be + 2]);
                        x += bc * (R[bd] * r + R[bd + 1] * s + R[bd + 2] * t);
                        y += bc * (R[bd + 3] * r + R[bd + 4] * s + R[bd + 5] * t);
                        z += bc * (R[bd + 6] * r + R[bd + 7] * s + R[bd + 8] * t);
                    }
                }
            }

            j[n] = u;
            j[n + 1] = v - drop;
            j[n + 2] = w;
            float bj = (float) Math.sqrt(x * x + y * y + z * z);
            if (bj < 1.0E-6F) {
                bj = 1.0F;
            }

            k[n] = x / bj;
            k[n + 1] = y / bj;
            k[n + 2] = z / bj;
        }
    }

    public static void draw(
            PoseStack poseStack,
            DokiModel dokiModel,
            double d,
            double e,
            double f,
            double g,
            float h,
            boolean bl,
            boolean bl1,
            float[] i,
            float[][] j) {
        pose(dokiModel, i);
        skin(dokiModel, j);
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
        Pose pose = poseStack.last();
        float k = (float) (-Math.sin(g));
        float l = (float) Math.cos(g);
        int m = 15728880;
        float[] n = dokiModel.skinPos;
        float[] o = dokiModel.skinNor;
        float[] p = dokiModel.uv;

        for (int q = 0; q < dokiModel.matLen.length; q++) {
            if (dokiModel.matLen[q] != 0) {
                Identifier identifier = dokiModel.texture(q);
                if (identifier != null) {
                    RenderType renderType = RenderTypes.entityCutout(identifier);
                    if (bl1) {
                        renderType = ThroughWalls.convert(renderType);
                    }

                    VertexConsumer vertexConsumer =
                            ShaderEspRenderer.emoteWrap(
                                    bufferSource.getBuffer(renderType), identifier);
                    int r = dokiModel.matStart[q];

                    for (int s = r + dokiModel.matLen[q]; r < s; r++) {
                        int t = dokiModel.triA[r];
                        int u = dokiModel.triB[r];
                        int v = dokiModel.triC[r];

                        for (int w = 0; w < 4; w++) {
                            int x = w == 0 ? t : (w == 1 ? u : v);
                            int y = x * 3;
                            float z = n[y] * h;
                            float ba = n[y + 1] * h;
                            float bb = n[y + 2] * h;
                            float bc = l * z + k * bb;
                            float bd = -k * z + l * bb;
                            float be = 0.0F;
                            float bf = 1.0F;
                            float bg = 0.0F;
                            if (bl) {
                                float bh = o[y];
                                float bi = o[y + 2];
                                be = l * bh + k * bi;
                                bf = o[y + 1];
                                bg = -k * bh + l * bi;
                            }

                            vertexConsumer
                                    .addVertex(
                                            pose,
                                            (float) (d + bc),
                                            (float) (e + ba),
                                            (float) (f + bd))
                                    .setColor(-1)
                                    .setUv(p[x * 2], p[x * 2 + 1])
                                    .setOverlay(OverlayTexture.NO_OVERLAY)
                                    .setLight(15728880)
                                    .setNormal(pose, be, bf, bg);
                        }
                    }

                    bufferSource.endBatch(renderType);
                }
            }
        }
    }

    public static void hand(
            DokiModel dokiModel, float[] f, float g, double d, boolean bl, double[] e) {
        pose(dokiModel, f);
        int i = bl ? 2 : 3;
        System.arraycopy(R, i * 9, A, 0, 9);
        System.arraycopy(dokiModel.tilt, i * 9, B, 0, 9);
        float[] h = dokiModel.joints;
        float[] j = dokiModel.grip;
        ImportedModelRenderer.point(
                A,
                h,
                i,
                j[i * 3] - h[i * 3],
                j[i * 3 + 1] - h[i * 3 + 1],
                j[i * 3 + 2] - h[i * 3 + 2],
                P3);
        P3[1] = P3[1] - drop;
        mul(A, B, A, 0);
        ImportedModelRenderer.place(A, P3, g, d, 0.0, e);
    }

    public static void frames(
            DokiModel dokiModel,
            EmoteModels.Shape shape,
            float[] f,
            float g,
            double d,
            double[] e,
            double[] h,
            double[] i) {
        pose(dokiModel, f);
        System.arraycopy(R, 0, A, 0, 9);
        ImportedModelRenderer.point(
                A, dokiModel.joints, 0, shape.crown[0], shape.crown[1], shape.crown[2], P3);
        P3[1] = P3[1] - drop;
        ImportedModelRenderer.place(A, P3, g, d, 0.0, e);
        float[] j = ImportedModelRenderer.STILL;

        for (int k = 0; k < 3; k++) {
            P3[k] = shape.root[k] + shape.back[k];
        }

        P3[1] = P3[1] - drop;
        ImportedModelRenderer.place(j, P3, g, d, 0.0, h);

        for (int l = 0; l < 3; l++) {
            P3[l] = shape.root[l] + shape.nape[l];
        }

        P3[1] = P3[1] - drop;
        ImportedModelRenderer.place(j, P3, g, d, 0.0, i);
    }
}
