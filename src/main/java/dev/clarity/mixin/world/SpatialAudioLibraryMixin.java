package dev.clarity.mixin.world;

import dev.clarity.audio.spatial.SpatialAudioEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.blaze3d.audio.Library")
public abstract class SpatialAudioLibraryMixin {
    @Inject(method = "init", at = @At("RETURN"), require = 0)
    private void clarity$opened(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onLibraryInit();
    }

    @Inject(method = "cleanup", at = @At("HEAD"), require = 0)
    private void clarity$closing(CallbackInfo callbackInfo) {
        SpatialAudioEngine.onLibraryCleanup();
    }
}
