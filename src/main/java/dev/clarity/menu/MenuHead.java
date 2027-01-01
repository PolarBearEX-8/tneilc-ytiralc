package dev.clarity.menu;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.clickgui.Canvas;
import dev.clarity.render.SkinFetch;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

final class MenuHead {
    private static final int SC = 8;
    private static final int PX = 64;
    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();

    private MenuHead() {}

    static boolean draw(
            Canvas canvas, String string, UUID uUID, float f, float g, float h, float i, float j) {
        SkinFetch.Entry entry = SkinFetch.request(string, uUID);
        if (entry.rgba == null) {
            return false;
        }

        String string1 = SkinFetch.key(string, uUID);
        byte[] b = CACHE.computeIfAbsent(string1, string3 -> build(entry.rgba));
        if (b != null) {
            String string2 = String.valueOf(string1);
            if (canvas.imageBytes("head:" + string2, b, f, g, h, h, i, j)) {
                return true;
            }
        }

        return false;
    }

    private static byte[] build(ByteBuffer byteBuffer) {
        int[] i = new int[4096];
        blit(i, byteBuffer, 8, 8, false);
        blit(i, byteBuffer, 40, 8, true);

        try {
            ByteBuffer byteBuffer1 = BufferUtils.createByteBuffer(16384);

            for (int j : i) {
                byteBuffer1
                        .put((byte) (j >> 16))
                        .put((byte) (j >> 8))
                        .put((byte) j)
                        .put((byte) (j >>> 24));
            }

            byteBuffer1.flip();
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            STBImageWrite.stbi_write_png_to_func(
                    (m, l, k) -> {
                        byte[] b = new byte[k];
                        MemoryUtil.memByteBuffer(l, k).get(b);
                        byteArrayOutputStream.write(b, 0, k);
                    },
                    0L,
                    64,
                    64,
                    4,
                    byteBuffer1,
                    256);
            return byteArrayOutputStream.toByteArray();
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void blit(int[] i, ByteBuffer byteBuffer, int j, int k, boolean bl) {
        for (int l = 0; l < 8; l++) {
            for (int m = 0; m < 8; m++) {
                int n = ((k + l) * 64 + j + m) * 4;
                int o = byteBuffer.get(n + 3) & 255;
                if (bl ? o >= 16 : o >= 1) {
                    int p =
                            o << 24
                                    | (byteBuffer.get(n) & 255) << 16
                                    | (byteBuffer.get(n + 1) & 255) << 8
                                    | byteBuffer.get(n + 2) & 255;

                    for (int q = 0; q < 8; q++) {
                        for (int r = 0; r < 8; r++) {
                            i[(l * 8 + q) * 64 + m * 8 + r] = p;
                        }
                    }
                }
            }
        }
    }
}
