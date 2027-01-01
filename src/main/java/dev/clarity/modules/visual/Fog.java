package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ThemeColors;

public class Fog extends ModuleBase {
    public static final int CLASSIC = 0;
    public static final int SILK = 1;
    public static Fog INSTANCE;

    public Fog() {
        super("Fog", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        Fog fog = INSTANCE;
        return fog != null && fog.isEnabled();
    }

    private static float f(String string, float f, float g, float h) {
        Fog fog = INSTANCE;
        float i = fog == null ? f : (Float) fog.getSetting(string, f);
        if (!Float.isFinite(i)) {
            i = f;
        }

        return Math.max(g, Math.min(h, i));
    }

    private static boolean b(String string, boolean bl) {
        Fog fog = INSTANCE;
        return fog == null ? bl : (Boolean) fog.getSetting(string, bl);
    }

    private static String s(String string, String string1) {
        Fog fog = INSTANCE;
        String string2 = fog == null ? string1 : (String) fog.getSetting(string, string1);
        return string2 == null ? string1 : string2;
    }

    public static int style() {
        return "Silk".equals(s("Style", "Classic")) ? 1 : 0;
    }

    public static float clearRadius() {
        return f("Clear Radius", 13.0F, 3.0F, 96.0F);
    }

    public static float flowSpeed() {
        return f("Flow Speed", 1.0F, 0.0F, 4.0F);
    }

    public static int mainColor() {
        return pick("Main Color", 15214172, false);
    }

    public static int secondColor() {
        return pick("Second Color", 735812, true);
    }

    private static int pick(String string, int i, boolean bl) {
        Fog fog = INSTANCE;
        return fog == null
                ? i
                : ThemeColors.resolveRgb(fog.getSetting(string, ""), i, bl) & 16777215;
    }

    public static float start() {
        return f("Start", 2.0F, 0.0F, 128.0F);
    }

    public static float end() {
        return Math.max(start() + 2.0F, f("End", 40.0F, 4.0F, 512.0F));
    }

    public static float density() {
        return f("Density", 100.0F, 5.0F, 400.0F) / 100.0F;
    }

    public static float maxOpacity() {
        return f("Max Opacity", 100.0F, 5.0F, 100.0F) / 100.0F;
    }

    public static float skyFog() {
        return f("Sky Fog", 100.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static float falloff() {
        float f = f("Height Falloff", 20.0F, 0.0F, 100.0F) / 100.0F;
        return f * f * 0.25F;
    }

    public static float layerHeight() {
        return f("Fog Height", 4.0F, -32.0F, 128.0F);
    }

    public static String colorMode() {
        return s("Color Mode", "Custom");
    }

    public static int color() {
        if ("Theme Colors".equals(colorMode())) {
            return ThemeColors.getAccentRgb() & 16777215;
        }

        Fog fog = INSTANCE;
        Object object = fog == null ? "#8E99A6" : fog.getSetting("Fog Color", "#8E99A6");
        return ThemeColors.resolveRgb(object, 9345446, false) & 16777215;
    }

    public static float nightDarkening() {
        return f("Night Darkening", 70.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static float noise() {
        return f("Noise", 60.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static float noiseSize() {
        return f("Noise Size", 12.0F, 2.0F, 64.0F);
    }

    public static float windDirection() {
        return f("Wind Direction", 45.0F, 0.0F, 360.0F);
    }

    public static float windSpeed() {
        return f("Wind Speed", 3.0F, 0.0F, 40.0F);
    }

    public static float scattering() {
        return f("Light Scattering", 50.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static float lightGlow() {
        return f("Light Glow", 40.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static float caveFog() {
        return f("Cave Fog", 35.0F, 0.0F, 100.0F) / 100.0F;
    }

    public static boolean underwater() {
        return b("Underwater", false);
    }

    public static boolean otherDimensions() {
        return b("Other Dimensions", true);
    }

    public static int steps() {
        return switch (s("Quality", "Medium")) {
            case "Low" -> 3;
            case "High" -> 8;
            default -> 5;
        };
    }
}
