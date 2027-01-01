package dev.clarity.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.clickgui.Canvas;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import dev.clarity.clickgui.NvgCanvas;
import dev.clarity.clickgui.RawGlState;
import dev.clarity.clickgui.Theme;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.menu.world.MenuWorld;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.Shader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

public final class MenuRenderer {
    private static final Identifier OVERLAY_ID =
            Identifier.fromNamespaceAndPath("clarity", "menu-overlay");
    private static final long START = System.nanoTime();
    private static long vg;
    private static NvgCanvas canvas;
    private static NVGLUFramebuffer fb;
    private static int fbW;
    private static int fbH;
    private static Shader bgShader;
    private static Shader compShader;
    private static boolean failed = false;
    private static boolean bgFailed = false;
    private static int vao = 0;
    private static int vbo = 0;
    private static final float BG_HZ = 30.0F;
    private static final float MARGIN = 0.03F;
    private static final int[] bgTex = new int[2];
    private static final int[] bgFbo = new int[2];
    private static int bgW = 0;
    private static int bgH = 0;
    private static int cur = 0;
    private static double t0 = 0.0;
    private static double t1 = 0.0;
    private static int lastStyle = -1;
    private static boolean bgValid = false;
    private static float parX = 0.0F;
    private static float parY = 0.0F;
    private static float spotX = 0.5F;
    private static float spotY = 0.5F;
    private static float spotA = 0.0F;
    private static long lastNanos = 0L;
    private static double shaderTime = 0.0;
    private static volatile long introStart = 0L;
    private static int[] tint = new int[] {8037111, 4020641};
    private static long tintAt = 0L;

    private MenuRenderer() {}

    public static boolean hasFailed() {
        return failed;
    }

    public static void startIntro() {
        introStart = MainMenu.introAnimation() ? System.nanoTime() : 0L;
    }

    private static float introSecs() {
        return introStart == 0L ? 99.0F : (float) (System.nanoTime() - introStart) / 1.0E9F;
    }

    public static float designScale() {
        Minecraft minecraft = Minecraft.getInstance();
        return Math.max(
                0.5F, Math.min(3.0F, Math.max(1, minecraft.getWindow().getHeight()) / 1080.0F));
    }

    public static float toDesign(double d) {
        Minecraft minecraft = Minecraft.getInstance();
        return (float) (d * minecraft.getWindow().getGuiScale() / designScale());
    }

    public static float time() {
        return (float) ((System.nanoTime() - START) / 1.0E9);
    }

    public static void render(
            GuiGraphicsExtractor guiGraphicsExtractor, float f, float g, MenuRenderer.Ui ui) {
        if (!failed) {
            Minecraft minecraft = Minecraft.getInstance();
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            if (i > 0 && j > 0) {
                float h = designScale();
                float k = i / h;
                float l = j / h;
                long m = System.nanoTime();
                float n = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float) (m - lastNanos) / 1.0E9F);
                lastNanos = m;
                shaderTime = shaderTime + n * MainMenu.speed();
                float o = MainMenu.parallax() ? f / k * 2.0F - 1.0F : 0.0F;
                float p = MainMenu.parallax() ? g / l * 2.0F - 1.0F : 0.0F;
                float q = 1.0F - (float) Math.exp(-n * 4.0F);
                parX = parX + (o - parX) * q;
                parY = parY + (p - parY) * q;
                boolean bl = f >= 0.0F && g >= 0.0F;
                float r = 1.0F - (float) Math.exp(-n * 9.0F);
                if (bl) {
                    spotX = spotX + (f / k - spotX) * r;
                    spotY = spotY + (1.0F - g / l - spotY) * r;
                }

                spotA = spotA + ((bl ? 1.0F : 0.0F) - spotA) * q;

                try (RawGlState rawGlState = RawGlState.capture()) {
                    ensure(minecraft, i, j);

                    for (int s = 0; s < 4; s++) {
                        GL33C.glBindSampler(s, 0);
                    }

                    boolean bl3 =
                            NightScene.on()
                                    && NightScene.render(i, j, h, n, parX, parY, themeTint()[0]);
                    int t = bl3 ? 0 : MainMenu.scene();
                    boolean bl1 =
                            t > 0 && MenuWorld.renderScene(i, j, n, parX, parY, themeTint()[0]);
                    boolean bl2 = !bl3 && !bl1 && drawBackgroundPass(i, j);
                    NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                    GL33C.glViewport(0, 0, fbW, fbH);
                    GL33C.glDisable(3089);
                    GL33C.glColorMask(true, true, true, true);
                    GL33C.glStencilMask(255);
                    GL33C.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
                    GL33C.glClearStencil(0);
                    GL33C.glClear(17408);
                    GL33C.glDisable(2929);
                    GL33C.glDisable(2884);
                    GL33C.glBindBuffer(35052, 0);
                    GL33C.glPixelStorei(3317, 1);
                    GL33C.glPixelStorei(3314, 0);
                    GL33C.glPixelStorei(3316, 0);
                    GL33C.glPixelStorei(3315, 0);

                    for (int u = 0; u < 4; u++) {
                        GL33C.glBindSampler(u, 0);
                    }

                    GL33C.glActiveTexture(33984);
                    if (bl3) {
                        NightScene.resolve(fb.fbo());
                    } else if (bl1) {
                        MenuWorld.composite(
                                i,
                                j,
                                Math.min(1.0F, Math.min(time(), introSecs()) / 1.6F),
                                MainMenu.cinematicBars());
                    } else if (bl2) {
                        composite(i, j);
                    }

                    NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                    canvas.begin(fbW, fbH);
                    NanoVG.nvgSave(vg);
                    NanoVG.nvgScale(vg, h, h);
                    ui.draw(canvas, k, l);
                    NanoVG.nvgRestore(vg);
                    NanoVG.nvgEndFrame(vg);
                    LaunchIntro.pass(fbW, fbH, h, themeTint()[0], MenuRenderer::fullscreenTriangle);
                    LaunchIntro.advance();
                } catch (Throwable throwable) {
                    failed = true;
                    return;
                }

                show(guiGraphicsExtractor, minecraft, GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA);
            }
        }
    }

    public static void bare(GuiGraphicsExtractor guiGraphicsExtractor, MenuRenderer.Ui ui) {
        if (!failed) {
            Minecraft minecraft = Minecraft.getInstance();
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            if (i > 0 && j > 0) {
                float f = designScale();

                try (RawGlState rawGlState = RawGlState.capture()) {
                    ensure(minecraft, i, j);

                    for (int k = 0; k < 4; k++) {
                        GL33C.glBindSampler(k, 0);
                    }

                    NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                    GL33C.glViewport(0, 0, fbW, fbH);
                    GL33C.glDisable(3089);
                    GL33C.glColorMask(true, true, true, true);
                    GL33C.glStencilMask(255);
                    GL33C.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
                    GL33C.glClearStencil(0);
                    GL33C.glClear(17408);
                    LaunchIntro.pass(fbW, fbH, f, themeTint()[0], MenuRenderer::fullscreenTriangle);
                    GL33C.glBindBuffer(35052, 0);
                    GL33C.glPixelStorei(3317, 1);
                    GL33C.glPixelStorei(3314, 0);
                    GL33C.glPixelStorei(3316, 0);
                    GL33C.glPixelStorei(3315, 0);
                    GL33C.glActiveTexture(33984);
                    NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                    canvas.begin(fbW, fbH);
                    NanoVG.nvgSave(vg);
                    NanoVG.nvgScale(vg, f, f);
                    ui.draw(canvas, i / f, j / f);
                    NanoVG.nvgRestore(vg);
                    NanoVG.nvgEndFrame(vg);
                } catch (Throwable throwable) {
                    Clarity.LOGGER.warn("[Clarity] launch animation failed", throwable);
                    failed = true;
                    return;
                }

                show(guiGraphicsExtractor, minecraft, GuiPipeline.TEXTURED);
            }
        }
    }

    private static void show(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Minecraft minecraft,
            GuiPipeline guiPipeline) {
        float f = minecraft.getWindow().getGuiScale();
        guiGraphicsExtractor.pose().pushMatrix();
        guiGraphicsExtractor.pose().scale(1.0F / f, 1.0F / f);
        guiGraphicsExtractor.blit(
                guiPipeline, OVERLAY_ID, 0, 0, 0.0F, fbH, fbW, fbH, fbW, -fbH, fbW, fbH);
        guiGraphicsExtractor.pose().popMatrix();
    }

    private static int style() {
        return switch (MainMenu.background()) {
            case "Grain" -> 1;
            case "Dots" -> 2;
            case "Aurora" -> 3;
            case "Nebula" -> 4;
            case "Contours" -> 5;
            case "Rain" -> 6;
            case "Bokeh" -> 7;
            default -> 0;
        };
    }

    private static boolean drawBackgroundPass(int i, int j) {
        if (bgFailed) {
            return false;
        }

        try {
            if (bgShader == null) {
                bgShader = new Shader("menu", "bg");
            }

            if (compShader == null) {
                compShader = new Shader("menu", "composite");
            }
        } catch (Exception exception) {
            bgFailed = true;
            return false;
        }

        int k = style();
        float f = k != 2 && k != 5 && k != 6 ? MainMenu.quality() : 1.0F;
        int l = Math.max(1, Math.round(i * f * 1.06F));
        int m = Math.max(1, Math.round(j * f * 1.06F));
        if (ensureBgTargets(l, m) || k != lastStyle) {
            bgValid = false;
        }

        lastStyle = k;
        double d = Math.max(0.001, MainMenu.speed()) / 30.0;
        double e = shaderTime;
        if (!bgValid) {
            t0 = Math.floor(e / d) * d;
            t1 = t0 + d;
            renderBg(cur ^ 1, t0, i, j, k, l, m);
            renderBg(cur, t1, i, j, k, l, m);
            bgValid = true;
        } else if (e >= t1) {
            if (e >= t1 + d) {
                bgValid = false;
                return drawBackgroundPass(i, j);
            }

            cur ^= 1;
            t0 = t1;
            t1 = t0 + d;
            renderBg(cur, t1, i, j, k, l, m);
        }

        return true;
    }

    private static void renderBg(int i, double d, int j, int k, int l, int m, int n) {
        GL33C.glBindFramebuffer(36160, bgFbo[i]);
        GL33C.glViewport(0, 0, m, n);
        GL33C.glDisable(3042);
        GL33C.glDisable(3089);
        bgShader.bind();
        bgShader.setUniform1f("uTime", (float) (d % 3600.0));
        bgShader.setUniform2f("uRes", j, k);
        bgShader.setUniform1f("uMargin", 0.03F);
        bgShader.setUniform1i("uStyle", l);
        fullscreenTriangle();
        bgShader.unbind();
    }

    private static void composite(int i, int j) {
        GL33C.glViewport(0, 0, i, j);
        GL33C.glDisable(3042);
        GL33C.glActiveTexture(33984);
        GL33C.glBindTexture(3553, bgTex[cur ^ 1]);
        GL33C.glActiveTexture(33985);
        GL33C.glBindTexture(3553, bgTex[cur]);
        GL33C.glActiveTexture(33984);
        float f = 1.06F;
        float g = (float) i / j;
        float h = (float) Math.max(0.0, Math.min(1.0, (shaderTime - t0) / (t1 - t0)));
        compShader.bind();
        compShader.setUniform1i("uBgA", 0);
        compShader.setUniform1i("uBgB", 1);
        compShader.setUniform1f("uMix", h);
        compShader.setUniform2f("uShift", parX * 0.025F / g / f, -parY * 0.025F / f);
        compShader.setUniform1f("uInvSpan", 1.0F / f);
        compShader.setUniform2f("uRes", i, j);
        compShader.setUniform1f("uTime", time());
        compShader.setUniform1f("uGrain", style() == 1 ? 0.09F : 0.018F);
        compShader.setUniform1f("uFade", Math.min(1.0F, Math.min(time(), introSecs()) / 1.2F));
        compShader.setUniform3f("uSpot", spotX, spotY, spotA * MainMenu.spotlight());
        int[] k = themeTint();
        compShader.setUniform3f(
                "uTint",
                (k[0] >> 16 & 0xFF) / 255.0F,
                (k[0] >> 8 & 0xFF) / 255.0F,
                (k[0] & 0xFF) / 255.0F);
        compShader.setUniform3f(
                "uTint2",
                (k[1] >> 16 & 0xFF) / 255.0F,
                (k[1] >> 8 & 0xFF) / 255.0F,
                (k[1] & 0xFF) / 255.0F);
        fullscreenTriangle();
        compShader.unbind();
        GL33C.glActiveTexture(33985);
        GL33C.glBindTexture(3553, 0);
        GL33C.glActiveTexture(33984);
        GL33C.glBindTexture(3553, 0);
    }

    private static int[] themeTint() {
        long l = System.nanoTime();
        if (l - tintAt > 250000000L) {
            tintAt = l;

            try {
                Map<String, String> map = new ConfigStore(GuiData.get()).theme();
                tint =
                        new int[] {
                            Theme.hex((String) map.get("accent"), 8037111),
                            Theme.hex((String) map.get("accent2"), 4020641)
                        };
            } catch (Throwable throwable) {
            }
        }

        return tint;
    }

    private static void fullscreenTriangle() {
        if (vao == 0) {
            vao = GL33C.glGenVertexArrays();
            vbo = GL33C.glGenBuffers();
            GL33C.glBindVertexArray(vao);
            GL33C.glBindBuffer(34962, vbo);
            GL33C.glBufferData(
                    34962,
                    new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                    35044);
            GL33C.glEnableVertexAttribArray(0);
            GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
        }

        GL33C.glBindVertexArray(vao);
        GL33C.glDrawArrays(4, 0, 3);
        GL33C.glBindVertexArray(0);
    }

    private static boolean ensureBgTargets(int i, int j) {
        if (bgFbo[0] != 0 && bgW == i && bgH == j) {
            return false;
        }

        GL33C.glActiveTexture(33984);
        GL33C.glBindBuffer(35052, 0);

        for (int k = 0; k < 2; k++) {
            if (bgTex[k] == 0) {
                bgTex[k] = GL33C.glGenTextures();
            }

            if (bgFbo[k] == 0) {
                bgFbo[k] = GL33C.glGenFramebuffers();
            }

            GL33C.glBindTexture(3553, bgTex[k]);
            GL33C.glTexImage2D(3553, 0, 33321, i, j, 0, 6403, 5121, (ByteBuffer) null);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
            GL33C.glTexParameteri(3553, 33085, 0);
            GL33C.glBindFramebuffer(36160, bgFbo[k]);
            GL33C.glFramebufferTexture2D(36160, 36064, 3553, bgTex[k], 0);
        }

        GL33C.glBindTexture(3553, 0);
        bgW = i;
        bgH = j;
        return true;
    }

    public static float parallaxX(float f) {
        return parX * f;
    }

    public static float parallaxY(float f) {
        return parY * f;
    }

    private static void ensure(Minecraft minecraft, int i, int j) {
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }

            ClarityFonts.loadInto(vg);
            canvas = new NvgCanvas(vg);
            canvas.setCrisp(true);
        }

        if (fb == null || fbW != i || fbH != j) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            fb = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (fb == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer failed");
            }

            fbW = i;
            fbH = j;
            GpuTexture gpuTexture = GlTextures.wrap("clarity-menu-overlay", fb.texture(), fbW, fbH);
            GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            GpuSampler gpuSampler =
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            Textures.register(
                    OVERLAY_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        }
    }

    public interface Ui {
        void draw(Canvas canvas, float f, float g);
    }
}
