package dev.clarity.mixin.world;

import dev.clarity.Unload;
import dev.clarity.render.inventory.InventoryFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Hud.class, priority = 1100)
public class CustomInventoryGuiMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("TAIL"),
            require = 0)
    private void clarity$invGhost(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            InventoryFx.drawGhost(guiGraphicsExtractor);
        }
    }
}
