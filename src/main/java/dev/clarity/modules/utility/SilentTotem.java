package dev.clarity.modules.utility;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.Speed;
import dev.clarity.render.StreamTotemVisual;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.HashedStack;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SilentTotem extends ModuleBase {
    private static final int GAP_MS = 55;
    private static final int SLOW_MS = 85;
    private static final int SPREAD_MS = 28;
    private static final double QUICK_DEVIATION = 20.0;
    private static final int CONFIRMED_SAMPLES = 5;
    private static final double CONFIRMED_DEVIATION = 26.0;
    private static final int TICK_MS = 50;
    private static final int SYNC_MS = 1000;
    private static final int MAX_FROZEN_TICKS = 4;
    private static SilentTotem instance;
    private static final Random rng = new Random();
    private SilentTotem.Stage stage = SilentTotem.Stage.IDLE;
    private long stageReadyAt = 0L;
    private long startedAt = 0L;
    private long lastDelay = -1L;
    private long quick = -1L;
    private long quickBefore = -1L;
    private long tickedAt = 0L;
    private boolean ticking = false;
    private boolean popped = false;
    private boolean froze = false;
    private int frozenTicks = 0;
    private boolean visualRun = false;
    private boolean visualDone = false;
    private boolean swapped = false;
    private boolean settling = false;
    private final ArrayDeque<Long> confirmed = new ArrayDeque<>();
    private volatile long popAt = 0L;
    private volatile long emptiedAt = 0L;
    private volatile long syncUntil = 0L;

    public SilentTotem() {
        super("Silent Totem", "utility");
        instance = this;
        PerPacketEvents.register(this::onPacket);
        PerFrameEvents.register(this::onFrame);
    }

    public static boolean holdsClicks() {
        SilentTotem silentTotem = instance;
        return silentTotem != null
                && silentTotem.isEnabled()
                && (Boolean) silentTotem.getSetting("Bypass", true)
                && (silentTotem.swapped
                        || silentTotem.settling
                        || silentTotem.stage == SilentTotem.Stage.WAIT_CLOSE);
    }

    @Override
    public void onDisable() {
        this.freeze(false);
        this.stage = SilentTotem.Stage.IDLE;
        this.popAt = 0L;
        this.syncUntil = 0L;
        this.swapped = this.settling = false;
        this.endVisual();
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                if (eventPacketReceive.getPacket()
                        instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
                    if (clientboundEntityEventPacket.getEventId() == 35
                            && clientboundEntityEventPacket.getEntity(minecraft.level)
                                    == minecraft.player) {
                        this.popAt = now();
                        this.emptiedAt = 0L;
                    }
                } else if (eventPacketReceive.getPacket()
                        instanceof
                        ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket) {
                    if (clientboundContainerSetSlotPacket.getContainerId() == 0
                            && clientboundContainerSetSlotPacket.getSlot() == 45
                            && clientboundContainerSetSlotPacket.getItem().isEmpty()
                            && this.emptiedAt == 0L) {
                        this.emptiedAt = now();
                    }
                } else if (eventPacketReceive.getPacket()
                                instanceof
                                ClientboundContainerSetContentPacket
                                                clientboundContainerSetContentPacket
                        && clientboundContainerSetContentPacket.containerId() == 0) {
                    this.syncUntil = Math.min(this.syncUntil, now() + 100L);
                }
            }
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        this.settling = this.swapped;
        this.swapped = false;
        this.tickedAt = now();
        if (this.isEnabled() && minecraft.player != null && minecraft.level != null) {
            if (this.visualRun) {
                StreamTotemVisual.tick(minecraft);
                if (this.stage == SilentTotem.Stage.WAIT_OPEN) {
                    int i = this.findTotemInvSlot(minecraft);
                    if (i != -1) {
                        StreamTotemVisual.retarget(minecraft, containerSlot(i));
                    }

                    if (StreamTotemVisual.consumeReached()) {
                        this.visualDone = true;
                    }
                }
            }

            this.ticking = true;
            this.advance(minecraft);
            this.ticking = false;
            this.settling = this.settling | this.swapped;
            this.swapped = false;
            boolean bl1 = (Boolean) this.getSetting("Bypass", true);
            if (this.settling && bl1) {
                PlaceArbiter.tryPlace();
            }

            boolean bl =
                    this.stage == SilentTotem.Stage.WAIT_CLOSE
                            || this.stage == SilentTotem.Stage.WAIT_OPEN
                                    && this.stageReadyAt - now() <= 50L;
            this.freeze(bl1 && bl && minecraft.gui.screen() == null);
            this.frozenTicks = this.froze ? this.frozenTicks + 1 : 0;
        }
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled() && minecraft.player != null && minecraft.level != null) {
            this.advance(minecraft);
        }
    }

    private void advance(Minecraft minecraft) {
        if (minecraft.gui.screen() != null
                && !(minecraft.gui.screen() instanceof InventoryScreen)) {
            if (this.stage != SilentTotem.Stage.IDLE) {
                this.abort(minecraft);
            }
        } else {
            if (this.stage == SilentTotem.Stage.IDLE) {
                this.tickIdle(minecraft);
            }

            if (this.stage == SilentTotem.Stage.WAIT_OPEN) {
                this.tickWaitOpen(minecraft);
            }

            if (this.stage == SilentTotem.Stage.WAIT_CLOSE) {
                this.tickWaitClose(minecraft);
            }
        }
    }

    private void tickIdle(Minecraft minecraft) {
        if (!Speed.handsSwapped()) {
            long l = this.popAt;
            this.popAt = 0L;
            if (l != 0L && !minecraft.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
                if (this.hasTotemInOffhand(minecraft)) {
                    minecraft.player.getInventory().setItem(40, ItemStack.EMPTY);
                }

                this.syncUntil = 0L;
            }

            if (!this.hasTotemInOffhand(minecraft) && now() >= this.syncUntil) {
                int i = this.findTotemInvSlot(minecraft);
                if (i != -1) {
                    this.popped = l != 0L;
                    this.startedAt = this.popped ? l : now();
                    this.stageReadyAt = this.startedAt + this.openDelay(minecraft);
                    this.stage = SilentTotem.Stage.WAIT_OPEN;
                    this.visualRun = this.visualDone = false;
                    if (StreamTotemVisual.shouldRun(minecraft)) {
                        this.visualRun =
                                StreamTotemVisual.start(
                                        minecraft, this.stageReadyAt, containerSlot(i));
                    }
                }
            }
        }
    }

    private long openDelay(Minecraft minecraft) {
        long l = this.pickDelay("Open Delay_lo", "Open Delay_hi");
        if (this.popped && this.lastDelay >= 0L && (Boolean) this.getSetting("Bypass", true)) {
            long m = now() - this.startedAt;
            if (minecraft.gui.screen() == null && !standingStill(minecraft) && !this.ticking) {
                m += Math.clamp(this.tickedAt + 50L - now(), 0, 50);
            }

            m = Math.max(l, m);
            long n = this.lastDelay - 55L;
            if (m > n) {
                return Math.max(this.lastDelay + 55L, m + 85L) + rng.nextInt(28);
            }

            long o = m;

            while (o < n && this.repeatsQuick(o)) {
                o += 2L;
            }

            return Math.min(n, o + (o == m ? 0 : rng.nextInt(5)));
        } else {
            return l;
        }
    }

    private boolean repeatsQuick(long l) {
        if (this.quick >= 0L && this.quickBefore >= 0L) {
            double d = (l + this.quick + this.quickBefore) / 3.0;
            double e =
                    (l - d) * (l - d)
                            + (this.quick - d) * (this.quick - d)
                            + (this.quickBefore - d) * (this.quickBefore - d);
            return Math.sqrt(e / 2.0) < 20.0;
        } else {
            return false;
        }
    }

    private boolean repeatsConfirmed(long l) {
        if (this.confirmed.size() < 4) {
            return false;
        }

        double d = l;

        for (long m : (Iterable<Long>) this.confirmed) {
            d += m;
        }

        d /= 5.0;
        double e = (l - d) * (l - d);

        for (long n : (Iterable<Long>) this.confirmed) {
            e += (n - d) * (n - d);
        }

        return Math.sqrt(e / 4.0) < 26.0;
    }

    private void tickWaitOpen(Minecraft minecraft) {
        if (now() >= this.stageReadyAt) {
            if (!this.visualRun || !StreamTotemVisual.isActive() || this.visualDone) {
                if (this.hasTotemInOffhand(minecraft)) {
                    this.abort(minecraft);
                } else {
                    int i = this.findTotemInvSlot(minecraft);
                    if (i == -1) {
                        this.stage = SilentTotem.Stage.IDLE;
                        this.endVisual();
                    } else {
                        boolean bl = (Boolean) this.getSetting("Bypass", true);
                        if (!bl
                                || minecraft.gui.screen() != null
                                || standingStill(minecraft)
                                || this.frozenTicks >= 4) {
                            long l = now() - this.startedAt;
                            if (bl
                                    && this.popped
                                    && this.lastDelay >= 0L
                                    && Math.abs(l - this.lastDelay) < 55L) {
                                this.stageReadyAt = this.startedAt + this.lastDelay + 55L;
                            } else {
                                long m =
                                        this.popped && this.emptiedAt != 0L
                                                ? now() - this.emptiedAt
                                                : -1L;
                                if (!bl || m < 0L || !this.repeatsConfirmed(m)) {
                                    this.sendSwapWithOffhand(minecraft, containerSlot(i), i);
                                    if (this.popped) {
                                        if (this.lastDelay < 0L || l < this.lastDelay) {
                                            this.quickBefore = this.quick;
                                            this.quick = l;
                                        }

                                        this.lastDelay = l;
                                        if (m >= 0L) {
                                            this.confirmed.addLast(m);
                                            if (this.confirmed.size() >= 5) {
                                                this.confirmed.removeFirst();
                                            }
                                        }

                                        this.syncUntil = now() + 1000L;
                                    }

                                    this.swapped = true;
                                    this.stageReadyAt = now() + this.pickDelay("Close Delay_lo", "Close Delay_hi");
                                    this.stage = SilentTotem.Stage.WAIT_CLOSE;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void tickWaitClose(Minecraft minecraft) {
        if (now() >= this.stageReadyAt) {
            if (minecraft.gui.screen() == null) {
                this.sendClose(minecraft);
            }

            if (this.visualRun) {
                StreamTotemVisual.close();
                this.visualRun = false;
            }

            this.swapped = true;
            this.stage = SilentTotem.Stage.IDLE;
            this.freeze(false);
        }
    }

    private static boolean standingStill(Minecraft minecraft) {
        Input input = minecraft.player.input.keyPresses;
        return !input.forward()
                && !input.backward()
                && !input.left()
                && !input.right()
                && !input.jump()
                && !input.shift()
                && !minecraft.player.isSprinting();
    }

    private void freeze(boolean bl) {
        if (this.froze != bl) {
            this.froze = bl;
            MoveFix.setMovementFrozen(bl);
        }
    }

    private static int containerSlot(int i) {
        return i < 9 ? i + 36 : i;
    }

    private void sendSwapWithOffhand(Minecraft minecraft, int i, int j) {
        int k = minecraft.player.inventoryMenu.containerId;
        int l = minecraft.player.inventoryMenu.getStateId();
        HashGenerator hashGenerator = minecraft.player.connection.decoratedHashOpsGenenerator();
        ItemStack itemStack = minecraft.player.getInventory().getItem(j);
        ItemStack itemStack1 = minecraft.player.getOffhandItem();
        Int2ObjectArrayMap int2ObjectArrayMap = new Int2ObjectArrayMap<>();
        int2ObjectArrayMap.put(
                i,
                HashedStack.create(
                        itemStack1.isEmpty() ? ItemStack.EMPTY : itemStack1, hashGenerator));
        int2ObjectArrayMap.put(45, HashedStack.create(itemStack, hashGenerator));
        minecraft.player.connection.send(
                new ServerboundContainerClickPacket(
                        k,
                        l,
                        (short) i,
                        (byte) 40,
                        ContainerInput.SWAP,
                        int2ObjectArrayMap,
                        HashedStack.EMPTY));
        minecraft
                .player
                .getInventory()
                .setItem(j, itemStack1.isEmpty() ? ItemStack.EMPTY : itemStack1.copy());
        minecraft.player.getInventory().setItem(40, itemStack.copy());
    }

    private void sendClose(Minecraft minecraft) {
        minecraft.player.connection.send(
                new ServerboundContainerClosePacket(minecraft.player.inventoryMenu.containerId));
    }

    private void abort(Minecraft minecraft) {
        if (this.stage == SilentTotem.Stage.WAIT_CLOSE && minecraft.gui.screen() == null) {
            this.sendClose(minecraft);
        }

        this.freeze(false);
        this.stage = SilentTotem.Stage.IDLE;
        this.endVisual();
    }

    private void endVisual() {
        if (this.visualRun) {
            StreamTotemVisual.cancel();
            this.visualRun = false;
        }
    }

    private boolean hasTotemInOffhand(Minecraft minecraft) {
        return minecraft.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    private int findTotemInvSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 9; i < 36; i++) {
            if (inventory.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                return i;
            }
        }

        for (int j = 0; j < 9; j++) {
            if (inventory.getItem(j).is(Items.TOTEM_OF_UNDYING)) {
                return j;
            }
        }

        return -1;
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

        private static SilentTotem.Stage[] $values() {
            return new SilentTotem.Stage[] {IDLE, WAIT_OPEN, WAIT_CLOSE};
        }

    }
}
