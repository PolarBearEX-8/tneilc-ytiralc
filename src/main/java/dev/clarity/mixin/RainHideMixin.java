package dev.clarity.mixin;

import dev.clarity.modules.visual.Weather;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public abstract class RainHideMixin {
    @Inject(
            method =
                    "render(Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;Lnet/minecraft/client/renderer/oit/OitStage;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$hideRain(CallbackInfo callbackInfo) {
        if (Weather.hideVanilla()) {
            callbackInfo.cancel();
        }
    }
}
