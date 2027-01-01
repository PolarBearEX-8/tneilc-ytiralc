package dev.clarity.modules.utility;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class AutoTool extends ModuleBase {
    private final Minecraft mc = Minecraft.getInstance();
    private boolean wasMining = false;
    private int prevSlot = -1;
    private long swapTimer = -1L;
    private long swapBackTimer = -1L;
    private boolean didSwap = false;

    public AutoTool() {
        super("Auto Tool", "Utility");
    }

    @Override
    public void onDisable() {
        this.wasMining = false;
        this.prevSlot = -1;
        this.swapTimer = -1L;
        this.swapBackTimer = -1L;
        this.didSwap = false;
    }

    @Override
    public void onTick() {
        if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
            boolean bl =
                    this.mc.gui.screen() == null
                            && this.mc.options.keyAttack.isDown()
                            && this.mc.hitResult != null
                            && this.mc.hitResult.getType() == Type.BLOCK;
            long l = System.currentTimeMillis();
            if (bl && !this.wasMining) {
                this.prevSlot = InventoryHelper.getSelected(this.mc.player.getInventory());
                this.swapBackTimer = -1L;
                this.didSwap = false;
                int i = (Integer) this.getSetting("Swap Delay", 0);
                this.swapTimer = l + i;
            }

            if (bl) {
                if (this.swapTimer != -1L && l >= this.swapTimer) {
                    this.swapTimer = -1L;
                    this.doSwap();
                }
            } else if (this.wasMining) {
                this.swapTimer = -1L;
                if (this.didSwap
                        && (Boolean) this.getSetting("Swap Back", false)
                        && this.prevSlot != -1) {
                    int j = (Integer) this.getSetting("Swap Back Delay", 0);
                    this.swapBackTimer = l + j;
                } else {
                    this.prevSlot = -1;
                }

                this.didSwap = false;
            }

            if (!bl && this.swapBackTimer != -1L && l >= this.swapBackTimer) {
                if (this.prevSlot != -1) {
                    InventoryHelper.setSelected(this.mc.player.getInventory(), this.prevSlot);
                }

                this.prevSlot = -1;
                this.swapBackTimer = -1L;
            }

            this.wasMining = bl;
        }
    }

    private void doSwap() {
        if (this.mc.player != null && this.mc.level != null) {
            if (this.mc.hitResult != null && this.mc.hitResult.getType() == Type.BLOCK) {
                BlockPos blockPos = ((BlockHitResult) this.mc.hitResult).getBlockPos();
                BlockState blockState = this.mc.level.getBlockState(blockPos);
                boolean bl = (Boolean) this.getSetting("Only Pickaxe", false);
                Inventory inventory = this.mc.player.getInventory();
                int i = InventoryHelper.getSelected(inventory);
                float f = this.getMiningSpeed(inventory.getItem(i), blockState);
                int j = -1;

                for (int k = 0; k < 9; k++) {
                    if (k != i) {
                        ItemStack itemStack = inventory.getItem(k);
                        if (!itemStack.isEmpty() && (!bl || itemStack.is(ItemTags.PICKAXES))) {
                            float g = this.getMiningSpeed(itemStack, blockState);
                            if (g > f) {
                                f = g;
                                j = k;
                            }
                        }
                    }
                }

                if (j != -1) {
                    InventoryHelper.setSelected(inventory, j);
                    this.didSwap = true;
                }
            }
        }
    }

    private float getMiningSpeed(ItemStack itemStack, BlockState blockState) {
        if (itemStack.isEmpty()) {
            return 1.0F;
        }

        float f = itemStack.getDestroySpeed(blockState);
        if (f > 1.0F && this.mc.level != null) {
            try {
                var registry =
                        this.mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                var optional = registry.get(Enchantments.EFFICIENCY);
                int i =
                        optional.<Integer>map(
                                        reference ->
                                                EnchantmentHelper.getItemEnchantmentLevel(
                                                        reference, itemStack))
                                .orElse(0);
                if (i > 0) {
                    f += i * i + 1;
                }
            } catch (Exception exception) {
            }
        }

        return f;
    }
}
