package dev.clarity.nvg;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.Clarity;
import dev.clarity.config.ClarityConfig;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.Shader;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class LiquidGlass {
    private static final int MAX = 24;
    private static final float[] rects = new float[96];
    private static final float[] params = new float[96];
    private static final float[] styles = new float[96];
    private static int count = 0;
    private static boolean usedLast = false;
    private static int tex;
    private static int fbo;
    private static int texW;
    private static int texH;
    private static int img;
    private static int sampler;
    private static long imgVg;
    private static int vao;
    private static int vbo;
    private static Shader shader;
    private static boolean failed;
    private static final float[] XF = new float[6];
    private static int copyTex;
    private static int copyFbo;
    private static int srcFbo;
    private static int copyW;
    private static int copyH;
    private static long copyNanos;

    private LiquidGlass() {}

    public static boolean on(String string) {
        if (failed) {
            return false;
        }

        Object object = ClarityConfig.getSetting(string, "Liquid Glass");
        return object instanceof Boolean boolean_
                ? boolean_
                : "true".equals(String.valueOf(object));
    }

    public static boolean active() {
        return usedLast || count > 0;
    }

    private static float num(String string, String string1, float f) {
        return ClarityConfig.getSetting(string, string1) instanceof Number number
                ? number.floatValue()
                : f;
    }

    public static boolean panel(
            long l, String string, float f, float g, float h, float i, float j, float k) {
        return !on(string)
                ? false
                : panel(
                        l,
                        f,
                        g,
                        h,
                        i,
                        j,
                        k,
                        num(string, "Glass Refraction", 1.0F),
                        num(string, "Glass Frost", 1.5F),
                        num(string, "Glass Tint", 0.22F));
    }

    public static boolean panel(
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
        if (!failed && !(k <= 0.003F) && !(h <= 1.0F) && !(i <= 1.0F)) {
            int p = HudFx.fbWidth();
            int q = HudFx.fbHeight();
            if (!ensureTexture(p, q)) {
                return false;
            }

            int r = image(l);
            if (r <= 0) {
                return false;
            }

            NanoVG.nvgCurrentTransform(l, XF);
            float s = XF[0];
            float t = XF[3];
            float u = XF[4];
            float v = XF[5];
            if (!(Math.abs(s) < 1.0E-6F) && !(Math.abs(t) < 1.0E-6F)) {
                if (count < 24) {
                    float w = f * s + u;
                    float x = g * t + v;
                    float y = h * s;
                    float z = i * t;
                    int ba = count * 4;
                    rects[ba] = w + y * 0.5F;
                    rects[ba + 1] = q - (x + z * 0.5F);
                    rects[ba + 2] = y * 0.5F;
                    rects[ba + 3] = z * 0.5F;
                    params[ba] = j * s;
                    params[ba + 1] = Math.max(0.0F, Math.min(2.5F, m));
                    params[ba + 2] = Math.max(0.0F, n) * s;
                    params[ba + 3] = 13.0F * s;
                    styles[ba] = 0.0F;
                    styles[ba + 1] = 0.0F;
                    styles[ba + 2] = 0.0F;
                    styles[ba + 3] = 0.0F;
                    count++;
                }

                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgImagePattern(
                            l, -u / s, -v / t, p / s, q / t, 0.0F, r, Math.min(1.0F, k), nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRoundedRect(l, f, g, h, i, j);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                }

                float bb = Math.max(0.0F, Math.min(1.0F, o)) * 0.6F;
                if (bb > 0.003F) {
                    int bc = ThemeColors.getSurfaceRgb();
                    int bd = Math.round(bb * k * 255.0F);
                    ClarityDraw.fillRRect(l, f, g, h, i, j, bd << 24 | bc & 16777215);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean lens(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r) {
        if (!failed && !(k <= 0.003F) && !(h <= 1.0F) && !(i <= 1.0F)) {
            int s = HudFx.fbWidth();
            int t = HudFx.fbHeight();
            if (!ensureTexture(s, t)) {
                return false;
            }

            int u = image(l);
            if (u <= 0) {
                return false;
            }

            NanoVG.nvgCurrentTransform(l, XF);
            float v = XF[0];
            float w = XF[3];
            float x = XF[4];
            float y = XF[5];
            if (Math.abs(v) < 1.0E-6F || Math.abs(w) < 1.0E-6F) {
                return false;
            }

            if (count >= 24) {
                return false;
            }

            float z = f * v + x;
            float ba = g * w + y;
            float bb = h * v;
            float bc = i * w;
            int bd = count * 4;
            rects[bd] = z + bb * 0.5F;
            rects[bd + 1] = t - (ba + bc * 0.5F);
            rects[bd + 2] = bb * 0.5F;
            rects[bd + 3] = bc * 0.5F;
            params[bd] = j * v;
            params[bd + 1] = Math.max(0.0F, Math.min(3.0F, m));
            params[bd + 2] = Math.max(0.0F, p) * v;
            params[bd + 3] = Math.max(0.0F, Math.min(1.0F, q));
            styles[bd] = 1.0F;
            styles[bd + 1] = Math.max(0.0F, Math.min(1.0F, n));
            styles[bd + 2] = Math.max(0.0F, Math.min(2.0F, r));
            styles[bd + 3] = Math.max(1.0F, o) * v;
            count++;

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(
                        l, -x / v, -y / w, s / v, t / w, 0.0F, u, Math.min(1.0F, k), nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, i, j);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }

            return true;
        } else {
            return false;
        }
    }

    public static void render(int i) {
        usedLast = count > 0;
        if (count != 0 && i != 0 && fbo != 0) {
            try {
                if (shader == null) {
                    shader = new Shader("hud", "liquid");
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

                if (sampler == 0) {
                    sampler = GL33C.glGenSamplers();
                    GL33C.glSamplerParameteri(sampler, 10241, 9729);
                    GL33C.glSamplerParameteri(sampler, 10240, 9729);
                    GL33C.glSamplerParameteri(sampler, 10242, 33071);
                    GL33C.glSamplerParameteri(sampler, 10243, 33071);
                }

                GL33C.glDisable(3042);
                GL33C.glDisable(2929);
                GL33C.glDisable(3089);
                GL33C.glDisable(2960);
                GL33C.glDisable(2884);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glBindFramebuffer(36160, fbo);
                GL33C.glViewport(0, 0, texW, texH);
                GL33C.glActiveTexture(33984);
                int j = GL33C.glGetInteger(32873);
                GL33C.glBindTexture(3553, i);
                GL33C.glBindSampler(0, sampler);
                shader.bind();
                shader.setUniform1i("uScene", 0);
                shader.setUniform2f("uFb", texW, texH);
                shader.setUniform1i("uCount", count);
                shader.setUniform4fv("uRect", Arrays.copyOf(rects, count * 4));
                shader.setUniform4fv("uParam", Arrays.copyOf(params, count * 4));
                shader.setUniform4fv("uStyle", Arrays.copyOf(styles, count * 4));
                shader.setUniform1f("uDispersion", 0.25F);
                shader.setUniform1f("uHighlight", 1.0F);
                shader.setUniform1f("uLight", ThemeColors.isLight() ? 1.0F : 0.0F);
                int k = ThemeColors.getSurfaceRgb();
                shader.setUniform3f(
                        "uSurface",
                        (k >> 16 & 0xFF) / 255.0F,
                        (k >> 8 & 0xFF) / 255.0F,
                        (k & 0xFF) / 255.0F);
                GL33C.glBindVertexArray(vao);
                GL33C.glDrawArrays(4, 0, 3);
                GL33C.glBindVertexArray(0);
                shader.unbind();
                GL33C.glBindSampler(0, 0);
                GL33C.glBindTexture(3553, j);
            } catch (Throwable throwable) {
                failed = true;
                Clarity.LOGGER.warn("[Clarity] Liquid Glass HUD disabled after an error", throwable);
            } finally {
                count = 0;
            }
        } else {
            count = 0;
        }
    }

    private static boolean ensureTexture(int i, int j) {
        if (failed) {
            return false;
        }

        if (tex != 0 && texW == i && texH == j) {
            return true;
        }

        try {
            int k = GL33C.glGetInteger(32873);
            if (tex == 0) {
                tex = GL33C.glGenTextures();
            }

            GL33C.glBindTexture(3553, tex);
            GL33C.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
            GL33C.glBindTexture(3553, k);
            int l = GL33C.glGetInteger(36006);
            if (fbo == 0) {
                fbo = GL33C.glGenFramebuffers();
            }

            GL33C.glBindFramebuffer(36160, fbo);
            GL33C.glFramebufferTexture2D(36160, 36064, 3553, tex, 0);
            boolean bl = GL33C.glCheckFramebufferStatus(36160) == 36053;
            GL33C.glBindFramebuffer(36160, l);
            if (!bl) {
                failed = true;
                return false;
            } else {
                texW = i;
                texH = j;
                img = 0;
                return true;
            }
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    private static int image(long l) {
        if (tex == 0) {
            return 0;
        }

        if (img != 0 && imgVg == l) {
            return img;
        }

        img = NanoVGGL3.nvglCreateImageFromHandle(l, tex, texW, texH, 65544);
        imgVg = l;
        return img;
    }

    public static void onContextDestroyed() {
        img = 0;
        imgVg = 0L;
    }

    public static void captureScene() {
        if (!failed
                && (active() || HudElements.backdropStrength() > 0 || EmoteWheel.wantsScene())) {
            try {
                RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
                if (renderTarget == null || renderTarget.width <= 0 || renderTarget.height <= 0) {
                    return;
                }

                int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                if (i == 0) {
                    return;
                }

                int j = GL33C.glGetInteger(36006);
                int k = GL33C.glGetInteger(36010);

                try {
                    if (copyTex == 0
                            || copyW != renderTarget.width
                            || copyH != renderTarget.height) {
                        int l = GL33C.glGetInteger(32873);
                        if (copyTex == 0) {
                            copyTex = GL33C.glGenTextures();
                        }

                        GL33C.glBindTexture(3553, copyTex);
                        GL33C.glTexImage2D(
                                3553,
                                0,
                                32856,
                                renderTarget.width,
                                renderTarget.height,
                                0,
                                6408,
                                5121,
                                (ByteBuffer) null);
                        GL33C.glTexParameteri(3553, 10241, 9729);
                        GL33C.glTexParameteri(3553, 10240, 9729);
                        GL33C.glTexParameteri(3553, 33085, 0);
                        GL33C.glBindTexture(3553, l);
                        if (copyFbo == 0) {
                            copyFbo = GL33C.glGenFramebuffers();
                        }

                        GL33C.glBindFramebuffer(36160, copyFbo);
                        GL33C.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
                        copyW = renderTarget.width;
                        copyH = renderTarget.height;
                    }

                    if (srcFbo == 0) {
                        srcFbo = GL33C.glGenFramebuffers();
                    }

                    GL33C.glBindFramebuffer(36008, srcFbo);
                    GL33C.glFramebufferTexture2D(36008, 36064, 3553, i, 0);
                    GL33C.glBindFramebuffer(36009, copyFbo);
                    boolean bl = GL33C.glIsEnabled(3089);
                    if (bl) {
                        GL33C.glDisable(3089);
                    }

                    GL33C.glBlitFramebuffer(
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
                    if (bl) {
                        GL33C.glEnable(3089);
                    }

                    copyNanos = System.nanoTime();
                } finally {
                    GL33C.glBindFramebuffer(36009, j);
                    GL33C.glBindFramebuffer(36008, k);
                }
            } catch (Throwable throwable) {
                copyNanos = 0L;
            }
        }
    }

    public static int sceneTexture(int i) {
        return copyTex != 0 && System.nanoTime() - copyNanos < 150000000L ? copyTex : i;
    }

    public static void dispose() {
        try {
            if (fbo != 0) {
                GL33C.glDeleteFramebuffers(fbo);
            }

            if (tex != 0) {
                GL33C.glDeleteTextures(tex);
            }

            if (sampler != 0) {
                GL33C.glDeleteSamplers(sampler);
            }

            if (vao != 0) {
                GL33C.glDeleteVertexArrays(vao);
                GL33C.glDeleteBuffers(vbo);
            }

            if (shader != null) {
                shader.delete();
            }

            if (copyTex != 0) {
                GL33C.glDeleteTextures(copyTex);
            }

            if (copyFbo != 0) {
                GL33C.glDeleteFramebuffers(copyFbo);
            }

            if (srcFbo != 0) {
                GL33C.glDeleteFramebuffers(srcFbo);
            }
        } catch (Throwable throwable) {
        }

        copyH = 0;
        copyW = 0;
        srcFbo = 0;
        copyFbo = 0;
        copyTex = 0;
        vbo = 0;
        vao = 0;
        sampler = 0;
        tex = 0;
        fbo = 0;
        shader = null;
        texH = 0;
        texW = 0;
        img = 0;
    }
}
