package dev.clarity.mixin;

import dev.clarity.modules.visual.Ambience;
import net.minecraft.client.ClientClockManager.ClientClockInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockInstance.class)
public abstract class ClockInstanceAmbienceMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void ambience$overrideClock(CallbackInfoReturnable callbackInfoReturnable) {
        long l = callbackInfoReturnable.getReturnValueJ();
        long m = Ambience.overrideClock(l, this);
        if (m != l) {
            callbackInfoReturnable.setReturnValue(m);
        }
    }
}
