package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.Speed;
import dev.clarity.util.ContainerScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

public class HoverTotem extends ModuleBase {
    private boolean pendingOffhand = false;
    private long offhandAt = -1L;
    private boolean pendingFill = false;
    private long fillAt = -1L;
    private int triggeredSlotIndex = -1;
    private final Random rng = new Random();

    public HoverTotem() {
        super("Hover Totem", "Utility");
    }

    @Override
    public void onDisable() {
        this.resetSwap();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.gameMode != null) {
            if (!Speed.handsSwapped()) {
                if (minecraft.gui.screen()
                        instanceof AbstractContainerScreen abstractContainerScreen) {
                    this.tickHoverSwap(minecraft, abstractContainerScreen);
                } else {
                    this.resetSwap();
                }
            }
        }
    }

    private void tickHoverSwap(
            Minecraft minecraft, AbstractContainerScreen abstractContainerScreen) {
        Slot slot = ContainerScreenHelper.getHoveredSlot(abstractContainerScreen);
        boolean bl = slot != null && slot.hasItem() && slot.getItem().is(Items.TOTEM_OF_UNDYING);
        if (bl) {
            int i = menuIndex(abstractContainerScreen, slot);
            if (slot.container instanceof Inventory && slot.getContainerSlot() == 40) {
                this.resetSwap();
                return;
            }

            if (this.triggeredSlotIndex != -1 && i != this.triggeredSlotIndex) {
                this.resetSwap();
            }

            long l = System.currentTimeMillis();
            if (!minecraft.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                    && !this.pendingOffhand) {
                this.pendingOffhand = true;
                this.offhandAt = l + this.hoverDelayMs();
                this.triggeredSlotIndex = i;
            }

            if (this.pendingOffhand && l >= this.offhandAt) {
                if (!minecraft.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                    ContainerScreenHelper.swapToOffhand(
                            minecraft.gameMode,
                            abstractContainerScreen.getMenu().containerId,
                            i,
                            minecraft.player);
                }

                this.pendingOffhand = false;
                this.offhandAt = -1L;
            }

            if (!(Boolean) this.getSetting("Fill Hotbar", false)) {
                this.pendingFill = false;
                this.fillAt = -1L;
            } else if ("Empty".equals(this.getSetting("Fill Hotbar Mode", "Slot"))) {
                this.tickEmptyMode(minecraft, abstractContainerScreen, i, l);
            } else {
                this.tickSlotMode(minecraft, abstractContainerScreen, i, l);
            }
        } else {
            this.resetSwap();
        }
    }

    private void tickSlotMode(
            Minecraft minecraft, AbstractContainerScreen abstractContainerScreen, int i, long l) {
        if (!minecraft.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            this.pendingFill = false;
            this.fillAt = -1L;
        } else {
            int j = (Integer) this.getSetting("Slot", 1) - 1;
            if (minecraft.player.getInventory().getItem(j).is(Items.TOTEM_OF_UNDYING)) {
                this.pendingFill = false;
                this.fillAt = -1L;
            } else {
                if (!this.pendingFill) {
                    this.pendingFill = true;
                    this.fillAt = l + this.hoverDelayMs();
                }

                if (l >= this.fillAt) {
                    ContainerScreenHelper.swapToHotbar(
                            minecraft.gameMode,
                            abstractContainerScreen.getMenu().containerId,
                            i,
                            j,
                            minecraft.player);
                    this.pendingFill = false;
                    this.fillAt = -1L;
                }
            }
        }
    }

    private void tickEmptyMode(
            Minecraft minecraft, AbstractContainerScreen abstractContainerScreen, int i, long l) {
        if (!this.pendingFill) {
            this.pendingFill = true;
            this.fillAt = l + this.hoverDelayMs();
        }

        if (l >= this.fillAt) {
            ContainerScreenHelper.shiftClick(
                    minecraft.gameMode,
                    abstractContainerScreen.getMenu().containerId,
                    i,
                    minecraft.player);
            this.pendingFill = false;
            this.fillAt = -1L;
        }
    }

    private static int menuIndex(AbstractContainerScreen abstractContainerScreen, Slot slot) {
        return abstractContainerScreen.getMenu().slots.indexOf(slot);
    }

    private void resetSwap() {
        this.pendingOffhand = false;
        this.offhandAt = -1L;
        this.pendingFill = false;
        this.fillAt = -1L;
        this.triggeredSlotIndex = -1;
    }

    private long hoverDelayMs() {
        Object object = this.getSetting("Hover Delay", null);
        long l = 0L;
        long m = 0L;
        if (object instanceof List list && list.size() >= 2) {
            l = toLong(list.get(0));
            m = toLong(list.get(1));
        } else {
            l = toLong(object);
            m = l;
        }

        if (m < l) {
            m = l;
        }

        return l == m ? l : l + (long) (this.rng.nextDouble() * (m - l + 1L));
    }

    private static long toLong(Object object) {
        if (object == null) {
            return 0L;
        } else if (object instanceof Number number) {
            return number.longValue();
        } else {
            try {
                return Long.parseLong(object.toString());
            } catch (NumberFormatException numberFormatException) {
                return 0L;
            }
        }
    }
}
