package dev.clarity.modules.client;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class Debug extends ModuleBase {
    public static final String AUTO_ELYTRA_MACE = "Auto Elytra Mace";
    public static final String AUTO_MACE = "Auto Mace";
    public static final String CRYSTAL_AURA = "Crystal Aura";
    public static final String ROTATIONS = "Rotations";
    public static final String PLAYER_MODEL = "Player Model Timing";
    private static volatile Debug INSTANCE;

    public Debug() {
        super("Debug", "Client");
        INSTANCE = this;
    }

    public static boolean on(String string) {
        Debug debug = INSTANCE;
        if (debug != null && debug.isEnabled() && !Unload.isUnloaded()) {
            try {
                return (Boolean) debug.getSetting(string, false);
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void chat(String string, String string1) {
        if (on(string)) {
            try {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null) {
                    LocalPlayer localPlayer = minecraft.player;
                    String string3 = String.valueOf(string1);
                    String string2 = String.valueOf(string);
                    localPlayer.sendSystemMessage(
                            Component.literal("§7[" + string2 + "] " + string3));
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static void chat(String string, Supplier<String> supplier) {
        if (on(string)) {
            chat(string, (String) supplier.get());
        }
    }
}
