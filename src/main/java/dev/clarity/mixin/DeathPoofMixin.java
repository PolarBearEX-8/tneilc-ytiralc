package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.worldfx.BodyFx;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class DeathPoofMixin {
    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$noPoof(CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            int i = ((LivingEntity) (Object) this).getId();
            if (BodyFx.suppress(i) || ShaderEspRenderer.isHidden(i)) {
                callbackInfo.cancel();
            }
        }
    }
}
