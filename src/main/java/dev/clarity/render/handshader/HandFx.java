package dev.clarity.render.handshader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.awt.Color;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyLink;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.SkyFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class HandFx {
    public static final HandFx HAND = new HandFx(false);
    public static final HandFx ESP = new HandFx(true);
    private int anchorCount;
    private final float[] anchorNow = new float[32];
    private final float[] anchorPrev = new float[32];
    private final boolean esp;
    private static Shader maskShader;
    private static Shader blurShader;
    private static Shader glowShader;
    private static Shader glassShader;
    private static Shader liquidShader;
    private static Shader outlineRows;
    private static Shader outlineShader;
    private static Shader cloakShader;
    private static Shader inkAdvect;
    private static Shader inkShader;
    private static Shader echoGrab;
    private static Shader echoShader;
    private static Shader skyShader;
    private static Shader lightShader;
    private final HandFx.Target inkA = new HandFx.Target();
    private final HandFx.Target inkB = new HandFx.Target();
    private final HandFx.Target outlineTarget = new HandFx.Target();
    private static Shader radianceAdvect;
    private static Shader radianceShader;
    private final HandFx.Target radA = new HandFx.Target();
    private final HandFx.Target radB = new HandFx.Target();
    private final HandFx.Target radGlow = new HandFx.Target();
    private final HandFx.Target radNear = new HandFx.Target();
    private static boolean initDone = false;
    private static boolean initFailed = false;
    private final HandFx.Target half1 = new HandFx.Target();
    private final HandFx.Target half2 = new HandFx.Target();
    private final HandFx.Target quarter1 = new HandFx.Target();
    private final HandFx.Target quarter2 = new HandFx.Target();
    private static int samplerLinear = 0;
    private static int samplerNearest = 0;
    private boolean bgValid = false;
    private int bgDiv = 2;
    public static final String[] PROGRAMS =
            new String[] {
                "fx_mask",
                "fx_blur",
                "glowfx",
                "glass",
                "liquidglass",
                "outline_rows",
                "outline",
                "cloak",
                "ink_advect",
                "ink",
                "radiance_advect",
                "radiance",
                "echo_grab",
                "echo",
                "sky",
                "light"
            };
    private long handSeenNanos = 0L;
    private static final int[] PREV_SAMPLER = new int[5];
    private float windX;
    private float windY;
    private float windVX;
    private float windVY;
    private float lastYaw;
    private float lastPitch;
    private boolean haveLook = false;
    private static final int ECHOES = 10;
    private final HandFx.Target[] echoes = new HandFx.Target[10];
    private final HandFx.Target[] echoGlow = new HandFx.Target[10];
    private final HandFx.Target echoTemp = new HandFx.Target();
    private final long[] echoAt = new long[10];
    private int echoHead = 0;
    private long echoLast = 0L;
    private long cloakLastNanos = 0L;
    private float cloakMotion = 0.0F;
    private static final Matrix4f handProj = new Matrix4f();
    private static final float[] skyMat = new float[16];
    private static final float[] axR = new float[3];
    private static final float[] axU = new float[3];
    private static final float[] axF = new float[3];
    private long inkLastNanos = 0L;
    private long radLastNanos = 0L;
    private static final long START = System.nanoTime();

    public static void espAnchors(int i, float[] f, float[] g) {
        ESP.anchorCount = Math.min(8, Math.max(0, i));
        System.arraycopy(f, 0, ESP.anchorNow, 0, 32);
        System.arraycopy(g, 0, ESP.anchorPrev, 0, 32);
    }

    private void anchors(Shader shader) {
        shader.setUniform1i("uAnchors", this.anchorCount);
        shader.setUniform4fv("uNow", this.anchorNow);
        shader.setUniform4fv("uPrev", this.anchorPrev);
    }

    private void stillWind() {
        if (this.anchorCount > 0) {
            this.windX = this.windY = this.windVX = this.windVY = 0.0F;
        }
    }

    private HandFx(boolean bl) {
        this.esp = bl;
    }

    public static boolean handles(String string) {
        return "Glass".equals(string)
                || "Glow".equals(string)
                || "Liquid Glass".equals(string)
                || "Radiance".equals(string)
                || "Outline".equals(string)
                || "Cloak".equals(string)
                || "Ink".equals(string)
                || "Echo".equals(string)
                || HandShaders.skyMode(string) >= 0;
    }

    private static boolean ensureInit() {
        if (initDone) {
            return true;
        }

        if (initFailed) {
            return false;
        }

        try {
            maskShader = ShaderWarmup.claim("hand", "fx_mask");
            blurShader = ShaderWarmup.claim("hand", "fx_blur");
            glowShader = ShaderWarmup.claim("hand", "glowfx");
            glassShader = ShaderWarmup.claim("hand", "glass");
            liquidShader = ShaderWarmup.claim("hand", "liquidglass");
            outlineRows = ShaderWarmup.claim("hand", "outline_rows");
            outlineShader = ShaderWarmup.claim("hand", "outline");
            cloakShader = ShaderWarmup.claim("hand", "cloak");
            inkAdvect = ShaderWarmup.claim("hand", "ink_advect");
            inkShader = ShaderWarmup.claim("hand", "ink");
            radianceAdvect = ShaderWarmup.claim("hand", "radiance_advect");
            radianceShader = ShaderWarmup.claim("hand", "radiance");
            echoGrab = ShaderWarmup.claim("hand", "echo_grab");
            echoShader = ShaderWarmup.claim("hand", "echo");
            skyShader = ShaderWarmup.claim("hand", "sky");
            lightShader = ShaderWarmup.claim("hand", "light");
            samplerLinear = makeSampler(9729);
            samplerNearest = makeSampler(9728);
            initDone = true;
        } catch (Exception exception) {
            initFailed = true;
        }

        return initDone;
    }

    private static int makeSampler(int i) {
        int j = GL33.glGenSamplers();
        GL33.glSamplerParameteri(j, 10241, i);
        GL33.glSamplerParameteri(j, 10240, i);
        GL33.glSamplerParameteri(j, 10242, 33071);
        GL33.glSamplerParameteri(j, 10243, 33071);
        return j;
    }

    private static int glassDiv(float f) {
        return HandShaders.getGlassBlur() * f <= 8.0F ? 2 : 4;
    }

    private boolean bindOut(RenderTarget renderTarget) {
        return this.esp
                ? StreamProofOverlay.bindWorldLayer(renderTarget)
                        || RawFramebufferUtil.bindDirect(renderTarget)
                : StreamProofOverlay.bindHandLayer(renderTarget)
                        || RawFramebufferUtil.bindDirect(renderTarget);
    }

    public static boolean skipFrame(String string) {
        return HAND.skip(string);
    }

    private boolean skip(String string) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean bl =
                minecraft == null
                        || minecraft.options == null
                        || minecraft.options.getCameraType().isFirstPerson()
                                && !minecraft.gui.hud.isHidden();
        long l = System.nanoTime();
        if (bl) {
            this.handSeenNanos = l;
            return false;
        } else {
            return !"Radiance".equals(string) && !"Ink".equals(string)
                    || l - this.handSeenNanos > 10000000000L;
        }
    }

    public static void captureBackground() {
        String string = HandShaders.getShader();
        HAND.bgValid = false;
        if (!HAND.skip(string)) {
            HAND.capture(string);
        }
    }

    public static void renderEsp(String string, RenderTarget renderTarget, int i, int j) {
        ESP.bgValid = false;
        ESP.capture(string);
        ESP.run(string, renderTarget, i, j);
    }

    private void capture(String string) {
        this.bgValid = false;
        boolean bl = "Liquid Glass".equals(string) || "Cloak".equals(string) || "Sky Glass".equals(string);
        if ("Glass".equals(string) || bl) {
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget != null
                    && renderTarget.width > 0
                    && renderTarget.height > 0
                    && ensureInit()) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    int i = bl ? 2 : glassDiv(renderTarget.height / 1080.0F);
                    HandFx.Target target = i == 2 ? this.half1 : this.quarter1;
                    if (ensure(target, renderTarget.width / i, renderTarget.height / i)) {
                        if (RawFramebufferUtil.bindDirect(renderTarget)) {
                            GlStateManager._disableScissorTest();
                            GL30.glBindFramebuffer(36009, target.fbo);
                            GL30.glBlitFramebuffer(
                                    0,
                                    0,
                                    renderTarget.width,
                                    renderTarget.height,
                                    0,
                                    0,
                                    target.w,
                                    target.h,
                                    16384,
                                    9729);
                            this.bgValid = true;
                            this.bgDiv = i;
                        }
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static void render(
            String string, RenderTarget renderTarget, RenderTarget renderTarget1) {
        HAND.run(
                string,
                renderTarget,
                RawFramebufferUtil.getColorTextureId(renderTarget1),
                RawFramebufferUtil.getDepthTextureId(renderTarget1));
    }

    private void run(String string, RenderTarget renderTarget, int i, int j) {
        if (ensureInit() && i != 0 && j != 0) {
            int k =
                    !"Radiance".equals(string)
                                    && !"Ink".equals(string)
                                    && HandShaders.skyMode(string) < 2
                            ? (!"Liquid Glass".equals(string)
                                            && !"Cloak".equals(string)
                                            && !"Echo".equals(string)
                                            && HandShaders.skyMode(string) < 0
                                    ? 3
                                    : 4)
                            : 5;
            int[] l = PREV_SAMPLER;

            for (int m = 0; m < k; m++) {
                GlStateManager._activeTexture(33984 + m);
                l[m] = GL11.glGetInteger(35097);
            }

            int r = 0;
            int n = 0;
            if (k > 4) {
                GlStateManager._activeTexture(33988);
                r = GL11.glGetInteger(32873);
            }

            if (k > 3) {
                GlStateManager._activeTexture(33987);
                n = GL11.glGetInteger(32873);
            }

            try {
                GlStateManager._disableBlend();
                GlStateManager._disableDepthTest();
                GlStateManager._disableScissorTest();
                GlStateManager._disableCull();
                bind(0, i, samplerLinear);
                bind(1, j, samplerNearest);
                int o = renderTarget.width;
                int p = renderTarget.height;
                float f = p / 1080.0F;
                switch (string) {
                    case "Glow":
                        this.glow(renderTarget, o, p, f);
                        break;
                    case "Glass":
                        this.glass(renderTarget, o, p, f);
                        break;
                    case "Liquid Glass":
                        this.liquidGlass(renderTarget, o, p, f);
                        break;
                    case "Radiance":
                        this.radiance(renderTarget, o, p, f);
                        break;
                    case "Outline":
                        this.outline(renderTarget, o, p, f);
                        break;
                    case "Cloak":
                        this.cloak(renderTarget, o, p, f);
                        break;
                    case "Ink":
                        this.ink(renderTarget, o, p, f);
                        break;
                    case "Echo":
                        this.echo(renderTarget, o, p, f);
                        break;
                    case "Sky Glass", "Sky Chrome":
                        this.sky(renderTarget, o, p, f, HandShaders.skyMode(string));
                        break;
                    case "Lumen", "Filament", "Eclipse":
                        this.light(renderTarget, o, p, f, HandShaders.skyMode(string) - 2);

                    default:
                        break;
                }
            } finally {
                for (int q = 0; q < k; q++) {
                    GL33.glBindSampler(q, l[q]);
                }

                if (k > 4) {
                    GlStateManager._activeTexture(33988);
                    GlStateManager._bindTexture(r);
                }

                if (k > 3) {
                    GlStateManager._activeTexture(33987);
                    GlStateManager._bindTexture(n);
                }

                GlStateManager._activeTexture(33984);
                this.bgValid = false;
            }
        }
    }

    private void glow(RenderTarget renderTarget, int i, int j, float f) {
        float g = Math.max(0.5F, HandShaders.getGlowRadius() * f / 1.6F);
        int k = g <= 6.0F ? 2 : 4;
        HandFx.Target target = k == 2 ? this.half1 : this.quarter1;
        HandFx.Target target1 = k == 2 ? this.half2 : this.quarter2;
        if (ensure(target, i / k, j / k) && ensure(target1, i / k, j / k)) {
            mask(target, i, j, k);
            blur(target, target1, g / k);
            if (this.bindOut(renderTarget)) {
                bind(2, target.tex, samplerLinear);
                int l = HandShaders.getGlowFxColor();
                glowShader.bind();
                glowShader.setUniform1i("ColorTexture", 0);
                glowShader.setUniform1i("DepthTexture", 1);
                glowShader.setUniform1i("GlowTexture", 2);
                glowShader.setUniform3f("glowColor", r(l), g(l), b(l));
                int m = HandShaders.getGlowInnerColor();
                glowShader.setUniform3f("glowInner", r(m), g(m), b(m));
                glowShader.setUniform1f("intensity", HandShaders.getGlowIntensity());
                Shader shader = glowShader;
                String string = "mode";

                shader.setUniform1i(
                        string,
                        switch (HandShaders.getGlowMode()) {
                            case "Item Colors" ->
                                    1;
                            case "Chroma" ->
                                    2;
                            default -> 0;
                        });
                glowShader.setUniform1f("time", time());
                glowShader.setUniform1f("pulse", HandShaders.getGlowPulse() ? 1.0F : 0.0F);
                ShaderHelper.drawFullScreenQuad();
                glowShader.unbind();
            }
        }
    }

    private void glass(RenderTarget renderTarget, int i, int j, float f) {
        if (this.bgValid) {
            int k = this.bgDiv;
            HandFx.Target target = k == 2 ? this.half1 : this.quarter1;
            HandFx.Target target1 = k == 2 ? this.half2 : this.quarter2;
            if (target.fbo != 0 && ensure(target1, target.w, target.h)) {
                float g = HandShaders.getGlassBlur() * f / k;
                if (g > 0.3F) {
                    blur(target, target1, g);
                }

                if (this.bindOut(renderTarget)) {
                    bind(2, target.tex, samplerLinear);
                    int l = HandShaders.getGlassTint();
                    glassShader.bind();
                    glassShader.setUniform1i("ColorTexture", 0);
                    glassShader.setUniform1i("DepthTexture", 1);
                    glassShader.setUniform1i("Background", 2);
                    glassShader.setUniform2f("texel", 1.0F / i, 1.0F / j);
                    glassShader.setUniform1f("pxScale", f);
                    glassShader.setUniform3f("tint", r(l), g(l), b(l));
                    glassShader.setUniform1f("tintAmount", HandShaders.getGlassTintAmount());
                    glassShader.setUniform1f("refraction", HandShaders.getGlassRefraction());
                    glassShader.setUniform1f("detail", HandShaders.getGlassDetail());
                    glassShader.setUniform1f("rim", HandShaders.getGlassRim());
                    ShaderHelper.drawFullScreenQuad();
                    glassShader.unbind();
                }
            }
        }
    }

    private void liquidGlass(RenderTarget renderTarget, int i, int j, float f) {
        if (this.bgValid && this.bgDiv == 2 && this.half1.fbo != 0) {
            if (ensure(this.half2, this.half1.w, this.half1.h)) {
                float g = HandShaders.getLiquidFrost() * f / 2.0F;
                if (g > 0.3F) {
                    blur(this.half1, this.half2, g);
                }

                int k = Math.max(1, i / 4);
                int l = Math.max(1, j / 4);
                if (ensure(this.quarter1, k, l) && ensure(this.quarter2, k, l)) {
                    mask(this.quarter1, i, j, 4);
                    blur(
                            this.quarter1,
                            this.quarter2,
                            Math.max(0.6F, HandShaders.getLiquidThickness() * f / 4.0F));
                    if (this.bindOut(renderTarget)) {
                        bind(2, this.half1.tex, samplerLinear);
                        bind(3, this.quarter1.tex, samplerLinear);
                        int m = HandShaders.getLiquidTint();
                        liquidShader.bind();
                        liquidShader.setUniform1i("ColorTexture", 0);
                        liquidShader.setUniform1i("DepthTexture", 1);
                        liquidShader.setUniform1i("Background", 2);
                        liquidShader.setUniform1i("Height", 3);
                        liquidShader.setUniform2f("texel", 1.0F / i, 1.0F / j);
                        liquidShader.setUniform2f("heightTexel", 1.0F / k, 1.0F / l);
                        liquidShader.setUniform1f("pxScale", f);
                        liquidShader.setUniform1f("refraction", HandShaders.getLiquidRefraction());
                        liquidShader.setUniform1f("dispersion", HandShaders.getLiquidDispersion());
                        liquidShader.setUniform3f("tint", r(m), g(m), b(m));
                        liquidShader.setUniform1f("tintAmount", HandShaders.getLiquidTintAmount());
                        liquidShader.setUniform1f("specular", HandShaders.getLiquidSpecular());
                        liquidShader.setUniform1f("detail", HandShaders.getLiquidDetail());
                        ShaderHelper.drawFullScreenQuad();
                        liquidShader.unbind();
                    }
                }
            }
        }
    }

    private void outline(RenderTarget renderTarget, int i, int j, float f) {
        float g = Math.max(0.5F, HandShaders.getOutlineThickness() * f);
        int k = (int) Math.ceil(g) + 1;
        if (ensure(this.outlineTarget, i, j)) {
            target(this.outlineTarget);
            outlineRows.bind();
            outlineRows.setUniform1i("DepthTexture", 1);
            outlineRows.setUniform1i("radius", k);
            ShaderHelper.drawFullScreenQuad();
            outlineRows.unbind();
            if (this.bindOut(renderTarget)) {
                bind(2, this.outlineTarget.tex, samplerNearest);
                int l = HandShaders.getOutlineColor();
                int m = HandShaders.getTintColor();
                outlineShader.bind();
                outlineShader.setUniform1i("ColorTexture", 0);
                outlineShader.setUniform1i("DepthTexture", 1);
                outlineShader.setUniform1i("RowDistance", 2);
                outlineShader.setUniform1i("radius", k);
                outlineShader.setUniform1f("thickness", g);
                outlineShader.setUniform3f("outlineColor", r(l), g(l), b(l));
                outlineShader.setUniform1i("tint", HandShaders.getTintEnabled() ? 1 : 0);
                outlineShader.setUniform3f("tintColor", r(m), g(m), b(m));
                outlineShader.setUniform1f("tintAmount", HandShaders.getTintAmount());
                ShaderHelper.drawFullScreenQuad();
                outlineShader.unbind();
            }
        }
    }

    private static boolean swinging() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return localPlayer != null
                && (localPlayer.isSwinging() && !WeaponModels.active()
                        || WeaponModels.swinging()
                        || localPlayer.isSwinging() && localPlayer.getSwingAnimation(1.0F) > 0.0F);
    }

    private void echo(RenderTarget renderTarget, int i, int j, float f) {
        long l = System.nanoTime();
        int k = HandShaders.getEchoCopies();
        int m = Math.max(1, i / 4);
        int n = Math.max(1, j / 4);
        float g = HandShaders.getEchoSoften() * f;
        float h = HandShaders.getEchoGlow();
        boolean bl = g > 0.4F;
        int o = Math.max(1, bl ? i / 2 : i * 3 / 4);
        int p = Math.max(1, bl ? j / 2 : j * 3 / 4);
        double d = HandShaders.getEchoFade() * 1.0E9;
        boolean bl1 = l - this.echoLast >= HandShaders.getEchoSpacing() * 1000000.0F * 0.95;
        if (bl1 && (!HandShaders.getEchoSwingOnly() || swinging())) {
            this.echoLast = l;
            this.echoHead = (this.echoHead + 1) % k;
            if (this.echoes[this.echoHead] == null) {
                this.echoes[this.echoHead] = new HandFx.Target();
                this.echoGlow[this.echoHead] = new HandFx.Target();
            }

            HandFx.Target target = this.echoes[this.echoHead];
            HandFx.Target target1 = this.echoGlow[this.echoHead];
            if (!ensure(target, o, p) || !ensure(target1, m, n) || !ensure(this.quarter2, m, n)) {
                return;
            }

            target(target);
            echoGrab.bind();
            echoGrab.setUniform1i("ColorTexture", 0);
            echoGrab.setUniform1i("DepthTexture", 1);
            echoGrab.setUniform2f("texel", 1.0F / i, 1.0F / j);
            ShaderHelper.drawFullScreenQuad();
            echoGrab.unbind();
            if (bl && ensure(this.echoTemp, o, p)) {
                blur(target, this.echoTemp, Math.max(0.6F, g / 2.0F));
            }

            if (h > 0.01F) {
                mask(target1, i, j, 4);
                float q = Math.max(1.2F, HandShaders.getEchoGlowSize() * f / 4.0F);
                blur(target1, this.quarter2, q);
            }

            this.echoAt[this.echoHead] = l;
        }

        boolean bl2 = false;

        for (int z = 0; z < k; z++) {
            bl2 |=
                    this.echoes[z] != null
                            && this.echoes[z].w == o
                            && this.echoes[z].h == p
                            && l - this.echoAt[z] < d;
        }

        if (bl2 && this.bindOut(renderTarget)) {
            GlStateManager._viewport(0, 0, i, j);
            GlStateManager._enableBlend();
            GlStateManager._blendFuncSeparate(770, 771, 1, 771);
            int[] ba = HandShaders.getEchoPair();
            boolean bl3 = "Rainbow".equals(HandShaders.getEchoColors());
            echoShader.bind();
            echoShader.setUniform1i("DepthTexture", 1);
            echoShader.setUniform1i("Snap", 2);
            echoShader.setUniform1i("Halo", 3);
            echoShader.setUniform1f("tintAmount", HandShaders.getEchoTint());
            echoShader.setUniform1f("glow", h);

            for (int r = 1; r <= k; r++) {
                int s = (this.echoHead + r) % k;
                HandFx.Target target2 = this.echoes[s];
                if (target2 != null && target2.w == o && target2.h == p) {
                    float t = (float) ((l - this.echoAt[s]) / d);
                    if (!(t >= 1.0F) && l != this.echoAt[s]) {
                        float u = k == 1 ? 0.0F : 1.0F - (r - 1.0F) / (k - 1.0F);
                        int v =
                                bl3
                                        ? Color.HSBtoRGB(
                                                (time() * 0.25F + u * 0.45F) % 1.0F, 0.7F, 1.0F)
                                        : 0;
                        float w = bl3 ? r(v) : r(ba[0]) + (r(ba[1]) - r(ba[0])) * u;
                        float x = bl3 ? g(v) : g(ba[0]) + (g(ba[1]) - g(ba[0])) * u;
                        float y = bl3 ? b(v) : b(ba[0]) + (b(ba[1]) - b(ba[0])) * u;
                        bind(2, target2.tex, samplerLinear);
                        bind(3, this.echoGlow[s].tex, samplerLinear);
                        echoShader.setUniform3f("tint", w, x, y);
                        echoShader.setUniform1f(
                                "opacity",
                                HandShaders.getEchoOpacity()
                                        * (1.0F - t)
                                        * (1.0F - t)
                                        * (1.0F - 0.45F * u));
                        ShaderHelper.drawFullScreenQuad();
                    }
                }
            }

            echoShader.unbind();
            GlStateManager._disableBlend();
        }
    }

    private void cloak(RenderTarget renderTarget, int i, int j, float f) {
        if (this.bgValid && this.bgDiv == 2 && this.half1.fbo != 0) {
            int k = Math.max(1, i / 4);
            int l = Math.max(1, j / 4);
            if (ensure(this.quarter1, k, l) && ensure(this.quarter2, k, l)) {
                mask(this.quarter1, i, j, 4);
                blur(this.quarter1, this.quarter2, Math.max(0.6F, 9.0F * f / 4.0F));
                long m = System.nanoTime();
                float g =
                        this.cloakLastNanos == 0L
                                ? 0.016666668F
                                : Math.max(
                                        0.001F,
                                        Math.min(
                                                (float) (m - this.cloakLastNanos) / 1.0E9F, 0.25F));
                if (this.cloakLastNanos == 0L || m - this.cloakLastNanos > 500000000L) {
                    this.windX = this.windY = this.windVX = this.windVY = 0.0F;
                    this.haveLook = false;
                }

                this.cloakLastNanos = m;
                this.updateWind(g, (float) i / j, 1.0F);
                this.stillWind();
                float h =
                        Math.min(
                                1.0F,
                                (float) Math.hypot(this.windVX, this.windVY) * 0.35F
                                        + (float) Math.hypot(this.windX, this.windY) * 0.8F);
                this.cloakMotion =
                        this.cloakMotion
                                + (h - this.cloakMotion)
                                        * (1.0F
                                                - (float)
                                                        Math.exp(
                                                                -g
                                                                        * (h > this.cloakMotion
                                                                                ? 14.0F
                                                                                : 3.0F)));
                if (this.bindOut(renderTarget)) {
                    bind(2, this.half1.tex, samplerLinear);
                    bind(3, this.quarter1.tex, samplerLinear);
                    cloakShader.bind();
                    this.anchors(cloakShader);
                    cloakShader.setUniform1i("DepthTexture", 1);
                    cloakShader.setUniform1i("Background", 2);
                    cloakShader.setUniform1i("Height", 3);
                    cloakShader.setUniform2f("texel", 1.0F / i, 1.0F / j);
                    cloakShader.setUniform2f("heightTexel", 1.0F / k, 1.0F / l);
                    cloakShader.setUniform1f("pxScale", f);
                    cloakShader.setUniform1f("distortion", HandShaders.getCloakDistortion());
                    cloakShader.setUniform1f("shimmer", HandShaders.getCloakShimmer());
                    cloakShader.setUniform1f("motion", this.cloakMotion);
                    cloakShader.setUniform1f("time", time());
                    ShaderHelper.drawFullScreenQuad();
                    cloakShader.unbind();
                }
            }
        }
    }

    private void sky(RenderTarget renderTarget, int i, int j, float f, int k) {
        if (!this.esp && SkyShaderRenderer.handProjection(handProj)) {
            if (k != 0 || this.bgValid && this.bgDiv == 2 && this.half1.fbo != 0) {
                int l = Math.max(1, i / 4);
                int m = Math.max(1, j / 4);
                if (ensure(this.quarter1, l, m) && ensure(this.quarter2, l, m)) {
                    mask(this.quarter1, i, j, 4);
                    blur(this.quarter1, this.quarter2, Math.max(0.8F, 11.0F * f / 4.0F));
                    if (this.bindOut(renderTarget)) {
                        bind(2, k == 1 ? this.quarter1.tex : this.half1.tex, samplerLinear);
                        bind(3, this.quarter1.tex, samplerLinear);
                        float[][] g = SkyLink.tint();
                        SkyShaderRenderer.cameraAxes(axR, axU, axF);

                        try (SkyLink.Env env = SkyLink.env(5)) {
                            skyShader.bind();
                            env.set(skyShader);
                            skyShader.setUniform1i("ColorTexture", 0);
                            skyShader.setUniform1i("DepthTexture", 1);
                            skyShader.setUniform1i("Background", 2);
                            skyShader.setUniform1i("Height", 3);
                            skyShader.setUniform1i("uMode", k);
                            skyShader.setUniformMatrix4f("uInvProj", handProj.invert().get(skyMat));

                            for (int n = 0; n < 3; n++) {
                                skyMat[n] = axR[n];
                                skyMat[4 + n] = axU[n];
                                skyMat[8 + n] = -axF[n];
                                skyMat[12 + n] = 0.0F;
                                skyMat[3 + n * 4] = 0.0F;
                            }

                            skyMat[15] = 1.0F;
                            skyShader.setUniformMatrix4f("uViewToWorld", skyMat);
                            skyShader.setUniform2f("texel", 1.0F / i, 1.0F / j);
                            skyShader.setUniform2f("heightTexel", 1.0F / l, 1.0F / m);
                            skyShader.setUniform1f("pxScale", f);
                            skyShader.setUniform1f("time", time());
                            skyShader.setUniform3f("uColor1", g[0][0], g[0][1], g[0][2]);
                            skyShader.setUniform3f("uColor2", g[1][0], g[1][1], g[1][2]);
                            skyShader.setUniform1f("uStrength", HandShaders.getSkyStrength());
                            skyShader.setUniform1f("uDetail", HandShaders.getSkyDetail());
                            skyShader.setUniform1f("uBend", HandShaders.getSkyBend());
                            skyShader.setUniform1f("uEdge", HandShaders.getSkyEdge());
                            ShaderHelper.drawFullScreenQuad();
                            skyShader.unbind();
                        }
                    }
                }
            }
        }
    }

    private void light(RenderTarget renderTarget, int i, int j, float f, int k) {
        if (!this.esp && SkyShaderRenderer.handProjection(handProj)) {
            int l = Math.max(1, i / 4);
            int m = Math.max(1, j / 4);
            if (ensure(this.quarter1, l, m)
                    && ensure(this.quarter2, l, m)
                    && ensure(this.radGlow, l, m)
                    && ensure(this.radNear, l, m)) {
                mask(this.quarter1, i, j, 4);
                blur(this.quarter1, this.quarter2, Math.max(0.8F, 11.0F * f / 4.0F));
                handProj.invert().get(skyMat);
                float[][] g = SkyLink.tint();
                bind(3, this.quarter1.tex, samplerLinear);
                target(this.radGlow);
                lightPass(0, k, i, j, l, m, g);
                copyInto(this.radGlow, this.radNear);
                blur(this.radGlow, this.quarter2, Math.max(0.7F, 5.0F * f / 4.0F));
                blur(this.radNear, this.quarter2, 34.0F * f / 4.0F);
                blur(this.radNear, this.quarter2, 34.0F * f / 4.0F);
                if (this.bindOut(renderTarget)) {
                    GlStateManager._activeTexture(33989);
                    int n = GL11.glGetInteger(32873);
                    int o = GL11.glGetInteger(35097);

                    try {
                        bind(4, this.radGlow.tex, samplerLinear);
                        bind(5, this.radNear.tex, samplerLinear);
                        lightPass(1, k, i, j, l, m, g);
                    } finally {
                        bind(5, n, o);
                    }

                    double d = time();
                    float h =
                            k == 1
                                    ? (float) (0.55 + 0.35 * Math.sin(d * 2.1) * Math.sin(d * 3.7))
                                    : (float) (0.75 + 0.12 * Math.sin(d * 1.3));
                    SkyFx.handLight(h * HandShaders.getLightWorld() * HandShaders.getSkyStrength());
                }
            }
        }
    }

    private static void lightPass(int i, int j, int k, int l, int m, int n, float[][] f) {
        lightShader.bind();
        lightShader.setUniform1i("uPass", i);
        lightShader.setUniform1i("uMode", j);
        lightShader.setUniform1i("ColorTexture", 0);
        lightShader.setUniform1i("DepthTexture", 1);
        lightShader.setUniform1i("Height", 3);
        lightShader.setUniform1i("Tight", 4);
        lightShader.setUniform1i("Wide", 5);
        lightShader.setUniformMatrix4f("uInvProj", skyMat);
        lightShader.setUniform2f("texel", 1.0F / k, 1.0F / l);
        lightShader.setUniform2f("heightTexel", 1.0F / m, 1.0F / n);
        lightShader.setUniform1f("time", time());
        lightShader.setUniform1f("uAspect", (float) k / l);
        lightShader.setUniform3f("uColor1", f[0][0], f[0][1], f[0][2]);
        lightShader.setUniform3f("uColor2", f[1][0], f[1][1], f[1][2]);
        lightShader.setUniform1f("uStrength", HandShaders.getSkyStrength());
        lightShader.setUniform1f("uDetail", HandShaders.getSkyDetail());
        lightShader.setUniform1f("uGlow", HandShaders.getLightGlow());
        lightShader.setUniform1f("uFlow", HandShaders.getLightFlow());
        ShaderHelper.drawFullScreenQuad();
        lightShader.unbind();
    }

    private void ink(RenderTarget renderTarget, int i, int j, float f) {
        int k = Math.max(1, i / 4);
        int l = Math.max(1, j / 4);
        boolean bl = this.inkA.w != k || this.inkA.h != l;
        if (ensure(this.quarter1, k, l)
                && ensure(this.quarter2, k, l)
                && ensure(this.inkA, k, l)
                && ensure(this.inkB, k, l)
                && ensure(this.radGlow, k, l)
                && ensure(this.radNear, k, l)) {
            long m = System.nanoTime();
            float g =
                    this.inkLastNanos == 0L
                            ? 0.016666668F
                            : (float) (m - this.inkLastNanos) / 1.0E9F;
            boolean bl1 = this.inkLastNanos == 0L || g > 0.5F || bl;
            this.inkLastNanos = m;
            g = Math.max(0.001F, Math.min(g, 0.05F));
            if (bl1) {
                clear(this.inkA);
                clear(this.inkB);
                this.windX = this.windY = this.windVX = this.windVY = 0.0F;
                this.haveLook = false;
            }

            this.updateWind(g, (float) i / j, 1.0F);
            this.stillWind();
            float h = this.windX * 0.35F;
            float n = this.windY * 0.35F;
            float o = (float) Math.hypot(h, n);
            if (o > 0.35F) {
                h *= 0.35F / o;
                n *= 0.35F / o;
            }

            mask(this.quarter1, i, j, 4);
            copyInto(this.quarter1, this.radNear);
            blur(this.radNear, this.quarter2, 16.0F);
            blur(this.radNear, this.quarter2, 16.0F);
            float p = HandShaders.getInkSmokeLength();
            target(this.inkB);
            bind(2, this.inkA.tex, samplerLinear);
            bind(3, this.quarter1.tex, samplerLinear);
            bind(4, this.radNear.tex, samplerLinear);
            inkAdvect.bind();
            this.anchors(inkAdvect);
            inkAdvect.setUniform1i("History", 2);
            inkAdvect.setUniform1i("Mask", 3);
            inkAdvect.setUniform1i("Near", 4);
            inkAdvect.setUniform1f("farDecay", (float) Math.exp(-g / 0.12F));
            inkAdvect.setUniform2f("wind", h, n);
            inkAdvect.setUniform1f("dt", g);
            inkAdvect.setUniform1f("decay", (float) Math.exp(-g / Math.max(0.05F, p / 2.5F)));
            inkAdvect.setUniform1f("amount", HandShaders.getInkSmokeAmount());
            inkAdvect.setUniform1f("time", time());
            inkAdvect.setUniform1f("aspect", (float) i / j);
            inkAdvect.setUniform2f("texel", 1.0F / k, 1.0F / l);
            inkAdvect.setUniform1f("spread", Math.min(1.2F, 0.6F * (float) Math.sqrt(g * 60.0F)));
            ShaderHelper.drawFullScreenQuad();
            inkAdvect.unbind();
            int q = this.inkA.tex;
            this.inkA.tex = this.inkB.tex;
            this.inkB.tex = q;
            int r = this.inkA.fbo;
            this.inkA.fbo = this.inkB.fbo;
            this.inkB.fbo = r;
            copyInto(this.quarter1, this.radGlow);
            blur(this.radGlow, this.quarter2, Math.max(0.5F, 3.0F * f));
            if (this.bindOut(renderTarget)) {
                bind(2, this.inkA.tex, samplerLinear);
                bind(3, this.radGlow.tex, samplerLinear);
                inkShader.bind();
                this.anchors(inkShader);
                inkShader.setUniform1i("ColorTexture", 0);
                inkShader.setUniform1i("DepthTexture", 1);
                inkShader.setUniform1i("InkTexture", 2);
                inkShader.setUniform1i("GlowTexture", 3);
                inkShader.setUniform2f("texel", 1.0F / k, 1.0F / l);
                inkShader.setUniform1f("aspect", (float) i / j);
                inkShader.setUniform1f("time", time());
                ShaderHelper.drawFullScreenQuad();
                inkShader.unbind();
            }
        }
    }

    private void radiance(RenderTarget renderTarget, int i, int j, float f) {
        int k = Math.max(1, i / 4);
        int l = Math.max(1, j / 4);
        boolean bl = this.radA.w != k || this.radA.h != l;
        if (ensure(this.quarter1, k, l)
                && ensure(this.quarter2, k, l)
                && ensure(this.radA, k, l)
                && ensure(this.radB, k, l)
                && ensure(this.radGlow, k, l)
                && ensure(this.radNear, k, l)) {
            long m = System.nanoTime();
            float g =
                    this.radLastNanos == 0L
                            ? 0.016666668F
                            : (float) (m - this.radLastNanos) / 1.0E9F;
            boolean bl1 = this.radLastNanos == 0L || g > 0.5F || bl;
            this.radLastNanos = m;
            g = Math.max(0.001F, Math.min(g, 0.05F));
            if (bl1) {
                clear(this.radA);
                clear(this.radB);
                this.windX = this.windY = this.windVX = this.windVY = 0.0F;
                this.haveLook = false;
            }

            this.updateWind(g, (float) i / j, 1.0F);
            this.stillWind();
            float h = this.windX * 0.3F;
            float n = this.windY * 0.3F;
            float o = (float) Math.hypot(h, n);
            if (o > 0.3F) {
                h *= 0.3F / o;
                n *= 0.3F / o;
            }

            mask(this.quarter1, i, j, 4);
            copyInto(this.quarter1, this.radNear);
            blur(this.radNear, this.quarter2, 16.0F);
            blur(this.radNear, this.quarter2, 16.0F);
            float p = HandShaders.getRadiancePlasmaLength();
            float q = (float) Math.exp(-g / Math.max(0.05F, p / 3.0F));
            float r = (float) Math.exp(-g / Math.max(0.03F, p / 4.0F));
            target(this.radB);
            bind(2, this.radA.tex, samplerLinear);
            bind(3, this.quarter1.tex, samplerLinear);
            bind(4, this.radNear.tex, samplerLinear);
            radianceAdvect.bind();
            this.anchors(radianceAdvect);
            radianceAdvect.setUniform1i("History", 2);
            radianceAdvect.setUniform1i("Mask", 3);
            radianceAdvect.setUniform1i("Near", 4);
            radianceAdvect.setUniform1f("farDecay", (float) Math.exp(-g / 0.07F));
            radianceAdvect.setUniform2f("wind", h, n);
            radianceAdvect.setUniform1f("dt", g);
            radianceAdvect.setUniform1f("decay", q);
            radianceAdvect.setUniform1f("heatDecay", r);
            radianceAdvect.setUniform1f("turbulence", HandShaders.getRadianceTurbulence());
            radianceAdvect.setUniform1f("amount", HandShaders.getRadiancePlasma());
            radianceAdvect.setUniform1f("time", time());
            radianceAdvect.setUniform1f("aspect", (float) i / j);
            radianceAdvect.setUniform2f("texel", 1.0F / k, 1.0F / l);
            radianceAdvect.setUniform1f(
                    "spread", Math.min(1.5F, 0.9F * (float) Math.sqrt(g * 60.0F)));
            ShaderHelper.drawFullScreenQuad();
            radianceAdvect.unbind();
            int s = this.radA.tex;
            this.radA.tex = this.radB.tex;
            this.radB.tex = s;
            int t = this.radA.fbo;
            this.radA.fbo = this.radB.fbo;
            this.radB.fbo = t;
            copyInto(this.quarter1, this.radGlow);
            blur(
                    this.radGlow,
                    this.quarter2,
                    Math.max(0.5F, HandShaders.getRadianceGlowSize() * f / 4.0F));
            if (this.bindOut(renderTarget)) {
                bind(2, this.radA.tex, samplerLinear);
                bind(3, this.radGlow.tex, samplerLinear);
                float[][] u = HandShaders.radianceColors();
                radianceShader.bind();
                this.anchors(radianceShader);
                radianceShader.setUniform1i("ColorTexture", 0);
                radianceShader.setUniform1i("DepthTexture", 1);
                radianceShader.setUniform1i("PlasmaTexture", 2);
                radianceShader.setUniform1i("GlowTexture", 3);
                radianceShader.setUniform3f("color1", u[0][0], u[0][1], u[0][2]);
                radianceShader.setUniform3f("color2", u[1][0], u[1][1], u[1][2]);
                radianceShader.setUniform1f("intensity", HandShaders.getRadianceIntensity());
                radianceShader.setUniform1f("handLight", HandShaders.getRadianceHandLight());
                radianceShader.setUniform1f("time", time());
                radianceShader.setUniform2f("texel", 1.0F / k, 1.0F / l);
                radianceShader.setUniform1f("aspect", (float) i / j);
                ShaderHelper.drawFullScreenQuad();
                radianceShader.unbind();
            }
        }
    }

    private static void copyInto(HandFx.Target target, HandFx.Target target1) {
        GL30.glBindFramebuffer(36008, target.fbo);
        GL30.glBindFramebuffer(36009, target1.fbo);
        GL30.glBlitFramebuffer(0, 0, target.w, target.h, 0, 0, target1.w, target1.h, 16384, 9728);
    }

    private void updateWind(float f, float g, float h) {
        Minecraft minecraft = Minecraft.getInstance();
        float i = 0.0F;
        float j = 0.0F;
        if (minecraft.player != null) {
            float k = minecraft.player.getYRot();
            float l = minecraft.player.getXRot();
            if (this.haveLook) {
                float m = Mth.wrapDegrees(k - this.lastYaw) / f;
                float n = (l - this.lastPitch) / f;
                float o = 1.428F;
                i -= (float) Math.toRadians(m) * o * 0.5F / g;
                j += (float) Math.toRadians(n) * o * 0.5F;
            }

            this.lastYaw = k;
            this.lastPitch = l;
            this.haveLook = true;
            Vec3 vec3 = minecraft.player.getDeltaMovement();
            double e = Math.toRadians(k);
            double d = -Math.cos(e) * vec3.x + -Math.sin(e) * vec3.z;
            i -= (float) d * 20.0F * 0.1F;
            j -= (float) vec3.y * 20.0F * 0.06F;
        }

        float q = 0.7F * h;
        i *= q;
        j *= q;
        float r = (float) Math.hypot(i, j);
        if (r > 1.6F) {
            i *= 1.6F / r;
            j *= 1.6F / r;
        }

        float s = 55.0F;
        float t = 6.5F;
        int u = Math.max(1, (int) Math.ceil(f * 240.0F));
        float v = f / u;

        for (int p = 0; p < u; p++) {
            this.windVX = this.windVX + ((i - this.windX) * 55.0F - this.windVX * 6.5F) * v;
            this.windVY = this.windVY + ((j - this.windY) * 55.0F - this.windVY * 6.5F) * v;
            this.windX = this.windX + this.windVX * v;
            this.windY = this.windY + this.windVY * v;
        }
    }

    private static void clear(HandFx.Target target) {
        target(target);
        GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GL11.glClear(16384);
    }

    private static void mask(HandFx.Target target, int i, int j, int k) {
        target(target);
        maskShader.bind();
        maskShader.setUniform1i("ColorTexture", 0);
        maskShader.setUniform1i("DepthTexture", 1);
        maskShader.setUniform2f("srcTexel", 1.0F / i, 1.0F / j);
        maskShader.setUniform1f("spread", k == 2 ? 0.5F : 1.0F);
        ShaderHelper.drawFullScreenQuad();
        maskShader.unbind();
    }

    private static void blur(HandFx.Target target, HandFx.Target target1, float f) {
        f = Math.min(f, 16.0F);
        blurShader.bind();
        blurShader.setUniform1i("Source", 2);
        blurShader.setUniform1f("sigma", f);
        target(target1);
        bind(2, target.tex, samplerLinear);
        blurShader.setUniform2f("direction", 1.0F / target.w, 0.0F);
        ShaderHelper.drawFullScreenQuad();
        target(target);
        bind(2, target1.tex, samplerLinear);
        blurShader.setUniform2f("direction", 0.0F, 1.0F / target1.h);
        ShaderHelper.drawFullScreenQuad();
        blurShader.unbind();
    }

    private static void target(HandFx.Target target) {
        GL30.glBindFramebuffer(36160, target.fbo);
        GL11.glDrawBuffer(36064);
        GlStateManager._viewport(0, 0, target.w, target.h);
    }

    private static void bind(int i, int j, int k) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, k);
        GlStateManager._activeTexture(33984);
    }

    private static boolean ensure(HandFx.Target target, int i, int j) {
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
        GL11.glTexImage2D(3553, 0, 34842, i, j, 0, 6408, 5126, (FloatBuffer) null);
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
        if (!bl) {}

        return bl;
    }

    private static float time() {
        return (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0);
    }

    private static float r(int i) {
        return (i >> 16 & 0xFF) / 255.0F;
    }

    private static float g(int i) {
        return (i >> 8 & 0xFF) / 255.0F;
    }

    private static float b(int i) {
        return (i & 0xFF) / 255.0F;
    }

    private static final class Target {
        int tex;
        int fbo;
        int w;
        int h;
    }
}
