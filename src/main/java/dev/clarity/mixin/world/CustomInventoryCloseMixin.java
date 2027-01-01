package dev.clarity.mixin.world;

import dev.clarity.Unload;
import dev.clarity.render.inventory.InventoryFx;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class CustomInventoryCloseMixin {
    @Inject(
            method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V",
            at = @At("HEAD"),
            require = 0)
    private void clarity$invClosing(Screen screen, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            InventoryFx.onSetScreen(screen);
        }
    }
}
