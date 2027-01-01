package dev.clarity.emote;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.Unload;
import dev.clarity.clickgui.RawGlState;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.nvg.BackdropBlur;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.nvg.HudLayout;
import dev.clarity.nvg.LiquidGlass;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.util.ThemeColors;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

public final class EmoteWheel {
    private static final Identifier OVERLAY_ID = Clarity.id("emote_wheel_overlay");
    private static final float R = 176.0F;
    private static final float R0 = 42.0F;
    private static final float RH = 50.0F;
    private static final float CENTER = 124.0F;
    private static final double OPEN_S = 0.42;
    private static final double CLOSE_S = 0.16;
    private static long vg;
    private static NVGLUFramebuffer fb;
    private static int fbW;
    private static int fbH;
    private static int failStreak;
    private static int blurImg;
    private static int blurTex;
    private static int blurW;
    private static int blurH;
    private static boolean failed;
    private static boolean open;
    private static long openNs;
    private static long closeNs = -1L;
    private static long lastNs;
    private static float cx;
    private static float cy;
    private static float closeFrom;
    private static int hovered = -1;
    private static float[] hov = new float[0];
    private static float[] ox = hov;
    private static float[] oy = hov;
    private static float[] orad = hov;
    private static float[] op = hov;
    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();
    private static final NVGPaint PAINT = NVGPaint.create();
    private static final EmoteWheel.Thumbs THUMBS = new EmoteWheel.Thumbs();
    private static float scale = 1.0F;
    private static int blurGl;
    private static int prog;
    private static int vao;
    private static int uTex;
    private static int uCenter;
    private static int uRadius;
    private static int uFade;
    private static int uSize;
    private static final String VS = "#version 330 core\nvoid main() {\n    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);\n}\n";
    private static final String FS = "#version 330 core\nuniform sampler2D uTex;\nuniform vec2 uCenter, uSize;\nuniform float uRadius, uFade;\nout vec4 fragColor;\nvoid main() {\n    vec2 p = gl_FragCoord.xy;\n    float d = length(p - uCenter) / uRadius;\n    float a = (1.0 - smoothstep(0.42, 1.0, d)) * uFade;\n    if (a <= 0.0) { fragColor = vec4(0.0); return; }\n    vec3 b = texture(uTex, p / uSize).rgb;\n    float k = 0.5 * (1.0 - smoothstep(0.30, 1.0, d));\n    vec3 c = mix(b, vec3(0.024, 0.031, 0.055), k);\n    fragColor = vec4(c * a, a);\n}\n";

    private EmoteWheel() {}

    public static boolean isOpen() {
        return open;
    }

    public static boolean handleKey(int i, int j) {
        if (Unload.isUnloaded()) {
            return false;
        }

        Emotes emotes = Emotes.INSTANCE;
        if (emotes != null && emotes.isEnabled()) {
            int k = KeybindHandler.glfwKeyCode(Emotes.wheelKey());
            if (k != -1 && i == k) {
                if (j == 1) {
                    if (open) {
                        return true;
                    }

                    if (!canOpen()) {
                        return false;
                    }

                    open = true;
                    openNs = System.nanoTime();
                    closeNs = -1L;
                    cy = 0.0F;
                    cx = 0.0F;
                    hovered = -1;
                    return true;
                } else if (j == -1) {
                    return open;
                } else if (j == 0 && open) {
                    close(true);
                    return true;
                } else {
                    return false;
                }
            } else if (open && j == 1 && i == 256) {
                close(false);
                return true;
            } else {
                return false;
            }
        } else {
            if (open) {
                close(false);
            }

            return false;
        }
    }

    private static boolean canOpen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (failed
                || minecraft.player == null
                || minecraft.level == null
                || minecraft.gui.screen() != null) {
            return false;
        } else {
            return HudLayout.isEditing() ? false : !EmoteClip.all().isEmpty();
        }
    }

    private static void close(boolean bl) {
        if (open) {
            long l = System.nanoTime();
            closeFrom = (float) Math.min(1.0, (l - openNs) / 1.0E9 / 0.42);
            open = false;
            closeNs = l;
            List<EmoteClip> list = EmoteClip.all();
            if (bl && hovered >= 0 && hovered < list.size()) {
                Emotes.play((EmoteClip) list.get(hovered));
            }
        }
    }

    public static boolean consumeLook(double d, double e) {
        if (!open) {
            return false;
        }

        cx += (float) d * 0.9F;
        cy += (float) e * 0.9F;
        float f = (float) Math.sqrt(cx * cx + cy * cy);
        float g = 226.0F;
        if (f > g) {
            cx *= g / f;
            cy *= g / f;
        }

        return true;
    }

    private static boolean visible(long l) {
        return open || closeNs >= 0L && (l - closeNs) / 1.0E9 < 0.16;
    }

    public static void render(GuiGraphicsExtractor guiGraphicsExtractor) {
        long l = System.nanoTime();
        if (!failed && visible(l)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null
                    && minecraft.gui.screen() == null
                    && !Unload.isUnloaded()) {
                int i = minecraft.getWindow().getWidth();
                int j = minecraft.getWindow().getHeight();
                if (i > 0 && j > 0) {
                    List<EmoteClip> list = EmoteClip.all();

                    try (RawGlState rawGlState = RawGlState.capture()) {
                        ensure(minecraft, i, j);
                        float f = Math.max(0.55F, Math.min(2.6F, j / 648.0F));
                        int k = backdrop(minecraft);
                        THUMBS.prepare(vg, minecraft.player, list, f);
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

                        for (int m = 0; m < 4; m++) {
                            GL33C.glBindSampler(m, 0);
                        }

                        GL33C.glActiveTexture(33984);
                        scale = f;
                        NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                        NanoVG.nvgSave(vg);
                        NanoVG.nvgScale(vg, f, f);
                        draw(list, i / f, j / f, k, l);
                        NanoVG.nvgRestore(vg);
                        NanoVG.nvgEndFrame(vg);
                        failStreak = 0;
                    } catch (Throwable throwable1) {
                        try {
                            if (vg != 0L) {
                                NanoVG.nvgCancelFrame(vg);
                            }
                        } catch (Throwable throwable) {
                        }

                        failStreak++;
                        if (failStreak == 1) {
                            Clarity.LOGGER.error("[Clarity] Emote wheel failed to draw", throwable1);
                        }

                        if (failStreak >= 5) {
                            failed = true;
                            open = false;
                            closeNs = -1L;
                        }

                        return;
                    }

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
                }
            } else {
                open = false;
                closeNs = -1L;
            }
        }
    }

    private static int backdrop(Minecraft minecraft) {
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        int i =
                renderTarget == null
                        ? 0
                        : LiquidGlass.sceneTexture(
                                RawFramebufferUtil.getColorTextureId(renderTarget));
        if (i == 0) {
            return 0;
        }

        int j = BackdropBlur.capture(i, renderTarget.width, renderTarget.height, 4);
        blurGl = j;
        if (j == 0) {
            return 0;
        }

        int k = BackdropBlur.width();
        int l = BackdropBlur.height();
        if (blurImg != 0 && blurTex == j && blurW == k && blurH == l) {
            return blurImg;
        }

        if (blurImg != 0) {
            NanoVG.nvgDeleteImage(vg, blurImg);
        }

        blurImg = NanoVGGL3.nvglCreateImageFromHandle(vg, j, k, l, 65544);
        blurTex = j;
        blurW = k;
        blurH = l;
        return blurImg;
    }

    private static void draw(List<EmoteClip> list, float f, float g, int i, long l) {
        int j = list.size();
        if (hov.length != j) {
            hov = new float[j];
            ox = new float[j];
            oy = new float[j];
            orad = new float[j];
            op = new float[j];
        }

        float h = lastNs == 0L ? 0.0F : (float) Math.min(0.1, (l - lastNs) / 1.0E9);
        lastNs = l;
        float k;
        float m;
        if (open) {
            k = (float) Math.min(1.0, (l - openNs) / 1.0E9 / 0.42);
            m = 1.0F;
        } else {
            float n = (float) Math.min(1.0, (l - closeNs) / 1.0E9 / 0.16);
            k = closeFrom;
            m = 1.0F - n * n;
        }

        if (open) {
            float ba = (float) Math.sqrt(cx * cx + cy * cy);
            int o = -1;
            if (ba > 26.0F && j > 0) {
                double d = Math.atan2(cy, cx) + (Math.PI / 2);
                o = Math.floorMod((int) Math.round(d / ((Math.PI * 2) / j)), j);
            }

            if (o != hovered && o >= 0) {
                UiSounds.play(UiSounds.Sound.TICK, 1.2F);
            }

            hovered = o;
        }

        for (int bb = 0; bb < j; bb++) {
            float bd = bb == hovered ? 1.0F : 0.0F;
            hov[bb] = hov[bb] + (bd - hov[bb]) * (1.0F - (float) Math.exp(-h * 16.0F));
        }

        float bc = f / 2.0F;
        float be = g / 2.0F;
        int bf = ThemeColors.getAccentRgb();
        float p = (bf >> 16 & 0xFF) / 255.0F;
        float q = (bf >> 8 & 0xFF) / 255.0F;
        float r = (bf & 0xFF) / 255.0F;
        float s = ease(k / 0.6F) * m;
        NanoVG.nvgGlobalAlpha(vg, 1.0F);
        backdrop(bc, be, s);

        for (int t = 0; t < j; t++) {
            double e = (-Math.PI / 2) + t * Math.PI * 2.0 / j;
            float v = clamp((k - t * 0.045F) / 0.62F);
            float w = easeBack(v);
            float x = hov[t] * ease(clamp((k - 0.55F) / 0.45F));
            float y = (42.0F + 8.0F * x) * (0.35F + 0.65F * ease(v));
            float z = 176.0F * w + 8.0F * x;
            ox[t] = bc + (float) Math.cos(e) * z;
            oy[t] = be + (float) Math.sin(e) * z;
            orad[t] = y;
            op[t] = v;
        }

        int bg = hovered >= 0 ? hovered : -1;
        float bh = bg >= 0 ? hov[bg] * m : 0.0F;
        if (bg >= 0 && bh > 0.001F) {
            NanoVG.nvgGlobalCompositeOperation(vg, 8);
            float u = ox[bg];
            float bk = oy[bg];
            float bm = orad[bg];
            radial(u, bk, bm * 0.9F, bm * 1.9F, p, q, r, 0.08F * bh, 0.0F, 0.0F, 0.0F, f, g);
            radial(u, bk, bm * 0.9F, bm * 3.4F, p, q, r, 0.035F * bh, 0.0F, 0.0F, 0.0F, f, g);
            float bn = bc - u;
            float bo = be - bk;
            radial(
                    bc - bn * 0.2F,
                    be - bo * 0.2F,
                    0.0F,
                    158.4F,
                    p,
                    q,
                    r,
                    0.05F * bh,
                    0.0F,
                    0.0F,
                    0.0F,
                    f,
                    g);
            NanoVG.nvgGlobalCompositeOperation(vg, 0);
        }

        for (int bi = 0; bi < j; bi++) {
            float bl = ease(op[bi] / 0.5F) * m;
            if (!(bl <= 0.002F)) {
                NanoVG.nvgGlobalAlpha(vg, bl);
                orb(
                        (EmoteClip) list.get(bi),
                        bi,
                        ox[bi],
                        oy[bi],
                        orad[bi],
                        hov[bi] * m,
                        i,
                        f,
                        g,
                        p,
                        q,
                        r,
                        bg,
                        bg >= 0 ? ox[bg] : 0.0F,
                        bg >= 0 ? oy[bg] : 0.0F,
                        bh,
                        op[bi]);
            }
        }

        NanoVG.nvgGlobalAlpha(vg, 1.0F);
        float bj = ease(clamp((k - 0.25F) / 0.6F)) * m;
        if (bj > 0.002F) {
            center(list, bg, bc, be, bj);
        }
    }

    public static boolean wantsScene() {
        return open || closeNs >= 0L;
    }

    private static void backdrop(float f, float g, float h) {
        if (!(h <= 0.0F) && blurGl != 0 && program()) {
            int i = GL33C.glGetInteger(35725);
            int j = GL33C.glGetInteger(34229);
            int k = GL33C.glGetInteger(32873);
            GL33C.glDisable(3042);
            GL33C.glDisable(2960);
            GL33C.glUseProgram(prog);
            GL33C.glBindVertexArray(vao);
            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, blurGl);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glUniform1i(uTex, 0);
            GL33C.glUniform2f(uCenter, f * scale, fbH - g * scale);
            GL33C.glUniform2f(uSize, fbW, fbH);
            GL33C.glUniform1f(uRadius, 334.4F * scale);
            GL33C.glUniform1f(uFade, h);
            GL33C.glDrawArrays(4, 0, 3);
            GL33C.glBindTexture(3553, k);
            GL33C.glBindVertexArray(j);
            GL33C.glUseProgram(i);
        }
    }

    private static boolean program() {
        if (prog != 0) {
            return prog > 0;
        }

        try {
            int i = shader(35633, "#version 330 core\nvoid main() {\n    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);\n}\n");
            int j = shader(35632, "#version 330 core\nuniform sampler2D uTex;\nuniform vec2 uCenter, uSize;\nuniform float uRadius, uFade;\nout vec4 fragColor;\nvoid main() {\n    vec2 p = gl_FragCoord.xy;\n    float d = length(p - uCenter) / uRadius;\n    float a = (1.0 - smoothstep(0.42, 1.0, d)) * uFade;\n    if (a <= 0.0) { fragColor = vec4(0.0); return; }\n    vec3 b = texture(uTex, p / uSize).rgb;\n    float k = 0.5 * (1.0 - smoothstep(0.30, 1.0, d));\n    vec3 c = mix(b, vec3(0.024, 0.031, 0.055), k);\n    fragColor = vec4(c * a, a);\n}\n");
            int k = GL33C.glCreateProgram();
            GL33C.glAttachShader(k, i);
            GL33C.glAttachShader(k, j);
            GL33C.glLinkProgram(k);
            GL33C.glDeleteShader(i);
            GL33C.glDeleteShader(j);
            if (GL33C.glGetProgrami(k, 35714) == 0) {
                GL33C.glDeleteProgram(k);
                prog = -1;
                return false;
            } else {
                prog = k;
                vao = GL33C.glGenVertexArrays();
                uTex = GL33C.glGetUniformLocation(k, "uTex");
                uCenter = GL33C.glGetUniformLocation(k, "uCenter");
                uSize = GL33C.glGetUniformLocation(k, "uSize");
                uRadius = GL33C.glGetUniformLocation(k, "uRadius");
                uFade = GL33C.glGetUniformLocation(k, "uFade");
                return true;
            }
        } catch (Throwable throwable) {
            prog = -1;
            return false;
        }
    }

    private static int shader(int i, String string) {
        int j = GL33C.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL33C.glCompileShader(j);
        if (GL33C.glGetShaderi(j, 35713) == 0) {
            String string1 = GL33C.glGetShaderInfoLog(j);
            GL33C.glDeleteShader(j);
            throw new IllegalStateException(string1);
        } else {
            return j;
        }
    }

    private static void orb(
            EmoteClip emoteClip,
            int i,
            float f,
            float g,
            float h,
            float j,
            int k,
            float l,
            float m,
            float n,
            float o,
            float p,
            int q,
            float r,
            float s,
            float t,
            float u) {
        radial(
                f,
                g + 3.0F,
                h * 0.82F,
                h * 1.28F,
                0.0F,
                0.0F,
                0.0F,
                0.28F,
                0.0F,
                f - h * 1.4F,
                g - h * 1.4F,
                h * 2.8F,
                h * 2.8F);
        if (k != 0) {
            NanoVG.nvgImagePattern(vg, 0.0F, 0.0F, l, m, 0.0F, k, 1.0F, PAINT);
            circle(f, g, h);
            NanoVG.nvgFillPaint(vg, PAINT);
            NanoVG.nvgFill(vg);
        }

        circle(f, g, h);
        NanoVG.nvgFillColor(vg, rgba(C1, 0.06F, 0.072F, 0.1F, 0.62F));
        NanoVG.nvgFill(vg);
        if (j > 0.001F) {
            NanoVG.nvgRadialGradient(
                    vg,
                    f,
                    g + h * 0.5F,
                    0.0F,
                    h * 1.2F,
                    rgba(C1, n, o, p, 0.16F * j),
                    rgba(C2, n, o, p, 0.04F * j),
                    PAINT);
            circle(f, g, h);
            NanoVG.nvgFillPaint(vg, PAINT);
            NanoVG.nvgFill(vg);
        }

        circleGrad(
                f,
                g,
                h,
                f - h * 0.35F,
                g - h * 0.45F,
                0.0F,
                h * 0.6F,
                1.0F,
                1.0F,
                1.0F,
                0.07F,
                0.0F);
        circleGrad(f, g, h, f, g, h * 0.6F, h, 0.0F, 0.0F, 0.0F, 0.0F, 0.24F);
        circleGrad(f, g, h, f, g, h - 8.0F, h, 1.0F, 1.0F, 1.0F, 0.0F, 0.16F);
        circleGrad(f, g, h, f, g + h * 1.15F, h * 0.5F, h * 0.95F, 1.0F, 1.0F, 1.0F, 0.08F, 0.0F);
        if (j > 0.001F) {
            float v = l / 2.0F;
            float w = m / 2.0F;
            float x = v - f;
            float y = w - g;
            float z = Math.max(0.001F, (float) Math.sqrt(x * x + y * y));
            float ba = f - x / z * h;
            float bb = g - y / z * h;
            NanoVG.nvgGlobalCompositeOperation(vg, 8);
            circleGrad(f, g, h, ba, bb, 0.0F, h * 1.3F, n, o, p, 0.12F * j, 0.0F);
            NanoVG.nvgGlobalCompositeOperation(vg, 0);
        }

        int bc = THUMBS.small(i);
        if (bc != 0) {
            float bd = h * 1.98F;
            NanoVG.nvgImagePattern(vg, f - bd / 2.0F, g - bd / 2.0F, bd, bd, 0.0F, bc, 1.0F, PAINT);
            circle(f, g, h);
            NanoVG.nvgFillPaint(vg, PAINT);
            NanoVG.nvgFill(vg);
        }

        NanoVG.nvgLinearGradient(
                vg,
                f,
                g - h,
                f,
                g + h,
                rgba(C1, 1.0F, 1.0F, 1.0F, 0.34F + 0.2F * j),
                rgba(C2, 1.0F, 1.0F, 1.0F, 0.11F),
                PAINT);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, f, g, h - 0.5F);
        NanoVG.nvgStrokeWidth(vg, 1.0F);
        NanoVG.nvgStrokePaint(vg, PAINT);
        NanoVG.nvgStroke(vg);
        if (j > 0.001F) {
            NanoVG.nvgGlobalCompositeOperation(vg, 8);

            for (int be = 3; be >= 1; be--) {
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgCircle(vg, f, g, h - 0.5F);
                NanoVG.nvgStrokeWidth(vg, 1.0F + be * 3.0F);
                NanoVG.nvgStrokeColor(vg, rgba(C1, n, o, p, 0.03F * j / be));
                NanoVG.nvgStroke(vg);
            }

            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgCircle(vg, f, g, h - 0.5F);
            NanoVG.nvgStrokeWidth(vg, 1.0F);
            NanoVG.nvgStrokeColor(vg, rgba(C1, n, o, p, 0.45F * j));
            NanoVG.nvgStroke(vg);
            NanoVG.nvgGlobalCompositeOperation(vg, 0);
        }

        if (q >= 0 && q != i && t > 0.001F) {
            float bf = (float) Math.atan2(s - g, r - f);
            float bh = (float) Math.hypot(s - g, r - f);
            float bi = clamp(1.0F - (bh - 90.0F) / 260.0F) * t;
            if (bi > 0.01F) {
                float bj = f + (float) Math.cos(bf) * h;
                float bk = g + (float) Math.sin(bf) * h;
                NanoVG.nvgGlobalCompositeOperation(vg, 8);
                NanoVG.nvgRadialGradient(
                        vg,
                        bj,
                        bk,
                        0.0F,
                        h * 1.1F,
                        rgba(C1, 0.59F, 0.75F, 1.0F, 0.95F * bi),
                        rgba(C2, n, o, p, 0.0F),
                        PAINT);
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgArc(vg, f, g, h - 0.6F, bf - 1.0F, bf + 1.0F, 2);
                NanoVG.nvgStrokeWidth(vg, 1.6F);
                NanoVG.nvgStrokePaint(vg, PAINT);
                NanoVG.nvgStroke(vg);
                circleGrad(f, g, h, bj, bk, 0.0F, h * 0.9F, n, o, p, 0.14F * bi, 0.0F);
                NanoVG.nvgGlobalCompositeOperation(vg, 0);
            }
        }

        NanoVG.nvgSave(vg);
        NanoVG.nvgTranslate(vg, f - h * 0.32F, g - h * 0.6F);
        NanoVG.nvgRotate(vg, -0.5F);
        NanoVG.nvgScale(vg, 1.0F, 0.42F);
        NanoVG.nvgRadialGradient(
                vg,
                0.0F,
                0.0F,
                0.0F,
                h * 0.42F,
                rgba(C1, 1.0F, 1.0F, 1.0F, 0.2F),
                rgba(C2, 1.0F, 1.0F, 1.0F, 0.0F),
                PAINT);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, 0.0F, 0.0F, h * 0.42F);
        NanoVG.nvgFillPaint(vg, PAINT);
        NanoVG.nvgFill(vg);
        NanoVG.nvgRestore(vg);
        if (j < 0.5F) {
            float bg = 0.82F * clamp((u - 0.5F) / 0.5F) * (1.0F - j * 2.0F);
            if (bg > 0.01F) {
                text(
                        "inter-med",
                        12.5F,
                        emoteClip.name,
                        f,
                        g + h + 8.0F,
                        10,
                        0.925F,
                        0.933F,
                        0.957F,
                        bg);
            }
        }
    }

    private static void center(List<EmoteClip> list, int i, float f, float g, float h) {
        float j = g + 46.0F;
        if (i >= 0) {
            EmoteClip emoteClip = (EmoteClip) list.get(i);
            NanoVG.nvgSave(vg);
            NanoVG.nvgTranslate(vg, f, j);
            NanoVG.nvgScale(vg, 1.0F, 0.2F);
            NanoVG.nvgRadialGradient(
                    vg,
                    0.0F,
                    0.0F,
                    0.0F,
                    30.0F,
                    rgba(C1, 0.0F, 0.0F, 0.0F, 0.38F * h),
                    rgba(C2, 0.0F, 0.0F, 0.0F, 0.0F),
                    PAINT);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, -32.0F, -32.0F, 64.0F, 64.0F);
            NanoVG.nvgFillPaint(vg, PAINT);
            NanoVG.nvgFill(vg);
            NanoVG.nvgRestore(vg);
            int k = THUMBS.big(i);
            if (k != 0) {
                float l = 124.0F;
                float m = j - l * 0.96F + (1.0F - h) * 10.0F;
                NanoVG.nvgImagePattern(vg, f - l / 2.0F, m, l, l, 0.0F, k, h, PAINT);
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgRect(vg, f - l / 2.0F, m, l, l);
                NanoVG.nvgFillPaint(vg, PAINT);
                NanoVG.nvgFill(vg);
            }

            text(
                    "inter-sb",
                    15.0F,
                    emoteClip.name,
                    f,
                    j + 24.0F,
                    66,
                    0.941F,
                    0.949F,
                    0.973F,
                    0.98F * h);
            text("inter", 11.0F, "Release to play", f, j + 40.0F, 66, 0.784F, 0.804F, 0.847F, 0.72F * h);
        }
    }

    private static void text(
            String string,
            float f,
            String string1,
            float g,
            float h,
            int i,
            float j,
            float k,
            float l,
            float m) {
        NanoVG.nvgFontFace(vg, string);
        NanoVG.nvgFontSize(vg, f);
        NanoVG.nvgTextAlign(vg, i);
        NanoVG.nvgFontBlur(vg, 5.0F);
        NanoVG.nvgFillColor(vg, rgba(C1, 0.0F, 0.0F, 0.0F, 0.7F * m));
        NanoVG.nvgText(vg, g, h + 1.0F, string1);
        NanoVG.nvgFontBlur(vg, 0.0F);
        NanoVG.nvgFillColor(vg, rgba(C1, j, k, l, m));
        NanoVG.nvgText(vg, g, h, string1);
    }

    private static void circle(float f, float g, float h) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, f, g, h);
    }

    private static void circleGrad(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q) {
        NanoVG.nvgRadialGradient(vg, i, j, k, l, rgba(C1, m, n, o, p), rgba(C2, m, n, o, q), PAINT);
        circle(f, g, h);
        NanoVG.nvgFillPaint(vg, PAINT);
        NanoVG.nvgFill(vg);
    }

    private static void radial(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r) {
        NanoVG.nvgRadialGradient(vg, f, g, h, i, rgba(C1, j, k, l, m), rgba(C2, j, k, l, n), PAINT);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRect(vg, o, p, q, r);
        NanoVG.nvgFillPaint(vg, PAINT);
        NanoVG.nvgFill(vg);
    }

    private static NVGColor rgba(NVGColor nVGColor, float f, float g, float h, float i) {
        return NanoVG.nvgRGBAf(f, g, h, Math.max(0.0F, Math.min(1.0F, i)), nVGColor);
    }

    private static float clamp(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }

    private static float ease(float f) {
        f = clamp(f);
        return 1.0F - (1.0F - f) * (1.0F - f) * (1.0F - f);
    }

    private static float easeBack(float f) {
        f = clamp(f);
        float g = 1.35F;
        float h = g + 1.0F;
        float i = f - 1.0F;
        return 1.0F + h * i * i * i + g * i * i;
    }

    private static void ensure(Minecraft minecraft, int i, int j) {
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }

            ClarityFonts.loadInto(vg);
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
            GpuTexture gpuTexture = GlTextures.wrap("clarity-emote-wheel", fb.texture(), fbW, fbH);
            GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            GpuSampler gpuSampler =
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            Textures.register(
                    OVERLAY_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        }
    }

    private static final class Thumbs {
        private static final float[] L0 = norm(0.2F, 1.0F, -0.7F);
        private static final float[] L1 = norm(-0.2F, 1.0F, 0.7F);
        private final EmoteRig rig = new EmoteRig();
        private NVGLUFramebuffer[] small = new NVGLUFramebuffer[0];
        private NVGLUFramebuffer[] big = new NVGLUFramebuffer[0];
        private int skinGl;
        private int skinImg;
        private int smallPx;
        private int bigPx;
        private boolean slim;
        private float rimX;
        private float rimY;
        private final float[] sx = new float[640];
        private final float[] sy = new float[640];
        private final float[] boxDepth = new float[10];
        private final int[] order = new int[11];

        int small(int i) {
            return i < this.small.length && this.small[i] != null ? this.small[i].image() : 0;
        }

        int big(int i) {
            return i < this.big.length && this.big[i] != null ? this.big[i].image() : 0;
        }

        void prepare(long l, AbstractClientPlayer abstractClientPlayer, List<EmoteClip> list, float f) {
            int i = 0;
            boolean bl = false;

            try {
                PlayerSkin playerSkin = abstractClientPlayer.getSkin();
                bl = playerSkin.model() == PlayerModelType.SLIM;
                TextureHandle textureHandle =
                        Minecraft.getInstance()
                                .getTextureManager()
                                .getTexture(playerSkin.body().texturePath());
                if (textureHandle != null && textureHandle.textureView() != null) {
                    i = RawFramebufferUtil.getGlId(textureHandle.textureView().texture());
                }
            } catch (Throwable throwable) {
            }

            if (i > 0) {
                int m = Math.round(99.0F * f * 2.0F);
                int n = Math.round(124.0F * f * 2.0F);
                boolean bl1 =
                        i != this.skinGl
                                || bl != this.slim
                                || m != this.smallPx
                                || n != this.bigPx
                                || this.small.length != list.size();
                if (bl1) {
                    this.free(l);
                    this.skinGl = i;
                    this.slim = bl;
                    this.smallPx = m;
                    this.bigPx = n;
                    GL33C.glBindTexture(3553, i);
                    GL33C.glTexParameteri(3553, 10241, 9728);
                    GL33C.glTexParameteri(3553, 10240, 9728);
                    this.skinImg = NanoVGGL3.nvglCreateImageFromHandle(l, i, 64, 64, 65568);
                    this.small = new NVGLUFramebuffer[list.size()];
                    this.big = new NVGLUFramebuffer[list.size()];
                    int j = list.size();

                    for (int k = 0; k < j; k++) {
                        this.small[k] =
                                this.render(l, (EmoteClip) list.get(k), m, 0.8F, 0.0F, 0.0F);
                        double d = (-Math.PI / 2) + k * Math.PI * 2.0 / j;
                        this.big[k] =
                                this.render(
                                        l,
                                        (EmoteClip) list.get(k),
                                        n,
                                        0.92F,
                                        (float) Math.cos(d),
                                        (float) (-Math.sin(d)));
                    }
                }
            }
        }

        void free(long l) {
            for (NVGLUFramebuffer nVGLUFramebuffer : this.small) {
                if (nVGLUFramebuffer != null) {
                    NanoVGGL3.nvgluDeleteFramebuffer(l, nVGLUFramebuffer);
                }
            }

            for (NVGLUFramebuffer nVGLUFramebuffer1 : this.big) {
                if (nVGLUFramebuffer1 != null) {
                    NanoVGGL3.nvgluDeleteFramebuffer(l, nVGLUFramebuffer1);
                }
            }

            this.small = new NVGLUFramebuffer[0];
            this.big = new NVGLUFramebuffer[0];
            if (this.skinImg != 0) {
                NanoVG.nvgDeleteImage(l, this.skinImg);
                this.skinImg = 0;
            }

            this.skinGl = 0;
        }

        private NVGLUFramebuffer render(
                long l, EmoteClip emoteClip, int i, float f, float g, float h) {
            NVGLUFramebuffer nVGLUFramebuffer =
                    RawFramebufferUtil.createNvgFramebuffer(l, i, i, 24);
            if (nVGLUFramebuffer == null) {
                return null;
            }

            NanoVGGL3.nvgluBindFramebuffer(l, nVGLUFramebuffer);
            GL33C.glViewport(0, 0, i, i);
            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL33C.glClearStencil(0);
            GL33C.glClear(17408);
            NanoVG.nvgBeginFrame(l, i, i, 1.0F);
            NanoVG.nvgShapeAntiAlias(l, false);
            this.figure(l, emoteClip, i, f, g, h);
            NanoVG.nvgShapeAntiAlias(l, true);
            NanoVG.nvgEndFrame(l);
            return nVGLUFramebuffer;
        }

        private void figure(long l, EmoteClip emoteClip, int i, float f, float g, float h) {
            int j = this.rig.build(emoteClip.thumb, this.slim, true);
            float[] k = this.rig.quads;
            double d = Math.toRadians(emoteClip.viewYaw);
            double e = Math.toRadians(emoteClip.viewPitch);
            float m = (float) (Math.sin(d) * Math.cos(e));
            float n = (float) Math.sin(e);
            float o = (float) (Math.cos(d) * Math.cos(e));
            float p = o;
            float q = -m;
            float r = (float) Math.sqrt(p * p + q * q);
            p /= r;
            q /= r;
            float s = n * q;
            float t = o * p - m * q;
            float u = -n * p;
            float[] v = new float[] {1.0E9F, 1.0E9F, 1.0E9F};
            float[] w = new float[] {-1.0E9F, -1.0E9F, -1.0E9F};

            for (int x = 0; x < j * 4; x++) {
                int y = x / 4 * 21 + x % 4 * 3;

                for (int z = 0; z < 3; z++) {
                    v[z] = Math.min(v[z], k[y + z]);
                    w[z] = Math.max(w[z], k[y + z]);
                }
            }

            float cf = (v[0] + w[0]) / 2.0F;
            float cg = (v[1] + w[1]) / 2.0F;
            float ch = (v[2] + w[2]) / 2.0F;
            float ba = 0.001F;

            for (int bb = 0; bb < j * 4; bb++) {
                int bc = bb / 4 * 21 + bb % 4 * 3;
                float bd = k[bc] - cf;
                float be = k[bc + 1] - cg;
                float bf = k[bc + 2] - ch;
                float bg = bd * p + bf * q;
                float bh = bd * s + be * t + bf * u;
                this.sx[bb] = bg;
                this.sy[bb] = -bh;
                ba = Math.max(ba, Math.max(Math.abs(bg), Math.abs(bh)));
            }

            float ci = i / 2.0F * f / ba;
            float cj = i / 2.0F;

            for (int ck = 0; ck < j * 4; ck++) {
                this.sx[ck] = cj + this.sx[ck] * ci;
                this.sy[ck] = cj + this.sy[ck] * ci;
            }

            float cl = p * g + s * h + m * 0.35F;
            float cm = t * h + n * 0.35F;
            float cn = q * g + u * h + o * 0.35F;
            boolean bl1 = g != 0.0F || h != 0.0F;
            int co = ThemeColors.getAccentRgb();
            float bi = (co >> 16 & 0xFF) / 255.0F;
            float bj = (co >> 8 & 0xFF) / 255.0F;
            float bk = (co & 0xFF) / 255.0F;
            Arrays.fill(this.boxDepth, 0.0F);
            int[] bl = new int[10];

            for (int bm = 0; bm < j; bm++) {
                int bn = bm * 21;
                int bo = (int) k[bn + 19];

                for (int bp = 0; bp < 4; bp++) {
                    this.boxDepth[bo] =
                            this.boxDepth[bo]
                                    + ((k[bn + bp * 3] - cf) * m
                                            + (k[bn + bp * 3 + 1] - cg) * n
                                            + (k[bn + bp * 3 + 2] - ch) * o);
                }

                bl[bo] += 4;
            }

            int cp = 0;

            for (int cq = 0; cq < 10; cq++) {
                if (bl[cq] > 0) {
                    this.boxDepth[cq] = this.boxDepth[cq] / bl[cq];
                    this.order[cp++] = cq;
                }
            }

            for (int cr = 1; cr < cp; cr++) {
                int ct = this.order[cr];
                float cv = this.boxDepth[ct];

                int bq;
                for (bq = cr - 1; bq >= 0 && this.boxDepth[this.order[bq]] > cv; bq--) {
                    this.order[bq + 1] = this.order[bq];
                }

                this.order[bq + 1] = ct;
            }

            for (int cs = 0; cs < cp; cs++) {
                int cu = this.order[cs];

                for (int cw = 0; cw < 2; cw++) {
                    for (int cx = 0; cx < j; cx++) {
                        int br = cx * 21;
                        if ((int) k[br + 19] == cu && (int) k[br + 20] == cw) {
                            float bs = k[br + 12];
                            float bt = k[br + 13];
                            float bu = k[br + 14];
                            float bv = bs * m + bt * n + bu * o;
                            if (!(bv <= 1.0E-4F)) {
                                float bw =
                                        Math.min(
                                                1.0F,
                                                0.4F
                                                        + 0.6F
                                                                * (Math.max(
                                                                                0.0F,
                                                                                bs * L0[0]
                                                                                        + bt * L0[1]
                                                                                        + bu
                                                                                                * L0[
                                                                                                        2])
                                                                        + Math.max(
                                                                                0.0F,
                                                                                bs * L1[0]
                                                                                        + bt * L1[1]
                                                                                        + bu
                                                                                                * L1[
                                                                                                        2])));
                                float bx = bw;
                                float by = bw;
                                float bz = bw;
                                if (bl1) {
                                    float ca =
                                            (1.0F - bv)
                                                    * (1.0F - bv)
                                                    * Math.max(0.0F, bs * cl + bt * cm + bu * cn)
                                                    * 0.9F;
                                    bx += bi * ca;
                                    by += bj * ca;
                                    bz += bk * ca;
                                }

                                int cy = cx * 4;
                                float cb = k[br + 15];
                                float cc = k[br + 16];
                                float cd = k[br + 17];
                                float ce = k[br + 18];
                                this.tri(
                                        l,
                                        this.sx[cy],
                                        this.sy[cy],
                                        cb,
                                        cc,
                                        this.sx[cy + 1],
                                        this.sy[cy + 1],
                                        cd,
                                        cc,
                                        this.sx[cy + 2],
                                        this.sy[cy + 2],
                                        cd,
                                        ce,
                                        bx,
                                        by,
                                        bz);
                                this.tri(
                                        l,
                                        this.sx[cy],
                                        this.sy[cy],
                                        cb,
                                        cc,
                                        this.sx[cy + 2],
                                        this.sy[cy + 2],
                                        cd,
                                        ce,
                                        this.sx[cy + 3],
                                        this.sy[cy + 3],
                                        cb,
                                        ce,
                                        bx,
                                        by,
                                        bz);
                            }
                        }
                    }
                }
            }

            if (emoteClip.crown) {
                this.crown(l, emoteClip, cf, cg, ch, p, q, s, t, u, ci, cj);
            }
        }

        private void crown(
                long l,
                EmoteClip emoteClip,
                float f,
                float g,
                float h,
                float i,
                float j,
                float k,
                float m,
                float n,
                float o,
                float p) {
            float[] q = emoteClip.thumb;
            byte b = 14;
            Quaternionf quaternionf = new Quaternionf(q[b + 3], q[b + 4], q[b + 5], q[b + 6]);
            double d = Math.toRadians(q[b + 7]);
            Vector3f vector3f =
                    quaternionf
                            .transform(
                                    new Vector3f(
                                            this.slim ? -0.5F : -1.0F,
                                            (float) (-4.0 - 6.0 * Math.cos(d)),
                                            (float) (-6.0 * Math.sin(d))))
                            .add(q[b], q[b + 1], q[b + 2]);
            float r = p + ((vector3f.x - f) * i + (vector3f.z - h) * j) * o;
            float s = p - ((vector3f.x - f) * k + (vector3f.y - g) * m + (vector3f.z - h) * n) * o;
            float t = 3.1F * o;
            float u = 3.9F * o;
            float v = s + 0.6F * o;
            NanoVG.nvgLinearGradient(
                    l,
                    r - t,
                    s,
                    r + t,
                    s,
                    EmoteWheel.rgba(EmoteWheel.C1, 1.0F, 0.83F, 0.36F, 1.0F),
                    EmoteWheel.rgba(EmoteWheel.C2, 0.7F, 0.45F, 0.1F, 1.0F),
                    EmoteWheel.PAINT);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgMoveTo(l, r - t, v);
            NanoVG.nvgLineTo(l, r - t * 1.12F, v - u);
            NanoVG.nvgLineTo(l, r - t * 0.55F, v - u * 0.48F);
            NanoVG.nvgLineTo(l, r, v - u * 1.12F);
            NanoVG.nvgLineTo(l, r + t * 0.55F, v - u * 0.48F);
            NanoVG.nvgLineTo(l, r + t * 1.12F, v - u);
            NanoVG.nvgLineTo(l, r + t, v);
            NanoVG.nvgClosePath(l);
            NanoVG.nvgFillPaint(l, EmoteWheel.PAINT);
            NanoVG.nvgFill(l);

            for (int w = -1; w <= 1; w++) {
                this.dot(
                        l,
                        r + w * t * 1.12F,
                        v - u * (w == 0 ? 1.12F : 1.0F),
                        0.55F * o,
                        0.96F,
                        0.93F,
                        0.88F);
                this.dot(
                        l,
                        r + w * t * 0.58F,
                        v - u * 0.2F,
                        0.5F * o,
                        w == 0 ? 0.8F : 0.12F,
                        w == 0 ? 0.08F : 0.28F,
                        w == 0 ? 0.16F : 0.85F);
            }
        }

        private void dot(long l, float f, float g, float h, float i, float j, float k) {
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, f, g, h);
            NanoVG.nvgFillColor(l, EmoteWheel.rgba(EmoteWheel.C1, i, j, k, 1.0F));
            NanoVG.nvgFill(l);
        }

        private void tri(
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
                float r,
                float s,
                float t,
                float u) {
            float v = m - h;
            float w = n - i;
            float x = q - h;
            float y = r - i;
            float z = v * y - x * w;
            if (!(Math.abs(z) < 1.0E-6F)) {
                float ba = j - f;
                float bb = k - g;
                float bc = o - f;
                float bd = p - g;
                float be = (ba * y - bc * w) / z;
                float bf = (bc * v - ba * x) / z;
                float bg = (bb * y - bd * w) / z;
                float bh = (bd * v - bb * x) / z;
                if (!(Math.abs(be * bh - bg * bf) < 1.0E-6F)) {
                    float bi = f - be * h - bf * i;
                    float bj = g - bg * h - bh * i;
                    NanoVG.nvgSave(l);
                    NanoVG.nvgTransform(l, be, bg, bf, bh, bi, bj);
                    NanoVG.nvgImagePattern(
                            l,
                            0.0F,
                            0.0F,
                            64.0F,
                            64.0F,
                            0.0F,
                            this.skinImg,
                            1.0F,
                            EmoteWheel.PAINT);
                    EmoteWheel.PAINT.innerColor().r(s).g(t).b(u).a(1.0F);
                    EmoteWheel.PAINT.outerColor().r(s).g(t).b(u).a(1.0F);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgMoveTo(l, h, i);
                    NanoVG.nvgLineTo(l, m, n);
                    NanoVG.nvgLineTo(l, q, r);
                    NanoVG.nvgClosePath(l);
                    NanoVG.nvgFillPaint(l, EmoteWheel.PAINT);
                    NanoVG.nvgFill(l);
                    NanoVG.nvgRestore(l);
                }
            }
        }

        private static float[] norm(float f, float g, float h) {
            float i = (float) Math.sqrt(f * f + g * g + h * h);
            return new float[] {f / i, g / i, h / i};
        }
    }
}
