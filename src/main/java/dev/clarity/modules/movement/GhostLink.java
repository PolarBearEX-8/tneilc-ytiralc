package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.combat.Backtrack;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.world.level.block.Block;

final class GhostLink {
    private static final String[] LIMITED =
            new String[] {
                "paper",
                "purpur",
                "pufferfish",
                "folia",
                "leaf",
                "leaves",
                "gale",
                "canvas",
                "airplane",
                "tuinity"
            };
    private static final int GHOST_LIFE = 230;
    private static final int PROOF = 4;
    private static final long FORGET = 2000L;
    private static final long PULL_WINDOW = 1000L;
    private static final int PULLS = 2;
    private final Map<String, GhostLink.Method> known = new HashMap<>();
    private final Map<BlockPos, GhostLink.Ghost> ghosts = new ConcurrentHashMap<>();
    private final ArrayDeque<GhostLink.Held> held = new ArrayDeque<>();
    private String server = "";
    private GhostLink.Method method = GhostLink.Method.NONE;
    private int placed;
    private volatile int kept;
    private volatile boolean holding;
    private volatile long probeAt;
    private volatile int roundTrip;
    private volatile long lastPlace;
    private volatile int pulled;

    GhostLink() {
        PerPacketEvents.register(this::onReceive);
    }

    GhostLink.Method method(Minecraft minecraft) {
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (clientPacketListener != null && !minecraft.isLocalServer()) {
            String string =
                    clientPacketListener.serverBrand() == null
                            ? ""
                            : clientPacketListener.serverBrand();
            String string4 =
                    minecraft.getCurrentServer() == null ? "" : minecraft.getCurrentServer().ip;
            String string3 = String.valueOf(string);
            String string2 = String.valueOf(string4);
            String string1 = string2 + "|" + string3;
            if (!string1.equals(this.server)) {
                this.server = string1;
                this.roundTrip = 0;
                GhostLink.Method methodx = (GhostLink.Method) this.known.get(string1);
                this.use(methodx != null ? methodx : guess(string));
                if (methodx == null) {
                    this.tell(string);
                }
            } else if (this.pulled >= 2 && this.method != GhostLink.Method.NONE) {
                this.use(GhostLink.Method.NONE);
                this.tell(string);
            } else if (this.kept >= 4
                    && this.kept * 2 >= this.placed
                    && this.method != GhostLink.Method.NONE) {
                this.use(
                        this.method == GhostLink.Method.LIMIT
                                ? GhostLink.Method.SWAP
                                : GhostLink.Method.NONE);
                this.tell(string);
            }

            return this.method;
        } else {
            return GhostLink.Method.NONE;
        }
    }

    private static GhostLink.Method guess(String string) {
        String string1 = string.toLowerCase(Locale.ROOT);
        if (string1.contains("universe")) {
            return GhostLink.Method.NONE;
        }

        for (String string2 : LIMITED) {
            if (string1.contains(string2)) {
                return GhostLink.Method.LIMIT;
            }
        }

        return GhostLink.Method.SWAP;
    }

    private void use(GhostLink.Method method) {
        this.method = method;
        this.known.put(this.server, method);
        this.ghosts.clear();
        this.placed = 0;
        this.kept = 0;
        this.pulled = 0;
    }

    private void tell(String string) {
        String string1 =
                string.isBlank()
                        ? "This server"
                        : (string.length() > 24 ? string.substring(0, 24) : string);

        Notifications.push(
                "Ghost Blocks",
                switch (this.method) {
                    case LIMIT -> {
                        String string2 = String.valueOf(string1);
                        yield string2 + " supports the packet limit";
                    }
                    case SWAP -> {
                        String string3 = String.valueOf(string1);
                        yield string3 + " needs the hand swap";
                    }
                    case NONE -> {
                        String string4 = String.valueOf(string1);
                        yield string4 + " does not allow ghost blocks, using real blocks";
                    }
                },
                this.method != GhostLink.Method.NONE);
    }

    void placed(BlockPos blockPos, Block block) {
        long l = System.currentTimeMillis();
        if (l - this.lastPlace > 500L) {
            this.probeAt = l;
        }

        this.lastPlace = l;
        this.placed++;
        this.ghosts.values().removeIf(ghost -> l - ghost.at > 2000L);
        this.ghosts.put(blockPos.immutable(), new GhostLink.Ghost(block, l));
    }

    void hold(Minecraft minecraft, boolean bl) {
        if (this.holding != bl) {
            this.holding = bl;
            if (!bl) {
                CompletableFuture.runAsync(() -> this.release(true));
            } else if (this.roundTrip <= 0
                    && minecraft.player != null
                    && minecraft.getConnection() != null) {
                PlayerInfo playerInfo =
                        minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
                this.roundTrip = playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
            }
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        Packet packet = eventPacketReceive.getPacket();
        if (packet != null && !eventPacketReceive.isCancelled()) {
            this.watch(packet);
            synchronized (this.held) {
                if (this.holding || !this.held.isEmpty()) {
                    if (!urgent(packet) && Backtrack.getCurrentTarget() == null) {
                        long l = System.currentTimeMillis();
                        int i = this.holding ? Math.max(0, 230 - this.roundTrip) : 0;
                        if (i != 0 || !this.held.isEmpty()) {
                            this.held.add(new GhostLink.Held(packet, l + i));
                            eventPacketReceive.cancel();
                            if (i == 0) {
                                this.release(true);
                            } else {
                                CompletableFuture.delayedExecutor(i, TimeUnit.MILLISECONDS)
                                        .execute(() -> this.release(false));
                            }
                        }
                    } else {
                        this.release(true);
                    }
                }
            }
        }
    }

    private void watch(Packet packet) {
        if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            GhostLink.Ghost ghost =
                    (GhostLink.Ghost) this.ghosts.get(clientboundBlockUpdatePacket.getPos());
            if (ghost != null
                    && clientboundBlockUpdatePacket.getBlockState().is(ghost.block)
                    && this.ghosts.remove(clientboundBlockUpdatePacket.getPos(), ghost)) {
                this.kept++;
            }
        } else if (packet instanceof ClientboundBlockChangedAckPacket && this.probeAt > 0L) {
            this.roundTrip = (int) Math.min(230L, System.currentTimeMillis() - this.probeAt);
            this.probeAt = 0L;
        } else if (packet instanceof ClientboundPlayerPositionPacket
                && System.currentTimeMillis() - this.lastPlace < 1000L) {
            this.pulled++;
        }
    }

    private static boolean urgent(Packet packet) {
        return packet instanceof ClientboundPlayerPositionPacket
                || packet instanceof ClientboundDisconnectPacket
                || packet instanceof ClientboundRespawnPacket
                || packet instanceof ClientboundStartConfigurationPacket;
    }

    private void release(boolean bl) {
        synchronized (this.held) {
            ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
            long l = System.currentTimeMillis();

            while (!this.held.isEmpty() && (bl || ((GhostLink.Held) this.held.peek()).due <= l)) {
                var packet = ((GhostLink.Held) this.held.poll()).packet;
                if (clientPacketListener != null) {
                    try {
                        ((Packet) packet).handle(clientPacketListener);
                    } catch (Throwable throwable) {
                    }
                }
            }
        }
    }

    private record Ghost(Block block, long at) {}

    private record Held(Packet<?> packet, long due) {}

    enum Method {
        LIMIT,
        SWAP,
        NONE;

        private static GhostLink.Method[] $values() {
            return new GhostLink.Method[] {LIMIT, SWAP, NONE};
        }

    }
}
