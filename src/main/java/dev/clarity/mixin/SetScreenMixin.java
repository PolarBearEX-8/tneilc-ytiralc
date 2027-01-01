package dev.clarity.mixin;

import dev.clarity.modules.utility.ChestStealer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ChestMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class SetScreenMixin {
    @Shadow private Screen screen;

    @Inject(method = "setScreen", at = @At("RETURN"))
    private void cl$suppressChestScreenAfterOpen(Screen screen, CallbackInfo callbackInfo) {
        if (screen instanceof AbstractContainerScreen abstractContainerScreen) {
            if (abstractContainerScreen.getMenu() instanceof ChestMenu) {
                if (ChestStealer.tryCaptureSilent()) {
                    this.screen = null;
                    Minecraft.getInstance().mouseHandler.grabMouse();
                }
            }
        }
    }
}
