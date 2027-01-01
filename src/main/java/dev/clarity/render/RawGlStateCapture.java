package dev.clarity.render;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import dev.clarity.render.compat.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

public final class RawGlStateCapture implements AutoCloseable {
    private static final int TRACKED_TEXTURE_UNITS = 3;
    private static final IntBuffer INTS = BufferUtils.createIntBuffer(4);
    private static final ByteBuffer BYTES = BufferUtils.createByteBuffer(4);
    private static final FloatBuffer FLOATS = BufferUtils.createFloatBuffer(4);
    private int drawFramebuffer;
    private int readFramebuffer;
    private int viewportX;
    private int viewportY;
    private int viewportWidth;
    private int viewportHeight;
    private int scissorX;
    private int scissorY;
    private int scissorWidth;
    private int scissorHeight;
    private int program;
    private int vertexArray;
    private int arrayBuffer;
    private int activeTexture;
    private int[] textureBindings = new int[3];
    private boolean blend;
    private boolean depthTest;
    private boolean cull;
    private boolean scissorEnabled;
    private boolean stencilTest;
    private boolean depthMask;
    private boolean colorMaskRed;
    private boolean colorMaskGreen;
    private boolean colorMaskBlue;
    private boolean colorMaskAlpha;
    private int blendSrcRgb;
    private int blendDstRgb;
    private int blendSrcAlpha;
    private int blendDstAlpha;
    private int blendEquationRgb;
    private int blendEquationAlpha;
    private int depthFunction;
    private int cullFace;
    private int frontFace;
    private float clearRed;
    private float clearGreen;
    private float clearBlue;
    private float clearAlpha;
    private boolean closed;
    private int fboDeletions;
    private static int depth = 0;
    private boolean nested;

    private RawGlStateCapture() {
        RenderSystem.assertOnRenderThread();
        if (depth++ > 0) {
            this.nested = true;
        } else {
            this.fboDeletions = RawFramebufferUtil.deletions();
            this.drawFramebuffer = GL11.glGetInteger(36006);
            this.readFramebuffer = GL11.glGetInteger(36010);
            this.program = GL11.glGetInteger(35725);
            this.vertexArray = GL11.glGetInteger(34229);
            this.arrayBuffer = GL11.glGetInteger(34964);
            IntBuffer intBuffer = INTS;
            intBuffer.clear();
            GL11.glGetIntegerv(2978, intBuffer);
            this.viewportX = intBuffer.get(0);
            this.viewportY = intBuffer.get(1);
            this.viewportWidth = intBuffer.get(2);
            this.viewportHeight = intBuffer.get(3);
            intBuffer.clear();
            GL11.glGetIntegerv(3088, intBuffer);
            this.scissorX = intBuffer.get(0);
            this.scissorY = intBuffer.get(1);
            this.scissorWidth = intBuffer.get(2);
            this.scissorHeight = intBuffer.get(3);
            this.activeTexture = GL11.glGetInteger(34016);

            for (int i = 0; i < 3; i++) {
                GlStateManager._activeTexture(33984 + i);
                this.textureBindings[i] = GL11.glGetInteger(32873);
            }

            GlStateManager._activeTexture(this.activeTexture);
            this.blend = GL11.glIsEnabled(3042);
            this.depthTest = GL11.glIsEnabled(2929);
            this.cull = GL11.glIsEnabled(2884);
            this.scissorEnabled = GL11.glIsEnabled(3089);
            this.stencilTest = GL11.glIsEnabled(2960);
            this.depthMask = GL11.glGetBoolean(2930);
            ByteBuffer byteBuffer = BYTES;
            byteBuffer.clear();
            GL11.glGetBooleanv(3107, byteBuffer);
            this.colorMaskRed = byteBuffer.get(0) != 0;
            this.colorMaskGreen = byteBuffer.get(1) != 0;
            this.colorMaskBlue = byteBuffer.get(2) != 0;
            this.colorMaskAlpha = byteBuffer.get(3) != 0;
            this.blendSrcRgb = GL11.glGetInteger(32969);
            this.blendDstRgb = GL11.glGetInteger(32968);
            this.blendSrcAlpha = GL11.glGetInteger(32971);
            this.blendDstAlpha = GL11.glGetInteger(32970);
            this.blendEquationRgb = GL11.glGetInteger(32777);
            this.blendEquationAlpha = GL11.glGetInteger(34877);
            this.depthFunction = GL11.glGetInteger(2932);
            this.cullFace = GL11.glGetInteger(2885);
            this.frontFace = GL11.glGetInteger(2886);
            FloatBuffer floatBuffer = FLOATS;
            floatBuffer.clear();
            GL11.glGetFloatv(3106, floatBuffer);
            this.clearRed = floatBuffer.get(0);
            this.clearGreen = floatBuffer.get(1);
            this.clearBlue = floatBuffer.get(2);
            this.clearAlpha = floatBuffer.get(3);
        }
    }

    public static RawGlStateCapture capture() {
        return new RawGlStateCapture();
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            depth = Math.max(0, depth - 1);
            if (!this.nested) {
                boolean bl = RawFramebufferUtil.deletions() != this.fboDeletions;
                GL30.glBindFramebuffer(
                        36009,
                        bl && !GL30.glIsFramebuffer(this.drawFramebuffer)
                                ? 0
                                : this.drawFramebuffer);
                GL30.glBindFramebuffer(
                        36008,
                        bl && !GL30.glIsFramebuffer(this.readFramebuffer)
                                ? 0
                                : this.readFramebuffer);
                GlStateManager._viewport(
                        this.viewportX, this.viewportY, this.viewportWidth, this.viewportHeight);
                GL11.glViewport(
                        this.viewportX, this.viewportY, this.viewportWidth, this.viewportHeight);
                GlStateManager._scissorBox(
                        this.scissorX, this.scissorY, this.scissorWidth, this.scissorHeight);
                GL11.glScissor(this.scissorX, this.scissorY, this.scissorWidth, this.scissorHeight);

                for (int i = 0; i < 3; i++) {
                    GlStateManager._activeTexture(33984 + i);
                    GL13.glActiveTexture(33984 + i);
                    GlStateManager._bindTexture(this.textureBindings[i]);
                    GL11.glBindTexture(3553, this.textureBindings[i]);
                }

                GlStateManager._activeTexture(this.activeTexture);
                GL13.glActiveTexture(this.activeTexture);
                GlStateManager._blendFuncSeparate(
                        this.blendSrcRgb, this.blendDstRgb, this.blendSrcAlpha, this.blendDstAlpha);
                GL14.glBlendFuncSeparate(
                        this.blendSrcRgb, this.blendDstRgb, this.blendSrcAlpha, this.blendDstAlpha);
                GL20.glBlendEquationSeparate(this.blendEquationRgb, this.blendEquationAlpha);
                GlStateManager._depthFunc(this.depthFunction);
                GL11.glDepthFunc(this.depthFunction);
                GlStateManager._depthMask(this.depthMask);
                GL11.glDepthMask(this.depthMask);
                if (this.stencilTest) {
                    GL11.glEnable(2960);
                } else {
                    GL11.glDisable(2960);
                }

                GL11.glColorMask(
                        this.colorMaskRed,
                        this.colorMaskGreen,
                        this.colorMaskBlue,
                        this.colorMaskAlpha);
                GL11.glCullFace(this.cullFace);
                GL11.glFrontFace(this.frontFace);
                GL11.glClearColor(this.clearRed, this.clearGreen, this.clearBlue, this.clearAlpha);
                setBlend(this.blend);
                setDepthTest(this.depthTest);
                setCull(this.cull);
                setScissor(this.scissorEnabled);
                GL20.glUseProgram(this.program);
                GL30.glBindVertexArray(this.vertexArray);
                GL15.glBindBuffer(34962, this.arrayBuffer);
            }
        }
    }

    private static void setBlend(boolean bl) {
        if (bl) {
            GlStateManager._enableBlend();
        } else {
            GlStateManager._disableBlend();
        }

        raw(3042, bl);
    }

    private static void setDepthTest(boolean bl) {
        if (bl) {
            GlStateManager._enableDepthTest();
        } else {
            GlStateManager._disableDepthTest();
        }

        raw(2929, bl);
    }

    private static void setCull(boolean bl) {
        if (bl) {
            GlStateManager._enableCull();
        } else {
            GlStateManager._disableCull();
        }

        raw(2884, bl);
    }

    private static void setScissor(boolean bl) {
        if (bl) {
            GlStateManager._enableScissorTest();
        } else {
            GlStateManager._disableScissorTest();
        }

        raw(3089, bl);
    }

    private static void raw(int i, boolean bl) {
        if (bl) {
            GL11.glEnable(i);
        } else {
            GL11.glDisable(i);
        }
    }
}
