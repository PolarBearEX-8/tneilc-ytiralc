package dev.clarity.modules.movement;

import it.unimi.dsi.fastutil.ints.IntList;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;

public class FireworkExtender extends ModuleBase {
    private final Map<Integer, Integer> kept = new HashMap<>();
    private final List<Integer> heldPings = new ArrayList<>();
    private boolean holding = false;
    private long holdUntil = 0L;
    private int tick;

    public FireworkExtender() {
        super("Firework Extender", "Movement");
        PerPacketEvents.register(this::onPacketReceive);
    }

    @Override
    public void onEnable() {
        this.kept.clear();
        this.heldPings.clear();
        this.holding = false;
        this.holdUntil = 0L;
    }

    @Override
    public void onDisable() {
        this.releaseAll(Minecraft.getInstance());
    }

    @Override
    public void onTick() {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                this.tick++;
                if (!localPlayer.isFallFlying()) {
                    this.releaseAll(minecraft);
                } else {
                    if (this.holding && this.tick >= this.holdUntil) {
                        this.releaseAll(minecraft);
                    }
                }
            }
        }
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (eventPacketReceive.getPacket()
                            instanceof ClientboundPingPacket clientboundPingPacket
                    && this.holding
                    && (Boolean) this.getSetting("Delay Pongs", true)) {
                eventPacketReceive.cancel();
                this.heldPings.add(clientboundPingPacket.getId());
            } else if (eventPacketReceive.getPacket()
                    instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
                if (minecraft.level != null
                        && minecraft.player != null
                        && minecraft.player.isFallFlying()) {
                    int k = this.holdTicks();
                    if (k > 0) {
                        IntList intList = clientboundRemoveEntitiesPacket.entityIds();

                        for (int i = intList.size() - 1; i >= 0; i--) {
                            int j = intList.getInt(i);
                            Entity entity = minecraft.level.getEntity(j);
                            if (entity instanceof FireworkRocketEntity) {
                                this.kept.put(j, 0);
                                intList.removeInt(i);
                                if (!this.holding) {
                                    this.holding = true;
                                    this.holdUntil = this.tick + k;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private int holdTicks() {
        return Math.max(0, Math.min(18, (Integer) this.getSetting("Extra Ticks", 15)));
    }

    private void releaseAll(Minecraft minecraft) {
        if (this.holding || !this.heldPings.isEmpty() || !this.kept.isEmpty()) {
            for (int i : (Iterable<Integer>) this.heldPings) {
                this.sendPong(i);
            }

            this.heldPings.clear();
            if (minecraft != null && minecraft.level != null) {
                for (int j : this.kept.keySet()) {
                    Entity entity = minecraft.level.getEntity(j);
                    if (entity != null) {
                        entity.discard();
                    }
                }
            }

            this.kept.clear();
            this.holding = false;
            this.holdUntil = 0L;
        }
    }

    private void sendPong(int i) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.getConnection() != null) {
                minecraft.getConnection().send(new ServerboundPongPacket(i));
            }
        } catch (Throwable throwable) {
        }
    }
}
