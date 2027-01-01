package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Inject(
            method =
                    "extractVisibleEntities(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V",
            at = @At("TAIL"))
    private void clarity$shaderEspExtract(
            Camera camera,
            Frustum frustum,
            DeltaTracker deltaTracker,
            LevelRenderState levelRenderState,
            CallbackInfo callbackInfo) {
        ShaderEspRenderer.afterExtract(levelRenderState);
    }

    @Inject(
            method =
                    "extractVisibleEntities(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V",
            at = @At("TAIL"))
    private void clarity$overtickGhostEntities(
            Camera camera,
            Frustum frustum,
            DeltaTracker deltaTracker,
            LevelRenderState levelRenderState,
            CallbackInfo callbackInfo) {
        if (!StreamProofCameraState.insideStreamPass) {
            try {
                PoseCapture.newFrame();
            } catch (Throwable throwable2) {
            }

            try {
                StreamProofOverlay.beginWorld();
            } catch (Throwable throwable1) {
            }

            if (!Unload.isUnloaded()) {
                try {
                    Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
                    if (overtick != null) {
                        overtick.addGhostRenderStates(
                                levelRenderState, deltaTracker.getGameTimeDeltaPartialTick(false));
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }
}
