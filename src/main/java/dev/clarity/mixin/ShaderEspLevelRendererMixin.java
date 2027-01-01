package dev.clarity.mixin;

import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class ShaderEspLevelRendererMixin {
    @Inject(method = "executeOutline", at = @At("RETURN"))
    private void clarity$shaderEspMainPassEnd(CallbackInfo callbackInfo) {
        ShaderEspRenderer.captureMask();
    }

    @Inject(method = "blitEntityOutline()V", at = @At("HEAD"), cancellable = true)
    private void clarity$shaderEspComposite(CallbackInfo callbackInfo) {
        if (ShaderEspRenderer.onDoEntityOutline()) {
            callbackInfo.cancel();
        }
    }
}
