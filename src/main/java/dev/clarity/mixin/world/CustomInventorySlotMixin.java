package dev.clarity.mixin.world;

import dev.clarity.render.inventory.InventoryFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public class CustomInventorySlotMixin {
    @Shadow @Final private Slot slot;

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), require = 0)
    private void clarity$slotHead(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (this.slot.isActive()) {
            InventoryFx.beforeSlot(
                    Minecraft.getInstance().gui.screen(), guiGraphicsExtractor, this.slot);
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"), require = 0)
    private void clarity$slotTail(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        InventoryFx.afterSlot(guiGraphicsExtractor);
    }

    @Inject(method = "extractSlotHighlight", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$noHighlight(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Identifier identifier,
            CallbackInfo callbackInfo) {
        if (InventoryFx.cancelVanillaHighlight(Minecraft.getInstance().gui.screen())) {
            callbackInfo.cancel();
        } else {
            InventoryFx.beforeHighlight(guiGraphicsExtractor);
        }
    }

    @Inject(method = "extractSlotHighlight", at = @At("TAIL"), require = 0)
    private void clarity$highlightDone(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Identifier identifier,
            CallbackInfo callbackInfo) {
        InventoryFx.afterHighlight(guiGraphicsExtractor);
    }
}
