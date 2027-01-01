package dev.clarity.render.worldfx;

import java.util.Arrays;

public final class WeaponView {
    static final double[] AX = new double[] {1.0, 0.0, 0.0};
    static final double[] AY = new double[] {0.0, 1.0, 0.0};
    static final double[] AZ = new double[] {0.0, 0.0, 1.0};
    public static final WeaponView.Hold KARAMBIT = karambit();
    public static final WeaponView.Hold BUTTERFLY =
            WeaponView.Hold.of(
                            v(-0.58, 0.79, 0.2),
                            v(-0.79, -0.58, -0.1),
                            0.5,
                            v(0.35, -0.22, 0.62),
                            v(0.8, -1.0, -0.1))
                    .third(v(-0.02, 0.98, 0.18), v(0.3, 0.1, 0.9), v(0.0, 0.0, 0.0), 0.72, false)
                    .folds();
    public static final WeaponView.Hold ROBLOX =
            WeaponView.Hold.of(
                            v(0.0, 1.0, 0.0),
                            v(0.0, 0.0, 1.0),
                            0.52,
                            v(0.36, -0.32, 0.8),
                            v(0.36, -0.32, -0.2))
                    .third(v(0.0, 1.0, 0.0), v(0.0, 0.0, 1.0), v(0.0, 0.0, 0.0), 0.8, false)
                    .reach()
                    .chop();
    public static final WeaponView.Hold PISTOL =
            WeaponView.Hold.of(
                            v(0.02, 1.0, 0.02),
                            v(-0.05, 0.0, 1.0),
                            0.54,
                            v(0.2, -0.355, 0.92),
                            v(0.5, -0.68, -0.1))
                    .support(v(0.075, -0.385, 0.95), v(-0.44, -0.7, -0.1))
                    .muzzle(0.008, 0.383, 0.765)
                    .third(v(0.0, 1.0, 0.0), v(0.0, 0.0, 1.0), v(0.0, 0.0, 0.0), 0.62, false)
                    .reach();
    public static final WeaponView.Hold PISTOL_DUAL =
            WeaponView.Hold.of(
                            v(-0.03, 1.0, 0.02),
                            v(0.03, 0.0, 1.0),
                            0.54,
                            v(0.42, -0.355, 0.92),
                            v(0.66, -0.66, -0.1))
                    .muzzle(0.008, 0.383, 0.765)
                    .third(v(0.0, 1.0, 0.0), v(0.0, 0.0, 1.0), v(0.0, 0.0, 0.0), 0.62, false)
                    .reach();
    static final double[] PIN_HOLD = new double[] {0.0, 0.2775, 0.014};
    static final double[] PIN_SWING = new double[] {0.0, 0.305, -0.0495};
    public static final double SLASH_LEN = 0.08;
    static final double SPIN_TURNS = 2.0;
    static final double SPIN_SHIFT = 0.15;

    private WeaponView() {}

    public static double[] v(double d, double e, double f) {
        return new double[] {d, e, f};
    }

    static double dot(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1] + d[2] * e[2];
    }

    static double[] cross(double[] d, double[] e) {
        return v(d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]);
    }

    static double[] add(double[] d, double[] e, double f) {
        return v(d[0] + e[0] * f, d[1] + e[1] * f, d[2] + e[2] * f);
    }

    static double[] sub(double[] d, double[] e) {
        return v(d[0] - e[0], d[1] - e[1], d[2] - e[2]);
    }

    static double[] mul(double[] d, double e) {
        return v(d[0] * e, d[1] * e, d[2] * e);
    }

    static double len(double[] d) {
        return Math.sqrt(dot(d, d));
    }

    static double[] norm(double[] d) {
        double e = len(d);
        return e < 1.0E-9 ? v(0.0, 1.0, 0.0) : mul(d, 1.0 / e);
    }

    static double clamp(double d, double e, double f) {
        return d < e ? e : Math.min(d, f);
    }

    static double sm(double d, double e, double f) {
        double g = clamp((f - d) / (e - d), 0.0, 1.0);
        return g * g * (3.0 - 2.0 * g);
    }

    static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    static double[] perp(double[] d, double[] e) {
        return norm(add(d, e, -dot(d, e)));
    }

    static double[] rot(double[] d, double[] e, double f) {
        if (f == 0.0) {
            return (double[]) d.clone();
        }

        double g = Math.cos(f);
        double h = Math.sin(f);
        double i = dot(e, d);
        double[] j = cross(e, d);
        return v(
                d[0] * g + j[0] * h + e[0] * i * (1.0 - g),
                d[1] * g + j[1] * h + e[1] * i * (1.0 - g),
                d[2] * g + j[2] * h + e[2] * i * (1.0 - g));
    }

    private static WeaponView.Hold karambit() {
        double[] d = norm(v(0.948, -0.318, 0.09));
        double[] e = perp(v(-0.318, -0.948, -0.18), d);
        double[] f = norm(v(-0.02, 0.98, 0.18));
        double[] g = perp(v(0.62, 0.15, -0.77), f);
        WeaponView.Hold hold =
                new WeaponView.Hold(
                        cross(e, d),
                        e,
                        d,
                        v(0.5, 1.8, -0.66),
                        v(0.5, 1.78, -0.61),
                        0.3,
                        v(0.3, -0.17, 0.62),
                        v(0.8, -1.0, -0.1),
                        norm(v(-0.05, -0.06, 1.0)));
        hold.tpX = cross(g, f);
        hold.tpY = g;
        hold.tpZ = f;
        hold.tpGrip = v(0.49, 1.97, -0.08);
        hold.tpScale = 0.3;
        return hold;
    }

    static double[] rotMc(double[] d, double e, double f, double g, boolean bl) {
        double[] h = d;
        if (bl) {
            h = rot(h, AZ, Math.toRadians(g));
            h = rot(h, AX, Math.toRadians(-e));
            h = rot(h, AY, Math.toRadians(-f));
        } else {
            h = rot(h, AY, Math.toRadians(-f));
            h = rot(h, AX, Math.toRadians(-e));
            h = rot(h, AZ, Math.toRadians(g));
        }

        return h;
    }

    public static WeaponView.Xf hand(
            WeaponView.Hold hold,
            double[] d,
            double[] e,
            double[] f,
            double[] g,
            boolean bl,
            double h) {
        double[] i = hold.tpX;
        double[] j = hold.tpY;
        double[] k = hold.tpZ;
        if (!bl) {
            i = v(-i[0], i[1], i[2]);
            j = v(-j[0], j[1], j[2]);
            k = v(-k[0], k[1], k[2]);
        }

        double l = hold.tpScale * h;
        WeaponView.Xf xf = new WeaponView.Xf();
        xf.x = toWorldLocal(i, e, g, f, l);
        xf.y = toWorldLocal(j, e, g, f, l);
        xf.z = toWorldLocal(k, e, g, f, l);
        double[] m = xf.apply(hold.tpGrip);
        xf.o = sub(add(d, f, 0.07), m);
        return xf;
    }

    static double[] toWorldLocal(double[] d, double[] e, double[] f, double[] g, double h) {
        return v(
                (e[0] * d[0] + f[0] * d[1] - g[0] * d[2]) * h,
                (e[1] * d[0] + f[1] * d[1] - g[1] * d[2]) * h,
                (e[2] * d[0] + f[2] * d[1] - g[2] * d[2]) * h);
    }

    public static final class FirstPerson {
        double slashT = -1.0;
        double equip = 0.0;
        double side = 1.0;
        double sx;
        double svx;
        double sy;
        double svy;
        double ly;
        double lvy;
        public double swayAmount = 1.0;
        public double userScale = 1.0;
        public double swingSpeed = 1.0;
        public boolean leftHanded;
        public boolean paired;
        public float[] inspect;
        public double spinT = -1.0;
        double spin;
        double spinV;
        double pres;
        double presV;
        public double foldT = -1.0;
        public double rate = 1.0;
        double foldA;
        double foldAv;
        double foldB;
        double foldBv;
        double foldRoll;
        double foldRollV;
        double foldPres;
        double foldPresV;
        double foldKick;
        double foldKickV;
        double torqueA;
        double torqueB;
        double clock;
        final double[] palm = new double[6];
        final double[] palmV = new double[6];
        double strikeT = 9.0;
        double strike;
        double strikeV;
        double trail;
        double trailV;
        private static final double[][] PALM =
                new double[][] {
                    {0.0, -0.07, 0.05, 0.01, 0.0, -8.0, 12.0},
                    {0.11, -0.08, 0.04, 0.01, -4.0, -10.0, 24.0},
                    {0.17, -0.07, 0.07, 0.02, 4.0, -6.0, -20.0},
                    {0.4, -0.08, 0.05, 0.02, 0.0, -10.0, -30.0},
                    {0.47, -0.07, 0.08, 0.02, -6.0, -4.0, 22.0},
                    {0.72, -0.08, 0.05, 0.02, 2.0, -8.0, 30.0},
                    {0.79, -0.07, 0.07, 0.02, 5.0, -12.0, -16.0},
                    {0.98, -0.07, 0.05, 0.01, 0.0, -8.0, -24.0},
                    {1.05, -0.05, 0.06, 0.01, -5.0, -2.0, 14.0},
                    {1.3, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0}
                };
        public final WeaponView.Xf xf = new WeaponView.Xf();
        public WeaponView.Hold hold = WeaponView.KARAMBIT;
        public double[] fist;
        public double[] shoulder;
        public double[] fist2;
        public double[] shoulder2;
        public double sinceShot;
        double kick;
        double kickV;
        public boolean visible;

        public FirstPerson() {
            this.fist = (double[]) WeaponView.KARAMBIT.fist.clone();
            this.shoulder = (double[]) WeaponView.KARAMBIT.shoulder.clone();
            this.sinceShot = 9.0;
        }

        public WeaponView.Xf blade() {
            return this.xf.turned(WeaponView.PIN_HOLD, this.foldA);
        }

        public WeaponView.Xf handle() {
            return this.blade().turned(WeaponView.PIN_SWING, this.foldB);
        }

        private static boolean shut(double d, double e) {
            return d > 0.15 + e && d < 0.46 + e || d > 0.78 + e && d < 1.04 + e;
        }

        private void stepFold(double d) {
            boolean bl = this.foldT >= 0.0;
            if (bl || this.foldPres != 0.0 || this.foldA != 0.0 || this.foldB != 0.0) {
                this.clock = bl ? WeaponView.clamp(this.foldT, 0.0, 1.0) * 1.6 : 9.0;
                int i = Math.max(1, (int) Math.ceil(d * this.rate / 0.0015));
                double e = d * this.rate / i;
                double[] f = null;

                for (double[] g : PALM) {
                    if (this.clock >= g[0]) {
                        f = g;
                    }
                }

                for (int l = 0; l < i; l++) {
                    boolean bl1 = bl && shut(this.clock, 0.0);
                    boolean bl2 =
                            bl
                                    && (shut(this.clock, 0.035)
                                            || this.clock > 1.24 && this.clock < 1.335);
                    double m = 1.0 - Math.exp(-e * 55.0);
                    this.torqueA = this.torqueA + ((bl1 ? 175 : -175) - this.torqueA) * m;
                    this.torqueB = this.torqueB + ((bl2 ? -205 : 205) - this.torqueB) * m;
                    double h = this.foldAv;
                    this.foldAv = this.foldAv + (this.torqueA - this.foldAv * 1.4) * e;
                    this.foldBv =
                            this.foldBv
                                    + (this.torqueB
                                                    - this.foldBv * 1.4
                                                    - (this.foldAv - h) / e * 0.1)
                                            * e;
                    this.foldA = this.foldA + this.foldAv * e;
                    this.foldB = this.foldB + this.foldBv * e;
                    if (this.foldA < 0.0) {
                        this.foldA = 0.0;
                        this.bump(this.foldAv);
                        this.foldAv *= -0.24;
                    }

                    if (this.foldA > Math.PI) {
                        this.foldA = Math.PI;
                        this.bump(this.foldAv);
                        this.foldAv *= -0.24;
                    }

                    if (this.foldB > 0.0) {
                        this.foldB = 0.0;
                        this.bump(this.foldBv);
                        this.foldBv *= -0.3;
                    }

                    if (this.foldB < -Math.PI) {
                        this.foldB = -Math.PI;
                        this.bump(this.foldBv);
                        this.foldBv *= -0.3;
                    }

                    this.foldKickV =
                            this.foldKickV
                                    + (-this.foldKick * 850.0
                                                    - this.foldKickV * 30.0
                                                    - (this.foldAv - h) / e * 0.085)
                                            * e;
                    this.foldKick = WeaponView.clamp(this.foldKick + this.foldKickV * e, -0.3, 0.3);
                    double j =
                            bl && this.clock > 0.5
                                    ? Math.PI * 2
                                    : (bl
                                            ? 0.0
                                            : Math.round(this.foldRoll / (Math.PI * 2))
                                                    * 2L
                                                    * Math.PI);
                    this.foldRollV =
                            this.foldRollV
                                    + ((j - this.foldRoll) * 100.0 - this.foldRollV * 14.2) * e;
                    this.foldRoll = this.foldRoll + this.foldRollV * e;
                    this.foldPresV =
                            this.foldPresV
                                    + (((bl && this.clock < 1.36 ? 1 : 0) - this.foldPres) * 170.0
                                                    - this.foldPresV * 22.0)
                                            * e;
                    this.foldPres = this.foldPres + this.foldPresV * e;

                    for (int k = 0; k < 6; k++) {
                        this.palmV[k] =
                                this.palmV[k]
                                        + (((bl && f != null ? f[k + 1] : 0.0) - this.palm[k])
                                                        * 230.0
                                                        * e
                                                - this.palmV[k] * 15.5 * e);
                        this.palm[k] = this.palm[k] + this.palmV[k] * e;
                    }
                }

                if (!bl
                        && Math.abs(this.foldPres) < 0.001
                        && Math.abs(this.foldAv) < 0.6
                        && Math.abs(this.foldBv) < 0.6
                        && this.foldA < 0.004
                        && this.foldB > -0.004
                        && Math.abs(this.palm[5]) < 0.1
                        && Math.abs(this.palmV[5]) < 1.5
                        && Math.abs(this.foldKick) < 0.001
                        && Math.abs(this.foldRollV) < 0.02) {
                    this.foldA =
                            this.foldAv =
                                    this.foldB =
                                            this.foldBv =
                                                    this.foldRoll =
                                                            this.foldRollV =
                                                                    this.foldPres =
                                                                            this.foldPresV =
                                                                                    this.foldKick =
                                                                                            this
                                                                                                            .foldKickV =
                                                                                                    this
                                                                                                                    .torqueA =
                                                                                                            this
                                                                                                                            .torqueB =
                                                                                                                    0.0;
                    Arrays.fill(this.palm, 0.0);
                    Arrays.fill(this.palmV, 0.0);
                }
            }
        }

        private void bump(double d) {
            if (!(Math.abs(d) < 4.0)) {
                this.palmV[5] = this.palmV[5] + d * 3.2;
                this.palmV[1] = this.palmV[1] - Math.abs(d) * 0.006;
            }
        }

        private void stepStrike(double d) {
            boolean bl = this.hold.chops;
            double e = bl ? 0.075 : 0.055;
            int i = Math.max(1, (int) Math.ceil(d * this.swingSpeed / 0.0015));
            double f = d * this.swingSpeed / i;

            for (int j = 0; j < i; j++) {
                this.strikeT += f;
                boolean bl1 = this.strikeT < e;
                double g = bl1 ? (bl ? 1300 : 2100) : (bl ? 210 : 240);
                double h = bl1 ? 0.85 : 0.66;
                this.strikeV =
                        this.strikeV
                                + (((bl1 ? 1 : 0) - this.strike) * g
                                                - this.strikeV * 2.0 * h * Math.sqrt(g))
                                        * f;
                this.strike = this.strike + this.strikeV * f;
                this.trailV =
                        this.trailV
                                + ((this.strike - this.trail) * 1900.0 - this.trailV * 52.0) * f;
                this.trail = this.trail + this.trailV * f;
            }

            if (this.strikeT > 1.0
                    && Math.abs(this.strike) < 0.001
                    && Math.abs(this.strikeV) < 0.01
                    && Math.abs(this.trail) < 0.001) {
                this.strike = this.strikeV = this.trail = this.trailV = 0.0;
            }
        }

        public void slash() {
            if (this.hold.gun()) {
                this.sinceShot = 0.0;
                this.kickV = Math.min(this.kickV + 30.0, 34.0);
            } else if (!this.hold.chops && !this.hold.folding) {
                if (this.slashT < 0.0) {
                    this.slashT = 0.0;
                    this.side = -this.side;
                }
            } else {
                if (this.strikeT > 0.11) {
                    this.strikeT = 0.0;
                    this.side = -this.side;
                    this.strikeV = Math.max(this.strikeV, this.hold.chops ? 24.0 : 34.0);
                }
            }
        }

        public void crossUnder(WeaponView.FirstPerson firstPerson1) {
            this.side = -firstPerson1.side;
        }

        public void hide() {
            this.equip = 0.0;
            this.slashT = -1.0;
            this.visible = false;
        }

        public void update(double d, double e, double f, double g) {
            d = WeaponView.clamp(d, 0.0, 0.05);
            this.visible = true;
            this.equip = Math.min(1.0, this.equip + d / 0.42);
            if (this.slashT >= 0.0) {
                this.slashT = this.slashT + d * this.swingSpeed;
                if (this.slashT >= 0.08) {
                    this.slashT = -1.0;
                }
            }

            double h = WeaponView.clamp(-e * 0.03, -0.3, 0.3) * this.swayAmount;
            double i = WeaponView.clamp(-f * 0.03, -0.26, 0.26) * this.swayAmount;
            double j = 95.0;
            double k = 2.0 * Math.sqrt(j) * 0.55;
            this.svx = this.svx + ((h - this.sx) * j - this.svx * k) * d;
            this.sx = this.sx + this.svx * d;
            this.svy = this.svy + ((i - this.sy) * j - this.svy * k) * d;
            this.sy = this.sy + this.svy * d;
            double l = WeaponView.clamp(-g * 0.018, -0.07, 0.07) * this.swayAmount;
            double m = 70.0;
            double n = 2.0 * Math.sqrt(m) * 0.45;
            this.lvy = this.lvy + ((l - this.ly) * m - this.lvy * n) * d;
            this.ly = this.ly + this.lvy * d;
            double o = this.hold.gun() ? 0.35 : 1.0;
            double p = this.sx * 0.9 * o;
            double q = this.sy * o;
            double r = this.sx * 0.6 * o;
            this.sinceShot += d;

            for (int s = 0; s < 4; s++) {
                this.kickV = this.kickV + (-this.kick * 620.0 - this.kickV * 38.0) * d / 4.0;
                this.kick = this.kick + this.kickV * d / 4.0;
            }

            double[] bn = new double[] {this.sx * 0.05, this.ly, 0.0};
            double t = 1.0 - WeaponView.sm(0.0, 1.0, this.equip);
            bn[1] -= t * 0.55;
            q -= t * 0.8;
            bn[0] += t * 0.12;
            this.stepSpin(d);
            this.stepFold(d);
            this.stepStrike(d);
            if (this.paired) {
                bn[0] += 0.22 * this.pres;
            }

            bn[1] -= 0.12 * this.pres;
            bn[2] += 0.28 * this.pres;
            double[] u = new double[12];
            if (this.inspect != null) {
                for (int v = 0; v < 12; v++) {
                    u[v] = this.inspect[v];
                }
            }

            for (int bo = 0; bo < 6; bo++) {
                u[bo] += this.palm[bo];
            }

            double[] bp = WeaponView.add(this.hold.fist, bn, 1.0);
            double w = this.hold.scale * this.userScale;
            double[] x = this.hold.x;
            double[] y = this.hold.y;
            double[] z = this.hold.z;
            double ba = this.hold.flat * WeaponView.clamp(this.pres, 0.0, 1.0);
            x = WeaponView.rot(x, this.hold.flatAxis, ba);
            y = WeaponView.rot(y, this.hold.flatAxis, ba);
            z = WeaponView.rot(z, this.hold.flatAxis, ba);
            double[] bb = WeaponView.v(0.0, 1.0, 0.0);
            double[] bc = WeaponView.v(1.0, 0.0, 0.0);
            double[] bd = WeaponView.v(0.0, 0.0, 1.0);
            x = WeaponView.rot(WeaponView.rot(WeaponView.rot(x, bb, p), bc, q), bd, r);
            y = WeaponView.rot(WeaponView.rot(WeaponView.rot(y, bb, p), bc, q), bd, r);
            z = WeaponView.rot(WeaponView.rot(WeaponView.rot(z, bb, p), bc, q), bd, r);
            double[] be = bp;
            if (u[6] != 0.0
                    || u[7] != 0.0
                    || u[8] != 0.0
                    || u[9] != 0.0
                    || u[10] != 0.0
                    || u[11] != 0.0) {
                be = WeaponView.add(be, WeaponView.v(u[6], u[7], -u[8]), 1.0);
                x = WeaponView.rotMc(x, u[9], u[10], u[11], false);
                y = WeaponView.rotMc(y, u[9], u[10], u[11], false);
                z = WeaponView.rotMc(z, u[9], u[10], u[11], false);
            }

            this.xf.x = WeaponView.mul(x, w);
            this.xf.y = WeaponView.mul(y, w);
            this.xf.z = WeaponView.mul(z, w);
            double[] bf =
                    WeaponView.v(
                            this.xf.x[0] * this.hold.grip[0]
                                    + this.xf.y[0] * this.hold.grip[1]
                                    + this.xf.z[0] * this.hold.grip[2],
                            this.xf.x[1] * this.hold.grip[0]
                                    + this.xf.y[1] * this.hold.grip[1]
                                    + this.xf.z[1] * this.hold.grip[2],
                            this.xf.x[2] * this.hold.grip[0]
                                    + this.xf.y[2] * this.hold.grip[1]
                                    + this.xf.z[2] * this.hold.grip[2]);
            this.xf.o = WeaponView.sub(be, bf);
            if (this.spin != 0.0 || this.pres > 1.0E-4) {
                double[] bg = WeaponView.norm(x);
                double[] bh = this.xf.apply(this.hold.ring);
                this.xf.x = WeaponView.rot(this.xf.x, bg, this.spin);
                this.xf.y = WeaponView.rot(this.xf.y, bg, this.spin);
                this.xf.z = WeaponView.rot(this.xf.z, bg, this.spin);
                this.xf.o =
                        WeaponView.add(
                                WeaponView.add(
                                        bh,
                                        WeaponView.rot(
                                                WeaponView.sub(this.xf.o, bh), bg, this.spin),
                                        1.0),
                                bg,
                                -0.15 * this.pres);
            }

            if (this.foldPres != 0.0 || this.foldRoll != 0.0 || this.foldKick != 0.0) {
                double[] bq = WeaponView.norm(y);
                double[] bw = WeaponView.norm(x);

                for (int bi = 0; bi < 2; bi++) {
                    double[] bj = bi == 0 ? bq : bw;
                    double bk = bi == 0 ? this.foldRoll : this.foldKick;
                    this.xf.o =
                            WeaponView.add(
                                    bp, WeaponView.rot(WeaponView.sub(this.xf.o, bp), bj, bk), 1.0);
                    this.xf.x = WeaponView.rot(this.xf.x, bj, bk);
                    this.xf.y = WeaponView.rot(this.xf.y, bj, bk);
                    this.xf.z = WeaponView.rot(this.xf.z, bj, bk);
                }

                this.xf.o =
                        WeaponView.add(
                                WeaponView.add(this.xf.o, bq, 0.095 * this.foldPres),
                                WeaponView.AZ,
                                -0.1 * this.foldPres);
            }

            this.fist = bp;
            if (Math.abs(this.spinV) > 0.05 && this.pres > 0.02) {
                double br = WeaponView.clamp(this.spinV / 15.5, -1.2, 1.2) * this.pres;
                double[] bx = WeaponView.norm(this.xf.z);
                this.xf.o = WeaponView.add(this.xf.o, bx, -0.016 * br);
                this.fist = WeaponView.add(this.fist, bx, -0.013 * br);
            }

            this.shoulder = (double[]) this.hold.shoulder.clone();
            this.fist2 = this.hold.fist2 == null ? null : WeaponView.add(this.hold.fist2, bn, 1.0);
            this.shoulder2 =
                    this.hold.fist2 == null ? null : (double[]) this.hold.shoulder2.clone();
            if (this.hold.gun()) {
                double bs = -0.17 * this.kick;
                double[] by = WeaponView.v(0.0, 0.018 * this.kick, -0.055 * this.kick);
                this.xf.o =
                        WeaponView.add(
                                WeaponView.add(
                                        this.fist,
                                        WeaponView.rot(
                                                WeaponView.sub(this.xf.o, this.fist),
                                                WeaponView.AX,
                                                bs),
                                        1.0),
                                by,
                                1.0);
                this.xf.x = WeaponView.rot(this.xf.x, WeaponView.AX, bs);
                this.xf.y = WeaponView.rot(this.xf.y, WeaponView.AX, bs);
                this.xf.z = WeaponView.rot(this.xf.z, WeaponView.AX, bs);
                this.fist = WeaponView.add(this.fist, by, 1.0);
                if (this.fist2 != null) {
                    this.fist2 = WeaponView.add(this.fist2, by, 1.0);
                }
            }

            this.shoulder[2] = this.shoulder[2] + 1.0 * this.pres;
            if (this.strike != 0.0 || this.trail != 0.0) {
                if (this.hold.chops) {
                    double bt = 0.27 * this.strike;
                    double bz = 1.4 * this.trail;
                    this.xf.o =
                            WeaponView.add(
                                    this.fist,
                                    WeaponView.rot(
                                            WeaponView.sub(this.xf.o, this.fist),
                                            WeaponView.AX,
                                            bz),
                                    1.0);
                    this.xf.x = WeaponView.rot(this.xf.x, WeaponView.AX, bz);
                    this.xf.y = WeaponView.rot(this.xf.y, WeaponView.AX, bz);
                    this.xf.z = WeaponView.rot(this.xf.z, WeaponView.AX, bz);
                    double[] cc = this.shoulder;
                    this.fist =
                            WeaponView.add(
                                    cc,
                                    WeaponView.rot(
                                            WeaponView.sub(this.fist, cc), WeaponView.AX, bt),
                                    1.0);
                    this.xf.o =
                            WeaponView.add(
                                    cc,
                                    WeaponView.rot(
                                            WeaponView.sub(this.xf.o, cc), WeaponView.AX, bt),
                                    1.0);
                    this.xf.x = WeaponView.rot(this.xf.x, WeaponView.AX, bt);
                    this.xf.y = WeaponView.rot(this.xf.y, WeaponView.AX, bt);
                    this.xf.z = WeaponView.rot(this.xf.z, WeaponView.AX, bt);
                } else {
                    double bu = (1.35 + 0.2 * this.side) * this.trail;
                    double ca = -0.55 * this.trail;
                    double cd =
                            0.17
                                            * Math.sin(
                                                    Math.PI
                                                            * WeaponView.clamp(
                                                                    this.strike, 0.0, 1.0))
                                            * this.side
                                    - (0.09 + 0.07 * this.side) * this.strike;
                    double[] bl = this.fist;
                    this.xf.o =
                            WeaponView.add(
                                    bl,
                                    WeaponView.rot(
                                            WeaponView.rot(
                                                    WeaponView.sub(this.xf.o, bl),
                                                    WeaponView.AZ,
                                                    bu),
                                            WeaponView.AX,
                                            ca * -this.side),
                                    1.0);
                    this.xf.x =
                            WeaponView.rot(
                                    WeaponView.rot(this.xf.x, WeaponView.AZ, bu),
                                    WeaponView.AX,
                                    ca * -this.side);
                    this.xf.y =
                            WeaponView.rot(
                                    WeaponView.rot(this.xf.y, WeaponView.AZ, bu),
                                    WeaponView.AX,
                                    ca * -this.side);
                    this.xf.z =
                            WeaponView.rot(
                                    WeaponView.rot(this.xf.z, WeaponView.AZ, bu),
                                    WeaponView.AX,
                                    ca * -this.side);
                    double[] bm = WeaponView.v(-0.52 * this.strike, cd, 0.08 * this.strike);
                    this.fist = WeaponView.add(this.fist, bm, 1.0);
                    this.xf.o = WeaponView.add(this.xf.o, bm, 1.0);
                    this.shoulder =
                            WeaponView.add(
                                    this.shoulder, WeaponView.v(-0.2 * this.strike, 0.0, 0.0), 1.0);
                }
            }

            if (this.slashT >= 0.0) {
                double bv = this.slashT / 0.08;
                double cb = Math.sin(Math.PI * Math.pow(bv, 0.75));
                cb *= cb;
                double ce = Math.toRadians(38.0) * cb;
                double[] cf =
                        WeaponView.v(
                                -0.56 * cb,
                                (0.05 + 0.08 * this.side) * cb,
                                0.06 * (1.0 - this.side) * cb);
                this.fist = WeaponView.add(this.fist, cf, 1.0);
                this.shoulder =
                        WeaponView.add(this.shoulder, WeaponView.v(-0.24 * cb, 0.0, 0.0), 1.0);
                this.xf.o =
                        WeaponView.add(
                                WeaponView.add(
                                        this.hold.fist,
                                        WeaponView.rot(
                                                WeaponView.sub(this.xf.o, this.hold.fist),
                                                WeaponView.AZ,
                                                ce),
                                        1.0),
                                cf,
                                1.0);
                this.xf.x = WeaponView.rot(this.xf.x, WeaponView.AZ, ce);
                this.xf.y = WeaponView.rot(this.xf.y, WeaponView.AZ, ce);
                this.xf.z = WeaponView.rot(this.xf.z, WeaponView.AZ, ce);
            }

            if (u[0] != 0.0
                    || u[1] != 0.0
                    || u[2] != 0.0
                    || u[3] != 0.0
                    || u[4] != 0.0
                    || u[5] != 0.0) {
                this.fist = this.handPoint(this.fist, u);
                this.shoulder = this.handPoint(this.shoulder, u);
                if (this.fist2 != null) {
                    this.fist2 = this.handPoint(this.fist2, u);
                    this.shoulder2 = this.handPoint(this.shoulder2, u);
                }

                this.xf.o = this.handPoint(this.xf.o, u);
                this.xf.x = WeaponView.rotMc(this.xf.x, u[3], u[4], u[5], true);
                this.xf.y = WeaponView.rotMc(this.xf.y, u[3], u[4], u[5], true);
                this.xf.z = WeaponView.rotMc(this.xf.z, u[3], u[4], u[5], true);
            }

            if (this.leftHanded) {
                this.xf.mirrorX();
                this.fist = WeaponView.v(-this.fist[0], this.fist[1], this.fist[2]);
                this.shoulder = WeaponView.v(-this.shoulder[0], this.shoulder[1], this.shoulder[2]);
                if (this.fist2 != null) {
                    this.fist2 = WeaponView.v(-this.fist2[0], this.fist2[1], this.fist2[2]);
                    this.shoulder2 =
                            WeaponView.v(-this.shoulder2[0], this.shoulder2[1], this.shoulder2[2]);
                }
            }
        }

        public boolean moving() {
            return this.visible
                    && (this.slashT >= 0.0
                            || Math.abs(this.strike) > 0.03
                            || this.hold.gun() && this.sinceShot < 0.16);
        }

        public double slide() {
            double d = this.sinceShot / 0.085;
            return d >= 1.0 ? 0.0 : -0.17 * Math.sin(Math.PI * Math.pow(d, 0.6));
        }

        private void stepSpin(double d) {
            boolean bl = this.spinT >= 0.0;
            if (bl || this.spin != 0.0 || this.pres != 0.0) {
                double e = Math.PI * 2;
                double f = 2.0 * e;
                double g = bl ? WeaponView.clamp(this.spinT, 0.0, 1.0) * 1.6 : 9.0;
                int i = Math.max(1, (int) Math.ceil(d * this.rate / 0.002));
                double h = d * this.rate / i;

                for (int j = 0; j < i; j++) {
                    double k;
                    if (bl && g < 0.17) {
                        k = (-0.42 - this.spin) * 190.0 - this.spinV * 21.0;
                    } else if (bl && this.spin < f - 1.35) {
                        k = this.spinV < 15.5 ? 82.0 : -this.spinV * 0.25;
                    } else {
                        double l = bl ? f : Math.round(this.spin / e) * e;
                        k = (l - this.spin) * 125.0 - this.spinV * 13.8;
                    }

                    this.spinV += k * h;
                    this.spin = this.spin + this.spinV * h;
                    this.presV =
                            this.presV
                                    + (((bl && g < 1.3 ? 1 : 0) - this.pres) * 130.0
                                                    - this.presV * 20.0)
                                            * h;
                    this.pres = this.pres + this.presV * h;
                }

                if (!bl
                        && Math.abs(this.spin - Math.round(this.spin / e) * e) < 0.002
                        && Math.abs(this.spinV) < 0.03
                        && Math.abs(this.pres) < 0.001) {
                    this.spin = 0.0;
                    this.spinV = 0.0;
                    this.pres = 0.0;
                    this.presV = 0.0;
                }
            }
        }

        private double[] handPoint(double[] d, double[] e) {
            double[] f =
                    WeaponView.rotMc(WeaponView.sub(d, this.hold.fist), e[3], e[4], e[5], true);
            return WeaponView.v(
                    this.hold.fist[0] + f[0] + e[0],
                    this.hold.fist[1] + f[1] + e[1],
                    this.hold.fist[2] + f[2] - e[2]);
        }
    }

    public static final class Hold {
        final double[] x;
        final double[] y;
        final double[] z;
        final double[] grip;
        final double[] ring;
        final double[] fist;
        final double[] shoulder;
        final double[] flatAxis;
        final double scale;
        final double flat;
        double[] fist2;
        double[] shoulder2;
        double[] muzzle;
        double[] tpX;
        double[] tpY;
        double[] tpZ;
        double[] tpGrip;
        double tpScale;
        public boolean longArms;
        public boolean folding;
        public boolean chops;

        Hold(
                double[] d,
                double[] e,
                double[] f,
                double[] g,
                double[] h,
                double i,
                double[] j,
                double[] k,
                double[] l) {
            this.x = d;
            this.y = e;
            this.z = f;
            this.grip = g;
            this.ring = h;
            this.scale = i;
            this.fist = j;
            this.shoulder = k;
            this.flatAxis = l == null ? WeaponView.AY : WeaponView.norm(WeaponView.cross(d, l));
            this.flat =
                    l == null ? 0.0 : Math.acos(WeaponView.clamp(WeaponView.dot(d, l), -1.0, 1.0));
        }

        static WeaponView.Hold of(double[] d, double[] e, double f, double[] g, double[] h) {
            double[] i = WeaponView.norm(d);
            double[] j = WeaponView.perp(e, i);
            return new WeaponView.Hold(
                    WeaponView.cross(j, i),
                    i,
                    j,
                    WeaponView.v(0.0, 0.0, 0.0),
                    WeaponView.v(0.0, 0.0, 0.0),
                    f,
                    g,
                    h,
                    null);
        }

        WeaponView.Hold third(double[] d, double[] e, double[] f, double g, boolean bl) {
            this.tpY = WeaponView.norm(d);
            this.tpZ = WeaponView.perp(e, this.tpY);
            this.tpX =
                    bl
                            ? WeaponView.cross(this.tpY, this.tpZ)
                            : WeaponView.cross(this.tpZ, this.tpY);
            this.tpGrip = f;
            this.tpScale = g;
            return this;
        }

        WeaponView.Hold support(double[] d, double[] e) {
            this.fist2 = d;
            this.shoulder2 = e;
            return this;
        }

        WeaponView.Hold reach() {
            this.longArms = true;
            return this;
        }

        WeaponView.Hold chop() {
            this.chops = true;
            return this;
        }

        WeaponView.Hold folds() {
            this.folding = true;
            return this;
        }

        WeaponView.Hold muzzle(double d, double e, double f) {
            this.muzzle = WeaponView.v(d, e, f);
            return this;
        }

        public double[] muzzlePoint() {
            return this.muzzle;
        }

        public boolean gun() {
            return this.muzzle != null;
        }
    }

    public static final class Xf {
        public double[] x = WeaponView.v(1.0, 0.0, 0.0);
        public double[] y = WeaponView.v(0.0, 1.0, 0.0);
        public double[] z = WeaponView.v(0.0, 0.0, 1.0);
        public double[] o = WeaponView.v(0.0, 0.0, 0.0);

        public double[] apply(double[] d) {
            return WeaponView.v(
                    this.o[0] + this.x[0] * d[0] + this.y[0] * d[1] + this.z[0] * d[2],
                    this.o[1] + this.x[1] * d[0] + this.y[1] * d[1] + this.z[1] * d[2],
                    this.o[2] + this.x[2] * d[0] + this.y[2] * d[1] + this.z[2] * d[2]);
        }

        public WeaponView.Xf turned(double[] d, double e) {
            double f = Math.cos(e);
            double g = Math.sin(e);
            WeaponView.Xf xf1 = new WeaponView.Xf();
            xf1.x = (double[]) this.x.clone();
            xf1.y = WeaponView.add(WeaponView.mul(this.y, f), this.z, g);
            xf1.z = WeaponView.add(WeaponView.mul(this.z, f), this.y, -g);
            double[] h = this.apply(d);
            xf1.o =
                    WeaponView.sub(
                            WeaponView.add(
                                    WeaponView.add(WeaponView.add(h, xf1.x, -d[0]), xf1.y, -d[1]),
                                    xf1.z,
                                    -d[2]),
                            WeaponView.v(0.0, 0.0, 0.0));
            return xf1;
        }

        public WeaponView.Xf mirrorX() {
            this.x[0] = -this.x[0];
            this.y[0] = -this.y[0];
            this.z[0] = -this.z[0];
            this.o[0] = -this.o[0];
            return this;
        }
    }
}
