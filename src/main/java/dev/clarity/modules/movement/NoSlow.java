package dev.clarity.modules.movement;

import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Consumer;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AutoJumpReset;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemUseAnimation;

public class NoSlow extends ModuleBase {
    private static NoSlow instance;
    private final GrimFullNoSlow full = new GrimFullNoSlow();
    private boolean consuming;
    private boolean fullSpeed;
    private LocalPlayer sessionPlayer;
    private int lastTick = Integer.MIN_VALUE;
    private int lastUseTime;

    public NoSlow() {
        super("NoSlow", "Movement");
        instance = this;
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick)
                        minecraft -> {
                            if (this.isFull() && minecraft.player != null) {
                                this.full.endTick(minecraft.player);
                            }
                        });
        PerPacketEvents.register(
                eventPacketReceive -> {
                    if (this.isFull()) {
                        this.full.onReceive(eventPacketReceive.getPacket());
                    }
                });
        PerPacketSendEvents.register(
                eventPacketSend -> {
                    if (this.isFull()) {
                        this.full.onSend(eventPacketSend);
                    }
                });
    }

    @Override
    public void onDisable() {
        this.full.finish();
        this.reset();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isFull()) {
            this.full.tick(minecraft);
        } else {
            this.full.finish();
        }

        if (minecraft.player == null) {
            this.reset();
        } else {
            if (!this.isEnabled() || !isConsuming(minecraft.player)) {
                this.reset();
            }
        }
    }

    public static boolean shouldSkipSlow(LocalPlayer localPlayer) {
        if (instance != null && instance.isEnabled()) {
            if (instance.isFull() || !(Boolean) instance.getSetting("Items", true)) {
                return false;
            } else if (!isConsuming(localPlayer)) {
                instance.reset();
                return false;
            } else {
                return instance.isFullTick(localPlayer);
            }
        } else {
            return false;
        }
    }

    private boolean isFull() {
        return this.isEnabled()
                && (Boolean) this.getSetting("Items", true)
                && ((String) this.getSetting("Mode", "Grim Semi")).equals("Grim Full");
    }

    private static boolean fullActive() {
        return instance != null && instance.isFull();
    }

    public static boolean fullSpeed() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return fullActive()
                && localPlayer != null
                && localPlayer.isUsingItem()
                && !localPlayer.isPassenger()
                && instance.full.fullSpeed();
    }

    public static boolean blocksUse() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return fullActive() && localPlayer != null && instance.full.blocksUse(localPlayer);
    }

    public static void afterUse(InteractionHand interactionHand) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (fullActive() && localPlayer != null) {
            instance.full.afterUse(localPlayer, interactionHand);
        }
    }

    public static void beforeMovement() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (fullActive() && localPlayer != null) {
            instance.full.beforeMovement(localPlayer);
        }
    }

    public static boolean holdsHit() {
        return fullActive() && instance.full.hasHits();
    }

    public static boolean onServerPacket(Packet packet, ClientPacketListener clientPacketListener) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (!fullActive() || localPlayer == null) {
            return false;
        } else if (packet
                instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
            return clientboundSetEntityMotionPacket.id() == localPlayer.getId()
                    && instance.full.delayHit(
                            () -> clientboundSetEntityMotionPacket.handle(clientPacketListener));
        } else if (!(packet
                instanceof ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket)) {
            if (packet instanceof ClientboundPlayerPositionPacket) {
                instance.full.abort();
            } else if (packet
                    instanceof ClientboundSetEntityDataPacket clientboundSetEntityDataPacket) {
                instance.full.onFlags(clientboundSetEntityDataPacket);
            } else if (packet
                    instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
                instance.full.onEntityEvent(clientboundEntityEventPacket);
            }

            return false;
        } else {
            return clientboundAddEntityMotionPacket.id() == localPlayer.getId()
                    && instance.full.delayHit(
                            () -> clientboundAddEntityMotionPacket.handle(clientPacketListener));
        }
    }

    public static void onExplosionKnockback(Optional optional, Consumer consumer) {
        if (!optional.isPresent()
                || !fullActive()
                || !instance.full.delayHit(
                        () -> {
                            optional.ifPresent(consumer);
                            AutoJumpReset.onKnockback();
                        })) {
            optional.ifPresent(consumer);
        }
    }

    private boolean isFullTick(LocalPlayer localPlayer) {
        int i = localPlayer.getTicksUsingItem();
        if (!this.consuming || this.sessionPlayer != localPlayer || i < this.lastUseTime) {
            this.consuming = true;
            this.sessionPlayer = localPlayer;
            this.fullSpeed = false;
            this.lastTick = localPlayer.tickCount;
        } else if (localPlayer.tickCount != this.lastTick) {
            this.lastTick = localPlayer.tickCount;
            this.fullSpeed = !this.fullSpeed;
        }

        this.lastUseTime = i;
        return this.fullSpeed;
    }

    private static boolean isConsuming(LocalPlayer localPlayer) {
        if (localPlayer != null && localPlayer.isUsingItem() && !localPlayer.isPassenger()) {
            ItemUseAnimation itemUseAnimation = localPlayer.getUseItem().getUseAnimation();
            return itemUseAnimation == ItemUseAnimation.EAT
                    || itemUseAnimation == ItemUseAnimation.DRINK;
        } else {
            return false;
        }
    }

    private void reset() {
        this.consuming = false;
        this.fullSpeed = false;
        this.sessionPlayer = null;
        this.lastTick = Integer.MIN_VALUE;
        this.lastUseTime = 0;
    }
}
