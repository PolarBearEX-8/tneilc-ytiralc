package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import dev.clarity.media.MediaBridge;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

final class MediaArt {
    private static int img = 0;
    private static int ver = -1;
    private static long imgVg = 0L;
    private static int colorVer = -1;
    private static int colorRgb = -1;

    private MediaArt() {}

    static int image(long l, MediaBridge.Snapshot snapshot) {
        if (imgVg != l) {
            img = 0;
            ver = -1;
            imgVg = l;
        }

        if (snapshot.artVersion != ver) {
            if (img > 0) {
                NanoVG.nvgDeleteImage(l, img);
            }

            img = 0;
            ver = snapshot.artVersion;
            if (snapshot.art != null && snapshot.art.length > 0) {
                try {
                    ByteBuffer byteBuffer = BufferUtils.createByteBuffer(snapshot.art.length);
                    byteBuffer.put(snapshot.art).flip();
                    int i = NanoVG.nvgCreateImageMem(l, 1, byteBuffer);
                    img = Math.max(0, i);
                } catch (Throwable throwable) {
                    img = 0;
                }
            }
        }

        return snapshot.art != null ? img : 0;
    }

    static void onContextDestroyed() {
        img = 0;
        ver = -1;
        imgVg = 0L;
    }

    static boolean draw(
            long l, MediaBridge.Snapshot snapshot, float f, float g, float h, float i, float j) {
        int k = image(l, snapshot);
        if (k > 0 && !(j <= 0.003F)) {
            float m;
            float n;
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.mallocInt(1);
                IntBuffer intBuffer1 = memoryStack.mallocInt(1);
                NanoVG.nvgImageSize(l, k, intBuffer, intBuffer1);
                m = Math.max(1, intBuffer.get(0));
                n = Math.max(1, intBuffer1.get(0));
            }

            float o = Math.max(h / m, h / n);
            float p = m * o;
            float q = n * o;

            try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack1);
                NanoVG.nvgImagePattern(
                        l,
                        f - (p - h) * 0.5F,
                        g - (q - h) * 0.5F,
                        p,
                        q,
                        0.0F,
                        k,
                        Math.min(1.0F, j),
                        nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }

            return true;
        } else {
            return false;
        }
    }

    static int color(MediaBridge.Snapshot snapshot, int i) {
        if (snapshot.art == null || snapshot.art.length == 0) {
            return i;
        }

        if (colorVer == snapshot.artVersion) {
            return colorRgb < 0 ? i : colorRgb;
        }

        colorVer = snapshot.artVersion;
        colorRgb = -1;

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(snapshot.art.length);
            byteBuffer.put(snapshot.art).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 3);
            if (byteBuffer1 == null) {
                return i;
            }

            try {
                int j = intBuffer.get(0);
                int k = intBuffer1.get(0);
                int l = Math.max(1, (int) Math.sqrt((double) j * k / 4096.0));
                double d = 0.0;
                double e = 0.0;
                double f = 0.0;
                double g = 0.0;

                for (int m = 0; m < k; m += l) {
                    for (int n = 0; n < j; n += l) {
                        int o = (m * j + n) * 3;
                        float h = (byteBuffer1.get(o) & 0xFF) / 255.0F;
                        float p = (byteBuffer1.get(o + 1) & 0xFF) / 255.0F;
                        float q = (byteBuffer1.get(o + 2) & 0xFF) / 255.0F;
                        float r = Math.max(h, Math.max(p, q));
                        float s = Math.min(h, Math.min(p, q));
                        float t = r <= 0.0F ? 0.0F : (r - s) / r;
                        double u = 0.02 + t * t * r;
                        d += h * u;
                        e += p * u;
                        f += q * u;
                        g += u;
                    }
                }

                float v = (float) (d / g);
                float w = (float) (e / g);
                float x = (float) (f / g);
                float y = Math.max(v, Math.max(w, x));
                if (y < 0.75F && y > 0.001F) {
                    float z = 0.75F / y;
                    v *= z;
                    w *= z;
                    x *= z;
                }

                colorRgb =
                        Math.min(255, (int) (v * 255.0F)) << 16
                                | Math.min(255, (int) (w * 255.0F)) << 8
                                | Math.min(255, (int) (x * 255.0F));
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } catch (Throwable throwable) {
        }

        return colorRgb < 0 ? i : colorRgb;
    }
}
