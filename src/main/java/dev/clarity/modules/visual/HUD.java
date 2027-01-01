package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.nvg.HudStyle;

public class HUD extends ModuleBase {
    public static HUD INSTANCE;

    public HUD() {
        super("HUD", "HUD");
        INSTANCE = this;
        HudStyle.migrateLegacy();
    }

    public boolean infoBar() {
        return (Boolean) this.getSetting("Show Info Bar", true);
    }

    public boolean watermark() {
        return (Boolean) this.getSetting("Watermark", true);
    }

    public String watermarkText() {
        return (String) this.getSetting("Watermark Text", "Clarity");
    }

    public boolean fps() {
        return (Boolean) this.getSetting("FPS", true);
    }

    public boolean ping() {
        return (Boolean) this.getSetting("Ping", true);
    }

    public boolean coords() {
        return (Boolean) this.getSetting("Coords", true);
    }

    public int coordsDecimals() {
        return Math.max(0, Math.min(2, Math.round((Float) this.getSetting("Coords Decimals", 0.0F))));
    }

    public boolean clock() {
        return (Boolean) this.getSetting("Clock", false);
    }

    public boolean clock24() {
        return (Boolean) this.getSetting("24-Hour Clock", true);
    }

    public String watermarkColor() {
        return (String) this.getSetting("Watermark Color", "Accent");
    }

    public boolean labels() {
        return (Boolean) this.getSetting("Show Labels", true);
    }

    public String labelColor() {
        return (String) this.getSetting("Label Color", "Text");
    }

    public String valueColor() {
        return (String) this.getSetting("Value Color", "Secondary");
    }

    public boolean separators() {
        return (Boolean) this.getSetting("Separators", true);
    }

    public float infoTextSize() {
        return clamp((Float) this.getSetting("Info Text Size", 12.0F), 8.0F, 20.0F);
    }

    public float infoHeight() {
        return clamp((Float) this.getSetting("Info Height", 30.0F), 16.0F, 48.0F);
    }

    public float infoPadding() {
        return clamp((Float) this.getSetting("Info Padding", 12.0F), 2.0F, 28.0F);
    }

    public float itemGap() {
        return clamp((Float) this.getSetting("Item Gap", 12.0F), 2.0F, 32.0F);
    }

    public float infoScale() {
        return clamp((Float) this.getSetting("Info Scale", 1.0F), 0.3F, 3.0F);
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public int x() {
        return (Integer) this.getSetting("X", 12);
    }

    public int y() {
        return (Integer) this.getSetting("Y", 12);
    }

    public boolean showInfo() {
        return this.isEnabled() && this.infoBar();
    }
}
