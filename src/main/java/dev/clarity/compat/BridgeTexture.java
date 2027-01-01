package dev.clarity.compat;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

public final class BridgeTexture extends AbstractTexture {
    public BridgeTexture(
            GpuTexture gpuTexture, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        this.texture = gpuTexture;
        this.textureView = gpuTextureView;
        this.sampler = gpuSampler;
    }

    @Override
    public void close() {}
}
