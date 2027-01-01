package dev.clarity.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.visual.Tracers;
import dev.clarity.modules.visual.World;
import dev.clarity.nvg.LiquidGlass;
import dev.clarity.render.DrugsRenderer;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.MotionBlurRenderer;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.chams.ChamsHalo;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.fog.ShaderFogRenderer;
import dev.clarity.render.light.SpillRenderer;
import dev.clarity.render.sky.SkyLink;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.script.Looks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(
            method =
                    "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V",
            at = @At("RETURN"))
    private void clarity$onRenderReturn(
            GraphicsResourceAllocator graphicsResourceAllocator,
            boolean bl,
            CameraRenderState cameraRenderState,
            GpuBufferSlice gpuBufferSlice,
            boolean bl1,
            CallbackInfo callbackInfo) {
        if (!StreamProofCameraState.insideStreamPass) {
            if (!Unload.isUnloaded()) {
                StreamProofOverlay.captureCleanFrameIfNeeded();
                SkyShaderRenderer.drawDeferred();
                PoseStack poseStack = new PoseStack();
                poseStack.mulPose(cameraRenderState.viewRotationMatrix);
                float f =
                        Minecraft.getInstance()
                                .gameRenderer
                                .gameRenderState()
                                .levelRenderState
                                .worldPartialTicks;
                World.beforeComposite(f);
                WorldShaderRenderer.apply();
                ChamsHalo.lights();
                SpillRenderer.apply(f);
                SkyLink.apply();
                ShaderFogRenderer.apply(cameraRenderState.fogData.color);
                ChamsHalo.draw();
                EnvProbe.update();
                WorldRenderEvent.fire(poseStack, f);
                SkyLink.drawDust();
                ShaderFogRenderer.afterCosmetics();
                ShaderEspRenderer.afterWorldEffects();
                Tracers.drawOnTop(f);
                MotionBlurRenderer.apply();
                DrugsRenderer.apply();
                Looks.screen();
                LiquidGlass.captureScene();
            }
        }
    }
}
