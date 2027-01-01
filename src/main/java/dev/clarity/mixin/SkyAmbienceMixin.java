package dev.clarity.mixin;

import dev.clarity.modules.visual.Ambience;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class SkyAmbienceMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V",
            at = @At("TAIL"))
    private void ambience$overrideSkyColor(
            ClientLevel clientLevel,
            float n,
            Camera camera,
            SkyRenderState skyRenderState,
            CallbackInfo callbackInfo) {
        if (Ambience.isOverrideTimeEnabled()) {
            long l = Ambience.getOverriddenDayTime();
            float g = (float) l / 24000.0F;
            float h = g * 360.0F;
            float i = h * (float) (Math.PI / 180.0);
            skyRenderState.sunAngle = i;
            skyRenderState.moonAngle = i + (float) Math.PI;
            skyRenderState.starAngle = i;
        }

        WorldShaderRenderer.sunAngle = skyRenderState.sunAngle;
        WorldShaderRenderer.haveSun = true;
        if (Ambience.isOverrideSkyColourEnabled()) {
            float[] j = Ambience.getSkyColour();
            if (!Ambience.isSkyGradientEnabled()) {
                skyRenderState.skyColor = colour(j[0], j[1], j[2]);
            } else {
                float[] f = Ambience.getSkyGradientColour2();
                float k = camera.xRot();
                float m = (float) Math.max(0.0, Math.min(1.0, -k / 90.0));
                skyRenderState.skyColor =
                        colour(lerp(j[0], f[0], m), lerp(j[1], f[1], m), lerp(j[2], f[2], m));
            }
        }
    }

    private static Vector3f colour(float f, float g, float h) {
        return new Vector3f(
                Math.max(0.0F, Math.min(1.0F, f)),
                Math.max(0.0F, Math.min(1.0F, g)),
                Math.max(0.0F, Math.min(1.0F, h)));
    }

    private static float lerp(float f, float g, float h) {
        return f + (g - f) * h;
    }
}
