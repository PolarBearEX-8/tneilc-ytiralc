package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.clickgui.ClickGuiLauncher;
import dev.clarity.compat.GLFW;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.nvg.HudEditorPanel;
import dev.clarity.nvg.HudLayout;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void clarity$hudEditorChar(
            long l, CharacterEvent characterEvent, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Unload.isUnloaded()) {
            if (HudLayout.isEditing() && minecraft.gui.screen() == null) {
                HudEditorPanel.onChar(characterEvent.codepointAsString());
                callbackInfo.cancel();
            }
        }
    }

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void onKeyPress(long l, int i, KeyEvent keyEvent, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (i == 1
                    && GLFW.key(keyEvent.key()) == 344
                    && ClickGuiLauncher.canOpenOver(minecraft.gui.screen())) {
                try {
                    ClickGuiLauncher.onRightShift(minecraft.gui.screen());
                } catch (Throwable throwable) {
                }

                callbackInfo.cancel();
            } else if (minecraft.player != null) {
                int j = GLFW.key(keyEvent.key());
                if (EmoteWheel.handleKey(j, i)) {
                    callbackInfo.cancel();
                } else {
                    if (i == 0 && (minecraft.gui.screen() != null || HudLayout.isEditing())) {
                        KeybindHandler.onKeyEvent(j, false);
                    }

                    if (HudLayout.isEditing()) {
                        if (minecraft.gui.screen() == null) {
                            if ((i == 1 || i == -1) && HudEditorPanel.onKey(j)) {
                                callbackInfo.cancel();
                                return;
                            }

                            if (i == 1 && (j == 345 || j == 256)) {
                                HudLayout.exit();
                            }

                            callbackInfo.cancel();
                            return;
                        }

                        HudLayout.exitNoGrab();
                    }

                    if (minecraft.gui.screen() == null) {
                        if (i == 1 && j == 345) {
                            HudLayout.enter();
                            if (HudLayout.isEditing()) {
                                callbackInfo.cancel();
                                return;
                            }
                        }

                        if (i == 1) {
                            KeybindHandler.onKeyEvent(j, true);
                        } else if (i == 0) {
                            KeybindHandler.onKeyEvent(j, false);
                        }
                    }
                }
            }
        }
    }
}
