package dev.clarity.modules.utility;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.HashedStack;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class InventoryCleaner extends ModuleBase {
    private InventoryCleaner.Stage stage = InventoryCleaner.Stage.IDLE;
    private long stageReadyAt = 0L;
    private final List<Integer> pendingSlots = new ArrayList<>();
    private int throwIndex = 0;
    private long lastDropAt = 0L;
    private static final Random rng = new Random();

    public InventoryCleaner() {
        super("Inventory Cleaner", "utility");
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
                Set<Item> set = this.resolveWhitelist();
                if (!set.isEmpty()) {
                    if ((Boolean) this.getSetting("Silent", false)) {
                        this.tickSilent(minecraft, set);
                    } else {
                        this.tickNormal(minecraft, set);
                    }
                }
            }
        }
    }

    private void tickNormal(Minecraft minecraft, Set<Item> set) {
        if (minecraft.gui.screen() instanceof InventoryScreen) {
            long l = System.currentTimeMillis();
            int i = this.pickDelay("Item Delay_lo", "Item Delay_hi");
            if (l - this.lastDropAt >= i) {
                Inventory inventory = minecraft.player.getInventory();

                for (int j = 0; j < 2; j++) {
                    int k = j == 0 ? 9 : 0;
                    int m = j == 0 ? 36 : 9;

                    for (int n = k; n < m; n++) {
                        ItemStack itemStack = inventory.getItem(n);
                        if (!itemStack.isEmpty() && set.contains(itemStack.getItem())) {
                            this.sendThrow(minecraft, n);
                            this.lastDropAt = l;
                            return;
                        }
                    }
                }
            }
        }
    }

    private void tickSilent(Minecraft minecraft, Set<Item> set) {
        if (minecraft.gui.screen() != null
                && !(minecraft.gui.screen() instanceof InventoryScreen)) {
            if (this.stage != InventoryCleaner.Stage.IDLE) {
                this.abort(minecraft);
            }

            MoveFix.setMovementFrozen(false);
        } else {
            switch (this.stage) {
                case IDLE:
                    this.tickSilentIdle(minecraft, set);
                    break;
                case WAIT_OPEN:
                    this.tickSilentWaitOpen(minecraft, set);
                    break;
                case THROWING:
                    this.tickSilentThrowing(minecraft, set);
                    break;
                case WAIT_CLOSE:
                    this.tickSilentWaitClose(minecraft);
            }

            boolean bl = (Boolean) this.getSetting("Bypass", true);
            MoveFix.setMovementFrozen(bl && this.stage != InventoryCleaner.Stage.IDLE);
        }
    }

    private void tickSilentIdle(Minecraft minecraft, Set<Item> set) {
        this.pendingSlots.clear();
        this.throwIndex = 0;
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 2; i++) {
            int j = i == 0 ? 9 : 0;
            int k = i == 0 ? 36 : 9;

            for (int l = j; l < k; l++) {
                ItemStack itemStack = inventory.getItem(l);
                if (!itemStack.isEmpty() && set.contains(itemStack.getItem())) {
                    this.pendingSlots.add(l);
                }
            }
        }

        if (!this.pendingSlots.isEmpty()) {
            this.stageReadyAt = now() + this.pickDelay("Open Delay_lo", "Open Delay_hi");
            this.stage = InventoryCleaner.Stage.WAIT_OPEN;
        }
    }

    private void tickSilentWaitOpen(Minecraft minecraft, Set<Item> set) {
        if (now() >= this.stageReadyAt) {
            this.advanceToValidSlot(minecraft, set);
            if (this.throwIndex >= this.pendingSlots.size()) {
                this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                this.stage = InventoryCleaner.Stage.WAIT_CLOSE;
            } else {
                this.sendThrow(minecraft, (Integer) this.pendingSlots.get(this.throwIndex));
                this.throwIndex++;
                if (this.throwIndex < this.pendingSlots.size()) {
                    this.stageReadyAt = now() + this.pickDelay("Silent Item Delay_lo", "Silent Item Delay_hi");
                    this.stage = InventoryCleaner.Stage.THROWING;
                } else {
                    this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                    this.stage = InventoryCleaner.Stage.WAIT_CLOSE;
                }
            }
        }
    }

    private void tickSilentThrowing(Minecraft minecraft, Set<Item> set) {
        if (now() >= this.stageReadyAt) {
            this.advanceToValidSlot(minecraft, set);
            if (this.throwIndex >= this.pendingSlots.size()) {
                this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                this.stage = InventoryCleaner.Stage.WAIT_CLOSE;
            } else {
                this.sendThrow(minecraft, (Integer) this.pendingSlots.get(this.throwIndex));
                this.throwIndex++;
                if (this.throwIndex < this.pendingSlots.size()) {
                    this.stageReadyAt = now() + this.pickDelay("Silent Item Delay_lo", "Silent Item Delay_hi");
                } else {
                    this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                    this.stage = InventoryCleaner.Stage.WAIT_CLOSE;
                }
            }
        }
    }

    private void advanceToValidSlot(Minecraft minecraft, Set<Item> set) {
        while (this.throwIndex < this.pendingSlots.size()) {
            int i = (Integer) this.pendingSlots.get(this.throwIndex);
            ItemStack itemStack = minecraft.player.getInventory().getItem(i);
            if (itemStack.isEmpty() || !set.contains(itemStack.getItem())) {
                this.throwIndex++;
                continue;
            }
            break;
        }
    }

    private void tickSilentWaitClose(Minecraft minecraft) {
        if (now() >= this.stageReadyAt) {
            this.sendClose(minecraft);
            this.resetSilentState();
        }
    }

    private void sendThrow(Minecraft minecraft, int i) {
        int j = invSlotToContainerSlot(i);
        ItemStack itemStack = minecraft.player.getInventory().getItem(i);
        if (!itemStack.isEmpty()) {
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
                            (byte) 1,
                            ContainerInput.THROW,
                            int2ObjectArrayMap,
                            HashedStack.EMPTY));
            minecraft.player.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }

    private void sendClose(Minecraft minecraft) {
        minecraft.player.connection.send(
                new ServerboundContainerClosePacket(minecraft.player.inventoryMenu.containerId));
    }

    private void abort(Minecraft minecraft) {
        if (this.stage != InventoryCleaner.Stage.IDLE) {
            this.sendClose(minecraft);
        }

        MoveFix.setMovementFrozen(false);
        this.resetSilentState();
    }

    private void resetSilentState() {
        this.stage = InventoryCleaner.Stage.IDLE;
        this.stageReadyAt = 0L;
        this.throwIndex = 0;
        this.pendingSlots.clear();
    }

    private Set<Item> resolveWhitelist() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Inventory Cleaner");
            if (jsonObject == null) {
                return Collections.emptySet();
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("values");
            if (jsonObject1 == null) {
                return Collections.emptySet();
            }

            JsonElement jsonElement = jsonObject1.get("Items");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                JsonArray jsonArray = jsonElement.getAsJsonArray();
                if (jsonArray.size() == 0) {
                    return Collections.emptySet();
                }

                HashSet<Item> hashSet = new HashSet<>();

                for (JsonElement jsonElement1 : jsonArray) {
                    if (jsonElement1.isJsonPrimitive()) {
                        try {
                            String string = jsonElement1.getAsString();
                            if (!string.contains(":")) {
                                String string1 = String.valueOf(string);
                                string = "minecraft:" + string1;
                            }

                            Item item =
                                    (Item)
                                            BuiltInRegistries.ITEM.getValue(
                                                    Identifier.parse(string));
                            if (item != Items.AIR) {
                                hashSet.add(item);
                            }
                        } catch (Exception exception) {
                        }
                    }
                }

                return hashSet;
            } else {
                return Collections.emptySet();
            }
        } catch (Exception exception1) {
            return Collections.emptySet();
        }
    }

    private static int invSlotToContainerSlot(int i) {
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
        THROWING,
        WAIT_CLOSE;

        private static InventoryCleaner.Stage[] $values() {
            return new InventoryCleaner.Stage[] {IDLE, WAIT_OPEN, THROWING, WAIT_CLOSE};
        }

    }
}
