package dev.clarity.nvg;

import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class ClarityNvg {
    private ClarityNvg() {}

    public static NVGColor argb(int i, NVGColor nVGColor) {
        int j = i >>> 24 & 0xFF;
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        return NanoVG.nvgRGBA((byte) k, (byte) l, (byte) m, (byte) j, nVGColor);
    }

    public static NVGColor rgb(int i, float f, NVGColor nVGColor) {
        int j = i >> 16 & 0xFF;
        int k = i >> 8 & 0xFF;
        int l = i & 0xFF;
        return NanoVG.nvgRGBA((byte) j, (byte) k, (byte) l, (byte) clamp255(f * 255.0F), nVGColor);
    }

    public static NVGColor white(float f, NVGColor nVGColor) {
        return NanoVG.nvgRGBA(
                (byte) -1, (byte) -1, (byte) -1, (byte) clamp255(f * 255.0F), nVGColor);
    }

    public static NVGColor black(float f, NVGColor nVGColor) {
        return NanoVG.nvgRGBA((byte) 0, (byte) 0, (byte) 0, (byte) clamp255(f * 255.0F), nVGColor);
    }

    public static int withAlpha(int i, float f) {
        return clamp255(f * 255.0F) << 24 | i & 16777215;
    }

    public static NVGColor color(MemoryStack memoryStack) {
        return NVGColor.malloc(memoryStack);
    }

    private static int clamp255(float f) {
        int i = Math.round(f);
        return i < 0 ? 0 : (i > 255 ? 255 : i);
    }
}
