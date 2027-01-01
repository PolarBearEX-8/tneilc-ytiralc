package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.Drugs;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class DrugsRenderer {
    private static int program = 0;
    private static int locScene;
    private static int locSize;
    private static int locTime;
    private static int locAmt;
    private static int locStyle;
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

    private DrugsRenderer() {}

    public static void apply() {
        if (Drugs.active() && !failed) {
            try {
                run();
            } catch (Throwable throwable) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        }
    }

    private static void run() {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            float f = Drugs.amount();
            if (!(f <= 0.001F)) {
                RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                    int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                    if (i != 0) {
                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                            if (!ensureResources(renderTarget.width, renderTarget.height)) {
                                return;
                            }

                            GL30.glBindFramebuffer(36160, readFbo);
                            GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
                            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                                return;
                            }

                            GlStateManager._disableScissorTest();
                            GL30.glBindFramebuffer(36008, readFbo);
                            GL11.glReadBuffer(36064);
                            GL30.glBindFramebuffer(36009, copyFbo);
                            GL11.glDrawBuffer(36064);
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
                            if (!RawFramebufferUtil.bindDirect(renderTarget)) {
                                return;
                            }

                            GlStateManager._disableDepthTest();
                            GlStateManager._depthMask(false);
                            GlStateManager._disableBlend();
                            GlStateManager._disableCull();
                            GL11.glColorMask(true, true, true, true);
                            GlStateManager._activeTexture(33984);
                            int j = GL11.glGetInteger(35097);
                            GlStateManager._bindTexture(copyTex);
                            GL33.glBindSampler(0, sampler);
                            GL20.glUseProgram(program);
                            GL20.glUniform1i(locScene, 0);
                            GL20.glUniform2f(locSize, renderTarget.width, renderTarget.height);
                            GL20.glUniform1f(locTime, Drugs.time());
                            GL20.glUniform1f(locAmt, f);
                            GL20.glUniform1i(locStyle, Drugs.style());
                            GL30.glBindVertexArray(vao);
                            GL11.glDrawArrays(4, 0, 3);
                            GL30.glBindVertexArray(0);
                            GL33.glBindSampler(0, j);
                        }
                    }
                }
            }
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
            int i = compile(35633, read("drugs.vsh"));
            int j = compile(35632, read("drugs.fsh"));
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
                locSize = GL20.glGetUniformLocation(k, "uSize");
                locTime = GL20.glGetUniformLocation(k, "uTime");
                locAmt = GL20.glGetUniformLocation(k, "uAmt");
                locStyle = GL20.glGetUniformLocation(k, "uStyle");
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

        try (InputStream inputStream = ClResource.stream(DrugsRenderer.class, "/assets/clarity/shaders/drugs/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
