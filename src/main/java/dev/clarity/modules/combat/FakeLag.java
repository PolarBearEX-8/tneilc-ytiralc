package dev.clarity.modules.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.concurrent.ThreadLocalRandom;
import dev.clarity.PerPacketEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ClarityConfig;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.FakeSurroundings;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;

public class FakeLag extends ModuleBase {
    private static final int MAX_PING = 900;
    private static final int HOP_TICKS = 15;
    private static volatile FakeLag instance;
    private static final Object LOCK = new Object();
    private static final ArrayDeque<FakeLag.Held> QUEUE = new ArrayDeque<>();
    private static volatile Connection line;
    private static boolean holding;
    private static boolean draining;
    private static volatile double seenX;
    private static volatile double seenY;
    private static volatile double seenZ;
    private static volatile boolean seen;
    private long since;
    private long resume;
    private int span;
    private int base = -1;
    private int airTicks = 16;
    private double ghostX;
    private double ghostY;
    private double ghostZ;
    private float ghostA;
    private long ghostNs;

    public FakeLag() {
        super("Fake Lag", "Combat");
        instance = this;
        PerPacketEvents.register(this::onReceive);
        WorldRenderEvent.register(this::onRender);
    }

    @Override
    public void onEnable() {
        this.resume = 0L;
        this.span = 0;
        this.base = -1;
        this.airTicks = 16;
    }

    @Override
    public void onDisable() {
        release();
    }

    public static boolean hold(
            Connection connection, Packet packet, ChannelFutureListener channelFutureListener) {
        FakeLag fakeLag = instance;
        if (fakeLag != null && connection == line) {
            boolean bl = false;
            synchronized (LOCK) {
                if (!holding && !draining) {
                    track(packet);
                    return false;
                }

                QUEUE.add(new FakeLag.Held(packet, channelFutureListener));
                if (holding && fakeLag.releases(packet)) {
                    holding = false;
                    draining = true;
                    bl = true;
                }
            }

            if (bl) {
                fakeLag.rest();
                drain(connection);
            }

            return true;
        } else {
            return false;
        }
    }

    private static void track(Packet packet) {
        if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket
                && serverboundMovePlayerPacket.hasPosition()) {
            seenX = serverboundMovePlayerPacket.getX(0.0);
            seenY = serverboundMovePlayerPacket.getY(0.0);
            seenZ = serverboundMovePlayerPacket.getZ(0.0);
            seen = true;
        }
    }

    private boolean releases(Packet packet) {
        if (packet instanceof ServerboundAttackPacket) {
            return this.flushes("I Hit");
        } else {
            return !(packet instanceof ServerboundUseItemOnPacket)
                            && !(packet instanceof ServerboundUseItemPacket)
                            && !(packet instanceof ServerboundContainerClickPacket)
                            && !(packet instanceof ServerboundPlayerActionPacket)
                    ? false
                    : this.flushes("I Use Items");
        }
    }

    private static void drain(Connection connection) {
        Channel channel = AccessorCompat.channel(connection);
        if (channel != null && channel.isOpen()) {
            channel.eventLoop()
                    .execute(
                            () -> {
                                synchronized (LOCK) {
                                    FakeLag.Held held;
                                    while ((held = (FakeLag.Held) QUEUE.poll()) != null) {
                                        track(held.packet);

                                        try {
                                            AccessorCompat.doSendPacket(
                                                    connection,
                                                    held.packet,
                                                    held.listener,
                                                    QUEUE.isEmpty());
                                        } catch (Throwable throwable) {
                                        }
                                    }

                                    draining = false;
                                }
                            });
        } else {
            synchronized (LOCK) {
                QUEUE.clear();
                draining = false;
                holding = false;
            }
        }
    }

    private static void release() {
        Connection connection = line;
        synchronized (LOCK) {
            holding = false;
            if (QUEUE.isEmpty() || draining) {
                return;
            }

            draining = true;
        }

        if (connection != null) {
            drain(connection);
        } else {
            synchronized (LOCK) {
                QUEUE.clear();
                draining = false;
            }
        }
    }

    private void rest() {
        this.resume = System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(50, 101);
    }

    private void hurt() {
        release();
        this.resume = System.currentTimeMillis() + 300L;
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                Packet packet = eventPacketReceive.getPacket();
                if (packet instanceof ClientboundPlayerPositionPacket
                        || packet instanceof ClientboundRespawnPacket) {
                    this.hurt();
                } else if (this.flushes("I Get Hit")) {
                    if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket
                                    && clientboundDamageEventPacket.entityId()
                                            == localPlayer.getId()
                            || packet
                                            instanceof
                                            ClientboundSetEntityMotionPacket
                                                            clientboundSetEntityMotionPacket
                                    && clientboundSetEntityMotionPacket.id()
                                            == localPlayer.getId()) {
                        this.hurt();
                    }
                }
            }
        }
    }

    private boolean flushes(String string) {
        Object object = ClarityConfig.getSetting("Fake Lag", "Flush When");
        return object == null || String.valueOf(object).contains(string);
    }

    private boolean allowed(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!localPlayer.isAlive()
                || localPlayer.isSpectator()
                || minecraft.gui.screen() instanceof AbstractContainerScreen) {
            return false;
        } else if (!localPlayer.isPassenger() && !FakeSurroundings.frozen()) {
            return !this.getSetting("Restrict", false)
                            || ("Only In Air".equals(this.getSetting("Restrict Mode", "Only On Ground"))
                                    ? !localPlayer.onGround()
                                    : this.airTicks <= 15)
                    ? !(Math.hypot(
                                            localPlayer.getX() - localPlayer.xo,
                                            localPlayer.getZ() - localPlayer.zo)
                                    < 0.03)
                            || !(Math.abs(localPlayer.getY() - localPlayer.yo) < 0.03)
                    : false;
        } else {
            return false;
        }
    }

    private int ping(ClientPacketListener clientPacketListener, LocalPlayer localPlayer) {
        PlayerInfo playerInfo = clientPacketListener.getPlayerInfo(localPlayer.getUUID());
        return playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
    }

    private int roll(ClientPacketListener clientPacketListener, LocalPlayer localPlayer) {
        float f = (Float) this.getSetting("Delay_lo", 250.0F);
        float g = Math.max(f, (Float) this.getSetting("Delay_hi", 400.0F));
        float h = f + ThreadLocalRandom.current().nextFloat() * (g - f);
        if (this.base < 0) {
            this.base = this.ping(clientPacketListener, localPlayer);
        }

        return (int) Math.max(0.0F, Math.min(h, 900 - this.base));
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        LocalPlayer localPlayer = minecraft.player;
        Connection connection =
                clientPacketListener == null ? null : clientPacketListener.getConnection();
        if (connection != line) {
            synchronized (LOCK) {
                QUEUE.clear();
                holding = false;
                draining = false;
            }

            line = connection;
            seen = false;
            this.base = -1;
            this.resume = System.currentTimeMillis() + 2000L;
        }

        if (connection != null && localPlayer != null && minecraft.level != null) {
            this.airTicks = localPlayer.onGround() ? 0 : Math.min(this.airTicks + 1, 16);
            long l = System.currentTimeMillis();
            boolean bl1 = this.allowed(minecraft, localPlayer);
            boolean bl;
            synchronized (LOCK) {
                bl = holding;
            }

            if (bl) {
                if (!bl1 || l - this.since >= this.span) {
                    release();
                    this.rest();
                }
            } else if (bl1 && l >= this.resume) {
                this.span = this.roll(clientPacketListener, localPlayer);
                if (this.span >= 50) {
                    synchronized (LOCK) {
                        if (draining) {
                            return;
                        }

                        holding = true;
                    }

                    this.since = l;
                }
            }
        }
    }

    private void onRender(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        long l = System.nanoTime();
        float g = Math.min(0.1F, (float) (l - this.ghostNs) / 1.0E9F);
        this.ghostNs = l;
        boolean bl;
        synchronized (LOCK) {
            bl = holding && !QUEUE.isEmpty();
        }

        if (this.isEnabled()
                && localPlayer != null
                && seen
                && !FakeSurroundings.frozen()
                && (Boolean) this.getSetting("Show Ghost", true)
                && !minecraft.options.getCameraType().isFirstPerson()) {
            double d =
                    Math.sqrt(
                            (seenX - localPlayer.getX()) * (seenX - localPlayer.getX())
                                    + (seenY - localPlayer.getY()) * (seenY - localPlayer.getY())
                                    + (seenZ - localPlayer.getZ()) * (seenZ - localPlayer.getZ()));
            bl &= d > 0.7 && d < 24.0;
            if (bl) {
                this.ghostX = seenX;
                this.ghostY = seenY;
                this.ghostZ = seenZ;
            }

            this.ghostA =
                    this.ghostA
                            + ((bl ? 1.0F : 0.0F) - this.ghostA)
                                    * (1.0F - (float) Math.exp(-g * (bl ? 14.0F : 22.0F)));
            if (this.ghostA <= 0.03F) {
                this.ghostA = 0.0F;
            } else {
                int i = ThemeColors.getAccentRgb() & 16777215;
                GlowBoxes.begin();
                GlowBoxes.body(
                        localPlayer,
                        this.ghostX - Mth.lerp(f, localPlayer.xo, localPlayer.getX()),
                        this.ghostY - Mth.lerp(f, localPlayer.yo, localPlayer.getY()),
                        this.ghostZ - Mth.lerp(f, localPlayer.zo, localPlayer.getZ()),
                        f,
                        i,
                        this.ghostA,
                        true);
                GlowBoxes.draw(new GlowBoxes.Style(8.0F, 0.8F, 0.1F, true));
            }
        } else {
            this.ghostA = 0.0F;
        }
    }

    private record Held(Packet<?> packet, ChannelFutureListener listener) {}

    public interface Line {
        Channel cl$channel();

        void cl$write(Packet packet, ChannelFutureListener channelFutureListener, boolean bl);
    }
}
