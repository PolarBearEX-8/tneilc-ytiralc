package dev.clarity.render.placefx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public final class PlaceFxRenderer {
    private static final int STRIDE = 12;
    private static Shader shader;
    private static boolean failed;
    private static int vao;
    private static int vbo;
    private static FloatBuffer buf;
    private static final Matrix4f vp = new Matrix4f();
    private static final float[] mat = new float[16];
    private static final int[][] FACES =
            new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private PlaceFxRenderer() {}

    public static void draw(List<AABB> list, float f, int i, int j, float g, boolean bl) {
        if (!failed && list != null && !list.isEmpty()) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && SkyShaderRenderer.levelViewProjection(vp)) {
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                int k = list.size() * 36 * 12;
                if (buf == null || buf.capacity() < k) {
                    if (buf != null) {
                        MemoryUtil.memFree(buf);
                    }

                    buf = MemoryUtil.memAllocFloat(Math.max(k, 3456));
                }

                buf.clear();
                float h = 0.003F;

                for (AABB aABB : (Iterable<AABB>) list) {
                    float l = (float) aABB.getXsize();
                    float m = (float) aABB.getYsize();
                    float n = (float) aABB.getZsize();
                    float[] o =
                            new float[] {
                                (float) (aABB.minX - vec3.x),
                                (float) (aABB.minY - vec3.y),
                                (float) (aABB.minZ - vec3.z)
                            };
                    float[] p = new float[] {l, m, n};

                    for (int[] q : FACES) {
                        int r = q[0] != 0 ? 0 : (q[1] != 0 ? 1 : 2);
                        int s = (r + 1) % 3;
                        int t = (r + 2) % 3;
                        float[][] u =
                                new float[][] {
                                    {0.0F, 0.0F},
                                    {1.0F, 0.0F},
                                    {1.0F, 1.0F},
                                    {0.0F, 0.0F},
                                    {1.0F, 1.0F},
                                    {0.0F, 1.0F}
                                };

                        for (float[] v : u) {
                            float[] w = new float[3];
                            w[r] = q[r] > 0 ? 1.0F : 0.0F;
                            w[s] = v[0];
                            w[t] = v[1];

                            for (int x = 0; x < 3; x++) {
                                buf.put(o[x] + w[x] * p[x] + (w[x] - 0.5F) * 2.0F * h);
                            }

                            buf.put(w[0]).put(w[1]).put(w[2]);
                            buf.put(q[0]).put(q[1]).put(q[2]);
                            buf.put(l).put(m).put(n);
                        }
                    }
                }

                buf.flip();

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (shader == null) {
                        shader = new Shader("placefx", "place");
                        vao = GL30.glGenVertexArrays();
                        vbo = GL15.glGenBuffers();
                        GL30.glBindVertexArray(vao);
                        GL15.glBindBuffer(34962, vbo);

                        for (int y = 0; y < 4; y++) {
                            GL20.glEnableVertexAttribArray(y);
                            GL20.glVertexAttribPointer(y, 3, 5126, false, 48, y * 12L);
                        }

                        GL30.glBindVertexArray(0);
                    }

                    if (StreamProofOverlay.bindWorldLayer(renderTarget)
                            || RawFramebufferUtil.bindDirect(renderTarget)) {
                        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                        GL11.glDisable(3089);
                        GL11.glDisable(2960);
                        GL11.glDisable(2884);
                        GL11.glEnable(2929);
                        GL11.glDepthFunc(518);
                        GL11.glDepthMask(false);
                        GL11.glColorMask(true, true, true, true);
                        GL11.glEnable(3042);
                        GL14.glBlendFuncSeparate(1, 771, 1, 771);
                        GL14.glBlendEquation(32774);
                        GL30.glBindVertexArray(vao);
                        GL15.glBindBuffer(34962, vbo);
                        GL15.glBufferData(34962, buf, 35040);
                        shader.bind();
                        vp.get(mat);
                        shader.setUniformMatrix4f("uViewProj", mat);
                        shader.setUniform1f("uT", f);
                        shader.setUniform3f(
                                "uColor",
                                (i >> 16 & 0xFF) / 255.0F,
                                (i >> 8 & 0xFF) / 255.0F,
                                (i & 0xFF) / 255.0F);
                        shader.setUniform3f(
                                "uCore",
                                (j >> 16 & 0xFF) / 255.0F,
                                (j >> 8 & 0xFF) / 255.0F,
                                (j & 0xFF) / 255.0F);
                        shader.setUniform1f("uStrength", g);
                        shader.setUniform1f("uGrid", bl ? 1.0F : 0.0F);
                        GL11.glDrawArrays(4, 0, list.size() * 36);
                        shader.unbind();
                        GL30.glBindVertexArray(0);
                    }
                } catch (Throwable throwable) {
                    failed = true;
                    Clarity.LOGGER.warn("[Clarity] place animation failed", throwable);
                }
            }
        }
    }
}
