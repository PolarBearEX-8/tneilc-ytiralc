package dev.clarity.modules.visual.cosmetics;

import java.util.ArrayDeque;
import java.util.function.Predicate;
import dev.clarity.modules.visual.cosmetics.Attach.Frame;

public class Builder {
    public final int c1;
    public final int c2;
    public final double time;
    public final boolean animate;
    public double lift;
    public double[] view;
    public Predicate<double[][]> quadFilter;
    protected final CosmeticSink sink;
    protected final double opacity;
    private Frame frame = Frame.identity();
    private double scale = 1.0;
    private boolean mirror = false;
    private double[] m = identity();
    private final ArrayDeque<double[]> stack = new ArrayDeque<>();

    public Builder(CosmeticSink var1, int var2, int var3, double var4, double var6, boolean var8) {
        this.sink = var1;
        this.c1 = var2 | 0xFF000000;
        this.c2 = var3 | 0xFF000000;
        this.opacity = var4;
        this.time = var6;
        this.animate = var8;
    }

    private static double[] identity() {
        return new double[] {1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0};
    }

    public void frame(Frame var1, double var2) {
        this.frame = var1;
        this.scale = var2;
        this.m = identity();
        this.stack.clear();
        this.mirror = false;
    }

    public double scale() {
        return this.scale;
    }

    public Builder mirrorU(boolean var1) {
        this.mirror = var1;
        return this;
    }

    public Builder push() {
        this.stack.push((double[]) this.m.clone());
        return this;
    }

    public Builder pop() {
        this.m = (double[]) this.stack.pop();
        return this;
    }

    public Builder translate(double var1, double var3, double var5) {
        this.m[9] = this.m[9] + (this.m[0] * var1 + this.m[1] * var3 + this.m[2] * var5);
        this.m[10] = this.m[10] + (this.m[3] * var1 + this.m[4] * var3 + this.m[5] * var5);
        this.m[11] = this.m[11] + (this.m[6] * var1 + this.m[7] * var3 + this.m[8] * var5);
        return this;
    }

    public Builder scaleLocal(double var1) {
        for (int var3 = 0; var3 < 9; var3++) {
            this.m[var3] = this.m[var3] * var1;
        }

        return this;
    }

    public Builder rotateY(double var1) {
        double var3 = Math.cos(var1);
        double var5 = Math.sin(var1);
        return this.rotate(var3, 0.0, var5, 0.0, 1.0, 0.0, -var5, 0.0, var3);
    }

    public Builder rotateX(double var1) {
        double var3 = Math.cos(var1);
        double var5 = Math.sin(var1);
        return this.rotate(1.0, 0.0, 0.0, 0.0, var3, -var5, 0.0, var5, var3);
    }

    public Builder rotateZ(double var1) {
        double var3 = Math.cos(var1);
        double var5 = Math.sin(var1);
        return this.rotate(var3, -var5, 0.0, var5, var3, 0.0, 0.0, 0.0, 1.0);
    }

    private Builder rotate(double... var1) {
        double[] var2 = new double[12];

        for (int var3 = 0; var3 < 3; var3++) {
            for (int var4 = 0; var4 < 3; var4++) {
                var2[var3 * 3 + var4] =
                        this.m[var3 * 3] * var1[var4]
                                + this.m[var3 * 3 + 1] * var1[3 + var4]
                                + this.m[var3 * 3 + 2] * var1[6 + var4];
            }
        }

        var2[9] = this.m[9];
        var2[10] = this.m[10];
        var2[11] = this.m[11];
        this.m = var2;
        return this;
    }

    public double[] viewLocal() {
        if (this.view != null && this.scale != 0.0) {
            double var1 = this.view[0] - this.frame.ox;
            double var3 = this.view[1] - this.frame.oy;
            double var5 = this.view[2] - this.frame.oz;
            double var7 = 1.0 / this.scale;
            double var9 =
                    (this.frame.rx * var1 + this.frame.ry * var3 + this.frame.rz * var5) * var7;
            double var11 =
                    (this.frame.ux * var1 + this.frame.uy * var3 + this.frame.uz * var5) * var7;
            double var13 =
                    (this.frame.fx * var1 + this.frame.fy * var3 + this.frame.fz * var5) * var7;
            if (this.mirror) {
                var9 = -var9;
            }

            var9 -= this.m[9];
            var11 -= this.m[10];
            var13 -= this.m[11];
            double var15 = this.m[0];
            double var17 = this.m[1];
            double var19 = this.m[2];
            double var21 = this.m[3];
            double var23 = this.m[4];
            double var25 = this.m[5];
            double var27 = this.m[6];
            double var29 = this.m[7];
            double var31 = this.m[8];
            double var33 =
                    var15 * (var23 * var31 - var25 * var29)
                            - var17 * (var21 * var31 - var25 * var27)
                            + var19 * (var21 * var29 - var23 * var27);
            if (Math.abs(var33) < 1.0E-12) {
                return null;
            }

            double var35 = 1.0 / var33;
            return new double[] {
                ((var23 * var31 - var25 * var29) * var9
                                + (var19 * var29 - var17 * var31) * var11
                                + (var17 * var25 - var19 * var23) * var13)
                        * var35,
                ((var25 * var27 - var21 * var31) * var9
                                + (var15 * var31 - var19 * var27) * var11
                                + (var19 * var21 - var15 * var25) * var13)
                        * var35,
                ((var21 * var29 - var23 * var27) * var9
                                + (var17 * var27 - var15 * var29) * var11
                                + (var15 * var23 - var17 * var21) * var13)
                        * var35
            };
        } else {
            return null;
        }
    }

    public double facing(double[] var1, double[] var2) {
        double[] var3 = this.viewLocal();
        if (var3 == null) {
            return 0.5;
        }

        double var4 = var3[0] - var1[0];
        double var6 = var3[1] - var1[1];
        double var8 = var3[2] - var1[2];
        double var10 = Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
        double var12 = Math.sqrt(var2[0] * var2[0] + var2[1] * var2[1] + var2[2] * var2[2]);
        return !(var10 < 1.0E-9) && !(var12 < 1.0E-9)
                ? Math.abs((var4 * var2[0] + var6 * var2[1] + var8 * var2[2]) / (var10 * var12))
                : 0.5;
    }

    public double[] map(double[] var1) {
        double var2 = this.m[0] * var1[0] + this.m[1] * var1[1] + this.m[2] * var1[2] + this.m[9];
        double var4 = this.m[3] * var1[0] + this.m[4] * var1[1] + this.m[5] * var1[2] + this.m[10];
        double var6 = this.m[6] * var1[0] + this.m[7] * var1[1] + this.m[8] * var1[2] + this.m[11];
        if (this.mirror) {
            var2 = -var2;
        }

        return this.frame.map(var2 * this.scale, var4 * this.scale, var6 * this.scale);
    }

    protected final int op(int var1) {
        return this.opacity >= 0.999 ? var1 : Col.alpha(var1, this.opacity);
    }

    public void quad(
            double[] var1,
            double[] var2,
            double[] var3,
            double[] var4,
            int var5,
            int var6,
            int var7,
            int var8) {
        double[] var9 = this.map(var1);
        double[] var10 = this.map(var2);
        double[] var11 = this.map(var3);
        double[] var12 = this.map(var4);
        if (this.quadFilter == null
                || this.quadFilter.test(new double[][] {var9, var10, var11, var12})) {
            this.sink.quad(
                    var9,
                    var10,
                    var11,
                    var12,
                    this.op(var5),
                    this.op(var6),
                    this.op(var7),
                    this.op(var8));
        }
    }

    public void quad(double[] var1, double[] var2, double[] var3, double[] var4, int var5) {
        this.quad(var1, var2, var3, var4, var5, var5, var5, var5);
    }

    public void tri(double[] var1, double[] var2, double[] var3, int var4, int var5, int var6) {
        this.quad(var1, var2, var3, var3, var4, var5, var6, var6);
    }

    public void tri(double[] var1, double[] var2, double[] var3, int var4) {
        this.tri(var1, var2, var3, var4, var4, var4);
    }

    public void bar(double[] var1, double[] var2, double var3, double var5, int var7, int var8) {
        double var9 = var2[0] - var1[0];
        double var11 = var2[1] - var1[1];
        double var13 = Math.sqrt(var9 * var9 + var11 * var11);
        if (!(var13 < 1.0E-9)) {
            double var15 = -var11 / var13;
            double var17 = var9 / var13;

            for (int var19 = -1; var19 <= 1; var19 += 2) {
                double var20 = this.lift + 0.005 * var19;
                this.quad(
                        Prim.P(
                                var1[0] + var15 * var3 * 0.5,
                                var1[1] + var17 * var3 * 0.5,
                                var1[2] + var20),
                        Prim.P(
                                var1[0] - var15 * var3 * 0.5,
                                var1[1] - var17 * var3 * 0.5,
                                var1[2] + var20),
                        Prim.P(
                                var2[0] - var15 * var5 * 0.5,
                                var2[1] - var17 * var5 * 0.5,
                                var2[2] + var20),
                        Prim.P(
                                var2[0] + var15 * var5 * 0.5,
                                var2[1] + var17 * var5 * 0.5,
                                var2[2] + var20),
                        var7,
                        var7,
                        var8,
                        var8);
            }
        }
    }
}
