package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.DoubleSupplier;
import dev.clarity.render.gothic.kit.GMath.M;
import dev.clarity.render.gothic.kit.GMath.Q;
import dev.clarity.render.gothic.kit.GMath.V;

public final class GothicFx {
    public final GothicFx.World world;
    public final GothicFx.Audio audio;
    public DoubleSupplier random;
    public double t;
    public final V cam = new V();
    public final GothicFx.Light[] lights = new GothicFx.Light[4];
    static final int EN = 1400;
    static final int FN = 130;
    static final int FP = 96;
    static final int SN = 34;
    static final int RN = 44;
    private final double[] ep = new double[4200];
    private final double[] ev = new double[4200];
    private final double[] el = new double[1400];
    private final double[] em = new double[1400];
    private final double[] ez = new double[1400];
    private final byte[] ek = new byte[1400];
    private int ei;
    private final double[][] fl = new double[130][9];
    int fi;
    private final double[][] pr = new double[96][8];
    private int pi;
    final GothicFx.Sprout[] sprouts;
    private int si;
    private final GothicFx.Halo[] halos;
    private final GothicFx.Puff[] puffs;
    final List<GothicFx.Ribbon> ribbons;
    private final double[] seeds;
    public float[] vertices;
    public int floats;
    public final List<GothicFx.Batch> batches;
    private final List<double[]> shades;

    public GothicFx(GothicFx.World var1, GothicFx.Audio var2) {
        for (double[] var6 : this.pr) {
            var6[4] = -99.0;
            var6[5] = 1.0;
        }

        this.sprouts = new GothicFx.Sprout[34];
        this.halos = new GothicFx.Halo[26];
        this.puffs = new GothicFx.Puff[30];
        this.ribbons = new ArrayList<>();
        this.seeds = new double[130];
        this.vertices = new float[16384];
        this.batches = new ArrayList<>();
        this.shades = new ArrayList<>();
        this.world = var1;
        this.audio = var2;
        SplittableRandom var7 = new SplittableRandom();
        this.random = var7::nextDouble;

        for (int var8 = 0; var8 < 4; var8++) {
            this.lights[var8] = new GothicFx.Light();
        }

        for (int var9 = 0; var9 < 34; var9++) {
            this.sprouts[var9] = new GothicFx.Sprout();
        }

        for (int var10 = 0; var10 < 26; var10++) {
            this.halos[var10] = new GothicFx.Halo();
        }

        for (int var11 = 0; var11 < 30; var11++) {
            this.puffs[var11] = new GothicFx.Puff();
        }
    }

    double rnd() {
        return this.random.getAsDouble();
    }

    double rnd(double var1) {
        return var1 * this.random.getAsDouble();
    }

    double rnd(double var1, double var3) {
        return var3 + (var1 - var3) * this.random.getAsDouble();
    }

    void sound(String var1, V var2, double var3, double var5) {
        this.audio.play(var1, var2, var3, var5);
    }

    GothicFx.Ribbon ribbon(boolean var1) {
        GothicFx.Ribbon var2 = new GothicFx.Ribbon(var1);
        this.ribbons.add(var2);
        return var2;
    }

    void ember(V var1, V var2, double var3, double var5, int var7) {
        int var8 = this.ei = (this.ei + 1) % 1400;
        this.ep[var8 * 3] = var1.x;
        this.ep[var8 * 3 + 1] = var1.y;
        this.ep[var8 * 3 + 2] = var1.z;
        this.ev[var8 * 3] = var2.x;
        this.ev[var8 * 3 + 1] = var2.y;
        this.ev[var8 * 3 + 2] = var2.z;
        this.el[var8] = this.em[var8] = var3;
        this.ez[var8] = var5;
        this.ek[var8] = (byte) var7;
    }

    void flame(V var1, V var2, double var3, double var5, double var7, int var9) {
        if (this.fi < 130 && !(var5 < 0.02)) {
            double[] var10 = this.fl[this.fi++];
            var10[0] = var1.x;
            var10[1] = var1.y;
            var10[2] = var1.z;
            var10[3] = var3;
            var10[4] = var2.x;
            var10[5] = var2.y;
            var10[6] = var2.z;
            var10[7] = var9;
            var10[8] = var5;
            this.seeds[this.fi - 1] = var7;
        }
    }

    void halo(V var1, V var2, double var3, double var5, double var7) {
        for (GothicFx.Halo var12 : this.halos) {
            if (var12.t >= var12.l) {
                var12.t = 0.0;
                var12.l = var5;
                var12.s = var3;
                var12.c = var7;
                var12.p = var1.copy();
                var12.q =
                        Q.between(GMath.v(0.0, 0.0, 1.0), var2)
                                .mul(Q.axis(GMath.v(0.0, 0.0, 1.0), this.rnd(Math.PI * 2)));
                return;
            }
        }
    }

    void puff(V var1, V var2, double var3, double var5, double var7) {
        for (GothicFx.Puff var12 : this.puffs) {
            if (var12.t >= var12.l) {
                var12.t = 0.0;
                var12.l = var5;
                var12.s = var3;
                var12.o = var7;
                var12.r = this.rnd(Math.PI * 2);
                var12.v.set(var2);
                var12.p = var1.copy();
                return;
            }
        }
    }

    void print(V var1, double var2, int var4, double var5) {
        double[] var7 = this.pr[this.pi = (this.pi + 1) % 96];
        var7[0] = var1.x;
        var7[1] = var1.y + 0.006;
        var7[2] = var1.z;
        var7[3] = var2;
        var7[4] = this.t;
        var7[5] = var5;
        var7[6] = var4;
        var7[7] = 0.0;
    }

    void sprout(V var1) {
        GothicFx.Sprout var2 = this.sprouts[this.si = (this.si + 1) % 34];
        var2.t = this.t;
        var2.p = var1.copy();
        var2.r = this.rnd(Math.PI * 2);
        var2.s = this.rnd(1.25, 0.7);
        var2.l = this.rnd(3.4, 2.4);
    }

    void burst(V var1, int var2, double var3) {
        for (int var5 = 0; var5 < var2; var5++) {
            double var6 = this.rnd(Math.PI * 2);
            double var8 = this.rnd(var3, 0.3 * var3);
            this.ember(
                    var1.copy().add(GMath.v(Math.cos(var6) * 0.3, 0.05, Math.sin(var6) * 0.3)),
                    GMath.v(Math.cos(var6) * var8, this.rnd(1.6, 0.1), Math.sin(var6) * var8),
                    this.rnd(1.1, 0.4),
                    this.rnd(0.022, 0.008),
                    this.rnd() < 0.6 ? 1 : 0);
        }
    }

    void ribUp(GothicFx.Ribbon var1, V var2, V var3, double var4, double var6, boolean var8) {
        ArrayDeque<double[]> var9 = var1.p;
        var1.life = var6;
        if (var8) {
            double[] var10 = (double[]) var9.peekFirst();
            double var11 =
                    var10 == null ? 0.0 : var2.distance(GMath.v(var10[0], var10[1], var10[2]));
            if (var10 != null && !(var11 > 0.1) && !(var10[9] > 0.0)) {
                var10[0] = var2.x;
                var10[1] = var2.y;
                var10[2] = var2.z;
                var10[3] = var3.x;
                var10[4] = var3.y;
                var10[5] = var3.z;
                var10[6] = this.t;
            } else {
                var1.d = var1.d + (var10 != null && var10[9] == 0.0 ? var11 : 0.0);
                var9.addFirst(
                        new double[] {
                            var2.x, var2.y, var2.z, var3.x, var3.y, var3.z, this.t, var1.d, var4,
                            0.0
                        });
            }
        } else if (!var9.isEmpty() && ((double[]) var9.peekFirst())[9] == 0.0) {
            ((double[]) var9.peekFirst())[9] = 1.0;
        }

        while (var9.size() > 44
                || !var9.isEmpty() && this.t - ((double[]) var9.peekLast())[6] > var6) {
            var9.removeLast();
        }
    }

    void begin(double var1) {
        this.t += var1;
        this.fi = 0;
    }

    void step(double var1) {
        for (GothicFx.Sprout var6 : this.sprouts) {
            double var7 = (this.t - var6.t) / var6.l;
            if (!(var7 > 1.02) && !(var7 < 0.0) && var6.p != null) {
                double var9 =
                        GMath.smooth(0.0, 0.1, var7)
                                * (1.0 + 0.25 * Math.sin(GMath.clamp(var7 / 0.14) * Math.PI));
                double var11 = GMath.smooth(0.72, 1.0, var7);
                double var13 = var6.s * var9 * (1.0 - var11 * 0.25);
                var6.model =
                        M.of(
                                GMath.v(var6.p.x, var6.p.y - 0.14 * var11, var6.p.z),
                                Q.axis(GMath.v(0.0, 1.0, 0.0), var6.r + var9 * 0.8),
                                GMath.v(var13, var13 * (1.0 - var11 * 0.6), var13));
                if (var11 > 0.0 && this.rnd() < var1 * 9.0) {
                    this.ember(
                            GMath.v(var6.p.x, var6.p.y + 0.07, var6.p.z),
                            GMath.v(this.rnd(0.1, -0.1), this.rnd(0.4, 0.1), this.rnd(0.1, -0.1)),
                            this.rnd(0.8, 0.3),
                            0.009,
                            1);
                }
            } else {
                var6.model = null;
            }
        }

        for (GothicFx.Halo var24 : this.halos) {
            if (var24.t < var24.l) {
                var24.t += var1;
            }
        }

        for (GothicFx.Puff var25 : this.puffs) {
            if (var25.t < var25.l) {
                var25.t += var1;
                var25.p.add(var25.v, var1);
            }
        }

        for (int var17 = 0; var17 < 1400; var17++) {
            if (!(this.el[var17] <= 0.0)) {
                this.el[var17] = this.el[var17] - var1;
                int var20 = var17 * 3;
                boolean var23 = this.ek[var17] != 0;
                double var26 = Math.exp(-var1 * (var23 ? 1.4 : 2.2));
                this.ev[var20] =
                        this.ev[var20] * var26
                                + (var23 ? Math.sin(this.t * 3.0 + var17) * 0.35 * var1 : 0.0);
                this.ev[var20 + 1] = this.ev[var20 + 1] * var26 + (var23 ? 0.55 : -4.5) * var1;
                this.ev[var20 + 2] =
                        this.ev[var20 + 2] * var26
                                + (var23
                                        ? Math.cos(this.t * 2.6 + var17 * 1.7) * 0.35 * var1
                                        : 0.0);

                for (int var8 = 0; var8 < 3; var8++) {
                    this.ep[var20 + var8] = this.ep[var20 + var8] + this.ev[var20 + var8] * var1;
                }
            }
        }
    }

    public boolean quiet() {
        if (this.fi > 0) {
            return false;
        }

        for (double var4 : this.el) {
            if (var4 > 0.0) {
                return false;
            }
        }

        for (GothicFx.Halo var20 : this.halos) {
            if (var20.t < var20.l) {
                return false;
            }
        }

        for (GothicFx.Puff var21 : this.puffs) {
            if (var21.t < var21.l) {
                return false;
            }
        }

        for (GothicFx.Sprout var22 : this.sprouts) {
            if (var22.model != null) {
                return false;
            }
        }

        for (double[] var23 : this.pr) {
            if (this.t - var23[4] < var23[5]) {
                return false;
            }
        }

        for (GothicFx.Ribbon var15 : this.ribbons) {
            if (var15.p.size() > 1) {
                return false;
            }
        }

        return true;
    }

    private void vert(
            double var1,
            double var3,
            double var5,
            double var7,
            double var9,
            double var11,
            double var13,
            double var15) {
        if (this.floats + 8 > this.vertices.length) {
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
        }

        float[] var17 = this.vertices;
        int var18 = this.floats;
        this.floats += 8;
        var17[var18] = (float) var1;
        var17[var18 + 1] = (float) var3;
        var17[var18 + 2] = (float) var5;
        var17[var18 + 3] = (float) var7;
        var17[var18 + 4] = (float) var9;
        var17[var18 + 5] = (float) var11;
        var17[var18 + 6] = (float) var13;
        var17[var18 + 7] = (float) var15;
    }

    private void close(GothicFx.Kind var1, int var2) {
        int var3 = this.floats / 32;
        if (var3 > var2) {
            this.batches.add(new GothicFx.Batch(var1, var2, var3 - var2));
        }
    }

    public void shade(V var1, double var2, double var4, double var6, double var8, boolean var10) {
        if (var8 > 0.01) {
            this.shades.add(
                    new double[] {
                        var1.x, var1.y, var1.z, var2, var4, var6, var8, var10 ? 2.0 : 1.0
                    });
        }
    }

    private void shades(V var1) {
        for (double[] var3 : this.shades) {
            double var4 = Math.cos(var3[3]);
            double var6 = Math.sin(var3[3]);
            double var8 = Math.abs(var4) * var3[4] + Math.abs(var6) * var3[5];
            double var10 = Math.abs(var6) * var3[4] + Math.abs(var4) * var3[5];

            for (int var12 = (int) Math.floor(var3[0] - var8);
                    var12 <= Math.floor(var3[0] + var8);
                    var12++) {
                for (int var13 = (int) Math.floor(var3[2] - var10);
                        var13 <= Math.floor(var3[2] + var10);
                        var13++) {
                    double var14 = Math.max(var12, var3[0] - var8);
                    double var16 = Math.min(var12 + 1, var3[0] + var8);
                    double var18 = Math.max(var13, var3[2] - var10);
                    double var20 = Math.min(var13 + 1, var3[2] + var10);
                    double var22 =
                            this.world.ground(
                                    (var14 + var16) / 2.0,
                                    (var18 + var20) / 2.0,
                                    var3[1] + 0.3,
                                    0.01);
                    double var24 =
                            var3[6] * GMath.clamp(1.0 - Math.max(0.0, var3[1] - var22) / 4.0);
                    if (!(var24 < 0.01)) {
                        for (int var26 = 0; var26 < 4; var26++) {
                            double var27 = var26 != 1 && var26 != 2 ? var14 : var16;
                            double var29 = var26 > 1 ? var20 : var18;
                            double var31 = var27 - var3[0];
                            double var33 = var29 - var3[2];
                            this.vert(
                                    var27 - var1.x,
                                    var22 + 0.012 - var1.y,
                                    var29 - var1.z,
                                    (var31 * var4 - var33 * var6) / var3[4] * 0.5 + 0.5,
                                    (var31 * var6 + var33 * var4) / var3[5] * 0.5 + 0.5,
                                    0.0,
                                    var24,
                                    var3[7]);
                        }
                    }
                }
            }
        }

        this.shades.clear();
    }

    public void build(V var1, V var2, V var3, double var4) {
        this.floats = 0;
        this.batches.clear();
        V var6 = var3.cross(var2);
        int var7 = this.floats / 32;
        this.shades(var1);
        this.close(GothicFx.Kind.SMOKE, var7);
        var7 = this.floats / 32;

        for (double[] var11 : this.pr) {
            double var12 = (this.t - var11[4]) / var11[5];
            if (!(var12 > 1.0) && !(var12 < 0.0)) {
                double var14 = Math.cos(var11[3]);
                double var16 = Math.sin(var11[3]);

                for (int var18 = 0; var18 < 4; var18++) {
                    int var19 = var18 != 1 && var18 != 2 ? -1 : 1;
                    int var20 = var18 > 1 ? 1 : -1;
                    double var21 = var19 * 0.16 * var11[6];
                    double var23 = var20 * 0.19;
                    this.vert(
                            var11[0] + var21 * var14 + var23 * var16 - var1.x,
                            var11[1] - var1.y,
                            var11[2] - var21 * var16 + var23 * var14 - var1.z,
                            var19 * 0.5 + 0.5,
                            var20 * 0.5 + 0.5,
                            var12,
                            var11[7],
                            var11[4] % 100.0);
                }
            }
        }

        this.close(GothicFx.Kind.PRINT, var7);
        var7 = this.floats / 32;

        for (GothicFx.Puff var53 : this.puffs) {
            if (!(var53.t >= var53.l)) {
                double var57 = GMath.clamp(var53.t / var53.l);
                double var62 = var53.s * (1.0 + 1.6 * var57);
                double var68 = var53.r + var57 * 0.5;
                double var73 = Math.cos(var68);
                double var78 = Math.sin(var68);
                int var22 = Math.min(7, (int) Math.floor(var57 * 8.0));

                for (int var83 = 0; var83 < 4; var83++) {
                    double var24 = var83 != 1 && var83 != 2 ? -0.5 : 0.5;
                    double var26 = var83 > 1 ? 0.5 : -0.5;
                    double var28 = (var24 * var73 - var26 * var78) * var62;
                    double var30 = (var24 * var78 + var26 * var73) * var62;
                    this.vert(
                            var53.p.x + var2.x * var28 + var3.x * var30 - var1.x,
                            var53.p.y + var2.y * var28 + var3.y * var30 - var1.y,
                            var53.p.z + var2.z * var28 + var3.z * var30 - var1.z,
                            (var24 + 0.5) / 4.0 + var22 % 4 / 4.0,
                            (var26 + 0.5) / 2.0 + var22 / 4 / 2.0,
                            0.35,
                            var53.o * (1.0 - var57),
                            0.0);
                }
            }
        }

        this.close(GothicFx.Kind.SMOKE, var7);
        var7 = this.floats / 32;

        for (GothicFx.Ribbon var44 : this.ribbons) {
            int var49 = var44.p.size();
            if (var49 >= 2) {
                double[] var54 = null;
                double var58 = 0.0;
                int var63 = 0;

                for (double[] var69 : var44.p) {
                    double var17 = Math.min(1.0, (this.t - var69[6]) / var44.life);
                    double var76 = var63 < var49 - 1 && !(var69[9] > 0.0) ? var17 : 1.0;
                    if (var54 != null) {
                        double var80 =
                                var54[8]
                                        * (var44.flat
                                                ? 1.0
                                                : slim(var54, var1)
                                                        * (0.35
                                                                + 1.5
                                                                        * Math.min(
                                                                                1.0,
                                                                                (this.t - var54[6])
                                                                                        / var44.life)));
                        double var84 =
                                var69[8]
                                        * (var44.flat
                                                ? 1.0
                                                : slim(var69, var1) * (0.35 + 1.5 * var17));
                        double var25 = var44.flat ? 1.0 : 0.0;
                        this.rv(var54, -var80, var58, 0.0, var25, var1);
                        this.rv(var69, -var84, var76, 0.0, var25, var1);
                        this.rv(var69, var84, var76, 1.0, var25, var1);
                        this.rv(var54, var80, var58, 1.0, var25, var1);
                    }

                    var54 = var69;
                    var58 = var76;
                    var63++;
                }
            }
        }

        this.close(GothicFx.Kind.RIBBON, var7);
        var7 = this.floats / 32;

        for (int var40 = 0; var40 < this.fi; var40++) {
            double[] var45 = this.fl[var40];
            V var50 = GMath.v(var45[4], var45[5], var45[6]);
            V var55 = var50.copy().norm();
            V var59 = GMath.v(var1.x - var45[0], var1.y - var45[1], var1.z - var45[2]);
            V var13 = var55.cross(var59).norm().mul(var45[3]);

            for (int var64 = 0; var64 < 4; var64++) {
                double var67 = var64 != 1 && var64 != 2 ? -0.5 : 0.5;
                double var72 = var64 > 1 ? 1.0 : 0.0;
                this.vert(
                        var45[0] + var50.x * var72 + var13.x * var67 - var1.x,
                        var45[1] + var50.y * var72 + var13.y * var67 - var1.y,
                        var45[2] + var50.z * var72 + var13.z * var67 - var1.z,
                        var67 + 0.5,
                        var72,
                        this.seeds[var40],
                        var45[8],
                        var45[7]);
            }
        }

        this.close(GothicFx.Kind.FLAME, var7);
        var7 = this.floats / 32;

        for (int var41 = 0; var41 < 1400; var41++) {
            if (!(this.el[var41] <= 0.0)) {
                int var46 = var41 * 3;
                double var51 = GMath.clamp(this.el[var41] / this.em[var41]);
                double var60 = var51 * var51;
                double var65 = this.ep[var46] - var1.x;
                double var70 = this.ep[var46 + 1] - var1.y;
                double var74 = this.ep[var46 + 2] - var1.z;
                double var79 = var65 * var6.x + var70 * var6.y + var74 * var6.z;
                if (!(var79 < 0.02)) {
                    double var82 =
                            GMath.clamp(
                                    this.ez[var41]
                                            * (0.35 + 0.65 * var51)
                                            * var4
                                            / Math.max(0.05, var79),
                                    1.0,
                                    60.0);
                    double var86 = var82 * var79 / var4 / 2.0;

                    for (int var87 = 0; var87 < 4; var87++) {
                        double var27 = var87 != 1 && var87 != 2 ? -1.0 : 1.0;
                        double var29 = var87 > 1 ? 1.0 : -1.0;
                        this.vert(
                                var65 + (var2.x * var27 + var3.x * var29) * var86,
                                var70 + (var2.y * var27 + var3.y * var29) * var86,
                                var74 + (var2.z * var27 + var3.z * var29) * var86,
                                var27 * 0.5 + 0.5,
                                0.5 - var29 * 0.5,
                                1.2 * var51 + 0.25,
                                0.9 * var60,
                                0.55 * var60 * var51);
                    }
                }
            }
        }

        this.close(GothicFx.Kind.EMBER, var7);
        var7 = this.floats / 32;

        for (GothicFx.Halo var56 : this.halos) {
            if (!(var56.t >= var56.l)) {
                double var61 = GMath.clamp(var56.t / var56.l);
                double var66 = var56.s * 2.0 * (0.18 + 0.82 * (1.0 - Math.pow(1.0 - var61, 2.6)));
                double var71 = var56.c * 1.5 * Math.pow(1.0 - var61, 1.6);

                for (int var75 = 0; var75 < 4; var75++) {
                    double var77 = var75 != 1 && var75 != 2 ? -0.5 : 0.5;
                    double var81 = var75 > 1 ? 0.5 : -0.5;
                    V var85 = GMath.v(var77 * var66, var81 * var66, 0.0).rot(var56.q).add(var56.p);
                    this.vert(
                            var85.x - var1.x,
                            var85.y - var1.y,
                            var85.z - var1.z,
                            var77 + 0.5,
                            var81 + 0.5,
                            var71,
                            0.0,
                            0.0);
                }
            }
        }

        this.close(GothicFx.Kind.HALO, var7);
    }

    private static double slim(double[] var0, V var1) {
        return GMath.clamp(
                (Math.sqrt(
                                        (var0[0] - var1.x) * (var0[0] - var1.x)
                                                + (var0[1] - var1.y) * (var0[1] - var1.y)
                                                + (var0[2] - var1.z) * (var0[2] - var1.z))
                                - 0.6)
                        / 6.0);
    }

    private void rv(double[] var1, double var2, double var4, double var6, double var8, V var10) {
        this.vert(
                var1[0] + var1[3] * var2 - var10.x,
                var1[1] + var1[4] * var2 - var10.y,
                var1[2] + var1[5] * var2 - var10.z,
                var4,
                var6,
                var1[7] % 1000.0,
                var8,
                0.0);
    }

    public interface Audio {
        void play(String var1, V var2, double var3, double var5);

        void loop(String var1, V var2, double var3, double var5);

        void stop(String var1);
    }

    public static final class Batch {
        public final GothicFx.Kind kind;
        public final int first;
        public final int quads;

        Batch(GothicFx.Kind var1, int var2, int var3) {
            this.kind = var1;
            this.first = var2;
            this.quads = var3;
        }
    }

    private static final class Halo {
        double t = 9.0;
        double l = 1.0;
        double s;
        double c;
        V p;
        Q q;
    }

    public enum Kind {
        PRINT,
        SMOKE,
        RIBBON,
        FLAME,
        EMBER,
        HALO;

        private static GothicFx.Kind[] $values() {
            return new GothicFx.Kind[] {PRINT, SMOKE, RIBBON, FLAME, EMBER, HALO};
        }

    }

    public static final class Light {
        public final V p = GMath.v(0.0, -99.0, 0.0);
        public double radius = 1.0;
        public double power;

        void set(V var1, double var2, double var4) {
            this.p.set(var1);
            this.radius = var2;
            this.power = var4 * 1.5;
        }

        void off() {
            this.p.set(0.0, -99.0, 0.0);
            this.radius = 1.0;
            this.power = 0.0;
        }
    }

    private static final class Puff {
        double t = 9.0;
        double l = 1.0;
        double s;
        double o;
        double r;
        V p;
        final V v = new V();
    }

    static final class Ribbon {
        final boolean flat;
        private final ArrayDeque<double[]> p = new ArrayDeque<>();
        private double d;
        private double life = 1.0;

        Ribbon(boolean var1) {
            this.flat = var1;
        }
    }

    public static final class Sprout {
        double t = -99.0;
        double r;
        double s;
        double l = 1.0;
        V p;
        M model;
    }

    public interface World {
        boolean solid(double var1, double var3, double var5);

        double ground(double var1, double var3, double var5, double var7);
    }
}
