package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public interface AnimationsHeldItemRendererInvoker {
    @Invoker("applyItemArmTransform")
    void cl$applyItemArmTransform(PoseStack poseStack, HumanoidArm humanoidArm, float f);

    @Invoker("applyItemSwingAnimation")
    void cl$applySwing(
            InteractionHand interactionHand,
            float f,
            PoseStack poseStack,
            SwingDescription swingDescription,
            int i,
            HumanoidArm humanoidArm);
}
