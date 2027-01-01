package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class Animations extends ModuleBase {
    public static final String DEFAULT_MODE = "Simple";
    public static final int DEFAULT_STRENGTH = 20;
    public static final boolean DEFAULT_SWING_SPEED = false;
    public static final int DEFAULT_SWING_SPEED_V = 6;
    public static volatile Animations INSTANCE;

    public Animations() {
        super("Animations", "Visual");
        INSTANCE = this;
    }

    public String getMode() {
        Object object = this.getSetting("Mode", "Simple");
        if (object == null) {
            return "Simple";
        }

        String string = object.toString();
        return "Simple".equals(string) ? "Mode 1" : string;
    }

    public int getStrength() {
        int i = this.getSetting("Strength", 20) instanceof Number number ? number.intValue() : 20;
        return Math.clamp(i, 20, 75);
    }

    public boolean isSwingSpeedEnabled() {
        return this.getSetting("Swing Speed", false) instanceof Boolean boolean_ ? boolean_ : false;
    }

    public int getSwingSpeedValue() {
        int i = this.getSetting("Swing Speed Value", 6) instanceof Number number ? number.intValue() : 6;
        return Math.clamp(i, 1, 20);
    }

    public static boolean shouldOverrideSwingSpeed() {
        Animations animations = INSTANCE;
        return animations != null && animations.isEnabled() && animations.isSwingSpeedEnabled();
    }

    public static int getConfiguredSwingSpeed() {
        Animations animations = INSTANCE;
        return animations != null ? animations.getSwingSpeedValue() : 6;
    }
}
