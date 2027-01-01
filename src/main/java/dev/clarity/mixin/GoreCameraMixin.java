package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.script.Looks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class GoreCameraMixin {
    @Shadow private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    protected abstract void setRotation(float f, float g);

    @Inject(
            method = "update(Lnet/minecraft/client/DeltaTracker;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
                            shift = Shift.AFTER),
            require = 0)
    private void clarity$goreCutsceneCamera(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        try {
            if (Unload.isUnloaded()) {
                return;
            }

            if (!GoreFx.cameraActive()) {
                double[] d = Looks.camera(deltaTracker.getGameTimeDeltaPartialTick(false));
                if (d == null) {
                    return;
                }

                this.detached = true;
                this.setPosition(new Vec3(d[0], d[1], d[2]));
                this.setRotation((float) d[3], (float) d[4]);
                return;
            }

            this.detached = true;
            this.setPosition(GoreFx.cameraPos());
            this.setRotation(GoreFx.cameraYaw(), GoreFx.cameraPitch());
        } catch (Throwable throwable) {
        }
    }

    @Inject(method = "position", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$goreCutscenePosition(CallbackInfoReturnable callbackInfoReturnable) {
        try {
            if (Unload.isUnloaded()) {
                return;
            }

            if (GoreFx.cameraActive()) {
                callbackInfoReturnable.setReturnValue(GoreFx.cameraPos());
                return;
            }

            Vec3 vec3 = Looks.cameraPos();
            if (vec3 != null) {
                callbackInfoReturnable.setReturnValue(vec3);
            }
        } catch (Throwable throwable) {
        }
    }
}
