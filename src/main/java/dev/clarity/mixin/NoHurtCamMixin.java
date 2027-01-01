package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.NoCameraEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class NoHurtCamMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void clarity$noHurtCam(
            CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (NoCameraEffects.noHurtCam()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$carNoBob(
            CameraRenderState cameraRenderState, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (Cars.noBob()) {
            callbackInfo.cancel();
        }
    }
}
