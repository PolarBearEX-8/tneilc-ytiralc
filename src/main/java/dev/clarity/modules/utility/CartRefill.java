package dev.clarity.modules.utility;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.HashedStack;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CartRefill extends ModuleBase {
    private static final Random rng = new Random();
    private CartRefill.Stage stage = CartRefill.Stage.IDLE;
    private long stageReadyAt = 0L;
    private long nextMoveAt = 0L;

    public CartRefill() {
        super("Cart Refill", "Utility");
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.stage != CartRefill.Stage.IDLE && minecraft.player != null && this.isSilent()) {
            this.sendClose(minecraft);
        }

        MoveFix.setMovementFrozen(false);
        this.stage = CartRefill.Stage.IDLE;
    }

    private boolean isSilent() {
        return "Silent".equals(this.getSetting("Mode", "Silent"));
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (this.isSilent()) {
                this.tickSilent(minecraft);
            } else {
                this.tickInventory(minecraft);
            }
        }
    }

    private void tickInventory(Minecraft minecraft) {
        MoveFix.setMovementFrozen(false);
        this.stage = CartRefill.Stage.IDLE;
        if (!(minecraft.gui.screen() instanceof InventoryScreen)) {
            this.nextMoveAt = 0L;
        } else {
            long l = now();
            if (this.nextMoveAt == 0L) {
                this.nextMoveAt = l + this.pickDelay("Open Delay_lo", "Open Delay_hi");
            } else if (l >= this.nextMoveAt) {
                int[] i = this.nextMove(minecraft);
                if (i != null) {
                    this.sendSwap(minecraft, i[0], i[1]);
                    this.nextMoveAt = l + this.pickDelay("Move Delay_lo", "Move Delay_hi");
                }
            }
        }
    }

    private void tickSilent(Minecraft minecraft) {
        if (minecraft.gui.screen() != null
                && !(minecraft.gui.screen() instanceof InventoryScreen)) {
            if (this.stage != CartRefill.Stage.IDLE) {
                this.abort(minecraft);
            }
        } else {
            switch (this.stage) {
                case IDLE:
                    if (this.nextMove(minecraft) != null) {
                        this.stageReadyAt = now() + this.pickDelay("Open Delay_lo", "Open Delay_hi");
                        this.stage = CartRefill.Stage.WAIT_OPEN;
                    }
                    break;
                case WAIT_OPEN:
                    if (now() >= this.stageReadyAt) {
                        this.stage = CartRefill.Stage.MOVING;
                        this.doSilentMove(minecraft);
                    }
                    break;
                case MOVING:
                    if (now() >= this.stageReadyAt) {
                        this.doSilentMove(minecraft);
                    }
                    break;
                case WAIT_CLOSE:
                    if (now() >= this.stageReadyAt) {
                        this.sendClose(minecraft);
                        this.stage = CartRefill.Stage.IDLE;
                    }
            }

            boolean bl = (Boolean) this.getSetting("Bypass", true);
            MoveFix.setMovementFrozen(bl && this.stage != CartRefill.Stage.IDLE);
        }
    }

    private void doSilentMove(Minecraft minecraft) {
        int[] i = this.nextMove(minecraft);
        if (i == null) {
            this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
            this.stage = CartRefill.Stage.WAIT_CLOSE;
        } else {
            this.sendSwap(minecraft, i[0], i[1]);
            if (this.nextMove(minecraft) == null) {
                this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                this.stage = CartRefill.Stage.WAIT_CLOSE;
            } else {
                this.stageReadyAt = now() + this.pickDelay("Move Delay_lo", "Move Delay_hi");
            }
        }
    }

    private int[] nextMove(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = findCartInMain(inventory);
        if (i < 0) {
            return null;
        }

        if ("Slot".equals(this.getSetting("Target", "Empty Slots"))) {
            int k = Math.max(1, Math.min(9, (Integer) this.getSetting("Slot", 1))) - 1;
            ItemStack itemStack = inventory.getItem(k);
            if (itemStack.is(Items.TNT_MINECART)) {
                return null;
            } else {
                return !itemStack.isEmpty() && this.getSetting("Only If Empty", true)
                        ? null
                        : new int[] {i, k};
            }
        } else {
            for (int j = 0; j < 9; j++) {
                if (inventory.getItem(j).isEmpty()) {
                    return new int[] {i, j};
                }
            }

            return null;
        }
    }

    private static int findCartInMain(Inventory inventory) {
        for (int i = 9; i < 36; i++) {
            if (inventory.getItem(i).is(Items.TNT_MINECART)) {
                return i;
            }
        }

        return -1;
    }

    private void sendSwap(Minecraft minecraft, int i, int j) {
        int k = minecraft.player.inventoryMenu.containerId;
        int l = minecraft.player.inventoryMenu.getStateId();
        HashGenerator hashGenerator = minecraft.player.connection.decoratedHashOpsGenenerator();
        Inventory inventory = minecraft.player.getInventory();
        ItemStack itemStack = inventory.getItem(i);
        ItemStack itemStack1 = inventory.getItem(j);
        Int2ObjectArrayMap int2ObjectArrayMap = new Int2ObjectArrayMap<>();
        int2ObjectArrayMap.put(
                i,
                HashedStack.create(
                        itemStack1.isEmpty() ? ItemStack.EMPTY : itemStack1, hashGenerator));
        int2ObjectArrayMap.put(36 + j, HashedStack.create(itemStack, hashGenerator));
        minecraft.player.connection.send(
                new ServerboundContainerClickPacket(
                        k,
                        l,
                        (short) i,
                        (byte) j,
                        ContainerInput.SWAP,
                        int2ObjectArrayMap,
                        HashedStack.EMPTY));
        inventory.setItem(i, itemStack1.isEmpty() ? ItemStack.EMPTY : itemStack1.copy());
        inventory.setItem(j, itemStack.copy());
    }

    private void sendClose(Minecraft minecraft) {
        minecraft.player.connection.send(
                new ServerboundContainerClosePacket(minecraft.player.inventoryMenu.containerId));
    }

    private void abort(Minecraft minecraft) {
        if (this.stage != CartRefill.Stage.IDLE && this.stage != CartRefill.Stage.WAIT_OPEN) {
            this.sendClose(minecraft);
        }

        MoveFix.setMovementFrozen(false);
        this.stage = CartRefill.Stage.IDLE;
    }

    private int pickDelay(String string, String string1) {
        int i = (Integer) this.getSetting(string, 0);
        int j = (Integer) this.getSetting(string1, 0);
        return i >= j ? Math.max(0, i) : i + rng.nextInt(j - i + 1);
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private enum Stage {
        IDLE,
        WAIT_OPEN,
        MOVING,
        WAIT_CLOSE;

        private static CartRefill.Stage[] $values() {
            return new CartRefill.Stage[] {IDLE, WAIT_OPEN, MOVING, WAIT_CLOSE};
        }

    }
}
