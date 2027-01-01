package dev.clarity.mixin;

import dev.clarity.Unload;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Timer.class)
public class TimerMixin {
    @Shadow private long lastMs;
    @Shadow private long lastUiMs;

    @Inject(method = "advanceGameTime", at = @At("HEAD"))
    private void clarity$scaleGameTime(long l, CallbackInfoReturnable callbackInfoReturnable) {
        if (!Unload.isUnloaded()) {
            if (dev.clarity.modules.movement.Timer.isActive()) {
                float f = dev.clarity.modules.movement.Timer.getMultiplier();
                if (!(f <= 0.0F) && f != 1.0F) {
                    long m = l - this.lastMs;
                    long n = (long) ((float) m * f);
                    this.lastMs = l - n;
                }
            }
        }
    }

    @Inject(method = "advanceRealTime", at = @At("HEAD"))
    private void clarity$scaleRealTime(long l, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            if (dev.clarity.modules.movement.Timer.isActive()) {
                float f = dev.clarity.modules.movement.Timer.getMultiplier();
                if (!(f <= 0.0F) && f != 1.0F) {
                    long m = l - this.lastUiMs;
                    long n = (long) ((float) m * f);
                    this.lastUiMs = l - n;
                }
            }
        }
    }
}
