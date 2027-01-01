package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class ArmorHud extends ModuleBase {
    public static ArmorHud INSTANCE;

    public ArmorHud() {
        super("Armor HUD", "HUD");
        INSTANCE = this;
    }

    public String layout() {
        return (String) this.getSetting("Layout", "Horizontal");
    }

    public String order() {
        return (String) this.getSetting("Order", "Default");
    }

    public boolean showOffhand() {
        return (Boolean) this.getSetting("Show Offhand", false);
    }

    public boolean showMainhand() {
        return (Boolean) this.getSetting("Show Mainhand", false);
    }

    public boolean hideEmpty() {
        return (Boolean) this.getSetting("Hide Empty Slots", true);
    }

    public boolean hideFullDura() {
        return (Boolean) this.getSetting("Hide When Full", false);
    }

    public String durability() {
        return (String) this.getSetting("Durability", "Bar");
    }

    public String durabilityPos() {
        return (String) this.getSetting("Durability Position", "Bottom");
    }

    public boolean blinkLow() {
        return (Boolean) this.getSetting("Blink When Low", true);
    }

    public int lowThreshold() {
        return Math.round(clamp((Float) this.getSetting("Low Threshold", 20.0F), 1.0F, 100.0F));
    }

    public boolean showEnchants() {
        return (Boolean) this.getSetting("Show Enchantments", false);
    }

    public int maxEnchants() {
        return Math.round(clamp((Float) this.getSetting("Max Enchantments", 2.0F), 1.0F, 6.0F));
    }

    public boolean showCount() {
        return (Boolean) this.getSetting("Show Stack Count", true);
    }

    public String barColor() {
        return (String) this.getSetting("Bar Color", "Auto");
    }

    public String textColor() {
        return (String) this.getSetting("Text Color Mode", "Text");
    }

    public float iconSize() {
        return clamp((Float) this.getSetting("Icon Size", 20.0F), 10.0F, 48.0F);
    }

    public float spacing() {
        return clamp((Float) this.getSetting("Spacing", 4.0F), 0.0F, 16.0F);
    }

    public float padding() {
        return clamp((Float) this.getSetting("Padding", 8.0F), 2.0F, 20.0F);
    }

    public float textSize() {
        return clamp((Float) this.getSetting("Text Size", 9.0F), 6.0F, 16.0F);
    }

    public float barHeight() {
        return clamp((Float) this.getSetting("Bar Height", 2.5F), 1.0F, 6.0F);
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
        return (Integer) this.getSetting("Y Offset", 50);
    }
}
