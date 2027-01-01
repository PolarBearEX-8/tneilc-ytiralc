package dev.clarity.nvg;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.util.ClResource;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class ClarityImages {
    private static final Map<String, Integer> CACHE = new HashMap<>();

    private ClarityImages() {}

    public static int get(long l, String string) {
        Integer integer = (Integer) CACHE.get(string);
        if (integer != null) {
            return integer;
        }

        int i = 0;

        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(ClarityImages.class, "/assets/clarity/textures/fx/" + string1 + ".png")) {
                if (inputStream != null) {
                    byte[] b = inputStream.readAllBytes();
                    ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
                    byteBuffer.put(b).flip();
                    i = NanoVG.nvgCreateImageMem(l, 1, byteBuffer);
                }
            }
        } catch (Throwable throwable1) {
        }

        CACHE.put(string, i);
        return i;
    }

    public static void clear() {
        CACHE.clear();
    }

    public static void draw(long l, int i, float f, float g, float h, float j, int k) {
        if (i > 0) {
            float m = (k >>> 24 & 0xFF) / 255.0F;
            float n = (k >>> 16 & 0xFF) / 255.0F;
            float o = (k >>> 8 & 0xFF) / 255.0F;
            float p = (k & 0xFF) / 255.0F;
            float q = h * 0.5F;

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgSave(l);
                NanoVG.nvgTranslate(l, f, g);
                NanoVG.nvgRotate(l, j);
                NanoVG.nvgImagePattern(l, -q, -q, h, h, 0.0F, i, 1.0F, nVGPaint);
                nVGPaint.innerColor().r(n).g(o).b(p).a(m);
                nVGPaint.outerColor().r(n).g(o).b(p).a(m);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRect(l, -q, -q, h, h);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
                NanoVG.nvgRestore(l);
            }
        }
    }
}
