package dev.clarity.mixin.world;

import dev.clarity.Unload;
import dev.clarity.render.inventory.InventoryFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class CustomInventoryScreenMixin {
    @Inject(
            method =
                    "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            require = 0)
    private void clarity$invBegin(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            InventoryFx.beginScreen(this, guiGraphicsExtractor);
        }
    }

    @Inject(
            method =
                    "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"),
            require = 0)
    private void clarity$invEnd(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        InventoryFx.endScreen(this, guiGraphicsExtractor);
    }

    @Inject(
            method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0)
    private void clarity$invNoVanillaBg(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (InventoryFx.cancelVanillaBackground(this)) {
            callbackInfo.cancel();
        }
    }
}
