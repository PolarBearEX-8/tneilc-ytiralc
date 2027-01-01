package dev.clarity.mixin;

import dev.clarity.modules.visual.Weather;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class RainTickMixin {
    @Inject(method = "tickWeatherEffects", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$hideRainParticles(CallbackInfo callbackInfo) {
        if (Weather.hideVanilla()) {
            callbackInfo.cancel();
        }
    }
}
