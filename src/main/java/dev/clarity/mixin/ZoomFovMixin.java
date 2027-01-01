package dev.clarity.mixin;

import dev.clarity.modules.combat.CritGlide;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class ZoomFovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void cl$zoom(float f, CallbackInfoReturnable callbackInfoReturnable) {
        try {
            callbackInfoReturnable.setReturnValue(
                    GothicArms.fov(
                            Zoom.applyFov(
                                    CritGlide.fov(callbackInfoReturnable.getReturnValueF()))));
        } catch (Throwable throwable) {
        }
    }
}
