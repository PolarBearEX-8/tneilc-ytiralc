package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class Timer extends ModuleBase {
    private static Timer instance;

    public Timer() {
        super("Timer", "Movement");
        instance = this;
    }

    @Override
    public void onEnable() {}

    @Override
    public void onDisable() {}

    public static float getMultiplier() {
        Timer timer = instance;
        return timer != null && timer.isEnabled() ? (Float) timer.getSetting("Speed", 1.0F) : 1.0F;
    }

    public static boolean isActive() {
        Timer timer = instance;
        return timer != null && timer.isEnabled();
    }

    public static boolean shouldNormalizeMovement() {
        Timer timer = instance;
        return timer != null && timer.isEnabled() && (Boolean) timer.getSetting("Normalize Movement", false);
    }
}
