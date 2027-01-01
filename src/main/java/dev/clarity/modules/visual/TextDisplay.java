package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class TextDisplay extends ModuleBase {
    public static final String DEFAULT_TEXT = "clarityclient.pro";
    public static TextDisplay INSTANCE;

    public TextDisplay() {
        super("Text Display", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public String text() {
        return (String) this.getSetting("Text", "clarityclient.pro");
    }

    public float textSize() {
        return clamp((Float) this.getSetting("Text Size", 13.0F), 8.0F, 48.0F);
    }

    public String weight() {
        return (String) this.getSetting("Weight", "Bold");
    }

    public String color() {
        return (String) this.getSetting("Color", "Text");
    }

    public String customColor() {
        return (String) this.getSetting("Custom Color", "#FFFFFF");
    }

    public float rainbowSpeed() {
        return clamp((Float) this.getSetting("Rainbow Speed", 1.0F), 0.1F, 5.0F);
    }

    public boolean background() {
        return (Boolean) this.getSetting("Show Background", true);
    }

    public float padding() {
        return clamp((Float) this.getSetting("Padding", 10.0F), 2.0F, 24.0F);
    }

    public boolean animated() {
        return "Rainbow".equals(this.color());
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Bottom Right");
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
