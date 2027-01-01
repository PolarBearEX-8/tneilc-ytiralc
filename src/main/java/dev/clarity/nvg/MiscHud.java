package dev.clarity.nvg;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import dev.clarity.modules.utility.AntiCheatDetector;
import dev.clarity.modules.visual.BpsCounter;
import dev.clarity.modules.visual.ClarityIcon;
import dev.clarity.modules.visual.TextDisplay;
import dev.clarity.util.Chroma;
import dev.clarity.util.ClResource;
import dev.clarity.util.ThemeColors;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class MiscHud {
    public static final String BPS = "BPS";
    public static final String ICON = "Clarity Icon";
    public static final String TEXT = "Text Display";
    public static final String ANTICHEAT = "AC Detector";
    private static int logoImg = 0;
    private static int glowImg = 0;
    private static long imgVg = 0L;

    private MiscHud() {}

    public static void drawAntiCheat(long l, float f, float g) {
        AntiCheatDetector antiCheatDetector = AntiCheatDetector.getInstance();
        if (antiCheatDetector != null && antiCheatDetector.isEnabled()) {
            boolean bl = antiCheatDetector.scanning();
            boolean bl1 = antiCheatDetector.found().isEmpty();
            String string = bl ? "Scanning" : (bl1 ? "None detected" : antiCheatDetector.found());
            String string5;
            if (!bl && !bl1 && antiCheatDetector.showConfidence()) {
                String string4 =
                        String.valueOf(Math.round(antiCheatDetector.confidence() * 100.0F));
                string5 = string4 + "%";
            } else {
                string5 = "";
            }

            String string1 = string5;
            if (HudStyle.islands()) {
                IslandsHud.antiCheat(l, antiCheatDetector, string, string1, f, g);
            } else {
                float h = antiCheatDetector.textSize();
                float i = 8.0F;
                float j = 6.0F;
                float k = Math.round(h * 1.3F + i * 1.6F);
                String string2 = HudStyle.fontBold();
                String string3 = HudStyle.fontMedium();
                float m = HudStyle.textWidth(l, string2, h, 0.0F, string);
                float n =
                        string1.isEmpty()
                                ? 0.0F
                                : j
                                        + HudStyle.numberWidth(
                                                l, string3, h * 0.85F, 0.0F, "ac.value", false,
                                                string1);
                float o = i * 2.0F + m + n;
                float[] p =
                        HudStyle.place(
                                l,
                                "AC Detector",
                                antiCheatDetector.anchor(),
                                antiCheatDetector.offsetX(),
                                antiCheatDetector.offsetY(),
                                o,
                                k,
                                f,
                                g);
                HudStyle.panel(l, p[0], p[1], o, k, Math.min(k * 0.5F, HudStyle.radius()), 1.0F);
                float q = p[1] + k * 0.5F + 0.5F;
                HudStyle.drawText(
                        l,
                        string2,
                        h,
                        0.0F,
                        argb(!bl && !bl1 ? HudStyle.text() : HudStyle.muted(), 1.0F),
                        17,
                        p[0] + i,
                        q,
                        string);
                if (!string1.isEmpty()) {
                    HudStyle.drawNumber(
                            l,
                            string3,
                            h * 0.85F,
                            0.0F,
                            argb(HudStyle.accent(), 1.0F),
                            17,
                            p[0] + i + m + j,
                            q,
                            "ac.value",
                            false,
                            string1);
                }
            }
        }
    }

    public static void drawText(long l, float f, float g) {
        TextDisplay textDisplay = TextDisplay.INSTANCE;
        if (textDisplay != null && textDisplay.isEnabled()) {
            String string = textDisplay.text() == null ? "" : textDisplay.text().strip();
            if (string.isEmpty()) {
                if (!HudLayout.isEditing()) {
                    return;
                }

                string = "Text";
            }

            boolean bl = HudStyle.islands();
            boolean bl1 = textDisplay.background();
            String string1 = HudStyle.font(textDisplay.weight());
            float h = textDisplay.textSize();
            float i = bl1 ? textDisplay.padding() : 0.0F;
            float j = i * (bl ? 1.4F : 1.0F);
            float k = i * (bl ? 0.92F : 0.65F);
            float m = HudStyle.textWidth(l, string1, h, 0.0F, string) + j * 2.0F;
            float n = Math.round(h * 1.25F + k * 2.0F);
            float[] o =
                    HudStyle.place(
                            l,
                            "Text Display",
                            textDisplay.anchor(),
                            textDisplay.offsetX(),
                            textDisplay.offsetY(),
                            m,
                            n,
                            f,
                            g);
            if (bl1) {
                HudStyle.panel(
                        l,
                        o[0],
                        o[1],
                        m,
                        n,
                        bl ? n * 0.5F : Math.min(n * 0.5F, HudStyle.radius()),
                        1.0F);
            }

            float p = o[0] + j;
            float q = o[1] + n * 0.5F + 0.5F;
            if ("Gradient".equals(textDisplay.color())) {
                HudElements.gradientText(
                        l,
                        string1,
                        h,
                        1,
                        p,
                        q,
                        string,
                        HudStyle.accent(),
                        HudStyle.accent2(),
                        1.0F);
            } else {
                int r =
                        switch (textDisplay.color()) {
                            case "Accent" ->
                                    HudStyle.accent();
                            case "Rainbow" ->
                                    colour(
                                            "Rainbow",
                                            null,
                                            16777215,
                                            System.nanoTime() / 1.0E9 * textDisplay.rainbowSpeed(),
                                            0.0F);
                            case "Custom" ->
                                    ThemeColors.parseHexRgb(textDisplay.customColor(), 16777215);
                            default -> HudStyle.text();
                        };
                HudStyle.drawText(l, string1, h, 0.0F, argb(r, 1.0F), 17, p, q, string);
            }
        }
    }

    public static void drawBps(long l, float f, float g) {
        BpsCounter bpsCounter = BpsCounter.INSTANCE;
        if (bpsCounter != null && bpsCounter.isEnabled()) {
            if (HudStyle.islands()) {
                IslandsHud.bps(l, bpsCounter, f, g);
            } else {
                float h = 1.0F;
                int i = HudStyle.text();
                int j = HudStyle.accent();
                int k = HudStyle.muted();
                float m = 8.0F;
                float n = bpsCounter.valueSize();
                float o = Math.max(7.0F, n * 0.73F);
                boolean bl = "km/h".equals(bpsCounter.unit());
                float p = bl ? 3.6F : 1.0F;
                Locale locale = Locale.ROOT;
                String string4 = String.valueOf(bpsCounter.decimals());
                String string =
                        String.format(
                                locale, "%." + string4 + "f", bpsCounter.bps() * p);
                String string1 =
                        "None".equals(bpsCounter.unit()) ? "" : (bl ? " km/h" : " b/s");
                String string2 =
                        bpsCounter.showLabel() && bpsCounter.labelText() != null
                                ? bpsCounter.labelText()
                                : "";
                float q =
                        string2.isEmpty()
                                ? 0.0F
                                : HudStyle.textWidth(l, HudStyle.fontMedium(), o, 0.3F, string2)
                                        + 6.0F;
                float r =
                        HudStyle.numberWidth(
                                l, HudStyle.fontBold(), n, 0.0F, "bps.value", false, string);
                float s = HudStyle.textWidth(l, HudStyle.fontMedium(), o, 0.0F, string1);
                String string3 =
                        bpsCounter.graph() && bpsCounter.showPeak()
                                ? String.format(Locale.ROOT, "max %.1f", bpsCounter.peak() * p)
                                : "";
                float t =
                        string3.isEmpty()
                                ? 0.0F
                                : HudStyle.textWidth(
                                                l, HudStyle.fontMedium(), o * 0.9F, 0.0F, string3)
                                        + 8.0F;
                float u = n * 1.3F;
                float v = bpsCounter.graph() ? bpsCounter.graphWidth() : 0.0F;
                float w = bpsCounter.graph() ? bpsCounter.graphHeight() : 0.0F;
                float x = Math.max(q + r + s + t, v) + m * 2.0F;
                float y = m * 2.0F + u + (bpsCounter.graph() ? w + 5.0F : 0.0F);
                float[] z =
                        HudStyle.place(
                                l,
                                "BPS",
                                bpsCounter.anchor(),
                                bpsCounter.offsetX(),
                                bpsCounter.offsetY(),
                                x,
                                y,
                                f,
                                g);
                float ba = z[0];
                float bb = z[1];
                HudStyle.panel(l, ba, bb, x, y, HudStyle.radius(), 1.0F);
                float bc = bb + m + u * 0.5F;
                float bd = ba + m;
                if (!string2.isEmpty()) {
                    HudStyle.drawText(
                            l, HudStyle.fontMedium(), o, 0.3F, argb(j, 1.0F), 17, bd, bc, string2);
                }

                bd += q;
                HudStyle.drawNumber(
                        l,
                        HudStyle.fontBold(),
                        n,
                        0.0F,
                        argb(i, 1.0F),
                        17,
                        bd,
                        bc,
                        "bps.value",
                        false,
                        string);
                HudStyle.drawText(
                        l,
                        HudStyle.fontMedium(),
                        o,
                        0.0F,
                        argb(k, 1.0F),
                        17,
                        bd + r,
                        bc + 0.6F,
                        string1);
                if (!string3.isEmpty()) {
                    HudStyle.drawText(
                            l,
                            HudStyle.fontMedium(),
                            o * 0.9F,
                            0.0F,
                            argb(k, 0.85F),
                            20,
                            ba + x - m,
                            bc + 0.6F,
                            string3);
                }

                if (bpsCounter.graph()) {
                    drawGraph(
                            l,
                            bpsCounter,
                            ba + m,
                            bb + m + u + 5.0F,
                            x - m * 2.0F,
                            w,
                            j,
                            1.0F,
                            1.0F,
                            true);
                }
            }
        }
    }

    static void drawGraph(
            long l,
            BpsCounter bpsCounter,
            float f,
            float g,
            float h,
            float i,
            int j,
            float k,
            float m,
            boolean bl) {
        int n = Math.min(bpsCounter.graphLength(), 200);
        float o = Math.max(4.317F, bpsCounter.peak() * 1.15F);
        if (bl) {
            ClarityDraw.fillRRect(l, f, g + i - 0.5F, h, 1.0F, 0.0F, argb(j, 0.18F * k));
        }

        float p = g + i - i * (5.612F / o);
        if (bl && bpsCounter.sprintGuide() && p > g + 2.0F) {
            ClarityDraw.fillRRect(l, f, p, h, 0.6F * m, 0.0F, argb(j, 0.08F * k));
        }

        String string = bpsCounter.graphColor();
        int q = "Gradient".equals(string) ? HudStyle.accent2() : j;
        if ("Speed".equals(string)) {
            float r = Math.min(1.0F, bpsCounter.sample(0) / 8.0F);
            j = Chroma.hsv(0.33F * (1.0F - r), 0.7F, 1.0F);
            q = j;
        }

        int w = Math.min(n, Math.max(2, bpsCounter.samples()));
        if (w >= 2) {
            float s = h / (n - 1);
            NanoVG.nvgSave(l);
            NanoVG.nvgIntersectScissor(l, f, g - 1.0F, h, i + 2.0F);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
                if (bpsCounter.graphFill()) {
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgMoveTo(l, f + h, g + i);

                    for (int t = 0; t < w; t++) {
                        NanoVG.nvgLineTo(
                                l,
                                f + h - t * s,
                                g + i - i * Math.min(1.0F, bpsCounter.sample(t) / o));
                    }

                    NanoVG.nvgLineTo(l, f + h - (w - 1) * s, g + i);
                    NanoVG.nvgClosePath(l);
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgLinearGradient(
                            l,
                            f,
                            g,
                            f,
                            g + i,
                            ClarityNvg.argb(argb(j, 0.35F * k), nVGColor),
                            ClarityNvg.argb(argb(j, 0.0F), nVGColor1),
                            nVGPaint);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                }

                NanoVG.nvgBeginPath(l);

                for (int x = 0; x < w; x++) {
                    float u = f + h - x * s;
                    float v = g + i - i * Math.min(1.0F, bpsCounter.sample(x) / o);
                    if (x == 0) {
                        NanoVG.nvgMoveTo(l, u, v);
                    } else {
                        NanoVG.nvgLineTo(l, u, v);
                    }
                }

                if (q != j) {
                    NVGPaint nVGPaint1 = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgLinearGradient(
                            l,
                            f,
                            g,
                            f + h,
                            g,
                            ClarityNvg.argb(argb(q, k), nVGColor),
                            ClarityNvg.argb(argb(j, k), nVGColor1),
                            nVGPaint1);
                    NanoVG.nvgStrokePaint(l, nVGPaint1);
                } else {
                    NanoVG.nvgStrokeColor(l, ClarityNvg.argb(argb(j, k), nVGColor));
                }

                NanoVG.nvgStrokeWidth(l, Math.max(0.5F, bpsCounter.lineWidth() * m));
                NanoVG.nvgLineJoin(l, 1);
                NanoVG.nvgLineCap(l, 1);
                NanoVG.nvgStroke(l);
                float y = g + i - i * Math.min(1.0F, bpsCounter.sample(0) / o);
                ClarityDraw.fillRRect(
                        l,
                        f + h - 2.0F * m,
                        y - 2.0F * m,
                        4.0F * m,
                        4.0F * m,
                        2.0F * m,
                        argb(j, k));
            }

            NanoVG.nvgRestore(l);
        }
    }

    public static void onContextDestroyed() {
        glowImg = 0;
        logoImg = 0;
        imgVg = 0L;
    }

    private static int load(long l, String string) {
        try (InputStream inputStream = ClResource.stream(MiscHud.class, string)) {
            if (inputStream == null) {
                return 0;
            }

            byte[] b = inputStream.readAllBytes();
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
            byteBuffer.put(b).flip();
            return NanoVG.nvgCreateImageMem(l, 1, byteBuffer);
        } catch (Throwable throwable) {
            return 0;
        }
    }

    public static void drawIcon(long l, float f, float g) {
        ClarityIcon clarityIcon = ClarityIcon.INSTANCE;
        if (clarityIcon != null && clarityIcon.isEnabled()) {
            if (imgVg != l) {
                glowImg = 0;
                logoImg = 0;
                imgVg = l;
            }

            if (logoImg == 0) {
                logoImg = load(l, "/assets/clarity/textures/fx/clarity_logo_clean.png");
            }

            if (glowImg == 0) {
                glowImg = load(l, "/assets/clarity/textures/fx/clarity_logo_glow.png");
            }

            if (logoImg > 0) {
                float h = clarityIcon.size();
                float i = 1.0F;
                boolean bl = HudStyle.islands();
                boolean bl1 = bl || clarityIcon.background();
                if (bl) {
                    h *= 0.72F;
                }

                float j =
                        bl
                                ? h * 0.36F
                                : (bl1
                                        ? Math.max(
                                                clarityIcon.bgPadding() > 0.0F ? 2.0F : 0.0F,
                                                h * clarityIcon.bgPadding())
                                        : 0.0F);
                float k = h + j * 2.0F;
                float[] m =
                        HudStyle.place(
                                l,
                                "Clarity Icon",
                                clarityIcon.anchor(),
                                clarityIcon.offsetX(),
                                clarityIcon.offsetY(),
                                k,
                                k,
                                f,
                                g);
                float n = m[0];
                float o = m[1];
                if (bl1) {
                    HudStyle.panel(
                            l,
                            n,
                            o,
                            k,
                            k,
                            bl ? k / 2.0F : Math.min(k / 2.0F, HudStyle.radius()),
                            i);
                }

                float p = n + j;
                float q = o + j;
                double d = System.nanoTime() / 1.0E9;
                double e = d * clarityIcon.rainbowSpeed();
                int r =
                        colour(
                                clarityIcon.colorMode(),
                                clarityIcon.customColor(),
                                16777215,
                                e,
                                0.0F);

                int s =
                        switch (clarityIcon.glowColor()) {
                            case "Match" ->
                                    "Rainbow".equals(clarityIcon.colorMode())
                                            ? colour("Rainbow", null, 16777215, e, 0.05F)
                                            : r;
                            case "Theme 2" ->
                                    HudStyle.accent2();
                            case "Custom" ->
                                    ThemeColors.parseHexRgb(
                                            clarityIcon.glowCustom(), HudStyle.accent());
                            default ->
                                    "Rainbow".equals(clarityIcon.colorMode())
                                            ? colour("Rainbow", null, 16777215, e, 0.05F)
                                            : HudStyle.accent();
                        };
                float z = bl ? 0.0F : clarityIcon.glow();
                float ba =
                        clarityIcon.spin()
                                ? (float) Math.toRadians(d * clarityIcon.spinSpeed() % 360.0)
                                : 0.0F;
                float t = p + h / 2.0F;
                float u = q + h / 2.0F;
                NanoVG.nvgSave(l);
                NanoVG.nvgTranslate(l, t, u);
                if (ba != 0.0F) {
                    NanoVG.nvgRotate(l, ba);
                }

                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NVGColor nVGColor = NVGColor.malloc(memoryStack);
                    if (z > 0.01F && glowImg > 0) {
                        float v = h * 2.0F;
                        int w = (int) Math.ceil(z);

                        for (int x = 0; x < w; x++) {
                            float y = Math.min(1.0F, z - x) * i;
                            if (y <= 0.01F) {
                                break;
                            }

                            NanoVG.nvgImagePattern(
                                    l, -v / 2.0F, -v / 2.0F, v, v, 0.0F, glowImg, 1.0F, nVGPaint);
                            nVGPaint.innerColor(ClarityNvg.argb(argb(s, y), nVGColor));
                            nVGPaint.outerColor(ClarityNvg.argb(argb(s, y), nVGColor));
                            NanoVG.nvgBeginPath(l);
                            NanoVG.nvgRect(l, -v / 2.0F, -v / 2.0F, v, v);
                            NanoVG.nvgFillPaint(l, nVGPaint);
                            NanoVG.nvgFill(l);
                        }
                    }

                    NanoVG.nvgImagePattern(
                            l, -h / 2.0F, -h / 2.0F, h, h, 0.0F, logoImg, 1.0F, nVGPaint);
                    nVGPaint.innerColor(ClarityNvg.argb(argb(r, i), nVGColor));
                    nVGPaint.outerColor(ClarityNvg.argb(argb(r, i), nVGColor));
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRect(l, -h / 2.0F, -h / 2.0F, h, h);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                }

                NanoVG.nvgRestore(l);
            }
        }
    }

    private static int colour(String string, Object object, int i, double d, float f) {
        return switch (string) {
            case "Theme" ->
                    HudStyle.accent();
            case "Theme 2" ->
                    HudStyle.accent2();
            case "White" ->
                    16777215;
            case "Rainbow" ->
                    Chroma.hsv((float) ((d / 6.0 + f) % 1.0), 0.6F, 1.0F);
            case "Custom" ->
                    ThemeColors.parseHexRgb(object, i);
            default -> i;
        };
    }

    private static int argb(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static int mix(int i, int j, float f) {
        int k = (int) ((i >> 16 & 0xFF) + ((j >> 16 & 0xFF) - (i >> 16 & 0xFF)) * f);
        int l = (int) ((i >> 8 & 0xFF) + ((j >> 8 & 0xFF) - (i >> 8 & 0xFF)) * f);
        int m = (int) ((i & 0xFF) + ((j & 0xFF) - (i & 0xFF)) * f);
        return k << 16 | l << 8 | m;
    }
}
