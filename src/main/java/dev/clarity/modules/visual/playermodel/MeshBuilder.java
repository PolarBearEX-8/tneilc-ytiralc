package dev.clarity.modules.visual.playermodel;

import java.util.Arrays;

final class MeshBuilder {
    private static final double TAU = Math.PI * 2;
    private double hull = 0.0;
    private int hullColor = -16119286;
    private final double[] m = Mat.identity();
    private float[] pos = new float[12288];
    private int[] col = new int[4096];
    private int n;
    private final double[] qp = new double[12];
    private final double[] qn = new double[12];
    private final int[] qc = new int[4];

    void reset() {
        this.n = 0;
        this.hull = 0.0;
        Mat.identity(this.m);
    }

    Mesh build() {
        Mesh var1 =
                this.n == 0
                        ? Mesh.EMPTY
                        : new Mesh(
                                Arrays.copyOf(this.pos, this.n * 3),
                                Arrays.copyOf(this.col, this.n));
        this.n = 0;
        return var1;
    }

    void outlineColor(int var1) {
        this.hullColor = var1;
    }

    void translate(double var1, double var3, double var5) {
        Mat.translate(this.m, var1, var3, var5);
    }

    void rotX(double var1) {
        Mat.rotX(this.m, var1);
    }

    void rotY(double var1) {
        Mat.rotY(this.m, var1);
    }

    void rotZ(double var1) {
        Mat.rotZ(this.m, var1);
    }

    void resetTransform() {
        Mat.identity(this.m);
    }

    void setTransform(double[] var1) {
        Mat.copy(var1, this.m);
    }

    void outlined(double var1, Runnable var3) {
        this.hull = var1;

        try {
            var3.run();
        } finally {
            this.hull = 0.0;
        }

        var3.run();
    }

    private void put(
            int var1,
            double var2,
            double var4,
            double var6,
            double var8,
            double var10,
            double var12,
            int var14) {
        int var15 = var1 * 3;
        this.qp[var15] = var2;
        this.qp[var15 + 1] = var4;
        this.qp[var15 + 2] = var6;
        this.qn[var15] = var8;
        this.qn[var15 + 1] = var10;
        this.qn[var15 + 2] = var12;
        this.qc[var1] = var14;
    }

    private void commit() {
        double var1 = this.qp[6] - this.qp[0];
        double var3 = this.qp[7] - this.qp[1];
        double var5 = this.qp[8] - this.qp[2];
        double var7 = this.qp[9] - this.qp[3];
        double var9 = this.qp[10] - this.qp[4];
        double var11 = this.qp[11] - this.qp[5];
        double var13 = var3 * var11 - var5 * var9;
        double var15 = var5 * var7 - var1 * var11;
        double var17 = var1 * var9 - var3 * var7;
        if (!(var13 * var13 + var15 * var15 + var17 * var17 < 1.0E-22)) {
            double var19 = this.qn[0] + this.qn[3] + this.qn[6] + this.qn[9];
            double var21 = this.qn[1] + this.qn[4] + this.qn[7] + this.qn[10];
            double var23 = this.qn[2] + this.qn[5] + this.qn[8] + this.qn[11];
            boolean var25 = var13 * var19 + var15 * var21 + var17 * var23 >= 0.0;
            boolean var26 = this.hull > 0.0;
            if (var25 == var26) {
                this.emit(0);
                this.emit(1);
                this.emit(2);
                this.emit(3);
            } else {
                this.emit(0);
                this.emit(3);
                this.emit(2);
                this.emit(1);
            }
        }
    }

    private void emit(int var1) {
        if (this.n == this.col.length) {
            this.pos = Arrays.copyOf(this.pos, this.n * 6);
            this.col = Arrays.copyOf(this.col, this.n * 2);
        }

        int var2 = var1 * 3;
        double var3 = this.qp[var2];
        double var5 = this.qp[var2 + 1];
        double var7 = this.qp[var2 + 2];
        this.pos[this.n * 3] = (float) Mat.px(this.m, var3, var5, var7);
        this.pos[this.n * 3 + 1] = (float) Mat.py(this.m, var3, var5, var7);
        this.pos[this.n * 3 + 2] = (float) Mat.pz(this.m, var3, var5, var7);
        this.col[this.n] = this.hull > 0.0 ? this.hullColor : this.qc[var1];
        this.n++;
    }

    void sphere(
            double var1, double var3, double var5, double var7, int var9, int var10, int var11) {
        this.ellipsoid(var1, var3, var5, var7, var7, var7, var9, var10, var11);
    }

    void ellipsoid(
            double var1,
            double var3,
            double var5,
            double var7,
            double var9,
            double var11,
            int var13,
            int var14,
            int var15) {
        double var16 = this.hull;
        var7 += var16;
        var9 += var16;
        var11 += var16;

        for (int var18 = 0; var18 < var14; var18++) {
            double var19 = (-Math.PI / 2) + Math.PI * var18 / var14;
            double var21 = (-Math.PI / 2) + Math.PI * (var18 + 1) / var14;
            double var23 = Math.cos(var19);
            double var25 = Math.sin(var19);
            double var27 = Math.cos(var21);
            double var29 = Math.sin(var21);

            for (int var31 = 0; var31 < var13; var31++) {
                double var32 = var31 * (Math.PI * 2) / var13;
                double var34 = (var31 + 1) * (Math.PI * 2) / var13;
                double var36 = Math.cos(var32);
                double var38 = Math.sin(var32);
                double var40 = Math.cos(var34);
                double var42 = Math.sin(var34);
                this.ePt(0, var1, var3, var5, var7, var9, var11, var23, var25, var36, var38, var15);
                this.ePt(1, var1, var3, var5, var7, var9, var11, var23, var25, var40, var42, var15);
                this.ePt(2, var1, var3, var5, var7, var9, var11, var27, var29, var40, var42, var15);
                this.ePt(3, var1, var3, var5, var7, var9, var11, var27, var29, var36, var38, var15);
                this.commit();
            }
        }
    }

    private void ePt(
            int var1,
            double var2,
            double var4,
            double var6,
            double var8,
            double var10,
            double var12,
            double var14,
            double var16,
            double var18,
            double var20,
            int var22) {
        double var23 = var14 * var18;
        double var25 = var16;
        double var27 = var14 * var20;
        this.put(
                var1,
                var2 + var8 * var23,
                var4 + var10 * var25,
                var6 + var12 * var27,
                var23 / var8,
                var25 / var10,
                var27 / var12,
                var22);
    }

    void cylinder(double var1, double var3, double var5, int var7, int var8) {
        double var9 = this.hull;
        var1 -= var9;
        var3 += var9;
        var5 += var9;

        for (int var11 = 0; var11 < var7; var11++) {
            double var12 = var11 * (Math.PI * 2) / var7;
            double var14 = (var11 + 1) * (Math.PI * 2) / var7;
            double var16 = Math.cos(var12);
            double var18 = Math.sin(var12);
            double var20 = Math.cos(var14);
            double var22 = Math.sin(var14);
            this.put(0, var5 * var16, var1, var5 * var18, var16, 0.0, var18, var8);
            this.put(1, var5 * var20, var1, var5 * var22, var20, 0.0, var22, var8);
            this.put(2, var5 * var20, var3, var5 * var22, var20, 0.0, var22, var8);
            this.put(3, var5 * var16, var3, var5 * var18, var16, 0.0, var18, var8);
            this.commit();
            this.put(0, 0.0, var1, 0.0, 0.0, -1.0, 0.0, var8);
            this.put(1, var5 * var20, var1, var5 * var22, 0.0, -1.0, 0.0, var8);
            this.put(2, var5 * var16, var1, var5 * var18, 0.0, -1.0, 0.0, var8);
            this.put(3, var5 * var16, var1, var5 * var18, 0.0, -1.0, 0.0, var8);
            this.commit();
            this.put(0, 0.0, var3, 0.0, 0.0, 1.0, 0.0, var8);
            this.put(1, var5 * var16, var3, var5 * var18, 0.0, 1.0, 0.0, var8);
            this.put(2, var5 * var20, var3, var5 * var22, 0.0, 1.0, 0.0, var8);
            this.put(3, var5 * var20, var3, var5 * var22, 0.0, 1.0, 0.0, var8);
            this.commit();
        }
    }

    void frustum(double var1, double var3, double var5, double var7, int var9, int var10) {
        double var11 = this.hull;
        var1 -= var11;
        var5 += var11;
        var3 += var11;
        var7 += var11;
        double var13 = (var3 - var7) / Math.max(1.0E-6, var5 - var1);

        for (int var15 = 0; var15 < var9; var15++) {
            double var16 = var15 * (Math.PI * 2) / var9;
            double var18 = (var15 + 1) * (Math.PI * 2) / var9;
            double var20 = Math.cos(var16);
            double var22 = Math.sin(var16);
            double var24 = Math.cos(var18);
            double var26 = Math.sin(var18);
            this.put(0, var3 * var20, var1, var3 * var22, var20, var13, var22, var10);
            this.put(1, var3 * var24, var1, var3 * var26, var24, var13, var26, var10);
            this.put(2, var7 * var24, var5, var7 * var26, var24, var13, var26, var10);
            this.put(3, var7 * var20, var5, var7 * var22, var20, var13, var22, var10);
            this.commit();
            this.put(0, 0.0, var1, 0.0, 0.0, -1.0, 0.0, var10);
            this.put(1, var3 * var24, var1, var3 * var26, 0.0, -1.0, 0.0, var10);
            this.put(2, var3 * var20, var1, var3 * var22, 0.0, -1.0, 0.0, var10);
            this.put(3, var3 * var20, var1, var3 * var22, 0.0, -1.0, 0.0, var10);
            this.commit();
            this.put(0, 0.0, var5, 0.0, 0.0, 1.0, 0.0, var10);
            this.put(1, var7 * var20, var5, var7 * var22, 0.0, 1.0, 0.0, var10);
            this.put(2, var7 * var24, var5, var7 * var26, 0.0, 1.0, 0.0, var10);
            this.put(3, var7 * var24, var5, var7 * var26, 0.0, 1.0, 0.0, var10);
            this.commit();
        }
    }

    void strip(double[][] var1, double var2, int var4) {
        for (int var5 = 0; var5 + 1 < var1.length; var5++) {
            double[] var6 = var1[var5];
            double[] var7 = var1[var5 + 1];
            this.put(0, var6[0] - var2 / 2.0, var6[1], var6[2], 0.0, 0.0, 1.0, var4);
            this.put(1, var6[0] + var2 / 2.0, var6[1], var6[2], 0.0, 0.0, 1.0, var4);
            this.put(2, var7[0] + var2 / 2.0, var7[1], var7[2], 0.0, 0.0, 1.0, var4);
            this.put(3, var7[0] - var2 / 2.0, var7[1], var7[2], 0.0, 0.0, 1.0, var4);
            this.commit();
        }
    }
}
