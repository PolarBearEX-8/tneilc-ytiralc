package dev.clarity.mixin.world;

import dev.clarity.render.glide.SlotMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class GlideScreenMixin {
    @ModifyVariable(
            method = "extractCarriedItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(value = "STORE", ordinal = 0),
            ordinal = 0,
            require = 0)
    private ItemStack clarity$glideCarried(ItemStack itemStack) {
        return SlotMotion.shownCarried(this, itemStack);
    }

    @Inject(
            method = "extractCarriedItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            require = 0)
    private void clarity$glideDraw(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        SlotMotion.drawScreen(this, guiGraphicsExtractor);
    }
}
