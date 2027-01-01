package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WingsLayer.class)
public class EmoteWingsLayerMixin {
    @Unique private static boolean cl$pushed;

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"),
            require = 0)
    private void cl$emoteTorso(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            HumanoidRenderState humanoidRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        cl$pushed = false;

        try {
            if (PlayerModel.isModelState(humanoidRenderState)) {
                poseStack.pushPose();
                cl$pushed = PlayerModel.capeTransform(poseStack, humanoidRenderState.isCrouching);
                if (!cl$pushed) {
                    poseStack.popPose();
                }

                return;
            }

            if (!Emotes.isBodyState(humanoidRenderState)) {
                return;
            }

            poseStack.pushPose();
            cl$pushed = true;
            Emotes.torsoTransform(poseStack);
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("RETURN"),
            require = 0)
    private void cl$emotePop(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            HumanoidRenderState humanoidRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        if (cl$pushed) {
            poseStack.popPose();
            cl$pushed = false;
        }
    }
}
