package dev.clarity.mixin;

import dev.clarity.PerFrameEvents;
import dev.clarity.Unload;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.GLCompat;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.handshader.HandShaderConfig;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, priority = 1001)
public class GameRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void clarity$warmShaders(CallbackInfo callbackInfo) {
        ShaderWarmup.frame();
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    public void clarity$firePerFrame(CallbackInfo callbackInfo) {
        if (!StreamProofCameraState.insideStreamPass) {
            PerFrameEvents.fire();
        }
    }

    @Inject(
            method = "render3dHud",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
    public void beforeRenderHand(CallbackInfo callbackInfo) {
        if (StreamProofCameraState.insideStreamPass) {
            HandShaderConfig.enabled = false;
        } else if (Unload.isUnloaded()) {
            HandShaderConfig.enabled = false;
        } else {
            if (!ShaderHelper.isInitialized()) {
                ShaderHelper.initShadersIfNeeded();
            }

            HandShaders handShaders = HandShaders.INSTANCE;
            if (handShaders != null && handShaders.isEnabled()) {
                boolean bl = false;
                HandShaderConfig.enabled = bl;
                HandShaderConfig.applyToArm = bl && HandShaders.getGlowApplyToArm();
                HandShaderConfig.applyToItems = bl && HandShaders.getGlowApplyToItems();
                HandShaderConfig.color = HandShaders.getGlowColor();
                HandShaderConfig.opacity = HandShaders.getGlowOpacity();
                HandShaderConfig.textured = HandShaders.getGlowTextured();
                HandShaderConfig.fullbright = HandShaders.getGlowFullbright();
                HandShaderConfig.outline = HandShaders.getGlowOutline();
                HandShaderConfig.outlineColor = HandShaders.getGlowOutlineColor();
                HandShaderConfig.outlineWidth = HandShaders.getGlowOutlineWidth();
                HandShaderConfig.outlineGlow = HandShaders.getGlowBloom();
                HandShaderConfig.glowSpread = HandShaders.getGlowSpread();
                HandShaderConfig.antialiasing = HandShaders.getGlowAntialiasing();
                ShaderHelper.captureBackground();
            } else {
                HandShaderConfig.enabled = false;
            }
        }
    }

    @Inject(
            method = "render3dHud",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V",
                            shift = Shift.AFTER))
    public void afterRenderHand(CallbackInfo callbackInfo) {
        if (!StreamProofCameraState.insideStreamPass) {
            if (!Unload.isUnloaded()) {
                try {
                    WeaponModels.runHandLayer();
                } catch (Throwable throwable) {
                }

                HandShaders handShaders = HandShaders.INSTANCE;
                if (handShaders != null && handShaders.isEnabled()) {
                    if (GLCompat.isColorMaskForcedOff()) {
                        GLCompat.forceColorMaskOff(false);
                    }

                    ShaderHelper.checkFramebuffers();
                    handShaders.render();
                }
            }
        }
    }
}
