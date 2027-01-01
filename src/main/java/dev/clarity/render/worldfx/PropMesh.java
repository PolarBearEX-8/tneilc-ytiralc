package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import javax.imageio.ImageIO;
import dev.clarity.Clarity;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class PropMesh {
    private static final String ROOT = "/assets/clarity/models/props/";
    public static final PropMesh CROWN = new PropMesh("crown");
    public static final PropMesh SLEIGH = new PropMesh("sleigh");
    public static final PropMesh JETSKI = new PropMesh("jetski");
    public static final PropMesh JETBAR = new PropMesh("jetbar");
    public static final PropMesh PIRATE = new PropMesh("pirate");
    public static final PropMesh SHIPWHEEL = new PropMesh("shipwheel");
    public static final PropMesh CLOTH = new PropMesh("cloth");
    public static final PropMesh HOVERBOARD = new PropMesh("hoverboard");
    public static final PropMesh SKATEBOARD = new PropMesh("skateboard");
    public static final PropMesh SKATEWHEEL = new PropMesh("skatewheel");
    private static final Map<String, Integer> TEXTURES = new HashMap<>();
    private static int sampler;
    private static int artSampler;
    private final String name;
    private CompletableFuture<float[]> loading;
    private int vao;
    private int count;
    private boolean uploaded;
    private boolean failed;

    private PropMesh(String string) {
        this.name = string;
    }

    public boolean ready() {
        if (this.uploaded) {
            return true;
        }

        if (this.failed) {
            return false;
        }

        if (this.loading == null) {
            this.loading = CompletableFuture.supplyAsync(this::parse);
        }

        if (!this.loading.isDone()) {
            return false;
        }

        try {
            this.upload((float[]) this.loading.get());
            this.uploaded = true;
        } catch (Throwable throwable) {
            this.failed = true;
            Logger logger = Clarity.LOGGER;
            String string = String.valueOf(this.name);
            logger.warn("[Clarity] prop model failed to load: " + string, throwable);
        }

        this.loading = null;
        return this.uploaded;
    }

    private float[] parse() {
        try {
            String string = String.valueOf(this.name);

            try (InputStream inputStream =
                    ClResource.stream(PropMesh.class, "/assets/clarity/models/props/" + string + ".prop")) {
                if (inputStream == null) {
                    String string1 = String.valueOf(this.name);
                    throw new IllegalStateException("missing " + string1);
                }

                DataInputStream dataInputStream =
                        new DataInputStream(
                                new BufferedInputStream(new GZIPInputStream(inputStream), 65536));
                int i = dataInputStream.readInt();
                int j = dataInputStream.readInt();
                float[] f = new float[i * 8];

                for (int k = 0; k < i; k++) {
                    for (int l = 0; l < 3; l++) {
                        f[k * 8 + l] = dataInputStream.readInt() / 10000.0F;
                    }
                }

                for (int m = 0; m < i; m++) {
                    for (int p = 0; p < 3; p++) {
                        f[m * 8 + 5 + p] = dataInputStream.readByte() / 127.0F;
                    }
                }

                for (int n = 0; n < i; n++) {
                    f[n * 8 + 3] = dataInputStream.readUnsignedByte();
                }

                for (int o = 0; o < i; o++) {
                    f[o * 8 + 4] = dataInputStream.readUnsignedByte() / 255.0F;
                }

                float[] g = new float[j * 8];

                for (int q = 0; q < j; q++) {
                    System.arraycopy(f, dataInputStream.readInt() * 8, g, q * 8, 8);
                }

                return g;
            }
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private void upload(float[] f) {
        FloatBuffer floatBuffer = MemoryUtil.memAllocFloat(f.length);
        floatBuffer.put(f).flip();

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            this.vao = GL30.glGenVertexArrays();
            int i = GL15.glGenBuffers();
            GL30.glBindVertexArray(this.vao);
            GL15.glBindBuffer(34962, i);
            GL15.glBufferData(34962, floatBuffer, 35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 32, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, 5126, false, 32, 12L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 3, 5126, false, 32, 20L);
            GL30.glBindVertexArray(0);
            this.count = f.length / 8;
        } finally {
            MemoryUtil.memFree(floatBuffer);
        }
    }

    private static int texture(String string) {
        Integer integer = (Integer) TEXTURES.get(string);
        if (integer != null) {
            return integer;
        }

        int i = 0;

        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(PropMesh.class, "/assets/clarity/models/props/" + string1 + ".png")) {
                BufferedImage bufferedImage = ImageIO.read(inputStream);
                int j = bufferedImage.getWidth();
                int k = bufferedImage.getHeight();
                int[] l = bufferedImage.getRGB(0, 0, j, k, null, 0, j);
                ByteBuffer byteBuffer = MemoryUtil.memAlloc(j * k * 4);

                for (int m : l) {
                    byteBuffer
                            .put((byte) (m >> 16))
                            .put((byte) (m >> 8))
                            .put((byte) m)
                            .put((byte) (m >>> 24));
                }

                byteBuffer.flip();

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    i = GL11.glGenTextures();
                    GlStateManager._activeTexture(33984);
                    GlStateManager._bindTexture(i);
                    GL15.glBindBuffer(35052, 0);
                    GL11.glPixelStorei(3317, 1);
                    GL11.glPixelStorei(3314, 0);
                    GL11.glPixelStorei(3315, 0);
                    GL11.glPixelStorei(3316, 0);
                    GL11.glTexImage2D(3553, 0, 32856, j, k, 0, 6408, 5121, byteBuffer);
                    GL30.glGenerateMipmap(3553);
                    if (sampler == 0) {
                        sampler = GL33.glGenSamplers();
                        GL33.glSamplerParameteri(sampler, 10241, 9728);
                        GL33.glSamplerParameteri(sampler, 10240, 9728);
                        artSampler = GL33.glGenSamplers();
                        GL33.glSamplerParameteri(artSampler, 10241, 9987);
                        GL33.glSamplerParameteri(artSampler, 10240, 9729);
                        GL33.glSamplerParameteri(artSampler, 10242, 33071);
                        GL33.glSamplerParameteri(artSampler, 10243, 33071);
                    }
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }
            }
        } catch (Throwable throwable2) {
            Logger logger = Clarity.LOGGER;
            String string2 = String.valueOf(string);
            logger.warn("[Clarity] prop texture failed to load: " + string2, throwable2);
        }

        TEXTURES.put(string, i);
        return i;
    }

    public void draw(float[] f, PropMesh.Look look) {
        this.draw(f, look, "palette", 0.0F, null, 0.0F, 0.0F);
    }

    public void cloth(
            float[] f,
            PropMesh.Look look,
            String string,
            boolean bl,
            float g,
            float h,
            float i,
            float j,
            float k) {
        this.draw(f, look, string, bl ? 2.0F : 1.0F, new float[] {g, h, i}, j, k);
    }

    private void draw(
            float[] f, PropMesh.Look look, String string, float g, float[] h, float i, float j) {
        if (this.ready()) {
            int k = texture(string);
            if (k != 0) {
                EnvProbe.ensure();
                int l = EnvProbe.texture();
                float[] m = CosmeticRender.sun();
                float n = CosmeticRender.day();
                Consumer<Shader> consumer =
                        shader -> {
                            shader.setUniform1i("uTex", 0);
                            shader.setUniform1i("uEnv", 1);
                            shader.setUniform1f("uEnvOn", l != 0 ? 1.0F : 0.0F);
                            shader.setUniform3f("uSun", m[0], m[1], m[2]);
                            shader.setUniform1f("uDay", n);
                            shader.setUniform1f("uLight", look.light);
                            shader.setUniform1f("uFull", look.fullbright ? 1.0F : 0.0F);
                            shader.setUniform1f("uOpacity", look.opacity);
                            shader.setUniform3f(
                                    "uTintA", look.tintA[0], look.tintA[1], look.tintA[2]);
                            shader.setUniform3f(
                                    "uTintB", look.tintB[0], look.tintB[1], look.tintB[2]);
                            shader.setUniform3f("uGlow", look.glow[0], look.glow[1], look.glow[2]);
                            shader.setUniform1f("uGlowAmt", look.glowAmt);
                            shader.setUniform1f("uCloth", g);
                            if (h != null) {
                                shader.setUniform4f("uSize", h[0], h[1], h[2], 0.0F);
                                shader.setUniform1f("uTime", i);
                                shader.setUniform1f("uWind", j);
                            }

                            EnvProbe.touch();
                            shader.setUniformMatrix4f("uModel", f);
                        };
                WorldFx.drawMesh(
                        "prop",
                        this.vao,
                        this.count,
                        k,
                        g > 0.0F ? artSampler : sampler,
                        l,
                        EnvProbe.sampler(),
                        true,
                        consumer);
            }
        }
    }

    public static float light(double d, double e, double f) {
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel == null) {
            return 1.0F;
        }

        try {
            return Math.max(
                    0.05F,
                    clientLevel.getMaxLocalRawBrightness(BlockPos.containing(d, e, f)) / 15.0F);
        } catch (Throwable throwable) {
            return 1.0F;
        }
    }

    public static final class Look {
        public float[] tintA = new float[] {0.75F, 0.09F, 0.12F};
        public float[] tintB = new float[] {0.92F, 0.92F, 0.94F};
        public float[] glow = new float[] {0.35F, 0.78F, 1.0F};
        public float glowAmt = 1.0F;
        public float light = 1.0F;
        public float opacity = 1.0F;
        public boolean fullbright;
    }
}
