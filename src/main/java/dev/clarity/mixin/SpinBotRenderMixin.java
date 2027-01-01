package dev.clarity.mixin;

import dev.clarity.modules.movement.SpinBot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AvatarRenderer.class, priority = 5000)
public class SpinBotRenderMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$spinBotOverride(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        if (SpinBot.isClientMode()) {
            if (avatar == Minecraft.getInstance().player) {
                avatarRenderState.bodyRot = SpinBot.yaw(f);
                avatarRenderState.yRot = 0.0F;
            }
        }
    }
}
