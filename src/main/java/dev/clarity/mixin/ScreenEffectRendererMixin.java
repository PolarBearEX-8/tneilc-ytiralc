package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.LowFire;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.render.lowfire.LowFireRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
    @Unique private static boolean clarity$lowered = false;

    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void clarity$noFire(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            TextureAtlasSprite textureAtlasSprite,
            CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelFire()) {
            callbackInfo.cancel();
        } else {
            if (LowFire.shader() && !LowFireRenderer.broken()) {
                LowFireRenderer.draw();
                callbackInfo.cancel();
            } else if (LowFire.active()) {
                poseStack.pushPose();
                poseStack.translate(0.0F, -LowFire.lowerBy(), 0.0F);
                clarity$lowered = true;
            }
        }
    }

    @Inject(method = "submitFire", at = @At("RETURN"))
    private static void clarity$lowFireDone(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            TextureAtlasSprite textureAtlasSprite,
            CallbackInfo callbackInfo) {
        if (clarity$lowered) {
            clarity$lowered = false;
            poseStack.popPose();
        }
    }

    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
    private void clarity$noTotemAnimation(
            PlayerRenderState playerRenderState,
            PoseStack poseStack,
            float f,
            SubmitNodeCollector submitNodeCollector,
            CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelTotemAnimation()) {
            callbackInfo.cancel();
        }
    }

    @WrapOperation(
            method = "renderItemActivationAnimation",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"),
            require = 0)
    private void clarity$totemDoll(
            ItemStackRenderState itemStackRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            int j,
            int k,
            Operation operation) {
        boolean bl = false;

        try {
            bl =
                    TotemDolls.pop(
                            Minecraft.getInstance().player.itemActivation().item(),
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
