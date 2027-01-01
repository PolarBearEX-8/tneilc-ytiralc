package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Inspect;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.ViewModel;
import dev.clarity.render.AnimationsRenderer;
import dev.clarity.render.FirstPersonHands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public final class ViewModelBridge {
    private static boolean pushed = false;

    private ViewModelBridge() {}

    public static boolean onRenderArmWithItemHead(
            InteractionHand interactionHand, float f, PoseStack poseStack) {
        pushed = false;

        try {
            if (Cars.hidesHands()) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        try {
            if (Inspect.hidesOffhand(interactionHand)) {
                return true;
            }

            boolean bl = Inspect.playing();
            boolean bl1 = ViewModel.isActive();
            if (!bl1 && !bl) {
                return false;
            }

            LocalPlayer localPlayer = Minecraft.getInstance().player;
            poseStack.pushPose();
            pushed = true;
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

            if (!bl1) {
                return false;
            }

            ViewModel viewModel = ViewModel.INSTANCE;
            if (viewModel == null) {
                return false;
            }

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
        } catch (Throwable throwable1) {
        }

        return false;
    }

    public static void onRenderArmWithItemReturn(PoseStack poseStack) {
        if (pushed) {
            try {
                poseStack.popPose();
            } catch (Throwable throwable) {
            }

            pushed = false;
        }
    }

    public static void handViewRenderItem(
            ItemStackRenderState itemStackRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            int j,
            int k,
            InteractionHand interactionHand,
            ItemStack itemStack,
            float f,
            float g) {
        boolean[] bl = new boolean[] {false};

        try {
            FirstPersonHands.submitItem(
                    () -> {
                        bl[0] = true;
                        itemStackRenderState.submit(poseStack, submitNodeCollector, i, j, k);
                    },
                    itemStack,
                    interactionHand,
                    f,
                    g,
                    poseStack,
                    submitNodeCollector,
                    i);
        } catch (Throwable throwable) {
            if (!bl[0]) {
                itemStackRenderState.submit(poseStack, submitNodeCollector, i, j, k);
            }
        }
    }

    public static void thrownDolls(Object object) {
        try {
            TotemDolls.ghosts((SubmitNodeCollector) object);
        } catch (Throwable throwable) {
        }
    }
}
