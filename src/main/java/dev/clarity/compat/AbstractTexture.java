package dev.clarity.compat;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureHandle;

public abstract class AbstractTexture implements TextureHandle, AutoCloseable {
    protected GpuTexture texture;
    protected GpuTextureView textureView;
    protected GpuSampler sampler;

    public GpuTexture getTexture() {
        return this.texture;
    }

    public GpuTextureView textureView() {
        return this.textureView;
    }

    public GpuSampler sampler() {
        return this.sampler;
    }

    @Override
    public void close() {
        if (this.textureView != null) {
            this.textureView.close();
            this.textureView = null;
        }

        if (this.texture != null) {
            this.texture.close();
            this.texture = null;
        }
    }
}
