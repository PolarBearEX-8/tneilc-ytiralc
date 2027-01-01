package dev.clarity.render.worldshader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import dev.clarity.Unload;
import dev.clarity.modules.visual.Fullbright;
import dev.clarity.modules.visual.Gloss;
import dev.clarity.modules.visual.StreetLights;
import dev.clarity.modules.visual.Weather;
import dev.clarity.modules.visual.World;
import dev.clarity.modules.visual.WorldShaders;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.world.Ripples;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.util.ClResource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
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

public final class WorldShaderRenderer {
    public static volatile float sunAngle = 0.6F;
    public static volatile boolean haveSun = false;
    private static int program = 0;
    private static int rainProgram = 0;
    private static int loProgram = 0;
    private static int worldRainProgram = 0;
    private static int downProgram = 0;
    private static int upProgram = 0;
    private static int expoProgram = 0;
    private static int finalProgram = 0;
    private static int hdrTex = 0;
    private static int hdrFbo = 0;
    private static int hdrW = 0;
    private static int hdrH = 0;
    private static final int LEVELS = 6;
    private static final int[] bloomTex = new int[6];
    private static final int[] bloomFbo = new int[6];
    private static final int[] bloomW = new int[6];
    private static final int[] bloomH = new int[6];
    private static final int[] expoTex = new int[2];
    private static final int[] expoFbo = new int[2];
    private static int expoCur = 0;
    private static long lastFrameNanos = 0L;
    private static boolean expoReset = true;
    private static int loFbo = 0;
    private static int loTexA = 0;
    private static int loTexB = 0;
    private static int loW = 0;
    private static int loH = 0;
    private static boolean failed = false;
    private static int errors = 0;
    private static int vao = 0;
    private static int vbo = 0;
    private static int samplerLinear = 0;
    private static int samplerNearest = 0;
    private static int copyTex = 0;
    private static int copyFbo = 0;
    private static int readFbo = 0;
    private static int copyW = 0;
    private static int copyH = 0;
    private static final Map<Integer, Map> locs = new HashMap<>();
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f inv = new Matrix4f();
    private static final float[] m16 = new float[16];
    private static final Vector4f tmp = new Vector4f();
    private static final long START = System.nanoTime();
    private static int current = 0;
    private static final int UNITS = 10;
    private static int mood = 0;
    private static int causticProgram = 0;
    private static int figureProgram = 0;
    private static int noise3 = 0;
    private static float lx;
    private static float ly;
    private static float lz;
    private static float day;
    private static float strength;
    private static float sux;
    private static float suy;
    private static float onScreen;
    private static float sunY;
    private static float[] lcol = new float[3];
    private static boolean sunUp;
    private static final float[] sunC = new float[3];
    private static final float[] skyUp = new float[3];
    private static final float[] skyHor = new float[3];
    private static final float[] bounce = new float[3];
    private static final float[] fogAmb = new float[3];
    private static float vSky = 1.0F;
    private static float vGamma = 0.5F;
    private static float vsOpen = 1.0F;
    private static float rain = 0.0F;
    private static float outdoors = 1.0F;
    private static boolean otherDim = false;
    private static boolean inFluid = false;
    private static int lampTex = 0;
    private static FloatBuffer lampBuf;
    private static int attachedId = 0;
    private static int attachedW = 0;
    private static int attachedH = 0;
    private static final float[] wakeA = new float[192];
    private static final float[] wakeY = new float[48];

    private WorldShaderRenderer() {}

    public static void apply() {
        if ((WorldShaders.active() || extras()) && !failed && !Unload.isUnloaded()) {
            try {
                run();
            } catch (Throwable throwable) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        }
    }

    private static boolean extras() {
        return mood == 2
                || Weather.groundActive()
                || StreetLights.active()
                || World.waterActive()
                || Gloss.active()
                || Fullbright.shaderActive();
    }

    private static void run() {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                int j = RawFramebufferUtil.getDepthTextureId(renderTarget);
                if (i != 0 && j != 0) {
                    if (SkyShaderRenderer.classicViewProjection(vp)) {
                        vp.invert(inv);
                        if (inv.isFinite()) {
                            try (RawGlStateCapture rawGlStateCapture =
                                    RawGlStateCapture.capture()) {
                                if (!ensureResources(renderTarget.width, renderTarget.height)) {
                                    return;
                                }

                                if (i != attachedId
                                        || renderTarget.width != attachedW
                                        || renderTarget.height != attachedH) {
                                    GL30.glBindFramebuffer(36160, readFbo);
                                    GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
                                    if (GL30.glCheckFramebufferStatus(36160) != 36053) {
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
                                boolean bl = WorldShaders.active();
                                mood = WorldMood.current();
                                if (bl) {
                                    byte b =
                                            switch (WorldShaders.quality()) {
                                                case "Ultra" ->
                                                        2;
                                                case "High" ->
                                                        3;
                                                default -> 4;
                                            };
                                    if (!ensureLo(
                                            Math.max(1, renderTarget.width / b),
                                            Math.max(1, renderTarget.height / b))) {
                                        return;
                                    }

                                    if (!ensureHdr(renderTarget.width, renderTarget.height)) {
                                        return;
                                    }
                                }

                                boolean bl3 = StreetLights.active();
                                int s = 0;
                                if (bl3) {
                                    GlStateManager._activeTexture(33990);
                                    s = GL11.glGetInteger(32873);
                                }

                                int t = 0;
                                if (mood == 1) {
                                    GlStateManager._activeTexture(33993);
                                    t = GL11.glGetInteger(32873);
                                }

                                int[] k = new int[10];

                                for (int l = 0; l < 10; l++) {
                                    GlStateManager._activeTexture(33984 + l);
                                    k[l] = GL11.glGetInteger(35097);
                                }

                                try {
                                    GlStateManager._disableDepthTest();
                                    GlStateManager._depthMask(false);
                                    GlStateManager._disableBlend();
                                    GlStateManager._disableCull();
                                    GL11.glColorMask(true, true, true, true);
                                    bindTex(0, copyTex, samplerLinear);
                                    bindTex(1, j, samplerNearest);
                                    GL30.glBindVertexArray(vao);
                                    float[] g = bl ? ShadowVolume.info() : null;
                                    int m = g != null ? ShadowVolume.texture() : 0;
                                    float[] f = bl ? LightVolume.info() : null;
                                    int n = f != null ? LightVolume.texture() : 0;
                                    lightState();
                                    if (mood == 1 && WorldMood.ensureCaustic()) {
                                        WorldMood.targetCaustic();
                                        use(causticProgram);
                                        set1f("uTime", seconds());
                                        GL11.glDrawArrays(4, 0, 3);
                                        WorldMood.finishCaustic();
                                    }

                                    if (bl) {
                                        GL30.glBindFramebuffer(36160, loFbo);
                                        GL20.glDrawBuffers(new int[] {36064, 36065});
                                        GL11.glViewport(0, 0, loW, loH);
                                        bindTex3D(5, noiseTex());
                                        bindTex3D(6, m);
                                        bindTex(
                                                4,
                                                m != 0 ? ShadowVolume.topTexture() : 0,
                                                samplerNearest);
                                        use(loProgram);
                                        common(renderTarget);
                                        loUniforms();
                                        shadowUniforms(m != 0 ? g : null, 6);
                                        GL11.glDrawArrays(4, 0, 3);
                                    }

                                    GL30.glBindFramebuffer(36160, bl ? hdrFbo : readFbo);
                                    GL20.glDrawBuffers(new int[] {36064});
                                    GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                                    if (bl) {
                                        bindTex(2, loTexA, samplerNearest);
                                        bindTex(3, loTexB, samplerNearest);
                                    }

                                    int o = GpuFx.heightTextureForRain();
                                    bindTex(4, o, samplerLinear);
                                    boolean bl1 = extras();
                                    boolean bl2 = bl1 && Fullbright.shaderActive();
                                    int p = bl ? (bl1 ? worldRainProgram : program) : rainProgram;
                                    if (bl2) {
                                        bindTex3D(7, LightVolume.texture());
                                    } else if (bl) {
                                        bindTex3D(7, n);
                                    }

                                    if (bl) {
                                        bindTex3D(8, m);
                                    }

                                    use(p);
                                    common(renderTarget);
                                    compositeUniforms(bl, o != 0);
                                    if (bl) {
                                        shadowUniforms(m != 0 ? g : null, 8);
                                        worldUniforms(f, n != 0 || bl2);
                                    }

                                    GL11.glDrawArrays(4, 0, 3);
                                    if (mood == 2 && WorldShaders.keepPlayerColor()) {
                                        GL11.glColorMask(false, false, false, true);
                                        use(figureProgram);
                                        inv.get(m16);
                                        setMat4("uInvViewProj", m16);
                                        vp.get(m16);
                                        setMat4("uViewProj", m16);
                                        set1i("uDepth", 1);
                                        set2f(
                                                "uTexel",
                                                1.0F / renderTarget.width,
                                                1.0F / renderTarget.height);
                                        WorldMood.figures(u("uBox"));
                                        GL11.glColorMask(true, true, true, true);
                                    }

                                    if (bl) {
                                        post(renderTarget);
                                    }

                                    GL30.glBindVertexArray(0);
                                    GL20.glUseProgram(0);
                                } finally {
                                    for (int q = 0; q < 10; q++) {
                                        GL33.glBindSampler(q, k[q]);
                                    }

                                    for (int r : new int[] {5, 6, 7, 8}) {
                                        GlStateManager._activeTexture(33984 + r);
                                        GL11.glBindTexture(32879, 0);
                                    }

                                    if (bl3) {
                                        GlStateManager._activeTexture(33990);
                                        GL11.glBindTexture(3553, s);
                                    }

                                    if (mood == 1) {
                                        GlStateManager._activeTexture(33993);
                                        GL11.glBindTexture(3553, t);
                                    }

                                    GlStateManager._activeTexture(33984);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void use(int i) {
        GL20.glUseProgram(i);
        current = i;
    }

    private static void post(RenderTarget renderTarget) {
        WorldShaders.Look look = WorldShaders.look(WorldShaders.preset());
        use(downProgram);
        set1i("uSrc", 0);
        int i = hdrTex;
        int j = renderTarget.width;
        int k = renderTarget.height;

        for (int l = 0; l < 6; l++) {
            GL30.glBindFramebuffer(36160, bloomFbo[l]);
            GL11.glViewport(0, 0, bloomW[l], bloomH[l]);
            bindTex(0, i, samplerLinear);
            set2f("uSrcTexel", 1.0F / j, 1.0F / k);
            set1i("uFirst", l == 0 ? 1 : 0);
            GL11.glDrawArrays(4, 0, 3);
            i = bloomTex[l];
            j = bloomW[l];
            k = bloomH[l];
        }

        long m = System.nanoTime();
        if (lastFrameNanos == 0L || m - lastFrameNanos > 1000000000L) {
            expoReset = true;
        }

        float h =
                lastFrameNanos == 0L
                        ? 0.0F
                        : Math.min(0.25F, (float) (m - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = m;
        int n = expoCur;
        int o = 1 - expoCur;
        use(expoProgram);
        GL30.glBindFramebuffer(36160, expoFbo[o]);
        GL11.glViewport(0, 0, 1, 1);
        bindTex(0, bloomTex[5], samplerLinear);
        bindTex(1, expoTex[n], samplerNearest);
        set1i("uSrc", 0);
        set1i("uPrev", 1);
        set1f("uDt", h);
        float g = WorldShaders.adaptation();
        set1f("uKey", 0.3F);
        set1f("uAdapt", 0.5F * g);
        set2f("uRange", 1.0F - 0.3F * g, 1.0F + 0.5F * g);
        set1i("uReset", expoReset ? 1 : 0);
        GL11.glDrawArrays(4, 0, 3);
        expoReset = false;
        expoCur = o;
        use(upProgram);
        set1i("uSrc", 0);
        set1f("uWeight", 1.0F);
        GlStateManager._enableBlend();
        GlStateManager._blendFuncSeparate(1, 1, 1, 1);
        GL14.glBlendEquation(32774);

        for (int p = 4; p >= 0; p--) {
            GL30.glBindFramebuffer(36160, bloomFbo[p]);
            GL11.glViewport(0, 0, bloomW[p], bloomH[p]);
            bindTex(0, bloomTex[p + 1], samplerLinear);
            set2f("uSrcTexel", 1.0F / bloomW[p + 1], 1.0F / bloomH[p + 1]);
            GL11.glDrawArrays(4, 0, 3);
        }

        GlStateManager._disableBlend();
        GL30.glBindFramebuffer(36160, readFbo);
        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
        use(finalProgram);
        bindTex(0, hdrTex, samplerLinear);
        bindTex(1, bloomTex[0], samplerLinear);
        bindTex(2, expoTex[expoCur], samplerNearest);
        set1i("uHdr", 0);
        set1i("uBloom", 1);
        set1i("uExpo", 2);
        set2f("uTexel", 1.0F / renderTarget.width, 1.0F / renderTarget.height);
        set1f("uBloomK", look.bloom() * WorldShaders.bloom());
        set1f("uBloomNorm", 6.0F);
        set1f("uExposure", look.exposure() * WorldShaders.exposure());
        set1f("uContrast", look.contrast() * WorldShaders.contrast());
        set1f("uSat", look.saturation() * WorldShaders.saturation());
        set1f("uWarmth", Math.max(-1.0F, Math.min(1.0F, look.warmth() + WorldShaders.warmth())));
        set1f("uVignette", look.vignette() * WorldShaders.vignette());
        set1f("uSharpen", WorldShaders.sharpen());
        set1f("uNightVision", 1.0F);
        set1i("uMood", mood);
        set1f("uTime", seconds());
        set1f("uDark", otherDim ? 0.0F : 1.0F - smooth(0.05F, 0.6F, day));
        set1f(
                "uRainK",
                WorldShaders.moodRain() * (otherDim ? 1.0F : smooth(0.35F, 0.95F, outdoors)));
        set1f("uKeepColor", WorldShaders.keepPlayerColor() ? 1.0F : 0.0F);
        float[] q = tint(look.shadowTint(), 0.5F);
        float[] f = tint(look.highTint(), 0.5F);
        set3f("uShadowTint", q[0], q[1], q[2]);
        set3f("uHighTint", f[0], f[1], f[2]);
        GL11.glDrawArrays(4, 0, 3);
    }

    private static float[] tint(int i, float f) {
        float[] g = rgb(i);

        for (int j = 0; j < 3; j++) {
            g[j] = lin(g[j]);
        }

        float h = Math.max(0.05F, 0.2126F * g[0] + 0.7152F * g[1] + 0.0722F * g[2]);

        for (int k = 0; k < 3; k++) {
            g[k] = 1.0F + (Math.min(3.0F, g[k] / h) - 1.0F) * f;
        }

        return g;
    }

    private static int noiseTex() {
        if (noise3 != 0) {
            return noise3;
        }

        byte b = 32;
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b * b * b);
        Random random = new Random(1337L);

        for (int i = 0; i < b * b * b; i++) {
            byteBuffer.put((byte) random.nextInt(256));
        }

        byteBuffer.flip();
        noise3 = GL11.glGenTextures();
        GlStateManager._activeTexture(33989);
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
        MemoryUtil.memFree(byteBuffer);
        return noise3;
    }

    private static void bindTex3D(int i, int j) {
        GlStateManager._activeTexture(33984 + i);
        GL11.glBindTexture(32879, j);
        GL33.glBindSampler(i, 0);
    }

    private static void bindTex(int i, int j, int k) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, k);
    }

    private static void lightState() {
        WorldShaders.Look look = WorldShaders.look(WorldShaders.preset());
        double d = sunAngle;
        float f = (float) (-Math.sin(d));
        float g = (float) Math.cos(d);
        float h = 0.0F;
        sunUp = g > -0.06F;
        sunY = g;
        lx = sunUp ? f : -f;
        ly = sunUp ? g : -g;
        lz = sunUp ? h : -h;
        day = smooth(-0.12F, 0.22F, g);
        strength = sunUp ? smooth(-0.06F, 0.25F, g) : 0.38F * smooth(-0.06F, 0.25F, -g);
        float[] i = rgb(WorldShaders.sunColor(look));
        float j = smooth(0.42F, 0.0F, g) * (sunUp ? 1.0F : 0.0F);
        float[] k = new float[] {1.0F, 0.52F, 0.25F};
        float[] l = new float[] {0.58F, 0.68F, 1.0F};

        for (int m = 0; m < 3; m++) {
            float n = i[m] + (k[m] - i[m]) * j * 0.7F;
            lcol[m] = sunUp ? n : l[m] * 0.55F;
        }

        sux = 0.5F;
        suy = 0.5F;
        onScreen = 0.0F;
        tmp.set(lx * 500.0F, ly * 500.0F, lz * 500.0F, 1.0F);
        vp.transform(tmp);
        if (tmp.w > 0.01F) {
            float o = tmp.x / tmp.w;
            float p = tmp.y / tmp.w;
            sux = o * 0.5F + 0.5F;
            suy = p * 0.5F + 0.5F;
            onScreen = 1.0F - smooth(0.7F, 1.6F, Math.max(Math.abs(o), Math.abs(p)));
        }

        if (WorldShaders.active()) {
            worldLight(look);
        }
    }

    private static void worldLight(WorldShaders.Look look) {
        Minecraft minecraft = Minecraft.getInstance();
        float f = 0.0F;
        rain = 0.0F;
        otherDim = false;
        inFluid = false;
        outdoors = 1.0F;
        vSky = 1.0F;
        vGamma = 0.5F;

        try {
            if (minecraft.level != null) {
                rain = minecraft.level.getRainLevel(1.0F);
                f = minecraft.level.getThunderLevel(1.0F);
                otherDim = minecraft.level.dimension() != Level.OVERWORLD;
                float g =
                        1.0F
                                - Math.max(
                                                0.0F,
                                                Math.min(
                                                        1.0F,
                                                        minecraft.level.getSkyDarken() / 11.0F))
                                        * 0.8F;
                vSky = g * 0.95F + 0.05F;
            }
        } catch (Throwable throwable3) {
        }

        try {
            vGamma = (float) ((Double) minecraft.options.gamma().get()).doubleValue();
        } catch (Throwable throwable2) {
        }

        try {
            inFluid =
                    !minecraft
                            .gameRenderer
                            .mainCamera()
                            .getFogType()
                            .toString()
                            .contains("NONE");
        } catch (Throwable throwable1) {
        }

        try {
            if (minecraft.player != null && minecraft.level != null) {
                outdoors =
                        minecraft.level.getBrightness(
                                        LightLayer.SKY, minecraft.player.blockPosition())
                                / 15.0F;
            }
        } catch (Throwable throwable) {
        }

        vsOpen = (float) Math.pow(vanLm(1.0F, vSky, vGamma), 2.2);
        float bc = (float) Math.asin(Math.max(-1.0F, Math.min(1.0F, ly)));
        float h = Math.max(0.0F, ly);
        double d = Math.max(0.0, Math.toDegrees(bc));
        float i = (float) (1.0 / (Math.max(h, 0.0) + 0.50572 * Math.pow(d + 6.07995, -1.6364)));
        float[] j = new float[] {0.085F, 0.18F, 0.4F};
        float[] k = tintNorm(WorldShaders.sunColor(look), 0.45F);
        float[] l = tintNorm(look.shadeColor(), 0.2F);
        float[] m = tintNorm(WorldShaders.fogColor(look), 0.45F);
        float n = Math.max(rain, 0.0F);
        float o = Math.max(0.0F, f);
        float p = smooth(-0.035F, 0.08F, ly);
        float q = smooth(0.45F, 0.02F, ly) * smooth(-0.2F, 0.0F, sunY);
        float r = look.sun() * WorldShaders.sunLight();

        for (int s = 0; s < 3; s++) {
            float t = (float) Math.exp(-j[s] * (i - 1.0F));
            float u;
            if (sunUp) {
                u = 1.05F * t * p;
            } else {
                u = 0.6F * vsOpen * new float[] {0.62F, 0.74F, 1.0F}[s] * p;
            }

            sunC[s] = u * k[s] * r * (1.0F - 0.88F * n) * (1.0F - 0.3F * o);
        }

        float[] bd = new float[] {0.24F, 0.33F, 0.52F};
        float[] be = new float[] {0.4F, 0.44F, 0.5F};
        float[] bf = new float[] {0.22F, 0.22F, 0.4F};
        float[] v = new float[] {0.6F, 0.38F, 0.28F};
        float[] w = new float[] {0.16F, 0.22F, 0.42F};
        float[] x = new float[] {0.2F, 0.25F, 0.4F};
        float y = 1.0F - smooth(-0.25F, 0.05F, sunY);

        for (int z = 0; z < 3; z++) {
            float ba = lerp(lerp(bd[z], bf[z], q), w[z], y);
            float bb = lerp(lerp(be[z], v[z], q), x[z], y);
            skyUp[z] = ba * l[z];
            skyHor[z] = bb * l[z];
        }

        float bg = 0.2126F * skyUp[0] + 0.7152F * skyUp[1] + 0.0722F * skyUp[2];
        float bh = 0.2126F * skyHor[0] + 0.7152F * skyHor[1] + 0.0722F * skyHor[2];

        for (int bi = 0; bi < 3; bi++) {
            skyUp[bi] = lerp(skyUp[bi], bg * 1.35F, n * 0.85F) * (1.0F - 0.35F * o);
            skyHor[bi] = lerp(skyHor[bi], bg * 1.25F, n * 0.85F) * (1.0F - 0.35F * o);
            bounce[bi] =
                    new float[] {0.3F, 0.27F, 0.2F}[bi]
                                    * 0.22F
                                    * (sunC[0] * 0.3F + sunC[1] * 0.6F + sunC[2] * 0.1F)
                                    * h
                            + skyHor[bi] * 0.08F;
            fogAmb[bi] = lerp(skyHor[bi], skyUp[bi], 0.3F) * m[bi] * vsOpen;
        }
    }

    private static float[] tintNorm(int i, float f) {
        return tint(i, f);
    }

    private static float lerp(float f, float g, float h) {
        return f + (g - f) * h;
    }

    private static float vanLm(float f, float g, float h) {
        float i = f / (4.0F - 3.0F * f) * g;
        float j = Math.max(0.0F, Math.min(1.0F, i));
        float k = 1.0F - (float) Math.pow(1.0F - j, 4.0);
        j += (k - j) * h;
        j += (0.75F - j) * 0.04F;
        return Math.max(0.0F, Math.min(1.0F, j));
    }

    private static void common(RenderTarget renderTarget) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        set1i("uScene", 0);
        set1i("uDepth", 1);
        inv.get(m16);
        setMat4("uInvViewProj", m16);
        vp.get(m16);
        setMat4("uViewProj", m16);
        set3f(
                "uCamPos",
                (float) (vec3.x % 2048.0),
                (float) (vec3.y % 2048.0),
                (float) (vec3.z % 2048.0));
        set3f("uLightDir", lx, ly, lz);
        set3f("uLightCol", lin(lcol[0]), lin(lcol[1]), lin(lcol[2]));
        set1f("uDay", day);
        set2f("uTexel", 1.0F / renderTarget.width, 1.0F / renderTarget.height);
        set1f("uTime", seconds());
        set4f("uSunScreen", sux, suy, onScreen, strength * (sunUp ? 1.0F : 0.35F));
    }

    private static float seconds() {
        return (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0);
    }

    private static void loUniforms() {
        WorldShaders.Look look = WorldShaders.look(WorldShaders.preset());
        String string = WorldShaders.quality();
        float f = smooth(0.2F, 0.8F, outdoors) * (!inFluid && !otherDim ? 1.0F : 0.0F);
        set1f("uShadowK", look.shadows() * WorldShaders.shadows());
        set1f("uRayK", look.rays() * WorldShaders.godRays() * (inFluid ? 0.0F : 1.0F));
        set1f("uFogK", look.fog() * WorldShaders.fog() * f);
        set1f("uFogH", WorldShaders.fogHeight());
        set1f("uFogStart", WorldShaders.fogStart());
        set1f("uDrift", WorldShaders.fogDrift());
        set1f("uAoK", WorldShaders.ambientOcclusion());
        set1f("uAirK", 0.0012F * (1.0F + 2.5F * rain) * (otherDim ? 0.0F : 1.0F));
        set1f("uCone", 0.022F * WorldShaders.softness());
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        set1f("uFogBase", (float) (Math.min(62.0, vec3.y - 3.6) - vec3.y));
        set1i("uMood", mood);
        set1i("uCaustic", 9);
        String string1 = "uFogSteps";
        byte b;
        if (mood == 1) {
            switch (string) {
                case "Low":
                    b = 10;
                    break;
                case "Medium":
                    b = 14;
                    break;
                case "Ultra":
                    b = 24;
                    break;
                default:
                    b = 18;
            }
        } else {
            switch (string) {
                case "Low":
                    b = 6;
                    break;
                case "Medium":
                    b = 8;
                    break;
                case "Ultra":
                    b = 14;
                    break;
                default:
                    b = 10;
            }
        }

        set1i(string1, b);
        string1 = "uRaySteps";

        set1i(
                string1,
                switch (string) {
                    case "Low" ->
                            10;
                    case "Medium" ->
                            12;
                    case "Ultra" ->
                            22;
                    default -> 16;
                });
        string1 = "uShadowRays";

        set1i(
                string1,
                switch (string) {
                    case "Low" ->
                            1;
                    case "Medium" ->
                            2;
                    case "Ultra" ->
                            4;
                    default -> 3;
                });
        set2f("uLoTexel", 1.0F / loW, 1.0F / loH);
        set1i("uNoise3", 5);
    }

    private static void shadowUniforms(float[] f, int i) {
        set1i("uShadowVol", i);
        set1i("uShadowTop", 4);
        if (f == null) {
            set1i("uSvOn", 0);
        } else {
            set1i("uSvOn", 1);
            set3f("uSvOrigin", f[0], f[1], f[2]);
            set3f("uSvWrap", f[3], f[4], f[5]);
            set3f("uSvSize", 96.0F, 64.0F, 96.0F);
            set1f("uSvBaseY", f[6]);
            set1f("uSvTopH", f[7]);
            set1f("uSvEdge", 48.0F);
            String string = "uSvSteps";

            set1i(
                    string,
                    switch (WorldShaders.quality()) {
                        case "Low" ->
                                56;
                        case "Medium" ->
                                80;
                        case "Ultra" ->
                                160;
                        default -> 112;
                    });
        }
    }

    private static void worldUniforms(float[] f, boolean bl) {
        WorldShaders.Look look = WorldShaders.look(WorldShaders.preset());
        set3f("uSunCol", sunC[0], sunC[1], sunC[2]);
        set3f("uSkyUp", skyUp[0], skyUp[1], skyUp[2]);
        set3f("uSkyHor", skyHor[0], skyHor[1], skyHor[2]);
        set3f("uBounce", bounce[0], bounce[1], bounce[2]);
        set3f("uBlockCol", 1.12F, 0.93F, 0.68F);
        set3f("uFogAmb", fogAmb[0], fogAmb[1], fogAmb[2]);
        set1f("uRelight", Math.min(1.0F, 0.9F * Math.min(1.2F, look.sun() * WorldShaders.sunLight())));
        set1f("uEmitK", 1.0F);
        set1f("uVSky", vSky);
        set1f("uVBlock", 1.5F);
        set1f("uVGamma", Math.max(0.0F, vGamma));
        set1f("uVsOpen", vsOpen);
        set1f("uShadowK", look.shadows() * WorldShaders.shadows());
        set1f("uCone", 0.022F * WorldShaders.softness());
        set1f("uDim", otherDim ? 1.0F : 0.0F);
        set1i("uMood", mood);
        set1i("uCaustic", 9);
        set1f("uCaustK", WorldShaders.caustics());
        set1f("uShaftK", look.rays() * WorldShaders.godRays());
        float[] g = rgb(WorldShaders.waterColor());
        float[] h = rgb(WorldShaders.deepColor());
        set3f("uWaterCol", lin(g[0]), lin(g[1]), lin(g[2]));
        set3f("uDeepCol", lin(h[0]), lin(h[1]), lin(h[2]));
        float i = !inFluid && !otherDim ? 1.0F : 0.0F;
        float j = look.fog() * WorldShaders.fog();
        set3f("uBetaR", 5.0E-4F * i, 9.0E-4F * i, 0.0019F * i);
        set1f("uBetaM", (5.0E-4F + 8.0E-4F * j) * (1.0F + 3.0F * rain) * i);
        set1f("uAtmoH", (float) (ClarityRenderUtils.getCameraPos().y - 62.0));
        set1i("uLightVol", 7);
        if (bl && f != null) {
            set1i("uLvOn", 1);
            set3f("uLvOrigin", f[0], f[1], f[2]);
            set3f("uLvWrap", f[3], f[4], f[5]);
            set3f("uLvSize", 48.0F, 32.0F, 48.0F);
        } else {
            set1i("uLvOn", 0);
        }
    }

    private static void compositeUniforms(boolean bl, boolean bl1) {
        WorldShaders.Look look = WorldShaders.look(WorldShaders.preset());
        set1i("uLoA", 2);
        set1i("uLoB", 3);
        set1i("uHeight", 4);
        set2f("uLoSize", loW, loH);
        set1i("uWorld", bl ? 1 : 0);
        set1f("uRayK", look.rays() * WorldShaders.godRays() * (inFluid ? 0.0F : 1.0F));
        set1f("uFogK", look.fog() * WorldShaders.fog());
        set1f("uFogSun", WorldShaders.fogTowardSun() ? 1.0F : 0.0F);
        Weather.Ground ground = WorldMood.ground(Weather.groundState(), seconds());
        set1f("uWet", ground.wet());
        set1f("uPuddles", ground.puddles());
        set1f("uRipples", ground.ripples());
        set1f("uGloss", ground.gloss());
        int i = Gloss.active() ? Math.max(ground.ssrSteps(), Gloss.steps()) : ground.ssrSteps();
        if (World.waterActive()) {
            i = Math.max(i, World.waterSteps());
        }

        set1i("uSsrSteps", i);
        if (World.waterActive()) {
            float[] p = World.waterState();
            set1f("uWaterK", p[0]);
            set2f("uWaterWind", p[1], p[2]);
            set1f("uWaterTime", p[3]);
        } else {
            set1f("uWaterK", 0.0F);
        }

        boolean bl2 = ground.puddles() > 0.01F && ground.wet() > 0.05F;
        if (bl2) {
            Ripples.puddleSteps(ground.puddles(), ground.wet());
        }

        if (!World.waterActive() && !bl2) {
            set1i("uWakeN", 0);
        } else {
            int j = Ripples.data(wakeA, wakeY);
            set1i("uWakeN", j);
            int k = u("uWake");
            if (k >= 0 && j > 0) {
                GL20.glUniform4fv(k, Arrays.copyOf(wakeA, j * 4));
            }

            int l = u("uWakeY");
            if (l >= 0 && j > 0) {
                GL20.glUniform1fv(l, Arrays.copyOf(wakeY, j));
            }
        }

        float[] q = Gloss.state();
        set1f("uGlossK", q[0]);
        set1f("uGlossGrain", q[1]);
        set1f("uGlossWalls", q[2]);
        set1f("uGlossDark", q[3]);
        lightModeUniforms();
        float r = StreetLights.night(day);
        float s = (0.25F + 0.75F * day) * (1.0F - 0.95F * StreetLights.nightLinear(day));
        set3f("uSkyZenith", lin(0.3F) * s + 0.004F, lin(0.34F) * s + 0.005F, lin(0.4F) * s + 0.01F);
        set3f("uSkyHorizon", lin(0.52F) * s + 0.006F, lin(0.56F) * s + 0.007F, lin(0.62F) * s + 0.012F);
        float[] f = rgb(ground.tint());
        set3f("uWaterTint", f[0], f[1], f[2]);
        float[] g = GpuFx.heightmapInfo();
        set2f("uHmOff", g[0], g[1]);
        set1f("uHmCamY", g[2]);
        set1f("uHmSize", g[3]);
        set1i("uUseHeight", bl1 ? 1 : 0);
        set1f("uCover", ground.cover());
        float[] h = ground.coverCol();
        set3f("uCoverCol", lin(h[0]), lin(h[1]), lin(h[2]));
        set1i("uCoverKind", ground.coverKind());
        set1f("uSparkle", ground.sparkle());
        set1f("uCoverSides", ground.sides());
        set1f("uBlueShadows", ground.blueShadows());
        set2f("uWindDir", ground.windX(), ground.windZ());
        set1f("uRainTime", ground.rainTime());
        set1f("uRainSpeed", ground.rainSpeed());
        set1f("uRainDensity", ground.rainDensity());
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        long m = (long) Math.floor(vec3.x / 0.5);
        long o = (long) Math.floor(vec3.z / 0.5);
        set2f("uRainCell", (float) Math.floorMod(m, 65536L), (float) Math.floorMod(o, 65536L));
        set2f("uRainFrac", (float) (vec3.x - m * 0.5), (float) (vec3.z - o * 0.5));
        set2f("uWindVel", ground.windVX(), ground.windVZ());
        set1f("uFreeze", ground.freeze());
        set1f("uHaze", ground.haze());
        float[] t = ground.hazeCol();
        set3f("uHazeCol", lin(t[0]), lin(t[1]), lin(t[2]));
        set1f("uMist", ground.mist());
        set1f("uMistHeight", ground.mistHeight());
        set1f("uMistDrift", ground.mistDrift());
        float[] u = ground.mistCol();
        set3f("uMistCol", lin(u[0]), lin(u[1]), lin(u[2]));
        set1f("uFlash", ground.flash());
        float[] n = ground.flashCol();
        set3f("uFlashCol", lin(n[0]), lin(n[1]), lin(n[2]));
        set1f("uRainNow", Weather.rainNow());
        streetLightUniforms(r);
    }

    private static void lightModeUniforms() {
        set1i("uLightVol", 7);
        float[] f = Fullbright.shaderActive() ? LightVolume.info() : null;
        if (f == null) {
            set1i("uLightMode", 0);
        } else {
            Fullbright.Light light = Fullbright.light();
            set1i("uLightMode", light.mode());
            set3f("uLvOrigin", f[0], f[1], f[2]);
            set3f("uLvWrap", f[3], f[4], f[5]);
            set3f("uLvSize", 48.0F, 32.0F, 48.0F);
            set1f("uSkyBright", light.skyBright());
            set1f("uUserGamma", light.userGamma());
            set3f("uTorchPos", light.pos()[0], light.pos()[1], light.pos()[2]);
            set3f("uTorchDir", light.dir()[0], light.dir()[1], light.dir()[2]);
            set3f(
                    "uTorchCol",
                    lin(light.col()[0]) * light.power(),
                    lin(light.col()[1]) * light.power(),
                    lin(light.col()[2]) * light.power());
            set1f("uTorchRange", light.range());
            set1f("uTorchSpill", light.spill());
            set1f("uTorchHot", light.hot());
            set1f("uTorchShadows", light.shadows());
            set1f("uMoonFloor", light.moonFloor());
            set3f("uMoonTint", light.moonTint()[0], light.moonTint()[1], light.moonTint()[2]);
        }
    }

    private static void streetLightUniforms(float f) {
        StreetLights streetLights = StreetLights.INSTANCE;
        boolean bl = StreetLights.active();
        set1f("uNight", bl ? f : 0.0F);
        set1i("uLampCount", bl ? streetLights.lampCount() : 0);
        if (bl) {
            float g = (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0);
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0) {
                streetLights.setAspect((float) renderTarget.height / renderTarget.width);
            }

            uploadLamps(streetLights.frameData(vp, g));
            set1i("uLampCount", streetLights.visibleCount());
            int i = u("uAirRect[0]");
            int j = u("uLightRect[0]");
            if (i < 0) {
                i = u("uAirRect");
            }

            if (j < 0) {
                j = u("uLightRect");
            }

            if (i >= 0) {
                GL20.glUniform4fv(i, streetLights.airRects());
            }

            if (j >= 0) {
                GL20.glUniform4fv(j, streetLights.lightRects());
            }

            bindTex(6, lampTex, samplerNearest);
            set1i("uLampTex", 6);
            set1f("uLampReach", streetLights.reach());
            set1f("uSkyNight", streetLights.darkenSky() ? streetLights.skyDarkness() : 0.0F);
            set1f("uKeepBright", streetLights.keepBright() ? 1.0F : 0.0F);
            float[] h = streetLights.moonRgb();
            set3f("uMoonCol", h[0], h[1], h[2]);
            set1i("uPoleStyle", streetLights.styleIndex());
            set1f("uLampRadius", streetLights.radius());
            set1f("uConeCos", (float) Math.cos(Math.toRadians(streetLights.coneAngle())));
            set1f("uConeSoft", streetLights.softness());
            set1f(
                    "uArmLen",
                    streetLights.poleStyle().equals("Classic") ? 0.0F : streetLights.armLength());
            set1f("uBeams", streetLights.beams() ? streetLights.beamStrength() : 0.0F);
            set1f("uDust", streetLights.dust());
            set1f("uFogBoost", streetLights.fogBoost());
            set1f("uGlare", streetLights.glare() ? 1.0F : 0.0F);
            set1f("uStreaks", streetLights.streaks());
            set1f("uLampWet", streetLights.wetReflections());
        }
    }

    private static void uploadLamps(float[] f) {
        byte b = 8;
        byte c = 64;
        if (lampBuf == null) {
            lampBuf = MemoryUtil.memAllocFloat(b * c * 4);
        }

        lampBuf.clear();
        lampBuf.put(f, 0, b * c * 4).flip();
        GlStateManager._activeTexture(33990);
        int i = GL11.glGetInteger(35055);
        int j = GL11.glGetInteger(3317);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3317, 4);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        boolean bl = lampTex == 0;
        if (bl) {
            lampTex = GL11.glGenTextures();
        }

        GL11.glBindTexture(3553, lampTex);
        if (bl) {
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 34836, b, c, 0, 6408, 5126, lampBuf);
        } else {
            GL11.glTexSubImage2D(3553, 0, 0, 0, b, c, 6408, 5126, lampBuf);
        }

        GL11.glPixelStorei(3317, j);
        GL11.glPixelStorei(3314, k);
        GL11.glPixelStorei(3316, l);
        GL11.glPixelStorei(3315, m);
        GL15.glBindBuffer(35052, i);
    }

    public static float dayFactor() {
        return day;
    }

    private static boolean ensureHdr(int i, int j) {
        if (hdrFbo != 0 && hdrW == i && hdrH == j) {
            return true;
        }

        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        boolean bl = true;

        try {
            if (hdrTex == 0) {
                hdrTex = GL11.glGenTextures();
                hdrFbo = GL30.glGenFramebuffers();
            }

            bl &= target(hdrTex, hdrFbo, i, j);
            int l = i;
            int m = j;

            for (int n = 0; n < 6; n++) {
                l = Math.max(1, l / 2);
                m = Math.max(1, m / 2);
                if (bloomTex[n] == 0) {
                    bloomTex[n] = GL11.glGenTextures();
                    bloomFbo[n] = GL30.glGenFramebuffers();
                }

                bl &= target(bloomTex[n], bloomFbo[n], l, m);
                bloomW[n] = l;
                bloomH[n] = m;
            }

            if (expoTex[0] == 0) {
                for (int o = 0; o < 2; o++) {
                    expoTex[o] = GL11.glGenTextures();
                    expoFbo[o] = GL30.glGenFramebuffers();
                    bl &= target(expoTex[o], expoFbo[o], 1, 1);
                    GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                    GL11.glClear(16384);
                }

                expoReset = true;
            }
        } finally {
            GL15.glBindBuffer(35052, k);
        }

        hdrW = bl ? i : 0;
        hdrH = bl ? j : 0;
        return bl;
    }

    private static boolean target(int i, int j, int k, int l) {
        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(i);
        GL11.glTexParameteri(3553, 33085, 0);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexImage2D(3553, 0, 34842, k, l, 0, 6408, 5126, (ByteBuffer) null);
        GL30.glBindFramebuffer(36160, j);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        return GL30.glCheckFramebufferStatus(36160) == 36053;
    }

    private static boolean ensureLo(int i, int j) {
        if (loFbo != 0 && loW == i && loH == j) {
            return true;
        }

        if (loTexA == 0) {
            loTexA = GL11.glGenTextures();
            loTexB = GL11.glGenTextures();
        }

        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);

        for (int l : new int[] {loTexA, loTexB}) {
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(l);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 34842, i, j, 0, 6408, 5126, (ByteBuffer) null);
        }

        GL15.glBindBuffer(35052, k);
        if (loFbo == 0) {
            loFbo = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, loFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, loTexA, 0);
        GL30.glFramebufferTexture2D(36160, 36065, 3553, loTexB, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        loW = bl ? i : 0;
        loH = bl ? j : 0;
        return bl;
    }

    private static boolean ensureResources(int i, int j) {
        if (program == 0 && !buildProgram()) {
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
            samplerLinear = sampler(9729);
            samplerNearest = sampler(9728);
        }

        if (readFbo == 0) {
            readFbo = GL30.glGenFramebuffers();
            attachedId = 0;
        }

        if (copyFbo != 0 && copyW == i && copyH == j) {
            return true;
        }

        if (copyTex == 0) {
            copyTex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(copyTex);
        GL11.glTexParameteri(3553, 33085, 0);
        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, k);
        if (copyFbo == 0) {
            copyFbo = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, copyFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        copyW = bl ? i : 0;
        copyH = bl ? j : 0;
        return bl;
    }

    private static int sampler(int i) {
        int j = GL33.glGenSamplers();
        GL33.glSamplerParameteri(j, 10241, i);
        GL33.glSamplerParameteri(j, 10240, i);
        GL33.glSamplerParameteri(j, 10242, 33071);
        GL33.glSamplerParameteri(j, 10243, 33071);
        return j;
    }

    private static boolean buildProgram() {
        try {
            String string = read("world.vsh");
            String string1 = read("common.glsl");
            String string2 = read("world.fsh");
            String string4 = String.valueOf(string2);
            String string3 = String.valueOf(string1);
            program = link(string, "#version 330 core\n#define CL_WORLD\n" + string3 + string4);
            String string6 = String.valueOf(string2);
            String string5 = String.valueOf(string1);
            worldRainProgram = link(string, "#version 330 core\n#define CL_WORLD\n#define CL_RAIN\n" + string5 + string6);
            String string8 = String.valueOf(string2);
            String string7 = String.valueOf(string1);
            rainProgram = link(string, "#version 330 core\n#define CL_RAIN\n" + string7 + string8);
            String string10 = String.valueOf(read("world_lo.fsh"));
            String string9 = String.valueOf(string1);
            loProgram = link(string, "#version 330 core\n" + string9 + string10);
            String string11 = String.valueOf(read("bloom_down.fsh"));
            downProgram = link(string, "#version 330 core\n" + string11);
            String string12 = String.valueOf(read("bloom_up.fsh"));
            upProgram = link(string, "#version 330 core\n" + string12);
            String string13 = String.valueOf(read("expo.fsh"));
            expoProgram = link(string, "#version 330 core\n" + string13);
            String string14 = String.valueOf(read("final.fsh"));
            finalProgram = link(string, "#version 330 core\n" + string14);
            String string15 = String.valueOf(read("caustic.fsh"));
            causticProgram = link(string, "#version 330 core\n" + string15);
            figureProgram = link(read("figure.vsh"), read("figure.fsh"));
            locs.clear();
            return true;
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    private static int link(String string, String string1) {
        int i = compile(35633, string);
        int j = compile(35632, string1);
        int k = GL20.glCreateProgram();
        GL20.glAttachShader(k, i);
        GL20.glAttachShader(k, j);
        GL20.glBindAttribLocation(k, 0, "Position");
        GL30.glBindFragDataLocation(k, 0, "fragColor");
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

    private static String read(String string) throws IOException {
        String string1 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(WorldShaderRenderer.class, "/assets/clarity/shaders/worldshader/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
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

    private static void set4f(String string, float f, float g, float h, float i) {
        int j = u(string);
        if (j >= 0) {
            GL20.glUniform4f(j, f, g, h, i);
        }
    }

    private static void setMat4(String string, float[] f) {
        int i = u(string);
        if (i >= 0) {
            GL20.glUniformMatrix4fv(i, false, f);
        }
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float lin(float f) {
        return (float) Math.pow(Math.max(f, 0.0F), 2.2);
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    public static void dispose() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            program = 0;
        }

        if (rainProgram != 0) {
            GL20.glDeleteProgram(rainProgram);
            rainProgram = 0;
        }

        LightVolume.close();
        ShadowVolume.close();
        if (loProgram != 0) {
            GL20.glDeleteProgram(loProgram);
            loProgram = 0;
        }

        for (int i :
                new int[] {
                    worldRainProgram,
                    downProgram,
                    upProgram,
                    expoProgram,
                    finalProgram,
                    causticProgram,
                    figureProgram
                }) {
            if (i != 0) {
                GL20.glDeleteProgram(i);
            }
        }

        figureProgram = 0;
        causticProgram = 0;
        finalProgram = 0;
        expoProgram = 0;
        upProgram = 0;
        downProgram = 0;
        worldRainProgram = 0;
        WorldMood.close();
        if (hdrTex != 0) {
            GL11.glDeleteTextures(hdrTex);
            GL30.glDeleteFramebuffers(hdrFbo);
            hdrFbo = 0;
            hdrTex = 0;
        }

        for (int j = 0; j < 6; j++) {
            if (bloomTex[j] != 0) {
                GL11.glDeleteTextures(bloomTex[j]);
                GL30.glDeleteFramebuffers(bloomFbo[j]);
                bloomTex[j] = bloomFbo[j] = 0;
            }
        }

        for (int k = 0; k < 2; k++) {
            if (expoTex[k] != 0) {
                GL11.glDeleteTextures(expoTex[k]);
                GL30.glDeleteFramebuffers(expoFbo[k]);
                expoTex[k] = expoFbo[k] = 0;
            }
        }

        hdrH = 0;
        hdrW = 0;
        expoReset = true;
        lastFrameNanos = 0L;
        if (loTexA != 0) {
            GL11.glDeleteTextures(loTexA);
            GL11.glDeleteTextures(loTexB);
            loTexB = 0;
            loTexA = 0;
        }

        if (loFbo != 0) {
            GL30.glDeleteFramebuffers(loFbo);
            loFbo = 0;
        }

        if (noise3 != 0) {
            GL11.glDeleteTextures(noise3);
            noise3 = 0;
        }

        loH = 0;
        loW = 0;
        if (copyTex != 0) {
            GL11.glDeleteTextures(copyTex);
            copyTex = 0;
        }

        if (copyFbo != 0) {
            GL30.glDeleteFramebuffers(copyFbo);
            copyFbo = 0;
        }

        if (readFbo != 0) {
            GL30.glDeleteFramebuffers(readFbo);
            readFbo = 0;
        }

        copyH = 0;
        copyW = 0;
    }
}
