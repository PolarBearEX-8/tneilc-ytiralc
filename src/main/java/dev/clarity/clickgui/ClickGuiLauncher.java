package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.config.ClarityConfig;
import dev.clarity.server.ClarityServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractTextAreaWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

public final class ClickGuiLauncher {
    private ClickGuiLauncher() {}

    public static void onRightShift() {
        onRightShift(null);
    }

    public static void onRightShift(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.gui.screen() == screen && !Unload.isUnloaded()) {
            if (ClarityConfig.webGuiActive()) {
                new ConfigStore(GuiData.get()).setGui("GUI", "ClickGUI");
                ClarityServer.sync();
            }

            if (screen == null && Gui3DRenderer.active()) {
                Gui3DRenderer.toggle();
            } else if (screen == null
                    && minecraft.level != null
                    && minecraft.player != null
                    && Boolean.TRUE.equals(ClarityConfig.getSetting("Click GUI", "Open In 3D"))
                    && !Gui3DRenderer.hasFailed()) {
                Gui3DRenderer.toggle();
            } else {
                minecraft.gui.setScreen(new ClickGuiScreen(screen));
            }
        }
    }

    public static boolean canOpenOver(Screen screen) {
        if (screen == null) {
            return false;
        } else if (screen instanceof ClickGuiScreen) {
            return false;
        } else if (!(screen instanceof ChatScreen)
                && !(screen instanceof AbstractSignEditScreen)
                && !(screen instanceof BookEditScreen)
                && !(screen instanceof AbstractCommandBlockEditScreen)) {
            return screen instanceof KeyBindsScreen keyBindsScreen
                            && keyBindsScreen.selectedKey != null
                    ? false
                    : !typing(screen);
        } else {
            return false;
        }
    }

    private static boolean typing(ContainerEventHandler containerEventHandler) {
        for (GuiEventListener guiEventListener : containerEventHandler.children()) {
            if (guiEventListener instanceof EditBox editBox && editBox.isFocused()) {
                return true;
            }

            if (guiEventListener instanceof AbstractTextAreaWidget abstractTextAreaWidget
                    && abstractTextAreaWidget.isFocused()) {
                return true;
            }

            if (guiEventListener instanceof ContainerEventHandler containerEventHandler1
                    && typing(containerEventHandler1)) {
                return true;
            }
        }

        return false;
    }
}
