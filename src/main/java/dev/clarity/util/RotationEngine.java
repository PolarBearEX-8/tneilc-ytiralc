package dev.clarity.util;

import java.util.Optional;
import java.util.SplittableRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class RotationEngine {
    private static final double UNDERSHOOT_FROM = 18.0;
    private static final double UNDERSHOOT = 0.94;
    private static final double SETTLE_DEG = 0.04;
    private static final double EDGE_MIN = 0.04;
    private static final double SWITCH_RATE = 400.0;
    private static final double EDGE_LO = 0.07;
    private static final double EDGE_HI = 0.3;
    private static final double SPREAD_SIDE = 0.1;
    private static final double SPREAD_HEIGHT = 0.035;
    private final SplittableRandom rng = new SplittableRandom();
    private double edge = 0.18;
    private double dipRate;
    private boolean wasAirborne;
    private boolean seeking;
    private double width = 1.5;
    private long seekNs;
    private boolean haveDrift;
    private double driftYaw;
    private double driftPitch;
    private double lastBoxYaw;
    private double lastBoxPitch;
    private long lastBoxNs;
    private static final double ANTICIPATE = 0.12;
    private boolean valid;
    private long lastNs;
    private double yaw;
    private double pitch;
    private double vYaw;
    private double vPitch;
    private double aYaw;
    private double aPitch;
    private boolean planning;
    private long planStartNs;
    private double planT;
    private final double[] cYaw = new double[6];
    private final double[] cPitch = new double[6];
    private double endYaw;
    private double endPitch;
    private boolean correcting;
    private boolean haveTarget;
    private double lastTargetYaw;
    private double lastTargetPitch;
    private double tvYaw;
    private double tvPitch;
    private long lastTargetNs;
    private boolean haveLocal;
    private final double[] local = new double[3];

    public double yaw() {
        return this.yaw;
    }

    public double pitch() {
        return this.pitch;
    }

    public void reset() {
        this.valid = false;
        this.planning = false;
        this.haveTarget = false;
        this.haveLocal = false;
        this.seeking = false;
        this.haveDrift = false;
    }

    public void step(
            long l,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            RotationEngine.Params params,
            double j) {
        this.sync(l, d, e);
        this.width = 1.5;
        double k = d + wrap(f - d);
        double m = clampPitch(g);
        this.follow(l, k, m, params, j);
        this.cap(d, e, h, i);
    }

    public void stepBox(
            long l,
            double d,
            double e,
            Vec3 vec3,
            AABB aABB,
            Vec3 vec31,
            double f,
            double g,
            RotationEngine.Params params,
            double h) {
        long m = this.lastNs;
        this.sync(l, d, e);
        double i = Math.max(1.0E-4, aABB.maxX - aABB.minX);
        double j = Math.max(1.0E-4, aABB.maxY - aABB.minY);
        double k = Math.max(1.0E-4, aABB.maxZ - aABB.minZ);
        double[] n = angles(vec3, aABB.getCenter());
        double o = this.haveDrift ? (l - this.lastBoxNs) / 1.0E9 : 0.0;
        if (this.haveDrift && o > 0.001 && o < 0.25) {
            double p = wrap(n[0] - this.lastBoxYaw) / o;
            double r = (n[1] - this.lastBoxPitch) / o;
            if (Math.hypot(p, r) > 400.0) {
                this.driftYaw = this.driftPitch = 0.0;
            } else {
                double s = Math.min(1.0, o * 10.0);
                this.driftYaw = this.driftYaw + (p - this.driftYaw) * s;
                this.driftPitch = this.driftPitch + (r - this.driftPitch) * s;
            }
        } else if (!this.haveDrift || o >= 0.25) {
            this.driftYaw = this.driftPitch = 0.0;
        }

        if (!this.haveDrift || o > 0.001) {
            this.lastBoxYaw = n[0];
            this.lastBoxPitch = n[1];
            this.lastBoxNs = l;
            this.haveDrift = true;
        }

        boolean bl =
                hitsWithMargin(vec3, aABB, this.yaw, this.pitch, this.edge)
                        && hitsWithMargin(
                                vec3,
                                aABB,
                                this.yaw - this.driftYaw * 0.12,
                                this.pitch - this.driftPitch * 0.12,
                                this.edge * 0.5);
        if (!this.seeking && bl) {
            this.yaw = d;
            this.pitch = e;
            this.vYaw = this.vPitch = this.aYaw = this.aPitch = 0.0;
            this.planning = false;
            this.correcting = false;
            this.haveLocal = false;
            this.haveTarget = false;
            this.dip(vec3, aABB, (l - m) / 1.0E9);
            this.lastNs = l;
        } else {
            this.wasAirborne = false;
            if (!this.seeking) {
                double q = Math.min(0.45, this.edge + 0.06);
                this.local[0] = this.pick((vec31.x - aABB.minX) / i, q, 0.1);
                this.local[1] =
                        this.pick(
                                (vec31.y - aABB.minY) / j,
                                Math.min(0.45, q * 0.8),
                                j > 1.0 ? 0.035 : 0.1);
                this.local[2] = this.pick((vec31.z - aABB.minZ) / k, q, 0.1);
                this.edge =
                        j > 1.0
                                ? 0.22 + this.rng.nextDouble() * 0.14
                                : 0.07 + this.rng.nextDouble() * 0.22999999999999998;
                this.seeking = true;
                this.seekNs = l;
            } else if (l - this.seekNs > 700000000L) {
                this.local[0] = clamp01((vec31.x - aABB.minX) / i);
                this.local[1] = clamp01((vec31.y - aABB.minY) / j);
                this.local[2] = clamp01((vec31.z - aABB.minZ) / k);
            }

            Vec3 vec32 =
                    new Vec3(
                            aABB.minX + this.local[0] * i,
                            aABB.minY + this.local[1] * j,
                            aABB.minZ + this.local[2] * k);
            double v = Math.max(0.5, vec3.distanceTo(vec32));
            this.width = Math.toDegrees(2.0 * Math.atan2(smallestSide(i, j, k) * 0.5, v));
            double[] w = angles(vec3, vec32);
            double t = d + wrap(w[0] - d);
            this.follow(l, t, clampPitch(w[1]), params, h);
            this.cap(d, e, f, g);
            double u =
                    Math.toDegrees(
                            Math.atan2(
                                    Math.min(i, Math.min(j, k)) * 0.5 + 0.15,
                                    Math.max(0.5, vec3.distanceTo(vec32))));
            if (!this.correcting
                    && Math.hypot(wrap(t - this.yaw), w[1] - this.pitch) < Math.max(0.5, u * 0.3)
                    && hitsWithMargin(vec3, aABB, this.yaw, this.pitch, this.edge)
                    && hitsWithMargin(
                            vec3,
                            aABB,
                            this.yaw - this.driftYaw * 0.12,
                            this.pitch - this.driftPitch * 0.12,
                            this.edge * 0.5)) {
                this.seeking = false;
                this.haveLocal = false;
            }
        }
    }

    private static double smallestSide(double d, double e, double f) {
        double g = Double.MAX_VALUE;

        for (double h : new double[] {d, e, f}) {
            if (h > 0.05) {
                g = Math.min(g, h);
            }
        }

        return g == Double.MAX_VALUE ? Math.max(d, Math.max(e, f)) : g;
    }

    private double pick(double d, double e, double f) {
        double g = Math.max(e, Math.min(1.0 - e, d));
        double h = this.rng.nextDouble() + this.rng.nextDouble() + this.rng.nextDouble() - 1.5;
        return Math.max(e, Math.min(1.0 - e, g + h * f * 2.0));
    }

    private void dip(Vec3 vec3, AABB aABB, double d) {
        if (!(d <= 0.0) && !(d > 0.2) && !(aABB.maxY - aABB.minY < 1.0)) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft == null ? null : minecraft.player;
            if (localPlayer != null) {
                boolean bl =
                        !localPlayer.onGround()
                                && !localPlayer.getAbilities().flying
                                && !localPlayer.isPassenger()
                                && !localPlayer.isInWater();
                if (!bl) {
                    this.wasAirborne = false;
                } else {
                    if (!this.wasAirborne) {
                        this.dipRate = 5.0 + this.rng.nextDouble() * 9.0;
                        this.wasAirborne = true;
                    }

                    double e = clampPitch(this.pitch + this.dipRate * d);
                    if (hitsWithMargin(vec3, aABB, this.yaw, e, this.edge * 0.5)) {
                        this.pitch = e;
                    }
                }
            }
        }
    }

    private void sync(long l, double d, double e) {
        if (this.valid
                && !(Math.abs(wrap(d - this.yaw)) > 1.5)
                && !(Math.abs(e - this.pitch) > 1.5)
                && l - this.lastNs <= 400000000L) {
            this.yaw = d + wrap(this.yaw - d);
        } else {
            this.yaw = d;
            this.pitch = e;
            this.vYaw = this.vPitch = this.aYaw = this.aPitch = 0.0;
            this.planning = false;
            this.haveTarget = false;
            this.haveLocal = false;
            this.seeking = false;
            this.lastNs = l;
            this.valid = true;
        }
    }

    private void follow(long l, double d, double e, RotationEngine.Params params, double f) {
        double g = this.haveTarget ? (l - this.lastTargetNs) / 1.0E9 : 0.0;
        if (this.haveTarget && g > 0.001) {
            double h = wrap(d - this.lastTargetYaw) / g;
            double i = (e - this.lastTargetPitch) / g;
            if (Math.hypot(h, i) > 400.0) {
                this.tvYaw = this.tvPitch = 0.0;
            } else {
                double j = Math.min(1.0, g * 12.0);
                this.tvYaw = this.tvYaw + (h - this.tvYaw) * j;
                this.tvPitch = this.tvPitch + (i - this.tvPitch) * j;
            }
        } else if (!this.haveTarget) {
            this.tvYaw = this.tvPitch = 0.0;
        }

        if (!this.haveTarget || g > 0.001) {
            this.lastTargetYaw = d;
            this.lastTargetPitch = e;
            this.lastTargetNs = l;
            this.haveTarget = true;
        }

        if (this.planning) {
            this.evaluate(l);
        }

        double u = d - this.yaw;
        double v = e - this.pitch;
        double w = Math.hypot(u, v);
        double k = this.planning ? Math.max(0.0, this.planT - (l - this.planStartNs) / 1.0E9) : 0.0;
        double m =
                this.planning
                        ? Math.hypot(wrap(d + this.tvYaw * k - this.endYaw), e - this.endPitch)
                        : Double.MAX_VALUE;
        double n = Math.hypot(this.tvYaw, this.tvPitch);
        boolean bl =
                !this.planning
                        ? w > 0.04 || n > 0.5
                        : m > Math.max(0.3, w * 0.12) && !this.correcting;
        if (this.planning && this.correcting && m > Math.max(0.6, w * 0.25)) {
            bl = true;
        }

        if (bl && (w > 0.04 || n > 0.5)) {
            boolean bl1 = Math.hypot(this.vYaw, this.vPitch) < 20.0 && n < 30.0;
            double o = bl1 && w > Math.max(18.0, this.width * 2.5) ? 0.94 : 1.0;
            double q = duration(w * o, this.width, params, f);
            double r = o < 1.0 ? this.yaw + u * o : d + this.tvYaw * q;
            double s = o < 1.0 ? this.pitch + v * o : e;
            double t = o < 1.0 ? 0.0 : this.tvYaw;
            this.plan(l, r, s, t, 0.0, q);
            this.correcting = o < 1.0;
        } else if (!this.planning && w <= 0.04) {
            this.yaw = d;
            this.pitch = e;
            this.vYaw = this.vPitch = this.aYaw = this.aPitch = 0.0;
        }

        if (this.planning) {
            this.evaluate(l);
            if ((l - this.planStartNs) / 1.0E9 >= this.planT) {
                this.yaw = this.endYaw;
                this.pitch = this.endPitch;
                this.planning = false;
                if (this.correcting) {
                    this.correcting = false;
                    double x = Math.hypot(d - this.yaw, e - this.pitch);
                    if (x > 0.04 || Math.hypot(this.tvYaw, this.tvPitch) > 0.5) {
                        double p = duration(x, this.width, params, f) * 0.85;
                        this.plan(l, d + this.tvYaw * p, e, this.tvYaw, 0.0, p);
                    }
                }
            }
        }

        this.pitch = clampPitch(this.pitch);
        this.lastNs = l;
    }

    private void plan(long l, double d, double e, double f, double g, double h) {
        this.planT = Math.max(0.02, h);
        this.planStartNs = l;
        quintic(this.cYaw, this.yaw, this.vYaw, this.aYaw, d, f, this.planT);
        quintic(this.cPitch, this.pitch, this.vPitch, this.aPitch, clampPitch(e), g, this.planT);
        this.endYaw = d;
        this.endPitch = clampPitch(e);
        this.planning = true;
    }

    private void evaluate(long l) {
        double d = Math.min(this.planT, Math.max(0.0, (l - this.planStartNs) / 1.0E9));
        this.yaw = poly(this.cYaw, d);
        this.pitch = poly(this.cPitch, d);
        this.vYaw = dpoly(this.cYaw, d);
        this.vPitch = dpoly(this.cPitch, d);
        this.aYaw = ddpoly(this.cYaw, d);
        this.aPitch = ddpoly(this.cPitch, d);
    }

    private void cap(double d, double e, double f, double g) {
        double h = wrap(this.yaw - d);
        double i = this.pitch - e;
        double j = Math.hypot(h, i);
        double k = Math.hypot(wrap(f - d), g - e);
        if (!(j <= k + 1.0E-6) && !(j < 1.0E-9)) {
            double l = k / j;
            this.yaw = d + h * l;
            this.pitch = clampPitch(e + i * l);
            this.vYaw *= l;
            this.vPitch *= l;
            this.planning = false;
            this.correcting = false;
        }
    }

    private static double duration(double d, double e, RotationEngine.Params params, double f) {
        double g = 1.0 + Math.max(-1.0, Math.min(1.0, f)) * (params.variationPct / 100.0);
        double h = Math.max(1.5, e);
        double i = Math.log(1.0 + d / h) / Math.log(61.0);
        return Math.max(0.02, (params.baseMs + params.per90Ms * i) * g / 1000.0);
    }

    private static void quintic(
            double[] d, double e, double f, double g, double h, double i, double j) {
        double k = j * j;
        double l = k * j;
        double m = l * j;
        double n = m * j;
        double o = h - e - f * j - 0.5 * g * k;
        double p = i - f - g * j;
        double q = -g;
        d[0] = e;
        d[1] = f;
        d[2] = 0.5 * g;
        d[3] = (10.0 * o - 4.0 * p * j + 0.5 * q * k) / l;
        d[4] = (-15.0 * o + 7.0 * p * j - q * k) / m;
        d[5] = (6.0 * o - 3.0 * p * j + 0.5 * q * k) / n;
    }

    private static double poly(double[] d, double e) {
        return d[0] + e * (d[1] + e * (d[2] + e * (d[3] + e * (d[4] + e * d[5]))));
    }

    private static double dpoly(double[] d, double e) {
        return d[1] + e * (2.0 * d[2] + e * (3.0 * d[3] + e * (4.0 * d[4] + e * 5.0 * d[5])));
    }

    private static double ddpoly(double[] d, double e) {
        return 2.0 * d[2] + e * (6.0 * d[3] + e * (12.0 * d[4] + e * 20.0 * d[5]));
    }

    public static boolean hitsWithMargin(Vec3 vec3, AABB aABB, double d, double e) {
        return hitsWithMargin(vec3, aABB, d, e, 0.18);
    }

    public static boolean hitsWithMargin(Vec3 vec3, AABB aABB, double d, double e, double f) {
        if (aABB.contains(vec3)) {
            return true;
        }

        double g = Math.toRadians(e);
        double h = Math.toRadians(d);
        Vec3 vec31 = new Vec3(-Math.sin(h) * Math.cos(g), -Math.sin(g), Math.cos(h) * Math.cos(g));
        Optional<Vec3> optional = aABB.clip(vec3, vec3.add(vec31.scale(64.0)));
        if (optional.isEmpty()) {
            return false;
        }

        Vec3 vec32 = (Vec3) optional.get();
        double[] i = new double[] {aABB.minX, aABB.minY, aABB.minZ};
        double[] j = new double[] {aABB.maxX, aABB.maxY, aABB.maxZ};
        double[] k = new double[] {vec32.x, vec32.y, vec32.z};
        int l = 0;
        double m = Double.MAX_VALUE;

        for (int n = 0; n < 3; n++) {
            double o = Math.min(Math.abs(k[n] - i[n]), Math.abs(k[n] - j[n]));
            if (o < m) {
                m = o;
                l = n;
            }
        }

        for (int q = 0; q < 3; q++) {
            if (q != l) {
                double r = j[q] - i[q];
                double p = Math.min(Math.max(0.04, r * f), r * 0.45);
                if (k[q] - i[q] < p || j[q] - k[q] < p) {
                    return false;
                }
            }
        }

        return clearTo(vec3, vec32);
    }

    private static boolean clearTo(Vec3 vec3, Vec3 vec31) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null) {
                Vec3 vec32 = vec31.subtract(vec3);
                double d = vec32.length();
                if (d < 1.0E-6) {
                    return true;
                }

                Vec3 vec33 = vec3.add(vec32.scale((d - 0.02) / d));
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec3, vec33, Block.OUTLINE, Fluid.NONE, minecraft.player));
                return blockHitResult.getType() == Type.MISS;
            } else {
                return true;
            }
        } catch (Throwable throwable) {
            return true;
        }
    }

    public static AABB faceBox(BlockPos blockPos, Direction direction) {
        double d = 0.01;
        double e = blockPos.getX();
        double f = blockPos.getY();
        double g = blockPos.getZ();

        return switch (direction) {
            case UP -> new AABB(e, f + 1.0 - d, g, e + 1.0, f + 1.0, g + 1.0);
            case DOWN -> new AABB(e, f, g, e + 1.0, f + d, g + 1.0);
            case NORTH -> new AABB(e, f, g, e + 1.0, f + 1.0, g + d);
            case SOUTH -> new AABB(e, f, g + 1.0 - d, e + 1.0, f + 1.0, g + 1.0);
            case WEST -> new AABB(e, f, g, e + d, f + 1.0, g + 1.0);
            case EAST -> new AABB(e + 1.0 - d, f, g, e + 1.0, f + 1.0, g + 1.0);
            default -> throw new MatchException(null, null);
        };
    }

    public static double[] angles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new double[] {
            Math.toDegrees(Math.atan2(-vec32.x, vec32.z)),
            -Math.toDegrees(Math.atan2(vec32.y, Math.max(d, 1.0E-6)))
        };
    }

    private static double clamp01(double d) {
        return Math.max(0.0, Math.min(1.0, d));
    }

    private static double clampPitch(double d) {
        return Math.max(-90.0, Math.min(90.0, d));
    }

    public static double wrap(double d) {
        double e = d % 360.0;
        if (e >= 180.0) {
            e -= 360.0;
        }

        if (e < -180.0) {
            e += 360.0;
        }

        return e;
    }

    public static final class Params {
        public double baseMs = 60.0;
        public double per90Ms = 90.0;
        public double variationPct = 10.0;
    }
}
