package dev.clarity.bridge;

import dev.clarity.Unload;
import dev.clarity.clickgui.ClickGuiLauncher;
import dev.clarity.compat.GLFW;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.nvg.HudEditorPanel;
import dev.clarity.nvg.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public final class KeyboardHandlerBridge {
    private KeyboardHandlerBridge() {}

    public static boolean onKeyPress(long l, int i, KeyEvent keyEvent) {
        try {
            if (Unload.isUnloaded()) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            int j = GLFW.key(keyEvent.key());
            if (i == 1 && j == 344 && ClickGuiLauncher.canOpenOver(minecraft.gui.screen())) {
                try {
                    ClickGuiLauncher.onRightShift(minecraft.gui.screen());
                } catch (Throwable throwable) {
                }

                return true;
            }

            if (minecraft.player == null) {
                return false;
            }

            if (EmoteWheel.handleKey(j, i)) {
                return true;
            }

            if (i == 0 && (minecraft.gui.screen() != null || HudLayout.isEditing())) {
                KeybindHandler.onKeyEvent(j, false);
            }

            if (HudLayout.isEditing()) {
                if (minecraft.gui.screen() == null) {
                    if ((i == 1 || i == -1) && HudEditorPanel.onKey(j)) {
                        return true;
                    }

                    if (i == 1 && (j == 345 || j == 256)) {
                        HudLayout.exit();
                    }

                    return true;
                }

                HudLayout.exitNoGrab();
            }

            if (minecraft.gui.screen() != null) {
                return false;
            }

            if (i == 1 && j == 345) {
                HudLayout.enter();
                if (HudLayout.isEditing()) {
                    return true;
                }
            }

            if (i == 1) {
                KeybindHandler.onKeyEvent(j, true);
            } else if (i == 0) {
                KeybindHandler.onKeyEvent(j, false);
            }
        } catch (Throwable throwable1) {
        }

        return false;
    }

    public static boolean onCharTyped(CharacterEvent characterEvent) {
        try {
            if (Unload.isUnloaded()) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (HudLayout.isEditing() && minecraft.gui.screen() == null) {
                HudEditorPanel.onChar(characterEvent.codepointAsString());
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }
}
