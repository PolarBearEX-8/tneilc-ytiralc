package dev.clarity.render.worldfx;

import java.util.Arrays;
import org.joml.Matrix4f;

public final class DollRig {
    public static final int HP = 0;
    public static final int HR = 1;
    public static final int HY = 2;
    public static final int RAP = 3;
    public static final int RAR = 4;
    public static final int LAP = 5;
    public static final int LAR = 6;
    public static final int RLP = 7;
    public static final int LLP = 8;
    public static final int N = 9;
    public static final double PHYS_DPX = 0.015308641975308642;
    public static final double STEP = 0.004166666666666667;
    private static final double K_BAR = 4500.0;
    private static final double C_BAR = 40.0;
    private static final double TAU = 0.015;
    private static final double[] K =
            new double[] {110.0, 110.0, 90.0, 230.0, 230.0, 230.0, 230.0, 190.0, 190.0};
    private static final double[] G =
            new double[] {8.0, 8.0, 0.0, 110.0, 110.0, 110.0, 110.0, 110.0, 110.0};
    private static final double[] C =
            new double[] {9.8, 9.8, 10.4, 16.7, 16.7, 16.7, 16.7, 15.2, 15.2};
    private static final double[] J = new double[] {1.2, 1.2, 1.8, 0.5, 0.5, 0.5, 0.5, 0.8, 0.8};
    private static final double[] REST =
            new double[] {0.0, 0.0, 0.0, -0.18, -0.07, -0.18, 0.07, 0.0, 0.0};
    private final double[] th = (double[]) REST.clone();
    private final double[] om = new double[9];
    private final double[] prev = (double[]) REST.clone();
    private final double[] lo = new double[9];
    private final double[] hi = new double[9];
    private final double[] zl = new double[9];
    private final double[] zh = new double[9];
    private final double[] f = new double[] {0.0, -1.0, 0.0};
    private final double[] w = new double[3];
    private final double[] alpha = new double[9];
    private final double[] pos = new double[3];
    private final double[] vel = new double[3];
    private final double[] acc = new double[3];
    private final double[] wf = new double[3];
    private final double[] dw = new double[3];
    private final double[] rot = new double[9];
    private final double[][] base = new double[5][];
    private boolean init;
    private boolean asleep;
    private boolean warm;
    private double loose = 1.0;
    private double accum;
    private double arrive;
    private double arriveV;
    private double arrivePrev;
    private double hold;
    private double pend;
    private long last;

    public DollRig() {
        this.slim(false);
        this.limits(false);
    }

    public DollRig copy() {
        DollRig dollRig1 = new DollRig();
        System.arraycopy(this.th, 0, dollRig1.th, 0, 9);
        System.arraycopy(this.om, 0, dollRig1.om, 0, 9);
        System.arraycopy(this.prev, 0, dollRig1.prev, 0, 9);

        for (int i = 0; i < this.base.length; i++) {
            dollRig1.base[i] = (double[]) this.base[i].clone();
        }

        dollRig1.warm = true;
        return dollRig1;
    }

    public void limits(boolean bl) {
        this.lo[0] = -0.08;
        this.hi[0] = 0.08;
        this.lo[1] = -0.08;
        this.hi[1] = 0.08;
        this.lo[2] = -0.3;
        this.hi[2] = 0.3;
        this.lo[3] = this.lo[5] = -0.75;
        this.hi[3] = this.hi[5] = bl ? 0.05 : 0.38;
        double d = bl ? 0.3 : 0.5;
        this.lo[4] = -d;
        this.hi[4] = 0.0;
        this.lo[6] = 0.0;
        this.hi[6] = d;
        this.lo[7] = this.lo[8] = -0.5;
        this.hi[7] = this.hi[8] = bl ? 0.12 : 0.5;

        for (int i = 0; i < 9; i++) {
            double e = 0.3 * (this.hi[i] - this.lo[i]);
            this.zl[i] = Math.min(0.15, Math.min(e, 0.7 * Math.abs(REST[i] - this.lo[i])));
            this.zh[i] = Math.min(0.15, Math.min(e, 0.7 * Math.abs(this.hi[i] - REST[i])));
        }
    }

    public void slim(boolean bl) {
        double d = DollModel.armHalf(bl);
        double e = Math.sqrt(d * d + 9.0);
        this.base[0] = new double[] {0.0, 1.0, 0.0};
        this.base[1] = new double[] {-d / e, -3.0 / e, 0.0};
        this.base[2] = new double[] {d / e, -3.0 / e, 0.0};
        this.base[3] = new double[] {0.0, -1.0, 0.0};
        this.base[4] = new double[] {0.0, -1.0, 0.0};
    }

    public void reset() {
        System.arraycopy(REST, 0, this.th, 0, 9);
        System.arraycopy(REST, 0, this.prev, 0, 9);
        Arrays.fill(this.om, 0.0);
        this.init = false;
        this.warm = false;
        this.asleep = false;
        this.accum = 0.0;
        this.last = 0L;
    }

    public void limp() {
        this.loose = 0.3;
        this.lo[3] = this.lo[5] = -0.82;
        this.lo[4] = -1.05;
        this.hi[6] = 1.05;
        this.lo[7] = this.lo[8] = -0.6;
        this.hi[7] = this.hi[8] = 0.6;

        for (int i = 3; i < 9; i++) {
            double d = 0.3 * (this.hi[i] - this.lo[i]);
            this.zl[i] = Math.min(0.15, Math.min(d, 0.7 * Math.abs(REST[i] - this.lo[i])));
            this.zh[i] = Math.min(0.15, Math.min(d, 0.7 * Math.abs(this.hi[i] - REST[i])));
        }
    }

    public void fling(double d, double e, double f) {
        this.om[3] = this.om[3] + d;
        this.om[5] = this.om[5] + d;
        this.om[4] = this.om[4] - e;
        this.om[6] = this.om[6] + e;
        this.om[7] = this.om[7] + f;
        this.om[8] = this.om[8] - f;
        this.asleep = false;
    }

    public void arrive(double d) {
        this.hold = 0.18;
        this.arrive = d;
        this.arrivePrev = d;
        this.arriveV = 0.0;
        this.asleep = false;
    }

    public double arrive() {
        double d = Math.min(1.0, (this.accum + this.pend) / 0.004166666666666667);
        return Math.max(0.0, this.arrivePrev + (this.arrive - this.arrivePrev) * d);
    }

    private static double sat(double d, double e) {
        return e * Math.tanh(d / e);
    }

    public void drive(
            Matrix4f matrix4f,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k) {
        this.drive(matrix4f, d, e, f, g, h, i, j, k, System.nanoTime());
    }

    public void drive(
            Matrix4f matrix4f,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            long l) {
        double m = this.last == 0L ? 0.0 : (l - this.last) / 1.0E9;
        if (!this.init || !(m < 1.0E-4)) {
            if (this.init && m < 0.25 && this.accum + m < 0.004166666666666667) {
                this.pend = m;
            } else {
                this.pend = 0.0;
                this.last = l;
                boolean bl = m >= 0.25;
                if (m > 1.0) {
                    this.arrive = 0.0;
                    this.arriveV = 0.0;
                    this.arrivePrev = 0.0;
                }

                double n = matrix4f.m00();
                double o = matrix4f.m01();
                double p = matrix4f.m02();
                double q = matrix4f.m10();
                double r = matrix4f.m11();
                double s = matrix4f.m12();
                double t = Math.sqrt(q * q + r * r + s * s);
                if (!(t < 1.0E-9)) {
                    double u = 0.015308641975308642 / t;
                    double v = q / t;
                    double wx = r / t;
                    double x = s / t;
                    double y = n * v + o * wx + p * x;
                    double z = n - v * y;
                    double ba = o - wx * y;
                    double bb = p - x * y;
                    double bc = Math.sqrt(z * z + ba * ba + bb * bb);
                    if (!(bc < 1.0E-9)) {
                        z /= bc;
                        ba /= bc;
                        bb /= bc;
                        double bd = ba * x - bb * wx;
                        double be = bb * v - z * x;
                        double bf = z * wx - ba * v;
                        double[] bg = new double[] {z, v, bd, ba, wx, be, bb, x, bf};
                        double bh = matrix4f.m30() + d;
                        double bi = matrix4f.m31() + e;
                        double bj = matrix4f.m32() + f;
                        if (this.init && !bl) {
                            m = Math.min(m, 0.1);
                            double ct = (bh - this.pos[0]) / m * u;
                            double cu = (bi - this.pos[1]) / m * u;
                            double cv = (bj - this.pos[2]) / m * u;
                            this.pos[0] = bh;
                            this.pos[1] = bi;
                            this.pos[2] = bj;
                            double[] cw = (double[]) this.rot.clone();
                            double[] bp = new double[9];

                            for (int cx = 0; cx < 3; cx++) {
                                for (int cz = 0; cz < 3; cz++) {
                                    double bs = 0.0;

                                    for (int bt = 0; bt < 3; bt++) {
                                        bs += cw[bt * 3 + cx] * bg[bt * 3 + cz];
                                    }

                                    bp[cx * 3 + cz] = bs;
                                }
                            }

                            System.arraycopy(bg, 0, this.rot, 0, 9);
                            double cy = 0.5 * (bp[7] - bp[5]);
                            double da = 0.5 * (bp[2] - bp[6]);
                            double db = 0.5 * (bp[3] - bp[1]);
                            double bu = Math.sqrt(cy * cy + da * da + db * db);
                            double bv = (bp[0] + bp[4] + bp[8] - 1.0) * 0.5;
                            double bw = Math.atan2(bu, bv);
                            double bx = 0.0;
                            double by = 0.0;
                            double bz = 0.0;
                            if (bu > 1.0E-12) {
                                bx = cy / bu;
                                by = da / bu;
                                bz = db / bu;
                            }

                            double ca = bx * bw / m * k;
                            double cb = by * bw / m * k;
                            double cc = bz * bw / m * k;
                            double cd = j / 9.81;
                            double ce = 1.0 - Math.exp(-0.2777777777777778);
                            double cf = this.accum;
                            this.accum += m;
                            int cg = 0;
                            double[] ch = new double[9];
                            double[] ci = new double[3];

                            while (this.accum >= 0.004166666666666667) {
                                this.accum -= 0.004166666666666667;
                                cg++;
                                double cj = this.vel[0];
                                double ck = this.vel[1];
                                double cl = this.vel[2];
                                this.vel[0] = this.vel[0] + (ct - this.vel[0]) * ce;
                                this.vel[1] = this.vel[1] + (cu - this.vel[1]) * ce;
                                this.vel[2] = this.vel[2] + (cv - this.vel[2]) * ce;
                                this.acc[0] =
                                        this.acc[0]
                                                + ((this.vel[0] - cj) / 0.004166666666666667
                                                                - this.acc[0])
                                                        * ce;
                                this.acc[1] =
                                        this.acc[1]
                                                + ((this.vel[1] - ck) / 0.004166666666666667
                                                                - this.acc[1])
                                                        * ce;
                                this.acc[2] =
                                        this.acc[2]
                                                + ((this.vel[2] - cl) / 0.004166666666666667
                                                                - this.acc[2])
                                                        * ce;
                                double cm = this.wf[0];
                                double cn = this.wf[1];
                                double co = this.wf[2];
                                this.wf[0] = this.wf[0] + (ca - this.wf[0]) * ce;
                                this.wf[1] = this.wf[1] + (cb - this.wf[1]) * ce;
                                this.wf[2] = this.wf[2] + (cc - this.wf[2]) * ce;
                                this.dw[0] =
                                        this.dw[0]
                                                + ((this.wf[0] - cm) / 0.004166666666666667
                                                                - this.dw[0])
                                                        * ce;
                                this.dw[1] =
                                        this.dw[1]
                                                + ((this.wf[1] - cn) / 0.004166666666666667
                                                                - this.dw[1])
                                                        * ce;
                                this.dw[2] =
                                        this.dw[2]
                                                + ((this.wf[2] - co) / 0.004166666666666667
                                                                - this.dw[2])
                                                        * ce;
                                double cp =
                                        Math.sqrt(
                                                this.wf[0] * this.wf[0]
                                                        + this.wf[1] * this.wf[1]
                                                        + this.wf[2] * this.wf[2]);
                                double cq = cp > 1.0E-9 ? sat(cp, 12.0) / cp : 1.0;
                                double cr =
                                        Math.sqrt(
                                                this.dw[0] * this.dw[0]
                                                        + this.dw[1] * this.dw[1]
                                                        + this.dw[2] * this.dw[2]);
                                double cs = cr > 1.0E-9 ? sat(cr, 160.0) / cr : 1.0;

                                for (int b = 0; b < 3; b += 1) {
                                    this.w[b] = this.wf[b] * cq;
                                    ci[b] = this.dw[b] * cs;
                                }

                                double dc = Math.min(1.0, (cg * 0.004166666666666667 - cf) / m);
                                slerp(cw, bx, by, bz, bw * dc, ch);
                                this.local(
                                        ch,
                                        g,
                                        h,
                                        i,
                                        this.acc[0] * cd,
                                        this.acc[1] * cd,
                                        this.acc[2] * cd);
                                if (!this.asleep || this.wake(ci)) {
                                    System.arraycopy(this.th, 0, this.prev, 0, 9);
                                    this.arrivePrev = this.arrive;
                                    this.step(ci);
                                }
                            }
                        } else {
                            this.pos[0] = bh;
                            this.pos[1] = bi;
                            this.pos[2] = bj;
                            System.arraycopy(bg, 0, this.rot, 0, 9);
                            Arrays.fill(this.vel, 0.0);
                            Arrays.fill(this.acc, 0.0);
                            Arrays.fill(this.wf, 0.0);
                            Arrays.fill(this.w, 0.0);
                            Arrays.fill(this.dw, 0.0);
                            this.local(bg, g, h, i, 0.0, 0.0, 0.0);
                            if (!this.init && !this.warm) {
                                double bk = this.arrive;
                                double bm = this.arriveV;
                                double bn = this.arrivePrev;
                                double bo = this.hold;
                                double[] bq = new double[3];

                                for (int br = 0; br < 480; br++) {
                                    this.step(bq);
                                }

                                this.arrive = bk;
                                this.arriveV = bm;
                                this.arrivePrev = bn;
                                this.hold = bo;
                                System.arraycopy(this.th, 0, this.prev, 0, 9);
                                Arrays.fill(this.om, 0.0);
                            }

                            this.asleep = false;
                            this.init = true;
                        }
                    }
                }
            }
        }
    }

    private static void slerp(double[] d, double e, double f, double g, double h, double[] i) {
        double j = Math.sin(h);
        double k = 1.0 - Math.cos(h);
        double[] l =
                new double[] {
                    1.0 - k * (f * f + g * g),
                    -j * g + k * e * f,
                    j * f + k * e * g,
                    j * g + k * e * f,
                    1.0 - k * (e * e + g * g),
                    -j * e + k * f * g,
                    -j * f + k * e * g,
                    j * e + k * f * g,
                    1.0 - k * (e * e + f * f)
                };

        for (int m = 0; m < 3; m++) {
            for (int n = 0; n < 3; n++) {
                double o = 0.0;

                for (int p = 0; p < 3; p++) {
                    o += d[m * 3 + p] * l[p * 3 + n];
                }

                i[m * 3 + n] = o;
            }
        }
    }

    private void local(double[] d, double e, double f, double g, double h, double i, double j) {
        double k = d[0] * h + d[3] * i + d[6] * j;
        double l = d[1] * h + d[4] * i + d[7] * j;
        double m = d[2] * h + d[5] * i + d[8] * j;
        double n = Math.sqrt(k * k + l * l + m * m);
        if (n > 1.0E-9) {
            double o = sat(n, 2.5) / n;
            k *= o;
            l *= o;
            m *= o;
        }

        double r = d[0] * e + d[3] * f + d[6] * g;
        double p = d[1] * e + d[4] * f + d[7] * g;
        double q = d[2] * e + d[5] * f + d[8] * g;
        this.f[0] = r - k;
        this.f[1] = p - l;
        this.f[2] = q - m;
    }

    private boolean wake(double[] d) {
        this.accel(d);

        for (int i = 0; i < 9; i++) {
            if (Math.abs(this.alpha[i]) > 0.002) {
                this.asleep = false;
                return true;
            }
        }

        return Math.abs(this.arrive) > 1.0E-4;
    }

    private static double[] turn(double[] d, double e, double f, boolean bl) {
        double g = Math.cos(e);
        double h = Math.sin(e);
        double i = Math.cos(f);
        double j = Math.sin(f);
        double k = d[0];
        double l = d[1];
        double m = d[2];
        if (bl) {
            double p = k * i - l * j;
            double q = k * j + l * i;
            return new double[] {p, q * g - m * h, q * h + m * g};
        } else {
            double n = l * g - m * h;
            double o = l * h + m * g;
            return new double[] {k * i - n * j, k * j + n * i, o};
        }
    }

    private void limb(
            int i, int j, double[] d, double e, double f, double g, boolean bl, double[] h) {
        double k = this.th[i];
        double l = j >= 0 ? this.th[j] : 0.0;
        double m = REST[i];
        double n = j >= 0 ? REST[j] : 0.0;
        double[] o = turn(d, k, l, bl);
        double[] p = turn(d, m, n, bl);
        double q = (e + o[0] * g) * 0.015308641975308642;
        double r = (f + o[1] * g) * 0.015308641975308642;
        double s = o[2] * g * 0.015308641975308642;
        double t = h[1] * s - h[2] * r;
        double u = h[2] * q - h[0] * s;
        double v = h[0] * r - h[1] * q;
        double wx = this.w[1] * s - this.w[2] * r;
        double x = this.w[2] * q - this.w[0] * s;
        double y = this.w[0] * r - this.w[1] * q;
        double z = t + (this.w[1] * y - this.w[2] * x);
        double ba = u + (this.w[2] * wx - this.w[0] * y);
        double bb = v + (this.w[0] * x - this.w[1] * wx);
        double bc = this.f[0] - z / 9.81;
        double bd = this.f[1] - ba / 9.81;
        double be = this.f[2] - bb / 9.81;
        double bf = o[1] * be - o[2] * bd;
        double bg = o[2] * bc - o[0] * be;
        double bh = o[0] * bd - o[1] * bc;
        double bi = p[2];
        double bj = 0.0;
        double bk = -p[0];
        double bm;
        double bn;
        double bo;
        double bp;
        double bq;
        double br;
        if (bl) {
            double bs = Math.cos(k);
            double bt = Math.sin(k);
            double bu = Math.cos(m);
            double bv = Math.sin(m);
            bm = bf;
            bn = bi;
            bo = bs * bh - bt * bg;
            bp = bu * bk - bv * bj;
            bq = h[0];
            br = bs * h[2] - bt * h[1];
        } else {
            double bw = Math.cos(l);
            double by = Math.sin(l);
            double ca = Math.cos(n);
            double cb = Math.sin(n);
            bm = bw * bf + by * bg;
            bn = ca * bi + cb * bj;
            bo = bh;
            bp = bk;
            bq = bw * h[0] + by * h[1];
            br = h[2];
        }

        double bx = i >= 3 ? this.loose : 1.0;
        double bz = Math.sqrt(bx);
        this.alpha[i] =
                -K[i] * bx * (k - m) - C[i] * bz * this.om[i] + G[i] * (bm - bn) - J[i] * bq;
        if (j >= 0) {
            this.alpha[j] =
                    -K[j] * bx * (l - n) - C[j] * bz * this.om[j] + G[j] * (bo - bp) - J[j] * br;
        }
    }

    private void accel(double[] d) {
        double e = DollModel.armPivot(false);
        this.limb(0, 1, this.base[0], 0.0, 7.0, 4.0, false, d);
        this.alpha[2] = -K[2] * this.th[2] - C[2] * this.om[2] - J[2] * d[1];
        this.limb(3, 4, this.base[1], -e, 5.55F, 3.2, true, d);
        this.limb(5, 6, this.base[2], e, 5.55F, 3.2, true, d);
        this.limb(7, -1, this.base[3], -2.15F, 0.6F, 2.8, true, d);
        this.limb(8, -1, this.base[4], 2.15F, 0.6F, 2.8, true, d);

        for (int i = 0; i < 9; i++) {
            if (this.zl[i] > 1.0E-6 && this.th[i] < this.lo[i] + this.zl[i]) {
                this.alpha[i] =
                        this.alpha[i]
                                + (barrier(
                                                (this.lo[i] + this.zl[i] - this.th[i]) / this.zl[i],
                                                this.zl[i])
                                        - (this.om[i] < 0.0 ? 40.0 * this.om[i] : 0.0));
            }

            if (this.zh[i] > 1.0E-6 && this.th[i] > this.hi[i] - this.zh[i]) {
                this.alpha[i] =
                        this.alpha[i]
                                - (barrier(
                                                (this.th[i] - this.hi[i] + this.zh[i]) / this.zh[i],
                                                this.zh[i])
                                        + (this.om[i] > 0.0 ? 40.0 * this.om[i] : 0.0));
            }
        }
    }

    private static double barrier(double d, double f) {
        double e = 0.15;
        return d < 0.7
                ? 4500.0 * e * d / (1.0 - d)
                : 4500.0 * e * (2.3333333333333335 + (d - 0.7) / 0.09);
    }

    private void step(double[] d) {
        this.accel(d);
        double e = 0.0;

        for (int i = 0; i < 9; i++) {
            this.om[i] = this.om[i] + this.alpha[i] * 0.004166666666666667;
            this.th[i] = this.th[i] + this.om[i] * 0.004166666666666667;
            if (this.th[i] < this.lo[i]) {
                this.th[i] = this.lo[i];
                if (this.om[i] < 0.0) {
                    this.om[i] = this.om[i] * -0.2;
                }
            }

            if (this.th[i] > this.hi[i]) {
                this.th[i] = this.hi[i];
                if (this.om[i] > 0.0) {
                    this.om[i] = this.om[i] * -0.2;
                }
            }

            e = Math.max(e, Math.max(Math.abs(this.om[i]), Math.abs(this.alpha[i]) * 0.5));
        }

        double fx = this.hold > 0.0 ? 0.0 : -50.0 * this.arrive - 14.1 * this.arriveV;
        if (this.hold > 0.0) {
            this.hold -= 0.004166666666666667;
        }

        this.arriveV += fx * 0.004166666666666667;
        this.arrive = this.arrive + this.arriveV * 0.004166666666666667;
        if (Math.abs(this.arrive) < 1.0E-4 && Math.abs(this.arriveV) < 0.001) {
            this.arrive = 0.0;
            this.arriveV = 0.0;
        }

        if (e < 0.001 && this.arrive == 0.0) {
            this.asleep = true;
        }
    }

    public double angle(int i) {
        double d = Math.min(1.0, (this.accum + this.pend) / 0.004166666666666667);
        return this.prev[i] + (this.th[i] - this.prev[i]) * d;
    }

    public void parts(Matrix4f matrix4f, Matrix4f[] matrix4fs, boolean bl) {
        float fx = DollModel.armPivot(bl);
        matrix4fs[1].set(matrix4f);
        matrix4fs[0]
                .set(matrix4f)
                .translate(0.0F, 7.0F, 0.0F)
                .rotateZ((float) this.angle(1))
                .rotateX((float) this.angle(0))
                .rotateY((float) this.angle(2));
        matrix4fs[2]
                .set(matrix4f)
                .translate(-fx, 5.55F, 0.0F)
                .rotateX((float) this.angle(3))
                .rotateZ((float) this.angle(4));
        matrix4fs[3]
                .set(matrix4f)
                .translate(fx, 5.55F, 0.0F)
                .rotateX((float) this.angle(5))
                .rotateZ((float) this.angle(6));
        matrix4fs[4].set(matrix4f).translate(-2.15F, 0.6F, 0.0F).rotateX((float) this.angle(7));
        matrix4fs[5].set(matrix4f).translate(2.15F, 0.6F, 0.0F).rotateX((float) this.angle(8));
    }

    public void set(int i, double d) {
        this.th[i] = d;
        this.prev[i] = d;
        this.om[i] = 0.0;
    }
}
