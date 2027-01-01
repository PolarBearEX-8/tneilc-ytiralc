package dev.clarity.render.worldfx;

public final class GoreWeapons {
    public static final double SNATH = 1.76;
    public static final double BLADE = 1.06;
    public static final double NIB_HI = 1.1;
    public static final double NIB_LO = 0.5;
    public static final double NIB_LEN = 0.15;
    public static final double[] COM = new double[] {0.18, 1.52, 0.0};
    public static final int M_BLADE = 10;
    public static final int M_SNATH = 11;
    public static final int M_IRON = 14;
    public static final double SW_GRIP = 0.15;
    public static final double SW_GUARD = 0.285;
    public static final double SW_TIP = 1.2;
    public static final double SW_W = 0.03;
    public static final double SW_T = 0.0075;
    public static final int M_SWORD = 15;

    private GoreWeapons() {}

    public static double snathX(double d) {
        return 0.035 * Math.sin(d / 1.76 * Math.PI * 1.55);
    }

    public static double[] spine(double d) {
        double e = 1.06 * d;
        double f =
                1.795
                        + 0.11 * Math.sin(Math.PI * Math.min(1.0, d * 1.08)) * (1.0 - 0.35 * d)
                        - 0.34 * Math.pow(d, 2.3);
        return new double[] {e - 0.02 * Math.pow(d, 3.0), f};
    }

    public static double width(double d) {
        return 0.165 * Math.pow(1.0 - d, 0.78) * (0.72 + 0.28 * Math.min(1.0, d * 6.0)) + 0.002;
    }

    static double[] inward(double d) {
        double[] e = spine(Math.min(1.0, d + 0.004));
        double[] f = spine(Math.max(0.0, d - 0.004));
        double g = e[0] - f[0];
        double h = e[1] - f[1];
        double i = Math.hypot(g, h);
        return new double[] {h / i, -g / i};
    }

    public static double[] edge(double d) {
        double[] e = spine(d);
        double[] f = inward(d);
        double g = width(d);
        return new double[] {e[0] + f[0] * g, e[1] + f[1] * g};
    }

    static double[] across(double d, double e, double f) {
        double[] g = spine(d);
        double[] h = inward(d);
        double i = width(d);
        double j = 0.0125 * (1.0 - 0.62 * d) + 0.0012;
        double k = j * Math.pow(1.0 - Math.min(e, 0.82) / 0.82 * 0.72, 1.0);
        double l = e < 0.82 ? k : j * 0.28 * (1.0 - (e - 0.82) / 0.18) + 4.0E-4;
        double m = f > 0.0 ? 0.0035 * Math.exp(-Math.pow((e - 0.16) / 0.07, 2.0)) * (1.0 - d) : 0.0;
        double n = 0.006 * Math.sin(Math.PI * e) * (1.0 - d * 0.6);
        double o = f * (l * 0.5 + m) + n;
        return new double[] {g[0] + h[0] * i * e, g[1] + h[1] * i * e, o};
    }

    public static void scythe(
            GoreWeapons.Frame frame,
            double d,
            double e,
            double f,
            double g,
            double h,
            GoreSim.Sink sink) {
        float i = (float) h;
        byte b = 24;
        double[][] j = new double[b + 1][];
        double[] k = new double[b + 1];

        for (int l = 0; l <= b; l++) {
            double m = 1.76 * l / b;
            j[l] = new double[] {snathX(m), m, 0.0};
            k[l] =
                    0.0185
                            + 0.0055 * (m / 1.76)
                            + 0.002 * Math.exp(-Math.pow((m - 0.03) / 0.05, 2.0));
        }

        tube(frame, j, k, 12, 11, d, e, f, i, true, true, sink);
        ring(frame, 0.012, 0.045, 0.0225, 14, d, e, f, i, sink);
        ring(frame, 1.645, 1.685, 0.0285, 14, d, e, f, i, sink);
        ring(frame, 1.725, 1.772, 0.029, 14, d, e, f, i, sink);
        nib(frame, 0.5, d, e, f, i, sink);
        nib(frame, 1.1, d, e, f, i, sink);
        heel(frame, d, e, f, g, i, sink);
        byte c = 44;
        byte bj = 9;
        double[][][][] n = new double[2][c + 1][bj + 1][];

        for (int o = 0; o < 2; o++) {
            for (int p = 0; p <= c; p++) {
                double q = Math.pow((double) p / c, 0.92);

                for (int s = 0; s <= bj; s++) {
                    double t = (double) s / bj;
                    t = t < 0.5 ? t : 0.5 + (t - 0.5) * 1.0;
                    n[o][p][s] = across(q, t, o == 0 ? 1.0 : -1.0);
                }
            }
        }

        for (int bk = 0; bk < 2; bk++) {
            double bn = bk == 0 ? 1.0 : -1.0;

            for (int r = 0; r < c; r++) {
                for (int bs = 0; bs < bj; bs++) {
                    double bt = Math.pow((double) r / c, 0.92);
                    double v = Math.pow((double) (r + 1) / c, 0.92);
                    double x = (double) bs / bj;
                    double z = (double) (bs + 1) / bj;
                    int[][] bb = new int[][] {{r, bs}, {r + 1, bs}, {r + 1, bs + 1}, {r, bs + 1}};
                    double[][] bc = new double[4][];
                    double[][] bd = new double[4][];
                    double[][] be = new double[][] {{bt, x}, {v, x}, {v, z}, {bt, z}};

                    for (int bf = 0; bf < 4; bf++) {
                        int bg = bb[bf][0];
                        int bh = bb[bf][1];
                        double[] bi = n[bk][bg][bh];
                        bc[bf] = frame.at(bi[0], bi[1], bi[2]);
                        bd[bf] = gridNormal(n[bk], bg, bh, c, bj, bn, frame);
                    }

                    smoothQuad(bc, bd, be, 10, g * bn, d, e, f, i, sink);
                }
            }
        }

        for (int bl = 0; bl < c; bl++) {
            double bo = Math.pow((double) bl / c, 0.92);
            double bq = Math.pow((double) (bl + 1) / c, 0.92);
            double[] bu = n[0][bl][0];
            double[] u = n[0][bl + 1][0];
            double[] bx = n[1][bl][0];
            double[] w = n[1][bl + 1][0];
            double[] ca = inward(bo);
            double[] y = inward(bq);
            double[] cc = frame.dir(-ca[0], -ca[1], 0.0);
            double[] ba = frame.dir(-y[0], -y[1], 0.0);
            smoothQuad(
                    new double[][] {
                        frame.at(bu[0], bu[1], bu[2]),
                        frame.at(u[0], u[1], u[2]),
                        frame.at(w[0], w[1], w[2]),
                        frame.at(bx[0], bx[1], bx[2])
                    },
                    new double[][] {cc, ba, ba, cc},
                    new double[][] {{bo, -0.02}, {bq, -0.02}, {bq, -0.02}, {bo, -0.02}},
                    10,
                    0.0,
                    d,
                    e,
                    f,
                    i,
                    sink);
        }

        if (g > 0.01) {
            for (int bm = 0; bm < c; bm++) {
                double bp = Math.pow((double) bm / c, 0.92);
                double br = Math.pow((double) (bm + 1) / c, 0.92);
                double[] bv = edge(bp);
                double[] bw = edge(br);
                double[] by = inward(bp);
                double[] bz = inward(br);
                double cb = 0.045 * (1.0 - bp * 0.5);
                double cd = 0.045 * (1.0 - br * 0.5);
                double[] ce = frame.dir(0.0, 0.0, 1.0);
                double[][] cf =
                        new double[][] {
                            frame.at(bv[0] - by[0] * cb * 0.4, bv[1] - by[1] * cb * 0.4, 0.0),
                            frame.at(bw[0] - bz[0] * cd * 0.4, bw[1] - bz[1] * cd * 0.4, 0.0),
                            frame.at(bw[0] + bz[0] * cd, bw[1] + bz[1] * cd, 0.0),
                            frame.at(bv[0] + by[0] * cb, bv[1] + by[1] * cb, 0.0)
                        };
                smoothQuad(
                        cf,
                        new double[][] {ce, ce, ce, ce},
                        new double[][] {{bp, -1.0}, {br, -1.0}, {br, 1.0}, {bp, 1.0}},
                        6,
                        g,
                        d,
                        e,
                        f,
                        i,
                        sink);
            }
        }
    }

    public static double swordWidth(double d) {
        double e = (d - 0.285) / 0.915;
        if (!(e < 0.0) && !(e > 1.0)) {
            double f = 0.03 * (1.0 - 0.28 * e);
            double g = 1.0 - Math.pow(Math.max(0.0, (e - 0.84) / 0.16), 1.25);
            return f * Math.max(0.0, g) + 8.0E-4;
        } else {
            return 0.0;
        }
    }

    public static double[] swordEdge(double d, double e) {
        return new double[] {swordWidth(d) * e, d, 0.0};
    }

    public static void sword(
            GoreWeapons.Frame frame,
            double d,
            double e,
            double f,
            double g,
            double h,
            GoreSim.Sink sink) {
        float i = (float) h;
        double[][] j = new double[9][];
        double[] k = new double[9];

        for (int l = 0; l <= 8; l++) {
            double m = 0.045 + 0.22499999999999998 * l / 8.0;
            j[l] = new double[] {0.0, m, 0.0};
            k[l] = 0.0145 + 0.0025 * Math.sin(Math.PI * l / 8.0);
        }

        tube(frame, j, k, 10, 8, d, e, f, i, false, false, sink);
        double[][] bh = new double[7][];
        double[] bi = new double[7];

        for (int n = 0; n <= 6; n++) {
            double o = Math.PI * n / 6.0;
            bh[n] = new double[] {0.0, 0.03 - 0.028 * Math.cos(o), 0.0};
            bi[n] = 0.004 + 0.022 * Math.sin(o);
        }

        tube(frame, bh, bi, 12, 14, d, e, f, i, true, true, sink);
        byte bj = 12;
        double[][] bk = new double[bj + 1][];
        double[] p = new double[bj + 1];

        for (int q = 0; q <= bj; q++) {
            double r = (double) q / bj * 2.0 - 1.0;
            bk[q] = new double[] {r * 0.115, 0.27299999999999996 + 0.022 * r * r * r * r, 0.0};
            p[q] = 0.0105 + 0.006 * Math.pow(Math.abs(r), 6.0);
        }

        tube(frame, bk, p, 10, 14, d, e, f, i, true, true, sink);
        ring(frame, 0.255, 0.291, 0.019, 14, d, e, f, i, sink);
        byte bl = 36;

        for (int bm = 0; bm < bl; bm++) {
            double s = 0.285 + 0.915 * bm / bl;
            double t = 0.285 + 0.915 * (bm + 1) / bl;
            double u = swordWidth(s);
            double v = swordWidth(t);
            double w = 0.0075 * Math.min(1.0, u / 0.03 * 1.3);
            double x = 0.0075 * Math.min(1.0, v / 0.03 * 1.3);
            double y = (s - 0.285) / 0.915;
            double z = (t - 0.285) / 0.915;

            for (int b = -1; b <= 1; b += 2) {
                for (int c = -1; c <= 1; c += 2) {
                    double[] ba = frame.at(u * b, s, 0.0);
                    double[] bb = frame.at(v * b, t, 0.0);
                    double[] bc = frame.at(0.0, s, w * c);
                    double[] bd = frame.at(0.0, t, x * c);
                    double[] be = frame.dir(b * w / Math.max(u, 1.0E-4) * 0.9, 0.0, c);
                    be = GoreSim.norm(be);
                    double[] bf = GoreSim.norm(frame.dir(b * 0.55, 0.0, c));
                    double[] bg = GoreSim.norm(frame.dir(b * 0.05, 0.0, c));
                    smoothQuad(
                            new double[][] {ba, bb, bd, bc},
                            new double[][] {bf, bf, bg, bg},
                            new double[][] {{y, b}, {z, b}, {z, 0.0}, {y, 0.0}},
                            15,
                            g,
                            d,
                            e,
                            f,
                            i,
                            sink);
                }
            }
        }
    }

    private static double[] gridNormal(
            double[][][] d, int i, int j, int k, int l, double e, GoreWeapons.Frame frame) {
        double[] f = d[Math.min(k, i + 1)][j];
        double[] g = d[Math.max(0, i - 1)][j];
        double[] h = d[i][Math.min(l, j + 1)];
        double[] m = d[i][Math.max(0, j - 1)];
        double[] n = new double[] {f[0] - g[0], f[1] - g[1], f[2] - g[2]};
        double[] o = new double[] {h[0] - m[0], h[1] - m[1], h[2] - m[2]};
        double[] p = GoreSim.norm(GoreSim.cross(n, o));
        if (p[2] * e < 0.0) {
            p = new double[] {-p[0], -p[1], -p[2]};
        }

        return frame.dir(p[0], p[1], p[2]);
    }

    private static void heel(
            GoreWeapons.Frame frame,
            double d,
            double e,
            double f,
            double ba,
            float g,
            GoreSim.Sink sink) {
        double[] h = spine(0.0);
        double[] i = edge(0.0);
        double j = snathX(1.76) - 0.022;
        double k = h[0] + 0.03;
        double l = 0.0105;
        double[][] m =
                new double[][] {
                    {j, h[1] - 0.05},
                    {k, i[1] + 0.012},
                    {k, h[1] + 0.002},
                    {(j + k) * 0.5, h[1] + 0.004},
                    {j + 0.004, h[1] - 0.006}
                };
        int n = m.length;

        for (int o = 0; o < n; o++) {
            double[] p = m[o];
            double[] q = m[(o + 1) % n];
            double r = q[0] - p[0];
            double t = q[1] - p[1];
            double u = Math.hypot(r, t);
            double[] v = frame.dir(t / u, -r / u, 0.0);
            double[] w = new double[] {0.0, 0.0};

            for (double[] x : m) {
                w[0] += x[0] / n;
                w[1] += x[1] / n;
            }

            if ((p[0] - w[0]) * t / u + (p[1] - w[1]) * -r / u < 0.0) {
                v = new double[] {-v[0], -v[1], -v[2]};
            }

            smoothQuad(
                    new double[][] {
                        frame.at(p[0], p[1], l),
                        frame.at(q[0], q[1], l),
                        frame.at(q[0], q[1], -l),
                        frame.at(p[0], p[1], -l)
                    },
                    new double[][] {v, v, v, v},
                    new double[][] {{0.0, -0.03}, {0.0, -0.03}, {0.0, -0.03}, {0.0, -0.03}},
                    14,
                    0.0,
                    d,
                    e,
                    f,
                    g,
                    sink);
        }

        for (int b = -1; b <= 1; b += 2) {
            double[] y = frame.dir(0.0, 0.0, b);

            for (int c = 1; c + 1 < n; c += 2) {
                int z = Math.min(n - 1, c + 2);
                double[][] s =
                        new double[][] {
                            frame.at(m[0][0], m[0][1], b * l),
                            frame.at(m[c][0], m[c][1], b * l),
                            frame.at(m[c + 1][0], m[c + 1][1], b * l),
                            frame.at(m[z][0], m[z][1], b * l)
                        };
                smoothQuad(
                        s,
                        new double[][] {y, y, y, y},
                        new double[][] {{0.0, -0.03}, {0.0, -0.03}, {0.0, -0.03}, {0.0, -0.03}},
                        14,
                        0.0,
                        d,
                        e,
                        f,
                        g,
                        sink);
            }
        }
    }

    private static void nib(
            GoreWeapons.Frame frame,
            double d,
            double e,
            double f,
            double g,
            float h,
            GoreSim.Sink sink) {
        double i = snathX(d);
        byte b = 8;
        double[][] j = new double[b + 1][];
        double[] k = new double[b + 1];

        for (int l = 0; l <= b; l++) {
            double m = (double) l / b;
            j[l] = new double[] {i, d + 0.075 * m + 0.015 * m * m, -0.1305 * m};
            k[l] = 0.019 + 0.003 * Math.sin(Math.PI * Math.min(1.0, m * 1.1)) - 0.003 * m;
        }

        tube(frame, j, k, 10, 8, e, f, g, h, false, true, sink);
        double[][] n = new double[][] {{i, d - 0.03, 0.0}, {i, d + 0.03, 0.0}};
        tube(frame, n, new double[] {0.0265, 0.0265}, 12, 14, e, f, g, h, true, true, sink);
    }

    private static void ring(
            GoreWeapons.Frame frame,
            double d,
            double e,
            double f,
            int i,
            double g,
            double h,
            double j,
            float k,
            GoreSim.Sink sink) {
        double[][] l =
                new double[][] {
                    {snathX(d), d, 0.0},
                    {snathX((d + e) / 2.0), (d + e) / 2.0, 0.0},
                    {snathX(e), e, 0.0}
                };
        tube(frame, l, new double[] {f * 0.97, f, f * 0.97}, 12, i, g, h, j, k, true, true, sink);
    }

    static void smoothQuad(
            double[][] d,
            double[][] e,
            double[][] f,
            int i,
            double g,
            double h,
            double j,
            double k,
            float l,
            GoreSim.Sink sink) {
        for (int m : new int[] {0, 1, 2, 0, 2, 3}) {
            sink.v(
                    (float) (d[m][0] - h),
                    (float) (d[m][1] - j),
                    (float) (d[m][2] - k),
                    (float) f[m][0],
                    (float) f[m][1],
                    (float) (e[m][0] * 0.5 + 0.5),
                    (float) (e[m][1] * 0.5 + 0.5),
                    (float) (e[m][2] * 0.5 + 0.5),
                    i,
                    (float) g,
                    l);
        }
    }

    static void tube(
            GoreWeapons.Frame frame,
            double[][] d,
            double[] e,
            int i,
            int j,
            double f,
            double g,
            double h,
            float k,
            boolean bl,
            boolean bl1,
            GoreSim.Sink sink) {
        int l = d.length;
        double[][] m = new double[l][];
        double[][] n = new double[l][];

        for (int o = 0; o < l; o++) {
            m[o] = frame.at(d[o][0], d[o][1], d[o][2]);
        }

        for (int ba = 0; ba < l; ba++) {
            double[] p = m[Math.max(0, ba - 1)];
            double[] q = m[Math.min(l - 1, ba + 1)];
            n[ba] = GoreSim.norm(new double[] {q[0] - p[0], q[1] - p[1], q[2] - p[2]});
        }

        double[][] bb = new double[l][];
        double[][] bc = new double[l][];
        bb[0] = GoreSim.perp(n[0]);

        for (int bd = 0; bd < l; bd++) {
            if (bd > 0) {
                double[] r = bb[bd - 1];
                double s = GoreSim.dot(r, n[bd]);
                bb[bd] =
                        GoreSim.norm(
                                new double[] {
                                    r[0] - n[bd][0] * s, r[1] - n[bd][1] * s, r[2] - n[bd][2] * s
                                });
            }

            bc[bd] = GoreSim.cross(n[bd], bb[bd]);
        }

        double[][][] be = new double[l][i + 1][];
        double[][][] bf = new double[l][i + 1][];

        for (int bg = 0; bg < l; bg++) {
            double t = e[bg] * frame.s;

            for (int u = 0; u <= i; u++) {
                double v = u * Math.PI * 2.0 / i;
                double x = Math.cos(v);
                double y = Math.sin(v);
                double[] z =
                        new double[] {
                            bb[bg][0] * x + bc[bg][0] * y,
                            bb[bg][1] * x + bc[bg][1] * y,
                            bb[bg][2] * x + bc[bg][2] * y
                        };
                bf[bg][u] = z;
                be[bg][u] =
                        new double[] {
                            m[bg][0] + z[0] * t, m[bg][1] + z[1] * t, m[bg][2] + z[2] * t
                        };
            }
        }

        for (int bh = 0; bh + 1 < l; bh++) {
            double bi = (double) bh / (l - 1);
            double bj = (double) (bh + 1) / (l - 1);

            for (int w = 0; w < i; w++) {
                double bk = (double) w / i;
                double bm = (double) (w + 1) / i;
                smoothQuad(
                        new double[][] {be[bh][w], be[bh][w + 1], be[bh + 1][w + 1], be[bh + 1][w]},
                        new double[][] {bf[bh][w], bf[bh][w + 1], bf[bh + 1][w + 1], bf[bh + 1][w]},
                        new double[][] {{bi, bk}, {bi, bm}, {bj, bm}, {bj, bk}},
                        j,
                        0.0,
                        f,
                        g,
                        h,
                        k,
                        sink);
            }
        }

        if (bl) {
            cap(m[0], n[0], bb[0], bc[0], e[0] * frame.s, -1, i, j, f, g, h, k, sink);
        }

        if (bl1) {
            cap(
                    m[l - 1],
                    n[l - 1],
                    bb[l - 1],
                    bc[l - 1],
                    e[l - 1] * frame.s,
                    1,
                    i,
                    j,
                    f,
                    g,
                    h,
                    k,
                    sink);
        }
    }

    private static void cap(
            double[] d,
            double[] e,
            double[] f,
            double[] g,
            double h,
            int i,
            int j,
            int k,
            double l,
            double m,
            double n,
            float o,
            GoreSim.Sink sink) {
        byte b = 3;
        double[][][] p = new double[b + 1][j + 1][];
        double[][][] q = new double[b + 1][j + 1][];

        for (int r = 0; r <= b; r++) {
            double s = (Math.PI / 2) * r / b;
            double t = h * Math.cos(s);
            double u = h * 0.55 * Math.sin(s) * i;

            for (int v = 0; v <= j; v++) {
                double w = v * Math.PI * 2.0 / j;
                double x = Math.cos(w);
                double y = Math.sin(w);
                double[] z =
                        new double[] {
                            f[0] * x + g[0] * y, f[1] * x + g[1] * y, f[2] * x + g[2] * y
                        };
                p[r][v] =
                        new double[] {
                            d[0] + z[0] * t + e[0] * u,
                            d[1] + z[1] * t + e[1] * u,
                            d[2] + z[2] * t + e[2] * u
                        };
                double ba = Math.cos(s);
                double bb = Math.sin(s);
                q[r][v] =
                        GoreSim.norm(
                                new double[] {
                                    z[0] * ba + e[0] * bb * i,
                                    z[1] * ba + e[1] * bb * i,
                                    z[2] * ba + e[2] * bb * i
                                });
            }
        }

        for (int bc = 0; bc < b; bc++) {
            for (int bd = 0; bd < j; bd++) {
                smoothQuad(
                        new double[][] {p[bc][bd], p[bc][bd + 1], p[bc + 1][bd + 1], p[bc + 1][bd]},
                        new double[][] {q[bc][bd], q[bc][bd + 1], q[bc + 1][bd + 1], q[bc + 1][bd]},
                        new double[][] {{1.0, 0.0}, {1.0, 0.0}, {1.0, 0.0}, {1.0, 0.0}},
                        k,
                        0.0,
                        l,
                        m,
                        n,
                        o,
                        sink);
            }
        }
    }

    public record Frame(double[] o, double[] x, double[] y, double[] z, double s) {
        public double[] at(double d, double e, double f) {
            return new double[] {
                this.o[0] + (this.x[0] * d + this.y[0] * e + this.z[0] * f) * this.s,
                this.o[1] + (this.x[1] * d + this.y[1] * e + this.z[1] * f) * this.s,
                this.o[2] + (this.x[2] * d + this.y[2] * e + this.z[2] * f) * this.s
            };
        }

        public double[] dir(double d, double e, double f) {
            return GoreSim.norm(
                    new double[] {
                        this.x[0] * d + this.y[0] * e + this.z[0] * f,
                        this.x[1] * d + this.y[1] * e + this.z[1] * f,
                        this.x[2] * d + this.y[2] * e + this.z[2] * f
                    });
        }
    }
}
