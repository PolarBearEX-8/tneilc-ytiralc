package dev.clarity.mixin;

import dev.clarity.modules.visual.CameraTweaks;
import dev.clarity.modules.visual.SmoothCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraTweaksMixin {
    @Shadow private @Nullable Entity entity;

    @Shadow
    protected abstract void move(float f, float g, float h);

    @Shadow
    protected abstract float getMaxZoom(float f);

    @Shadow
    public abstract float yRot();

    @Shadow
    public abstract float xRot();

    @Shadow
    protected abstract void setRotation(float f, float g);

    @Inject(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"),
            cancellable = true)
    private void clarity$cameraTweaks(float k, CallbackInfo callbackInfo) {
        if (CameraTweaks.isActive()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && !minecraft.options.getCameraType().isFirstPerson()) {
                float f = 1.0F;
                if (this.entity instanceof LivingEntity livingEntity) {
                    f =
                            livingEntity.getScale()
                                    * (float)
                                            livingEntity.getAttributeValue(
                                                    Attributes.CAMERA_DISTANCE)
                                    / 4.0F;
                }

                if (this.entity != null
                        && this.entity.isPassenger()
                        && this.entity.getVehicle() instanceof LivingEntity livingEntity1) {
                    float i =
                            livingEntity1.getScale()
                                    * (float)
                                            livingEntity1.getAttributeValue(
                                                    Attributes.CAMERA_DISTANCE);
                    if (i / 4.0F > f) {
                        f = i / 4.0F;
                    }
                }

                float h =
                        CameraTweaks.customDistanceEnabled() ? CameraTweaks.customDistance() : 4.0F;
                float j = h * f;
                boolean bl = CameraTweaks.noCameraClip();
                this.move(bl ? -j : -this.getMaxZoom(j), 0.0F, 0.0F);
                if (SmoothCamera.isActive()) {
                    float[] g = SmoothCamera.smooth(this.yRot(), this.xRot());
                    if (g != null) {
                        this.setRotation(g[0], g[1]);
                    }
                }

                callbackInfo.cancel();
            }
        }
    }
}
