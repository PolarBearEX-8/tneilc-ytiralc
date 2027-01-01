package dev.clarity.mixin;

import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectionMatrixBuffer.class)
public abstract class SkyShadersProjectionMixin {
    @Unique private static final Matrix4f clarity$tmp = new Matrix4f();

    @Unique
    private boolean clarity$isLevelBuffer() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.gameRenderer != null
                ? ((GameRendererSkyAccessor) minecraft.gameRenderer)
                                .clarity$getLevelProjectionMatrixBuffer()
                        == (Object) this
                : false;
    }

    @Inject(
            method =
                    "getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;",
            at = @At("HEAD"))
    private void clarity$captureMatrix(
            Matrix4f matrix4f, CallbackInfoReturnable callbackInfoReturnable) {
        if (matrix4f != null && this.clarity$isLevelBuffer()) {
            SkyShaderRenderer.captureProjection(matrix4f);
        }
    }

    @Inject(
            method =
                    "getBuffer(Lnet/minecraft/client/renderer/Projection;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;",
            at = @At("HEAD"))
    private void clarity$captureProjection(
            Projection projection, CallbackInfoReturnable callbackInfoReturnable) {
        if (projection != null) {
            if (this.clarity$isLevelBuffer()) {
                SkyShaderRenderer.captureProjection(projection.getMatrix(clarity$tmp));
            } else if (this.clarity$isHandBuffer()) {
                SkyShaderRenderer.captureHandProjection(projection.getMatrix(clarity$tmp));
            }
        }
    }

    @Unique
    private boolean clarity$isHandBuffer() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.gameRenderer != null
                ? ((GameRendererSkyAccessor) minecraft.gameRenderer)
                                .clarity$getHudProjectionMatrixBuffer()
                        == (Object) this
                : false;
    }
}
