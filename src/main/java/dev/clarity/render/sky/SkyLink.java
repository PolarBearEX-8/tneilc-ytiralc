package dev.clarity.render.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.visual.Fog;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.modules.visual.WorldShaders;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.SkyFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class SkyLink {
    private static final int FACE = 128;
    private static final int LEVELS = 8;
    private static final int DUST = 900;
    private static final float BOX = 64.0F;
    private static final float BOX_Y = 30.0F;
    private static final float[] SOLSTICE_SUN = new float[] {0.18F, 0.235F, 0.955F};
    private static boolean failed;
    private static int errors;
    private static Shader scene;
    private static int cubeTex;
    private static int cubeFbo;
    private static int copyTex;
    private static int copyFbo;
    private static int sceneFbo;
    private static int vao;
    private static int vbo;
    private static int samplerNearest;
    private static int samplerLinear;
    private static int samplerCube;
    private static int texW;
    private static int texH;
    private static int attachedId;
    private static int attachedW;
    private static int attachedH;
    private static int face;
    private static String lastPreset;
    private static long lastNanos;
    private static float outdoors = 1.0F;
    private static double feet = Double.NaN;
    private static long wantedAt = Long.MIN_VALUE;
    private static final SkyFx.Scene moves = new SkyFx.Scene();
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f inv = new Matrix4f();
    private static final Matrix4f proj = new Matrix4f();
    private static final Vector4f v4 = new Vector4f();
    private static final float[] m16 = new float[16];
    private static final float[][] FACES =
            new float[][] {
                {
                    0.0F, 0.0F, -1.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 1.0F,
                    0.0F, 0.0F, 0.0F
                },
                {
                    0.0F, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, -1.0F,
                    0.0F, 0.0F, 0.0F
                },
                {
                    1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F,
                    1.0F, 0.0F, 0.0F
                },
                {
                    1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F,
                    -1.0F, 0.0F, 0.0F
                },
                {
                    1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F,
                    0.0F, 1.0F, 0.0F
                },
                {
                    -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F,
                    0.0F, -1.0F, 0.0F
                }
            };

    private SkyLink() {}

    public static void apply() {
        if (!failed && !Unload.isUnloaded()) {
            boolean bl = SkyShaderRenderer.drawn();
            boolean bl1 = SkyFx.sceneLive();
            if (bl1 || bl && (SkyShaders.linkActive() || wanted())) {
                try {
                    run();
                } catch (Throwable throwable) {
                    if (++errors >= 30) {
                        failed = true;
                    }
                }
            } else {
                lastPreset = null;
            }
        }
    }

    public static void want() {
        wantedAt = System.nanoTime();
    }

    private static boolean wanted() {
        return wantedAt != Long.MIN_VALUE && System.nanoTime() - wantedAt < 500000000L;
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
                            long l = System.nanoTime();
                            float f =
                                    lastNanos == 0L
                                            ? 0.0F
                                            : Math.min(0.25F, (float) (l - lastNanos) / 1.0E9F);
                            boolean bl = lastNanos == 0L || l - lastNanos > 500000000L;
                            lastNanos = l;
                            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                            float g = 1.0F;
                            if (minecraft.level.dimension() == Level.OVERWORLD) {
                                g =
                                        smooth(
                                                0.13333334F,
                                                0.73333335F,
                                                minecraft.level.getBrightness(
                                                                LightLayer.SKY,
                                                                BlockPos.containing(
                                                                        vec3.x, vec3.y, vec3.z))
                                                        / 15.0F);
                            }

                            outdoors =
                                    bl ? g : outdoors + (g - outdoors) * Math.min(1.0F, f * 1.5F);
                            double d = minecraft.player.getY();
                            feet =
                                    !bl && !Double.isNaN(feet) && !(Math.abs(d - feet) > 24.0)
                                            ? feet + (d - feet) * Math.min(1.0F, f * 0.8F)
                                            : d;
                            boolean bl1 = SkyShaderRenderer.drawn();
                            boolean bl2 = bl1 && SkyShaders.linkActive();
                            SkyFx.collect(moves, vec3, vp);
                            boolean bl3 =
                                    moves.waves + moves.shocks + moves.pools > 0
                                            || moves.lens[3] != 0.0F;
                            String string = SkyShaders.preset();
                            boolean bl4 = bl || !string.equals(lastPreset);
                            lastPreset = string;

                            try (RawGlStateCapture rawGlStateCapture =
                                    RawGlStateCapture.capture()) {
                                if (!ensure(renderTarget.width, renderTarget.height)) {
                                    return;
                                }

                                if (!bl1 && !SkyShaderRenderer.prepareIdle()) {
                                    return;
                                }

                                int[] k = new int[4];

                                for (int m = 3; m >= 0; m--) {
                                    GlStateManager._activeTexture(33984 + m);
                                    k[m] = GL11.glGetInteger(35097);
                                }

                                GlStateManager._activeTexture(33987);
                                int p = GL11.glGetInteger(32873);
                                GlStateManager._activeTexture(33986);
                                int n = GL11.glGetInteger(34068);
                                boolean bl5 = GL11.glIsEnabled(34895);

                                try {
                                    GL11.glEnable(34895);
                                    GlStateManager._disableScissorTest();
                                    GlStateManager._disableDepthTest();
                                    GlStateManager._depthMask(false);
                                    GlStateManager._disableBlend();
                                    GlStateManager._disableCull();
                                    GL11.glColorMask(true, true, true, true);
                                    if (bl1 && !refreshCube(bl4)) {
                                        return;
                                    }

                                    if (!bl2 && !bl3) {
                                        return;
                                    }

                                    if (!attach(i, renderTarget.width, renderTarget.height)) {
                                        return;
                                    }

                                    copyFrame(renderTarget.width, renderTarget.height);
                                    GL30.glBindFramebuffer(36160, sceneFbo);
                                    GL11.glDrawBuffer(36064);
                                    GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                                    bind2D(0, copyTex, samplerLinear);
                                    bind2D(1, j, samplerNearest);
                                    GlStateManager._activeTexture(33986);
                                    GL11.glBindTexture(34067, cubeTex);
                                    GL33.glBindSampler(2, samplerCube);
                                    bind2D(
                                            3,
                                            SkyShaderRenderer.noiseTexture(),
                                            SkyShaderRenderer.noiseSampler());
                                    scene.bind();
                                    uniforms(
                                            string,
                                            vec3,
                                            renderTarget.width,
                                            renderTarget.height,
                                            bl1,
                                            bl2);
                                    GL30.glBindVertexArray(vao);
                                    GL11.glDrawArrays(4, 0, 3);
                                    GL30.glBindVertexArray(0);
                                    scene.unbind();
                                } finally {
                                    GlStateManager._activeTexture(33986);
                                    GL11.glBindTexture(34067, n);
                                    GlStateManager._activeTexture(33987);
                                    GlStateManager._bindTexture(p);

                                    for (int o = 0; o < 4; o++) {
                                        GL33.glBindSampler(o, k[o]);
                                    }

                                    GlStateManager._activeTexture(33984);
                                    if (!bl5) {
                                        GL11.glDisable(34895);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean refreshCube(boolean bl) {
        GL30.glBindFramebuffer(36160, cubeFbo);
        GL11.glDrawBuffer(36064);
        GL11.glViewport(0, 0, 128, 128);

        for (int i = 0; i < (bl ? 6 : 1); i++) {
            face = (face + 1) % 6;
            GL30.glFramebufferTexture2D(36160, 36064, 34069 + face, cubeTex, 0);
            if (!SkyShaderRenderer.drawInto(FACES[face], 0.015625F)) {
                return false;
            }
        }

        GlStateManager._activeTexture(33986);
        GL11.glBindTexture(34067, cubeTex);
        GL30.glGenerateMipmap(34067);
        return true;
    }

    private static void uniforms(String string, Vec3 vec3, int i, int j, boolean bl, boolean bl1) {
        float[][] f = tint();
        float[] g = f[0];
        float[] h = f[1];
        boolean bl2 = WorldShaders.active();
        float k = bl1 ? SkyShaders.linkStrength() * outdoors : 0.0F;
        scene.setUniform1i("uScene", 0);
        scene.setUniform1i("uDepth", 1);
        scene.setUniform1i("uSky", 2);
        scene.setUniform1i("uNoise", 3);
        scene.setUniformMatrix4f("uInvViewProj", inv.get(m16));
        scene.setUniform2f("uTexel", 1.0F / i, 1.0F / j);
        scene.setUniform3f("uCamMod", mod(vec3.x, 64.0), mod(vec3.y, 64.0), mod(vec3.z, 64.0));
        scene.setUniform3f("uCamBig", mod(vec3.x, 4096.0), mod(vec3.y, 4096.0), mod(vec3.z, 4096.0));
        scene.setUniform3f("uColor1", g[0], g[1], g[2]);
        scene.setUniform3f("uColor2", h[0], h[1], h[2]);
        scene.setUniform1f("uTime", SkyShaderRenderer.time());
        scene.setUniform1f("uRelight", k * (bl2 ? 0.6F : 1.0F));
        scene.setUniform1f("uGloss", k * SkyShaders.groundReflection());
        scene.setUniform1f("uMelt", Fog.active() ? 0.0F : k);
        scene.setUniform1f("uRange", SkyShaders.horizonMelt());
        scene.setUniform1f("uFloorLight", SkyShaders.lowestLight());
        scene.setUniform1f(
                "uDayGain",
                !bl2 && !fullbright() ? 1.0F + 3.0F * (1.0F - CosmeticRender.day()) : 1.0F);
        float l = SkyShaders.worldEffects() ? k : 0.0F;
        scene.setUniform1f("uProject", l * SkyShaders.skyOnTerrain());
        scene.setUniform1f("uShafts", l * SkyShaders.lightShafts());
        scene.setUniform1f(
                "uMist",
                Fog.active() ? 0.0F : Math.min(1.0F, outdoors) * l * SkyShaders.groundMist());
        scene.setUniform1f("uMistY", (float) (feet - vec3.y));
        float m = 0.0F;
        float n = 0.0F;
        float o = 0.0F;
        if ("Solstice".equals(string)) {
            v4.set(SOLSTICE_SUN[0], SOLSTICE_SUN[1], SOLSTICE_SUN[2], 0.0F).mul(vp);
            if (v4.w > 0.01F) {
                m = v4.x / v4.w * 0.5F + 0.5F;
                n = v4.y / v4.w * 0.5F + 0.5F;
                float p = Math.max(Math.abs(m - 0.5F), Math.abs(n - 0.5F));
                o = k * 1.15F * (1.0F - smooth(0.55F, 1.3F, p));
            }
        }

        scene.setUniform4f("uSun", m, n, o, (float) i / j);
        scene.setUniform3f(
                "uSunCol", g[0] * 0.45F + 0.55F, g[1] * 0.45F + 0.528F, g[2] * 0.45F + 0.495F);
        scene.setUniform1i("uSkyOn", bl ? 1 : 0);
        scene.setUniform1i("uWaves", moves.waves);
        scene.setUniform4fv("uWave", moves.wave);
        scene.setUniform4fv("uWaveK", moves.waveK);
        scene.setUniform4f("uLens", moves.lens[0], moves.lens[1], moves.lens[2], moves.lens[3]);
        scene.setUniform1i("uShocks", moves.shocks);
        scene.setUniform4fv("uShock", moves.shock);
        scene.setUniform1i("uPools", moves.pools);
        scene.setUniform4fv("uPool", moves.pool);
        scene.setUniform4fv("uPoolK", moves.poolK);
        scene.setUniform1f("uAspect", (float) i / j);
    }

    public static float[][] tint() {
        float[][] f = SkyShaderRenderer.drawn() ? SkyShaders.colors() : SkyShaders.themeBlend();
        return new float[][] {lin(f[0]), lin(f[1])};
    }

    public static float time() {
        return SkyShaderRenderer.time();
    }

    public static SkyLink.Env env(int i) {
        return new SkyLink.Env(i);
    }

    public static int grabFrame() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (!failed && renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
            int i = RawFramebufferUtil.getColorTextureId(renderTarget);
            if (i == 0) {
                return 0;
            }

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                if (ensure(renderTarget.width, renderTarget.height)
                        && attach(i, renderTarget.width, renderTarget.height)) {
                    copyFrame(renderTarget.width, renderTarget.height);
                    return copyTex;
                } else {
                    return 0;
                }
            } catch (Throwable throwable) {
                return 0;
            }
        } else {
            return 0;
        }
    }

    private static void copyFrame(int i, int j) {
        GlStateManager._disableScissorTest();
        GL30.glBindFramebuffer(36008, sceneFbo);
        GL11.glReadBuffer(36064);
        GL30.glBindFramebuffer(36009, copyFbo);
        GL11.glDrawBuffer(36064);
        GL30.glBlitFramebuffer(0, 0, i, j, 0, 0, i, j, 16384, 9728);
    }

    public static void drawDust() {
        if (!failed && !Unload.isUnloaded()) {
            if (SkyShaders.linkActive() && SkyShaders.worldEffects() && SkyShaderRenderer.drawn()) {
                float f = SkyShaders.dust() * outdoors;
                RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
                if (!(f <= 0.01F) && renderTarget != null && SkyShaderRenderer.projection(proj)) {
                    float g = Math.max(1.0F, Math.abs(proj.m11()) * renderTarget.height * 0.5F);
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    float[] h = lin(SkyShaders.colors()[0]);
                    WorldFx.drawInstanced(
                            "skydust",
                            900,
                            false,
                            0,
                            shader -> {
                                shader.setUniform1f("uTime", SkyShaderRenderer.time());
                                shader.setUniform1f("uAmount", f);
                                shader.setUniform1f("uFocal", g);
                                shader.setUniform3f(
                                        "uCamMod",
                                        mod(vec3.x, 64.0),
                                        mod(vec3.y, 30.0),
                                        mod(vec3.z, 64.0));
                                shader.setUniform2f("uBox", 64.0F, 30.0F);
                                shader.setUniform3f("uColor1", h[0], h[1], h[2]);
                            });
                }
            }
        }
    }

    private static boolean fullbright() {
        ModuleBase moduleBase = ModuleRegistry.get("Fullbright");
        return moduleBase != null && moduleBase.isEnabled();
    }

    private static boolean attach(int i, int j, int k) {
        if (i == attachedId && j == attachedW && k == attachedH) {
            return true;
        }

        GL30.glBindFramebuffer(36160, sceneFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        attachedId = bl ? i : 0;
        attachedW = j;
        attachedH = k;
        return bl;
    }

    private static boolean ensure(int i, int j) {
        if (scene == null) {
            scene = ShaderWarmup.claim("skylink", "scene");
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

        if (samplerNearest == 0) {
            samplerNearest = sampler(9728, 9728);
            samplerLinear = sampler(9729, 9729);
            samplerCube = sampler(9987, 9729);
        }

        if (cubeTex != 0 && texW == i && texH == j) {
            return true;
        }

        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);

        try {
            if (cubeTex == 0) {
                GlStateManager._activeTexture(33986);
                int l = GL11.glGetInteger(34068);
                cubeTex = GL11.glGenTextures();
                GL11.glBindTexture(34067, cubeTex);
                GL11.glTexParameteri(34067, 33084, 0);
                GL11.glTexParameteri(34067, 33085, 7);

                for (int m = 0; m < 6; m++) {
                    for (int n = 0; n < 8; n++) {
                        GL11.glTexImage2D(
                                34069 + m,
                                n,
                                32856,
                                128 >> n,
                                128 >> n,
                                0,
                                6408,
                                5121,
                                (ByteBuffer) null);
                    }
                }

                GL11.glBindTexture(34067, l);
                cubeFbo = GL30.glGenFramebuffers();
                sceneFbo = GL30.glGenFramebuffers();
                copyFbo = GL30.glGenFramebuffers();
                copyTex = GL11.glGenTextures();
            }

            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(copyTex);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
            GL30.glBindFramebuffer(36160, copyFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
            boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
            attachedId = 0;
            texW = bl ? i : 0;
            texH = bl ? j : 0;
            return bl;
        } finally {
            GL15.glBindBuffer(35052, k);
        }
    }

    private static void bind2D(int i, int j, int k) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, k);
    }

    private static int sampler(int i, int j) {
        int k = GL33.glGenSamplers();
        GL33.glSamplerParameteri(k, 10241, i);
        GL33.glSamplerParameteri(k, 10240, j);
        GL33.glSamplerParameteri(k, 10242, 33071);
        GL33.glSamplerParameteri(k, 10243, 33071);
        GL33.glSamplerParameteri(k, 32882, 33071);
        return k;
    }

    private static float mod(double d, double e) {
        double f = d % e;
        return (float) (f < 0.0 ? f + e : f);
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float[] lin(float[] f) {
        return new float[] {
            (float) Math.pow(Math.max(f[0], 0.0F), 2.2),
            (float) Math.pow(Math.max(f[1], 0.0F), 2.2),
            (float) Math.pow(Math.max(f[2], 0.0F), 2.2)
        };
    }

    public static void dispose() {
        try {
            if (scene != null) {
                scene.delete();
                scene = null;
            }

            for (int i : new int[] {cubeTex, copyTex}) {
                if (i != 0) {
                    GL11.glDeleteTextures(i);
                }
            }

            for (int j : new int[] {cubeFbo, copyFbo, sceneFbo}) {
                if (j != 0) {
                    GL30.glDeleteFramebuffers(j);
                }
            }

            for (int k : new int[] {samplerNearest, samplerLinear, samplerCube}) {
                if (k != 0) {
                    GL33.glDeleteSamplers(k);
                }
            }

            if (vbo != 0) {
                GL15.glDeleteBuffers(vbo);
            }

            if (vao != 0) {
                GL30.glDeleteVertexArrays(vao);
            }
        } catch (Throwable throwable) {
        }

        vao = 0;
        vbo = 0;
        samplerCube = 0;
        samplerLinear = 0;
        samplerNearest = 0;
        sceneFbo = 0;
        copyFbo = 0;
        cubeFbo = 0;
        copyTex = 0;
        cubeTex = 0;
        attachedId = 0;
        texH = 0;
        texW = 0;
        lastPreset = null;
        wantedAt = Long.MIN_VALUE;
        lastNanos = 0L;
        feet = Double.NaN;
    }

    public static final class Env implements AutoCloseable {
        private final int unit;
        private final int prevCube;
        private final int prevProbe;
        private final int prevS0;
        private final int prevS1;
        private final boolean on;
        private final boolean seamless;

        private Env(int i) {
            this.unit = i;
            SkyLink.want();
            boolean bl = SkyShaderRenderer.drawn();
            this.on = bl && SkyLink.cubeTex != 0 && SkyLink.lastPreset != null;
            if (!bl) {
                EnvProbe.touch();
            }

            this.seamless = GL11.glIsEnabled(34895);
            GL11.glEnable(34895);
            GlStateManager._activeTexture(33984 + i);
            this.prevCube = GL11.glGetInteger(34068);
            this.prevS0 = GL11.glGetInteger(35097);
            GL11.glBindTexture(34067, SkyLink.cubeTex);
            GL33.glBindSampler(i, SkyLink.samplerCube);
            GlStateManager._activeTexture(33985 + i);
            this.prevProbe = GL11.glGetInteger(32873);
            this.prevS1 = GL11.glGetInteger(35097);
            GlStateManager._bindTexture(this.on ? 0 : EnvProbe.texture());
            GL33.glBindSampler(i + 1, this.on ? 0 : EnvProbe.sampler());
            GlStateManager._activeTexture(33984);
        }

        public void set(Shader shader) {
            shader.setUniform1i("uSky", this.unit);
            shader.setUniform1i("uProbe", this.unit + 1);
            shader.setUniform1i("uSkyOn", this.on ? 1 : 0);
        }

        @Override
        public void close() {
            GlStateManager._activeTexture(33985 + this.unit);
            GlStateManager._bindTexture(this.prevProbe);
            GL33.glBindSampler(this.unit + 1, this.prevS1);
            GlStateManager._activeTexture(33984 + this.unit);
            GL11.glBindTexture(34067, this.prevCube);
            GL33.glBindSampler(this.unit, this.prevS0);
            GlStateManager._activeTexture(33984);
            if (!this.seamless) {
                GL11.glDisable(34895);
            }
        }

    }
}
