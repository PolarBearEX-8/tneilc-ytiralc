package dev.clarity.script;

import dev.clarity.compat.Nums;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.RotationEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Aim {
    Script.Owner owner;
    boolean fix = true;
    private float[] angles;
    private Entity target;
    private Vec3 point;
    private double limit = 90.0;
    private int hold;
    private boolean silent;
    private long turnedAt;

    void at(Entity entity, Vec3 vec3, double d) {
        this.target = entity;
        this.point = vec3;
        this.angles = null;
        this.limit = Math.max(1.0, Math.min(180.0, d));
        this.hold = 2;
        this.turn();
    }

    void look(float f, float g, double d) {
        this.target = null;
        this.point = null;
        this.angles = new float[] {f, Nums.clamp(g, -90.0F, 90.0F)};
        this.limit = Math.max(1.0, Math.min(180.0, d));
        this.hold = 2;
        this.turn();
    }

    boolean active() {
        return this.silent;
    }

    void tick() {
        if (this.hold > 0 && --this.hold == 0) {
            this.target = null;
            this.point = null;
            this.angles = null;
        }
    }

    void frame() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (this.hold > 0 && minecraft.gui.screen() == null) {
                this.turn();
            } else if (this.silent) {
                this.back();
            }
        } else {
            this.silent = false;
            this.hold = 0;
        }
    }

    void release() {
        this.hold = 0;
        this.target = null;
        this.point = null;
        this.angles = null;
        if (this.silent) {
            this.silent = false;
            AimAssist.releaseSharedTarget();
            AimAssist.clearSilentRotation();
        }
    }

    float yaw() {
        return this.silent
                ? AimAssist.getSilentServerYaw()
                : Minecraft.getInstance().player.getYRot();
    }

    float pitch() {
        return this.silent
                ? AimAssist.getSilentServerPitch()
                : Minecraft.getInstance().player.getXRot();
    }

    private float share() {
        long l = System.nanoTime();
        float f = Math.min(2.0F, (float) (l - this.turnedAt) / 5.0E7F);
        this.turnedAt = l;
        return f;
    }

    private void turn() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            Vec3 vec3 = minecraft.player.getEyePosition();
            AABB aABB = null;
            Vec3 vec31 = this.point;
            if (this.target != null) {
                if (this.target.isRemoved()) {
                    this.hold = 0;
                    return;
                }

                aABB = this.target.getBoundingBox();
                vec31 =
                        new Vec3(
                                Nums.clamp(vec3.x, aABB.minX, aABB.maxX),
                                Nums.clamp(vec3.y, aABB.minY + 0.1, aABB.maxY - 0.1),
                                Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ));
                Vec3 vec32 = aABB.getCenter();
                vec31 = new Vec3((vec31.x + vec32.x) / 2.0, vec31.y, (vec31.z + vec32.z) / 2.0);
            }

            if (vec31 != null || this.angles != null) {
                float n = this.yaw();
                float f = this.pitch();
                double[] d =
                        this.angles != null
                                ? new double[] {this.angles[0], this.angles[1]}
                                : RotationEngine.angles(vec3, vec31);
                double e =
                        vec31 != null && Math.hypot(vec31.x - vec3.x, vec31.z - vec3.z) < 0.05
                                ? 0.0
                                : Mth.wrapDegrees(d[0] - n);
                double g = d[1] - f;
                double h = Math.hypot(e, g);
                double i = this.limit * this.share();
                double j = h > i ? i / h : 1.0;
                float k = (float) (n + e * j);
                float l = (float) (f + g * j);
                float[] m =
                        vec31 == null
                                ? CustomRotations.shape(
                                        this, n, f, this.angles[0], this.angles[1], k, l)
                                : CustomRotations.shapeBox(this, n, f, vec3, aABB, vec31, k, l);
                if (Float.isFinite(m[0]) && Float.isFinite(m[1])) {
                    if (this.target instanceof LivingEntity livingEntity) {
                        AimAssist.setCurrentTarget(livingEntity);
                    }

                    AimAssist.setSilentRotation(m[0], Nums.clamp(m[1], -90.0F, 90.0F));
                    this.silent = true;
                }
            }
        }
    }

    private void back() {
        Minecraft minecraft = Minecraft.getInstance();
        float f = this.yaw();
        float g = this.pitch();
        float h = minecraft.player.getYRot();
        float i = minecraft.player.getXRot();
        double d = Mth.wrapDegrees(h - f);
        double e = i - g;
        double j = Math.hypot(d, e);
        double k = 60.0F * this.share();
        double l = j > k ? k / j : 1.0;
        AimAssist.releaseSharedTarget();
        if (j < 0.5) {
            this.silent = false;
            AimAssist.clearSilentRotation();
        } else {
            float[] m =
                    CustomRotations.shape(
                            this, f, g, h, i, (float) (f + d * l), (float) (g + e * l));
            AimAssist.setSilentRotation(m[0], m[1]);
            AimAssist.clearSilentRotation();
        }
    }
}
