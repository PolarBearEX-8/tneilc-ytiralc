package dev.clarity.clickgui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.nvg.BackdropBlur;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.render.GuiItems;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.Shader;
import dev.clarity.render.StreamProofOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.slf4j.Logger;

public final class ClickGuiRenderer {
    private static final Identifier OVERLAY_ID =
            Identifier.fromNamespaceAndPath("clarity", "clickgui-overlay");
    private static long vg;
    private static NvgCanvas canvas;
    private static final GuiGlass liquid = new GuiGlass();
    private static NVGLUFramebuffer fb;
    private static NVGLUFramebuffer snapFb;
    private static int fbW;
    private static int fbH;
    private static Shader bgShader;
    private static boolean failed = false;
    private static long renderedFrames;
    private static boolean bgFailed = false;
    private static final long START = System.nanoTime();
    private static int bgVao = 0;
    private static int bgVbo = 0;
    private static int sceneCopyTex = 0;
    private static int sceneCopyFbo = 0;
    private static int sceneReadFbo = 0;
    private static int sceneW = 0;
    private static int sceneH = 0;
    private static boolean sceneValid = false;
    private static int failStreak = 0;
    private static final int GIVE_UP_AFTER = 5;
    public static boolean overMenu = false;

    private ClickGuiRenderer() {}

    public static boolean hasFailed() {
        return failed;
    }

    public static long renderedFrames() {
        return renderedFrames;
    }

    public static void resetFailure() {
        failed = false;
        failStreak = 0;
    }

    public static void resetScene() {
        sceneValid = false;
    }

    public static void captureScene(ClickGui clickGui) {
        if (!failed) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                if (!clickGui.wantsScene()) {
                    sceneValid = false;
                } else {
                    try (RawGlState rawGlState = RawGlState.capture()) {
                        int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                        int j;
                        int k;
                        int l;
                        if (clickGui.blur() <= 0) {
                            j = i;
                            k = renderTarget.width;
                            l = renderTarget.height;
                        } else {
                            j =
                                    BackdropBlur.capture(
                                            i,
                                            renderTarget.width,
                                            renderTarget.height,
                                            clickGui.blur());
                            k = BackdropBlur.width();
                            l = BackdropBlur.height();
                        }

                        if (j == 0) {
                            sceneValid = false;
                        } else if (!ensureSceneCopy(k, l)) {
                            sceneValid = false;
                        } else {
                            GL33C.glBindFramebuffer(36008, sceneReadFbo);
                            GL33C.glFramebufferTexture2D(36008, 36064, 3553, j, 0);
                            GL33C.glBindFramebuffer(36009, sceneCopyFbo);
                            GL33C.glDisable(3089);
                            GL33C.glBlitFramebuffer(0, 0, k, l, 0, 0, k, l, 16384, 9728);
                            sceneValid = true;
                        }
                    } catch (Throwable throwable) {
                        sceneValid = false;
                    }
                }
            }
        }
    }

    private static boolean ensureSceneCopy(int i, int j) {
        if (sceneCopyFbo != 0 && sceneW == i && sceneH == j) {
            return true;
        }

        if (sceneCopyTex == 0) {
            sceneCopyTex = GL33C.glGenTextures();
        }

        if (sceneCopyFbo == 0) {
            sceneCopyFbo = GL33C.glGenFramebuffers();
        }

        if (sceneReadFbo == 0) {
            sceneReadFbo = GL33C.glGenFramebuffers();
        }

        GL33C.glActiveTexture(33984);
        GL33C.glBindBuffer(35052, 0);
        GL33C.glBindTexture(3553, sceneCopyTex);
        GL33C.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        GL33C.glTexParameteri(3553, 10241, 9729);
        GL33C.glTexParameteri(3553, 10240, 9729);
        GL33C.glTexParameteri(3553, 10242, 33071);
        GL33C.glTexParameteri(3553, 10243, 33071);
        GL33C.glTexParameteri(3553, 33085, 0);
        GL33C.glBindFramebuffer(36160, sceneCopyFbo);
        GL33C.glFramebufferTexture2D(36160, 36064, 3553, sceneCopyTex, 0);
        if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
            sceneH = 0;
            sceneW = 0;
            return false;
        } else {
            sceneW = i;
            sceneH = j;
            return true;
        }
    }

    public static float designScale(ClickGui clickGui) {
        Minecraft minecraft = Minecraft.getInstance();
        float f = Math.max(1, minecraft.getWindow().getHeight());
        return Math.max(0.55F, Math.min(2.4F, f / 900.0F))
                * Math.max(0.5F, Math.min(1.6F, clickGui.scale()));
    }

    public static void render(GuiGraphicsExtractor guiGraphicsExtractor, ClickGui clickGui) {
        if (!failed) {
            Minecraft minecraft = Minecraft.getInstance();
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            if (i > 0 && j > 0) {
                try (RawGlState rawGlState = RawGlState.capture()) {
                    ensure(minecraft, i, j);
                    int k = sceneValid ? sceneCopyTex : 0;
                    canvas.setGlassSource(k, sceneW, sceneH);
                    canvas.setCrisp(clickGui.crispText());
                    canvas.liquid = clickGui.liquidGlass() ? liquid : null;
                    liquid.refraction = clickGui.glassRefraction();
                    liquid.light = clickGui.theme().light;
                    float f = designScale(clickGui);
                    if (clickGui.snapshotRequest() != 0) {
                        boolean bl = false;

                        try {
                            NanoVGGL3.nvgluBindFramebuffer(vg, snapFb);
                            GL33C.glViewport(0, 0, fbW, fbH);
                            GL33C.glDisable(3089);
                            GL33C.glColorMask(true, true, true, true);
                            GL33C.glStencilMask(255);
                            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                            GL33C.glClearStencil(0);
                            GL33C.glClear(17408);
                            NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                            canvas.begin(fbW, fbH);
                            NanoVG.nvgSave(vg);
                            NanoVG.nvgScale(vg, f, f);
                            if (canvas.liquid != null) {
                                liquid.begin(fbW, fbH);
                            }

                            clickGui.renderSnapshot(canvas, i / f, j / f);
                            NanoVG.nvgRestore(vg);
                            if (canvas.liquid != null) {
                                liquid.render(k, snapFb.fbo(), fbW, fbH);
                                liquid.end();
                            }

                            NanoVG.nvgEndFrame(vg);
                            canvas.setSnapshot(snapFb.texture(), fbW, fbH);
                            bl = true;
                        } catch (Throwable throwable1) {
                        }

                        clickGui.snapshotTaken(bl);
                    }

                    NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                    GL33C.glViewport(0, 0, fbW, fbH);
                    GL33C.glDisable(3089);
                    GL33C.glColorMask(true, true, true, true);
                    GL33C.glStencilMask(255);
                    GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                    GL33C.glClearStencil(0);
                    GL33C.glClear(17408);
                    GL33C.glDisable(2929);
                    GL33C.glDisable(2884);
                    GL33C.glBindBuffer(35052, 0);
                    GL33C.glPixelStorei(3317, 1);
                    GL33C.glPixelStorei(3314, 0);
                    GL33C.glPixelStorei(3316, 0);
                    GL33C.glPixelStorei(3315, 0);

                    for (int l = 0; l < 4; l++) {
                        GL33C.glBindSampler(l, 0);
                    }

                    GL33C.glActiveTexture(33984);
                    if (clickGui.backgroundOn() && !overMenu) {
                        drawBackground(clickGui, k, i, j);
                    }

                    NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                    canvas.begin(fbW, fbH);
                    NanoVG.nvgSave(vg);
                    NanoVG.nvgScale(vg, f, f);
                    if (canvas.liquid != null) {
                        liquid.begin(fbW, fbH);
                    }

                    clickGui.render(canvas, i / f, j / f, System.nanoTime());
                    NanoVG.nvgRestore(vg);
                    if (canvas.liquid != null) {
                        liquid.render(k, fb.fbo(), fbW, fbH);
                        liquid.end();
                    }

                    NanoVG.nvgEndFrame(vg);
                    failStreak = 0;
                    renderedFrames++;
                } catch (Throwable throwable2) {
                    try {
                        if (vg != 0L) {
                            NanoVG.nvgCancelFrame(vg);
                        }
                    } catch (Throwable throwable) {
                    }

                    failStreak++;
                    if (failStreak == 1 || failStreak == 5) {
                        Logger logger = Clarity.LOGGER;
                        String string = String.valueOf(failStreak);
                        logger.error("[Clarity] ClickGUI frame failed to draw (" + string + " in a row)", throwable2);
                    }

                    if (failStreak >= 5) {
                        failed = true;
                    }

                    return;
                }

                if (!StreamProofOverlay.take(fb.texture(), 1)) {
                    float g = minecraft.getWindow().getGuiScale();
                    guiGraphicsExtractor.pose().pushMatrix();
                    guiGraphicsExtractor.pose().scale(1.0F / g, 1.0F / g);
                    guiGraphicsExtractor.blit(
                            GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                            OVERLAY_ID,
                            0,
                            0,
                            0.0F,
                            fbH,
                            fbW,
                            fbH,
                            fbW,
                            -fbH,
                            fbW,
                            fbH);
                    guiGraphicsExtractor.pose().popMatrix();
                    GuiItems.drawIcons(guiGraphicsExtractor, canvas.icons(), g);
                }
            }
        }
    }

    private static void drawBackground(ClickGui clickGui, int i, int j, int k) {
        if (!bgFailed) {
            try {
                if (bgShader == null) {
                    bgShader = new Shader("clickgui", "bg");
                }
            } catch (Exception exception) {
                bgFailed = true;
                return;
            }

            GL33C.glDisable(3042);
            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, i);
            bgShader.bind();
            bgShader.setUniform1i("uScene", 0);
            bgShader.setUniform1f(
                    "uTime", (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0));
            bgShader.setUniform1f("uOpen", clickGui.openProgress());
            bgShader.setUniform1f("uAspect", (float) j / k);
            bgShader.setUniform1f("uDim", clickGui.backgroundDim());
            bgShader.setUniform1i("uHasScene", i != 0 && !clickGui.blurWindowOnly() ? 1 : 0);
            int l = clickGui.bgAccent();
            int m = clickGui.bgAccent2();
            bgShader.setUniform3f(
                    "uAccent",
                    (l >> 16 & 0xFF) / 255.0F,
                    (l >> 8 & 0xFF) / 255.0F,
                    (l & 0xFF) / 255.0F);
            bgShader.setUniform3f(
                    "uAccent2",
                    (m >> 16 & 0xFF) / 255.0F,
                    (m >> 8 & 0xFF) / 255.0F,
                    (m & 0xFF) / 255.0F);
            Shader shader = bgShader;
            String string = "uStyle";

            shader.setUniform1i(
                    string,
                    switch (clickGui.background()) {
                        case "Nebula" ->
                                1;
                        case "Waves" ->
                                2;
                        case "Solid" ->
                                3;
                        case "Shadows" ->
                                4;
                        default -> 0;
                    });
            if (bgVao == 0) {
                bgVao = GL33C.glGenVertexArrays();
                bgVbo = GL33C.glGenBuffers();
                GL33C.glBindVertexArray(bgVao);
                GL33C.glBindBuffer(34962, bgVbo);
                GL33C.glBufferData(
                        34962,
                        new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                        35044);
                GL33C.glEnableVertexAttribArray(0);
                GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
            }

            GL33C.glBindVertexArray(bgVao);
            GL33C.glDrawArrays(4, 0, 3);
            GL33C.glBindVertexArray(0);
            bgShader.unbind();
        }
    }

    private static void ensure(Minecraft minecraft, int i, int j) {
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }

            ClarityFonts.loadInto(vg);
            canvas = new NvgCanvas(vg);
            canvas.iconSource = GuiItems::has;
        }

        if (fb == null || fbW != i || fbH != j) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            if (snapFb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, snapFb);
                snapFb = null;
            }

            canvas.forgetImages();
            fb = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (fb == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer failed");
            }

            snapFb = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (snapFb == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer (snapshot) failed");
            }

            fbW = i;
            fbH = j;
            GpuTexture gpuTexture = GlTextures.wrap("clarity-clickgui-overlay", fb.texture(), fbW, fbH);
            GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            GpuSampler gpuSampler =
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            Textures.register(
                    OVERLAY_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        }
    }
}
