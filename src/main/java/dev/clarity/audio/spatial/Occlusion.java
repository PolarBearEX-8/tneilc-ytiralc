package dev.clarity.audio.spatial;

public final class Occlusion {
    public static final float MAX_DB = 30.0F;
    static final double MAX_TRACE = 64.0;
    static final float SURFACE_MID = 5.0F;
    static final float SURFACE_HF = 9.0F;
    static final double LAMBDA_MID = 0.343;
    static final double LAMBDA_HF = 0.08575;
    private final Dda dda = new Dda();
    private final float[] tmp = new float[2];
    private final float[] tmp2 = new float[2];

    void line(
            Voxels voxels,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            boolean bl,
            boolean bl1,
            float j,
            float[] k) {
        double l = g - d;
        double m = h - e;
        double n = i - f;
        double o = Math.sqrt(l * l + m * m + n * n);
        k[0] = 0.0F;
        k[1] = 0.0F;
        if (!(o < 1.0E-4)) {
            l /= o;
            m /= o;
            n /= o;
            double p = Math.min(o, 64.0);
            int q = Dda.floor(g);
            int r = Dda.floor(h);
            int s = Dda.floor(i);
            boolean bl2 = bl1;
            float t = 0.0F;
            float u = 0.0F;
            this.dda.init(d, e, f, l, m, n, p);
            boolean bl3 = true;

            while (this.dda.next()) {
                int v = voxels.cell(this.dda.x, this.dda.y, this.dda.z);
                boolean bl4 = this.dda.x == q && this.dda.y == r && this.dda.z == s;
                boolean bl5 = bl3;
                bl3 = false;
                int w = Mat.mat(v);
                boolean bl6 = w == 15;
                if (bl6 != bl2) {
                    if (!bl5) {
                        t += 5.0F;
                        u += 9.0F;
                    }

                    bl2 = bl6;
                }

                boolean bl7 = bl && (bl5 || bl4) && !bl6;
                if (!bl7 && w != 0) {
                    double x = this.dda.t1 - this.dda.t0;
                    if (!(x <= 0.0)) {
                        float y = Mat.fill(v);
                        if (bl6) {
                            t += (float) (x * (bl1 ? 0.1F : Mat.LOSS_MID[w]));
                            u += (float) (x * (bl1 ? 0.3F : Mat.LOSS_HF[w]));
                        } else if (Mat.THIN[w]) {
                            t += Mat.LOSS_MID[w];
                            u += Mat.LOSS_HF[w];
                        } else {
                            double z = x * y;
                            t += (float) (z * Mat.LOSS_MID[w]);
                            u += (float) (z * Mat.LOSS_HF[w]);
                        }

                        if (t > j || bl4) {
                            break;
                        }
                    }
                } else if (bl4) {
                    break;
                }
            }

            k[0] = t;
            k[1] = Math.max(t, u);
        }
    }

    static float maekawa(double d, double e, float f) {
        double g = 2.0 * Math.max(0.0, d) / e;
        return (float) Math.min(f, 10.0 * Math.log10(3.0 + 20.0 * g));
    }

    public void compute(
            Voxels voxels,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            boolean bl,
            int j,
            Occlusion.Result result) {
        result.tested = 0;
        result.bent = false;
        this.line(voxels, d, e, f, g, h, i, true, bl, 200.0F, this.tmp);
        float k = this.tmp[0];
        float l = this.tmp[1];
        result.throughDb = k;
        if (!(k < 2.5F) && j > 0) {
            double m = g - d;
            double n = h - e;
            double o = i - f;
            double p = Math.sqrt(m * m + n * n + o * o);
            if (p < 0.001) {
                result.midDb = 0.0F;
                result.hfDb = 0.0F;
            } else {
                double q = m / p;
                double r = n / p;
                double s = o / p;
                double t;
                double u;
                double v;
                if (Math.abs(r) < 0.95) {
                    t = -s;
                    u = 0.0;
                    v = q;
                } else {
                    t = 1.0;
                    u = 0.0;
                    v = 0.0;
                }

                double w = Math.sqrt(t * t + u * u + v * v);
                t /= w;
                u /= w;
                v /= w;
                double x = r * v - s * u;
                double y = s * t - q * v;
                double z = q * u - r * t;
                double[] ba =
                        j >= 2
                                ? new double[] {0.15, 0.4, 0.65, 0.88}
                                : new double[] {0.25, 0.55, 0.85};
                double[] bb =
                        j >= 2
                                ? new double[] {1.25, 2.5, 4.0, 6.5, 9.5}
                                : new double[] {1.5, 3.0, 5.5, 8.5};
                int bc = j >= 2 ? 10 : 8;
                float bd = Float.MAX_VALUE;
                float be = Float.MAX_VALUE;
                double bf = Math.min(p, 64.0);

                for (double bg : ba) {
                    double bh = d + q * bf * bg;
                    double bi = e + r * bf * bg;
                    double bj = f + s * bf * bg;

                    for (int bk = 0; bk < bb.length; bk++) {
                        double bm = bb[bk];

                        for (int bn = 0; bn < bc; bn++) {
                            double bo =
                                    (bn + (bk != 1 && bk != 2 ? 0.0 : 0.5)) * ((Math.PI * 2) / bc);
                            double bp = Math.cos(bo);
                            double bq = Math.sin(bo);
                            double br = bh + (t * bp + x * bq) * bm;
                            double bs = bi + (u * bp + y * bq) * bm;
                            double bt = bj + (v * bp + z * bq) * bm;
                            int bu = voxels.cell(Dda.floor(br), Dda.floor(bs), Dda.floor(bt));
                            int bv = Mat.mat(bu);
                            if (bv == 0
                                    || !(Mat.PASS[bv] < 0.5F)
                                    || bv == 15 && bl
                                    || !(Mat.fill(bu) > 0.5F)) {
                                result.tested++;
                                double bw = dist(d, e, f, br, bs, bt);
                                double bx = dist(br, bs, bt, g, h, i);
                                double by = bw + bx - p;
                                float bz = maekawa(by, 0.343, 20.0F);
                                float ca = maekawa(by, 0.08575, 26.0F);
                                if (!(bz >= bd)) {
                                    this.line(
                                            voxels, d, e, f, br, bs, bt, true, bl, bd - bz,
                                            this.tmp2);
                                    float cb = this.tmp2[0];
                                    float cc = this.tmp2[1];
                                    if (!(cb + bz >= bd)) {
                                        boolean bl1 = bv == 15;
                                        this.line(
                                                voxels,
                                                br,
                                                bs,
                                                bt,
                                                g,
                                                h,
                                                i,
                                                true,
                                                bl1,
                                                bd - bz - cb,
                                                this.tmp2);
                                        float cd = cb + this.tmp2[0] + bz;
                                        if (cd < bd) {
                                            bd = cd;
                                            be = cc + this.tmp2[1] + ca;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                float ce = k;
                float cf = l;
                if (bd < Float.MAX_VALUE) {
                    ce = sumDb(k, bd);
                    cf = sumDb(l, be);
                    result.bent = bd < k;
                }

                result.midDb = Math.min(30.0F, ce);
                result.hfDb = Math.min(42.0F, Math.max(ce, cf));
            }
        } else {
            result.midDb = Math.min(30.0F, k);
            result.hfDb = Math.min(42.0F, l);
        }
    }

    static float sumDb(float f, float g) {
        double d = Math.pow(10.0, -f / 10.0) + Math.pow(10.0, -g / 10.0);
        return (float) Math.max(0.0, -10.0 * Math.log10(d));
    }

    private static double dist(double d, double e, double f, double g, double h, double i) {
        double j = g - d;
        double k = h - e;
        double l = i - f;
        return Math.sqrt(j * j + k * k + l * l);
    }

    public static final class Result {
        public float midDb;
        public float hfDb;
        public float throughDb;
        public boolean bent;
        public int tested;
    }
}
