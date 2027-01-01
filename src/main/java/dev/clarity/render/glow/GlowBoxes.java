package dev.clarity.render.glow;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class GlowBoxes {
    private static final int MAX_BOXES = 2048;
    private static final int FLOATS_PER_VERT = 7;
    private static final float[] verts = new float[516096];
    private static int vertsDepth = 0;
    private static int vertsFree = 0;
    private static final float[] freeVerts = new float[516096];
    private static float minX;
    private static float minY;
    private static float maxX;
    private static float maxY;
    private static boolean anyOnScreen;
    private static Shader maskShader;
    private static Shader downShader;
    private static Shader blurShader;
    private static Shader compShader;
    private static boolean initDone;
    private static boolean initFailed;
    private static int vao;
    private static int vbo;
    private static int samplerLinear;
    private static FloatBuffer upload;
    private static final int[] maskTex = new int[] {0};
    private static final int[] maskFbo = new int[] {0};
    private static int maskW;
    private static int maskH;
    private static final int[] gTex = new int[2];
    private static final int[] gFbo = new int[2];
    private static int gW;
    private static int gH;
    private static final Matrix4f vp = new Matrix4f();
    private static final Vector4f tmp = new Vector4f();
    private static final float[] mat = new float[16];
    private static final float[][] CORNERS = new float[8][3];
    private static final int[][] FACE_TRIS;
    private static int checkedDepthTex;
    private static int checkedMaskFbo;
    private static int checkedW;
    private static int checkedH;
    private static boolean checkedDepthOk;
    private static final float[] BODY;

    private GlowBoxes() {}

    public static void begin() {
        vertsDepth = 0;
        vertsFree = 0;
        minY = Float.MAX_VALUE;
        minX = Float.MAX_VALUE;
        maxY = -Float.MAX_VALUE;
        maxX = -Float.MAX_VALUE;
        anyOnScreen = false;
        if (!SkyShaderRenderer.levelViewProjection(vp)) {
            vp.identity();
        }
    }

    public static void box(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j,
            float k,
            boolean bl) {
        float l = (float) (g - d) * 0.5F;
        float m = (float) (h - e) * 0.5F;
        float n = (float) (i - f) * 0.5F;
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        obb(
                (float) ((d + g) * 0.5 - vec3.x),
                (float) ((e + h) * 0.5 - vec3.y),
                (float) ((f + i) * 0.5 - vec3.z),
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                1.0F,
                l,
                m,
                n,
                j,
                k,
                bl);
    }

    public static void obb(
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
            int u,
            float v,
            boolean bl) {
        if (!(v <= 0.002F)) {
            float[] w = bl ? freeVerts : verts;
            int x = bl ? vertsFree : vertsDepth;
            if (x + 252 <= w.length) {
                float y = (u >> 16 & 0xFF) / 255.0F;
                float z = (u >> 8 & 0xFF) / 255.0F;
                float ba = (u & 0xFF) / 255.0F;
                float bb = Math.min(1.0F, v);
                float[][] bc = CORNERS;

                for (int bd = 0; bd < 8; bd++) {
                    float be = (bd & 1) != 0 ? r : -r;
                    float bf = (bd & 2) != 0 ? s : -s;
                    float bg = (bd & 4) != 0 ? t : -t;
                    bc[bd][0] = f + i * be + l * bf + o * bg;
                    bc[bd][1] = g + j * be + m * bf + p * bg;
                    bc[bd][2] = h + k * be + n * bf + q * bg;
                    grow(bc[bd][0], bc[bd][1], bc[bd][2]);
                }

                int bj = x;

                for (int[] bh : FACE_TRIS) {
                    for (int bi : bh) {
                        w[bj++] = bc[bi][0];
                        w[bj++] = bc[bi][1];
                        w[bj++] = bc[bi][2];
                        w[bj++] = y;
                        w[bj++] = z;
                        w[bj++] = ba;
                        w[bj++] = bb;
                    }
                }

                if (bl) {
                    vertsFree = bj;
                } else {
                    vertsDepth = bj;
                }
            }
        }
    }

    private static void grow(float f, float g, float h) {
        tmp.set(f, g, h, 1.0F);
        vp.transform(tmp);
        if (tmp.w > 0.05F) {
            float i = tmp.x / tmp.w;
            float j = tmp.y / tmp.w;
            minX = Math.min(minX, i);
            maxX = Math.max(maxX, i);
            minY = Math.min(minY, j);
            maxY = Math.max(maxY, j);
        } else {
            minY = -1.0F;
            minX = -1.0F;
            maxY = 1.0F;
            maxX = 1.0F;
        }

        anyOnScreen = true;
    }

    static void tri(float[] f, int i, int j, int k, int l, float g) {
        if (!(g <= 0.002F) && vertsFree + 21 <= freeVerts.length) {
            float h = (l >> 16 & 0xFF) / 255.0F;
            float m = (l >> 8 & 0xFF) / 255.0F;
            float n = (l & 0xFF) / 255.0F;
            float o = Math.min(1.0F, g);
            int p = vertsFree;

            for (int q = 0; q < 3; q++) {
                int r = (q == 0 ? i : (q == 1 ? j : k)) * 3;
                grow(f[r], f[r + 1], f[r + 2]);
                freeVerts[p++] = f[r];
                freeVerts[p++] = f[r + 1];
                freeVerts[p++] = f[r + 2];
                freeVerts[p++] = h;
                freeVerts[p++] = m;
                freeVerts[p++] = n;
                freeVerts[p++] = o;
            }

            vertsFree = p;
        }
    }

    public static void body(
            Entity entity, double d, double e, double f, float g, int i, float h, boolean bl) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        byte b = 15;
        if (entity instanceof Player && PoseCapture.body(entity, BODY)) {
            for (int ba = 0; ba < 6; ba++) {
                int k = ba * b;
                obb(
                        (float) (BODY[k] + d - vec3.x),
                        (float) (BODY[k + 1] + e - vec3.y),
                        (float) (BODY[k + 2] + f - vec3.z),
                        BODY[k + 3],
                        BODY[k + 4],
                        BODY[k + 5],
                        BODY[k + 6],
                        BODY[k + 7],
                        BODY[k + 8],
                        BODY[k + 9],
                        BODY[k + 10],
                        BODY[k + 11],
                        BODY[k + 12] + 0.01F,
                        BODY[k + 13] + 0.01F,
                        BODY[k + 14] + 0.01F,
                        i,
                        h,
                        bl);
            }
        } else {
            double j = Mth.lerp(g, entity.xo, entity.getX()) + d;
            double l = Mth.lerp(g, entity.yo, entity.getY()) + e;
            double m = Mth.lerp(g, entity.zo, entity.getZ()) + f;
            float n = entity.getBbWidth();
            float o = entity.getBbHeight();
            if (entity instanceof LivingEntity && !(o < 1.2F) && !(n > 1.0F)) {
                float p =
                        entity instanceof LivingEntity livingEntity
                                ? livingEntity.yBodyRot
                                : entity.getYRot();
                double bb = Math.toRadians(p);
                float q = (float) (-Math.sin(bb));
                float r = (float) Math.cos(bb);
                float s = -r;
                float t = q;
                float u = o / 1.8F;
                float[][] v =
                        new float[][] {
                            {-0.125F, 0.375F, 0.125F, 0.375F, 0.125F},
                            {0.125F, 0.375F, 0.125F, 0.375F, 0.125F},
                            {0.0F, 1.125F, 0.25F, 0.375F, 0.125F},
                            {-0.375F, 1.125F, 0.125F, 0.375F, 0.125F},
                            {0.375F, 1.125F, 0.125F, 0.375F, 0.125F},
                            {0.0F, 1.75F, 0.25F, 0.25F, 0.25F}
                        };

                for (float[] w : v) {
                    float x = (float) (j - vec3.x) + s * w[0] * u;
                    float y = (float) (l - vec3.y) + w[1] * u;
                    float z = (float) (m - vec3.z) + t * w[0] * u;
                    obb(
                            x,
                            y,
                            z,
                            s,
                            0.0F,
                            t,
                            0.0F,
                            1.0F,
                            0.0F,
                            q,
                            0.0F,
                            r,
                            w[2] * u + 0.01F,
                            w[3] * u + 0.01F,
                            w[4] * u + 0.01F,
                            i,
                            h,
                            bl);
                }
            } else {
                box(j - n / 2.0F, l, m - n / 2.0F, j + n / 2.0F, l + o, m + n / 2.0F, i, h, bl);
            }
        }
    }

    public static void drawBoxes(List<AABB> list, int i, float f, boolean bl) {
        if (list != null && !list.isEmpty()) {
            begin();

            for (AABB aABB : (Iterable<AABB>) list) {
                box(
                        aABB.minX - 0.004,
                        aABB.minY - 0.004,
                        aABB.minZ - 0.004,
                        aABB.maxX + 0.004,
                        aABB.maxY + 0.004,
                        aABB.maxZ + 0.004,
                        i & 16777215,
                        f,
                        bl);
            }

            draw(new GlowBoxes.Style(12.0F, 1.1F, 0.16F, true));
        }
    }

    public static boolean isEmpty() {
        return vertsDepth == 0 && vertsFree == 0;
    }

    public static void draw(GlowBoxes.Style style) {
        if (!isEmpty() && anyOnScreen) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                if (SkyShaderRenderer.levelViewProjection(vp)) {
                    try {
                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                            if (!init()) {
                                return;
                            }

                            int i = renderTarget.width;
                            int j = renderTarget.height;
                            float f = Math.max(0.5F, j / 1080.0F);
                            float g = Math.max(0.75F, style.radius() * f / 1.6F);
                            int k = g <= 6.0F ? 2 : 4;
                            if (ensureMask(i, j) && ensureGlow(i / k, j / k)) {
                                float h = g * 4.0F + 12.0F * f;
                                int l =
                                        (int)
                                                Math.floor(
                                                        (Math.max(-1.0F, minX) * 0.5F + 0.5F) * i
                                                                - h);
                                int m =
                                        (int)
                                                Math.floor(
                                                        (Math.max(-1.0F, minY) * 0.5F + 0.5F) * j
                                                                - h);
                                int n =
                                        (int)
                                                Math.ceil(
                                                        (Math.min(1.0F, maxX) * 0.5F + 0.5F) * i
                                                                + h);
                                int o =
                                        (int)
                                                Math.ceil(
                                                        (Math.min(1.0F, maxY) * 0.5F + 0.5F) * j
                                                                + h);
                                l = Math.max(0, l);
                                m = Math.max(0, m);
                                n = Math.min(i, n);
                                o = Math.min(j, o);
                                if (n <= l || o <= m) {
                                    return;
                                }

                                GL11.glDisable(3089);
                                GL11.glDisable(2960);
                                GL11.glDisable(2884);
                                GL11.glColorMask(true, true, true, true);
                                GL11.glDepthMask(false);
                                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                GL30.glBindFramebuffer(36160, maskFbo[0]);
                                int p = RawFramebufferUtil.getDepthTextureId(renderTarget);
                                GL30.glFramebufferTexture2D(36160, 36096, 3553, p, 0);
                                if (p != 0
                                        && (p != checkedDepthTex
                                                || maskFbo[0] != checkedMaskFbo
                                                || i != checkedW
                                                || j != checkedH)) {
                                    checkedDepthOk = GL30.glCheckFramebufferStatus(36160) == 36053;
                                    checkedDepthTex = p;
                                    checkedMaskFbo = maskFbo[0];
                                    checkedW = i;
                                    checkedH = j;
                                }

                                boolean bl = p != 0 && checkedDepthOk;
                                if (!bl) {
                                    GL30.glFramebufferTexture2D(36160, 36096, 3553, 0, 0);
                                }

                                GL11.glDrawBuffer(36064);
                                GL11.glViewport(0, 0, i, j);
                                GL11.glClear(16384);
                                GL11.glEnable(3042);
                                GL14.glBlendEquation(32776);
                                maskShader.bind();
                                vp.get(mat);
                                maskShader.setUniformMatrix4f("uViewProj", mat);
                                GL30.glBindVertexArray(vao);
                                GL15.glBindBuffer(34962, vbo);
                                if (vertsDepth > 0) {
                                    if (bl) {
                                        GL11.glEnable(2929);
                                        GL11.glDepthFunc(518);
                                    } else {
                                        GL11.glDisable(2929);
                                    }

                                    drawVerts(verts, vertsDepth);
                                }

                                if (vertsFree > 0) {
                                    GL11.glDisable(2929);
                                    drawVerts(freeVerts, vertsFree);
                                }

                                maskShader.unbind();
                                GL30.glBindVertexArray(0);
                                GL14.glBlendEquation(32774);
                                GL11.glDisable(3042);
                                GL11.glDisable(2929);
                                GL30.glFramebufferTexture2D(36160, 36096, 3553, 0, 0);

                                for (int q = 0; q < 2; q++) {
                                    target(gFbo[q], gW, gH);
                                    GL11.glClear(16384);
                                }

                                GL11.glEnable(3089);
                                GL11.glScissor(l / k, m / k, (n - l) / k + 2, (o - m) / k + 2);
                                target(gFbo[0], gW, gH);
                                bind(0, maskTex[0]);
                                downShader.bind();
                                downShader.setUniform1i("Mask", 0);
                                downShader.setUniform3f("uSkip", -9.0F, -9.0F, -9.0F);
                                downShader.setUniform2f("srcTexel", 1.0F / i, 1.0F / j);
                                downShader.setUniform1f("spread", k == 2 ? 0.5F : 1.0F);
                                ShaderHelper.drawFullScreenQuad();
                                downShader.unbind();
                                float r = Math.min(g / k, 16.0F);
                                blurShader.bind();
                                blurShader.setUniform1i("Source", 2);
                                blurShader.setUniform1f("sigma", r);
                                target(gFbo[1], gW, gH);
                                bind(2, gTex[0]);
                                blurShader.setUniform2f("direction", 1.0F / gW, 0.0F);
                                ShaderHelper.drawFullScreenQuad();
                                target(gFbo[0], gW, gH);
                                bind(2, gTex[1]);
                                blurShader.setUniform2f("direction", 0.0F, 1.0F / gH);
                                ShaderHelper.drawFullScreenQuad();
                                blurShader.unbind();
                                if (!StreamProofOverlay.bindWorldLayer(renderTarget)
                                        && !RawFramebufferUtil.bindDirect(renderTarget)) {
                                    return;
                                }

                                GL11.glViewport(0, 0, i, j);
                                GL11.glScissor(l, m, n - l, o - m);
                                GL11.glEnable(3042);
                                GL14.glBlendFuncSeparate(1, 771, 1, 771);
                                GL14.glBlendEquation(32774);
                                bind(0, maskTex[0]);
                                bind(2, gTex[0]);
                                compShader.bind();
                                compShader.setUniform1i("Mask", 0);
                                compShader.setUniform1i("Glow", 2);
                                compShader.setUniform2f("texel", 1.0F / i, 1.0F / j);
                                compShader.setUniform1f("pxScale", f);
                                compShader.setUniform1f("intensity", style.intensity());
                                compShader.setUniform1f("fill", style.fill());
                                compShader.setUniform1f("outline", style.outline() ? 1.0F : 0.0F);
                                ShaderHelper.drawFullScreenQuad();
                                compShader.unbind();
                                GL11.glDisable(3089);
                                GL33.glBindSampler(0, 0);
                                GL33.glBindSampler(2, 0);
                                return;
                            }
                        }
                    } catch (Throwable throwable1) {
                        if (!initFailed) {
                            Clarity.LOGGER.warn("[Clarity] glow boxes failed", throwable1);
                        }

                        initFailed = true;
                    }
                }
            }
        }
    }

    private static void drawVerts(float[] f, int i) {
        if (upload == null || upload.capacity() < i) {
            if (upload != null) {
                MemoryUtil.memFree(upload);
            }

            upload = MemoryUtil.memAllocFloat(Math.max(i, 4032));
        }

        upload.clear();
        upload.put(f, 0, i).flip();
        GL15.glBufferData(34962, upload, 35040);
        GL11.glDrawArrays(4, 0, i / 7);
    }

    private static boolean init() {
        if (initDone) {
            return true;
        }

        if (initFailed) {
            return false;
        }

        try {
            maskShader = new Shader("glow", "glow_mask");
            compShader = new Shader("glow", "glow_comp");
            downShader = new Shader("esp", "esp_down");
            blurShader = new Shader("hand", "fx_blur");
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(34962, vbo);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 28, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 4, 5126, false, 28, 12L);
            GL30.glBindVertexArray(0);
            samplerLinear = GL33.glGenSamplers();
            GL33.glSamplerParameteri(samplerLinear, 10241, 9729);
            GL33.glSamplerParameteri(samplerLinear, 10240, 9729);
            GL33.glSamplerParameteri(samplerLinear, 10242, 33071);
            GL33.glSamplerParameteri(samplerLinear, 10243, 33071);
            initDone = true;
        } catch (Throwable throwable) {
            initFailed = true;
            Clarity.LOGGER.warn("[Clarity] glow boxes shaders failed", throwable);
        }

        return initDone;
    }

    private static boolean ensureMask(int i, int j) {
        if (maskFbo[0] != 0 && maskW == i && maskH == j) {
            return true;
        }

        if (!makeTarget(maskTex, maskFbo, 0, i, j, false)) {
            return false;
        }

        maskW = i;
        maskH = j;
        return true;
    }

    private static boolean ensureGlow(int i, int j) {
        i = Math.max(1, i);
        j = Math.max(1, j);
        if (gFbo[0] != 0 && gW == i && gH == j) {
            return true;
        } else if (makeTarget(gTex, gFbo, 0, i, j, true) && makeTarget(gTex, gFbo, 1, i, j, true)) {
            gW = i;
            gH = j;
            return true;
        } else {
            return false;
        }
    }

    private static boolean makeTarget(int[] i, int[] j, int k, int l, int m, boolean bl) {
        if (i[k] == 0) {
            i[k] = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        GL11.glBindTexture(3553, i[k]);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        GL11.glTexParameteri(3553, 33085, 0);
        int n = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        if (bl) {
            GL11.glTexImage2D(3553, 0, 34842, l, m, 0, 6408, 5126, (FloatBuffer) null);
        } else {
            GL11.glTexImage2D(3553, 0, 32856, l, m, 0, 6408, 5121, (ByteBuffer) null);
        }

        GL15.glBindBuffer(35052, n);
        if (j[k] == 0) {
            j[k] = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, j[k]);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i[k], 0);
        return GL30.glCheckFramebufferStatus(36160) == 36053;
    }

    private static void target(int i, int j, int k) {
        GL30.glBindFramebuffer(36160, i);
        GL11.glDrawBuffer(36064);
        GL11.glViewport(0, 0, j, k);
    }

    private static void bind(int i, int j) {
        GL13.glActiveTexture(33984 + i);
        GL11.glBindTexture(3553, j);
        GL33.glBindSampler(i, samplerLinear);
        GL13.glActiveTexture(33984);
    }

    static {
        int[][] i =
                new int[][] {
                    {0, 2, 3, 1},
                    {4, 5, 7, 6},
                    {0, 1, 5, 4},
                    {2, 6, 7, 3},
                    {0, 4, 6, 2},
                    {1, 3, 7, 5}
                };
        FACE_TRIS = new int[i.length][];

        for (int j = 0; j < i.length; j++) {
            int[] k = i[j];
            FACE_TRIS[j] = new int[] {k[0], k[1], k[2], k[0], k[2], k[3]};
        }

        checkedDepthTex = 0;
        checkedMaskFbo = 0;
        checkedW = 0;
        checkedH = 0;
        checkedDepthOk = false;
        BODY = new float[90];
    }

    public record Style(float radius, float intensity, float fill, boolean outline) {}
}
