package dev.clarity.render.gothic;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public final class GothicStage {
    public float baseFov = 62.0F;
    public float inspectFov = 104.0F;
    public float zoomSpeed = 5.0F;
    public float inspectDelay = 3.0F;
    public float slowMotion = 0.22F;
    public static final float MASTER_VOLUME = 0.75F;
    public double lookPitch;
    public double lookYaw;
    public boolean handsVisible = true;
    public double lift = 0.1;
    private final Map<GothicStage.Weapon, GothicAnimation> anims;
    private final GothicStage.Audio audio;
    private final DoubleSupplier rng;
    public GothicStage.Weapon weapon;
    public GothicAnimation anim;
    public GothicAnimation.Pose pose;
    private GothicAnimation.Pose tmp;
    private GothicAnimation.Pose bind;
    private GothicAnimation.Clip clip;
    private double t;
    private double clock;
    private boolean ended;
    private final List<GothicStage.Layer> layers = new ArrayList<>();
    private GothicStage.Layer act;
    private boolean hold;
    private boolean busy;
    private boolean slow;
    private String loopId;
    private String move = "idle";
    private double idleT;
    private double pressT;
    private double next;
    private int used;
    private int combo;
    public Runnable onReloaded = () -> {};
    public Runnable onArrow = () -> {};
    public Consumer<GothicAnimation.Event> onEvent = event -> {};
    public boolean ghost;
    private double busyUntil = -1.0;
    private double stretch = 1.0;
    public static final double BOW_DRAW = 0.25;
    private static final double NOCKED = 0.35;
    private boolean synced;
    private double pull;
    private double relPull = 1.0;
    private double relStart;
    private double nockedFor;
    private static final double STRING_Z = 0.099;
    private static final double AIM = 6.0;
    public double magnification = 6.0;
    private boolean aiming;
    public double aimS;
    private double punch;
    private double kickP;
    private double tw = 0.6;
    public float sniperReloadFov = 80.0F;
    public float sniperInspectFov = 70.0F;
    private double readyAt = -1.0;
    public double glow = 1.0;
    public double charge;
    public double flash;
    public double draw;
    public double arrowGlow = 1.0;
    public double fov;
    public double shake;
    public double flashPower;
    public double emberPower;
    public double[] flashPos = new double[] {0.0, 0.0, 0.0};
    public double[] emberPos = new double[] {0.0, 0.0, 0.0};
    public double[] camRot = euler(0.0, 0.0, 0.0);
    public static final int TEX_MUZZLE_FRONT = 0;
    public static final int TEX_MUZZLE_SIDE = 1;
    public static final int TEX_SMOKE = 2;
    public static final int TEX_BLING = 3;
    public static final int TEX_TRAIL = 4;
    public static final int TEX_EMBER = 5;
    public static final int TEX_SNIPER_FLASH = 6;
    public static final int TEX_HALO = 7;
    public static final int TEX_SCORCH = 8;
    public static final int TEX_RETICLE = 9;
    public final List<List<double[]>> tracers = new ArrayList<>();
    public final List<GothicStage.Quad> quads = new ArrayList<>();
    public final List<double[]> casings = new ArrayList<>();
    public final List<float[]> sparks = new ArrayList<>();
    public final List<double[]> ribbonVerts = new ArrayList<>();
    public double ribbonTime;
    public boolean orbiting;
    private double iYaw;
    private double iPitch;
    private double iDist;
    private static final double[] TARGET = new double[] {0.05, -0.12, -0.5};
    private int screenH = 1080;
    private final List<GothicStage.Fx> fx = new ArrayList<>();
    private static final int PN = 900;
    private float[] pp;
    private float[] pv;
    private float[] pc;
    private float[] ps;
    private float[] pl;
    private float[] pm;
    private float[] pz;
    private boolean[] pk;
    private int pi;
    private final Map<Integer, double[]> last = new HashMap<>();
    private GothicStage.Weapon lastW;
    private static final int RN = 26;
    private final List<GothicStage.Rib> rp = new ArrayList<>();
    public Supplier<GothicStage.Hit> onShot = () -> null;
    public double[] worldCam = euler(0.0, 0.0, 0.0);
    public final double[] ripple = new double[] {0.5, 0.5, 0.0, 0.0};
    public double[] worldLight = new double[] {0.0, 0.0, 0.0};
    public double[] hitLight = new double[] {0.0, 0.0, 0.0};
    public double worldLightPower;
    public double hitLightPower;
    public static final double[] LENS = new double[] {0.0, 0.106, 0.077};
    public static final double LENS_R = 0.027;
    private static final double TAU = Math.PI * 2;
    double[] ripplePoint;
    private float[] wp;
    private float[] wv;
    private float[] wc;
    private float[] ws;
    private float[] wl;
    private float[] wm;
    private float[] wz;
    private boolean[] wk;
    private int wi;
    public double sparkFloor = -1.68;

    public GothicStage(Map<GothicStage.Weapon, GothicAnimation> map, GothicStage.Audio audio, DoubleSupplier doubleSupplier) {
        this.anims = map;
        this.audio = audio;
        this.rng = doubleSupplier;
        this.fov = this.baseFov;
    }

    public void select(GothicStage.Weapon weapon) {
        this.hold = false;
        this.aiming = false;
        this.aimS = 0.0;
        this.stopLoop();
        this.synced = false;
        this.relPull = 1.0;
        this.relStart = 0.0;
        this.used = 0;
        this.idleT = 0.0;
        this.weapon = weapon;
        this.anim = (GothicAnimation) this.anims.get(weapon);
        this.pose = this.anim.newPose();
        this.tmp = this.anim.newPose();
        this.bind = this.anim.newPose();
        this.layers.clear();
        this.act = null;
        this.play("equip", 0.0);
        this.busy = true;
    }

    public void leave() {
        this.ghost = true;
        this.hold = false;
        this.aiming = false;
        this.aimS = 0.0;
        this.punch = this.kickP = 0.0;
        this.synced = false;
        this.used = 0;
        this.stopLoop();
        if (this.weapon != null) {
            this.sparks0();
            this.play("idle", 0.0);
            this.busy = false;
        }
    }

    private void sparks0() {
        if (this.pl != null) {
            Arrays.fill(this.pl, 0.0F);
        }

        this.flashPower = 0.0;
        this.rp.clear();
    }

    public boolean worldBusy() {
        return this.clock < this.busyUntil;
    }

    public void clearWorld() {
        this.fx.clear();
        if (this.wl != null) {
            Arrays.fill(this.wl, 0.0F);
        }

        this.busyUntil = -1.0;
        this.worldLightPower = this.hitLightPower = 0.0;
        this.ripple[3] = 0.0;
    }

    public void view(double[] d, double e, double f) {
        this.worldCam = d;
        this.tw = e;
        this.stretch = f;
    }

    public void press() {
        this.hold = true;
        this.pressT = this.clock;
        this.attack();
    }

    public void release() {
        if (this.hold) {
            this.hold = false;
            if (this.weapon == GothicStage.Weapon.BOW) {
                if (!this.is("full_charge")
                        && !this.is("hold")
                        && (!this.is("draw") || !(this.t > 0.85))) {
                    if (this.is("draw")) {
                        this.play("idle", 0.2);
                        this.busy = false;
                    }
                } else {
                    this.relPull = 1.0;
                    this.relStart = 0.0;
                    this.go("release", 0.03);
                    this.onArrow.run();
                }
            }
        }
    }

    public void bowPull(double d) {
        if (this.weapon == GothicStage.Weapon.BOW) {
            d = clamp(d);
            if (!this.synced) {
                this.synced = true;
                this.pull = 0.0;
                this.nockedFor = 0.0;
                this.idleT = 0.0;
                this.used++;
                this.go("draw", 0.12);
                double e = 0.35;

                for (GothicAnimation.Event event : this.clip.events) {
                    if (event.time < e - 0.001) {
                        this.fire(event);
                    }
                }

                this.t = this.act.time = e;
            }

            this.pull = d;
        }
    }

    public void bowRelease(double d) {
        if (this.synced) {
            this.synced = false;
            d = clamp(d);
            if (d < 0.1) {
                this.play("idle", 0.2);
                this.busy = false;
            } else {
                this.go("release", 0.03);
                this.relPull = d;
                this.relStart = 0.045 * (1.0 - d);

                for (GothicAnimation.Event event : this.clip.events) {
                    if (event.time < this.relStart) {
                        this.fire(event);
                    }
                }

                this.t = this.act.time = this.relStart;
                this.onArrow.run();
            }
        }
    }

    public void bowCancel() {
        if (this.synced) {
            this.synced = false;
            this.play("idle", 0.2);
            this.busy = false;
        }
    }

    public double bowPullShown() {
        return this.synced ? this.pull : 0.0;
    }

    private void bowPose(double d) {
        if (this.weapon == GothicStage.Weapon.BOW) {
            int i = this.anim.node("weapon");
            int j = this.anim.node("arrow");
            if (this.synced) {
                this.nockedFor += d;
                this.tmp.sample(this.act.clip, (float) this.act.time);

                for (int k = 0; k < this.anim.nodes.length; k++) {
                    if (this.anim.parent[k] == i) {
                        System.arraycopy(this.tmp.local, k * 10, this.pose.local, k * 10, 10);
                    }
                }

                float f = (float) Math.max(0.001, smooth(this.nockedFor / 0.15));

                for (int l = 7; l < 10; l++) {
                    this.pose.local[j * 10 + l] = this.pose.local[j * 10 + l] * f;
                }
            } else if (this.is("release") && this.relPull < 1.0) {
                double[] g = new double[] {0.0, 0.0, (this.relPull - 1.0) * 0.25};
                this.tmp.sample(this.act.clip, (float) this.act.time);

                for (int o = 0; o < this.anim.nodes.length; o++) {
                    if (this.anim.parent[o] == i) {
                        System.arraycopy(this.tmp.local, o * 10, this.pose.local, o * 10, 10);
                    }
                }

                this.pose.local[j * 10 + 2] =
                        (float) (this.pose.local[j * 10 + 2] + (g[2] + 11.0 * this.relStart));
                double h =
                        (1.0 - smooth((this.t - 0.1) / 0.4))
                                * (this.act.fade == 1 ? this.act.ft / this.act.fd : 1.0);
                this.pose.solve();
                double[] e = mulD(rot(this.weaponM()), g);

                for (int m = 0; m < this.anim.nodes.length; m++) {
                    if (this.anim.parent[m] < 0 && this.anim.nodes[m].endsWith("_r")) {
                        for (int n = 0; n < 3; n++) {
                            this.pose.local[m * 10 + n] =
                                    (float) (this.pose.local[m * 10 + n] + e[n] * h);
                        }
                    }
                }
            }
        }
    }

    private void aim() {
        if (this.weapon == GothicStage.Weapon.BOW && this.is("release")) {
            int i = this.anim.node("arrow");
            if (i >= 0 && this.pose.visible(i)) {
                double[] d = this.pose.matrixD(i);
                double[] e = this.weaponM();
                double[] f =
                        new double[] {this.pose.local[i * 10], this.pose.local[i * 10 + 1], 0.099};
                double g = 0.099 - this.pose.local[i * 10 + 2];
                if (!(g <= 0.0)) {
                    double[] h = mulP(e, f);
                    double[] j =
                            mulD(
                                    this.camRot,
                                    new double[] {
                                        0.0,
                                        -2.0 * this.lift * Math.tan(Math.toRadians(this.fov) / 2.0),
                                        -1.0
                                    });
                    double[] k = new double[3];
                    double[] l = new double[3];
                    double[] m = new double[3];
                    double n = 0.0;
                    double o = 0.0;
                    double p = 0.0;
                    double q = smooth(g / 0.3);

                    for (int r = 0; r < 3; r++) {
                        k[r] = j[r] * 6.0 - h[r];
                        n += k[r] * k[r];
                        l[r] = -d[8 + r];
                        o += l[r] * l[r];
                    }

                    n = Math.sqrt(n);
                    o = Math.sqrt(o);

                    for (int x = 0; x < 3; x++) {
                        k[x] /= n;
                        l[x] /= o;
                        m[x] = l[x] + (k[x] - l[x]) * q;
                        p += m[x] * m[x];
                    }

                    p = Math.sqrt(p);
                    double[] y = new double[3];
                    double s = 0.0;

                    for (int tx = 0; tx < 3; tx++) {
                        m[tx] /= p;
                        s += l[tx] * m[tx];
                    }

                    for (int z = 0; z < 3; z++) {
                        y[z] = l[(z + 1) % 3] * m[(z + 2) % 3] - l[(z + 2) % 3] * m[(z + 1) % 3];
                    }

                    double ba = 1.0 / (1.0 + s);
                    double[] u =
                            new double[] {
                                s + y[0] * y[0] * ba,
                                y[2] + y[0] * y[1] * ba,
                                -y[1] + y[0] * y[2] * ba,
                                0.0,
                                -y[2] + y[0] * y[1] * ba,
                                s + y[1] * y[1] * ba,
                                y[0] + y[1] * y[2] * ba,
                                0.0,
                                y[1] + y[0] * y[2] * ba,
                                -y[0] + y[1] * y[2] * ba,
                                s + y[2] * y[2] * ba,
                                0.0,
                                0.0,
                                0.0,
                                0.0,
                                1.0
                            };
                    double[] v = new double[] {d[12], d[13], d[14]};
                    d[12] = d[13] = d[14] = 0.0;
                    d = mul(u, d);

                    for (int w = 0; w < 3; w++) {
                        d[12 + w] = v[w] + (h[w] + k[w] * g - v[w]) * q;
                    }

                    this.pose.place(i, d);
                }
            }
        }
    }

    private static double smooth(double d) {
        d = clamp(d);
        return d * d * (3.0 - 2.0 * d);
    }

    public void inspect() {
        this.go(this.inspectClip(), 0.08);
    }

    public void melee() {
        this.go(this.anim.clip("melee") != null ? "melee" : "stab_heavy", 0.06);
    }

    public void move(String string) {
        if (!this.move.equals(string)) {
            this.move = string;
            if (!this.busy) {
                this.rest();
            }
        }
    }

    public void slowMotion(boolean bl) {
        this.slow = bl;
    }

    public void inspectAnimation() {
        if (this.anim.clip("inspect") != null) {
            if (this.aiming) {
                this.aimEnd();
            }

            this.go("inspect", 0.1);
        }
    }

    public boolean aiming() {
        return this.aiming;
    }

    public void scopeZoom(double d) {
        if (this.aiming) {
            this.magnification =
                    Math.max(4.0, Math.min(16.0, this.magnification * Math.pow(1.12, d)));
        }
    }

    public void aimStart() {
        if (this.weapon == GothicStage.Weapon.SNIPER && !this.aiming) {
            this.aiming = true;
            this.idleT = 0.0;
            if (this.shooting()) {
                this.play("aim_fire", 0.22, this.t);
                this.busy = true;
            } else if (!this.is("aim_in")) {
                this.play(
                        "aim_in",
                        0.1,
                        this.is("aim_out") ? Math.max(0.0, 0.32 * (1.0 - this.t / 0.28)) : 0.0);
                this.busy = true;
            }
        }
    }

    public void aimEnd() {
        if (this.weapon == GothicStage.Weapon.SNIPER && this.aiming) {
            this.aiming = false;
            this.idleT = 0.0;
            if (this.is("aim_fire")) {
                this.play("fire", 0.22, this.t);
                this.busy = true;
            } else if (this.clip.name.startsWith("aim")) {
                this.play(
                        "aim_out",
                        0.05,
                        this.is("aim_in") ? Math.max(0.0, 0.28 * (1.0 - this.t / 0.32)) : 0.0);
                this.busy = true;
            }
        }
    }

    private boolean shooting() {
        return this.weapon == GothicStage.Weapon.SNIPER && (this.is("fire") || this.is("aim_fire"));
    }

    public boolean cycling() {
        return this.weapon == GothicStage.Weapon.SNIPER && this.clock < this.readyAt;
    }

    public void playClip(String string) {
        this.idleT = 0.0;
        this.go(string, 0.08);
        if (this.clip.loop
                && (string.equals("idle") || string.equals("walk") || string.equals("sprint"))) {
            this.move = string;
        }
    }

    public String clipName() {
        return this.clip.name;
    }

    public double clipTime() {
        return this.t;
    }

    private void attack() {
        if (!this.cycling()) {
            this.idleT = 0.0;
            this.used++;
            switch (this.weapon) {
                case AK47:
                    this.next = this.clock + 0.1;
                    this.go("fire", 0.02);
                    break;
                case PISTOL:
                    this.go("fire", 0.03);
                    break;
                case DAGGER:
                    this.go(this.combo++ % 2 != 0 ? "slash_2" : "slash_1", 0.05);
                    break;
                case BOW:
                    this.go("draw", 0.08);
                    break;
                case SNIPER:
                    this.readyAt = this.clock + 1.18;
                    this.go(this.aiming ? "aim_fire" : "fire", 0.03);
            }
        }
    }

    private void go(String string, double d) {
        this.play(string, d);
        this.busy = !this.clip.loop;
    }

    private void rest() {
        this.busy = false;
        if (this.weapon == GothicStage.Weapon.SNIPER && this.aiming) {
            this.play(!this.is("aim_fire") && !this.is("aim_in") ? "aim_in" : "aim", 0.1);
            this.busy = true;
        } else {
            this.play(this.move, 0.12);
        }
    }

    private String inspectClip() {
        return this.weapon != GothicStage.Weapon.AK47
                        && this.weapon != GothicStage.Weapon.PISTOL
                        && this.weapon != GothicStage.Weapon.SNIPER
                ? "ritual_flourish"
                : "ritual_reload";
    }

    private boolean is(String string) {
        return this.clip.name.equals(string);
    }

    private void finished() {
        if (this.clip.name.startsWith("ritual")) {
            this.used = 0;
            this.onReloaded.run();
        }

        if (this.weapon == GothicStage.Weapon.BOW) {
            if (this.is("draw")) {
                this.go("full_charge", 0.0);
                return;
            }

            if (this.is("full_charge")) {
                this.play("hold", 0.06);
                this.busy = true;
                return;
            }
        }

        if (this.is("aim_out") && !this.aiming) {
            this.rest();
        } else if (!this.hold
                || this.weapon == GothicStage.Weapon.BOW
                || !this.clip.name.contains("fire") && !this.clip.name.contains("slash")) {
            this.rest();
        } else {
            this.attack();
        }
    }

    private void stopLoop() {
        if (this.loopId != null) {
            this.audio.stopLoop(this.loopId);
            this.loopId = null;
        }
    }

    private void play(String string, double d) {
        this.play(string, d, 0.0);
    }

    private void play(String string, double d, double e) {
        GothicAnimation.Clip clipx = this.anim.clip(string);
        if (clipx != null) {
            GothicStage.Layer layer = this.act;
            GothicStage.Layer layer1 = null;

            for (GothicStage.Layer layer2 : (Iterable<GothicStage.Layer>) this.layers) {
                if (layer2.clip == clipx) {
                    layer1 = layer2;
                }
            }

            if (layer1 == null) {
                layer1 = new GothicStage.Layer();
                layer1.clip = clipx;
                this.layers.add(layer1);
            }

            layer1.time = e;
            layer1.fade = 0;
            if (layer != null && layer != layer1) {
                if (d > 0.0) {
                    layer.fade = 2;
                    layer.ft = 0.0;
                    layer.fd = d;
                    layer1.fade = 1;
                    layer1.ft = 0.0;
                    layer1.fd = d;
                } else {
                    this.layers.remove(layer);
                }
            }

            this.act = layer1;
            this.clip = clipx;
            this.t = e;
            if (!string.equals("hold") && !string.startsWith("aim")) {
                this.stopLoop();
            }

            if (string.equals("aim")) {
                this.loop("scope_heart", 0.55F, 1.0F);
            }
        }
    }

    private void loop(String string, float f, float g) {
        if (this.loopId == null) {
            this.loopId = string;
            this.audio.startLoop(string, f * 0.75F, g * this.slowPitch());
        }
    }

    private float slowPitch() {
        return this.slow ? Math.max(0.35F, this.slowMotion) : 1.0F;
    }

    public void update(double d, int i) {
        if (this.weapon != null) {
            double e = Math.min(0.05, d);
            double f = e * (this.slow ? this.slowMotion : 1.0F);
            this.screenH = i;
            this.clock += f;
            boolean bl = this.weapon == GothicStage.Weapon.SNIPER;
            boolean bl1 = bl && this.clip.name.startsWith("aim");
            double g =
                    this.clip.name.startsWith("ritual")
                            ? (bl ? this.sniperReloadFov : this.inspectFov)
                            : (bl && this.is("inspect") ? this.sniperInspectFov : this.baseFov);
            if (Math.abs(this.fov - g) > 0.05) {
                this.fov =
                        this.fov
                                + (g - this.fov)
                                        * Math.min(1.0, e * (bl1 ? 14.0F : this.zoomSpeed));
            }

            this.step(f);
            if (this.hold && this.weapon == GothicStage.Weapon.AK47 && this.clock >= this.next) {
                this.attack();
            }

            if (this.hold
                    && this.weapon == GothicStage.Weapon.DAGGER
                    && this.clock - this.pressT > 0.9
                    && !this.is("stab_heavy")) {
                this.combo = 0;
                this.go("stab_heavy", 0.06);
                this.pressT = this.clock + 1.5;
            }

            if (!this.busy
                    && !this.hold
                    && (this.is("idle") || this.is("walk") || this.is("sprint"))) {
                this.idleT += f;
                if (this.used > 0 && this.idleT > this.inspectDelay) {
                    this.idleT = 0.0;
                    this.go(this.inspectClip(), 0.1);
                }
            } else if (this.busy) {
                this.idleT = 0.0;
            }
        }
    }

    void step(double d) {
        double e =
                this.synced && this.is("draw")
                        ? 1.35 - Math.pow(1.0 - this.pull, 0.5555555555555556)
                        : -1.0;
        Iterator<GothicStage.Layer> iterator = this.layers.iterator();

        while (iterator.hasNext()) {
            GothicStage.Layer layer = (GothicStage.Layer) iterator.next();
            if (layer == this.act && e >= 0.0) {
                layer.time = e;
            } else {
                layer.time += d;
            }

            if (layer.clip.loop) {
                if (layer.time >= layer.clip.duration) {
                    layer.time = layer.time % layer.clip.duration;
                }
            } else {
                layer.time = Math.min(layer.time, layer.clip.duration);
            }

            if (layer.fade != 0) {
                layer.ft += d;
                if (layer.ft > layer.fd) {
                    if (layer.fade == 2) {
                        iterator.remove();
                    } else {
                        layer.fade = 0;
                    }
                }
            }
        }

        double j = 0.0;

        for (GothicStage.Layer layer1 : (Iterable<GothicStage.Layer>) this.layers) {
            double f =
                    layer1.fade == 1
                            ? layer1.ft / layer1.fd
                            : (layer1.fade == 2 ? 1.0 - layer1.ft / layer1.fd : 1.0);
            if (!(f <= 0.0)) {
                this.tmp.sample(layer1.clip, (float) layer1.time);
                if (j == 0.0) {
                    this.pose.copy(this.tmp);
                } else {
                    this.pose.blend(this.tmp, (float) (f / (j + f)));
                }

                j += f;
            }
        }

        if (j < 0.999999) {
            this.pose.blend(this.bind, (float) (1.0 - j));
        }

        this.bowPose(d);
        this.pose.solve();
        this.aim();
        double k = this.t;
        if (e >= 0.0) {
            this.t = this.pull >= 1.0 ? this.clip.seconds : e;
        } else {
            this.t += d;
        }

        double l = this.clip.seconds;
        boolean bl = false;
        if (this.clip.loop && this.t >= l) {
            this.t %= l;
            bl = true;
        }

        GothicAnimation.Clip clipx = this.clip;

        for (GothicAnimation.Event event : clipx.events) {
            double g = Math.round(event.time * 1000.0) / 1000.0;
            if (bl ? g >= k || g < this.t : g >= k && g < this.t) {
                this.fire(event);
            }
        }

        if (!this.clip.loop && this.t >= l && !this.ended) {
            this.ended = true;
            this.finished();
        }

        if (this.t < this.clip.seconds) {
            this.ended = false;
        }

        this.glow = this.curve("glow", 1.0);
        this.charge = this.curve("charge", 0.0);
        this.flash = this.curve("flash", 0.0);
        this.draw = this.curve("draw", 0.0);
        if (this.synced && this.is("draw")) {
            this.charge = 0.1 + 0.9 * this.pull;
            this.glow = 1.0 + 0.8 * this.charge;
        } else if (this.weapon == GothicStage.Weapon.BOW && this.is("release")) {
            this.flash = this.flash * this.relPull;
            this.charge = 0.1 + (this.charge - 0.1) * this.relPull;
            this.glow = 1.0 + 2.0 * this.flash;
        }

        this.arrowGlow = 0.5 + 1.6 * this.charge + 2.0 * this.flash;
        this.ribbon(d);
        this.orbitEmbers(d);
        this.fxStep(d);
        double[] m = this.weaponM();
        this.emberPos = new double[] {m[12], m[13] + 0.02, m[14] + 0.05};
        this.emberPower = 0.035 * Math.max(0.0, this.glow - 0.6) + 0.16 * this.flash;
        this.shake = this.shake * Math.exp(-d * 14.0);
        this.scopeStep(d);
        double n = 1.0 - this.aimS;
        double o = this.lookPitch * n + this.shake * this.rnd(1.0, -1.0) * 0.006;
        double h = this.lookYaw * n + this.shake * this.rnd(1.0, -1.0) * 0.006;
        double i = this.shake * this.rnd(1.0, -1.0) * 0.004;
        this.camRot = euler(o, h, i);
    }

    private double curve(String string, double d) {
        return this.clip.curve(string, (float) this.t, (float) d);
    }

    public void collect() {
        this.quads.clear();
        this.tracers.clear();
        this.casings.clear();
        this.sparks.clear();
        this.ribbonVerts.clear();

        for (GothicStage.Fx fxx : (Iterable<GothicStage.Fx>) this.fx) {
            fxx.emit();
        }

        if (this.pp != null) {
            double g = 1.8 * Math.tan(Math.toRadians(this.fov) / 2.0);

            for (int i = 0; i < 900; i++) {
                if (!(this.pl[i] <= 0.0F) && !(this.ps[i] <= 0.0F)) {
                    double[] d =
                            this.viewPoint(this.pp[i * 3], this.pp[i * 3 + 1], this.pp[i * 3 + 2]);
                    double e = Math.max(0.05, -d[2]);
                    double f = Math.min(90.0 / this.screenH / 0.9 * e, this.ps[i]) * g;
                    this.sparks.add(
                            new float[] {
                                this.pp[i * 3],
                                this.pp[i * 3 + 1],
                                this.pp[i * 3 + 2],
                                (float) f,
                                this.pc[i * 3],
                                this.pc[i * 3 + 1],
                                this.pc[i * 3 + 2]
                            });
                }
            }
        }

        if (this.weapon == GothicStage.Weapon.SNIPER) {
            double[] h = this.weaponM();
            this.reticle(h);
        }

        this.worldSparksOut();
        boolean bl = false;

        for (GothicStage.Rib rib : (Iterable<GothicStage.Rib>) this.rp) {
            bl |= rib.a > 0.01;
        }

        int j = this.rp.size();
        if (bl) {
            for (int k = 0; k < 26; k++) {
                GothicStage.Rib rib1 = (GothicStage.Rib) this.rp.get(Math.min(k, j - 1));
                double l = k / 25.0;
                double m = k < j ? rib1.a * Math.max(0.0, 1.0 - rib1.t / 0.2) : 0.0;
                this.ribbonVerts.add(new double[] {rib1.B[0], rib1.B[1], rib1.B[2], l, 0.0, m});
                this.ribbonVerts.add(new double[] {rib1.A[0], rib1.A[1], rib1.A[2], l, 1.0, m});
            }
        }
    }

    public void orbit(boolean bl) {
        this.orbiting = bl;
        if (bl) {
            double d = -0.9 - TARGET[0];
            double e = 0.25 - TARGET[1];
            double f = 0.25 - TARGET[2];
            this.iDist = Math.sqrt(d * d + e * e + f * f);
            this.iPitch = Math.asin(e / this.iDist);
            this.iYaw = Math.atan2(d, f);
        }
    }

    public void orbitDrag(double d, double e, int i) {
        this.iYaw -= (Math.PI * 2) * d / i;
        this.iPitch = Math.max(-1.57, Math.min(1.57, this.iPitch + (Math.PI * 2) * e / i));
    }

    public void orbitZoom(double d) {
        this.iDist = Math.max(0.25, Math.min(3.0, this.iDist * Math.pow(0.95, d)));
    }

    public float[] viewMatrix() {
        double[] d = new double[] {0.0, 0.0, 0.0};
        double[] e = this.camRot;
        if (this.orbiting) {
            double f = Math.cos(this.iPitch);
            double g = Math.sin(this.iPitch);
            double h = Math.cos(this.iYaw);
            double j = Math.sin(this.iYaw);
            d =
                    new double[] {
                        TARGET[0] + this.iDist * f * j,
                        TARGET[1] + this.iDist * g,
                        TARGET[2] + this.iDist * f * h
                    };
            double[] k = new double[] {f * j, g, f * h};
            double[] l = new double[] {h, 0.0, -j};
            double[] m =
                    new double[] {
                        k[1] * l[2] - k[2] * l[1],
                        k[2] * l[0] - k[0] * l[2],
                        k[0] * l[1] - k[1] * l[0]
                    };
            e =
                    new double[] {
                        l[0], l[1], l[2], 0.0, m[0], m[1], m[2], 0.0, k[0], k[1], k[2], 0.0, 0.0,
                        0.0, 0.0, 1.0
                    };
        }

        float[] n = new float[16];

        for (int i = 0; i < 3; i++) {
            for (int p = 0; p < 3; p++) {
                n[i * 4 + p] = (float) e[p * 4 + i];
            }
        }

        for (int o = 0; o < 3; o++) {
            n[12 + o] = (float) (-(e[o * 4] * d[0] + e[o * 4 + 1] * d[1] + e[o * 4 + 2] * d[2]));
        }

        n[15] = 1.0F;
        return n;
    }

    public float[] projection(double d, boolean bl, boolean bl1) {
        double e = 1.0 / Math.tan(Math.toRadians(this.fov) / 2.0);
        double f = 0.01;
        double g = 60.0;
        double h = bl ? 0.0 : -1.0;
        double i = bl1 ? 1.0 : h;
        double j = bl1 ? h : 1.0;
        double k = (i * f - j * g) / (g - f);
        double l = f * (i + k);
        return new float[] {
            (float) (e / d),
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            (float) e,
            0.0F,
            0.0F,
            0.0F,
            (float) (-2.0 * this.lift * (1.0 - this.aimS)),
            (float) k,
            -1.0F,
            0.0F,
            0.0F,
            (float) l,
            0.0F
        };
    }

    public float[] projection(double d) {
        return this.projection(d, false, false);
    }

    private double rnd(double d, double e) {
        return e + this.rng.getAsDouble() * (d - e);
    }

    private void add(GothicStage.Fx fx, double d) {
        fx.life = d;
        this.fx.add(fx);
        fx.up(0.0, 0.0);
    }

    private void fxStep(double d) {
        ArrayList<GothicStage.Fx> arrayList = new ArrayList<>(this.fx);
        ArrayList<GothicStage.Fx> arrayList1 = new ArrayList<>();
        this.fx.clear();

        for (GothicStage.Fx fxx : (Iterable<GothicStage.Fx>) arrayList) {
            fxx.age += d;
            double e = fxx.age / fxx.life;
            if (e >= 1.0) {
                fxx.end();
            } else {
                fxx.up(e, d);
                arrayList1.add(fxx);
            }
        }

        arrayList1.addAll(this.fx);
        this.fx.clear();
        this.fx.addAll(arrayList1);
        this.flashPower = this.flashPower * Math.exp(-d * 34.0);
        this.pstep(d);
    }

    private double[] weaponM() {
        return this.pose.matrixD(this.anim.node("weapon"));
    }

    private static double[][] spotTable(GothicStage.Weapon weapon) {
        return switch (weapon) {
            case AK47 ->
                    new double[][] {
                        {0.0, 0.03, -0.505},
                        {0.03, 0.05, -0.03},
                        {0.05, 0.06, -0.54},
                        {0.0, 0.03, -0.4}
                    };
            case PISTOL ->
                    new double[][] {
                        {0.0, 0.05, -0.25},
                        {0.02, 0.07, -0.06},
                        {0.0, 0.04, -0.25},
                        {0.0, 0.03, -0.1}
                    };
            case DAGGER ->
                    new double[][] {
                        {0.0, 0.017, -0.342},
                        {0.0, 0.0, 0.0},
                        {0.0, 0.017, -0.342},
                        {0.0, 0.0, -0.1}
                    };
            case BOW ->
                    new double[][] {
                        {0.0, 0.065, -0.065},
                        {0.0, 0.065, -0.065},
                        {0.0, 0.6, 0.05},
                        {0.0, 0.3, -0.08}
                    };
            case SNIPER ->
                    new double[][] {
                        {0.0, 0.03, -0.862},
                        {0.03, 0.062, -0.02},
                        {0.0, 0.03, -0.93},
                        {0.0, 0.03, -0.7}
                    };
        };
    }

    private double[] spot(String string) {
        double[][] d = spotTable(this.weapon);

        int i =
                switch (string) {
                    case "muzzle" ->
                            this.weapon != GothicStage.Weapon.AK47
                                            && this.weapon != GothicStage.Weapon.PISTOL
                                            && this.weapon != GothicStage.Weapon.SNIPER
                                    ? -1
                                    : 0;
                    case "eject" ->
                            this.weapon != GothicStage.Weapon.AK47
                                            && this.weapon != GothicStage.Weapon.PISTOL
                                            && this.weapon != GothicStage.Weapon.SNIPER
                                    ? -1
                                    : 1;
                    case "tip" ->
                            this.weapon == GothicStage.Weapon.DAGGER ? 0 : -1;
                    case "grip" ->
                            this.weapon == GothicStage.Weapon.DAGGER ? 1 : -1;
                    case "gate" ->
                            this.weapon == GothicStage.Weapon.BOW ? 0 : -1;
                    default -> -1;
                };
        if (i >= 0) {
            return mulP(this.weaponM(), d[i]);
        }

        int j = this.anim.node(string);
        double[] e = j >= 0 ? this.pose.matrixD(j) : this.weaponM();
        return new double[] {e[12], e[13], e[14]};
    }

    private void fire(GothicAnimation.Event event) {
        if (!this.ghost) {
            this.onEvent.accept(event);
            if (event.type.equals("sound")) {
                float f = event.pitch * (this.slow ? Math.max(0.35F, this.slowMotion) : 1.0F);
                float g = event.volume * 0.75F;
                if (event.id.equals("charge_loop")) {
                    this.loop(event.id, event.volume, event.pitch);
                } else {
                    this.audio.play(event.id, g, f);
                }
            } else if (!event.type.equals("tracer")) {
                boolean bl =
                        event.id.equals("ak")
                                || event.id.equals("pistol")
                                || event.id.equals("sniper");
                double[] d =
                        this.spot(
                                bl
                                        ? (event.type.equals("casing") ? "eject" : "muzzle")
                                        : event.id);
                double[] e = rot(this.weaponM());
                switch (event.type) {
                    case "muzzle":
                        if (event.id.equals("sniper")) {
                            this.blast(d, e);
                        } else {
                            this.muzzle(d, e, event.id.equals("ak") ? 1.0 : 1.12);
                        }
                        break;
                    case "smoke":
                        for (int i = 0; i < 5; i++) {
                            this.smoke(d, i * 0.05);
                        }
                        break;
                    case "casing":
                        this.casing(d, e);
                        break;
                    case "spark":
                        this.sparks(d, 5, 0.5, null);
                        break;
                    case "sparkburst":
                        this.sparks(d, 34, 1.5, null);
                        this.flashPos = d;
                        this.flashPower = 0.5;
                        this.shake = Math.max(this.shake, 0.7);
                        break;
                    case "embers":
                        this.embers(d, 46);
                        break;
                    case "shock":
                        this.ring(d, 0.34, 0.32);
                        break;
                    case "bling":
                        this.ring(d, 0.62, 0.42);
                        this.sparks(d, 60, 2.2, null);
                        this.flashPos = d;
                        this.flashPower = 1.1;
                        this.shake = 0.8;
                        break;
                    case "arrowfly":
                        this.arrowTrail();

                    default:
                        break;
                }
            }
        }
    }

    private void quad(
            int i,
            boolean bl,
            double[] d,
            double e,
            double f,
            int j,
            int k,
            int l,
            double g,
            double h) {
        GothicStage.Quad quad = new GothicStage.Quad();
        quad.tex = i;
        quad.additive = bl;
        double[][] m =
                new double[][] {
                    {-e / 2.0, -f / 2.0, 0.0},
                    {e / 2.0, -f / 2.0, 0.0},
                    {e / 2.0, f / 2.0, 0.0},
                    {-e / 2.0, f / 2.0, 0.0}
                };

        for (int n = 0; n < 4; n++) {
            double[] o = mulP(d, m[n]);
            System.arraycopy(o, 0, quad.p, n * 3, 3);
        }

        quad.u0 = (double) (j % k) / k;
        quad.v0 = (double) (j / k) / l;
        quad.u1 = quad.u0 + 1.0 / k;
        quad.v1 = quad.v0 + 1.0 / l;
        quad.r = quad.g = quad.b = g;
        quad.a = h;
        this.quads.add(quad);
    }

    private void muzzle(final double[] d, final double[] e, final double f) {
        final int i = (int) Math.floor(this.rnd(4.0, 0.0));
        final double g = this.rnd(6.28, 0.0);
        final double h = 0.42 * f * this.rnd(1.15, 0.85);
        final double[] j = new double[3];

        for (int k = 0; k < 3; k++) {
            j[k] = k * Math.PI / 3.0 + this.rnd(0.5, 0.0);
        }

        final int l = (int) Math.floor(this.rnd(2.0, 0.0));
        this.add(
                new GothicStage.Fx() {
                    double a;

                    @Override
                    void up(double m, double n) {
                        this.a = m;
                    }

                    @Override
                    void emit() {
                        int m = this.a < 0.45 ? 0 : 1;
                        double n = 1.0 + this.a * 0.35;
                        double[] o =
                                GothicStage.mul(
                                        GothicStage.mul(GothicStage.trans(d), e),
                                        GothicStage.scale(n, n, 1.0 + this.a * 0.5));
                        GothicStage.this.quad(
                                0,
                                true,
                                GothicStage.mul(
                                        o,
                                        GothicStage.mul(
                                                GothicStage.trans(new double[] {0.0, 0.0, -0.05}),
                                                GothicStage.euler(0.0, 0.0, g))),
                                0.36 * f,
                                0.36 * f,
                                m * 4 + i,
                                4,
                                2,
                                2.2 * (1.0 - this.a * 0.7),
                                1.0);

                        for (double p : j) {
                            GothicStage.this.quad(
                                    1,
                                    true,
                                    GothicStage.mul(
                                            o,
                                            GothicStage.mul(
                                                    GothicStage.euler(0.0, 0.0, p),
                                                    GothicStage.mul(
                                                            GothicStage.trans(
                                                                    new double[] {
                                                                        0.0, 0.0, -h / 2.0 + 0.01
                                                                    }),
                                                            GothicStage.euler(
                                                                    0.0, Math.PI / 2, 0.0)))),
                                    h,
                                    0.2 * f,
                                    m * 2 + l,
                                    2,
                                    2,
                                    1.9 * (1.0 - this.a * 0.75),
                                    1.0);
                        }
                    }
                },
                0.062);
        this.flashPos = new double[] {d[0], d[1] + 0.05, d[2] + 0.1};
        this.flashPower = 1.5;
        this.shake = Math.max(this.shake, 1.1 * f);
        this.smoke(d, 0.0);
        this.sparks(d, 9, 2.6, mulD(e, new double[] {0.0, 0.0, -1.0}));
    }

    private void smoke(double[] d, final double e) {
        final double[] f =
                new double[] {this.rnd(0.05, -0.05), this.rnd(0.14, 0.06), this.rnd(-0.05, -0.22)};
        final double[] g = (double[]) d.clone();
        final double h = this.rnd(6.28, 0.0);
        final double i = this.rnd(0.2, 0.12);
        this.add(
                new GothicStage.Fx() {
                    double u;
                    double[] c;

                    @Override
                    void up(double j, double k) {
                        this.u = GothicStage.clamp((j * (0.9 + e) - e) / 0.9);

                        for (int l = 0; l < 3; l++) {
                            g[l] = g[l] + f[l] * k;
                        }

                        this.c = GothicStage.this.camRot;
                    }

                    @Override
                    void emit() {
                        if (!(this.u <= 0.0)) {
                            double j = i * (1.0 + 2.2 * this.u);
                            GothicStage.this.quad(
                                    2,
                                    false,
                                    GothicStage.mul(
                                            GothicStage.mul(GothicStage.trans(g), this.c),
                                            GothicStage.mul(
                                                    GothicStage.euler(0.0, 0.0, h + this.u * 0.7),
                                                    GothicStage.scale(j, j, j))),
                                    1.0,
                                    1.0,
                                    Math.min(7, (int) Math.floor(this.u * 8.0)),
                                    4,
                                    2,
                                    3.0,
                                    0.5);
                        }
                    }
                },
                0.9 + e);
    }

    private void ring(final double[] d, final double e, double f) {
        this.add(
                new GothicStage.Fx() {
                    double a;
                    double[] c;

                    @Override
                    void up(double g, double h) {
                        this.a = g;
                        this.c = GothicStage.this.camRot;
                    }

                    @Override
                    void emit() {
                        GothicStage.this.quad(
                                3,
                                true,
                                GothicStage.mul(GothicStage.trans(d), this.c),
                                e,
                                e,
                                Math.min(7, (int) Math.floor(this.a * 8.0)),
                                4,
                                2,
                                1.5,
                                1.0);
                    }
                },
                f);
    }

    private void casing(double[] d, double[] e) {
        if (this.anim.node("casing") >= 0) {
            final double[] f =
                    mulD(
                            e,
                            new double[] {
                                this.rnd(1.5, 1.0), this.rnd(1.35, 0.95), this.rnd(0.45, 0.05)
                            });
            final double[] g =
                    new double[] {
                        this.rnd(26.0, -26.0), this.rnd(22.0, -22.0), this.rnd(26.0, -26.0)
                    };
            final double[] h = (double[]) d.clone();
            final double[] i = toEuler(e);
            this.add(
                    new GothicStage.Fx() {
                        @Override
                        void up(double l, double j) {
                            f[1] = f[1] - 6.5 * j;

                            for (int k = 0; k < 3; k++) {
                                h[k] = h[k] + f[k] * j;
                                i[k] = i[k] + g[k] * j;
                            }
                        }

                        @Override
                        void emit() {
                            GothicStage.this.casings.add(
                                    GothicStage.mul(
                                            GothicStage.trans(h),
                                            GothicStage.euler(i[0], i[1], i[2])));
                        }
                    },
                    0.7);
        }
    }

    private void arrowTrail() {
        final int i = this.anim.node("arrow");
        this.add(
                new GothicStage.Fx() {
                    double a;

                    @Override
                    void up(double d, double e) {
                        this.a = d;
                    }

                    @Override
                    void emit() {
                        if (!(this.a > 0.93)) {
                            double[] d = GothicStage.this.pose.matrixD(i);

                            for (double e : new double[] {0.0, Math.PI / 2}) {
                                GothicStage.this.quad(
                                        4,
                                        true,
                                        GothicStage.mul(
                                                d,
                                                GothicStage.mul(
                                                        GothicStage.euler(0.0, 0.0, e),
                                                        GothicStage.mul(
                                                                GothicStage.trans(
                                                                        new double[] {
                                                                            0.0, 0.0, 0.44
                                                                        }),
                                                                GothicStage.euler(
                                                                        0.0, -Math.PI / 2, 0.0)))),
                                        0.9,
                                        0.075,
                                        0,
                                        1,
                                        1,
                                        2.2,
                                        1.0 - this.a * 0.4);
                            }
                        }
                    }
                },
                0.32);
    }

    private void pinit() {
        this.pp = new float[2700];
        this.pv = new float[2700];
        this.pc = new float[2700];
        this.ps = new float[900];
        this.pl = new float[900];
        this.pm = new float[900];
        this.pz = new float[900];
        this.pk = new boolean[900];
    }

    private void spawn(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            boolean bl) {
        if (this.pp == null) {
            this.pinit();
        }

        int l = this.pi = (this.pi + 1) % 900;
        int m = l * 3;
        this.pp[m] = (float) d;
        this.pp[m + 1] = (float) e;
        this.pp[m + 2] = (float) f;
        this.pv[m] = (float) g;
        this.pv[m + 1] = (float) h;
        this.pv[m + 2] = (float) i;
        this.pl[l] = this.pm[l] = (float) j;
        this.ps[l] = this.pz[l] = (float) k;
        this.pk[l] = bl;
    }

    private void pstep(double d) {
        if (this.pp == null) {
            this.pinit();
        }

        for (int i = 0; i < 900; i++) {
            if (this.pl[i] <= 0.0F) {
                this.ps[i] = 0.0F;
            } else {
                this.pl[i] = (float) (this.pl[i] - d);
                double e = clamp(this.pl[i] / this.pm[i]);
                double f = Math.exp(-d * (this.pk[i] ? 2.2 : 3.2));
                double g = e * e;
                int j = i * 3;
                this.pv[j] = (float) (this.pv[j] * f);
                this.pv[j + 1] = (float) (this.pv[j + 1] * f + (this.pk[i] ? 0.55 : -2.4) * d);
                this.pv[j + 2] = (float) (this.pv[j + 2] * f);

                for (int k = 0; k < 3; k++) {
                    this.pp[j + k] = (float) (this.pp[j + k] + this.pv[j + k] * d);
                }

                this.ps[i] = (float) (this.pz[i] * (0.35 + 0.65 * e));
                this.pc[j] = (float) (1.2 * e + 0.25);
                this.pc[j + 1] = (float) (0.9 * g);
                this.pc[j + 2] = (float) (0.55 * g * e);
            }
        }
    }

    private void sparks(double[] d, int i, double e, double[] f) {
        for (int j = 0; j < i; j++) {
            double g = this.rnd(1.0, -1.0);
            double h = this.rnd(1.0, -1.0);
            double k = this.rnd(1.0, -1.0);
            double l = Math.sqrt(g * g + h * h + k * k);
            if (l == 0.0) {
                l = 1.0;
            }

            double m = this.rnd(e, 0.15 * e) / l;
            g *= m;
            h *= m;
            k *= m;
            if (f != null) {
                double n = this.rnd(e, e * 0.4);
                g = g * 0.4 + f[0] * n;
                h = h * 0.4 + f[1] * n;
                k = k * 0.4 + f[2] * n;
            }

            double o = this.rnd(0.42, 0.14);
            this.spawn(d[0], d[1], d[2], g, h, k, o, this.rnd(0.011, 0.004), false);
        }
    }

    private void embers(double[] d, int i) {
        for (int j = 0; j < i; j++) {
            double e = this.rnd(6.28, 0.0);
            double f = this.rnd(0.16, 0.05);
            double g = Math.cos(e) * f;
            double h = this.rnd(0.1, -0.14);
            double k = Math.sin(e) * f;
            double l = this.rnd(0.5, 0.05);
            double m = this.rnd(0.75, 0.3);
            this.spawn(
                    d[0] + g,
                    d[1] + h,
                    d[2] + k,
                    -g * 3.0 + Math.sin(e) * 0.5,
                    l,
                    -k * 3.0 - Math.cos(e) * 0.5,
                    m,
                    this.rnd(0.013, 0.005),
                    true);
        }
    }

    private void orbitEmbers(double d) {
        if (this.lastW != this.weapon) {
            this.last.clear();
            this.lastW = this.weapon;
        }

        if ((this.clip.name.contains("ritual") || this.clip.name.contains("equip"))
                && !(d <= 0.0)) {
            double[] e = this.weaponM();
            int i = this.anim.node("weapon");

            for (int j = 0; j < this.anim.nodes.length; j++) {
                if (this.anim.parent[j] == i
                        && !this.anim.nodes[j].equals("casing")
                        && !this.anim.nodes[j].contains("string")) {
                    double[] f = this.pose.matrixD(j);
                    double[] g = new double[] {f[12] - e[12], f[13] - e[13], f[14] - e[14]};
                    double[] h = (double[]) this.last.get(j);
                    if (h != null) {
                        double k = (g[0] - h[0]) / d;
                        double l = (g[1] - h[1]) / d;
                        double m = (g[2] - h[2]) / d;
                        double n = Math.sqrt(k * k + l * l + m * m);
                        if (n > 0.9 && n < 30.0) {
                            double o = Math.min(2.0, n * d * 9.0);

                            for (int p = this.rng.getAsDouble() < o % 1.0 ? -1 : 0;
                                    p < Math.floor(o);
                                    p++) {
                                double q = this.rng.getAsDouble();
                                double r = this.rnd(0.1, -0.1);
                                double s = this.rnd(0.1, -0.1);
                                double tx = this.rnd(0.1, -0.1);
                                double u = this.rnd(0.34, 0.14);
                                this.spawn(
                                        e[12] + h[0] + (g[0] - h[0]) * q,
                                        e[13] + h[1] + (g[1] - h[1]) * q,
                                        e[14] + h[2] + (g[2] - h[2]) * q,
                                        k * 0.1 + r,
                                        l * 0.1 + s,
                                        m * 0.1 + tx,
                                        u,
                                        this.rnd(0.01, 0.004),
                                        true);
                            }
                        }
                    }

                    this.last.put(j, g);
                }
            }
        } else {
            this.last.clear();
        }
    }

    private void ribbon(double d) {
        GothicStage.Rib rib = new GothicStage.Rib();
        double[][] e = spotTable(this.weapon);
        double[] f = this.weaponM();
        rib.A = mulP(f, e[2]);
        rib.B = mulP(f, e[3]);
        rib.a = this.curve("trail", 0.0);
        this.rp.add(0, rib);

        for (GothicStage.Rib rib1 : (Iterable<GothicStage.Rib>) this.rp) {
            rib1.t += d;
        }

        while (this.rp.size() > 26
                || !this.rp.isEmpty()
                        && ((GothicStage.Rib) this.rp.get(this.rp.size() - 1)).t > 0.2) {
            this.rp.remove(this.rp.size() - 1);
        }

        this.ribbonTime += d;
    }

    public double worldFov(double d) {
        double e = Math.tan(Math.toRadians(d) / 2.0);
        double f = Math.tan(Math.toRadians(62.0) / 2.0) / this.magnification;
        double g = Math.pow(clamp(this.aimS), 0.8);
        this.tw =
                Math.exp(Math.log(e) * (1.0 - g) + Math.log(f) * g)
                        * (1.0 + 0.1 * this.punch * (this.aimS > 0.5 ? 1.0 : 0.35));
        return Math.toDegrees(2.0 * Math.atan(this.tw));
    }

    public double aimSensitivity() {
        double d = 1.0 / this.magnification;
        return Math.exp(Math.log(d) * Math.pow(clamp(this.aimS), 0.8));
    }

    public double recoilPitch() {
        return this.kickP * (0.055 * (1.0 - this.aimS) + 0.03 * this.aimS);
    }

    public double swayYaw() {
        return this.aimS * 0.0016 * Math.sin(this.clock * 0.9);
    }

    public double swayPitch() {
        return this.aimS * 0.0016 * 0.8 * Math.sin(this.clock * 1.7 + 0.6);
    }

    double tanWorld() {
        return this.tw;
    }

    private void scopeStep(double d) {
        double e = this.weapon == GothicStage.Weapon.SNIPER ? this.curve("aim", 0.0) : 0.0;
        this.aimS = this.aimS + (e - this.aimS) * (1.0 - Math.exp(-d * 24.0));
        if (this.aimS < 0.001) {
            this.aimS = 0.0;
        }

        this.punch = this.punch * Math.exp(-d * 9.0);
        this.kickP = this.kickP * Math.exp(-d * 5.5);
        if (this.ripple[3] > 0.0) {
            this.ripple[2] = this.ripple[2] + d * 2.3;
            this.ripple[3] = Math.max(0.0, this.ripple[3] - d * 3.4);
        }

        this.worldLightPower = this.worldLightPower * Math.exp(-d * 17.0);
        this.hitLightPower = this.hitLightPower * Math.exp(-d * 7.0);
        this.wstep(d);
    }

    double[] toHands(double[] d) {
        double[] e = this.worldCam;
        double f = d[0] - e[12];
        double g = d[1] - e[13];
        double h = d[2] - e[14];
        double i = e[0] * f + e[1] * g + e[2] * h;
        double j = e[4] * f + e[5] * g + e[6] * h;
        double k = e[8] * f + e[9] * g + e[10] * h;
        double l = Math.tan(Math.toRadians(this.fov) / 2.0);
        double m = l / this.tw;
        return mulD(
                this.camRot,
                new double[] {
                    i * m * this.stretch, j * m + 2.0 * this.lift * (1.0 - this.aimS) * k * l, k
                });
    }

    double[] toWorld(double[] d) {
        double[] e = this.camRot;
        double f = e[0] * d[0] + e[1] * d[1] + e[2] * d[2];
        double g = e[4] * d[0] + e[5] * d[1] + e[6] * d[2];
        double h = e[8] * d[0] + e[9] * d[1] + e[10] * d[2];
        double i = Math.tan(Math.toRadians(this.fov) / 2.0);
        double j = this.tw / i;
        return mulP(
                this.worldCam,
                new double[] {
                    f * j / this.stretch, (g - 2.0 * this.lift * (1.0 - this.aimS) * h * i) * j, h
                });
    }

    private void wquad(
            int i,
            boolean bl,
            double[] d,
            double e,
            double f,
            int j,
            int k,
            int l,
            double g,
            double h,
            double m,
            double n) {
        this.quad(i, bl, d, e, f, j, k, l, 1.0, n);
        GothicStage.Quad quad = (GothicStage.Quad) this.quads.get(this.quads.size() - 1);
        quad.r = g;
        quad.g = h;
        quad.b = m;
        quad.world = true;

        for (int o = 0; o < 4; o++) {
            double[] p =
                    this.toHands(
                            new double[] {quad.p[o * 3], quad.p[o * 3 + 1], quad.p[o * 3 + 2]});
            System.arraycopy(p, 0, quad.p, o * 3, 3);
        }
    }

    private void later(double d, Runnable runnable) {
        this.fx.add(this.laterFx(d + 0.001, runnable));
    }

    private GothicStage.Fx laterFx(double d, final Runnable runnable) {
        GothicStage.Fx fxx =
                new GothicStage.Fx() {
                    @Override
                    void up(double e, double f) {}

                    @Override
                    void emit() {}

                    @Override
                    void end() {
                        runnable.run();
                    }
                };
        fxx.life = d;
        return fxx;
    }

    private double eps() {
        return this.rng.getAsDouble();
    }

    static double[] faceZ(double[] d) {
        double e = -d[1];
        double f = d[0];
        double g = 1.0 + d[2];
        if (g < 1.0E-6) {
            e = 0.0;
            f = 1.0;
            g = 0.0;
        }

        double h = Math.sqrt(e * e + f * f + g * g);
        e /= h;
        f /= h;
        g /= h;
        return new double[] {
            1.0 - 2.0 * f * f,
            2.0 * e * f,
            -2.0 * f * g,
            0.0,
            2.0 * e * f,
            1.0 - 2.0 * e * e,
            2.0 * e * g,
            0.0,
            2.0 * f * g,
            -2.0 * e * g,
            1.0 - 2.0 * (e * e + f * f),
            0.0,
            0.0,
            0.0,
            0.0,
            1.0
        };
    }

    private void shoot() {
        GothicStage.Hit hit = (GothicStage.Hit) this.onShot.get();
        double[] d = new double[] {this.worldCam[12], this.worldCam[13], this.worldCam[14]};
        double[] e = new double[] {-this.worldCam[8], -this.worldCam[9], -this.worldCam[10]};
        double[] f =
                hit != null
                        ? hit.pos
                        : new double[] {d[0] + e[0] * 60.0, d[1] + e[1] * 60.0, d[2] + e[2] * 60.0};
        double[] g =
                this.toWorld(
                        this.aimS > 0.5
                                ? mulD(this.camRot, new double[] {0.0, -0.3, -1.2})
                                : this.spot("muzzle"));
        this.tracer(g, f);
        double h = dist(d, f);
        if (hit != null) {
            double[] i = hit.normal;
            boolean bl = hit.target;
            this.later(h / 260.0, () -> this.impact(f, i, bl));
            this.later(
                    0.02 + h / 343.0,
                    () ->
                            this.audio.play(
                                    bl ? "lantern_break" : "stone_hit",
                                    (float) (bl ? 0.95 : 0.6) * 0.75F,
                                    (float) this.rnd(1.06, 0.95) * this.slowPitch()));
        }

        this.audio.play("tracer_whiz", 0.41250002F, (float) this.rnd(1.08, 0.94) * this.slowPitch());
    }

    public void remoteShot(double[] d, double[] e, GothicStage.Hit hit) {
        this.tracer(d, e);
        if (hit != null) {
            this.later(
                    dist(d, hit.pos) / 260.0, () -> this.impact(hit.pos, hit.normal, hit.target));
        }
    }

    private static double dist(double[] d, double[] e) {
        return Math.sqrt(
                (d[0] - e[0]) * (d[0] - e[0])
                        + (d[1] - e[1]) * (d[1] - e[1])
                        + (d[2] - e[2]) * (d[2] - e[2]));
    }

    private void strip(
            final double[] d,
            final double[] e,
            final double f,
            final int i,
            final double g,
            double h,
            final double j) {
        this.add(
                new GothicStage.Fx() {
                    double a;

                    @Override
                    void up(double k, double l) {
                        this.a = k;
                    }

                    @Override
                    void emit() {
                        byte b = 28;
                        ArrayList<double[]> arrayList = new ArrayList<>();
                        double[] k =
                                new double[] {
                                    GothicStage.this.worldCam[12],
                                    GothicStage.this.worldCam[13],
                                    GothicStage.this.worldCam[14]
                                };
                        double l = i == 1 ? Math.min(1.0, 0.45 + this.a * 1.1) : 1.0;

                        for (int m = 0; m <= b; m++) {
                            double n = Math.pow((double) m / b, 1.8) * f;
                            double[] o =
                                    new double[] {
                                        d[0] + e[0] * n,
                                        d[1] + e[1] * n + (i == 1 ? 0.1 * this.a * this.a : 0.0),
                                        d[2] + e[2] * n
                                    };
                            double[] p = new double[] {k[0] - o[0], k[1] - o[1], k[2] - o[2]};
                            double[] q =
                                    new double[] {
                                        p[1] * e[2] - p[2] * e[1],
                                        p[2] * e[0] - p[0] * e[2],
                                        p[0] * e[1] - p[1] * e[0]
                                    };
                            double r = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]);
                            double s = GothicStage.dist(o, k);
                            double t =
                                    Math.min(
                                            j * l,
                                            (i == 1 ? 0.135 : 0.0085)
                                                            * s
                                                            * (i == 1
                                                                    ? 1.0
                                                                    : Math.sqrt(
                                                                                    GothicStage.this
                                                                                                    .tw
                                                                                            / 0.6)
                                                                            * 1.2)
                                                    + 0.0015);
                            if (r == 0.0) {
                                r = 1.0;
                            }

                            double u = Math.max(0.0, this.a * this.life - n / 260.0) / this.life;
                            double v = this.a * this.life < n / 260.0 ? 0.0 : 1.0;

                            for (int c = 1; c >= -1; c -= 2) {
                                double[] w =
                                        GothicStage.this.toHands(
                                                new double[] {
                                                    o[0] + q[0] / r * t * c,
                                                    o[1] + q[1] / r * t * c,
                                                    o[2] + q[2] / r * t * c
                                                });
                                arrayList.add(
                                        new double[] {
                                            w[0], w[1], w[2], n, c > 0 ? 1.0 : 0.0, i, g, v, u
                                        });
                            }
                        }

                        GothicStage.this.tracers.add(arrayList);
                    }
                },
                h);
    }

    private void tracer(double[] d, double[] e) {
        double f = dist(d, e);
        double g = this.eps();
        if (!(f < 0.01)) {
            this.busyUntil = this.clock + 4.0;
            double[] h = new double[] {(e[0] - d[0]) / f, (e[1] - d[1]) / f, (e[2] - d[2]) / f};
            double[] i = faceZ(h);
            this.strip(d, h, f, 0, g, 0.42, 0.06);
            this.strip(d, h, f, 1, g, 1.9, 0.32);

            for (int j = 0; j < 6; j++) {
                double k = 1.6 + j * j * 0.55 + j * 1.1;
                if (k > f - 0.4) {
                    break;
                }

                int l = j;
                this.later(
                        k / 260.0 + 0.002,
                        () -> {
                            double bb = this.rnd(Math.PI * 2, 0.0);
                            final double bc = 0.1 + 0.02 * l;
                            final double[] bd =
                                    mul(
                                            trans(
                                                    new double[] {
                                                        d[0] + h[0] * k,
                                                        d[1] + h[1] * k,
                                                        d[2] + h[2] * k
                                                    }),
                                            mul(i, euler(0.0, 0.0, bb)));
                            this.add(
                                    new GothicStage.Fx() {
                                        double a;

                                        @Override
                                        void up(double be, double bf) {
                                            this.a = be;
                                        }

                                        @Override
                                        void emit() {
                                            double be =
                                                    (bc
                                                                    + 0.55
                                                                            * (1.0
                                                                                    - Math.pow(
                                                                                            1.0
                                                                                                    - this
                                                                                                            .a,
                                                                                            2.6)))
                                                            * 1.15;
                                            double bf =
                                                    1.5
                                                            * Math.pow(1.0 - this.a, 1.7)
                                                            * (1.0 - 0.72 * GothicStage.this.aimS);
                                            GothicStage.this.wquad(
                                                    7, true, bd, be, be, 0, 1, 1, bf, bf, bf, 1.0);
                                        }
                                    },
                                    0.55 + 0.05 * l);
                        });
            }

            for (int tx = 0; tx < 70; tx++) {
                double u = Math.pow(this.eps(), 1.3) * f;
                double v = this.rnd(Math.PI * 2, 0.0);
                double[] m = mulD(i, new double[] {Math.cos(v), Math.sin(v), 0.0});
                double n = 0.03 + 0.02 * this.eps() * Math.min(4.0, u);
                double[] o =
                        new double[] {
                            d[0] + h[0] * u + m[0] * n,
                            d[1] + h[1] * u + m[1] * n,
                            d[2] + h[2] * u + m[2] * n
                        };
                double p = this.rnd(0.38, 0.05);
                double q = this.rnd(1.2, 0.1);
                double r = this.rnd(1.5, 0.35);
                double s = this.rnd(0.02, 0.007);
                this.wspawn(
                        o,
                        m[0] * p + h[0] * q,
                        m[1] * p + h[1] * q,
                        m[2] * p + h[2] * q,
                        r,
                        s,
                        true);
            }
        }
    }

    private void burst(
            double[] d,
            double[] e,
            final int i,
            final double f,
            double g,
            final double h,
            final int j,
            final boolean bl,
            final boolean bl1) {
        final double k = this.rnd(Math.PI * 2, 0.0);
        final double[] l =
                new double[] {d[0] + e[0] * 0.06, d[1] + e[1] * 0.06, d[2] + e[2] * 0.06};
        this.add(
                new GothicStage.Fx() {
                    double a;

                    @Override
                    void up(double m, double n) {
                        this.a = m;
                    }

                    @Override
                    void emit() {
                        double m = f * (0.6 + 0.6 * Math.sqrt(this.a));
                        double n =
                                h
                                        * (1.0 - this.a * this.a)
                                        * (bl1 ? 1.0 - 0.78 * GothicStage.this.aimS : 1.0);
                        int o =
                                bl
                                        ? Math.min(7, (int) Math.floor(this.a * 8.0))
                                        : (this.a < 0.45 ? 0 : 4) + j;
                        GothicStage.this.wquad(
                                i,
                                true,
                                GothicStage.mul(
                                        GothicStage.mul(
                                                GothicStage.trans(l),
                                                GothicStage.rot(GothicStage.this.worldCam)),
                                        GothicStage.euler(0.0, 0.0, k)),
                                m,
                                m,
                                o,
                                4,
                                2,
                                n,
                                n,
                                n,
                                1.0);
                    }
                },
                g);
    }

    private void impact(double[] d, double[] e, boolean bl) {
        for (int i = 0; i < (bl ? 130 : 80); i++) {
            double f = this.rnd(1.0, -1.0);
            double h = this.rnd(1.0, -1.0);
            double k = this.rnd(1.0, -1.0);
            double m = Math.sqrt(f * f + h * h + k * k);
            if (m == 0.0) {
                m = 1.0;
            }

            f /= m;
            h /= m;
            k /= m;
            double o = f * e[0] + h * e[1] + k * e[2];
            if (o < 0.0) {
                f -= 2.0 * o * e[0];
                h -= 2.0 * o * e[1];
                k -= 2.0 * o * e[2];
            }

            double p = this.rnd(bl ? 5.2 : 4.2, 0.5);
            double q = this.rnd(2.4, 0.0);
            double r = this.rnd(0.95, 0.2);
            double s = this.rnd(0.052, 0.014);
            this.wspawn(
                    d,
                    f * p + e[0] * q,
                    h * p + e[1] * q,
                    k * p + e[2] * q,
                    r,
                    s,
                    this.eps() < 0.3);
        }

        this.hitLight = new double[] {d[0] + e[0] * 0.35, d[1] + e[1] * 0.35, d[2] + e[2] * 0.35};
        this.hitLightPower = bl ? 34.0 * (1.0 - 0.7 * this.aimS) : 22.0;
        int tx = (int) Math.floor(this.rnd(4.0, 0.0));
        this.burst(d, e, 0, bl ? 2.0 : 1.5, 0.11, 2.6, tx, false, bl);
        this.burst(d, e, 3, bl ? 2.6 : 1.7, 0.46, 1.7, 0, true, bl);
        if (!bl) {
            final double[] u =
                    mul(
                            trans(
                                    new double[] {
                                        d[0] + e[0] * 0.012,
                                        d[1] + e[1] * 0.012,
                                        d[2] + e[2] * 0.012
                                    }),
                            mul(faceZ(e), euler(0.0, 0.0, this.rnd(Math.PI * 2, 0.0))));
            this.add(
                    new GothicStage.Fx() {
                        double a;

                        @Override
                        void up(double x, double y) {
                            this.a = x;
                        }

                        @Override
                        void emit() {
                            double x = Math.pow(1.0 - this.a, 2.0);
                            GothicStage.this.wquad(
                                    8,
                                    true,
                                    u,
                                    0.85,
                                    0.85,
                                    0,
                                    1,
                                    1,
                                    2.0 * x,
                                    1.7 * x * x,
                                    1.3 * x * x * x,
                                    1.0);
                        }
                    },
                    3.4);
        }

        for (int v = 0; v < 7; v++) {
            double g = this.rnd(0.7, 0.15);
            final double[] j =
                    new double[] {
                        e[0] * g + this.rnd(0.35, -0.35),
                        e[1] * g + this.rnd(0.55, 0.05),
                        e[2] * g + this.rnd(0.2, -0.2)
                    };
            final double[] w =
                    new double[] {d[0] + e[0] * 0.1, d[1] + e[1] * 0.1, d[2] + e[2] * 0.1};
            final double l = this.rnd(Math.PI * 2, 0.0);
            final double n = this.rnd(0.55, 0.3);
            this.add(
                    new GothicStage.Fx() {
                        double a;

                        @Override
                        void up(double x, double y) {
                            this.a = x;

                            for (int z = 0; z < 3; z++) {
                                w[z] = w[z] + j[z] * y;
                                j[z] = j[z] * Math.exp(-y * 2.2);
                            }
                        }

                        @Override
                        void emit() {
                            double x = n * (1.0 + 2.4 * this.a);
                            GothicStage.this.wquad(
                                    2,
                                    false,
                                    GothicStage.mul(
                                            GothicStage.mul(
                                                    GothicStage.trans(w),
                                                    GothicStage.rot(GothicStage.this.worldCam)),
                                            GothicStage.euler(0.0, 0.0, l + this.a)),
                                    x,
                                    x,
                                    Math.min(7, (int) Math.floor(this.a * 8.0)),
                                    4,
                                    2,
                                    3.0,
                                    3.0,
                                    3.0,
                                    0.45);
                        }
                    },
                    this.rnd(1.7, 1.0));
        }
    }

    private void blast(final double[] d, final double[] e) {
        this.shoot();
        final double f = this.aimS;
        final double g = 1.0 - 0.45 * f;
        final int i = (int) Math.floor(this.rnd(2.0, 0.0));
        final double h = this.rnd(0.16, -0.16);
        final double[] j = new double[4];

        for (int k = 0; k < 4; k++) {
            j[k] = this.rnd(0.52, 0.36) * g;
        }

        final int n = (int) Math.floor(this.rnd(2.0, 0.0));
        this.add(
                new GothicStage.Fx() {
                    double k;

                    @Override
                    void up(double o, double p) {
                        this.k = o;
                    }

                    void jet(
                            double[] o,
                            double p,
                            double q,
                            double r,
                            double s,
                            double t,
                            int u,
                            double v) {
                        double[] w =
                                GothicStage.mul(
                                        o,
                                        GothicStage.mul(
                                                GothicStage.trans(new double[] {0.0, 0.0, t}),
                                                GothicStage.mul(
                                                        GothicStage.euler(0.0, 0.0, r),
                                                        GothicStage.euler(s, 0.0, 0.0))));

                        for (int x = 0; x < 2; x++) {
                            GothicStage.this.quad(
                                    1,
                                    true,
                                    GothicStage.mul(
                                            w,
                                            GothicStage.mul(
                                                    GothicStage.euler(
                                                            0.0, 0.0, x * Math.PI / 2.0 + 0.4),
                                                    GothicStage.mul(
                                                            GothicStage.trans(
                                                                    new double[] {
                                                                        0.0, 0.0, -p / 2.0 + 0.01
                                                                    }),
                                                            GothicStage.euler(
                                                                    0.0, Math.PI / 2, 0.0)))),
                                    p,
                                    q,
                                    u,
                                    2,
                                    2,
                                    1.0,
                                    1.0);
                            GothicStage.this.tint(1.95 * v, 2.0 * v, 1.45 * v);
                        }
                    }

                    @Override
                    void emit() {
                        int o = this.k < 0.38 ? 0 : 1;
                        double p = 1.0 + this.k * 0.45;
                        double q = 1.0 - 0.45 * f;
                        double r = (1.0 - this.k * 0.75) * q;
                        double s = (1.0 - this.k * 0.8) * q;
                        double[] t =
                                GothicStage.mul(
                                        GothicStage.mul(GothicStage.trans(d), e),
                                        GothicStage.scale(p, p, 1.0 + this.k * 0.6));
                        GothicStage.this.quad(
                                6,
                                true,
                                GothicStage.mul(
                                        t,
                                        GothicStage.mul(
                                                GothicStage.trans(new double[] {0.0, 0.0, -0.06}),
                                                GothicStage.euler(0.0, 0.0, h))),
                                0.92 * g,
                                0.92 * g,
                                o * 2 + i,
                                2,
                                2,
                                1.0,
                                1.0);
                        GothicStage.this.tint(2.4 * r, 2.5 * r, 1.75 * r);
                        this.jet(t, 0.95 * g, 0.34, 0.0, 0.0, 0.0, o * 2 + n, s);

                        for (int u = 0; u < 4; u++) {
                            this.jet(
                                    t,
                                    j[u],
                                    0.2,
                                    u * Math.PI / 2.0 + (Math.PI / 4),
                                    1.05,
                                    0.06,
                                    o * 2 + n,
                                    s);
                        }
                    }
                },
                0.105);
        final double l = this.rnd(Math.PI * 2, 0.0);
        this.add(
                new GothicStage.Fx() {
                    double k;

                    @Override
                    void up(double o, double p) {
                        this.k = o;
                    }

                    @Override
                    void emit() {
                        double o = (0.12 + 0.62 * (1.0 - Math.pow(1.0 - this.k, 3.0))) * g;
                        GothicStage.this.quad(
                                7,
                                true,
                                GothicStage.mul(
                                        GothicStage.mul(GothicStage.trans(d), e),
                                        GothicStage.euler(0.0, 0.0, l)),
                                o,
                                o,
                                0,
                                1,
                                1,
                                2.2 * Math.pow(1.0 - this.k, 1.5) * (1.0 - 0.5 * f),
                                1.0);
                    }
                },
                0.38);
        this.flashPos = new double[] {d[0], d[1] + 0.07, d[2] + 0.22};
        this.flashPower = 3.4;
        this.shake = Math.max(this.shake, 2.4 - 1.0 * f);
        this.punch = 1.0;
        this.kickP = 1.0;
        this.worldLight = this.toWorld(new double[] {d[0] * 0.5, d[1] + 0.3, -2.2});
        this.worldLightPower = 46.0;
        this.ripplePoint = this.viewPoint(d[0], d[1], d[2]);
        this.ripple[2] = 0.02;
        this.ripple[3] = 1.0;
        this.sparks(d, 44, 4.6, mulD(e, new double[] {0.0, 0.0, -1.0}));

        for (int m = 0; m < 6; m++) {
            this.smoke(d, m * 0.03);
        }
    }

    private void tint(double d, double e, double f) {
        GothicStage.Quad quad = (GothicStage.Quad) this.quads.get(this.quads.size() - 1);
        quad.r = d;
        quad.g = e;
        quad.b = f;
    }

    private void reticle(double[] d) {
        this.quad(
                9,
                true,
                mul(d, trans(new double[] {LENS[0], LENS[1], LENS[2] + 2.0E-4})),
                0.054,
                0.054,
                0,
                1,
                1,
                0.35 + 1.5 * this.aimS,
                1.0);
        GothicStage.Quad quad = (GothicStage.Quad) this.quads.get(this.quads.size() - 1);
        quad.v0 = 1.0;
        quad.v1 = 0.0;
    }

    private void wspawn(double[] d, double e, double f, double g, double h, double i, boolean bl) {
        if (this.wp == null) {
            this.wp = new float[2700];
            this.wv = new float[2700];
            this.wc = new float[2700];
            this.ws = new float[900];
            this.wl = new float[900];
            this.wm = new float[900];
            this.wz = new float[900];
            this.wk = new boolean[900];
        }

        int j = this.wi = (this.wi + 1) % 900;
        int k = j * 3;

        for (int l = 0; l < 3; l++) {
            this.wp[k + l] = (float) d[l];
        }

        this.wv[k] = (float) e;
        this.wv[k + 1] = (float) f;
        this.wv[k + 2] = (float) g;
        this.wl[j] = this.wm[j] = (float) h;
        this.ws[j] = this.wz[j] = (float) i;
        this.wk[j] = bl;
    }

    private void wstep(double d) {
        if (this.wp != null) {
            for (int i = 0; i < 900; i++) {
                if (this.wl[i] <= 0.0F) {
                    this.ws[i] = 0.0F;
                } else {
                    this.wl[i] = (float) (this.wl[i] - d);
                    double e = clamp(this.wl[i] / this.wm[i]);
                    double f = Math.exp(-d * (this.wk[i] ? 1.7 : 2.0));
                    double g = e * e;
                    int j = i * 3;
                    this.wv[j] = (float) (this.wv[j] * f);
                    this.wv[j + 1] = (float) (this.wv[j + 1] * f + (this.wk[i] ? 0.35 : -5.0) * d);
                    this.wv[j + 2] = (float) (this.wv[j + 2] * f);

                    for (int k = 0; k < 3; k++) {
                        this.wp[j + k] = (float) (this.wp[j + k] + this.wv[j + k] * d);
                    }

                    if (this.wp[j + 1] < this.sparkFloor && this.wv[j + 1] < 0.0F) {
                        this.wp[j + 1] = (float) this.sparkFloor;
                        this.wv[j + 1] = this.wv[j + 1] * -0.35F;
                    }

                    this.ws[i] = (float) (this.wz[i] * (0.35 + 0.65 * e));
                    this.wc[j] = (float) (1.2 * e + 0.25);
                    this.wc[j + 1] = (float) (0.9 * g);
                    this.wc[j + 2] = (float) (0.55 * g * e);
                }
            }
        }
    }

    private void worldSparksOut() {
        if (this.wp != null) {
            double d = Math.tan(Math.toRadians(this.fov) / 2.0) / this.tw;

            for (int i = 0; i < 900; i++) {
                if (!(this.wl[i] <= 0.0F) && !(this.ws[i] <= 0.0F)) {
                    double[] e =
                            new double[] {this.wp[i * 3], this.wp[i * 3 + 1], this.wp[i * 3 + 2]};
                    double[] f = this.toHands(e);
                    double g =
                            (e[0] - this.worldCam[12]) * -this.worldCam[8]
                                    + (e[1] - this.worldCam[13]) * -this.worldCam[9]
                                    + (e[2] - this.worldCam[14]) * -this.worldCam[10];
                    if (!(g < 0.05)) {
                        double h =
                                Math.min(90.0 / this.screenH * 2.0 * this.tw * g, this.ws[i]) * d;
                        this.sparks.add(
                                new float[] {
                                    (float) f[0],
                                    (float) f[1],
                                    (float) f[2],
                                    (float) h,
                                    this.wc[i * 3],
                                    this.wc[i * 3 + 1],
                                    this.wc[i * 3 + 2],
                                    1.0F
                                });
                    }
                }
            }
        }
    }

    private double[] viewPoint(double d, double e, double f) {
        float[] g = this.viewMatrix();
        return new double[] {
            g[0] * d + g[4] * e + g[8] * f + g[12],
            g[1] * d + g[5] * e + g[9] * f + g[13],
            g[2] * d + g[6] * e + g[10] * f + g[14]
        };
    }

    static double clamp(double d) {
        return Math.min(1.0, Math.max(0.0, d));
    }

    static double[] mul(double[] d, double[] e) {
        double[] f = new double[16];

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                for (int k = 0; k < 4; k++) {
                    f[i * 4 + j] = f[i * 4 + j] + d[k * 4 + j] * e[i * 4 + k];
                }
            }
        }

        return f;
    }

    static double[] trans(double[] d) {
        return new double[] {
            1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, d[0], d[1], d[2], 1.0
        };
    }

    static double[] scale(double d, double e, double f) {
        return new double[] {
            d, 0.0, 0.0, 0.0, 0.0, e, 0.0, 0.0, 0.0, 0.0, f, 0.0, 0.0, 0.0, 0.0, 1.0
        };
    }

    static double[] euler(double d, double e, double f) {
        double g = Math.cos(d);
        double h = Math.sin(d);
        double i = Math.cos(e);
        double j = Math.sin(e);
        double k = Math.cos(f);
        double l = Math.sin(f);
        return new double[] {
            i * k,
            g * l + h * k * j,
            h * l - g * k * j,
            0.0,
            -i * l,
            g * k - h * l * j,
            h * k + g * l * j,
            0.0,
            j,
            -h * i,
            g * i,
            0.0,
            0.0,
            0.0,
            0.0,
            1.0
        };
    }

    static double[] toEuler(double[] d) {
        double e = Math.asin(Math.max(-1.0, Math.min(1.0, d[8])));
        return Math.abs(d[8]) < 0.9999999
                ? new double[] {Math.atan2(-d[9], d[10]), e, Math.atan2(-d[4], d[0])}
                : new double[] {Math.atan2(d[6], d[5]), e, 0.0};
    }

    static double[] mulP(double[] d, double[] e) {
        return new double[] {
            d[0] * e[0] + d[4] * e[1] + d[8] * e[2] + d[12],
            d[1] * e[0] + d[5] * e[1] + d[9] * e[2] + d[13],
            d[2] * e[0] + d[6] * e[1] + d[10] * e[2] + d[14]
        };
    }

    static double[] mulD(double[] d, double[] e) {
        return new double[] {
            d[0] * e[0] + d[4] * e[1] + d[8] * e[2],
            d[1] * e[0] + d[5] * e[1] + d[9] * e[2],
            d[2] * e[0] + d[6] * e[1] + d[10] * e[2]
        };
    }

    static double[] rot(double[] d) {
        double[] e = new double[16];
        e[15] = 1.0;

        for (int i = 0; i < 3; i++) {
            double f =
                    Math.sqrt(
                            d[i * 4] * d[i * 4]
                                    + d[i * 4 + 1] * d[i * 4 + 1]
                                    + d[i * 4 + 2] * d[i * 4 + 2]);

            for (int j = 0; j < 3; j++) {
                e[i * 4 + j] = d[i * 4 + j] / f;
            }
        }

        return e;
    }

    public interface Audio {
        void play(String string, float f, float g);

        void startLoop(String string, float f, float g);

        void stopLoop(String string);
    }

    private abstract static class Fx {
        double life;
        double age;

        abstract void up(double d, double e);

        abstract void emit();

        void end() {}
    }

    public record Hit(double[] pos, double[] normal, boolean target) {}

    private static final class Layer {
        GothicAnimation.Clip clip;
        double time;
        int fade;
        double ft;
        double fd;
    }

    public static final class Quad {
        public int tex;
        public boolean additive;
        public final double[] p = new double[12];
        public double u0;
        public double v0;
        public double u1;
        public double v1;
        public double r = 1.0;
        public double g = 1.0;
        public double b = 1.0;
        public double a = 1.0;
        public boolean world;
    }

    private static final class Rib {
        double[] A;
        double[] B;
        double a;
        double t;
    }

    public enum Weapon {
        AK47("ak47"),
        PISTOL("pistol"),
        DAGGER("dagger"),
        BOW("bow"),
        SNIPER("sniper");

        public final String id;

        Weapon(String string1) {
            this.id = string1;
        }

        private static GothicStage.Weapon[] $values() {
            return new GothicStage.Weapon[] {AK47, PISTOL, DAGGER, BOW, SNIPER};
        }

    }
}
