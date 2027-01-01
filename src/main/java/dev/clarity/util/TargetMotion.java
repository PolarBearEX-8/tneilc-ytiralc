package dev.clarity.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.compat.Nums;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TargetMotion {
    public static final int MAX = 24;
    private static final int STALE = 5;
    private static final double GROUND_CAP = 1.6;
    private static final double AIR_CAP = 3.5;
    private static final Map<Integer, TargetMotion.Track> TRACKS = new HashMap<>();
    private static Object level;

    private TargetMotion() {}

    private static Vec3 latest(LivingEntity livingEntity) {
        Vec3 vec3 = livingEntity.getPositionCodec().getBase();
        Vec3 vec31 = livingEntity.position();
        return vec3 != null && vec3 != Vec3.ZERO && !(vec3.distanceToSqr(vec31) > 64.0)
                ? vec3
                : vec31;
    }

    public static void track(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (level != minecraft.level) {
                TRACKS.clear();
                level = minecraft.level;
            }

            int i = minecraft.player.tickCount;
            TargetMotion.Track track = (TargetMotion.Track) TRACKS.get(livingEntity.getId());
            Vec3 vec3 = latest(livingEntity);
            if (track != null && i >= track.tick && i - track.tick <= 10) {
                if (track.tick != i) {
                    track.tick = i;
                    if (!vec3.equals(track.last)) {
                        int j = Nums.clamp(i - track.seen, 1, 3);
                        Vec3 vec31 = vec3.subtract(track.last);
                        if (vec31.lengthSqr() > 36.0) {
                            track.vx = track.vy = track.vz = 0.0;
                        } else {
                            track.vx = vec31.x / j;
                            track.vy = vec31.y / j;
                            track.vz = vec31.z / j;
                        }

                        track.last = vec3;
                        track.seen = track.changed = i;
                    } else if (i - track.changed >= 5) {
                        track.vx = track.vy = track.vz = 0.0;
                    }
                }
            } else {
                if (TRACKS.size() > 32) {
                    TRACKS.values().removeIf(track1 -> Math.abs(i - track1.tick) > 40);
                }

                track = new TargetMotion.Track();
                track.last = vec3;
                track.tick = track.seen = track.changed = i;
                track.vx = livingEntity.getX() - livingEntity.xo;
                track.vy = livingEntity.getY() - livingEntity.yo;
                track.vz = livingEntity.getZ() - livingEntity.zo;
                TRACKS.put(livingEntity.getId(), track);
            }
        }
    }

    private static TargetMotion.Track sim(LivingEntity livingEntity) {
        track(livingEntity);
        TargetMotion.Track track = (TargetMotion.Track) TRACKS.get(livingEntity.getId());
        if (track == null) {
            return null;
        }

        if (track.simTick == track.tick && track.simFrom == track.last) {
            return track;
        }

        track.simTick = track.tick;
        track.simFrom = track.last;
        track.done = 0;
        track.path[0] = track.last;
        track.px = track.last.x;
        track.py = track.last.y;
        track.pz = track.last.z;
        track.mx = track.vx;
        track.my = track.vy;
        track.mz = track.vz;
        track.ground = livingEntity.onGround();
        track.air =
                !track.ground
                        && track.tick - track.changed < 5
                        && !livingEntity.isNoGravity()
                        && !livingEntity.isFallFlying()
                        && !livingEntity.isInWater();
        if (!track.air) {
            track.my = 0.0;
        } else if (track.my < 0.45) {
            track.my = (track.my - 0.08) * 0.98;
        }

        return track;
    }

    private static void step(LivingEntity livingEntity, TargetMotion.Track track) {
        Vec3 vec3 = new Vec3(track.mx, track.air ? track.my : 0.0, track.mz);
        AABB aABB = boxAt(livingEntity, track.px, track.py, track.pz);
        Vec3 vec31 =
                vec3.lengthSqr() < 1.0E-8
                        ? Vec3.ZERO
                        : Entity.collideBoundingBox(
                                livingEntity, vec3, aABB, livingEntity.level(), List.of());
        track.px = track.px + vec31.x;
        track.py = track.py + vec31.y;
        track.pz = track.pz + vec31.z;
        if (track.air) {
            boolean bl = Math.abs(vec31.y - vec3.y) > 1.0E-6;
            if (bl && vec3.y < 0.0) {
                track.air = false;
                track.ground = true;
                track.my = 0.0;
            } else {
                if (bl) {
                    track.my = 0.0;
                }

                track.my = (track.my - 0.08) * 0.98;
                track.mx *= 0.95;
                track.mz *= 0.95;
            }
        } else if (track.ground
                && Entity.collideBoundingBox(
                                        livingEntity,
                                        new Vec3(0.0, -0.6, 0.0),
                                        boxAt(livingEntity, track.px, track.py, track.pz),
                                        livingEntity.level(),
                                        List.of())
                                .y
                        <= -0.599999) {
            track.air = true;
            track.ground = false;
            track.my = -0.0784;
        }

        track.path[++track.done] = new Vec3(track.px, track.py, track.pz);
    }

    private static AABB boxAt(LivingEntity livingEntity, double d, double e, double f) {
        double g = livingEntity.getBbWidth() * 0.5;
        return new AABB(d - g, e, f - g, d + g, e + livingEntity.getBbHeight(), f + g);
    }

    public static Vec3 at(LivingEntity livingEntity, double d) {
        TargetMotion.Track track = sim(livingEntity);
        if (track == null) {
            return livingEntity.position();
        }

        int i = Nums.clamp((int) Math.round(d), 0, 24);

        while (track.done < i) {
            step(livingEntity, track);
        }

        Vec3 vec3 = track.path[i];
        Vec3 vec31 = track.path[0];
        double e = vec3.x - vec31.x;
        double f = vec3.z - vec31.z;
        double g = Math.sqrt(e * e + f * f);
        double h = airborne(livingEntity) ? 3.5 : 1.6;
        return g <= h ? vec3 : new Vec3(vec31.x + e * h / g, vec3.y, vec31.z + f * h / g);
    }

    public static boolean airborne(LivingEntity livingEntity) {
        TargetMotion.Track track = sim(livingEntity);
        return track != null
                && !livingEntity.onGround()
                && track.tick - track.changed < 5
                && !livingEntity.isNoGravity();
    }

    public static Vec3 shift(LivingEntity livingEntity, double d) {
        return at(livingEntity, d).subtract(livingEntity.position());
    }

    public static AABB box(LivingEntity livingEntity, double d) {
        Vec3 vec3 = at(livingEntity, d);
        return boxAt(livingEntity, vec3.x, vec3.y, vec3.z);
    }

    public static void clear() {
        TRACKS.clear();
    }

    private static final class Track {
        Vec3 last;
        double vx;
        double vy;
        double vz;
        int tick;
        int seen;
        int changed;
        int simTick = Integer.MIN_VALUE;
        Vec3 simFrom;
        boolean air;
        final Vec3[] path = new Vec3[25];
        int done;
        double px;
        double py;
        double pz;
        double mx;
        double my;
        double mz;
        boolean ground;
    }
}
