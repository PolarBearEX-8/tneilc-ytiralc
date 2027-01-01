package dev.clarity.render.fog;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import dev.clarity.Unload;
import dev.clarity.modules.visual.Fog;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.util.ClResource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class ShaderFogRenderer {
    private static int mainProgram = 0;
    private static int cosProgram = 0;
    private static int brightProgram = 0;
    private static boolean failed = false;
    private static int errors = 0;
    private static int vao = 0;
    private static int vbo = 0;
    private static int samplerLinear = 0;
    private static int samplerNearest = 0;
    private static int samplerMip = 0;
    private static int copyTex = 0;
    private static int copyFbo = 0;
    private static int readFbo = 0;
    private static int mainFbo = 0;
    private static int savedTex = 0;
    private static int texW = 0;
    private static int texH = 0;
    private static int brightTex = 0;
    private static int brightFbo = 0;
    private static int brightW = 0;
    private static int brightH = 0;
    private static int noise3 = 0;
    private static int attachedId = 0;
    private static int attachedW = 0;
    private static int attachedH = 0;
    private static final Map<Integer, Map> locs = new HashMap<>();
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f inv = new Matrix4f();
    private static final float[] m16 = new float[16];
    private static int current = 0;
    private static float fade = 0.0F;
    private static float outdoorsS = 1.0F;
    private static float feetY = Float.NaN;
    private static float dayNow = 1.0F;
    private static long lastNanos = 0L;
    private static final double[][] drift = new double[3][3];
    private static double time = 0.0;
    private static boolean ranThisFrame = false;
    private static float uStart;
    private static float uRange;
    private static float uSigma;
    private static float uMaxA;
    private static float uCamH;
    private static float uFalloff;
    private static float uSkyK;
    private static float uNoiseK;
    private static float uNoiseF;
    private static float uGlowK;
    private static float uGlowCut;
    private static int uSteps;
    private static final float[] uFogCol = new float[3];
    private static final float[] uSunDir = new float[3];
    private static final float[] uSunCol = new float[3];
    private static final float[][] uOff = new float[3][3];
    private static int style = 0;
    private static final Veil veil = new Veil();
    private static final int UNITS = 6;

    private ShaderFogRenderer() {}

    public static void apply(Vector4f vector4f) {
        ranThisFrame = false;
        GothicCosmetics.fog(vector4f);
        if (!failed && !Unload.isUnloaded()) {
            try {
                run(vector4f);
            } catch (Throwable throwable) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        }
    }

    public static float through(float f) {
        if (!ranThisFrame) {
            return 1.0F;
        }

        float g = smooth(0.0F, 1.0F, fade);
        if (style == 0) {
            return 1.0F
                    - g * uMaxA * (1.0F - (float) Math.exp(-uSigma * Math.max(0.0F, f - uStart)));
        }

        float h = Fog.clearRadius();
        return 1.0F - g * Fog.maxOpacity() * smooth(h * 0.85F, h * 1.7F, f);
    }

    public static void afterCosmetics() {
        if (ranThisFrame) {
            ranThisFrame = false;

            try {
                if (StreamProofOverlay.worldLayerActive()) {
                    return;
                }
            } catch (Throwable throwable) {
            }

            try {
                runCosmetics();
            } catch (Throwable throwable1) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        }
    }

    private static void run(Vector4f vector4f) {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            fade = 0.0F;
            lastNanos = 0L;
        } else if (!Fog.active() && fade <= 0.0F) {
            lastNanos = 0L;
            outdoorsS = 1.0F;
            feetY = Float.NaN;
        } else {
            long l = System.nanoTime();
            float f = lastNanos == 0L ? 0.0F : Math.min(0.25F, (float) (l - lastNanos) / 1.0E9F);
            lastNanos = l;
            boolean bl = false;

            try {
                bl = minecraft.level.dimension() != Level.OVERWORLD;
            } catch (Throwable throwable1) {
            }

            String string = "NONE";

            try {
                string = String.valueOf(minecraft.gameRenderer.mainCamera().getFogType());
            } catch (Throwable throwable) {
            }

            boolean bl1 = string.contains("WATER");
            boolean bl2 = !bl1 && !string.contains("NONE") && !string.contains("ATMOSPHERIC");
            boolean bl3 =
                    Fog.active()
                            && !bl2
                            && (!bl1 || Fog.underwater())
                            && (!bl || Fog.otherDimensions());
            fade = bl3 ? Math.min(1.0F, fade + f * 2.5F) : Math.max(0.0F, fade - f * 4.0F);
            if (!bl3 && fade <= 0.0F) {
                outdoorsS = 1.0F;
                feetY = Float.NaN;
            } else {
                RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                    int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                    int j = RawFramebufferUtil.getDepthTextureId(renderTarget);
                    if (i != 0 && j != 0) {
                        if (SkyShaderRenderer.classicViewProjection(vp)) {
                            vp.invert(inv);
                            if (inv.isFinite()) {
                                if (bl3) {
                                    style = Fog.style();
                                }

                                frameState(minecraft, vector4f, f, bl);
                                boolean bl4 = style != 0;
                                if (bl4) {
                                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                                    veil.frame(
                                            vec3,
                                            feetY,
                                            f,
                                            uSunDir,
                                            uSunCol,
                                            bl ? 1.0F : dayNow,
                                            outdoorsS,
                                            smooth(0.0F, 1.0F, fade));
                                }

                                try (RawGlStateCapture rawGlStateCapture =
                                        RawGlStateCapture.capture()) {
                                    if (!ensureResources(renderTarget.width, renderTarget.height)) {
                                        return;
                                    }

                                    if (bl4 && !veil.ready()) {
                                        return;
                                    }

                                    if (i != attachedId
                                            || renderTarget.width != attachedW
                                            || renderTarget.height != attachedH) {
                                        GL30.glBindFramebuffer(36160, readFbo);
                                        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
                                        boolean bl5 = GL30.glCheckFramebufferStatus(36160) == 36053;
                                        GL30.glBindFramebuffer(36160, mainFbo);
                                        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
                                        GL30.glFramebufferTexture2D(
                                                36160, 36065, 3553, savedTex, 0);
                                        bl5 &= GL30.glCheckFramebufferStatus(36160) == 36053;
                                        if (!bl5) {
                                            attachedId = 0;
                                            return;
                                        }

                                        attachedId = i;
                                        attachedW = renderTarget.width;
                                        attachedH = renderTarget.height;
                                    }

                                    GlStateManager._disableScissorTest();
                                    GL30.glBindFramebuffer(36008, readFbo);
                                    GL11.glReadBuffer(36064);
                                    GL30.glBindFramebuffer(36009, copyFbo);
                                    GL11.glDrawBuffer(36064);
                                    GL30.glBlitFramebuffer(
                                            0,
                                            0,
                                            renderTarget.width,
                                            renderTarget.height,
                                            0,
                                            0,
                                            renderTarget.width,
                                            renderTarget.height,
                                            16384,
                                            9728);
                                    int[] k = saveSamplers();

                                    try {
                                        GlStateManager._disableDepthTest();
                                        GlStateManager._depthMask(false);
                                        GlStateManager._disableBlend();
                                        GlStateManager._disableCull();
                                        GL11.glColorMask(true, true, true, true);
                                        GL30.glBindVertexArray(vao);
                                        if (!bl4 && uGlowK > 0.001F) {
                                            GL30.glBindFramebuffer(36160, brightFbo);
                                            GL20.glDrawBuffers(new int[] {36064});
                                            GL11.glViewport(0, 0, brightW, brightH);
                                            bindTex(0, copyTex, samplerLinear);
                                            bindTex(1, j, samplerNearest);
                                            use(brightProgram);
                                            set1i("uScene", 0);
                                            set1i("uDepth", 1);
                                            set2f(
                                                    "uTexel",
                                                    1.0F / renderTarget.width,
                                                    1.0F / renderTarget.height);
                                            set1f("uGlowCut", uGlowCut);
                                            GL11.glDrawArrays(4, 0, 3);
                                            GlStateManager._activeTexture(33986);
                                            GlStateManager._bindTexture(brightTex);
                                            GL30.glGenerateMipmap(3553);
                                        }

                                        GL30.glBindFramebuffer(36160, mainFbo);
                                        GL20.glDrawBuffers(new int[] {36064, 36065});
                                        GL11.glViewport(
                                                0, 0, renderTarget.width, renderTarget.height);
                                        bindTex(0, copyTex, samplerNearest);
                                        bindTex(1, j, samplerNearest);
                                        if (bl4) {
                                            veil.bind(false, noise3, inv, renderTarget);
                                        } else {
                                            bindTex(2, brightTex, samplerMip);
                                            bindTex3D(3, noise3);
                                            use(mainProgram);
                                            uniforms();
                                            set1i("uBright", 2);
                                        }

                                        GL11.glDrawArrays(4, 0, 3);
                                        GL20.glDrawBuffers(new int[] {36064});
                                        GL30.glBindVertexArray(0);
                                        GL20.glUseProgram(0);
                                        ranThisFrame = true;
                                    } finally {
                                        restoreSamplers(k);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void runCosmetics() {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (renderTarget != null && renderTarget.width == texW && renderTarget.height == texH) {
            int i = RawFramebufferUtil.getColorTextureId(renderTarget);
            int j = RawFramebufferUtil.getDepthTextureId(renderTarget);
            if (i != 0 && j != 0 && i == attachedId) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    int[] k = saveSamplers();

                    try {
                        GlStateManager._disableScissorTest();
                        GlStateManager._disableDepthTest();
                        GlStateManager._depthMask(false);
                        GlStateManager._disableCull();
                        GL11.glColorMask(true, true, true, true);
                        GlStateManager._enableBlend();
                        GlStateManager._blendFuncSeparate(770, 771, 0, 1);
                        GL14.glBlendEquation(32774);
                        GL30.glBindFramebuffer(36160, readFbo);
                        GL20.glDrawBuffers(new int[] {36064});
                        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                        bindTex(1, j, samplerNearest);
                        bindTex(2, savedTex, samplerNearest);
                        GL30.glBindVertexArray(vao);
                        if (style != 0) {
                            veil.bind(true, noise3, inv, renderTarget);
                        } else {
                            bindTex3D(3, noise3);
                            use(cosProgram);
                            uniforms();
                            set1i("uSaved", 2);
                        }

                        GL11.glDrawArrays(4, 0, 3);
                        GL30.glBindVertexArray(0);
                        GL20.glUseProgram(0);
                    } finally {
                        restoreSamplers(k);
                        GlStateManager._disableBlend();
                    }
                }
            }
        }
    }

    private static int[] saveSamplers() {
        int[] i = new int[6];

        for (int j = 0; j < 6; j++) {
            GlStateManager._activeTexture(33984 + j);
            i[j] = GL11.glGetInteger(35097);
        }

        return i;
    }

    private static void restoreSamplers(int[] i) {
        for (int j = 0; j < 6; j++) {
            GL33.glBindSampler(j, i[j]);
        }

        for (int k : new int[] {3, 4}) {
            GlStateManager._activeTexture(33984 + k);
            GL11.glBindTexture(32879, 0);
        }

        GlStateManager._activeTexture(33984);
    }

    private static void frameState(Minecraft minecraft, Vector4f vector4f, float f, boolean bl) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float g = 1.0F;
        if (!bl) {
            try {
                BlockPos blockPos = BlockPos.containing(vec3.x, vec3.y, vec3.z);
                g =
                        smooth(
                                0.2F,
                                0.8F,
                                minecraft.level.getBrightness(LightLayer.SKY, blockPos) / 15.0F);
            } catch (Throwable throwable1) {
            }
        }

        outdoorsS = outdoorsS + (g - outdoorsS) * Math.min(1.0F, f * 1.2F);
        float bg = (float) minecraft.player.getY();
        if (Float.isFinite(feetY) && !(Math.abs(bg - feetY) > 24.0F)) {
            feetY = feetY + (bg - feetY) * Math.min(1.0F, f * 0.8F);
        } else {
            feetY = bg;
        }

        float h = 0.0F;

        try {
            h = minecraft.level.getRainLevel(1.0F);
        } catch (Throwable throwable) {
        }

        double d = WorldShaderRenderer.sunAngle;
        float i = (float) (-Math.sin(d));
        float j = (float) Math.cos(d);
        boolean bl1 = j > -0.06F;
        float k = bl ? 1.0F : smooth(-0.12F, 0.22F, j);
        dayNow = k;
        float l = bl1 ? j : -j;
        uSunDir[0] = bl1 ? i : -i;
        uSunDir[1] = l;
        uSunDir[2] = 0.0F;
        float m = bl1 ? smooth(0.45F, 0.0F, j) : 0.0F;
        float[] n =
                bl1
                        ? new float[] {1.0F, 0.86F - 0.3F * m, 0.62F - 0.38F * m}
                        : new float[] {0.55F, 0.66F, 1.0F};
        float o =
                bl
                        ? 0.0F
                        : (bl1 ? 1.0F : 0.22F)
                                * smooth(-0.05F, 0.2F, l)
                                * Fog.scattering()
                                * 1.3F
                                * (0.25F + 0.75F * outdoorsS)
                                * (1.0F - 0.7F * h);

        for (int p = 0; p < 3; p++) {
            uSunCol[p] = lin(n[p]) * o;
        }

        String string = Fog.colorMode();
        float[] bh;
        if ("Match Sky".equals(string) && vector4f != null && Float.isFinite(vector4f.x)) {
            bh = new float[] {lin(vector4f.x), lin(vector4f.y), lin(vector4f.z)};
        } else {
            int q = Fog.color();
            bh =
                    new float[] {
                        lin((q >> 16 & 0xFF) / 255.0F),
                        lin((q >> 8 & 0xFF) / 255.0F),
                        lin((q & 0xFF) / 255.0F)
                    };
            float r = Fog.nightDarkening() * (1.0F - k);
            float s = (float) Math.pow(0.02, r);

            for (int t = 0; t < 3; t++) {
                bh[t] *= s;
            }
        }

        for (int bi = 0; bi < 3; bi++) {
            uFogCol[bi] = bh[bi] * (0.18F + 0.82F * outdoorsS);
        }

        float bj = Fog.start();
        float bk = Fog.end();
        uStart = bj;
        uRange = Math.max(1.0F, bk - bj);
        uSigma =
                3.9F
                        / uRange
                        * Fog.density()
                        * (Fog.caveFog() + (1.0F - Fog.caveFog()) * outdoorsS)
                        * (1.0F + 0.4F * h);
        uMaxA = Fog.maxOpacity();
        uFalloff = Fog.falloff();
        uCamH = (float) (vec3.y - (feetY + Fog.layerHeight()));
        uSkyK = Fog.skyFog();
        uNoiseK = Fog.noise();
        uSteps = Fog.steps();
        uGlowK =
                Fog.lightGlow()
                        * 2.5F
                        * Math.max(1.0F - k, 1.0F - outdoorsS)
                        * smooth(0.0F, 1.0F, fade);
        uGlowCut = 0.3F;
        float bm = Fog.noiseSize();
        double bn = 1.0 / (32.0 * bm);
        uNoiseF = (float) bn;
        double e = Math.toRadians(Fog.windDirection());
        double u = Fog.windSpeed();
        double v = Math.sin(e) * u;
        double w = -Math.cos(e) * u;
        time += f;

        for (int x = 0; x < 3; x++) {
            double y = 1.0 + 0.35 * x;
            drift[x][0] = drift[x][0] + (v * y + 0.3 * x) * f;
            drift[x][1] = drift[x][1] + 0.08 * (x - 1) * f;
            drift[x][2] = drift[x][2] + (w * y - 0.2 * x) * f;
            double z = time;
            double ba = 1 << x;
            double bb = drift[x][0] + Math.sin(z * 0.13 + x * 2.1) * bm * 1.5 * x;
            double bc = drift[x][1] + Math.sin(z * 0.07 + x) * bm * 0.4 * x;
            double bd = drift[x][2] + Math.cos(z * 0.11 + x * 1.3) * bm * 1.5 * x;
            uOff[x][0] = fract((vec3.x + bb) * bn * ba);
            uOff[x][1] = fract((vec3.y + bc) * bn * ba);
            uOff[x][2] = fract((vec3.z + bd) * bn * ba);
            double be = 32.0 * bm;

            for (int bf = 0; bf < 3; bf++) {
                drift[x][bf] = drift[x][bf] % be;
            }
        }
    }

    private static void uniforms() {
        set1i("uScene", 0);
        set1i("uDepth", 1);
        set1i("uNoise", 3);
        inv.get(m16);
        setMat4("uInvViewProj", m16);
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        set2f("uTexel", 1.0F / renderTarget.width, 1.0F / renderTarget.height);
        set1f("uStart", uStart);
        set1f("uRange", uRange);
        set1f("uSigma", uSigma);
        set1f("uMaxA", uMaxA);
        set1f("uCamH", uCamH);
        set1f("uFalloff", uFalloff);
        set1f("uSkyK", uSkyK);
        set1f("uNoiseK", uNoiseK);
        set1f("uNoiseF", uNoiseF);
        set3f("uOff0", uOff[0][0], uOff[0][1], uOff[0][2]);
        set3f("uOff1", uOff[1][0], uOff[1][1], uOff[1][2]);
        set3f("uOff2", uOff[2][0], uOff[2][1], uOff[2][2]);
        set1i("uSteps", uSteps);
        set3f("uFogCol", uFogCol[0], uFogCol[1], uFogCol[2]);
        set3f("uSunDir", uSunDir[0], uSunDir[1], uSunDir[2]);
        set3f("uSunCol", uSunCol[0], uSunCol[1], uSunCol[2]);
        set1f("uGlowK", uGlowK);
        set1f("uGlowCut", uGlowCut);
        set1f("uFade", smooth(0.0F, 1.0F, fade));
    }

    private static boolean ensureResources(int i, int j) {
        if (mainProgram == 0 && !buildPrograms()) {
            return false;
        }

        if (vao == 0) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(34962, vbo);
            GL15.glBufferData(
                    34962,
                    new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                    35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
            GL30.glBindVertexArray(0);
        }

        if (samplerLinear == 0) {
            samplerLinear = sampler(9729, 9729);
            samplerNearest = sampler(9728, 9728);
            samplerMip = sampler(9987, 9729);
        }

        if (noise3 == 0) {
            makeNoise();
        }

        if (readFbo == 0) {
            readFbo = GL30.glGenFramebuffers();
            mainFbo = GL30.glGenFramebuffers();
            attachedId = 0;
        }

        if (copyFbo != 0 && texW == i && texH == j) {
            return true;
        }

        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);

        boolean bl;
        try {
            if (copyTex == 0) {
                copyTex = GL11.glGenTextures();
                savedTex = GL11.glGenTextures();
                brightTex = GL11.glGenTextures();
                copyFbo = GL30.glGenFramebuffers();
                brightFbo = GL30.glGenFramebuffers();
            }

            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(copyTex);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
            GlStateManager._bindTexture(savedTex);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 33326, i, j, 0, 6403, 5126, (ByteBuffer) null);
            brightW = Math.max(1, i / 2);
            brightH = Math.max(1, j / 2);
            int l = 1 + (int) Math.floor(Math.log(Math.max(brightW, brightH)) / Math.log(2.0));
            GlStateManager._bindTexture(brightTex);
            GL11.glTexParameteri(3553, 33084, 0);
            GL11.glTexParameteri(3553, 33085, l - 1);
            GL11.glTexImage2D(3553, 0, 32856, brightW, brightH, 0, 6408, 5121, (ByteBuffer) null);
            GL30.glGenerateMipmap(3553);
            GlStateManager._bindTexture(0);
            GL30.glBindFramebuffer(36160, copyFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
            bl = GL30.glCheckFramebufferStatus(36160) == 36053;
            GL30.glBindFramebuffer(36160, brightFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, brightTex, 0);
            bl &= GL30.glCheckFramebufferStatus(36160) == 36053;
            GL11.glViewport(0, 0, brightW, brightH);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
            GL11.glClear(16384);
        } finally {
            GL15.glBindBuffer(35052, k);
        }

        attachedId = 0;
        texW = bl ? i : 0;
        texH = bl ? j : 0;
        return bl;
    }

    private static int sampler(int i, int j) {
        int k = GL33.glGenSamplers();
        GL33.glSamplerParameteri(k, 10241, i);
        GL33.glSamplerParameteri(k, 10240, j);
        GL33.glSamplerParameteri(k, 10242, 33071);
        GL33.glSamplerParameteri(k, 10243, 33071);
        return k;
    }

    private static void makeNoise() {
        byte b = 32;
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b * b * b);
        Random random = new Random(4711L);

        for (int i = 0; i < b * b * b; i++) {
            byteBuffer.put((byte) random.nextInt(256));
        }

        byteBuffer.flip();
        noise3 = GL11.glGenTextures();
        GlStateManager._activeTexture(33987);
        GL11.glBindTexture(32879, noise3);
        GL11.glTexParameteri(32879, 10241, 9729);
        GL11.glTexParameteri(32879, 10240, 9729);
        GL11.glTexParameteri(32879, 10242, 10497);
        GL11.glTexParameteri(32879, 10243, 10497);
        GL11.glTexParameteri(32879, 32882, 10497);
        GL11.glTexParameteri(32879, 33085, 0);
        int p = GL11.glGetInteger(35055);
        int j = GL11.glGetInteger(3317);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        int n = GL11.glGetInteger(32878);
        int o = GL11.glGetInteger(32877);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3317, 1);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(32878, 0);
        GL11.glPixelStorei(32877, 0);
        GL12.glTexImage3D(32879, 0, 33321, b, b, b, 0, 6403, 5121, byteBuffer);
        GL11.glPixelStorei(3317, j);
        GL11.glPixelStorei(3314, k);
        GL11.glPixelStorei(3316, l);
        GL11.glPixelStorei(3315, m);
        GL11.glPixelStorei(32878, n);
        GL11.glPixelStorei(32877, o);
        GL15.glBindBuffer(35052, p);
        GL11.glBindTexture(32879, 0);
        GlStateManager._activeTexture(33984);
        MemoryUtil.memFree(byteBuffer);
    }

    static void bindTex(int i, int j, int k) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, k);
    }

    static void bindTex3D(int i, int j) {
        GlStateManager._activeTexture(33984 + i);
        GL11.glBindTexture(32879, j);
        GL33.glBindSampler(i, 0);
    }

    private static boolean buildPrograms() {
        try {
            String string = read("fog.vsh");
            String string1 = read("fog.fsh");
            String string2 = String.valueOf(string1);
            mainProgram = link(string, "#version 330 core\n" + string2);
            String string3 = String.valueOf(string1);
            cosProgram = link(string, "#version 330 core\n#define CL_COSMETIC\n" + string3);
            String string4 = String.valueOf(string1);
            brightProgram = link(string, "#version 330 core\n#define CL_BRIGHT\n" + string4);
            locs.clear();
            return true;
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    static int link(String string, String string1) {
        int i = compile(35633, string);
        int j = compile(35632, string1);
        int k = GL20.glCreateProgram();
        GL20.glAttachShader(k, i);
        GL20.glAttachShader(k, j);
        GL20.glBindAttribLocation(k, 0, "Position");
        GL20.glLinkProgram(k);
        GL20.glDetachShader(k, i);
        GL20.glDetachShader(k, j);
        GL20.glDeleteShader(i);
        GL20.glDeleteShader(j);
        if (GL20.glGetProgrami(k, 35714) == 0) {
            GL20.glDeleteProgram(k);
            throw new RuntimeException("link");
        } else {
            return k;
        }
    }

    private static int compile(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            String string1 = GL20.glGetShaderInfoLog(j);
            GL20.glDeleteShader(j);
            throw new RuntimeException(string1);
        } else {
            return j;
        }
    }

    static String read(String string) throws IOException {
        String string1 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(ShaderFogRenderer.class, "/assets/clarity/shaders/fog/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    private static void use(int i) {
        GL20.glUseProgram(i);
        current = i;
    }

    private static int u(String string) {
        Map<String, Integer> map = locs.computeIfAbsent(current, integer1 -> new HashMap<>());
        Integer integer = (Integer) map.get(string);
        if (integer == null) {
            integer = GL20.glGetUniformLocation(current, string);
            map.put(string, integer);
        }

        return integer;
    }

    private static void set1i(String string, int i) {
        int j = u(string);
        if (j >= 0) {
            GL20.glUniform1i(j, i);
        }
    }

    private static void set1f(String string, float f) {
        int i = u(string);
        if (i >= 0) {
            GL20.glUniform1f(i, f);
        }
    }

    private static void set2f(String string, float f, float g) {
        int i = u(string);
        if (i >= 0) {
            GL20.glUniform2f(i, f, g);
        }
    }

    private static void set3f(String string, float f, float g, float h) {
        int i = u(string);
        if (i >= 0) {
            GL20.glUniform3f(i, f, g, h);
        }
    }

    private static void setMat4(String string, float[] f) {
        int i = u(string);
        if (i >= 0) {
            GL20.glUniformMatrix4fv(i, false, f);
        }
    }

    static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    static float lin(float f) {
        return (float) Math.pow(Math.max(f, 0.0F), 2.2);
    }

    static float fract(double d) {
        return (float) (d - Math.floor(d));
    }

    public static void dispose() {
        for (int i : new int[] {mainProgram, cosProgram, brightProgram}) {
            if (i != 0) {
                GL20.glDeleteProgram(i);
            }
        }

        brightProgram = 0;
        cosProgram = 0;
        mainProgram = 0;

        for (int j : new int[] {copyTex, savedTex, brightTex, noise3}) {
            if (j != 0) {
                GL11.glDeleteTextures(j);
            }
        }

        noise3 = 0;
        brightTex = 0;
        savedTex = 0;
        copyTex = 0;

        for (int k : new int[] {copyFbo, readFbo, mainFbo, brightFbo}) {
            if (k != 0) {
                GL30.glDeleteFramebuffers(k);
            }
        }

        brightFbo = 0;
        mainFbo = 0;
        readFbo = 0;
        copyFbo = 0;

        for (int l : new int[] {samplerLinear, samplerNearest, samplerMip}) {
            if (l != 0) {
                GL33.glDeleteSamplers(l);
            }
        }

        samplerMip = 0;
        samplerNearest = 0;
        samplerLinear = 0;
        if (vao != 0) {
            GL30.glDeleteVertexArrays(vao);
            vao = 0;
        }

        if (vbo != 0) {
            GL15.glDeleteBuffers(vbo);
            vbo = 0;
        }

        brightH = 0;
        brightW = 0;
        texH = 0;
        texW = 0;
        attachedId = 0;
        locs.clear();
        veil.dispose();
        ranThisFrame = false;
    }
}
