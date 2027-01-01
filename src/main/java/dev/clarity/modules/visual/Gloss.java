package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.GpuFx;

public class Gloss extends ModuleBase {
    public static Gloss INSTANCE;

    public Gloss() {
        super("Gloss", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onTick() {
        if (this.isEnabled()) {
            GpuFx.tickHeightmap();
        }
    }

    public static boolean active() {
        Gloss gloss = INSTANCE;
        return gloss != null && gloss.isEnabled() && !Unload.isUnloaded();
    }

    private float f(String string, float f, float g, float h) {
        return Math.max(g, Math.min(h, (Float) this.getSetting(string, f)));
    }

    public static float[] state() {
        Gloss gloss = INSTANCE;
        return !active()
                ? new float[4]
                : new float[] {
                    gloss.f("Strength", 1.0F, 0.0F, 1.5F),
                    gloss.f("Roughness", 0.3F, 0.0F, 1.0F),
                    gloss.f("Glossy Walls", 0.0F, 0.0F, 1.0F),
                    gloss.f("Deepen Colors", 0.4F, 0.0F, 1.0F)
                };
    }

    public static int steps() {
        Gloss gloss = INSTANCE;
        if (gloss == null) {
            return 32;
        }

        return switch ((String) gloss.getSetting("Quality", "Medium")) {
            case "Low" -> 20;
            case "High" -> 48;
            case "Ultra" -> 72;
            default -> 32;
        };
    }
}
