package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.BoatSkins;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class BoatRiderMixin {
    @Inject(
            method =
                    "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"))
    private void cl$boatTilt(
            AvatarRenderState avatarRenderState,
            PoseStack poseStack,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        try {
            BoatSkins.tilt(avatarRenderState, poseStack);
        } catch (Throwable throwable) {
        }
    }
}
