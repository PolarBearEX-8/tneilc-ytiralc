package dev.clarity.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import dev.clarity.render.glide.SlotMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class GlideGuiMixin {
    @ModifyVariable(
            method =
                    "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            require = 0)
    private ItemStack clarity$glideHotbar(
            ItemStack itemStack, @Local(argsOnly = true, ordinal = 2) int i) {
        if (i >= 1 && i <= 9) {
            return SlotMotion.shownHud(i - 1, itemStack);
        } else {
            return i == 10 ? SlotMotion.shownHud(40, itemStack) : itemStack;
        }
    }

    @Inject(
            method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("TAIL"),
            require = 0)
    private void clarity$glideHotbarDraw(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        SlotMotion.drawHud(guiGraphicsExtractor);
    }
}
