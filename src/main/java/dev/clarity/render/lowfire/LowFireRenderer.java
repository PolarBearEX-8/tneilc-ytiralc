package dev.clarity.render.lowfire;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.LowFire;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class LowFireRenderer {
    private static Shader shader;
    private static boolean failed;
    private static final long START = System.nanoTime();

    private LowFireRenderer() {}

    public static void draw() {
        if (!failed) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (shader == null) {
                        shader = new Shader("lowfire", "lowfire");
                    }

                    if (RawFramebufferUtil.bindDirect(renderTarget)) {
                        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                        GL11.glDisable(2929);
                        GL11.glDepthMask(false);
                        GL11.glDisable(2884);
                        GL11.glDisable(3089);
                        GL11.glDisable(2960);
                        GL11.glColorMask(true, true, true, true);
                        GL11.glEnable(3042);
                        GL14.glBlendFuncSeparate(1, 771, 1, 771);
                        GL14.glBlendEquation(32774);
                        shader.bind();
                        shader.setUniform1f(
                                "uTime", (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0));
                        shader.setUniform2f("uRes", renderTarget.width, renderTarget.height);
                        shader.setUniform1f("uHeight", LowFire.height());
                        shader.setUniform1f("uOpacity", LowFire.opacity());
                        shader.setUniform1f("uEmbers", LowFire.embers() ? 1.0F : 0.0F);
                        shader.setUniform1f("uCentre", LowFire.centre());
                        ShaderHelper.drawFullScreenQuad();
                        shader.unbind();
                    }
                } catch (Throwable throwable) {
                    failed = true;
                    Clarity.LOGGER.warn("[Clarity] Low Fire shader failed, using the game's flames", throwable);
                }
            }
        }
    }

    public static boolean broken() {
        return failed;
    }
}
