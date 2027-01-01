package dev.clarity.mixin.world;

import dev.clarity.render.glide.SlotMotion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GlideFrameMixin {
    @Inject(
            method = "extract(Lnet/minecraft/client/DeltaTracker;Z)V",
            at = @At("HEAD"),
            require = 0)
    private void clarity$glideFrame(
            DeltaTracker deltaTracker, boolean bl, CallbackInfo callbackInfo) {
        SlotMotion.nextFrame();
    }
}
