package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.HeadlessKorblox;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.OutfitRenderer;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.cape.CapePhysics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public class CapeLayerMixin {
    @Unique private static final ModelPart cl$still = new ModelPart(List.of(), Map.of());
    @Unique private static boolean cl$emotePushed;

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true)
    private void cl$capePhysics(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        cl$emotePushed = false;
        boolean bl = false;

        try {
            if (Emotes.isBodyState(avatarRenderState)) {
                poseStack.pushPose();
                Emotes.torsoTransform(poseStack);
                cl$emotePushed = true;
            } else if (PlayerModel.isModelState(avatarRenderState)) {
                poseStack.pushPose();
                cl$emotePushed = true;
                bl = PlayerModel.capeTransform(poseStack, avatarRenderState.isCrouching);
                if (!bl) {
                    poseStack.popPose();
                    cl$emotePushed = false;
                }
            }
        } catch (Throwable throwable3) {
        }

        try {
            if (((RenderLayer) (Object) this).getParentModel() instanceof HumanoidModel humanoidModel
                    && !Emotes.isBodyState(avatarRenderState)) {
                OutfitRenderer.submit(
                        poseStack, submitNodeCollector, i, avatarRenderState, humanoidModel);
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (((RenderLayer) (Object) this).getParentModel() instanceof HumanoidModel humanoidModel2
                    && !Emotes.isBodyState(avatarRenderState)) {
                HeadlessKorblox.submit(
                        poseStack, submitNodeCollector, i, avatarRenderState, humanoidModel2);
            }
        } catch (Throwable throwable1) {
        }

        ModelPart modelPart = null;

        try {
            if (((RenderLayer) (Object) this).getParentModel() instanceof HumanoidModel humanoidModel1
                    && !Emotes.isBodyState(avatarRenderState)) {
                PoseCapture.setup(humanoidModel1, avatarRenderState);
                modelPart = bl ? cl$still : humanoidModel1.body;
            }
        } catch (Throwable throwable) {
        }

        if (CapePhysics.submit(poseStack, submitNodeCollector, i, avatarRenderState, modelPart)) {
            if (cl$emotePushed) {
                poseStack.popPose();
                cl$emotePushed = false;
            }

            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At("RETURN"))
    private void cl$emotePop(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        if (cl$emotePushed) {
            poseStack.popPose();
            cl$emotePushed = false;
        }
    }

    @Redirect(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at =
                    @At(
                            value = "FIELD",
                            target =
                                    "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;isInvisible:Z",
                            opcode = 180))
    private boolean cl$overtickGhostCape(AvatarRenderState avatarRenderState) {
        if (avatarRenderState.isInvisible
                && !Emotes.isBodyState(avatarRenderState)
                && !PlayerModel.isModelState(avatarRenderState)) {
            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            return overtick == null || !overtick.isGhostState(avatarRenderState);
        } else {
            return false;
        }
    }
}
