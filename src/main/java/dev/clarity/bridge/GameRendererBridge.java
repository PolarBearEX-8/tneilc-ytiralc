package dev.clarity.bridge;

import dev.clarity.PerFrameEvents;
import dev.clarity.Unload;
import dev.clarity.clickgui.ClickGuiRenderer;
import dev.clarity.clickgui.ClickGuiScreen;
import dev.clarity.clickgui.Gui3DRenderer;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.NoCameraEffects;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.GLCompat;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.handshader.HandShaderConfig;
import net.minecraft.client.Minecraft;

public final class GameRendererBridge {
    private GameRendererBridge() {}

    public static void onRenderHead() {
        try {
            ShaderWarmup.frame();
        } catch (Throwable throwable) {
        }
    }

    public static void onRenderLevelHead() {
        if (!StreamProofCameraState.insideStreamPass) {
            try {
                PerFrameEvents.fire();
            } catch (Throwable throwable) {
            }
        }
    }

    public static void beforeRenderHand() {
        try {
            if (StreamProofCameraState.insideStreamPass) {
                HandShaderConfig.enabled = false;
                return;
            }

            if (Unload.isUnloaded()) {
                HandShaderConfig.enabled = false;
                return;
            }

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
        } catch (Throwable throwable) {
        }
    }

    public static void afterRenderHand() {
        try {
            if (StreamProofCameraState.insideStreamPass) {
                return;
            }

            if (Unload.isUnloaded()) {
                return;
            }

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
        } catch (Throwable throwable1) {
        }
    }

    public static boolean shouldCancelBobHurt() {
        try {
            if (NoCameraEffects.noHurtCam()) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static boolean shouldCancelBobView() {
        try {
            return Cars.noBob();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean renderItemInHandHead(Object object) {
        try {
            if (Emotes.hidesHand()) {
                return true;
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (GothicArms.hidesHand()) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void captureClickGuiScene() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.gui.screen() instanceof ClickGuiScreen clickGuiScreen) {
                ClickGuiRenderer.captureScene(clickGuiScreen.gui());
            }
        } catch (Throwable throwable1) {
        }

        try {
            Gui3DRenderer.renderWorld();
        } catch (Throwable throwable) {
        }
    }

    public static void gothicArms() {
        try {
            GothicArms.frame();
        } catch (Throwable throwable) {
        }
    }

    public static void onRenderTail() {
        try {
            StreamProofOverlay.present();
        } catch (Throwable throwable) {
        }
    }
}
