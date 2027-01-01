package dev.clarity.render.worldfx;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import dev.clarity.Clarity;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class WeaponMesh {
    private static final String ROOT = "/assets/clarity/models/";
    public static final WeaponMesh KARAMBIT = new WeaponMesh("karambit/karambit", "karambit/karambit");
    public static final WeaponMesh BUTTERFLY = new WeaponMesh("butterfly/hold", "butterfly/butterfly");
    public static final WeaponMesh BLADE = new WeaponMesh("butterfly/blade", "butterfly/butterfly");
    public static final WeaponMesh HANDLE = new WeaponMesh("butterfly/swing", "butterfly/butterfly");
    public static final WeaponMesh ROBLOX = new WeaponMesh("robloxknife/robloxknife", "robloxknife/robloxknife");
    public static final WeaponMesh PISTOL = new WeaponMesh("pistol/pistol", "pistol/pistol");
    public static final WeaponMesh SLIDE = new WeaponMesh("pistol/slide", "pistol/pistol");
    public static final WeaponMesh BOOMBOX = new WeaponMesh("boombox/boombox", "boombox/boombox");
    private final String obj;
    private final String tex;
    private CompletableFuture<float[]> loading;
    private int vao;
    private int vbo;
    private int count;
    private int texture;
    private int sampler;
    private boolean uploaded;
    private boolean failed;

    private WeaponMesh(String string, String string1) {
        String string2 = String.valueOf(string);
        this.obj = "/assets/clarity/models/" + string2 + ".obj";
        String string3 = String.valueOf(string1);
        this.tex = "/assets/clarity/models/" + string3 + ".png";
    }

    public int vao() {
        return this.vao;
    }

    public int count() {
        return this.count;
    }

    public int texture() {
        return this.texture;
    }

    public int sampler() {
        return this.sampler;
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
            String string = String.valueOf(this.obj);
            logger.warn("[Clarity] weapon model failed to load: " + string, throwable);
        }

        this.loading = null;
        return this.uploaded;
    }

    private float[] parse() {
        try (InputStream inputStream = ClResource.stream(WeaponMesh.class, this.obj)) {
            if (inputStream == null) {
                String string1 = String.valueOf(this.obj);
                throw new IllegalStateException("missing " + string1);
            }

            float[] f = new float[65536];
            float[] g = new float[32768];
            float[] h = new float[65536];
            int i = 0;
            int j = 0;
            int k = 0;
            int[] l = new int[32768];
            int m = 0;
            BufferedReader bufferedReader =
                    new BufferedReader(
                            new InputStreamReader(inputStream, StandardCharsets.US_ASCII));

            String string;
            while ((string = bufferedReader.readLine()) != null) {
                if (string.startsWith("v ")) {
                    String[] strings4 = string.trim().split("\\s+");
                    if (i + 3 > f.length) {
                        f = Arrays.copyOf(f, f.length * 2);
                    }

                    f[i++] = Float.parseFloat(strings4[1]);
                    f[i++] = Float.parseFloat(strings4[2]);
                    f[i++] = Float.parseFloat(strings4[3]);
                } else if (string.startsWith("vt ")) {
                    String[] strings3 = string.trim().split("\\s+");
                    if (j + 2 > g.length) {
                        g = Arrays.copyOf(g, g.length * 2);
                    }

                    g[j++] = Float.parseFloat(strings3[1]);
                    g[j++] = 1.0F - Float.parseFloat(strings3[2]);
                } else if (string.startsWith("vn ")) {
                    String[] strings2 = string.trim().split("\\s+");
                    if (k + 3 > h.length) {
                        h = Arrays.copyOf(h, h.length * 2);
                    }

                    h[k++] = Float.parseFloat(strings2[1]);
                    h[k++] = Float.parseFloat(strings2[2]);
                    h[k++] = Float.parseFloat(strings2[3]);
                } else if (string.startsWith("f ")) {
                    String[] strings = string.trim().split("\\s+");
                    int n = strings.length - 1;
                    int[][] o = new int[n][3];

                    for (int p = 0; p < n; p++) {
                        String[] strings1 = strings[p + 1].split("/");
                        o[p][0] = Integer.parseInt(strings1[0]) - 1;
                        o[p][1] =
                                strings1.length > 1 && !strings1[1].isEmpty()
                                        ? Integer.parseInt(strings1[1]) - 1
                                        : -1;
                        o[p][2] =
                                strings1.length > 2 && !strings1[2].isEmpty()
                                        ? Integer.parseInt(strings1[2]) - 1
                                        : -1;
                    }

                    for (int bi = 1; bi + 1 < n; bi++) {
                        if (m + 9 > l.length) {
                            l = Arrays.copyOf(l, l.length * 2);
                        }

                        for (int[] q : new int[][] {o[0], o[bi], o[bi + 1]}) {
                            l[m++] = q[0];
                            l[m++] = q[1];
                            l[m++] = q[2];
                        }
                    }
                }
            }

            int bf = m / 9;
            float[] bg = new float[bf * 3];

            for (int bh = 0; bh < bf; bh++) {
                int bj = l[bh * 9];
                int bm = l[bh * 9 + 3];
                int bp = l[bh * 9 + 6];
                float br = f[bm * 3] - f[bj * 3];
                float bt = f[bm * 3 + 1] - f[bj * 3 + 1];
                float r = f[bm * 3 + 2] - f[bj * 3 + 2];
                float s = f[bp * 3] - f[bj * 3];
                float t = f[bp * 3 + 1] - f[bj * 3 + 1];
                float u = f[bp * 3 + 2] - f[bj * 3 + 2];
                float v = bt * u - r * t;
                float w = r * s - br * u;
                float x = br * t - bt * s;
                float y = 0.0F;
                float z = 0.0F;
                float ba = 0.0F;

                for (int bb = 0; bb < 3; bb++) {
                    int bc = l[bh * 9 + bb * 3 + 2];
                    if (bc >= 0) {
                        y += h[bc * 3];
                        z += h[bc * 3 + 1];
                        ba += h[bc * 3 + 2];
                    }
                }

                if (v * y + w * z + x * ba < 0.0F) {
                    v = -v;
                    w = -w;
                    x = -x;
                }

                bg[bh * 3] = v;
                bg[bh * 3 + 1] = w;
                bg[bh * 3 + 2] = x;
            }

            HashMap<Long, ArrayList<Integer>> hashMap = new HashMap<>();

            for (int bk = 0; bk < bf; bk++) {
                for (int bn = 0; bn < 3; bn++) {
                    hashMap.computeIfAbsent(weld(f, l[bk * 9 + bn * 3]), long_ -> new ArrayList<>())
                            .add(bk);
                }
            }

            float[] bl = new float[bf * 3 * 8];
            int bo = 0;

            for (int bq = 0; bq < bf; bq++) {
                float bs = bg[bq * 3];
                float bu = bg[bq * 3 + 1];
                float bv = bg[bq * 3 + 2];
                float bw = (float) Math.sqrt(bs * bs + bu * bu + bv * bv);

                for (int bx = 0; bx < 3; bx++) {
                    int by = l[bq * 9 + bx * 3];
                    int bz = l[bq * 9 + bx * 3 + 1];
                    float ca = 0.0F;
                    float cb = 0.0F;
                    float cc = 0.0F;

                    for (int ce : hashMap.get(weld(f, by))) {
                        float cf = bg[ce * 3];
                        float cg = bg[ce * 3 + 1];
                        float bd = bg[ce * 3 + 2];
                        float be = (float) Math.sqrt(cf * cf + cg * cg + bd * bd);
                        if (!(be < 1.0E-12F)
                                && !(bw < 1.0E-12F)
                                && (cf * bs + cg * bu + bd * bv) / (be * bw) > 0.5F) {
                            ca += cf;
                            cb += cg;
                            cc += bd;
                        }
                    }

                    float cd = (float) Math.sqrt(ca * ca + cb * cb + cc * cc);
                    if (cd < 1.0E-12F) {
                        ca = bs;
                        cb = bu;
                        cc = bv;
                        cd = Math.max(bw, 1.0E-12F);
                    }

                    bl[bo++] = f[by * 3];
                    bl[bo++] = f[by * 3 + 1];
                    bl[bo++] = f[by * 3 + 2];
                    bl[bo++] = bz >= 0 ? g[bz * 2] : 0.0F;
                    bl[bo++] = bz >= 0 ? g[bz * 2 + 1] : 0.0F;
                    bl[bo++] = ca / cd;
                    bl[bo++] = cb / cd;
                    bl[bo++] = cc / cd;
                }
            }

            return bl;
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private static long weld(float[] f, int i) {
        long l = Math.round(f[i * 3] * 10000.0);
        long m = Math.round(f[i * 3 + 1] * 10000.0);
        long n = Math.round(f[i * 3 + 2] * 10000.0);
        return l & 2097151L | (m & 2097151L) << 21 | (n & 2097151L) << 42;
    }

    private void upload(float[] f) throws Exception {
        BufferedImage bufferedImage;
        try (InputStream inputStream = ClResource.stream(WeaponMesh.class, this.tex)) {
            if (inputStream == null) {
                String string = String.valueOf(this.tex);
                throw new IllegalStateException("missing " + string);
            }

            bufferedImage = ImageIO.read(inputStream);
        }

        int l = bufferedImage.getWidth();
        int i = bufferedImage.getHeight();
        int[] j = bufferedImage.getRGB(0, 0, l, i, null, 0, l);
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(l * i * 4);

        for (int k : j) {
            byteBuffer
                    .put((byte) (k >> 16))
                    .put((byte) (k >> 8))
                    .put((byte) k)
                    .put((byte) (k >>> 24));
        }

        byteBuffer.flip();
        FloatBuffer floatBuffer = MemoryUtil.memAllocFloat(f.length);
        floatBuffer.put(f).flip();

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            this.texture = GL11.glGenTextures();
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(this.texture);
            GL11.glPixelStorei(3317, 1);
            GL11.glPixelStorei(3314, 0);
            GL11.glPixelStorei(3315, 0);
            GL11.glPixelStorei(3316, 0);
            GL11.glTexImage2D(3553, 0, 32856, l, i, 0, 6408, 5121, byteBuffer);
            GL30.glGenerateMipmap(3553);
            this.sampler = GL33.glGenSamplers();
            GL33.glSamplerParameteri(this.sampler, 10241, 9987);
            GL33.glSamplerParameteri(this.sampler, 10240, 9729);
            GL33.glSamplerParameteri(this.sampler, 10242, 10497);
            GL33.glSamplerParameteri(this.sampler, 10243, 10497);

            try {
                GL33.glSamplerParameterf(this.sampler, 34046, 8.0F);
            } catch (Throwable throwable) {
            }

            this.vao = GL30.glGenVertexArrays();
            this.vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(this.vao);
            GL15.glBindBuffer(34962, this.vbo);
            GL15.glBufferData(34962, floatBuffer, 35044);
            byte b = 32;
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, b, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, 5126, false, b, 12L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 3, 5126, false, b, 20L);
            GL30.glBindVertexArray(0);
            this.count = f.length / 8;
        } finally {
            MemoryUtil.memFree(byteBuffer);
            MemoryUtil.memFree(floatBuffer);
        }
    }
}
