package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.MotionBlur;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClResource;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class MotionBlurRenderer {
    private static final float CUT_ANGLE = (float) Math.toRadians(45.0);
    private static final Matrix4f view = new Matrix4f();
    private static final Matrix3f cur = new Matrix3f();
    private static final Matrix3f prev = new Matrix3f();
    private static final Matrix3f delta = new Matrix3f();
    private static final Matrix4f proj = new Matrix4f();
    private static final float[] m3 = new float[9];
    private static boolean havePrev = false;
    private static long lastNanos = 0L;
    private static float dtAvg = 0.0F;
    private static int program = 0;
    private static int locScene;
    private static int locDelta;
    private static int locFocal;
    private static int locScale;
    private static int locMaxLen;
    private static int locSize;
    private static int locSamples;
    private static boolean failed = false;
    private static int vao = 0;
    private static int vbo = 0;
    private static int sampler = 0;
    private static int copyTex = 0;
    private static int copyFbo = 0;
    private static int readFbo = 0;
    private static int copyW = 0;
    private static int copyH = 0;
    private static int errors = 0;
    private static int attachedId = 0;
    private static int attachedW = 0;
    private static int attachedH = 0;

    private MotionBlurRenderer() {}

    public static void apply() {
        if (MotionBlur.active() && !failed) {
            try {
                run();
            } catch (Throwable throwable) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        } else {
            havePrev = false;
            lastNanos = 0L;
        }
    }

    private static void run() {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            long l = System.nanoTime();
            float f = lastNanos == 0L ? 0.016666668F : (float) (l - lastNanos) / 1.0E9F;
            lastNanos = l;
            f = Math.max(0.001F, Math.min(0.05F, f));
            dtAvg = dtAvg <= 0.0F ? f : dtAvg + (f - dtAvg) * 0.25F;
            Camera camera = minecraft.gameRenderer.mainCamera();
            camera.getViewRotationMatrix(view);
            cur.set(view);
            if (!havePrev) {
                prev.set(cur);
                havePrev = true;
            } else {
                cur.transpose(delta);
                prev.mul(delta, delta);
                prev.set(cur);
                float g = delta.m00() + delta.m11() + delta.m22();
                float h = (float) Math.acos(Math.max(-1.0F, Math.min(1.0F, (g - 1.0F) * 0.5F)));
                if (!(h > CUT_ANGLE) && Float.isFinite(h)) {
                    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                    if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                        if (SkyShaderRenderer.levelProjection(proj)) {
                            float i = Math.abs(proj.m00());
                            float j = Math.abs(proj.m11());
                            if (!(i < 1.0E-4F) && !(j < 1.0E-4F)) {
                                float k =
                                        MotionBlur.exposure()
                                                / Math.max(f * 0.5F, Math.min(f * 1.5F, dtAvg));
                                float m =
                                        h
                                                * Math.max(i, j)
                                                * 0.5F
                                                * k
                                                * Math.max(renderTarget.width, renderTarget.height);
                                if (!(m < 0.75F)) {
                                    int n = RawFramebufferUtil.getColorTextureId(renderTarget);
                                    if (n != 0) {
                                        int o = GL11.glGetInteger(36006);
                                        int p = GL11.glGetInteger(36010);
                                        int q = GL11.glGetInteger(35725);
                                        int r = GL11.glGetInteger(34229);
                                        GlStateManager._activeTexture(33984);
                                        int s = GL11.glGetInteger(35097);

                                        try {
                                            if (ensureResources(
                                                    renderTarget.width, renderTarget.height)) {
                                                if (n != attachedId
                                                        || renderTarget.width != attachedW
                                                        || renderTarget.height != attachedH) {
                                                    GL30.glBindFramebuffer(36160, readFbo);
                                                    GL30.glFramebufferTexture2D(
                                                            36160, 36064, 3553, n, 0);
                                                    if (GL30.glCheckFramebufferStatus(36160)
                                                            != 36053) {
                                                        attachedId = 0;
                                                        return;
                                                    }

                                                    attachedId = n;
                                                    attachedW = renderTarget.width;
                                                    attachedH = renderTarget.height;
                                                }

                                                GlStateManager._disableScissorTest();
                                                GL30.glBindFramebuffer(36008, readFbo);
                                                GL30.glBindFramebuffer(36009, copyFbo);
                                                GL30.glBlitFramebuffer(
                                                        0,
                                                        0,
                                                        renderTarget.width,
                                                        renderTarget.height,
                                                        0,
                                                        0,
                                                        renderTarget.width,
                                                        renderTarget.height,
                                                        16384,
                                                        9728);
                                                GL30.glBindFramebuffer(36009, readFbo);
                                                GlStateManager._viewport(
                                                        0,
                                                        0,
                                                        renderTarget.width,
                                                        renderTarget.height);
                                                GlStateManager._disableDepthTest();
                                                GlStateManager._depthMask(false);
                                                GlStateManager._disableBlend();
                                                GlStateManager._disableCull();
                                                GlStateManager._bindTexture(copyTex);
                                                GL33.glBindSampler(0, sampler);
                                                GL20.glUseProgram(program);
                                                delta.get(m3);
                                                GL20.glUniform1i(locScene, 0);
                                                GL20.glUniformMatrix3fv(locDelta, false, m3);
                                                GL20.glUniform2f(locFocal, i, j);
                                                GL20.glUniform1f(locScale, k);
                                                GL20.glUniform1f(locMaxLen, MotionBlur.maxLength());
                                                GL20.glUniform2f(
                                                        locSize,
                                                        renderTarget.width,
                                                        renderTarget.height);
                                                GL20.glUniform1i(locSamples, MotionBlur.samples());
                                                GL30.glBindVertexArray(vao);
                                                GL11.glDrawArrays(4, 0, 3);
                                            }
                                        } finally {
                                            GL30.glBindVertexArray(r);
                                            GL20.glUseProgram(q);
                                            GL33.glBindSampler(0, s);
                                            GL30.glBindFramebuffer(36009, o);
                                            GL30.glBindFramebuffer(36008, p);
                                            GlStateManager._viewport(
                                                    0, 0, renderTarget.width, renderTarget.height);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            havePrev = false;
        }
    }

    private static boolean ensureResources(int i, int j) {
        if (program == 0 && !buildProgram()) {
            return false;
        }

        if (vao == 0) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(34962, vbo);
            GL15.glBufferData(
                    34962,
                    new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                    35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
            GL30.glBindVertexArray(0);
        }

        if (sampler == 0) {
            sampler = GL33.glGenSamplers();
            GL33.glSamplerParameteri(sampler, 10241, 9729);
            GL33.glSamplerParameteri(sampler, 10240, 9729);
            GL33.glSamplerParameteri(sampler, 10242, 33071);
            GL33.glSamplerParameteri(sampler, 10243, 33071);
        }

        if (readFbo == 0) {
            readFbo = GL30.glGenFramebuffers();
        }

        if (copyFbo != 0 && copyW == i && copyH == j) {
            return true;
        }

        if (copyTex == 0) {
            copyTex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(copyTex);
        GL11.glTexParameteri(3553, 33085, 0);
        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, k);
        if (copyFbo == 0) {
            copyFbo = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, copyFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        copyW = bl ? i : 0;
        copyH = bl ? j : 0;
        return bl;
    }

    private static boolean buildProgram() {
        try {
            int i = compile(35633, read("blur.vsh"));
            int j = compile(35632, read("blur.fsh"));
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glBindAttribLocation(k, 0, "Position");
            GL20.glLinkProgram(k);
            GL20.glDetachShader(k, i);
            GL20.glDetachShader(k, j);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                GL20.glDeleteProgram(k);
                failed = true;
                return false;
            } else {
                program = k;
                locScene = GL20.glGetUniformLocation(k, "uScene");
                locDelta = GL20.glGetUniformLocation(k, "uDelta");
                locFocal = GL20.glGetUniformLocation(k, "uFocal");
                locScale = GL20.glGetUniformLocation(k, "uScale");
                locMaxLen = GL20.glGetUniformLocation(k, "uMaxLen");
                locSize = GL20.glGetUniformLocation(k, "uSize");
                locSamples = GL20.glGetUniformLocation(k, "uSamples");
                return true;
            }
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    private static int compile(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            String string1 = GL20.glGetShaderInfoLog(j);
            GL20.glDeleteShader(j);
            throw new RuntimeException(string1);
        } else {
            return j;
        }
    }

    private static String read(String string) throws IOException {
        String string1 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(MotionBlurRenderer.class, "/assets/clarity/shaders/motionblur/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
