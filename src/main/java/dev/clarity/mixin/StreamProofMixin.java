package dev.clarity.mixin;

import dev.clarity.render.StreamProofOverlay;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class StreamProofMixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void clarity$streamProofPresent(CallbackInfo callbackInfo) {
        try {
            StreamProofOverlay.present();
        } catch (Throwable throwable) {
        }
    }
}
