package dev.clarity.menu;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import dev.clarity.clickgui.Canvas;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.render.Shader;
import dev.clarity.util.ClResource;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

public final class LaunchIntro {
    private static final int WAITING = 0;
    private static final int LOADING = 1;
    private static final int MORPHING = 2;
    private static final int DONE = 3;
    private static final int REPLAY = 4;
    private static final float MOVE = 0.8F;
    private static final float LEAD = 0.14F;
    private static final float REVEAL = 0.42F;
    private static int phase = 0;
    private static float clock;
    private static float shown;
    private static float target;
    private static float life;
    private static long last;
    private static float logoX;
    private static float logoY;
    private static float logoSize;
    private static Shader shader;
    private static final int[] tex = new int[3];

    private LaunchIntro() {}

    public static boolean waiting() {
        return (phase == 0 || phase == 1)
                && MainMenu.launchAnimation()
                && !MenuRenderer.hasFailed();
    }

    public static boolean running() {
        return phase == 2 || phase == 4;
    }

    public static void replay() {
        if (phase == 3 && MainMenu.launchAnimation()) {
            phase = 4;
            clock = 0.0F;
            last = 0L;
        }
    }

    public static void cancel() {
        phase = 3;
    }

    public static void skip() {
        if (running()) {
            phase = 3;
        }
    }

    private static float tick() {
        long l = System.nanoTime();
        float f = last == 0L ? 0.0F : Math.min(0.033333335F, (float) (l - last) / 1.0E9F);
        last = l;
        clock += f;
        life += f;
        return f;
    }

    public static void loading(float f) {
        if (phase == 0) {
            phase = 1;
            clock = 0.0F;
            last = 0L;
        }

        float g = tick();
        target = Math.max(target, f);
        shown = shown + (target - shown) * (1.0F - (float) Math.exp(-g * 12.0F));
        if (target >= 0.999F) {
            shown = Math.min(1.0F, shown + g * 2.5F);
        }
    }

    public static boolean loaded() {
        return clock > 0.42F && shown > 0.995F;
    }

    public static void handOver() {
        phase = 2;
        clock = 0.0F;
        last = 0L;
    }

    private static float move() {
        return phase == 4
                ? smooth((clock - 0.14F) / 0.8F)
                : (phase == 2 ? smooth(clock / 0.8F) : (phase == 3 ? 1.0F : 0.0F));
    }

    public static void place(float f, float g, float h) {
        logoX = f;
        logoY = g;
        logoSize = h;
    }

    public static float menuAge() {
        return clock - (phase == 4 ? 0.14F : 0.0F) - 0.44000003F;
    }

    public static float reveal() {
        return smooth((move() - 0.35F) / 0.65F);
    }

    public static void advance() {
        if (running()) {
            tick();
            if (clock >= 0.8F + (phase == 4 ? 0.14F : 0.0F)) {
                phase = 3;
            }
        }
    }

    private static float smooth(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * (3.0F - 2.0F * f);
    }

    public static void text(Canvas canvas, float f, float g) {
        if (phase == 1) {
            float h = 15.0F;
            float i = 9.4F;
            float j = g * 0.5F + g * 0.345F;
            byte b = 40;
            int k = Math.round(shown * b);
            float l = Math.min(1.0F, clock / 0.25F) * 0.9F;
            float m = f / 2.0F - (b + 2) * i / 2.0F;

            for (int n = 0; n < b + 2; n++) {
                boolean bl = n == 0 || n == b + 1;
                boolean bl1 = n <= k;
                String string =
                        n == 0
                                ? "["
                                : (n == b + 1
                                        ? "]"
                                        : (bl1
                                                ? (n == k && k < b ? ">" : "=")
                                                : "."));
                canvas.text(
                        "inter-med",
                        h,
                        m + n * i + i / 2.0F,
                        j,
                        18,
                        argb(bl ? 0.55F * l : (bl1 ? l : 0.22F * l)),
                        string);
            }

            String string2 = "inter";
            float o = f / 2.0F;
            float p = j + 26.0F;
            int q = argb(0.42F * l);
            String string1 = String.valueOf(Math.round(shown * 100.0F));
            canvas.text(string2, 12.5F, o, p, 18, q, string1 + "%");
        }
    }

    private static int argb(float f) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F) << 24 | 16777215;
    }

    public static void pass(int i, int j, float f, int k, Runnable runnable) {
        if (phase == 1 || running()) {
            if (shader == null) {
                try {
                    shader = new Shader("menu", "ascii");
                } catch (Exception exception) {
                    phase = 3;
                    return;
                }

                tex[0] = load("clarity_logo");
                tex[1] = load("clarity_logo_clean");
                tex[2] = load("ascii");
            }

            float g = Math.min(j * 1.05F, i * 0.85F);
            float h = (i - g) / 2.0F;
            float l = (j - g) / 2.0F - j * 0.035F;
            float m = move();
            float n = g * (float) Math.pow(logoSize * f / g, m);
            float o = Math.abs(logoSize * f - g) < 1.0F ? m : (n - g) / (logoSize * f - g);
            float p = h + (logoX * f - h) * o;
            float q = l + (logoY * f - l) * o;
            GL33C.glViewport(0, 0, i, j);
            GL33C.glDisable(3089);
            GL33C.glDisable(2929);
            GL33C.glDisable(2884);
            GL33C.glEnable(3042);
            GL33C.glBlendEquation(32774);
            GL33C.glBlendFuncSeparate(1, 771, 1, 771);

            for (int r = 0; r < 3; r++) {
                GL33C.glActiveTexture(33984 + r);
                GL33C.glBindSampler(r, 0);
                GL33C.glBindTexture(3553, tex[r]);
            }

            shader.bind();
            shader.setUniform1i("uLogo", 0);
            shader.setUniform1i("uSharp", 1);
            shader.setUniform1i("uGlyphs", 2);
            shader.setUniform2f("uRes", i, j);
            shader.setUniform3f("uRect", p, q, n);
            shader.setUniform2f("uGrid", 132.0F, 74.0F);
            shader.setUniform1f("uTime", life);
            shader.setUniform1f("uReveal", phase == 2 ? 1.6F : clock / 0.42F);
            shader.setUniform1f("uMove", m);
            shader.setUniform1f("uBack", 1.0F - smooth(m / 0.95F));
            shader.setUniform3f(
                    "uTint",
                    (k >> 16 & 0xFF) / 255.0F,
                    (k >> 8 & 0xFF) / 255.0F,
                    (k & 0xFF) / 255.0F);
            runnable.run();
            shader.unbind();

            for (int s = 2; s >= 0; s--) {
                GL33C.glActiveTexture(33984 + s);
                GL33C.glBindTexture(3553, 0);
            }
        }
    }

    private static int load(String string) {
        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(LaunchIntro.class, "/assets/clarity/textures/fx/" + string1 + ".png")) {
                BufferedImage bufferedImage = ImageIO.read(inputStream);
                int i = bufferedImage.getWidth();
                int j = bufferedImage.getHeight();
                ByteBuffer byteBuffer = MemoryUtil.memAlloc(i * j * 4);

                for (int k : bufferedImage.getRGB(0, 0, i, j, null, 0, i)) {
                    byteBuffer
                            .put((byte) (k >> 16))
                            .put((byte) (k >> 8))
                            .put((byte) k)
                            .put((byte) (k >>> 24));
                }

                byteBuffer.flip();
                int l = GL33C.glGenTextures();
                GL33C.glActiveTexture(33984);
                GL33C.glBindTexture(3553, l);
                GL33C.glBindBuffer(35052, 0);
                GL33C.glPixelStorei(3317, 1);
                GL33C.glPixelStorei(3314, 0);
                GL33C.glPixelStorei(3316, 0);
                GL33C.glPixelStorei(3315, 0);
                GL33C.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, byteBuffer);
                GL33C.glGenerateMipmap(3553);
                GL33C.glTexParameteri(3553, 10241, 9987);
                GL33C.glTexParameteri(3553, 10240, 9729);
                GL33C.glTexParameteri(3553, 10242, 33071);
                GL33C.glTexParameteri(3553, 10243, 33071);
                MemoryUtil.memFree(byteBuffer);
                return l;
            }
        } catch (Exception exception) {
            return 0;
        }
    }
}
