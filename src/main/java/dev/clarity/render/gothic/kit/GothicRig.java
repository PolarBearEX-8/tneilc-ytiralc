package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import dev.clarity.render.gothic.kit.GMath.M;
import dev.clarity.render.gothic.kit.GMath.Node;
import dev.clarity.render.gothic.kit.GMath.Q;
import dev.clarity.render.gothic.kit.GMath.V;

public final class GothicRig {
    public static final double PX = 0.05859375;
    public static final double HIP = 0.703125;
    public static final double SHY = 1.2890625;
    public static final double SHX = 0.29296875;
    public static final String[] SIDE = new String[] {"r", "l"};
    static final V SEAT = GMath.v(0.0, 0.48, -0.015);
    static final V YOKE = GMath.v(0.0, 0.935, -0.5);
    static final V WAX = GMath.v(0.0, 0.6, 0.8).norm();
    static final double RECLINE = 9.0;
    static final double BAR = 0.058;
    static final int HIPS = 0;
    static final int TORSO = 1;
    static final int HEAD = 2;
    static final int ARM = 3;
    static final int LEG = 5;
    final Map<String, GothicRig.Hold> hold = new HashMap<>();
    public String state;
    public String weapon;
    public double v;
    public boolean still;
    public double ff;
    public boolean lowRoom;
    public double lookPitch;
    public double lookYaw;
    public double lookWeight;
    public double phase;
    public final Node root;
    public final Node hips;
    public final Node torso;
    public final Node head;
    public final Node[] arm;
    public final Node[] leg;
    public final Node[] wrist;
    public final Node[] claw;
    public final Node[] thumb;
    final Node[][] flap;
    final Node[][] tail;
    double t;
    double fade;
    double fd;
    double t0;
    GothicRig.Pose pose;
    GothicRig.Pose from;
    GothicRig.Clip clip;
    double flapPh;
    private V last;
    private double cv;
    private final double[] f0;
    private final double[] f1;
    private final double[] b0;
    private final double[] b1;
    private int relSide;
    private M rel;
    double steer;
    double vy;
    double bump;
    GothicRig.Clip emote;
    final Q[] over;
    final double[] overK;
    GothicRig.Pose vanilla;
    static final Map<String, List<GothicRig.WeaponPart>> WEAPONS = new HashMap<>();
    private GothicRig.Pose solved;

    static int sg(int var0) {
        return var0 == 0 ? 1 : -1;
    }

    static V wr(int var0) {
        return GMath.v(sg(var0) * 0.05859375, -0.5980625, 0.0);
    }

    static V grip(int var0) {
        return GMath.v(sg(var0) * 0.05859375, -0.6560625000000001, 0.0);
    }

    static V tip(int var0) {
        return GMath.v(sg(var0) * 0.05859375, -0.6960625, 0.016);
    }

    static GothicRig.Clip idle(double var0) {
        double var2 = Math.sin(var0 * 1.7);
        double var4 = Math.sin(var0 * 0.55);
        GothicRig.Clip var6 = new GothicRig.Clip();
        var6.hipR = new double[] {0.0, 1.5 * var4, 0.0};
        var6.torso = new double[] {-0.8 * var2, -1.0 * var4, 0.0};
        var6.head =
                new double[] {
                    1.5 + 1.6 * Math.sin(var0 * 0.9),
                    6.0 * Math.sin(var0 * 0.31) * Math.sin(var0 * 0.13 + 1.0),
                    0.0
                };
        var6.arm[0] = new GothicRig.Arm(2.0 + 1.6 * var2, 0.0, 2.0 + 1.0 * var2, 0.3);
        var6.arm[1] = new GothicRig.Arm(-1.0 - 1.4 * var2, 0.0, 2.0 + 1.0 * var2, 0.3);
        var6.leg[0] = new double[] {-1.5, 0.0, 1.2};
        var6.leg[1] = new double[] {1.5, 0.0, 1.2};
        return var6;
    }

    static double gaitA(double var0) {
        return GMath.lerp(24.0, 43.0, GMath.clamp((var0 - 1.0) / 4.4));
    }

    static double duty(double var0) {
        return GMath.lerp(0.5, 0.31, GMath.smooth(1.9, 4.8, var0));
    }

    public static double stride(double var0) {
        return 1.40625 * Math.sin(gaitA(var0) * (Math.PI / 180.0)) / duty(var0);
    }

    private static double[] gaitLeg(
            double var0, double var2, double var4, double var6, double var8) {
        var0 = (var0 % 1.0 + 1.0) % 1.0;
        if (var0 < var4) {
            double var15 = var0 / var4;
            return new double[] {
                Math.asin(GMath.clamp((var6 / 2.0 - var15 * var6) / 0.703125, -1.0, 1.0))
                        / (Math.PI / 180.0),
                0.0,
                1.0
            };
        } else {
            double var10 = (var0 - var4) / (1.0 - var4);
            double var12 = GMath.smooth(0.0, 1.0, var10);
            return new double[] {
                GMath.lerp(-var2, var2, var12)
                        + Math.sin(Math.PI * var10) * GMath.lerp(2.0, 9.0, var8),
                GMath.lerp(0.03, 0.045, var8) * Math.sin(Math.PI * var10),
                0.0
            };
        }
    }

    static GothicRig.Clip gait(double var0, double var2) {
        double var4 = GMath.smooth(2.2, 4.6, var2);
        double var6 = gaitA(var2);
        double var8 = duty(var2);
        double var10 = 1.40625 * Math.sin(var6 * (Math.PI / 180.0));
        GothicRig.Clip var12 = new GothicRig.Clip();
        double[] var13 = gaitLeg(var0, var6, var8, var10, var4);
        double[] var14 = gaitLeg(var0 + 0.5, var6, var8, var10, var4);
        double var15;
        if (!(var13[2] > 0.0) && !(var14[2] > 0.0)) {
            double var17 = (var0 % 0.5 + 0.5) % 0.5;
            double var19 = GMath.clamp((var17 - var8) / (0.5 - var8));
            double var21 = 8.5 * Math.pow((0.5 - var8) * stride(var2) / var2, 2.0) * 0.5;
            var15 =
                    Math.cos(var6 * (Math.PI / 180.0)) * 0.703125
                            + Math.min(0.1, var21) * 4.0 * var19 * (1.0 - var19) * 0.8;
        } else {
            var15 =
                    Math.max(
                                    var13[2] > 0.0 ? Math.cos(var13[0] * (Math.PI / 180.0)) : -9.0,
                                    var14[2] > 0.0 ? Math.cos(var14[0] * (Math.PI / 180.0)) : -9.0)
                            * 0.703125;
        }

        double var27 = (Math.PI * 2) * var0;
        double var28 = Math.cos(var27);
        double var29 = GMath.lerp(2.5, 15.0, var4);
        double var23 = GMath.lerp(26.0, 52.0, var4);
        double var25 = GMath.lerp(0.3, 0.05, var4);
        var12.hip = GMath.v(0.0, var15, 0.0);
        var12.hipR = new double[] {-var29, GMath.lerp(1.2, 0.8, var4) * var28, 0.0};
        var12.torso = new double[] {0.0, -GMath.lerp(1.6, 1.2, var4) * var28, 0.0};
        var12.head =
                new double[] {
                    var29 * 0.35 + GMath.lerp(1.0, 2.5, var4) * Math.cos(2.0 * var27),
                    GMath.lerp(2.0, 3.0, var4) * var28,
                    0.0
                };
        var12.arm[0] =
                new GothicRig.Arm(
                        GMath.lerp(2.0, 12.0, var4) - var23 * var28,
                        0.0,
                        GMath.lerp(3.5, 7.0, var4),
                        var25);
        var12.arm[1] =
                new GothicRig.Arm(
                        GMath.lerp(2.0, 12.0, var4) + var23 * var28,
                        0.0,
                        GMath.lerp(3.5, 7.0, var4),
                        var25);
        var12.leg[0] = new double[] {var13[0] + var29, 0.0, 2.0};
        var12.leg[1] = new double[] {var14[0] + var29, 0.0, 2.0};
        var12.off = new V[] {GMath.v(0.0, var13[1], 0.0), GMath.v(0.0, var14[1], 0.0)};
        var12.down = new boolean[] {var13[2] > 0.0, var14[2] > 0.0};
        return var12;
    }

    static GothicRig.Clip air(double var0, double var2) {
        double var4 = GMath.clamp(var2 / 5.0, -1.0, 1.0);
        double var6 = Math.sin(var0 * 3.0);
        GothicRig.Clip var8 = new GothicRig.Clip();
        var8.hipR = new double[] {-5.0 - 4.0 * var4, 0.0, 0.0};
        var8.torso = new double[] {-2.0 * var4, 0.0, 0.0};
        var8.head = new double[] {6.0 - 8.0 * var4, 0.0, 0.0};
        var8.arm[0] =
                new GothicRig.Arm(22.0 - 20.0 * var4, 0.0, 12.0 - 4.0 * var4 + 2.0 * var6, 0.7);
        var8.arm[1] =
                new GothicRig.Arm(6.0 - 20.0 * var4, 0.0, 12.0 - 4.0 * var4 - 2.0 * var6, 0.7);
        var8.leg[0] = new double[] {26.0 + 10.0 * var4, 0.0, 3.0};
        var8.leg[1] = new double[] {-10.0 + 6.0 * var4, 0.0, 3.0};
        return var8;
    }

    static GothicRig.Clip fly(double var0, double var2, double var4) {
        double var6 = Math.sin(var0 * 1.9);
        double var8 = 1.0 - var2;
        GothicRig.Clip var10 = new GothicRig.Clip();
        var10.hip = GMath.v(0.0, 0.703125 + 0.02 * var8 * Math.sin(var4), 0.0);
        var10.hipR = new double[] {GMath.lerp(-6.0, -66.0, var2) + 1.5 * var6 * var8, 0.0, 0.0};
        var10.torso =
                new double[] {GMath.lerp(-1.0, 6.0, var2) - 1.5 * Math.sin(var4) * var8, 0.0, 0.0};
        var10.head =
                new double[] {GMath.lerp(4.0, 30.0, var2), 4.0 * Math.sin(var0 * 0.5) * var8, 0.0};
        var10.arm[0] =
                new GothicRig.Arm(
                        GMath.lerp(12.0, -6.0, var2) + 3.0 * var6,
                        0.0,
                        GMath.lerp(22.0, 11.0, var2),
                        0.8);
        var10.arm[1] =
                new GothicRig.Arm(
                        GMath.lerp(12.0, -6.0, var2) - 3.0 * var6,
                        0.0,
                        GMath.lerp(22.0, 11.0, var2),
                        0.8);
        var10.leg[0] = new double[] {GMath.lerp(14.0, -3.0, var2) + 3.0 * var6, 0.0, 3.0};
        var10.leg[1] = new double[] {GMath.lerp(-6.0, -9.0, var2) - 3.0 * var6, 0.0, 3.0};
        return var10;
    }

    public GothicRig() {
        this.hold.put(
                "ak47",
                new GothicRig.Hold(
                        1.22,
                        0.0,
                        true,
                        0,
                        new double[] {0.13, 0.16},
                        new double[] {30.0, 74.0, -40.0},
                        null));
        this.hold.put(
                "sniper",
                new GothicRig.Hold(
                        1.12,
                        0.0,
                        true,
                        0,
                        new double[] {0.08, 0.24},
                        new double[] {30.0, 76.0, -40.0},
                        null));
        this.hold.put(
                "pistol",
                new GothicRig.Hold(
                        1.55,
                        0.022,
                        false,
                        0,
                        null,
                        new double[] {-6.0, 0.0, 0.0},
                        new double[] {58.0, 0.0, 0.0}));
        this.hold.put(
                "dagger",
                new GothicRig.Hold(
                        1.45,
                        0.0,
                        false,
                        0,
                        null,
                        new double[] {14.0, 0.0, 0.0},
                        new double[] {24.0, 0.0, 5.0}));
        this.hold.put(
                "bow",
                new GothicRig.Hold(
                        1.18,
                        0.035,
                        false,
                        1,
                        null,
                        new double[] {-6.0, -10.0, 0.0},
                        new double[] {62.0, 0.0, 4.0}));
        this.state = "idle";
        this.arm = new Node[2];
        this.leg = new Node[2];
        this.wrist = new Node[2];
        this.claw = new Node[2];
        this.thumb = new Node[2];
        this.flap = new Node[2][2];
        this.tail = new Node[2][2];
        this.fade = 1.0;
        this.fd = 1.0;
        this.f0 = new double[] {Double.NaN, Double.NaN};
        this.f1 = (double[]) this.f0.clone();
        this.b0 = (double[]) this.f0.clone();
        this.b1 = (double[]) this.f0.clone();
        this.relSide = -1;
        this.over = new Q[2];
        this.overK = new double[2];
        this.root = new Node("root", null, new V(), null);
        V var1 = GMath.v(0.0, 0.703125, 0.0);
        this.hips = new Node("hips", this.root, var1, null);
        this.torso = new Node("torso", this.hips, new V(), "keeper/torso");
        this.head = new Node("head", this.torso, k("head").sub(var1), "keeper/head");
        this.head.meshScale.x = 0.955;

        for (int var2 = 0; var2 < 2; var2++) {
            String var8 = String.valueOf(SIDE[var2]);
            String var3 = "_" + var8;
            Node[] var10000 = this.arm;
            String var9 = String.valueOf(var3);
            String var10004 = "arm" + var9;
            Node var10005 = this.torso;
            V var10006 = GMath.v(sg(var2) * 0.29296875, 0.5859375, 0.0);
            String var10 = String.valueOf(var3);
            var10000[var2] = new Node(var10004, var10005, var10006, "keeper/arm" + var10);
            var10000 = this.leg;
            String var11 = String.valueOf(var3);
            var10004 = "leg" + var11;
            var10005 = this.hips;
            var10006 = GMath.v(sg(var2) * 2 * 0.05859375, 0.0, 0.0);
            String var12 = String.valueOf(var3);
            var10000[var2] = new Node(var10004, var10005, var10006, "keeper/leg" + var12);
            var10000 = this.wrist;
            String var13 = String.valueOf(var3);
            var10000[var2] = new Node("wrist" + var13, this.arm[var2], wr(var2), null);
            V var4 = GMath.v(sg(var2) * 6 * 0.05859375, 0.691, 0.0);
            var10000 = this.claw;
            String var14 = String.valueOf(var3);
            var10004 = "claw" + var14;
            var10005 = this.wrist[var2];
            String var15 = String.valueOf(var3);
            var10006 = k("claw" + var15).sub(var4);
            String var16 = String.valueOf(var3);
            var10000[var2] = new Node(var10004, var10005, var10006, "keeper/claw" + var16);
            var10000 = this.thumb;
            String var17 = String.valueOf(var3);
            var10004 = "thumb" + var17;
            var10005 = this.wrist[var2];
            String var18 = String.valueOf(var3);
            var10006 = k("thumb" + var18).sub(var4);
            String var19 = String.valueOf(var3);
            var10000[var2] = new Node(var10004, var10005, var10006, "keeper/thumb" + var19);

            for (int var5 = 0; var5 < 2; var5++) {
                String var6 = var5 == 0 ? "flap" : "tail";
                Node[] var7 = (var5 == 0 ? this.flap : this.tail)[var2];
                String var21 = String.valueOf(var3);
                String var20 = String.valueOf(var6);
                var10004 = var20 + "0" + var21;
                var10005 = this.torso;
                String var23 = String.valueOf(var3);
                String var22 = String.valueOf(var6);
                var10006 = k(var22 + "0" + var23).sub(var1);
                String var25 = String.valueOf(var3);
                String var24 = String.valueOf(var6);
                var7[0] =
                        new Node(
                                var10004,
                                var10005,
                                var10006,
                                "keeper/" + var24 + "0" + var25);
                String var27 = String.valueOf(var3);
                String var26 = String.valueOf(var6);
                var10004 = var26 + "1" + var27;
                var10005 = var7[0];
                String var29 = String.valueOf(var3);
                String var28 = String.valueOf(var6);
                var10006 = k(var28 + "1" + var29);
                String var31 = String.valueOf(var3);
                String var30 = String.valueOf(var6);
                var10006 = var10006.sub(k(var30 + "0" + var31));
                String var33 = String.valueOf(var3);
                String var32 = String.valueOf(var6);
                var7[1] =
                        new Node(
                                var10004,
                                var10005,
                                var10006,
                                "keeper/" + var32 + "1" + var33);
            }
        }

        this.grips();
        this.solveInto(idle(0.0));
        this.pose = this.solved;
        this.apply(this.pose);
    }

    private static V k(String var0) {
        return GothicData.pivot("keeper", var0);
    }

    public void set(String var1, double var2) {
        if (!var1.equals(this.state)) {
            this.from = this.pose.copy();
            this.state = var1;
            this.fade = 0.0;
            this.fd = var2;
            this.t0 = this.t;
        }
    }

    private static V sh(int var0) {
        return GMath.v(sg(var0) * 0.29296875, 0.5859375, 0.0);
    }

    private GothicRig.Reach reach(int var1, V var2, V var3, V var4, double var5) {
        V var7 = sh(var1);
        V var8 = var2.copy().sub(var7).norm();
        Q var9 = new Q();

        for (int var10 = 0; var10 < 6; var10++) {
            V var11 = GMath.v(1.0, 0.0, 0.0).add(var8, -var8.x).norm();
            V var12 = var8.copy().mul(-1.0);
            V var13 = var11.cross(var12);
            var9 = Q.basis(var11, var12, var13);
            V var14 = var4.copy().rot(var9);
            V var15 = var2.copy().sub(var7).norm();
            var8.rot(Q.between(var14.norm(), var15)).norm();
        }

        V var16 = var2.copy().sub(var7).sub(var4.copy().rot(var9));
        double var17 = var16.length();
        var16.mul(1.0 / (var17 == 0.0 ? 1.0 : var17)).mul(GMath.clamp(var17, 0.0, 0.085));
        double var18 = 0.0;
        if (var3 != null) {
            V var19 = var3.copy().rot(var9.inv());
            var18 = Math.atan2(-var19.z, var19.x) / (Math.PI / 180.0);

            while (var18 > 90.0) {
                var18 -= 180.0;
            }

            while (var18 < -90.0) {
                var18 += 180.0;
            }

            if (!Double.isNaN(var5) && Math.abs(var18 - var5) > 90.0) {
                var18 += var18 < var5 ? 180.0 : -180.0;
            }
        }

        GothicRig.Reach var20 = new GothicRig.Reach();
        var20.q = var9;
        var20.sl = var16;
        var20.r = var18;
        return var20;
    }

    private M wristM(int var1, Q var2, V var3, double var4) {
        return M.of(sh(var1).add(var3), var2).mul(M.of(wr(var1), GMath.e(0.0, var4, 0.0)));
    }

    private void grips() {
        for (String var4 : GothicData.GRIPS) {
            String[] var5 = var4.split(" ");
            GothicRig.Hold var6 = (GothicRig.Hold) this.hold.get(var5[0]);
            if (var6 != null) {
                int var7 = var5[1].equals("r") ? 0 : 1;
                double[] var8 = new double[7];

                for (int var9 = 0; var9 < 7; var9++) {
                    var8[var9] = Double.parseDouble(var5[var9 + 2]);
                }

                Q var18 = new Q(var8[3], var8[4], var8[5], var8[6]);
                var6.hc[var7] =
                        GMath.v(-sg(var7) * 0.036, -0.008, -0.06)
                                .rot(var18)
                                .add(GMath.v(var8[0], var8[1], var8[2]));
                var6.ha[var7] = GMath.v(0.0, 1.0, 0.0).rot(var18);
            }
        }

        for (GothicRig.Hold var12 : this.hold.values()) {
            if (!var12.two) {
                int var13 = var12.s;
                Q var14 = GMath.e(var12.arm[0], var12.arm[1] * sg(var13), var12.arm[2] * sg(var13));
                Q var15 = GMath.e(var12.e[0], var12.e[1], var12.e[2]);
                V var16 = var12.ha[var13].copy().rot(var15).rot(var14.inv());
                double var17 = Math.atan2(-var16.z, var16.x) / (Math.PI / 180.0);

                while (var17 > 95.0) {
                    var17 -= 180.0;
                }

                while (var17 < -85.0) {
                    var17 += 180.0;
                }

                M var19 = this.wristM(var13, var14, new V(), var17);
                V var10 = GMath.v(0.0, -0.058 - var12.out, 0.0).at(var19);
                var12.rel =
                        var19.inv()
                                .mul(
                                        M.of(
                                                var10.sub(
                                                        var12.hc[var13]
                                                                .copy()
                                                                .mul(var12.k)
                                                                .rot(var15)),
                                                var15,
                                                GMath.v(var12.k, var12.k, var12.k)));
                var12.r = var17;
            }
        }
    }

    private GothicRig.Two place(
            GothicRig.Hold var1, double var2, double var4, double var6, double var8, double var10) {
        GothicRig.Two var12 = new GothicRig.Two();
        var12.W = GMath.e(var1.e[0] + var10, var2, var1.e[2]);
        var12.C = GMath.v(var1.c[0] + var6, var1.c[1] + var8, var4);
        var12.pos = var12.C.copy().sub(var1.hc[0].copy().mul(var1.k).rot(var12.W));
        var12.Cl = var1.hc[1].copy().mul(var1.k).rot(var12.W).add(var12.pos);
        return var12;
    }

    private GothicRig.Two two(GothicRig.Hold var1, double var2, double var4, double var6) {
        double var8 = grip(0).length();
        V var10 = sh(0);
        V var11 = sh(1);
        double var12 = Double.isNaN(var1.yaw) ? var1.e[1] : var1.yaw;
        double var14 = Double.isNaN(var1.z) ? -0.5 : var1.z;

        for (int var16 = 0; var16 < 14; var16++) {
            double var17 = var1.c[0] + var2 - var10.x;
            double var19 = var1.c[1] + var4 - var10.y;
            var14 = -Math.sqrt(Math.max(0.01, var8 * var8 - var17 * var17 - var19 * var19));
            double var21 =
                    this.place(var1, var12, var14, var2, var4, var6).Cl.distance(var11) - var8;
            double var23 =
                    this.place(var1, var12 + 0.5, var14, var2, var4, var6).Cl.distance(var11)
                            - var8;
            double var25 = (var23 - var21) / 0.5;
            if (Math.abs(var25) > 1.0E-5) {
                var12 -= GMath.clamp(var21 / var25, -6.0, 6.0);
            }

            var12 = GMath.clamp(var12, 20.0, 80.0);
        }

        var1.yaw = var12;
        var1.z = var14;
        return this.place(var1, var12, var14, var2, var4, var6);
    }

    private void holdPose(GothicRig.Clip var1) {
        GothicRig.Hold var2 = (GothicRig.Hold) this.hold.get(this.weapon);
        boolean var3 = this.state.equals("move");
        double var4 = (var3 ? 1 : 0) * GMath.smooth(2.2, 4.6, Math.abs(this.v));
        double var6 = var3 ? Math.sin((Math.PI * 2) * this.phase) : 0.0;
        double var8 = var3 ? Math.cos((Math.PI * 4) * this.phase) : Math.sin(this.t * 1.7) * 0.4;
        this.rel = null;
        if (var2 != null) {
            if (!var2.two) {
                int var15 = var2.s;
                double[] var16 = var1.arm[var15].e;
                double var17 = this.weapon.equals("bow") ? 0.12 : 0.22;
                GothicRig.Arm var14 =
                        new GothicRig.Arm(
                                var2.arm[0] + (var16[0] - 4.0) * var17 + var8,
                                var2.arm[1],
                                var2.arm[2] + (var16[2] - 4.0) * 0.4,
                                0.0);
                var14.r = var2.r;
                var1.arm[var15] = var14;
                this.relSide = var15;
                this.rel = var2.rel;
            } else {
                GothicRig.Two var10 =
                        this.two(var2, 0.006 * var6, 0.008 * var8 + 0.02 * var4, 1.4 * var8);
                M var11 = M.of(var10.pos, var10.W, GMath.v(var2.k, var2.k, var2.k));
                var1.torso = new double[] {var1.torso[0], var1.torso[1] * 0.5, 0.0};

                for (int var12 = 0; var12 < 2; var12++) {
                    GothicRig.Arm var13 = new GothicRig.Arm(0.0, 0.0, 4.0, 0.0);
                    var13.ikP = var12 == 0 ? var10.C : var10.Cl;
                    var13.ikA = var2.ha[var12].copy().rot(var10.W);
                    if (var12 == 0) {
                        var13.wm = var11;
                    }

                    var1.arm[var12] = var13;
                }
            }
        }
    }

    public M weaponMatrix() {
        return this.rel != null && this.weapon != null
                ? (this.state.equals("vanilla")
                        ? this.wrist[this.relSide]
                                .world
                                .mul(M.of(GMath.v(0.0, 0.05, 0.0), new Q()))
                                .mul(this.rel)
                        : this.wrist[this.relSide].world.mul(this.rel))
                : null;
    }

    private void solveInto(GothicRig.Clip var1) {
        GothicRig.Pose var2 = new GothicRig.Pose();
        var2.hip.set(var1.hip);
        var2.q[0] = e3(var1.hipR);
        var2.q[1] = e3(var1.torso);
        var2.q[2] = e3(var1.head);
        Q var3 = var2.q[0].mul(var2.q[1]);
        M var4 = M.of(var2.hip, var3).inv();
        Q var5 = var3.inv();

        for (int var6 = 0; var6 < 2; var6++) {
            int var7 = sg(var6);
            double[] var8 = var1.leg[var6];
            GothicRig.Arm var9 = var1.arm[var6];
            var2.q[5 + var6] = GMath.e(var8[0], var8[1] * var7, var8[2] * var7);
            if (var1.off != null) {
                var2.off[var6].set(var1.off[var6]);
            }

            if (var9.ikP != null) {
                V var10 = var9.root ? var9.ikP.copy().at(var4) : var9.ikP;
                V var11 =
                        var9.ikA == null
                                ? null
                                : (var9.root ? var9.ikA.copy().rot(var5) : var9.ikA);
                GothicRig.Reach var12 =
                        this.reach(
                                var6, var10, var11, var9.tip ? tip(var6) : grip(var6), var9.roll);
                if (var9.from != null) {
                    var12.q =
                            GMath.e(var9.from[0], var9.from[1] * var7, var9.from[2] * var7)
                                    .slerp(var12.q, var9.k);
                    var12.sl.mul(var9.k);
                    var12.r = var12.r * var9.k;
                }

                var2.q[3 + var6] = var12.q;
                var2.sl[var6].set(var12.sl);
                var2.roll[var6] = var12.r;
                if (var9.wm != null) {
                    this.relSide = var6;
                    this.rel = this.wristM(var6, var12.q, var12.sl, var12.r).inv().mul(var9.wm);
                }
            } else {
                var2.q[3 + var6] = GMath.e(var9.e[0], var9.e[1] * var7, var9.e[2] * var7);
                var2.roll[var6] = var9.r;
            }

            var2.curl[var6] = var9.c;
        }

        this.solved = var2;
    }

    private static Q e3(double[] var0) {
        return GMath.e(var0[0], var0[1], var0[2]);
    }

    private GothicRig.Clip drive() {
        double var1 = this.steer;
        double var3 = this.bump;
        GothicRig.Clip var5 = new GothicRig.Clip();
        var5.hip = GMath.v(0.0, 0.703125 + var3 * 0.5, 0.0);
        var5.hipR = new double[] {9.0, 0.0, -2.5 * var1};
        var5.torso = new double[] {0.0, -3.0 * var1, 0.0};
        var5.head = new double[] {-6.0, -13.0 * var1, 2.0 * var1};
        var5.leg[0] = new double[] {81.0 + 1.2 * Math.sin(this.t * 3.0), 0.0, 0.0};
        var5.leg[1] = new double[] {81.0, 0.0, 0.0};
        var5.off = new V[] {GMath.v(0.0, -0.12, -0.03), GMath.v(0.0, -0.12, -0.03)};
        Q var6 = Q.axis(WAX, -var1 * 0.26);
        V var7 = WAX.cross(GMath.v(1.0, 0.0, 0.0)).norm();

        for (int var8 = 0; var8 < 2; var8++) {
            V var9 = GMath.v(sg(var8) * 0.212, 0.0, 0.0).rot(var6).add(YOKE).sub(SEAT);
            var9.y += 0.703125;
            GothicRig.Arm var10 = new GothicRig.Arm(0.0, 0.0, 4.0, 0.0);
            var10.root = true;
            var10.ikP = var9;
            var10.ikA = var7.copy().rot(var6);
            var10.roll = sg(var8) * 80;
            var5.arm[var8] = var10;
        }

        return var5;
    }

    void update(double var1) {
        this.t += var1;
        double var3 = Math.abs(this.v);
        if (this.state.equals("move")) {
            this.phase = (this.phase + Math.signum(this.v) * var1 * var3 / stride(var3)) % 1.0;
            if (this.phase < 0.0) {
                this.phase++;
            }
        }

        this.rel = null;
        boolean var6 = this.state.equals("vanilla") && this.vanilla != null;
        this.clip = null;
        GothicRig.Pose var5;
        if (var6) {
            var5 = this.vanilla.copy();
            if (this.weapon != null) {
                GothicRig.Clip var7 = idle(this.t);
                this.holdPose(var7);
                this.solveInto(var7);

                for (int var8 = 0; var8 < 2; var8++) {
                    int var9 = 3 + var8;
                    if (this.carried(var8)) {
                        var5.q[var9].set(this.solved.q[var9]);
                        var5.sl[var8].set(this.solved.sl[var8]);
                        var5.roll[var8] = this.solved.roll[var8];
                        var5.curl[var8] = this.solved.curl[var8];
                    }
                }
            }
        } else {
            switch (this.state) {
                case "move":
                    this.clip = gait(this.phase, var3);
                    break;
                case "air":
                    this.clip = air(this.t, this.vy);
                    break;
                case "fly":
                    this.clip = fly(this.t, this.ff, this.flapPh);
                    break;
                case "sit":
                    this.clip = this.drive();
                    break;
                case "emote":
                    this.clip = this.emote != null ? this.emote : idle(this.t);
                    break;
                default:
                    this.clip = idle(this.t);
            }

            if (this.weapon != null
                    && !this.state.equals("emote")
                    && !this.state.equals("sit")) {
                this.holdPose(this.clip);
            }

            this.solveInto(this.clip);
            var5 = this.solved;
            if (this.lookWeight > 0.0) {
                Q var11 = var5.q[0].mul(var5.q[1]);
                Q var14 =
                        Q.yxz(
                                GMath.clamp(
                                        this.lookPitch, -Math.PI * 2.0 / 9.0, 0.6108652381980153),
                                GMath.clamp(this.lookYaw, -0.8726646259971648, 0.8726646259971648),
                                0.0);
                double[] var15 = this.clip.head;
                if (this.state.equals("idle")) {
                    var14 = var14.mul(GMath.e(var15[0] * 0.5, var15[1] * 0.3, 0.0));
                }

                var5.q[2].slerp(var11.inv().mul(var14), this.lookWeight);
            }
        }

        for (int var12 = 0; var12 < 2; var12++) {
            if (this.overK[var12] > 0.0 && this.over[var12] != null) {
                var5.q[3 + var12].slerp(this.over[var12], this.overK[var12]);
                var5.sl[var12].mul(1.0 - this.overK[var12]);
                var5.roll[var12] = var5.roll[var12] * (1.0 - this.overK[var12]);
            }
        }

        if (this.from != null && this.fade < 1.0) {
            this.fade = Math.min(1.0, this.fade + var1 / this.fd);
            this.pose = this.from.copy().mix(var5, GMath.smooth(0.0, 1.0, this.fade));
        } else {
            this.pose = var5;
        }

        this.apply(this.pose);
        this.cloth(var1);
        if (this.state.equals("fly")) {
            this.flapPh =
                    this.flapPh
                            + var1
                                    * (Math.PI * 2)
                                    * GMath.lerp(1.5, this.vy > 0.5 ? 2.0 : 0.55, this.ff);
        }
    }

    public boolean carried(int var1) {
        GothicRig.Hold var2 =
                this.weapon == null ? null : (GothicRig.Hold) this.hold.get(this.weapon);
        return var2 != null && (var2.two || var2.s == var1);
    }

    private void apply(GothicRig.Pose var1) {
        this.hips.p.set(var1.hip);
        this.hips.q.set(var1.q[0]);
        this.torso.q.set(var1.q[1]);
        this.head.q.set(var1.q[2]);
        this.head.p.set(this.head.rest).add(var1.hd);

        for (int var2 = 0; var2 < 2; var2++) {
            this.arm[var2].q.set(var1.q[3 + var2]);
            this.leg[var2].q.set(var1.q[5 + var2]);
            this.arm[var2].p.set(sh(var2)).add(var1.sl[var2]);
            this.arm[var2].p.x = this.arm[var2].p.x + sg(var2) * 0.006;
            this.leg[var2].p.set(sg(var2) * 2 * 0.05859375, 0.0, 0.0).add(var1.off[var2]);
            this.wrist[var2].q.set(GMath.e(0.0, var1.roll[var2], 0.0));
            this.claw[var2].q.set(Q.xyz(var1.curl[var2] * 58.0 * (Math.PI / 180.0), 0.0, 0.0));
            this.thumb[var2].q.set(
                    Q.xyz(
                            -(this.state.equals("emote")
                                            ? Math.max(1.5 * this.fade, var1.curl[var2])
                                            : var1.curl[var2])
                                    * 40.0
                                    * (Math.PI / 180.0),
                            0.0,
                            0.0));
        }
    }

    private static double hd(double var0, double var2) {
        return 0.156 * Math.cos(var0 * (Math.PI / 180.0))
                + (0.017 - var2) * Math.sin(var0 * (Math.PI / 180.0))
                - 0.117;
    }

    private static double push(double var0, double var2) {
        return Math.max(0.0, 0.04 - hd(var0, var2));
    }

    private static double clear(double var0, double var2, double var4, double var6) {
        return var0
                + Math.asin(
                                GMath.clamp(
                                        (var2 - hd(var0, var6) - push(var0, var6)) / var4,
                                        -0.2,
                                        0.95))
                        / (Math.PI / 180.0);
    }

    private static double ease(double[] var0, int var1, double var2, double var4, double var6) {
        double var8 = Double.isNaN(var0[var1]) ? var2 : var0[var1];
        return var0[var1] =
                Math.max(
                        var4,
                        GMath.damp(var8, Math.max(var2, var4), 14.0, var6 == 0.0 ? 1.0 : var6));
    }

    private static void slide(Node var0, double var1, int var3, boolean var4, double var5) {
        double var7 = var4 ? 0.0 : push(var1, var5);
        var0.p
                .set(var0.rest)
                .add(
                        GMath.v(
                                0.0,
                                Math.sin(var1 * (Math.PI / 180.0)) * var7,
                                -var3 * Math.cos(var1 * (Math.PI / 180.0)) * var7));
    }

    private void cloth(double var1) {
        boolean var3 = this.state.equals("sit");
        V var4 = this.hips.world.pos();
        Q var5 = Q.of(this.torso.fresh()).inv();
        double var6 = 0.0;
        if (this.last != null && var1 > 0.0) {
            V var8 = var4.copy().sub(this.last).mul(1.0 / var1).rot(var5);
            var6 = GMath.clamp(var8.z, -9.0, 9.0);
        }

        this.last = var4;
        this.cv = GMath.damp(this.cv, var6, 7.0, var1 == 0.0 ? 0.016 : var1);
        V var31 = GMath.v(0.0, -1.0, 0.0).rot(var5);
        double var9 = Math.atan2(-var31.z, -var31.y) / (Math.PI / 180.0);
        Q var11 = this.torso.q.inv();

        for (int var12 = 0; var12 < 2; var12++) {
            Q var13 = var11.mul(this.leg[var12].q);
            V var14 = GMath.v(0.0, -1.0, 0.0).rot(var13);
            double var15 = Math.atan2(-var14.z, -var14.y) / (Math.PI / 180.0);
            double var17 =
                    Math.sin(this.t * 7.0 + (var12 == 0 ? 0 : 2))
                            * Math.min(5.0, Math.abs(this.cv) * 0.9);
            double var19 = GMath.clamp(this.cv * 6.0, -34.0, 34.0);
            double var21 = var3 ? 0.0 : this.leg[var12].p.y;
            slide(this.flap[var12][0], var15, 1, var3, var21);
            slide(this.tail[var12][0], -var15, -1, var3, var21);
            double var23 =
                    var3
                            ? 107.0
                            : ease(
                                    this.f0,
                                    var12,
                                    var9 - var19 * 0.4 + var17 * 0.4,
                                    Math.max(
                                            Math.max(
                                                    clear(var15, 0.114, 0.2, var21),
                                                    clear(var15, 0.106, 0.125, var21)),
                                            1.0),
                                    var1);
            double var25 =
                    ease(
                            this.f1,
                            var12,
                            var9 * 0.6 - var19 * 0.7 + var17,
                            Math.max(var15 + 2.0, -40.0),
                            var1);
            this.flap[var12][0].q.set(Q.xyz(var23 * (Math.PI / 180.0), 0.0, 0.0));
            this.flap[var12][1].q.set(
                    Q.xyz(
                            (var3 ? -14.0 : Math.min(var25 - var23, 16.0)) * (Math.PI / 180.0),
                            0.0,
                            0.0));
            double var27 =
                    var3
                            ? 2.0
                            : ease(
                                    this.b0,
                                    var12,
                                    -var9 + var19 + var17 * 0.4,
                                    Math.max(clear(-var15, 0.036, 0.24, var21), 1.0),
                                    var1);
            double var29 =
                    ease(
                            this.b1,
                            var12,
                            -var9 + var19 * 1.5 + var17,
                            Math.max(-var15 + 2.0, -30.0),
                            var1);
            this.tail[var12][0].q.set(Q.xyz(-var27 * (Math.PI / 180.0), 0.0, 0.0));
            this.tail[var12][1].q.set(
                    Q.xyz(
                            -(var3 ? 0.0 : Math.min(var29 - var27, 30.0)) * (Math.PI / 180.0),
                            0.0,
                            0.0));
            this.tail[var12][1].visible = !var3;
            this.tail[var12][0].s.y = var3 ? 0.72 : 1.0;
        }
    }

    public void vanillaPose(double[][] var1) {
        GothicRig.Pose var2 = new GothicRig.Pose();
        M[] var3 = new M[6];

        for (int var4 = 0; var4 < 6; var4++) {
            var3[var4] = part(var1[var4]);
        }

        M var11 = var3[1].mul(M.of(GMath.v(0.0, -0.703125, 0.0), new Q()));
        var2.hip.set(var11.pos());
        var2.q[1] = Q.of(var11);
        M var5 = var11.inv();
        M var6 = var5.mul(var3[0]);
        var2.q[2] = Q.of(var6);
        var2.hd.set(var6.pos()).sub(this.head.rest);
        M var7 = M.of(var2.hip, new Q()).inv();

        for (int var8 = 0; var8 < 2; var8++) {
            M var9 = var5.mul(var3[2 + var8]);
            M var10 = var7.mul(var3[4 + var8]);
            var2.q[3 + var8] = Q.of(var9);
            var2.sl[var8].set(var9.pos()).sub(sh(var8));
            var2.q[5 + var8] = Q.of(var10);
            var2.off[var8].set(var10.pos()).sub(GMath.v(sg(var8) * 2 * 0.05859375, 0.0, 0.0));
            var2.curl[var8] = 0.3;
        }

        this.vanilla = var2;
    }

    public void clipPose(float[] var1) {
        M var2 = clipPart(var1, 0);
        M var3 = var2.inv();
        M var4 = var3.mul(clipPart(var1, 7));
        GothicRig.Pose var5 = new GothicRig.Pose();
        var5.hip.set(var2.pos());
        var5.q[1] = Q.of(var2);
        var5.q[2] = Q.of(var4);
        var5.hd.set(var4.pos()).sub(this.head.rest);
        M var6 = M.of(var5.hip, new Q()).inv();

        for (int var7 = 0; var7 < 2; var7++) {
            M var8 = var3.mul(limb(var1, var7 == 0 ? 14 : 22, 4.0, 6.0));
            M var9 = var6.mul(limb(var1, var7 == 0 ? 30 : 38, 6.0, 6.0));
            var5.q[3 + var7] = Q.of(var8);
            var5.sl[var7].set(var8.pos()).sub(sh(var7));
            var5.q[5 + var7] = Q.of(var9);
            var5.off[var7].set(var9.pos()).sub(GMath.v(sg(var7) * 2 * 0.05859375, 0.0, 0.0));
            var5.curl[var7] = 0.3;
        }

        this.vanilla = var5;
    }

    private static M clipPart(float[] var0, int var1) {
        return M.of(
                GMath.v(
                        -var0[var1] * 0.05859375,
                        var0[var1 + 1] * 0.05859375,
                        -var0[var1 + 2] * 0.05859375),
                new Q(-var0[var1 + 3], var0[var1 + 4], -var0[var1 + 5], var0[var1 + 6]).norm());
    }

    private static M limb(float[] var0, int var1, double var2, double var4) {
        M var6 = clipPart(var0, var1);
        double var7 = var0[var1 + 7] * (Math.PI / 180.0);
        V var9 = GMath.v(0.0, -var2 - var4 * Math.cos(var7), -var4 * Math.sin(var7)).norm();
        return var6.mul(M.of(new V(), Q.between(GMath.v(0.0, -1.0, 0.0), var9)));
    }

    private static M part(double[] var0) {
        Q var1 =
                Q.axis(GMath.v(0.0, 0.0, 1.0), var0[5])
                        .mul(Q.axis(GMath.v(0.0, 1.0, 0.0), -var0[4]))
                        .mul(Q.axis(GMath.v(1.0, 0.0, 0.0), -var0[3]));
        return M.of(
                GMath.v(-var0[0] * 0.05859375, (24.0 - var0[1]) * 0.05859375, var0[2] * 0.05859375),
                var1);
    }

    public void overrideArm(int var1, double var2, double var4, double var6, double var8) {
        this.over[var1] = part(new double[] {0.0, 0.0, 0.0, var2, var4, var6}).rot();
        this.overK[var1] = GMath.clamp(var8);
    }

    public double[] toVanilla(int var1) {
        return this.toVanilla(var1, this.root.world.inv());
    }

    public double[] toVanilla(int var1, M var2) {
        Node var3 =
                var1 == 0
                        ? this.head
                        : (var1 == 1
                                ? this.torso
                                : (var1 < 4 ? this.arm[var1 - 2] : this.leg[var1 - 4]));
        M var4 = var2.mul(var3.world);
        if (var1 == 1) {
            var4 = var4.mul(M.of(GMath.v(0.0, 0.703125, 0.0), new Q()));
        }

        double[] var5 = var4.e;
        double var6 = Math.asin(GMath.clamp(var5[2], -1.0, 1.0));
        double var8 = Math.atan2(-var5[6], var5[10]);
        double var10 = Math.atan2(var5[1], var5[0]);
        return new double[] {
            -var5[12] / 0.05859375,
            24.0 - var5[13] / 0.05859375,
            var5[14] / 0.05859375,
            var8,
            var6,
            var10
        };
    }

    static {
        for (String var3 : GothicData.WEAPON_PARTS) {
            String[] var4 = var3.split(" ");
            double[] var5 = new double[10];

            for (int var6 = 0; var6 < 10; var6++) {
                var5[var6] = Double.parseDouble(var4[var6 + 3]);
            }

            GothicRig.WeaponPart var7 = new GothicRig.WeaponPart();
            var7.part = var4[1];
            var7.set = var4[2];
            var7.local =
                    M.of(
                            GMath.v(var5[0], var5[1], var5[2]),
                            new Q(var5[3], var5[4], var5[5], var5[6]),
                            GMath.v(var5[7], var5[8], var5[9]));
            WEAPONS.computeIfAbsent(var4[0], var0 -> new ArrayList<>()).add(var7);
        }
    }

    static final class Arm {
        double[] e;
        double c;
        double r;
        V ikP;
        V ikA;
        boolean root;
        boolean tip;
        double roll = Double.NaN;
        double[] from;
        double k;
        M wm;

        Arm(double var1, double var3, double var5, double var7) {
            this.e = new double[] {var1, var3, var5};
            this.c = var7;
        }
    }

    static final class Clip {
        V hip = GMath.v(0.0, 0.703125, 0.0);
        double[] hipR = new double[] {0.0, 0.0, 0.0};
        double[] torso = new double[] {0.0, 0.0, 0.0};
        double[] head = new double[] {0.0, 0.0, 0.0};
        final GothicRig.Arm[] arm =
                new GothicRig.Arm[] {
                    new GothicRig.Arm(0.0, 0.0, 4.0, 0.3), new GothicRig.Arm(0.0, 0.0, 4.0, 0.3)
                };
        final double[][] leg = new double[][] {{0.0, 0.0, 0.0}, {0.0, 0.0, 0.0}};
        V[] off;
        boolean[] down;
    }

    static final class Hold {
        final double k;
        final double out;
        final boolean two;
        final int s;
        final double[] c;
        final double[] e;
        final double[] arm;
        double yaw = Double.NaN;
        double z = Double.NaN;
        double r;
        M rel;
        final V[] hc = new V[2];
        final V[] ha = new V[2];

        Hold(
                double var1,
                double var3,
                boolean var5,
                int var6,
                double[] var7,
                double[] var8,
                double[] var9) {
            this.k = var1;
            this.out = var3;
            this.two = var5;
            this.s = var6;
            this.c = var7;
            this.e = var8;
            this.arm = var9;
        }
    }

    static final class Pose {
        final Q[] q = new Q[7];
        final V hip = GMath.v(0.0, 0.703125, 0.0);
        final V hd = new V();
        final V[] sl = new V[] {new V(), new V()};
        final V[] off = new V[] {new V(), new V()};
        final double[] roll = new double[] {0.0, 0.0};
        final double[] curl = new double[] {0.3, 0.3};

        Pose() {
            for (int var1 = 0; var1 < 7; var1++) {
                this.q[var1] = new Q();
            }
        }

        GothicRig.Pose copy() {
            GothicRig.Pose var1 = new GothicRig.Pose();

            for (int var2 = 0; var2 < 7; var2++) {
                var1.q[var2].set(this.q[var2]);
            }

            var1.hip.set(this.hip);
            var1.hd.set(this.hd);

            for (int var3 = 0; var3 < 2; var3++) {
                var1.sl[var3].set(this.sl[var3]);
                var1.off[var3].set(this.off[var3]);
                var1.roll[var3] = this.roll[var3];
                var1.curl[var3] = this.curl[var3];
            }

            return var1;
        }

        GothicRig.Pose mix(GothicRig.Pose var1, double var2) {
            for (int var4 = 0; var4 < 7; var4++) {
                this.q[var4].slerp(var1.q[var4], var2);
            }

            this.hip.lerp(var1.hip, var2);
            this.hd.lerp(var1.hd, var2);

            for (int var5 = 0; var5 < 2; var5++) {
                this.sl[var5].lerp(var1.sl[var5], var2);
                this.off[var5].lerp(var1.off[var5], var2);
                this.roll[var5] = GMath.lerp(this.roll[var5], var1.roll[var5], var2);
                this.curl[var5] = GMath.lerp(this.curl[var5], var1.curl[var5], var2);
            }

            return this;
        }
    }

    private static final class Reach {
        Q q;
        V sl;
        double r;
    }

    private static final class Two {
        Q W;
        V C;
        V pos;
        V Cl;
    }

    static final class WeaponPart {
        String part;
        String set;
        M local;
    }
}
