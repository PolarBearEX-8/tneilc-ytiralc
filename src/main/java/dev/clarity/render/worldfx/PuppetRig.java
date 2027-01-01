package dev.clarity.render.worldfx;

import dev.clarity.render.armor.ArmourSnap;

public final class PuppetRig {
    public static final double PX = 0.05859375;
    private static final double[][] PIVOT =
            new double[][] {
                {0.0, 0.0, 0.0},
                {0.0, 0.0, 0.0},
                {-5.0, 2.0, 0.0},
                {5.0, 2.0, 0.0},
                {-1.9, 12.0, 0.0},
                {1.9, 12.0, 0.0}
            };
    private static final double[][] CUBE =
            new double[][] {
                {0.0, -4.0, 0.0, 4.0, 4.0, 4.0},
                {0.0, 6.0, 0.0, 4.0, 6.0, 2.0},
                {-1.0, 4.0, 0.0, 2.0, 6.0, 2.0},
                {1.0, 4.0, 0.0, 2.0, 6.0, 2.0},
                {0.0, 6.0, 0.0, 2.0, 6.0, 2.0},
                {0.0, 6.0, 0.0, 2.0, 6.0, 2.0}
            };
    private static final double[][] CUBE_SLIM =
            new double[][] {
                {0.0, -4.0, 0.0, 4.0, 4.0, 4.0},
                {0.0, 6.0, 0.0, 4.0, 6.0, 2.0},
                {-0.5, 4.0, 0.0, 1.5, 6.0, 2.0},
                {0.5, 4.0, 0.0, 1.5, 6.0, 2.0},
                {0.0, 6.0, 0.0, 2.0, 6.0, 2.0},
                {0.0, 6.0, 0.0, 2.0, 6.0, 2.0}
            };
    public static final int[][] BASE =
            new int[][] {{0, 0}, {16, 16}, {40, 16}, {32, 48}, {0, 16}, {16, 48}};
    public static final int[][] OUTER =
            new int[][] {{32, 0}, {16, 32}, {40, 32}, {48, 48}, {0, 32}, {0, 48}};
    static final double[] HIP = new double[] {0.0, 12.0, 0.0};

    private PuppetRig() {}

    public static int[][] tex(boolean bl) {
        int[][] i =
                new int[][] {
                    {8, 8, 8},
                    {8, 12, 4},
                    {bl ? 3 : 4, 12, 4},
                    {bl ? 3 : 4, 12, 4},
                    {4, 12, 4},
                    {4, 12, 4}
                };
        int[][] j = new int[6][];

        for (int k = 0; k < 6; k++) {
            j[k] =
                    new int[] {
                        BASE[k][0], BASE[k][1], OUTER[k][0], OUTER[k][1], i[k][0], i[k][1], i[k][2]
                    };
        }

        return j;
    }

    static double[] partRot(double[] d) {
        double e = Math.cos(d[0]);
        double f = Math.sin(d[0]);
        double g = Math.cos(d[1]);
        double h = Math.sin(d[1]);
        double i = Math.cos(d[2]);
        double j = Math.sin(d[2]);
        double[] k = new double[] {1.0, 0.0, 0.0, 0.0, e, -f, 0.0, f, e};
        double[] l = new double[] {g, 0.0, h, 0.0, 1.0, 0.0, -h, 0.0, g};
        double[] m = new double[] {i, -j, 0.0, j, i, 0.0, 0.0, 0.0, 1.0};
        return mul(m, mul(l, k));
    }

    static double[] mul(double[] d, double[] e) {
        double[] f = new double[9];

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                f[i * 3 + j] = d[i * 3] * e[j] + d[i * 3 + 1] * e[3 + j] + d[i * 3 + 2] * e[6 + j];
            }
        }

        return f;
    }

    static double[] mv(double[] d, double[] e) {
        return new double[] {
            d[0] * e[0] + d[1] * e[1] + d[2] * e[2],
            d[3] * e[0] + d[4] * e[1] + d[5] * e[2],
            d[6] * e[0] + d[7] * e[1] + d[8] * e[2]
        };
    }

    static double[][] modelAxes(double d) {
        double e = -Math.sin(d);
        double f = Math.cos(d);
        return new double[][] {{f, 0.0, -e}, {0.0, -1.0, 0.0}, {-e, 0.0, -f}};
    }

    static double[] toWorld(double[] d, double[][] e, double f, double[] g) {
        return new double[] {
            d[0] + (e[0][0] * g[0] + e[1][0] * g[1] + e[2][0] * g[2]) * 0.05859375,
            d[1] + 1.40625 - f + (e[0][1] * g[0] + e[1][1] * g[1] + e[2][1] * g[2]) * 0.05859375,
            d[2] + (e[0][2] * g[0] + e[1][2] * g[1] + e[2][2] * g[2]) * 0.05859375
        };
    }

    static double[] dirWorld(double[][] d, double[] e) {
        return new double[] {
            d[0][0] * e[0] + d[1][0] * e[1] + d[2][0] * e[2],
            d[0][1] * e[0] + d[1][1] * e[1] + d[2][1] * e[2],
            d[0][2] * e[0] + d[1][2] * e[1] + d[2][2] * e[2]
        };
    }

    static double[] leanRot(PuppetRig.Pose pose) {
        return partRot(new double[] {pose.lean, 0.0, 0.0});
    }

    public static PuppetRig.Box[] boxes(double[] d, double e, PuppetRig.Pose pose, boolean bl) {
        double[][] f = modelAxes(e);
        double[][] g = bl ? CUBE_SLIM : CUBE;
        double[] h = leanRot(pose);
        PuppetRig.Box[] boxs = new PuppetRig.Box[6];

        for (int i = 0; i < 6; i++) {
            double[] j = partRot(pose.part(i));
            boolean bl1 = i < 4;
            double[] k = g[i];
            double[] l = mv(j, new double[] {k[0], k[1], k[2]});
            double[] m = new double[] {PIVOT[i][0] + l[0], PIVOT[i][1] + l[1], PIVOT[i][2] + l[2]};
            double[] n = j;
            if (bl1) {
                double[] o = new double[] {m[0] - HIP[0], m[1] - HIP[1], m[2] - HIP[2]};
                double[] p = mv(h, o);
                m = new double[] {HIP[0] + p[0], HIP[1] + p[1], HIP[2] + p[2]};
                n = mul(h, j);
            }

            double[] s = toWorld(d, f, pose.crouch, m);
            double[] t = dirWorld(f, new double[] {n[0], n[3], n[6]});
            double[] q = dirWorld(f, new double[] {n[1], n[4], n[7]});
            double[] r = dirWorld(f, new double[] {n[2], n[5], n[8]});
            boxs[i] =
                    new PuppetRig.Box(
                            s,
                            t,
                            q,
                            r,
                            new double[] {k[3] * 0.05859375, k[4] * 0.05859375, k[5] * 0.05859375});
        }

        return boxs;
    }

    public static double[][] fist(
            double[] d, double e, PuppetRig.Pose pose, boolean bl, boolean bl1) {
        PuppetRig.Box box = boxes(d, e, pose, bl1)[bl ? 2 : 3];
        double f = 0.234375;
        double[] g =
                new double[] {
                    box.c()[0] + box.ay()[0] * (f + 0.1171875),
                    box.c()[1] + box.ay()[1] * (f + 0.1171875),
                    box.c()[2] + box.ay()[2] * (f + 0.1171875)
                };
        return new double[][] {g, box.ay(), box.ax(), box.az()};
    }

    public static void emit(
            PuppetRig.Box[] boxs,
            int[][] i,
            double d,
            double e,
            double f,
            double g,
            boolean bl,
            GoreSim.Sink sink) {
        emit(boxs, i, d, e, f, g, bl, null, sink);
    }

    public static void emit(
            PuppetRig.Box[] boxs,
            int[][] i,
            double d,
            double e,
            double f,
            double g,
            boolean bl,
            ArmourSnap.Atlas atlas,
            GoreSim.Sink sink) {
        double h = atlas != null ? 128.0 : 64.0;

        for (int j = 0; j < 6; j++) {
            emitPart(boxs[j], j, i, d, e, f, g, bl, h, sink);
        }

        if (atlas != null) {
            for (ArmourSnap.Piece piece : ArmourSnap.pieces()) {
                if (atlas.has[piece.slot()]) {
                    int[] k = ArmourSnap.SLOT_ORIGIN[piece.slot()];
                    emitBox(
                            boxs[piece.part()],
                            piece.inflate() * 0.05859375,
                            k[0] + piece.u(),
                            k[1] + piece.v(),
                            piece.dx(),
                            piece.dy(),
                            piece.dz(),
                            piece.mirror(),
                            d,
                            e,
                            f,
                            (float) (-g),
                            bl,
                            h,
                            atlas.glint[piece.slot()] ? 16 : 0,
                            sink);
                }
            }
        }
    }

    public static void emitPart(
            PuppetRig.Box box,
            int i,
            int[][] j,
            double d,
            double e,
            double f,
            double g,
            boolean bl,
            GoreSim.Sink sink) {
        emitPart(box, i, j, d, e, f, g, bl, 64.0, sink);
    }

    public static void emitPart(
            PuppetRig.Box box,
            int i,
            int[][] j,
            double d,
            double e,
            double f,
            double g,
            boolean bl,
            double h,
            GoreSim.Sink sink) {
        for (int k = 0; k < 2; k++) {
            double l = k == 0 ? 0.0 : (i == 0 ? 0.5 : 0.25) * 0.05859375;
            int m = k == 0 ? j[i][0] : j[i][2];
            int n = k == 0 ? j[i][1] : j[i][3];
            emitBox(
                    box,
                    l,
                    m,
                    n,
                    j[i][4],
                    j[i][5],
                    j[i][6],
                    false,
                    d,
                    e,
                    f,
                    (float) (k == 0 ? g : -g),
                    bl,
                    h,
                    0,
                    sink);
        }
    }

    static void emitBox(
            PuppetRig.Box box,
            double d,
            int i,
            int j,
            int k,
            int l,
            int m,
            boolean bl,
            double e,
            double f,
            double g,
            float h,
            boolean bl1,
            double n,
            int o,
            GoreSim.Sink sink) {
        float[] p = new float[3];
        float[] q = new float[2];
        double[][] r = new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};

        for (int s = 0; s < 6; s++) {
            double[] t =
                    switch (s) {
                        case 0 -> neg(box.az());
                        case 1 -> box.az();
                        case 2 -> neg(box.ax());
                        case 3 -> box.ax();
                        case 4 -> neg(box.ay());
                        default -> box.ay();
                    };
            float u = (float) (t[0] * 0.5 + 0.5);
            float v = (float) (t[1] * 0.5 + 0.5);
            float w = (float) (t[2] * 0.5 + 0.5);
            double[][] x = new double[4][];
            double[][] y = new double[4][];

            for (int z = 0; z < 4; z++) {
                ArmourSnap.faceMap(s, (float) r[z][0], (float) r[z][1], i, j, k, l, m, bl, p, q);
                double ba = box.h()[0] + d;
                double bb = box.h()[1] + d;
                double bc = box.h()[2] + d;
                x[z] =
                        new double[] {
                            box.c()[0]
                                    + box.ax()[0] * ba * p[0]
                                    + box.ay()[0] * bb * p[1]
                                    + box.az()[0] * bc * p[2],
                            box.c()[1]
                                    + box.ax()[1] * ba * p[0]
                                    + box.ay()[1] * bb * p[1]
                                    + box.az()[1] * bc * p[2],
                            box.c()[2]
                                    + box.ax()[2] * ba * p[0]
                                    + box.ay()[2] * bb * p[1]
                                    + box.az()[2] * bc * p[2]
                        };
                y[z] = new double[] {q[0] / n, q[1] / n};
            }

            for (int bd : new int[] {0, 1, 2, 0, 2, 3}) {
                sink.v(
                        (float) (x[bd][0] - e),
                        (float) (x[bd][1] - f),
                        (float) (x[bd][2] - g),
                        (float) y[bd][0],
                        (float) y[bd][1],
                        u,
                        v,
                        w,
                        o,
                        bl1 ? 1.0F : 0.0F,
                        h);
            }
        }
    }

    static double[] neg(double[] d) {
        return new double[] {-d[0], -d[1], -d[2]};
    }

    public record Box(double[] c, double[] ax, double[] ay, double[] az, double[] h) {}

    public static final class Pose {
        public final double[] head = new double[3];
        public final double[] body = new double[3];
        public final double[] armR = new double[3];
        public final double[] armL = new double[3];
        public final double[] legR = new double[3];
        public final double[] legL = new double[3];
        public double lean;
        public double crouch;

        public double[] part(int i) {
            return switch (i) {
                case 0 -> this.head;
                case 1 -> this.body;
                case 2 -> this.armR;
                case 3 -> this.armL;
                case 4 -> this.legR;
                default -> this.legL;
            };
        }

        public PuppetRig.Pose set(PuppetRig.Pose pose1, double d, PuppetRig.Pose pose2) {
            for (int i = 0; i < 6; i++) {
                for (int j = 0; j < 3; j++) {
                    this.part(i)[j] = pose1.part(i)[j] + (pose2.part(i)[j] - pose1.part(i)[j]) * d;
                }
            }

            this.lean = pose1.lean + (pose2.lean - pose1.lean) * d;
            this.crouch = pose1.crouch + (pose2.crouch - pose1.crouch) * d;
            return this;
        }

        public PuppetRig.Pose copy() {
            return new PuppetRig.Pose().set(this, 0.0, this);
        }
    }
}
