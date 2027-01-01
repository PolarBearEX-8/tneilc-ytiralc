package dev.clarity.mixin;

import dev.clarity.modules.utility.MouseTweaks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class MouseTweaksMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void clarity$mtClick(
            MouseButtonEvent mouseButtonEvent,
            boolean bl,
            CallbackInfoReturnable callbackInfoReturnable) {
        MouseTweaks.onPress((AbstractContainerScreen) (Object) this, mouseButtonEvent);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"))
    private void clarity$mtDrag(
            MouseButtonEvent mouseButtonEvent,
            double d,
            double e,
            CallbackInfoReturnable callbackInfoReturnable) {
        MouseTweaks.onDrag((AbstractContainerScreen) (Object) this, mouseButtonEvent);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void clarity$mtRelease(
            MouseButtonEvent mouseButtonEvent, CallbackInfoReturnable callbackInfoReturnable) {
        MouseTweaks.onRelease(mouseButtonEvent);
    }
}
