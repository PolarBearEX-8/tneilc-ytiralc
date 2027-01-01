package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import dev.clarity.render.gothic.kit.GMath.V;

public class GothicDrive {
    public double roadSpeed = 13.0;
    public double airSpeed = 20.0;
    public double ceiling = 1.0E9;
    public double hoverHeight = 0.75;
    protected final GothicCar c;
    protected final GothicFx.World world;
    public double climbSpeed;
    private static final double[] UPS = new double[] {0.65, 1.4, 2.1};
    private static final double[] LEN = new double[] {-2.74, -1.85, -0.95, 0.0, 0.95, 1.85, 2.7};

    public GothicDrive(GothicCar var1, GothicFx.World var2) {
        this.c = var1;
        this.world = var2;
    }

    public void step(double var1, double var3, double var5, double var7, boolean var9) {
        V var10 = this.c.p;
        double var11 = this.c.air();
        if (this.c.appear <= 1.1) {
            var3 = 0.0;
        }

        double var13 = this.c.speed;
        double var15 = GMath.lerp(this.roadSpeed, this.airSpeed, var11) * (var9 ? 1.25 : 1.0);
        var13 +=
                var3
                        * (var3 * var13 < 0.0 ? 16.0 : GMath.lerp(8.0, 9.0, var11))
                        * var1
                        * (1.0 - Math.abs(var13) / var15 * 0.92 * (var3 * var13 > 0.0 ? 1 : 0));
        var13 *= Math.exp(-var1 * (Math.abs(var3) < 0.05 ? 0.9 : 0.12));
        this.c.steer = GMath.damp(this.c.steer, var5, 6.0, var1);
        this.c.speed = var13;
        double var17 =
                GMath.lerp(
                        var13
                                / 2.78
                                * Math.tan(0.42 * this.c.steer)
                                * (1.0 + 0.9 * (1.0 - GMath.smooth(3.5, 9.0, Math.abs(var13))))
                                * (1.0 / (1.0 + Math.abs(var13) * 0.02)),
                        this.c.steer * 1.15 * GMath.clamp(Math.abs(var13) / 5.0, 0.55, 1.0),
                        var11);
        double var19 = this.c.yaw - var17 * var1;
        double var21 = var10.x - Math.sin(var19) * var13 * var1;
        double var23 = var10.z - Math.cos(var19) * var13 * var1;
        double var25 = var10.y;
        double var27 = -1.0E9;
        double var29 = 0.0;
        double[] var31 = new double[4];

        for (int var32 = 0; var32 < 4; var32++) {
            double var33 = var32 < 2 ? 1.42 : -1.36;
            double var35 = var32 % 2 == 0 ? 0.86 : -0.86;
            double var37 = -Math.sin(var19);
            double var39 = -Math.cos(var19);
            var31[var32] =
                    this.world.ground(
                            var21 + var37 * var33 - var39 * var35,
                            var23 + var39 * var33 + var37 * var35,
                            var25 + 0.35,
                            0.05);
            var27 = Math.max(var27, var31[var32]);
        }

        for (double var49 : var31) {
            var29 += Math.max(var49, var27 - 1.0) / 4.0;
        }

        double var46 = this.hits(var21, var25, var23, var19);
        double var48 = var46 > 0.0 ? this.hits(var10.x, var25, var10.z, this.c.yaw) : 0.0;
        if (var46 > 0.0 && var46 >= var48) {
            this.c.bump = -0.03;
            if (Math.abs(var13) > 2.0) {
                this.c.fx.sound("land", var10, 0.3, 1.0);
            }

            this.c.speed *= -0.25;
        } else {
            var10.x = var21;
            var10.z = var23;
            this.c.yaw = var19;
        }

        this.c.bump = GMath.damp(this.c.bump, 0.0, 8.0, var1);
        if (var11 < 0.5 && !this.c.flying) {
            double var50 = var29 + (this.c.fold > 0.02 ? 0.3 * this.c.fold : 0.0);
            if (var25 > var50 + 0.02) {
                this.climbSpeed = Math.max(this.climbSpeed - 13.0 * var1, -7.0);
                if (this.c.fold > 0.05) {
                    this.climbSpeed = Math.max(this.climbSpeed, -1.6 - (var25 - var50) * 1.4);
                }

                var25 += this.climbSpeed * var1;
                if (var25 <= var50) {
                    if (this.climbSpeed < -2.0) {
                        this.c.fx.sound("land", var10, GMath.clamp(-this.climbSpeed / 9.0), 1.0);
                        this.c.bump = -0.05;
                    }

                    var25 = var50;
                    this.climbSpeed = 0.0;
                }
            } else {
                this.climbSpeed = 0.0;
                var25 = GMath.damp(var25, var50, 9.0, var1);
            }

            double var51 =
                    Math.atan2((var31[0] + var31[1]) / 2.0 - (var31[2] + var31[3]) / 2.0, 2.7);
            double var40 =
                    Math.atan2((var31[0] + var31[2]) / 2.0 - (var31[1] + var31[3]) / 2.0, 1.76);
            this.c.pitch =
                    GMath.damp(
                            this.c.pitch,
                            Math.abs(var51) < 0.4
                                    ? var51 + GMath.clamp(var3 * 0.02, -0.02, 0.02)
                                    : 0.0,
                            7.0,
                            var1);
            this.c.roll =
                    GMath.damp(
                            this.c.roll,
                            (Math.abs(var40) < 0.4 ? var40 : 0.0)
                                    + GMath.clamp(
                                            this.c.steer * this.c.speed * 0.0035, -0.05, 0.05),
                            7.0,
                            var1);
        } else {
            double var36 = (var27 + this.hoverHeight) * this.c.fold + (1.0 - this.c.fold) * var29;
            this.climbSpeed = GMath.damp(this.climbSpeed, var7 * 7.0, 2.4, var1);
            if (var7 == 0.0 && var25 < var36 + 0.05) {
                this.climbSpeed = Math.max(this.climbSpeed, (var36 - var25) * 3.0);
            }

            double var38 = var25;
            var25 = Math.min(this.ceiling, Math.max(var36 - 0.4, var25 + this.climbSpeed * var1));
            if (this.climbSpeed > 0.0 && this.hits(var10.x, var25, var10.z, this.c.yaw) > 0.0) {
                var25 = var38;
                this.climbSpeed = 0.0;
            }

            this.c.pitch =
                    GMath.damp(
                            this.c.pitch,
                            GMath.clamp(
                                    this.climbSpeed * 0.045 - this.c.speed * 0.004, -0.32, 0.32),
                            3.0,
                            var1);
            this.c.roll =
                    GMath.damp(
                            this.c.roll,
                            this.c.steer
                                    * GMath.clamp(Math.abs(this.c.speed) / 12.0, 0.15, 1.0)
                                    * 0.52,
                            3.0,
                            var1);
        }

        var10.y = var25;
        this.c.climb = this.climbSpeed;
    }

    protected double hits(double var1, double var3, double var5, double var7) {
        int var9 = 0;
        double var10 = -Math.sin(var7);
        double var12 = -Math.cos(var7);
        double var14 = -var12;
        double var16 = var10;

        for (int var18 = 0; var18 < 21 + (this.c.fold > 0.3 ? 4 : 0); var18++) {
            double var19 =
                    var18 < 21
                            ? LEN[var18 / 3]
                            : (var18 < 23
                                    ? (var18 == 21 ? -0.1 : 0.35)
                                    : (var18 == 23 ? -0.1 : 0.35));
            double var21 =
                    var18 < 21
                            ? (var18 % 3 - 1) * 1.08
                            : (var18 % 2 == 1 ? 1.95 : 1.5) * this.c.fold * (var18 < 23 ? 1 : -1);

            for (double var26 : UPS) {
                if (this.world.solid(
                        var1 + var10 * var19 + var14 * var21,
                        var3 + var26,
                        var5 + var12 * var19 + var16 * var21)) {
                    var9++;
                }
            }
        }

        return var9;
    }

    public static boolean fits(GothicFx.World var0, V var1, double var2) {
        double var4 = -Math.sin(var2);
        double var6 = -Math.cos(var2);
        double var8 = -var6;
        double var10 = var4;

        for (double var12 = -3.1; var12 <= 3.11; var12 += 0.41) {
            for (double var14 = -1.35; var14 <= 1.36; var14 += 0.45) {
                double var16 = var1.x + var4 * var12 + var8 * var14;
                double var18 = var1.z + var6 * var12 + var10 * var14;
                if (Math.abs(var0.ground(var16, var18, var1.y + 0.2, 0.01) - var1.y) > 0.25) {
                    return false;
                }

                for (double var20 = var1.y + 0.3; var20 < var1.y + 2.5; var20 += 0.55) {
                    if (var0.solid(var16, var20, var18)) {
                        return false;
                    }
                }
            }
        }

        return true;
    }
}
