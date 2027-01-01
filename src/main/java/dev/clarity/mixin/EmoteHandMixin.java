package dev.clarity.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class EmoteHandMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$emoteHidesHand(
            CameraRenderState cameraRenderState,
            PlayerRenderState playerRenderState,
            GpuTextureView gpuTextureView,
            CallbackInfo callbackInfo) {
        try {
            if (Emotes.hidesHand() || GothicArms.hidesHand()) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }
}
