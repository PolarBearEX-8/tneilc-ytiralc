package dev.clarity.compat;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureResources;

public class DynamicTexture extends AbstractTexture {
    private NativeImage pixels;

    public DynamicTexture(Supplier supplier, NativeImage nativeImage) {
        this.pixels = nativeImage;
        TextureResources textureResources = TextureResources.from2dImage(supplier, nativeImage);
        this.texture = textureResources.texture();
        this.textureView = textureResources.textureView();
        this.sampler = textureResources.sampler();
    }

    public NativeImage getPixels() {
        return this.pixels;
    }

    @Override
    public void close() {
        if (this.pixels != null) {
            this.pixels.close();
            this.pixels = null;
        }

        super.close();
    }
}
