package dev.clarity.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.clarity.modules.visual.World;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class SkyShadersLevelRendererMixin {
    @Inject(
            method =
                    "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V",
            at = @At("HEAD"))
    private void clarity$skyBeginFrame(
            GraphicsResourceAllocator graphicsResourceAllocator,
            boolean bl,
            CameraRenderState cameraRenderState,
            GpuBufferSlice gpuBufferSlice,
            boolean bl1,
            CallbackInfo callbackInfo) {
        SkyShaderRenderer.beginFrame(cameraRenderState.viewRotationMatrix, cameraRenderState);
        if (!StreamProofCameraState.insideStreamPass) {
            World.beforeTerrain();
        }
    }
}
