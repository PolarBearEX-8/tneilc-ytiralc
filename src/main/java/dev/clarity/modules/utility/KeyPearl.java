package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class KeyPearl extends ModuleBase {
    private final Minecraft mc = Minecraft.getInstance();
    private final Random rng = new Random();
    private KeyPearl.Phase phase = KeyPearl.Phase.IDLE;
    private long phaseStart = 0L;
    private long phaseDelay = 0L;
    private int phaseTicks = 0;
    private int originalSlot = -1;
    private int pearlSlot = -1;

    public KeyPearl() {
        super("Key Pearl", "Utility");
    }

    @Override
    public void onEnable() {
        this.reset();
        if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
            this.phase = KeyPearl.Phase.PENDING;
        } else {
            this.finish();
        }
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    @Override
    public void onTick() {
        if (this.isEnabled()) {
            if (this.mc.player != null && this.mc.gameMode != null) {
                this.phaseTicks++;
                long l = System.currentTimeMillis();
                Inventory inventory = this.mc.player.getInventory();
                switch (this.phase) {
                    case PENDING:
                        this.pearlSlot = this.findPearlSlot(inventory);
                        if (this.pearlSlot < 0) {
                            this.finish();
                            return;
                        }

                        this.originalSlot = InventoryHelper.getSelected(inventory);
                        if (this.pearlSlot != this.originalSlot) {
                            InventoryHelper.setSelected(inventory, this.pearlSlot);
                        }

                        this.setPhase(
                                KeyPearl.Phase.WAIT_THROW,
                                this.randomIn(
                                        (Integer) this.getSetting("Swap Delay_lo", 0),
                                        (Integer) this.getSetting("Swap Delay_hi", 50)));
                        if (this.phaseDelay <= 0L) {
                            this.doThrow();
                        }
                        break;
                    case WAIT_THROW:
                        if (l - this.phaseStart >= this.phaseDelay) {
                            this.doThrow();
                        }
                        break;
                    case WAIT_RESTORE:
                        if (this.phaseTicks >= 1 && l - this.phaseStart >= this.phaseDelay) {
                            this.restoreSlot();
                            this.finish();
                        }
                }
            } else {
                this.finish();
            }
        }
    }

    private void doThrow() {
        Inventory inventory = this.mc.player.getInventory();
        if (InventoryHelper.getSelected(inventory) == this.pearlSlot
                && inventory.getItem(this.pearlSlot).is(Items.ENDER_PEARL)) {
            this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
            if ((Boolean) this.getSetting("Swap Back", true)
                    && this.originalSlot >= 0
                    && this.originalSlot != this.pearlSlot) {
                this.setPhase(
                        KeyPearl.Phase.WAIT_RESTORE,
                        this.randomIn(
                                (Integer) this.getSetting("Throw Delay_lo", 50),
                                (Integer) this.getSetting("Throw Delay_hi", 100)));
            } else {
                this.originalSlot = -1;
                this.finish();
            }
        } else {
            this.restoreSlot();
            this.finish();
        }
    }

    private void restoreSlot() {
        if (this.mc.player != null
                && this.originalSlot >= 0
                && InventoryHelper.getSelected(this.mc.player.getInventory())
                        != this.originalSlot) {
            InventoryHelper.setSelected(this.mc.player.getInventory(), this.originalSlot);
        }

        this.originalSlot = -1;
    }

    private void finish() {
        this.reset();
        if ((Boolean) this.getSetting("Auto Disable", true)) {
            this.setEnabled(false);
        }
    }

    private void reset() {
        this.phase = KeyPearl.Phase.IDLE;
        this.phaseTicks = 0;
        this.phaseDelay = 0L;
        this.originalSlot = -1;
        this.pearlSlot = -1;
    }

    private void setPhase(KeyPearl.Phase phase, long l) {
        this.phase = phase;
        this.phaseStart = System.currentTimeMillis();
        this.phaseDelay = l;
        this.phaseTicks = 0;
    }

    private int findPearlSlot(Inventory inventory) {
        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && itemStack.is(Items.ENDER_PEARL)) {
                return i;
            }
        }

        return -1;
    }

    private int randomIn(int i, int j) {
        return j <= i ? i : i + this.rng.nextInt(j - i + 1);
    }

    private enum Phase {
        IDLE,
        PENDING,
        WAIT_THROW,
        WAIT_RESTORE;

        private static KeyPearl.Phase[] $values() {
            return new KeyPearl.Phase[] {IDLE, PENDING, WAIT_THROW, WAIT_RESTORE};
        }

    }
}
