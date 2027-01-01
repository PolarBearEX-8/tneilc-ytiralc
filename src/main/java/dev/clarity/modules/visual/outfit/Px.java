package dev.clarity.modules.visual.outfit;

final class Px {
    static final int CLEAR = 0;

    private Px() {}

    static double hash(double d, double e, double f, int i) {
        int j = (int) Math.floor(d);
        int k = (int) Math.floor(e);
        int l = (int) Math.floor(f);
        int m = j * 374761393 + k * 668265263 + l * 1274126177 + i * 1442695041;
        m = (m ^ m >>> 13) * 1274126177;
        m ^= m >>> 16;
        return (m & 16777215) / 1.6777216E7;
    }

    static double noise(double d, double e, double f, double g, int i) {
        d /= g;
        e /= g;
        f /= g;
        double h = d - Math.floor(d);
        double j = e - Math.floor(e);
        double k = f - Math.floor(f);
        h = h * h * (3.0 - 2.0 * h);
        j = j * j * (3.0 - 2.0 * j);
        k = k * k * (3.0 - 2.0 * k);
        double l = 0.0;

        for (int m = 0; m < 8; m++) {
            int n = m & 1;
            int o = m >> 1 & 1;
            int p = m >> 2 & 1;
            double q = (n == 1 ? h : 1.0 - h) * (o == 1 ? j : 1.0 - j) * (p == 1 ? k : 1.0 - k);
            l += q * hash(Math.floor(d) + n, Math.floor(e) + o, Math.floor(f) + p, i);
        }

        return l;
    }

    static int mul(int i, double d) {
        int j = (int) Math.min(255L, Math.round((i >> 16 & 0xFF) * d));
        int k = (int) Math.min(255L, Math.round((i >> 8 & 0xFF) * d));
        int l = (int) Math.min(255L, Math.round((i & 0xFF) * d));
        return i & 0xFF000000 | j << 16 | k << 8 | l;
    }

    static int mix(int i, int j, double d) {
        int k = (int) Math.round((i >> 16 & 0xFF) * (1.0 - d) + (j >> 16 & 0xFF) * d);
        int l = (int) Math.round((i >> 8 & 0xFF) * (1.0 - d) + (j >> 8 & 0xFF) * d);
        int m = (int) Math.round((i & 0xFF) * (1.0 - d) + (j & 0xFF) * d);
        return 0xFF000000 | k << 16 | l << 8 | m;
    }

    static boolean border(int i, int j, int k, int l) {
        return k >= 3 && l >= 3 && (i == 0 || j == 0 || i == k - 1 || j == l - 1);
    }

    static Outfit.Paint plain(int i, double d, boolean bl) {
        return (box, q, f, g, h, k, l, m, n) -> {
            double o = hash(f, g, h, i);
            int p = o < 0.22 ? mul(i, 1.0 - d) : (o > 0.85 ? mul(i, 1.0 + d * 0.8) : i);
            if (bl && border(k, l, m, n)) {
                p = mul(p, 0.78);
            }

            return p | 0xFF000000;
        };
    }

    static Outfit.Paint plain(int i) {
        return plain(i, 0.07, true);
    }

    static Outfit.Paint onFace(int i, Outfit.Paint paint, Outfit.Paint paint1) {
        return (box, k, d, e, f, l, m, n, o) ->
                (k == i ? paint : paint1).at(box, k, d, e, f, l, m, n, o);
    }
}
