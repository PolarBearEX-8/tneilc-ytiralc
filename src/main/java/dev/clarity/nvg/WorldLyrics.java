package dev.clarity.nvg;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.WorldRenderEvent;
import dev.clarity.media.LyricsStore;
import dev.clarity.modules.visual.Lyrics;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class WorldLyrics {
    private static volatile WorldLyrics.Feed feed;
    private static final int W = 2048;
    private static final int H = 512;
    private static long vg;
    private static NVGLUFramebuffer fb;
    private static boolean failed;
    private static boolean listening;
    private static float alpha;
    private static long lastNs;
    private static int shownLine = -2;
    private static int prevLine = -2;
    private static long switchNs;
    private static double yawS = Double.NaN;
    private static double pitchS;
    private static double elevS;
    private static float textW;
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> render(f);
    private static double ringYaw = Double.NaN;
    private static int prog = 0;
    private static int vao;
    private static int fbo;
    private static int fboTex;
    private static int uInv;
    private static int uMode;
    private static int uA;
    private static int uB;
    private static int uArc;
    private static int uCol;
    private static int uDepth;
    private static boolean lightFailed;
    private static final Matrix4f VP = new Matrix4f();
    private static final Matrix4f INV = new Matrix4f();
    private static final FloatBuffer M16 = BufferUtils.createFloatBuffer(16);

    private WorldLyrics() {}

    public static void feed(
            List<LyricsStore.Line> list,
            int i,
            double d,
            boolean bl,
            int j,
            int k,
            int l,
            String string,
            String string1,
            float f,
            float g) {
        Lyrics lyrics = Lyrics.INSTANCE;
        boolean bl1 =
                lyrics != null && lyrics.isEnabled() && !"Off".equals(lyrics.worldMode());
        if (bl1 && !listening) {
            listening = true;
            WorldRenderEvent.register(LISTENER);
        }

        if (list == null) {
            WorldLyrics.Feed feedx = feed;
            if (feedx == null || System.nanoTime() - feedx.at >= 50000000L || feedx.lines == null) {
                feed = null;
            }
        } else {
            feed =
                    new WorldLyrics.Feed(
                            list, i, d, bl, System.nanoTime(), j, k, l, string, string1, f, g);
        }
    }

    private static int indexAt(List<LyricsStore.Line> list, double d) {
        int i = 0;
        int j = list.size() - 1;
        int k = -1;

        while (i <= j) {
            int l = i + j >>> 1;
            if (((LyricsStore.Line) list.get(l)).start <= d) {
                k = l;
                i = l + 1;
            } else {
                j = l - 1;
            }
        }

        return k;
    }

    private static void render(float f) {
        Lyrics lyrics = Lyrics.INSTANCE;
        Minecraft minecraft = Minecraft.getInstance();
        String string = lyrics != null && lyrics.isEnabled() ? lyrics.worldMode() : "Off";
        long l = System.nanoTime();
        float g = lastNs == 0L ? 0.016F : Math.min(0.1F, (float) (l - lastNs) / 1.0E9F);
        lastNs = l;
        WorldLyrics.Feed feedx = feed;
        boolean bl =
                feedx != null
                        && l - feedx.at < 400000000L
                        && !"Off".equals(string)
                        && minecraft.player != null;
        float h = bl ? feedx.alpha : 0.0F;
        alpha = alpha + (h - alpha) * (1.0F - (float) Math.exp(-g * 8.0F));
        if ("Off".equals(string) && alpha < 0.01F) {
            WorldRenderEvent.unregister(LISTENER);
            listening = false;
        } else if (!(alpha < 0.01F) && feedx != null && minecraft.player != null) {
            double d = feedx.t + (feedx.playing ? (l - feedx.at) / 1.0E9 : 0.0);
            int i = indexAt(feedx.lines, d);
            int j = draw(feedx, i, d, l);
            if (j != 0) {
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                float[] k = new float[3];
                float[] m = new float[3];
                float[] n = new float[3];
                WorldFx.axes(k, m, n);
                float o = lyrics.worldSize();
                double e = Math.atan2(-n[0], n[2]);
                double p = Math.asin(Math.max(-1.0F, Math.min(1.0F, -n[1])));
                if (Double.isNaN(yawS)) {
                    yawS = e;
                    pitchS = p;
                    elevS = 0.3;
                }

                double q = wrap(e - yawS);
                float r = alpha;
                WorldFx.begin();
                double[] s = null;
                switch (string) {
                    case "Sky":
                        yawS = yawS + q * (1.0 - Math.exp(-g / 1.0));
                        double bi = Math.max(0.1, Math.min(0.7, -p * 0.35 + 0.28));
                        elevS = elevS + (bi - elevS) * (1.0 - Math.exp(-g / 1.2));
                        double bk = Math.cos(elevS);
                        double[] bn =
                                new double[] {
                                    -Math.sin(yawS) * bk, Math.sin(elevS), Math.cos(yawS) * bk
                                };
                        double[] w = new double[] {-Math.cos(yawS), 0.0, -Math.sin(yawS)};
                        double[] bp = cross(w, bn);
                        double bq = 40.0;
                        double bs = bq * Math.tan(Math.toRadians(32.0F * o));
                        quad(scl(bn, bq), w, bp, bs, bs * 512.0 / 2048.0, 1.0F, r);
                        break;
                    case "Floating":
                        yawS = yawS + q * (1.0 - Math.exp(-g / 0.45));
                        double bh = Math.max(-0.45, Math.min(0.45, p));
                        pitchS = pitchS + (bh - pitchS) * (1.0 - Math.exp(-g / 0.45));
                        double bj = lyrics.worldDistance();
                        double bm = Math.cos(pitchS);
                        double[] bo =
                                new double[] {
                                    -Math.sin(yawS) * bm, -Math.sin(pitchS), Math.cos(yawS) * bm
                                };
                        double[] y = scl(bo, bj);
                        double[] br = scl(y, -1.0);
                        double ba = len(br);
                        double[] bc = scl(br, 1.0 / ba);
                        double[] bt = norm(cross(new double[] {0.0, 1.0, 0.0}, bc));
                        double[] be = cross(bc, bt);
                        double bf = 1.25 * o * bj / 3.0;
                        quad(y, bt, be, bf, bf * 512.0 / 2048.0, 0.0F, r);
                        double bg = Math.min(1.0F, textW / 2048.0F) * bf;
                        s =
                                new double[] {
                                    y[0] - bt[0] * bg,
                                    y[1] - bt[1] * bg,
                                    y[2] - bt[2] * bg,
                                    y[0] + bt[0] * bg,
                                    y[1] + bt[1] * bg,
                                    y[2] + bt[2] * bg
                                };
                        break;
                    default:
                        double t = lyrics.worldDistance();
                        Vec3 vec31 = minecraft.player.getEyePosition(f);
                        double[] u =
                                new double[] {
                                    vec31.x - vec3.x, vec31.y - vec3.y - 0.15, vec31.z - vec3.z
                                };
                        double v = l / 1.0E9 * 0.12;
                        double x = Math.atan2(Math.cos(yawS0()), -Math.sin(yawS0())) + v;
                        double z = Math.min(5.969026041820607, 4.4 * o / t);
                        double bb = z * t * 512.0 / 2048.0;
                        ring(u, t, x, z, bb, r);
                        double bd = Math.min(1.0F, textW / 2048.0F) * z;
                        s = new double[] {u[0], u[1], u[2], t, x - bd / 2.0, x + bd / 2.0, -1.0};
                }

                WorldFx.flushTextured(
                        "lyricsworld", false, false, j, false, shader -> shader.setUniform1i("uTex", 0));
                if (s != null && lyrics.worldLight() > 0.01F) {
                    lightPass(s, feedx.hi1, lyrics.worldLight() * r);
                }
            }
        }
    }

    private static double yawS0() {
        if (Double.isNaN(ringYaw)) {
            ringYaw = yawS;
        }

        return ringYaw;
    }

    private static void quad(
            double[] d, double[] e, double[] f, double g, double h, float i, float j) {
        float[][] k =
                new float[][] {
                    {-1.0F, -1.0F},
                    {1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, 1.0F}
                };

        for (float[] l : k) {
            double m = d[0] + e[0] * g * l[0] + f[0] * h * l[1];
            double n = d[1] + e[1] * g * l[0] + f[1] * h * l[1];
            double o = d[2] + e[2] * g * l[0] + f[2] * h * l[1];
            WorldFx.vertex(
                    (float) m,
                    (float) n,
                    (float) o,
                    (l[0] + 1.0F) * 0.5F,
                    (l[1] + 1.0F) * 0.5F,
                    1.0F,
                    1.0F,
                    1.0F,
                    j,
                    i,
                    0.0F);
        }
    }

    private static void ring(double[] d, double e, double f, double g, double h, float i) {
        byte b = 96;

        for (int j = 0; j < b; j++) {
            double k = (double) j / b;
            double l = (double) (j + 1) / b;
            double m = f + (k - 0.5) * g;
            double n = f + (l - 0.5) * g;
            double o = d[0] + Math.cos(m) * e;
            double p = d[2] + Math.sin(m) * e;
            double q = d[0] + Math.cos(n) * e;
            double r = d[2] + Math.sin(n) * e;
            double s = d[1] - h / 2.0;
            double t = d[1] + h / 2.0;
            float[][] u =
                    new float[][] {
                        {(float) o, (float) s, (float) p, (float) k, 0.0F},
                        {(float) q, (float) s, (float) r, (float) l, 0.0F},
                        {(float) q, (float) t, (float) r, (float) l, 1.0F},
                        {(float) o, (float) t, (float) p, (float) k, 1.0F}
                    };

            for (int v : new int[] {0, 1, 2, 0, 2, 3}) {
                WorldFx.vertex(
                        u[v][0], u[v][1], u[v][2], u[v][3], u[v][4], 1.0F, 1.0F, 1.0F, i, 0.0F,
                        0.0F);
            }
        }
    }

    private static int draw(WorldLyrics.Feed feed, int i, double d, long l) {
        if (failed) {
            return 0;
        }

        try {
            if (vg == 0L) {
                vg = NanoVGGL3.nvgCreate(3);
                if (vg == 0L) {
                    failed = true;
                    return 0;
                }

                ClarityFonts.loadInto(vg);
            }

            if (fb == null) {
                fb = RawFramebufferUtil.createNvgFramebuffer(vg, 2048, 512, 0);
                if (fb == null) {
                    failed = true;
                    return 0;
                }
            }

            if (i != shownLine) {
                prevLine = shownLine;
                shownLine = i;
                switchNs = l;
            }

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                int j = GL11.glGetInteger(3317);
                NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                GL11.glViewport(0, 0, 2048, 512);
                GL11.glDisable(3089);
                GL11.glDisable(2929);
                GL11.glDisable(2884);
                GL11.glColorMask(true, true, true, true);
                GL11.glStencilMask(255);
                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL11.glClearStencil(0);
                GL11.glClear(17408);
                GL15.glBindBuffer(35052, 0);
                GL11.glPixelStorei(3317, 1);
                GL11.glPixelStorei(3314, 0);
                GL33.glBindSampler(0, 0);
                NanoVG.nvgBeginFrame(vg, 2048.0F, 512.0F, 1.0F);
                paint(feed, i, d, l);
                NanoVG.nvgEndFrame(vg);
                GL11.glPixelStorei(3317, j);
            }

            return fb.texture();
        } catch (Throwable throwable1) {
            failed = true;
            Clarity.LOGGER.warn("[Clarity] world lyrics failed", throwable1);
            return 0;
        }
    }

    private static void paint(WorldLyrics.Feed feed, int i, double d, long l) {
        List<LyricsStore.Line> list = feed.lines;
        double e = LyricsHud.ease(Math.min(1.0, (l - switchNs) / 1.0E9 / 0.35));
        float f = 1024.0F;
        float g = 215.04F;
        textW = 0.0F;
        if (i >= 0 && i < list.size()) {
            float h = (float) (g + (1.0 - e) * 70.0);
            float j = (float) (0.62 + 0.38 * e);
            textW = line(feed, (LyricsStore.Line) list.get(i), d, f, h, j, (float) e, true);
        }

        if (prevLine >= 0 && prevLine < list.size() && e < 1.0) {
            line(
                    feed,
                    (LyricsStore.Line) list.get(prevLine),
                    d,
                    f,
                    (float) (g - e * 90.0),
                    (float) (1.0 - 0.25 * e),
                    (float) (1.0 - e),
                    false);
        }

        int k = i + 1;

        while (k < list.size() && ((LyricsStore.Line) list.get(k)).isBreak) {
            k++;
        }

        if (k < list.size() && k >= 0) {
            line(
                    feed,
                    (LyricsStore.Line) list.get(k),
                    d,
                    f,
                    g + 150.0F,
                    0.5F,
                    0.42F * (float) e,
                    false);
        }
    }

    private static float line(
            WorldLyrics.Feed feed,
            LyricsStore.Line line,
            double d,
            float f,
            float g,
            float h,
            float i,
            boolean bl) {
        if (i <= 0.003F) {
            return 0.0F;
        }

        String string = line.isBreak ? "•  •  •" : line.text;
        if (string.isEmpty()) {
            return 0.0F;
        }

        float j = 132.0F;
        float k = LyricsHud.measure(vg, feed.face, j, string);
        if (k > 1904.64F) {
            j *= 1904.64F / k;
            k = 1904.64F;
        }

        j *= h;
        k *= h;
        byte b = 18;
        NanoVG.nvgSave(vg);
        NanoVG.nvgTranslate(vg, f, g);
        float l = -k * 0.5F;
        boolean bl1 = feed.effect.startsWith("Sweep");
        boolean bl2 = feed.effect.contains("Glow") || feed.glow > 0.0F;
        LyricsHud.textSolid(vg, feed.face, j, b, 0.0F, j * 0.03F, string, 0, 0.35F * i, j * 0.06F);
        if (!bl) {
            LyricsHud.textSolid(
                    vg, feed.face, j, b, 0.0F, 0.0F, string, feed.text, 0.85F * i, 0.0F);
            NanoVG.nvgRestore(vg);
            return k;
        }

        double e = Math.max(0.0, Math.min(1.0, line.progress(d - 0.15)));
        if (bl2) {
            LyricsHud.textSolid(
                    vg,
                    feed.face,
                    j,
                    b,
                    0.0F,
                    0.0F,
                    string,
                    feed.hi1,
                    0.6F * i * Math.max(0.3F, feed.glow) * (float) Math.min(1.0, e * 1.4 + 0.2),
                    j * 0.14F);
        }

        if (!bl1) {
            LyricsHud.textGradient(
                    vg,
                    feed.face,
                    j,
                    b,
                    string,
                    l,
                    l + Math.max(1.0F, k),
                    feed.hi1,
                    feed.hi2,
                    i);
            NanoVG.nvgRestore(vg);
            return k;
        }

        LyricsHud.textSolid(vg, feed.face, j, b, 0.0F, 0.0F, string, feed.text, i * 0.45F, 0.0F);
        float m = j * 0.7F;
        if (e >= 1.0) {
            LyricsHud.textGradient(
                    vg,
                    feed.face,
                    j,
                    b,
                    string,
                    l,
                    l + Math.max(1.0F, k),
                    feed.hi1,
                    feed.hi2,
                    i);
        } else if (e > 0.0) {
            float n = l + (float) e * k;
            NanoVG.nvgSave(vg);
            NanoVG.nvgIntersectScissor(
                    vg, l - j, -j, Math.max(0.0F, n - m * 0.5F - l + j), j * 2.0F);
            LyricsHud.textGradient(
                    vg,
                    feed.face,
                    j,
                    b,
                    string,
                    l,
                    l + Math.max(1.0F, k),
                    feed.hi1,
                    feed.hi2,
                    i);
            NanoVG.nvgRestore(vg);
            NanoVG.nvgSave(vg);
            NanoVG.nvgIntersectScissor(vg, n - m * 0.5F, -j, m * 1.5F, j * 2.0F);
            int o =
                    LyricsHud.mix(
                            feed.hi1,
                            feed.hi2,
                            k > 0.0F ? Math.max(0.0F, Math.min(1.0F, (n - l) / k)) : 0.0F);
            LyricsHud.textFade(vg, feed.face, j, b, string, n - m * 0.5F, n + m, o, i);
            NanoVG.nvgRestore(vg);
        }

        NanoVG.nvgFontBlur(vg, 0.0F);
        NanoVG.nvgRestore(vg);
        return k;
    }

    private static void lightPass(double[] d, int i, float f) {
        if (!lightFailed) {
            try {
                Minecraft minecraft = Minecraft.getInstance();
                RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                if (renderTarget == null || StreamProofCameraState.insideStreamPass) {
                    return;
                }

                int j = RawFramebufferUtil.getColorTextureId(renderTarget);
                int k = RawFramebufferUtil.getDepthTextureId(renderTarget);
                if (j == 0 || k == 0) {
                    return;
                }

                if (!SkyShaderRenderer.classicViewProjection(VP)) {
                    return;
                }

                VP.invert(INV);
                if (prog == 0 && !program()) {
                    lightFailed = true;
                    return;
                }

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (fbo == 0 || fboTex != j) {
                        if (fbo == 0) {
                            fbo = GL30.glGenFramebuffers();
                        }

                        GL30.glBindFramebuffer(36160, fbo);
                        GL30.glFramebufferTexture2D(36160, 36064, 3553, j, 0);
                        fboTex = j;
                    }

                    GL30.glBindFramebuffer(36160, fbo);
                    GL11.glDrawBuffer(36064);
                    GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                    GL11.glDisable(3089);
                    GL11.glDisable(2929);
                    GL11.glDepthMask(false);
                    GL11.glDisable(2884);
                    GL11.glEnable(3042);
                    GL14.glBlendFuncSeparate(1, 1, 0, 1);
                    GL20.glUseProgram(prog);
                    M16.clear();
                    INV.get(M16);
                    GL20.glUniformMatrix4fv(uInv, false, M16);
                    boolean bl = d.length == 7;
                    GL20.glUniform1i(uMode, bl ? 2 : 1);
                    GL20.glUniform3f(uA, (float) d[0], (float) d[1], (float) d[2]);
                    GL20.glUniform3f(uB, (float) d[3], (float) d[4], (float) d[5]);
                    GL20.glUniform3f(
                            uArc,
                            bl ? (float) d[3] : 0.0F,
                            bl ? (float) d[4] : 0.0F,
                            bl ? (float) d[5] : 0.0F);
                    GL20.glUniform4f(
                            uCol,
                            (i >> 16 & 0xFF) / 255.0F,
                            (i >> 8 & 0xFF) / 255.0F,
                            (i & 0xFF) / 255.0F,
                            f);
                    GlStateManager._activeTexture(33984);
                    GL11.glBindTexture(3553, k);
                    int l = GL11.glGetInteger(35097);
                    GL33.glBindSampler(0, 0);
                    GL20.glUniform1i(uDepth, 0);
                    GL30.glBindVertexArray(vao);
                    GL11.glDrawArrays(4, 0, 3);
                    GL33.glBindSampler(0, l);
                }
            } catch (Throwable throwable1) {
                lightFailed = true;
            }
        }
    }

    private static boolean program() {
        int i = shader(35633, "#version 330 core\nout vec2 vUv;\nvoid main() {\n    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);\n    vUv = p;\n    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);\n}\n");
        int j = shader(35632, "#version 330 core\nin vec2 vUv;\nout vec4 outColor;\nuniform sampler2D uDepth;\nuniform mat4 uInv;\nuniform int uMode;\nuniform vec3 uA, uB, uArc;\nuniform vec4 uCol;\nvec3 posAt(vec2 uv, float d) { vec4 w = uInv * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0); return w.xyz / w.w; }\nvoid main() {\n    float d = 1.0 - texture(uDepth, vUv).r;\n    if (d >= 0.99999) discard;\n    vec3 P = posAt(vUv, d);\n    vec3 Q;\n    if (uMode == 1) {\n        vec3 ab = uB - uA;\n        float h = clamp(dot(P - uA, ab) / max(dot(ab, ab), 1e-6), 0.0, 1.0);\n        Q = uA + ab * h;\n    } else {\n        vec2 rel = P.xz - uA.xz;\n        float ang = atan(rel.y, rel.x);\n        float mid = (uArc.y + uArc.z) * 0.5, hw = (uArc.z - uArc.y) * 0.5;\n        float da = mod(ang - mid + 3.14159265, 6.2831853) - 3.14159265;\n        da = clamp(da, -hw, hw);\n        float a = mid + da;\n        Q = vec3(uA.x + cos(a) * uArc.x, uA.y, uA.z + sin(a) * uArc.x);\n    }\n    vec3 toL = Q - P;\n    float dist = length(toL);\n    if (dist > 4.0) discard;\n    vec3 N = normalize(cross(dFdx(P), dFdy(P)));\n    if (dot(N, -P) < 0.0) N = -N;\n    float ndl = max(dot(N, toL / max(dist, 1e-4)), 0.0) * 0.8 + 0.2;\n    float fall = 1.0 / (1.0 + dist * dist * 2.2) * (1.0 - smoothstep(2.5, 4.0, dist));\n    vec3 c = uCol.rgb * uCol.a * fall * ndl * 0.55;\n    outColor = vec4(c, 0.0);\n}\n");
        if (i != 0 && j != 0) {
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                GL20.glDeleteProgram(k);
                return false;
            } else {
                uInv = GL20.glGetUniformLocation(k, "uInv");
                uMode = GL20.glGetUniformLocation(k, "uMode");
                uA = GL20.glGetUniformLocation(k, "uA");
                uB = GL20.glGetUniformLocation(k, "uB");
                uArc = GL20.glGetUniformLocation(k, "uArc");
                uCol = GL20.glGetUniformLocation(k, "uCol");
                uDepth = GL20.glGetUniformLocation(k, "uDepth");
                vao = GL30.glGenVertexArrays();
                prog = k;
                return true;
            }
        } else {
            return false;
        }
    }

    private static int shader(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            GL20.glDeleteShader(j);
            return 0;
        } else {
            return j;
        }
    }

    private static double wrap(double d) {
        while (d > Math.PI) {
            d -= Math.PI * 2;
        }

        while (d < -Math.PI) {
            d += Math.PI * 2;
        }

        return d;
    }

    private static double[] scl(double[] d, double e) {
        return new double[] {d[0] * e, d[1] * e, d[2] * e};
    }

    private static double len(double[] d) {
        return Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
    }

    private static double[] norm(double[] d) {
        double e = len(d);
        return e < 1.0E-9 ? new double[] {1.0, 0.0, 0.0} : scl(d, 1.0 / e);
    }

    private static double[] cross(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    private record Feed(
            List<LyricsStore.Line> lines,
            int active,
            double t,
            boolean playing,
            long at,
            int hi1,
            int hi2,
            int text,
            String face,
            String effect,
            float glow,
            float alpha) {}
}
