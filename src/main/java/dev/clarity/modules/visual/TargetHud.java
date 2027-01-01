package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class TargetHud extends ModuleBase {
    public static TargetHud INSTANCE;

    public TargetHud() {
        super("Target Hud", "HUD");
        INSTANCE = this;
    }

    public boolean showHealth() {
        return (Boolean) this.getSetting("Show Health", true);
    }

    public boolean showDist() {
        return (Boolean) this.getSetting("Show Distance", true);
    }

    public boolean showGear() {
        return (Boolean) this.getSetting("Show Gear", true);
    }

    public String layout() {
        return (String) this.getSetting("Layout", "Classic");
    }

    public boolean showHead() {
        return (Boolean) this.getSetting("Show Head", true);
    }

    public String headShape() {
        return (String) this.getSetting("Head Shape", "Rounded");
    }

    public String nameColor() {
        return (String) this.getSetting("Name Color", "Accent");
    }

    public String healthBar() {
        return (String) this.getSetting("Health Bar", "Health Color");
    }

    public String healthCustom() {
        return (String) this.getSetting("Health Custom Color", "#3BD67A");
    }

    public float barHeight() {
        return clamp((Float) this.getSetting("Health Bar Height", 5.0F), 2.0F, 14.0F);
    }

    public String healthText() {
        return (String) this.getSetting("Health Text", "None");
    }

    public boolean smoothHealth() {
        return (Boolean) this.getSetting("Smooth Health", true);
    }

    public float width() {
        return clamp((Float) this.getSetting("Width", 224.0F), 120.0F, 360.0F);
    }

    public String animation() {
        return (String) this.getSetting("Animation", "Slide");
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Bottom Right");
    }

    public int x() {
        return (Integer) this.getSetting("X", 12);
    }

    public int y() {
        return (Integer) this.getSetting("Y", 12);
    }
}
