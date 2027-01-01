package dev.clarity.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ShaderCapes {
    public static final String[] IDS =
            new String[] {"clarity_aurora", "clarity_nebula", "clarity_flow", "clarity_circuit", "clarity_prism"};
    public static final Identifier TEX_ID = Identifier.fromNamespaceAndPath("clarity", "capes/shader_cape");
    private static final int W = 512;
    private static final int H = 256;
    private static volatile int style = -1;
    private static int program = 0;
    private static int vao = 0;
    private static int vbo = 0;
    private static int tex = 0;
    private static int fbo = 0;
    private static int logoTex = 0;
    private static int maskTex = 0;
    private static int locRes;
    private static int locTime;
    private static int locStyle;
    private static int locA;
    private static int locB;
    private static int locLogo;
    private static int locMask;
    private static int locHasMask;
    private static boolean failed = false;
    private static boolean registered = false;
    private static long lastDraw = 0L;
    private static final long START = System.nanoTime();

    private ShaderCapes() {}

    public static boolean isShaderCape(String string) {
        return styleOf(string) >= 0;
    }

    public static int styleOf(String string) {
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(string)) {
                return i;
            }
        }

        return -1;
    }

    public static Identifier select(String string) {
        style = styleOf(string);
        return style >= 0 && !failed ? TEX_ID : null;
    }

    public static void frame() {
        if (style >= 0 && !failed) {
            long l = System.nanoTime();
            if (!registered || l - lastDraw >= 16000000L) {
                lastDraw = l;

                try {
                    draw(l);
                } catch (Throwable throwable) {
                    failed = true;
                }
            }
        }
    }

    private static void draw(long l) {
        RenderSystem.assertOnRenderThread();

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            if (!ensure()) {
                return;
            }

            GL30.glBindFramebuffer(36160, fbo);
            GL11.glDrawBuffer(36064);
            GlStateManager._viewport(0, 0, 512, 256);
            GlStateManager._disableScissorTest();
            GlStateManager._disableDepthTest();
            GlStateManager._disableBlend();
            GlStateManager._disableCull();
            GL11.glColorMask(true, true, true, true);
            GlStateManager._activeTexture(33984);
            int i = GL11.glGetInteger(35097);
            GL33.glBindSampler(0, 0);
            GlStateManager._bindTexture(logoTex);
            GlStateManager._activeTexture(33985);
            int j = GL11.glGetInteger(35097);
            GL33.glBindSampler(1, 0);
            GlStateManager._bindTexture(maskTex);
            GlStateManager._activeTexture(33984);
            GL20.glUseProgram(program);
            int k = ThemeColors.getAccentRgb();
            int m = ThemeColors.getAccent2Rgb();
            GL20.glUniform2f(locRes, 512.0F, 256.0F);
            GL20.glUniform1f(locTime, (float) ((l - START) / 1.0E9 % 3600.0));
            GL20.glUniform1i(locStyle, style);
            GL20.glUniform3f(
                    locA, (k >> 16 & 0xFF) / 255.0F, (k >> 8 & 0xFF) / 255.0F, (k & 0xFF) / 255.0F);
            GL20.glUniform3f(
                    locB, (m >> 16 & 0xFF) / 255.0F, (m >> 8 & 0xFF) / 255.0F, (m & 0xFF) / 255.0F);
            GL20.glUniform1i(locLogo, 0);
            GL20.glUniform1i(locMask, 1);
            GL20.glUniform1i(locHasMask, maskTex != 0 ? 1 : 0);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(4, 0, 3);
            GL30.glBindVertexArray(0);
            GL33.glBindSampler(0, i);
            GL33.glBindSampler(1, j);
        }
    }

    private static boolean ensure() {
        if (program != 0 && registered) {
            return true;
        }

        if (program == 0) {
            program = link(read("shaders/cape/cape.vsh"), read("shaders/cape/cape.fsh"));
            locRes = GL20.glGetUniformLocation(program, "uRes");
            locTime = GL20.glGetUniformLocation(program, "uTime");
            locStyle = GL20.glGetUniformLocation(program, "uStyle");
            locA = GL20.glGetUniformLocation(program, "uA");
            locB = GL20.glGetUniformLocation(program, "uB");
            locLogo = GL20.glGetUniformLocation(program, "uLogo");
            locMask = GL20.glGetUniformLocation(program, "uMask");
            locHasMask = GL20.glGetUniformLocation(program, "uHasMask");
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
            logoTex = loadLogo();
            maskTex = loadElytraMask();
        }

        tex = GL11.glGenTextures();
        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(tex);
        GL11.glTexParameteri(3553, 33085, 0);
        int i = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, 512, 256, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, i);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(36160, fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, tex, 0);
        if (GL30.glCheckFramebufferStatus(36160) != 36053) {
            failed = true;
            return false;
        } else {
            GpuTexture gpuTexture = GlTextures.wrap("clarity-shader-cape", tex, 512, 256);
            GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            GpuSampler gpuSampler =
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            Textures.register(TEX_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
            registered = true;
            return true;
        }
    }

    private static int loadElytraMask() {
        for (String string : new String[] {"textures/entity/equipment/wings/elytra.png", "textures/entity/elytra.png"}) {
            try {
                ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
                String string1 = String.valueOf(string);

                try (InputStream inputStream =
                        resourceManager.open(Identifier.parse("minecraft:" + string1))) {
                    int i = upload(inputStream.readAllBytes(), 9728);
                    if (i != 0) {
                        return i;
                    }
                }
            } catch (Throwable throwable1) {
            }
        }

        return 0;
    }

    private static int loadLogo() {
        byte[] b;
        try (InputStream inputStream = ClResource.stream(ShaderCapes.class, "/assets/clarity/textures/fx/clarity_logo.png")) {
            if (inputStream == null) {
                return 0;
            }

            b = inputStream.readAllBytes();
        } catch (Exception exception) {
            return 0;
        }

        return upload(b, 9729);
    }

    private static int upload(byte[] b, int i) {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);
        byteBuffer.put(b).flip();

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                return 0;
            }

            try {
                int j = GL11.glGenTextures();
                GlStateManager._activeTexture(33984);
                GlStateManager._bindTexture(j);
                GL11.glTexParameteri(3553, 10241, i);
                GL11.glTexParameteri(3553, 10240, i);
                GL11.glTexParameteri(3553, 10242, 33071);
                GL11.glTexParameteri(3553, 10243, 33071);
                GL11.glTexParameteri(3553, 33085, 0);
                int k = GL11.glGetInteger(35055);
                GL15.glBindBuffer(35052, 0);
                int l = GL11.glGetInteger(3317);
                int m = GL11.glGetInteger(3314);
                GL11.glPixelStorei(3317, 4);
                int n = GL11.glGetInteger(3316);
                int o = GL11.glGetInteger(3315);
                GL11.glPixelStorei(3314, 0);
                GL11.glPixelStorei(3316, 0);
                GL11.glPixelStorei(3315, 0);
                GL11.glTexImage2D(
                        3553,
                        0,
                        32856,
                        intBuffer.get(0),
                        intBuffer1.get(0),
                        0,
                        6408,
                        5121,
                        byteBuffer1);
                GL11.glPixelStorei(3317, l);
                GL11.glPixelStorei(3314, m);
                GL11.glPixelStorei(3316, n);
                GL11.glPixelStorei(3315, o);
                GL15.glBindBuffer(35052, k);
                return j;
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private static int link(String string, String string1) {
        int i = compile(35633, string);
        int j = compile(35632, string1);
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
            throw new RuntimeException("cape shader link failed");
        } else {
            return k;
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

    private static String read(String string) {
        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(ShaderCapes.class, "/assets/clarity/" + string1)) {
                if (inputStream == null) {
                    String string2 = String.valueOf(string);
                    throw new RuntimeException("missing " + string2);
                } else {
                    return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
    }
}
