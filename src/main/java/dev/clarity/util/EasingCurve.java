package dev.clarity.util;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EasingCurve {
    public static final EasingCurve LINEAR =
            new EasingCurve(new double[] {0.0, 1.0}, new double[] {0.0, 1.0});
    private static final int LUT = 256;
    private static final Pattern PAIR = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private final double[] lut = new double[257];

    private EasingCurve(double[] d, double[] e) {
        int i = d.length;
        double[] f = new double[i - 1];
        double[] g = new double[i - 1];

        for (int j = 0; j < i - 1; j++) {
            f[j] = d[j + 1] - d[j];
            g[j] = (e[j + 1] - e[j]) / f[j];
        }

        double[] w = new double[i];
        if (i == 2) {
            w[0] = w[1] = g[0];
        } else {
            for (int k = 1; k < i - 1; k++) {
                if (g[k - 1] * g[k] <= 0.0) {
                    w[k] = 0.0;
                } else {
                    double h = 2.0 * f[k] + f[k - 1];
                    double m = f[k] + 2.0 * f[k - 1];
                    w[k] = (h + m) / (h / g[k - 1] + m / g[k]);
                }
            }

            w[0] = endSlope(f[0], f[1], g[0], g[1]);
            w[i - 1] = endSlope(f[i - 2], f[i - 3], g[i - 2], g[i - 3]);
        }

        int x = 0;

        for (int y = 0; y <= 256; y++) {
            double l = y / 256.0;

            while (x < i - 2 && l > d[x + 1]) {
                x++;
            }

            double n = d[x];
            double o = f[x];
            double p = (l - n) / o;
            double q = e[x];
            double r = e[x + 1];
            double s = q + w[x] * o / 3.0;
            double t = r - w[x + 1] * o / 3.0;
            double u = 1.0 - p;
            double v = u * u * u * q + 3.0 * u * u * p * s + 3.0 * u * p * p * t + p * p * p * r;
            this.lut[y] = Math.max(0.0, Math.min(1.0, v));
        }

        this.lut[0] = 0.0;
        this.lut[256] = 1.0;
    }

    private static double endSlope(double d, double e, double f, double g) {
        double h = ((2.0 * d + e) * f - d * g) / (d + e);
        if (h * f <= 0.0) {
            return 0.0;
        } else {
            return f * g <= 0.0 && Math.abs(h) > 3.0 * Math.abs(f) ? 3.0 * f : h;
        }
    }

    public double sample(double d) {
        if (!(d > 0.0)) {
            return 0.0;
        }

        if (d >= 1.0) {
            return 1.0;
        }

        double e = d * 256.0;
        int i = (int) e;
        double f = e - i;
        return this.lut[i] + (this.lut[i + 1] - this.lut[i]) * f;
    }

    public static EasingCurve parse(String string) {
        if (string == null) {
            return LINEAR;
        }

        ArrayList<double[]> arrayList = new ArrayList<>();
        Matcher matcher = PAIR.matcher(string);

        while (matcher.find()) {
            double d;
            double f;
            try {
                d = Double.parseDouble(matcher.group(1));
                f = Double.parseDouble(matcher.group(2));
            } catch (NumberFormatException numberFormatException) {
                continue;
            }

            if (Double.isFinite(d) && Double.isFinite(f)) {
                arrayList.add(
                        new double[] {clamp(d, 0.0, 100.0) / 100.0, clamp(f, 0.0, 100.0) / 100.0});
            }
        }

        if (arrayList.isEmpty()) {
            return LINEAR;
        }

        arrayList.sort((h, m) -> Double.compare(h[0], m[0]));
        int j = arrayList.size() + 2;
        double[] e = new double[j];
        double[] g = new double[j];
        e[0] = 0.0;
        g[0] = 0.0;

        for (int i = 0; i < arrayList.size(); i++) {
            e[i + 1] = ((double[]) arrayList.get(i))[0];
            g[i + 1] = ((double[]) arrayList.get(i))[1];
        }

        e[j - 1] = 1.0;
        g[j - 1] = 1.0;

        for (int k = 1; k < j; k++) {
            if (e[k] < e[k - 1] + 0.001) {
                e[k] = Math.min(1.0, e[k - 1] + 0.001);
            }
        }

        for (int l = j - 2; l >= 1; l--) {
            if (e[l] > e[l + 1] - 0.001) {
                e[l] = Math.max(0.0, e[l + 1] - 0.001);
            }
        }

        return new EasingCurve(e, g);
    }

    private static double clamp(double d, double e, double f) {
        return Math.max(e, Math.min(f, d));
    }
}
