package dev.clarity.render.car;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntSupplier;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.Cars;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.CosmeticRender;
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
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class CarRenderer {
    private static final int N = CarModel.STYLES.length;
    private static final int[] vao = new int[N];
    private static final int[] vbo = new int[N];
    private static final int[] ebo = new int[N];
    private static final int[] count = new int[N];
    private static final float[][] wheels = new float[N][];
    private static final float[][] layout = new float[N][];
    private static final float[][] foot = new float[N][];
    private static final boolean[] failedStyle = new boolean[N];
    private static Shader shader;
    private static boolean shaderFailed;
    private static final Matrix4f viewProj = new Matrix4f();
    private static final Matrix4f model = new Matrix4f();
    private static final float[] mat = new float[16];
    private static final float[] wheel4 = new float[16];
    private static final Future[] pending = new Future[N];
    private static final ExecutorService BUILDER =
            Executors.newSingleThreadExecutor(
                    runnable -> {
                        Thread thread = new Thread(runnable, "Clarity car builder");
                        thread.setDaemon(true);
                        return thread;
                    });

    private CarRenderer() {}

    public static float[] layout(int i) {
        i = Math.floorMod(i, N);
        if (layout[i] == null) {
            layout[i] = CarModel.layout(i);
        }

        return layout[i];
    }

    private static boolean ensure(int i) {
        if (vao[i] != 0) {
            return true;
        }

        if (failedStyle[i]) {
            return false;
        }

        if (pending[i] == null) {
            int l = i;
            pending[i] = BUILDER.submit(() -> CarModel.build(l));
            return false;
        }

        if (!pending[i].isDone()) {
            return false;
        }

        FloatBuffer floatBuffer = null;
        IntBuffer intBuffer = null;

        try {
            CarModel.Mesh mesh = (CarModel.Mesh) pending[i].get();
            floatBuffer = MemoryUtil.memAllocFloat(mesh.v.length);
            floatBuffer.put(mesh.v).flip();
            intBuffer = MemoryUtil.memAllocInt(mesh.idx.length);
            intBuffer.put(mesh.idx).flip();
            int j = GL11.glGetInteger(34229);
            int k = GL11.glGetInteger(34964);
            vao[i] = GL30.glGenVertexArrays();
            vbo[i] = GL15.glGenBuffers();
            ebo[i] = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao[i]);
            GL15.glBindBuffer(34962, vbo[i]);
            GL15.glBufferData(34962, floatBuffer, 35044);
            GL15.glBindBuffer(34963, ebo[i]);
            GL15.glBufferData(34963, intBuffer, 35044);
            byte b = 48;
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, b, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 3, 5126, false, b, 12L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 4, 5126, false, b, 24L);
            GL20.glEnableVertexAttribArray(3);
            GL20.glVertexAttribPointer(3, 2, 5126, false, b, 40L);
            GL30.glBindVertexArray(j);
            GL15.glBindBuffer(34962, k);
            count[i] = mesh.idx.length;
            wheels[i] = CarModel.wheelCentres(i);
            foot[i] = CarModel.footprint(i);
            return true;
        } catch (Throwable throwable) {
            failedStyle[i] = true;
            Logger logger = Clarity.LOGGER;
            String string = String.valueOf(CarModel.STYLES[i]);
            logger.warn("[Clarity] car model " + string + " failed to build", throwable);
            return false;
        } finally {
            if (floatBuffer != null) {
                MemoryUtil.memFree(floatBuffer);
            }

            if (intBuffer != null) {
                MemoryUtil.memFree(intBuffer);
            }
        }
    }

    private static float ease(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * (3.0F - 2.0F * f);
    }

    public static void prebuild() {
        for (int i = 0; i < N; i++) {
            if (pending[i] == null && vao[i] == 0 && !failedStyle[i]) {
                int j = i;
                pending[i] = BUILDER.submit(() -> CarModel.build(j));
            }
        }
    }

    private static Shader shader() {
        if (shader == null && !shaderFailed) {
            try {
                shader = new Shader("car", "car");
            } catch (Throwable throwable) {
                shaderFailed = true;
                Clarity.LOGGER.warn("[Clarity] car shader failed to compile, Cars is off", throwable);
            }

            return shader;
        } else {
            return shader;
        }
    }

    public static void draw(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float j,
            int k,
            int l,
            float m,
            float n,
            float o) {
        draw(i, d, e, f, g, h, j, j * 9.0F, k, l, m, n, 0.0F, false, null, o);
    }

    public static void draw(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float j,
            float k,
            int l,
            int m,
            float n,
            float o,
            float p,
            boolean bl,
            IntSupplier intSupplier,
            float q) {
        draw(i, d, e, f, g, h, j, k, l, m, n, o, p, bl, intSupplier, 0.0F, 0.0F, q);
    }

    public static void draw(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float j,
            float k,
            int l,
            int m,
            float n,
            float o,
            float p,
            boolean bl,
            IntSupplier intSupplier,
            float q,
            float r,
            float s) {
        i = Math.floorMod(i, N);

        try {
            Shader shaderx = shader();
            if (shaderx != null) {
                if (SkyShaderRenderer.levelViewProjection(viewProj)) {
                    RenderTarget renderTarget =
                            Minecraft.getInstance().gameRenderer.mainRenderTarget();
                    if (renderTarget != null) {
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        model.identity()
                                .translate(
                                        (float) (d - vec3.x),
                                        (float) (e - vec3.y),
                                        (float) (f - vec3.z))
                                .rotateY((float) Math.toRadians(-g))
                                .scale(-1.0F, 1.0F, 1.0F);
                        float[] t = CosmeticRender.sun();
                        boolean bl1 = Cars.fullbright();
                        float u = bl1 ? 1.0F : CosmeticRender.day();
                        float[] v = layout(i);

                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                            if (ensure(i)) {
                                int w = 0;
                                if (intSupplier != null) {
                                    try {
                                        w = intSupplier.getAsInt();
                                    } catch (Throwable throwable) {
                                        w = 0;
                                    }
                                }

                                if (!StreamProofOverlay.bindWorldLayer(renderTarget)
                                        && !RawFramebufferUtil.bindDirect(renderTarget)) {
                                    return;
                                }

                                GL11.glDisable(3089);
                                GL11.glDisable(2960);
                                GL11.glDisable(2884);
                                GL11.glEnable(2929);
                                GL11.glDepthFunc(518);
                                GL11.glColorMask(true, true, true, true);
                                boolean bl2 = s < 0.999F;
                                GL11.glDepthMask(!bl2);
                                if (bl2) {
                                    GL11.glEnable(3042);
                                    GL14.glBlendFuncSeparate(1, 771, 1, 771);
                                } else {
                                    GL11.glDisable(3042);
                                }

                                GL14.glBlendEquation(32774);
                                GL30.glBindVertexArray(vao[i]);
                                shaderx.bind();
                                shaderx.setUniformMatrix4f("uViewProj", viewProj.get(mat));
                                shaderx.setUniformMatrix4f("uModel", model.get(mat));
                                float[] x = wheels[i];

                                for (int y = 0; y < 4; y++) {
                                    wheel4[y * 4] = x[y * 3];
                                    wheel4[y * 4 + 1] = x[y * 3 + 1];
                                    wheel4[y * 4 + 2] = x[y * 3 + 2];
                                    wheel4[y * 4 + 3] = 0.0F;
                                }

                                shaderx.setUniform4fv("uWheel", wheel4);
                                shaderx.setUniform1f("uSpin", h);
                                shaderx.setUniform1f("uSteer", j);
                                shaderx.setUniform3f(
                                        "uPaint",
                                        (l >> 16 & 0xFF) / 255.0F,
                                        (l >> 8 & 0xFF) / 255.0F,
                                        (l & 0xFF) / 255.0F);
                                shaderx.setUniform3f(
                                        "uAccent",
                                        (m >> 16 & 0xFF) / 255.0F,
                                        (m >> 8 & 0xFF) / 255.0F,
                                        (m & 0xFF) / 255.0F);
                                shaderx.setUniform3f("uSun", t[0], t[1], t[2]);
                                shaderx.setUniform1f("uDay", u);
                                shaderx.setUniform1f("uLight", bl1 ? 1.0F : n);
                                shaderx.setUniform1f("uLamps", o);
                                shaderx.setUniform4f("uSW", v[4], v[5], v[6], v[7]);
                                shaderx.setUniform1f("uSWTurn", k);
                                float bb = v[19];
                                shaderx.setUniform4f("uHinge", v[13], v[14], v[15], ease(r) * bb);
                                shaderx.setUniform4f("uHingeAxis", v[16], v[17], v[18], ease(q) * bb);
                                shaderx.setUniform1f("uBrake", p);
                                float[] z = foot[i];
                                shaderx.setUniform4f("uFoot", z[0], z[1], z[2], z[3]);
                                shaderx.setUniform1f("uInside", bl ? 1.0F : 0.0F);
                                shaderx.setUniform1f("uOpacity", s);
                                GL13.glActiveTexture(33984);
                                int ba = GL11.glGetInteger(35097);
                                GL11.glBindTexture(3553, w);
                                GL33.glBindSampler(0, 0);
                                shaderx.setUniform1i("uScreen", 0);
                                shaderx.setUniform1f("uScreenOn", w != 0 ? 1.0F : 0.0F);
                                shaderx.setUniform1f("uScreenFlip", 1.0F);
                                shaderx.setUniform1f("uPass", 0.0F);
                                GL11.glDrawElements(4, count[i], 5125, 0L);
                                GL11.glEnable(3042);
                                GL14.glBlendFuncSeparate(1, 771, 1, 771);
                                GL11.glDepthMask(false);
                                shaderx.setUniform1f("uPass", 1.0F);
                                GL11.glDrawElements(4, count[i], 5125, 0L);
                                shaderx.unbind();
                                GL30.glBindVertexArray(0);
                                GL33.glBindSampler(0, ba);
                                return;
                            }
                        }
                    }
                }
            }
        } catch (Throwable throwable2) {
            if (!failedStyle[i]) {
                Clarity.LOGGER.warn("[Clarity] car failed to draw", throwable2);
            }

            failedStyle[i] = true;
        }
    }
}
