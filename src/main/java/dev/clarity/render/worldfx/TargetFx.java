package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public final class TargetFx {
    public static final String[] STYLES = new String[] {"Overcharge Cage", "Ash Helix", "Event Horizon", "Spirit Chains"};
    public static final int[] BODY = new int[] {0, 1, 5, 7};
    public static final float[] HANDOFF = new float[] {1.05F, 1.9F, 1.5F, 1.9F};
    static final int P_LINE = 0;
    static final int P_SPARK = 1;
    static final int P_DISK = 4;
    static final int P_FLASH = 8;
    static final int P_LINK = 11;
    static final int P_HOLE = 12;
    private static TargetFx.Sink sink;
    private static float[] R;
    private static float[] U;
    private static float cR;
    private static float cG;
    private static float cB;
    private static float hR = 1.0F;
    private static float hG = 0.1F;
    private static float hB = 0.1F;
    private static final float[][] ICO;
    private static final int[][] ICO_E;

    private TargetFx() {}

    public static int style(String var0) {
        if (var0 != null) {
            for (int var1 = 0; var1 < STYLES.length; var1++) {
                if (STYLES[var1].equalsIgnoreCase(var0)) {
                    return var1;
                }
            }
        }

        return -1;
    }

    public static void build(
            TargetFx.Sink var0,
            int var1,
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
            float[] var12,
            float[] var13,
            float[] var14,
            float[] var15,
            float var16,
            float[] var17) {
        sink = var0;
        R = var14;
        U = var15;
        if (var17 != null) {
            hR = var17[0];
            hG = var17[1];
            hB = var17[2];
        }

        float var18 = var10 < 0.0F ? 1.0F : 0.0F;
        float var19 = Math.max(0.0F, var10);
        float var20 =
                var9
                        * var16
                        * (var10 < 0.0F
                                ? 1.0F
                                : 1.0F - smooth(HANDOFF[var1] * 0.78F, HANDOFF[var1], var19));
        if (!(var20 <= 0.001F)) {
            float var21 = var3 + var6 * 0.5F;
            switch (var1) {
                case 0:
                    cage(
                            var2, var21, var4, var5, var6, var7, var8, var19, var18, var20, var11,
                            var12, var13);
                    break;
                case 1:
                    helix(
                            var2, var3, var4, var5, var6, var7, var8, var19, var18, var20, var11,
                            var12, var13);
                    break;
                case 2:
                    horizon(
                            var2, var21, var4, var5, var6, var7, var8, var19, var18, var20, var11,
                            var12, var13);
                    break;
                case 3:
                    chains(
                            var2, var3, var4, var5, var6, var7, var8, var19, var18, var20, var11,
                            var12, var13);
            }
        }
    }

    private static void cage(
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
            float[] var11,
            float[] var12) {
        float var13 = smooth(0.0F, 0.92F, var7);
        float var14 = 1.0F - 0.74F * var13 * var13;
        float var15 = (var3 * 0.5F + 0.45F) * var5 * var14;
        float var16 = (var4 * 0.55F + 0.28F) * var5 * var14;
        float var17 = var6 * 0.55F + var7 * var7 * 7.0F;
        float var18 = (float) Math.sin(var6 * 0.37F) * 0.28F;
        float var19 = 0.0F;
        float var20 = 0.0F;
        if (var7 > 0.0F) {
            float var21 = 0.06F * var13;
            var19 = (float) Math.sin(var7 * 61.0F) * var21;
            var20 = (float) Math.sin(var7 * 47.0F + 1.3) * var21 * 0.7F;
        }

        float var34 = (float) Math.cos(var17);
        float var22 = (float) Math.sin(var17);
        float var23 = (float) Math.cos(var18);
        float var24 = (float) Math.sin(var18);
        float[][] var25 = new float[12][3];

        for (int var26 = 0; var26 < 12; var26++) {
            float var27 = ICO[var26][0];
            float var28 = ICO[var26][1];
            float var29 = ICO[var26][2];
            float var30 = var27 * var34 - var29 * var22;
            float var31 = var27 * var22 + var29 * var34;
            float var32 = var28 * var23 - var31 * var24;
            float var33 = var28 * var24 + var31 * var23;
            var25[var26][0] = var0 + var30 * var15 + R[0] * var19 + U[0] * var20;
            var25[var26][1] = var1 + var32 * var16 + R[1] * var19 + U[1] * var20;
            var25[var26][2] = var2 + var33 * var15 + R[2] * var19 + U[2] * var20;
        }

        float var35 = var13;
        float var36 = (0.032F + 0.035F * var35) * var5;

        for (int var37 = 0; var37 < ICO_E.length; var37++) {
            int var40 = ICO_E[var37][0];
            int var43 = ICO_E[var37][1];
            mixCol(var11, var12, var37 % 5 / 4.0F, var10, var35);
            float var45 = 0.75F + 0.25F * (float) Math.sin(var6 * 3.1F + var37 * 1.7F);
            line(var25[var40], var25[var43], var36, var9 * var45, 0, var35);
        }

        for (int var38 = 0; var38 < 12; var38++) {
            mixCol(var12, var11, 0.3F, var10, var35);
            bill(
                    var25[var38][0],
                    var25[var38][1],
                    var25[var38][2],
                    (0.09F + 0.08F * var35) * var5,
                    var9,
                    1,
                    var35);
        }

        int var39 = var7 > 0.0F ? 6 : 2;

        for (int var41 = 0; var41 < var39; var41++) {
            float var44 = (float) Math.floor(var6 * 9.0F + var41 * 3.7F);
            if (!(hash(var44 * 1.3F + var41) > (var7 > 0.0F ? 0.85F : 0.45F))) {
                int[] var46 =
                        ICO_E[(int) (hash(var44 + var41 * 7.1F) * ICO_E.length) % ICO_E.length];
                zigzag(
                        var25[var46[0]],
                        var25[var46[1]],
                        0.07F * var5 * var14,
                        var44 + var41,
                        var36 * 0.7F,
                        var9,
                        var12,
                        var10,
                        var35);
            }
        }

        if (var7 > 0.82F) {
            float var42 = smooth(0.82F, 0.95F, var7) * (1.0F - smooth(0.95F, 1.05F, var7));
            mixCol(var11, var12, 0.5F, 0.0F, 1.0F);
            bill(var0, var1, var2, Math.max(var4, var3 * 2.0F) * 0.9F * var5, var42, 8, 1.0F);
        }
    }

    private static void zigzag(
            float[] var0,
            float[] var1,
            float var2,
            float var3,
            float var4,
            float var5,
            float[] var6,
            float var7,
            float var8) {
        byte var9 = 6;
        float[] var10 = (float[]) var0.clone();

        for (int var11 = 1; var11 <= var9; var11++) {
            float var12 = (float) var11 / var9;
            float var13 = var11 == var9 ? 0.0F : (hash(var3 * 3.1F + var11) - 0.5F) * 2.0F * var2;
            float var14 =
                    var11 == var9 ? 0.0F : (hash(var3 * 5.7F + var11 * 1.3F) - 0.5F) * 2.0F * var2;
            float[] var15 =
                    new float[] {
                        var0[0] + (var1[0] - var0[0]) * var12 + R[0] * var13 + U[0] * var14,
                        var0[1] + (var1[1] - var0[1]) * var12 + R[1] * var13 + U[1] * var14,
                        var0[2] + (var1[2] - var0[2]) * var12 + R[2] * var13 + U[2] * var14
                    };
            mixCol(var6, var6, 0.0F, var7, Math.max(var8, 0.6F));
            line(var10, var15, var4, var5, 0, 1.0F);
            var10 = var15;
        }
    }

    private static void helix(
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
            float[] var11,
            float[] var12) {
        byte var13 = 26;
        float var14 = smooth(0.0F, 0.6F, var7);
        float var15 = (var3 * 0.5F + 0.38F) * var5 * (1.0F - 0.45F * var14);
        float var16 = var6 * 1.3F + var7 * var7 * 4.0F;

        for (int var17 = 0; var17 < 2; var17++) {
            float[] var18 = null;

            for (int var19 = 0; var19 < var13; var19++) {
                float var20 = (float) var19 / (var13 - 1);
                float var21 = var20 * 7.0F + var16 + var17 * (float) Math.PI;
                float var22 = var1 + var20 * var4 * 1.05F * var5;
                float var23 = var0 + (float) Math.cos(var21) * var15;
                float var24 = var2 + (float) Math.sin(var21) * var15;
                float var25 = smooth(0.55F + var20 * 0.3F, 1.5F + var20 * 0.3F, var7);
                if (var25 > 0.0F) {
                    float var26 = hash(var19 * 1.7F + var17 * 13.0F);
                    var23 +=
                            (float) Math.cos(var21 + 1.2F) * var25 * (0.6F + var26)
                                    + var25 * var25 * 0.5F;
                    var24 += (float) Math.sin(var21 + 1.2F) * var25 * (0.6F + var26);
                    var22 += var25 * (0.4F + var26 * 0.8F);
                }

                float[] var28 = new float[] {var23, var22, var24};
                float var27 = 0.6F + 0.4F * (float) Math.sin(var6 * 7.0F + var19 * 2.3F + var17);
                if (var18 != null && var25 < 0.3F) {
                    mixCol(var11, var12, var20, var10, var14 * 0.6F);
                    line(var18, var28, 0.018F * var5, var9 * (1.0F - var25 * 3.0F) * 0.8F, 0, 0.2F);
                }

                mixCol(var11, var12, 1.0F - var20, var10, var14 * 0.5F);
                bill(
                        var23,
                        var22,
                        var24,
                        (0.055F + 0.025F * var27) * var5 * (1.0F - var25 * 0.6F),
                        var9 * var27 * (1.0F - var25),
                        1,
                        0.4F);
                var18 = var28;
            }
        }
    }

    private static void horizon(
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
            float[] var11,
            float[] var12) {
        float var13 = smooth(0.0F, 1.42F, var7);
        float var14 = (var3 * 0.9F + 0.72F) * var5 * (1.0F - 0.88F * var13 * var13);
        float var15 = (float) Math.sqrt(var0 * var0 + var1 * var1 + var2 * var2);
        float var16 = -var0 / Math.max(0.001F, var15);
        float var17 = -var1 / Math.max(0.001F, var15);
        float var18 = -var2 / Math.max(0.001F, var15);
        float var19 = 0.08F * (float) Math.sin(var6 * 0.5F);
        float var20 = var16 * 0.5F + var19;
        float var21 = 1.0F + var17 * 0.5F;
        float var22 = var18 * 0.5F;
        float var23 = (float) Math.sqrt(var20 * var20 + var21 * var21 + var22 * var22);
        var20 /= var23;
        var21 /= var23;
        var22 /= var23;
        float var24 = (float) Math.cos(var6 * 0.2F);
        float var25 = (float) Math.sin(var6 * 0.2F);
        float var26 = var24 * var20 + var25 * var22;
        float var27 = var24 - var20 * var26;
        float var28 = -var21 * var26;
        float var29 = var25 - var22 * var26;
        float var30 = (float) Math.sqrt(var27 * var27 + var28 * var28 + var29 * var29);
        var27 /= var30;
        var28 /= var30;
        var29 /= var30;
        float var31 = var21 * var29 - var22 * var28;
        float var32 = var22 * var27 - var20 * var29;
        float var33 = var20 * var28 - var21 * var27;
        float var34 = var27;
        float var35 = var29;
        float var36 = var28;
        mixCol(var11, var12, 0.0F, var10, var13 * 0.5F);
        plane(
                var0,
                var1,
                var2,
                var34,
                var36,
                var35,
                var31,
                var32,
                var33,
                var14,
                var14,
                var9 * (1.0F + var13 * 0.8F),
                4,
                var13);
        mixCol(var11, var12, 0.3F, var10, var13 * 0.5F);
        bill(
                var0,
                var1,
                var2,
                (0.32F + 0.1F * var13) * var5 * (1.0F - 0.6F * var13 * var13),
                var9,
                12,
                0.0F);

        for (int var37 = 0; var37 < 9; var37++) {
            float var38 = 1.6F + hash(var37) * 1.4F;
            float var39 = var6 * var38 * (1.0F + var13 * 4.0F) + hash(var37 * 3.3F) * 6.283F;
            float var40 = var14 * (0.55F + 0.45F * hash(var37 * 1.9F)) * (1.0F - var13 * 0.5F);
            float var41 = (float) Math.cos(var39) * var40;
            float var42 = (float) Math.sin(var39) * var40;
            mixCol(var12, var11, 0.2F, var10, var13);
            bill(
                    var0 + var34 * var41 + var31 * var42,
                    var1 + var36 * var41 + var32 * var42,
                    var2 + var35 * var41 + var33 * var42,
                    0.06F * var5,
                    var9,
                    1,
                    0.5F);
        }
    }

    private static void chains(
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
            float[] var11,
            float[] var12) {
        float var13 = smooth(0.05F, 0.5F, var7);
        float var14 = 1.7F * smooth(0.25F, 3.1F, var7) * Math.max(0.6F, var4 / 1.8F) * var5;

        for (int var15 = 0; var15 < 2; var15++) {
            byte var16 = 16;
            float var17 = (var3 * 0.5F + 0.4F + var15 * 0.08F) * var5;
            float var18 = var1 + (var15 == 0 ? 0.36F : 0.74F) * var4 * var5;
            float var19 = var6 * (var15 == 0 ? 0.7F : -0.55F);

            for (int var20 = 0; var20 < var16; var20++) {
                float var21 = (float) (var20 * Math.PI * 2.0 / var16) + var19;
                float var22 = hash(var20 * 1.3F + var15 * 5.0F);
                float var23 = var13 * (0.35F + 0.6F * var22) * var5;
                float var24 = (float) Math.cos(var21);
                float var25 = (float) Math.sin(var21);
                float var26 = var0 + var24 * (var17 + var23);
                float var27 = var2 + var25 * (var17 + var23);
                float var28 =
                        var18
                                + var14 * (0.6F + 0.6F * var22)
                                + (float) Math.sin(var6 * 1.7F + var20) * 0.03F;
                float var29 = -var25;
                float var30 = var24;
                boolean var31 = (var20 & 1) == 1;
                float var32 = (float) (Math.PI * var17 / var16) * 1.25F;
                float var33 = var32 * 0.55F;
                mixCol(var11, var12, (var20 & 3) / 3.0F, var10, 0.0F);
                float var34 = var13 * (var22 - 0.5F) * 3.0F;
                float var35 = (float) Math.cos(var34);
                float var36 = (float) Math.sin(var34);
                float var37;
                float var38;
                float var39;
                if (var31) {
                    var37 = var24 * var35;
                    var38 = var36;
                    var39 = var25 * var35;
                } else {
                    var37 = var24 * var36;
                    var38 = var35;
                    var39 = var25 * var36;
                }

                plane(
                        var26,
                        var28,
                        var27,
                        var29,
                        0.0F,
                        var30,
                        var37,
                        var38,
                        var39,
                        var32,
                        var33,
                        var9 * (0.85F + 0.15F * (float) Math.sin(var6 * 4.0F + var20)),
                        11,
                        var31 ? 1.0F : 0.0F);
            }
        }

        for (int var40 = 0; var40 < 5; var40++) {
            float var41 = fract(var6 * 0.25F + hash(var40 * 2.9F));
            float var42 = hash(var40 * 6.1F) * 6.283F + var6 * 0.4F;
            float var43 = (var3 * 0.5F + 0.6F) * var5;
            mixCol(var12, var11, 0.3F, var10, 0.0F);
            bill(
                    var0 + (float) Math.cos(var42) * var43,
                    var1 + var41 * var4 * 1.2F * var5 + var14,
                    var2 + (float) Math.sin(var42) * var43,
                    0.07F * var5,
                    var9 * (float) Math.sin(var41 * Math.PI),
                    1,
                    0.2F);
        }
    }

    private static void mixCol(float[] var0, float[] var1, float var2, float var3, float var4) {
        cR = var0[0] + (var1[0] - var0[0]) * var2;
        cG = var0[1] + (var1[1] - var0[1]) * var2;
        cB = var0[2] + (var1[2] - var0[2]) * var2;
        if (var4 > 0.0F) {
            float var5 = var4 * 0.75F;
            cR = cR + (1.0F - cR) * var5;
            cG = cG + (1.0F - cG) * var5;
            cB = cB + (1.0F - cB) * var5;
        }

        if (var3 > 0.0F) {
            float var6 = var3 * 0.85F;
            cR = cR + (hR - cR) * var6;
            cG = cG + (hG - cG) * var6;
            cB = cB + (hB - cB) * var6;
        }
    }

    private static void line(
            float[] var0, float[] var1, float var2, float var3, int var4, float var5) {
        float var6 = var1[0] - var0[0];
        float var7 = var1[1] - var0[1];
        float var8 = var1[2] - var0[2];
        float var9 = (var0[0] + var1[0]) * 0.5F;
        float var10 = (var0[1] + var1[1]) * 0.5F;
        float var11 = (var0[2] + var1[2]) * 0.5F;
        float var12 = var7 * var11 - var8 * var10;
        float var13 = var8 * var9 - var6 * var11;
        float var14 = var6 * var10 - var7 * var9;
        float var15 = (float) Math.sqrt(var12 * var12 + var13 * var13 + var14 * var14);
        if (!(var15 < 1.0E-6F)) {
            float var16 = var2 * 0.5F / var15;
            var12 *= var16;
            var13 *= var16;
            var14 *= var16;
            tri(
                    var0[0] - var12,
                    var0[1] - var13,
                    var0[2] - var14,
                    0.0F,
                    -1.0F,
                    var1[0] - var12,
                    var1[1] - var13,
                    var1[2] - var14,
                    1.0F,
                    -1.0F,
                    var1[0] + var12,
                    var1[1] + var13,
                    var1[2] + var14,
                    1.0F,
                    1.0F,
                    var3,
                    var4,
                    var5);
            tri(
                    var0[0] - var12,
                    var0[1] - var13,
                    var0[2] - var14,
                    0.0F,
                    -1.0F,
                    var1[0] + var12,
                    var1[1] + var13,
                    var1[2] + var14,
                    1.0F,
                    1.0F,
                    var0[0] + var12,
                    var0[1] + var13,
                    var0[2] + var14,
                    0.0F,
                    1.0F,
                    var3,
                    var4,
                    var5);
        }
    }

    private static void bill(
            float var0, float var1, float var2, float var3, float var4, int var5, float var6) {
        quadRU(var0, var1, var2, var3, var3, var4, var5, var6);
    }

    private static void quadRU(
            float var0,
            float var1,
            float var2,
            float var3,
            float var4,
            float var5,
            int var6,
            float var7) {
        plane(var0, var1, var2, R[0], R[1], R[2], U[0], U[1], U[2], var3, var4, var5, var6, var7);
    }

    private static void plane(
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

    private static void tri(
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
        sink.v(var0, var1, var2, var3, var4, cR, cG, cB, var18, var16, var17);
        sink.v(var5, var6, var7, var8, var9, cR, cG, cB, var18, var16, var17);
        sink.v(var10, var11, var12, var13, var14, cR, cG, cB, var18, var16, var17);
    }

    static float smooth(float var0, float var1, float var2) {
        float var3 = Math.max(0.0F, Math.min(1.0F, (var2 - var0) / (var1 - var0)));
        return var3 * var3 * (3.0F - 2.0F * var3);
    }

    private static float hash(float var0) {
        double var1 = Math.sin(var0 * 127.1) * 43758.5453;
        return (float) (var1 - Math.floor(var1));
    }

    private static float fract(float var0) {
        return var0 - (float) Math.floor(var0);
    }

    static {
        float var0 = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
        float[][] var1 =
                new float[][] {
                    {-1.0F, var0, 0.0F},
                    {1.0F, var0, 0.0F},
                    {-1.0F, -var0, 0.0F},
                    {1.0F, -var0, 0.0F},
                    {0.0F, -1.0F, var0},
                    {0.0F, 1.0F, var0},
                    {0.0F, -1.0F, -var0},
                    {0.0F, 1.0F, -var0},
                    {var0, 0.0F, -1.0F},
                    {var0, 0.0F, 1.0F},
                    {-var0, 0.0F, -1.0F},
                    {-var0, 0.0F, 1.0F}
                };
        float var2 = (float) Math.sqrt(1.0F + var0 * var0);

        for (float[] var6 : var1) {
            var6[0] /= var2;
            var6[1] /= var2;
            var6[2] /= var2;
        }

        ICO = var1;
        ArrayList<int[]> var9 = new ArrayList<>();

        for (int var10 = 0; var10 < 12; var10++) {
            for (int var11 = var10 + 1; var11 < 12; var11++) {
                float var12 = var1[var10][0] - var1[var11][0];
                float var7 = var1[var10][1] - var1[var11][1];
                float var8 = var1[var10][2] - var1[var11][2];
                if (var12 * var12 + var7 * var7 + var8 * var8 < 1.2F) {
                    var9.add(new int[] {var10, var11});
                }
            }
        }

        ICO_E = var9.toArray(new int[0][]);
    }

    public interface Sink {
        void v(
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
                float var11);
    }
}
