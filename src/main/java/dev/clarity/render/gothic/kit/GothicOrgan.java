package dev.clarity.render.gothic.kit;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GothicOrgan {
    static final double T0 = 2.2;
    static final double FIN = 10.2;
    static final double REL = 13.1;
    static final double END = 17.4;
    private static final double KW = 0.0236;
    private static final int[] WHITE = new int[] {0, 2, 4, 5, 7, 9, 11};
    private static final int[] TOP =
            new int[] {316, 297, 276, 214, 226, 236, 226, 214, 250, 268, 250};
    final GMath.Node root = new GMath.Node("organ", null, new GMath.V(), null);
    final List<GothicOrgan.Pipe> pipes = new ArrayList<>();
    final List<GothicOrgan.Key> keys = new ArrayList<>();
    private final List<List<GothicOrgan.Chord>> play =
            List.of(new ArrayList<>(), new ArrayList<>());
    final GMath.V base = new GMath.V();
    boolean visible;
    boolean closing;
    double dissolve = 1.0;
    double glow = 1.0;
    int ni;
    int pn;
    double yaw;

    GothicOrgan() {
        for (String string : GothicData.PIVOTS) {
            String string1 = string.substring(0, string.indexOf(32));
            if (string1.startsWith("organ/") && !string1.startsWith("organ/key")) {
                String string2 = string1.substring(6);
                GMath.V v = GothicData.pivot("organ", string2);
                GMath.Node node = new GMath.Node(string2, this.root, v, string1);
                if (string2.startsWith("pipe")) {
                    GothicOrgan.Pipe pipe = new GothicOrgan.Pipe();
                    pipe.n = node;
                    pipe.i = Integer.parseInt(string2.replaceAll("^pipe(\\d+).*", "$1"));
                    pipe.x = v.x;
                    pipe.y = v.y;
                    pipe.z = v.z;
                    pipe.top = TOP[pipe.i] / 100.0;
                    this.pipes.add(pipe);
                }
            }
        }

        this.pipes.sort(Comparator.comparingDouble(pipe1 -> pipe1.x));

        for (int i = 0; i < 2; i++) {
            double d = i == 1 ? 1.09 : 1.01;
            double e = i == 1 ? -0.125 : 0.0;

            for (int k = 0; k < 28; k++) {
                double h = (k - 13.5) * 0.0236;
                this.key("key_w", h, d, e, i, 48 + 12 * (k / 7) + WHITE[k % 7], d);
                if (k % 7 != 2 && k % 7 != 6 && k < 27) {
                    this.key(
                            "key_b",
                            h + 0.0118,
                            d,
                            e,
                            i,
                            48 + 12 * (k / 7) + WHITE[k % 7] + 1,
                            d + 0.011);
                }
            }
        }

        for (double[] f : GothicData.NOTES) {
            int j = (int) f[3];
            GothicOrgan.Key key1 = this.keyAt((int) f[2], j);
            if (key1 != null) {
                List<GothicOrgan.Chord> list1 = this.play.get(j);
                GothicOrgan.Chord chord1 =
                        list1.isEmpty() ? null : (GothicOrgan.Chord) list1.get(list1.size() - 1);
                if (chord1 == null || Math.abs(chord1.t - f[0]) >= 0.01) {
                    chord1 = new GothicOrgan.Chord();
                    chord1.t = f[0];
                    chord1.d = f[1];
                    list1.add(chord1);
                }

                chord1.k.add(key1);
            }
        }

        for (List<GothicOrgan.Chord> list : this.play) {
            for (GothicOrgan.Chord chord : list) {
                double g = 9.0;
                double l = -9.0;

                for (GothicOrgan.Key key : chord.k) {
                    g = Math.min(g, key.x);
                    l = Math.max(l, key.x);
                }

                chord.c = (g + l) / 2.0;
            }
        }
    }

    private void key(String string, double d, double e, double f, int i, int j, double g) {
        GothicOrgan.Key key = new GothicOrgan.Key();
        GMath.Node node = this.root;
        GMath.V v = GMath.v(d, e, f);
        String string1 = String.valueOf(string);
        key.n = new GMath.Node(string, node, v, "organ/" + string1);
        key.man = i;
        key.midi = j;
        key.x = d;
        key.y = g;
        this.keys.add(key);
    }

    GothicOrgan.Key keyAt(int i, int j) {
        for (GothicOrgan.Key key : this.keys) {
            if (key.midi == i && key.man == j) {
                return key;
            }
        }

        return null;
    }

    public boolean visible() {
        return this.visible;
    }

    GothicOrgan.Hand hand(int i, double d) {
        List<GothicOrgan.Chord> list = this.play.get(i);
        int j = 0;

        while (j < list.size() && ((GothicOrgan.Chord) list.get(j)).t <= d) {
            j++;
        }

        GothicOrgan.Chord chord = (GothicOrgan.Chord) list.get(Math.max(0, j - 1));
        GothicOrgan.Chord chord1 = (GothicOrgan.Chord) list.get(Math.min(list.size() - 1, j));
        double e =
                chord == chord1
                        ? 1.0
                        : GMath.smooth(
                                0.0, 1.0, (d - chord.t) / Math.max(0.01, chord1.t - chord.t));
        GothicOrgan.Hand hand = new GothicOrgan.Hand();
        hand.x = GMath.lerp(chord.c, chord1.c, e);
        hand.dn = d >= chord.t && d < chord.t + chord.d ? 1.0 : 0.0;
        hand.next = chord1.t - d;
        return hand;
    }

    void place() {
        this.root.q.set(GMath.Q.axis(GMath.v(0.0, 1.0, 0.0), this.yaw));
        this.root.update();
    }

    void step(double d, double e, GothicFx gothicFx, GMath.V v, Runnable runnable) {
        double f = GMath.smooth(0.15, 2.0, d);
        double g = GMath.smooth(14.049999999999999, 15.399999999999999, d);
        this.root.p.set(this.base);
        this.root.p.y -= 3.35 * (1.0 - f) + 3.35 * g;
        this.place();
        GMath.M m = this.root.world;
        this.dissolve = Math.max((1.0 - GMath.smooth(0.2, 1.9, d)) * 0.55, g * 0.6);
        if (f < 1.0 || g > 0.0 && g < 1.0) {
            for (int i = 0; i < 4; i++) {
                GMath.V v1 = GMath.v(gothicFx.rnd(1.3, -1.3), 0.0, gothicFx.rnd(0.0, -0.75)).at(m);
                v1.y = this.base.y + 0.02;
                gothicFx.ember(
                        v1,
                        GMath.v(
                                gothicFx.rnd(0.5, -0.5),
                                gothicFx.rnd(2.6, 0.4),
                                gothicFx.rnd(0.5, -0.5)),
                        gothicFx.rnd(1.1, 0.4),
                        gothicFx.rnd(0.026, 0.008),
                        gothicFx.rnd() < 0.5 ? 1 : 0);
            }

            if (gothicFx.rnd() < 0.25) {
                GMath.V v3 = GMath.v(gothicFx.rnd(1.3, -1.3), 0.0, gothicFx.rnd(0.1, -0.8)).at(m);
                v3.y = this.base.y + 0.1;
                gothicFx.puff(
                        v3,
                        GMath.v(
                                gothicFx.rnd(0.3, -0.3),
                                gothicFx.rnd(0.5, 0.2),
                                gothicFx.rnd(0.3, -0.3)),
                        gothicFx.rnd(0.9, 0.5),
                        1.6,
                        0.3);
            }
        }

        double[][] n = GothicData.NOTES;
        int o = this.pipes.size();

        while (this.ni < n.length && n[this.ni][0] <= d) {
            double[] h = n[this.ni++];
            int j = (int) h[3];
            GothicOrgan.Key key = this.keyAt((int) h[2], j);
            if (key != null) {
                key.on = h[0] + h[1];
            }

            int k = (int) GMath.clamp(Math.round((h[2] - 48.0) / 42.0 * (o - 1)), 0.0, o - 1);
            GothicOrgan.Pipe pipe = (GothicOrgan.Pipe) this.pipes.get(j == 1 ? k : k * 7 % o);
            pipe.glow = 1.0;
            pipe.bump = 1.0;
            if (j == 1) {
                GMath.V v2 = GMath.v(pipe.x, pipe.top + 0.03, pipe.z).at(m);
                gothicFx.halo(v2, GMath.v(0.0, 1.0, 0.0), 0.28, 0.55, 0.9);

                for (int l = 0; l < 2; l++) {
                    gothicFx.ember(
                            v2,
                            GMath.v(
                                    gothicFx.rnd(0.3, -0.3),
                                    gothicFx.rnd(2.2, 1.0),
                                    gothicFx.rnd(0.3, -0.3)),
                            gothicFx.rnd(1.2, 0.6),
                            gothicFx.rnd(0.022, 0.01),
                            1);
                }
            }
        }

        double[] p = GothicData.PEDAL;

        while (this.pn < p.length && p[this.pn] <= d) {
            this.pn++;

            for (GothicOrgan.Pipe pipe1 : this.pipes) {
                if (pipe1.i <= 1 || pipe1.i == 9) {
                    pipe1.glow = 1.25;
                }
            }

            if (this.pn >= p.length - 1) {
                for (GothicOrgan.Pipe pipe2 : this.pipes) {
                    pipe2.glow = 1.7;
                }

                if (this.pn == p.length - 1) {
                    gothicFx.halo(
                            GMath.v(v.x, this.base.y + 0.05, v.z),
                            GMath.v(0.0, 1.0, 0.0),
                            3.4,
                            1.1,
                            2.0);
                    gothicFx.halo(
                            GMath.v(0.0, 2.0, -0.4).at(m),
                            GMath.v(0.0, 0.0, 1.0).rot(this.root.q),
                            3.0,
                            1.0,
                            1.6);
                    gothicFx.burst(v, 120, 5.0);
                    runnable.run();
                }
            }
        }

        boolean bl = d > 10.2 && d < 13.1;
        double q = 0.0;

        for (GothicOrgan.Pipe pipe3 : this.pipes) {
            pipe3.glow =
                    bl ? GMath.damp(pipe3.glow, 1.25, 3.0, e) : pipe3.glow * Math.exp(-e * 3.4);
            pipe3.bump = pipe3.bump * Math.exp(-e * 9.0);
            pipe3.n.p.y = pipe3.y + 0.018 * pipe3.bump;
            q += pipe3.glow;
        }

        for (GothicOrgan.Key key1 : this.keys) {
            double r = key1.on > d ? 1.0 : 0.0;
            key1.dn = GMath.damp(key1.dn, r, r > 0.0 ? 45.0 : 22.0, e);
            key1.n.p.y = (key1.man == 1 ? 1.09 : 1.01) - 0.0085 * key1.dn;
        }

        this.root.update();
        this.glow = 1.0 + 0.7 * q / o;
    }

    void close(double d) {
        if (this.closing) {
            this.dissolve = Math.min(1.0, this.dissolve + d * 1.6);
            this.root.p.y -= d * 0.7;
            this.root.update();
            if (this.dissolve >= 1.0) {
                this.visible = false;
                this.closing = false;
            }
        }
    }

    private static final class Chord {
        double t;
        double d;
        double c;
        final List<GothicOrgan.Key> k = new ArrayList<>();
    }

    static final class Hand {
        double x;
        double dn;
        double next;
    }

    static final class Key {
        GMath.Node n;
        int man;
        int midi;
        double x;
        double y;
        double dn;
        double on;
    }

    static final class Pipe {
        GMath.Node n;
        int i;
        double x;
        double y;
        double z;
        double top;
        double glow;
        double bump;
    }
}
