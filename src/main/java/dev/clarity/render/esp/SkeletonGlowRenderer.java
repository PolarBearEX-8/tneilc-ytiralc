package dev.clarity.render.esp;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Tesselator;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.RawShaderDrawUtil;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class SkeletonGlowRenderer {
    private static Shader maskShader;
    private static Shader blurShader;
    private static Shader compShader;
    private static boolean initDone = false;
    private static boolean initFailed = false;
    private static final SkeletonGlowRenderer.Target mask = new SkeletonGlowRenderer.Target();
    private static final SkeletonGlowRenderer.Target ga = new SkeletonGlowRenderer.Target();
    private static final SkeletonGlowRenderer.Target gb = new SkeletonGlowRenderer.Target();
    private static final Matrix4f proj = new Matrix4f();
    private static final Matrix4f vp = new Matrix4f();
    private static final Vector4f va = new Vector4f();
    private static final Vector4f vb = new Vector4f();
    private static final float NEAR_W = 0.05F;
    private static float[] quadPos = new float[3072];
    private static int[] quadCol = new int[256];
    private static float maskMinX;
    private static float maskMinY;
    private static float maskMaxX;
    private static float maskMaxY;
    private static boolean maskBoxValid = false;
    private static final int[] box = new int[4];
    private static int checkedDepthId = 0;
    private static int checkedFbo = 0;
    private static int checkedW = 0;
    private static int checkedH = 0;
    private static boolean checkedDepthOk = false;

    private SkeletonGlowRenderer() {}

    private static void scissor(int i) {
        GlStateManager._enableScissorTest();
        int j = box[0] / i;
        int k = box[1] / i;
        int l = (box[2] + i - 1) / i;
        int m = (box[3] + i - 1) / i;
        GlStateManager._scissorBox(j, k, Math.max(1, l - j), Math.max(1, m - k));
    }

    public static void render(
            PoseStack poseStack,
            double[] d,
            int[] i,
            int j,
            boolean bl,
            float f,
            float g,
            float h,
            int k) {
        if (j > 0 && !(h <= 0.0F)) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                if (ensureInit()) {
                    if (SkyShaderRenderer.levelProjection(proj)) {
                        proj.mul(poseStack.last().pose(), vp);
                        int l = renderTarget.width;
                        int m = renderTarget.height;
                        float n = m / 1080.0F;
                        float o = Math.max(1.5F, f * 1.25F) * n;

                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                            GlStateManager._activeTexture(33984);
                            int p = GL11.glGetInteger(35097);
                            GL33.glBindSampler(0, 0);

                            try {
                                if (ensure(mask, l, m)
                                        && ensure(ga, l / 2, m / 2)
                                        && ensure(gb, l / 2, m / 2)) {
                                    boolean bl1 = false;
                                    GL30.glBindFramebuffer(36160, mask.fbo);
                                    if (!bl) {
                                        int q = RawFramebufferUtil.getDepthTextureId(renderTarget);
                                        if (q != 0) {
                                            GL30.glFramebufferTexture2D(36160, 36096, 3553, q, 0);
                                            if (q != checkedDepthId
                                                    || mask.fbo != checkedFbo
                                                    || l != checkedW
                                                    || m != checkedH) {
                                                checkedDepthOk =
                                                        GL30.glCheckFramebufferStatus(36160)
                                                                == 36053;
                                                checkedDepthId = q;
                                                checkedFbo = mask.fbo;
                                                checkedW = l;
                                                checkedH = m;
                                            }

                                            bl1 = checkedDepthOk;
                                            if (!bl1) {
                                                GL30.glFramebufferTexture2D(
                                                        36160, 36096, 3553, 0, 0);
                                            }
                                        }
                                    }

                                    GL11.glDrawBuffer(36064);
                                    GlStateManager._viewport(0, 0, l, m);
                                    GlStateManager._disableScissorTest();
                                    GlStateManager._disableCull();
                                    GL11.glColorMask(true, true, true, true);
                                    GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                    GL11.glClear(16384);
                                    if (bl1) {
                                        GlStateManager._enableDepthTest();
                                        GL11.glDepthFunc(518);
                                        GL11.glDepthMask(false);
                                    } else {
                                        GlStateManager._disableDepthTest();
                                    }

                                    GlStateManager._enableBlend();
                                    GlStateManager._blendFuncSeparate(1, 1, 1, 1);
                                    GL14.glBlendEquation(32776);
                                    boolean bl3 = buildAndDrawMask(d, i, j, l, m, o, k);
                                    GL14.glBlendEquation(32774);
                                    GlStateManager._disableDepthTest();
                                    if (bl1) {
                                        GL30.glFramebufferTexture2D(36160, 36096, 3553, 0, 0);
                                    }

                                    if (!bl3) {
                                        return;
                                    }

                                    GlStateManager._disableBlend();
                                    GL30.glBindFramebuffer(36008, mask.fbo);
                                    GL30.glBindFramebuffer(36009, ga.fbo);
                                    GL30.glBlitFramebuffer(
                                            0, 0, mask.w, mask.h, 0, 0, ga.w, ga.h, 16384, 9729);
                                    float r = Math.min(16.0F, Math.max(0.6F, g * n / 2.0F));
                                    boolean bl2 = false;
                                    if (maskBoxValid) {
                                        float s =
                                                2.0F * ((float) Math.ceil(r * 3.0F) + 4.0F) + 6.0F;
                                        int t =
                                                Math.max(
                                                        0,
                                                        (int)
                                                                Math.floor(
                                                                        (maskMinX * 0.5F + 0.5F) * l
                                                                                - s));
                                        int u =
                                                Math.max(
                                                        0,
                                                        (int)
                                                                Math.floor(
                                                                        (maskMinY * 0.5F + 0.5F) * m
                                                                                - s));
                                        int v =
                                                Math.min(
                                                        l,
                                                        (int)
                                                                Math.ceil(
                                                                        (maskMaxX * 0.5F + 0.5F) * l
                                                                                + s));
                                        int w =
                                                Math.min(
                                                        m,
                                                        (int)
                                                                Math.ceil(
                                                                        (maskMaxY * 0.5F + 0.5F) * m
                                                                                + s));
                                        if (v <= t || w <= u) {
                                            return;
                                        }

                                        if ((long) (v - t) * (w - u) < (long) l * m * 8L / 10L) {
                                            bl2 = true;
                                            box[0] = t;
                                            box[1] = u;
                                            box[2] = v;
                                            box[3] = w;
                                            target(gb);
                                            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                            GL11.glClear(16384);
                                            scissor(2);
                                        }
                                    }

                                    blurShader.bind();
                                    blurShader.setUniform1i("Source", 0);
                                    blurShader.setUniform1f("sigma", r);
                                    target(gb);
                                    bind(ga.tex);
                                    blurShader.setUniform2f("direction", 1.0F / ga.w, 0.0F);
                                    ShaderHelper.drawFullScreenQuad();
                                    target(ga);
                                    bind(gb.tex);
                                    blurShader.setUniform2f("direction", 0.0F, 1.0F / gb.h);
                                    ShaderHelper.drawFullScreenQuad();
                                    blurShader.unbind();
                                    if (!RawFramebufferUtil.bindDirect(renderTarget)) {
                                        return;
                                    }

                                    if (bl2) {
                                        scissor(1);
                                    }

                                    GlStateManager._disableDepthTest();
                                    GlStateManager._enableBlend();
                                    GlStateManager._blendFuncSeparate(1, 771, 1, 771);
                                    GL14.glBlendEquation(32774);
                                    bind(ga.tex);
                                    compShader.bind();
                                    compShader.setUniform1i("Glow", 0);
                                    compShader.setUniform1f("intensity", h);
                                    compShader.setUniform1i("useOverride", k >= 0 ? 1 : 0);
                                    if (k >= 0) {
                                        compShader.setUniform3f(
                                                "overrideColor",
                                                (k >> 16 & 0xFF) / 255.0F,
                                                (k >> 8 & 0xFF) / 255.0F,
                                                (k & 0xFF) / 255.0F);
                                    }

                                    ShaderHelper.drawFullScreenQuad();
                                    compShader.unbind();
                                    return;
                                }
                            } finally {
                                GL33.glBindSampler(0, p);
                                GlStateManager._activeTexture(33984);
                            }
                        } catch (Throwable throwable) {
                        }
                    }
                }
            }
        }
    }

    private static boolean buildAndDrawMask(
            double[] d, int[] i, int j, int k, int l, float f, int m) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        if (quadPos.length < j * 12) {
            quadPos = new float[j * 12];
            quadCol = new int[j];
        }

        int n = 0;
        float g = Float.POSITIVE_INFINITY;
        float h = Float.POSITIVE_INFINITY;
        float o = Float.NEGATIVE_INFINITY;
        float p = Float.NEGATIVE_INFINITY;

        for (int q = 0; q < j; q++) {
            int r = q * 6;
            va.set(
                    (float) (d[r] - vec3.x),
                    (float) (d[r + 1] - vec3.y),
                    (float) (d[r + 2] - vec3.z),
                    1.0F);
            vb.set(
                    (float) (d[r + 3] - vec3.x),
                    (float) (d[r + 4] - vec3.y),
                    (float) (d[r + 5] - vec3.z),
                    1.0F);
            vp.transform(va);
            vp.transform(vb);
            boolean bl = va.w > 0.05F;
            boolean bl1 = vb.w > 0.05F;
            if (bl || bl1) {
                if (!bl || !bl1) {
                    float s = (0.05F - va.w) / (vb.w - va.w);
                    Vector4f vector4f = bl ? vb : va;
                    vector4f.set(
                            va.x + (vb.x - va.x) * s,
                            va.y + (vb.y - va.y) * s,
                            va.z + (vb.z - va.z) * s,
                            0.05F);
                }

                float bs = va.x / va.w;
                float bu = va.y / va.w;
                float t = va.z / va.w;
                float u = vb.x / vb.w;
                float v = vb.y / vb.w;
                float w = vb.z / vb.w;
                float x = (u - bs) * k * 0.5F;
                float y = (v - bu) * l * 0.5F;
                float z = (float) Math.sqrt(x * x + y * y);
                float ba;
                float bb;
                if (z < 0.001F) {
                    ba = 1.0F;
                    bb = 0.0F;
                } else {
                    ba = x / z;
                    bb = y / z;
                }

                float bc = -bb * f * 2.0F / k;
                float bd = ba * f * 2.0F / l;
                float be = ba * f * 2.0F / k;
                float bf = bb * f * 2.0F / l;
                int bg = i[q];
                int bh = 0xFF000000 | (m >= 0 ? m : bg & 16777215);
                float bi = (bg >>> 24 & 0xFF) / 255.0F;
                if (bi < 0.999F) {
                    int bj = Math.round((bh >> 16 & 0xFF) * bi);
                    int bk = Math.round((bh >> 8 & 0xFF) * bi);
                    int bm = Math.round((bh & 0xFF) * bi);
                    bh = Math.round(bi * 255.0F) << 24 | bj << 16 | bk << 8 | bm;
                }

                float[] bv = quadPos;
                int bw = n * 12;
                bv[bw] = bs - be + bc;
                bv[bw + 1] = bu - bf + bd;
                bv[bw + 2] = t;
                bv[bw + 3] = bs - be - bc;
                bv[bw + 4] = bu - bf - bd;
                bv[bw + 5] = t;
                bv[bw + 6] = u + be - bc;
                bv[bw + 7] = v + bf - bd;
                bv[bw + 8] = w;
                bv[bw + 9] = u + be + bc;
                bv[bw + 10] = v + bf + bd;
                bv[bw + 11] = w;
                quadCol[n] = bh;
                n++;

                for (int bx = 0; bx < 4; bx++) {
                    float bn = bv[bw + bx * 3];
                    float bo = bv[bw + bx * 3 + 1];
                    if (bn < g) {
                        g = bn;
                    }

                    if (bn > o) {
                        o = bn;
                    }

                    if (bo < h) {
                        h = bo;
                    }

                    if (bo > p) {
                        p = bo;
                    }
                }
            }
        }

        maskMinX = g;
        maskMinY = h;
        maskMaxX = o;
        maskMaxY = p;
        maskBoxValid =
                n > 0
                        && Float.isFinite(g)
                        && Float.isFinite(h)
                        && Float.isFinite(o)
                        && Float.isFinite(p);
        if (n == 0) {
            return false;
        }

        BufferBuilder bufferBuilder =
                Tesselator.getInstance()
                        .begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int bp = 0; bp < n; bp++) {
            int bq = bp * 12;
            int br = quadCol[bp];

            for (int bt = 0; bt < 4; bt++) {
                bufferBuilder
                        .addVertex(
                                quadPos[bq + bt * 3],
                                quadPos[bq + bt * 3 + 1],
                                quadPos[bq + bt * 3 + 2])
                        .setColor(br);
            }
        }

        maskShader.bind();
        RawShaderDrawUtil.draw(bufferBuilder.buildOrThrow(), DefaultVertexFormat.POSITION_COLOR);
        maskShader.unbind();
        return true;
    }

    private static boolean ensureInit() {
        if (initDone) {
            return true;
        }

        if (initFailed) {
            return false;
        }

        try {
            maskShader = new Shader("esp", "skeleton_mask");
            blurShader = new Shader("hand", "fx_blur");
            compShader = new Shader("esp", "skeleton_glow");
            initDone = true;
        } catch (Exception exception) {
            initFailed = true;
        }

        return initDone;
    }

    private static void target(SkeletonGlowRenderer.Target target) {
        GL30.glBindFramebuffer(36160, target.fbo);
        GL11.glDrawBuffer(36064);
        GlStateManager._viewport(0, 0, target.w, target.h);
    }

    private static void bind(int i) {
        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(i);
    }

    private static boolean ensure(SkeletonGlowRenderer.Target target, int i, int j) {
        i = Math.max(1, i);
        j = Math.max(1, j);
        if (target.fbo != 0 && target.w == i && target.h == j) {
            return true;
        }

        if (target.tex == 0) {
            target.tex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        int k = GL11.glGetInteger(32873);
        GlStateManager._bindTexture(target.tex);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        GL11.glTexParameteri(3553, 33085, 0);
        int l = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, l);
        GlStateManager._bindTexture(k);
        if (target.fbo == 0) {
            target.fbo = GL30.glGenFramebuffers();
        }

        int m = GL11.glGetInteger(36006);
        GL30.glBindFramebuffer(36160, target.fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, target.tex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        GL30.glBindFramebuffer(36160, m);
        target.w = bl ? i : 0;
        target.h = bl ? j : 0;
        return bl;
    }

    private static final class Target {
        int tex;
        int fbo;
        int w;
        int h;
    }
}
