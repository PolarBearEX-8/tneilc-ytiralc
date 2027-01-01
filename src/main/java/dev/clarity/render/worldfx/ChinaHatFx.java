package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;

public final class ChinaHatFx {
    public static final String[] STYLES =
            new String[] {
                "Gradient", "Glass", "Hologram", "Aurora", "Galaxy", "Plasma", "Rainbow", "Neon"
            };
    static final int P_CONE = 0;
    static final int P_RIM = 1;
    private static final float[] PX = new float[455];
    private static final float[] PY = new float[455];
    private static final float[] PZ = new float[455];
    private static final float[] RA = new float[3];
    private static final float[] RB = new float[3];
    private static final float[] RC = new float[3];
    private static final float[] RD = new float[3];

    private ChinaHatFx() {}

    public static int variant(String string) {
        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equalsIgnoreCase(string)) {
                return i + 1;
            }
        }

        return 1;
    }

    public static void build(
            TargetFx.Sink sink,
            float[] f,
            float[] g,
            float[] h,
            float[] i,
            float j,
            float k,
            boolean bl,
            float bw) {
        byte b = 64;
        byte c = 6;
        float l = j * 0.09F;
        float m = f[0] + h[0] * k;
        float n = f[1] + h[1] * k;
        float o = f[2] + h[2] * k;
        float[] p = PX;
        float[] q = PY;
        float[] r = PZ;

        for (int s = 0; s <= b; s++) {
            double d = s * Math.PI * 2.0 / b;
            float u = (float) Math.cos(d);
            float v = (float) Math.sin(d);
            float w = f[0] + (g[0] * u + i[0] * v) * j - h[0] * l;
            float x = f[1] + (g[1] * u + i[1] * v) * j - h[1] * l;
            float y = f[2] + (g[2] * u + i[2] * v) * j - h[2] * l;

            for (int z = 0; z <= c; z++) {
                float ba = (float) z / c;
                int bb = s * (c + 1) + z;
                p[bb] = m + (w - m) * ba;
                q[bb] = n + (x - n) * ba;
                r[bb] = o + (y - o) * ba;
            }
        }

        for (int bc = 0; bc < b; bc++) {
            float be = (float) bc / b;
            float t = (float) (bc + 1) / b;

            for (int bh = 0; bh < c; bh++) {
                float bj = (float) bh / c;
                float bm = (float) (bh + 1) / c;
                int bo = bc * (c + 1) + bh;
                int bq = (bc + 1) * (c + 1) + bh;
                int bs = (bc + 1) * (c + 1) + bh + 1;
                int bu = bc * (c + 1) + bh + 1;
                v(sink, p, q, r, bo, be, bj, 0);
                v(sink, p, q, r, bq, t, bj, 0);
                v(sink, p, q, r, bs, t, bm, 0);
                v(sink, p, q, r, bo, be, bj, 0);
                v(sink, p, q, r, bs, t, bm, 0);
                v(sink, p, q, r, bu, be, bm, 0);
            }
        }

        if (bl) {
            float bd = j * 0.035F;

            for (int bf = 0; bf < b; bf++) {
                float bg = (float) bf / b;
                float bi = (float) (bf + 1) / b;
                int bk = bf * (c + 1) + c;
                int bn = (bf + 1) * (c + 1) + c;
                float[] bp = rimPt(p, q, r, bk, f, h, -bd, l, RA);
                float[] br = rimPt(p, q, r, bn, f, h, -bd, l, RB);
                float[] bt = rimPt(p, q, r, bn, f, h, bd, l, RC);
                float[] bv = rimPt(p, q, r, bk, f, h, bd, l, RD);
                sink.v(bp[0], bp[1], bp[2], bg, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
                sink.v(br[0], br[1], br[2], bi, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
                sink.v(bt[0], bt[1], bt[2], bi, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
                sink.v(bp[0], bp[1], bp[2], bg, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
                sink.v(bt[0], bt[1], bt[2], bi, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
                sink.v(bv[0], bv[1], bv[2], bg, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F);
            }
        }
    }

    private static void v(
            TargetFx.Sink sink, float[] f, float[] g, float[] h, int i, float j, float k, int l) {
        sink.v(f[i], g[i], h[i], j, k, 1.0F, 1.0F, 1.0F, 1.0F, l, 0.0F);
    }

    private static float[] rimPt(
            float[] f,
            float[] g,
            float[] h,
            int i,
            float[] j,
            float[] k,
            float l,
            float m,
            float[] n) {
        float o = j[0] - k[0] * m;
        float p = j[1] - k[1] * m;
        float q = j[2] - k[2] * m;
        float r = f[i] - o;
        float s = g[i] - p;
        float t = h[i] - q;
        float u = (float) Math.sqrt(r * r + s * s + t * t);
        if (u < 1.0E-6F) {
            u = 1.0F;
        }

        float v = l / u;
        n[0] = f[i] + r * v - k[0] * Math.abs(l) * 0.4F;
        n[1] = g[i] + s * v - k[1] * Math.abs(l) * 0.4F;
        n[2] = h[i] + t * v - k[2] * Math.abs(l) * 0.4F;
        return n;
    }
}
