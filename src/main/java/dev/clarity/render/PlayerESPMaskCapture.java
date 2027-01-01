package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.GpuFormat;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.DrawTarget;
import dev.clarity.compat.MultiBufferSource;
import net.minecraft.client.Minecraft;

public final class PlayerESPMaskCapture {
    private static TextureTarget maskFbo;

    private PlayerESPMaskCapture() {}

    public static boolean ensureFramebuffers() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getWindow() != null) {
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            if (i > 0 && j > 0) {
                if (maskFbo == null || maskFbo.width != i || maskFbo.height != j) {
                    if (maskFbo != null) {
                        RawFramebufferUtil.invalidate();
                        maskFbo.destroyBuffers();
                    }

                    maskFbo = new TextureTarget("clarity_esp_mask", i, j, GpuFormat.RGBA8_UNORM, null);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void clearMask() {
        if (maskFbo != null) {
            if (RawFramebufferUtil.bindDirect(maskFbo)) {
                GLCompat.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GLCompat.clear(16384);
            }
        }
    }

    public static void beginMaskOverride(boolean bl) {
        if (maskFbo != null) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null) {
                MultiBufferSource.shared().endBatch();
            }

            if (!bl) {
                RenderTarget renderTarget =
                        minecraft != null ? minecraft.gameRenderer.mainRenderTarget() : null;
                if (renderTarget != null) {
                    RawFramebufferUtil.bindDirect(renderTarget);
                }
            }

            DrawTarget.set(maskFbo.getColorTextureView(), null);
        }
    }

    public static void endMaskOverride() {
        DrawTarget.clear();
    }

    public static TextureTarget getMaskFbo() {
        return maskFbo;
    }

    public static void dispose() {
        if (maskFbo != null) {
            RawFramebufferUtil.invalidate();
            maskFbo.destroyBuffers();
            maskFbo = null;
        }
    }
}
