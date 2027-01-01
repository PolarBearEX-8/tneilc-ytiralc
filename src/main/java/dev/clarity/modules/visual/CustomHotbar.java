package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.nvg.HudFx;
import dev.clarity.nvg.HudStyle;

public class CustomHotbar extends ModuleBase {
    public static CustomHotbar INSTANCE;

    public CustomHotbar() {
        super("Custom Hotbar", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        CustomHotbar customHotbar = INSTANCE;
        return customHotbar != null && customHotbar.isEnabled();
    }

    public String style() {
        return (String) this.getSetting("Style", "Bars");
    }

    public boolean statusBars() {
        return HudStyle.islands()
                ? HudStyle.statusRings()
                : (Boolean) this.getSetting("Status Bars", true);
    }

    public boolean experience() {
        return (Boolean) this.getSetting("Experience", true)
                && (!HudStyle.islands() || this.statusBars());
    }

    public boolean numbers() {
        return (Boolean) this.getSetting("Numbers", true);
    }

    public boolean slotNumbers() {
        return (Boolean) this.getSetting("Slot Numbers", false);
    }

    public boolean damageTrail() {
        return (Boolean) this.getSetting("Damage Trail", true);
    }

    public boolean lowPulse() {
        return (Boolean) this.getSetting("Low Health Pulse", true);
    }

    public boolean smooth() {
        return (Boolean) this.getSetting("Smooth", true);
    }

    public boolean themeColors() {
        return (Boolean) this.getSetting("Theme Colors", true);
    }

    public String accent() {
        return (String) this.getSetting("Accent", "#7AA2F7");
    }

    public String healthColor() {
        return (String) this.getSetting("Health Color", "#FF4D5E");
    }

    public String absorbColor() {
        return (String) this.getSetting("Absorption Color", "#FFC940");
    }

    public String hungerColor() {
        return (String) this.getSetting("Hunger Color", "#F2A33A");
    }

    public String armorColor() {
        return (String) this.getSetting("Armor Color", "#A9C4E8");
    }

    public String airColor() {
        return (String) this.getSetting("Air Color", "#5BC8FF");
    }

    public String xpColor() {
        return (String) this.getSetting("XP Color", "#7CE35B");
    }

    public float bgOpacity() {
        return (Float)
                HudStyle.of(
                        this.getName(),
                        () ->
                                HudStyle.background() == HudStyle.Bg.NONE
                                        ? 0.0F
                                        : Math.min(0.9F, HudStyle.opacity()));
    }

    public float rounding() {
        return (Float)
                HudStyle.of(this.getName(), () -> Math.min(12.0F, HudStyle.radius() * 0.65F));
    }

    public String shader() {
        int i = (Integer) HudStyle.of(this.getName(), HudStyle::effect);

        return switch (HudFx.STYLES[Math.max(0, Math.min(HudFx.STYLES.length - 1, i))]) {
            case "Flow" -> "Flow";
            case "Aurora" ->
                    "Aurora";
            case "Shimmer" -> "Shimmer";
            case "Edge Light" -> "Edge Light";
            default -> "Off";
        };
    }

    public float shaderIntensity() {
        return (Float) HudStyle.of(this.getName(), HudStyle::effectStrength);
    }

    public boolean hotbar() {
        return true;
    }
}
