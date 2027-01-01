package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.util.EasingCurve;

final class CurveEditor {
    static final float PICK_R = 8.0F;
    private static final float PAD = 9.0F;
    private static final Pattern PAIR = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");

    private CurveEditor() {}

    static List<double[]> parse(String string) {
        ArrayList<double[]> arrayList = new ArrayList<>();
        if (string == null) {
            return arrayList;
        }

        Matcher matcher = PAIR.matcher(string);

        while (matcher.find()) {
            try {
                double d = Double.parseDouble(matcher.group(1)) / 100.0;
                double e = Double.parseDouble(matcher.group(2)) / 100.0;
                arrayList.add(
                        new double[] {
                            Math.max(0.0, Math.min(1.0, d)), Math.max(0.0, Math.min(1.0, e))
                        });
            } catch (NumberFormatException numberFormatException) {
            }
        }

        arrayList.sort((f, g) -> Double.compare(f[0], g[0]));
        return arrayList;
    }

    static String format(List<double[]> list) {
        StringBuilder stringBuilder = new StringBuilder();

        for (double[] d : (Iterable<double[]>) list) {
            if (stringBuilder.length() > 0) {
                stringBuilder.append(", ");
            }

            stringBuilder
                    .append(Math.round(d[0] * 100.0))
                    .append(':')
                    .append(Math.round(d[1] * 100.0));
        }

        return stringBuilder.toString();
    }

    private static float sx(float f, float g, double d) {
        return (float) (f + 9.0F + (g - 18.0F) * d);
    }

    private static float sy(float f, float g, double d) {
        return (float) (f + g - 9.0F - (g - 18.0F) * d);
    }

    static int pick(List<double[]> list, float f, float g, float h, float i, float j, float k) {
        int l = -1;
        float m = 64.0F;

        for (int n = 0; n < list.size(); n++) {
            float o = sx(f, h, ((double[]) list.get(n))[0]) - j;
            float p = sy(g, i, ((double[]) list.get(n))[1]) - k;
            float q = o * o + p * p;
            if (q <= m) {
                m = q;
                l = n;
            }
        }

        return l;
    }

    static double[] at(float f, float g, float h, float i, float j, float k) {
        double d = (j - f - 9.0F) / Math.max(1.0F, h - 18.0F);
        double e = (g + i - 9.0F - k) / Math.max(1.0F, i - 18.0F);
        d = Math.max(0.0, Math.min(1.0, d));
        e = Math.max(0.0, Math.min(1.0, e));
        if (e < 0.03) {
            e = 0.0;
        } else if (e > 0.97) {
            e = 1.0;
        }

        return new double[] {d, e};
    }

    static void draw(
            Canvas canvas,
            Theme theme,
            float f,
            float g,
            float h,
            float i,
            List<double[]> list,
            int j,
            boolean bl) {
        canvas.rect(f, g, h, i, 6.0F, Theme.a(Theme.mix(theme.bg, theme.text, 0.06F), 0.92F));
        canvas.stroke(
                f,
                g,
                h,
                i,
                6.0F,
                1.0F,
                Theme.a(bl ? theme.accent : theme.border, bl ? 0.8F : 0.9F));
        float k = sx(f, h, 0.0);
        float l = sx(f, h, 1.0);
        float m = sy(g, i, 0.0);
        float n = sy(g, i, 1.0);

        for (int o = 1; o < 4; o++) {
            float p = k + (l - k) * o / 4.0F;
            canvas.line(p, g + 4.0F, p, g + i - 4.0F, 1.0F, Theme.a(theme.text, 0.05F));
        }

        canvas.line(k, m, l, n, 1.0F, Theme.a(theme.text, 0.16F));
        canvas.text("inter-med", 8.0F, f + 6.0F, g + 8.0F, 17, Theme.a(theme.muted, 0.7F), "DONE");
        canvas.text(
                "inter-med",
                8.0F,
                f + h - 6.0F,
                g + i - 8.0F,
                20,
                Theme.a(theme.muted, 0.7F),
                "TIME");
        EasingCurve easingCurve = EasingCurve.parse(format(list));
        byte b = 72;
        float q = k;
        float r = m;

        for (int s = 1; s <= b; s++) {
            double d = (double) s / b;
            float u = sx(f, h, d);
            float v = sy(g, i, easingCurve.sample(d));
            canvas.line(q, r, u, v, 2.0F, Theme.a(theme.accent, 0.95F));
            q = u;
            r = v;
        }

        if (list.isEmpty()) {
            canvas.text(
                    "inter-med",
                    9.5F,
                    f + h / 2.0F,
                    g + i / 2.0F - 10.0F,
                    18,
                    Theme.a(theme.muted, 0.9F),
                    "click to place points");
        }

        canvas.ring(k, m, 3.5F, 1.5F, Theme.a(theme.text, 0.5F));
        canvas.ring(l, n, 3.5F, 1.5F, Theme.a(theme.text, 0.5F));

        for (int w = 0; w < list.size(); w++) {
            float x = sx(f, h, ((double[]) list.get(w))[0]);
            float t = sy(g, i, ((double[]) list.get(w))[1]);
            if (w == j) {
                canvas.circle(x, t, 8.0F, Theme.a(theme.accent, 0.25F));
            }

            canvas.circle(x, t, 4.5F, -1);
            canvas.ring(x, t, 4.5F, 1.8F, theme.accent);
        }

        if (!list.isEmpty()) {
            canvas.text(
                    "inter-med",
                    8.0F,
                    f + h - 6.0F,
                    g + 8.0F,
                    20,
                    Theme.a(theme.muted, 0.7F),
                    "right click: remove");
            canvas.text(
                    "inter-med",
                    8.5F,
                    f + 6.0F,
                    g + i - 8.0F,
                    17,
                    Theme.a(theme.accent, 0.95F),
                    "clear");
        }
    }
}
