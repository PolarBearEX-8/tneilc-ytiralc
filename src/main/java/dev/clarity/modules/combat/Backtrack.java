package dev.clarity.modules.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedDeque;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Moves;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Backtrack extends ModuleBase {
    private final Queue<Backtrack.QueuedPacket> delayedPackets = new ConcurrentLinkedDeque<>();
    private final Random rng = new Random();
    private Entity target;
    private Vec3 trackedTargetPosition;
    private static volatile LivingEntity currentTarget = null;
    private VecDeltaCodec trackedTargetPositionCodec;
    private float activeDelayMs;

    public static LivingEntity getCurrentTarget() {
        return currentTarget;
    }

    public Backtrack() {
        super("Backtrack", "Combat");
        PerAttackEvents.register(this::onAttack);
        PerPacketEvents.register(this::onPacketReceive);
        WorldRenderEvent.register(this::onWorldRender);
    }

    @Override
    public void onEnable() {
        this.delayedPackets.clear();
        this.clearTrackedTargetPosition();
    }

    @Override
    public void onDisable() {
        this.flushPackets(false);
        this.clearTrackedTargetPosition();
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            this.target = eventStartAttack.getTarget();
            if (Friends.isProtected(this.target)) {
                this.target = null;
            }

            currentTarget = this.target instanceof LivingEntity livingEntity ? livingEntity : null;
            this.clearTrackedTargetPosition();
        }
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                if (minecraft.isMultiplayerServer()) {
                    Packet packet = eventPacketReceive.getPacket();
                    if (packet != null) {
                        if (!this.hasValidTarget(minecraft)) {
                            this.flushPackets(false);
                            this.clearTrackedTargetPosition();
                        } else if (!(packet instanceof ServerboundChatPacket)
                                && !(packet instanceof ClientboundSystemChatPacket)
                                && !(packet instanceof ServerboundChatCommandPacket)) {
                            if (!(packet instanceof ClientboundPlayerPositionPacket)
                                    && !(packet instanceof ClientboundDisconnectPacket)) {
                                if (packet
                                                instanceof
                                                ClientboundSetHealthPacket
                                                                clientboundSetHealthPacket
                                        && clientboundSetHealthPacket.getHealth() <= 0.0F) {
                                    this.flushPackets(false);
                                    this.clearTrackedTargetPosition();
                                } else {
                                    if (this.activeDelayMs <= 0.0F) {
                                        float g = (Float) this.getSetting("Delay_lo", 150.0F);
                                        float f = (Float) this.getSetting("Delay_hi", 250.0F);
                                        this.activeDelayMs =
                                                f > g ? g + this.rng.nextFloat() * (f - g) : g;
                                    }

                                    float h = this.activeDelayMs;
                                    if (h <= 0.0F) {
                                        this.flushPackets(false);
                                    } else {
                                        this.flushPackets(true);
                                        if (this.isServerPositionCloserThanClient(
                                                packet, minecraft)) {
                                            this.flushPackets(false);
                                            this.clearTrackedTargetPosition();
                                        } else {
                                            this.trackTargetPosition(packet, minecraft);
                                            this.delayedPackets.add(
                                                    new Backtrack.QueuedPacket(
                                                            packet, System.currentTimeMillis()));
                                            eventPacketReceive.cancel();
                                            Backtrack.QueuedPacket queuedPacket =
                                                    (Backtrack.QueuedPacket)
                                                            this.delayedPackets.peek();
                                            if (queuedPacket != null
                                                    && (float)
                                                                    (System.currentTimeMillis()
                                                                            - queuedPacket
                                                                                    .timestamp)
                                                            > h) {
                                                this.flushPackets(false);
                                            }
                                        }
                                    }
                                }
                            } else {
                                this.flushPackets(false);
                                this.clearTrackedTargetPosition();
                            }
                        }
                    }
                }
            }
        }
    }

    private void flushPackets(boolean bl) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (clientPacketListener == null) {
            this.delayedPackets.clear();
            this.clearTrackedTargetPosition();
        } else {
            long l = System.currentTimeMillis();

            while (true) {
                Backtrack.QueuedPacket queuedPacket =
                        (Backtrack.QueuedPacket) this.delayedPackets.peek();
                if (queuedPacket == null
                        || bl && (float) (l - queuedPacket.timestamp) < this.activeDelayMs) {
                    if (!bl) {
                        this.delayedPackets.clear();
                        this.clearTrackedTargetPosition();
                        return;
                    }

                    if (this.delayedPackets.isEmpty()) {
                        this.clearTrackedTargetPosition();
                    }

                    return;
                }

                this.delayedPackets.poll();

                try {
                    Packet packet = queuedPacket.packet;
                    packet.handle(clientPacketListener);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            if ((Boolean) this.getSetting("Render", true)) {
                if (!this.hasValidTarget(Minecraft.getInstance())) {
                    this.clearTrackedTargetPosition();
                } else {
                    AABB aABB = this.getTrackedTargetBox();
                    if (aABB != null) {
                        if ("Shader".equals(this.getSetting("Render Mode", "Shader"))
                                && this.target != null) {
                            double l = Mth.lerp(f, this.target.xo, this.target.getX());
                            double m = Mth.lerp(f, this.target.yo, this.target.getY());
                            double d = Mth.lerp(f, this.target.zo, this.target.getZ());
                            double e = (aABB.minX + aABB.maxX) * 0.5 - l;
                            double g = aABB.minY - m;
                            double h = (aABB.minZ + aABB.maxZ) * 0.5 - d;
                            int k =
                                    ThemeColors.resolveRgb(
                                                    this.getSetting("Shader Color", null), 9075967, false)
                                            & 16777215;
                            GlowBoxes.begin();
                            GlowBoxes.body(this.target, e, g, h, f, k, 1.0F, true);
                            GlowBoxes.draw(
                                    new GlowBoxes.Style(
                                            Math.max(
                                                    2.0F,
                                                    Math.min(
                                                            30.0F,
                                                            (Float)
                                                                    this.getSetting(
                                                                            "Glow Radius", 9.0F))),
                                            Math.max(
                                                    0.0F,
                                                    Math.min(
                                                            3.0F,
                                                            (Float)
                                                                    this.getSetting(
                                                                            "Intensity", 0.8F))),
                                            Math.max(
                                                    0.0F,
                                                    Math.min(
                                                            1.0F,
                                                            (Float)
                                                                    this.getSetting(
                                                                            "Fill Opacity", 0.12F))),
                                            true));
                        } else {
                            boolean bl = (Boolean) this.getSetting("Fill", true);
                            boolean bl1 = (Boolean) this.getSetting("Outline", true);
                            if (bl || bl1) {
                                int i =
                                        bl
                                                ? parseColor(
                                                        (String)
                                                                this.getSetting(
                                                                        "Fill Color", "#3a7fcc"),
                                                        80,
                                                        false)
                                                : 0;
                                int j =
                                        bl1
                                                ? parseColor(
                                                        (String)
                                                                this.getSetting(
                                                                        "Outline Color", "#ffffff"),
                                                        255,
                                                        true)
                                                : 0;
                                ClarityRenderUtils.drawBoxes(
                                        poseStack, List.of(aABB), i, j, bl, bl1);
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean isServerPositionCloserThanClient(Packet packet, Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null && this.target != null) {
            Vec3 vec3 = null;
            if (packet instanceof ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
                if (!this.isTargetMovePacket(clientboundMoveEntityPacket, minecraft)) {
                    return false;
                }

                if (!clientboundMoveEntityPacket.hasPosition()) {
                    return false;
                }

                this.ensureTrackedTargetPosition();
                if (this.trackedTargetPositionCodec == null) {
                    return false;
                }

                vec3 = Moves.decode(this.trackedTargetPositionCodec, clientboundMoveEntityPacket);
            } else if (packet
                    instanceof
                    ClientboundEntityPositionSyncPacket clientboundEntityPositionSyncPacket) {
                if (clientboundEntityPositionSyncPacket.id() != this.target.getId()) {
                    return false;
                }

                vec3 = clientboundEntityPositionSyncPacket.position().endPosition();
            } else if (packet
                    instanceof ClientboundTeleportEntityPacket clientboundTeleportEntityPacket) {
                if (clientboundTeleportEntityPacket.id() != this.target.getId()) {
                    return false;
                }

                Vec3 vec31 =
                        this.trackedTargetPosition != null
                                ? this.trackedTargetPosition
                                : this.target.position();
                Vec3 vec32 = clientboundTeleportEntityPacket.change().position();
                double d =
                        clientboundTeleportEntityPacket.relatives().contains(Relative.X)
                                ? vec31.x + vec32.x
                                : vec32.x;
                double e =
                        clientboundTeleportEntityPacket.relatives().contains(Relative.Y)
                                ? vec31.y + vec32.y
                                : vec32.y;
                double f =
                        clientboundTeleportEntityPacket.relatives().contains(Relative.Z)
                                ? vec31.z + vec32.z
                                : vec32.z;
                vec3 = new Vec3(d, e, f);
            }

            if (vec3 == null) {
                return false;
            }

            Vec3 vec33 = minecraft.player.position();
            double g = vec33.distanceToSqr(this.target.position());
            double h = vec33.distanceToSqr(vec3);
            return h < g;
        } else {
            return false;
        }
    }

    private void trackTargetPosition(Packet packet, Minecraft minecraft) {
        if (this.hasValidTarget(minecraft)) {
            if (minecraft.level != null) {
                if (packet instanceof ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
                    if (this.isTargetMovePacket(clientboundMoveEntityPacket, minecraft)) {
                        this.trackMovePacket(clientboundMoveEntityPacket);
                    }
                } else if (packet
                        instanceof
                        ClientboundEntityPositionSyncPacket clientboundEntityPositionSyncPacket) {
                    if (clientboundEntityPositionSyncPacket.id() == this.target.getId()) {
                        this.setTrackedTargetPosition(
                                clientboundEntityPositionSyncPacket.position().endPosition());
                    }
                } else {
                    if (packet
                            instanceof
                            ClientboundTeleportEntityPacket clientboundTeleportEntityPacket) {
                        if (clientboundTeleportEntityPacket.id() != this.target.getId()) {
                            return;
                        }

                        this.trackTeleportPacket(clientboundTeleportEntityPacket);
                    }
                }
            }
        }
    }

    private void trackMovePacket(ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
        this.ensureTrackedTargetPosition();
        if (this.trackedTargetPositionCodec != null) {
            if (clientboundMoveEntityPacket.hasPosition()) {
                Vec3 vec3 =
                        Moves.decode(this.trackedTargetPositionCodec, clientboundMoveEntityPacket);
                this.trackedTargetPosition = vec3;
                this.trackedTargetPositionCodec.setBase(vec3);
            }
        }
    }

    private void trackTeleportPacket(
            ClientboundTeleportEntityPacket clientboundTeleportEntityPacket) {
        this.ensureTrackedTargetPosition();
        if (this.trackedTargetPosition != null) {
            Vec3 vec3 = clientboundTeleportEntityPacket.change().position();
            double d =
                    clientboundTeleportEntityPacket.relatives().contains(Relative.X)
                            ? this.trackedTargetPosition.x + vec3.x
                            : vec3.x;
            double e =
                    clientboundTeleportEntityPacket.relatives().contains(Relative.Y)
                            ? this.trackedTargetPosition.y + vec3.y
                            : vec3.y;
            double f =
                    clientboundTeleportEntityPacket.relatives().contains(Relative.Z)
                            ? this.trackedTargetPosition.z + vec3.z
                            : vec3.z;
            this.setTrackedTargetPosition(new Vec3(d, e, f));
        }
    }

    private void ensureTrackedTargetPosition() {
        if (this.trackedTargetPosition == null || this.trackedTargetPositionCodec == null) {
            if (this.target != null) {
                this.setTrackedTargetPosition(this.target.getPositionCodec().getBase());
            }
        }
    }

    private void setTrackedTargetPosition(Vec3 vec3) {
        this.trackedTargetPosition = vec3;
        this.trackedTargetPositionCodec = new VecDeltaCodec();
        this.trackedTargetPositionCodec.setBase(vec3);
    }

    private AABB getTrackedTargetBox() {
        if (this.trackedTargetPosition != null && this.target != null) {
            Vec3 vec3 = this.trackedTargetPosition.subtract(this.target.position());
            return this.target.getBoundingBox().move(vec3);
        } else {
            return null;
        }
    }

    private boolean isTargetMovePacket(
            ClientboundMoveEntityPacket clientboundMoveEntityPacket, Minecraft minecraft) {
        if (minecraft.level == null) {
            return false;
        }

        Entity entity = clientboundMoveEntityPacket.getEntity(minecraft.level);
        return entity != null && entity.getId() == this.target.getId();
    }

    private void clearTrackedTargetPosition() {
        this.trackedTargetPosition = null;
        this.trackedTargetPositionCodec = null;
        this.activeDelayMs = 0.0F;
    }

    private boolean hasValidTarget(Minecraft minecraft) {
        if (this.target == null || minecraft.player == null) {
            return false;
        }

        if (!this.target.isAlive()) {
            return false;
        }

        int i = (Integer) this.getSetting("Range", 6);
        return minecraft.player.distanceToSqr(this.target) <= i * i;
    }

    private static int parseColor(String string, int i, boolean bl) {
        int j = ThemeColors.resolveRgb(string, 3833804, bl);
        return (i & 0xFF) << 24 | j & 16777215;
    }

    private static final class QueuedPacket {
        final Packet packet;
        final long timestamp;

        QueuedPacket(Packet packet, long l) {
            this.packet = packet;
            this.timestamp = l;
        }
    }
}
