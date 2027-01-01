package dev.clarity.clickgui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.Clarity;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

public final class Gui3DRenderer {
    private static long vg;
    private static NvgCanvas canvas;
    private static NVGLUFramebuffer fb;
    private static int fbW;
    private static int fbH;
    private static Shader shader;
    private static int vao;
    private static int sampler;
    private static boolean failed;
    private static double ax;
    private static double ay;
    private static double az;
    private static float[] dir = new float[] {0.0F, 0.0F, -1.0F};
    private static float vis;
    private static long lastNanos;
    private static float time;
    private static final Gui3DMath.Frame frame = new Gui3DMath.Frame();
    private static float[] invVp;
    private static float canvasW = 1.0F;
    private static float canvasH = 1.0F;
    private static double mouseX = -1.0;
    private static double mouseY = -1.0;
    private static boolean haveFrame;
    private static final Matrix4f VP = new Matrix4f();
    private static final float[] VP_ARR = new float[16];
    private static ClickGui gui;
    private static boolean active;
    private static boolean aiming;
    private static final boolean[] pressed = new boolean[8];
    static boolean cursorMode;
    private static float hoverX = -1.0F;
    private static float hoverY = -1.0F;

    private Gui3DRenderer() {}

    public static boolean hasFailed() {
        return failed;
    }

    public static boolean active() {
        return active && gui != null;
    }

    static ClickGui gui() {
        return gui;
    }

    public static void toggle() {
        if (active()) {
            close();
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null && !failed) {
                GuiData guiData = GuiData.get();
                gui = new ClickGui(guiData, new ConfigStore(guiData));
                Vec3 vec3 = minecraft.player.getViewVector(1.0F);
                dir = new float[] {(float) vec3.x, (float) vec3.y, (float) vec3.z};
                Vec3 vec31 = ClarityRenderUtils.getCameraPos();
                ax = vec31.x;
                ay = vec31.y;
                az = vec31.z;
                vis = 0.0F;
                lastNanos = 0L;
                haveFrame = false;
                aiming = false;
                Arrays.fill(pressed, false);
                mouseY = -1.0;
                mouseX = -1.0;
                active = true;
            }
        }
    }

    public static void close() {
        if (gui != null && !gui.closing) {
            gui.close();
        }
    }

    static boolean wantsKeyboard() {
        return gui != null
                && !gui.closing
                && (gui.focused != null || gui.listenModule != null || gui.listenSetting != null);
    }

    static void cursor(double d, double e) {
        mouseX = d;
        mouseY = e;
    }

    private static float[] pointerUv() {
        if (haveFrame && invVp != null) {
            float f = 0.0F;
            float g = 0.0F;
            if (cursorMode) {
                if (mouseX < 0.0) {
                    return null;
                }

                Minecraft minecraft = Minecraft.getInstance();
                float h = Math.max(1, minecraft.getWindow().getWidth());
                float i = Math.max(1, minecraft.getWindow().getHeight());
                f = (float) (mouseX / h * 2.0 - 1.0);
                g = (float) (1.0 - mouseY / i * 2.0);
            }

            return Gui3DMath.pick(invVp, f, g, frame);
        } else {
            return null;
        }
    }

    static float[] toGui(boolean bl) {
        float[] f = pointerUv();
        return f != null && (bl || !(Math.abs(f[0]) > 1.0F) && !(Math.abs(f[1]) > 1.0F))
                ? new float[] {(f[0] * 0.5F + 0.5F) * canvasW, (0.5F - f[1] * 0.5F) * canvasH}
                : new float[] {-10000.0F, -10000.0F};
    }

    static float[] toGui() {
        return toGui(false);
    }

    public static boolean onMouseButton(int i, int j) {
        if (!active() || i < 0 || i >= pressed.length) {
            return false;
        }

        if (j == 1) {
            if (aiming && !gui.closing) {
                float[] g = toGui(false);
                gui.mouseMove(g[0], g[1]);
                gui.mouseDown(g[0], g[1], i);
                pressed[i] = true;
                return true;
            } else {
                return false;
            }
        } else if (j == 0 && pressed[i]) {
            pressed[i] = false;
            float[] f = toGui(true);
            gui.mouseUp(f[0], f[1], i);
            return true;
        } else {
            return false;
        }
    }

    public static boolean onScroll(double d) {
        if (active() && aiming && d != 0.0) {
            float[] f = toGui(false);
            gui.scroll(f[0], f[1], (float) d);
            return true;
        } else {
            return false;
        }
    }

    static boolean closedOut(ClickGui clickGui) {
        return clickGui.closing && vis <= 0.01F;
    }

    public static void renderWorld() {
        if (!failed && active()) {
            ClickGui clickGui = gui;
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                if (minecraft.player != null && minecraft.level != null) {
                    try {
                        long l = System.nanoTime();
                        float f =
                                lastNanos == 0L
                                        ? 0.016F
                                        : Math.min(0.1F, (float) (l - lastNanos) / 1.0E9F);
                        lastNanos = l;
                        time += f;
                        float g = clickGui.closing ? 0.0F : 1.0F;
                        vis =
                                vis
                                        + (g - vis)
                                                * (1.0F
                                                        - (float)
                                                                Math.exp(
                                                                        -f
                                                                                * (clickGui.closing
                                                                                        ? 9.0F
                                                                                        : 7.0F)));
                        if (Math.abs(vis - g) < 0.002F) {
                            vis = g;
                        }

                        if (!SkyShaderRenderer.levelViewProjection(VP)) {
                            return;
                        }

                        VP.get(VP_ARR);
                        invVp = Gui3DMath.invert(VP_ARR);
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        if (clickGui.flag3D("3D Follow", false)) {
                            float h = 1.0F - (float) Math.exp(-f * 4.0F);
                            ax = ax + (vec3.x - ax) * h;
                            ay = ay + (vec3.y - ay) * h;
                            az = az + (vec3.z - az) * h;
                            Vec3 vec31 = minecraft.player.getViewVector(1.0F);

                            for (int i = 0; i < 3; i++) {
                                dir[i] =
                                        dir[i]
                                                + ((float)
                                                                        (i == 0
                                                                                ? vec31.x
                                                                                : (i == 1
                                                                                        ? vec31.y
                                                                                        : vec31.z))
                                                                - dir[i])
                                                        * h
                                                        * 0.5F;
                            }
                        }

                        float u = ClickGuiRenderer.designScale(clickGui);
                        float[] v =
                                clickGui.canvas3D(renderTarget.width / u, renderTarget.height / u);
                        canvasW = v[0];
                        canvasH = v[1];
                        float w = Math.min(2.0F, 2560.0F / Math.max(canvasW, canvasH));
                        int j = Math.max(64, Math.round(canvasW * w));
                        int k = Math.max(64, Math.round(canvasH * w));
                        float m = clickGui.setting3D("3D Distance", 2.2);
                        float n = clickGui.setting3D("3D Size", 1.9) * 0.5F;
                        float o = ease(vis);
                        boolean bl = clickGui.flag3D("3D Float", true);
                        float p = bl ? (float) Math.sin(time * 1.1) * 0.012F : 0.0F;
                        float q = bl ? (float) Math.sin(time * 0.7) * 0.6F : 0.0F;
                        Gui3DMath.place(
                                frame,
                                dir,
                                m,
                                n * (0.9F + 0.1F * o),
                                canvasW / canvasH,
                                clickGui.setting3D("3D Tilt", 6.0),
                                q + (1.0F - o) * 14.0F,
                                p,
                                (1.0F - o) * 0.45F);
                        float r = (float) (ax - vec3.x);
                        float s = (float) (ay - vec3.y);
                        float t = (float) (az - vec3.z);
                        frame.c[0] = frame.c[0] + r;
                        frame.c[1] = frame.c[1] + s;
                        frame.c[2] = frame.c[2] + t;
                        haveFrame = true;
                        boolean bl1 = false;

                        for (boolean bl2 : pressed) {
                            bl1 |= bl2;
                        }

                        float[] x = pointerUv();
                        aiming =
                                x != null
                                        && Math.abs(x[0]) <= 1.0F
                                        && Math.abs(x[1]) <= 1.0F
                                        && vis > 0.5F;
                        float[] y = toGui(bl1);
                        clickGui.mouseMove(y[0], y[1]);
                        hoverX = aiming ? y[0] : -1.0F;
                        hoverY = aiming ? y[1] : -1.0F;

                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture();
                                RawGlState rawGlState = RawGlState.capture(); ) {
                            drawMenu(minecraft, clickGui, j, k, w);
                            drawPanel(renderTarget, clickGui, o);
                        }

                        if (wantsKeyboard() && minecraft.gui.screen() == null) {
                            minecraft.execute(
                                    () -> {
                                        if (minecraft.gui.screen() == null && wantsKeyboard()) {
                                            minecraft.gui.setScreen(new Gui3DScreen());
                                        }
                                    });
                        }

                        if (closedOut(clickGui)) {
                            active = false;
                            gui = null;
                            cursorMode = false;
                            if (minecraft.gui.screen() instanceof Gui3DScreen) {
                                minecraft.execute(() -> minecraft.gui.setScreen(null));
                            }
                        }
                    } catch (Throwable throwable1) {
                        failed = true;
                        active = false;
                        gui = null;
                        Clarity.LOGGER.warn("[Clarity] 3D GUI failed to draw", throwable1);
                    }
                } else {
                    active = false;
                    gui = null;
                }
            }
        }
    }

    private static float ease(float f) {
        return 1.0F - (float) Math.pow(1.0F - Math.max(0.0F, Math.min(1.0F, f)), 3.0);
    }

    private static void drawMenu(Minecraft minecraft, ClickGui clickGui, int i, int j, float f) {
        ensure(i, j);
        if (clickGui.snapshotRequest() != 0) {
            clickGui.snapshotTaken(false);
        }

        NanoVGGL3.nvgluBindFramebuffer(vg, fb);
        GL33C.glViewport(0, 0, fbW, fbH);
        GL33C.glDisable(3089);
        GL33C.glDisable(2929);
        GL33C.glDisable(2884);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glStencilMask(255);
        GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GL33C.glClearStencil(0);
        GL33C.glClear(17408);
        GL33C.glBindBuffer(35052, 0);
        GL33C.glPixelStorei(3317, 1);
        GL33C.glPixelStorei(3314, 0);
        GL33C.glPixelStorei(3316, 0);
        GL33C.glPixelStorei(3315, 0);

        for (int k = 0; k < 4; k++) {
            GL33C.glBindSampler(k, 0);
        }

        GL33C.glActiveTexture(33984);
        canvas.setGlassSource(0, 0, 0);
        canvas.setCrisp(false);
        NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
        canvas.begin(fbW, fbH);
        NanoVG.nvgSave(vg);
        NanoVG.nvgScale(vg, f, f);
        clickGui.render(canvas, canvasW, canvasH, System.nanoTime());
        if (hoverX >= 0.0F && !cursorMode) {
            int l = clickGui.theme().accent;
            canvas.circle(hoverX, hoverY, 3.2F, Theme.a(-16777216, 0.35F));
            canvas.ring(hoverX, hoverY, 4.2F, 1.6F, Theme.a(l, 0.9F));
            canvas.circle(hoverX, hoverY, 1.4F, -1);
        }

        NanoVG.nvgRestore(vg);
        NanoVG.nvgEndFrame(vg);
        GL33C.glBindTexture(3553, fb.texture());
        GL33C.glGenerateMipmap(3553);
    }

    private static void drawPanel(RenderTarget renderTarget, ClickGui clickGui, float f) {
        if (shader == null) {
            shader = new Shader("clickgui", "gui3d");
        }

        if (vao == 0) {
            vao = GL33C.glGenVertexArrays();
        }

        if (sampler == 0) {
            sampler = GL33C.glGenSamplers();
            GL33C.glSamplerParameteri(sampler, 10241, 9987);
            GL33C.glSamplerParameteri(sampler, 10240, 9729);
            GL33C.glSamplerParameteri(sampler, 10242, 33071);
            GL33C.glSamplerParameteri(sampler, 10243, 33071);
        }

        if (RawFramebufferUtil.bindDirect(renderTarget)) {
            GL33C.glViewport(0, 0, renderTarget.width, renderTarget.height);
            GL33C.glDisable(3089);
            GL33C.glDisable(2884);
            GL33C.glDisable(2960);
            GL33C.glDepthMask(false);
            if (clickGui.flag3D("3D Always On Top", true)) {
                GL33C.glDisable(2929);
            } else {
                GL33C.glEnable(2929);
                GL33C.glDepthFunc(518);
            }

            GL33C.glEnable(3042);
            GL33C.glBlendFuncSeparate(1, 771, 1, 771);
            GL33C.glBlendEquation(32774);
            GL33C.glColorMask(true, true, true, true);
            shader.bind();
            float[] g = new float[16];
            shader.setUniformMatrix4f("uViewProj", VP.get(g));
            shader.setUniform3f("uCenter", frame.c[0], frame.c[1], frame.c[2]);
            shader.setUniform3f("uRight", frame.r[0], frame.r[1], frame.r[2]);
            shader.setUniform3f("uUp", frame.u[0], frame.u[1], frame.u[2]);
            shader.setUniform1i("uTex", 0);
            shader.setUniform1f("uAlpha", Math.min(1.0F, f * 1.15F));
            boolean bl = clickGui.flag3D("3D Shadow", true);
            shader.setUniform2f("uShadowOff", 0.004F, 0.022F);
            shader.setUniform1f("uShadowRad", 0.012F);
            shader.setUniform1f("uShadowA", bl ? 0.55F : 0.0F);
            shader.setUniform1f("uAspect", canvasW / canvasH);
            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, fb.texture());
            GL33C.glBindSampler(0, sampler);
            GL33C.glBindVertexArray(vao);
            GL33C.glDrawArrays(5, 0, 4);
            GL33C.glBindVertexArray(0);
            GL33C.glBindSampler(0, 0);
            shader.unbind();
            GL33C.glDepthMask(true);
        }
    }

    private static void ensure(int i, int j) {
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }

            ClarityFonts.loadInto(vg);
            canvas = new NvgCanvas(vg);
        }

        if (fb == null || fbW != i || fbH != j) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            canvas.forgetImages();
            fb = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (fb == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer failed");
            }

            fbW = i;
            fbH = j;
        }
    }

    public static void dispose() {
        if (shader != null) {
            shader.delete();
            shader = null;
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
            vao = 0;
        }

        if (sampler != 0) {
            GL33C.glDeleteSamplers(sampler);
            sampler = 0;
        }

        if (vg != 0L) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            NanoVGGL3.nvgDelete(vg);
            vg = 0L;
        }
    }
}
