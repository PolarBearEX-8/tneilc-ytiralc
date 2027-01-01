package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.HandView;
import dev.clarity.modules.visual.Inspect;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.WeaponModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;

public final class FirstPersonHands {
    private FirstPersonHands() {}

    public static boolean replacesEquip(PoseStack poseStack, HumanoidArm humanoidArm) {
        if (!AnimationsRenderer.shouldAnimate(humanoidArm)) {
            return false;
        } else {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            SwingDescription swingDescription = localPlayer.getCurrentSwing();
            if (swingDescription != null && swingDescription.hand() == InteractionHand.MAIN_HAND) {
                return swingDescription.animation().type() == SwingAnimationType.WHACK;
            } else {
                return localPlayer.getMainHandItem().getAttackAnimation().type()
                                != SwingAnimationType.WHACK
                        ? false
                        : AnimationsRenderer.apply(poseStack, humanoidArm, 0.0F);
            }
        }
    }

    public static void renderItem(
            LivingEntity livingEntity,
            ItemStack itemStack,
            ItemDisplayContext itemDisplayContext,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        if (!itemStack.isEmpty()) {
            ItemStackRenderState itemStackRenderState = new ItemStackRenderState();
            Minecraft.getInstance()
                    .getItemModelResolver()
                    .updateForTopItem(
                            itemStackRenderState,
                            itemStack,
                            itemDisplayContext,
                            livingEntity.level(),
                            livingEntity,
                            livingEntity.getId() + itemDisplayContext.ordinal());
            itemStackRenderState.submit(
                    poseStack, submitNodeCollector, i, OverlayTexture.NO_OVERLAY, 0);
        }
    }

    public static void submitItem(
            Runnable runnable,
            ItemStack itemStack,
            InteractionHand interactionHand,
            float f,
            float g,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null) {
            runnable.run();
        } else {
            try {
                if (WeaponModels.hidesFirstPerson(localPlayer, interactionHand)) {
                    return;
                }
            } catch (Throwable throwable2) {
            }

            HandView.Renderer renderer =
                    (livingEntity,
                            itemStack1,
                            itemDisplayContext1,
                            poseStack1,
                            submitNodeCollector1,
                            j) -> {
                        if (!doll(
                                localPlayer,
                                interactionHand,
                                itemStack1,
                                itemDisplayContext1,
                                poseStack1,
                                submitNodeCollector1,
                                j)) {
                            renderItem(
                                    livingEntity,
                                    itemStack1,
                                    itemDisplayContext1,
                                    poseStack1,
                                    submitNodeCollector1,
                                    j);
                        }
                    };
            HumanoidArm humanoidArm =
                    interactionHand == InteractionHand.MAIN_HAND
                            ? localPlayer.getMainArm()
                            : localPlayer.getMainArm().getOpposite();
            ItemDisplayContext itemDisplayContext =
                    humanoidArm == HumanoidArm.RIGHT
                            ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                            : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            boolean bl = false;

            try {
                bl =
                        HandView.render(
                                minecraft.getEntityRenderDispatcher(),
                                renderer,
                                localPlayer,
                                interactionHand,
                                itemStack,
                                itemDisplayContext,
                                poseStack,
                                submitNodeCollector,
                                i,
                                f,
                                g);
            } catch (Throwable throwable1) {
            }

            if (!bl) {
                try {
                    Inspect.applyItem(poseStack, interactionHand);
                } catch (Throwable throwable) {
                }

                if (!doll(
                        localPlayer,
                        interactionHand,
                        itemStack,
                        itemDisplayContext,
                        poseStack,
                        submitNodeCollector,
                        i)) {
                    runnable.run();
                }
            }
        }
    }

    private static boolean doll(
            AbstractClientPlayer abstractClientPlayer,
            InteractionHand interactionHand,
            ItemStack itemStack,
            ItemDisplayContext itemDisplayContext,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        try {
            return TotemDolls.firstPerson(
                    abstractClientPlayer,
                    interactionHand,
                    itemStack,
                    itemDisplayContext,
                    poseStack,
                    submitNodeCollector,
                    i);
        } catch (Throwable throwable) {
            return false;
        }
    }
}
