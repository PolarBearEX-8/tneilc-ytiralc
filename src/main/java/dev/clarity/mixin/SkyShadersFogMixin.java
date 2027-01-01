package dev.clarity.mixin;

import dev.clarity.modules.visual.Ambience;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class SkyShadersFogMixin {
    @Inject(
            method =
                    "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;Z)Lnet/minecraft/client/renderer/fog/FogData;",
            at = @At("RETURN"))
    private void clarity$skyFog(
            Camera camera,
            int j,
            DeltaTracker deltaTracker,
            float k,
            ClientLevel clientLevel,
            boolean bl,
            CallbackInfoReturnable callbackInfoReturnable) {
        FogData fogData = (FogData) callbackInfoReturnable.getReturnValue();
        if (fogData != null && fogData.color != null) {
            if (SkyShaders.matchFog() && SkyShaderRenderer.wasActiveLastFrame()) {
                if (!Ambience.isOverrideFogColourEnabled()) {
                    String string = SkyShaders.preset();
                    float[][] f = SkyShaders.colors();
                    float[] g = SkyShaders.horizon(string, f[0], f[1]);
                    fogData.color.set(g[0], g[1], g[2], fogData.color.w);
                    if ("Fog".equals(string)) {
                        float h = SkyShaders.fogDistance();
                        float i = h * 0.04F;
                        fogData.environmentalStart = Math.min(fogData.environmentalStart, i);
                        fogData.environmentalEnd = Math.min(fogData.environmentalEnd, h);
                        fogData.renderDistanceStart = Math.min(fogData.renderDistanceStart, i);
                        fogData.renderDistanceEnd = Math.min(fogData.renderDistanceEnd, h);
                        fogData.cloudEnd = Math.min(fogData.cloudEnd, h);
                    }
                }
            }
        }
    }
}
