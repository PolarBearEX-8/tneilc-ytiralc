package dev.clarity.render.light;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.visual.Spill;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldshader.ShadowVolume;
import dev.clarity.util.ClResource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class SpillRenderer {
    private static int program = 0;
    private static int vao = 0;
    private static int vbo = 0;
    private static int sampler = 0;
    private static int copyTex = 0;
    private static int copyFbo = 0;
    private static int readFbo = 0;
    private static int copyW = 0;
    private static int copyH = 0;
    private static int attachedId = 0;
    private static int attachedW = 0;
    private static int attachedH = 0;
    private static boolean failed = false;
    private static int errors = 0;
    private static int lInv;
    private static int lView;
    private static int lTexel;
    private static int lPos;
    private static int lCol;
    private static int lCount;
    private static int lShadowed;
    private static int lSvOn;
    private static int lSvOrigin;
    private static int lSvWrap;
    private static int lSvSize;
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f inv = new Matrix4f();
    private static final float[] m16 = new float[16];
    private static final int[] rect = new int[4];
    private static final float[][] SLICES = new float[25][];

    private SpillRenderer() {}

    public static void apply(float f) {
        if (!failed
                && LightBus.any()
                && (Spill.active() || LightBus.own())
                && !Unload.isUnloaded()) {
            try {
                if (!Spill.active()) {
                    LightBus.tick();
                }

                run(f);
            } catch (Throwable throwable) {
                if (++errors >= 30) {
                    failed = true;
                }
            }
        }
    }

    private static void run(float f) {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                if (SkyShaderRenderer.classicViewProjection(vp)) {
                    vp.invert(inv);
                    if (inv.isFinite()) {
                        float[] g =
                                Spill.active() && Spill.shadows() ? ShadowVolume.anyInfo() : null;
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        int i =
                                LightBus.frame(
                                        f,
                                        vp,
                                        vec3.x,
                                        vec3.y,
                                        vec3.z,
                                        renderTarget.width,
                                        renderTarget.height,
                                        Spill.active() ? Spill.intensity() : 1.0F,
                                        g,
                                        rect);
                        if (i != 0) {
                            int j = RawFramebufferUtil.getColorTextureId(renderTarget);
                            int k = RawFramebufferUtil.getDepthTextureId(renderTarget);
                            if (j != 0 && k != 0) {
                                try (RawGlStateCapture rawGlStateCapture =
                                        RawGlStateCapture.capture()) {
                                    if (!ensure(renderTarget.width, renderTarget.height)) {
                                        return;
                                    }

                                    if (j != attachedId
                                            || renderTarget.width != attachedW
                                            || renderTarget.height != attachedH) {
                                        GL30.glBindFramebuffer(36160, readFbo);
                                        GL30.glFramebufferTexture2D(36160, 36064, 3553, j, 0);
                                        if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                                            attachedId = 0;
                                            return;
                                        }

                                        attachedId = j;
                                        attachedW = renderTarget.width;
                                        attachedH = renderTarget.height;
                                    }

                                    int l = rect[0];
                                    int m = rect[1];
                                    int n = rect[2];
                                    int o = rect[3];
                                    GlStateManager._disableScissorTest();
                                    GL30.glBindFramebuffer(36008, readFbo);
                                    GL11.glReadBuffer(36064);
                                    GL30.glBindFramebuffer(36009, copyFbo);
                                    GL11.glDrawBuffer(36064);
                                    GL30.glBlitFramebuffer(l, m, n, o, l, m, n, o, 16384, 9728);
                                    int p = g != null ? ShadowVolume.texture() : 0;
                                    GlStateManager._activeTexture(33984);
                                    int q = GL11.glGetInteger(35097);
                                    GlStateManager._activeTexture(33985);
                                    int r = GL11.glGetInteger(35097);

                                    try {
                                        GlStateManager._disableDepthTest();
                                        GlStateManager._depthMask(false);
                                        GlStateManager._disableBlend();
                                        GlStateManager._disableCull();
                                        GL11.glColorMask(true, true, true, true);
                                        GL30.glBindFramebuffer(36160, readFbo);
                                        GL20.glDrawBuffers(36064);
                                        GL11.glViewport(
                                                0, 0, renderTarget.width, renderTarget.height);
                                        GlStateManager._enableScissorTest();
                                        GL11.glScissor(l, m, n - l, o - m);
                                        bind(0, copyTex);
                                        bind(1, k);
                                        GlStateManager._activeTexture(33990);
                                        GL11.glBindTexture(32879, p);
                                        GL33.glBindSampler(6, 0);
                                        GL20.glUseProgram(program);
                                        inv.get(m16);
                                        GL20.glUniformMatrix4fv(lInv, false, m16);
                                        vp.get(m16);
                                        GL20.glUniformMatrix4fv(lView, false, m16);
                                        GL20.glUniform2f(
                                                lTexel,
                                                1.0F / renderTarget.width,
                                                1.0F / renderTarget.height);
                                        GL20.glUniform4fv(lPos, slice(LightBus.positions(), i));
                                        GL20.glUniform4fv(lCol, slice(LightBus.colours(), i));
                                        GL20.glUniform1i(lCount, i);
                                        GL20.glUniform1i(lShadowed, p != 0 ? 1 : 0);
                                        GL20.glUniform1i(lSvOn, p != 0 ? 1 : 0);
                                        if (p != 0) {
                                            GL20.glUniform3f(lSvOrigin, g[0], g[1], g[2]);
                                            GL20.glUniform3f(lSvWrap, g[3], g[4], g[5]);
                                            GL20.glUniform3f(lSvSize, 96.0F, 64.0F, 96.0F);
                                        }

                                        GL30.glBindVertexArray(vao);
                                        GL11.glDrawArrays(4, 0, 3);
                                        GL30.glBindVertexArray(0);
                                        GL20.glUseProgram(0);
                                    } finally {
                                        GL33.glBindSampler(0, q);
                                        GL33.glBindSampler(1, r);
                                        GlStateManager._activeTexture(33990);
                                        GL11.glBindTexture(32879, 0);
                                        GlStateManager._activeTexture(33984);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static float[] slice(float[] f, int i) {
        float[] g = SLICES[i];
        if (g == null) {
            g = SLICES[i] = new float[i * 4];
        }

        System.arraycopy(f, 0, g, 0, i * 4);
        return g;
    }

    private static void bind(int i, int j) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, sampler);
    }

    private static boolean ensure(int i, int j) {
        if (program == 0 && !build()) {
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
            GL33.glSamplerParameteri(sampler, 10241, 9728);
            GL33.glSamplerParameteri(sampler, 10240, 9728);
            GL33.glSamplerParameteri(sampler, 10242, 33071);
            GL33.glSamplerParameteri(sampler, 10243, 33071);
        }

        if (readFbo == 0) {
            readFbo = GL30.glGenFramebuffers();
            attachedId = 0;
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

    private static boolean build() {
        try {
            String string = read("worldshader/world.vsh");
            String string3 = String.valueOf(read("light/spill.fsh"));
            String string2 = String.valueOf(read("worldshader/common.glsl"));
            String string1 = "#version 330 core\n" + string2 + string3;
            int i = compile(35633, string);
            int j = compile(35632, string1);
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glBindAttribLocation(k, 0, "Position");
            GL30.glBindFragDataLocation(k, 0, "fragColor");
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
                int l = GL11.glGetInteger(35725);
                GL20.glUseProgram(k);
                GL20.glUniform1i(GL20.glGetUniformLocation(k, "uScene"), 0);
                GL20.glUniform1i(GL20.glGetUniformLocation(k, "uDepth"), 1);
                GL20.glUniform1i(GL20.glGetUniformLocation(k, "uShadowVol"), 6);
                GL20.glUseProgram(l);
                lInv = GL20.glGetUniformLocation(k, "uInvViewProj");
                lView = GL20.glGetUniformLocation(k, "uViewProj");
                lTexel = GL20.glGetUniformLocation(k, "uTexel");
                lPos = GL20.glGetUniformLocation(k, "uPos");
                lCol = GL20.glGetUniformLocation(k, "uCol");
                lCount = GL20.glGetUniformLocation(k, "uCount");
                lShadowed = GL20.glGetUniformLocation(k, "uShadowed");
                lSvOn = GL20.glGetUniformLocation(k, "uSvOn");
                lSvOrigin = GL20.glGetUniformLocation(k, "uSvOrigin");
                lSvWrap = GL20.glGetUniformLocation(k, "uSvWrap");
                lSvSize = GL20.glGetUniformLocation(k, "uSvSize");
                program = k;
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

        try (InputStream inputStream = ClResource.stream(SpillRenderer.class, "/assets/clarity/shaders/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    public static void dispose() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
            program = 0;
        }

        if (vao != 0) {
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
            vbo = 0;
            vao = 0;
        }

        if (sampler != 0) {
            GL33.glDeleteSamplers(sampler);
            sampler = 0;
        }

        if (copyTex != 0) {
            GL11.glDeleteTextures(copyTex);
            copyTex = 0;
        }

        if (copyFbo != 0) {
            GL30.glDeleteFramebuffers(copyFbo);
            copyFbo = 0;
        }

        if (readFbo != 0) {
            GL30.glDeleteFramebuffers(readFbo);
            readFbo = 0;
        }

        copyH = 0;
        copyW = 0;
        attachedId = 0;
        LightBus.clear();
    }
}
