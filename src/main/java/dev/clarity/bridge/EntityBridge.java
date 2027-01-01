package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.AntiPush;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.PlayerTrails;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.worldfx.BodyFx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public final class EntityBridge {
    private EntityBridge() {}

    public static boolean onPush(Entity entity) {
        try {
            if (!AntiPush.shouldCancel()) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.player == null ? false : entity == minecraft.player;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static Vec3 getViewVectorOverride(Entity entity, float f) {
        try {
            if (entity != Minecraft.getInstance().player) {
                return null;
            } else {
                return !AimAssist.isActivelyTracking()
                        ? null
                        : AimAssist.getRotationVector(
                                AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw());
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static Vec3 getHeadLookAngleOverride(Entity entity) {
        try {
            if (entity != Minecraft.getInstance().player) {
                return null;
            } else {
                return !AimAssist.isActivelyTracking()
                        ? null
                        : AimAssist.getRotationVector(
                                AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw());
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static float redirectMovementYaw(Entity entity) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (entity == minecraft.player
                    && AimAssist.hasSilentRotation()
                    && MoveFix.shouldApplyRotationFix()) {
                return AimAssist.getSilentServerYaw();
            }
        } catch (Throwable throwable) {
        }

        return entity.getYRot();
    }

    public static float getEyeHeightOverride(Entity entity) {
        try {
            if (entity != Minecraft.getInstance().player) {
                return -1.0F;
            }

            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            return overtick != null && overtick.isEnabled() && overtick.isElytraStopHeld()
                    ? entity.getEyeHeight(Pose.STANDING)
                    : -1.0F;
        } catch (Throwable throwable) {
            return -1.0F;
        }
    }

    public static boolean hideSprintParticle(Object object) {
        try {
            return PlayerTrails.hideWalkParticles(object);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean noPoof(Object object) {
        try {
            if (Unload.isUnloaded()) {
                return false;
            }

            int i = ((LivingEntity) object).getId();
            return BodyFx.suppress(i) || ShaderEspRenderer.isHidden(i);
        } catch (Throwable throwable) {
            return false;
        }
    }
}
