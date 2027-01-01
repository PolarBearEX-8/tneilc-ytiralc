package dev.clarity.compat;

public final class Nums {
    private Nums() {}

    public static int clamp(int i, int j, int k) {
        return Math.min(Math.max(i, j), k);
    }

    public static long clamp(long l, long m, long n) {
        return Math.min(Math.max(l, m), n);
    }

    public static float clamp(float f, float g, float h) {
        return f < g ? g : Math.min(f, h);
    }

    public static double clamp(double d, double e, double f) {
        return d < e ? e : Math.min(d, f);
    }
}
