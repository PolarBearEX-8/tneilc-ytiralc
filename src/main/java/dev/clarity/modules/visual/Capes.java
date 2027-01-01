package dev.clarity.modules.visual;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.Clarity;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.ShaderCapes;
import dev.clarity.render.cape.CapeCloth;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class Capes extends ModuleBase {
    public static volatile Capes INSTANCE;
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private volatile Identifier activeTexture;
    private volatile String loadedCapeId = "";
    private int retryTicks = 0;
    private static volatile CapeCloth.Params params;
    private static volatile int paramsRev = -1;

    public Capes() {
        super("Capes", "Visual");
        INSTANCE = this;
        PerFrameEvents.register(ShaderCapes::frame);
    }

    @Override
    public void onEnable() {
        this.refreshTexture();
    }

    @Override
    public void onDisable() {
        this.activeTexture = null;
        this.loadedCapeId = "";
        ShaderCapes.select("none");
    }

    @Override
    public void onTick() {
        String string = this.getCapeId();
        boolean bl = this.activeTexture == null && !"none".equals(string) && !string.isEmpty();
        if (!string.equals(this.loadedCapeId) || bl && ++this.retryTicks >= 40) {
            this.retryTicks = 0;
            this.refreshTexture();
        }
    }

    public Identifier getActiveTexture() {
        return this.activeTexture;
    }

    private String getCapeId() {
        Object object = this.getSetting("Cape", "none");
        return object != null ? object.toString() : "none";
    }

    private void refreshTexture() {
        String string = this.getCapeId();
        this.loadedCapeId = string;
        this.activeTexture = null;
        if ("none".equals(string) || string.isEmpty()) {
            ShaderCapes.select("none");
        } else if (ShaderCapes.isShaderCape(string)) {
            this.activeTexture = ShaderCapes.select(string);
        } else {
            ShaderCapes.select("none");
            Identifier identifier = (Identifier) TEXTURE_CACHE.get(string);
            if (identifier != null) {
                this.activeTexture = identifier;
            } else {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft != null) {
                    if (string.startsWith("custom_")) {
                        this.loadCustomCape(minecraft, string);
                    } else {
                        this.loadBundledCape(minecraft, string);
                    }
                }
            }
        }
    }

    private void loadBundledCape(Minecraft minecraft, String string) {
        String string2 = String.valueOf(string);
        String string1 = "capes/" + string2 + ".png";
        String string3 = String.valueOf(string);
        Identifier identifier = Clarity.id("capes/" + string3);

        try {
            InputStream inputStream = minecraft.getResourceManager().open(Clarity.id(string1));
            NativeImage nativeImage = NativeImage.read(inputStream);
            inputStream.close();
            DynamicTexture dynamicTexture =
                    new DynamicTexture(
                            () -> {
                                String string5 = String.valueOf(string);
                                return string5 + "_cape";
                            },
                            nativeImage);
            Textures.register(identifier, dynamicTexture);
            TEXTURE_CACHE.put(string, identifier);
            this.activeTexture = identifier;
        } catch (Throwable throwable) {
        }
    }

    private void loadCustomCape(Minecraft minecraft, String string) {
        String string1 = ClarityConfig.getCustomCapeUrl(string);
        if (string1 != null && !string1.isEmpty()) {
            try {
                String string2 =
                        string1.contains(",")
                                ? string1.substring(string1.indexOf(44) + 1)
                                : string1;
                byte[] b = Base64.getDecoder().decode(string2.trim());
                NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(b));
                String string3 = String.valueOf(string);
                Identifier identifier = Clarity.id("capes/" + string3);
                DynamicTexture dynamicTexture =
                        new DynamicTexture(
                                () -> {
                                    String string5 = String.valueOf(string);
                                    return string5 + "_custom_cape";
                                },
                                nativeImage);
                Textures.register(identifier, dynamicTexture);
                TEXTURE_CACHE.put(string, identifier);
                this.activeTexture = identifier;
            } catch (Exception exception) {
            }
        }
    }

    public static boolean motionPhysics() {
        Capes capes = INSTANCE;
        return capes != null && capes.isEnabled() && (Boolean) capes.getSetting("Motion Physics", false);
    }

    public static boolean physicsForEveryone() {
        Capes capes = INSTANCE;
        return capes == null || (Boolean) capes.getSetting("Everyone's Capes", true);
    }

    public static CapeCloth.Params physicsParams() {
        int i = ClarityConfig.revision();
        CapeCloth.Params paramsx = params;
        if (paramsx != null && i == paramsRev) {
            return paramsx;
        }

        Capes capes = INSTANCE;
        float f = capes == null ? 0.5F : (Float) capes.getSetting("Stiffness", 0.5F);
        float g = capes == null ? 1.0F : (Float) capes.getSetting("Cape Gravity", 1.0F);
        float h = capes == null ? 0.6F : (Float) capes.getSetting("Wind", 0.6F);
        paramsx =
                new CapeCloth.Params(
                        clamp(f, 0.0F, 1.0F), clamp(g, 0.2F, 2.5F), clamp(h, 0.0F, 3.0F));
        params = paramsx;
        paramsRev = i;
        return paramsx;
    }

    private static float clamp(float f, float g, float h) {
        return Float.isNaN(f) ? g : Math.max(g, Math.min(h, f));
    }

    public static void invalidateCache(String string) {
        TEXTURE_CACHE.remove(string);
    }
}
