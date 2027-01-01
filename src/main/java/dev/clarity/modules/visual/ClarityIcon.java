package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class ClarityIcon extends ModuleBase {
    public static ClarityIcon INSTANCE;

    public ClarityIcon() {
        super("Clarity Icon", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public float size() {
        return clamp((Float) this.getSetting("Size", 36.0F), 8.0F, 128.0F);
    }

    public String colorMode() {
        return (String) this.getSetting("Color", "White");
    }

    public String customColor() {
        return (String) this.getSetting("Custom Color", "#FFFFFF");
    }

    public float rainbowSpeed() {
        return clamp((Float) this.getSetting("Rainbow Speed", 1.0F), 0.1F, 5.0F);
    }

    public float glow() {
        return clamp((Float) this.getSetting("Glow", 0.8F), 0.0F, 3.0F);
    }

    public String glowColor() {
        return (String) this.getSetting("Glow Color", "Theme");
    }

    public String glowCustom() {
        return (String) this.getSetting("Glow Custom Color", "#7AA2F7");
    }

    public boolean spin() {
        return (Boolean) this.getSetting("Spin", false);
    }

    public float spinSpeed() {
        return clamp((Float) this.getSetting("Spin Speed", 30.0F), -360.0F, 360.0F);
    }

    public boolean background() {
        return (Boolean) this.getSetting("Show Background", false);
    }

    public float bgPadding() {
        return clamp((Float) this.getSetting("Background Padding", 0.18F), 0.0F, 0.6F);
    }

    public boolean animated() {
        return this.spin() || "Rainbow".equals(this.colorMode());
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Left");
    }

    public int offsetX() {
        return (int) ((Float) this.getSetting("X Offset", 10.0F)).floatValue();
    }

    public int offsetY() {
        return (int) ((Float) this.getSetting("Y Offset", 10.0F)).floatValue();
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }
}
