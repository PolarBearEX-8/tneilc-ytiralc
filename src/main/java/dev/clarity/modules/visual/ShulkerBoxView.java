package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ShulkerBoxTooltip;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class ShulkerBoxView extends ModuleBase {
    public static ShulkerBoxView INSTANCE;
    private static final int SHULKER_SLOTS = 27;

    public ShulkerBoxView() {
        super("Shulker Box View", "Visual");
        INSTANCE = this;
    }

    public static boolean showEmptySlots() {
        ShulkerBoxView shulkerBoxView = INSTANCE;
        return shulkerBoxView == null || (Boolean) shulkerBoxView.getSetting("Show Empty Slots", true);
    }

    private static boolean showsEmpty() {
        ShulkerBoxView shulkerBoxView = INSTANCE;
        return shulkerBoxView != null && (Boolean) shulkerBoxView.getSetting("Show When Empty", false);
    }

    private static boolean showsNames() {
        ShulkerBoxView shulkerBoxView = INSTANCE;
        return shulkerBoxView != null && (Boolean) shulkerBoxView.getSetting("Show Item Names", false);
    }

    private static boolean on() {
        ShulkerBoxView shulkerBoxView = INSTANCE;
        return shulkerBoxView != null && shulkerBoxView.isEnabled();
    }

    private static boolean isShulkerBox(ItemStack itemStack) {
        return itemStack != null
                && !itemStack.isEmpty()
                && itemStack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock;
    }

    public static TooltipComponent tooltipFor(ItemStack itemStack) {
        if (on() && isShulkerBox(itemStack)) {
            ItemContainerContents itemContainerContents =
                    (ItemContainerContents) itemStack.get(DataComponents.CONTAINER);
            if (itemContainerContents == null && !showsEmpty()) {
                return null;
            }

            ArrayList<ItemStack> arrayList = new ArrayList<>(27);
            if (itemContainerContents != null) {
                var nonNullList = NonNullList.withSize(27, ItemStack.EMPTY);
                itemContainerContents.copyInto(nonNullList);
                arrayList.addAll(nonNullList);
            } else {
                for (int i = 0; i < 27; i++) {
                    arrayList.add(ItemStack.EMPTY);
                }
            }

            return new ShulkerBoxTooltip(arrayList);
        } else {
            return null;
        }
    }

    public static boolean namesHidden(ItemStack itemStack) {
        return !showsNames() && on() && isShulkerBox(itemStack)
                ? itemStack.get(DataComponents.CONTAINER) != null || showsEmpty()
                : false;
    }
}
