package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.render.FirstPersonHands;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class HandViewMixin {
    @WrapOperation(
            method = "submitArmWithItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void cl$handView(
            ItemStackRenderState itemStackRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            int j,
            int k,
            Operation operation,
            @Local(argsOnly = true) InteractionHand interactionHand,
            @Local(argsOnly = true) ItemStack itemStack,
            @Local(argsOnly = true, ordinal = 2) float f,
            @Local(argsOnly = true, ordinal = 3) float g) {
        FirstPersonHands.submitItem(
                () ->
                        operation.call(
                                new Object[] {
                                    itemStackRenderState, poseStack, submitNodeCollector, i, j, k
                                }),
                itemStack,
                interactionHand,
                f,
                g,
                poseStack,
                submitNodeCollector,
                i);
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"), require = 0)
    private void cl$thrownDolls(
            float f,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            PlayerRenderState playerRenderState,
            FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState,
            CallbackInfo callbackInfo) {
        try {
            TotemDolls.ghosts(submitNodeCollector);
        } catch (Throwable throwable) {
        }
    }
}
