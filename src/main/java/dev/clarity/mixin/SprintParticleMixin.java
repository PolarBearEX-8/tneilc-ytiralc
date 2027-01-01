package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.modules.visual.PlayerTrails;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class SprintParticleMixin {
    @Inject(method = "spawnSprintParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$hideWalkParticles(CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            if (PlayerTrails.hideWalkParticles(this)) {
                callbackInfo.cancel();
            }
        }
    }
}
