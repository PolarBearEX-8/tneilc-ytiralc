package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;

public final class SdfCosmetic {
    public static final int HALO = 0;
    public static final int CANDLES = 1;
    public static final int BANDANA = 2;
    public static final int DURAG = 3;
    public static final String[] HATS = new String[] {"Halo", "Candles", "Bandana", "Durag"};
    public static final int[][] HAT_COLORS =
            new int[][] {
                {16770976, 16761418},
                {15721414, 16757575},
                {11542060, 16183784},
                {2105643, 14014948}
            };
    public static final int KATANAS = 0;
    public static final int SLING = 1;
    public static final int BACKPACK = 2;
    public static final String[] BACKS = new String[] {"Twin Katanas", "Sling Bag", "Backpack"};
    public static final int[][] BACK_COLORS =
            new int[][] {{1316124, 14692671}, {2698037, 15001840}, {2698037, 15001840}};
    public static final String HAT_SHADER = "sdfhat";
    private static final float[][] HAT_BOX =
            new float[][] {
                {0.0F, 0.18F, -0.03F, 0.42F, 0.22F, 0.42F},
                {0.0F, 0.12F, 0.0F, 0.31F, 0.22F, 0.31F},
                {0.0F, -0.11F, -0.02F, 0.3F, 0.098F, 0.32F},
                {0.0F, -0.14F, -0.018F, 0.295F, 0.21F, 0.315F}
            };
    private static final float[][] BACK_BOX =
            new float[][] {
                {0.0F, -0.325F, -0.08F, 0.4F, 0.5F, 0.1F},
                {0.0F, -0.34F, 0.02F, 0.285F, 0.39F, 0.3F},
                {0.0F, -0.32F, -0.01F, 0.285F, 0.375F, 0.32F}
            };

    private SdfCosmetic() {}

    public static boolean bag(int i) {
        return i == 1 || i == 2;
    }

    public static boolean wraps(int i) {
        return i == 2 || i == 3;
    }

    public static int hatVariant(int i) {
        return i;
    }

    public static int backVariant(int i) {
        return 10 + i;
    }

    public static int hat(String string) {
        return indexOf(HATS, string);
    }

    public static int back(String string) {
        return indexOf(BACKS, string);
    }

    public static float[] hatBox(int i) {
        return HAT_BOX[i];
    }

    public static float[] backBox(int i) {
        return BACK_BOX[i];
    }

    public static void proxy(
            TargetFx.Sink sink, float[] f, float[] g, float[] h, float[] i, float j, float[] k) {
        float l = 1.02F;
        float m = k[3] * l;
        float n = k[4] * l;
        float o = k[5] * l;
        float[] p =
                new float[] {
                    f[0] + (g[0] * k[0] + h[0] * k[1] + i[0] * k[2]) * j,
                    f[1] + (g[1] * k[0] + h[1] * k[1] + i[1] * k[2]) * j,
                    f[2] + (g[2] * k[0] + h[2] * k[1] + i[2] * k[2]) * j
                };
        float q = -(p[0] * g[0] + p[1] * g[1] + p[2] * g[2]) / j;
        float r = -(p[0] * h[0] + p[1] * h[1] + p[2] * h[2]) / j;
        float s = -(p[0] * i[0] + p[1] * i[1] + p[2] * i[2]) / j;
        boolean bl = Math.abs(q) < m && Math.abs(r) < n && Math.abs(s) < o;
        float[][] t = new float[][] {g, h, i};
        float[] u = new float[] {m, n, o};
        float[] v = new float[] {q, r, s};

        for (int w = 0; w < 3; w++) {
            int x = (w + 1) % 3;
            int y = (w + 2) % 3;

            for (int b = -1; b <= 1; b += 2) {
                boolean bl1 = b * v[w] > u[w];
                if (bl ? !bl1 : bl1) {
                    float[] z = t[w];
                    float[] ba = t[x];
                    float[] bb = t[y];
                    float bc = p[0] + z[0] * u[w] * b * j;
                    float bd = p[1] + z[1] * u[w] * b * j;
                    float be = p[2] + z[2] * u[w] * b * j;
                    float bf = ba[0] * u[x] * j;
                    float bg = ba[1] * u[x] * j;
                    float bh = ba[2] * u[x] * j;
                    float bi = bb[0] * u[y] * j;
                    float bj = bb[1] * u[y] * j;
                    float bk = bb[2] * u[y] * j;
                    v(sink, bc - bf - bi, bd - bg - bj, be - bh - bk);
                    v(sink, bc + bf - bi, bd + bg - bj, be + bh - bk);
                    v(sink, bc + bf + bi, bd + bg + bj, be + bh + bk);
                    v(sink, bc - bf - bi, bd - bg - bj, be - bh - bk);
                    v(sink, bc + bf + bi, bd + bg + bj, be + bh + bk);
                    v(sink, bc - bf + bi, bd - bg + bj, be - bh + bk);
                }
            }
        }
    }

    private static void v(TargetFx.Sink sink, float f, float g, float h) {
        sink.v(f, g, h, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F);
    }

    private static int indexOf(String[] strings, String string) {
        if (string != null) {
            for (int i = 0; i < strings.length; i++) {
                if (strings[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }
}
