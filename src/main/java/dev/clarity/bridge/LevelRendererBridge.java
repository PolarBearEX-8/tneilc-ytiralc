package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.BlockOutline;
import dev.clarity.modules.visual.Tracers;
import dev.clarity.modules.visual.World;
import dev.clarity.nvg.LiquidGlass;
import dev.clarity.render.DrugsRenderer;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.MotionBlurRenderer;
import dev.clarity.render.PoseCapture;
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
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;

public final class LevelRendererBridge {
    private LevelRendererBridge() {}

    public static void onRenderLevelReturn(Object object) {
        try {
            if (StreamProofCameraState.insideStreamPass) {
                return;
            }
        } catch (Throwable throwable21) {
        }

        try {
            if (Unload.isUnloaded()) {
                return;
            }
        } catch (Throwable throwable20) {
        }

        try {
            StreamProofOverlay.captureCleanFrameIfNeeded();
        } catch (Throwable throwable19) {
        }

        try {
            SkyShaderRenderer.drawDeferred();
        } catch (Throwable throwable18) {
        }

        float f = 0.0F;

        try {
            f =
                    Minecraft.getInstance()
                            .gameRenderer
                            .gameRenderState()
                            .levelRenderState
                            .worldPartialTicks;
        } catch (Throwable throwable17) {
        }

        try {
            World.beforeComposite(f);
        } catch (Throwable throwable16) {
        }

        try {
            WorldShaderRenderer.apply();
        } catch (Throwable throwable15) {
        }

        try {
            ChamsHalo.lights();
        } catch (Throwable throwable14) {
        }

        try {
            SpillRenderer.apply(f);
        } catch (Throwable throwable13) {
        }

        try {
            SkyLink.apply();
        } catch (Throwable throwable12) {
        }

        try {
            ShaderFogRenderer.apply(((CameraRenderState) object).fogData.color);
        } catch (Throwable throwable11) {
        }

        try {
            ChamsHalo.draw();
        } catch (Throwable throwable10) {
        }

        try {
            EnvProbe.update();
        } catch (Throwable throwable9) {
        }

        try {
            PoseStack poseStack = new PoseStack();
            poseStack.mulPose(((CameraRenderState) object).viewRotationMatrix);
            WorldRenderEvent.fire(poseStack, f);
        } catch (Throwable throwable8) {
        }

        try {
            SkyLink.drawDust();
        } catch (Throwable throwable7) {
        }

        try {
            ShaderFogRenderer.afterCosmetics();
        } catch (Throwable throwable6) {
        }

        try {
            ShaderEspRenderer.afterWorldEffects();
        } catch (Throwable throwable5) {
        }

        try {
            Tracers.drawOnTop(f);
        } catch (Throwable throwable4) {
        }

        try {
            MotionBlurRenderer.apply();
        } catch (Throwable throwable3) {
        }

        try {
            DrugsRenderer.apply();
        } catch (Throwable throwable2) {
        }

        try {
            Looks.screen();
        } catch (Throwable throwable1) {
        }

        try {
            LiquidGlass.captureScene();
        } catch (Throwable throwable) {
        }
    }

    public static void onExtractVisibleEntitiesTail(Object object, float f) {
        boolean bl = false;

        try {
            bl = StreamProofCameraState.insideStreamPass;
        } catch (Throwable throwable5) {
        }

        if (!bl) {
            try {
                PoseCapture.newFrame();
            } catch (Throwable throwable4) {
            }

            try {
                StreamProofOverlay.beginWorld();
            } catch (Throwable throwable3) {
            }

            try {
                if (Unload.isUnloaded()) {
                    return;
                }
            } catch (Throwable throwable2) {
            }

            try {
                Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
                if (overtick != null) {
                    overtick.addGhostRenderStates((LevelRenderState) object, f);
                }
            } catch (Throwable throwable1) {
            }

            try {
                ShaderEspRenderer.afterExtract((LevelRenderState) object);
            } catch (Throwable throwable) {
            }
        }
    }

    public static void onMainPassTail() {
        try {
            ShaderEspRenderer.captureMask();
        } catch (Throwable throwable) {
        }
    }

    public static boolean blockOutlineRender(boolean bl) {
        try {
            return bl && !BlockOutline.active();
        } catch (Throwable throwable) {
            return bl;
        }
    }

    public static void onSkyBeginFrame(Object object) {
        try {
            CameraRenderState cameraRenderState = (CameraRenderState) object;
            SkyShaderRenderer.beginFrame(cameraRenderState.viewRotationMatrix, cameraRenderState);
        } catch (Throwable throwable1) {
        }

        try {
            if (!StreamProofCameraState.insideStreamPass) {
                World.beforeTerrain();
            }
        } catch (Throwable throwable) {
        }
    }
}
