package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.ItemPhysics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemPhysicsRendererMixin extends EntityRenderer {
    protected ItemPhysicsRendererMixin(Context context) {
        super(context);
    }

    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"),
            require = 0)
    private void clarity$physicsExtract(
            ItemEntity itemEntity,
            ItemEntityRenderState itemEntityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            ItemPhysics.extract(itemEntity, itemEntityRenderState);
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$physicsSubmit(
            ItemEntityRenderState itemEntityRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState,
            CallbackInfo callbackInfo) {
        boolean bl;
        try {
            bl = ItemPhysics.submit(itemEntityRenderState, poseStack, submitNodeCollector);
        } catch (Throwable throwable) {
            bl = false;
        }

        if (bl) {
            super.submit(itemEntityRenderState, poseStack, submitNodeCollector, cameraRenderState);
            callbackInfo.cancel();
        }
    }
}
