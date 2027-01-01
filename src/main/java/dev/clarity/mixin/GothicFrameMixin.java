package dev.clarity.mixin;

import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GothicFrameMixin {
    @Inject(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    private void clarity$gothicArms(CallbackInfo callbackInfo) {
        GothicArms.frame();
    }
}
