package dev.clarity.render.car;

final class CarRims {
    private CarRims() {}

    static void rim(
            CarModel carModel,
            int i,
            double d,
            double e,
            double f,
            double g,
            double h,
            double j,
            int k) {
        double l = i == 0 ? 0.075 : (i == 1 ? 0.045 : 0.03);
        int m = i == 0 ? 19 : 3;
        double n = h - 0.1;
        if (i == 0) {
            for (int o = 0; o < 5; o++) {
                double p = o * Math.PI * 2.0 / 5.0;
                double r = j * 0.5;
                spoke(
                        carModel,
                        d,
                        e,
                        f,
                        g,
                        h,
                        j,
                        l,
                        n,
                        p,
                        new double[][] {
                            {0.09, -0.03}, {r, -0.03}, {r + 0.028, 0.0}, {r, 0.03}, {0.09, 0.03}
                        },
                        m,
                        k,
                        true);

                for (int b = -1; b <= 1; b += 2) {
                    spoke(
                            carModel,
                            d,
                            e,
                            f,
                            g,
                            h,
                            j,
                            l,
                            n,
                            p,
                            new double[][] {
                                {r - 0.012, b * 0.006},
                                {r + 0.03, b * 0.034},
                                {j - 0.004, b * 0.074},
                                {j - 0.004, b * 0.026},
                                {r + 0.03, b * 0.0}
                            },
                            m,
                            k,
                            false);
                }
            }
        } else if (i == 1) {
            for (int w = 0; w < 10; w++) {
                double z = w / 2 * Math.PI * 2.0 / 5.0 + (w % 2 == 0 ? -0.105 : 0.105);
                spoke(
                        carModel,
                        d,
                        e,
                        f,
                        g,
                        h,
                        j,
                        l,
                        n,
                        z,
                        new double[][] {
                            {0.085, -0.014}, {j - 0.006, -0.02}, {j - 0.006, 0.02}, {0.085, 0.014}
                        },
                        m,
                        k,
                        false);
            }
        } else {
            for (int x = 0; x < 5; x++) {
                double ba = x * Math.PI * 2.0 / 5.0;
                spoke(
                        carModel,
                        d,
                        e,
                        f,
                        g,
                        h,
                        j,
                        l,
                        n,
                        ba,
                        new double[][] {
                            {0.08, -0.035}, {j - 0.006, -0.075}, {j - 0.006, 0.075}, {0.08, 0.035}
                        },
                        m,
                        k,
                        false);
            }
        }

        double y = depth(h, j, l, 0.09);
        double[][] q =
                new double[][] {{y - 0.03, 0.11}, {y, 0.105}, {y + 0.004, 0.08}, {y + 0.008, 0.07}};
        carModel.revolve(d, e, f, 0, g, q, 40, m, k, 0.0, Math.PI * 2);
        double[][] bb = new double[][] {{y + 0.008, 0.07}, {y + 0.014, 0.05}, {y + 0.016, 0.0}};
        carModel.revolve(d, e, f, 0, g, bb, 40, i == 0 ? 1 : 9, k, 0.0, Math.PI * 2);

        for (int s = 0; s < 5; s++) {
            double bc = s * Math.PI * 2.0 / 5.0 + (Math.PI / 5);
            double t = Math.sin(bc) * 0.088;
            double u = Math.cos(bc) * 0.088;
            double[][] v =
                    new double[][] {
                        {y, 0.013}, {y + 0.014, 0.013}, {y + 0.016, 0.009}, {y + 0.016, 0.0}
                    };
            carModel.revolve(d, e + t, f + u, 0, g, v, 6, 9, k, 0.0, Math.PI * 2);
        }
    }

    static double depth(double d, double e, double f, double g) {
        double h = 1.0 - Math.min(1.0, g / e);
        return d - 0.004 - f * h * h * 1.4 + f * 0.0;
    }

    static void spoke(
            CarModel carModel,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l,
            double[][] m,
            int n,
            int o,
            boolean bl1) {
        int p = m.length;
        double[][] q = new double[p][3];

        for (int r = 0; r < p; r++) {
            double s = m[r][0];
            double u = l + m[r][1] / Math.max(0.02, s);
            q[r][0] = s;
            q[r][1] = Math.sin(u) * s;
            q[r][2] = Math.cos(u) * s;
        }

        double bg = 0.0;
        double t = 0.0;

        for (double[] v : q) {
            bg += v[1];
            t += v[2];
        }

        bg /= p;
        t /= p;
        double bh = Math.hypot(bg, t);
        int bi = frontVert(carModel, d, e, f, g, h, i, j, bg, t, bh, n, o);
        int bj = carModel.vcount();

        for (double[] w : q) {
            frontVert(carModel, d, e, f, g, h, i, j, w[1], w[2], w[0], n, o);
        }

        for (int bk = 0; bk < p; bk++) {
            int bm = bj + bk;
            int bo = bj + (bk + 1) % p;
            if (g > 0.0) {
                carModel.tri(bi, bm, bo);
            } else {
                carModel.tri(bi, bo, bm);
            }
        }

        for (int bl = 0; bl < p; bl++) {
            double[] bn = q[bl];
            double[] bp = q[(bl + 1) % p];
            double bq = depth(h, i, j, bn[0]);
            double x = depth(h, i, j, bp[0]);
            double y = bp[1] - bn[1];
            double z = bp[2] - bn[2];
            double ba = z;
            double bb = -y;
            if ((bn[1] - bg) * ba + (bn[2] - t) * bb < 0.0) {
                ba = -ba;
                bb = -bb;
            }

            int bc = carModel.vert(d + g * bq, e + bn[1], f + bn[2], 0.0, ba, bb, n, o, 0.0, 0.0);
            int bd = carModel.vert(d + g * x, e + bp[1], f + bp[2], 0.0, ba, bb, n, o, 0.0, 0.0);
            int be = carModel.vert(d + g * k, e + bp[1], f + bp[2], 0.0, ba, bb, n, o, 0.0, 1.0);
            int bf = carModel.vert(d + g * k, e + bn[1], f + bn[2], 0.0, ba, bb, n, o, 0.0, 1.0);
            carModel.quad(bc, bd, be, bf);
        }
    }

    private static int frontVert(
            CarModel carModel,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l,
            double m,
            int n,
            int o) {
        double p = depth(h, i, j, m);
        double q = 1.0 - Math.min(1.0, m / i);
        double r = j * 1.4 * 2.0 * q / i;
        double s = m > 1.0E-6 ? k / m : 0.0;
        double t = m > 1.0E-6 ? l / m : 0.0;
        return carModel.vert(d + g * p, e + k, f + l, g, -r * s, -r * t, n, o, m / i, 0.0);
    }
}
