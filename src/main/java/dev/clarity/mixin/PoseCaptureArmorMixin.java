package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.PoseCapture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public class PoseCaptureArmorMixin {
    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"),
            require = 0)
    private void clarity$capturePose(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            HumanoidRenderState humanoidRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        try {
            if (((RenderLayer) (Object) this).getParentModel() instanceof HumanoidModel humanoidModel) {
                PoseCapture.capture(humanoidRenderState, poseStack, humanoidModel);
            }
        } catch (Throwable throwable) {
        }
    }
}
