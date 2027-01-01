package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArrowRenderer.class)
public abstract class GothicArrowMixin extends EntityRenderer {
    protected GothicArrowMixin(Context context) {
        super(context);
    }

    @Inject(
            method =
                    "submit(Lnet/minecraft/client/renderer/entity/state/ArrowRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$gothicArrow(
            ArrowRenderState arrowRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState,
            CallbackInfo callbackInfo) {
        boolean bl;
        try {
            bl = GothicArms.arrow(arrowRenderState, poseStack, submitNodeCollector);
        } catch (Throwable throwable) {
            bl = false;
        }

        if (bl) {
            super.submit(arrowRenderState, poseStack, submitNodeCollector, cameraRenderState);
            callbackInfo.cancel();
        }
    }
}
