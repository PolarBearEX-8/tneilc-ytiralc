package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import net.minecraft.util.Mth;

public class ServerRotations extends ModuleBase {
    private static ServerRotations instance;
    private static float lastServerPitch;
    private static float currentServerPitch;

    public ServerRotations() {
        super("Server Rotations", "Visual");
        instance = this;
    }

    public static boolean shouldApply() {
        return instance != null && instance.isEnabled();
    }

    public static void captureLastPitch(float f) {
        lastServerPitch = f;
    }

    public static void captureCurrentPitch(float f) {
        currentServerPitch = f;
    }

    public static float serverPitchLerp(float f) {
        return Mth.lerp(Nums.clamp(f, 0.0F, 1.0F), lastServerPitch, currentServerPitch);
    }
}
