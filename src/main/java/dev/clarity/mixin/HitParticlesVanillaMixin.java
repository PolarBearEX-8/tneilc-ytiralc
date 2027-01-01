package dev.clarity.mixin;

import dev.clarity.modules.visual.HitParticles;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class HitParticlesVanillaMixin {
    private static boolean clarity$isHitParticle(ParticleOptions particleOptions) {
        if (particleOptions == null) {
            return false;
        }

        var particleType = particleOptions.getType();
        return particleType == ParticleTypes.CRIT
                || particleType == ParticleTypes.ENCHANTED_HIT
                || particleType == ParticleTypes.SWEEP_ATTACK
                || particleType == ParticleTypes.DAMAGE_INDICATOR;
    }

    @Inject(
            method =
                    "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$hideHitEmitter(
            Entity entity, ParticleOptions particleOptions, CallbackInfo callbackInfo) {
        if (clarity$isHitParticle(particleOptions) && HitParticles.hideVanilla()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$hideHitEmitterTimed(
            Entity entity, ParticleOptions particleOptions, int i, CallbackInfo callbackInfo) {
        if (clarity$isHitParticle(particleOptions) && HitParticles.hideVanilla()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$hideHitParticle(
            ParticleOptions particleOptions,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (particleOptions != null) {
            var particleType = particleOptions.getType();
            if ((particleType == ParticleTypes.SWEEP_ATTACK
                            || particleType == ParticleTypes.DAMAGE_INDICATOR)
                    && HitParticles.hideVanilla()) {
                callbackInfoReturnable.setReturnValue(null);
            }
        }
    }
}
