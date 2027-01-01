package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class ClarityDraw {
    public static final float[] BOUNDS = new float[4];

    private ClarityDraw() {}

    public static void fillRRect(long l, float f, float g, float h, float i, float j, int k) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRoundedRect(l, f, g, h, i, j);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(k, nVGColor));
            NanoVG.nvgFill(l);
        }
    }

    public static void fillRRect(
            long l, float f, float g, float h, float i, float j, NVGColor nVGColor) {
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgRoundedRect(l, f, g, h, i, j);
        NanoVG.nvgFillColor(l, nVGColor);
        NanoVG.nvgFill(l);
    }

    public static void fillRRectVarying(
            long l, float f, float g, float h, float i, float j, float k, float m, float n, int o) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRoundedRectVarying(l, f, g, h, i, j, k, m, n);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(o, nVGColor));
            NanoVG.nvgFill(l);
        }
    }

    public static void fillRRectVaryingLinear(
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
            int s,
            int t) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRoundedRectVarying(l, f, g, h, i, j, k, m, n);
            NanoVG.nvgLinearGradient(
                    l,
                    o,
                    p,
                    q,
                    r,
                    ClarityNvg.argb(s, nVGColor),
                    ClarityNvg.argb(t, nVGColor1),
                    nVGPaint);
            NanoVG.nvgFillPaint(l, nVGPaint);
            NanoVG.nvgFill(l);
        }
    }

    public static void fillRRectLinear(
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
            int p,
            int q) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRoundedRect(l, f, g, h, i, j);
            NanoVG.nvgLinearGradient(
                    l,
                    k,
                    m,
                    n,
                    o,
                    ClarityNvg.argb(p, nVGColor),
                    ClarityNvg.argb(q, nVGColor1),
                    nVGPaint);
            NanoVG.nvgFillPaint(l, nVGPaint);
            NanoVG.nvgFill(l);
        }
    }

    public static void strokeRRect(
            long l, float f, float g, float h, float i, float j, float k, int m) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            float n = k * 0.5F;
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRoundedRect(l, f + n, g + n, h - k, i - k, Math.max(0.0F, j - n));
            NanoVG.nvgStrokeColor(l, ClarityNvg.argb(m, nVGColor));
            NanoVG.nvgStrokeWidth(l, k);
            NanoVG.nvgStroke(l);
        }
    }

    public static void edgeHighlight(
            long l, float f, float g, float h, float i, boolean bl, float j) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            if (bl) {
                NanoVG.nvgMoveTo(l, f + 0.75F, g + 1.0F);
                NanoVG.nvgLineTo(l, f + 0.75F, g + i - 1.0F);
            } else {
                NanoVG.nvgMoveTo(l, f + h - 0.75F, g + 1.0F);
                NanoVG.nvgLineTo(l, f + h - 0.75F, g + i - 1.0F);
            }

            NanoVG.nvgStrokeColor(l, ClarityNvg.white(j, nVGColor));
            NanoVG.nvgStrokeWidth(l, 1.0F);
            NanoVG.nvgStroke(l);
        }
    }

    public static void textOutlined(
            long l,
            String string,
            float f,
            float g,
            int i,
            float h,
            float j,
            String string1,
            int k,
            int m,
            float n) {
        if (n <= 0.0F) {
            text(l, string, f, g, k, i, h, j, string1);
        } else {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                NanoVG.nvgFontFace(l, string);
                NanoVG.nvgFontSize(l, f);
                NanoVG.nvgTextLetterSpacing(l, g);
                NanoVG.nvgTextAlign(l, i);
                NanoVG.nvgFillColor(l, ClarityNvg.argb(m, nVGColor));

                for (int o = -1; o <= 1; o++) {
                    for (int p = -1; p <= 1; p++) {
                        if (o != 0 || p != 0) {
                            NanoVG.nvgText(l, h + o * n, j + p * n, string1);
                        }
                    }
                }
            }

            text(l, string, f, g, k, i, h, j, string1);
        }
    }

    public static void panel(
            long l, float f, float g, float h, float i, float j, int k, int m, int n, float o) {
        fillRRectLinear(l, f, g, h, i, j, f, g, f, g + i, k, m);
        if (o > 0.0F) {
            strokeRRect(l, f, g, h, i, j, o, n);
        }
    }

    public static void topHighlight(long l, float f, float g, float h, float m, float i, int j) {
        float k = Math.max(2.0F, i * 0.7F);
        fillRRect(l, f + k, g + 1.0F, Math.max(1.0F, h - k * 2.0F), 1.0F, 0.5F, j);
    }

    public static void bottomShadow(long l, float f, float g, float h, float i, float j, int k) {
        float m = Math.max(2.0F, j * 0.7F);
        fillRRect(l, f + m, g + i - 2.0F, Math.max(1.0F, h - m * 2.0F), 1.0F, 0.5F, k);
    }

    public static float text(
            long l,
            String string,
            float f,
            float g,
            NVGColor nVGColor,
            int i,
            float h,
            float j,
            String string1) {
        NanoVG.nvgFontFace(l, string);
        NanoVG.nvgFontSize(l, f);
        NanoVG.nvgTextLetterSpacing(l, g);
        NanoVG.nvgTextAlign(l, i);
        NanoVG.nvgFillColor(l, nVGColor);
        return draw(l, string1, h, j, i, f, nVGColor.a());
    }

    public static float text(
            long l,
            String string,
            float f,
            float g,
            int i,
            int j,
            float h,
            float k,
            String string1) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgFontFace(l, string);
            NanoVG.nvgFontSize(l, f);
            NanoVG.nvgTextLetterSpacing(l, g);
            NanoVG.nvgTextAlign(l, j);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(i, nVGColor));
            return draw(l, string1, h, k, j, f, (i >>> 24 & 0xFF) / 255.0F);
        }
    }

    public static float text(
            long l,
            String string,
            float f,
            float g,
            int i,
            int j,
            float h,
            float k,
            String string1,
            float m) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgFontFace(l, string);
            NanoVG.nvgFontSize(l, f);
            NanoVG.nvgTextLetterSpacing(l, g);
            NanoVG.nvgTextAlign(l, j);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(i, nVGColor));
            return draw(l, string1, h, k, j, f, m);
        }
    }

    private static float draw(long l, String string, float f, float g, int i, float h, float j) {
        Object object = RichText.prepare(string);
        if (object instanceof RichText.Layout layout) {
            try {
                return RichText.draw(l, layout, f, g, i, h, j);
            } catch (Throwable throwable) {
                RichText.emojiFailed(throwable);
                NanoVG.nvgTextAlign(l, i);
                object = RichText.prepare(string);
            }
        }

        return NanoVG.nvgText(l, f, g, object instanceof String string1 ? string1 : string);
    }

    public static float textWidth(long l, String string, float f, float g, String string1) {
        NanoVG.nvgFontFace(l, string);
        NanoVG.nvgFontSize(l, f);
        NanoVG.nvgTextLetterSpacing(l, g);
        NanoVG.nvgTextAlign(l, 9);
        Object object = RichText.prepare(string1);
        if (object instanceof RichText.Layout layout) {
            try {
                float h = RichText.width(l, layout, f);
                BOUNDS[0] = 0.0F;
                BOUNDS[1] = 0.0F;
                BOUNDS[2] = h;
                BOUNDS[3] = f * 1.2F;
                return h;
            } catch (Throwable throwable) {
                RichText.emojiFailed(throwable);
                object = RichText.prepare(string1);
            }
        }

        return NanoVG.nvgTextBounds(
                l, 0.0F, 0.0F, object instanceof String string2 ? string2 : string1, BOUNDS);
    }

    public static void hudText(long l, float f, int i, int j, float g, float h, String string) {
        text(l, "inter-sb", f, 0.0F, i, j, g, h, string);
    }
}
