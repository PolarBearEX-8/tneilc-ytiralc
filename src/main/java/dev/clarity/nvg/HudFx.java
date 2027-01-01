package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.config.ClarityConfig;
import dev.clarity.render.Shader;
import dev.clarity.util.ThemeColors;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class HudFx {
    public static final String[] STYLES =
            new String[] {
                "None",
                "Flow",
                "Aurora",
                "Waves",
                "Shimmer",
                "Plasma",
                "Stars",
                "Edge Light"
            };
    private static final int TEX_STYLES = 7;
    private static final int EDGE = 7;
    private static final int[] tex = new int[7];
    private static final int[] fbo = new int[7];
    private static final int[] img = new int[7];
    private static final long[] imgVg = new long[7];
    private static int texW;
    private static int texH;
    private static int fbW = 1;
    private static int fbH = 1;
    private static int usedLast;
    private static int usedNow;
    private static Shader shader;
    private static boolean failed;
    private static int vao;
    private static int vbo;
    private static final long START = System.nanoTime();
    private static final float[] XF = new float[6];
    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();

    private HudFx() {}

    public static int fbWidth() {
        return fbW;
    }

    public static int fbHeight() {
        return fbH;
    }

    public static int styleIndex(String string) {
        if (string == null) {
            return 0;
        }

        for (int i = 1; i < STYLES.length; i++) {
            if (STYLES[i].equals(string)) {
                return i;
            }
        }

        return 0;
    }

    public static int style(String string) {
        Object object = ClarityConfig.getSetting(string, "Shader");
        return object == null ? 0 : styleIndex(String.valueOf(object));
    }

    public static float opacity(String string) {
        float f =
                ClarityConfig.getSetting(string, "Shader Opacity") instanceof Number number
                        ? number.floatValue()
                        : 0.5F;
        return Math.max(0.0F, Math.min(1.0F, f));
    }

    public static boolean animating() {
        return (usedLast | usedNow) != 0;
    }

    public static void prepare(int i, int j) {
        fbW = Math.max(1, i);
        fbH = Math.max(1, j);
        usedLast = usedNow;
        usedNow = 0;
        int k = usedLast & -129;
        if (k != 0 && !failed) {
            try {
                if (shader == null) {
                    shader = new Shader("hud", "fx");
                }

                int l = Math.max(1, i / 2);
                int m = Math.max(1, j / 2);
                if (l != texW || m != texH) {
                    freeTextures();
                    texW = l;
                    texH = m;
                }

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

                GL33C.glDisable(3042);
                GL33C.glDisable(2929);
                GL33C.glDisable(3089);
                GL33C.glDisable(2960);
                GL33C.glDisable(2884);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glViewport(0, 0, texW, texH);
                shader.bind();
                float f = (float) (System.nanoTime() - START) / 1.0E9F % 3600.0F;
                int n = ThemeColors.getAccentRgb();
                int o = ThemeColors.getAccent2Rgb();
                shader.setUniform1f("uTime", f);
                shader.setUniform2f("uRes", texW, texH);
                shader.setUniform3f(
                        "uAccent",
                        (n >> 16 & 0xFF) / 255.0F,
                        (n >> 8 & 0xFF) / 255.0F,
                        (n & 0xFF) / 255.0F);
                shader.setUniform3f(
                        "uAccent2",
                        (o >> 16 & 0xFF) / 255.0F,
                        (o >> 8 & 0xFF) / 255.0F,
                        (o & 0xFF) / 255.0F);
                GL33C.glBindVertexArray(vao);

                for (int p = 1; p < 7; p++) {
                    if ((k & 1 << p) != 0) {
                        ensureTexture(p);
                        GL33C.glBindFramebuffer(36160, fbo[p]);
                        shader.setUniform1i("uStyle", p);
                        GL33C.glDrawArrays(4, 0, 3);
                    }
                }

                GL33C.glBindVertexArray(0);
                shader.unbind();
            } catch (Throwable throwable) {
                failed = true;
                Clarity.LOGGER.warn("[Clarity] HUD shaders disabled after an error", throwable);
            }
        }
    }

    private static void ensureTexture(int i) {
        if (tex[i] == 0) {
            tex[i] = GL33C.glGenTextures();
            GL33C.glBindTexture(3553, tex[i]);
            GL33C.glTexImage2D(3553, 0, 32856, texW, texH, 0, 6408, 5121, (ByteBuffer) null);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
            fbo[i] = GL33C.glGenFramebuffers();
            GL33C.glBindFramebuffer(36160, fbo[i]);
            GL33C.glFramebufferTexture2D(36160, 36064, 3553, tex[i], 0);
        }
    }

    private static void freeTextures() {
        for (int i = 0; i < 7; i++) {
            if (fbo[i] != 0) {
                GL33C.glDeleteFramebuffers(fbo[i]);
                fbo[i] = 0;
            }

            if (tex[i] != 0) {
                GL33C.glDeleteTextures(tex[i]);
                tex[i] = 0;
            }

            img[i] = 0;
        }
    }

    public static void onContextDestroyed() {
        for (int i = 0; i < 7; i++) {
            img[i] = 0;
            imgVg[i] = 0L;
        }
    }

    private static int image(long l, int i) {
        if (tex[i] == 0) {
            return 0;
        }

        if (img[i] != 0 && imgVg[i] == l) {
            return img[i];
        }

        img[i] = NanoVGGL3.nvglCreateImageFromHandle(l, tex[i], texW, texH, 65544);
        imgVg[i] = l;
        return img[i];
    }

    public static void panel(
            long l, String string, float f, float g, float h, float i, float j, float k) {
        panel(l, string, f, g, h, i, j, j, j, j, k);
    }

    public static void panel(
            long l,
            String string,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o) {
        int p = style(string);
        if (p != 0) {
            panel(l, p, opacity(string), f, g, h, i, j, k, m, n, o);
        }
    }

    public static void panel(
            long l,
            int i,
            float f,
            float g,
            float h,
            float j,
            float k,
            float m,
            float n,
            float o,
            float p,
            float q) {
        if (i > 0 && i < STYLES.length && !(q <= 0.003F) && !(j <= 0.0F) && !(k <= 0.0F)) {
            usedNow |= 1 << i;
            float r = Math.min(1.0F, q * Math.max(0.0F, Math.min(1.0F, f)));
            if (i == 7) {
                edge(l, g, h, j, k, m, n, o, p, r);
            } else {
                int s = image(l, i);
                if (s > 0) {
                    NanoVG.nvgCurrentTransform(l, XF);
                    float t = XF[0];
                    float u = XF[3];
                    float v = XF[4];
                    float w = XF[5];
                    if (!(Math.abs(t) < 1.0E-6F) && !(Math.abs(u) < 1.0E-6F)) {
                        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                            NanoVG.nvgImagePattern(
                                    l, -v / t, -w / u, fbW / t, fbH / u, 0.0F, s, r, nVGPaint);
                            NanoVG.nvgBeginPath(l);
                            NanoVG.nvgRoundedRectVarying(l, g, h, j, k, m, n, o, p);
                            NanoVG.nvgFillPaint(l, nVGPaint);
                            NanoVG.nvgFill(l);
                        }
                    }
                }
            }
        }
    }

    private static void edge(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o) {
        float p = (float) (System.nanoTime() - START) / 1.0E9F;
        float q = f + h / 2.0F;
        float r = g + i / 2.0F;
        float s = Math.max(h, i) * 0.5F;
        int t = ThemeColors.getAccentRgb();
        int u = ThemeColors.getAccent2Rgb();

        for (int v = 0; v < 2; v++) {
            double d = p * 1.1 + v * Math.PI;
            float w = (float) Math.cos(d) * s;
            float x = (float) Math.sin(d) * s;
            int y = v == 0 ? t : u;
            NanoVG.nvgRGBAf(
                    (y >> 16 & 0xFF) / 255.0F,
                    (y >> 8 & 0xFF) / 255.0F,
                    (y & 0xFF) / 255.0F,
                    o,
                    C1);
            NanoVG.nvgRGBAf(
                    (y >> 16 & 0xFF) / 255.0F,
                    (y >> 8 & 0xFF) / 255.0F,
                    (y & 0xFF) / 255.0F,
                    0.0F,
                    C2);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgLinearGradient(l, q + w, r + x, q, r, C1, C2, nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRectVarying(l, f + 0.5F, g + 0.5F, h - 1.0F, i - 1.0F, j, k, m, n);
                NanoVG.nvgStrokeWidth(l, 1.3F);
                NanoVG.nvgStrokePaint(l, nVGPaint);
                NanoVG.nvgStroke(l);
            }
        }
    }

    public static void dispose() {
        freeTextures();
        texH = 0;
        texW = 0;
        if (shader != null) {
            shader.delete();
            shader = null;
        }

        if (vao != 0) {
            GL33C.glDeleteVertexArrays(vao);
            GL33C.glDeleteBuffers(vbo);
            vbo = 0;
            vao = 0;
        }
    }
}
