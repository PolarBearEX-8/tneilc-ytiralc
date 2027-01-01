package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.AnimationsRenderer;
import dev.clarity.render.FirstPersonHands;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class AnimationsHeldItemRendererMixin {
    @Redirect(
            method = "submitArmWithItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V",
                            ordinal = 4))
    private void cl$skipDefaultEquipOffset(
            FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer,
            PoseStack poseStack,
            HumanoidArm humanoidArm,
            float f) {
        if (!FirstPersonHands.replacesEquip(poseStack, humanoidArm)) {
            ((AnimationsHeldItemRendererInvoker) firstPersonHandsAndItemsRenderer)
                    .cl$applyItemArmTransform(poseStack, humanoidArm, f);
        }
    }

    @Redirect(
            method = "submitArmWithItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemSwingAnimation(Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity$SwingDescription;ILnet/minecraft/world/entity/HumanoidArm;)V",
                            ordinal = 1))
    private void cl$replaceSwing(
            FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer,
            InteractionHand interactionHand,
            float f,
            PoseStack poseStack,
            SwingDescription swingDescription,
            int i,
            HumanoidArm humanoidArm) {
        if (!AnimationsRenderer.replacesSwing(
                poseStack, interactionHand, swingDescription, humanoidArm, f)) {
            ((AnimationsHeldItemRendererInvoker) firstPersonHandsAndItemsRenderer)
                    .cl$applySwing(interactionHand, f, poseStack, swingDescription, i, humanoidArm);
        }
    }
}
