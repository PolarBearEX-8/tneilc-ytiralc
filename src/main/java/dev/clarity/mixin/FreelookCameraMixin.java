package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.clarity.modules.visual.Freelook;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public class FreelookCameraMixin {
    @WrapOperation(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void cl$freelook(Camera camera, float f, float g, Operation operation) {
        if (Freelook.isActive()) {
            operation.call(new Object[] {camera, Freelook.yaw, Freelook.pitch});
        } else {
            operation.call(new Object[] {camera, GothicArms.yaw(f), GothicArms.pitch(g)});
        }
    }
}
