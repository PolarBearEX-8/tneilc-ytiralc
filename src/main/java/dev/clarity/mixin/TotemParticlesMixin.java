package dev.clarity.mixin;

import dev.clarity.modules.visual.TotemPop;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public class TotemParticlesMixin {
    @Inject(
            method =
                    "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$hideTotemParticles(
            Entity entity, ParticleOptions particleOptions, int i, CallbackInfo callbackInfo) {
        if (particleOptions == ParticleTypes.TOTEM_OF_UNDYING && TotemPop.hideVanillaParticles()) {
            callbackInfo.cancel();
        }
    }
}
