package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;

public class LowFire extends ModuleBase {
    public static LowFire INSTANCE;

    public LowFire() {
        super("Low Fire", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        LowFire lowFire = INSTANCE;
        return lowFire != null && lowFire.isEnabled() && !Unload.isUnloaded();
    }

    private float f(String string, float f, float g, float h) {
        return Math.max(g, Math.min(h, (Float) this.getSetting(string, f)));
    }

    public static boolean shader() {
        return active() && "Shader".equals(INSTANCE.getSetting("Style", "Shader"));
    }

    public static float lowerBy() {
        return INSTANCE == null ? 0.3F : INSTANCE.f("Lower By", 0.3F, 0.0F, 0.6F);
    }

    public static float height() {
        return INSTANCE == null ? 0.25F : INSTANCE.f("Height", 0.25F, 0.08F, 0.6F);
    }

    public static float opacity() {
        return INSTANCE == null ? 0.9F : INSTANCE.f("Opacity", 0.9F, 0.1F, 1.0F);
    }

    public static boolean embers() {
        return INSTANCE == null || (Boolean) INSTANCE.getSetting("Embers", true);
    }

    public static float centre() {
        return INSTANCE == null ? 0.6F : INSTANCE.f("Clear Middle", 0.6F, 0.0F, 1.0F);
    }
}
