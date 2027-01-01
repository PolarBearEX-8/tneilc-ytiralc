package dev.clarity.render.car;

import java.util.BitSet;

final class CarAO {
    static final double VOX = 0.03;
    static final double REACH = 0.75;
    static final int RAYS = 14;

    private CarAO() {}

    static void bake(CarModel carModel) {
        CarSpecs.Spec spec = carModel.s;
        double d = -1.6;
        double e = -0.05;
        double f = spec.zRear - 0.3;
        double g = 1.6;
        double h = 1.9;
        double i = spec.zFront + 0.3;
        int j = (int) Math.ceil((g - d) / 0.03);
        int k = (int) Math.ceil((h - e) / 0.03);
        int l = (int) Math.ceil((i - f) / 0.03);
        BitSet bitSet = new BitSet(j * k * l);
        float[] m = carModel.vb;
        byte b = 12;

        for (int c = 0; c + 2 < carModel.in; c += 3) {
            int n = carModel.ib[c] * b;
            int o = carModel.ib[c + 1] * b;
            int p = carModel.ib[c + 2] * b;
            if (blocks(m, n) && blocks(m, o) && blocks(m, p)) {
                double q = m[n];
                double s = m[n + 1];
                double u = m[n + 2];
                double w = m[o] - q;
                double y = m[o + 1] - s;
                double ba = m[o + 2] - u;
                double bc = m[p] - q;
                double be = m[p + 1] - s;
                double bg = m[p + 2] - u;
                double bi = Math.sqrt(w * w + y * y + ba * ba);
                double bk = Math.sqrt(bc * bc + be * be + bg * bg);
                int bm = (int) Math.ceil(Math.max(bi, bk) / 0.018) + 1;

                for (int bn = 0; bn <= bm; bn++) {
                    for (int bo = 0; bo <= bm - bn; bo++) {
                        double bp = (double) bn / bm;
                        double bq = (double) bo / bm;
                        int br = (int) ((q + w * bp + bc * bq - d) / 0.03);
                        int bs = (int) ((s + y * bp + be * bq - e) / 0.03);
                        int bt = (int) ((u + ba * bp + bg * bq - f) / 0.03);
                        if (br >= 0 && bs >= 0 && bt >= 0 && br < j && bs < k && bt < l) {
                            bitSet.set((bt * k + bs) * j + br);
                        }
                    }
                }
            }
        }

        double[][] cd = new double[14][3];

        for (int ce = 0; ce < 14; ce++) {
            double cg = (ce + 0.5) / 14.0;
            double cj = ce * 0.618034 % 1.0;
            double cl = Math.sqrt(cg);
            double cm = (Math.PI * 2) * cj;
            cd[ce][0] = cl * Math.cos(cm);
            cd[ce][1] = cl * Math.sin(cm);
            cd[ce][2] = Math.sqrt(1.0 - cg);
        }

        int cf = carModel.vcount();

        for (int ch = 0; ch < cf; ch++) {
            int ci = ch * b;
            int ck = (int) m[ci + 6];
            if (ck != 15 && ck != 11 && ck != 21 && ck != 14) {
                double r = m[ci];
                double t = m[ci + 1];
                double v = m[ci + 2];
                double x = m[ci + 3];
                double z = m[ci + 4];
                double bb = m[ci + 5];
                double bd;
                double bf;
                double bh;
                if (Math.abs(z) < 0.9) {
                    bd = bb;
                    bf = 0.0;
                    bh = -x;
                } else {
                    bd = 0.0;
                    bf = -bb;
                    bh = z;
                }

                double bj = Math.sqrt(bd * bd + bf * bf + bh * bh);
                bd /= bj;
                bf /= bj;
                bh /= bj;
                double bl = z * bh - bb * bf;
                double cn = bb * bd - x * bh;
                double co = x * bf - z * bd;
                double cp = ch * 0.7548776662 % 1.0 * Math.PI * 2.0;
                double cq = Math.cos(cp);
                double cr = Math.sin(cp);
                double bu = 0.0;
                double bv = 0.0;

                for (double[] bw : cd) {
                    double bx = bw[0] * cq - bw[1] * cr;
                    double by = bw[0] * cr + bw[1] * cq;
                    double bz = bd * bx + bl * by + x * bw[2];
                    double ca = bf * bx + cn * by + z * bw[2];
                    double cb = bh * bx + co * by + bb * bw[2];
                    double cc = bw[2];
                    bv += cc;
                    if (clear(
                            bitSet,
                            j,
                            k,
                            l,
                            d,
                            e,
                            f,
                            r + x * 0.03 * 1.6,
                            t + z * 0.03 * 1.6,
                            v + bb * 0.03 * 1.6,
                            bz,
                            ca,
                            cb)) {
                        bu += cc;
                    }
                }

                m[ci + 10] = (float) (bu / bv);
            } else {
                m[ci + 10] = 1.0F;
            }
        }
    }

    private static boolean blocks(float[] f, int i) {
        int j = (int) f[i + 6];
        return j != 15 && j != 20 ? j != 0 || !(f[i + 8] > 0.0F) : false;
    }

    private static boolean clear(
            BitSet bitSet,
            int i,
            int j,
            int k,
            double d,
            double e,
            double f,
            double g,
            double h,
            double l,
            double m,
            double n,
            double o) {
        double p = 0.027;
        double q = 0.0;

        while (q < 0.75) {
            double r = g + m * q;
            double s = h + n * q;
            double t = l + o * q;
            if (s < 0.0) {
                return false;
            }

            int u = (int) ((r - d) / 0.03);
            int v = (int) ((s - e) / 0.03);
            int w = (int) ((t - f) / 0.03);
            if (u < 0 || v < 0 || w < 0 || u >= i || v >= j || w >= k) {
                return true;
            }

            if (bitSet.get((w * j + v) * i + u)) {
                return false;
            }

            p = 0.03 * (0.9 + q * 0.6);
            q += p;
        }

        return true;
    }
}
