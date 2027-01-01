package dev.clarity.compat;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;

public final class GlTextures {
    private static Constructor constructor;
    private static Object device;
    private static FrameBufferCache frameBuffers;

    private GlTextures() {}

    public static GpuTexture wrap(String string, int i, int j, int k) {
        return wrap(string, i, j, k, 1, 12);
    }

    public static GpuTexture wrap(String string, int i, int j, int k, int l, int m) {
        try {
            if (constructor == null) {
                resolve();
            }

            return (GpuTexture)
                    constructor.newInstance(
                            device, m, string, GpuFormat.RGBA8_UNORM, j, k, 1, l, i, frameBuffers);
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new IllegalStateException("couldn't wrap a GL texture", reflectiveOperationException);
        }
    }

    private static void resolve() throws ReflectiveOperationException {
        GpuTexture gpuTexture =
                Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTexture();
        var class_ = Class.forName("com.mojang.renderpearl.backend.opengl.GlTexture", false, gpuTexture.getClass().getClassLoader());
        if (!class_.isInstance(gpuTexture)) {
            throw new IllegalStateException("the game isn't drawing with OpenGL");
        }

        Field field = class_.getDeclaredField("device");
        field.setAccessible(true);
        device = field.get(gpuTexture);
        Method method = field.getType().getDeclaredMethod("stateManager");
        method.setAccessible(true);
        frameBuffers = new FrameBufferCache((GlStateManager) method.invoke(device));
        Constructor constructorx =
                class_.getDeclaredConstructor(
                        field.getType(),
                        int.class,
                        String.class,
                        GpuFormat.class,
                        int.class,
                        int.class,
                        int.class,
                        int.class,
                        int.class,
                        FrameBufferCache.class);
        constructorx.setAccessible(true);
        constructor = constructorx;
    }
}
