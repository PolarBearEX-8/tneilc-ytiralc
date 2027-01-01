package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.Tracers;
import dev.clarity.render.Shader;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class ArrowFx {
    public static final String[] STYLES =
            new String[] {
                "Neon Chevron",
                "Plasma Dart",
                "Comet",
                "Crystal",
                "Triple Chevron",
                "Radar Wedge",
                "Pulse",
                "Flame"
            };
    private static final float[] BIAS =
            new float[] {0.1F, 0.05F, 0.12F, 0.03F, 0.05F, 0.0F, 0.12F, 0.06F};
    private static final int SIZE = 256;
    private static Shader shader;
    private static boolean failed;
    private static int fbo;
    private static int vao;
    private static int vbo;
    private static final int[] tex = new int[2];
    private static final int[] img = new int[2];
    private static long imgVg;
    private static int rendered = -1;
    private static final long START = System.nanoTime();

    private ArrowFx() {}

    public static int style(String string) {
        if (string != null) {
            for (int i = 0; i < STYLES.length; i++) {
                if (STYLES[i].equals(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static float bias(int i) {
        return i >= 0 && i < BIAS.length ? BIAS[i] : 0.0F;
    }

    public static void prepare() {
        rendered = -1;
        Tracers tracers = Tracers.getInstance();
        if (!failed && tracers != null && Tracers.crosshairArrowsActive()) {
            int i = tracers.shaderArrowStyle();
            if (i >= 0) {
                try {
                    if (shader == null) {
                        shader = new Shader("hud", "arrows");
                    }

                    if (fbo == 0) {
                        create();
                    }

                    GL33C.glBindFramebuffer(36160, fbo);
                    GL33C.glDrawBuffers(new int[] {36064, 36065});
                    GL33C.glViewport(0, 0, 256, 256);
                    GL33C.glDisable(3042);
                    GL33C.glDisable(2929);
                    GL33C.glDisable(3089);
                    GL33C.glDisable(2960);
                    GL33C.glDisable(2884);
                    GL33C.glColorMask(true, true, true, true);
                    shader.bind();
                    shader.setUniform1i("uStyle", i);
                    shader.setUniform1f(
                            "uTime", (float) (System.nanoTime() - START) / 1.0E9F % 3600.0F);
                    GL33C.glBindVertexArray(vao);
                    GL33C.glDrawArrays(4, 0, 3);
                    GL33C.glBindVertexArray(0);
                    shader.unbind();
                    GL33C.glDrawBuffers(new int[] {36064});
                    rendered = i;
                } catch (Throwable throwable) {
                    failed = true;
                    Clarity.LOGGER.warn("[Clarity] shader tracer arrows disabled after an error", throwable);
                }
            }
        }
    }

    public static boolean ready() {
        return rendered >= 0;
    }

    private static void create() {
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
        GL33C.glBindVertexArray(0);
        fbo = GL33C.glGenFramebuffers();
        GL33C.glBindFramebuffer(36160, fbo);

        for (int i = 0; i < 2; i++) {
            tex[i] = GL33C.glGenTextures();
            GL33C.glBindTexture(3553, tex[i]);
            GL33C.glTexImage2D(3553, 0, 32856, 256, 256, 0, 6408, 5121, (ByteBuffer) null);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
            GL33C.glFramebufferTexture2D(36160, 36064 + i, 3553, tex[i], 0);
        }

        GL33C.glBindTexture(3553, 0);
    }

    private static int image(long l, int i) {
        if (tex[i] == 0) {
            return 0;
        }

        if (imgVg != l) {
            img[0] = img[1] = 0;
            imgVg = l;
        }

        if (img[i] == 0) {
            img[i] = NanoVGGL3.nvglCreateImageFromHandle(l, tex[i], 256, 256, 65544);
        }

        return img[i];
    }

    public static void onContextDestroyed() {
        img[0] = img[1] = 0;
        imgVg = 0L;
    }

    public static void draw(long l, float f, float g, float h, float i, int j) {
        int k = image(l, 0);
        int m = image(l, 1);
        if (k > 0 && m > 0) {
            float n = (j >>> 24 & 0xFF) / 255.0F;
            float o = (j >>> 16 & 0xFF) / 255.0F;
            float p = (j >>> 8 & 0xFF) / 255.0F;
            float q = (j & 0xFF) / 255.0F;
            float r = h * 0.5F;

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgSave(l);
                NanoVG.nvgTranslate(l, f, g);
                NanoVG.nvgRotate(l, i);
                NanoVG.nvgImagePattern(l, -r, -r, h, h, 0.0F, k, 1.0F, nVGPaint);
                nVGPaint.innerColor().r(o).g(p).b(q).a(n);
                nVGPaint.outerColor().r(o).g(p).b(q).a(n);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRect(l, -r, -r, h, h);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
                float s = o + (1.0F - o) * 0.75F;
                float t = p + (1.0F - p) * 0.75F;
                float u = q + (1.0F - q) * 0.75F;
                NanoVG.nvgImagePattern(l, -r, -r, h, h, 0.0F, m, 1.0F, nVGPaint);
                nVGPaint.innerColor().r(s).g(t).b(u).a(n);
                nVGPaint.outerColor().r(s).g(t).b(u).a(n);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRect(l, -r, -r, h, h);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
                NanoVG.nvgRestore(l);
            }
        }
    }

    public static void dispose() {
        if (fbo != 0) {
            GL33C.glDeleteFramebuffers(fbo);
            fbo = 0;
        }

        for (int i = 0; i < 2; i++) {
            if (tex[i] != 0) {
                GL33C.glDeleteTextures(tex[i]);
                tex[i] = 0;
            }
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
            GL33C.glDeleteBuffers(vbo);
            vbo = 0;
            vao = 0;
        }

        if (shader != null) {
            shader.delete();
            shader = null;
        }

        img[0] = img[1] = 0;
    }
}
