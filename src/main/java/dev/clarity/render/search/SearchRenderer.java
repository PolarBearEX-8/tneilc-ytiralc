package dev.clarity.render.search;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class SearchRenderer {
    public static final int INST = 7;
    private static Shader shader;
    private static boolean failed;
    private static int vao;
    private static int cubeVbo;
    private static int instVbo;
    private static int uploadedVersion = -1;
    private static int count;
    private static FloatBuffer buf;
    private static final Matrix4f vp = new Matrix4f();
    private static final float[] mat = new float[16];
    private static final long START = System.nanoTime();

    private SearchRenderer() {}

    public static void draw(
            float[] f, int i, int j, double d, double e, double g, SearchRenderer.Look look) {
        if (!failed && i > 0) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && SkyShaderRenderer.levelViewProjection(vp)) {
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (init()) {
                        GL30.glBindVertexArray(vao);
                        if (j != uploadedVersion) {
                            if (buf == null || buf.capacity() < i * 7) {
                                if (buf != null) {
                                    MemoryUtil.memFree(buf);
                                }

                                buf = MemoryUtil.memAllocFloat(Math.max(i * 7, 4096));
                            }

                            buf.clear();
                            buf.put(f, 0, i * 7).flip();
                            GL15.glBindBuffer(34962, instVbo);
                            GL15.glBufferData(34962, buf, 35044);
                            uploadedVersion = j;
                            count = i;
                        }

                        if (StreamProofOverlay.bindWorldLayer(renderTarget)
                                || RawFramebufferUtil.bindDirect(renderTarget)) {
                            GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                            GL11.glDisable(3089);
                            GL11.glDisable(2960);
                            GL11.glDisable(2884);
                            GL11.glDisable(2929);
                            GL11.glDepthMask(false);
                            GL11.glColorMask(true, true, true, true);
                            GL11.glEnable(3042);
                            GL14.glBlendFuncSeparate(1, 771, 1, 771);
                            GL14.glBlendEquation(32774);
                            GL13.glActiveTexture(33984);
                            int k = GL11.glGetInteger(35097);
                            GL11.glBindTexture(
                                    3553, RawFramebufferUtil.getDepthTextureId(renderTarget));
                            GL33.glBindSampler(0, 0);
                            shader.bind();
                            vp.get(mat);
                            shader.setUniformMatrix4f("uViewProj", mat);
                            shader.setUniform3f(
                                    "uAnchor",
                                    (float) (d - vec3.x),
                                    (float) (e - vec3.y),
                                    (float) (g - vec3.z));
                            shader.setUniform1f("uInflate", 0.004F);
                            shader.setUniform1i("uDepth", 0);
                            shader.setUniform2f("uScreen", renderTarget.width, renderTarget.height);
                            shader.setUniform1f("uFill", look.fill());
                            shader.setUniform1f("uLine", look.line());
                            shader.setUniform1f("uGlow", look.glow());
                            shader.setUniform1f("uThrough", look.through());
                            shader.setUniform1f(
                                    "uTime",
                                    (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0));
                            shader.setUniform1f("uPulse", look.pulse() ? 1.0F : 0.0F);
                            shader.setUniform1f("uRange", look.range());
                            GL31.glDrawArraysInstanced(4, 0, 36, count);
                            shader.unbind();
                            GL33.glBindSampler(0, k);
                            GL30.glBindVertexArray(0);
                        }
                    }
                } catch (Throwable throwable) {
                    failed = true;
                    Clarity.LOGGER.warn("[Clarity] search renderer failed", throwable);
                }
            }
        }
    }

    private static boolean init() {
        if (shader != null) {
            return true;
        }

        shader = new Shader("search", "search");
        vao = GL30.glGenVertexArrays();
        cubeVbo = GL15.glGenBuffers();
        instVbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        float[] f = new float[216];
        int[][] i =
                new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        int j = 0;

        for (int[] k : i) {
            int l = k[0] != 0 ? 0 : (k[1] != 0 ? 1 : 2);
            int m = (l + 1) % 3;
            int n = (l + 2) % 3;
            float[][] g =
                    new float[][] {
                        {0.0F, 0.0F},
                        {1.0F, 0.0F},
                        {1.0F, 1.0F},
                        {0.0F, 0.0F},
                        {1.0F, 1.0F},
                        {0.0F, 1.0F}
                    };

            for (float[] h : g) {
                float[] o = new float[3];
                o[l] = k[l] > 0 ? 1.0F : 0.0F;
                o[m] = h[0];
                o[n] = h[1];
                f[j++] = o[0];
                f[j++] = o[1];
                f[j++] = o[2];
                f[j++] = k[0];
                f[j++] = k[1];
                f[j++] = k[2];
            }
        }

        GL15.glBindBuffer(34962, cubeVbo);
        GL15.glBufferData(34962, f, 35044);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, 5126, false, 24, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, 5126, false, 24, 12L);
        GL15.glBindBuffer(34962, instVbo);
        GL15.glBufferData(34962, 16L, 35044);
        GL20.glEnableVertexAttribArray(2);
        GL20.glVertexAttribPointer(2, 3, 5126, false, 28, 0L);
        GL33.glVertexAttribDivisor(2, 1);
        GL20.glEnableVertexAttribArray(3);
        GL20.glVertexAttribPointer(3, 4, 5126, false, 28, 12L);
        GL33.glVertexAttribDivisor(3, 1);
        GL30.glBindVertexArray(0);
        return true;
    }

    public record Look(
            float fill, float line, float glow, float through, boolean pulse, float range) {}
}
