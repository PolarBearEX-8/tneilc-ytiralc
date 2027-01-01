package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class RawFramebufferUtil {
    private static final Vector4fc CLEAR = new Vector4f(0.0F);
    private static boolean loggedBadTexture = false;
    private static boolean loggedIncomplete = false;
    private static final RawFramebufferUtil.Entry[] CACHE = new RawFramebufferUtil.Entry[8];
    private static long useClock = 0L;
    private static int deletions = 0;
    private static boolean loggedGlIdMiss = false;

    private RawFramebufferUtil() {}

    public static void copy(RenderTarget renderTarget, RenderTarget renderTarget1, boolean bl) {
        RenderSystem.assertOnRenderThread();
        if (isUsable(renderTarget) && isUsable(renderTarget1)) {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            int i = Math.min(renderTarget.width, renderTarget1.width);
            int j = Math.min(renderTarget.height, renderTarget1.height);
            GpuTexture gpuTexture = renderTarget.getColorTexture();
            GpuTexture gpuTexture1 = renderTarget1.getColorTexture();
            if (gpuTexture != null && gpuTexture1 != null) {
                commandEncoder.copyTextureToTexture(gpuTexture, gpuTexture1, 0, 0, 0, 0, 0, i, j);
            }

            if (bl) {
                GpuTexture gpuTexture2 = renderTarget.getDepthTexture();
                GpuTexture gpuTexture3 = renderTarget1.getDepthTexture();
                if (gpuTexture2 != null && gpuTexture3 != null) {
                    commandEncoder.copyTextureToTexture(
                            gpuTexture2, gpuTexture3, 0, 0, 0, 0, 0, i, j);
                }
            }
        }
    }

    public static void clear(RenderTarget renderTarget) {
        RenderSystem.assertOnRenderThread();
        if (isUsable(renderTarget)) {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            GpuTexture gpuTexture = renderTarget.getColorTexture();
            if (gpuTexture != null && !gpuTexture.isClosed()) {
                commandEncoder.clearColorTexture(gpuTexture, CLEAR);
            }
        }
    }

    public static void clearColorAndDepth(RenderTarget renderTarget) {
        RenderSystem.assertOnRenderThread();
        if (isUsable(renderTarget)) {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();
            GpuTexture gpuTexture = renderTarget.getColorTexture();
            GpuTexture gpuTexture1 = renderTarget.getDepthTexture();
            if (gpuTexture != null && !gpuTexture.isClosed()) {
                if (gpuTexture1 != null && !gpuTexture1.isClosed()) {
                    commandEncoder.clearColorAndDepthTextures(gpuTexture, CLEAR, gpuTexture1, 0.0);
                } else {
                    commandEncoder.clearColorTexture(gpuTexture, CLEAR);
                }
            }
        }
    }

    public static int deletions() {
        return deletions;
    }

    public static boolean bindDirect(RenderTarget renderTarget) {
        RenderSystem.assertOnRenderThread();
        if (!isUsable(renderTarget)) {
            return false;
        }

        GpuTexture gpuTexture = renderTarget.getColorTexture();
        int i = getGlId(gpuTexture);
        GpuTexture gpuTexture1 = renderTarget.getDepthTexture();
        if (gpuTexture1 != null && gpuTexture1.isClosed()) {
            gpuTexture1 = null;
        }

        int j = gpuTexture1 != null ? getGlId(gpuTexture1) : 0;
        if (i == 0) {
            return false;
        }

        for (RawFramebufferUtil.Entry entry : CACHE) {
            if (entry != null
                    && entry.color == gpuTexture
                    && entry.depth == gpuTexture1
                    && entry.colorId == i
                    && entry.depthId == j
                    && entry.w == renderTarget.width
                    && entry.h == renderTarget.height) {
                entry.used = ++useClock;
                GL30.glBindFramebuffer(36160, entry.fbo);
                GL11.glDrawBuffer(36064);
                GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                return true;
            }
        }

        int k = GL11.glGetInteger(36006);
        if (GL11.glIsTexture(i) && (j == 0 || GL11.glIsTexture(j))) {
            int l = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(36160, l);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
            GL30.glFramebufferTexture2D(36160, 36096, 3553, j, 0);
            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                if (!loggedIncomplete) {
                    loggedIncomplete = true;
                }

                GL30.glBindFramebuffer(36160, GL30.glIsFramebuffer(k) ? k : 0);
                GL30.glDeleteFramebuffers(l);
                deletions++;
                return false;
            } else {
                int m = -1;

                for (int n = 0; n < CACHE.length; n++) {
                    RawFramebufferUtil.Entry entry1 = CACHE[n];
                    if (entry1 != null
                            && (entry1.color.isClosed()
                                    || entry1.depth != null && entry1.depth.isClosed())) {
                        release(n);
                        entry1 = null;
                    }

                    if (entry1 == null && m < 0) {
                        m = n;
                    }
                }

                if (m < 0) {
                    m = 0;

                    for (int o = 1; o < CACHE.length; o++) {
                        if (CACHE[o].used < CACHE[m].used) {
                            m = o;
                        }
                    }

                    release(m);
                }

                RawFramebufferUtil.Entry entry2 = new RawFramebufferUtil.Entry();
                entry2.fbo = l;
                entry2.color = gpuTexture;
                entry2.depth = gpuTexture1;
                entry2.colorId = i;
                entry2.depthId = j;
                entry2.w = renderTarget.width;
                entry2.h = renderTarget.height;
                entry2.used = ++useClock;
                CACHE[m] = entry2;
                GL30.glBindFramebuffer(36160, l);
                GL11.glDrawBuffer(36064);
                GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                return true;
            }
        } else {
            if (!loggedBadTexture) {
                loggedBadTexture = true;
            }

            return false;
        }
    }

    private static void release(int i) {
        RawFramebufferUtil.Entry entry = CACHE[i];
        CACHE[i] = null;
        if (entry != null && entry.fbo != 0) {
            if (GL11.glGetInteger(36006) == entry.fbo) {
                GL30.glBindFramebuffer(36009, 0);
            }

            if (GL11.glGetInteger(36010) == entry.fbo) {
                GL30.glBindFramebuffer(36008, 0);
            }

            GL30.glDeleteFramebuffers(entry.fbo);
            deletions++;
        }
    }

    public static void invalidate() {
        for (int i = 0; i < CACHE.length; i++) {
            release(i);
        }
    }

    public static void dispose() {
        invalidate();
    }

    public static NVGLUFramebuffer createNvgFramebuffer(long l, int i, int j, int k) {
        NVGLUFramebuffer nVGLUFramebuffer = NanoVGGL3.nvgluCreateFramebuffer(l, i, j, k);
        if (nVGLUFramebuffer == null) {
            return null;
        }

        int m = GL11.glGetInteger(32873);
        GL11.glBindTexture(3553, nVGLUFramebuffer.texture());
        GL11.glTexParameteri(3553, 33084, 0);
        GL11.glTexParameteri(3553, 33085, 0);
        GL11.glBindTexture(3553, m);
        return nVGLUFramebuffer;
    }

    public static void unbind() {
        GL30.glBindFramebuffer(36160, 0);
    }

    public static int getColorTextureId(RenderTarget renderTarget) {
        return renderTarget == null ? 0 : getGlId(renderTarget.getColorTexture());
    }

    public static int getDepthTextureId(RenderTarget renderTarget) {
        return renderTarget == null ? 0 : getGlId(renderTarget.getDepthTexture());
    }

    private static boolean isUsable(RenderTarget renderTarget) {
        return renderTarget != null
                && renderTarget.width > 0
                && renderTarget.height > 0
                && renderTarget.getColorTexture() != null;
    }

    public static int getGlId(GpuTexture gpuTexture) {
        if (gpuTexture == null || gpuTexture.isClosed()) {
            return 0;
        } else if (gpuTexture instanceof FrameBufferAttachment frameBufferAttachment) {
            return frameBufferAttachment.glId();
        } else {
            try {
                Method method1 = gpuTexture.getClass().getMethod("glId");
                return (Integer) method1.invoke(gpuTexture);
            } catch (Exception exception) {
                try {
                    for (Class class_x = gpuTexture.getClass();
                            class_x != null && class_x != Object.class;
                            class_x = class_x.getSuperclass()) {
                        for (Method method : class_x.getDeclaredMethods()) {
                            String string = method.getName().toLowerCase();
                            if (method.getParameterCount() == 0
                                    && method.getReturnType() == int.class
                                    && (string.contains("glid")
                                            || string.equals("id")
                                            || string.contains("handle")
                                            || string.contains("name")
                                            || string.contains("tex"))) {
                                try {
                                    method.setAccessible(true);
                                    int i = (Integer) method.invoke(gpuTexture);
                                    if (i > 0 && GL11.glIsTexture(i)) {
                                        return i;
                                    }
                                } catch (Throwable throwable3) {
                                }
                            }
                        }

                        for (Field field : class_x.getDeclaredFields()) {
                            if (field.getType() == int.class) {
                                try {
                                    field.setAccessible(true);
                                    int j = field.getInt(gpuTexture);
                                    if (j > 0 && GL11.glIsTexture(j)) {
                                        return j;
                                    }
                                } catch (Throwable throwable2) {
                                }
                            }
                        }
                    }
                } catch (Throwable throwable4) {
                }

                if (!loggedGlIdMiss) {
                    loggedGlIdMiss = true;
                    String string1 = String.valueOf(gpuTexture.getClass().getName());
                    StringBuilder stringBuilder = new StringBuilder("[Clarity] getGlId miss: " + string1 + " fields:");

                    for (Class class_ = gpuTexture.getClass();
                            class_ != null && class_ != Object.class;
                            class_ = class_.getSuperclass()) {
                        for (Field field1 : class_.getDeclaredFields()) {
                            try {
                                field1.setAccessible(true);
                                stringBuilder
                                        .append(" ")
                                        .append(field1.getType().getSimpleName())
                                        .append(" ")
                                        .append(field1.getName())
                                        .append("=")
                                        .append(field1.get(gpuTexture));
                            } catch (Throwable throwable1) {
                            }
                        }
                    }

                    try {
                        Clarity.LOGGER.info(stringBuilder.toString());
                    } catch (Throwable throwable) {
                    }
                }

                return 0;
            }
        }
    }

    private static final class Entry {
        int fbo;
        GpuTexture color;
        GpuTexture depth;
        int colorId;
        int depthId;
        int w;
        int h;
        long used;
    }
}
