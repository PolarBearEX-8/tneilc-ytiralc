package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class GothicPlayer {
    public final GothicPlayer.On on = new GothicPlayer.On();
    public final GothicFx fx;
    public final GothicRig rig = new GothicRig();
    public boolean emoting;
    public double emoteTime;
    public double emoteYaw;
    public GothicCar car;
    public double shake;
    public double dissolve;
    public double heat = 1.0;
    private final GothicOrgan organ = new GothicOrgan();
    private final GMath.V pos = new GMath.V();
    private final GMath.V vel = new GMath.V();
    private final GMath.V organBase = new GMath.V();
    private double yaw;
    private double lean;
    private double hover;
    private double aura;
    private double auraR = Double.NaN;
    private double room = 9.0;
    private double prevCos;
    private double lastVy;
    private boolean ground = true;
    private boolean flying;
    private boolean auraOn;
    private boolean started;
    private int steps;
    private final boolean[] foot = new boolean[2];
    private final double[] legWas = new double[2];
    final GothicPlayer.Candle[] candles = new GothicPlayer.Candle[6];
    private final GothicFx.Ribbon[] tips;
    private double dtNow;
    public GothicCar shared;
    private static final double[][] SEATS =
            new double[][] {{0.56, 1.1, 1.02}, {0.6, 1.08, 1.48}, {0.6, 1.06, 1.94}};
    private static final double[][] SHELF =
            new double[][] {{0.56, 1.26}, {0.82, 1.32}, {1.08, 1.26}};

    public GothicPlayer(GothicFx.World world, GothicFx.Audio audio) {
        this.fx = new GothicFx(world, audio);
        this.tips = new GothicFx.Ribbon[] {this.fx.ribbon(false), this.fx.ribbon(false)};

        for (int i = 0; i < 6; i++) {
            this.candles[i] = new GothicPlayer.Candle();
        }
    }

    public boolean startEmote(GMath.V v, double d) {
        if (!this.emoting && this.car == null) {
            GMath.V v1 = v.copy();
            double e = d;
            v1.y = this.fx.world.ground(v1.x, v1.z, v1.y + 0.1, 0.22);
            double f = Double.NaN;

            for (int i = 0; i < 24 && Double.isNaN(f); i++) {
                double g = e + (i % 2 == 1 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 12.0;
                double h = -Math.sin(g);
                double j = -Math.cos(g);
                double k = -j;
                double l = h;
                boolean bl = true;
                for (double m = -1.3; m <= 1.31 && bl; m += 0.43) {
                    for (double n = 0.45; n <= 1.25 && bl; n += 0.4) {
                        double o = v1.x + h * n + k * m;
                        double p = v1.z + j * n + l * m;
                        if (Math.abs(this.fx.world.ground(o, p, v1.y + 0.3, 0.01) - v1.y) > 0.1) {
                            bl = false;
                        }
                        for (double q = v1.y + 0.2; q < v1.y + 3.2 && bl; q += 0.5) {
                            if (this.fx.world.solid(o, q, p)) {
                                bl = false;
                            }
                        }
                    }
                }
                if (bl) {
                    f = g;
                }
            }

            if (Double.isNaN(f)) {
                return false;
            }

            this.playEmote(v1, f);
            return true;
        } else {
            return false;
        }
    }

    public void playEmote(GMath.V v, double d) {
        if (!this.started) {
            this.started = true;

            for (GothicPlayer.Candle candle : this.candles) {
                candle.p.set(v).add(GMath.v(0.0, 0.8, 0.0));
            }
        }

        this.pos.set(v);
        this.yaw = this.emoteYaw = d;
        this.emoting = true;
        this.emoteTime = 0.0;
        this.vel.set(0.0, 0.0, 0.0);
        this.rig.set("emote", 0.3);
        GothicOrgan gothicOrgan = this.organ;
        this.organBase.set(v).add(GMath.v(-Math.sin(this.yaw), 0.0, -Math.cos(this.yaw)), 0.4);
        gothicOrgan.base.set(this.organBase);
        gothicOrgan.root.p.set(this.organBase);
        gothicOrgan.yaw = this.yaw;
        gothicOrgan.place();
        gothicOrgan.visible = true;
        gothicOrgan.closing = false;
        gothicOrgan.dissolve = 1.0;
        gothicOrgan.ni = gothicOrgan.pn = 0;

        for (GothicOrgan.Key key : gothicOrgan.keys) {
            key.dn = 0.0;
            key.on = 0.0;
        }

        this.fx.sound("organ_rite", v, 0.95, 1.0);
    }

    public void stopEmote() {
        if (this.emoting) {
            this.emoting = false;
            this.organ.closing = true;
            this.hover = 0.0;
            this.fx.audio.stop("organ_rite");
            this.rig.set("idle", 0.3);
            this.flying = false;
        }
    }

    public void enterCar(GothicCar gothicCar) {
        if (this.emoting) {
            this.stopEmote();
        }

        this.car = gothicCar;
        this.flying = false;
        this.vel.set(0.0, 0.0, 0.0);
        this.rig.set("sit", gothicCar.appear < 1.5 ? 0.01 : 0.25);
    }

    public void leaveCar(boolean bl) {
        if (this.car != null) {
            this.pos.set(this.car.p);
            this.car = null;
            this.vel.set(0.0, 0.0, 0.0);
            this.dissolve = 0.0;
            this.flying = bl;
            this.rig.set(bl ? "fly" : "idle", 0.2);
        }
    }

    public void flourish() {
        this.fx.burst(this.pos, 40, 2.4);
    }

    public void teleport(GMath.V v) {
        this.pos.set(v);
        this.vel.set(0.0, 0.0, 0.0);
        if (this.emoting) {
            this.stopEmote();
        }

        this.organ.visible = false;

        for (GothicPlayer.Candle candle : this.candles) {
            candle.p.set(v).add(GMath.v(0.0, 0.8, 0.0));
            candle.v.set(0.0, 0.0, 0.0);
        }
    }

    public void update(double d, GothicPlayer.In in) {
        if (!(d <= 0.0)) {
            this.dtNow = d;
            if (!this.started) {
                this.started = true;
                this.pos.set(in.pos);
                this.yaw = in.yaw;
                this.ground = in.onGround;

                for (GothicPlayer.Candle candle : this.candles) {
                    if (candle.p.length() == 0.0) {
                        candle.p
                                .set(in.pos)
                                .add(GMath.v(this.fx.rnd(1.0, -1.0), 1.0, this.fx.rnd(1.0, -1.0)));
                    }
                }
            }

            if (this.car == null || this.car.fx != this.fx) {
                this.fx.begin(d);
            }

            double e = this.fx.t;
            if (this.pos.distance(in.pos) > 12.0 && !this.emoting && this.car == null) {
                this.teleport(in.pos);
            }

            if (this.emoting) {
                this.emoteTime += d;
                if (this.emoteTime > 17.4) {
                    this.stopEmote();
                } else {
                    this.organ.step(this.emoteTime, d, this.fx, this.pos, () -> this.shake = 1.0);
                }
            }

            boolean bl2 = this.car != null;
            boolean bl3 = this.emoting;
            boolean bl = false;
            boolean bl1 = false;
            GMath.V v = this.rig.root.p;
            if (bl2) {
                this.pos.set(this.car.p);
                this.yaw = this.car.yaw;
                this.vel.set(0.0, 0.0, 0.0);
                this.ground = true;
                this.dissolve = 1.0 - GMath.smooth(0.45, 1.3, this.car.appear);
                this.rig.steer = this.car.steer;
                this.rig.bump = this.car.bump;
            } else if (!bl3) {
                this.vel.set(in.vel);
                this.pos.set(in.pos);
                bl1 = in.vanilla != null || in.clip != null;
                if (in.flying && this.on.player) {
                    this.fly(d, in);
                } else {
                    this.walk(d, in, bl1);
                }

                bl = this.flying;
                this.rig.bump = 0.0;
            }

            this.rig.vy = this.vel.y;
            this.rig.ff =
                    GMath.damp(
                            this.rig.ff,
                            bl ? GMath.clamp(Math.hypot(this.vel.x, this.vel.z) / 11.0) : 0.0,
                            3.0,
                            d);
            this.rig.lowRoom = this.room < 1.75;
            v.set(this.pos);
            if (bl3) {
                v.y = v.y + this.hover;
            }

            GMath.Q q = this.rig.root.q;
            if (bl2) {
                GMath.M m = this.car.seat.world;
                q.set(GMath.Q.of(m));
                v.set(m.pos()).add(GMath.v(0.0, -0.703125, 0.0).rot(q));
            } else if (bl1 && in.body != null && !bl3 && !bl) {
                q.set(in.body);
            } else {
                q.set(GMath.Q.yxz(0.0, this.yaw, this.lean));
            }

            this.rig.lookPitch = in.lookPitch;
            this.rig.lookYaw = in.lookYaw;
            this.rig.lookWeight = !bl2 && !bl3 ? in.lookWeight : 0.0;
            this.rig.emote = bl3 ? this.rite(this.emoteTime) : null;
            this.rig.update(d);
            this.after(d, in, bl2, bl3, bl, bl1);
            this.effects(d, bl2, bl3, bl);
            this.rig.root.update();
            this.lastVy = this.vel.y;
            this.shake = this.shake * Math.exp(-d * 3.0);
        }
    }

    private double free(GMath.V v, double d, double e, double f, double g) {
        double h = Math.cos(this.yaw) * d;
        double i = -Math.sin(this.yaw) * d;

        for (double j = 0.5; j <= e; j += 0.35) {
            for (double k = f; k <= g; k += 0.45) {
                if (this.fx.world.solid(v.x + h * j, v.y + k, v.z + i * j)) {
                    return j - 0.5;
                }
            }
        }

        return e;
    }

    private void walk(double d, GothicPlayer.In in, boolean bl) {
        double e = GMath.wrap(in.yaw - this.yaw);
        double f = Math.hypot(this.vel.x, this.vel.z);
        this.yaw = in.yaw;
        if (this.flying) {
            this.flying = false;
            this.lean = 0.0;
            this.ground = in.onGround;
            this.fx.sound("land", this.pos, 0.45, 1.0);
            this.fx.sound("wings_fold", this.pos, 0.45, 1.0);
            this.fx.halo(
                    GMath.v(this.pos.x, this.pos.y + 0.03, this.pos.z),
                    GMath.v(0.0, 1.0, 0.0),
                    1.0,
                    0.5,
                    1.0);
            this.fx.burst(this.pos, 30, 2.0);
            if (this.rig.state.equals("fly")) {
                return;
            }
        }

        this.lean =
                Math.abs(e) > 1.0E-9 && f > 0.02
                        ? GMath.damp(
                                this.lean,
                                GMath.clamp(e / d * 0.02 * f * 0.25, -0.14, 0.14),
                                6.0,
                                d)
                        : GMath.damp(this.lean, 0.0, 8.0, d);
        if (this.on.player && this.ground && !in.onGround && this.vel.y > 1.0) {
            this.fx.sound("jump", this.pos, 0.5, 1.0);
        }

        if (!this.ground && in.onGround) {
            double g = Double.isNaN(in.fallSpeed) ? Math.max(0.0, -this.lastVy) : in.fallSpeed;
            if (g > 2.0) {
                if (this.on.player) {
                    this.fx.sound("land", this.pos, GMath.clamp(g / 14.0, 0.2, 0.8), 1.0);
                }

                if (this.on.trail || this.on.aura) {
                    this.fx.burst(this.pos, (int) Math.round(10.0 + g * 3.0), 1.0 + g * 0.2);
                    this.fx.halo(
                            GMath.v(this.pos.x, this.pos.y + 0.03, this.pos.z),
                            GMath.v(0.0, 1.0, 0.0),
                            0.7,
                            0.4,
                            0.8);
                }
            }
        }

        this.ground = in.onGround;
        double h = -Math.sin(this.yaw) * this.vel.x - Math.cos(this.yaw) * this.vel.z;
        this.rig.v = h < -0.3 * f ? -f : f;
        String string = !this.ground ? "air" : (f > 0.25 ? "move" : "idle");
        if (bl) {
            this.rig.still = in.clip != null;
            if (in.clip != null) {
                this.rig.clipPose(in.clip);
            } else {
                this.rig.vanillaPose(in.vanilla);
            }

            string = "vanilla";
        } else if (string.equals("move") && !this.rig.state.equals("move")) {
            this.rig.phase = 0.02;
        }

        this.rig.set(string, string.equals("air") ? 0.14 : 0.2);
        this.room = 9.0;
        if (f <= 0.25 || !this.ground) {
            this.room =
                    Math.min(
                                    this.free(this.pos, 1.0, 1.9, 0.9, 1.9),
                                    this.free(this.pos, -1.0, 1.9, 0.9, 1.9))
                            + 0.4;
        }
    }

    private void fly(double d, GothicPlayer.In in) {
        if (!this.flying) {
            this.flying = true;
            this.rig.set("fly", 0.35);
            this.yaw = in.yaw;
            this.ground = false;
            this.fx.sound("wings_open", this.pos, 0.7, 1.0);
            this.fx.burst(this.pos, 40, 2.4);
        }

        this.rig.set("fly", 0.35);
        double e = Math.hypot(this.vel.x, this.vel.z);
        if (e > 0.6) {
            this.lean =
                    GMath.damp(
                            this.lean,
                            GMath.clamp(
                                    GMath.wrap(Math.atan2(-this.vel.x, -this.vel.z) - this.yaw)
                                            * 1.1,
                                    -0.7,
                                    0.7),
                            3.0,
                            d);
        } else {
            this.lean = GMath.damp(this.lean, 0.0, 3.0, d);
        }

        this.yaw = in.yaw;
        this.ground = false;
        this.room =
                Math.min(
                                this.free(this.pos, 1.0, 2.1, 0.6, 2.1),
                                this.free(this.pos, -1.0, 2.1, 0.6, 2.1))
                        + 0.4;
    }

    private GothicRig.Clip rite(double d) {
        double e = 13.1;
        double f = 10.2;
        double g = 2.2;
        double h = GMath.smooth(0.9, g - 0.1, d);
        double i = GMath.smooth(e + 0.15, e + 1.2, d);
        double j = h * (1.0 - i);
        double k = this.rig.t + this.dtNow;
        double l = (d - g) * (Math.PI * 2);
        double m = Math.sin((d - g) * (Math.PI * 2) / 2.0);
        double n = 0.3 * GMath.smooth(0.3, 1.7, d) * (1.0 - GMath.smooth(e + 0.4, e + 1.7, d));
        GothicRig.Clip clip = new GothicRig.Clip();
        this.hover = n;
        double o = GMath.smooth(f - 0.05, f + 0.1, d) * (1.0 - GMath.smooth(f + 0.9, e, d));
        double p = GMath.smooth(0.0, 0.7, d) * (1.0 - h);
        double q = i * (1.0 - GMath.smooth(e + 1.5, e + 2.1, d));
        double r = Math.sin(k * 2.1);
        clip.hip =
                GMath.v(
                        0.0,
                        0.703125 + 0.012 * Math.sin(k * 1.6) * j,
                        0.4
                                * GMath.smooth(e + 0.05, e + 0.85, d)
                                * (1.0 - GMath.smooth(e + 2.7, e + 4.0, d)));
        clip.hipR = new double[] {-6.0 * j - 14.0 * q, 0.0, -2.2 * m * j};
        clip.torso =
                new double[] {-1.5 * j * Math.max(0.0, Math.sin(l)) - 3.0 * o, 3.0 * m * j, 0.0};
        clip.head =
                new double[] {
                    -10.0 * j + 7.0 * Math.sin(l) * j * 0.6 + 16.0 * o + 12.0 * p - 8.0 * q,
                    8.0 * m * j,
                    3.0 * m * j
                };
        clip.leg[0] = new double[] {(10.0 + 3.0 * r) * n / 0.3 + 6.0 * j, 0.0, 1.5};
        clip.leg[1] = new double[] {(-12.0 - 3.0 * r) * n / 0.3 + 6.0 * j, 0.0, 1.5};
        GMath.M m1 = this.rig.root.fresh().inv();
        GothicRig.Clip clip1 = GothicRig.idle(k);

        for (int s = 0; s < 2; s++) {
            int t = 1 - s;
            GothicOrgan.Hand hand = this.organ.hand(t, d);
            double u = t == 1 ? 1.09 : 1.01;
            double v = t == 1 ? -0.125 : 0.0;
            double w = hand.dn > 0.0 ? 0.0 : 0.03 + 0.06 * GMath.smooth(0.0, 0.3, hand.next);
            if (d >= f - 0.02) {
                w = 0.0;
            }

            if (d > f - 0.26 && d < f) {
                w = 0.22 * Math.sin(Math.PI * (d - f + 0.26) / 0.26);
            }

            GMath.V v1 =
                    GMath.v(
                                    GMath.clamp(hand.x, -0.33, 0.33),
                                    u + (t == 1 ? 0.028 : 0.04) + w + 0.16 * (1.0 - j),
                                    v - (t == 1 ? 0.05 : -0.008))
                            .at(this.organ.root.world)
                            .at(m1);
            double[] x = clip1.arm[s].e;
            double y = GMath.smooth(e + 1.75, e + 2.5, d);
            double[] z =
                    i > 0.0
                            ? new double[] {GMath.lerp(58.0, x[0], y), 0.0, GMath.lerp(6.0, 2.0, y)}
                            : new double[] {
                                GMath.lerp(x[0], 70.0, p), 0.0, GMath.lerp(2.0, 12.0, p)
                            };
            GothicRig.Arm arm = new GothicRig.Arm(z[0], 0.0, z[2], 0.3 + 0.6 * p);
            if (j > 0.001) {
                arm.root = arm.tip = true;
                arm.ikP = v1;
                arm.from = z;
                arm.k = j;
                arm.c = GMath.lerp(0.7, 0.12, j);
            }

            clip.arm[s] = arm;
        }

        return clip;
    }

    private void after(
            double d, GothicPlayer.In in, boolean bl, boolean bl1, boolean bl2, boolean bl3) {
        double e = Math.hypot(this.vel.x, this.vel.z);
        this.rig.root.fresh();

        for (int i = 0; i < 2; i++) {
            boolean bl4;
            if (bl3 && !bl2 && !bl1 && !bl) {
                GMath.V v = GMath.v(0.0, -1.0, 0.0).rot(this.rig.leg[i].q);
                double f = Math.atan2(-v.z, -v.y);
                bl4 = this.ground && e > 0.6 && f < this.legWas[i] - 1.0E-6;
                this.legWas[i] = f;
            } else {
                bl4 =
                        !bl
                                && !bl1
                                && !bl2
                                && this.rig.state.equals("move")
                                && this.rig.clip != null
                                && this.rig.clip.down != null
                                && this.rig.clip.down[i];
            }

            if (bl4 && !this.foot[i]) {
                GMath.V v2 = GMath.v(0.0, -0.703125, -0.04).at(this.rig.leg[i].fresh());
                double k = this.fx.world.ground(v2.x, v2.z, this.pos.y + 0.1, 0.01);
                int j = 1 + (int) Math.floor(this.fx.rnd(4.0));
                double g = this.fx.rnd(1.06, 0.94);
                if (this.on.player) {
                    GothicFx gothicFx = this.fx;
                    String string = String.valueOf(j);
                    gothicFx.sound(
                            "step_" + string,
                            this.pos,
                            GMath.lerp(0.22, 0.42, GMath.clamp(Math.abs(this.rig.v) / 5.0)),
                            g);
                }

                if (this.on.trail && Math.abs(k - this.pos.y) < 0.6) {
                    v2.y = k;
                    this.fx.print(v2, this.yaw, i == 0 ? 1 : -1, 5.5);
                    this.steps++;
                    if (this.steps % 2 == 0) {
                        GMath.V v1 =
                                v2.copy()
                                        .add(
                                                GMath.v(
                                                        Math.cos(this.yaw),
                                                        0.0,
                                                        -Math.sin(this.yaw)),
                                                (i == 0 ? 1 : -1) * this.fx.rnd(0.2, 0.12));
                        this.fx.sprout(v1);
                        if (this.fx.rnd() < 0.5) {
                            this.fx.sound("sprout", v1, 0.1, this.fx.rnd(1.2, 0.85));
                        }
                    }

                    for (int l = 0; l < 5; l++) {
                        this.fx.ember(
                                v2.copy()
                                        .add(
                                                GMath.v(
                                                        this.fx.rnd(0.08, -0.08),
                                                        0.02,
                                                        this.fx.rnd(0.12, -0.12))),
                                GMath.v(
                                        this.fx.rnd(0.3, -0.3),
                                        this.fx.rnd(0.9, 0.2),
                                        this.fx.rnd(0.3, -0.3)),
                                this.fx.rnd(1.0, 0.3),
                                this.fx.rnd(0.015, 0.006),
                                1);
                    }
                }
            }

            this.foot[i] = bl4;
        }

        this.organ.close(d);
        double h = this.fx.t;
        this.heat = 1.0 + 0.12 * Math.sin(h * 1.7) + (bl1 ? 0.5 * (this.organ.glow - 1.0) : 0.0);
    }

    private void effects(double d, boolean bl, boolean bl1, boolean bl2) {
        double e = this.fx.t;
        double f = GothicCar.flicker(e);
        GMath.V v = this.pos;
        GothicFx.World world = this.fx.world;
        double g = v.y;
        this.rig.root.update();
        this.aura = GMath.damp(this.aura, this.on.aura ? 1.0 : 0.0, this.on.aura ? 1.6 : 4.0, d);
        if (this.on.aura && !this.auraOn) {
            this.fx.sound("aura_lit", v, 0.45, 1.0);
        }

        this.auraOn = this.on.aura;
        double h = world.ground(v.x, v.z, bl ? g + 0.3 : v.y + 0.2, 0.22);
        double i = g - h;
        double j = GMath.clamp(1.0 - (i - 1.2) / 7.0);
        this.fx.lights[0].set(
                bl ? GMath.v(0.0, 2.0, 1.6).at(this.car.root.world) : GMath.v(v.x, h + 0.55, v.z),
                bl ? 6.0 : 4.2,
                this.aura * j * (bl ? 0.35 : 0.55) * f);
        this.fx.audio.loop("aura_loop", v, 0.2 * this.aura, 1.0);
        if (this.aura > 0.001) {
            this.candles(d, bl, bl1, bl2, h);
        }

        double k = this.vel.length();
        boolean bl3 = bl2 && this.on.trail && k > 2.5;

        for (int l = 0; l < 2; l++) {
            int m = GothicRig.sg(l);
            GMath.V v1 = GMath.v(m * 0.05, -0.28, 0.02).at(this.rig.tail[l][1].world);
            GMath.V v2 = this.vel.cross(this.fx.cam.copy().sub(v1)).norm();
            this.fx.ribUp(this.tips[l], v1, v2, 0.055, 1.15, bl3);
            if (bl3 && this.fx.rnd() < d * 26.0) {
                this.fx.ember(
                        v1,
                        GMath.v(
                                this.fx.rnd(0.3, -0.3),
                                this.fx.rnd(0.2, -0.3),
                                this.fx.rnd(0.3, -0.3)),
                        this.fx.rnd(1.3, 0.4),
                        this.fx.rnd(0.018, 0.007),
                        1);
            }
        }

        for (int n = 1; n < 4; n++) {
            this.fx.lights[n].off();
        }

        if (this.shared != null) {
            this.shared.effects(d, bl);
        } else if (bl && this.car.fx != this.fx) {
            for (int o = 1; o < 4; o++) {
                GothicFx.Light light = this.car.fx.lights[o];
                this.fx.lights[o].p.set(light.p);
                this.fx.lights[o].radius = light.radius;
                this.fx.lights[o].power = light.power;
            }
        }

        if ((this.shared == null || !this.shared.visible) && !bl && this.organ.visible) {
            double p = this.organ.glow - 1.0;
            GMath.M m1 = this.organ.root.world;
            this.fx.lights[1].set(GMath.v(0.0, 3.1, 0.2).at(m1), 11.0, (1.0 + 9.0 * p) * f);
            this.fx.lights[2].set(GMath.v(-0.9, 1.0, 0.35).at(m1), 5.0, 0.9 + 2.5 * p);
            this.fx.lights[3].set(GMath.v(0.9, 1.0, 0.35).at(m1), 5.0, 0.9 + 2.5 * p);
        }

        this.fx.audio.loop(
                "wind_loop",
                v,
                bl2
                        ? 0.12 + 0.5 * GMath.clamp(k / 13.0)
                        : (bl ? GMath.clamp(Math.abs(this.car.speed) / 22.0) * 0.5 : 0.0),
                0.85 + 0.3 * GMath.clamp(k / 13.0));
        this.fx.step(d);
    }

    private void candles(double d, boolean bl, boolean bl1, boolean bl2, double e) {
        double f = this.fx.t;
        double h = this.emoteTime;
        double i = 13.1;
        GMath.V v = this.pos;
        GMath.V v1 = !bl && !bl1 ? this.vel : new GMath.V();
        boolean bl3 = bl1 && h > 2.05 && h < i;
        boolean bl4 = bl && this.car.appear > 0.5;
        GMath.M m = this.organ.root.world;
        GMath.M m1 = GMath.M.of(this.organ.base, this.organ.root.q);

        for (int j = 0; j < 6; j++) {
            GothicPlayer.Candle candle = this.candles[j];
            int k = j % 2 == 1 ? -1 : 1;
            int l = j / 2;
            double n = 30.0;
            GMath.V v2;
            if (bl3) {
                double[] bc = SHELF[l];
                double z = h - 2.05;
                v2 =
                        (z < 0.7
                                        ? GMath.v(k * 1.32, 0.35, 0.5)
                                        : (z < 1.25
                                                ? GMath.v(k * bc[0], 0.55, 0.18)
                                                : GMath.v(
                                                        k * bc[0],
                                                        bc[1] + 0.112,
                                                        z < 1.9 ? 0.1 : -0.11)))
                                .at(m);
                if (z < 2.4) {
                    n = 60.0;
                }
            } else if (bl4) {
                double[] bb = SEATS[l];
                v2 =
                        GMath.v(k * bb[0], bb[1] + 0.015 * Math.sin(f * 2.0 + j), bb[2])
                                .at(this.car.root.world);
                n = GMath.lerp(30.0, 900.0, GMath.smooth(0.5, 1.6, this.car.appear));
            } else if (bl1) {
                double g = h < 2.0 ? 0.0 : h - i;
                n = 60.0;
                if (h > 2.05 && g < 0.62) {
                    v2 =
                            (g < 0.32
                                            ? GMath.v(k * SHELF[l][0], SHELF[l][1] + 0.125, 0.22)
                                            : GMath.v(k * SHELF[l][0], 0.5, 0.34))
                                    .at(m1);
                    n = 95.0;
                } else {
                    double ba = (j - 2.5) / 2.5 * 1.15;
                    v2 =
                            GMath.v(
                                            Math.sin(ba) * 1.18,
                                            0.3 + 0.04 * Math.sin(f * 1.4 + j * 2.1),
                                            0.42 + Math.cos(ba) * 1.0)
                                    .at(m1);
                }
            } else {
                double o = f * 0.55 + j * (Math.PI * 2) / 6.0;
                double q = bl2 ? 0.25 * Math.sin(o * 2.0) : 0.0;
                double s = 1.02;
                v2 =
                        GMath.v(
                                v.x + Math.cos(o) * s,
                                (bl2 ? v.y - 0.48 : Math.max(v.y, e) - 0.07)
                                        + 0.3
                                        + 0.04 * Math.sin(f * 1.4 + j * 2.1)
                                        + q * 0.4,
                                v.z + Math.sin(o) * s);
                n = bl2 ? 120.0 : 70.0;
            }

            if (bl4 && this.car.appear > 1.6) {
                candle.p.set(v2);
                candle.v.set(0.0, 0.0, 0.0);
            } else {
                int bd = (int) Math.max(1.0, Math.ceil(d / 0.008));
                double p = d / bd;
                double r = Math.exp(-p * 2.0 * Math.sqrt(n) * 0.82);

                for (int t = 0; t < bd; t++) {
                    candle.v.add(v2.copy().sub(candle.p), n * p).sub(v1).mul(r).add(v1);
                    candle.p.add(candle.v, p);
                }

                double bf = candle.p.x - v.x;
                double u = candle.p.z - v.z;
                double w = Math.hypot(bf, u);
                double x = bl3 ? 0.5 : 0.9;
                if (w == 0.0) {
                    w = 1.0E-4;
                }

                if ((bl3 || !bl4) && w < x) {
                    candle.p.x = v.x + bf / w * x;
                    candle.p.z = v.z + u / w * x;
                }

                for (GothicPlayer.Candle candle1 : this.candles) {
                    if (candle1 != candle) {
                        GMath.V v3 = candle.p.copy().sub(candle1.p);
                        double y = v3.length();
                        if (y < 0.2 && y > 1.0E-4) {
                            candle.p.add(v3, (0.2 - y) / y * 0.5);
                            candle1.p.add(v3, -(0.2 - y) / y * 0.5);
                        }
                    }
                }
            }

            if (candle.p.distance(v2) > 12.0) {
                candle.p.set(v2);
                candle.v.set(0.0, 0.0, 0.0);
            } else if (!bl1 && !bl4) {
                GMath.V v4 = candle.p.copy().sub(v2);
                double be = v4.length();
                if (be > 0.45) {
                    candle.p.set(v2).add(v4, 0.45 / be);
                }
            }

            candle.scale = this.aura > 0.02 ? GMath.clamp(this.aura * 1.1) : 0.0;
            if (bl4) {
                candle.q.set(this.car.root.q);
            } else {
                candle.q.set(
                        GMath.Q.xyz(
                                GMath.clamp((candle.v.z - v1.z) * 0.1, -0.3, 0.3),
                                f * 0.4 + j,
                                GMath.clamp(-(candle.v.x - v1.x) * 0.1, -0.3, 0.3)));
            }

            if (candle.scale > 0.0) {
                GMath.V v5 = GMath.v(0.0, 0.098, 0.0).rot(candle.q).add(candle.p);
                GMath.V v6 = GMath.v(-candle.v.x * 0.03, 0.115, -candle.v.z * 0.03);
                if (v6.length() > 0.2) {
                    v6.norm().mul(0.2);
                }

                this.fx.flame(v5, v6, 0.062, 1.25 * this.aura, j * 1.7, 0);
            }
        }
    }

    public void shade(boolean bl) {
        if (bl && this.on.player && this.car == null) {
            this.fx.shade(this.pos, this.yaw, 0.5, 0.5, 0.5 * (1.0 - this.dissolve), false);
        }

        if (this.organ.visible) {
            this.fx.shade(
                    this.organ.base,
                    this.organ.yaw,
                    1.5,
                    0.7,
                    0.75 * (1.0 - this.organ.dissolve),
                    true);
        }
    }

    public void draws(List<GothicDraw> list) {
        if (this.dissolve < 0.999) {
            GothicRig gothicRig = this.rig;
            if (this.on.player) {
                String[] strings =
                        new String[] {
                            "torso", "head", "arm_r", "arm_l", "leg_r", "leg_l"
                        };
                GMath.Node[] nodes =
                        new GMath.Node[] {
                            gothicRig.torso,
                            gothicRig.head,
                            gothicRig.arm[0],
                            gothicRig.arm[1],
                            gothicRig.leg[0],
                            gothicRig.leg[1]
                        };

                for (int i = 0; i < 6; i++) {
                    GothicDraw.Item item = GothicDraw.Item.PLAYER;
                    String string = String.valueOf(strings[i]);
                    list.add(
                            new GothicDraw(
                                    item,
                                    "body/" + string,
                                    nodes[i].world,
                                    this.heat * 1.5 / 2.1,
                                    this.dissolve));
                }

                this.body(list, gothicRig.torso);

                for (GMath.Node node : gothicRig.leg) {
                    this.body(list, node);
                }
            }
        }

        if (this.dissolve < 0.999 && !this.emoting && this.car == null) {
            GMath.M m = this.rig.weaponMatrix();
            if (m != null) {
                for (GothicRig.WeaponPart weaponPart :
                        (List<GothicRig.WeaponPart>) GothicRig.WEAPONS.get(this.rig.weapon)) {
                    list.add(
                            new GothicDraw(
                                    this.rig.weapon,
                                    weaponPart.part,
                                    weaponPart.set,
                                    m.mul(weaponPart.local),
                                    this.heat,
                                    this.dissolve));
                }
            }
        }

        if (this.organ.visible && this.organ.dissolve < 0.999) {
            GothicDraw.tree(
                    list,
                    this.organ.root,
                    GothicDraw.Item.EMOTE,
                    this.organ.glow,
                    this.organ.dissolve);
        }

        if (this.aura > 0.02) {
            for (GothicPlayer.Candle candle : this.candles) {
                list.add(
                        new GothicDraw(
                                GothicDraw.Item.AURA,
                                "relics/candle",
                                GMath.M.of(
                                        candle.p,
                                        candle.q,
                                        GMath.v(candle.scale, candle.scale, candle.scale)),
                                1.6,
                                0.0));
            }
        }

        for (GothicFx.Sprout sprout : this.fx.sprouts) {
            if (sprout.model != null) {
                list.add(new GothicDraw(GothicDraw.Item.TRAIL, "relics/sprout", sprout.model, 1.6, 0.0));
            }
        }

        if (this.shared != null) {
            this.shared.draws(list);
        }
    }

    private void body(List<GothicDraw> list, GMath.Node node) {
        if (node.visible) {
            if (node.mesh != null) {
                list.add(
                        new GothicDraw(
                                GothicDraw.Item.PLAYER,
                                node.mesh,
                                GothicDraw.scaled(node),
                                this.heat,
                                this.dissolve));
            }

            for (GMath.Node node1 : node.kids) {
                this.body(list, node1);
            }
        }
    }

    public boolean flying() {
        return this.flying;
    }

    public GothicOrgan organ() {
        return this.organ;
    }

    double rigYaw() {
        return this.yaw;
    }

    public boolean idle() {
        return !this.on.player
                && !this.on.aura
                && !this.on.trail
                && !this.emoting
                && !this.organ.visible
                && this.car == null
                && this.aura < 0.001
                && this.fx.quiet();
    }

    static final class Candle {
        final GMath.V p = new GMath.V();
        final GMath.V v = new GMath.V();
        final GMath.Q q = new GMath.Q();
        double scale;
    }

    public static final class In {
        public final GMath.V pos = new GMath.V();
        public final GMath.V vel = new GMath.V();
        public double yaw;
        public boolean onGround = true;
        public boolean flying;
        public double lookPitch;
        public double lookYaw;
        public double lookWeight;
        public double[][] vanilla;
        public float[] clip;
        public GMath.Q body;
        public double fallSpeed = Double.NaN;
    }

    public static final class On {
        public boolean player;
        public boolean aura;
        public boolean trail;
    }
}
