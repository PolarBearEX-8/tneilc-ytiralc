package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class CustomCrosshair extends ModuleBase {
    public static CustomCrosshair INSTANCE;
    private long hitNanos = -1L;
    private long killNanos = -1L;
    private LivingEntity lastTarget;
    private long lastTargetNanos = 0L;

    public CustomCrosshair() {
        super("Custom Crosshair", "HUD");
        INSTANCE = this;
        PerAttackEvents.register(this::onAttack);
    }

    public static boolean active() {
        CustomCrosshair customCrosshair = INSTANCE;
        return customCrosshair != null && customCrosshair.isEnabled();
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()
                && eventStartAttack.getTarget() instanceof LivingEntity livingEntity
                && livingEntity.isAlive()) {
            if (!(Boolean) this.getSetting("Players Only", true) || livingEntity instanceof Player) {
                this.hitNanos = System.nanoTime();
                this.lastTarget = livingEntity;
                this.lastTargetNanos = this.hitNanos;
            }
        }
    }

    public float hitAge(long l) {
        LivingEntity livingEntity = this.lastTarget;
        if (livingEntity != null) {
            if (l - this.lastTargetNanos > 1500000000L) {
                this.lastTarget = null;
            } else if (livingEntity.isDeadOrDying()
                    || livingEntity.isRemoved()
                            && livingEntity.getRemovalReason() != null
                            && livingEntity.getRemovalReason().shouldDestroy()) {
                if (this.hitEffects()) {
                    this.killNanos = l;
                }

                this.lastTarget = null;
            }
        }

        return this.hitNanos < 0L ? -1.0F : Math.min(5.0F, (float) (l - this.hitNanos) / 1.0E9F);
    }

    public float killAge(long l) {
        return this.killNanos < 0L ? -1.0F : Math.min(5.0F, (float) (l - this.killNanos) / 1.0E9F);
    }

    public String style() {
        return (String) this.getSetting("Style", "Cross");
    }

    public String color() {
        return (String) this.getSetting("Color", "#FFFFFF");
    }

    public float size() {
        return (Float) this.getSetting("Size", 6.0F);
    }

    public float gap() {
        return (Float) this.getSetting("Gap", 3.0F);
    }

    public float thickness() {
        return (Float) this.getSetting("Thickness", 2.0F);
    }

    public boolean outline() {
        return (Boolean) this.getSetting("Outline", true);
    }

    public float glow() {
        return (Float) this.getSetting("Glow", 0.6F);
    }

    public boolean hitEffects() {
        return this.hitmarker() || this.expand() || this.flash() || this.shockwave();
    }

    public boolean cooldown() {
        return (Boolean) this.getSetting("Cooldown Ring", true);
    }

    public boolean dynamic() {
        return (Boolean) this.getSetting("Dynamic Spread", false);
    }

    public String colorMode() {
        return (String) this.getSetting("Color Mode", "Custom");
    }

    public String color2() {
        return (String) this.getSetting("Second Color", "#7A8CFF");
    }

    public String hitColor() {
        return (String) this.getSetting("Hit Color", "#FF3B3B");
    }

    public String targetColor() {
        return (String) this.getSetting("Target Color", "#FF5050");
    }

    public float dot() {
        float f = (Float) this.getSetting("Dot Size", 0.0F);
        return f > 0.0F ? f : Math.max(1.5F, this.thickness() * 1.4F);
    }

    public float rotation() {
        return (Float) this.getSetting("Rotation", 0.0F);
    }

    public float spinSpeed() {
        return (Float) this.getSetting("Spin Speed", 0.0F);
    }

    public float outlineWidth() {
        return (Float) this.getSetting("Outline Width", 1.0F);
    }

    public boolean hitmarker() {
        return (Boolean) this.getSetting("Hitmarker", true);
    }

    public boolean expand() {
        return (Boolean) this.getSetting("Hit Expand", true);
    }

    public boolean flash() {
        return (Boolean) this.getSetting("Hit Flash", true);
    }

    public boolean shockwave() {
        return (Boolean) this.getSetting("Shockwave", false);
    }

    public boolean targetTint() {
        return (Boolean) this.getSetting("Target Tint", false);
    }

    public static Minecraft mc() {
        return Minecraft.getInstance();
    }
}
