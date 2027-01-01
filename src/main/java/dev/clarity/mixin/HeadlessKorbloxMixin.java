package dev.clarity.mixin;

import dev.clarity.modules.visual.HeadlessKorblox;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HeadlessKorbloxMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"),
            require = 0)
    private void clarity$headlessKorblox(
            HumanoidRenderState humanoidRenderState, CallbackInfo callbackInfo) {
        try {
            HeadlessKorblox.apply((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable) {
        }
    }
}
