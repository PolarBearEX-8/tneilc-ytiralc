package dev.clarity.modules.visual.playermodel;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.Clarity;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.util.ClResource;
import dev.clarity.util.Packed;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class DokiModel {
    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int RARM = 2;
    public static final int LARM = 3;
    public static final int RLEG = 4;
    public static final int LLEG = 5;
    private static final Map<String, DokiModel> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> FAILED = new ConcurrentHashMap<>();
    public final String name;
    public float height;
    public int vertCount;
    public float[] pos;
    public float[] nor;
    public float[] uv;
    public float[] wA;
    public float[] wB;
    public int[] b0;
    public int[] b1;
    public final float[] joints = new float[18];
    public int[] triA;
    public int[] triB;
    public int[] triC;
    public int[] matTex;
    public int[] matStart;
    public int[] matLen;
    public String[] texFiles;
    public boolean[] texRepeat;
    public Identifier[] texIds;
    public final float[] grip = new float[18];
    public final float[] tilt = new float[54];
    public float[] skinPos;
    public float[] skinNor;

    private DokiModel(String string) {
        this.name = string;

        for (int i = 0; i < 6; i++) {
            this.tilt[i * 9] = this.tilt[i * 9 + 4] = this.tilt[i * 9 + 8] = 1.0F;
        }
    }

    public static DokiModel get(String string) {
        DokiModel dokiModel = (DokiModel) CACHE.get(string);
        if (dokiModel == null && !FAILED.containsKey(string)) {
            dokiModel = load(string);
            if (dokiModel == null) {
                FAILED.put(string, Boolean.TRUE);
            } else {
                CACHE.put(string, dokiModel);
            }

            return dokiModel;
        } else {
            return dokiModel;
        }
    }

    private static DokiModel load(String string) {
        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(DokiModel.class, "/assets/clarity/models/doki/" + string1 + "/geometry.bpm")) {
                if (inputStream == null) {
                    return null;
                }

                ByteBuffer byteBuffer =
                        ByteBuffer.wrap(inputStream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
                byte[] b = new byte[4];
                byteBuffer.get(b);
                if (b[0] == 66 && b[3] == 51) {
                    DokiModel dokiModel = new DokiModel(string);
                    float f = byteBuffer.getFloat();
                    dokiModel.height = f;
                    float g = 1.0F / f;
                    int i = byteBuffer.getInt();

                    for (int j = 0; j < i; j++) {
                        float h = byteBuffer.getFloat();
                        float k = byteBuffer.getFloat();
                        float l = byteBuffer.getFloat();
                        if (j < 6) {
                            dokiModel.joints[j * 3] = -h * g;
                            dokiModel.joints[j * 3 + 1] = k * g;
                            dokiModel.joints[j * 3 + 2] = -l * g;
                        }
                    }

                    int o = byteBuffer.getInt();
                    dokiModel.vertCount = o;
                    dokiModel.pos = new float[o * 3];
                    dokiModel.nor = new float[o * 3];
                    dokiModel.uv = new float[o * 2];
                    dokiModel.skinPos = new float[o * 3];
                    dokiModel.skinNor = new float[o * 3];

                    for (int p = 0; p < 3; p++) {
                        spread(Packed.floats(byteBuffer, o), dokiModel.pos, 3, p, p == 1 ? g : -g);
                    }

                    for (int q = 0; q < 3; q++) {
                        spread(
                                Packed.floats(byteBuffer, o),
                                dokiModel.nor,
                                3,
                                q,
                                q == 1 ? 1.0F : -1.0F);
                    }

                    for (int r = 0; r < 2; r++) {
                        spread(Packed.floats(byteBuffer, o), dokiModel.uv, 2, r, 1.0F);
                    }

                    dokiModel.wA = Packed.floats(byteBuffer, o);
                    dokiModel.wB = Packed.floats(byteBuffer, o);
                    dokiModel.b0 = Packed.ints(byteBuffer, o);
                    dokiModel.b1 = Packed.ints(byteBuffer, o);
                    int s = byteBuffer.getInt();
                    dokiModel.texFiles = new String[s];
                    dokiModel.texRepeat = new boolean[s];
                    dokiModel.texIds = new Identifier[s];

                    for (int t = 0; t < s; t++) {
                        byte[] c = new byte[byteBuffer.getInt()];
                        byteBuffer.get(c);
                        dokiModel.texFiles[t] = new String(c);
                        dokiModel.texRepeat[t] = byteBuffer.getInt() != 0;
                    }

                    int u = byteBuffer.getInt();
                    dokiModel.matTex = new int[u];

                    for (int v = 0; v < u; v++) {
                        dokiModel.matTex[v] = byteBuffer.getInt();
                    }

                    dokiModel.matStart = new int[u];
                    dokiModel.matLen = new int[u];
                    int w = 0;

                    for (int m = 0; m < u; m++) {
                        dokiModel.matStart[m] = w;
                        w += dokiModel.matLen[m] = byteBuffer.getInt();
                    }

                    int[] x = Packed.indices(byteBuffer, w * 3);
                    dokiModel.triA = new int[w];
                    dokiModel.triB = new int[w];
                    dokiModel.triC = new int[w];

                    for (int n = 0; n < w; n++) {
                        dokiModel.triA[n] = x[n * 3];
                        dokiModel.triB[n] = x[n * 3 + 1];
                        dokiModel.triC[n] = x[n * 3 + 2];
                    }

                    dokiModel.findGrips();
                    return dokiModel;
                } else {
                    return null;
                }
            }
        } catch (Throwable throwable1) {
            Logger logger = Clarity.LOGGER;
            String string2 = String.valueOf(string);
            logger.warn("[Clarity] Couldn't load player model " + string2, throwable1);
            return null;
        }
    }

    private static void spread(float[] f, float[] g, int i, int j, float h) {
        for (int k = 0; k < f.length; k++) {
            g[k * i + j] = f[k] * h;
        }
    }

    private static NativeImage image(byte[] b) throws IOException {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                throw new IOException(STBImage.stbi_failure_reason());
            }

            try {
                NativeImage nativeImage =
                        new NativeImage(intBuffer.get(0), intBuffer1.get(0), false);
                MemoryUtil.memCopy(
                        MemoryUtil.memAddress(byteBuffer1),
                        nativeImage.getPointer(),
                        byteBuffer1.remaining());
                return nativeImage;
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private float weight(int i, int j) {
        return (this.b0[i] == j ? this.wA[i] : 0.0F) + (this.b1[i] == j ? this.wB[i] : 0.0F);
    }

    private void findGrips() {
        for (int i : new int[] {2, 3}) {
            float f = Float.MAX_VALUE;
            float g = -Float.MAX_VALUE;

            for (int j = 0; j < this.vertCount; j++) {
                if (!(this.weight(j, i) < 0.9F)) {
                    float h = this.pos[j * 3 + 1];
                    if (h < f) {
                        f = h;
                    }

                    if (h > g) {
                        g = h;
                    }
                }
            }

            if (!(f > g)) {
                float p = f + 0.12F * (g - f);
                double q = 0.0;
                double d = 0.0;
                double e = 0.0;
                int k = 0;

                for (int l = 0; l < this.vertCount; l++) {
                    if (!(this.weight(l, i) < 0.9F) && !(this.pos[l * 3 + 1] > p)) {
                        q += this.pos[l * 3];
                        d += this.pos[l * 3 + 1];
                        e += this.pos[l * 3 + 2];
                        k++;
                    }
                }

                if (k != 0) {
                    this.grip[i * 3] = (float) (q / k);
                    this.grip[i * 3 + 1] = (float) (d / k);
                    this.grip[i * 3 + 2] = (float) (e / k);
                    float r = this.grip[i * 3] - this.joints[i * 3];
                    float m = this.grip[i * 3 + 1] - this.joints[i * 3 + 1];
                    float n = this.grip[i * 3 + 2] - this.joints[i * 3 + 2];
                    float o = (float) Math.sqrt(r * r + m * m + n * n);
                    if (!(o < 1.0E-6F)) {
                        r /= o;
                        m /= o;
                        n /= o;
                        rotateDownTo(r, m, n, this.tilt, i * 9);
                    }
                }
            }
        }
    }

    private static void rotateDownTo(float f, float g, float h, float[] i, int j) {
        float k = 0.0F;
        float l = -1.0F;
        float m = 0.0F;
        float n = l * h - m * g;
        float o = m * f - k * h;
        float p = k * g - l * f;
        float q = k * f + l * g + m * h;
        float r = 1.0F / (1.0F + q);
        i[j] = n * n * r + q;
        i[j + 1] = n * o * r - p;
        i[j + 2] = n * p * r + o;
        i[j + 3] = o * n * r + p;
        i[j + 4] = o * o * r + q;
        i[j + 5] = o * p * r - n;
        i[j + 6] = p * n * r - o;
        i[j + 7] = p * o * r + n;
        i[j + 8] = p * p * r + q;
    }

    public Identifier texture(int i) {
        if (i >= 0 && i < this.matTex.length) {
            int j = this.matTex[i];
            if (j < 0 || j >= this.texIds.length) {
                return null;
            }

            if (this.texIds[j] != null) {
                return this.texIds[j];
            }

            try {
                String string = String.valueOf(this.texFiles[j]);

                try (InputStream inputStream =
                        ClResource.stream(DokiModel.class, "/assets/clarity/models/doki/" + string)) {
                    if (inputStream == null) {
                        return null;
                    }

                    NativeImage nativeImage = image(inputStream.readAllBytes());
                    String string7 = this.name;
                    String string2 = String.valueOf(j);
                    String string1 = String.valueOf(string7);
                    Identifier identifier = Clarity.id("doki/" + string1 + "/" + string2);
                    String string9 = this.name;
                    String string4 = String.valueOf(j);
                    String string3 = String.valueOf(string9);
                    Textures.register(
                            identifier,
                            new DokiModel.Tex(
                                    string3 + " " + string4,
                                    nativeImage,
                                    this.texRepeat[j]));
                    this.texIds[j] = identifier;
                    return identifier;
                }
            } catch (Throwable throwable1) {
                Logger logger = Clarity.LOGGER;
                String string8 = this.name;
                String string6 = String.valueOf(this.texFiles[j]);
                String string5 = String.valueOf(string8);
                logger.warn("[Clarity] Player model texture " + string5 + "/" + string6 + " couldn't be read", throwable1);
                return null;
            }
        } else {
            return null;
        }
    }

    private static final class Tex extends DynamicTexture {
        Tex(String string, NativeImage nativeImage, boolean bl) {
            super(
                    () -> {
                        String string2 = String.valueOf(string);
                        return "clarity_doki " + string2;
                    },
                    nativeImage);
            this.sampler =
                    bl
                            ? RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR)
                            : RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }

    }
}
