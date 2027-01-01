package dev.clarity.mixin;

import dev.clarity.menu.MainMenuScreen;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.modules.visual.MainMenu;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public class MainMenuRedirectMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen clarity$redirectTitle(Screen screen) {
        if (screen instanceof TitleScreen && MainMenu.active() && !MenuRenderer.hasFailed()) {
            return new MainMenuScreen();
        } else {
            return screen instanceof JoinMultiplayerScreen
                            && MainMenu.active()
                            && MainMenu.inlineLists()
                            && !MenuRenderer.hasFailed()
                            && !MainMenuScreen.isOurVanillaMultiplayer(screen)
                    ? MainMenuScreen.servers()
                    : screen;
        }
    }
}
