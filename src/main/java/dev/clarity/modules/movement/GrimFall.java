package dev.clarity.modules.movement;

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
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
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
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class GrimFall {
    private static final double LIFT = 5.0E-4;
    private static final double INWARD = 0.001;
    private static final double DRIFT = 0.03;
    private static final int PATIENCE = 40;
    private static final int RESYNC = 100;
    private static final int GIVE_UP = 3;
    private static final Input NO_KEYS = new Input(false, false, false, false, false, false, false);
    private final NoFall module;
    private final Deque<Packet> held = new ArrayDeque<>();
    private volatile boolean active;
    private volatile boolean lost;
    private boolean settle;
    private int resync;
    private int stage;
    private int waited;
    private int unanswered;
    private Vec3 pos = Vec3.ZERO;
    private Vec3 vel = Vec3.ZERO;
    private Vec3 floor = Vec3.ZERO;
    private Input sentKeys = NO_KEYS;
    private Input gameKeys = NO_KEYS;
    private boolean sprinting;
    private boolean gameSprinting;
    private float yaw;
    private float pitch;
    private float sentYaw;
    private float sentPitch;

    GrimFall(NoFall noFall) {
        this.module = noFall;
        PerPacketEvents.register(this::onReceive);
        PerPacketSendEvents.register(this::onSend);
        PerMovementEvents.register(this::onInput);
    }

    private boolean wanted() {
        return this.module.isEnabled()
                && this.module.isGrim()
                && (!Fly.isActive() || !Fly.isGrim())
                && !PullBack.busy();
    }

    private void onInput(MoveFix.EventMovementInput eventMovementInput) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (!this.active && this.resync > 0 && localPlayer != null) {
            this.resync--;
            localPlayer.setSprinting(localPlayer.isSprinting());
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (this.active && !eventPacketReceive.isCancelled()) {
            Packet packet = eventPacketReceive.getPacket();
            if (!(packet instanceof ClientboundRespawnPacket)
                    && !(packet instanceof ClientboundStartConfigurationPacket)
                    && !(packet instanceof ClientboundDisconnectPacket)) {
                LocalPlayer localPlayer = Minecraft.getInstance().player;
                boolean bl =
                        packet instanceof ClientboundPingPacket
                                || packet instanceof ClientboundPlayerPositionPacket
                                || packet
                                                instanceof
                                                ClientboundSetEntityMotionPacket
                                                                clientboundSetEntityMotionPacket
                                        && localPlayer != null
                                        && clientboundSetEntityMotionPacket.id()
                                                == localPlayer.getId()
                                || packet
                                                instanceof
                                                ClientboundAddEntityMotionPacket
                                                                clientboundAddEntityMotionPacket
                                        && localPlayer != null
                                        && clientboundAddEntityMotionPacket.id()
                                                == localPlayer.getId();
                if (bl) {
                    synchronized (this.held) {
                        if (this.active) {
                            this.held.add(packet);
                            eventPacketReceive.cancel();
                        }
                    }
                }
            } else {
                this.lost = true;
            }
        }
    }

    private void onSend(EventPacketSend eventPacketSend) {
        if (!DirectSend.isDirect()) {
            Packet packet = eventPacketSend.getPacket();
            if (packet instanceof ServerboundClientTickEndPacket) {
                try {
                    this.tick();
                } catch (RuntimeException runtimeException) {
                    this.stop();
                    this.module.setEnabled(false);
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
            if (this.wanted() && this.ready(minecraft, localPlayer) && this.landing(localPlayer)) {
                this.begin(localPlayer);
            }
        } else if (localPlayer.isAlive() && !localPlayer.isPassenger()) {
            switch (this.stage++) {
                case 0:
                    this.press(NO_KEYS);
                    this.sprint(localPlayer, false);
                    DirectSend.send(
                            new ServerboundPlayerCommandPacket(
                                    localPlayer, Action.START_FALL_FLYING));
                    DirectSend.send(new Pos(this.floor.add(0.001, 0.0, 0.0), true, false));
                    break;
                case 1:
                    DirectSend.send(new StatusOnly(false, false));
                    break;
                default:
                    this.finish(localPlayer);
            }

            if (this.active) {
                this.hold(localPlayer);
            }
        } else {
            this.stop();
        }
    }

    private boolean ready(Minecraft minecraft, LocalPlayer localPlayer) {
        return !localPlayer.onGround()
                && localPlayer.getDeltaMovement().y < 0.0
                && !minecraft.isLocalServer()
                && localPlayer.isAlive()
                && !localPlayer.isPassenger()
                && !localPlayer.isInWater()
                && !localPlayer.isInLava()
                && !localPlayer.onClimbable()
                && !localPlayer.isFallFlying()
                && !localPlayer.getAbilities().flying
                && !localPlayer.getAbilities().invulnerable
                && !localPlayer.isSpectator()
                && !localPlayer.hasEffect(MobEffects.LEVITATION)
                && !localPlayer.hasEffect(MobEffects.SLOW_FALLING)
                && !localPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    private boolean landing(LocalPlayer localPlayer) {
        this.pos = localPlayer.position();
        Vec3 vec3 = localPlayer.getDeltaMovement();
        Vec3 vec31 = heading(localPlayer).scale(0.03);
        Vec3 vec32 = this.collide(localPlayer, vec3);
        if (vec32.y == vec3.y) {
            vec32 = this.collide(localPlayer, vec3.add(vec31));
        }

        if (vec32.y == vec3.y) {
            return false;
        }

        this.floor = this.pos.add(vec32);
        if (localPlayer
                        .level()
                        .getBlockState(
                                BlockPos.containing(
                                        this.floor.x, this.floor.y - 0.01, this.floor.z))
                        .is(Blocks.SLIME_BLOCK)
                && !localPlayer.isShiftKeyDown()) {
            return false;
        }

        double d =
                localPlayer.fallDistance
                        - vec32.y
                        + 1.0E-6
                        - localPlayer.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        int i = Mth.floor(d * localPlayer.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER));
        return i > 0
                && (!this.module.isOnlyLethal()
                        || i >= localPlayer.getHealth() + localPlayer.getAbsorptionAmount());
    }

    private static Vec3 heading(LocalPlayer localPlayer) {
        Input input = localPlayer.input.keyPresses;
        double d = (input.forward() ? 1.0 : 0.0) - (input.backward() ? 1.0 : 0.0);
        double e = (input.left() ? 1.0 : 0.0) - (input.right() ? 1.0 : 0.0);
        double f = Math.hypot(d, e);
        if (f == 0.0) {
            return Vec3.ZERO;
        }

        float g = Mth.sin(localPlayer.getYRot() * (float) (Math.PI / 180.0));
        float h = Mth.cos(localPlayer.getYRot() * (float) (Math.PI / 180.0));
        return new Vec3((e * h - d * g) / f, 0.0, (d * h + e * g) / f);
    }

    private void begin(LocalPlayer localPlayer) {
        this.vel = localPlayer.getDeltaMovement();
        this.stage = 0;
        this.waited = 0;
        this.active = true;
        this.hold(localPlayer);
    }

    private void finish(LocalPlayer localPlayer) {
        if (this.arrived()) {
            this.unanswered = 0;
            this.drain();
            this.rise(localPlayer);
            this.stop();
        } else if (++this.waited > 40) {
            this.stop();
            if (++this.unanswered >= 3) {
                this.unanswered = 0;
                Notifications.push("NoFall", "This server did not answer. Grim mode only works on Grim", false);
                this.module.setEnabled(false);
            }
        }
    }

    private void rise(LocalPlayer localPlayer) {
        boolean bl = this.vel.x * this.vel.x + this.vel.z * this.vel.z < 9.0E-6;
        Vec3 vec3 = new Vec3(bl ? 0.0 : this.vel.x, 5.0E-4, bl ? 0.0 : this.vel.z);
        Vec3 vec31 = this.collide(localPlayer, vec3);
        boolean bl1 = Math.abs(vec31.x - vec3.x) > 1.0E-5 || Math.abs(vec31.z - vec3.z) > 1.0E-5;
        this.pos = this.pos.add(vec31);
        DirectSend.send(new Pos(this.pos, false, bl1));
        this.vel =
                new Vec3(
                        vec31.x == vec3.x ? vec3.x * 0.91F : 0.0,
                        -0.0784000015258789,
                        vec31.z == vec3.z ? vec3.z * 0.91F : 0.0);
        if (vec31.y > 0.0) {
            localPlayer.fallDistance = 0.0;
        }
    }

    private Vec3 collide(LocalPlayer localPlayer, Vec3 vec3) {
        return Entity.collideBoundingBox(
                localPlayer,
                vec3,
                localPlayer.getDimensions(Pose.STANDING).makeBoundingBox(this.pos),
                localPlayer.level(),
                List.of());
    }

    private void drain() {
        boolean bl = false;

        Packet packet;
        while ((packet = this.next(bl)) != null) {
            if (packet instanceof ClientboundPingPacket clientboundPingPacket) {
                DirectSend.send(new ServerboundPongPacket(clientboundPingPacket.getId()));
            } else if (packet
                    instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
                this.vel = clientboundSetEntityMotionPacket.movement();
            } else if (packet
                    instanceof ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket) {
                this.vel = this.vel.add(clientboundAddEntityMotionPacket.impulse());
            } else if (packet
                    instanceof ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
                this.pos = clientboundPlayerPositionPacket.change().position();
                this.sentYaw = this.yaw;
                this.sentPitch = Nums.clamp(this.pitch, -90.0F, 90.0F);
                DirectSend.send(
                        new ServerboundAcceptTeleportationPacket(
                                clientboundPlayerPositionPacket.id(),
                                this.pos.x,
                                this.pos.y,
                                this.pos.z,
                                this.sentYaw,
                                this.sentPitch));
                bl = true;
            }
        }
    }

    private Packet next(boolean bl) {
        synchronized (this.held) {
            return bl && this.held.peek() instanceof ClientboundPlayerPositionPacket
                    ? null
                    : (Packet) this.held.poll();
        }
    }

    private boolean arrived() {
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

    private void settle(LocalPlayer localPlayer) {
        if (this.settle && localPlayer != null) {
            this.settle = false;
            this.press(this.gameKeys);
            this.sprint(localPlayer, this.gameSprinting);
        }
    }

    private void press(Input input) {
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

    private void hold(LocalPlayer localPlayer) {
        localPlayer.setPos(this.pos);
        localPlayer.setDeltaMovement(Vec3.ZERO);
    }

    private void drop() {
        this.lost = false;
        this.active = false;
        this.settle = false;
        synchronized (this.held) {
            this.held.clear();
        }
    }

    private void stop() {
        if (this.active) {
            List<Packet> list;
            synchronized (this.held) {
                this.active = false;
                list = List.copyOf(this.held);
                this.held.clear();
            }

            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            ClientPacketListener clientPacketListener = minecraft.getConnection();
            if (localPlayer != null && clientPacketListener != null) {
                this.settle = true;
                this.resync = 100;
                localPlayer.setPos(this.pos);
                localPlayer.setDeltaMovement(this.vel);
                localPlayer.setOnGround(false);

                for (Packet packet : (Iterable<Packet>) list) {
                    packet.handle(clientPacketListener);
                }
            }
        }
    }
}
