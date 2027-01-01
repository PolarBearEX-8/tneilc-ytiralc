package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class PotionHud extends ModuleBase {
    public static PotionHud INSTANCE;

    public PotionHud() {
        super("Potion HUD", "HUD");
        INSTANCE = this;
    }

    public String layout() {
        return (String) this.getSetting("Layout", "List");
    }

    public String sort() {
        return (String) this.getSetting("Sort", "Time Left");
    }

    public boolean showBar() {
        return (Boolean) this.getSetting("Duration Bar", true);
    }

    public boolean hideAmbient() {
        return (Boolean) this.getSetting("Hide Beacon Effects", false);
    }

    public int maxShown() {
        return Math.round(clamp((Float) this.getSetting("Max Shown", 12.0F), 1.0F, 20.0F));
    }

    public boolean showIcons() {
        return (Boolean) this.getSetting("Show Icons", true);
    }

    public boolean showLevel() {
        return (Boolean) this.getSetting("Show Level", true);
    }

    public boolean romanLevel() {
        return !"Number".equals(this.getSetting("Level Format", "Roman"));
    }

    public boolean blink() {
        return (Boolean) this.getSetting("Blink When Ending", true);
    }

    public String nameColor() {
        return (String) this.getSetting("Name Color", "Text");
    }

    public String timeColor() {
        return (String) this.getSetting("Time Color", "Secondary");
    }

    public String barColor() {
        return (String) this.getSetting("Bar Color", "Effect Color");
    }

    public boolean typeTint() {
        return (Boolean) this.getSetting("Type Tint", false);
    }

    public float width() {
        return clamp((Float) this.getSetting("Width", 170.0F), 100.0F, 320.0F);
    }

    public float rowHeight() {
        return clamp((Float) this.getSetting("Row Height", 30.0F), 16.0F, 44.0F);
    }

    public float iconSize() {
        return clamp((Float) this.getSetting("Icon Size", 18.0F), 8.0F, 32.0F);
    }

    public float textSize() {
        return clamp((Float) this.getSetting("Text Size", 12.0F), 8.0F, 18.0F);
    }

    public float padding() {
        return clamp((Float) this.getSetting("Padding", 8.0F), 2.0F, 20.0F);
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Bottom Left");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 12);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 12);
    }
}
