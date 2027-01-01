package dev.clarity.render;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.util.ClResource;
import net.minecraft.resources.Identifier;

public final class FxTextures {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    private FxTextures() {}

    public static Identifier get(String string) {
        if (CACHE.containsKey(string)) {
            return (Identifier) CACHE.get(string);
        }

        String string3 = "clarity";
        String string1 = String.valueOf(string);
        Identifier identifier = Identifier.fromNamespaceAndPath(string3, "fxdyn/" + string1);

        try {
            String string2 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(FxTextures.class, "/assets/clarity/textures/fx/" + string2 + ".png")) {
                if (inputStream == null) {
                    CACHE.put(string, null);
                    return null;
                } else {
                    NativeImage nativeImage = NativeImage.read(inputStream);
                    Textures.register(
                            identifier,
                            new DynamicTexture(
                                    () -> {
                                        String string5 = String.valueOf(string);
                                        return "clarity_fx_" + string5;
                                    },
                                    nativeImage));
                    CACHE.put(string, identifier);
                    return identifier;
                }
            }
        } catch (Throwable throwable1) {
            CACHE.put(string, null);
            return null;
        }
    }
}
