package dev.clarity.render.handshader;

import net.minecraft.world.item.ItemDisplayContext;

public class HandShaderConfig {
    public static boolean enabled = false;
    public static boolean applyToArm = true;
    public static boolean applyToItems = true;
    public static int color = -1727996673;
    public static double opacity = 0.6;
    public static boolean textured = true;
    public static boolean fullbright = false;
    public static boolean outline = true;
    public static int outlineColor = -16720641;
    public static double outlineWidth = 1.0;
    public static boolean outlineGlow = true;
    public static double glowSpread = 1.0;
    public static boolean antialiasing = true;

    public static int getArmColor() {
        int i = Math.max(1, Math.min(255, (int) Math.round(opacity * 255.0)));
        return i << 24 | color & 16777215;
    }

    public static int getEffectiveOutlineColor() {
        return outlineColor;
    }

    public static int getEffectiveLight(int i) {
        return fullbright ? 15728880 : i;
    }

    public static int getItemColor(int i) {
        int j = i >> 24 & 0xFF;
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = Math.max(1, Math.min(255, (int) Math.round(opacity * 255.0)));
        int o = color;
        int p = o >> 16 & 0xFF;
        int q = o >> 8 & 0xFF;
        int r = o & 0xFF;
        int s = j * n / 255;
        if (!textured) {
            return s << 24 | p << 16 | q << 8 | r;
        }

        int t = k * p / 255;
        int u = l * q / 255;
        int v = m * r / 255;
        return s << 24 | t << 16 | u << 8 | v;
    }

    public static boolean shouldApplyToItem(ItemDisplayContext itemDisplayContext) {
        return enabled
                && applyToItems
                && itemDisplayContext != null
                && itemDisplayContext.firstPerson();
    }
}
