package dev.clarity.mixin;

import dev.clarity.modules.movement.NoSlow;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public class NoSlowPlayerMixin {
    @Inject(method = "isSlowDueToUsingItem", at = @At("HEAD"), cancellable = true)
    private void cl$keepSprinting(CallbackInfoReturnable callbackInfoReturnable) {
        if (NoSlow.fullSpeed()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "itemUseSpeedMultiplier", at = @At("HEAD"), cancellable = true)
    private void cl$keepSpeed(CallbackInfoReturnable callbackInfoReturnable) {
        if (NoSlow.fullSpeed()) {
            callbackInfoReturnable.setReturnValue(1.0F);
        }
    }

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void cl$beforeMovement(CallbackInfo callbackInfo) {
        NoSlow.beforeMovement();
    }
}
