package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.glide.SlotMotion;
import dev.clarity.render.inventory.InventoryFx;

public class CustomInventory extends ModuleBase {
    public static CustomInventory INSTANCE;

    public CustomInventory() {
        super("Custom Inventory", "HUD");
        INSTANCE = this;
        WorldRenderEvent.register(
                (poseStack, f) -> {
                    if (this.isEnabled() || InventoryFx.needsCleanup()) {
                        InventoryFx.onWorldRendered();
                    }
                });
    }

    public static boolean active() {
        CustomInventory customInventory = INSTANCE;
        return customInventory != null && customInventory.isEnabled() && !Unload.isUnloaded();
    }

    @Override
    public void onDisable() {
        InventoryFx.reset();
        SlotMotion.clear();
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String openAnimation() {
        return (String) this.getSetting("Open Animation", "Pop");
    }

    public String closeAnimation() {
        return (String) this.getSetting("Close Animation", "Fade");
    }

    public float openTime() {
        return clamp((Float) this.getSetting("Open Time", 240.0F), 60.0F, 800.0F);
    }

    public float closeTime() {
        return clamp((Float) this.getSetting("Close Time", 170.0F), 60.0F, 600.0F);
    }

    public String easing() {
        return (String) this.getSetting("Easing", "Smooth");
    }

    public boolean fade() {
        return (Boolean) this.getSetting("Fade In", true);
    }

    public String background() {
        String string = (String) this.getSetting("Background", "Vanilla");
        return "Glass".equals(string) ? "Custom" : string;
    }

    private boolean glass() {
        return "Glass".equals(this.getSetting("Background", "Vanilla"));
    }

    public boolean blur() {
        return this.glass() || (Boolean) this.getSetting("Blur", true);
    }

    public int blurStrength() {
        return this.glass()
                ? 2
                : Math.round(clamp((Float) this.getSetting("Blur Strength", 3.0F), 1.0F, 4.0F));
    }

    public float dim() {
        return this.glass() ? 0.15F : clamp((Float) this.getSetting("Dim", 0.35F), 0.0F, 0.95F);
    }

    public String shader() {
        return this.glass() ? "None" : (String) this.getSetting("Shader", "None");
    }

    public float shaderStrength() {
        return clamp((Float) this.getSetting("Shader Strength", 0.35F), 0.0F, 1.0F);
    }

    public float vignette() {
        return this.glass() ? 0.2F : clamp((Float) this.getSetting("Vignette", 0.5F), 0.0F, 1.0F);
    }

    public boolean panelShadow() {
        return this.glass() || (Boolean) this.getSetting("Panel Shadow", true);
    }

    public String slotStyle() {
        return (String) this.getSetting("Slot Style", "Vanilla");
    }

    public float slotRounding() {
        return clamp((Float) this.getSetting("Slot Rounding", 3.0F), 0.0F, 8.0F);
    }

    public String slotColor() {
        return (String) this.getSetting("Slot Color", "Vanilla");
    }

    public String slotCustom() {
        return (String) this.getSetting("Slot Custom Color", "#8B8B8B");
    }

    public boolean hoverHighlight() {
        return (Boolean) this.getSetting("Hover Highlight", false);
    }

    public String hoverStyle() {
        return (String) this.getSetting("Hover Style", "Glow");
    }

    public boolean rarityGlow() {
        return (Boolean) this.getSetting("Rarity Glow", false);
    }

    public float rarityStrength() {
        return clamp((Float) this.getSetting("Rarity Strength", 0.6F), 0.0F, 1.0F);
    }

    public boolean hoverPop() {
        return (Boolean) this.getSetting("Hover Pop", false);
    }

    public float popScale() {
        return clamp((Float) this.getSetting("Pop Scale", 1.15F), 1.0F, 1.4F);
    }

    public float popLift() {
        return clamp((Float) this.getSetting("Pop Lift", 1.0F), 0.0F, 3.0F);
    }

    public boolean glide() {
        return (Boolean) this.getSetting("Glide", true);
    }

    public boolean themeColors() {
        return (Boolean) this.getSetting("Theme Colors", true);
    }

    public String accent() {
        return (String) this.getSetting("Accent", "#7AA2F7");
    }

    public String applyTo() {
        return (String) this.getSetting("Apply To", "All Containers");
    }
}
