package dev.clarity.bots;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SwordBrain {
    public double reach = 3.0;
    public double caution = 0.6;
    public double stick = 0.05;
    public double fadeBy = 0.97;
    public double tempo = 2.0;
    public double drift = 0.0;
    public int horizon = 12;
    public int window = 1;
    protected static final int[][] MOVES =
            new int[][] {
                {1, 0}, {1, 1}, {1, -1}, {0, 1}, {0, -1}, {-1, 0}, {-1, 1}, {-1, -1}, {0, 0}
            };
    private static final double LEAP_FROM = 7.0;
    private static final double CHASE_FROM = 5.5;
    private static final double SPRINT_FROM = 4.0;
    private static final int[] HOLD = new int[] {1, 3, 6, 10};
    private static final int CHASE = 0;
    private static final int CRIT = 1;
    private static final int SPACE = 2;
    private static final int FLEE = 3;
    private final double[] doubt = new double[4];
    private final double[] odds = new double[] {0.55, 0.25, 0.15, 0.05};
    private final Fighter past = new Fighter();
    protected final Fighter me = new Fighter();
    protected final Fighter foe = new Fighter();
    protected final Fighter seen = new Fighter();
    private final Fighter a = new Fighter();
    private final Fighter b = new Fighter();
    private final Fighter probe = new Fighter();
    private final Fighter before = new Fighter();
    protected static final int PAST = 24;
    private final double[] mx = new double[24];
    private final double[] my = new double[24];
    private final double[] mz = new double[24];
    protected final int[] strikes = new int[24];
    protected final double[] strikeYaw = new double[24];
    protected final double[] ax = new double[80];
    protected final double[] ay = new double[80];
    protected final double[] az = new double[80];
    protected final double[] bx = new double[80];
    protected final double[] by = new double[80];
    protected final double[] bz = new double[80];
    private final double[] ex = new double[24];
    private final double[] ey = new double[24];
    private final double[] ez = new double[24];
    private final Fighter probe2 = new Fighter();
    private double rx;
    private double ry;
    private double rz;
    protected int now2;
    protected int since;
    protected int span;
    protected int depth = 14;
    protected LivingEntity seenEntity;
    protected Vec3 rendered = Vec3.ZERO;
    private boolean known;
    private double eager = 1.0;
    private boolean wasGround = true;
    private boolean open;
    private double wasY;
    private int mySafe;
    private int struck = -99;
    protected int now;
    protected int lag;
    protected int wire;
    protected int foeMove;
    private int foeCharge = 20;
    private int foeSwing = -1;
    private int lastPlan = -1;
    protected int bestMove;
    protected boolean bestJump;
    protected boolean bestSprint;
    protected boolean bestHit;
    public double value;

    public void tick(Body body) {
        this.now++;
        this.strikes[this.now % 24] = 0;
        if (!this.read(body)) {
            body.move(0, 0, false, false, false);
        } else {
            this.aim(body);
            this.think();
            int[] i = MOVES[this.bestMove];
            body.move(i[0], i[1], this.bestJump, false, this.bestSprint);
            if (this.bestHit
                    && body.aimed(3.0) instanceof EntityHitResult entityHitResult
                    && entityHitResult.getEntity() == body.foe()) {
                this.strikes[this.now % 24] =
                        this.foe.safe > 10 ? 0 : (this.me.sprint && this.me.scale() > 0.9F ? 2 : 1);
                this.strikeYaw[this.now % 24] = this.me.yaw;
                body.attack();
            }
        }
    }

    protected boolean read(Body body) {
        LivingEntity livingEntity = body.foe();
        if (livingEntity != null && livingEntity.isAlive()) {
            Player player = body.me();
            this.lag = Math.max(0, Math.min(10, body.lag()));
            this.span = this.lag + 2;
            this.wire = Math.max(0, this.lag - 1);
            this.seenEntity = livingEntity;
            load(this.me, player);
            this.me.safe = body.mySafe();
            this.me.lastHurt = this.me.safe > 10 ? 100.0F : 0.0F;
            if (this.me.safe > this.mySafe) {
                this.struck = this.now;
            }

            this.mySafe = this.me.safe;
            this.me.x = player.getX();
            this.me.y = player.getY();
            this.me.z = player.getZ();
            Vec3 vec3 = player.getDeltaMovement();
            this.me.vx = vec3.x;
            this.me.vy = vec3.y;
            this.me.vz = vec3.z;
            this.me.ground = player.onGround();
            this.me.fall = player.fallDistance;
            this.me.pend = 0;
            this.me.ghost = true;
            this.me.drift(this.wasGround, this.me.y - this.wasY);
            this.wasGround = this.me.ground;
            this.wasY = this.me.y;
            this.me.charge = Math.round(player.getAttackStrengthScale(0.0F) * this.me.delay);
            this.me.floor = floorUnder(player, player.position(), this.depth);
            this.mx[this.now % 24] = this.me.x;
            this.my[this.now % 24] = this.me.y;
            this.mz[this.now % 24] = this.me.z;
            this.rendered = body.foePos();
            this.watch(livingEntity, body.foeRaw(), body.foeSeen());
            this.project();
            return true;
        } else {
            this.known = false;
            return false;
        }
    }

    private void watch(LivingEntity livingEntity, Vec3 vec3, Body.Seen seen) {
        this.now2 = (this.now - this.lag + 48) % 24;
        double d = this.seen.vx;
        double e = this.seen.vy;
        double f = this.seen.vz;
        double g = this.seen.fall;
        int i = this.foeCharge + 1;
        this.foeCharge = i;
        if (seen.swinging() && seen.swingTime() <= 1 && this.foeSwing != 0) {
            this.foeCharge = Math.max(0, seen.swingTime() + 1);
            this.foeSwing = 0;
            this.eager = 1.0;
        } else if (!seen.swinging() || seen.swingTime() > 1) {
            this.foeSwing = 1;
        }

        boolean bl =
                !this.known
                        || vec3.x != this.rx
                        || vec3.y != this.ry
                        || vec3.z != this.rz
                        || this.since >= 2;
        double h =
                Math.abs(vec3.x - this.rx)
                        + Math.abs(vec3.y - this.ry)
                        + Math.abs(vec3.z - this.rz);
        load(this.seen, livingEntity);
        this.seen.sprint = seen.sprint();
        this.seen.safe = seen.safe();
        this.seen.lastHurt = seen.safe() > 10 ? 100.0F : 0.0F;
        this.seen.floor =
                floorUnder(
                        livingEntity, new Vec3(this.seen.x, this.seen.y, this.seen.z), this.depth);
        this.seen.charge = this.foeCharge;
        if (!this.known || h > 6.0) {
            this.seen.x = vec3.x;
            this.seen.y = vec3.y;
            this.seen.z = vec3.z;
            this.seen.floor = floorUnder(livingEntity, vec3, this.depth);
            this.seen.ground = vec3.y - this.seen.floor < 0.001;
            this.seen.vx = this.seen.vz = 0.0;
            this.seen.vy = -0.0784;
            this.seen.fall = 0.0;
            this.before.set(this.seen);
            this.foeMove = 8;
            this.since = 0;
        } else if (bl) {
            this.since++;
            this.settle(vec3, this.since);
            this.before.set(this.seen);
            this.since = 0;
        } else {
            this.since++;
            this.seen.vx = d;
            this.seen.vy = e;
            this.seen.vz = f;
            this.seen.fall = g;
            this.face(this.seen);
            this.seen.step(MOVES[this.foeMove][0], MOVES[this.foeMove][1], false, this.seen.sprint);
        }

        this.rx = vec3.x;
        this.ry = vec3.y;
        this.rz = vec3.z;
        this.ex[this.now % 24] = this.seen.x;
        this.ey[this.now % 24] = this.seen.y;
        this.ez[this.now % 24] = this.seen.z;
        if (!this.known) {
            for (int j = 0; j < 24; j++) {
                this.ex[j] = this.seen.x;
                this.ey[j] = this.seen.y;
                this.ez[j] = this.seen.z;
            }
        }

        this.known = true;
    }

    private void face(Fighter fighter) {
        fighter.yaw = Math.atan2(-(this.mx[this.now2] - fighter.x), this.mz[this.now2] - fighter.z);
    }

    private void settle(Vec3 vec3, int i) {
        i = Math.max(1, Math.min(3, i));
        double d = 1.0E9;
        boolean bl = this.seen.sprint;
        int j = this.foeMove;
        this.before.walk = this.seen.walk;
        this.before.delay = this.seen.delay;

        for (int k = 0; k <= i && (k <= 0 || this.before.ground || i != 1); k++) {
            for (int l = 0; l < MOVES.length; l++) {
                int m = l == 0 ? j : (l <= j ? l - 1 : l);
                this.probe.set(this.before);
                this.probe.sprint = bl;

                for (int n = 1; n <= i; n++) {
                    this.face(this.probe);
                    this.probe.step(MOVES[m][0], MOVES[m][1], k == n, bl);
                }

                double t =
                        Math.abs(this.probe.x - vec3.x)
                                + Math.abs(this.probe.z - vec3.z)
                                + Math.abs(this.probe.y - vec3.y);
                if (t < d - 0.002) {
                    d = t;
                    this.foeMove = m;
                    this.past.set(this.probe);
                }
            }
        }

        int q = this.seen.charge;
        int r = this.seen.safe;
        double s = floorUnder(this.seenEntity, vec3, this.depth);
        double e = this.before.x;
        double f = this.before.y;
        double g = this.before.z;
        boolean bl1 = this.before.ground;
        if (d < 0.2) {
            this.seen.vx = this.past.vx;
            this.seen.vy = this.past.vy;
            this.seen.vz = this.past.vz;
            this.seen.gx = this.past.gx;
            this.seen.gy = this.past.gy;
            this.seen.gz = this.past.gz;
            this.seen.fall = this.past.fall;
            this.seen.ground = this.past.ground;
            this.style(vec3, i);
        } else {
            double h = (vec3.x - e) / i;
            double o = (vec3.y - f) / i;
            double p = (vec3.z - g) / i;
            this.seen.vx = h * 0.91;
            this.seen.vz = p * 0.91;
            this.seen.vy = (o - this.seen.gravity) * 0.98;
            this.seen.fall = o < 0.0 ? this.before.fall - o * i : 0.0;
            this.foeMove = 0;
        }

        this.seen.x = vec3.x;
        this.seen.y = vec3.y;
        this.seen.z = vec3.z;
        this.seen.floor = s;
        this.seen.ground = vec3.y - s < 0.001;
        if (this.seen.ground) {
            this.seen.vy = -0.0784;
            this.seen.fall = 0.0;
        }

        this.seen.sprint = bl;
        this.seen.charge = q;
        this.seen.safe = r;
        this.face(this.seen);
    }

    private void style(Vec3 vec3, int i) {
        this.probe2.x = this.mx[this.now2];
        this.probe2.y = this.my[this.now2];
        this.probe2.z = this.mz[this.now2];
        double d = 0.0;

        for (int j = 0; j < 4; j++) {
            this.probe.set(this.before);

            for (int k = 0; k < i; k++) {
                this.face(this.probe);
                this.drive(this.probe, this.probe2, j);
            }

            double f =
                    Math.min(
                                    0.25,
                                    Math.abs(this.probe.x - vec3.x)
                                            + Math.abs(this.probe.z - vec3.z))
                            + (Math.abs(this.probe.y - vec3.y) > 0.3 ? 0.5 : 0.0);
            this.doubt[j] = this.doubt[j] * 0.93 + f;
        }

        double e =
                Math.min(
                        Math.min(this.doubt[0], this.doubt[1]),
                        Math.min(this.doubt[2], this.doubt[3]));

        for (int l = 0; l < 4; l++) {
            d += this.odds[l] = Math.exp(-10.0 * (this.doubt[l] - e)) + 0.01;
        }

        for (int m = 0; m < 4; m++) {
            this.odds[m] = this.odds[m] / d;
        }
    }

    private void project() {
        this.foe.set(this.seen);
        int i = 99;

        for (int j = 0; j <= this.span; j++) {
            int k = (this.now - this.span + j + 48) % 24;
            int l = (this.now - this.span + j + this.lag + 48) % 24;
            this.ax[j] = this.mx[k];
            this.ay[j] = this.my[k];
            this.az[j] = this.mz[k];
            if (j <= this.span - this.lag) {
                this.bx[j] = this.ex[l];
                this.by[j] = this.ey[l];
                this.bz[j] = this.ez[l];
            }
        }

        this.foe.pend = 0;
        this.foe.charge = this.foeCharge;
        this.foe.ghost = this.seenEntity instanceof Player;
        boolean bl1 =
                this.seen.scale() > 0.92F
                        && this.me.safe <= 10
                        && gap(
                                        this.seen.x,
                                        this.seen.y,
                                        this.seen.z,
                                        this.mx[(this.now2 - this.lag - 2 + 48) % 24],
                                        this.my[(this.now2 - this.lag - 2 + 48) % 24],
                                        this.mz[(this.now2 - this.lag - 2 + 48) % 24])
                                < 2.8;
        if (bl1 && this.open) {
            this.eager *= 0.75;
        }

        this.open = bl1;

        for (int o = this.lag; o > 0; o--) {
            int r = (this.now - o + 48) % 24;
            int m = (this.now - o - this.wire + 48) % 24;
            int n = (this.now - o - this.span + 48) % 24;
            this.foe.receive();
            if (this.strikes[m] > 0) {
                this.foe.knock(this.mx[m], this.mz[m], this.strikeYaw[m], this.strikes[m] - 1, 0);
            }

            this.foe.yaw = Math.atan2(-(this.mx[n] - this.foe.x), this.mz[n] - this.foe.z);
            if (this.struck == this.now - o + this.wire) {
                this.foe.charge = 0;
                if (this.foe.sprint) {
                    this.foe.slow();
                }
            } else if (o < this.wire
                    && this.eager > 0.5
                    && this.foe.scale() > 0.92F
                    && this.me.safe <= 10
                    && this.me.pend == 0
                    && gap(this.foe.x, this.foe.y, this.foe.z, this.mx[n], this.my[n], this.mz[n])
                            <= this.reach) {
                boolean bl = this.foe.sprint;
                this.me.knock(this.foe.x, this.foe.z, this.foe.yaw, bl, this.wire - o + 1);
                this.me.safe = 20 - o;
                this.me.lastHurt = 100.0F;
                this.foe.charge = 0;
                if (bl) {
                    this.foe.slow();
                }
            }

            this.foe.step(MOVES[this.foeMove][0], MOVES[this.foeMove][1], false, this.seen.sprint);
            this.bx[this.span - o + 1] = this.foe.x;
            this.by[this.span - o + 1] = this.foe.y;
            this.bz[this.span - o + 1] = this.foe.z;
        }

        for (int p = 1; p <= this.wire; p++) {
            int s = (this.now - p + 48) % 24;
            if (this.strikes[s] > 0) {
                this.foe.knock(
                        this.mx[s],
                        this.mz[s],
                        this.strikeYaw[s],
                        this.strikes[s] - 1,
                        this.wire - p + 1);
                break;
            }
        }

        for (int q = 1; q < 11; q++) {
            if (this.strikes[(this.now - q + 48) % 24] > 0) {
                i = q;
                break;
            }
        }

        this.foe.safe = i < 99 ? Math.max(20 - i, this.seen.safe) : this.seen.safe;
        if (this.foe.safe > 10) {
            this.foe.lastHurt = 100.0F;
        }

        this.foe.dealt = 0.0;
    }

    private static void load(Fighter fighter, LivingEntity livingEntity) {
        fighter.sprint = livingEntity.isSprinting();
        double d = livingEntity.getAttributeValue(Attributes.MOVEMENT_SPEED);
        fighter.walk = fighter.sprint ? d / 1.3 : d;
        fighter.gravity = livingEntity.getAttributeValue(Attributes.GRAVITY);
        fighter.resist = livingEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        fighter.safe = livingEntity.getInvulnerableTime();
        fighter.lastHurt = livingEntity.getInvulnerableTime() > 10 ? 100.0F : 0.0F;
        fighter.jumpWait = 0;
        fighter.dealt = 0.0;
        fighter.landed = 0;
        fighter.crits = 0;
        fighter.delay =
                livingEntity instanceof Player player
                        ? player.getCurrentItemAttackStrengthDelay()
                        : 12.5F;
    }

    static double floorUnder(LivingEntity livingEntity, Vec3 vec3) {
        return floorUnder(livingEntity, vec3, 14);
    }

    static double floorUnder(LivingEntity livingEntity, Vec3 vec3, int i) {
        double d = -1.0E9;
        MutableBlockPos mutableBlockPos = new MutableBlockPos();

        for (int j = 0; j < 4; j++) {
            double e = vec3.x + ((j & 1) == 0 ? -0.299 : 0.299);
            double f = vec3.z + ((j & 2) == 0 ? -0.299 : 0.299);
            int k = Mth.floor(vec3.y + 0.6);

            for (int l = 0; l < i; k--) {
                mutableBlockPos.set(Mth.floor(e), k, Mth.floor(f));
                VoxelShape voxelShape =
                        livingEntity
                                .level()
                                .getBlockState(mutableBlockPos)
                                .getCollisionShape(livingEntity.level(), mutableBlockPos);
                if (!voxelShape.isEmpty()) {
                    double g = k + voxelShape.max(Axis.Y);
                    if (!(g > vec3.y + 0.01)) {
                        d = Math.max(d, g);
                        break;
                    }
                }

                l++;
            }
        }

        return d < -1.0E8 ? vec3.y - i + 2.0 : d;
    }

    protected void aim(Body body) {
        body.look(body.atFoe());
        this.me.yaw = Math.toRadians(body.yaw());
    }

    protected void think() {
        double d = gap(this.me.x, this.me.y, this.me.z, this.foe.x, this.foe.y, this.foe.z);
        if (d > 5.5) {
            this.bestMove = 0;
            this.bestSprint = true;
            this.bestJump = d > 7.0 && this.me.ground;
            this.bestHit = false;
            this.value = 0.0;
            this.lastPlan = -1;
        } else {
            boolean bl =
                    gap(
                                            this.me.x,
                                            this.me.y,
                                            this.me.z,
                                            this.rendered.x,
                                            this.rendered.y,
                                            this.rendered.z)
                                    <= 3.0
                            && this.me.scale() > 0.9F;
            double e = -1.0E9;

            for (int i = bl ? 1 : 0; i >= 0; i--) {
                for (int j = 0; j < MOVES.length; j++) {
                    for (int k = 0; k < (this.me.ground ? 2 : 1); k++) {
                        for (int l = MOVES[j][0] > 0 ? 1 : 0; l >= 0; l--) {
                            for (int m : HOLD) {
                                for (int n = 0; n < 3; n++) {
                                    double f = 0.0;

                                    for (int o = 0; o < 4; o++) {
                                        if (this.odds[o] > 0.08) {
                                            f +=
                                                    this.odds[o]
                                                            * this.roll(
                                                                    j, k == 1, l == 1, m, n, i == 1,
                                                                    o);
                                        }
                                    }

                                    if (j * 100 + k * 10 + l == this.lastPlan) {
                                        f += this.stick;
                                    }

                                    if (f > e) {
                                        e = f;
                                        this.bestMove = j;
                                        this.bestJump = k == 1;
                                        this.bestSprint = l == 1;
                                        this.bestHit = i == 1;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            this.value = e;
            if (d > 4.0 && MOVES[this.bestMove][0] > 0) {
                this.bestSprint = true;
            }

            this.lastPlan =
                    this.bestMove * 100 + (this.bestJump ? 10 : 0) + (this.bestSprint ? 1 : 0);
        }
    }

    private double roll(int i, boolean bl, boolean bl1, int j, int k, boolean bl2, int l) {
        this.a.set(this.me);
        this.b.set(this.foe);
        double d = 0.0;
        double e = 1.0;
        double f = 0.0;

        for (int m = 0; m < this.horizon; m++) {
            this.a.receive();
            this.b.receive();
            double g = this.a.dealt;
            double h = this.b.dealt;
            boolean bl3 =
                    m == 0
                            ? bl2
                            : this.wants(
                                    this.a,
                                    this.b,
                                    k,
                                    gap(
                                            this.a.x,
                                            this.a.y,
                                            this.a.z,
                                            this.bx[m],
                                            this.by[m],
                                            this.bz[m]));
            boolean bl4 =
                    this.wants(
                            this.b,
                            this.a,
                            l,
                            gap(this.b.x, this.b.y, this.b.z, this.ax[m], this.ay[m], this.az[m]));
            if (bl3) {
                this.a.strike(this.b, this.wire);
            }

            if (bl4) {
                this.b.strike(this.a, this.wire);
            }

            d += e * (this.a.dealt - g - this.caution * (this.b.dealt - h));
            e *= this.fadeBy;
            if (m < j) {
                this.a.step(MOVES[i][0], MOVES[i][1], bl && m == 0, bl1);
            } else {
                this.drive(this.a, this.b, k);
            }

            this.drive(this.b, this.a, l);
            this.a.face(this.b);
            this.b.face(this.a);
            int n = m + this.span + 1;
            this.ax[n] = this.a.x;
            this.ay[n] = this.a.y;
            this.az[n] = this.a.z;
            this.bx[n] = this.b.x;
            this.by[n] = this.b.y;
            this.bz[n] = this.b.z;
            if (m >= this.horizon - this.window) {
                double o = this.drift == 0.0 ? 0.0 : this.a.reachTo(this.b);
                f +=
                        d
                                + e * this.tempo * (this.a.scale() - this.b.scale())
                                - (o > 3.2 ? this.drift * (o - 3.2) : 0.0);
            }
        }

        return f / this.window;
    }

    protected static double gap(double d, double e, double f, double g, double h, double i) {
        double j = e + 1.62;
        double k = Math.max(0.0, Math.abs(d - g) - 0.3);
        double l = Math.max(0.0, Math.abs(f - i) - 0.3);
        double m = j < h ? h - j : (j > h + 1.8 ? j - h - 1.8 : 0.0);
        return Math.sqrt(k * k + m * m + l * l);
    }

    private boolean wants(Fighter fighter, Fighter fighter1, int i, double d) {
        if (fighter.scale() <= 0.92F || fighter1.safe > 10 || d > this.reach) {
            return false;
        } else {
            return i == 1 && !fighter.ground
                    ? fighter.fall > 0.0 && !fighter.sprint
                    : i != 1 || !fighter.ground || fighter.charge > fighter.delay + 9.0F;
        }
    }

    private void drive(Fighter fighter, Fighter fighter1, int i) {
        double d = fighter.reachTo(fighter1);
        int j = (int) Math.ceil(fighter.delay * 0.92F - 0.5F) - fighter.charge;
        switch (i) {
            case 1:
                boolean bl = d < 3.6;
                if (fighter.ground) {
                    fighter.step(1, 0, bl && j <= 7, true);
                } else {
                    fighter.step(bl && fighter.vy < 0.1 ? 0 : 1, 0, false, !bl);
                }
                break;
            case 2:
                if (j > 2 && d < 3.3) {
                    fighter.step(-1, 0, false, false);
                } else {
                    fighter.step(1, 0, false, true);
                }
                break;
            case 3:
                fighter.step(-1, 0, false, false);
                break;
            default:
                fighter.step(1, 0, false, true);
        }
    }
}
