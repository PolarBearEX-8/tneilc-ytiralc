package dev.clarity.render.car;

final class MuscleParts {
    private MuscleParts() {}

    static void build(CarModel carModel, CarSpecs.Muscle muscle) {
        carModel.patch(
                2,
                new double[] {-0.94, 0.62, 0.94, 0.62, 0.96, 0.92, -0.96, 0.92},
                0.003,
                13,
                false,
                0.008);
        V12Parts.strip(carModel, 2, -0.94, 0.925, 0.94, 0.925, 0.012, 0.005, 9, false);

        for (double d : new double[] {0.58, 0.8}) {
            carModel.patch(2, GTParts.circle(d, 0.77, 0.08, 28), 0.006, 11, true, 0.005);
            carModel.patch(2, GTParts.circle(d, 0.77, 0.066, 28), 0.008, 10, true, 0.005);
            carModel.patch(2, GTParts.circle(d, 0.77, 0.026, 16), 0.01, 9, true, 0.004);
        }

        carModel.patch(
                2,
                new double[] {-0.7, 0.3, 0.7, 0.3, 0.74, 0.46, -0.74, 0.46},
                0.003,
                13,
                false,
                0.008);
        carModel.box(0.0, 0.215, muscle.zFront - 0.02, 0.86, 0.012, 0.06, 0.0, 0.0, 0.0, 1, 0);
        carModel.patch(
                0, new double[] {0.12, 1.3, 0.3, 1.3, 0.3, 1.7, 0.12, 1.7}, 0.003, 13, true, 0.008);

        for (double[] e : new double[][] {{0.46, 2.72}, {-1.02, -0.13}, {-2.82, -1.8}}) {
            carModel.patch(
                    0,
                    new double[] {0.06, e[0], 0.26, e[0], 0.26, e[1], 0.06, e[1]},
                    0.0025,
                    24,
                    true,
                    0.012);
        }

        V12Parts.strip(carModel, 1, -0.7, 0.98, -0.48, 0.98, 0.022, 0.003, 9, true);
        carModel.patch(
                1,
                new double[] {2.5, 0.6, 2.66, 0.6, 2.66, 0.66, 2.5, 0.66},
                0.003,
                18,
                true,
                0.006);
        carModel.patch(
                1,
                new double[] {-2.56, 0.66, -2.72, 0.66, -2.72, 0.72, -2.56, 0.72},
                0.003,
                12,
                true,
                0.006);

        for (int b = -1; b <= 1; b += 2) {
            CarParts.mirror(carModel, b * 1.18, 1.11, 0.22, b, 0.13, 0.1, 0.17);
        }

        carModel.patch(
                3,
                new double[] {-0.98, 0.84, 0.98, 0.84, 1.0, 1.0, -1.0, 1.0},
                0.003,
                12,
                false,
                0.006);

        for (int i = -6; i <= 6; i++) {
            V12Parts.strip(
                    carModel,
                    3,
                    i * 0.15 - 0.055,
                    0.92,
                    i * 0.15 + 0.055,
                    0.92,
                    0.05,
                    0.006,
                    21,
                    false);
        }

        carModel.box(0.0, 1.135, muscle.zRear + 0.06, 0.86, 0.012, 0.06, -0.25, 0.0, 0.0, 0, 0);
        carModel.patch(
                3,
                new double[] {-0.92, 0.28, 0.92, 0.28, 0.94, 0.42, -0.94, 0.42},
                0.003,
                1,
                false,
                0.008);

        for (int c = -1; c <= 1; c += 2) {
            GTParts.pipe(carModel, c * 0.7, 0.33, muscle.zRear + 0.03, 0.06);
        }
    }
}
