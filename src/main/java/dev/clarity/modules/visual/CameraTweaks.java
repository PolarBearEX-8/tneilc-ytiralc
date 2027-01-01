package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class CameraTweaks extends ModuleBase {
    private static CameraTweaks instance;

    public CameraTweaks() {
        super("Camera Tweaks", "Visual");
        instance = this;
    }

    public static boolean isActive() {
        return instance != null && instance.isEnabled();
    }

    public static boolean noCameraClip() {
        return instance == null ? false : (Boolean) instance.getSetting("No Camera Clip", true);
    }

    public static boolean customDistanceEnabled() {
        return instance == null ? false : (Boolean) instance.getSetting("Camera Distance", false);
    }

    public static float customDistance() {
        return instance == null ? 4.0F : (Float) instance.getSetting("Distance", 4.0F);
    }
}
