package dev.clarity.mixin;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.movement.Speed;
import dev.clarity.modules.movement.Timer;
import dev.clarity.modules.visual.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @ModifyArg(
            method = "jumpFromGround",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 cl$adjustSprintJumpVelocity(Vec3 vec3) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && (Object) this == minecraft.player) {
            Vec3 vec31 = vec3;
            if (Timer.isActive() && Timer.shouldNormalizeMovement()) {
                float f = Timer.getMultiplier();
                if (f > 0.0F && f != 1.0F) {
                    double d = 1.0 / f;
                    vec31 = new Vec3(vec31.x * d, vec31.y, vec31.z * d);
                }
            }

            if (LocalPlayerRotationState.silentActive && MoveFix.shouldApplyRotationFix()) {
                double i = Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z);
                if (i < 1.0E-6) {
                    return vec31;
                }

                float g = LocalPlayerRotationState.tickServerYaw * (float) (Math.PI / 180.0);
                double e = Mth.sin(g) * -1.0 * i;
                double h = Mth.cos(g) * i;
                return new Vec3(e, vec31.y, h);
            } else {
                return vec31;
            }
        } else {
            return vec3;
        }
    }

    @Redirect(
            method = "updateFallFlyingMovement",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F"))
    private float cl$redirectElytraPitch(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        return livingEntity == minecraft.player
                        && LocalPlayerRotationState.silentActive
                        && MoveFix.shouldApplyRotationFix()
                ? LocalPlayerRotationState.tickServerPitch
                : livingEntity.getXRot();
    }

    @Redirect(
            method = "updateFallFlyingMovement",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cl$redirectElytraLookVector(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        return livingEntity == minecraft.player
                        && LocalPlayerRotationState.silentActive
                        && MoveFix.shouldApplyRotationFix()
                ? AimAssist.getRotationVector(
                        LocalPlayerRotationState.tickServerPitch,
                        LocalPlayerRotationState.tickServerYaw)
                : livingEntity.getLookAngle();
    }

    @Inject(method = "getModifiedSwingDuration", at = @At("HEAD"), cancellable = true)
    private void cl$overrideSwingDuration(CallbackInfoReturnable callbackInfoReturnable) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && (Object) this == minecraft.player) {
            if (Animations.shouldOverrideSwingSpeed()) {
                callbackInfoReturnable.setReturnValue(Animations.getConfiguredSwingSpeed());
            }
        }
    }

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 cl$noSlowTravel(Vec3 vec3) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && (Object) this == minecraft.player) {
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
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void cl$speedBeforeTravel(Vec3 vec3, CallbackInfo callbackInfo) {
        if ((Object) this instanceof LocalPlayer localPlayer && Speed.beforeTravel(localPlayer, vec3)) {
            callbackInfo.cancel();
        }
    }
}
