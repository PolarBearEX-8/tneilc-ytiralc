package dev.clarity.mixin;

import dev.clarity.modules.visual.GothicArms;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class GothicSwingMixin {
    @Inject(
            method =
                    "swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$gothicSwing(
            InteractionHand interactionHand,
            SwingAnimation swingAnimation,
            boolean bl,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (GothicArms.onSwing((LivingEntity) (Object) this)) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}
