package dev.clarity.compat;

import com.mojang.renderpearl.api.textures.GpuTextureView;

public final class DrawTarget {
    static GpuTextureView color;
    static GpuTextureView depth;

    private DrawTarget() {}

    public static void set(GpuTextureView gpuTextureView, GpuTextureView gpuTextureView1) {
        color = gpuTextureView;
        depth = gpuTextureView1;
    }

    public static void clear() {
        color = null;
        depth = null;
    }
}
