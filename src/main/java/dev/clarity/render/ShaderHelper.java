package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.render.handshader.HandFx;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

public final class ShaderHelper {
    private static TextureTarget copyFbo;
    private static boolean initialized = false;
    private static int fsVao = 0;
    private static int fsVbo = 0;

    private ShaderHelper() {}

    public static boolean isInitialized() {
        return initialized;
    }

    public static void initShadersIfNeeded() {
        initialized = true;
    }

    public static void checkFramebuffers() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getWindow() != null) {
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            if (copyFbo != null && (copyFbo.width != i || copyFbo.height != j)) {
                RawFramebufferUtil.invalidate();
            }

            if (copyFbo == null || copyFbo.width != i || copyFbo.height != j) {
                if (copyFbo != null) {
                    copyFbo.destroyBuffers();
                }

                copyFbo =
                        new TextureTarget(
                                "clarity_hand_copy", i, j, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            }
        }
    }

    public static void render() {
        if (initialized) {
            String string = HandShaders.getShader();
            if (HandFx.handles(string)) {
                if (!HandFx.skipFrame(string)) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        Minecraft minecraft = Minecraft.getInstance();
                        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                        if (renderTarget != null && copyFbo != null) {
                            if (prepareShaderRender(renderTarget, copyFbo)) {
                                HandFx.render(string, renderTarget, copyFbo);
                                cleanupShaderRender();
                            }
                        }
                    } catch (Exception exception) {
                    }
                }
            }
        }
    }

    public static void captureBackground() {
        HandFx.captureBackground();
    }

    private static boolean prepareShaderRender(
            RenderTarget renderTarget, TextureTarget textureTarget) {
        if (textureTarget.width != renderTarget.width
                || textureTarget.height != renderTarget.height) {
            RawFramebufferUtil.clear(textureTarget);
            if (!RawFramebufferUtil.bindDirect(textureTarget)) {
                return false;
            }

            GLCompat.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GLCompat.clear(16640);
        }

        RawFramebufferUtil.copy(renderTarget, textureTarget, true);
        boolean bl = StreamProofOverlay.bindHandLayer(renderTarget);
        if (!bl && !RawFramebufferUtil.bindDirect(renderTarget)) {
            return false;
        }

        GLCompat.enableBlend();
        if (bl) {
            GLCompat.blendFuncSeparate(770, 771, 1, 771);
        } else {
            GLCompat.defaultBlendFunc();
        }

        GLCompat.disableDepthTest();
        return true;
    }

    private static void cleanupShaderRender() {
        GLCompat.activeTexture(33984);
        GLCompat.disableBlend();
        GLCompat.enableDepthTest();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameRenderer.mainRenderTarget() != null) {
            RawFramebufferUtil.bindDirect(minecraft.gameRenderer.mainRenderTarget());
        }
    }

    public static void drawFullScreenQuad() {
        RenderSystem.assertOnRenderThread();
        if (fsVao == 0) {
            fsVao = GL30.glGenVertexArrays();
            fsVbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(fsVao);
            GL15.glBindBuffer(34962, fsVbo);
            GL15.glBufferData(
                    34962,
                    new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                    35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
        } else {
            GL30.glBindVertexArray(fsVao);
        }

        GL11.glDrawArrays(4, 0, 3);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(34962, 0);
    }

    public static void disposeQuad() {
        if (fsVbo != 0) {
            GL15.glDeleteBuffers(fsVbo);
            fsVbo = 0;
        }

        if (fsVao != 0) {
            GL30.glDeleteVertexArrays(fsVao);
            fsVao = 0;
        }
    }
}
