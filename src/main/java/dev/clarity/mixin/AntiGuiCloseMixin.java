package dev.clarity.mixin;

import dev.clarity.modules.utility.AntiGuiClose;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class AntiGuiCloseMixin {
    @Shadow private Screen screen;

    @Shadow
    public abstract void setScreen(Screen screen);

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void cl$antiGuiClose(Screen screen, CallbackInfo callbackInfo) {
        Screen screen1 = this.screen;

        Screen screen2;
        try {
            screen2 = AntiGuiClose.redirect(screen1, screen);
        } catch (Throwable throwable) {
            return;
        }

        if (screen2 != screen) {
            callbackInfo.cancel();
            if (screen2 != screen1) {
                AntiGuiClose.beginRestore();

                try {
                    this.setScreen(screen2);
                } finally {
                    AntiGuiClose.endRestore();
                }
            }
        }
    }
}
