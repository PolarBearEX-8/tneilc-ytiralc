package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class Nametags extends ModuleBase {
    public static Nametags INSTANCE;

    public Nametags() {
        super("Nametags", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean hidesVanilla(Object object) {
        Nametags nametags = INSTANCE;
        return nametags != null && nametags.isEnabled() && nametags.hideVanilla()
                ? object instanceof Entity entity && nametags.shows(entity)
                : false;
    }

    public boolean shows(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(entity instanceof LivingEntity livingEntity && livingEntity.isAlive())) {
            return false;
        } else if (entity == minecraft.player) {
            return this.showSelf() && !minecraft.options.getCameraType().isFirstPerson();
        } else if (entity instanceof Player) {
            return !entity.isInvisible() || this.showInvisible();
        } else if (!this.showMobs()) {
            return false;
        } else {
            return entity.isInvisible() && !this.showInvisible()
                    ? false
                    : entity.hasCustomName() || !this.onlyNamedMobs();
        }
    }

    public String healthMode() {
        return (String) this.getSetting("Health", "Bar + Number");
    }

    public String healthFormat() {
        return (String) this.getSetting("Health Format", "HP");
    }

    public boolean absorption() {
        return (Boolean) this.getSetting("Absorption", true);
    }

    public boolean damageTrail() {
        return (Boolean) this.getSetting("Damage Trail", true);
    }

    public boolean armor() {
        return (Boolean) this.getSetting("Armor", true);
    }

    public boolean heldItems() {
        return (Boolean) this.getSetting("Held Items", true);
    }

    public String durability() {
        return (String) this.getSetting("Durability", "Percent");
    }

    public boolean enchants() {
        return (Boolean) this.getSetting("Enchants", false);
    }

    public int maxEnchants() {
        return (int) clamp((Float) this.getSetting("Max Enchants", 4.0F), 1.0F, 12.0F);
    }

    public boolean distance() {
        return (Boolean) this.getSetting("Distance", true);
    }

    public boolean ping() {
        return (Boolean) this.getSetting("Ping", true);
    }

    public boolean friendMark() {
        return (Boolean) this.getSetting("Friend Marker", true);
    }

    public boolean gamemode() {
        return (Boolean) this.getSetting("Gamemode", false);
    }

    public String style() {
        return (String) this.getSetting("Style", "Modern");
    }

    public String font() {
        return (String) this.getSetting("Font", "Inter");
    }

    public String nameColor() {
        return (String) this.getSetting("Name Color", "Team");
    }

    public float scale() {
        return clamp((Float) this.getSetting("Scale", 1.0F), 0.4F, 3.0F);
    }

    public String sizeMode() {
        return (String) this.getSetting("Size Mode", "Constant");
    }

    public float minScale() {
        return clamp((Float) this.getSetting("Min Scale", 0.6F), 0.2F, 1.0F);
    }

    public float bgOpacity() {
        return clamp((Float) this.getSetting("Background Opacity", 0.78F), 0.0F, 1.0F);
    }

    public float radius() {
        return clamp((Float) this.getSetting("Corner Radius", 5.0F), 0.0F, 12.0F);
    }

    public boolean border() {
        return (Boolean) this.getSetting("Border", true);
    }

    public boolean accentLine() {
        return (Boolean) this.getSetting("Accent Line", true);
    }

    public boolean textShadow() {
        return (Boolean) this.getSetting("Text Shadow", false);
    }

    public boolean themeColors() {
        return (Boolean) this.getSetting("Theme Colors", true);
    }

    public Object bgColor() {
        return this.getSetting("Background Color", "#11141C");
    }

    public Object textColor() {
        return this.getSetting("Text Color", "#EDEDF0");
    }

    public String barColor() {
        return (String) this.getSetting("Health Colors", "Gradient");
    }

    public float yOffset() {
        return clamp((Float) this.getSetting("Y Offset", 0.35F), -1.0F, 3.0F);
    }

    public float maxDistance() {
        return clamp((Float) this.getSetting("Max Distance", 96.0F), 4.0F, 512.0F);
    }

    public boolean throughWalls() {
        return (Boolean) this.getSetting("Through Walls", true);
    }

    public boolean showSelf() {
        return (Boolean) this.getSetting("Show Self", false);
    }

    public boolean showInvisible() {
        return (Boolean) this.getSetting("Show Invisible", false);
    }

    public boolean showMobs() {
        return (Boolean) this.getSetting("Show Mobs", false);
    }

    public boolean onlyNamedMobs() {
        return (Boolean) this.getSetting("Only Named Mobs", true);
    }

    public boolean hideVanilla() {
        return (Boolean) this.getSetting("Hide Vanilla", true);
    }

    public float smoothness() {
        return clamp((Float) this.getSetting("Smoothness", 0.6F), 0.0F, 1.0F);
    }

    public boolean fadeDistance() {
        return (Boolean) this.getSetting("Fade Far", true);
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }
}
