package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.render.armor.ArmourSnap;

public final class GoreShow {
    public static final String[] KILLS =
            new String[] {"Reaper", "Slam", "Grave", "Impale", "Harvest"};
    public final GoreSim sim;
    public final GoreShow.Kind kind;
    public double t = 0.0;
    public double real = 0.0;
    public double timeScale = 1.0;
    final double[] vFeet;
    final double[] vFwd;
    final double[] vRight;
    final double[] up = new double[] {0.0, 1.0, 0.0};
    final double vHeight;
    final List<GoreSim.Piece> victim = new ArrayList<>();
    boolean ragdoll = false;
    public final boolean cutscene;
    final double[] kStart;
    double kYaw;
    double kYaw0;
    public final boolean kSlim;
    public double[] kFeet;
    public final PuppetRig.Pose kPose = new PuppetRig.Pose();
    final List<PuppetRig.Box[]> afterimages = new ArrayList<>();
    final List<Double> afterAge = new ArrayList<>();
    double lastGhost = -1.0;
    public int weapon = 1;
    public GoreWeapons.Frame wFrame;
    public GoreWeapons.Frame wPrev;
    public double wGlow = 1.0;
    public double wFade = 0.0;
    final List<GoreWeapons.Frame> smear = new ArrayList<>();
    private boolean stuck = false;
    private int strike = 0;
    private final Map<GoreSim.Piece, double[]> bounds = new IdentityHashMap<>();
    private final Map<GoreSim.Piece, Integer> struck = new IdentityHashMap<>();
    public double[] camPos;
    public double camYaw;
    public double camPitch;
    public double camRoll;
    public double fade = 0.0;
    private final double[] shX = new double[3];
    private final double[] shV = new double[3];
    private double shR;
    private double shRV;
    private GoreSim.World camWorld;
    private double camFit = 1.0;
    private final boolean[] done = new boolean[24];
    private double lastDt = 0.0;
    private double showDt = 0.0;
    private final long seed;
    public ArmourSnap.Atlas killerAtlas;
    static boolean EASE = true;
    private double[] corr;
    private static final int[] BODY_PARTS = new int[] {0, 1, 4, 5};
    private final List<Object[]> joints = new ArrayList<>();
    private double[] buckleDir;
    private double[] catchFist;
    private double[] skyAt;
    static double W_KEEP = 0.0;
    static double W_TH = 2.35;
    static double W_OUT = 0.3;
    static double R_REACH = 1.4;
    static double R_KF = 0.6;
    static double R_KB = 0.9;
    static double R_KR = -0.2;
    static double R_NF = -0.3;
    static double R_NR = 2.0;
    private Double backDrop;
    private double[] slamAt;
    private double slamTh;
    private double graveTap = -1.0;
    private double graveSinkAt = -1.0;
    private double[] graveTapAt;
    private final Map<GoreSim.Piece, double[]> graveStart = new IdentityHashMap<>();
    public double swordBlood = 0.0;
    private double impLand = -1.0;
    private double impPull = 0.0;
    private double[] impTip;
    private double[] impEntry;
    private double[] impLeapFrom;
    private GoreWeapons.Frame pinFrame;
    private final Map<GoreSim.Piece, double[]> pinStart = new IdentityHashMap<>();
    private boolean pinned = false;
    private boolean ripped = false;
    static double H_DIST = 1.6;
    static double H_ALPHA = 0.4;
    static double H_OFF = -0.2;
    static double H_H = 0.95;
    static double H_FWD = 0.2;
    static double HA_D = 1.0;
    static double HA_H = 1.0;
    static double HA_OFF = -0.5;
    private final Map<GoreSim.Piece, Double> burnStart = new IdentityHashMap<>();
    private static final int PF = 13;
    private static final int MAX_P = 3200;
    private final float[] parts = new float[41600];
    private int nParts;

    public GoreShow(
            GoreShow.Kind kind,
            long l,
            float[] f,
            int[][] i,
            double[] d,
            double e,
            double[] g,
            double h,
            boolean bl) {
        this(kind, l, f, i, d, e, g, h, bl, null);
    }

    public GoreShow(
            GoreShow.Kind kind,
            long l,
            float[] f,
            int[][] i,
            double[] d,
            double e,
            double[] g,
            double h,
            boolean bl,
            ArmourSnap.Atlas atlas) {
        this.kind = kind;
        this.seed = l;
        this.sim = new GoreSim(l);
        if (atlas != null) {
            this.sim.texSize = 128.0;
        }

        this.vFeet = (double[]) d.clone();
        this.vHeight = e;
        byte b = 15;
        double[] j = new double[] {f[b + 9], 0.0, f[b + 11]};
        double k = Math.hypot(j[0], j[2]);
        if (k < 1.0E-4) {
            j = new double[] {0.0, 0.0, -1.0};
        } else {
            j = new double[] {j[0] / k, 0.0, j[2] / k};
        }

        this.vFwd = new double[] {-j[0], 0.0, -j[2]};
        this.vRight = GoreSim.cross(this.vFwd, this.up);

        for (int m = 0; m < 6; m++) {
            int n = m * b;
            double[] o = new double[] {f[n], f[n + 1], f[n + 2]};
            double[] p = new double[] {f[n + 3], f[n + 4], f[n + 5]};
            double[] q = new double[] {f[n + 6], f[n + 7], f[n + 8]};
            double[] r = new double[] {f[n + 9], f[n + 10], f[n + 11]};
            double[] s = new double[] {f[n + 12], f[n + 13], f[n + 14]};
            double tx = f[4 * b + 13] / 6.0;
            GoreSim.Piece piece =
                    this.sim.addBox(o, p, q, r, s, i[m], (m == 0 ? 0.5 : 0.25) * tx, 0, m);
            if (atlas != null) {
                for (ArmourSnap.Piece piece1 : ArmourSnap.pieces()) {
                    if (piece1.part() == m && atlas.has[piece1.slot()]) {
                        int[] u = ArmourSnap.SLOT_ORIGIN[piece1.slot()];
                        double v = piece1.inflate() * tx;
                        this.sim.armour(
                                piece,
                                s[0] + v,
                                s[1] + v,
                                s[2] + v,
                                u[0] + piece1.u(),
                                u[1] + piece1.v(),
                                piece1.dx(),
                                piece1.dy(),
                                piece1.dz(),
                                piece1.mirror(),
                                atlas.glint[piece1.slot()]);
                    }
                }
            }

            piece.held = true;
            this.victim.add(piece);
        }

        this.cutscene = g != null;
        if (this.cutscene) {
            this.kStart = (double[]) g.clone();
            this.kFeet = (double[]) g.clone();
            this.kSlim = bl;
            double w = this.vFeet[0] - this.kStart[0];
            double x = this.vFeet[2] - this.kStart[2];
            this.kYaw = Math.atan2(-w, x);
            this.kYaw0 = this.kYaw;
        } else {
            this.kStart = null;
            this.kFeet = null;
            this.kSlim = false;
            this.kYaw = h;
            this.kYaw0 = this.kYaw;
        }

        this.update(0.0, null);
    }

    public double duration() {
        return 30.0;
    }

    public double cutLength() {
        return !this.cutscene
                ? 0.0
                : (this.kind == GoreShow.Kind.REAPER
                        ? 4.3
                        : (this.kind == GoreShow.Kind.GRAVE
                                ? 3.7
                                : (this.kind == GoreShow.Kind.IMPALE
                                        ? 3.6
                                        : (this.kind == GoreShow.Kind.HARVEST ? 3.6 : 3.5))));
    }

    public boolean cameraActive() {
        return this.cutscene && this.real < this.cutLength();
    }

    public boolean finished() {
        return this.real > this.duration();
    }

    static double sat(double d) {
        return d < 0.0 ? 0.0 : (d > 1.0 ? 1.0 : d);
    }

    static double sm(double d, double e, double f) {
        double g = sat((f - d) / (e - d));
        return g * g * (3.0 - 2.0 * g);
    }

    static double ease3(double d) {
        d = sat(d);
        return d < 0.5 ? 4.0 * d * d * d : 1.0 - Math.pow(-2.0 * d + 2.0, 3.0) / 2.0;
    }

    static double swingEase(double d) {
        d = sat(d);
        return d * d * d * (d * (6.0 * d - 15.0) + 10.0);
    }

    static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    static double[] lerp3(double[] d, double[] e, double f) {
        return new double[] {lerp(d[0], e[0], f), lerp(d[1], e[1], f), lerp(d[2], e[2], f)};
    }

    static double[] add(double[] d, double[] e, double f) {
        return new double[] {d[0] + e[0] * f, d[1] + e[1] * f, d[2] + e[2] * f};
    }

    static double[] sub(double[] d, double[] e) {
        return new double[] {d[0] - e[0], d[1] - e[1], d[2] - e[2]};
    }

    static double[] scl(double[] d, double e) {
        return new double[] {d[0] * e, d[1] * e, d[2] * e};
    }

    static double len(double[] d) {
        return Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
    }

    boolean once(int i, boolean bl) {
        if (bl && !this.done[i]) {
            this.done[i] = true;
            return true;
        } else {
            return false;
        }
    }

    double rnd(double d, double e) {
        return this.sim.rnd(d, e);
    }

    static double[] dirIn(double[] d, double[] e, double f, double g, double h) {
        return GoreSim.norm(new double[] {d[0] * f + e[0] * h, g, d[2] * f + e[2] * h});
    }

    static double[] ptIn(double[] d, double[] e, double[] f, double g, double h, double i) {
        return new double[] {d[0] + e[0] * g + f[0] * i, d[1] + h, d[2] + e[2] * g + f[2] * i};
    }

    static GoreWeapons.Frame swing(double[] d, double[] e, double[] f, double g, double h) {
        double i = GoreSim.dot(f, e);
        double[] j = GoreSim.norm(add(f, e, -i));
        double[] k = GoreSim.cross(e, j);
        double[] l =
                GoreSim.norm(
                        new double[] {
                            j[0] * Math.cos(g) + k[0] * Math.sin(g),
                            j[1] * Math.cos(g) + k[1] * Math.sin(g),
                            j[2] * Math.cos(g) + k[2] * Math.sin(g)
                        });
        double[] m = GoreSim.cross(l, e);
        return new GoreWeapons.Frame(add(d, l, h), m, l, e, 1.0);
    }

    static GoreWeapons.Frame turnOver(GoreWeapons.Frame frame, double d) {
        if (d == 0.0) {
            return frame;
        }

        double[] e = frame.y();
        return new GoreWeapons.Frame(
                frame.o(), rot(frame.x(), e, d), e, rot(frame.z(), e, d), frame.s());
    }

    static GoreWeapons.Frame gripAt(GoreWeapons.Frame frame, double d, double[] e) {
        double[] f = frame.at(GoreWeapons.snathX(d), d, 0.0);
        return new GoreWeapons.Frame(
                add(frame.o(), sub(e, f), 1.0), frame.x(), frame.y(), frame.z(), frame.s());
    }

    private GoreWeapons.Frame holdIn(PuppetRig.Pose pose, GoreWeapons.Frame frame, double d) {
        double[] e = (double[]) pose.armL.clone();
        this.aim(pose, true, frame.at(GoreWeapons.snathX(1.1), 1.1, 0.0));
        double[] f = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim)[0];
        GoreWeapons.Frame frame1 = gripAt(frame, 1.1, f);
        GoreWeapons.Frame frame2 = this.clearAboutGrip(frame1, f, pose);
        if (d > 0.0) {
            PuppetRig.Pose pose1 = pose.copy();
            this.aim(pose1, false, frame2.at(GoreWeapons.snathX(0.5), 0.5, 0.0));

            for (int i = 0; i < 3; i++) {
                pose.armL[i] = lerp(pose.armL[i], pose1.armL[i], d);
            }

            if (d > 0.5) {
                double[] g = PuppetRig.fist(this.kFeet, this.kYaw, pose, false, this.kSlim)[0];
                GoreWeapons.Frame frame3 = twoHands(frame2, f, g);
                frame2 = this.clearAboutGrip(frameLerp(frame2, frame3, sm(0.5, 1.0, d)), f, pose);
            }
        }

        if (EASE) {
            frame2 = gripAt(this.easeCorrection(frame1, frame2), 1.1, f);
        }

        if (d > 0.0) {
            PuppetRig.Pose pose2 = pose.copy();
            this.aim(pose2, false, frame2.at(GoreWeapons.snathX(0.5), 0.5, 0.0));
            double h = sm(0.0, 1.0, d);

            for (int j = 0; j < 3; j++) {
                pose.armL[j] = lerp(e[j], pose2.armL[j], h);
            }
        }

        return frame2;
    }

    private GoreWeapons.Frame easeCorrection(GoreWeapons.Frame frame, GoreWeapons.Frame frame1) {
        double[] d = sub(frame1.o(), frame.o());
        double[] e =
                new double[] {
                    GoreSim.dot(d, frame.x()),
                    GoreSim.dot(d, frame.y()),
                    GoreSim.dot(d, frame.z()),
                    GoreSim.dot(frame1.x(), frame.x()),
                    GoreSim.dot(frame1.x(), frame.y()),
                    GoreSim.dot(frame1.x(), frame.z()),
                    GoreSim.dot(frame1.y(), frame.x()),
                    GoreSim.dot(frame1.y(), frame.y()),
                    GoreSim.dot(frame1.y(), frame.z())
                };
        if (this.corr == null) {
            this.corr = (double[]) e.clone();
        }

        double f = 1.0 - Math.exp(-Math.max(this.lastDt, 1.0E-4) * 22.0);

        for (int i = 0; i < 9; i++) {
            this.corr[i] = this.corr[i] + (e[i] - this.corr[i]) * f;
        }

        double[] j =
                add(
                        add(add(frame.o(), frame.x(), this.corr[0]), frame.y(), this.corr[1]),
                        frame.z(),
                        this.corr[2]);
        double[] g =
                add(
                        add(scl(frame.x(), this.corr[3]), frame.y(), this.corr[4]),
                        frame.z(),
                        this.corr[5]);
        double[] h =
                add(
                        add(scl(frame.x(), this.corr[6]), frame.y(), this.corr[7]),
                        frame.z(),
                        this.corr[8]);
        h = GoreSim.norm(h);
        g = GoreSim.norm(add(g, h, -GoreSim.dot(g, h)));
        return new GoreWeapons.Frame(j, g, h, GoreSim.cross(g, h), frame1.s());
    }

    static GoreWeapons.Frame turnBetween(
            GoreWeapons.Frame frame, GoreWeapons.Frame frame1, double d) {
        if (d <= 0.0) {
            return frame;
        }

        if (d >= 1.0) {
            return frame1;
        }

        double[][] e = new double[][] {frame.x(), frame.y(), frame.z()};
        double[][] f = new double[][] {frame1.x(), frame1.y(), frame1.z()};
        double[][] g = new double[3][3];

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    g[j][k] = g[j][k] + f[i][j] * e[i][k];
                }
            }
        }

        double n = Math.max(-1.0, Math.min(1.0, (g[0][0] + g[1][1] + g[2][2] - 1.0) / 2.0));
        double o = Math.acos(n);
        double[] h =
                lerp3(
                        frame.at(GoreWeapons.snathX(1.1), 1.1, 0.0),
                        frame1.at(GoreWeapons.snathX(1.1), 1.1, 0.0),
                        d);
        if (!(o < 1.0E-5) && !(Math.PI - o < 0.001)) {
            double[] l =
                    GoreSim.norm(
                            new double[] {g[2][1] - g[1][2], g[0][2] - g[2][0], g[1][0] - g[0][1]});
            double m = o * d;
            GoreWeapons.Frame frame2 =
                    new GoreWeapons.Frame(
                            new double[3],
                            rot(frame.x(), l, m),
                            rot(frame.y(), l, m),
                            rot(frame.z(), l, m),
                            lerp(frame.s(), frame1.s(), d));
            return gripAt(frame2, 1.1, h);
        } else {
            return gripAt(frameLerp(frame, frame1, d), 1.1, h);
        }
    }

    static GoreWeapons.Frame frameLerp(
            GoreWeapons.Frame frame, GoreWeapons.Frame frame1, double d) {
        if (d <= 0.0) {
            return frame;
        }

        if (d >= 1.0) {
            return frame1;
        }

        double[] e = GoreSim.norm(lerp3(frame.y(), frame1.y(), d));
        double[] f = lerp3(frame.x(), frame1.x(), d);
        f = GoreSim.norm(add(f, e, -GoreSim.dot(f, e)));
        return new GoreWeapons.Frame(
                lerp3(frame.o(), frame1.o(), d),
                f,
                e,
                GoreSim.cross(f, e),
                lerp(frame.s(), frame1.s(), d));
    }

    private GoreWeapons.Frame clearOfBody(GoreWeapons.Frame frame, PuppetRig.Pose pose) {
        PuppetRig.Box[] boxs = PuppetRig.boxes(this.kFeet, this.kYaw, pose, this.kSlim);

        for (int i = 0; i < 4; i++) {
            double[] d = new double[3];
            double e = 0.0;

            for (int j = 0; j < 2; j++) {
                PuppetRig.Box box = boxs[j];
                double f = 0.045;

                for (int k = 0; k <= 30; k++) {
                    double[] g;
                    if (k <= 20) {
                        double h = 1.76 * k / 20.0;
                        g = frame.at(GoreWeapons.snathX(h), h, 0.0);
                    } else {
                        g = spineAt(frame, (k - 21) / 9.0);
                    }

                    double[] tx = sub(g, box.c());
                    double l = GoreSim.dot(tx, box.ax());
                    double m = GoreSim.dot(tx, box.ay());
                    double n = GoreSim.dot(tx, box.az());
                    double o = box.h()[0] + f - Math.abs(l);
                    double p = box.h()[1] + f - Math.abs(m);
                    double q = box.h()[2] + f - Math.abs(n);
                    if (!(o <= 0.0) && !(p <= 0.0) && !(q <= 0.0)) {
                        double[] r;
                        double s;
                        if (o < q) {
                            r = scl(box.ax(), Math.signum(l) == 0.0 ? 1.0 : Math.signum(l));
                            s = o;
                        } else {
                            r = scl(box.az(), Math.signum(n) == 0.0 ? 1.0 : Math.signum(n));
                            s = q;
                        }

                        if (s > e) {
                            e = s;
                            d = scl(r, s + 0.005);
                        }
                    }
                }
            }

            if (e <= 0.0) {
                break;
            }

            frame =
                    new GoreWeapons.Frame(
                            add(frame.o(), d, 1.0), frame.x(), frame.y(), frame.z(), frame.s());
        }

        return frame;
    }

    private GoreWeapons.Frame clearAboutGrip(
            GoreWeapons.Frame frame, double[] d, PuppetRig.Pose pose) {
        PuppetRig.Box[] boxs = PuppetRig.boxes(this.kFeet, this.kYaw, pose, this.kSlim);
        double e = this.kFeet[1] + 0.03;
        double f = 0.0;

        for (int i = 0; i < 40 && f < 1.0; i++) {
            double g = 0.0;
            double[] h = null;
            double[] j = null;

            for (int k = 0; k <= 40; k++) {
                double[] l;
                if (k <= 30) {
                    double m = 1.76 * k / 30.0;
                    l = frame.at(GoreWeapons.snathX(m), m, 0.0);
                } else {
                    l = spineAt(frame, (k - 31) / 9.0);
                }

                if (!(len(sub(l, d)) < 0.13)) {
                    if (l[1] < e && e - l[1] > g) {
                        g = e - l[1];
                        h = l;
                        j = new double[] {0.0, g + 0.005, 0.0};
                    }

                    for (int n : BODY_PARTS) {
                        PuppetRig.Box box = boxs[n];
                        double o = 0.04;
                        double[] p = sub(l, box.c());
                        double q = GoreSim.dot(p, box.ax());
                        double r = GoreSim.dot(p, box.ay());
                        double s = GoreSim.dot(p, box.az());
                        double tx = box.h()[0] + o - Math.abs(q);
                        double u = box.h()[1] + o - Math.abs(r);
                        double v = box.h()[2] + o - Math.abs(s);
                        if (!(tx <= 0.0) && !(u <= 0.0) && !(v <= 0.0)) {
                            double[] w = GoreSim.norm(sub(l, d));
                            double[][] x =
                                    new double[][] {
                                        scl(box.ax(), q >= 0.0 ? 1.0 : -1.0),
                                        scl(box.az(), s >= 0.0 ? 1.0 : -1.0),
                                        scl(box.ay(), r >= 0.0 ? 1.0 : -1.0)
                                    };
                            double[] y = new double[] {tx, v, u * 1.4};
                            double z = Double.MAX_VALUE;
                            double[] ba = null;

                            for (int bb = 0; bb < 3; bb++) {
                                double[] bc = add(x[bb], w, -GoreSim.dot(x[bb], w));
                                double bd = len(bc);
                                if (!(bd < 0.2)) {
                                    double be = y[bb] / bd;
                                    if (be < z) {
                                        z = be;
                                        ba =
                                                scl(
                                                        bc,
                                                        (Math.min(y[bb], bb == 2 ? u : y[bb])
                                                                        + 0.005)
                                                                / (bd * bd));
                                    }
                                }
                            }

                            if (ba != null && z > g) {
                                g = z;
                                h = l;
                                j = ba;
                            }
                        }
                    }
                }
            }

            if (h == null) {
                break;
            }

            double[] bf = sub(h, d);
            double bg = len(bf);
            double[] bh = GoreSim.cross(bf, j);
            if (len(bh) < 1.0E-6) {
                break;
            }

            bh = GoreSim.norm(bh);
            double bi = Math.min(Math.min(0.25, 1.0 - f), len(j) / bg * 1.1);
            f += bi;
            double[] bj = add(d, rot(sub(frame.o(), d), bh, bi), 1.0);
            frame =
                    new GoreWeapons.Frame(
                            bj,
                            rot(frame.x(), bh, bi),
                            rot(frame.y(), bh, bi),
                            rot(frame.z(), bh, bi),
                            frame.s());
        }

        return frame;
    }

    static GoreWeapons.Frame twoHands(GoreWeapons.Frame frame, double[] d, double[] e) {
        double[] f = GoreSim.norm(sub(d, e));
        if (GoreSim.dot(f, frame.y()) < 0.2) {
            f = frame.y();
        }

        double[] g = GoreSim.cross(f, frame.z());
        if (len(g) < 1.0E-4) {
            g = frame.x();
        }

        g = GoreSim.norm(g);
        double[] h = GoreSim.cross(g, f);
        return gripAt(new GoreWeapons.Frame(frame.o(), g, f, h, 1.0), 1.1, d);
    }

    void camera(GoreShow.CamKey[] camKeys) {
        double[] d = this.kStart;
        double[] e = this.vFeet;
        double[] f = new double[] {(d[0] + e[0]) / 2.0, Math.min(d[1], e[1]), (d[2] + e[2]) / 2.0};
        double[] g = GoreSim.norm(new double[] {e[0] - d[0], 0.0, e[2] - d[2]});
        double[] h = GoreSim.cross(g, this.up);
        double i = this.t;
        int j = 0;

        while (j < camKeys.length - 2 && i > camKeys[j + 1].t) {
            j++;
        }

        GoreShow.CamKey camKey = camKeys[j];
        GoreShow.CamKey camKey1 = camKeys[Math.min(camKeys.length - 1, j + 1)];
        double k = camKey1.t > camKey.t ? sm(camKey.t, camKey1.t, i) : 1.0;
        double[] l = lerp3(camKey.pos, camKey1.pos, k);
        double[] m = lerp3(camKey.look, camKey1.look, k);
        double[] n =
                new double[] {
                    f[0] + h[0] * l[0] + g[0] * l[2], f[1] + l[1], f[2] + h[2] * l[0] + g[2] * l[2]
                };
        double[] o =
                new double[] {
                    f[0] + h[0] * m[0] + g[0] * m[2], f[1] + m[1], f[2] + h[2] * m[0] + g[2] * m[2]
                };
        double[] p =
                new double[] {
                    this.vFeet[0],
                    Math.max(this.vFeet[1] + 0.2, Math.min(this.vFeet[1] + 1.9, n[1])),
                    this.vFeet[2]
                };
        double q = n[0] - p[0];
        double r = n[1] - p[1];
        double s = n[2] - p[2];
        double tx = Math.sqrt(q * q + r * r + s * s);
        if (tx < 1.0) {
            if (tx < 1.0E-4) {
                q = -h[0];
                r = 0.0;
                s = -h[2];
                tx = 1.0;
            }

            n[0] = p[0] + q / tx * 1.0;
            n[1] = p[1] + r / tx * 1.0;
            n[2] = p[2] + s / tx * 1.0;
        }

        if (this.kFeet != null) {
            p =
                    new double[] {
                        this.kFeet[0],
                        Math.max(this.kFeet[1] + 0.2, Math.min(this.kFeet[1] + 1.9, n[1])),
                        this.kFeet[2]
                    };
            q = n[0] - p[0];
            r = n[1] - p[1];
            s = n[2] - p[2];
            tx = Math.sqrt(q * q + r * r + s * s);
            if (tx < 1.15) {
                if (tx < 1.0E-4) {
                    q = h[0];
                    r = 0.0;
                    s = h[2];
                    tx = 1.0;
                }

                n[0] = p[0] + q / tx * 1.15;
                n[1] = p[1] + r / tx * 1.15;
                n[2] = p[2] + s / tx * 1.15;
            }
        }

        if (this.camWorld != null) {
            p = sub(n, o);
            q = len(p);
            r = 1.0;
            if (q > 0.3) {
                for (double bc = 0.25; bc <= q + 0.2; bc += 0.08) {
                    tx = Math.min(bc, q) / q;
                    double u = o[0] + p[0] * tx;
                    double v = o[1] + p[1] * tx;
                    double w = o[2] + p[2] * tx;
                    int x = (int) Math.floor(u);
                    int y = (int) Math.floor(v);
                    int z = (int) Math.floor(w);
                    double ba = this.camWorld.top(x, y, z);
                    if (ba > 0.001 && v - y < ba + 0.15) {
                        r = Math.max(0.25, bc - 0.3) / q;
                        break;
                    }
                }
            }

            this.camFit =
                    r < this.camFit
                            ? r
                            : this.camFit + (r - this.camFit) * Math.min(1.0, this.lastDt * 2.5);

            for (int bd = 0; bd < 3; bd++) {
                n[bd] = o[bd] + p[bd] * this.camFit;
            }
        }

        for (int bb = 0; bb < 3; bb++) {
            n[bb] += this.shX[bb];
        }

        this.camPos = n;
        p = GoreSim.norm(sub(o, n));
        this.camYaw = Math.toDegrees(Math.atan2(-p[0], p[2]));
        this.camPitch = Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, p[1]))));
        this.camRoll = this.shR;
    }

    void kick(double[] d, double e, double f) {
        for (int i = 0; i < 3; i++) {
            this.shV[i] = this.shV[i] + d[i] * e;
        }

        this.shRV += f;
    }

    private void stepShake(double d) {
        double e = 150.0;
        double f = 12.0;

        for (int i = 0; i < 3; i++) {
            this.shV[i] = this.shV[i] + (-e * this.shX[i] - f * this.shV[i]) * d;
            this.shX[i] = this.shX[i] + this.shV[i] * d;
        }

        this.shRV = this.shRV + (-e * this.shR - f * this.shRV) * d;
        this.shR = this.shR + this.shRV * d;
    }

    public void update(double d, GoreSim.World world) {
        this.camWorld = world;
        this.real += d;
        this.lastDt = d;
        double e = d * this.timeScale;
        this.showDt = e;
        this.t += e;
        this.wPrev = this.wFrame;
        switch (this.kind) {
            case REAPER:
                if (this.cutscene) {
                    this.reaperCut();
                } else {
                    this.reaperAlone();
                }
                break;
            case SLAM:
                if (this.cutscene) {
                    this.slamCut();
                } else {
                    this.slamAlone();
                }
                break;
            case GRAVE:
                if (this.cutscene) {
                    this.graveCut();
                } else {
                    this.graveAlone();
                }
                break;
            case IMPALE:
                if (this.cutscene) {
                    this.impaleCut();
                } else {
                    this.impaleAlone();
                }
                break;
            case HARVEST:
                if (this.cutscene) {
                    this.harvestCut();
                } else {
                    this.harvestAlone();
                }
        }

        if (this.strike > 0 && this.wPrev != null && this.wFrame != null && e > 0.0) {
            double f = len(sub(this.wFrame.at(1.0, 1.76, 0.0), this.wPrev.at(1.0, 1.76, 0.0)));
            int i = Math.max(1, Math.min(24, (int) Math.ceil(f / 0.06)));
            GoreWeapons.Frame frame = this.wPrev;

            for (int j = 1; j <= i && this.strike > 0; j++) {
                GoreWeapons.Frame frame1 =
                        j == i ? this.wFrame : frameLerp(this.wPrev, this.wFrame, (double) j / i);
                this.sweep(frame, frame1, e / i);
                frame = frame1;
            }
        }

        if (this.timeScale < 1.0) {
            this.timeScale = Math.min(1.0, this.timeScale + d * 2.2);
        }

        for (double g = d; g > 1.0E-6; g -= 0.004166666666666667) {
            this.stepShake(Math.min(g, 0.004166666666666667));
        }

        this.sim.step(e, world);
        this.smokeStep(e);
        this.aura(e);
        double h = 8.0;

        for (GoreSim.Piece piece : this.sim.pieces) {
            if (this.t > h && piece.charK <= 0.0) {
                piece.alpha = 1.0 - sm(h, h + 1.6, this.t);
                piece.held = true;
                piece.x[1] = piece.x[1] - e * 0.08;
            }
        }

        this.burn(e);

        for (int k = this.afterAge.size() - 1; k >= 0; k--) {
            this.afterAge.set(k, (Double) this.afterAge.get(k) + e);
            if ((Double) this.afterAge.get(k) > (this.kind == GoreShow.Kind.HARVEST ? 0.2 : 0.35)) {
                this.afterAge.remove(k);
                this.afterimages.remove(k);
            }
        }

        this.trail();
    }

    private void beginStrike(int i) {
        if (this.strike != i) {
            this.strike = i;
            this.struck.clear();
        }
    }

    private void endStrike() {
        this.strike = 0;
    }

    private void sweep(GoreWeapons.Frame frame, GoreWeapons.Frame frame1, double d) {
        byte b = 16;

        for (GoreSim.Piece piece : new ArrayList<>(this.sim.pieces)) {
            if (piece.skin == 0
                    && !(piece.alpha < 0.5)
                    && !(piece.charK > 0.0)
                    && !this.struck.containsKey(piece)) {
                double[] e = this.bounds.computeIfAbsent(piece, this.sim::localBounds);

                for (int i = 0; i < b; i++) {
                    double f = 0.03 + 0.97 * i / (b - 1);

                    for (double g : new double[] {1.0, 0.65}) {
                        double[] h = GoreWeapons.edge(f);
                        double[] j = GoreWeapons.spine(f);
                        double k = j[0] + (h[0] - j[0]) * g;
                        double l = j[1] + (h[1] - j[1]) * g;
                        double[] m = frame.at(k, l, 0.0);
                        double[] n = frame1.at(k, l, 0.0);
                        double o = segBox(piece.toLocal(m), piece.toLocal(n), e, 0.01);
                        if (!(o < 0.0)) {
                            double[] p = lerp3(m, n, o);
                            double[] q = scl(sub(n, m), 1.0 / Math.max(d, 1.0E-4));
                            this.struck.put(piece, i);
                            this.blow(piece, p, frame1.z(), q, i >= b - 2);
                            i = b;
                            break;
                        }
                    }
                }
            }
        }
    }

    static double segBox(double[] d, double[] e, double[] f, double g) {
        double h = 0.0;
        double i = 1.0;

        for (int j = 0; j < 3; j++) {
            double k = e[j] - d[j];
            double l = f[j] - g;
            double m = f[j + 3] + g;
            if (Math.abs(k) < 1.0E-9) {
                if (d[j] < l || d[j] > m) {
                    return -1.0;
                }
            } else {
                double n = (l - d[j]) / k;
                double o = (m - d[j]) / k;
                if (n > o) {
                    double p = n;
                    n = o;
                    o = p;
                }

                h = Math.max(h, n);
                i = Math.min(i, o);
                if (h > i) {
                    return -1.0;
                }
            }
        }

        return h;
    }

    private void blow(GoreSim.Piece piece, double[] d, double[] e, double[] f, boolean bl) {
        double g = len(f);
        double[] h = g > 1.0E-4 ? scl(f, 1.0 / g) : this.vFwd;
        if (this.cutscene) {
            double[] i =
                    GoreSim.norm(
                            new double[] {
                                this.vFeet[0] - this.kFeet[0], 0.0, this.vFeet[2] - this.kFeet[2]
                            });
            double j = GoreSim.dot(h, i);
            if (j < 0.15) {
                h = GoreSim.norm(add(h, i, 0.15 - j));
            }
        }

        if (!this.ragdoll) {
            this.toRagdoll();
            double[] o = GoreSim.norm(new double[] {h[0], 0.0, h[2]});
            double[] q = GoreSim.cross(this.up, o);

            for (GoreSim.Piece piece1 : (Iterable<GoreSim.Piece>) this.victim) {
                if (this.sim.pieces.contains(piece1)) {
                    for (int k = 0; k < 3; k++) {
                        piece1.w[k] =
                                piece1.w[k]
                                        + (q[k] * (piece1.tag >= 4 ? 1.6 : 2.4)
                                                + this.rnd(-0.4, 0.4));
                    }

                    piece1.v[1] = piece1.v[1] - 0.4;
                }
            }
        }

        if (bl) {
            this.sim.gash(piece, d, h, scl(f, 0.1));
            piece.held = false;

            for (int p = 0; p < 3; p++) {
                piece.v[p] = piece.v[p] + h[p] * Math.min(3.0, g * 0.08);
            }
        } else {
            GoreSim.Piece[] pieces = this.sim.cut(piece, d, e, 0.06);
            if (pieces == null) {
                this.sim.gash(piece, d, h, scl(f, 0.1));
                piece.held = false;
            } else {
                this.bounds.remove(piece);

                for (GoreSim.Piece piece3 : pieces) {
                    piece3.held = false;
                    this.struck.put(piece3, 0);
                }

                for (int r = 0; r < 2; r++) {
                    GoreSim.Piece piece2 = pieces[r];
                    double tx = r == 0 ? 1.0 : -1.0;
                    double l = Math.min(4.2, g * 0.16) * (tx > 0.0 ? 1.0 : 0.55);

                    for (int m = 0; m < 3; m++) {
                        piece2.v[m] = piece2.v[m] + (h[m] * l + e[m] * tx * 0.45);
                    }

                    double[] u = GoreSim.cross(e, h);

                    for (int n = 0; n < 3; n++) {
                        piece2.w[n] =
                                piece2.w[n]
                                        + (u[n] * tx * Math.min(7.0, g * 0.3)
                                                + this.rnd(-1.2, 1.2));
                    }
                }

                this.rejoint(piece, pieces);
                this.burst(d, 12, 0.9 + Math.min(2.0, g * 0.08), 0.09);
                this.timeScale = Math.min(this.timeScale, this.strike == 1 ? 0.22 : 0.45);
                double[] s = GoreSim.norm(add(h, this.up, -0.3));
                this.kick(s, 3.2, 45 * (this.rnd(0.0, 1.0) < 0.5 ? -1 : 1));
            }
        }
    }

    private void toRagdoll() {
        this.ragdoll = true;
        this.buckleDir = null;
        GoreSim.Piece piece = this.byTag(0);
        GoreSim.Piece piece1 = this.byTag(1);
        if (piece1 != null) {
            if (piece != null) {
                this.joint(piece, piece1, this.ends(piece, true), 0.55);
            }

            for (int i = 2; i <= 5; i++) {
                GoreSim.Piece piece2 = this.byTag(i);
                if (piece2 != null) {
                    this.joint(piece2, piece1, this.ends(piece2, true), 0.5);
                }
            }
        }

        for (GoreSim.Piece piece3 : (Iterable<GoreSim.Piece>) this.victim) {
            piece3.held = false;
        }
    }

    private double[] ends(GoreSim.Piece piece, boolean bl) {
        double[] d = this.bounds.computeIfAbsent(piece, this.sim::localBounds);
        double e = bl ? d[1] : d[4];
        return piece.toWorld(new double[] {0.0, e + (bl ? 0.02 : -0.02), 0.0});
    }

    private GoreSim.Piece byTag(int i) {
        for (GoreSim.Piece piece : this.sim.pieces) {
            if (piece.skin == 0 && piece.tag == i) {
                return piece;
            }
        }

        return null;
    }

    private void joint(GoreSim.Piece piece, GoreSim.Piece piece1, double[] d, double e) {
        this.sim.joint(piece, d, piece1, d, e);
        this.joints.add(new Object[] {piece, piece.toLocal(d), piece1, piece1.toLocal(d)});
    }

    private void rejoint(GoreSim.Piece piece, GoreSim.Piece[] pieces) {
        this.sim.dropJoints(piece);

        for (Object[] objects : new ArrayList<>(this.joints)) {
            GoreSim.Piece piece1 = (GoreSim.Piece) objects[0];
            GoreSim.Piece piece2 = (GoreSim.Piece) objects[2];
            if (piece1 == piece || piece2 == piece) {
                this.joints.remove(objects);
                GoreSim.Piece piece3 = piece1 == piece ? piece2 : piece1;
                double[] d =
                        piece1 == piece
                                ? piece.toWorld((double[]) objects[1])
                                : piece.toWorld((double[]) objects[3]);
                GoreSim.Piece piece4 = null;
                double e = 1.0E9;

                for (GoreSim.Piece piece5 : pieces) {
                    double[] f = this.sim.localBounds(piece5);
                    double[] g = piece5.toLocal(d);
                    double h = 0.0;

                    for (int i = 0; i < 3; i++) {
                        h += Math.max(0.0, Math.max(f[i] - g[i], g[i] - f[i + 3]));
                    }

                    if (h < e) {
                        e = h;
                        piece4 = piece5;
                    }
                }

                if (piece4 != null
                        && e < 0.06
                        && !this.sim.pieces.contains(piece)
                        && piece3 != null
                        && this.sim.pieces.contains(piece3)) {
                    this.joint(piece3, piece4, d, 0.5);
                }
            }
        }
    }

    private double backhandDrop(double[] d, double[] e) {
        double[] f = new double[3];
        int i = 0;

        for (GoreSim.Piece piece : this.sim.pieces) {
            if (piece.skin == 0) {
                f = add(f, piece.x, 1.0);
                i++;
            }
        }

        if (i == 0) {
            return -0.22;
        }

        f = scl(f, 1.0 / i);
        f[1] = Math.max(this.vFeet[1] + 0.14, f[1]);
        double g = GoreSim.dot(this.up, e);
        return Math.abs(g) < 0.2
                ? -0.22
                : Math.max(-0.95, Math.min(0.0, GoreSim.dot(sub(f, d), e) / g));
    }

    private void reaperCut() {
        PuppetRig.Pose pose = this.kPose;
        double[] d = this.vFeet;
        double e = Math.hypot(d[0] - this.kStart[0], d[2] - this.kStart[2]);
        double[] f = GoreSim.norm(new double[] {d[0] - this.kStart[0], 0.0, d[2] - this.kStart[2]});
        double[] g = GoreSim.cross(f, this.up);
        this.idle(pose);
        double h = R_REACH;
        double i = sm(1.25, 1.75, this.t);
        double j = Math.max(0.0, e - h);
        this.approach(pose, f, j, i, d);
        double k = sm(0.05, 0.42, this.t) * (1.0 - sm(1.12, 1.45, this.t));
        double l =
                this.t > 1.0
                        ? Math.exp(-(this.t - 1.0) * 9.0) * Math.sin((this.t - 1.0) * 26.0)
                        : 0.0;
        pose.armR[0] = lerp(pose.armR[0], -2.9845130209103035 + 0.38 * l, k);
        pose.armR[2] = lerp(pose.armR[2], 0.35, k);
        pose.head[0] = -0.25 * sm(0.0, 0.3, this.t) * (1.0 - sm(0.95, 1.3, this.t));
        pose.crouch =
                0.035 * sm(0.1, 0.35, this.t) * (1.0 - sm(0.4, 0.6, this.t))
                        + 0.06 * Math.max(0.0, l) * sm(0.99, 1.0, this.t);
        double[][] m = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim);
        if (this.catchFist == null) {
            PuppetRig.Pose pose1 = pose.copy();
            pose1.armR[0] = -2.9845130209103035;
            pose1.armR[2] = 0.35;
            pose1.crouch = 0.0;
            this.catchFist = PuppetRig.fist(this.kStart, this.kYaw, pose1, true, this.kSlim)[0];
            this.skyAt = add(add(this.catchFist, this.up, 7.0), f, 0.4);
        }

        if (this.t < 0.95) {
            this.gather(this.skyAt, this.t, 0.95);
        }

        double[] ba = GoreSim.norm(add(this.up, f, -0.25));
        double[] n = GoreSim.norm(add(f, this.up, 0.25));
        double[] o = GoreSim.cross(n, ba);
        GoreWeapons.Frame frame =
                gripAt(
                        new GoreWeapons.Frame(new double[] {0.0, 0.0, 0.0}, n, ba, o, 1.0),
                        1.1,
                        m[0]);
        if (this.t < 1.0) {
            double p = sat((this.t - 0.3) / 0.7);
            double r = p * p * (0.35 + 0.65 * p);
            double tx = (1.0 - sm(0.0, 1.0, p)) * Math.PI * 3.0;
            GoreWeapons.Frame frame1 =
                    gripAt(
                            new GoreWeapons.Frame(new double[] {0.0, 0.0, 0.0}, n, ba, o, 1.0),
                            1.1,
                            this.catchFist);
            double[] u = frame1.at(GoreWeapons.COM[0], GoreWeapons.COM[1], 0.0);
            double[] v = lerp3(this.skyAt, u, r);
            double[] w = rot(n, g, tx);
            double[] x = rot(ba, g, tx);
            double[] y = rot(o, g, tx);
            GoreWeapons.Frame frame2 =
                    new GoreWeapons.Frame(new double[] {0.0, 0.0, 0.0}, w, x, y, 1.0);
            double[] z = frame2.at(GoreWeapons.COM[0], GoreWeapons.COM[1], 0.0);
            this.wFrame = new GoreWeapons.Frame(add(frame2.o(), sub(v, z), 1.0), w, x, y, 1.0);
            this.wFade = sm(0.28, 0.5, this.t);
        }

        if (this.once(0, this.t >= 1.0)) {
            this.kick(new double[] {0.0, -1.0, 0.0}, 1.8, 14.0);
            this.burst(m[0], 22, 0.9, 0.12);
        }

        if (this.t >= 1.0) {
            double[] bb = ptIn(this.kFeet, f, g, R_KF, R_KB, R_KR);
            double[] q =
                    add(
                            bb,
                            g,
                            lerp(W_OUT, W_KEEP, sm(2.2, 2.4, this.t))
                                    * (1.0 - sm(3.2, 3.6, this.t)));
            double[] bd = dirIn(f, g, R_NF, -1.0, R_NR);
            double[] s = scl(bd, -1.0);
            double[] be = dirIn(f, g, 0.0, 0.25, 1.0);
            GoreWeapons.Frame frame3;
            if (this.t < 1.75) {
                double bf = sm(1.3, 1.75, this.t);
                frame3 =
                        swing(
                                add(bb, g, W_OUT * sm(1.6, 2.1, this.t)),
                                GoreSim.norm(lerp3(be, bd, bf)),
                                f,
                                lerp(1.2, 1.9, bf),
                                -0.62);
                frame3 = turnBetween(frame, frame3, sm(1.08, 1.62, this.t));
            } else if (this.t < 2.2) {
                frame3 =
                        swing(
                                add(bb, g, W_OUT * sm(1.6, 2.1, this.t)),
                                bd,
                                f,
                                lerp(1.9, W_TH, sm(1.75, 2.2, this.t)),
                                -0.62);
            } else if (this.t < 2.44) {
                this.beginStrike(1);
                frame3 =
                        swing(q, bd, f, lerp(W_TH, -2.35, swingEase((this.t - 2.2) / 0.24)), -0.62);
            } else if (this.t < 2.92) {
                this.endStrike();
                if (this.backDrop == null) {
                    this.backDrop = this.backhandDrop(q, s);
                }

                double bg = sat((this.t - 2.44) / 0.48);
                double bi = this.backDrop * sm(0.0, 1.0, bg);
                frame3 =
                        swing(
                                add(q, this.up, bi),
                                bd,
                                f,
                                lerp(-2.35, -2.6, sm(0.0, 0.4, bg)),
                                -0.62);
                frame3 = turnOver(frame3, Math.PI * sm(0.4, 1.0, bg));
            } else if (this.t < 3.2) {
                this.beginStrike(2);
                frame3 =
                        swing(
                                add(q, this.up, this.backDrop),
                                s,
                                f,
                                lerp(2.6, -2.3, swingEase((this.t - 2.92) / 0.28)),
                                -0.62);
            } else {
                this.endStrike();
                double bh = sm(3.2, 3.75, this.t);
                GoreWeapons.Frame frame4 = swing(add(q, this.up, this.backDrop), s, f, -2.3, -0.62);
                double[] bj = GoreSim.norm(add(add(this.up, f, 0.12), g, 0.04));
                double[] bk = GoreSim.norm(add(f, bj, -GoreSim.dot(f, bj)));
                GoreWeapons.Frame frame5 =
                        gripAt(
                                new GoreWeapons.Frame(
                                        new double[3], bk, bj, GoreSim.cross(bk, bj), 1.0),
                                1.1,
                                ptIn(this.kFeet, f, g, 0.12, 1.1400000000000001, 0.42));
                frame3 = frameLerp(frame4, frame5, bh);
            }

            pose.lean =
                    0.22 * sm(1.75, 2.2, this.t)
                            - 0.08 * sm(2.2, 2.4, this.t)
                            + 0.12 * sm(2.92, 3.1, this.t)
                            - 0.26 * sm(3.2, 3.75, this.t);
            pose.body[1] =
                    0.45 * sm(1.75, 2.2, this.t)
                            - 0.85 * sm(2.2, 2.44, this.t)
                            + 0.4 * sm(2.44, 2.9, this.t)
                            + 0.35 * sm(2.92, 3.2, this.t)
                            - 0.35 * sm(3.2, 3.75, this.t);
            pose.legR[0] = -0.25 * sm(2.1, 2.3, this.t) * (1.0 - sm(3.1, 3.6, this.t));
            pose.legL[0] = 0.2 * sm(2.1, 2.3, this.t) * (1.0 - sm(3.1, 3.6, this.t));
            this.wFrame =
                    this.holdIn(
                            pose, frame3, sm(1.4, 1.65, this.t) * (1.0 - sm(3.22, 3.5, this.t)));
            this.wFade = 1.0 - sm(3.55, 4.05, this.t);
        }

        if (this.once(1, this.t > 3.55)) {
            this.dissolve(0.5);
        }

        double bc = e / 2.0;
        this.camera(
                new GoreShow.CamKey[] {
                    new GoreShow.CamKey(
                            0.0,
                            new double[] {-3.4, 1.0, -bc - 0.9},
                            new double[] {0.0, 1.6, -bc + 0.2}),
                    new GoreShow.CamKey(
                            0.5,
                            new double[] {-3.0, 0.8, -bc - 0.4},
                            new double[] {-0.1, 4.6, -bc + 0.3}),
                    new GoreShow.CamKey(
                            1.0,
                            new double[] {-2.0, 1.2, -bc + 1.6},
                            new double[] {0.25, 1.9, -bc + 0.1}),
                    new GoreShow.CamKey(
                            1.6, new double[] {-2.8, 1.45, 0.0}, new double[] {0.0, 1.25, 0.1}),
                    new GoreShow.CamKey(
                            2.2,
                            new double[] {-2.6, 1.3, 0.45},
                            new double[] {0.1, 1.1, bc * 0.55}),
                    new GoreShow.CamKey(
                            2.55, new double[] {-2.7, 1.5, 0.9}, new double[] {0.1, 0.9, bc}),
                    new GoreShow.CamKey(
                            2.9, new double[] {-2.9, 1.8, 1.4}, new double[] {0.2, 0.6, bc - 0.1}),
                    new GoreShow.CamKey(
                            3.6, new double[] {-3.2, 2.2, -0.4}, new double[] {0.0, 0.8, 0.4}),
                    new GoreShow.CamKey(
                            4.3, new double[] {-3.8, 2.8, -2.0}, new double[] {0.0, 1.1, 0.4})
                });
        this.fade =
                this.real < 4.3
                        ? sm(3.95, 4.3, this.real) + (1.0 - sm(0.0, 0.25, this.real))
                        : 1.0 - sm(4.3, 4.7, this.real);
    }

    private void reaperAlone() {
        double[] d = this.vRight;
        double[] e = add(add(this.vFeet, this.up, Math.min(1.25, this.vHeight * 0.7)), d, -1.15);
        double[] f = GoreSim.norm(d);
        double[] g = GoreSim.norm(add(this.up, this.vFwd, 0.35));
        double[] h = scl(g, -1.0);
        if (this.t < 0.6) {
            this.gather(add(e, this.up, 0.6), this.t, 0.6);
        }

        GoreWeapons.Frame frame;
        if (this.t < 0.9) {
            frame = swing(e, g, f, lerp(1.4, 2.5, sm(0.2, 0.9, this.t)), -0.9);
        } else if (this.t < 1.14) {
            this.beginStrike(1);
            frame = swing(e, g, f, lerp(2.5, -2.3, swingEase((this.t - 0.9) / 0.24)), -0.9);
        } else if (this.t < 1.6) {
            this.endStrike();
            double i = sat((this.t - 1.14) / 0.46);
            frame =
                    turnOver(
                            swing(e, g, f, lerp(-2.3, -2.45, sm(0.0, 0.4, i)), -0.9),
                            Math.PI * sm(0.4, 1.0, i));
        } else if (this.t < 1.82) {
            this.beginStrike(2);
            frame = swing(e, h, f, lerp(2.45, -2.2, swingEase((this.t - 1.6) / 0.22)), -0.9);
        } else {
            this.endStrike();
            frame = swing(e, h, f, lerp(-2.2, -2.6, sm(1.82, 2.3, this.t)), -0.9);
        }

        this.wFrame = frame;
        this.wFade = sm(0.15, 0.5, this.t) * (1.0 - sm(2.1, 2.6, this.t));
        if (this.once(1, this.t > 2.1)) {
            this.dissolve(0.5);
        }

        if (this.wFade > 0.05) {
            for (int j = 0; j < 3; j++) {
                this.puff(
                        frame.at(0.0, this.rnd(0.0, 0.5), 0.0),
                        new double[] {this.rnd(-0.2, 0.2), 0.3, this.rnd(-0.2, 0.2)},
                        this.rnd(0.24, 0.34),
                        1.0,
                        0.3);
            }
        }
    }

    private void slamCut() {
        PuppetRig.Pose pose = this.kPose;
        double[] d = this.vFeet;
        double e = Math.hypot(d[0] - this.kStart[0], d[2] - this.kStart[2]);
        double[] f = GoreSim.norm(new double[] {d[0] - this.kStart[0], 0.0, d[2] - this.kStart[2]});
        double[] g = GoreSim.cross(f, this.up);
        this.idle(pose);
        double h = 1.3;
        double i = sm(0.55, 1.1, this.t);
        this.approach(pose, f, Math.max(0.0, e - h), i, d);
        double[][] j = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim);
        if (this.t < 0.5 && this.rnd(0.0, 1.0) < 0.6) {
            double k = this.rnd(0.0, Math.PI * 2);
            double l = this.rnd(0.45, 0.9) * (1.0 - this.t * 1.4);
            double[] n =
                    add(
                            j[0],
                            new double[] {Math.cos(k) * l, this.rnd(-0.1, 0.5), Math.sin(k) * l},
                            1.0);
            this.puff(n, scl(sub(j[0], n), 2.4), 0.12, 0.45, 0.4);
        }

        double r = 0.45 * (sm(1.1, 1.55, this.t) - sm(1.8, 1.9, this.t));
        double[] s = ptIn(this.kFeet, f, g, 0.5 + 0.25 * r / 0.45, 1.2 + r, 0.0);
        double[] m = GoreSim.norm(new double[] {g[0], 0.0, g[2]});
        double o;
        if (this.t < 1.1) {
            o = lerp(0.35, 1.0, sm(0.4, 1.1, this.t));
        } else if (this.t < 1.55) {
            o = lerp(1.0, 2.65, sm(1.1, 1.55, this.t));
        } else if (this.t < 1.8) {
            o = 2.65 + 0.03 * Math.sin((this.t - 1.55) * 40.0) * sm(1.55, 1.65, this.t);
        } else {
            o = this.stuck ? this.slamTh : lerp(2.65, -0.8, swingEase((this.t - 1.8) / 0.15));
        }

        GoreWeapons.Frame frame1 = swing(s, m, f, o, -0.55);
        if (!this.stuck && this.t >= 1.8) {
            if (this.once(5, true)) {
                this.sim.bloodAmount *= 0.15;
            }

            this.beginStrike(1);
            double[] p = frame1.at(GoreWeapons.edge(1.0)[0], GoreWeapons.edge(1.0)[1], 0.0);
            if (p[1] < d[1] - 0.08 || this.t > 1.95) {
                this.stuck = true;
                this.slamTh = o;
                this.slamAt = new double[] {p[0], d[1], p[2]};
                this.impact(this.slamAt);
            }
        }

        if (this.stuck && this.t > 2.6) {
            double tx = sm(2.6, 3.0, this.t);
            frame1 = swing(add(s, this.up, 0.1 * tx), m, f, lerp(this.slamTh, 2.2, tx), -0.55);
        }

        pose.lean =
                -0.12 * sm(1.2, 1.55, this.t) * (1.0 - sm(1.8, 1.9, this.t))
                        + 0.38 * sm(1.8, 1.95, this.t) * (1.0 - sm(2.6, 3.1, this.t));
        pose.crouch =
                0.1 * sm(1.82, 1.95, this.t) * (1.0 - sm(2.5, 3.0, this.t))
                        - 0.03 * sm(1.3, 1.55, this.t) * (1.0 - sm(1.8, 1.85, this.t));
        pose.head[0] =
                0.3 * sm(1.85, 2.0, this.t) * (1.0 - sm(2.6, 3.0, this.t))
                        - 0.25 * sm(1.2, 1.5, this.t) * (1.0 - sm(1.8, 1.9, this.t));
        if (this.t < 0.7) {
            double[] u = GoreSim.norm(add(scl(this.up, 0.6), f, 1.0));
            double[] q = GoreSim.norm(add(this.up, u, -GoreSim.dot(this.up, u)));
            if (GoreSim.dot(q, frame1.x()) < 0.0) {
                q = scl(q, -1.0);
            }

            GoreWeapons.Frame frame =
                    gripAt(
                            new GoreWeapons.Frame(new double[3], q, u, GoreSim.cross(q, u), 1.0),
                            1.1,
                            j[0]);
            frame1 = turnBetween(frame, frame1, sm(0.35, 0.7, this.t));
        }

        this.wFrame = this.holdIn(pose, frame1, sm(1.0, 1.2, this.t));
        this.wFade = sm(0.15, 0.5, this.t) * (1.0 - sm(2.9, 3.3, this.t));
        if (this.once(1, this.t > 2.9)) {
            this.dissolve(0.45);
        }

        double v = e / 2.0;
        this.camera(
                new GoreShow.CamKey[] {
                    new GoreShow.CamKey(
                            0.0,
                            new double[] {2.6, 1.1, -v - 1.0},
                            new double[] {0.0, 1.3, -v + 0.2}),
                    new GoreShow.CamKey(
                            0.6, new double[] {2.5, 1.0, -v - 0.2}, new double[] {0.0, 1.4, 0.0}),
                    new GoreShow.CamKey(
                            1.2, new double[] {3.0, 0.65, 0.1}, new double[] {0.0, 1.8, v - 0.5}),
                    new GoreShow.CamKey(
                            1.8, new double[] {3.2, 0.55, 0.35}, new double[] {0.0, 1.3, v - 0.3}),
                    new GoreShow.CamKey(
                            2.3, new double[] {3.8, 1.5, 0.0}, new double[] {0.0, 0.8, v}),
                    new GoreShow.CamKey(
                            3.5, new double[] {4.6, 2.6, -1.8}, new double[] {0.0, 1.0, v})
                });
        this.fade =
                this.real < 3.5
                        ? sm(3.15, 3.5, this.real) + (1.0 - sm(0.0, 0.25, this.real))
                        : 1.0 - sm(3.5, 3.9, this.real);
    }

    private GoreWeapons.Frame upright(double[] d, double[] e, double[] f, double g) {
        double[] h = GoreSim.norm(add(add(this.up, e, 0.1), f, 0.03));
        double[] i = GoreSim.norm(add(e, h, -GoreSim.dot(e, h)));
        return new GoreWeapons.Frame(add(d, this.up, g), i, h, GoreSim.cross(i, h), 1.0);
    }

    private void graveCut() {
        PuppetRig.Pose pose = this.kPose;
        double[] d = this.vFeet;
        double e = Math.hypot(d[0] - this.kStart[0], d[2] - this.kStart[2]);
        double[] f = GoreSim.norm(new double[] {d[0] - this.kStart[0], 0.0, d[2] - this.kStart[2]});
        double[] g = GoreSim.cross(f, this.up);
        this.idle(pose);
        this.approach(pose, f, Math.max(0.0, e - 2.6), sm(0.0, 0.6, this.t), d);
        double[][] h = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim);
        if (this.t < 0.45 && this.rnd(0.0, 1.0) < 0.6) {
            double i = this.rnd(0.0, Math.PI * 2);
            double j = this.rnd(0.4, 0.8) * (1.0 - this.t * 1.6);
            double[] k =
                    add(
                            h[0],
                            new double[] {Math.cos(i) * j, this.rnd(-0.6, 0.6), Math.sin(i) * j},
                            1.0);
            this.puff(k, scl(sub(h[0], k), 2.4), 0.12, 0.45, 0.4);
        }

        double l = 0.28 * sm(0.55, 0.82, this.t) * (1.0 - sm(0.86, 0.95, this.t));
        double[] m = ptIn(this.kFeet, f, g, 0.18, 0.0, 0.42);
        m[1] = this.kFeet[1] + 0.005;
        GoreWeapons.Frame frame = this.upright(m, f, g, l);
        pose.crouch = 0.05 * sm(0.88, 0.95, this.t) * (1.0 - sm(1.1, 1.5, this.t));
        pose.head[0] = 0.25 * sm(1.0, 1.4, this.t);
        this.wFrame = this.holdIn(pose, frame, 0.0);
        this.wFade = sm(0.05, 0.45, this.t) * (1.0 - sm(3.0, 3.4, this.t));
        if (this.once(1, this.t > 3.0)) {
            this.dissolve(0.5);
        }

        if (this.once(6, this.t >= 0.95)) {
            this.tap(add(this.wFrame.o(), this.up, 0.0));
        }

        this.groundLine(1.0, 0.32);
        this.sink(1.3);
        double n = e / 2.0;
        this.camera(
                new GoreShow.CamKey[] {
                    new GoreShow.CamKey(
                            0.0,
                            new double[] {-2.8, 1.3, -n - 0.4},
                            new double[] {0.0, 1.2, -n + 0.4}),
                    new GoreShow.CamKey(
                            0.9,
                            new double[] {-2.4, 0.9, -n + 0.4},
                            new double[] {0.0, 0.6, -n + 0.6}),
                    new GoreShow.CamKey(
                            1.3, new double[] {-2.6, 1.6, 0.2}, new double[] {0.0, 0.6, n - 0.2}),
                    new GoreShow.CamKey(
                            2.4, new double[] {-2.2, 2.2, n - 0.8}, new double[] {0.0, 0.2, n}),
                    new GoreShow.CamKey(
                            3.7, new double[] {-2.8, 2.9, n - 1.6}, new double[] {0.0, 0.0, n})
                });
        this.fade =
                this.real < 3.7
                        ? sm(3.35, 3.7, this.real) + (1.0 - sm(0.0, 0.25, this.real))
                        : 1.0 - sm(3.7, 4.1, this.real);
    }

    private void graveAlone() {
        double[] d = this.vRight;
        double[] e = add(this.vFeet, d, -1.4);
        e[1] = this.vFeet[1] + 0.005;
        double[] f = GoreSim.norm(new double[] {-d[0], 0.0, -d[2]});
        double[] g = GoreSim.cross(f, this.up);
        if (this.t < 0.5) {
            this.gather(add(e, this.up, 1.4), this.t, 0.5);
        }

        double h = 0.3 * sm(0.35, 0.6, this.t) * (1.0 - sm(0.64, 0.72, this.t));
        this.wFrame = this.upright(e, f, g, h);
        this.wFade = sm(0.1, 0.45, this.t) * (1.0 - sm(2.6, 3.0, this.t));
        if (this.once(1, this.t > 2.6)) {
            this.dissolve(0.5);
        }

        if (this.once(6, this.t >= 0.72)) {
            this.tap(e);
        }

        if (this.wFade > 0.05) {
            for (int i = 0; i < 2; i++) {
                this.puff(
                        this.wFrame.at(0.0, this.rnd(0.0, 0.4), 0.0),
                        new double[] {this.rnd(-0.2, 0.2), 0.3, this.rnd(-0.2, 0.2)},
                        this.rnd(0.24, 0.34),
                        1.0,
                        0.3);
            }
        }

        this.groundLine(0.75, 0.25);
        this.sink(0.95);
    }

    private void tap(double[] d) {
        this.graveTap = this.t;
        this.graveTapAt = new double[] {d[0], this.vFeet[1], d[2]};
        this.kick(new double[] {0.0, -1.0, 0.0}, 2.4, 18 * (this.rnd(0.0, 1.0) < 0.5 ? -1 : 1));

        for (int i = 0; i < 26; i++) {
            double e = i / 26.0 * Math.PI * 2.0;
            this.puff(
                    add(
                            this.graveTapAt,
                            new double[] {Math.cos(e) * 0.1, 0.05, Math.sin(e) * 0.1},
                            1.0),
                    new double[] {Math.cos(e) * 1.8, this.rnd(0.05, 0.3), Math.sin(e) * 1.8},
                    this.rnd(0.12, 0.2),
                    this.rnd(0.7, 1.1),
                    0.5);
        }

        for (int j = 0; j < 12; j++) {
            this.spark(
                    this.graveTapAt,
                    new double[] {this.rnd(-1.0, 1.0), this.rnd(0.5, 2.0), this.rnd(-1.0, 1.0)},
                    this.rnd(0.3, 0.7));
        }

        this.scorch(this.graveTapAt, 0.45, 3.0);
    }

    private void groundLine(double d, double e) {
        if (this.graveTapAt != null && !(this.t < d) && !(this.t > d + e + 0.1)) {
            double f = sat((this.t - d - this.showDt) / e);
            double g = sat((this.t - d) / e);

            for (double h = f; h <= g; h += 0.04) {
                double[] i =
                        lerp3(
                                this.graveTapAt,
                                new double[] {this.vFeet[0], this.vFeet[1], this.vFeet[2]},
                                h);
                i[1] = this.vFeet[1] + 0.03;
                this.puff(
                        i,
                        new double[] {
                            this.rnd(-0.15, 0.15), this.rnd(0.2, 0.5), this.rnd(-0.15, 0.15)
                        },
                        this.rnd(0.14, 0.24),
                        this.rnd(0.6, 1.0),
                        0.5);
                if (this.rnd(0.0, 1.0) < 0.3) {
                    this.scorch(i, this.rnd(0.25, 0.4), 2.5);
                }

                if (this.rnd(0.0, 1.0) < 0.15) {
                    this.spark(
                            i,
                            new double[] {
                                this.rnd(-0.3, 0.3), this.rnd(0.4, 1.0), this.rnd(-0.3, 0.3)
                            },
                            this.rnd(0.3, 0.6));
                }
            }
        }
    }

    private void sink(double d) {
        if (!(this.t < d)) {
            double e = this.t - d;
            if (this.graveSinkAt < 0.0) {
                this.graveSinkAt = this.t;
                this.sim.bloodAmount = 0.0;

                for (GoreSim.Piece piece : this.sim.pieces) {
                    if (piece.skin == 0) {
                        piece.held = true;
                        double[] f = new double[13];
                        System.arraycopy(piece.x, 0, f, 0, 3);
                        System.arraycopy(piece.R, 0, f, 3, 9);
                        f[12] = piece.tag;
                        this.graveStart.put(piece, f);
                    }
                }

                this.scorch(this.vFeet, 1.7, 7.0);
                this.scorch(this.vFeet, 1.1, 7.0);
                this.kick(new double[] {0.0, -1.0, 0.0}, 1.6, 10.0);
            }

            double y =
                    0.18 * sm(0.0, 0.12, e)
                            + 0.25 * sm(0.3, 0.9, e)
                            + 1.9 * Math.pow(sm(0.9, 2.1, e), 1.4);
            double z = sm(0.1, 0.6, e);
            double g = (1.0 - sm(1.6, 2.1, e)) * sm(0.05, 0.3, e);

            for (var entry : this.graveStart.entrySet()) {
                GoreSim.Piece piece1 = (GoreSim.Piece) entry.getKey();
                double[] h = (double[]) entry.getValue();
                if (this.sim.pieces.contains(piece1)) {
                    int i = (int) h[12];
                    double j = g * 0.05;
                    double[] l =
                            new double[] {
                                Math.sin(this.t * 17.0 + i) * j,
                                -y,
                                Math.cos(this.t * 13.0 + i * 2) * j
                            };
                    double[] m = Arrays.copyOfRange(h, 3, 12);
                    double[] n = new double[] {h[0], h[1], h[2]};
                    if (i == 2 || i == 3) {
                        double[] o = GoreSim.cross(this.up, this.vFwd);
                        if (len(o) < 1.0E-4) {
                            double[] bf = new double[] {1.0, 0.0, 0.0};
                        } else {
                            GoreSim.norm(o);
                        }

                        double p =
                                (i == 2 ? 1 : -1) * 0
                                        + -2.4 * z
                                        + Math.sin(this.t * 11.0 + i) * 0.25 * g;
                        double[] q = new double[] {m[1], m[4], m[7]};
                        double r = 0.35;
                        double[] s = add(n, q, -r);
                        double[] tx =
                                rot(
                                        sub(n, s),
                                        GoreSim.norm(GoreSim.cross(q, this.vFwd)),
                                        p * 0.0 + p);
                        n = add(s, tx, 1.0);
                        double[] u = GoreSim.norm(GoreSim.cross(q, this.vFwd));
                        double[] v = rot(new double[] {m[0], m[3], m[6]}, u, p);
                        double[] w = rot(new double[] {m[1], m[4], m[7]}, u, p);
                        double[] x = rot(new double[] {m[2], m[5], m[8]}, u, p);
                        m = new double[] {v[0], w[0], x[0], v[1], w[1], x[1], v[2], w[2], x[2]};
                    }

                    for (int be = 0; be < 3; be++) {
                        piece1.x[be] = n[be] + l[be];
                    }

                    System.arraycopy(m, 0, piece1.R, 0, 9);
                    piece1.v[0] = piece1.v[1] = piece1.v[2] = 0.0;
                    if (e > 2.3) {
                        piece1.alpha = Math.max(0.0, 1.0 - (e - 2.3) / 0.3);
                    }
                }
            }

            if (e < 2.6) {
                int ba = (int) Math.round(this.showDt * 70.0 + this.rnd(0.0, 1.0));

                for (int bb = 0; bb < ba; bb++) {
                    double bc = this.rnd(0.0, Math.PI * 2);
                    double bd = this.rnd(0.1, 0.8);
                    double[] k =
                            new double[] {
                                this.vFeet[0] + Math.cos(bc) * bd,
                                this.vFeet[1] + 0.05,
                                this.vFeet[2] + Math.sin(bc) * bd
                            };
                    this.puff(
                            k,
                            new double[] {
                                this.rnd(-0.2, 0.2), this.rnd(0.5, 1.4), this.rnd(-0.2, 0.2)
                            },
                            this.rnd(0.18, 0.34),
                            this.rnd(0.8, 1.4),
                            0.45);
                    if (this.rnd(0.0, 1.0) < 0.12) {
                        this.spark(
                                k,
                                new double[] {
                                    this.rnd(-0.3, 0.3), this.rnd(1.0, 2.2), this.rnd(-0.3, 0.3)
                                },
                                this.rnd(0.4, 0.8));
                    }
                }
            }

            if (this.once(7, e > 2.15)) {
                this.kick(new double[] {0.0, -1.0, 0.0}, 1.2, 8.0);
                this.burst(add(this.vFeet, this.up, 0.05), 18, 1.3, 0.12);
            }
        }
    }

    private GoreWeapons.Frame swordAt(double[] d, double[] e) {
        double[] f = GoreSim.norm(e);
        double[] g = add(this.up, f, -GoreSim.dot(this.up, f));
        g = len(g) < 0.001 ? GoreSim.perp(f) : GoreSim.norm(g);
        double[] h = GoreSim.cross(g, f);
        return new GoreWeapons.Frame(add(d, f, -0.15), g, f, h, 1.0);
    }

    private double[] swordTip(GoreWeapons.Frame frame) {
        return frame.at(0.0, 1.2, 0.0);
    }

    private double[] chestMiddle() {
        GoreSim.Piece piece = this.byTag(1);
        double[] d =
                piece != null
                        ? (double[]) piece.x.clone()
                        : add(this.vFeet, this.up, this.vHeight * 0.62);
        return add(d, this.up, -0.05);
    }

    private void pin(GoreWeapons.Frame frame) {
        this.pinned = true;
        this.pinFrame = frame;
        this.pinStart.clear();

        for (GoreSim.Piece piece : this.sim.pieces) {
            if (piece.skin == 0) {
                piece.held = true;
                double[] d = new double[13];
                System.arraycopy(piece.x, 0, d, 0, 3);
                System.arraycopy(piece.R, 0, d, 3, 9);
                d[12] = piece.tag;
                this.pinStart.put(piece, d);
            }
        }
    }

    private void followPin(GoreWeapons.Frame frame, double d) {
        GoreWeapons.Frame frame1 = this.pinFrame;
        double e =
                this.impEntry == null
                        ? 0.7
                        : GoreSim.dot(sub(this.impEntry, frame1.o()), frame1.y());
        double[] f = frame1.at(0.0, e, 0.0);
        double[] g = frame.at(0.0, e, 0.0);
        double[] h = GoreSim.norm(new double[] {frame1.y()[0], 0.0, frame1.y()[2]});
        double i = 0.09 * sm(0.0, 0.05, d) * (1.0 - 0.6 * sm(0.08, 0.45, d));
        g = add(g, h, i);
        double[] j = GoreSim.norm(GoreSim.cross(this.up, h));
        double k = sm(0.05, 0.9, d);
        double l = -0.32 * k + 0.12 * sm(0.0, 0.06, d) * (1.0 - sm(0.06, 0.3, d));
        double m =
                Math.exp(-d * 1.6) * sm(0.0, 0.1, d)
                        + 0.8 * Math.exp(-Math.max(0.0, d - 0.85) * 5.0) * sm(0.8, 0.86, d);

        for (var entry : this.pinStart.entrySet()) {
            GoreSim.Piece piece = (GoreSim.Piece) entry.getKey();
            double[] n = (double[]) entry.getValue();
            if (this.sim.pieces.contains(piece)) {
                int o = (int) n[12];
                double[] p = new double[] {n[0], n[1], n[2]};
                double[] q = Arrays.copyOfRange(n, 3, 12);
                double[] r = new double[] {q[1], q[4], q[7]};
                double s = 0.0;
                double[] tx = null;
                if (o == 0) {
                    s = -0.35 * k + 0.06 * Math.sin(d * 21.0) * m;
                    tx = add(p, r, 0.25);
                } else if (o == 2 || o == 3) {
                    s = 0.3 * k + (o == 2 ? 0.35 : -0.3) * Math.sin(d * 17.0 + o) * m;
                    tx = add(p, r, -0.3);
                } else if (o == 4 || o == 5) {
                    s = (o == 4 ? 0.25 : -0.1) * k + 0.22 * Math.sin(d * 13.0 + o * 2) * m;
                    tx = add(p, r, -0.36);
                }

                if (tx != null && Math.abs(s) > 1.0E-5) {
                    p = add(tx, rot(sub(p, tx), j, s), 1.0);
                    q = turnR(q, j, s);
                }

                p = add(f, rot(sub(p, f), j, l), 1.0);
                q = turnR(q, j, l);
                double[] u = add(g, sub(p, f), 1.0);
                double[] v = scl(sub(u, piece.x), 1.0 / Math.max(this.showDt, 1.0E-4));
                System.arraycopy(u, 0, piece.x, 0, 3);
                System.arraycopy(q, 0, piece.R, 0, 9);
                if (this.showDt > 0.0) {
                    for (int w = 0; w < 3; w++) {
                        piece.v[w] = Math.max(-6.0, Math.min(6.0, v[w]));
                    }
                }

                piece.w[0] = piece.w[1] = piece.w[2] = 0.0;
            }
        }
    }

    private static double[] turnR(double[] d, double[] e, double f) {
        double[] g = rot(new double[] {d[0], d[3], d[6]}, e, f);
        double[] h = rot(new double[] {d[1], d[4], d[7]}, e, f);
        double[] i = rot(new double[] {d[2], d[5], d[8]}, e, f);
        return new double[] {g[0], h[0], i[0], g[1], h[1], i[1], g[2], h[2], i[2]};
    }

    private void runThrough(GoreWeapons.Frame frame, double[] d, double[] e) {
        this.pin(frame);
        double[] f = frame.y();
        GoreSim.Piece piece = this.byTag(1);
        if (piece != null) {
            piece.wounds.add(this.woundAt(piece, d, scl(f, -1.0)));
            piece.wounds.add(this.woundAt(piece, e, f));
        }

        this.sim.spray(
                e,
                GoreSim.norm(add(f, this.up, 0.15)),
                scl(f, 2.0),
                (int) (70.0 * this.sim.bloodAmount),
                1.5,
                6.5,
                0.05);
        this.sim.spray(
                e,
                GoreSim.norm(add(f, this.up, 0.6)),
                new double[3],
                (int) (25.0 * this.sim.bloodAmount),
                0.8,
                3.0,
                0.08);
        this.sim.spray(
                d,
                GoreSim.norm(add(scl(f, -1.0), this.up, 0.3)),
                new double[3],
                (int) (40.0 * this.sim.bloodAmount),
                0.8,
                3.8,
                0.05);

        for (int i = 0; i < 4; i++) {
            double[] g =
                    GoreSim.norm(
                            new double[] {
                                this.rnd(-1.0, 1.0), this.rnd(-0.2, 0.8), this.rnd(-1.0, 1.0)
                            });
            this.sim.spray(
                    lerp3(d, e, this.rnd(0.0, 1.0)),
                    g,
                    new double[3],
                    (int) (12.0 * this.sim.bloodAmount),
                    0.6,
                    2.4,
                    0.06);
        }

        this.swordBlood = Math.max(this.swordBlood, 0.5);
        this.timeScale = Math.min(this.timeScale, 0.2);
        this.kick(
                GoreSim.norm(add(f, this.up, -0.2)), 5.0, 30 * (this.rnd(0.0, 1.0) < 0.5 ? -1 : 1));
    }

    private double[] woundAt(GoreSim.Piece piece, double[] d, double[] e) {
        double[] f = piece.toLocal(d);
        double[] g = piece.dirToLocal(GoreSim.norm(e));
        return new double[] {f[0], f[1], f[2], g[0], g[1], g[2], this.sim.time, 0.09};
    }

    private void bleedOnBlade(GoreWeapons.Frame frame, double d) {
        if (!(this.sim.bloodAmount <= 0.0)) {
            double e = (40.0 + 70.0 * Math.exp(-d * 1.5)) * this.sim.bloodAmount;
            int i = (int) (e * this.showDt + this.rnd(0.0, 1.0));
            double[] f = frame.y();
            double g = this.impEntry == null ? 0.7 : GoreSim.dot(sub(this.impEntry, frame.o()), f);

            for (int j = 0; j < i; j++) {
                double h = this.rnd(0.0, 1.0);
                if (h < 0.45) {
                    double k = this.rnd(0.33499999999999996, Math.max(0.385, g));
                    double[] l = frame.at(-GoreWeapons.swordWidth(k) * 0.9, k, 0.0);
                    this.sim.spray(
                            l, new double[] {0.0, -1.0, 0.0}, new double[3], 1, 0.05, 0.35, 0.01);
                } else if (h < 0.8) {
                    double[] m =
                            this.rnd(0.0, 1.0) < 0.5
                                    ? frame.at(0.0, 1.18, 0.0)
                                    : frame.at(0.0, g + this.rnd(0.28, 0.4), 0.0);
                    this.sim.spray(
                            m,
                            GoreSim.norm(add(f, this.up, -0.5)),
                            new double[3],
                            1,
                            0.2,
                            1.4,
                            0.04);
                } else {
                    double n = Math.pow(Math.max(0.0, Math.sin(d * Math.PI * 2.0 * 1.5)), 4.0);
                    double[] o = frame.at(0.0, g, 0.0);
                    this.sim.spray(
                            o,
                            GoreSim.norm(add(scl(f, -0.6), this.up, 0.2)),
                            new double[3],
                            1,
                            0.3,
                            0.6 + 2.2 * n,
                            0.05);
                }
            }

            this.swordBlood = Math.min(0.98, this.swordBlood + this.showDt * 0.35);
        }
    }

    private void ripOut(GoreWeapons.Frame frame, double[] d) {
        this.ripped = true;
        this.pinned = false;
        this.toRagdoll();

        for (GoreSim.Piece piece : this.sim.pieces) {
            if (piece.skin == 0) {
                for (int i = 0; i < 3; i++) {
                    piece.v[i] = d[i] * 0.8 + (i == 1 ? -0.2 : 0.0) + this.rnd(-0.15, 0.15);
                }

                double[] f = GoreSim.cross(this.up, d);

                for (int j = 0; j < 3; j++) {
                    piece.w[j] = f[j] * 1.6 + this.rnd(-0.5, 0.5);
                }
            }
        }

        GoreSim.Piece piece1 = this.byTag(1);
        if (piece1 != null && this.impEntry != null) {
            double[] e = frame.y();
            double[] g = piece1.toWorld(piece1.toLocal(this.impEntry));
            this.sim.gash(piece1, g, scl(e, -1.0), scl(e, -2.0));
            this.sim.gash(piece1, add(g, e, 0.26), e, new double[3]);
            this.sim.spray(
                    g,
                    GoreSim.norm(add(scl(e, -1.0), this.up, 0.2)),
                    scl(e, -2.5),
                    (int) (45.0 * this.sim.bloodAmount),
                    1.0,
                    4.5,
                    0.05);
        }

        this.timeScale = Math.min(this.timeScale, 0.45);
        this.kick(GoreSim.norm(d), 2.4, 16 * (this.rnd(0.0, 1.0) < 0.5 ? -1 : 1));
    }

    private void flickBlood(GoreWeapons.Frame frame, GoreWeapons.Frame frame1, double d) {
        if (frame != null && !(this.showDt <= 0.0) && !(this.sim.bloodAmount <= 0.0)) {
            int i = (int) (d * this.sim.bloodAmount + this.rnd(0.0, 1.0));

            for (int j = 0; j < i; j++) {
                double e = this.rnd(0.385, 1.2);
                double[] f = frame.at(0.0, e, 0.0);
                double[] g = frame1.at(0.0, e, 0.0);
                double[] h = scl(sub(g, f), 1.0 / this.showDt);
                this.sim.spray(
                        g, GoreSim.norm(h), scl(h, 0.5), 1, len(h) * 0.4, len(h) * 0.75, 0.02);
            }
        }
    }

    private void impaleCut() {
        PuppetRig.Pose pose = this.kPose;
        double[] d = this.vFeet;
        double e = Math.hypot(d[0] - this.kStart[0], d[2] - this.kStart[2]);
        double[] f = GoreSim.norm(new double[] {d[0] - this.kStart[0], 0.0, d[2] - this.kStart[2]});
        double[] g = GoreSim.cross(f, this.up);
        this.idle(pose);
        if (this.impTip == null) {
            double[] h = this.chestMiddle();
            this.impEntry = add(h, f, -0.15);
            this.impTip = add(h, f, 0.42);
            double i = 0.5;
            double k = 2.6;

            for (int l = 0; l < 22; l++) {
                double m = (i + k) / 2.0;
                double[] n = add(d, f, -m);
                n[1] = d[1];
                PuppetRig.Pose pose2 = new PuppetRig.Pose();
                lungePose(pose2, 1.0);
                double[] o = this.thrust(pose2, n, f, 1.0)[1];
                if (GoreSim.dot(sub(o, this.impTip), f) > 0.0) {
                    i = m;
                } else {
                    k = m;
                }
            }

            this.impLand = (i + k) / 2.0;
            double be = Math.max(0.0, e - this.impLand - 3.2);
            this.impLeapFrom = add(this.kStart, f, be);
        }

        double bb =
                len(
                        sub(
                                new double[] {this.impLeapFrom[0], 0.0, this.impLeapFrom[2]},
                                new double[] {this.kStart[0], 0.0, this.kStart[2]}));
        if (bb > 0.01 && this.t < 0.62) {
            this.approach(pose, f, bb, sm(0.0, 0.55, this.t), d);
        }

        double[] j = add(d, f, -this.impLand);
        j[1] = d[1];
        if (this.t >= 0.62) {
            double bc = sat((this.t - 0.62) / 0.38);
            double bf = 1.0 - Math.pow(1.0 - bc, 1.5);
            this.kFeet = lerp3(this.impLeapFrom, j, Math.min(1.0, bf * 0.4 + bc * 0.6));
            this.kFeet[1] = lerp(this.impLeapFrom[1], d[1], bc) + 2.8 * bc * (1.0 - bc);
        }

        double bd = sm(0.3, 0.6, this.t) * (1.0 - sm(0.6, 0.68, this.t));
        double bg =
                this.t > 0.62 && this.t < 1.0 ? Math.sin(Math.PI * (this.t - 0.62) / 0.38) : 0.0;
        pose.crouch = 0.16 * bd + 0.14 * sm(0.98, 1.05, this.t) * (1.0 - sm(1.2, 1.7, this.t));
        pose.lean = 0.25 * bd + 0.35 * bg;
        pose.legR[0] = -0.4 * bd - 1.1 * bg;
        pose.legL[0] = 0.35 * bd + 0.5 * bg;
        pose.armL[0] = -0.5 * bd + 0.7 * bg;
        pose.armL[2] = -0.25 * bg - 0.06;
        if (this.t >= 0.95) {
            PuppetRig.Pose pose1 = new PuppetRig.Pose();
            lungePose(pose1, 1.0);
            double bh = sm(0.95, 1.05, this.t) * (1.0 - sm(2.2, 2.6, this.t));
            pose.set(pose.copy(), bh, pose1);
        }

        pose.head[0] = 0.1 * sm(0.3, 0.6, this.t);
        double bi = sm(0.84, 1.0, this.t);
        double[][] bj = this.thrust(pose, this.kFeet, f, bi);
        GoreWeapons.Frame frame1;
        if (this.t < 1.0) {
            frame1 = this.swordAt(bj[0], bj[2]);
            if (this.t < 0.62) {
                double[] p = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim)[0];
                GoreWeapons.Frame frame =
                        this.swordAt(p, GoreSim.norm(add(scl(this.up, -1.0), f, 0.35)));
                frame1 = turnBetweenSword(frame, frame1, sm(0.3, 0.62, this.t));
                if (this.rnd(0.0, 1.0) < 0.6 && this.t < 0.4) {
                    double q = this.rnd(0.0, Math.PI * 2);
                    double s = this.rnd(0.35, 0.8) * (1.0 - this.t * 2.0);
                    double[] u =
                            add(
                                    p,
                                    new double[] {
                                        Math.cos(q) * s, this.rnd(-0.6, 0.3), Math.sin(q) * s
                                    },
                                    1.0);
                    this.puff(u, scl(sub(p, u), 2.4), 0.1, 0.4, 0.35);
                }
            }
        } else if (!this.ripped && this.t < 2.15) {
            double bl = sm(1.25, 1.8, this.t) + 0.18 * sm(1.75, 2.15, this.t);
            PuppetRig.Pose pose3 = pose;
            pose.lean = 0.3 - 0.3 * bl;
            pose.body[1] = 0.12 * bl;
            pose.armL[0] = -0.55 * sm(1.1, 1.6, this.t);
            pose.armL[2] = -0.35 * sm(1.1, 1.6, this.t) - 0.06;
            double[] r = add(bj[0], this.up, 0.28 * bl);
            double[] bp = GoreSim.norm(add(bj[2], this.up, 0.32 * bl));
            this.aim(pose3, true, r);
            double[] tx = PuppetRig.fist(this.kFeet, this.kYaw, pose3, true, this.kSlim)[0];
            frame1 = this.swordAt(tx, bp);
            if (this.pinFrame == null || !this.pinned) {
                this.runThrough(frame1, this.impEntry, add(this.impEntry, f, 0.3));
            }

            this.followPin(frame1, this.t - 1.0);
            this.bleedOnBlade(frame1, this.t - 1.0);
        } else {
            double bk = sm(2.15, 2.32, this.t);
            double bn = sm(2.36, 2.6, this.t);
            double bo = sm(2.6, 3.3, this.t);
            pose.lean = 0.3 * (1.0 - bk) * (1.0 - bn) + 0.12 * bn - 0.06 * bo;
            pose.body[1] = 0.12 * (1.0 - bk) - 0.2 * bn + 0.12 * bo;
            pose.legR[0] = -0.6 * (1.0 - sm(2.15, 2.6, this.t));
            pose.legL[0] = 0.55 * (1.0 - sm(2.15, 2.6, this.t));
            pose.armL[0] = 0.0;
            pose.head[0] = 0.25 * bo;
            double[] bq = add(bj[0], this.up, 0.33);
            this.kFeet = add(j, f, -0.6 * sm(2.12, 2.45, this.t));
            double[] v =
                    add(
                            add(bq, f, -0.35 * bk - 0.35 * sm(2.12, 2.45, this.t)),
                            this.up,
                            -0.25 * bk);
            double[] w = ptIn(this.kFeet, f, g, 0.45, 0.85, 0.5);
            double[] x = add(lerp3(v, w, bn), this.up, -0.06 * bo);
            double[] y = GoreSim.norm(add(bj[2], this.up, 0.32 * (1.0 - bk)));
            double[] z = GoreSim.norm(add(add(scl(this.up, -0.62 - 0.1 * bo), f, 0.55), g, 0.32));
            this.aim(pose, true, x);
            double[] ba = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim)[0];
            frame1 = this.swordAt(ba, GoreSim.norm(lerp3(y, z, swingEase(bn))));
            if (this.once(8, true)) {
                this.ripOut(frame1, scl(f, -1.0));
            }

            if (bn > 0.15 && bn < 0.85) {
                this.flickBlood(this.wFrame, frame1, 260.0 * this.showDt * 4.0);
                this.swordBlood = Math.max(0.45, this.swordBlood - this.showDt * 1.6);
            }

            if (bn > 0.6 && this.once(9, true)) {
                this.kick(GoreSim.norm(add(g, this.up, -1.0)), 1.2, 8.0);
            }
        }

        this.wFrame = frame1;
        this.wFade = sm(0.05, 0.4, this.t) * (1.0 - sm(3.0, 3.4, this.t));
        if (this.once(1, this.t > 3.0)) {
            this.dissolve(0.45);
        }

        double bm = e / 2.0;
        this.camera(
                new GoreShow.CamKey[] {
                    new GoreShow.CamKey(
                            0.0,
                            new double[] {2.7, 1.25, -bm - 2.0},
                            new double[] {0.1, 1.1, -bm + 0.6}),
                    new GoreShow.CamKey(
                            0.55, new double[] {2.4, 0.7, -bm - 0.2}, new double[] {0.0, 1.3, 0.0}),
                    new GoreShow.CamKey(
                            1.0,
                            new double[] {2.3, 1.2, bm - 1.0},
                            new double[] {0.0, 1.3, bm - 0.35}),
                    new GoreShow.CamKey(
                            1.9,
                            new double[] {1.8, 1.0, bm - 0.5},
                            new double[] {0.0, 1.45, bm - 0.3}),
                    new GoreShow.CamKey(
                            2.6,
                            new double[] {2.5, 1.5, bm - 1.5},
                            new double[] {0.0, 0.9, bm - 0.5}),
                    new GoreShow.CamKey(
                            3.6,
                            new double[] {3.3, 2.2, bm - 2.2},
                            new double[] {0.0, 0.7, bm - 0.6})
                });
        this.fade =
                this.real < 3.6
                        ? sm(3.25, 3.6, this.real) + (1.0 - sm(0.0, 0.25, this.real))
                        : 1.0 - sm(3.6, 4.0, this.real);
    }

    private static void lungePose(PuppetRig.Pose pose, double d) {
        pose.legR[0] = -0.6 * d;
        pose.legL[0] = 0.55 * d;
        pose.lean = 0.3 * d;
        pose.crouch = 0.1 * d;
        pose.armL[0] = 0.5 * d;
        pose.armL[2] = -0.25 * d;
        pose.head[0] = 0.1 * d;
    }

    private double[][] thrust(PuppetRig.Pose pose, double[] d, double[] e, double f) {
        double[] g = this.kFeet;
        this.kFeet = d;
        double[] h = this.shoulder(pose, true);
        double[] i = GoreSim.cross(e, this.up);
        double[] j = this.impTip;
        double[] k = add(add(add(h, e, -0.22), this.up, -0.42), i, 0.14);
        double[] l = add(h, GoreSim.norm(sub(j, h)), 0.9);
        this.aim(pose, true, lerp3(k, l, f));
        double[] m = PuppetRig.fist(d, this.kYaw, pose, true, this.kSlim)[0];
        double[] n = GoreSim.norm(sub(j, m));
        this.kFeet = g;
        GoreWeapons.Frame frame = this.swordAt(m, n);
        return new double[][] {m, this.swordTip(frame), n};
    }

    private static GoreWeapons.Frame turnBetweenSword(
            GoreWeapons.Frame frame, GoreWeapons.Frame frame1, double d) {
        if (d <= 0.0) {
            return frame;
        }

        if (d >= 1.0) {
            return frame1;
        }

        double[] e = lerp3(frame.at(0.0, 0.15, 0.0), frame1.at(0.0, 0.15, 0.0), d);
        GoreWeapons.Frame frame2 = turnBetween(frame, frame1, d);
        return new GoreWeapons.Frame(
                add(frame2.o(), sub(e, frame2.at(0.0, 0.15, 0.0)), 1.0),
                frame2.x(),
                frame2.y(),
                frame2.z(),
                frame2.s());
    }

    private void impaleAlone() {
        double[] d = GoreSim.norm(new double[] {-this.vFwd[0], 0.0, -this.vFwd[2]});
        if (this.impTip == null) {
            double[] e = this.chestMiddle();
            this.impEntry = add(e, d, -0.15);
            this.impTip = add(e, d, 0.42);
        }

        double[] l = d;
        double f = 1.7 + 0.25 * sm(0.55, 0.8, this.t) - 2.0 * Math.pow(sm(0.8, 0.95, this.t), 2.0);
        double g = sm(2.0, 2.2, this.t);
        double h = sm(1.15, 1.6, this.t) * (1.0 - g);
        double[] i = add(add(this.impTip, d, -f - 1.1 * g), this.up, 0.22 * h);
        double[] j = GoreSim.norm(add(l, this.up, 0.25 * h));
        new GoreWeapons.Frame(
                new double[3], new double[] {0.0, 1.0, 0.0}, j, new double[] {0.0, 0.0, 1.0}, 1.0);
        GoreWeapons.Frame frame = this.swordAt(add(i, j, -1.05), j);
        if (this.t > 2.2) {
            double k = sm(2.2, 2.7, this.t);
            frame =
                    this.swordAt(
                            add(frame.at(0.0, 0.15, 0.0), this.up, -0.6 * k * k),
                            GoreSim.norm(lerp3(j, scl(this.up, -1.0), k)));
        }

        if (this.t < 0.6) {
            this.gather(add(this.impTip, d, -2.2), this.t, 0.6);
        }

        if (this.t >= 0.95 && !this.pinned && !this.ripped) {
            this.runThrough(frame, this.impEntry, add(this.impEntry, d, 0.3));
        }

        if (this.pinned && this.t < 2.0) {
            this.followPin(frame, this.t - 0.95);
            this.bleedOnBlade(frame, this.t - 0.95);
        }

        if (this.t >= 2.0 && this.once(8, true)) {
            this.ripOut(frame, scl(d, -1.0));
        }

        this.wFrame = frame;
        this.wFade = sm(0.2, 0.55, this.t) * (1.0 - sm(2.4, 2.9, this.t));
        if (this.once(1, this.t > 2.4)) {
            this.dissolve(0.5);
        }

        if (this.wFade > 0.05 && this.t < 0.95) {
            for (int m = 0; m < 2; m++) {
                this.puff(
                        frame.at(0.0, this.rnd(0.0, 0.3), 0.0),
                        new double[] {this.rnd(-0.2, 0.2), 0.3, this.rnd(-0.2, 0.2)},
                        this.rnd(0.2, 0.3),
                        1.0,
                        0.3);
            }
        }
    }

    static double[] yawDir(double d) {
        return new double[] {-Math.sin(d), 0.0, Math.cos(d)};
    }

    private GoreWeapons.Frame flatAt(double d, double e, double f) {
        double[] g = yawDir(d);
        double[] h = GoreSim.norm(add(g, this.up, f));
        double[] i = GoreSim.norm(add(this.up, g, -GoreSim.dot(this.up, g) - f));
        i = GoreSim.norm(add(i, h, -GoreSim.dot(i, h)));
        double[] j = GoreSim.cross(h, i);
        double[] k = add(add(this.kFeet, this.up, e), yawDir(this.kYaw), H_FWD);
        return new GoreWeapons.Frame(add(k, h, H_OFF), j, h, i, 1.0);
    }

    private void harvestCut() {
        PuppetRig.Pose pose = this.kPose;
        double[] d = this.vFeet;
        double e = Math.hypot(d[0] - this.kStart[0], d[2] - this.kStart[2]);
        double[] f = GoreSim.norm(new double[] {d[0] - this.kStart[0], 0.0, d[2] - this.kStart[2]});
        this.idle(pose);
        this.approach(pose, f, Math.max(0.0, e - H_DIST), sm(0.25, 0.8, this.t), d);
        double g = 1.25 * sm(0.55, 1.08, this.t);
        double h = sat((this.t - 1.0) / 0.66);
        double i = -6.833185307179586 * swingEase(h);
        double j = 0.55 * sm(1.75, 2.4, this.t);
        double k = g + i + j;
        this.kYaw = this.kYaw0 + k;
        double l = Math.pow(Math.sin(Math.PI * h), 2.0);
        double m = this.kYaw + H_ALPHA + 0.25 * l;
        double n = H_H - 0.06 * l;
        double o =
                -0.06
                        - 0.3 * sm(0.0, 0.5, this.t) * (1.0 - sm(0.5, 0.9, this.t))
                        + 0.08 * sm(1.0, 1.08, this.t) * (1.0 - sm(1.7, 2.0, this.t));
        GoreWeapons.Frame frame = this.flatAt(m, n, o);
        if (this.t < 0.55) {
            double[] p = PuppetRig.fist(this.kFeet, this.kYaw, pose, true, this.kSlim)[0];
            if (this.t < 0.45 && this.rnd(0.0, 1.0) < 0.6) {
                double q = this.rnd(0.0, Math.PI * 2);
                double s = this.rnd(0.45, 0.9) * (1.0 - this.t * 1.6);
                double[] u =
                        add(
                                p,
                                new double[] {
                                    Math.cos(q) * s, this.rnd(-0.3, 0.6), Math.sin(q) * s
                                },
                                1.0);
                this.puff(u, scl(sub(p, u), 2.4), 0.12, 0.45, 0.4);
            }

            double[] w = yawDir(this.kYaw);
            double[] r = GoreSim.cross(w, this.up);
            double[] z = GoreSim.norm(add(add(this.up, r, 0.55), w, 0.3));
            double[] tx = GoreSim.norm(add(w, z, -GoreSim.dot(w, z)));
            GoreWeapons.Frame frame1 =
                    gripAt(
                            new GoreWeapons.Frame(new double[3], tx, z, GoreSim.cross(tx, z), 1.0),
                            1.1,
                            p);
            frame = turnBetween(frame1, frame, sm(0.3, 0.55, this.t));
        }

        double v = sm(1.0, 1.15, this.t) * (1.0 - sm(1.6, 1.85, this.t));
        pose.crouch = 0.07 * sm(0.7, 1.05, this.t) * (1.0 - sm(1.9, 2.3, this.t)) + 0.04 * v;
        pose.lean = 0.18 * v + 0.1 * sm(0.6, 1.0, this.t) * (1.0 - sm(1.1, 1.3, this.t));
        pose.body[1] =
                -0.35 * sm(0.6, 1.05, this.t) * (1.0 - sm(1.05, 1.25, this.t))
                        + 0.3 * v * Math.sin(Math.PI * h);
        pose.legR[0] = 0.35 * v * Math.sin(h * Math.PI * 2.0);
        pose.legL[0] = -0.35 * v * Math.sin(h * Math.PI * 2.0);
        pose.head[1] = -0.3 * sm(0.6, 1.0, this.t) * (1.0 - sm(1.08, 1.2, this.t));
        if (h > 0.12 && h < 0.9) {
            this.beginStrike(1);
            if (this.t - this.lastGhost > 0.06) {
                this.lastGhost = this.t;
                this.afterimages.add(
                        PuppetRig.boxes(this.kFeet, this.kYaw, pose.copy(), this.kSlim));
                this.afterAge.add(0.0);
            }
        } else {
            this.endStrike();
        }

        if (this.t > 2.3) {
            double[] x = yawDir(this.kYaw);
            double[] ba = GoreSim.cross(x, this.up);
            double[] bb = add(add(this.kFeet, x, 0.12), ba, 0.42);
            bb[1] = this.kFeet[1] + 0.005;
            frame = turnBetween(frame, this.upright(bb, x, ba, 0.0), sm(2.3, 2.85, this.t));
        }

        this.wFrame =
                this.holdIn(pose, frame, sm(0.35, 0.6, this.t) * (1.0 - sm(2.5, 2.8, this.t)));
        this.wFade = sm(0.1, 0.45, this.t) * (1.0 - sm(2.95, 3.3, this.t));
        if (this.once(1, this.t > 2.95)) {
            this.dissolve(0.45);
        }

        if (this.once(10, h > 0.02)) {
            this.kick(GoreSim.norm(yawDir(this.kYaw0 + 1.6)), 1.4, -10.0);
        }

        double y = e / 2.0;
        this.camera(
                new GoreShow.CamKey[] {
                    new GoreShow.CamKey(
                            0.0,
                            new double[] {-2.4, 1.4, -y - 1.6},
                            new double[] {0.0, 1.1, -y + 0.6}),
                    new GoreShow.CamKey(
                            1.0,
                            new double[] {-2.6, 1.8, y + 0.9},
                            new double[] {0.0, 0.95, y - 0.8}),
                    new GoreShow.CamKey(
                            1.6,
                            new double[] {-2.9, 1.7, y + 1.1},
                            new double[] {0.0, 0.9, y - 0.6}),
                    new GoreShow.CamKey(
                            2.3,
                            new double[] {-3.6, 2.3, y + 1.4},
                            new double[] {0.0, 0.5, y - 0.3}),
                    new GoreShow.CamKey(
                            3.6,
                            new double[] {-4.0, 2.6, y + 1.8},
                            new double[] {0.0, 0.5, y - 0.5})
                });
        this.fade =
                this.real < 3.6
                        ? sm(3.25, 3.6, this.real) + (1.0 - sm(0.0, 0.25, this.real))
                        : 1.0 - sm(3.6, 4.0, this.real);
    }

    private void harvestAlone() {
        double[] d = add(add(this.vFeet, this.vRight, -HA_D), this.up, HA_H);
        if (this.t < 0.6) {
            this.gather(add(d, this.up, 0.5), this.t, 0.6);
        }

        double e = sat((this.t - 0.45) / 1.25);
        double f = Math.atan2(this.vRight[0], -this.vRight[2]);
        double g =
                f - 0.9 + (Math.PI * 4) * (e * e * (3.0 - 2.0 * e)) * 0.62 + 0.9 * sm(0.0, 1.0, e);
        double[] h = yawDir(g);
        double[] i = h;
        double[] j = this.up;
        double[] k = GoreSim.cross(i, j);
        GoreWeapons.Frame frame = new GoreWeapons.Frame(add(d, i, HA_OFF), k, i, j, 1.0);
        if (e > 0.05 && e < 0.95) {
            this.beginStrike(1);
        } else {
            this.endStrike();
        }

        this.wFrame = frame;
        this.wFade = sm(0.2, 0.55, this.t) * (1.0 - sm(2.0, 2.5, this.t));
        if (this.once(1, this.t > 2.0)) {
            this.dissolve(0.5);
        }

        if (this.wFade > 0.05) {
            for (int l = 0; l < 2; l++) {
                this.puff(
                        add(
                                d,
                                new double[] {
                                    this.rnd(-0.15, 0.15),
                                    this.rnd(-0.1, 0.1),
                                    this.rnd(-0.15, 0.15)
                                },
                                1.0),
                        new double[] {this.rnd(-0.2, 0.2), 0.3, this.rnd(-0.2, 0.2)},
                        this.rnd(0.22, 0.32),
                        1.0,
                        0.3);
            }
        }
    }

    private void slamAlone() {
        double[] d = add(add(this.vFeet, this.up, 1.0), this.vFwd, 1.0);
        double[] e = GoreSim.norm(new double[] {-this.vFwd[0], 0.0, -this.vFwd[2]});
        double[] f = GoreSim.norm(new double[] {-this.vRight[0], 0.0, -this.vRight[2]});
        if (this.t < 0.5) {
            this.gather(add(d, this.up, 1.6), this.t, 0.5);
        }

        double g;
        if (this.t < 1.0) {
            g = lerp(0.9, 2.3, sm(0.2, 1.0, this.t));
        } else if (this.t < 1.2) {
            g = 2.3 + 0.03 * Math.sin((this.t - 1.0) * 40.0);
        } else {
            g = this.stuck ? this.slamTh : lerp(2.3, -0.5, swingEase((this.t - 1.2) / 0.2));
        }

        GoreWeapons.Frame frame = swing(d, f, e, g, -0.6);
        if (!this.stuck && this.t >= 1.2) {
            if (this.once(5, true)) {
                this.sim.bloodAmount *= 0.15;
            }

            this.beginStrike(1);
            double[] h = frame.at(GoreWeapons.edge(1.0)[0], GoreWeapons.edge(1.0)[1], 0.0);
            if (h[1] < this.vFeet[1] - 0.06 || this.t > 1.4) {
                this.stuck = true;
                this.slamTh = g;
                this.slamAt = new double[] {h[0], this.vFeet[1], h[2]};
                this.impact(this.slamAt);
            }
        }

        this.wFrame = frame;
        this.wFade = sm(0.1, 0.45, this.t) * (1.0 - sm(2.0, 2.6, this.t));
        if (this.once(1, this.t > 2.0)) {
            this.dissolve(0.5);
        }

        if (this.wFade > 0.05) {
            for (int i = 0; i < 3; i++) {
                this.puff(
                        frame.at(0.0, this.rnd(0.0, 0.5), 0.0),
                        new double[] {this.rnd(-0.2, 0.2), 0.3, this.rnd(-0.2, 0.2)},
                        this.rnd(0.24, 0.34),
                        1.0,
                        0.3);
            }
        }
    }

    private void impact(double[] d) {
        this.endStrike();
        this.timeScale = 0.3;
        this.kick(new double[] {0.0, -1.0, 0.0}, 5.0, 60 * (this.rnd(0.0, 1.0) < 0.5 ? -1 : 1));

        for (int i = 0; i < 46; i++) {
            double e = i / 46.0 * Math.PI * 2.0 + this.rnd(-0.05, 0.05);
            double f = this.rnd(2.2, 4.0);
            this.puff(
                    add(d, new double[] {Math.cos(e) * 0.2, 0.06, Math.sin(e) * 0.2}, 1.0),
                    new double[] {Math.cos(e) * f, this.rnd(0.1, 0.5), Math.sin(e) * f},
                    this.rnd(0.18, 0.3),
                    this.rnd(0.9, 1.5),
                    0.75);
        }

        for (int k = 0; k < 40; k++) {
            this.spark(
                    d,
                    new double[] {this.rnd(-1.6, 1.6), this.rnd(2.5, 6.5), this.rnd(-1.6, 1.6)},
                    this.rnd(0.5, 1.2));
        }

        this.scorch(d, 1.25, 7.0);
        if (!this.ragdoll) {
            this.ragdoll = true;

            for (GoreSim.Piece piece2 : (Iterable<GoreSim.Piece>) this.victim) {
                piece2.held = false;
            }
        }

        this.sim.bloodAmount *= 0.25;

        for (GoreSim.Piece piece3 : new ArrayList<>(this.sim.pieces)) {
            if (piece3.skin == 0) {
                GoreSim.Piece[] pieces =
                        this.sim.cut(
                                piece3,
                                piece3.x,
                                GoreSim.norm(
                                        new double[] {
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0)
                                        }),
                                0.15);
                ArrayList<GoreSim.Piece> arrayList = new ArrayList<>();
                if (pieces == null) {
                    arrayList.add(piece3);
                } else {
                    for (GoreSim.Piece piece : pieces) {
                        arrayList.add(piece);
                    }
                }

                for (GoreSim.Piece piece4 : new ArrayList<>(arrayList)) {
                    if (this.rnd(0.0, 1.0) < 0.55) {
                        GoreSim.Piece[] pieces1 =
                                this.sim.cut(
                                        piece4,
                                        piece4.x,
                                        GoreSim.norm(
                                                new double[] {
                                                    this.rnd(-1.0, 1.0),
                                                    this.rnd(-1.0, 1.0),
                                                    this.rnd(-1.0, 1.0)
                                                }),
                                        0.18);
                        if (pieces1 != null) {
                            arrayList.remove(piece4);

                            for (GoreSim.Piece piece1 : pieces1) {
                                arrayList.add(piece1);
                            }
                        }
                    }
                }

                for (GoreSim.Piece piece5 : (Iterable<GoreSim.Piece>) arrayList) {
                    double[] h = sub(piece5.x, d);
                    h[1] = 0.0;
                    double l = len(h);
                    h =
                            l > 0.001
                                    ? scl(h, 1.0 / l)
                                    : new double[] {this.rnd(-1.0, 1.0), 0.0, this.rnd(-1.0, 1.0)};
                    double m = this.rnd(5.6, 9.5) / (1.0 + l * 0.3);
                    piece5.held = false;
                    piece5.v[0] = h[0] * m;
                    piece5.v[1] = this.rnd(3.6, 6.5);
                    piece5.v[2] = h[2] * m;

                    for (int j = 0; j < 4; j++) {
                        double[] g =
                                add(
                                        piece5.x,
                                        new double[] {
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0)
                                        },
                                        0.25);
                        this.puff(
                                g,
                                add(
                                        scl(piece5.v, 0.25),
                                        new double[] {
                                            this.rnd(-0.5, 0.5),
                                            this.rnd(0.0, 0.6),
                                            this.rnd(-0.5, 0.5)
                                        },
                                        1.0),
                                this.rnd(0.3, 0.5),
                                this.rnd(1.0, 1.6),
                                0.38);
                    }

                    piece5.w[0] = this.rnd(-9.0, 9.0);
                    piece5.w[1] = this.rnd(-9.0, 9.0);
                    piece5.w[2] = this.rnd(-9.0, 9.0);
                    piece5.charK = 0.001;
                    this.burnStart.put(piece5, this.t + this.rnd(0.0, 0.25));
                }
            }
        }
    }

    private void burn(double d) {
        for (GoreSim.Piece piece : this.sim.pieces) {
            Double double1 = (Double) this.burnStart.get(piece);
            if (double1 == null && piece.charK > 0.0) {
                double1 = this.t;
                this.burnStart.put(piece, double1);
            }

            if (double1 != null) {
                double e = sat((this.t - double1) / 1.15);
                piece.charK = Math.max(0.001, e);
                piece.alpha = 1.0 - sm(0.72, 1.0, e);
                if (e < 1.0 && piece.alpha > 0.05) {
                    int i = (int) Math.round(d * 20.0 + this.rnd(0.0, 1.0));

                    for (int j = 0; j < i; j++) {
                        double[] f =
                                add(
                                        piece.x,
                                        new double[] {
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0),
                                            this.rnd(-1.0, 1.0)
                                        },
                                        piece.radius * 0.6);
                        this.puff(
                                f,
                                add(scl(piece.v, 0.35), this.up, 0.6),
                                this.rnd(0.14, 0.26) * (0.6 + piece.radius),
                                this.rnd(0.8, 1.4),
                                0.3 * piece.alpha);
                        if (this.rnd(0.0, 1.0) < 0.1) {
                            this.spark(f, add(scl(piece.v, 0.3), this.up, 1.2), this.rnd(0.4, 0.9));
                        }
                    }
                }
            }
        }
    }

    private void approach(PuppetRig.Pose pose, double[] d, double e, double f, double[] g) {
        double h = lerp(0.0, e, f);
        this.kFeet = add(this.kStart, d, h);
        this.kFeet[1] = lerp(this.kStart[1], g[1], f);
        if (!(f <= 0.001) && !(f >= 0.999)) {
            if (e > 2.4) {
                double i = Math.sin(Math.PI * f);
                pose.lean = 0.45 * i;
                pose.crouch = 0.06 * i;
                pose.legR[0] = -0.7 * i;
                pose.legL[0] = 0.5 * i;
                pose.armL[0] = 0.6 * i;
                if (this.t - this.lastGhost > 0.025) {
                    this.lastGhost = this.t;
                    this.afterimages.add(
                            PuppetRig.boxes(this.kFeet, this.kYaw, pose.copy(), this.kSlim));
                    this.afterAge.add(0.0);
                }
            } else {
                double k = h / 0.9 * Math.PI;
                double j =
                        0.75 * Math.min(1.0, e / 1.2) * Math.sin(Math.PI * Math.min(1.0, f * 1.15));
                pose.legR[0] = j * Math.sin(k);
                pose.legL[0] = -j * Math.sin(k);
                pose.armL[0] = -0.6 * j * Math.sin(k);
                pose.lean = 0.12 * j;
            }
        }
    }

    private void idle(PuppetRig.Pose pose) {
        for (int i = 0; i < 6; i++) {
            Arrays.fill(pose.part(i), 0.0);
        }

        pose.lean = 0.0;
        pose.crouch = 0.0;
        pose.armR[2] = 0.06 + 0.02 * Math.sin(this.real * 2.0);
        pose.armL[2] = -0.06 - 0.02 * Math.sin(this.real * 2.0);
    }

    private void aim(PuppetRig.Pose pose, boolean bl, double[] d) {
        double[][] e = PuppetRig.modelAxes(this.kYaw);
        double[] f = this.shoulder(pose, bl);
        double[] g = GoreSim.norm(sub(d, f));
        double[] h =
                new double[] {GoreSim.dot(g, e[0]), GoreSim.dot(g, e[1]), GoreSim.dot(g, e[2])};
        double[] i = PuppetRig.leanRot(pose);
        double[] j =
                new double[] {
                    i[0] * h[0] + i[3] * h[1] + i[6] * h[2],
                    i[1] * h[0] + i[4] * h[1] + i[7] * h[2],
                    i[2] * h[0] + i[5] * h[1] + i[8] * h[2]
                };
        double k = Math.asin(Math.max(-1.0, Math.min(1.0, j[2])));
        double l = Math.atan2(-j[0], j[1]);
        double m = k >= 0.0 ? Math.PI - k : -Math.PI - k;
        double n = Math.atan2(j[0], -j[1]);
        if (Math.abs(n) < Math.abs(l)) {
            k = m;
            l = n;
        }

        double[] o = bl ? pose.armR : pose.armL;
        o[0] = k;
        o[1] = 0.0;
        o[2] = l;
    }

    private double[] shoulder(PuppetRig.Pose pose, boolean bl) {
        double[][] d = PuppetRig.modelAxes(this.kYaw);
        double[] e = PuppetRig.leanRot(pose);
        double[] f = new double[] {bl ? -5.0 : 5.0, -10.0, 0.0};
        double[] g = PuppetRig.mv(e, f);
        return PuppetRig.toWorld(
                this.kFeet, d, pose.crouch, new double[] {g[0], 12.0 + g[1], g[2]});
    }

    static double[] rot(double[] d, double[] e, double f) {
        double g = Math.cos(f);
        double h = Math.sin(f);
        double i = GoreSim.dot(e, d);
        double[] j = GoreSim.cross(e, d);
        return new double[] {
            d[0] * g + j[0] * h + e[0] * i * (1.0 - g),
            d[1] * g + j[1] * h + e[1] * i * (1.0 - g),
            d[2] * g + j[2] * h + e[2] * i * (1.0 - g)
        };
    }

    private void trail() {
        if (this.kind == GoreShow.Kind.IMPALE) {
            this.smear.clear();
        } else {
            boolean bl =
                    this.wPrev != null
                            && this.wFrame != null
                            && len(
                                            sub(
                                                    this.wFrame.at(1.0, 1.76, 0.0),
                                                    this.wPrev.at(1.0, 1.76, 0.0)))
                                    > 0.04;
            if (bl && !(this.wFade < 0.3)) {
                this.smear.add(this.wFrame);

                while (this.smear.size() > 6) {
                    this.smear.remove(0);
                }
            } else {
                if (!this.smear.isEmpty()) {
                    this.smear.remove(0);
                }
            }
        }
    }

    private void addPart(double[] d, double[] e, double f, double g, double h, int i) {
        if (this.nParts < 3200) {
            int j = this.nParts++ * 13;
            this.parts[j] = (float) d[0];
            this.parts[j + 1] = (float) d[1];
            this.parts[j + 2] = (float) d[2];
            this.parts[j + 3] = (float) e[0];
            this.parts[j + 4] = (float) e[1];
            this.parts[j + 5] = (float) e[2];
            this.parts[j + 6] = 0.0F;
            this.parts[j + 7] = (float) g;
            this.parts[j + 8] = (float) f;
            this.parts[j + 9] = (float) this.rnd(0.0, 1.0);
            this.parts[j + 10] = i;
            this.parts[j + 11] = (float) h;
            this.parts[j + 12] = (float) this.rnd(-1.5, 1.5);
        }
    }

    void puff(double[] d, double[] e, double f, double g, double h) {
        this.addPart(d, e, f, g, h, 0);
    }

    void spark(double[] d, double[] e, double f) {
        this.addPart(d, e, this.rnd(0.02, 0.045), f, 1.0, 1);
    }

    void scorch(double[] d, double e, double f) {
        this.addPart(add(d, this.up, 0.012), new double[] {0.0, 0.0, 0.0}, e, f, 0.85, 2);
    }

    private void gather(double[] d, double e, double f) {
        int i = (int) Math.round(this.showDt * 120.0 * (1.0 - e / f) + this.rnd(0.0, 1.0));

        for (int j = 0; j < i; j++) {
            double g = this.rnd(0.0, Math.PI * 2);
            double h = this.rnd(0.8, 2.2);
            double[] k =
                    add(
                            d,
                            new double[] {Math.cos(g) * h, this.rnd(-0.5, 0.5), Math.sin(g) * h},
                            1.0);
            double[] l = GoreSim.cross(GoreSim.norm(sub(k, d)), this.up);
            double[] m = add(scl(sub(d, k), 0.9), l, 1.6);
            this.puff(k, m, this.rnd(0.35, 0.75), this.rnd(0.9, 1.5), 0.32);
        }
    }

    private void burst(double[] d, int i, double e, double f) {
        for (int j = 0; j < i; j++) {
            double g = (double) j / i * Math.PI * 2.0;
            this.puff(
                    d,
                    new double[] {Math.cos(g) * e, this.rnd(-0.2, 0.3), Math.sin(g) * e},
                    f * 1.4 + this.rnd(0.0, 0.08),
                    this.rnd(0.5, 0.9),
                    0.4);
        }

        for (int k = 0; k < 10; k++) {
            this.spark(
                    d,
                    new double[] {this.rnd(-1.0, 1.0), this.rnd(0.2, 1.5), this.rnd(-1.0, 1.0)},
                    this.rnd(0.3, 0.7));
        }
    }

    private void dissolve(double d) {
        if (this.wFrame != null) {
            for (int i = 0; i < 70; i++) {
                double e = this.rnd(0.0, 1.0);
                double[] f =
                        this.rnd(0.0, 1.0) < 0.55
                                ? spineAt(this.wFrame, e)
                                : this.wFrame.at(GoreWeapons.snathX(e * 1.76), e * 1.76, 0.0);
                this.puff(
                        f,
                        new double[] {this.rnd(-0.3, 0.3), this.rnd(0.1, 0.6), this.rnd(-0.3, 0.3)},
                        this.rnd(0.12, 0.26),
                        this.rnd(0.6, 1.2) + d,
                        0.36);
            }
        }
    }

    static double[] spineAt(GoreWeapons.Frame frame, double d) {
        double[] e = GoreWeapons.edge(d);
        double[] f = GoreWeapons.spine(d);
        return frame.at((e[0] + f[0]) / 2.0, (e[1] + f[1]) / 2.0, 0.0);
    }

    private void aura(double d) {
        if (this.wFrame != null && !(this.wFade < 0.05) && !(d <= 0.0)) {
            double e =
                    this.wPrev == null
                            ? 0.0
                            : len(
                                            sub(
                                                    this.wFrame.at(1.0, 1.76, 0.0),
                                                    this.wPrev.at(1.0, 1.76, 0.0)))
                                    / d;
            double f = (10.0 + Math.min(80.0, e * 6.0)) * this.wFade;
            int i = (int) Math.floor(f * d + this.rnd(0.0, 1.0));

            for (int j = 0; j < i; j++) {
                double g = Math.pow(this.rnd(0.0, 1.0), 0.8);
                double[] h = spineAt(this.wFrame, g);
                double[] k =
                        this.wPrev == null
                                ? new double[3]
                                : scl(sub(h, spineAt(this.wPrev, g)), 0.12 / d);
                this.puff(
                        h,
                        add(k, this.up, 0.25),
                        this.rnd(0.09, 0.2),
                        this.rnd(0.55, 1.0),
                        0.26 * this.wFade);
                if (this.rnd(0.0, 1.0) < 0.08) {
                    double[] l = GoreWeapons.edge(g);
                    this.spark(
                            this.wFrame.at(l[0], l[1], 0.0),
                            add(k, this.up, 0.5),
                            this.rnd(0.3, 0.6));
                }
            }
        }
    }

    private void smokeStep(double d) {
        if (!(d <= 0.0)) {
            int i = 0;
            float f = (float) Math.exp(-1.6 * d);
            float g = (float) Math.exp(-0.6 * d);

            for (int j = 0; j < this.nParts; j++) {
                int k = j * 13;
                this.parts[k + 6] = this.parts[k + 6] + (float) d;
                if (!(this.parts[k + 6] >= this.parts[k + 7])) {
                    int l = (int) this.parts[k + 10];
                    if (l == 0) {
                        double e = this.parts[k];
                        double h = this.parts[k + 1];
                        double m = this.parts[k + 2];
                        double n = this.t * 0.7 + this.parts[k + 9] * 6.28;
                        double o = Math.sin(h * 2.1 + n) - Math.cos(m * 1.7 - n * 0.8);
                        double p = Math.sin(m * 1.9 + n * 1.1) * 0.5;
                        double q = Math.sin(e * 1.8 - n) - Math.cos(h * 2.3 + n * 0.9);
                        this.parts[k + 3] = this.parts[k + 3] * f + (float) (o * 0.55 * d);
                        this.parts[k + 4] = this.parts[k + 4] * f + (float) ((0.35 + p * 0.4) * d);
                        this.parts[k + 5] = this.parts[k + 5] * f + (float) (q * 0.55 * d);
                    } else if (l == 1) {
                        this.parts[k + 3] = this.parts[k + 3] * g;
                        this.parts[k + 5] = this.parts[k + 5] * g;
                        this.parts[k + 4] = this.parts[k + 4] * g - (float) (2.2 * d);
                    } else {
                        this.parts[k + 3] = 0.0F;
                        this.parts[k + 4] = 0.0F;
                        this.parts[k + 5] = 0.0F;
                    }

                    this.parts[k] = this.parts[k] + this.parts[k + 3] * (float) d;
                    this.parts[k + 1] = this.parts[k + 1] + this.parts[k + 4] * (float) d;
                    this.parts[k + 2] = this.parts[k + 2] + this.parts[k + 5] * (float) d;
                    if (l != 2
                            && this.parts[k + 1] < this.vFeet[1] + 0.02
                            && this.parts[k + 4] < 0.0F) {
                        this.parts[k + 1] = (float) this.vFeet[1] + 0.02F;
                        this.parts[k + 4] = this.parts[k + 4] * -0.2F;
                    }

                    if (i != j) {
                        System.arraycopy(this.parts, k, this.parts, i * 13, 13);
                    }

                    i++;
                }
            }

            this.nParts = i;
        }
    }

    public void emitSmoke(double d, double e, double f, float[] g, float[] h, GoreSim.Sink sink) {
        for (int i = 0; i < this.nParts; i++) {
            int j = i * 13;
            double k = this.parts[j + 6] / this.parts[j + 7];
            int l = (int) this.parts[j + 10];
            double m =
                    this.parts[j + 8] * (l == 0 ? 1.0 + k * 1.6 : (l == 2 ? 1.0 : 1.0 - k * 0.5));
            double n =
                    this.parts[j + 11]
                            * (l == 2
                                    ? (1.0 - sm(0.55, 1.0, k)) * sm(0.0, 0.05, k)
                                    : sm(0.0, 0.12, k) * (1.0 - sm(0.5, 1.0, k)));
            if (!(n < 0.003)) {
                double o = this.parts[j] - d;
                double p = this.parts[j + 1] - e;
                double q = this.parts[j + 2] - f;
                float r = this.parts[j + 9];
                float s = l == 1 ? 13.0F : 12.0F;
                double tx = this.parts[j + 12] * k + r * 6.28;
                double u = Math.cos(tx);
                double v = Math.sin(tx);
                double[][] w = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
                double[][] x = new double[4][];

                for (int y = 0; y < 4; y++) {
                    double z = w[y][0];
                    double ba = w[y][1];
                    double bb = z * u - ba * v;
                    double bc = z * v + ba * u;
                    if (l == 2) {
                        x[y] = new double[] {o + bb * m, p, q + bc * m};
                    } else {
                        x[y] =
                                new double[] {
                                    o + (g[0] * bb + h[0] * bc) * m,
                                    p + (g[1] * bb + h[1] * bc) * m,
                                    q + (g[2] * bb + h[2] * bc) * m
                                };
                    }
                }

                for (int bd : new int[] {0, 1, 2, 0, 2, 3}) {
                    sink.v(
                            (float) x[bd][0],
                            (float) x[bd][1],
                            (float) x[bd][2],
                            (float) w[bd][0],
                            (float) w[bd][1],
                            r,
                            0.5F,
                            0.5F,
                            s,
                            (float) k,
                            (float) n);
                }
            }
        }
    }

    public int particles() {
        return this.nParts;
    }

    public void emitVictim(double d, double e, double f, GoreSim.Sink sink) {
        this.sim.emitPieces(0, d, e, f, 1.0, sink);
    }

    public void emitKiller(int[][] i, double d, double e, double f, GoreSim.Sink sink) {
        if (this.cutscene && this.kFeet != null && !(this.real >= this.cutLength())) {
            PuppetRig.emit(
                    PuppetRig.boxes(this.kFeet, this.kYaw, this.kPose, this.kSlim),
                    i,
                    d,
                    e,
                    f,
                    1.0,
                    false,
                    this.killerAtlas,
                    sink);
        }
    }

    public void emitAfterimages(int[][] i, double d, double e, double f, GoreSim.Sink sink) {
        for (int j = 0; j < this.afterimages.size(); j++) {
            PuppetRig.emit(
                    (PuppetRig.Box[]) this.afterimages.get(j),
                    i,
                    d,
                    e,
                    f,
                    0.45 * (1.0 - (Double) this.afterAge.get(j) / 0.35),
                    true,
                    this.killerAtlas,
                    sink);
        }
    }

    public void emitWeapon(double d, double e, double f, GoreSim.Sink sink) {
        if (this.wFrame != null && !(this.wFade <= 0.003)) {
            if (this.kind == GoreShow.Kind.IMPALE) {
                GoreWeapons.sword(this.wFrame, d, e, f, this.swordBlood, this.wFade, sink);
            } else {
                GoreSim.Sink sink1 =
                        (g, h, i, j, k, l, m, n, o, p, q) -> {
                            if (o < 5.5 || o > 6.5) {
                                sink.v(g, h, i, j, k, l, m, n, o, p, q);
                            }
                        };
                GoreWeapons.scythe(this.wFrame, d, e, f, this.wGlow, this.wFade, sink1);
            }
        }
    }

    public void emitGlow(double d, double e, double f, GoreSim.Sink sink) {
        if (this.wFrame != null && !(this.wFade <= 0.003)) {
            if (this.kind != GoreShow.Kind.IMPALE) {
                GoreSim.Sink sink1 =
                        (h, j, k, l, m, n, o, p, q, r, s) -> {
                            if (q > 5.5 && q < 6.5) {
                                sink.v(h, j, k, l, m, n, o, p, q, r, s);
                            }
                        };

                for (int i = 0; i < this.smear.size(); i++) {
                    double g = (i + 1.0) / (this.smear.size() + 1.0);
                    GoreWeapons.scythe(
                            (GoreWeapons.Frame) this.smear.get(i),
                            d,
                            e,
                            f,
                            this.wGlow * g * 0.35 * this.wFade,
                            this.wFade,
                            sink1);
                }

                GoreWeapons.scythe(this.wFrame, d, e, f, this.wGlow, this.wFade, sink1);
            }
        }
    }

    record CamKey(double t, double[] pos, double[] look) {}

    public enum Kind {
        REAPER,
        SLAM,
        GRAVE,
        IMPALE,
        HARVEST;

        private static GoreShow.Kind[] $values() {
            return new GoreShow.Kind[] {REAPER, SLAM, GRAVE, IMPALE, HARVEST};
        }

    }
}
