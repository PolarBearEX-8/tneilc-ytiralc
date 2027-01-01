package dev.clarity.render.worldfx;

final class FxPrims {
    static TargetFx.Sink sink;
    static float[] R = new float[] {1.0F, 0.0F, 0.0F};
    static float[] U = new float[] {0.0F, 1.0F, 0.0F};
    static float cR = 1.0F;
    static float cG = 1.0F;
    static float cB = 1.0F;

    private FxPrims() {}

    static void begin(TargetFx.Sink var0, float[] var1, float[] var2) {
        sink = var0;
        R = var1;
        U = var2;
    }

    static void color(float[] var0) {
        cR = var0[0];
        cG = var0[1];
        cB = var0[2];
    }

    static void color(float var0, float var1, float var2) {
        cR = var0;
        cG = var1;
        cB = var2;
    }

    static void mixColor(float[] var0, float[] var1, float var2) {
        cR = var0[0] + (var1[0] - var0[0]) * var2;
        cG = var0[1] + (var1[1] - var0[1]) * var2;
        cB = var0[2] + (var1[2] - var0[2]) * var2;
    }

    static void whiten(float var0) {
        cR = cR + (1.0F - cR) * var0;
        cG = cG + (1.0F - cG) * var0;
        cB = cB + (1.0F - cB) * var0;
    }

    static void line(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            float var6,
            float var7,
            int var8,
            float var9) {
        float var10 = var3 - var0;
        float var11 = var4 - var1;
        float var12 = var5 - var2;
        float var13 = (var0 + var3) * 0.5F;
        float var14 = (var1 + var4) * 0.5F;
        float var15 = (var2 + var5) * 0.5F;
        float var16 = var11 * var15 - var12 * var14;
        float var17 = var12 * var13 - var10 * var15;
        float var18 = var10 * var14 - var11 * var13;
        float var19 = (float) Math.sqrt(var16 * var16 + var17 * var17 + var18 * var18);
        if (!(var19 < 1.0E-7F)) {
            float var20 = var6 * 0.5F / var19;
            var16 *= var20;
            var17 *= var20;
            var18 *= var20;
            tri(
                    var0 - var16,
                    var1 - var17,
                    var2 - var18,
                    0.0F,
                    -1.0F,
                    var3 - var16,
                    var4 - var17,
                    var5 - var18,
                    1.0F,
                    -1.0F,
                    var3 + var16,
                    var4 + var17,
                    var5 + var18,
                    1.0F,
                    1.0F,
                    var7,
                    var8,
                    var9);
            tri(
                    var0 - var16,
                    var1 - var17,
                    var2 - var18,
                    0.0F,
                    -1.0F,
                    var3 + var16,
                    var4 + var17,
                    var5 + var18,
                    1.0F,
                    1.0F,
                    var0 + var16,
                    var1 + var17,
                    var2 + var18,
                    0.0F,
                    1.0F,
                    var7,
                    var8,
                    var9);
        }
    }

    static void taper(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            float var6,
            float var7,
            float var8,
            float var9,
            float var10,
            int var11,
            float var12) {
        float var13 = var3 - var0;
        float var14 = var4 - var1;
        float var15 = var5 - var2;
        float var16 = (var0 + var3) * 0.5F;
        float var17 = (var1 + var4) * 0.5F;
        float var18 = (var2 + var5) * 0.5F;
        float var19 = var14 * var18 - var15 * var17;
        float var20 = var15 * var16 - var13 * var18;
        float var21 = var13 * var17 - var14 * var16;
        float var22 = (float) Math.sqrt(var19 * var19 + var20 * var20 + var21 * var21);
        if (!(var22 < 1.0E-7F)) {
            var19 /= var22;
            var20 /= var22;
            var21 /= var22;
            float var23 = var6 * 0.5F;
            float var24 = var7 * 0.5F;
            tri(
                    var0 - var19 * var23,
                    var1 - var20 * var23,
                    var2 - var21 * var23,
                    var8,
                    -1.0F,
                    var3 - var19 * var24,
                    var4 - var20 * var24,
                    var5 - var21 * var24,
                    var9,
                    -1.0F,
                    var3 + var19 * var24,
                    var4 + var20 * var24,
                    var5 + var21 * var24,
                    var9,
                    1.0F,
                    var10,
                    var11,
                    var12);
            tri(
                    var0 - var19 * var23,
                    var1 - var20 * var23,
                    var2 - var21 * var23,
                    var8,
                    -1.0F,
                    var3 + var19 * var24,
                    var4 + var20 * var24,
                    var5 + var21 * var24,
                    var9,
                    1.0F,
                    var0 + var19 * var23,
                    var1 + var20 * var23,
                    var2 + var21 * var23,
                    var8,
                    1.0F,
                    var10,
                    var11,
                    var12);
        }
    }

    static void bill(
            float var0, float var1, float var2, float var3, float var4, int var5, float var6) {
        plane(var0, var1, var2, R[0], R[1], R[2], U[0], U[1], U[2], var3, var3, var4, var5, var6);
    }

    static void billRot(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            int var6,
            float var7) {
        float var8 = (float) Math.cos(var4);
        float var9 = (float) Math.sin(var4);
        float var10 = R[0] * var8 + U[0] * var9;
        float var11 = R[1] * var8 + U[1] * var9;
        float var12 = R[2] * var8 + U[2] * var9;
        float var13 = -R[0] * var9 + U[0] * var8;
        float var14 = -R[1] * var9 + U[1] * var8;
        float var15 = -R[2] * var9 + U[2] * var8;
        plane(
                var0, var1, var2, var10, var11, var12, var13, var14, var15, var3, var3, var5, var6,
                var7);
    }

    static void plane(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            float var6,
            float var7,
            float var8,
            float var9,
            float var10,
            float var11,
            int var12,
            float var13) {
        float var14 = var3 * var9;
        float var15 = var4 * var9;
        float var16 = var5 * var9;
        float var17 = var6 * var10;
        float var18 = var7 * var10;
        float var19 = var8 * var10;
        tri(
                var0 - var14 - var17,
                var1 - var15 - var18,
                var2 - var16 - var19,
                -1.0F,
                -1.0F,
                var0 + var14 - var17,
                var1 + var15 - var18,
                var2 + var16 - var19,
                1.0F,
                -1.0F,
                var0 + var14 + var17,
                var1 + var15 + var18,
                var2 + var16 + var19,
                1.0F,
                1.0F,
                var11,
                var12,
                var13);
        tri(
                var0 - var14 - var17,
                var1 - var15 - var18,
                var2 - var16 - var19,
                -1.0F,
                -1.0F,
                var0 + var14 + var17,
                var1 + var15 + var18,
                var2 + var16 + var19,
                1.0F,
                1.0F,
                var0 - var14 + var17,
                var1 - var15 + var18,
                var2 - var16 + var19,
                -1.0F,
                1.0F,
                var11,
                var12,
                var13);
    }

    static void tri(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            float var6,
            float var7,
            float var8,
            float var9,
            float var10,
            float var11,
            float var12,
            float var13,
            float var14,
            float var15,
            int var16,
            float var17) {
        float var18 = Math.max(0.0F, Math.min(1.0F, var15));
        if (!(var18 <= 0.002F)) {
            sink.v(var0, var1, var2, var3, var4, cR, cG, cB, var18, var16, var17);
            sink.v(var5, var6, var7, var8, var9, cR, cG, cB, var18, var16, var17);
            sink.v(var10, var11, var12, var13, var14, cR, cG, cB, var18, var16, var17);
        }
    }

    static float smooth(float var0, float var1, float var2) {
        float var3 = Math.max(0.0F, Math.min(1.0F, (var2 - var0) / (var1 - var0)));
        return var3 * var3 * (3.0F - 2.0F * var3);
    }

    static float clamp01(float var0) {
        return var0 < 0.0F ? 0.0F : (var0 > 1.0F ? 1.0F : var0);
    }

    static float hash(float var0) {
        double var1 = Math.sin(var0 * 127.1 + 311.7) * 43758.5453;
        return (float) (var1 - Math.floor(var1));
    }

    static float fract(float var0) {
        return var0 - (float) Math.floor(var0);
    }
}
