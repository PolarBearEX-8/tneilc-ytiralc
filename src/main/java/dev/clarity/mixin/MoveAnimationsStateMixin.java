package dev.clarity.mixin;

import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.MoveAnimations;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.gothic.GothicCosmetics;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class MoveAnimationsStateMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$moveState(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            PoseCapture.link(avatar, avatarRenderState);
        } catch (Throwable throwable4) {
        }

        try {
            MoveAnimations.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable3) {
        }

        try {
            Cars.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable2) {
        }

        try {
            BoatSkins.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable1) {
        }

        try {
            GothicCosmetics.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable) {
        }
    }
}
