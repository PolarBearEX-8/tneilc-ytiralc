package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.HitParticles;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.render.worldfx.BodyFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void cl$silentRotPitch(
            LivingEntity livingEntity,
            LivingEntityRenderState livingEntityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        if (livingEntity instanceof LocalPlayer) {
            if (livingEntity == Minecraft.getInstance().player) {
                if (ServerRotations.shouldApply()) {
                    if (AimAssist.hasSilentRotation()) {
                        livingEntityRenderState.xRot = ServerRotations.serverPitchLerp(f);
                    }
                }
            }
        }
    }

    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"),
            require = 0)
    private void cl$bodyFxNoDeathPose(
            LivingEntity livingEntity,
            LivingEntityRenderState livingEntityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        if (livingEntity != null && !Unload.isUnloaded()) {
            if (BodyFx.suppress(livingEntity.getId())) {
                livingEntityRenderState.deathTime = 0.0F;
                livingEntityRenderState.hasRedOverlay = false;
            }
        }
    }

    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"),
            require = 0)
    private void cl$noHurtFlash(
            LivingEntity livingEntity,
            LivingEntityRenderState livingEntityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (HitParticles.noHurtFlash()) {
                livingEntityRenderState.hasRedOverlay = false;
            }
        } catch (Throwable throwable) {
        }
    }
}
