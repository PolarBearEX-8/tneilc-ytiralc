package dev.clarity.modules.visual.playermodel;

public final class Jenny {
    private static final int DRESS = -6587414;
    private static final int DRESS_DARK = -8758325;
    private static final int COLLAR = -1;
    private static final int HAIR = -10864603;
    private static final int SKIN = -405080;
    private static final int BOW = -36957;
    private static final int BOW_KNOT = -1945978;
    private static final int BLUSH = -24912;
    private static final int SOCK = -723720;
    private static final int SHOE = -8769979;
    private static final int WHITE = -1;
    private static final int BLACK = -16119286;
    private static final int MOUTH = -5228465;
    private static final double T = 0.022;
    private static final double HIP = 0.27;
    private static final double LEG_X = 0.09;
    private static final double ARM_X = 0.19;
    private static final double SHOULDER = 0.31;
    private static final double NECK = 0.38;
    private static final double HEAD_Y = 0.3;
    private static final double LEAN = 0.35;
    private static final double HAND = 0.28;
    private static final double ROLL = 0.22;
    static final double FACE_MIN_Z = 0.22;
    private static final int M_TORSO = 0;
    private static final int M_HEAD = 1;
    private static final int M_FACE = 2;
    private static final int M_ARM = 3;
    private static final int M_LEG = 4;
    private static final int MESHES = 5;
    private static Mesh[] meshes;
    static final double[][] ANCHOR =
            new double[][] {
                {0.0, 0.42000000000000004, 0.0},
                null,
                {0.19, 0.47000000000000003, 0.0},
                {-0.19, 0.47000000000000003, 0.0},
                {0.09, 0.13, 0.0},
                {-0.09, 0.13, 0.0}
            };
    static final RigModel MODEL =
            new RigModel() {
                @Override
                public Mesh mesh(int i) {
                    return Jenny.mesh(i);
                }

                @Override
                public Mesh face() {
                    return Jenny.meshes()[2];
                }

                @Override
                public double[] anchor(int i) {
                    return Jenny.ANCHOR[i];
                }

                @Override
                public double faceMinZ() {
                    return 0.22;
                }

                @Override
                public void pose(
                        double d,
                        double e,
                        double f,
                        boolean bl,
                        double g,
                        double h,
                        double[][] i) {
                    Jenny.pose(d, e, f, bl, g, h, i);
                }

                @Override
                public double height() {
                    return 1.36;
                }

                @Override
                public double waveAngle() {
                    return 1.55;
                }
            };

    private Jenny() {}

    static Mesh[] meshes() {
        Mesh[] meshs = meshes;
        if (meshs != null) {
            return meshs;
        }

        MeshBuilder meshBuilder = new MeshBuilder();
        meshBuilder.outlineColor(-16119286);
        meshs = new Mesh[5];
        meshBuilder.reset();
        meshBuilder.outlined(
                0.022, () -> meshBuilder.frustum(-0.1, 0.27, 0.34, 0.135, 20, -6587414));
        meshBuilder.outlined(
                0.012,
                () -> meshBuilder.ellipsoid(0.0, -0.075, 0.0, 0.275, 0.03, 0.275, 20, 6, -8758325));
        meshBuilder.outlined(
                0.014, () -> meshBuilder.ellipsoid(0.0, 0.335, 0.01, 0.16, 0.045, 0.15, 16, 8, -1));
        meshBuilder.outlined(0.008, () -> meshBuilder.sphere(0.0, 0.3, 0.145, 0.032, 8, 6, -36957));
        meshs[0] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.translate(0.0, 0.3, 0.0);
        meshBuilder.outlined(
                0.022,
                () -> meshBuilder.ellipsoid(0.0, 0.0, -0.02, 0.33, 0.32, 0.31, 24, 14, -10864603));

        for (int b = -1; b <= 1; b += 2) {
            double d = b * 0.25;
            meshBuilder.outlined(
                    0.022,
                    () -> meshBuilder.ellipsoid(d, -0.12, 0.06, 0.1, 0.19, 0.15, 12, 8, -10864603));
        }

        bow(meshBuilder);
        meshs[1] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.translate(0.0, 0.3, 0.0);
        meshBuilder.outlined(
                0.014,
                () -> meshBuilder.ellipsoid(0.0, -0.06, 0.13, 0.215, 0.21, 0.18, 18, 12, -405080));
        meshBuilder.outlined(
                0.012,
                () -> meshBuilder.ellipsoid(0.0, 0.105, 0.16, 0.25, 0.085, 0.15, 18, 8, -10864603));

        for (int c = -1; c <= 1; c += 2) {
            double e = c * 0.09;
            meshBuilder.ellipsoid(e, -0.075, 0.29, 0.034, 0.048, 0.03, 10, 6, -16119286);
            meshBuilder.sphere(e - c * 0.01 + 0.004, -0.058, 0.318, 0.011, 6, 4, -1);
            meshBuilder.ellipsoid(c * 0.135, -0.14, 0.255, 0.045, 0.022, 0.025, 10, 4, -24912);
        }

        meshBuilder.ellipsoid(0.0, -0.18, 0.276, 0.028, 0.014, 0.02, 8, 4, -5228465);
        meshs[2] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.outlined(
                0.022,
                () -> meshBuilder.ellipsoid(0.0, -0.15, 0.0, 0.052, 0.13, 0.052, 10, 8, -405080));
        meshBuilder.outlined(
                0.022, () -> meshBuilder.sphere(0.0, -0.28, 0.0, 0.062, 10, 8, -405080));
        meshBuilder.outlined(
                0.022,
                () -> meshBuilder.ellipsoid(0.0, -0.035, 0.0, 0.088, 0.08, 0.088, 12, 8, -6587414));
        meshs[3] = meshBuilder.build();
        meshBuilder.reset();
        meshBuilder.outlined(0.022, () -> meshBuilder.cylinder(-0.19, 0.02, 0.06, 12, -723720));
        meshBuilder.outlined(
                0.022,
                () ->
                        meshBuilder.ellipsoid(
                                0.0, -0.215, 0.035, 0.082, 0.05, 0.13, 12, 8, -8769979));
        meshs[4] = meshBuilder.build();
        meshes = meshs;
        return meshs;
    }

    private static void bow(MeshBuilder meshBuilder) {
        for (int b = -1; b <= 1; b += 2) {
            meshBuilder.resetTransform();
            meshBuilder.translate(b * 0.115, 0.605, -0.04);
            meshBuilder.rotZ(-b * 0.35);
            meshBuilder.outlined(
                    0.014,
                    () -> meshBuilder.ellipsoid(0.0, 0.0, 0.0, 0.11, 0.07, 0.05, 12, 8, -36957));
        }

        meshBuilder.resetTransform();
        meshBuilder.outlined(
                0.012, () -> meshBuilder.sphere(0.0, 0.61, -0.03, 0.045, 10, 6, -1945978));
    }

    public static void pose(
            double d, double e, double f, boolean bl, double g, double h, double[][] i) {
        double j = Math.sin(d) * e * 0.6;
        double k = Math.abs(Math.sin(d)) * e * 0.025;
        double l = bl ? 0.35 : 0.0;
        double m = Math.sin(f * Math.PI);
        double[] n = i[0];
        Mat.setTranslation(n, 0.0, 0.27 + k, 0.0);
        Mat.rotX(n, l);
        Mat.rotZ(n, Math.sin(d) * e * 0.05);
        double[] o = i[1];
        Mat.setTranslation(o, 0.0, 0.27 + k + 0.38 * Math.cos(l), 0.38 * Math.sin(l));
        Mat.rotY(o, g);
        Mat.rotX(o, h);
        Mat.rotZ(o, Math.sin(d * 0.5) * e * 0.06);
        arm(n, i[2], 0.19, 0.22, -j * 0.8 - m * 1.6);
        arm(n, i[3], -0.19, -0.22, j * 0.8);
        Mat.setTranslation(i[4], 0.09, 0.27, 0.0);
        Mat.rotX(i[4], j);
        Mat.setTranslation(i[5], -0.09, 0.27, 0.0);
        Mat.rotX(i[5], -j);
    }

    private static void arm(double[] d, double[] e, double f, double g, double h) {
        Mat.copy(d, e);
        Mat.translate(e, f, 0.31, 0.0);
        Mat.rotZ(e, g);
        Mat.rotX(e, h);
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
}
