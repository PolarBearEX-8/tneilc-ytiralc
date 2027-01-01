package dev.clarity.mixin;

import dev.clarity.modules.movement.Fly;
import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class FlyMixin {
    @Inject(method = "travel", at = @At("HEAD"))
    private void cl$flyNoGravity(Vec3 vec3, CallbackInfo callbackInfo) {
        if (Fly.isSteering()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && (Object) this == minecraft.player) {
                LivingEntity livingEntity = (LivingEntity) (Object) this;
                double d = livingEntity.getDeltaMovement().y;
                if (d < 0.0
                        && !Fly.isDip(d)
                        && !Fly.isJumpDown(minecraft)
                        && !Fly.isDescendDown(minecraft)) {
                    livingEntity.setDeltaMovement(
                            livingEntity.getDeltaMovement().x,
                            0.0,
                            livingEntity.getDeltaMovement().z);
                }
            }
        }
    }

    @Inject(method = "travel", at = @At("RETURN"))
    private void cl$flyApplyVelocity(Vec3 vec31, CallbackInfo callbackInfo) {
        if (Fly.isSteering() && Fly.hasPending) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && (Object) this == minecraft.player) {
                LivingEntity livingEntity = (LivingEntity) (Object) this;
                String string = Fly.getMode();
                if ("Full".equals(string)) {
                    livingEntity.setDeltaMovement(
                            Fly.pendingVelX, Fly.pendingVelY, Fly.pendingVelZ);
                } else {
                    Vec3 vec3 = livingEntity.getDeltaMovement();
                    livingEntity.setDeltaMovement(
                            vec3.x * 0.91 + Fly.pendingVelX,
                            Fly.pendingVelY,
                            vec3.z * 0.91 + Fly.pendingVelZ);
                }

                Fly.hasPending = false;
            }
        }
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void cl$flyNoFallDamage(
            double d,
            float f,
            DamageSource damageSource,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (Fly.isActive()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && (Object) this == minecraft.player) {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }
}
