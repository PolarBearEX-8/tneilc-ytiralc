package dev.clarity.mixin;

import dev.clarity.modules.visual.CameraTweaks;
import dev.clarity.modules.visual.SmoothCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 900)
public abstract class SmoothCameraMixin {
    @Shadow
    protected abstract void setRotation(float f, float g);

    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    public abstract float yRot();

    @Shadow
    public abstract float xRot();

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract boolean isDetached();

    @Shadow
    public abstract Entity entity();

    @Shadow
    public abstract float getCameraEntityPartialTicks(DeltaTracker deltaTracker);

    @Inject(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private void clarity$smoothCamera(float g, CallbackInfo callbackInfo) {
        if (!CameraTweaks.isActive()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                try {
                    float[] f = SmoothCamera.smooth(this.yRot(), this.xRot());
                    if (f != null) {
                        this.setRotation(f[0], f[1]);
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }

    @Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"))
    private void clarity$smoothCameraPosition(
            DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = this.entity();
        if (minecraft != null
                && minecraft.level != null
                && minecraft.player != null
                && entity != null
                && this.isDetached()) {
            try {
                Vec3 vec3 =
                        SmoothCamera.smoothPosition(
                                this.position(),
                                entity,
                                this.getCameraEntityPartialTicks(deltaTracker));
                if (vec3 != null) {
                    this.setPosition(vec3);
                }
            } catch (Throwable throwable) {
                SmoothCamera.smoothPosition(null, null, 0.0F);
            }
        } else {
            SmoothCamera.smoothPosition(null, null, 0.0F);
        }
    }
}
