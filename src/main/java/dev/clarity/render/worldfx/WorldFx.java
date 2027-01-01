package dev.clarity.render.worldfx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import dev.clarity.Clarity;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector4d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class WorldFx {
    public static final String TRAIL = "trail";
    public static final String RING = "jumpring";
    public static final String WEATHER = "weather";
    public static final String BURST = "burst";
    public static final String AURA_PARTICLES = "aurap";
    public static final String TARGET = "target";
    public static final String AURA = "aura";
    public static final String KILL = "killfx";
    public static final String BEATS = "beats";
    public static final String CORPSE = "corpse";
    public static final String BODY = "bodyfx";
    public static final String BODY_PARTS = "bodyparts";
    public static final String BODY3D = "body3d";
    public static final String BODY3D_PARTS = "body3dparts";
    public static final String STATUE = "statue";
    public static final String LYRICS = "lyricsworld";
    public static final String TRAIL_FX = "trailfx";
    public static final String TARGET_FX = "targetfx";
    public static final String AMBIENT = "ambientfx";
    public static final String RAIN = "rainfx";
    public static final String WEATHER_FX = "weatherfx";
    public static final String SDF_COSMETIC = "sdfcos";
    public static final String TOTEM_FX = "totemfx";
    public static final String CHINA_HAT = "chinahat";
    public static final String GORE = "gore";
    private static final int FLOATS = 11;
    private static FloatBuffer buf = MemoryUtil.memAllocFloat(67584);
    private static int verts = 0;
    private static final Map<String, Shader> shaders = new HashMap<>();
    private static final Set<String> failed = new HashSet<>();
    private static final Set<String> loggedFlush = new HashSet<>();
    private static int vao = 0;
    private static int vbo = 0;
    private static final Matrix4f viewProj = new Matrix4f();
    private static final Matrix4d VIEW_INV = new Matrix4d();
    private static final Vector4d EYE = new Vector4d();
    private static final float[] mat = new float[16];
    private static final float[] axR = new float[3];
    private static final float[] axU = new float[3];
    private static final float[] axF = new float[3];
    private static int emptyVao = 0;
    public static Matrix4f viewOverride;
    private static float[] tilt = null;
    private static float tpx;
    private static float tpy;
    private static float tpz;
    private static int linearSampler = 0;
    private static int nearestSampler = 0;

    private WorldFx() {}

    public static void begin() {
        buf.clear();
        verts = 0;
    }

    public static boolean isEmpty() {
        return verts == 0;
    }

    public static void setTilt(float[] f, double[] d) {
        if (f != null && d != null) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            tilt = f;
            tpx = (float) (d[0] - vec3.x);
            tpy = (float) (d[1] - vec3.y);
            tpz = (float) (d[2] - vec3.z);
        } else {
            tilt = null;
        }
    }

    public static void vertex(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p) {
        float[] q = tilt;
        if (q != null) {
            float r = f - tpx;
            float s = g - tpy;
            float t = h - tpz;
            f = tpx + q[0] * r + q[1] * s + q[2] * t;
            g = tpy + q[3] * r + q[4] * s + q[5] * t;
            h = tpz + q[6] * r + q[7] * s + q[8] * t;
        }

        if (buf.remaining() < 11) {
            buf = MemoryUtil.memRealloc(buf, buf.capacity() * 2);
        }

        buf.put(f).put(g).put(h).put(i).put(j).put(k).put(l).put(m).put(n).put(o).put(p);
        verts++;
    }

    public static void flushTextured(String string, boolean bl, int i, Consumer<Shader> consumer) {
        flushTextured(string, bl, false, i, false, consumer);
    }

    public static void flushTextured(
            String string, boolean bl, boolean bl1, int i, boolean bl2, Consumer<Shader> consumer) {
        if (i != 0 && verts != 0) {
            int j = 0;

            try {
                GlStateManager._activeTexture(33984);
                j = GL11.glGetInteger(35097);
                int k = GL11.glGetInteger(32873);
                if (linearSampler == 0) {
                    linearSampler = GL33.glGenSamplers();
                    GL33.glSamplerParameteri(linearSampler, 10241, 9729);
                    GL33.glSamplerParameteri(linearSampler, 10240, 9729);
                    GL33.glSamplerParameteri(linearSampler, 10242, 33071);
                    GL33.glSamplerParameteri(linearSampler, 10243, 33071);
                }

                if (nearestSampler == 0) {
                    nearestSampler = GL33.glGenSamplers();
                    GL33.glSamplerParameteri(nearestSampler, 10241, 9728);
                    GL33.glSamplerParameteri(nearestSampler, 10240, 9728);
                    GL33.glSamplerParameteri(nearestSampler, 10242, 33071);
                    GL33.glSamplerParameteri(nearestSampler, 10243, 33071);
                }

                GlStateManager._bindTexture(i);
                GL33.glBindSampler(0, bl2 ? nearestSampler : linearSampler);
                flush(string, bl, bl1, consumer);
                GlStateManager._activeTexture(33984);
                GlStateManager._bindTexture(k);
            } finally {
                GL33.glBindSampler(0, j);
            }
        } else {
            begin();
        }
    }

    private static void setEye(Shader shader) {
        EYE.set(0.0, 0.0, 1.0, 0.0);
        VIEW_INV.set(viewProj).invert().transform(EYE);
        double d = EYE.x / EYE.w;
        double e = EYE.y / EYE.w;
        double f = EYE.z / EYE.w;
        boolean bl = d * d + e * e + f * f < 4.0;
        shader.setUniform3f(
                "uEye", bl ? (float) d : 0.0F, bl ? (float) e : 0.0F, bl ? (float) f : 0.0F);
    }

    public static void flush(String string, boolean bl, Consumer<Shader> consumer) {
        flush(string, bl, false, consumer);
    }

    public static void flush(String string, boolean bl, boolean bl1, Consumer<Shader> consumer) {
        try {
            if (verts == 0) {
                return;
            }

            Shader shader = shader(string);
            if (shader == null) {
                return;
            }

            if (!SkyShaderRenderer.levelViewProjection(viewProj)) {
                return;
            }

            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget == null) {
                return;
            }

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                if (StreamProofOverlay.bindWorldLayer(renderTarget)
                        || RawFramebufferUtil.bindDirect(renderTarget)) {
                    GlStateManager._disableScissorTest();
                    GlStateManager._disableCull();
                    GlStateManager._depthMask(bl1 && !bl);
                    if (bl) {
                        GlStateManager._disableDepthTest();
                    } else {
                        GlStateManager._enableDepthTest();
                        GlStateManager._depthFunc(518);
                    }

                    GlStateManager._enableBlend();
                    GlStateManager._blendFuncSeparate(1, 771, 1, 771);
                    GL14.glBlendEquation(32774);
                    if (vao == 0) {
                        createVao();
                    }

                    buf.flip();
                    GL30.glBindVertexArray(vao);
                    GL15.glBindBuffer(34962, vbo);
                    GL15.glBufferData(34962, buf, 35040);
                    shader.bind();
                    shader.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                    setEye(shader);
                    setAxes(shader);
                    if (consumer != null) {
                        consumer.accept(shader);
                    }

                    GL11.glDrawArrays(4, 0, verts);
                    ShaderEspRenderer.tapCosmetic(string, buf, verts, 11);
                    shader.unbind();
                    GL30.glBindVertexArray(0);
                    return;
                }
            }
        } catch (Throwable throwable1) {
            if (loggedFlush.add(string)) {
                Logger logger = Clarity.LOGGER;
                String string1 = String.valueOf(string);
                logger.warn("[Clarity] world effect '" + string1 + "' failed to draw", throwable1);
            }

            return;
        } finally {
            buf.clear();
            verts = 0;
        }
    }

    public static void drawMesh(
            String string, int i, int j, int k, int l, boolean bl, Consumer<Shader> consumer) {
        drawMesh(string, i, j, k, l, 0, 0, bl, consumer);
    }

    public static void drawMesh(
            String string,
            int i,
            int j,
            int k,
            int l,
            int m,
            int n,
            boolean bl,
            Consumer<Shader> consumer) {
        if (i != 0 && j > 0 && k != 0) {
            try {
                Shader shader = shader(string);
                if (shader == null) {
                    return;
                }

                if (!SkyShaderRenderer.levelViewProjection(viewProj)) {
                    return;
                }

                RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
                if (renderTarget == null) {
                    return;
                }

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (StreamProofOverlay.bindWorldLayer(renderTarget)
                            || RawFramebufferUtil.bindDirect(renderTarget)) {
                        GlStateManager._disableScissorTest();
                        GlStateManager._disableCull();
                        GlStateManager._depthMask(bl);
                        GlStateManager._enableDepthTest();
                        GlStateManager._depthFunc(518);
                        GlStateManager._enableBlend();
                        GlStateManager._blendFuncSeparate(1, 771, 1, 771);
                        GL14.glBlendEquation(32774);
                        GlStateManager._activeTexture(33985);
                        int o = GL11.glGetInteger(35097);
                        int p = GL11.glGetInteger(32873);
                        GlStateManager._activeTexture(33984);
                        int q = GL11.glGetInteger(35097);
                        int r = GL11.glGetInteger(32873);

                        try {
                            if (m != 0) {
                                GlStateManager._activeTexture(33985);
                                GlStateManager._bindTexture(m);
                                GL33.glBindSampler(1, n);
                                GlStateManager._activeTexture(33984);
                            }

                            GlStateManager._bindTexture(k);
                            GL33.glBindSampler(0, l);
                            GL30.glBindVertexArray(i);
                            shader.bind();
                            shader.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                            setAxes(shader);
                            if (consumer != null) {
                                consumer.accept(shader);
                            }

                            GL11.glDrawArrays(4, 0, j);
                            shader.unbind();
                            GL30.glBindVertexArray(0);
                            return;
                        } finally {
                            if (m != 0) {
                                GlStateManager._activeTexture(33985);
                                GlStateManager._bindTexture(p);
                                GL33.glBindSampler(1, o);
                            }

                            GlStateManager._activeTexture(33984);
                            GlStateManager._bindTexture(r);
                            GL33.glBindSampler(0, q);
                        }
                    }
                }

                return;
            } catch (Throwable throwable1) {
                if (loggedFlush.add(string)) {
                    Logger logger = Clarity.LOGGER;
                    String string1 = String.valueOf(string);
                    logger.warn("[Clarity] world effect '" + string1 + "' failed to draw", throwable1);
                }
            }
        }
    }

    public static void drawMeshes(
            String string,
            int i,
            int j,
            boolean bl,
            Consumer<Shader> consumer,
            WorldFx.MeshBatch meshBatch) {
        if (i != 0 && meshBatch != null) {
            try {
                Shader shader = shader(string);
                if (shader == null) {
                    return;
                }

                if (!SkyShaderRenderer.levelViewProjection(viewProj)) {
                    return;
                }

                RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
                if (renderTarget == null) {
                    return;
                }

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    if (StreamProofOverlay.bindWorldLayer(renderTarget)
                            || RawFramebufferUtil.bindDirect(renderTarget)) {
                        GlStateManager._disableScissorTest();
                        GlStateManager._disableCull();
                        GlStateManager._depthMask(bl);
                        GlStateManager._enableDepthTest();
                        GlStateManager._depthFunc(518);
                        GlStateManager._disableBlend();
                        GlStateManager._activeTexture(33984);
                        int k = GL11.glGetInteger(35097);
                        int l = GL11.glGetInteger(32873);

                        try {
                            GlStateManager._bindTexture(i);
                            GL33.glBindSampler(0, j);
                            shader.bind();
                            shader.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                            setAxes(shader);
                            if (consumer != null) {
                                consumer.accept(shader);
                            }

                            meshBatch.draw(shader);
                            shader.unbind();
                            GL30.glBindVertexArray(0);
                            return;
                        } finally {
                            GlStateManager._activeTexture(33984);
                            GlStateManager._bindTexture(l);
                            GL33.glBindSampler(0, k);
                        }
                    }
                }

                return;
            } catch (Throwable throwable1) {
                if (loggedFlush.add(string)) {
                    Logger logger = Clarity.LOGGER;
                    String string1 = String.valueOf(string);
                    logger.warn("[Clarity] world effect '" + string1 + "' failed to draw", throwable1);
                }
            }
        }
    }

    public static void drawInstanced(String string, int i, boolean bl, int j, Consumer<Shader> consumer) {
        try {
            if (i > 0) {
                Shader shader = shader(string);
                if (shader != null) {
                    if (SkyShaderRenderer.levelViewProjection(viewProj)) {
                        RenderTarget renderTarget =
                                Minecraft.getInstance().gameRenderer.mainRenderTarget();
                        if (renderTarget != null) {
                            try (RawGlStateCapture rawGlStateCapture =
                                    RawGlStateCapture.capture()) {
                                if (StreamProofOverlay.bindWorldLayer(renderTarget)
                                        || RawFramebufferUtil.bindDirect(renderTarget)) {
                                    GlStateManager._disableScissorTest();
                                    GlStateManager._disableCull();
                                    GlStateManager._depthMask(false);
                                    if (bl) {
                                        GlStateManager._disableDepthTest();
                                        GL11.glDisable(2960);
                                        GL11.glColorMask(true, true, true, true);
                                    } else {
                                        GlStateManager._enableDepthTest();
                                        GlStateManager._depthFunc(518);
                                    }

                                    GlStateManager._enableBlend();
                                    GlStateManager._blendFuncSeparate(1, 771, 1, 771);
                                    GL14.glBlendEquation(32774);
                                    if (emptyVao == 0) {
                                        emptyVao = GL30.glGenVertexArrays();
                                    }

                                    GL30.glBindVertexArray(emptyVao);
                                    int k = 0;
                                    if (j != 0) {
                                        GlStateManager._activeTexture(33984);
                                        k = GL11.glGetInteger(35097);
                                        GlStateManager._bindTexture(j);
                                        GL33.glBindSampler(0, 0);
                                    }

                                    shader.bind();
                                    shader.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                                    setAxes(shader);
                                    if (consumer != null) {
                                        consumer.accept(shader);
                                    }

                                    GL31.glDrawArraysInstanced(5, 0, 4, i);
                                    shader.unbind();
                                    GL30.glBindVertexArray(0);
                                    if (j != 0) {
                                        GL33.glBindSampler(0, k);
                                    }

                                    return;
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable throwable1) {
        }
    }

    public static void drawProcedural(
            String string, int[] i, Consumer<Shader> consumer, int[][] j, BiConsumer<Shader, Integer> biConsumer) {
        try {
            if (j == null || j.length == 0) {
                return;
            }

            Shader shader = shader(string);
            if (shader == null) {
                return;
            }

            if (viewOverride != null) {
                viewProj.set(viewOverride);
            } else if (!SkyShaderRenderer.levelViewProjection(viewProj)) {
                return;
            }

            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget == null) {
                return;
            }

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                if (StreamProofOverlay.bindWorldLayer(renderTarget)
                        || RawFramebufferUtil.bindDirect(renderTarget)) {
                    GlStateManager._disableScissorTest();
                    GlStateManager._disableCull();
                    GlStateManager._depthMask(true);
                    GlStateManager._enableDepthTest();
                    GlStateManager._depthFunc(518);
                    GlStateManager._disableBlend();
                    if (emptyVao == 0) {
                        emptyVao = GL30.glGenVertexArrays();
                    }

                    GL30.glBindVertexArray(emptyVao);
                    int k = i == null ? 0 : i.length;
                    int[] l = new int[k];
                    int[] m = new int[k];

                    for (int n = 0; n < k; n++) {
                        GlStateManager._activeTexture(33984 + n);
                        l[n] = GL11.glGetInteger(32873);
                        m[n] = GL11.glGetInteger(35097);
                        GlStateManager._bindTexture(i[n]);
                        GL33.glBindSampler(n, 0);
                    }

                    try {
                        shader.bind();
                        shader.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                        setAxes(shader);
                        if (consumer != null) {
                            consumer.accept(shader);
                        }

                        for (int q = 0; q < j.length; q++) {
                            int[] o = j[q];
                            if (o[0] > 0 && o[1] > 0) {
                                if (biConsumer != null) {
                                    biConsumer.accept(shader, q);
                                }

                                GL31.glDrawArraysInstanced(4, 0, o[0], o[1]);
                            }
                        }

                        shader.unbind();
                        return;
                    } finally {
                        for (int p = k - 1; p >= 0; p--) {
                            GlStateManager._activeTexture(33984 + p);
                            GlStateManager._bindTexture(l[p]);
                            GL33.glBindSampler(p, m[p]);
                        }

                        GlStateManager._activeTexture(33984);
                        GL30.glBindVertexArray(0);
                    }
                }
            }

            return;
        } catch (Throwable throwable1) {
            if (loggedFlush.add(string)) {
                Logger logger = Clarity.LOGGER;
                String string1 = String.valueOf(string);
                logger.warn("[Clarity] world effect '" + string1 + "' failed to draw", throwable1);
            }
        }
    }

    private static void setAxes(Shader shader) {
        SkyShaderRenderer.cameraAxes(axR, axU, axF);
        shader.setUniform3f("uRight", axR[0], axR[1], axR[2]);
        shader.setUniform3f("uUp", axU[0], axU[1], axU[2]);
        shader.setUniform3f("uFwd", axF[0], axF[1], axF[2]);
    }

    public static void axes(float[] f, float[] g, float[] h) {
        SkyShaderRenderer.cameraAxes(f, g, h);
    }

    private static void createVao() {
        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(34962, vbo);
        byte b = 44;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, 5126, false, b, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 2, 5126, false, b, 12L);
        GL20.glEnableVertexAttribArray(2);
        GL20.glVertexAttribPointer(2, 4, 5126, false, b, 20L);
        GL20.glEnableVertexAttribArray(3);
        GL20.glVertexAttribPointer(3, 2, 5126, false, b, 36L);
        GL30.glBindVertexArray(0);
    }

    private static Shader shader(String string) {
        Shader shader = (Shader) shaders.get(string);
        if (shader == null && !failed.contains(string)) {
            try {
                shader = ShaderWarmup.take("worldfx", string);
                if (shader == null) {
                    shader = Shader.start("worldfx", string).finish("on demand");
                }

                shaders.put(string, shader);
            } catch (Exception exception) {
                failed.add(string);
                Logger logger = Clarity.LOGGER;
                String string1 = String.valueOf(string);
                logger.warn("[Clarity] world effect shader '" + string1 + "' failed to compile, that effect is off", exception);
            }

            return shader;
        } else {
            return shader;
        }
    }

    public interface MeshBatch {
        void draw(Shader shader);
    }
}
