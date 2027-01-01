package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;

public class Zoom extends ModuleBase {
    public static Zoom INSTANCE;
    private static float scrollMul = 1.0F;
    private static float current = 1.0F;
    private static long lastNanos = 0L;
    private static boolean smoothCamSet = false;
    private static boolean smoothCamPrev = false;

    public Zoom() {
        super("Zoom", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        scrollMul = 1.0F;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null
                && minecraft.options != null
                && (Boolean) this.getSetting("Cinematic", false)) {
            smoothCamPrev = minecraft.options.smoothCamera;
            minecraft.options.smoothCamera = true;
            smoothCamSet = true;
        }
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (smoothCamSet && minecraft != null && minecraft.options != null) {
            minecraft.options.smoothCamera = smoothCamPrev;
        }

        smoothCamSet = false;
    }

    public static boolean isActive() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    private static float target() {
        if (!isActive()) {
            return 1.0F;
        }

        float f = Math.max(1.1F, Math.min(50.0F, (Float) INSTANCE.getSetting("Zoom", 4.0F)));
        return Math.max(1.05F, Math.min(50.0F, f * scrollMul));
    }

    public static float applyFov(float f) {
        long l = System.nanoTime();
        float g = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float) (l - lastNanos) / 1.0E9F);
        lastNanos = l;
        float h = target();
        float i =
                INSTANCE == null
                        ? 0.6F
                        : Math.max(
                                0.0F, Math.min(1.0F, (Float) INSTANCE.getSetting("Smoothness", 0.6F)));
        if (i <= 0.001F) {
            current = h;
        } else {
            float j = 4.0F + (1.0F - i) * 26.0F;
            float k = 1.0F - (float) Math.exp(-g * j);
            float m = (float) Math.log(current);
            float n = (float) Math.log(h);
            current = (float) Math.exp(m + (n - m) * k);
            if (Math.abs(current - h) < 5.0E-4F) {
                current = h;
            }
        }

        if (current <= 1.0005F) {
            current = 1.0F;
            return f;
        } else {
            return f / current;
        }
    }

    public static double sensitivity() {
        return !(current <= 1.0005F) && INSTANCE != null && INSTANCE.getSetting("Scale Sensitivity", true)
                ? 1.0 / current
                : 1.0;
    }

    public static void scroll(double d) {
        if (isActive() && (Boolean) INSTANCE.getSetting("Scroll To Adjust", true)) {
            scrollMul = Math.max(0.25F, Math.min(6.0F, scrollMul * (float) Math.pow(1.15, d)));
        }
    }

    public static boolean consumesScroll() {
        return isActive() && (Boolean) INSTANCE.getSetting("Scroll To Adjust", true);
    }
}
