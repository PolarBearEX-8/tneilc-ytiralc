package dev.clarity.mixin;

import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getViewVector", at = @At("HEAD"), cancellable = true)
    private void cl$silentViewVector(float f, CallbackInfoReturnable callbackInfoReturnable) {
        if ((Object) this == Minecraft.getInstance().player && AimAssist.isActivelyTracking()) {
            callbackInfoReturnable.setReturnValue(
                    AimAssist.getRotationVector(
                            AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw()));
        }
    }

    @Inject(method = "getHeadLookAngle", at = @At("HEAD"), cancellable = true)
    private void cl$silentHeadLookAngle(CallbackInfoReturnable callbackInfoReturnable) {
        if ((Object) this == Minecraft.getInstance().player && AimAssist.isActivelyTracking()) {
            callbackInfoReturnable.setReturnValue(
                    AimAssist.getRotationVector(
                            AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw()));
        }
    }

    @Redirect(
            method = "moveRelative",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getYRot()F"))
    private float cl$redirectMovementYaw(Entity entity) {
        return entity == Minecraft.getInstance().player
                        && AimAssist.hasSilentRotation()
                        && MoveFix.shouldApplyRotationFix()
                ? AimAssist.getSilentServerYaw()
                : entity.getYRot();
    }
}
