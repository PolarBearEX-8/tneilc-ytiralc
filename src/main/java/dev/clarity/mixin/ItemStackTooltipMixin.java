package dev.clarity.mixin;

import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import dev.clarity.fakebase.Prices;
import dev.clarity.modules.visual.ShulkerBoxView;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackTooltipMixin {
    @Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
    private void clarity$shulkerContents(CallbackInfoReturnable callbackInfoReturnable) {
        TooltipComponent tooltipComponent = ShulkerBoxView.tooltipFor((ItemStack) (Object) this);
        if (tooltipComponent != null) {
            callbackInfoReturnable.setReturnValue(Optional.of(tooltipComponent));
        }
    }

    @Inject(method = "getTooltipLines", at = @At("HEAD"), cancellable = true)
    private void clarity$priceLine(
            TooltipContext tooltipContext,
            Player player,
            TooltipFlag tooltipFlag,
            CallbackInfoReturnable callbackInfoReturnable) {
        List<Component> list = Prices.lines((ItemStack) (Object) this, tooltipContext, player, tooltipFlag);
        if (list != null) {
            callbackInfoReturnable.setReturnValue(list);
        }
    }

    @Inject(
            method =
                    "addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$hideContainerNames(
            DataComponentType dataComponentType,
            TooltipContext tooltipContext,
            TooltipDisplay tooltipDisplay,
            Consumer consumer,
            TooltipFlag tooltipFlag,
            CallbackInfo callbackInfo) {
        if (dataComponentType == DataComponents.CONTAINER
                && ShulkerBoxView.namesHidden((ItemStack) (Object) this)) {
            callbackInfo.cancel();
        }
    }
}
