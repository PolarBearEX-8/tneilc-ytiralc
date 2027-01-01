package dev.clarity.mixin;

import dev.clarity.modules.visual.NoRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ExplosionParticleMixin {
    @Inject(method = "trackExplosionEffects", at = @At("HEAD"), cancellable = true)
    private void clarity$noTrackedExplosionParticles(
            Vec3 vec3, float f, int i, WeightedList weightedList, CallbackInfo callbackInfo) {
        if (NoRender.hideExplosionParticlesAt(vec3.x, vec3.y, vec3.z)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void clarity$noExplosionParticles(
            Entity entity,
            DamageSource damageSource,
            ExplosionDamageCalculator explosionDamageCalculator,
            double d,
            double e,
            double f,
            float g,
            boolean bl,
            ExplosionInteraction explosionInteraction,
            ParticleOptions particleOptions,
            ParticleOptions particleOptions1,
            WeightedList weightedList,
            Holder holder,
            CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelExplosionParticles()) {
            callbackInfo.cancel();
        }
    }
}
