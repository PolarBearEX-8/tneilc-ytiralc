package dev.clarity.mixin.world;

import dev.clarity.audio.spatial.SpatialAudioEngine;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class SpatialAudioSoundEngineMixin {
    @Inject(
            method =
                    "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
            at = @At("HEAD"),
            require = 0)
    private void clarity$starting(
            SoundInstance soundInstance, CallbackInfoReturnable callbackInfoReturnable) {
        SpatialAudioEngine.onPlay(soundInstance);
    }

    @Inject(
            method =
                    "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
            at = @At("RETURN"),
            require = 0)
    private void clarity$started(
            SoundInstance soundInstance, CallbackInfoReturnable callbackInfoReturnable) {
        SpatialAudioEngine.onPlayReturn(soundInstance);
    }
}
