package dev.clarity.modules.movement;

import net.minecraft.world.entity.Relative;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.compat.Nums;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.combat.AntiKnockback;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class PullBack {
    protected static final double NUDGE = 0.001;
    protected static final Input NO_KEYS =
            new Input(false, false, false, false, false, false, false);
    private static final int PATIENCE = 40;
    private static final int SILENT = 20;
    private static final int RESYNC = 100;
    private static final double STILL = 2.0E-4;
    private static final double SMALL = 0.003;
    private static final double SNAP = 16.0;
    private static volatile PullBack current;
    protected Vec3 pos = Vec3.ZERO;
    protected Vec3 vel = Vec3.ZERO;
    protected boolean floor;
    protected int stage;
    protected int span = 1;
    private final Deque<Packet> held = new ArrayDeque<>();
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private volatile boolean active;
    private volatile boolean catching;
    private volatile boolean lost;
    private boolean settle;
    private int resync;
    private int waited;
    private Input sentKeys = NO_KEYS;
    private Input gameKeys = NO_KEYS;
    private boolean sprinting;
    private boolean gameSprinting;
    private float yaw;
    private float pitch;
    private float sentYaw;
    private float sentPitch;

    protected PullBack() {
        PerPacketEvents.register(this::onReceive);
        PerPacketSendEvents.register(this::onSend);
        PerMovementEvents.register(this::onInput);
    }

    public static boolean busy() {
        return current != null;
    }

    protected abstract boolean wants(Minecraft minecraft, LocalPlayer localPlayer);

    protected abstract void step(Minecraft minecraft, LocalPlayer localPlayer);

    protected abstract void unanswered();

    protected boolean catches(Packet packet) {
        return false;
    }

    protected void reset() {}

    protected final boolean isCatching() {
        return this.catching;
    }

    private void onInput(MoveFix.EventMovementInput eventMovementInput) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (!this.active && this.resync > 0 && localPlayer != null) {
            this.resync--;
            localPlayer.setSprinting(localPlayer.isSprinting());
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (!eventPacketReceive.isCancelled()) {
            Packet packet = eventPacketReceive.getPacket();
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            boolean bl =
                    packet instanceof ClientboundPingPacket
                            || packet instanceof ClientboundPlayerPositionPacket
                            || packet
                                            instanceof
                                            ClientboundSetEntityMotionPacket
                                                            clientboundSetEntityMotionPacket
                                    && localPlayer != null
                                    && clientboundSetEntityMotionPacket.id() == localPlayer.getId()
                            || packet
                                            instanceof
                                            ClientboundAddEntityMotionPacket
                                                            clientboundAddEntityMotionPacket
                                    && localPlayer != null
                                    && clientboundAddEntityMotionPacket.id() == localPlayer.getId();
            if (!this.active && !this.catching) {
                if (!bl || current != null || !this.catches(packet)) {
                    return;
                }

                this.catching = true;
            }

            if (packet instanceof ClientboundRespawnPacket
                    || packet instanceof ClientboundStartConfigurationPacket
                    || packet instanceof ClientboundDisconnectPacket) {
                this.lost = true;
            } else if (bl) {
                synchronized (this.held) {
                    if (this.active || this.catching) {
                        this.held.add(packet);
                        eventPacketReceive.cancel();
                    }
                }
            }
        }
    }

    private void onSend(EventPacketSend eventPacketSend) {
        if (!DirectSend.isDirect()) {
            Packet packet = eventPacketSend.getPacket();
            if (packet instanceof ServerboundClientTickEndPacket) {
                DirectSend.begin();

                try {
                    this.tick();
                } catch (RuntimeException runtimeException) {
                    this.stop();
                } finally {
                    DirectSend.flush();
                }
            } else if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                if (!this.active) {
                    this.settle(Minecraft.getInstance().player);
                }

                this.yaw = serverboundMovePlayerPacket.getYRot(this.yaw);
                this.pitch = serverboundMovePlayerPacket.getXRot(this.pitch);
                if (this.active) {
                    eventPacketSend.cancel();
                } else {
                    this.sentYaw = this.yaw;
                    this.sentPitch = this.pitch;
                }
            } else if (packet
                    instanceof ServerboundPlayerInputPacket serverboundPlayerInputPacket) {
                this.gameKeys = serverboundPlayerInputPacket.input();
                if (this.active) {
                    eventPacketSend.cancel();
                } else {
                    this.sentKeys = this.gameKeys;
                }
            } else if (packet
                    instanceof ServerboundPlayerCommandPacket serverboundPlayerCommandPacket) {
                switch (serverboundPlayerCommandPacket.getAction()) {
                    case START_SPRINTING:
                        this.gameSprinting = true;
                        break;
                    case STOP_SPRINTING:
                        this.gameSprinting = false;
                        break;
                    default:
                        return;
                }

                if (!this.active && (!this.settle || this.gameSprinting != this.sprinting)) {
                    this.sprinting = this.gameSprinting;
                } else {
                    eventPacketSend.cancel();
                }
            } else if (this.active
                    && (packet instanceof ServerboundAttackPacket
                            || packet instanceof ServerboundInteractPacket)) {
                eventPacketSend.cancel();
            }
        }
    }

    private void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null || minecraft.level == null || this.lost) {
            this.drop();
        } else if (!this.active) {
            this.settle(localPlayer);
            if (current == null && this.wants(minecraft, localPlayer) && AntiKnockback.yields()) {
                this.begin(localPlayer);
            }
        } else if (localPlayer.isAlive() && !localPlayer.isPassenger() && !this.foreign()) {
            this.step(minecraft, localPlayer);
            if (this.active) {
                this.hold(localPlayer);
            }
        } else {
            this.stop();
        }
    }

    private void begin(LocalPlayer localPlayer) {
        current = this;
        this.pos = localPlayer.position();
        this.vel = localPlayer.getDeltaMovement();
        this.floor = localPlayer.onGround();
        this.stage = 0;
        this.waited = 0;
        this.trail.clear();
        this.active = true;
        this.catching = false;
        this.hold(localPlayer);
    }

    protected final void release() {
        synchronized (this.held) {
            this.catching = false;
            if (!this.active) {
                this.requeue();
            }
        }
    }

    protected final void stop() {
        if (this.active) {
            DirectSend.flush();
            synchronized (this.held) {
                this.active = false;
                this.catching = false;
                this.requeue();
            }

            current = null;
            this.reset();
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                this.settle = true;
                this.resync = 100;
                localPlayer.setPos(this.pos);
                localPlayer.setDeltaMovement(this.vel);
                localPlayer.setOnGround(this.floor);
                localPlayer.input.keyPresses = this.sentKeys;
            }
        }
    }

    private void requeue() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (clientPacketListener != null) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                minecraft.packetProcessor().scheduleIfPossible(clientPacketListener, packet);
            }
        }

        this.held.clear();
    }

    private void drop() {
        this.lost = false;
        synchronized (this.held) {
            this.active = false;
            this.catching = false;
            this.held.clear();
        }

        if (current == this) {
            current = null;
        }

        this.reset();
    }

    protected final void quiet(LocalPlayer localPlayer) {
        this.press(NO_KEYS);
        this.sprint(localPlayer, false);
    }

    protected final void ask(LocalPlayer localPlayer) {
        this.waited = 0;
        DirectSend.send(new ServerboundPlayerCommandPacket(localPlayer, Action.START_FALL_FLYING));
    }

    protected final void dash(Vec3 vec3, boolean bl) {
        DirectSend.send(new Pos(vec3, bl, false));
    }

    protected final boolean late() {
        boolean bl = this.teleported();
        if (++this.waited <= (bl ? 20 : 40)) {
            return false;
        }

        this.stop();
        if (!bl) {
            this.unanswered();
        }

        return true;
    }

    protected final boolean teleported() {
        synchronized (this.held) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                if (packet instanceof ClientboundPlayerPositionPacket) {
                    return true;
                }
            }

            return false;
        }
    }

    protected final boolean arrived() {
        synchronized (this.held) {
            boolean bl = false;

            for (Packet packet : (Iterable<Packet>) this.held) {
                if (!(packet instanceof ClientboundPlayerPositionPacket)) {
                    if (bl
                            && (packet instanceof ClientboundSetEntityMotionPacket
                                    || packet instanceof ClientboundAddEntityMotionPacket)) {
                        return true;
                    }
                } else {
                    bl = true;
                }
            }

            return false;
        }
    }

    protected final Vec3 answer(boolean bl) {
        Vec3 vec3 = null;

        while (true) {
            Packet packet;
            synchronized (this.held) {
                packet = (Packet) this.held.peek();
                if (packet == null
                        || packet instanceof ClientboundPlayerPositionPacket
                        || !bl
                                && (packet instanceof ClientboundSetEntityMotionPacket
                                        || packet instanceof ClientboundAddEntityMotionPacket)) {
                    return vec3;
                }

                this.held.poll();
            }

            if (packet instanceof ClientboundPingPacket clientboundPingPacket) {
                DirectSend.send(new ServerboundPongPacket(clientboundPingPacket.getId()));
            } else if (packet
                    instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
                vec3 = clientboundSetEntityMotionPacket.movement();
            } else if (packet
                    instanceof ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket) {
                vec3 =
                        (vec3 == null ? this.vel : vec3)
                                .add(clientboundAddEntityMotionPacket.impulse());
            }
        }
    }

    protected final void accept() {
        ClientboundPlayerPositionPacket clientboundPlayerPositionPacket;
        synchronized (this.held) {
            if (!(this.held.peek() instanceof ClientboundPlayerPositionPacket)) {
                return;
            }

            clientboundPlayerPositionPacket = (ClientboundPlayerPositionPacket) this.held.poll();
        }

        this.pos = clientboundPlayerPositionPacket.change().position();
        this.turned();
        DirectSend.send(
                new ServerboundAcceptTeleportationPacket(
                        clientboundPlayerPositionPacket.id(),
                        this.pos.x,
                        this.pos.y,
                        this.pos.z,
                        this.sentYaw,
                        this.sentPitch));
    }

    protected final Vec3 finish() {
        Vec3 vec3 = this.answer(true);
        this.accept();
        Vec3 vec31 = this.answer(true);
        return vec31 != null ? vec31 : (vec3 != null ? vec3 : this.vel);
    }

    protected final void travel(LocalPlayer localPlayer, Vec3 vec3) {
        boolean bl = vec3.x * vec3.x + vec3.z * vec3.z < 9.0E-6;
        Vec3 vec31 =
                new Vec3(
                        bl ? 0.0 : vec3.x,
                        Math.abs(vec3.y) < 0.003 ? 0.0 : vec3.y,
                        bl ? 0.0 : vec3.z);
        Vec3 vec32 = this.collide(localPlayer, vec31);
        this.floor = vec31.y < 0.0 && vec32.y != vec31.y;
        this.send(
                vec32,
                this.floor,
                Math.abs(vec32.x - vec31.x) > 1.0E-5 || Math.abs(vec32.z - vec31.z) > 1.0E-5);
        this.vel =
                after(
                        new Vec3(
                                vec32.x == vec31.x ? vec31.x : 0.0,
                                vec32.y == vec31.y ? vec31.y : 0.0,
                                vec32.z == vec31.z ? vec31.z : 0.0));
    }

    protected static Vec3 after(Vec3 vec3) {
        return new Vec3(vec3.x * 0.91F, (vec3.y - 0.08) * 0.98F, vec3.z * 0.91F);
    }

    protected final void send(Vec3 vec3, boolean bl, boolean bl1) {
        boolean bl2 = this.turned();
        this.pos = this.pos.add(vec3);
        if (vec3.lengthSqr() <= 4.0E-8) {
            if (bl2) {
                DirectSend.send(new Rot(this.sentYaw, this.sentPitch, bl, bl1));
            } else {
                DirectSend.send(new StatusOnly(bl, bl1));
            }
        } else if (bl2) {
            DirectSend.send(new PosRot(this.pos, this.sentYaw, this.sentPitch, bl, bl1));
        } else {
            DirectSend.send(new Pos(this.pos, bl, bl1));
        }
    }

    protected final Vec3 collide(LocalPlayer localPlayer, Vec3 vec3) {
        return Entity.collideBoundingBox(
                localPlayer, vec3, body(localPlayer, this.pos), localPlayer.level(), List.of());
    }

    protected static AABB body(LocalPlayer localPlayer, Vec3 vec3) {
        return localPlayer.getDimensions(Pose.STANDING).makeBoundingBox(vec3);
    }

    protected static double gap(LocalPlayer localPlayer, Vec3 vec3, double d) {
        return -Entity.collideBoundingBox(
                        localPlayer,
                        new Vec3(0.0, -d, 0.0),
                        body(localPlayer, vec3),
                        localPlayer.level(),
                        List.of())
                .y;
    }

    protected static boolean free(Minecraft minecraft, LocalPlayer localPlayer) {
        return !minecraft.isLocalServer()
                && localPlayer.isAlive()
                && !localPlayer.isPassenger()
                && !localPlayer.isInWater()
                && !localPlayer.isInLava()
                && !localPlayer.onClimbable()
                && !localPlayer.isFallFlying()
                && !localPlayer.getAbilities().flying
                && !localPlayer.isSpectator()
                && !localPlayer.hasEffect(MobEffects.LEVITATION)
                && !localPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    private boolean turned() {
        float f = Nums.clamp(this.pitch, -90.0F, 90.0F);
        if (this.yaw == this.sentYaw && f == this.sentPitch) {
            return false;
        }

        this.sentYaw = this.yaw;
        this.sentPitch = f;
        return true;
    }

    protected final void press(Input input) {
        if (!input.equals(this.sentKeys)) {
            this.sentKeys = input;
            DirectSend.send(new ServerboundPlayerInputPacket(input));
        }
    }

    private void sprint(LocalPlayer localPlayer, boolean bl) {
        if (bl != this.sprinting) {
            this.sprinting = bl;
            DirectSend.send(
                    new ServerboundPlayerCommandPacket(
                            localPlayer, bl ? Action.START_SPRINTING : Action.STOP_SPRINTING));
        }
    }

    private void settle(LocalPlayer localPlayer) {
        if (this.settle && localPlayer != null) {
            this.settle = false;
            this.press(this.gameKeys);
            this.sprint(localPlayer, this.gameSprinting);
        }
    }

    private boolean foreign() {
        double d = 4.0 + 2.0 * this.vel.length();
        synchronized (this.held) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                if (packet
                        instanceof
                        ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
                    return !clientboundPlayerPositionPacket.relatives().stream()
                                    .allMatch(
                                            relative ->
                                                    relative.name().equals("X_ROT")
                                                            || relative.name().equals("Y_ROT"))
                            || clientboundPlayerPositionPacket
                                            .change()
                                            .position()
                                            .distanceToSqr(this.pos)
                                    > d * d;
                }
            }

            return false;
        }
    }

    private void hold(LocalPlayer localPlayer) {
        if (!this.trail.isEmpty()
                && ((Vec3) this.trail.getFirst()).distanceToSqr(this.pos) > 256.0) {
            this.trail.clear();
        }

        this.trail.addFirst(this.pos);

        while (this.trail.size() > this.span) {
            this.trail.removeLast();
        }

        Vec3 vec3 = Vec3.ZERO;

        for (Vec3 vec31 : (Iterable<Vec3>) this.trail) {
            vec3 = vec3.add(vec31);
        }

        localPlayer.setPos(vec3.scale(1.0 / this.trail.size()));
        localPlayer.setDeltaMovement(Vec3.ZERO);
        localPlayer.fallDistance = 0.0;
    }
}
