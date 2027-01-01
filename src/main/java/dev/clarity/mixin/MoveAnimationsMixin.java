package dev.clarity.mixin;

import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.MoveAnimations;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.gothic.GothicCosmetics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class MoveAnimationsMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"))
    private void cl$moveAnimations(
            HumanoidRenderState humanoidRenderState, CallbackInfo callbackInfo) {
        try {
            MoveAnimations.apply((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable4) {
        }

        try {
            Cars.pose((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable3) {
        }

        try {
            BoatSkins.pose((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable2) {
        }

        try {
            WeaponModels.pose((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable1) {
        }

        try {
            GothicCosmetics.pose((HumanoidModel) (Object) this, humanoidRenderState);
        } catch (Throwable throwable) {
        }
    }
}
