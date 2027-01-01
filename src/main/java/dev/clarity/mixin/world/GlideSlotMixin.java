package dev.clarity.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.clarity.render.glide.SlotMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SlotWidget.class)
public class GlideSlotMixin {
    @Shadow @Final private Slot slot;

    @ModifyExpressionValue(
            method = "extractWidgetRenderState",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/inventory/Slot;getItem()Lnet/minecraft/world/item/ItemStack;",
                            ordinal = 0),
            require = 0)
    private ItemStack clarity$glideSlot(ItemStack itemStack) {
        return SlotMotion.shownSlot(Minecraft.getInstance().gui.screen(), this.slot, itemStack);
    }
}
