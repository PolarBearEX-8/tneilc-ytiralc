package dev.clarity.render.compat;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

public final class GlStateManager {
    private static final int TEXTURE_2D = 3553;
    private static final int BLEND = 3042;
    private static final int CULL_FACE = 2884;
    private static final int DEPTH_TEST = 2929;
    private static final int SCISSOR_TEST = 3089;

    private GlStateManager() {}

    public static void _activeTexture(int i) {
        GL13.glActiveTexture(i);
    }

    public static void _bindTexture(int i) {
        GL11.glBindTexture(3553, i);
    }

    public static void _blendFuncSeparate(int i, int j, int k, int l) {
        GL14.glBlendFuncSeparate(i, j, k, l);
    }

    public static void _depthFunc(int i) {
        GL11.glDepthFunc(i);
    }

    public static void _depthMask(boolean bl) {
        GL11.glDepthMask(bl);
    }

    public static void _enableBlend() {
        GL11.glEnable(3042);
    }

    public static void _disableBlend() {
        GL11.glDisable(3042);
    }

    public static void _enableCull() {
        GL11.glEnable(2884);
    }

    public static void _disableCull() {
        GL11.glDisable(2884);
    }

    public static void _enableDepthTest() {
        GL11.glEnable(2929);
    }

    public static void _disableDepthTest() {
        GL11.glDisable(2929);
    }

    public static void _enableScissorTest() {
        GL11.glEnable(3089);
    }

    public static void _disableScissorTest() {
        GL11.glDisable(3089);
    }

    public static void _scissorBox(int i, int j, int k, int l) {
        GL11.glScissor(i, j, k, l);
    }

    public static void _viewport(int i, int j, int k, int l) {
        GL11.glViewport(i, j, k, l);
    }
}
