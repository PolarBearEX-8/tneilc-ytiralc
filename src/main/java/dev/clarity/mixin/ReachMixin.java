package dev.clarity.mixin;

import dev.clarity.modules.combat.Reach;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class ReachMixin {
    @Inject(method = "blockInteractionRange", at = @At("HEAD"), cancellable = true)
    private void reach$blockRange(CallbackInfoReturnable callbackInfoReturnable) {
        if ((Object) this == Minecraft.getInstance().player) {
            float f = Reach.getBlockReach();
            if (f > 0.0F) {
                callbackInfoReturnable.setReturnValue((double) f);
            }
        }
    }

    @Inject(method = "entityInteractionRange", at = @At("HEAD"), cancellable = true)
    private void reach$entityRange(CallbackInfoReturnable callbackInfoReturnable) {
        if ((Object) this == Minecraft.getInstance().player) {
            float f = Reach.getEntityReach();
            if (f > 0.0F) {
                callbackInfoReturnable.setReturnValue((double) f);
            }
        }
    }
}
