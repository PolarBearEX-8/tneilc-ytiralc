package dev.clarity.mixin;

import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PostPass.class)
public abstract class ShaderEspPostPassMixin {
    @Inject(
            method =
                    "lambda$addToFrame$1(Lcom/mojang/blaze3d/resource/ResourceHandle;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Ljava/util/Map;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$shaderEspOutlinePass(CallbackInfo callbackInfo) {
        if (ShaderEspRenderer.onOutlinePass(this)) {
            callbackInfo.cancel();
        }
    }
}
