package dev.clarity.render.car;

import java.util.ArrayList;

final class CarParts {
    private CarParts() {}

    static void all(CarModel carModel) {
        CarSpecs.Spec spec = carModel.s;
        wells(carModel, spec);
        floor(carModel, spec);
        shadow(carModel, spec);
        beams(carModel, spec);

        for (int i = 0; i < 4; i++) {
            boolean bl = i < 2;
            double d = i % 2 == 0 ? -1.0 : 1.0;
            double e = bl ? spec.trackF : spec.trackR;
            double f = spec.wheelR[bl ? 0 : 1];
            wheel(
                    carModel,
                    spec,
                    d * e,
                    f,
                    bl ? spec.axleF : spec.axleR,
                    d,
                    f,
                    spec.tireW[bl ? 0 : 1],
                    spec.rimR[bl ? 0 : 1],
                    i + 1);
        }

        spec.parts(carModel);
    }

    static void wells(CarModel carModel, CarSpecs.Spec spec) {
        for (int i = 0; i < 4; i++) {
            boolean bl = i < 2;
            double d = i % 2 == 0 ? -1.0 : 1.0;
            double e = bl ? spec.trackF : spec.trackR;
            double f = spec.wheelR[bl ? 0 : 1];
            double g = spec.tireW[bl ? 0 : 1];
            double h = bl ? spec.axleF : spec.axleR;
            double[] j = bl ? spec.archF : spec.archR;
            int k = j.length / 2;
            double[][] l = new double[k][2];

            for (int m = 0; m < k; m++) {
                double n = j[m * 2];
                double p = j[m * 2 + 1];
                double r = Math.hypot(n, p);
                double t = r > 1.0E-6 ? (r - 0.008) / r : 1.0;
                l[m][0] = n * t;
                l[m][1] = Math.max(p * t, -f + 0.13);
            }

            double bc = d * (e - g / 2.0 - 0.09);
            double o = d * (CarModel.curve(spec.kx[2], h) - spec.lip * 0.6);

            for (int q = 0; q < k - 1; q++) {
                double be = h + l[q][0];
                double bh = f + l[q][1];
                double u = h + l[q + 1][0];
                double v = f + l[q + 1][1];
                double w = u - be;
                double x = -(v - bh);
                int y = carModel.vert(bc, bh, be, 0.0, -w, -x, 8, 0, 0.0, 0.0);
                int z = carModel.vert(o, bh, be, 0.0, -w, -x, 8, 0, 0.0, 0.0);
                int ba = carModel.vert(o, v, u, 0.0, -w, -x, 8, 0, 0.0, 0.0);
                int bb = carModel.vert(bc, v, u, 0.0, -w, -x, 8, 0, 0.0, 0.0);
                carModel.quad(y, z, ba, bb);
            }

            int bd = carModel.vert(bc, f * 0.6, h, d, 0.0, 0.0, 8, 0, 0.0, 0.0);
            int bf = carModel.vcount();

            for (int s = 0; s < k; s++) {
                carModel.vert(bc, f + l[s][1], h + l[s][0], d, 0.0, 0.0, 8, 0, 0.0, 0.0);
            }

            for (int bg = 0; bg < k - 1; bg++) {
                carModel.tri(bd, bf + bg, bf + bg + 1);
            }
        }
    }

    static void floor(CarModel carModel, CarSpecs.Spec spec) {
        double d = CarModel.curve(spec.ky[0], 0.0) + 0.006;
        double e = CarModel.curve(spec.kx[0], 0.0) - spec.lip + 0.01;
        double f = spec.zRear + 0.12;
        double g = spec.zFront - 0.1;
        double[][] h =
                new double[][] {
                    {f, spec.axleR - 0.56, e},
                    {spec.axleR + 0.56, spec.axleF - 0.56, e},
                    {spec.axleF + 0.56, g, e * 0.9},
                    {spec.axleR - 0.56, spec.axleR + 0.56, spec.trackR - spec.tireW[1] / 2.0 - 0.1},
                    {spec.axleF - 0.56, spec.axleF + 0.56, spec.trackF - spec.tireW[0] / 2.0 - 0.1}
                };

        for (double[] i : h) {
            if (!(i[1] <= i[0])) {
                int j = carModel.vert(-i[2], d, i[0], 0.0, -1.0, 0.0, 8, 0, 0.0, 0.0);
                int k = carModel.vert(i[2], d, i[0], 0.0, -1.0, 0.0, 8, 0, 0.0, 0.0);
                int l = carModel.vert(i[2], d, i[1], 0.0, -1.0, 0.0, 8, 0, 0.0, 0.0);
                int m = carModel.vert(-i[2], d, i[1], 0.0, -1.0, 0.0, 8, 0, 0.0, 0.0);
                carModel.quad(j, k, l, m);
            }
        }
    }

    static void shadow(CarModel carModel, CarSpecs.Spec spec) {
        double d = CarModel.curve(spec.kx[2], spec.axleR) + 0.45;
        double e = spec.zRear - 0.45;
        double f = spec.zFront + 0.45;
        double g = 0.012;
        int i = carModel.vert(-d, g, e, 0.0, 1.0, 0.0, 15, 0, -d, e);
        int j = carModel.vert(d, g, e, 0.0, 1.0, 0.0, 15, 0, d, e);
        int k = carModel.vert(d, g, f, 0.0, 1.0, 0.0, 15, 0, d, f);
        int l = carModel.vert(-d, g, f, 0.0, 1.0, 0.0, 15, 0, -d, f);
        carModel.quad(i, l, k, j);
    }

    static void beams(CarModel carModel, CarSpecs.Spec spec) {
        double d = 0.016;
        double[][] e =
                new double[][] {
                    {spec.zFront - 0.2, spec.zFront + 7.0, 1.0},
                    {spec.zRear + 0.2, spec.zRear - 1.6, -1.0}
                };

        for (double[] f : e) {
            double g = 1.0;
            double h = f[2] > 0.0 ? 3.2 : 1.6;
            int i = carModel.vert(-g, d, f[0], 0.0, 1.0, 0.0, 25, 0, -g * f[2], 0.0);
            int j = carModel.vert(g, d, f[0], 0.0, 1.0, 0.0, 25, 0, g * f[2], 0.0);
            int k =
                    carModel.vert(
                            h,
                            d,
                            f[1],
                            0.0,
                            1.0,
                            0.0,
                            25,
                            0,
                            h * f[2],
                            Math.abs(f[1] - f[0]) * f[2]);
            int l =
                    carModel.vert(
                            -h,
                            d,
                            f[1],
                            0.0,
                            1.0,
                            0.0,
                            25,
                            0,
                            -h * f[2],
                            Math.abs(f[1] - f[0]) * f[2]);
            carModel.quad(i, j, k, l);
        }
    }

    static void mirror(
            CarModel carModel, double d, double e, double f, int i, double g, double h, double j) {
        byte b = 14;
        double[] k = new double[b * 2];

        for (int l = 0; l < b; l++) {
            double m = (-Math.PI / 2) + Math.PI * l / (b - 1);
            k[l * 2] = g * 0.45 + Math.cos(m) * g * 0.55;
            k[l * 2 + 1] = Math.sin(m) * h / 2.0;
        }

        double[] n = new double[] {i > 0 ? d : d + j, e, f};
        carModel.slab(n, new double[] {0.0, 0.0, 1.0}, new double[] {0.0, 1.0, 0.0}, k, j, 0, 0);
        carModel.box(
                d - i * j / 2.0,
                e,
                f - 0.003,
                j / 2.0 - 0.012,
                h / 2.0 - 0.012,
                0.002,
                0.0,
                0.0,
                0.0,
                9,
                0);
        carModel.box(
                d - i * (j + 0.05),
                e - h * 0.25,
                f + g * 0.45,
                0.06,
                0.012,
                0.022,
                0.0,
                0.0,
                i * 0.25,
                1,
                0);
    }

    static void wheel(
            CarModel carModel,
            CarSpecs.Spec spec,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            int k) {
        double l = i / 2.0;
        ArrayList<double[]> arrayList = new ArrayList<>();
        arrayList.add(new double[] {-l + 0.012, j + 0.004});
        arrayList.add(new double[] {-l - 0.004, j + 0.03});
        arrayList.add(new double[] {-l - 0.01, j + (h - j) * 0.5});
        arrayList.add(new double[] {-l - 0.006, h - 0.04});
        arrayList.add(new double[] {-l + 0.008, h - 0.012});
        arrayList.add(new double[] {-l + 0.03, h});
        double[] m = new double[] {-0.3, -0.1, 0.1, 0.3};

        for (double n : m) {
            double p = n * i;
            arrayList.add(new double[] {p - 0.009, h});
            arrayList.add(new double[] {p - 0.007, h - 0.009});
            arrayList.add(new double[] {p + 0.007, h - 0.009});
            arrayList.add(new double[] {p + 0.009, h});
        }

        arrayList.add(new double[] {l - 0.03, h});
        arrayList.add(new double[] {l - 0.008, h - 0.012});
        arrayList.add(new double[] {l + 0.006, h - 0.04});
        arrayList.add(new double[] {l + 0.01, j + (h - j) * 0.5});
        arrayList.add(new double[] {l + 0.004, j + 0.03});
        arrayList.add(new double[] {l - 0.012, j + 0.004});
        carModel.revolve(
                d, e, f, 0, g, arrayList.toArray(new double[0][]), 96, 2, k, 0.0, Math.PI * 2);
        double ba = l - 0.012;
        double[][] bb =
                new double[][] {
                    {ba - 0.004, j + 0.016},
                    {ba + 0.006, j + 0.01},
                    {ba + 0.006, j - 0.002},
                    {ba - 0.004, j - 0.008},
                    {ba - 0.03, j - 0.012},
                    {ba - i * 0.85, j - 0.012}
                };
        carModel.revolve(d, e, f, 0, g, bb, 96, spec.style == 0 ? 19 : 3, k, 0.0, Math.PI * 2);
        double[][] bc = new double[][] {{-l + 0.03, j - 0.012}, {-l + 0.03, 0.03}};
        carModel.revolve(d, e, f, 0, g, bc, 48, 8, k, 0.0, Math.PI * 2);
        double o = j * 0.86;
        double q = ba - 0.105;
        double[][] r =
                new double[][] {{q, o}, {q, j * 0.36}, {q + 0.03, j * 0.34}, {q + 0.03, 0.05}};
        carModel.revolve(d, e, f, 0, g, r, 64, 6, k, 0.0, Math.PI * 2);
        double[][] s =
                new double[][] {
                    {q - 0.035, o * 0.66},
                    {q - 0.035, o + 0.022},
                    {q + 0.045, o + 0.026},
                    {q + 0.05, o * 0.66},
                    {q - 0.035, o * 0.66}
                };
        double t = Math.toRadians(122.0);
        double u = Math.toRadians(172.0);
        carModel.revolve(d, e, f, 0, g, s, 14, 5, k + 10, t, u);

        for (double v : new double[] {t, u}) {
            double[] w =
                    new double[] {
                        d + g * (q - 0.035), e + Math.sin(v) * o * 0.66, f + Math.cos(v) * o * 0.66
                    };
            double[] x = new double[] {g * 0.085, 0.0, 0.0};
            double[] y =
                    new double[] {
                        0.0, Math.sin(v) * (o * 0.34 + 0.024), Math.cos(v) * (o * 0.34 + 0.024)
                    };
            double[] z = new double[] {0.0, 0.0, 1.0, 0.0, 1.0, 1.0, 0.0, 1.0};
            carModel.flat(w, x, y, z, 5, k + 10);
            carModel.flat(
                    w, y, x, new double[] {0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 1.0, 0.0}, 5, k + 10);
        }

        CarRims.rim(carModel, spec.style, d, e, f, g, ba, j, k);
    }
}
