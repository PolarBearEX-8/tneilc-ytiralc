package dev.clarity.menu;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import dev.clarity.Clarity;
import dev.clarity.clickgui.RawGlState;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.Shader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

public final class NightScene {
    public static final float UNIT = 40.0F;
    public static final float DROP = 130.0F;
    private static final float EYE = 6.5F;
    private static final float DIST = 19.0F;
    private static final float NEAR = 1.0F;
    private static final float FAR = 150.0F;
    private static final int FEET = 32;
    private static boolean failed;
    private static Shader block;
    private static Shader sky;
    private static BlockStateModelSet models;
    private static CompletableFuture<NightWorld> building;
    private static int fbo;
    private static int colour;
    private static int depth;
    private static int w;
    private static int h;
    private static int tri;
    private static int sampler;
    private static int moon;
    private static int clouds;
    private static int light;
    private static int[] land;
    private static int[][] letters;
    private static int[][] toys;
    private static float time;
    private static float eyeX;
    private static float eyeY;
    private static final float[] MAT = new float[16];
    private static final float[] feet = new float[128];

    private NightScene() {}

    public static boolean on() {
        return !failed && MainMenu.interactable();
    }

    public static boolean ready() {
        return on() && land != null;
    }

    public static float floor(float f) {
        return f - 130.0F;
    }

    public static int toys() {
        return NightWorld.toys().length;
    }

    public static float[][] ledges(float f, float g) {
        float hx = floor(g);
        ArrayList<float[]> arrayList = new ArrayList<>();
        int i = (int) (f / 40.0F / 2.0F) + 2;

        for (int j = -i; j <= i; j++) {
            int k = NightWorld.height(j, 0);
            if (k > 0) {
                arrayList.add(
                        new float[] {
                            f / 2.0F + (j - 0.5F) * 40.0F,
                            hx - k * 40.0F,
                            f / 2.0F + (j + 0.5F) * 40.0F,
                            hx + 400.0F
                        });
            }
        }

        return arrayList.toArray(new float[0][]);
    }

    public static boolean prepare() {
        if (!on()) {
            return true;
        }

        BlockStateModelSet blockStateModelSet =
                Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        if (blockStateModelSet == null) {
            return false;
        }

        if (blockStateModelSet != models) {
            models = blockStateModelSet;
            free();
            building = CompletableFuture.supplyAsync(() -> new NightWorld(blockStateModelSet));
        }

        if (building == null) {
            return land != null;
        }

        if (!building.isDone()) {
            return false;
        }

        try (RawGlState rawGlState = RawGlState.capture()) {
            if (block == null) {
                setup();
            }

            upload((NightWorld) building.join());
        } catch (Throwable throwable) {
            fail(throwable);
        }

        building = null;
        return true;
    }

    private static void fail(Throwable throwable) {
        failed = true;
        Clarity.LOGGER.warn("[Clarity] night menu scene failed", throwable);
    }

    private static void free() {
        if (land != null) {
            drop(land);

            for (int[] i : letters) {
                drop(i);
            }

            for (int[] j : toys) {
                drop(j);
            }

            GL33C.glDeleteTextures(light);
            land = null;
        }
    }

    private static void drop(int[] i) {
        GL33C.glDeleteVertexArrays(i[0]);
        GL33C.glDeleteBuffers(i[2]);
    }

    private static void upload(NightWorld nightWorld) {
        letters = new int[nightWorld.letters.length][];
        toys = new int[nightWorld.toys.length][];

        for (int i = 0; i < letters.length; i++) {
            letters[i] = vao(nightWorld.letters[i]);
        }

        for (int j = 0; j < toys.length; j++) {
            toys[j] = vao(nightWorld.toys[j]);
        }

        unpack();
        light = GL33C.glGenTextures();
        GL33C.glActiveTexture(33984);
        GL33C.glBindTexture(32879, light);
        GL33C.glTexImage3D(32879, 0, 33323, 64, 16, 8, 0, 33319, 5121, nightWorld.light);
        GL33C.glTexParameteri(32879, 10241, 9729);
        GL33C.glTexParameteri(32879, 10240, 9729);
        GL33C.glTexParameteri(32879, 10242, 33071);
        GL33C.glTexParameteri(32879, 10243, 33071);
        GL33C.glTexParameteri(32879, 32882, 33071);
        GL33C.glBindTexture(32879, 0);
        land = vao(nightWorld.land);
    }

    private static int[] vao(NightWorld.Mesh mesh) {
        int i = mesh.count();
        int j = GL33C.glGenVertexArrays();
        int k = GL33C.glGenBuffers();
        GL33C.glBindVertexArray(j);
        GL33C.glBindBuffer(34962, k);
        GL33C.glBufferData(34962, mesh.data.flip(), 35044);
        byte b = 28;
        GL33C.glEnableVertexAttribArray(0);
        GL33C.glVertexAttribPointer(0, 3, 5126, false, b, 0L);
        GL33C.glEnableVertexAttribArray(1);
        GL33C.glVertexAttribPointer(1, 2, 5126, false, b, 12L);
        GL33C.glEnableVertexAttribArray(2);
        GL33C.glVertexAttribPointer(2, 4, 5121, true, b, 20L);
        GL33C.glEnableVertexAttribArray(3);
        GL33C.glVertexAttribPointer(3, 4, 5121, false, b, 24L);
        GL33C.glBindVertexArray(0);
        GL33C.glBindBuffer(34962, 0);
        return new int[] {j, i, k};
    }

    private static void unpack() {
        GL33C.glBindBuffer(35052, 0);
        GL33C.glPixelStorei(3317, 1);
        GL33C.glPixelStorei(3314, 0);
        GL33C.glPixelStorei(3316, 0);
        GL33C.glPixelStorei(3315, 0);
        GL33C.glPixelStorei(32877, 0);
        GL33C.glPixelStorei(32878, 0);
    }

    private static int image(String string, int i) throws Exception {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        String string1 = String.valueOf(string);

        BufferedImage bufferedImage;
        try (InputStream inputStream =
                resourceManager.open(
                        Identifier.withDefaultNamespace("textures/environment/" + string1 + ".png"))) {
            bufferedImage = ImageIO.read(inputStream);
        }

        int l = bufferedImage.getWidth();
        int j = bufferedImage.getHeight();
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(l * j * 4);

        for (int k : bufferedImage.getRGB(0, 0, l, j, null, 0, l)) {
            byteBuffer
                    .put((byte) (k >> 16))
                    .put((byte) (k >> 8))
                    .put((byte) k)
                    .put((byte) (k >>> 24));
        }

        byteBuffer.flip();
        unpack();
        int m = GL33C.glGenTextures();
        GL33C.glActiveTexture(33984);
        GL33C.glBindTexture(3553, m);
        GL33C.glTexImage2D(3553, 0, 32856, l, j, 0, 6408, 5121, byteBuffer);
        MemoryUtil.memFree(byteBuffer);
        GL33C.glGenerateMipmap(3553);
        GL33C.glTexParameteri(3553, 10241, 9987);
        GL33C.glTexParameteri(3553, 10240, 9728);
        GL33C.glTexParameteri(3553, 10242, i);
        GL33C.glTexParameteri(3553, 10243, i);
        GL33C.glBindTexture(3553, 0);
        return m;
    }

    private static void setup() throws Exception {
        block = new Shader("menu", "night");
        sky = new Shader("menu", "night_sky");
        moon = image("celestial/moon/full_moon", 33071);
        clouds = image("clouds", 10497);
        sampler = GL33C.glGenSamplers();
        GL33C.glSamplerParameteri(sampler, 10241, 9986);
        GL33C.glSamplerParameteri(sampler, 10240, 9728);
        GL33C.glSamplerParameteri(sampler, 10242, 33071);
        GL33C.glSamplerParameteri(sampler, 10243, 33071);
        tri = GL33C.glGenVertexArrays();
        GL33C.glBindVertexArray(tri);
        GL33C.glBindBuffer(34962, GL33C.glGenBuffers());
        GL33C.glBufferData(
                34962,
                new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                35044);
        GL33C.glEnableVertexAttribArray(0);
        GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
        GL33C.glBindVertexArray(0);
    }

    private static void targets(int i, int j) {
        if (fbo == 0 || i != w || j != h) {
            w = i;
            h = j;
            if (fbo == 0) {
                fbo = GL33C.glGenFramebuffers();
                colour = GL33C.glGenRenderbuffers();
                depth = GL33C.glGenRenderbuffers();
            }

            int k = Math.min(4, GL33C.glGetInteger(36183));
            GL33C.glBindRenderbuffer(36161, colour);
            GL33C.glRenderbufferStorageMultisample(36161, k, 32856, w, h);
            GL33C.glBindRenderbuffer(36161, depth);
            GL33C.glRenderbufferStorageMultisample(36161, k, 33190, w, h);
            GL33C.glBindRenderbuffer(36161, 0);
            GL33C.glBindFramebuffer(36160, fbo);
            GL33C.glFramebufferRenderbuffer(36160, 36064, 36161, colour);
            GL33C.glFramebufferRenderbuffer(36160, 36096, 36161, depth);
        }
    }

    private static void bind(int i, int j, int k, int l) {
        GL33C.glActiveTexture(33984 + i);
        GL33C.glBindSampler(i, l);
        GL33C.glBindTexture(j, k);
    }

    public static boolean render(int i, int j, float f, float g, float h, float k, int l) {
        if (prepare() && !failed && land != null) {
            try {
                time = (time + g) % 7200.0F;
                eyeX = h * 0.7F;
                eyeY = 6.5F - k * 0.3F;
                targets(i, j);
                float m = i / f;
                float n = j / f;
                GL33C.glDisable(3089);
                GL33C.glDisable(3042);
                GL33C.glDisable(2884);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glDepthMask(true);
                GL33C.glDepthFunc(515);
                GL33C.glClearDepth(1.0);
                GL33C.glBindFramebuffer(36160, fbo);
                GL33C.glViewport(0, 0, i, j);
                GL33C.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
                GL33C.glClear(16640);
                GL33C.glDisable(2929);
                bind(1, 3553, clouds, 0);
                bind(0, 3553, moon, 0);
                sky.bind();
                sky.setUniform1i("uMoon", 0);
                sky.setUniform1i("uClouds", 1);
                sky.setUniform2f("uScale", m / 760.0F, n / 760.0F);
                sky.setUniform2f("uCentre", 0.5F, (130.0F + eyeY * 40.0F) / n);
                sky.setUniform1f("uTime", time);
                sky.setUniform1f("uEye", eyeX);
                GL33C.glBindVertexArray(tri);
                GL33C.glDrawArrays(4, 0, 3);
                GL33C.glEnable(2929);
                Minecraft minecraft = Minecraft.getInstance();
                bind(1, 32879, light, 0);
                bind(
                        0,
                        3553,
                        RawFramebufferUtil.getGlId(
                                minecraft
                                        .getTextureManager()
                                        .getTexture(TextureAtlas.LOCATION_BLOCKS)
                                        .textureView()
                                        .texture()),
                        sampler);
                block.bind();
                block.setUniform4f("uLens", eyeX, eyeY, 19.0F, 0.0F);
                block.setUniform4f(
                        "uScreen",
                        40.0F / (m / 2.0F),
                        40.0F / (n / 2.0F),
                        130.0F / (n / 2.0F) - 1.0F,
                        0.0F);
                block.setUniform2f("uRange", 1.0F, 150.0F);
                block.setUniform1f("uTime", time);
                block.setUniform1i("uBlocks", 0);
                block.setUniform1i("uLight", 1);
                block.setUniform3f(
                        "uAccent",
                        (l >> 16 & 0xFF) / 255.0F,
                        (l >> 8 & 0xFF) / 255.0F,
                        (l & 0xFF) / 255.0F);
                int[] o = new int[] {0};
                MainMenuScreen.LETTERS.feet(
                        (s, t, u) -> {
                            if (o[0] < 32) {
                                int v = o[0]++ * 4;
                                feet[v] = (s - m / 2.0F) / 40.0F;
                                feet[v + 1] = (t - m / 2.0F) / 40.0F;
                                feet[v + 2] = (n - 130.0F - u) / 40.0F;
                            }
                        });
                block.setUniform4fv("uFeet[0]", feet);
                block.setUniform1i("uFeetCount", o[0]);
                block.setUniform1f("uMoving", 0.0F);
                block.setUniform1f("uGrab", 0.0F);
                model(0.0F, 0.0F, 0.0F, 1.0F);
                draw(land);
                block.setUniform1f("uMoving", 1.0F);
                MainMenuScreen.LETTERS.each(
                        (r, s, t, u, v, w) -> {
                            boolean bl = r < letters.length;
                            block.setUniform1f("uGrab", w);
                            model(
                                    (s - m / 2.0F) / 40.0F,
                                    (n - 130.0F - t) / 40.0F,
                                    -u,
                                    bl ? 1.0F : v / 40.0F);
                            draw(bl ? letters[r] : toys[r - letters.length]);
                        });
                block.unbind();
                GL33C.glBindVertexArray(0);
                bind(1, 32879, 0, 0);
                bind(0, 3553, 0, 0);
                GL33C.glDisable(2929);
                return true;
            } catch (Throwable throwable) {
                fail(throwable);
                return false;
            }
        } else {
            return false;
        }
    }

    private static void draw(int[] i) {
        GL33C.glBindVertexArray(i[0]);
        GL33C.glDrawArrays(4, 0, i[1]);
    }

    public static void resolve(int i) {
        GL33C.glBindFramebuffer(36008, fbo);
        GL33C.glBindFramebuffer(36009, i);
        GL33C.glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, 16384, 9728);
        GL33C.glBindFramebuffer(36160, i);
    }

    private static void model(float f, float g, float h, float i) {
        float j = (float) Math.cos(h) * i;
        float k = (float) Math.sin(h) * i;
        MAT[0] = j;
        MAT[1] = k;
        MAT[4] = -k;
        MAT[5] = j;
        MAT[10] = i;
        MAT[12] = f;
        MAT[13] = g;
        MAT[15] = 1.0F;
        block.setUniformMatrix4f("uModel", MAT);
    }
}
