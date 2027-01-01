package dev.clarity.render;

import com.mojang.renderpearl.api.textures.GpuTexture;
import java.nio.ByteBuffer;
import dev.clarity.render.compat.GlStateManager;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.system.MemoryUtil;

public final class GLCompat {
    private static boolean forceColorMaskOff = false;

    private GLCompat() {}

    public static boolean isColorMaskForcedOff() {
        return forceColorMaskOff;
    }

    public static void forceColorMaskOff(boolean bl) {
        forceColorMaskOff = bl;
        GL11.glColorMask(!bl, !bl, !bl, !bl);
    }

    public static void enableBlend() {
        GlStateManager._enableBlend();
    }

    public static void disableBlend() {
        GlStateManager._disableBlend();
    }

    public static void defaultBlendFunc() {
        blendFuncSeparate(770, 771, 1, 0);
    }

    public static void blendFuncSeparate(int i, int j, int k, int l) {
        GlStateManager._blendFuncSeparate(i, j, k, l);
    }

    public static void enableDepthTest() {
        GlStateManager._enableDepthTest();
    }

    public static void disableDepthTest() {
        GlStateManager._disableDepthTest();
    }

    public static void activeTexture(int i) {
        GlStateManager._activeTexture(i);
    }

    public static void bindTexture(int i) {
        GlStateManager._bindTexture(i);
    }

    public static void bindTexture(GpuTexture gpuTexture) {
        bindTexture(RawFramebufferUtil.getGlId(gpuTexture));
    }

    public static void clearColor(float f, float g, float h, float i) {
        GL11.glClearColor(f, g, h, i);
    }

    public static void clear(int i) {
        GL11.glClear(i);
    }

    public static void shaderSource(int i, CharSequence charSequence) {
        ByteBuffer byteBuffer = MemoryUtil.memUTF8(charSequence, true);
        PointerBuffer pointerBuffer = null;

        try {
            pointerBuffer = MemoryUtil.memAllocPointer(1).put(0, byteBuffer);
            GL20C.nglShaderSource(i, 1, pointerBuffer.address(), 0L);
        } finally {
            MemoryUtil.memFree(pointerBuffer);
            MemoryUtil.memFree(byteBuffer);
        }
    }
}
