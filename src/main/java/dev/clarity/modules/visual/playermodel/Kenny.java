package dev.clarity.modules.visual.playermodel;

import dev.clarity.modules.visual.PlayerModel;

public final class Kenny {
    private static final int ORANGE = -423139;
    private static final int ORANGE_RING = -2594292;
    private static final int BROWN = -9551068;
    private static final int SKIN = -405080;
    private static final int WHITE = -1;
    private static final int BLACK = -16119286;
    private static final double T = 0.024;
    public static final double HIP = 0.27;
    public static final double LEG_X = 0.1;
    public static final double ARM_X = 0.27;
    public static final double SHOULDER = 0.3;
    public static final double NECK = 0.4;
    public static final double HOOD_Y = 0.28;
    public static final double MITTEN = 0.3;
    public static final double ROLL = 0.28;
    private static final double LEAN = 0.4;
    public static final int TORSO = 0;
    public static final int HEAD = 1;
    public static final int ARM_R = 2;
    public static final int ARM_L = 3;
    public static final int LEG_R = 4;
    public static final int LEG_L = 5;
    public static final int PARTS = 6;
    private static final int M_TORSO = 0;
    private static final int M_HOOD = 1;
    private static final int M_FACE = 2;
    private static final int M_ARM = 3;
    private static final int M_LEG = 4;
    private static final int MESHES = 5;
    static final double FACE_MIN_Z = 0.3;
    static final double HOOD_LIFT = 0.28;
    private static Mesh[] meshes;
    private static final float[] OVER = new float[9];
    static final double[][] ANCHOR =
            new double[][] {
                {0.0, 0.47000000000000003, 0.0},
                null,
                {0.27, 0.47000000000000003, 0.0},
                {-0.27, 0.47000000000000003, 0.0},
                {0.1, 0.13, 0.0},
                {-0.1, 0.13, 0.0}
            };

    private Kenny() {}

    public static Mesh[] meshes() {
        Mesh[] meshs = meshes;
        if (meshs != null) {
            return meshs;
        }

        MeshBuilder meshBuilder = new MeshBuilder();
        meshBuilder.outlineColor(-16119286);
        meshs = new Mesh[5];
        meshBuilder.reset();
        double d = 0.19;
        double e = 0.24;
        double f = 0.21;
        meshBuilder.outlined(
                0.024, () -> meshBuilder.ellipsoid(0.0, d, 0.0, 0.27, e, f, 20, 12, -423139));
        byte b = 8;
        double[][] g = new double[b + 1][];

        for (int i = 0; i <= b; i++) {
            double h = d - 0.2 + 0.36 * i / b;
            double j = (h - d) / e;
            g[i] = new double[] {0.0, h, f * Math.sqrt(Math.max(0.0, 1.0 - j * j)) + 0.006};
        }

        meshBuilder.strip(g, 0.014, -16119286);
        meshs[0] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.translate(0.0, 0.28, 0.0);
        meshBuilder.outlined(
                0.024,
                () -> meshBuilder.ellipsoid(0.0, 0.0, 0.0, 0.38, 0.36, 0.36, 24, 14, -423139));
        meshs[1] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.translate(0.0, 0.28, 0.0);
        double k = -0.01;
        meshBuilder.outlined(
                0.016,
                () -> meshBuilder.ellipsoid(0.0, k, 0.27, 0.255, 0.175, 0.095, 18, 10, -2594292));
        meshBuilder.outlined(
                0.014,
                () -> meshBuilder.ellipsoid(0.0, k, 0.29, 0.185, 0.12, 0.09, 16, 10, -405080));

        for (int c = -1; c <= 1; c += 2) {
            double m = c * 0.088;
            meshBuilder.outlined(
                    0.01,
                    () -> meshBuilder.ellipsoid(m, k + 0.005, 0.31, 0.082, 0.088, 0.07, 12, 8, -1));
        }

        for (int l = -1; l <= 1; l += 2) {
            meshBuilder.sphere(l * 0.068, k + 0.005, 0.376, 0.02, 8, 5, -16119286);
        }

        meshs[2] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.outlined(
                0.024,
                () -> meshBuilder.ellipsoid(0.0, -0.13, 0.0, 0.075, 0.155, 0.075, 12, 8, -423139));
        meshBuilder.outlined(
                0.024, () -> meshBuilder.sphere(0.0, -0.3, 0.0, 0.085, 12, 8, -9551068));
        meshs[3] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.outlined(0.024, () -> meshBuilder.cylinder(-0.19, 0.02, 0.09, 12, -423139));
        meshBuilder.outlined(
                0.024,
                () -> meshBuilder.ellipsoid(0.0, -0.215, 0.04, 0.1, 0.055, 0.15, 12, 8, -9551068));
        meshs[4] = meshBuilder.build();
        meshes = meshs;
        return meshs;
    }

    public static void pose(
            double d, double e, double f, boolean bl, double g, double h, float[] i, double[][] j) {
        double k = Math.sin(d) * e * 0.7;
        double l = bl ? 0.4 : 0.0;
        double m = Math.sin(f * Math.PI);
        double[] n = j[0];
        Mat.setTranslation(n, 0.0, 0.27, 0.0);
        Mat.rotX(n, l);
        double[] o = j[1];
        Mat.setTranslation(o, 0.0, 0.27 + 0.4 * Math.cos(l), 0.4 * Math.sin(l));
        Mat.rotY(o, g);
        Mat.rotX(o, h);
        arm(n, j[2], 0.27, 0.28, -k - m * 1.6);
        arm(n, j[3], -0.27, -0.28, k);

        for (int p = 0; p < 2; p++) {
            if (PlayerModel.armOverride(i, p == 0, OVER)) {
                double[] q = j[p == 0 ? 2 : 3];

                for (int r = 0; r < 3; r++) {
                    for (int s = 0; s < 3; s++) {
                        q[r * 4 + s] = (r == 0 ? -1 : 1) * (s == 0 ? -1 : 1) * OVER[r * 3 + s];
                    }
                }
            }
        }

        Mat.setTranslation(j[4], 0.1, 0.27, 0.0);
        Mat.rotX(j[4], k);
        Mat.setTranslation(j[5], -0.1, 0.27, 0.0);
        Mat.rotX(j[5], -k);

        for (int t = 0; t < 2; t++) {
            if (PlayerModel.legOverride(i, t == 0, OVER)) {
                double[] u = j[t == 0 ? 4 : 5];

                for (int v = 0; v < 3; v++) {
                    for (int w = 0; w < 3; w++) {
                        u[v * 4 + w] = (v == 0 ? -1 : 1) * (w == 0 ? -1 : 1) * OVER[v * 3 + w];
                    }
                }
            }
        }
    }

    private static void arm(double[] d, double[] e, double f, double g, double h) {
        Mat.copy(d, e);
        Mat.translate(e, f, 0.3, 0.0);
        Mat.rotZ(e, g);
        Mat.rotX(e, h);
    }

    public static void hand(double[] d, double[] e) {
        e[0] = Mat.px(d, 0.0, -0.3, 0.0);
        e[1] = Mat.py(d, 0.0, -0.3, 0.0);
        e[2] = Mat.pz(d, 0.0, -0.3, 0.0);
        e[3] = d[0];
        e[4] = d[4];
        e[5] = d[8];
        e[6] = d[1];
        e[7] = d[5];
        e[8] = d[9];
        e[9] = d[2];
        e[10] = d[6];
        e[11] = d[10];
    }

    public static void at(double[] d, float[] f, double[] e) {
        e[0] = Mat.px(d, f[0], f[1], f[2]);
        e[1] = Mat.py(d, f[0], f[1], f[2]);
        e[2] = Mat.pz(d, f[0], f[1], f[2]);

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                e[3 + i * 3 + j] = d[j * 4 + i];
            }
        }
    }

    static Mesh mesh(int i) {
        Mesh[] meshs = meshes();

        return switch (i) {
            case 0 -> meshs[0];
            case 1 -> meshs[1];
            case 2, 3 -> meshs[3];
            default -> meshs[4];
        };
    }

    static Mesh face() {
        return meshes()[2];
    }
}
