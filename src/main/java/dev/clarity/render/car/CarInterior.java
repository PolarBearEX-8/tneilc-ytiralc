package dev.clarity.render.car;

final class CarInterior {
    static final double CLUSTER_V = 0.354;
    static final double SCREEN_V = 0.891;

    private CarInterior() {}

    static void build(CarModel carModel) {
        CarSpecs.Spec spec = carModel.s;
        CarSpecs.Cabin cabin = spec.cabin();
        if (cabin != null) {
            tub(carModel, spec, cabin);
            dash(carModel, spec, cabin);
            console(carModel, spec, cabin);

            for (int b = -1; b <= 1; b += 2) {
                seat(carModel, spec, b * Math.abs(spec.seatX));
            }

            steering(carModel, spec);
            carModel.box(
                    0.0, cabin.mirrorY, cabin.mirrorZ, 0.1, 0.032, 0.012, -0.15, 0.0, 0.0, 1, 0);
            carModel.box(
                    0.0,
                    cabin.mirrorY,
                    cabin.mirrorZ - 0.013,
                    0.092,
                    0.026,
                    0.002,
                    -0.15,
                    0.0,
                    0.0,
                    20,
                    0);
            carModel.box(
                    0.0,
                    cabin.mirrorY + 0.05,
                    cabin.mirrorZ + 0.02,
                    0.012,
                    0.03,
                    0.012,
                    0.0,
                    0.0,
                    0.0,
                    1,
                    0);
        }
    }

    static void tub(CarModel carModel, CarSpecs.Spec spec, CarSpecs.Cabin cabin) {
        double d = cabin.halfW;
        carModel.box(
                0.0,
                cabin.floorY - 0.01,
                (cabin.rearZ + cabin.footZ) / 2.0,
                d,
                0.01,
                (cabin.footZ - cabin.rearZ) / 2.0,
                0.0,
                0.0,
                0.0,
                16,
                0);
        carModel.box(
                0.0,
                (cabin.floorY + cabin.bulkTop) / 2.0,
                cabin.rearZ,
                d,
                (cabin.bulkTop - cabin.floorY) / 2.0,
                0.015,
                0.0,
                0.0,
                0.0,
                16,
                0);
        carModel.box(0.0, cabin.bulkTop, cabin.rearZ + 0.06, d, 0.012, 0.07, 0.0, 0.0, 0.0, 7, 0);

        for (int b = -1; b <= 1; b += 2) {
            double e = b * (d - 0.015);
            double f = (cabin.doorZ0 + cabin.doorZ1) / 2.0;
            double g = (cabin.doorZ1 - cabin.doorZ0) / 2.0;
            int i = b < 0 ? 30 : 31;
            carModel.box(
                    e,
                    (cabin.floorY + 0.1 + cabin.beltY) / 2.0,
                    f,
                    0.015,
                    (cabin.beltY - cabin.floorY - 0.1) / 2.0,
                    g,
                    0.0,
                    0.0,
                    0.0,
                    4,
                    i);
            carModel.box(e - b * 0.015, cabin.beltY - 0.02, f, 0.02, 0.025, g, 0.0, 0.0, 0.0, 7, i);
            carModel.box(
                    e - b * 0.05,
                    cabin.beltY - 0.24,
                    f - 0.05,
                    0.04,
                    0.03,
                    g * 0.55,
                    0.0,
                    0.0,
                    0.0,
                    4,
                    i);
            carModel.box(
                    e - b * 0.03,
                    cabin.beltY - 0.12,
                    f + g * 0.45,
                    0.012,
                    0.012,
                    0.09,
                    0.3,
                    0.0,
                    0.0,
                    24,
                    i);
            carModel.box(
                    b * (d - 0.06), cabin.floorY + 0.06, f, 0.06, 0.06, g, 0.0, 0.0, 0.0, 7, 0);
        }
    }

    static void dash(CarModel carModel, CarSpecs.Spec spec, CarSpecs.Cabin cabin) {
        double d = cabin.halfW - 0.01;
        double e = cabin.dashZ;
        double f = cabin.dashY;
        double[] g =
                new double[] {
                    e + 0.4, f - 0.02, e + 0.06, f, e - 0.005, f - 0.02, e - 0.03, f - 0.07,
                    e - 0.03, f - 0.22, e + 0.03, f - 0.3, e + 0.3, f - 0.42, e + 0.45, f - 0.42
                };
        extrudeX(carModel, g, -d, d, 4);
        carModel.box(0.0, f + 0.0015, e + 0.035, d, 0.0015, 0.0015, 0.0, 0.0, 0.0, 17, 0);
        carModel.box(0.0, f - 0.15, e - 0.031, d, 0.025, 0.004, 0.0, 0.0, 0.0, 7, 0);
        double h = spec.seatX;
        double i = f - 0.075;
        double j = e - 0.045;
        screen(carModel, h, i, j, 0.17, 0.058, 0.26, 0.0, 0.0, 0.354);
        carModel.box(h, f + 0.012, e - 0.055, 0.215, 0.016, 0.075, 0.12, 0.0, 0.0, 16, 0);

        for (int b = -1; b <= 1; b += 2) {
            carModel.box(
                    h + b * 0.205, i + 0.02, e - 0.05, 0.012, 0.075, 0.07, 0.0, 0.0, 0.0, 16, 0);
        }

        double l = f - 0.15;
        double k = e - 0.045;

        for (int c = -1; c <= 1; c += 2) {
            hexVent(carModel, c * 0.075, f - 0.055, e - 0.034, 0.045);
        }

        for (int m = -1; m <= 1; m += 2) {
            hexVent(carModel, m * (d - 0.1), f - 0.06, e - 0.034, 0.042);
        }

        carModel.box(0.0, l, k + 0.012, 0.15, 0.072, 0.012, -0.22, -0.1, 0.0, 1, 0);
        screen(carModel, 0.0, l, k - 0.008, 0.138, 0.064, 0.22, -0.1, 0.354, 0.891);

        for (int n = -3; n <= 3; n++) {
            carModel.box(n * 0.034, l - 0.1, k + 0.03, 0.012, 0.008, 0.012, 0.6, 0.0, 0.0, 24, 0);
        }
    }

    static void screen(
            CarModel carModel,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l) {
        double[][] m = new double[][] {{-g, -h}, {g, -h}, {g, h}, {-g, h}};
        double[][] n = new double[][] {{0.0, l}, {1.0, l}, {1.0, k}, {0.0, k}};
        int o = carModel.vcount();
        double[] p = CarModel.rot(0.0, 0.0, -1.0, -i, j, 0.0);

        for (int q = 0; q < 4; q++) {
            double[] r = CarModel.rot(m[q][0], m[q][1], 0.0, -i, j, 0.0);
            carModel.vert(d + r[0], e + r[1], f + r[2], p[0], p[1], p[2], 14, 0, n[q][0], n[q][1]);
        }

        carModel.quad(o, o + 1, o + 2, o + 3);
        carModel.box(d, e, f + 0.006, g + 0.008, h + 0.008, 0.005, -i, j, 0.0, 1, 0);
    }

    static void hexVent(CarModel carModel, double d, double e, double f, double g) {
        int i = carModel.s.style == 0 ? 6 : 28;
        double[] h = new double[i * 2];
        double[] j = new double[i * 2];

        for (int k = 0; k < i; k++) {
            double l = k * Math.PI * 2.0 / i + (Math.PI / 6);
            h[k * 2] = Math.cos(l) * g;
            h[k * 2 + 1] = Math.sin(l) * g;
            j[k * 2] = Math.cos(l) * g * 0.8;
            j[k * 2 + 1] = Math.sin(l) * g * 0.8;
        }

        carModel.slab(
                new double[] {d, e, f},
                new double[] {1.0, 0.0, 0.0},
                new double[] {0.0, 1.0, 0.0},
                h,
                -0.012,
                24,
                0);
        carModel.flat(
                new double[] {d, e, f - 0.013},
                new double[] {1.0, 0.0, 0.0},
                new double[] {0.0, 1.0, 0.0},
                j,
                13,
                0);
        carModel.box(d, e, f - 0.016, g * 0.7, 0.003, 0.004, 0.0, 0.0, 0.3, 9, 0);
    }

    static void extrudeX(CarModel carModel, double[] d, double e, double f, int i) {
        int j = d.length / 2;

        for (int k = 0; k < j; k++) {
            int l = (k + 1) % j;
            double g = d[k * 2];
            double m = d[k * 2 + 1];
            double n = d[l * 2];
            double o = d[l * 2 + 1];
            double p = n - g;
            double q = -(o - m);
            int r = carModel.vert(e, m, g, 0.0, p, q, i, 0, 0.0, 0.0);
            int s = carModel.vert(f, m, g, 0.0, p, q, i, 0, 0.0, 0.0);
            int t = carModel.vert(f, o, n, 0.0, p, q, i, 0, 0.0, 0.0);
            int u = carModel.vert(e, o, n, 0.0, p, q, i, 0, 0.0, 0.0);
            carModel.quad(r, s, t, u);
        }

        for (int b = -1; b <= 1; b += 2) {
            double v = b < 0 ? e : f;
            double[] h = new double[j * 2];

            for (int w = 0; w < j; w++) {
                h[w * 2] = d[w * 2];
                h[w * 2 + 1] = d[w * 2 + 1];
            }

            carModel.flat(
                    new double[] {v, 0.0, 0.0},
                    new double[] {0.0, 0.0, b},
                    new double[] {0.0, 1.0, 0.0},
                    h,
                    i,
                    0);
        }
    }

    static void console(CarModel carModel, CarSpecs.Spec spec, CarSpecs.Cabin cabin) {
        double d = cabin.rearZ + 0.25;
        double e = cabin.dashZ + 0.02;
        double f = cabin.floorY;
        double g = spec.seatH + 0.17;
        double[] h = new double[] {d, f, e, f, e, cabin.dashY - 0.28, e - 0.18, g + 0.04, d, g};
        double i = 0.13;
        int j = h.length / 2;

        for (int b = -1; b <= 1; b += 2) {
            double[] k = (double[]) h.clone();
            carModel.flat(
                    new double[] {b * i, 0.0, 0.0},
                    new double[] {0.0, 0.0, b},
                    new double[] {0.0, 1.0, 0.0},
                    k,
                    4,
                    0);
        }

        for (int w = 1; w < j; w++) {
            int y = (w + 1) % j;
            double l = h[w * 2];
            double m = h[w * 2 + 1];
            double o = h[y * 2];
            double p = h[y * 2 + 1];
            double q = o - l;
            double r = -(p - m);
            int s = carModel.vert(-i, m, l, 0.0, q, r, 7, 0, 0.0, 0.0);
            int t = carModel.vert(i, m, l, 0.0, q, r, 7, 0, 0.0, 0.0);
            int u = carModel.vert(i, p, o, 0.0, q, r, 7, 0, 0.0, 0.0);
            int v = carModel.vert(-i, p, o, 0.0, q, r, 7, 0, 0.0, 0.0);
            carModel.quad(s, t, u, v);
        }

        double x = e - 0.26;
        double z = g + 0.03 + (cabin.dashY - 0.28 - g - 0.04) * 0.45;
        double[] ba = new double[12];

        for (int n = 0; n < 6; n++) {
            double bb = n * Math.PI / 3.0;
            ba[n * 2] = Math.cos(bb) * 0.035;
            ba[n * 2 + 1] = Math.sin(bb) * 0.035;
        }

        carModel.slab(
                new double[] {0.0, z + 0.012, x},
                new double[] {1.0, 0.0, 0.0},
                new double[] {0.0, 0.35, -0.94},
                ba,
                -0.012,
                12,
                0);

        for (int c = -1; c <= 1; c += 2) {
            for (int bc = 0; bc < 2; bc++) {
                carModel.box(
                        c * 0.075,
                        z + 0.012,
                        x + 0.03 - bc * 0.05,
                        0.016,
                        0.01,
                        0.018,
                        0.35,
                        0.0,
                        0.0,
                        24,
                        0);
            }
        }

        carModel.box(0.0, g + 0.012, d + 0.25, i - 0.015, 0.006, 0.2, 0.0, 0.0, 0.0, 4, 0);
    }

    static void seat(CarModel carModel, CarSpecs.Spec spec, double d) {
        double e = spec.recline;
        double f = spec.seatH;
        double g = spec.seatZ;
        double h = Math.cos(e);
        double i = Math.sin(e);
        carModel.box(d, f - 0.075, g + 0.2, 0.215, 0.04, 0.26, -0.1, 0.0, 0.0, 4, 0);
        carModel.box(d, f - 0.05, g + 0.2, 0.13, 0.008, 0.24, -0.1, 0.0, 0.0, 16, 0);

        for (int b = -1; b <= 1; b += 2) {
            carModel.box(
                    d + b * 0.19, f - 0.035, g + 0.18, 0.04, 0.05, 0.25, -0.1, 0.0, b * 0.25, 4, 0);
        }

        double t = 0.135;

        for (int j = 0; j < 3; j++) {
            double k = j == 0 ? -0.05 : (j == 1 ? 0.3 : 0.64);
            double m = j == 0 ? 0.3 : (j == 1 ? 0.64 : 0.98);
            double n = (k + m) / 2.0;
            double o = (m - k) / 2.0;
            double p = f + h * n - i * t;
            double q = g - i * n - h * t;
            double r = j == 2 ? 0.13 : 0.22;
            carModel.box(d, p, q, r, o, 0.045, -e, 0.0, 0.0, 4, 0);
            if (j < 2) {
                carModel.box(
                        d, p + i * 0.046, q + h * 0.046, 0.13, o * 0.9, 0.004, -e, 0.0, 0.0, 16, 0);

                for (int s = -1; s <= 1; s += 2) {
                    carModel.box(
                            d + s * 0.2,
                            p + i * 0.05,
                            q + h * 0.05,
                            0.035,
                            o,
                            0.06,
                            -e,
                            s * -0.35,
                            0.0,
                            4,
                            0);
                }
            } else {
                carModel.box(
                        d,
                        p + i * 0.046 + h * 0.03,
                        q + h * 0.046 - i * 0.03,
                        0.06,
                        0.035,
                        0.004,
                        -e,
                        0.0,
                        0.0,
                        1,
                        0);
            }
        }

        double u = f + h * 0.33 - i * 0.135 + i * 0.051;
        double l = g - i * 0.33 - h * 0.135 + h * 0.051;

        for (int c = -1; c <= 1; c += 2) {
            carModel.box(d + c * 0.132, u, l, 0.0015, 0.36, 0.0015, -e, 0.0, 0.0, 17, 0);
        }
    }

    static void steering(CarModel carModel, CarSpecs.Spec spec) {
        double d = spec.wheelX;
        double e = spec.wheelY;
        double f = spec.wheelZ;
        double g = spec.wheelPitch;
        double[] h = new double[] {1.0, 0.0, 0.0};
        double[] i = new double[] {0.0, Math.cos(g), Math.sin(g)};
        double[] j = new double[] {0.0, Math.sin(g), -Math.cos(g)};
        byte b = 64;
        double k = 0.185;
        double l = -0.14;
        double[] m = new double[(b + 1) * 3];

        for (int n = 0; n <= b; n++) {
            double o = n * Math.PI * 2.0 / b;
            double q = Math.cos(o) * k;
            double s = Math.sin(o) * k;
            if (s < l) {
                s = l;
                q =
                        Math.cos(o)
                                * Math.sqrt(k * k - l * l)
                                * Math.min(1.0, Math.abs(Math.cos(o)) * 1.6);
            }

            m[n * 3] = d + h[0] * q + i[0] * s;
            m[n * 3 + 1] = e + h[1] * q + i[1] * s;
            m[n * 3 + 2] = f + h[2] * q + i[2] * s;
        }

        carModel.tube(m, 0.018, 12, 16, 20);
        double[] be = new double[12];

        for (int bf = 0; bf < 4; bf++) {
            double p = (Math.PI / 2) + (bf - 1.5) * 0.045;
            double r = Math.cos(p) * k;
            double t = Math.sin(p) * k;
            be[bf * 3] = d + r;
            be[bf * 3 + 1] = e + i[1] * t;
            be[bf * 3 + 2] = f + i[2] * t;
        }

        carModel.tube(be, 0.0195, 12, 17, 20);
        double[] bg = new double[] {d + j[0] * 0.02, e + j[1] * 0.02, f + j[2] * 0.02};
        double[] bh = new double[12];

        for (int bi = 0; bi < 6; bi++) {
            double bl = bi * Math.PI / 3.0 + (Math.PI / 6);
            bh[bi * 2] = Math.cos(bl) * 0.065;
            bh[bi * 2 + 1] = Math.sin(bl) * 0.055;
        }

        carModel.slab(bg, h, i, bh, -0.03, 4, 20);

        for (int bj = 0; bj < 3; bj++) {
            double bm = bj == 0 ? 0.0 : (bj == 1 ? Math.PI : -Math.PI / 2);
            double bo = 0.055;
            double u = bj == 2 ? -l : k - 0.01;
            double v = Math.cos(bm) * bo;
            double w = Math.sin(bm) * bo;
            double x = Math.cos(bm) * u;
            double y = Math.sin(bm) * u;
            double z = -Math.sin(bm);
            double ba = Math.cos(bm);
            double bb = 0.022;
            double bc = 0.016;
            double[] bd =
                    new double[] {
                        v - z * bb,
                        w - ba * bb,
                        x - z * bc,
                        y - ba * bc,
                        x + z * bc,
                        y + ba * bc,
                        v + z * bb,
                        w + ba * bb
                    };
            carModel.slab(
                    new double[] {d + j[0] * 0.012, e + j[1] * 0.012, f + j[2] * 0.012},
                    h,
                    i,
                    bd,
                    -0.014,
                    7,
                    20);
        }

        for (int c = -1; c <= 1; c += 2) {
            double[] bn =
                    new double[] {d + c * 0.12 - j[0] * 0.035, e - j[1] * 0.035, f - j[2] * 0.035};
            carModel.slab(
                    bn,
                    h,
                    i,
                    new double[] {0.0, -0.02, c * 0.08, -0.03, c * 0.09, 0.05, 0.0, 0.04},
                    0.006,
                    7,
                    0);
        }

        double[] bk =
                new double[] {
                    d - j[0] * 0.03,
                    e - j[1] * 0.03,
                    f - j[2] * 0.03,
                    d - j[0] * 0.22,
                    e - j[1] * 0.22,
                    f - j[2] * 0.22
                };
        carModel.tube(bk, 0.035, 14, 24, 0);
    }
}
