package dev.clarity.modules.utility;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import dev.clarity.util.ContainerScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ChestStealer extends ModuleBase {
    private static ChestStealer INSTANCE;
    private ChestStealer.Stage stage = ChestStealer.Stage.IDLE;
    private long stageReadyAt = 0L;
    private boolean pendingCapture = false;
    private AbstractContainerMenu activeMenu = null;
    private final List<Integer> pendingSlots = new ArrayList<>();
    private int collectIndex = 0;
    private long lastCollectAt = 0L;
    private boolean slotsReady = false;
    private static final Random rng = new Random();

    public ChestStealer() {
        super("Chest Stealer", "utility");
        INSTANCE = this;
    }

    public static boolean tryCaptureSilent() {
        ChestStealer chestStealer = INSTANCE;
        if (chestStealer != null && chestStealer.isEnabled()) {
            if (!"Silent".equals(chestStealer.getSetting("Collection Mode", "Normal"))) {
                return false;
            }

            if (chestStealer.stage != ChestStealer.Stage.IDLE) {
                return false;
            }

            chestStealer.pendingCapture = true;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void onDisable() {
        this.resetState();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null) {
                if ("Silent".equals(this.getSetting("Collection Mode", "Normal"))) {
                    this.tickSilent(minecraft);
                } else {
                    this.tickNormal(minecraft);
                }
            }
        }
    }

    private void tickNormal(Minecraft minecraft) {
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen)) {
            this.resetState();
        } else {
            AbstractContainerMenu abstractContainerMenu = abstractContainerScreen.getMenu();
            if (!(abstractContainerMenu instanceof ChestMenu)) {
                this.resetState();
            } else {
                if (!this.slotsReady) {
                    this.buildSlotList(abstractContainerMenu, this.resolveWhitelist());
                    this.slotsReady = true;
                }

                this.advanceToNonEmpty(abstractContainerMenu);
                if (this.collectIndex >= this.pendingSlots.size()) {
                    this.resetState();
                } else {
                    long l = System.currentTimeMillis();
                    int i = this.pickDelay();
                    if (l - this.lastCollectAt >= i) {
                        do {
                            this.advanceToNonEmpty(abstractContainerMenu);
                            if (this.collectIndex >= this.pendingSlots.size()) {
                                this.resetState();
                                return;
                            }

                            ContainerScreenHelper.shiftClick(
                                    minecraft.gameMode,
                                    abstractContainerMenu.containerId,
                                    (Integer) this.pendingSlots.get(this.collectIndex),
                                    minecraft.player);
                            this.collectIndex++;
                        } while (i == 0 && this.collectIndex < this.pendingSlots.size());

                        this.lastCollectAt = l;
                    }
                }
            }
        }
    }

    private void tickSilent(Minecraft minecraft) {
        switch (this.stage) {
            case IDLE:
                this.tickSilentIdle(minecraft);
                break;
            case COLLECTING:
                this.tickSilentCollecting(minecraft);
                break;
            case WAIT_CLOSE:
                this.tickSilentWaitClose(minecraft);
        }

        boolean bl = (Boolean) this.getSetting("Bypass", true);
        MoveFix.setMovementFrozen(bl && this.stage != ChestStealer.Stage.IDLE);
    }

    private void tickSilentIdle(Minecraft minecraft) {
        if (this.pendingCapture) {
            AbstractContainerMenu abstractContainerMenu = minecraft.player.containerMenu;
            if (!(abstractContainerMenu instanceof ChestMenu)) {
                this.pendingCapture = false;
            } else {
                this.activeMenu = abstractContainerMenu;
                this.buildSlotList(abstractContainerMenu, this.resolveWhitelist());
                this.pendingCapture = false;
                if (this.pendingSlots.isEmpty()) {
                    this.sendClose(minecraft);
                    this.resetState();
                } else {
                    this.stageReadyAt = now() + this.pickDelay();
                    this.stage = ChestStealer.Stage.COLLECTING;
                }
            }
        }
    }

    private void tickSilentCollecting(Minecraft minecraft) {
        if (minecraft.player.containerMenu == minecraft.player.inventoryMenu) {
            this.resetState();
        } else if (now() >= this.stageReadyAt) {
            int i = this.pickDelay();
            int j = minecraft.player.containerMenu.containerId;

            do {
                this.advanceToNonEmpty(this.activeMenu);
                if (this.collectIndex >= this.pendingSlots.size()) {
                    this.stageReadyAt = now() + i;
                    this.stage = ChestStealer.Stage.WAIT_CLOSE;
                    return;
                }

                ContainerScreenHelper.shiftClick(
                        minecraft.gameMode,
                        j,
                        (Integer) this.pendingSlots.get(this.collectIndex),
                        minecraft.player);
                this.collectIndex++;
            } while (i == 0);

            this.stageReadyAt = now() + i;
        }
    }

    private void tickSilentWaitClose(Minecraft minecraft) {
        if (minecraft.player.containerMenu == minecraft.player.inventoryMenu) {
            this.resetState();
        } else if (now() >= this.stageReadyAt) {
            this.sendClose(minecraft);
            this.resetState();
        }
    }

    private void buildSlotList(AbstractContainerMenu abstractContainerMenu, Set<Item> set) {
        this.pendingSlots.clear();
        this.collectIndex = 0;
        boolean bl = "Whitelist".equals(this.getSetting("Item Mode", "All")) && !set.isEmpty();
        int i = abstractContainerMenu.slots.size() - 36;

        for (int j = 0; j < i; j++) {
            ItemStack itemStack = abstractContainerMenu.getSlot(j).getItem();
            if (!itemStack.isEmpty() && (!bl || set.contains(itemStack.getItem()))) {
                this.pendingSlots.add(j);
            }
        }

        if ("Random".equals(this.getSetting("Slot Order", "Normal"))) {
            Collections.shuffle(this.pendingSlots, rng);
        }
    }

    private void advanceToNonEmpty(AbstractContainerMenu abstractContainerMenu) {
        if (abstractContainerMenu != null) {
            while (this.collectIndex < this.pendingSlots.size()) {
                int i = (Integer) this.pendingSlots.get(this.collectIndex);
                if (i < abstractContainerMenu.slots.size()
                        && !abstractContainerMenu.getSlot(i).getItem().isEmpty()) {
                    break;
                }

                this.collectIndex++;
            }
        }
    }

    private void sendClose(Minecraft minecraft) {
        if (minecraft.player != null && this.activeMenu != null) {
            minecraft.player.connection.send(
                    new ServerboundContainerClosePacket(this.activeMenu.containerId));
            minecraft.player.containerMenu = minecraft.player.inventoryMenu;
        }
    }

    private void resetState() {
        MoveFix.setMovementFrozen(false);
        this.stage = ChestStealer.Stage.IDLE;
        this.stageReadyAt = 0L;
        this.pendingCapture = false;
        this.activeMenu = null;
        this.pendingSlots.clear();
        this.collectIndex = 0;
        this.slotsReady = false;
        this.lastCollectAt = 0L;
    }

    private Set<Item> resolveWhitelist() {
        if (!"Whitelist".equals(this.getSetting("Item Mode", "All"))) {
            return Collections.emptySet();
        }

        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Chest Stealer");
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

    private int pickDelay() {
        int i = (Integer) this.getSetting("Item Delay_lo", 50);
        int j = (Integer) this.getSetting("Item Delay_hi", 100);
        return i >= j ? Math.max(0, i) : i + rng.nextInt(j - i + 1);
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private enum Stage {
        IDLE,
        COLLECTING,
        WAIT_CLOSE;

        private static ChestStealer.Stage[] $values() {
            return new ChestStealer.Stage[] {IDLE, COLLECTING, WAIT_CLOSE};
        }

    }
}
