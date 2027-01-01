package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class GothicCar {
    public final GMath.V p = new GMath.V();
    public double yaw;
    public double pitch;
    public double roll;
    public double speed;
    public double steer;
    public double climb;
    public double bump;
    public double fold;
    public boolean flying;
    public double appear = 9.0;
    public double dissolve;
    public double glow = 1.0;
    public boolean visible = true;
    public boolean tracks;
    public GothicFx fx;
    public final GMath.Node root = new GMath.Node("car", null, new GMath.V(), null);
    public final GMath.Node body;
    final GMath.Node steerN;
    final GMath.Node seat;
    final GMath.Node[][] wheel = new GMath.Node[2][2];
    final GMath.Node[][] blade = new GMath.Node[2][3];
    final GMath.Node[][] skirt = new GMath.Node[2][2];
    final GMath.Node[] fin = new GMath.Node[2];
    final GMath.V O = GothicData.pivot("wraith", "body");
    double spin;
    double t;
    double gone = -1.0;
    private final GothicFx.Ribbon[] tyre = new GothicFx.Ribbon[4];

    public GothicCar(GothicFx gothicFx) {
        this.fx = gothicFx;
        this.body = new GMath.Node("body", this.root, this.O, "wraith/body");
        this.steerN =
                new GMath.Node("steer", this.body, GothicRig.YOKE.copy().sub(this.O), "wraith/steer");
        this.seat = new GMath.Node("seat", this.body, GothicRig.SEAT.copy().sub(this.O), null);

        for (int i = 0; i < 2; i++) {
            String string1 = String.valueOf(GothicRig.SIDE[i]);
            String string = "_" + string1;

            for (int j = 0; j < 2; j++) {
                GMath.Node[] nodes2 = this.wheel[i];
                String string3 = String.valueOf(string);
                String string2 = String.valueOf(j);
                nodes2[j] = this.part("wheel" + string2 + string3);
                nodes2 = this.skirt[i];
                String string5 = String.valueOf(string);
                String string4 = String.valueOf(j);
                nodes2[j] = this.part("skirt" + string4 + string5);
            }

            for (int k = 0; k < 3; k++) {
                GMath.Node[] nodes = this.blade[i];
                String string7 = String.valueOf(string);
                String string6 = String.valueOf(k);
                nodes[k] = this.part("blade" + string6 + string7);
            }

            GMath.Node[] nodes1 = this.fin;
            String string8 = String.valueOf(string);
            nodes1[i] = this.part("fin" + string8);
        }
    }

    private GMath.Node part(String string) {
        GMath.Node node = this.body;
        GMath.V v = GothicData.pivot("wraith", string).sub(this.O);
        String string1 = String.valueOf(string);
        return new GMath.Node(string, node, v, "wraith/" + string1);
    }

    public void summon() {
        this.appear = 0.0;
        this.dissolve = 1.0;
        this.gone = -1.0;
        this.visible = true;
        this.fold = 0.0;
        this.flying = false;
        this.speed = this.steer = this.climb = this.bump = this.pitch = this.roll = 0.0;
        this.fx.sound("hearse_rise", this.p, 0.8, 1.0);
        this.fx.burst(this.p, 90, 4.5);
        this.fx.halo(this.p.copy().add(v(0.0, 0.05, 0.0)), v(0.0, 1.0, 0.0), 2.6, 0.8, 1.6);
    }

    public void vanish() {
        if (!(this.gone >= 0.0)) {
            this.gone = 0.0;
            this.fx.sound("dissolve", this.p, 0.7, 1.0);
            this.fx.burst(this.p, 70, 3.5);
            this.fx.audio.loop("engine_loop", this.p, 0.0, 1.0);
            this.fx.audio.loop("hover_loop", this.p, 0.0, 1.0);
        }
    }

    public void setFlying(boolean bl) {
        if (bl != this.flying) {
            this.flying = bl;
            this.fx.sound(bl ? "wheels_fold" : "wheels_down", this.p, 0.8, 1.0);
        }
    }

    public double air() {
        return GMath.smooth(0.35, 0.95, this.fold);
    }

    public void begin(double d) {
        if (this.gone >= 0.0) {
            this.gone += d;
            this.dissolve = GMath.smooth(0.0, 1.0, this.gone);
            if (this.gone > 1.05) {
                this.visible = false;
                this.gone = -1.0;
            }
        } else {
            this.appear = Math.min(9.0, this.appear + d);
            this.dissolve = 1.0 - GMath.smooth(0.1, 1.2, this.appear);
            double e = this.flying ? 1.0 : 0.0;
            this.fold = GMath.damp(this.fold, e, 2.6, d);
            if (Math.abs(this.fold - e) < 0.004) {
                this.fold = e;
            }
        }
    }

    public void pose(double d) {
        if (!(this.gone >= 0.0) && this.visible) {
            double e = this.air();
            double f = this.fold;
            this.root.p.set(this.p);
            this.root.p.y = this.root.p.y + 0.03 * e * Math.sin(this.fx.t * 1.7);
            this.root.q.set(GMath.Q.yxz(this.pitch, this.yaw, -this.roll));
            this.t += d;
            this.spin = this.spin + d * this.speed / 0.39 * (1.0 - GMath.smooth(0.02, 0.3, f));
            double g = GMath.smooth(0.0, 0.62, f);
            double h = GMath.smooth(0.35, 1.0, f);
            double i = GMath.smooth(0.66, 0.98, f);

            for (int j = 0; j < 2; j++) {
                int k = GothicRig.sg(j);

                for (int l = 0; l < 2; l++) {
                    GMath.Node node = this.wheel[j][l];
                    node.p.set(
                            node.rest.x - k * (0.4 * GMath.smooth(0.12, 1.0, g)),
                            node.rest.y
                                    - 0.095 * GMath.smooth(0.3, 1.0, g)
                                    + 0.05 * Math.sin(Math.PI * g),
                            node.rest.z);
                    node.q.set(
                            GMath.e(
                                            0.0,
                                            l == 0
                                                    ? -this.steer
                                                            * 22.0
                                                            * (1.0 - GMath.smooth(0.0, 0.25, g))
                                                    : 0.0,
                                            0.0)
                                    .mul(GMath.e(0.0, 0.0, -90.0 * g * k))
                                    .mul(GMath.e(-this.spin / (Math.PI / 180.0), 0.0, 0.0)));
                    GMath.Node node1 = this.skirt[j][l];
                    node1.visible = i > 0.01;
                    node1.s.y = Math.max(0.01, i);
                }

                for (int n = 0; n < 3; n++) {
                    this.blade[j][n].q.set(
                            GMath.Q.yxz(
                                    0.0,
                                    k
                                            * ((n == 0 ? 78 : (n == 1 ? 53 : 29)) * h
                                                    + Math.sin(this.t * 2.3 + n) * 0.7 * h)
                                            * (Math.PI / 180.0),
                                    0.0));
                }

                this.fin[j].q.set(
                        GMath.Q.xyz(0.0, 0.0, -k * GMath.lerp(6.0, 30.0, h) * (Math.PI / 180.0)));
            }

            this.steerN.q.set(GMath.Q.axis(GothicRig.WAX, -this.steer * 0.26));
            this.root.update();
            double m = Math.abs(this.speed);
            this.fx.audio.loop(
                    "engine_loop",
                    this.p,
                    (1.0 - e)
                            * (0.22 + 0.3 * GMath.clamp(m / 12.0))
                            * GMath.smooth(0.6, 1.4, this.appear),
                    0.8 + m * 0.055);
            this.fx.audio.loop(
                    "hover_loop",
                    this.p,
                    e * (0.38 + 0.25 * GMath.clamp(m / 18.0)),
                    0.85 + 0.012 * m + 0.05 * this.climb * 0.2);
            this.glow =
                    1.0
                            + 0.35 * GMath.clamp(m / 14.0)
                            + 0.25 * e
                            + 0.12 * Math.sin(this.fx.t * 9.0) * 0.3;
        }
    }

    void effects(double d, boolean bl) {
        double e = this.p.y;
        if (this.tyre[0] == null) {
            for (int i = 0; i < 4; i++) {
                this.tyre[i] = this.fx.ribbon(true);
            }
        }

        for (int n = 0; n < 4; n++) {
            GMath.V v = this.wheel[n & 1][n >> 1].world.pos();
            double f = this.fx.world.ground(v.x, v.z, e + 0.3, 0.02);
            boolean bl1 = bl && this.fold < 0.08 && e - f < 0.16;
            v.y = f + 0.012;
            this.fx.ribUp(
                    this.tyre[n],
                    v,
                    v(Math.cos(this.yaw), 0.0, -Math.sin(this.yaw)),
                    0.075,
                    3.2,
                    bl1 && this.tracks && Math.abs(this.speed) > 0.6);
            if (bl1 && this.tracks && Math.abs(this.speed) > 2.0 && this.fx.rnd() < d * 18.0) {
                this.fx.ember(
                        v,
                        v(this.fx.rnd(0.6, -0.6), this.fx.rnd(1.4, 0.3), this.fx.rnd(0.6, -0.6)),
                        this.fx.rnd(0.9, 0.3),
                        this.fx.rnd(0.02, 0.008),
                        0);
            }
        }

        if (this.visible) {
            double px = 1.0 - this.dissolve;
            double r = GMath.clamp(0.25 + Math.abs(this.speed) / 16.0 + this.fold * 0.35);
            double s = GMath.smooth(0.4, 1.0, this.fold);
            double g = flicker(this.fx.t);
            GMath.M m = this.body.world;
            GMath.Q q = this.root.q;

            for (int b = 1; b >= -1; b -= 2) {
                GMath.V v1 = v(b * 0.37, 0.58, 2.5).sub(this.O).at(m);
                double h = 0.35 + 0.75 * r + s * (0.7 + 1.1 * GMath.clamp(this.speed / 16.0));
                this.fx.flame(
                        v1,
                        v(0.0, 0.02, h).rot(q),
                        0.3 + 0.07 * s,
                        px * (0.55 + 0.9 * r + 0.5 * s),
                        b * 3.1,
                        1);
                this.fx.flame(
                        v1,
                        v(0.0, 0.01, h * 0.62).rot(q),
                        0.2 + 0.05 * s,
                        px * (0.5 + 0.8 * r + 0.6 * s),
                        b * 5.7 + 2.0,
                        1);
                if (s > 0.3 && this.fx.rnd() < d * 40.0 * GMath.clamp(0.3 + this.speed / 14.0)) {
                    this.fx.ember(
                            v1.copy()
                                    .add(
                                            v(
                                                            this.fx.rnd(0.12, -0.12),
                                                            this.fx.rnd(0.12, -0.12),
                                                            0.5)
                                                    .rot(q)),
                            v(this.fx.rnd(0.6, -0.6), this.fx.rnd(0.6, -0.6), this.fx.rnd(5.0, 2.0))
                                    .rot(q),
                            this.fx.rnd(0.8, 0.3),
                            this.fx.rnd(0.024, 0.009),
                            1);
                }
            }

            double tx = s * px;
            if (tx > 0.05) {
                GMath.V v2 = v(0.0, 0.14, 0.0).at(this.root.world);
                double j = this.fx.world.ground(v2.x, v2.z, v2.y, 0.02);
                if (v2.y - j < 2.4 && this.fx.rnd() < d * 50.0) {
                    double k = this.fx.rnd(Math.PI * 2);
                    double l = this.fx.rnd(1.0, 0.4);
                    this.fx.ember(
                            v(v2.x + Math.cos(k) * l, j + 0.04, v2.z + Math.sin(k) * l),
                            v(Math.cos(k) * 3.4, 0.4, Math.sin(k) * 3.4),
                            this.fx.rnd(0.8, 0.3),
                            this.fx.rnd(0.02, 0.008),
                            0);
                }
            }

            this.fx.lights[1].set(v(0.0, 0.8, -3.6).at(this.root.world), 9.0, 3.4 * px * g);
            this.fx.lights[2].set(
                    v(0.0, -0.12 - 0.2 * this.fold, 0.2).at(this.root.world),
                    7.0,
                    (0.7 + 2.2 * tx) * px * g);
            this.fx.lights[3].set(
                    v(0.0, 0.7, 3.3).at(this.root.world), 6.0, (1.2 + 2.6 * r) * px * g);
        } else {
            for (int o = 1; o < 4; o++) {
                this.fx.lights[o].off();
            }
        }
    }

    private static GMath.V v(double d, double e, double f) {
        return GMath.v(d, e, f);
    }

    static double flicker(double d) {
        return 0.85 + 0.15 * Math.sin(d * 13.0) + 0.1 * Math.sin(d * 7.3);
    }

    public void beginFx(double d) {
        this.fx.begin(d);
    }

    public void finishFx(double d, boolean bl) {
        this.effects(d, bl);
        this.fx.step(d);
    }

    public void draws(List<GothicDraw> list) {
        if (this.visible && this.dissolve < 0.999) {
            GothicDraw.tree(list, this.root, GothicDraw.Item.CAR, this.glow, this.dissolve);
        }
    }
}
