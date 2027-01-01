package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import dev.clarity.Clarity;
import dev.clarity.media.MediaBridge;
import dev.clarity.render.RawFramebufferUtil;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class CarScreens {
    private static final int S = 1024;
    private static long vg;
    private static NVGLUFramebuffer fb;
    private static boolean failed;
    private static long lastDraw;
    private static int artImg = 0;
    private static int artVer = -1;
    private static final float[] levels = new float[24];
    private static final String SB = "inter-sb";
    private static final String MED = "inter-med";
    private static final int LEFT = 65;
    private static final int CENTRE = 66;
    private static final int RIGHT = 68;

    private CarScreens() {}

    public static int draw(CarScreens.State state) {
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
                fb = RawFramebufferUtil.createNvgFramebuffer(vg, 1024, 1024, 0);
                if (fb == null) {
                    failed = true;
                    return 0;
                }

                lastDraw = 0L;
            }

            long l = System.nanoTime();
            if (l - lastDraw < 33000000L) {
                return fb.texture();
            }

            lastDraw = l;
            int i = GL33C.glGetInteger(3317);
            int j = GL33C.glGetInteger(36006);
            NanoVGGL3.nvgluBindFramebuffer(vg, fb);
            GL33C.glViewport(0, 0, 1024, 1024);
            GL33C.glDisable(3089);
            GL33C.glDisable(2929);
            GL33C.glDisable(2884);
            GL33C.glColorMask(true, true, true, true);
            GL33C.glStencilMask(255);
            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
            GL33C.glClearStencil(0);
            GL33C.glClear(17408);
            GL33C.glBindBuffer(35052, 0);
            GL33C.glPixelStorei(3317, 1);
            GL33C.glPixelStorei(3314, 0);
            GL33C.glPixelStorei(3316, 0);
            GL33C.glPixelStorei(3315, 0);
            GL33C.glBindSampler(0, 0);
            MediaBridge.Snapshot snapshot = MediaBridge.get();
            NanoVG.nvgBeginFrame(vg, 1024.0F, 1024.0F, 1.0F);
            cluster(state, snapshot);
            NanoVG.nvgSave(vg);
            NanoVG.nvgTranslate(vg, 0.0F, 362.0F);
            centre(state, snapshot);
            NanoVG.nvgRestore(vg);
            NanoVG.nvgEndFrame(vg);
            GL33C.glBindFramebuffer(36160, j);
            GL33C.glPixelStorei(3317, i);
            return fb.texture();
        } catch (Throwable throwable) {
            failed = true;
            Clarity.LOGGER.warn("[Clarity] car screens failed", throwable);
            return 0;
        }
    }

    private static void fill(int i) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NanoVG.nvgFillColor(vg, ClarityNvg.argb(i, NVGColor.malloc(memoryStack)));
        }
    }

    private static void rect(float f, float g, float h, float i, int j) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRect(vg, f, g, h, i);
        fill(j);
        NanoVG.nvgFill(vg);
    }

    private static void rrect(float f, float g, float h, float i, float j, int k) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, f, g, h, i, j);
        fill(k);
        NanoVG.nvgFill(vg);
    }

    private static void text(
            String string, float f, int i, int j, float g, float h, String string1) {
        ClarityDraw.text(vg, string, f, 0.0F, i, j, g, h, string1);
    }

    private static int a(int i, float f) {
        return (Math.round(f * 255.0F) & 0xFF) << 24 | i & 16777215;
    }

    private static String clock() {
        LocalTime localTime = LocalTime.now();
        return String.format("%d:%02d", localTime.getHour(), localTime.getMinute());
    }

    private static String mmss(double d) {
        int i = (int) Math.max(0.0, Math.floor(d));
        String string1 = String.valueOf(String.format("%02d", i % 60));
        String string = String.valueOf(i / 60);
        return string + ":" + string1;
    }

    private static void cluster(CarScreens.State state, MediaBridge.Snapshot snapshot) {
        float f = 1024.0F;
        float g = 362.0F;

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NanoVG.nvgLinearGradient(
                    vg,
                    0.0F,
                    0.0F,
                    0.0F,
                    g,
                    ClarityNvg.argb(-16052976, NVGColor.malloc(memoryStack)),
                    ClarityNvg.argb(-16513786, NVGColor.malloc(memoryStack)),
                    nVGPaint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, 0.0F, 0.0F, f, g);
            NanoVG.nvgFillPaint(vg, nVGPaint);
            NanoVG.nvgFill(vg);
        }

        float p = f / 2.0F;
        float q = g * 0.6F;
        NanoVG.nvgBeginPath(vg);
        float h = 330.0F;
        float i = 150.0F;
        NanoVG.nvgMoveTo(vg, p - h, q);
        NanoVG.nvgLineTo(vg, p - h * 0.62F, q - i);
        NanoVG.nvgLineTo(vg, p + h * 0.62F, q - i);
        NanoVG.nvgLineTo(vg, p + h, q);
        NanoVG.nvgLineTo(vg, p + h * 0.62F, q + i);
        NanoVG.nvgLineTo(vg, p - h * 0.62F, q + i);
        NanoVG.nvgClosePath(vg);

        try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
            NanoVG.nvgStrokeColor(vg, ClarityNvg.argb(788529151, NVGColor.malloc(memoryStack1)));
        }

        NanoVG.nvgStrokeWidth(vg, 3.0F);
        NanoVG.nvgStroke(vg);
        float r = p - h * 0.62F;
        float j = h * 1.24F;

        for (int k = 0; k <= 9; k++) {
            float l = r + j * k / 9.0F;
            int m = k >= 8 ? -50384 : -1073741825;
            rect(l - 2.0F, q - i - 22.0F, 4.0F, 16.0F, m);
            text("inter-sb", 20.0F, m, 66, l, q - i - 30.0F, String.valueOf(k));
        }

        byte b = 36;

        for (int s = 0; s < b; s++) {
            float u = (float) s / b;
            float n = r + u * j;
            boolean bl = u < state.rpm;
            int o = bl ? (u > 0.86F ? -50384 : 0xFF000000 | state.accent) : 318767103;
            rect(n + 1.0F, q - 140.0F, j / b - 4.0F, 18.0F, o);
        }

        text("inter-sb", 150.0F, -1, 66, p, q + 52.0F, String.valueOf(Math.round(state.speed)));
        text("inter-sb", 26.0F, -1929379841, 66, p, q + 92.0F, "km/h");
        text("inter-sb", 84.0F, 0xFF000000 | state.accent, 66, p + 250.0F, q + 40.0F, state.gear);
        text("inter-sb", 22.0F, -2130706433, 66, p + 250.0F, q + 72.0F, "GEAR");
        text("inter-sb", 26.0F, 0xFF000000 | state.accent, 65, 40.0F, 60.0F, state.mode);
        text("inter-sb", 30.0F, -1, 68, f - 40.0F, 60.0F, clock());
        if (snapshot.active && snapshot.playing && !snapshot.title.isEmpty()) {
            String string1 = "inter-sb";
            float y = g - 40.0F;
            String string = String.valueOf(trim(snapshot.title, 34));
            text(string1, 22.0F, -637534209, 65, 40.0F, y, "♪ " + string);
        }

        float[][] t = new float[][] {{60.0F, 0.72F}, {f - 60.0F, 0.55F}};
        String[] strings = new String[] {"FUEL", "OIL"};

        for (int v = 0; v < 2; v++) {
            float w = t[v][0];
            float x = t[v][1];
            rect(w - 6.0F, 120.0F, 12.0F, 160.0F, 352321535);
            rect(w - 6.0F, 120.0F + 160.0F * (1.0F - x), 12.0F, 160.0F * x, -855638017);
            text("inter-sb", 16.0F, 1946157055, 66, w, 304.0F, strings[v]);
        }
    }

    private static String trim(String string, int i) {
        String string2;
        if (string.length() <= i) {
            string2 = string;
        } else {
            String string1 = String.valueOf(string.substring(0, i - 1));
            string2 = string1 + "…";
        }

        return string2;
    }

    private static void centre(CarScreens.State state, MediaBridge.Snapshot snapshot) {
        float f = 1024.0F;
        float g = 550.0F;
        int i = MediaArt.color(snapshot, 8006614);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NanoVG.nvgLinearGradient(
                    vg,
                    0.0F,
                    0.0F,
                    f,
                    g,
                    ClarityNvg.argb(-15460837, NVGColor.malloc(memoryStack)),
                    ClarityNvg.argb(-16250613, NVGColor.malloc(memoryStack)),
                    nVGPaint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, 0.0F, 0.0F, f, g);
            NanoVG.nvgFillPaint(vg, nVGPaint);
            NanoVG.nvgFill(vg);
            NVGPaint nVGPaint1 = NVGPaint.malloc(memoryStack);
            NanoVG.nvgRadialGradient(
                    vg,
                    200.0F,
                    260.0F,
                    20.0F,
                    700.0F,
                    ClarityNvg.argb(a(i, 0.33F), NVGColor.malloc(memoryStack)),
                    ClarityNvg.argb(0, NVGColor.malloc(memoryStack)),
                    nVGPaint1);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, 0.0F, 0.0F, f, g);
            NanoVG.nvgFillPaint(vg, nVGPaint1);
            NanoVG.nvgFill(vg);
        }

        text("inter-sb", 26.0F, -1, 65, 36.0F, 50.0F, clock());
        String string1 = snapshot.active && snapshot.app != null ? snapshot.app : "";
        text("inter-med", 24.0F, -1711276033, 68, f - 36.0F, 50.0F, string1);
        float t = 56.0F;
        float u = 96.0F;
        float h = 300.0F;
        if (!art(snapshot, t, u, h, 22.0F)) {
            try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
                NVGPaint nVGPaint2 = NVGPaint.malloc(memoryStack1);
                NanoVG.nvgLinearGradient(
                        vg,
                        t,
                        u,
                        t + h,
                        u + h,
                        ClarityNvg.argb(0xFF000000 | i, NVGColor.malloc(memoryStack1)),
                        ClarityNvg.argb(-15066078, NVGColor.malloc(memoryStack1)),
                        nVGPaint2);
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgRoundedRect(vg, t, u, h, h, 22.0F);
                NanoVG.nvgFillPaint(vg, nVGPaint2);
                NanoVG.nvgFill(vg);
            }

            text("inter-sb", 120.0F, 1090519039, 66, t + h / 2.0F, u + h / 2.0F + 42.0F, "♪");
        }

        float v = 400.0F;
        boolean bl = snapshot.active && !snapshot.title.isEmpty();
        text("inter-sb", 54.0F, -1, 65, v, 170.0F, bl ? trim(snapshot.title, 22) : "Nothing playing");
        text(
                "inter-med",
                36.0F,
                -1493172225,
                65,
                v,
                222.0F,
                bl ? trim(snapshot.artist, 28) : "Play something on your computer");
        float j = 290.0F;
        float k = f - v - 60.0F;
        double d = bl ? snapshot.position() : 0.0;
        double e = bl && snapshot.durSec > 0.0 ? snapshot.durSec : 0.0;
        float l = e > 0.0 ? (float) Math.min(1.0, d / e) : 0.0F;
        rrect(v, j, k, 8.0F, 4.0F, 654311423);
        rrect(v, j, k * l, 8.0F, 4.0F, 0xFF000000 | state.accent);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, v + k * l, j + 4.0F, 11.0F);
        fill(-1);
        NanoVG.nvgFill(vg);
        if (e > 0.0) {
            text("inter-med", 24.0F, -1929379841, 65, v, j + 44.0F, mmss(d));
            String string2 = "inter-med";
            float x = v + k;
            float y = j + 44.0F;
            String string = String.valueOf(mmss(e - d));
            text(string2, 24.0F, -1929379841, 68, x, y, "-" + string);
        }

        float m = 400.0F;
        float n = v + k / 2.0F;
        tri(
                n - 150.0F + 24.0F,
                m - 22.0F,
                n - 150.0F - 18.0F,
                m,
                n - 150.0F + 24.0F,
                m + 22.0F,
                -1);
        rect(n - 150.0F - 26.0F, m - 22.0F, 6.0F, 44.0F, -1);
        tri(
                n + 150.0F - 24.0F,
                m - 22.0F,
                n + 150.0F + 18.0F,
                m,
                n + 150.0F - 24.0F,
                m + 22.0F,
                -1);
        rect(n + 150.0F + 20.0F, m - 22.0F, 6.0F, 44.0F, -1);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, n, m, 52.0F);
        fill(-1);
        NanoVG.nvgFill(vg);
        if (bl && snapshot.playing) {
            rect(n - 18.0F, m - 22.0F, 12.0F, 44.0F, -16053233);
            rect(n + 6.0F, m - 22.0F, 12.0F, 44.0F, -16053233);
        } else {
            tri(n - 14.0F, m - 24.0F, n + 24.0F, m, n - 14.0F, m + 24.0F, -16053233);
        }

        double o = System.nanoTime() / 1.0E9;
        float p = h / levels.length;

        for (int q = 0; q < levels.length; q++) {
            float r =
                    bl && snapshot.playing
                            ? (float)
                                    (0.25
                                            + 0.75
                                                    * Math.abs(
                                                            Math.sin(o * (2.1 + q * 0.37) + q * 1.7)
                                                                    * Math.cos(
                                                                            o * (1.3 + q * 0.11)
                                                                                    + q * 0.6)))
                            : 0.04F;
            levels[q] = levels[q] + (r - levels[q]) * 0.35F;
            float s = 8.0F + levels[q] * 70.0F;
            rect(t + q * p + 2.0F, u + h + 110.0F - s, p - 4.0F, s, a(state.accent, 0.85F));
        }

        rect(0.0F, g - 86.0F, f, 86.0F, 268435455);
        String[] strings = new String[] {"MEDIA", "NAV", "PHONE", "CAR", "CLIMATE"};

        for (int w = 0; w < strings.length; w++) {
            text(
                    "inter-sb",
                    22.0F,
                    w == 0 ? 0xFF000000 | state.accent : -1929379841,
                    66,
                    110 + w * 200,
                    g - 34.0F,
                    strings[w]);
        }
    }

    private static void tri(float f, float g, float h, float i, float j, float k, int l) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, f, g);
        NanoVG.nvgLineTo(vg, h, i);
        NanoVG.nvgLineTo(vg, j, k);
        NanoVG.nvgClosePath(vg);
        fill(l);
        NanoVG.nvgFill(vg);
    }

    private static boolean art(MediaBridge.Snapshot snapshot, float f, float g, float h, float i) {
        if (snapshot.artVersion != artVer) {
            if (artImg > 0) {
                NanoVG.nvgDeleteImage(vg, artImg);
            }

            artImg = 0;
            artVer = snapshot.artVersion;
            if (snapshot.art != null && snapshot.art.length > 0) {
                try {
                    ByteBuffer byteBuffer = BufferUtils.createByteBuffer(snapshot.art.length);
                    byteBuffer.put(snapshot.art).flip();
                    artImg = Math.max(0, NanoVG.nvgCreateImageMem(vg, 1, byteBuffer));
                } catch (Throwable throwable) {
                    artImg = 0;
                }
            }
        }

        if (artImg > 0 && snapshot.art != null) {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.mallocInt(1);
                IntBuffer intBuffer1 = memoryStack.mallocInt(1);
                NanoVG.nvgImageSize(vg, artImg, intBuffer, intBuffer1);
                float j = Math.max(1, intBuffer.get(0));
                float k = Math.max(1, intBuffer1.get(0));
                float l = Math.max(h / j, h / k);
                float m = j * l;
                float n = k * l;
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(
                        vg,
                        f - (m - h) * 0.5F,
                        g - (n - h) * 0.5F,
                        m,
                        n,
                        0.0F,
                        artImg,
                        1.0F,
                        nVGPaint);
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgRoundedRect(vg, f, g, h, h, i);
                NanoVG.nvgFillPaint(vg, nVGPaint);
                NanoVG.nvgFill(vg);
            }

            return true;
        } else {
            return false;
        }
    }

    public static final class State {
        public float speed;
        public float rpm;
        public String gear = "N";
        public String mode = "STREET";
        public int accent = 15906565;

    }
}
