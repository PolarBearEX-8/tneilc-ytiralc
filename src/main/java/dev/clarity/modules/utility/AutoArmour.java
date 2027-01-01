package dev.clarity.modules.utility;

import net.minecraft.world.entity.ai.attributes.Attribute;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.util.ContainerScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.HashedStack;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;

public class AutoArmour extends ModuleBase {
    private static final int[] ARMOUR_CONTAINER_SLOTS = new int[] {5, 6, 7, 8};
    private static final EquipmentSlot[] EQUIPMENT_SLOTS =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private AutoArmour.Stage stage = AutoArmour.Stage.IDLE;
    private long stageReadyAt = 0L;
    private final List<AutoArmour.SwapJob> pendingJobs = new ArrayList<>();
    private long lastSwapAt = 0L;
    private static final Random rng = new Random();

    public AutoArmour() {
        super("Auto Armour", "utility");
    }

    @Override
    public void onDisable() {
        MoveFix.setMovementFrozen(false);
        this.resetSilentState();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null) {
                if ((Boolean) this.getSetting("Silent", false)) {
                    this.tickSilent(minecraft);
                } else {
                    this.tickNormal(minecraft);
                }
            }
        }
    }

    private void tickNormal(Minecraft minecraft) {
        if (minecraft.gui.screen() instanceof InventoryScreen) {
            long l = System.currentTimeMillis();
            int i = this.pickDelay("Delay_lo", "Delay_hi");
            if (l - this.lastSwapAt >= i) {
                for (int j = 0; j < ARMOUR_CONTAINER_SLOTS.length; j++) {
                    int k = this.findBestArmourInInventory(minecraft, j);
                    if (k != -1 && minecraft.gameMode != null) {
                        ContainerScreenHelper.shiftClick(
                                minecraft.gameMode,
                                minecraft.player.inventoryMenu.containerId,
                                this.invSlotToContainerSlot(k),
                                minecraft.player);
                        this.lastSwapAt = l;
                        return;
                    }
                }
            }
        }
    }

    private void tickSilent(Minecraft minecraft) {
        if (minecraft.gui.screen() != null
                && !(minecraft.gui.screen() instanceof InventoryScreen)) {
            if (this.stage != AutoArmour.Stage.IDLE) {
                this.abort(minecraft);
            }

            MoveFix.setMovementFrozen(false);
        } else {
            switch (this.stage) {
                case IDLE:
                    this.tickSilentIdle(minecraft);
                    break;
                case WAIT_OPEN:
                    this.tickSilentWaitOpen(minecraft);
                    break;
                case WAIT_CLOSE:
                    this.tickSilentWaitClose(minecraft);
            }

            boolean bl = (Boolean) this.getSetting("Bypass", true);
            MoveFix.setMovementFrozen(bl && this.stage != AutoArmour.Stage.IDLE);
        }
    }

    private void tickSilentIdle(Minecraft minecraft) {
        this.pendingJobs.clear();

        for (int i = 0; i < ARMOUR_CONTAINER_SLOTS.length; i++) {
            int j = this.findBestArmourInInventory(minecraft, i);
            if (j != -1) {
                this.pendingJobs.add(new AutoArmour.SwapJob(i, j));
            }
        }

        if (!this.pendingJobs.isEmpty()) {
            this.stageReadyAt = now() + this.pickDelay("Open Delay_lo", "Open Delay_hi");
            this.stage = AutoArmour.Stage.WAIT_OPEN;
        }
    }

    private void tickSilentWaitOpen(Minecraft minecraft) {
        if (now() >= this.stageReadyAt) {
            for (AutoArmour.SwapJob swapJob :
                    (Iterable<AutoArmour.SwapJob>) this.pendingJobs) {
                ItemStack itemStack = minecraft.player.getInventory().getItem(swapJob.invSlot);
                if (!itemStack.isEmpty()
                        && this.isArmourForSlot(itemStack, EQUIPMENT_SLOTS[swapJob.armourIdx])) {
                    EquipmentSlot equipmentSlot = EQUIPMENT_SLOTS[swapJob.armourIdx];
                    ItemStack itemStack1 = minecraft.player.getItemBySlot(equipmentSlot);
                    if (!itemStack1.isEmpty()) {
                        this.sendUnequip(minecraft, swapJob.armourIdx);
                    }

                    this.sendEquip(minecraft, swapJob.invSlot, swapJob.armourIdx);
                }
            }

            this.pendingJobs.clear();
            this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
            this.stage = AutoArmour.Stage.WAIT_CLOSE;
        }
    }

    private void tickSilentWaitClose(Minecraft minecraft) {
        if (now() >= this.stageReadyAt) {
            this.sendClose(minecraft);
            this.resetSilentState();
        }
    }

    private int findBestArmourInInventory(Minecraft minecraft, int i) {
        EquipmentSlot equipmentSlot = EQUIPMENT_SLOTS[i];
        ItemStack itemStack = minecraft.player.getItemBySlot(equipmentSlot);
        int j = -1;
        int k = this.armourScore(itemStack, equipmentSlot);
        Inventory inventory = minecraft.player.getInventory();

        for (int l = 0; l < 2; l++) {
            int m = l == 0 ? 9 : 0;
            int n = l == 0 ? 36 : 9;

            for (int o = m; o < n; o++) {
                ItemStack itemStack1 = inventory.getItem(o);
                if (!itemStack1.isEmpty() && this.isArmourForSlot(itemStack1, equipmentSlot)) {
                    int p = this.armourScore(itemStack1, equipmentSlot);
                    if (p > k) {
                        k = p;
                        j = o;
                    }
                }
            }
        }

        return j;
    }

    private boolean isArmourForSlot(ItemStack itemStack, EquipmentSlot equipmentSlot) {
        if (itemStack.isEmpty()) {
            return false;
        }

        return switch (equipmentSlot) {
            case HEAD -> itemStack.is(ItemTags.HEAD_ARMOR);
            case CHEST -> itemStack.is(ItemTags.CHEST_ARMOR);
            case LEGS -> itemStack.is(ItemTags.LEG_ARMOR);
            case FEET -> itemStack.is(ItemTags.FOOT_ARMOR);
            default -> false;
        };
    }

    private int armourScore(ItemStack itemStack, EquipmentSlot equipmentSlot) {
        if (itemStack.isEmpty()) {
            return 0;
        }

        double d = 0.0;
        double e = 0.0;
        double f = 0.0;

        try {
            ItemAttributeModifiers itemAttributeModifiers =
                    (ItemAttributeModifiers) itemStack.get(DataComponents.ATTRIBUTE_MODIFIERS);
            if (itemAttributeModifiers == null) {
                return 0;
            }

            for (var entry : itemAttributeModifiers.modifiers()) {
                if (entry.slot().test(equipmentSlot)) {
                    var holder = entry.attribute();
                    double g = entry.modifier().amount();
                    if (holder.is(Attributes.ARMOR)) {
                        d += g;
                    } else if (holder.is(Attributes.ARMOR_TOUGHNESS)) {
                        e += g;
                    } else if (holder.is(Attributes.KNOCKBACK_RESISTANCE)) {
                        f += g;
                    }
                }
            }
        } catch (Throwable throwable) {
            return 0;
        }

        return (int) (d * 1000.0 + e * 100.0 + f * 10.0);
    }

    private void sendUnequip(Minecraft minecraft, int i) {
        EquipmentSlot equipmentSlot = EQUIPMENT_SLOTS[i];
        int j = ARMOUR_CONTAINER_SLOTS[i];
        int k = minecraft.player.inventoryMenu.containerId;
        int l = minecraft.player.inventoryMenu.getStateId();
        HashGenerator hashGenerator = minecraft.player.connection.decoratedHashOpsGenenerator();
        Int2ObjectArrayMap int2ObjectArrayMap = new Int2ObjectArrayMap<>();
        int2ObjectArrayMap.put(j, HashedStack.create(ItemStack.EMPTY, hashGenerator));
        minecraft.player.connection.send(
                new ServerboundContainerClickPacket(
                        k,
                        l,
                        (short) j,
                        (byte) 0,
                        ContainerInput.QUICK_MOVE,
                        int2ObjectArrayMap,
                        HashedStack.EMPTY));
        minecraft.player.setItemSlot(equipmentSlot, ItemStack.EMPTY);
    }

    private void sendEquip(Minecraft minecraft, int i, int j) {
        EquipmentSlot equipmentSlot = EQUIPMENT_SLOTS[j];
        int k = ARMOUR_CONTAINER_SLOTS[j];
        int l = this.invSlotToContainerSlot(i);
        ItemStack itemStack = minecraft.player.getInventory().getItem(i);
        int m = minecraft.player.inventoryMenu.containerId;
        int n = minecraft.player.inventoryMenu.getStateId();
        HashGenerator hashGenerator = minecraft.player.connection.decoratedHashOpsGenenerator();
        Int2ObjectArrayMap int2ObjectArrayMap = new Int2ObjectArrayMap<>();
        int2ObjectArrayMap.put(l, HashedStack.create(ItemStack.EMPTY, hashGenerator));
        int2ObjectArrayMap.put(k, HashedStack.create(itemStack, hashGenerator));
        minecraft.player.connection.send(
                new ServerboundContainerClickPacket(
                        m,
                        n,
                        (short) l,
                        (byte) 0,
                        ContainerInput.QUICK_MOVE,
                        int2ObjectArrayMap,
                        HashedStack.EMPTY));
        minecraft.player.getInventory().setItem(i, ItemStack.EMPTY);
        minecraft.player.setItemSlot(equipmentSlot, itemStack.copy());
    }

    private void sendClose(Minecraft minecraft) {
        minecraft.player.connection.send(
                new ServerboundContainerClosePacket(minecraft.player.inventoryMenu.containerId));
    }

    private void abort(Minecraft minecraft) {
        if (this.stage != AutoArmour.Stage.IDLE) {
            this.sendClose(minecraft);
        }

        MoveFix.setMovementFrozen(false);
        this.resetSilentState();
    }

    private void resetSilentState() {
        this.stage = AutoArmour.Stage.IDLE;
        this.stageReadyAt = 0L;
        this.pendingJobs.clear();
    }

    private int invSlotToContainerSlot(int i) {
        return i < 9 ? i + 36 : i;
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
        WAIT_CLOSE;

        private static AutoArmour.Stage[] $values() {
            return new AutoArmour.Stage[] {IDLE, WAIT_OPEN, WAIT_CLOSE};
        }

    }

    private static final class SwapJob {
        final int armourIdx;
        final int invSlot;

        SwapJob(int i, int j) {
            this.armourIdx = i;
            this.invSlot = j;
        }
    }
}
