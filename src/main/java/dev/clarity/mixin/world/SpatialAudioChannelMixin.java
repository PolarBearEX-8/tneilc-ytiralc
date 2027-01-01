package dev.clarity.mixin.world;

import dev.clarity.audio.spatial.SourceState;
import dev.clarity.audio.spatial.SpatialAudioEngine;
import dev.clarity.audio.spatial.SpatialChannel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.blaze3d.audio.Channel")
public abstract class SpatialAudioChannelMixin implements SpatialChannel {
    @Unique private SourceState clarity$state;

    @Override
    public SourceState clarity$spatial() {
        SourceState sourceState = this.clarity$state;
        if (sourceState == null) {
            this.clarity$state = sourceState = SpatialAudioEngine.newState(this);
        }

        return sourceState;
    }

    @Inject(method = "setSelfPosition", at = @At("HEAD"), require = 0)
    private void clarity$position(Vec3 vec3, CallbackInfo callbackInfo) {
        SpatialAudioEngine.onPosition(this, vec3);
    }

    @Inject(method = "setRelative", at = @At("HEAD"), require = 0)
    private void clarity$relative(boolean bl, CallbackInfo callbackInfo) {
        SpatialAudioEngine.onRelative(this, bl);
    }

    @Inject(method = "linearAttenuation", at = @At("HEAD"), require = 0)
    private void clarity$linear(float f, CallbackInfo callbackInfo) {
        SpatialAudioEngine.onAttenuation(this, true);
    }

    @Inject(method = "disableAttenuation", at = @At("HEAD"), require = 0)
    private void clarity$noAttenuation(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onAttenuation(this, false);
    }

    @Inject(method = "play", at = @At("HEAD"), require = 0)
    private void clarity$play(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onStart(this);
    }

    @Inject(method = "updateStream", at = @At("HEAD"), require = 0)
    private void clarity$tick(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onChannelTick(this);
    }

    @Inject(method = "destroy", at = @At("HEAD"), require = 0)
    private void clarity$destroy(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onDestroy(this);
    }
}
