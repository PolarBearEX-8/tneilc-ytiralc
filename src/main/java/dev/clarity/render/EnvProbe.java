package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class EnvProbe {
    public static final Identifier ID = Identifier.parse("clarity:env_probe");
    public static final String SAMPLER = "ClarityEnv";
    public static final String FLAG = "CLARITY_ENV";
    private static final int SIZE = 512;
    private static final int LEVELS = 10;
    private static final float TEXEL_ANGLE = (float) Math.sqrt(4.7936899621426287E-5);
    private static boolean failed;
    private static boolean registered;
    private static int errors;
    private static Shader program;
    private static int probeTex;
    private static int scratchTex;
    private static int sceneTex;
    private static int probeFbo;
    private static int scratchFbo;
    private static int sceneFbo;
    private static int readFbo;
    private static int vao;
    private static int vbo;
    private static int samplerNearest;
    private static int samplerMip;
    private static int sceneW;
    private static int sceneH;
    private static int attachedId;
    private static int attachedW;
    private static int attachedH;
    private static long lastUse;
    private static long lastUpdate;
    private static Object lastLevel;
    private static double lx;
    private static double ly;
    private static double lz;
    private static boolean clearPending = true;
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f proj = new Matrix4f();
    private static final float[] m16 = new float[16];

    private EnvProbe() {}

    public static void touch() {
        lastUse = System.nanoTime();
        ensure();
    }

    public static boolean ensure() {
        if (failed) {
            return false;
        }

        if (probeTex != 0) {
            return true;
        }

        if (!RenderSystem.isOnRenderThread()) {
            return false;
        }

        try {
            create();
            return true;
        } catch (Throwable throwable) {
            failed = true;
            dispose();
            return false;
        }
    }

    public static int texture() {
        return failed ? 0 : probeTex;
    }

    public static int sampler() {
        return samplerMip;
    }

    public static void update() {
        if (!failed && probeTex != 0) {
            long l = System.nanoTime();
            if (l - lastUse <= 500000000L) {
                try {
                    run(l);
                } catch (Throwable throwable) {
                    if (++errors >= 30) {
                        failed = true;
                    }
                }
            }
        }
    }

    private static void run(long l) {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                if (i != 0) {
                    if (SkyShaderRenderer.levelViewProjection(vp)
                            && SkyShaderRenderer.projection(proj)) {
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        double d =
                                lastLevel == null
                                        ? 0.0
                                        : Math.sqrt(
                                                (vec3.x - lx) * (vec3.x - lx)
                                                        + (vec3.y - ly) * (vec3.y - ly)
                                                        + (vec3.z - lz) * (vec3.z - lz));
                        if (lastLevel != minecraft.level || d > 64.0) {
                            clearPending = true;
                        }

                        lastLevel = minecraft.level;
                        lx = vec3.x;
                        ly = vec3.y;
                        lz = vec3.z;
                        float f =
                                lastUpdate != 0L && !clearPending
                                        ? (float) (l - lastUpdate) / 1.0E9F
                                        : 0.0F;
                        lastUpdate = l;
                        float g = Math.min(0.1F, f);
                        float h = (float) Math.exp(-f / 40.0 - d / 32.0);
                        float j = clearPending ? 1.0F : 1.0F - (float) Math.exp(-g * 6.0);
                        int k = Math.max(1, renderTarget.width / 2);
                        int m = Math.max(1, renderTarget.height / 2);
                        float n = 2.0F / (Math.max(0.05F, Math.abs(proj.m11())) * m);
                        float o =
                                Math.max(
                                        0.0F,
                                        (float) (Math.log(TEXEL_ANGLE / n) / Math.log(2.0)) + 0.5F);

                        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                            if (!ensureScene(k, m)) {
                                return;
                            }

                            if (i != attachedId
                                    || renderTarget.width != attachedW
                                    || renderTarget.height != attachedH) {
                                GL30.glBindFramebuffer(36160, readFbo);
                                GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
                                if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                                    attachedId = 0;
                                    return;
                                }

                                attachedId = i;
                                attachedW = renderTarget.width;
                                attachedH = renderTarget.height;
                            }

                            int p = boundSampler(0);
                            int q = boundSampler(1);

                            try {
                                GlStateManager._disableScissorTest();
                                GlStateManager._disableDepthTest();
                                GlStateManager._depthMask(false);
                                GlStateManager._disableBlend();
                                GlStateManager._disableCull();
                                GL11.glColorMask(true, true, true, true);
                                GL30.glBindFramebuffer(36008, readFbo);
                                GL11.glReadBuffer(36064);
                                GL30.glBindFramebuffer(36009, sceneFbo);
                                GL11.glDrawBuffer(36064);
                                GL30.glBlitFramebuffer(
                                        0,
                                        0,
                                        renderTarget.width,
                                        renderTarget.height,
                                        0,
                                        0,
                                        k,
                                        m,
                                        16384,
                                        9729);
                                GlStateManager._activeTexture(33985);
                                GlStateManager._bindTexture(sceneTex);
                                GL30.glGenerateMipmap(3553);
                                if (clearPending) {
                                    GL30.glBindFramebuffer(36160, probeFbo);
                                    GL11.glViewport(0, 0, 512, 512);
                                    GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                    GL11.glClear(16384);
                                    clearPending = false;
                                }

                                GL30.glBindFramebuffer(36160, scratchFbo);
                                GL11.glDrawBuffer(36064);
                                GL11.glViewport(0, 0, 512, 512);
                                GlStateManager._activeTexture(33984);
                                GlStateManager._bindTexture(probeTex);
                                GL33.glBindSampler(0, samplerNearest);
                                GlStateManager._activeTexture(33985);
                                GlStateManager._bindTexture(sceneTex);
                                GL33.glBindSampler(1, samplerMip);
                                program.bind();
                                program.setUniform1i("uPrev", 0);
                                program.setUniform1i("uScene", 1);
                                vp.get(m16);
                                program.setUniformMatrix4f("uVP", m16);
                                program.setUniform1f("uK", j);
                                program.setUniform1f("uDecay", h);
                                program.setUniform1f("uLod", o);
                                GL30.glBindVertexArray(vao);
                                GL11.glDrawArrays(4, 0, 3);
                                GL30.glBindVertexArray(0);
                                program.unbind();
                                GL30.glBindFramebuffer(36008, scratchFbo);
                                GL11.glReadBuffer(36064);
                                GL30.glBindFramebuffer(36009, probeFbo);
                                GL11.glDrawBuffer(36064);
                                GL30.glBlitFramebuffer(0, 0, 512, 512, 0, 0, 512, 512, 16384, 9728);
                                GlStateManager._activeTexture(33984);
                                GlStateManager._bindTexture(probeTex);
                                GL30.glGenerateMipmap(3553);
                            } finally {
                                GL33.glBindSampler(0, p);
                                GL33.glBindSampler(1, q);
                                GlStateManager._activeTexture(33984);
                            }
                        }
                    }
                }
            }
        }
    }

    private static int boundSampler(int i) {
        GlStateManager._activeTexture(33984 + i);
        return GL11.glGetInteger(35097);
    }

    private static void create() {
        program = new Shader("envprobe", "probe");
        int i = GL11.glGetInteger(35055);
        int j = GL11.glGetInteger(3317);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        int n = GL11.glGetInteger(32873);
        int o = GL11.glGetInteger(36006);
        ByteBuffer byteBuffer = MemoryUtil.memCalloc(2097152);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3317, 4);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);

        try {
            probeTex = GL11.glGenTextures();
            GlStateManager._bindTexture(probeTex);
            GL11.glTexParameteri(3553, 33084, 0);
            GL11.glTexParameteri(3553, 33085, 9);
            int p = 0;

            for (int q = 512; p < 10; q = Math.max(1, q / 2)) {
                GL11.glTexImage2D(3553, p, 34842, q, q, 0, 6408, 5131, byteBuffer);
                p++;
            }

            scratchTex = GL11.glGenTextures();
            GlStateManager._bindTexture(scratchTex);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 34842, 512, 512, 0, 6408, 5131, (ByteBuffer) null);
            probeFbo = fbo(probeTex);
            scratchFbo = fbo(scratchTex);
            readFbo = GL30.glGenFramebuffers();
            sceneFbo = GL30.glGenFramebuffers();
        } finally {
            GlStateManager._bindTexture(n);
            GL30.glBindFramebuffer(36160, o);
            GL11.glPixelStorei(3317, j);
            GL11.glPixelStorei(3314, k);
            GL11.glPixelStorei(3316, l);
            GL11.glPixelStorei(3315, m);
            GL15.glBindBuffer(35052, i);
            MemoryUtil.memFree(byteBuffer);
        }

        samplerNearest = sampler(9728, 9728);
        samplerMip = sampler(9987, 9729);
        int r = GL11.glGetInteger(34229);
        int s = GL11.glGetInteger(34964);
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
        GL30.glBindVertexArray(r);
        GL15.glBindBuffer(34962, s);
        GpuTexture gpuTexture = GlTextures.wrap("clarity-env-probe", probeTex, 512, 512, 10, 4);
        GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
        GpuSampler gpuSampler =
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
        Textures.register(ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        registered = true;
        clearPending = true;
        lastUpdate = 0L;
    }

    private static boolean ensureScene(int i, int j) {
        if (sceneTex != 0 && sceneW == i && sceneH == j) {
            return true;
        }

        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);

        try {
            if (sceneTex == 0) {
                sceneTex = GL11.glGenTextures();
            }

            int l = Math.min(7, 1 + (int) Math.floor(Math.log(Math.max(i, j)) / Math.log(2.0)));
            GlStateManager._activeTexture(33985);
            GlStateManager._bindTexture(sceneTex);
            GL11.glTexParameteri(3553, 33084, 0);
            GL11.glTexParameteri(3553, 33085, l - 1);
            int m = 0;
            int n = i;

            for (int o = j; m < l; o = Math.max(1, o / 2)) {
                GL11.glTexImage2D(3553, m, 32856, n, o, 0, 6408, 5121, (ByteBuffer) null);
                m++;
                n = Math.max(1, n / 2);
            }

            GL30.glBindFramebuffer(36160, sceneFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, sceneTex, 0);
            boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
            sceneW = bl ? i : 0;
            sceneH = bl ? j : 0;
            return bl;
        } finally {
            GL15.glBindBuffer(35052, k);
        }
    }

    private static int fbo(int i) {
        int j = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(36160, j);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        if (GL30.glCheckFramebufferStatus(36160) != 36053) {
            throw new IllegalStateException("probe fbo");
        } else {
            return j;
        }
    }

    private static int sampler(int i, int j) {
        int k = GL33.glGenSamplers();
        GL33.glSamplerParameteri(k, 10241, i);
        GL33.glSamplerParameteri(k, 10240, j);
        GL33.glSamplerParameteri(k, 10242, 33071);
        GL33.glSamplerParameteri(k, 10243, 33071);
        return k;
    }

    public static void dispose() {
        if (registered) {
            try {
                Textures.release(ID);
            } catch (Throwable throwable) {
            }

            registered = false;
        }

        if (program != null) {
            program.delete();
            program = null;
        }

        for (int i : new int[] {probeTex, scratchTex, sceneTex}) {
            if (i != 0) {
                GL11.glDeleteTextures(i);
            }
        }

        sceneTex = 0;
        scratchTex = 0;
        probeTex = 0;

        for (int j : new int[] {probeFbo, scratchFbo, sceneFbo, readFbo}) {
            if (j != 0) {
                GL30.glDeleteFramebuffers(j);
            }
        }

        readFbo = 0;
        sceneFbo = 0;
        scratchFbo = 0;
        probeFbo = 0;

        for (int k : new int[] {samplerNearest, samplerMip}) {
            if (k != 0) {
                GL33.glDeleteSamplers(k);
            }
        }

        samplerMip = 0;
        samplerNearest = 0;
        if (vao != 0) {
            GL30.glDeleteVertexArrays(vao);
            vao = 0;
        }

        if (vbo != 0) {
            GL15.glDeleteBuffers(vbo);
            vbo = 0;
        }

        attachedH = 0;
        attachedW = 0;
        attachedId = 0;
        sceneH = 0;
        sceneW = 0;
        lastLevel = null;
        clearPending = true;
    }
}
