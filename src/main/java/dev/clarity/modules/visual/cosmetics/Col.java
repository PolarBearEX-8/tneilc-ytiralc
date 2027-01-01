package dev.clarity.modules.visual.cosmetics;

public final class Col {
    public static final int WHITE = -1;

    private Col() {}

    public static int a(int i) {
        return i >>> 24 & 0xFF;
    }

    public static int r(int i) {
        return i >>> 16 & 0xFF;
    }

    public static int g(int i) {
        return i >>> 8 & 0xFF;
    }

    public static int b(int i) {
        return i & 0xFF;
    }

    public static int argb(int i, int j, int k, int l) {
        return clamp(i) << 24 | clamp(j) << 16 | clamp(k) << 8 | clamp(l);
    }

    public static int clamp(int i) {
        return i < 0 ? 0 : Math.min(i, 255);
    }

    public static double clamp01(double d) {
        return d < 0.0 ? 0.0 : Math.min(d, 1.0);
    }

    public static int mix(int i, int j, double d) {
        d = clamp01(d);
        return argb(
                (int) (a(i) + (a(j) - a(i)) * d),
                (int) (r(i) + (r(j) - r(i)) * d),
                (int) (g(i) + (g(j) - g(i)) * d),
                (int) (b(i) + (b(j) - b(i)) * d));
    }

    public static int alpha(int i, double d) {
        return argb((int) (a(i) * d), r(i), g(i), b(i));
    }

    public static int withA(int i, double d) {
        return argb((int) (255.0 * clamp01(d)), r(i), g(i), b(i));
    }

    public static int shade(int i, double d) {
        return argb(a(i), (int) (r(i) * d), (int) (g(i) * d), (int) (b(i) * d));
    }

    public static int tint(int i, double d) {
        return mix(i, i & 0xFF000000 | 16777215, d);
    }

    public static int dark(int i, double d) {
        return mix(i, i & 0xFF000000, d);
    }
}
