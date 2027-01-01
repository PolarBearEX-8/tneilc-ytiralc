package dev.clarity.modules.visual.playermodel;

public final class Mat {
    private static final double[] TMP = new double[12];

    private Mat() {}

    public static double[] identity() {
        return new double[] {1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0};
    }

    public static void identity(double[] d) {
        d[0] = 1.0;
        d[1] = 0.0;
        d[2] = 0.0;
        d[3] = 0.0;
        d[4] = 0.0;
        d[5] = 1.0;
        d[6] = 0.0;
        d[7] = 0.0;
        d[8] = 0.0;
        d[9] = 0.0;
        d[10] = 1.0;
        d[11] = 0.0;
    }

    public static void copy(double[] d, double[] e) {
        System.arraycopy(d, 0, e, 0, 12);
    }

    public static void mul(double[] d, double[] e, double[] f) {
        double[] g = TMP;

        for (int i = 0; i < 3; i++) {
            int j = i * 4;
            double h = d[j];
            double k = d[j + 1];
            double l = d[j + 2];
            g[j] = h * e[0] + k * e[4] + l * e[8];
            g[j + 1] = h * e[1] + k * e[5] + l * e[9];
            g[j + 2] = h * e[2] + k * e[6] + l * e[10];
            g[j + 3] = h * e[3] + k * e[7] + l * e[11] + d[j + 3];
        }

        System.arraycopy(g, 0, f, 0, 12);
    }

    public static void translate(double[] d, double e, double f, double g) {
        d[3] += d[0] * e + d[1] * f + d[2] * g;
        d[7] += d[4] * e + d[5] * f + d[6] * g;
        d[11] += d[8] * e + d[9] * f + d[10] * g;
    }

    public static void scale(double[] d, double e) {
        d[0] *= e;
        d[1] *= e;
        d[2] *= e;
        d[4] *= e;
        d[5] *= e;
        d[6] *= e;
        d[8] *= e;
        d[9] *= e;
        d[10] *= e;
    }

    public static void rotX(double[] d, double e) {
        if (e != 0.0) {
            double f = Math.cos(e);
            double g = Math.sin(e);

            for (int b = 0; b < 12; b += 4) {
                double h = d[b + 1];
                double i = d[b + 2];
                d[b + 1] = h * f + i * g;
                d[b + 2] = -h * g + i * f;
            }
        }
    }

    public static void rotY(double[] d, double e) {
        if (e != 0.0) {
            double f = Math.cos(e);
            double g = Math.sin(e);

            for (int b = 0; b < 12; b += 4) {
                double h = d[b];
                double i = d[b + 2];
                d[b] = h * f - i * g;
                d[b + 2] = h * g + i * f;
            }
        }
    }

    public static void rotZ(double[] d, double e) {
        if (e != 0.0) {
            double f = Math.cos(e);
            double g = Math.sin(e);

            for (int b = 0; b < 12; b += 4) {
                double h = d[b];
                double i = d[b + 1];
                d[b] = h * f + i * g;
                d[b + 1] = -h * g + i * f;
            }
        }
    }

    public static void setTranslation(double[] d, double e, double f, double g) {
        identity(d);
        d[3] = e;
        d[7] = f;
        d[11] = g;
    }

    public static double px(double[] d, double e, double f, double g) {
        return d[0] * e + d[1] * f + d[2] * g + d[3];
    }

    public static double py(double[] d, double e, double f, double g) {
        return d[4] * e + d[5] * f + d[6] * g + d[7];
    }

    public static double pz(double[] d, double e, double f, double g) {
        return d[8] * e + d[9] * f + d[10] * g + d[11];
    }
}
