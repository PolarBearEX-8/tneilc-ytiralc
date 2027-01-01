package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import dev.clarity.menu.MainMenuScreen;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;

public class AntiGuiClose extends ModuleBase {
    public static AntiGuiClose INSTANCE;
    private static Screen transferred;
    private static long transferredAt;
    private static Screen deferred;
    public static boolean serverOpening;
    private static boolean restoring;

    public AntiGuiClose() {
        super("Anti GUI Close", "Utility");
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        transferred = null;
        deferred = null;
    }

    private static boolean on() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    private boolean opt(String string, boolean bl) {
        return (Boolean) this.getSetting(string, bl);
    }

    private static boolean isTransient(Screen screen) {
        return screen instanceof LevelLoadingScreen
                || screen instanceof ServerReconfigScreen
                || screen instanceof ProgressScreen
                || screen instanceof ConnectScreen
                || screen instanceof DisconnectedScreen
                || screen instanceof GenericMessageScreen;
    }

    private static boolean isOwnMenu(Screen screen) {
        return screen != null
                && !(screen instanceof AbstractContainerScreen)
                && !isTransient(screen)
                && !(screen instanceof DeathScreen)
                && !(screen instanceof TitleScreen)
                && !(screen instanceof MainMenuScreen);
    }

    public static boolean onServerClose() {
        if (!on()) {
            return false;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) {
                return false;
            } else {
                Screen screen = minecraft.gui.screen();
                if (deferred != null) {
                    deferred = null;
                    minecraft.player.containerMenu = minecraft.player.inventoryMenu;
                    return true;
                } else if (INSTANCE.opt("Menus", true) && isOwnMenu(screen)) {
                    minecraft.player.containerMenu = minecraft.player.inventoryMenu;
                    return true;
                } else {
                    return INSTANCE.opt("Inventory", false) && screen instanceof InventoryScreen;
                }
            }
        }
    }

    public static Screen redirect(Screen screen, Screen screen1) {
        if (!restoring && on()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (serverOpening
                    && screen1 instanceof AbstractContainerScreen
                    && INSTANCE.opt("Server Menus", true)
                    && isOwnMenu(screen)) {
                deferred = screen1;
                return screen;
            }

            if ((screen1 instanceof LevelLoadingScreen || screen1 instanceof ServerReconfigScreen)
                    && INSTANCE.opt("Server Transfer", true)
                    && isOwnMenu(screen)
                    && !(screen instanceof PauseScreen)) {
                transferred = screen;
                transferredAt = System.currentTimeMillis();
                deferred = null;
                return screen1;
            }

            if (screen1 == null
                    && isTransient(screen)
                    && transferred != null
                    && minecraft.level != null) {
                Screen screen2 = transferred;
                transferred = null;
                if (System.currentTimeMillis() - transferredAt < 120000L) {
                    return screen2;
                }
            }

            if (screen1 == null && deferred != null && screen != null && !isTransient(screen)) {
                Screen screen3 = deferred;
                deferred = null;
                if (minecraft.player != null
                        && minecraft.player.containerMenu != minecraft.player.inventoryMenu) {
                    return screen3;
                }
            }

            if (screen1 instanceof TitleScreen
                    || screen1 instanceof DisconnectedScreen
                    || screen1 instanceof MainMenuScreen) {
                transferred = null;
                deferred = null;
            }

            return screen1;
        } else {
            return screen1;
        }
    }

    public static void beginRestore() {
        restoring = true;
    }

    public static void endRestore() {
        restoring = false;
    }
}
