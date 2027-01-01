package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

public class PlayerESP extends ModuleBase {
    private static PlayerESP INSTANCE;

    public PlayerESP() {
        super("Player ESP", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        PlayerESP playerESP = INSTANCE;
        return playerESP != null && playerESP.isEnabled();
    }

    public static PlayerESP instance() {
        return INSTANCE;
    }

    public static String mode() {
        String string = (String) get("Shader", "Radiance");

        for (int i = 1; i < HandShaders.SHADER_NAMES.length; i++) {
            if (HandShaders.SHADER_NAMES[i].equals(string)) {
                return string;
            }
        }

        return "Radiance";
    }

    public static boolean hideSelf() {
        return !(Boolean) get("Self", false);
    }

    public static boolean hideTeammates() {
        return (Boolean) get("Hide Teammates", false);
    }

    public static boolean showInvisible() {
        return (Boolean) get("Show Invisible", true);
    }

    public static float maxDistance() {
        return Math.max(0.0F, (Float) get("Max Distance", 0.0F));
    }

    public static boolean shouldTarget(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && player != null) {
            LocalPlayer localPlayer = minecraft.player;
            if (player == localPlayer && hideSelf()) {
                return false;
            }

            if (!player.isAlive() || player.isSpectator()) {
                return false;
            }

            if (player.isInvisible() && !showInvisible()) {
                return false;
            }

            if (player != localPlayer && hideTeammates() && isTeammate(player, localPlayer)) {
                return false;
            }

            float f = maxDistance();
            return f <= 0.5F || localPlayer.distanceTo(player) <= f;
        } else {
            return false;
        }
    }

    public static int colorFor(Player player) {
        return ThemeColors.getAccentRgb();
    }

    private static Object get(String string, Object object) {
        PlayerESP playerESP = INSTANCE;
        if (playerESP == null) {
            return object;
        } else {
            Object object1 = playerESP.getSetting(string, object);
            if (object instanceof Float && object1 instanceof Number number) {
                return number.floatValue();
            } else if (object instanceof Boolean && !(object1 instanceof Boolean)) {
                return object;
            } else {
                return object instanceof String && !(object1 instanceof String) ? object : object1;
            }
        }
    }

    private static float clamp(float f, float g, float h) {
        return Float.isNaN(f) ? g : Math.max(g, Math.min(h, f));
    }

    private static boolean isTeammate(Player player, Player player1) {
        PlayerTeam playerTeam = player.getTeam();
        PlayerTeam playerTeam1 = player1.getTeam();
        if (playerTeam != null && playerTeam1 != null) {
            String string = playerTeam.getName();
            return string != null && string.equals(playerTeam1.getName());
        } else {
            return false;
        }
    }
}
