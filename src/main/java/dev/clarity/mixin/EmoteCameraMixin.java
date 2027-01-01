package dev.clarity.mixin;

import dev.clarity.modules.visual.Emotes;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class EmoteCameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    public abstract Vec3 position();

    @Inject(
            method = "update(Lnet/minecraft/client/DeltaTracker;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
                            shift = Shift.AFTER),
            require = 0)
    private void clarity$emoteCamera(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        try {
            Vec3 vec3 = Emotes.cameraOffset();
            if (vec3 != null) {
                this.setPosition(this.position().add(vec3));
            }
        } catch (Throwable throwable) {
        }
    }
}
