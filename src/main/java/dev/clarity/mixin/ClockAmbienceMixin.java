package dev.clarity.mixin;

import dev.clarity.modules.visual.Ambience;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.class)
public abstract class ClockAmbienceMixin {
    @Inject(
            method =
                    "getInstance(Lnet/minecraft/core/Holder;)Lnet/minecraft/client/ClientClockManager$ClientClockInstance;",
            at = @At("RETURN"))
    private void ambience$noteClock(Holder holder, CallbackInfoReturnable callbackInfoReturnable) {
        Ambience.noteClock(callbackInfoReturnable.getReturnValue(), holder);
    }
}
