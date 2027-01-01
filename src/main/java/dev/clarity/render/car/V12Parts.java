package dev.clarity.render.car;

final class V12Parts {
    private V12Parts() {}

    static void strip(
            CarModel carModel,
            int i,
            double d,
            double e,
            double f,
            double g,
            double h,
            double j,
            int k,
            boolean bl) {
        double l = f - d;
        double m = g - e;
        double n = Math.hypot(l, m);
        double o = -m / n * h / 2.0;
        double p = l / n * h / 2.0;
        carModel.patch(
                i,
                new double[] {d - o, e - p, f - o, g - p, f + o, g + p, d + o, e + p},
                j,
                k,
                bl,
                Math.min(0.006, h / 2.0));
    }

    static void build(CarModel carModel, CarSpecs.V12 v12) {
        double[] d =
                new double[] {
                    0.42, 2.56, 0.62, 2.535, 0.96, 2.29, 1.03, 2.12, 0.95, 2.09, 0.7, 2.3, 0.44,
                    2.46
                };
        carModel.patch(0, d, 0.004, 10, true, 0.008);
        strip(carModel, 0, 0.5, 2.505, 0.74, 2.37, 0.022, 0.008, 11, true);
        strip(carModel, 0, 0.74, 2.37, 0.98, 2.215, 0.018, 0.008, 11, true);
        strip(carModel, 0, 0.74, 2.37, 0.9, 2.15, 0.018, 0.008, 11, true);
        strip(carModel, 0, 0.62, 2.4, 0.5, 2.455, 0.012, 0.008, 18, true);
        double e = v12.zFront;
        carModel.patch(
                2,
                new double[] {0.3, 0.17, 0.8, 0.17, 0.8, 0.3, 0.6, 0.37, 0.34, 0.31},
                0.003,
                13,
                true,
                0.01);
        carModel.patch(
                2,
                new double[] {-0.24, 0.18, 0.24, 0.18, 0.2, 0.27, -0.2, 0.27},
                0.003,
                13,
                false,
                0.01);

        for (int b = -1; b <= 1; b += 2) {
            double[] f = new double[] {b * 0.52, 0.17, e + 0.004};
            carModel.slab(
                    f,
                    new double[] {b * 0.016, 0.0, 0.0},
                    new double[] {0.0, 1.0, 0.0},
                    new double[] {0.0, 0.0, 1.0, 0.0, 1.0, 0.19, 0.0, 0.19},
                    0.03,
                    0,
                    0);
        }

        carModel.box(0.0, 0.115, e - 0.03, 0.86, 0.012, 0.11, 0.0, 0.0, 0.0, 7, 0);
        carModel.patch(
                1,
                new double[] {-0.78, 0.47, -1.025, 0.47, -1.025, 0.94, -0.7, 0.94, -0.62, 0.8},
                0.002,
                13,
                true,
                0.008);
        carModel.patch(
                0,
                new double[] {0.8, -0.7, 0.97, -0.74, 0.99, -1.18, 0.84, -1.12},
                0.003,
                13,
                true,
                0.008);
        carModel.patch(
                1,
                new double[] {0.98, 0.16, -1.04, 0.16, -1.04, 0.27, 0.98, 0.27},
                0.002,
                7,
                true,
                0.01);
        carModel.patch(
                0,
                new double[] {
                    0.46, -0.74, 0.5, -1.4, 0.44, -2.3, -0.44, -2.3, -0.5, -1.4, -0.46, -0.74
                },
                0.003,
                13,
                false,
                0.01);
        carModel.patch(
                0,
                new double[] {0.025, -0.74, 0.025, -2.3, -0.025, -2.3, -0.025, -0.74},
                0.006,
                0,
                false,
                0.008);
        double m = v12.zRear;
        carModel.patch(
                3,
                new double[] {
                    0.98, 0.34, 0.98, 0.7, 0.62, 0.84, -0.62, 0.84, -0.98, 0.7, -0.98, 0.34
                },
                0.003,
                13,
                false,
                0.01);
        double[] g = new double[] {0.6, 0.72, 0.98, 0.72, 1.03, 0.8, 1.0, 0.88, 0.62, 0.88};
        carModel.patch(3, g, 0.004, 12, true, 0.006);
        strip(carModel, 3, 0.66, 0.8, 0.82, 0.8, 0.013, 0.007, 21, true);
        strip(carModel, 3, 0.82, 0.8, 0.98, 0.86, 0.011, 0.007, 21, true);
        strip(carModel, 3, 0.82, 0.8, 0.98, 0.745, 0.011, 0.007, 21, true);
        double h = 0.5;
        double[] i = new double[12];
        double[] j = new double[12];

        for (int k = 0; k < 6; k++) {
            double l = k * Math.PI / 3.0;
            i[k * 2] = Math.cos(l) * 0.15;
            i[k * 2 + 1] = Math.sin(l) * 0.12;
            j[k * 2] = Math.cos(l) * 0.125;
            j[k * 2 + 1] = Math.sin(l) * 0.098;
        }

        double[] p = new double[] {0.0, 1.0, 0.0};
        carModel.slab(
                new double[] {0.0, h, m + 0.005}, new double[] {-1.0, 0.0, 0.0}, p, i, 0.075, 9, 0);
        carModel.flat(new double[] {0.0, h, m - 0.0715}, new double[] {-1.0, 0.0, 0.0}, p, j, 1, 0);
        carModel.box(0.0, 0.2, m + 0.25, 0.95, 0.008, 0.28, -0.2, 0.0, 0.0, 7, 0);

        for (int n = -3; n <= 3; n++) {
            if (n != 0) {
                carModel.box(n * 0.26, 0.22, m + 0.24, 0.006, 0.07, 0.27, -0.2, 0.0, 0.0, 7, 0);
            }
        }

        double o = m + 0.32;
        double q = 1.24;
        carModel.box(0.0, q, o, 0.98, 0.016, 0.2, 0.07, 0.0, 0.0, 7, 0);
        carModel.box(0.0, q + 0.02, o - 0.17, 0.98, 0.008, 0.04, 0.45, 0.0, 0.0, 7, 0);

        for (int c = -1; c <= 1; c += 2) {
            carModel.box(c * 0.36, q - 0.13, o + 0.04, 0.018, 0.13, 0.1, -0.18, 0.0, 0.0, 7, 0);
            carModel.box(c * 0.99, q - 0.01, o + 0.0, 0.008, 0.07, 0.23, 0.0, 0.0, 0.0, 7, 0);
        }

        for (int r = -1; r <= 1; r += 2) {
            CarParts.mirror(carModel, r * 1.17, 0.99, 0.6, r, 0.12, 0.085, 0.17);
        }
    }
}
