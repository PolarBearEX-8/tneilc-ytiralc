package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.ChamsCollector;
import dev.clarity.render.ModelHands;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    private static final String SUBMIT =
            "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V";

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",
            at = @At("HEAD"))
    private void cl$heldItemsBegin(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            ArmedEntityRenderState armedEntityRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        ModelHands.active = false;
        ChamsCollector.inHeldItem = true;

        try {
            if (!PlayerModel.isModelState(armedEntityRenderState)
                    && !Emotes.isEmoteState(armedEntityRenderState)) {
                return;
            }

            EntityModel entityModel = ((RenderLayer) (Object) this).getParentModel();
            ModelPart modelPart = entityModel.root();
            ModelHands.right = modelPart.getChild("right_arm");
            ModelHands.left = modelPart.getChild("left_arm");
            ModelHands.active = true;
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void cl$weaponModels(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            ArmedEntityRenderState armedEntityRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        try {
            if (WeaponModels.hidesThirdPerson(armedEntityRenderState)) {
                ModelHands.active = false;
                ChamsCollector.inHeldItem = false;
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void cl$emoteItems(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            ArmedEntityRenderState armedEntityRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        try {
            if (Emotes.hidesItems(armedEntityRenderState)) {
                ModelHands.active = false;
                ChamsCollector.inHeldItem = false;
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",
            at = @At("RETURN"))
    private void cl$heldItemsEnd(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            ArmedEntityRenderState armedEntityRenderState,
            float f,
            float g,
            CallbackInfo callbackInfo) {
        ModelHands.active = false;
        ChamsCollector.inHeldItem = false;
    }

    @WrapOperation(
            method = "submitArmWithItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"),
            require = 0)
    private void cl$totemDolls(
            ItemStackRenderState itemStackRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            int j,
            int k,
            Operation operation,
            @Local(argsOnly = true) ArmedEntityRenderState armedEntityRenderState,
            @Local(argsOnly = true) ItemStack itemStack,
            @Local(argsOnly = true) HumanoidArm humanoidArm) {
        boolean bl = false;

        try {
            bl =
                    TotemDolls.thirdPerson(
                            armedEntityRenderState,
                            itemStack,
                            humanoidArm,
                            poseStack,
                            submitNodeCollector,
                            i);
        } catch (Throwable throwable) {
        }

        if (!bl) {
            operation.call(
                    new Object[] {itemStackRenderState, poseStack, submitNodeCollector, i, j, k});
        }
    }
}
