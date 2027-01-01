package dev.clarity.render.car;

final class GTParts {
    private GTParts() {}

    static double[] circle(double d, double e, double f, int i) {
        double[] g = new double[i * 2];

        for (int j = 0; j < i; j++) {
            double h = j * Math.PI * 2.0 / i;
            g[j * 2] = d + Math.cos(h) * f;
            g[j * 2 + 1] = e + Math.sin(h) * f;
        }

        return g;
    }

    static void pipe(CarModel carModel, double d, double e, double f, double g) {
        double[][] h =
                new double[][] {
                    {0.0, g}, {-0.07, g}, {-0.075, g - 0.006}, {-0.065, g - 0.012}, {0.0, g - 0.012}
                };
        carModel.revolve(d, e, f, 2, 1.0, h, 24, 9, 0, 0.0, Math.PI * 2);
        carModel.flat(
                new double[] {d, e, f - 0.04},
                new double[] {-1.0, 0.0, 0.0},
                new double[] {0.0, 1.0, 0.0},
                circle(0.0, 0.0, g - 0.01, 20),
                1,
                0);
    }

    static void build(CarModel carModel, CarSpecs.GT gT) {
        carModel.patch(
                0,
                new double[] {
                    0.4, 2.5, 0.66, 2.45, 0.88, 2.28, 0.95, 2.08, 0.84, 2.07, 0.6, 2.3, 0.4, 2.42
                },
                0.004,
                10,
                true,
                0.008);
        V12Parts.strip(carModel, 0, 0.44, 2.47, 0.9, 2.2, 0.018, 0.008, 11, true);

        for (double[] d : new double[][] {{0.58, 2.38}, {0.76, 2.27}}) {
            carModel.patch(0, circle(d[0], d[1], 0.042, 20), 0.007, 9, true, 0.006);
            carModel.patch(0, circle(d[0], d[1], 0.024, 16), 0.009, 1, true, 0.005);
        }

        double[] e =
                new double[] {
                    -0.38, 0.23, 0.38, 0.23, 0.46, 0.36, 0.4, 0.46, -0.4, 0.46, -0.46, 0.36
                };
        carModel.patch(
                2,
                new double[] {
                    -0.41, 0.21, 0.41, 0.21, 0.49, 0.36, 0.42, 0.49, -0.42, 0.49, -0.49, 0.36
                },
                0.002,
                9,
                false,
                0.008);
        carModel.patch(2, e, 0.004, 13, false, 0.008);
        carModel.patch(
                2,
                new double[] {0.56, 0.22, 0.74, 0.22, 0.72, 0.31, 0.58, 0.3},
                0.003,
                13,
                true,
                0.008);
        carModel.box(0.0, 0.165, gT.zFront - 0.04, 0.8, 0.01, 0.07, 0.0, 0.0, 0.0, 1, 0);
        carModel.patch(
                1,
                new double[] {1.14, 0.51, 0.94, 0.49, 0.94, 0.77, 1.09, 0.79},
                0.002,
                13,
                true,
                0.006);
        V12Parts.strip(carModel, 1, 1.12, 0.64, 0.95, 0.63, 0.012, 0.004, 9, true);
        V12Parts.strip(carModel, 1, -0.58, 0.9, -0.36, 0.905, 0.016, 0.003, 9, true);

        for (int b = -1; b <= 1; b += 2) {
            CarParts.mirror(carModel, b * 1.17, 1.03, 0.32, b, 0.13, 0.09, 0.17);
        }

        carModel.patch(
                3,
                new double[] {-0.84, 0.8, 0.84, 0.8, 0.86, 0.87, -0.86, 0.87},
                0.003,
                12,
                false,
                0.006);
        carModel.patch(
                3,
                new double[] {0.6, 0.76, 0.86, 0.76, 0.88, 0.89, 0.58, 0.89},
                0.004,
                12,
                true,
                0.006);
        V12Parts.strip(carModel, 3, -0.58, 0.835, 0.58, 0.835, 0.01, 0.006, 21, false);
        V12Parts.strip(carModel, 3, 0.62, 0.82, 0.85, 0.82, 0.018, 0.007, 21, true);
        carModel.patch(
                3,
                new double[] {-0.76, 0.27, 0.76, 0.27, 0.8, 0.37, -0.8, 0.37},
                0.003,
                1,
                false,
                0.008);

        for (int c = -1; c <= 1; c += 2) {
            pipe(carModel, c * 0.44, 0.32, gT.zRear + 0.03, 0.042);
            pipe(carModel, c * 0.56, 0.32, gT.zRear + 0.03, 0.042);
        }

        carModel.box(0.0, 0.2, gT.zRear + 0.22, 0.7, 0.008, 0.24, -0.18, 0.0, 0.0, 1, 0);
    }
}
