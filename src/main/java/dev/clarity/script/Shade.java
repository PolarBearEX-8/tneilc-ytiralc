package dev.clarity.script;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;

final class Shade {
    private static final int RAYS = 40;

    private Shade() {}

    static byte[] bake(float[] f, int i, float[] g, float[] h, BitSet bitSet) {
        int j = i / 3;
        float k = Math.max(h[0] - g[0], Math.max(h[1] - g[1], h[2] - g[2]));
        float l = Math.max(0.5F, k * 0.35F);
        int m = Math.max(1, Math.min(48, (int) Math.cbrt(j) * 2 + 2));
        float n = Math.max(1.0E-4F, k * 1.001F / m);
        int o = cells(h[0] - g[0], n);
        int p = cells(h[1] - g[1], n);
        int q = cells(h[2] - g[2], n);
        int[] r = new int[o * p * q + 1];
        int[][] s = new int[j][];

        for (int t = 0; t < j; t++) {
            int[] u = new int[6];
            if (bitSet.get(t)) {
                u[5] = -1;
                s[t] = u;
            } else {
                for (int v = 0; v < 3; v++) {
                    float w = f[t * 24 + v];
                    float x = f[t * 24 + 8 + v];
                    float y = f[t * 24 + 16 + v];
                    int z = (v == 0 ? o : (v == 1 ? p : q)) - 1;
                    u[v] = clamp((int) ((Math.min(w, Math.min(x, y)) - g[v]) / n), z);
                    u[v + 3] = clamp((int) ((Math.max(w, Math.max(x, y)) - g[v]) / n), z);
                }

                s[t] = u;

                for (int bx = u[2]; bx <= u[5]; bx++) {
                    for (int ca = u[1]; ca <= u[4]; ca++) {
                        for (int cc = u[0]; cc <= u[3]; cc++) {
                            r[(bx * p + ca) * o + cc + 1]++;
                        }
                    }
                }
            }
        }

        long bw = 0L;

        for (int by = 1; by < r.length; by++) {
            bw += r[by];
            if (bw > 20000000L) {
                return null;
            }

            r[by] += r[by - 1];
        }

        int[] bz = new int[(int) bw];
        int[] cb = Arrays.copyOf(r, r.length - 1);

        for (int cd = 0; cd < j; cd++) {
            int[] cf = s[cd];

            for (int ch = cf[2]; ch <= cf[5]; ch++) {
                for (int ba = cf[1]; ba <= cf[4]; ba++) {
                    for (int bb = cf[0]; bb <= cf[3]; bb++) {
                        bz[cb[(ch * p + ba) * o + bb]++] = cd;
                    }
                }
            }
        }

        float[][] ce = new float[40][];

        for (int cg = 0; cg < 40; cg++) {
            double e = Math.sqrt(1.0 - (cg + 0.5) / 40.0);
            double cj = Math.sqrt(1.0 - e * e);
            double d = cg * 2.399963;
            ce[cg] =
                    new float[] {(float) (Math.cos(d) * cj), (float) (Math.sin(d) * cj), (float) e};
        }

        byte[] c = new byte[i];
        HashMap<Long, Byte> hashMap = new HashMap<>();
        float ci = k * 0.004F;

        for (int ck = 0; ck < i; ck++) {
            int bc = ck * 8;
            float cl = f[bc + 5];
            float bd = f[bc + 6];
            float be = f[bc + 7];
            long bf =
                    key(f[bc] - g[0], k) * 73856093L
                            ^ key(f[bc + 1] - g[1], k) * 19349663L
                            ^ key(f[bc + 2] - g[2], k) * 83492791L
                            ^ Math.round(cl * 6.0F) * 4256249L
                            ^ Math.round(bd * 6.0F) * 741457L
                            ^ Math.round(be * 6.0F) * 129749L;
            Byte byte_ = (Byte) hashMap.get(bf);
            if (byte_ != null) {
                c[ck] = byte_;
            } else {
                float bg = Math.abs(bd) < 0.9F ? 0.0F : 1.0F;
                float bh = 1.0F - bg;
                float bi = bh * be;
                float bj = -bg * be;
                float bk = bg * bd - bh * cl;
                float bl = (float) Math.sqrt(bi * bi + bj * bj + bk * bk);
                if (bl < 1.0E-6F) {
                    c[ck] = -1;
                } else {
                    bi /= bl;
                    bj /= bl;
                    bk /= bl;
                    float bm = bd * bk - be * bj;
                    float bn = be * bi - cl * bk;
                    float bo = cl * bj - bd * bi;
                    float[] bp = new float[2];

                    for (int b = 1; b >= -1; b -= 2) {
                        float bq = 0.0F;

                        for (float[] br : ce) {
                            float bs = bi * br[0] + bm * br[1] + cl * br[2] * b;
                            float bt = bj * br[0] + bn * br[1] + bd * br[2] * b;
                            float bu = bk * br[0] + bo * br[1] + be * br[2] * b;
                            float bv =
                                    hit(
                                            f,
                                            r,
                                            bz,
                                            g,
                                            n,
                                            o,
                                            p,
                                            q,
                                            f[bc] + cl * ci * b + bs * ci,
                                            f[bc + 1] + bd * ci * b + bt * ci,
                                            f[bc + 2] + be * ci * b + bu * ci,
                                            bs,
                                            bt,
                                            bu,
                                            l);
                            bq += bv < 0.0F ? 1.0F : bv / l * (bv / l);
                        }

                        bp[b > 0 ? 0 : 1] = bq / 40.0F;
                    }

                    byte cm =
                            (byte)
                                    Math.round(
                                            255.0F
                                                    * Math.max(
                                                            0.0F,
                                                            Math.min(
                                                                    1.0F,
                                                                    Math.max(
                                                                            bp[0],
                                                                            bp[1] * 0.75F))));
                    hashMap.put(bf, cm);
                    c[ck] = cm;
                }
            }
        }

        return c;
    }

    private static long key(float f, float g) {
        return Math.round(f / Math.max(1.0E-4F, g) * 1500.0F);
    }

    private static int cells(float f, float g) {
        return Math.max(1, (int) Math.ceil(f / g + 0.001));
    }

    private static int clamp(int i, int j) {
        return i < 0 ? 0 : Math.min(i, j);
    }

    private static float hit(
            float[] f,
            int[] i,
            int[] j,
            float[] g,
            float h,
            int k,
            int l,
            int m,
            float n,
            float o,
            float p,
            float q,
            float r,
            float s,
            float t) {
        int u = (int) Math.floor((n - g[0]) / h);
        int v = (int) Math.floor((o - g[1]) / h);
        int w = (int) Math.floor((p - g[2]) / h);
        int x = q > 0.0F ? 1 : -1;
        int y = r > 0.0F ? 1 : -1;
        int z = s > 0.0F ? 1 : -1;
        float ba = Math.abs(1.0F / (Math.abs(q) < 1.0E-9F ? 1.0E-9F : q));
        float bb = Math.abs(1.0F / (Math.abs(r) < 1.0E-9F ? 1.0E-9F : r));
        float bc = Math.abs(1.0F / (Math.abs(s) < 1.0E-9F ? 1.0E-9F : s));
        float bd = ((q > 0.0F ? u + 1 : u) * h + g[0] - n) * x * ba;
        float be = ((r > 0.0F ? v + 1 : v) * h + g[1] - o) * y * bb;
        float bf = ((s > 0.0F ? w + 1 : w) * h + g[2] - p) * z * bc;
        float bg = t;
        float bh = 0.0F;
        boolean bl = false;

        while (bh < bg && u >= -1 && v >= -1 && w >= -1 && u <= k && v <= l && w <= m) {
            if (u >= 0 && v >= 0 && w >= 0 && u < k && v < l && w < m) {
                int bi = (w * l + v) * k + u;

                for (int bj = i[bi]; bj < i[bi + 1]; bj++) {
                    int bk = j[bj] * 24;
                    float bm = f[bk + 8] - f[bk];
                    float bn = f[bk + 9] - f[bk + 1];
                    float bo = f[bk + 10] - f[bk + 2];
                    float bp = f[bk + 16] - f[bk];
                    float bq = f[bk + 17] - f[bk + 1];
                    float br = f[bk + 18] - f[bk + 2];
                    float bs = r * br - s * bq;
                    float bt = s * bp - q * br;
                    float bu = q * bq - r * bp;
                    float bv = bm * bs + bn * bt + bo * bu;
                    if (!(bv > -1.0E-9F) || !(bv < 1.0E-9F)) {
                        float bw = 1.0F / bv;
                        float bx = n - f[bk];
                        float by = o - f[bk + 1];
                        float bz = p - f[bk + 2];
                        float ca = (bx * bs + by * bt + bz * bu) * bw;
                        if (!(ca < 0.0F) && !(ca > 1.0F)) {
                            float cb = by * bo - bz * bn;
                            float cc = bz * bm - bx * bo;
                            float cd = bx * bn - by * bm;
                            float ce = (q * cb + r * cc + s * cd) * bw;
                            if (!(ce < 0.0F) && !(ca + ce > 1.0F)) {
                                float cf = (bp * cb + bq * cc + br * cd) * bw;
                                if (cf > 1.0E-5F && cf < bg) {
                                    bg = cf;
                                    bl = true;
                                }
                            }
                        }
                    }
                }
            }

            if (bd < be && bd < bf) {
                bh = bd;
                bd += h * ba;
                u += x;
            } else if (be < bf) {
                bh = be;
                be += h * bb;
                v += y;
            } else {
                bh = bf;
                bf += h * bc;
                w += z;
            }
        }

        return bl ? bg : -1.0F;
    }
}
