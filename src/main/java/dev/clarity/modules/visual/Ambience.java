package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ThemeColors;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClocks;

public class Ambience extends ModuleBase {
    private static Ambience INSTANCE;
    private static final int FOG_DEFAULT = 12638463;
    private static final int LIGHTMAP_DEFAULT = 16777215;
    private static final int SKY_DEFAULT = 7907327;
    private static final int SKY_GRADIENT_DEFAULT = 1714796;
    private static volatile Object overworldClock;

    public Ambience() {
        super("Ambience", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        String[] strings =
                new String[] {"Override Time", "Override Weather", "Override Fog Colour", "Override Fog Distance", "Override Lightmap", "Override Sky Colour"};

        for (String string : strings) {
            try {
                ClarityConfig.putSetting(this.getName(), string, true);
            } catch (Throwable throwable) {
            }
        }
    }

    @Override
    public void onDisable() {}

    public static boolean isOverrideTimeEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Time", false);
    }

    public static long getOverriddenDayTime() {
        Ambience ambience = INSTANCE;
        int i = ambience != null ? (Integer) ambience.getSetting("Time of Day", 6000) : 6000;
        return Math.clamp(i, 0, 23999);
    }

    public static void noteClock(Object object, Holder holder) {
        if (object != overworldClock && holder.is(WorldClocks.OVERWORLD)) {
            overworldClock = object;
        }
    }

    public static long overrideClock(long l, Object object) {
        return object == overworldClock && isOverrideTimeEnabled()
                ? l - Math.floorMod(l, 24000L) + getOverriddenDayTime()
                : l;
    }

    public static float getOverriddenTimeOfDay(float f) {
        return !isOverrideTimeEnabled() ? f : (float) getOverriddenDayTime() / 24000.0F;
    }

    public static boolean isOverrideWeatherEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Weather", false);
    }

    public static String getWeatherMode() {
        Ambience ambience = INSTANCE;
        return ambience != null ? (String) ambience.getSetting("Weather", "Clear") : "Clear";
    }

    public static boolean isOverrideFogColourEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Fog Colour", false);
    }

    public static float[] getFogColour() {
        Ambience ambience = INSTANCE;
        String string =
                ambience != null ? (String) ambience.getSetting("Fog Colour", "#c0d8ff") : "#c0d8ff";
        return hexToRgb(string, 12638463, false);
    }

    public static boolean isOverrideFogDistanceEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Fog Distance", false);
    }

    public static int getFogDistanceChunks() {
        Ambience ambience = INSTANCE;
        int i = ambience != null ? (Integer) ambience.getSetting("Fog Distance", 16) : 16;
        return Math.max(0, i);
    }

    public static boolean isOverrideLightmapEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Lightmap", false);
    }

    public static float[] getLightmapColour() {
        Ambience ambience = INSTANCE;
        String string =
                ambience != null ? (String) ambience.getSetting("Lightmap Colour", "#ffffff") : "#ffffff";
        int i = ThemeColors.resolveRgb(string, 16777215, false);
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    public static boolean isOverrideSkyColourEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Override Sky Colour", false)
                && !SkyShaders.active();
    }

    public static float[] getSkyColour() {
        Ambience ambience = INSTANCE;
        String string =
                ambience != null ? (String) ambience.getSetting("Sky Colour", "#78a7ff") : "#78a7ff";
        return hexToRgb(string, 7907327, false);
    }

    public static boolean isSkyGradientEnabled() {
        Ambience ambience = INSTANCE;
        return ambience != null
                && ambience.isEnabled()
                && (Boolean) ambience.getSetting("Sky Gradient", false);
    }

    public static float[] getSkyGradientColour2() {
        Ambience ambience = INSTANCE;
        String string =
                ambience != null ? (String) ambience.getSetting("Sky Gradient Colour 2", "#1a2a6c") : "#1a2a6c";
        return hexToRgb(string, 1714796, true);
    }

    private static float[] hexToRgb(String string, int i, boolean bl) {
        int j = ThemeColors.resolveRgb(string, i, bl);
        return new float[] {
            (j >> 16 & 0xFF) / 255.0F, (j >> 8 & 0xFF) / 255.0F, (j & 0xFF) / 255.0F
        };
    }
}
