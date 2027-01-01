package dev.clarity.menu;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.Unload;
import dev.clarity.modules.visual.MainMenu;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button.Plain;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

public final class MultiplayerAccounts {
    private static final int BTN_W = 150;
    private static final int BTN_H = 20;
    private static final int MARGIN = 6;

    private MultiplayerAccounts() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register(
                (ScreenEvents.AfterInit)
                        (minecraft, screen, i, j) -> {
                            if (!Unload.isUnloaded()) {
                                if (screen instanceof JoinMultiplayerScreen) {
                                    if (MainMenu.active() && !MenuRenderer.hasFailed()) {
                                        String string =
                                                minecraft.getUser() != null
                                                        ? minecraft.getUser().getName()
                                                        : "?";
                                        List<AbstractWidget> list = Screens.getWidgets(screen);
                                        list.removeIf(
                                                abstractWidget ->
                                                        abstractWidget
                                                                instanceof
                                                                MultiplayerAccounts.AccountsButton);
                                        list.add(
                                                new MultiplayerAccounts.AccountsButton(
                                                        screen, i - 150 - 6, 6, string));
                                    }
                                }
                            }
                        });
    }

    private static final class AccountsButton extends Plain {
        AccountsButton(Screen screen, int i, int j, String string) {
            String string1 = String.valueOf(string);
            super(
                    i,
                    j,
                    150,
                    20,
                    Component.literal("Account: " + string1),
                    button -> Minecraft.getInstance().gui.setScreen(new AltManagerScreen(screen)),
                    DEFAULT_NARRATION);
        }

    }
}
