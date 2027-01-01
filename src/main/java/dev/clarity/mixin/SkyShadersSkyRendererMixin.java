package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class SkyShadersSkyRendererMixin {
    @Inject(
            method =
                    "renderSkyDisc(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector3fc;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$skyDisc(
            RenderPass renderPass, Vector3fc vector3fc, CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.tryRender(false)) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "renderEndSky(Lcom/mojang/renderpearl/api/commands/RenderPass;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$endSky(CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.tryRender(true)) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "renderSkyOccluder(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector4f;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$skyOccluder(CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.isActiveThisFrame()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "renderSunriseAndSunset(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FLorg/joml/Vector4fc;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$sunrise(
            RenderPass renderPass,
            PoseStack poseStack,
            float f,
            Vector4fc vector4fc,
            CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.isActiveThisFrame()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "renderSunMoonAndStars(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$sunMoonStars(
            RenderPass renderPass,
            PoseStack poseStack,
            float f,
            float g,
            float h,
            MoonPhase moonPhase,
            float i,
            float j,
            CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.isActiveThisFrame() && !SkyShaders.keepSunMoon()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "renderStars(Lcom/mojang/renderpearl/api/commands/RenderPass;FLcom/mojang/blaze3d/vertex/PoseStack;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$stars(
            RenderPass renderPass, float f, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.isActiveThisFrame()) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method =
                    "renderEndFlash(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$endFlash(
            RenderPass renderPass,
            PoseStack poseStack,
            float f,
            float g,
            float h,
            CallbackInfo callbackInfo) {
        if (SkyShaderRenderer.isActiveThisFrame()) {
            callbackInfo.cancel();
        }
    }
}
