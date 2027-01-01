package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class MotionBlur extends ModuleBase {
    public static MotionBlur INSTANCE;

    public MotionBlur() {
        super("Motion Blur", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        MotionBlur motionBlur = INSTANCE;
        return motionBlur != null && motionBlur.isEnabled();
    }

    public static float exposure() {
        float f = INSTANCE == null ? 40.0F : (Float) INSTANCE.getSetting("Amount", 40.0F);
        return Math.max(1.0F, Math.min(100.0F, f)) / 100.0F / 24.0F;
    }

    public static int samples() {
        String string =
                INSTANCE == null ? "Medium" : (String) INSTANCE.getSetting("Quality", "Medium");

        return switch (string) {
            case "Low" -> 6;
            case "High" -> 16;
            default -> 10;
        };
    }

    public static float maxLength() {
        float f = INSTANCE == null ? 6.0F : (Float) INSTANCE.getSetting("Max Blur", 6.0F);
        return Math.max(1.0F, Math.min(20.0F, f)) / 100.0F;
    }
}
