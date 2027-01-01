package dev.clarity.compat;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class Textures {
    private static final Map<Identifier, AbstractTexture> OWNED = new HashMap<>();

    private Textures() {}

    public static void register(Identifier identifier, AbstractTexture abstractTexture) {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        textureManager.registerProvider(
                identifier,
                new ExternalTextureProvider(abstractTexture, (identifier1, path) -> {}));
        textureManager.getTexture(identifier);
        AbstractTexture abstractTexture1 = OWNED.put(identifier, abstractTexture);
        if (abstractTexture1 != null && abstractTexture1 != abstractTexture) {
            close(abstractTexture1);
        }
    }

    public static void release(Identifier identifier) {
        Minecraft.getInstance().getTextureManager().release(identifier);
        AbstractTexture abstractTexture = (AbstractTexture) OWNED.remove(identifier);
        if (abstractTexture != null) {
            close(abstractTexture);
        }
    }

    private static void close(AbstractTexture abstractTexture) {
        try {
            abstractTexture.close();
        } catch (Throwable throwable) {
        }
    }
}
