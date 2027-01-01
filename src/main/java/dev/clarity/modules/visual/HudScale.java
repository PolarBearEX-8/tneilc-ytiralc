package dev.clarity.modules.visual;

import net.minecraft.client.Minecraft;

public final class HudScale {
    private HudScale() {}

    public static float factor(float h, float f) {
        float g = f / 720.0F;
        return Math.max(0.75F, Math.min(4.0F, g));
    }

    public static int supersample() {
        Minecraft minecraft = Minecraft.getInstance();
        int i =
                minecraft != null && minecraft.getWindow() != null
                        ? minecraft.getWindow().getHeight()
                        : 1080;
        return i < 1000 ? 2 : 1;
    }
}
