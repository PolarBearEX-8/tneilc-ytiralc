package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.Fly;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.movement.Speed;
import dev.clarity.modules.movement.Timer;
import dev.clarity.modules.visual.Animations;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class LivingEntityBridge {
    private LivingEntityBridge() {}

    public static boolean shouldCancelSwing(LivingEntity livingEntity) {
        try {
            if (GothicArms.onSwing(livingEntity)) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static boolean onTravelHead(LivingEntity livingEntity, Vec3 vec3) {
        try {
            if (livingEntity instanceof LocalPlayer localPlayer
                    && Speed.beforeTravel(localPlayer, noSlowTravel(livingEntity, vec3))) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        try {
            if (!Fly.isSteering()) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || livingEntity != minecraft.player) {
                return false;
            }

            double d = livingEntity.getDeltaMovement().y;
            if (d < 0.0
                    && !Fly.isDip(d)
                    && !Fly.isJumpDown(minecraft)
                    && !Fly.isDescendDown(minecraft)) {
                livingEntity.setDeltaMovement(
                        livingEntity.getDeltaMovement().x, 0.0, livingEntity.getDeltaMovement().z);
            }
        } catch (Throwable throwable1) {
        }

        return false;
    }

    public static void onTravelReturn(LivingEntity livingEntity) {
        try {
            if (!Fly.isSteering() || !Fly.hasPending) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || livingEntity != minecraft.player) {
                return;
            }

            String string = Fly.getMode();
            if ("Full".equals(string)) {
                livingEntity.setDeltaMovement(Fly.pendingVelX, Fly.pendingVelY, Fly.pendingVelZ);
            } else {
                Vec3 vec3 = livingEntity.getDeltaMovement();
                livingEntity.setDeltaMovement(
                        vec3.x * 0.91 + Fly.pendingVelX,
                        Fly.pendingVelY,
                        vec3.z * 0.91 + Fly.pendingVelZ);
            }

            Fly.hasPending = false;
        } catch (Throwable throwable) {
        }
    }

    public static boolean shouldCancelFallDamage(LivingEntity livingEntity) {
        try {
            return !Fly.isActive() ? false : livingEntity == Minecraft.getInstance().player;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static int getSwingDurationOverride(LivingEntity livingEntity) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || livingEntity != minecraft.player) {
                return -1;
            } else {
                return !Animations.shouldOverrideSwingSpeed()
                        ? -1
                        : Animations.getConfiguredSwingSpeed();
            }
        } catch (Throwable throwable) {
            return -1;
        }
    }

    public static float redirectElytraPitch(LivingEntity livingEntity) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity == minecraft.player
                    && LocalPlayerRotationState.silentActive
                    && MoveFix.shouldApplyRotationFix()) {
                return LocalPlayerRotationState.tickServerPitch;
            }
        } catch (Throwable throwable) {
        }

        return livingEntity.getXRot();
    }

    public static Vec3 redirectElytraLookVector(LivingEntity livingEntity) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity == minecraft.player
                    && LocalPlayerRotationState.silentActive
                    && MoveFix.shouldApplyRotationFix()) {
                return AimAssist.getRotationVector(
                        LocalPlayerRotationState.tickServerPitch,
                        LocalPlayerRotationState.tickServerYaw);
            }
        } catch (Throwable throwable) {
        }

        return livingEntity.getLookAngle();
    }

    public static Vec3 noSlowTravel(LivingEntity livingEntity, Vec3 vec3) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && livingEntity == minecraft.player) {
                Vec3 vec31 = vec3;
                if (Timer.isActive() && Timer.shouldNormalizeMovement()) {
                    float f = Timer.getMultiplier();
                    if (f > 0.0F && f != 1.0F) {
                        double d = 1.0 / f;
                        vec31 = new Vec3(vec31.x * d, vec31.y, vec31.z * d);
                    }
                }

                return !NoSlow.shouldSkipSlow(minecraft.player)
                        ? vec31
                        : new Vec3(vec31.x * 5.0, vec31.y, vec31.z * 5.0);
            } else {
                return vec3;
            }
        } catch (Throwable throwable) {
            return vec3;
        }
    }
}
