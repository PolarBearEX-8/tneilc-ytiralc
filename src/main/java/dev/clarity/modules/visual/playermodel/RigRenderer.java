package dev.clarity.modules.visual.playermodel;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class RigRenderer {
    private static final double[] full = new double[12];
    private static final int[] order = new int[3];
    private static final double[] dist = new double[3];

    private RigRenderer() {}

    public static void draw(
            RigModel rigModel,
            VertexConsumer vertexConsumer,
            double[] d,
            double[] e,
            double[][] f,
            float g) {
        int i = d2(rigModel, d, 4) >= d2(rigModel, d, 5) ? 4 : 5;
        part(rigModel, vertexConsumer, d, e, f, i, g);
        part(rigModel, vertexConsumer, d, e, f, i == 4 ? 5 : 4, g);
        int[] j = order;
        double[] h = dist;
        j[0] = 0;
        j[1] = 2;
        j[2] = 3;

        for (int k = 0; k < 3; k++) {
            h[k] = d2(rigModel, d, j[k]);
        }

        for (int o = 1; o < 3; o++) {
            int l = j[o];
            double m = h[o];

            int n;
            for (n = o - 1; n >= 0 && h[n] < m; n--) {
                j[n + 1] = j[n];
                h[n + 1] = h[n];
            }

            j[n + 1] = l;
            h[n + 1] = m;
        }

        for (int p = 0; p < 3; p++) {
            part(rigModel, vertexConsumer, d, e, f, j[p], g);
        }

        part(rigModel, vertexConsumer, d, e, f, 1, g);
        if (faceVisible(rigModel, d, f[1])) {
            Mat.mul(d, f[1], full);
            Mat.mul(e, full, full);
            rigModel.face().emit(vertexConsumer, full, g);
        }
    }

    private static void part(
            RigModel rigModel,
            VertexConsumer vertexConsumer,
            double[] d,
            double[] e,
            double[][] f,
            int i,
            float g) {
        Mat.mul(d, f[i], full);
        Mat.mul(e, full, full);
        rigModel.mesh(i).emit(vertexConsumer, full, g);
    }

    private static double d2(RigModel rigModel, double[] d, int i) {
        double[] e = rigModel.anchor(i);
        double f = Mat.px(d, e[0], e[1], e[2]);
        double g = Mat.py(d, e[0], e[1], e[2]);
        double h = Mat.pz(d, e[0], e[1], e[2]);
        return f * f + g * g + h * h;
    }

    private static boolean faceVisible(RigModel rigModel, double[] d, double[] e) {
        Mat.mul(d, e, full);
        double f = full[0] * full[0] + full[4] * full[4] + full[8] * full[8];
        if (f < 1.0E-12) {
            return true;
        }

        double g = -(full[2] * full[3] + full[6] * full[7] + full[10] * full[11]) / f;
        return g >= rigModel.faceMinZ();
    }
}
