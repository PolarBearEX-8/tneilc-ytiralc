package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Inspect;
import dev.clarity.modules.visual.ViewModel;
import dev.clarity.render.AnimationsRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class ViewModelMixin {
    @Unique private boolean clarity$pushed = false;

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void clarity$vmHead(
            PlayerRenderState playerRenderState,
            FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState,
            float k,
            float l,
            InteractionHand interactionHand,
            float m,
            ItemStack itemStack,
            float f,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int n,
            CallbackInfo callbackInfo) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        this.clarity$pushed = false;
        if (Cars.hidesHands()) {
            callbackInfo.cancel();
        } else if (Inspect.hidesOffhand(interactionHand)) {
            callbackInfo.cancel();
        } else {
            boolean bl = Inspect.playing();
            if (ViewModel.isActive() || bl) {
                poseStack.pushPose();
                this.clarity$pushed = true;
                if (bl && localPlayer != null) {
                    HumanoidArm humanoidArm = localPlayer.getMainArm();
                    HumanoidArm humanoidArm1 =
                            interactionHand == InteractionHand.MAIN_HAND
                                    ? humanoidArm
                                    : humanoidArm.getOpposite();
                    Inspect.applyHand(
                            poseStack,
                            interactionHand,
                            AnimationsRenderer.shouldAnimate(humanoidArm1) ? 0.0F : f);
                }

                if (ViewModel.isActive()) {
                    ViewModel viewModel = ViewModel.INSTANCE;
                    poseStack.translate(
                            viewModel.getPosX(interactionHand),
                            viewModel.getPosY(interactionHand),
                            viewModel.getPosZ(interactionHand));
                    poseStack.rotateDegrees(Axis.XP, viewModel.getRotX(interactionHand));
                    poseStack.rotateDegrees(Axis.YP, viewModel.getRotY(interactionHand));
                    poseStack.rotateDegrees(Axis.ZP, viewModel.getRotZ(interactionHand));
                    float j = viewModel.getScale(interactionHand);
                    if (localPlayer != null && j != 1.0F) {
                        HumanoidArm humanoidArm2 = localPlayer.getMainArm();
                        HumanoidArm humanoidArm3 =
                                interactionHand == InteractionHand.MAIN_HAND
                                        ? humanoidArm2
                                        : humanoidArm2.getOpposite();
                        float g = humanoidArm3 == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                        float h = AnimationsRenderer.shouldAnimate(humanoidArm3) ? 0.0F : f;
                        float i = -0.52F + h * -0.6F;
                        poseStack.translate(g * 0.56F, i, -0.72F);
                        poseStack.scale(j, j, j);
                        poseStack.translate(-g * 0.56F, -i, 0.72F);
                    } else {
                        poseStack.scale(j, j, j);
                    }
                }
            }
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void clarity$vmTail(
            PlayerRenderState playerRenderState,
            FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState,
            float f,
            float g,
            InteractionHand interactionHand,
            float h,
            ItemStack itemStack,
            float i,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int j,
            CallbackInfo callbackInfo) {
        if (this.clarity$pushed) {
            poseStack.popPose();
            this.clarity$pushed = false;
        }
    }
}
