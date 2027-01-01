package dev.clarity.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

public final class HudVisibility {
    private HudVisibility() {}

    public static void setHidden(boolean bl) {
        Gui gui = Minecraft.getInstance().gui;
        if (gui != null && gui.hud.isHidden() != bl) {
            gui.hud.toggle();
        }
    }
}
