package dev.clarity.mixin;

import dev.clarity.render.ClientShulkerBoxTooltip;
import dev.clarity.util.ShulkerBoxTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientTooltipComponent.class)
public interface ClientTooltipComponentMixin {
    @Inject(
            method =
                    "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",
            at = @At("HEAD"),
            cancellable = true)
    private static void clarity$shulkerContents(
            TooltipComponent tooltipComponent, CallbackInfoReturnable callbackInfoReturnable) {
        if (tooltipComponent instanceof ShulkerBoxTooltip shulkerBoxTooltip) {
            callbackInfoReturnable.setReturnValue(new ClientShulkerBoxTooltip(shulkerBoxTooltip));
        }
    }
}
