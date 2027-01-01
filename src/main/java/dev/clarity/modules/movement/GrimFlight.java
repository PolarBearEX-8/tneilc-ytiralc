package dev.clarity.modules.movement;

import net.minecraft.world.entity.Relative;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.compat.Nums;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.utility.NoWeb;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class GrimFlight {
    private static final int REACH = 6;
    private static final int DEPTH = 12;
    private static final int PATIENCE = 40;
    private static final double OVERHANG = 0.29;
    private static final double LEAST_GAIN = 0.15;
    private static final double GAIN = 0.8;
    private static final double LOW_GAIN = 0.44;
    private static final double SLOW_GAIN = 0.25;
    private static final double SAFE_FALL = 0.56;
    private static final double DIVE = 2.5;
    private static final double FLOOR_MARGIN = 0.05;
    private static final int QUICK = 3;
    private static final double COAST_SPEED = 0.4;
    private static final double CRUISE = 0.6;
    private static final double FULL = 9.0;
    private static final double LIMIT = 9.5;
    private static final double STOPPED = 0.05;
    private static final double DRIFT = 0.2;
    private static final double STRAIGHT = 0.8;
    private static final double KEPT = 0.5;
    private static final double DROP = 0.75;
    private static final double WEB_SPEED = 0.32;
    private static final double STRIDE = 16.0;
    private static final double STEP = 0.6;
    private static final double HOVER = 0.1;
    private static final double LEVEL = 5.0E-4;
    private static final int FAR = 40;
    private static final int TRAIL = 14;
    private static final double SNAP = 16.0;
    private static final int SEARCH_PAUSE = 5;
    private static final int DISTRUST = 200;
    private static final double MARGIN = 0.02;
    private static final double AXIS = 0.35;
    private static final double INWARD = 0.001;
    private static final double STILL = 2.0E-4;
    private static final int RESYNC = 100;
    private static final int KICKS = 4;
    private static final double LANDED = 0.5;
    private static final int PAD_CHUNKS = 8;
    private static final int PAD_LIMIT = 256;
    private static final int PAD_PAUSE = 60;
    private static final Input NO_KEYS = new Input(false, false, false, false, false, false, false);
    private final Fly fly;
    private final Deque<Packet> held = new ArrayDeque<>();
    private volatile boolean active;
    private volatile boolean lost;
    private boolean falling;
    private boolean asked;
    private boolean settle;
    private boolean landed;
    private boolean crouched;
    private boolean low;
    private boolean slow;
    private boolean lift;
    private boolean brake;
    private boolean instant;
    private boolean turning;
    private boolean coasting;
    private double fall;
    private boolean floor;
    private boolean near;
    private int age;
    private int level;
    private boolean web;
    private boolean dropped;
    private boolean fresh;
    private boolean pause;
    private int askedAt;
    private int edgeAt;
    private int delay = 3;
    private boolean answered;
    private boolean slipped;
    private int resync;
    private int began;
    private int period = 1;
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private int searched;
    private BlockPos distrusted;
    private int distrustedUntil;
    private final GrimFlight.Spot[] known = new GrimFlight.Spot[9];
    private int stage;
    private int waited;
    private Vec3 pos = Vec3.ZERO;
    private Vec3 vel = Vec3.ZERO;
    private Vec3 launch = Vec3.ZERO;
    private GrimFlight.Spot spot;
    private Input keys = NO_KEYS;
    private Input sentKeys = NO_KEYS;
    private Input gameKeys = NO_KEYS;
    private boolean sprinting;
    private boolean gameSprinting;
    private float yaw;
    private float pitch;
    private float sentYaw;
    private float sentPitch;
    private final List<BlockPos> pads = new ArrayList<>();
    private int scanned;
    private boolean warned;
    private boolean bounce;
    private boolean arc;
    private double base;
    private int kicks;
    private boolean kick;

    GrimFlight(Fly fly) {
        this.fly = fly;
        PerPacketEvents.register(this::onReceive);
        PerPacketSendEvents.register(this::onSend);
        PerMovementEvents.register(this::onInput);
    }

    private boolean wanted() {
        return this.flying() || this.webbed();
    }

    private boolean flying() {
        return this.fly.isEnabled() && Fly.isGrim();
    }

    private boolean webbed() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return NoWeb.isGrim()
                && !PullBack.busy()
                && !this.flying()
                && localPlayer != null
                && moves()
                && NoWeb.inside(localPlayer, this.active ? this.pos : localPlayer.position());
    }

    private boolean web() {
        return !this.flying();
    }

    private boolean bouncing() {
        return !this.web && Fly.isBounce();
    }

    private static boolean rises() {
        MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
        return eventMovementInput != null && eventMovementInput.originalJump;
    }

    private static boolean moves() {
        return direction(read(), 0.0F).lengthSqr() > 0.0;
    }

    private double top() {
        return this.web ? 0.32 : Fly.getDashSpeed();
    }

    private void onInput(MoveFix.EventMovementInput eventMovementInput) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (!this.active && this.resync > 0 && localPlayer != null) {
            this.resync--;
            localPlayer.setSprinting(localPlayer.isSprinting());
        }

        if (!this.active && !eventMovementInput.sneak && this.wanted()) {
            if (localPlayer != null && localPlayer.onGround()) {
                eventMovementInput.jump = true;
            }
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
        Packet packet = eventPacketSend.getPacket();
        if (packet instanceof ServerboundClientTickEndPacket) {
            DirectSend.begin();

            try {
                this.tick();
            } catch (RuntimeException runtimeException) {
                this.stop();
                this.fly.setEnabled(false);
            } finally {
                DirectSend.flush();
            }
        } else {
            if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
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
            if (this.wanted() && this.ready(minecraft, localPlayer)) {
                this.begin(localPlayer);
            }
        } else if (!this.landed
                && (!this.web || this.asked || !this.touching(localPlayer))
                && localPlayer.isAlive()
                && !localPlayer.isPassenger()
                && !this.external()) {
            this.dropped = false;
            this.fresh = false;
            if (!this.asked) {
                if (!this.wanted()) {
                    this.stop();
                    return;
                }

                if (this.pause) {
                    this.pause = false;
                    this.level = 0;
                    this.hold(localPlayer);
                    return;
                }

                this.ask(localPlayer);
            }

            this.age++;
            this.level++;
            if (this.coasting) {
                this.coast(minecraft, localPlayer);
            } else {
                this.cycle(minecraft, localPlayer);
            }

            if (this.dropped && !this.fresh) {
                this.level = 0;
            }

            if (this.active) {
                this.hold(localPlayer);
            }
        } else {
            this.stop();
        }
    }

    private void cycle(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!this.answered && this.arrived()) {
            this.answered = true;
            this.delay = this.age - this.askedAt;
        }

        if (this.stage > 2
                && this.spot != null
                && this.age <= this.edgeAt + this.delay
                && (this.bounce
                        ? !this.springy(
                                localPlayer.level(),
                                this.spot.block,
                                this.spot.signX,
                                this.spot.signZ)
                        : !this.usable(
                                localPlayer.level(),
                                this.spot.block,
                                this.spot.signX,
                                this.spot.signZ))) {
            this.slipped = true;
        }

        if (this.stage < 3 && this.refused()) {
            if (this.stage < 2) {
                DirectSend.send(new StatusOnly(this.floor, false));
            }

            this.distrust();
            this.stage = 4;
        } else {
            switch (this.stage) {
                case 0:
                    this.dash(!this.bounce, false);
                    this.stage = 1;
                    break;
                case 1:
                    this.steer(localPlayer);
                    this.dash(this.low, true);
                    this.stage = 2;
                    break;
                case 2:
                    boolean bl = this.spot.signX != 0 || this.spot.signZ != 0;
                    if (this.bounce || this.instant || bl) {
                        this.crouched = this.instant || bl;
                        this.press(with(this.sentKeys, this.bounce, this.crouched));
                    }

                    this.dash(!this.bounce, false);
                    this.edgeAt = this.age;
                    this.stage = 3;
                    break;
                case 3:
                    this.brake = this.brake & this.wanted();
                    this.instant = this.instant & this.brake;
                    if (!this.instant) {
                        this.press(
                                this.wanted() ? with(this.keys, this.lift, false) : this.gameKeys);
                    }

                    if (!this.brake) {
                        DirectSend.send(new StatusOnly(false, false));
                    }

                    this.stage = 4;
                    if (this.brake) {
                        this.finish(minecraft, localPlayer);
                    }
                    break;
                default:
                    if (this.spot == null && this.waited == 0) {
                        this.steer(localPlayer);
                    }

                    this.finish(minecraft, localPlayer);
            }
        }
    }

    private void finish(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.arrived()) {
            this.complete(minecraft, localPlayer);
        } else if (++this.waited > 40) {
            this.hand();
            if (this.wanted()) {
                Notifications.push(this.web ? "No Web" : "Fly", "This server did not answer. Grim mode only works on Grim", false);
                if (this.web) {
                    NoWeb.INSTANCE.setEnabled(false);
                } else {
                    this.fly.setEnabled(false);
                }
            }
        }
    }

    private void hand() {
        if (this.spot != null) {
            this.floor = this.brake;
        }

        this.stop();
    }

    private void coast(Minecraft minecraft, LocalPlayer localPlayer) {
        boolean bl = this.drain();
        if (!this.wanted()) {
            this.stop();
        } else if (bl) {
            this.launch(localPlayer, true);
        } else {
            this.keys = read();
            this.steer(localPlayer);
            if (this.turning) {
                this.turning = false;
                Vec3 vec3 = direction(this.keys, this.yaw);
                this.vel =
                        new Vec3(
                                this.keep(this.launch.x, vec3.x),
                                this.vel.y,
                                this.keep(this.launch.z, vec3.z));
            }

            this.travel(minecraft, localPlayer, false);
        }
    }

    private double keep(double d, double e) {
        double f = Math.max(0.15, d * Math.signum(e) * 0.5) - 0.04;
        return Math.min(this.top() * Math.abs(e), f) * Math.signum(e);
    }

    private void travel(Minecraft minecraft, LocalPlayer localPlayer, boolean bl) {
        this.floor = this.move(minecraft, localPlayer, bl);
        if (this.floor) {
            this.fall = 0.0;
        }

        if (this.floor && Fly.isDescendDown(minecraft)) {
            this.landed = true;
        } else if (bl && this.instant && this.moving()) {
            this.turning = true;
            this.coasting = true;
        } else if (bl && this.instant) {
            this.launch(localPlayer, true);
        } else {
            this.follow(localPlayer);
        }
    }

    private boolean open(LocalPlayer localPlayer) {
        return localPlayer
                .level()
                .noCollision(
                        localPlayer,
                        localPlayer
                                .getDimensions(Pose.STANDING)
                                .makeBoundingBox(this.pos)
                                .expandTowards(this.vel.x, 0.0, this.vel.z)
                                .inflate(0.1, 0.0, 0.1)
                                .expandTowards(0.0, -0.75, 0.0));
    }

    private boolean touching(LocalPlayer localPlayer) {
        Vec3 vec3 = new Vec3(0.0, -0.01, 0.0);
        return this.collide(localPlayer, vec3).y > vec3.y;
    }

    private void follow(LocalPlayer localPlayer) {
        if (this.bouncing()) {
            this.hop(localPlayer);
        } else {
            double d = this.vel.horizontalDistance();
            Vec3 vec3 = direction(read(), this.yaw);
            double e = this.vel.x * vec3.x + this.vel.z * vec3.z;
            double f = this.fall + Math.max(0.0, -this.vel.y);
            double g = Math.max(0.0, (0.08 - this.vel.y) * 0.98);
            boolean bl = d > 0.4 && e > 0.9 * d && d > 0.6 * Math.min(9.0, this.top());
            boolean bl1 = this.vel.y > 0.05 && !this.moving() && (d < 0.05 || e > 0.7 * d);
            boolean bl2 = Fly.isDescendDown(Minecraft.getInstance());
            this.coasting =
                    (bl1 || !this.floor && (bl2 || bl && Fly.isGliding() && d < 9.5))
                            && f + g < (bl2 ? 2.5 : 0.56);
            if (!this.coasting) {
                this.launch(localPlayer, true);
            }
        }
    }

    private void hop(LocalPlayer localPlayer) {
        boolean bl = Fly.isDescendDown(Minecraft.getInstance());
        boolean bl1 =
                !this.moving()
                        && this.vel.horizontalDistance() > 0.2
                        && this.vel.y < -0.01
                        && this.vel.y > -0.2;
        double d =
                this.fall + Math.max(0.0, -this.vel.y) + Math.max(0.0, (0.08 - this.vel.y) * 0.98);
        if (this.floor) {
            this.base = this.pos.y + 0.5;
        }

        this.kick =
                this.arc
                        && !this.floor
                        && !bl
                        && !rises()
                        && this.vel.y <= 0.0
                        && this.kicks < 4
                        && this.moving()
                        && this.vel.horizontalDistance() < 0.6 * this.top()
                        && this.find(localPlayer, direction(read(), this.yaw)) != null;
        if (this.kick) {
            this.kicks++;
            this.launch(localPlayer, true);
        } else {
            if (bl) {
                this.coasting = !this.floor && d < 2.5;
            } else {
                this.coasting =
                        this.arc
                                && !this.floor
                                && !bl1
                                && d < 2.5
                                && (rises()
                                        ? this.vel.y > 0.0
                                        : this.vel.y > 0.0 || this.pos.y + this.vel.y >= this.base);
            }

            if (!this.coasting || bl) {
                if (bl || this.arc && rises()) {
                    this.base = this.pos.y;
                }

                if (!this.coasting) {
                    this.arc = false;
                    this.launch(localPlayer, true);
                }
            }
        }
    }

    private void distrust() {
        this.bounce = false;
        this.arc = false;
        if (this.spot != null) {
            this.distrusted = this.spot.block;
            this.distrustedUntil = this.age + 200;
        }

        this.spot = null;
    }

    private boolean ready(Minecraft minecraft, LocalPlayer localPlayer) {
        boolean bl = !localPlayer.onGround() && localPlayer.getDeltaMovement().y <= 0.0;
        boolean bl1 = this.falling;
        this.falling = bl;
        return bl
                && (bl1 || this.web())
                && !minecraft.isLocalServer()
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

    private void begin(LocalPlayer localPlayer) {
        this.pos = localPlayer.position();
        this.vel = localPlayer.getDeltaMovement();
        this.keys = this.sentKeys;
        this.active = true;
        this.coasting = false;
        this.web = !this.flying();
        this.fall = this.web ? 0.0 : 0.56;
        this.base = this.pos.y;
        this.arc = false;
        this.kicks = 0;
        this.kick = false;
        this.warned = false;
        this.scanned = this.age;
        this.floor = false;
        this.trail.clear();
        this.period = 1;
        this.began = this.age;
        this.level = 0;
        this.launch(localPlayer, false);
        this.hold(localPlayer);
    }

    private void ask(LocalPlayer localPlayer) {
        this.asked = true;
        this.fresh = true;
        this.answered = false;
        this.askedAt = this.age;
        DirectSend.send(new ServerboundPlayerCommandPacket(localPlayer, Action.START_FALL_FLYING));
    }

    private void launch(LocalPlayer localPlayer, boolean bl) {
        this.launch = this.vel;
        this.waited = 0;
        this.crouched = false;
        this.slipped = false;
        this.coasting = false;
        this.turning = false;
        this.asked = false;
        this.keys = read();
        this.lift =
                !this.web
                        && !Fly.isDescendDown(Minecraft.getInstance())
                        && this.touching(localPlayer);
        double d = this.vel.horizontalDistance();
        Vec3 vec3 = direction(this.keys, this.yaw);
        double e = this.vel.x * vec3.x + this.vel.z * vec3.z;
        this.instant =
                !this.web
                        && Fly.isInstantBrake()
                        && d > 0.2
                        && this.vel.y < -0.01
                        && this.vel.y > -0.2
                        && e < 0.8 * d
                        && this.open(localPlayer);
        this.brake =
                this.instant || d > 0.4 && this.vel.y < 0.05 && this.vel.y > -0.2 && e < 0.7 * d;
        Vec3 vec31 = this.vel.add(vec3.x * 0.03, -0.05, vec3.z * 0.03);
        Vec3 vec32 = this.collide(localPlayer, vec31);
        this.near = vec32.y != vec31.y;
        this.launch =
                new Vec3(
                        vec32.x == vec31.x ? this.vel.x : 0.0,
                        this.vel.y,
                        vec32.z == vec31.z ? this.vel.z : 0.0);
        this.spot = this.find(localPlayer, vec3);
        this.bounce = false;
        if (this.bouncing()
                && !this.brake
                && !this.kick
                && !Fly.isDescendDown(Minecraft.getInstance())) {
            GrimFlight.Spot spotx = this.pad(localPlayer.level(), vec3);
            this.bounce = spotx != null;
            if (this.bounce) {
                this.spot = spotx;
                this.kicks = 0;
            }
        }

        this.kick = false;
        this.lift = this.lift & !this.bounce;
        this.low = this.bounce || !this.floor && this.fall + Math.max(0.0, -this.vel.y) > 0.56;
        this.slow =
                this.spot != null
                        && (this.bridged(localPlayer) || this.low && this.spot.pos.y > this.pos.y);
        this.low = this.low | this.slow;
        this.stage = this.spot == null ? 4 : (this.low ? 0 : 1);
        this.pause = this.dropped && this.sinking();
        if (bl && this.spot != null && !this.pause) {
            this.ask(localPlayer);
        }
    }

    private boolean bridged(LocalPlayer localPlayer) {
        return this.spot.signX != 0
                        && this.held(
                                localPlayer,
                                beyond(this.spot.pos.x - this.pos.x, this.spot.signX),
                                0.0)
                || this.spot.signZ != 0
                        && this.held(
                                localPlayer,
                                0.0,
                                beyond(this.spot.pos.z - this.pos.z, this.spot.signZ));
    }

    private static double beyond(double d, int i) {
        return Math.clamp(d * i, 0.0, 16.0) * i + i * 0.05;
    }

    private boolean held(LocalPlayer localPlayer, double d, double e) {
        AABB aABB =
                localPlayer
                        .getDimensions(Pose.STANDING)
                        .makeBoundingBox(this.spot.pos.add(d, 0.0, e));
        return !localPlayer
                .level()
                .noCollision(
                        localPlayer,
                        new AABB(
                                aABB.minX - 0.02,
                                aABB.minY - 0.6,
                                aABB.minZ - 0.02,
                                aABB.maxX + 0.02,
                                aABB.minY - 1.0E-7,
                                aABB.maxZ + 0.02));
    }

    private void dash(boolean bl, boolean bl1) {
        Vec3 vec3 =
                bl1
                        ? this.spot.pos.add(
                                this.spot.signX == 0 && this.spot.signZ == 0
                                        ? 0.001
                                        : -this.spot.signX * 0.001,
                                0.0,
                                -this.spot.signZ * 0.001)
                        : this.spot.pos;
        if (this.turned()) {
            DirectSend.send(new PosRot(vec3, this.sentYaw, this.sentPitch, bl, false));
        } else {
            DirectSend.send(new Pos(vec3, bl, false));
        }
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

    private static Input read() {
        MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
        boolean bl =
                eventMovementInput != null
                        && eventMovementInput.originalForward
                        && !eventMovementInput.originalBack;
        boolean bl1 =
                eventMovementInput != null
                        && eventMovementInput.originalBack
                        && !eventMovementInput.originalForward;
        boolean bl2 =
                eventMovementInput != null
                        && eventMovementInput.originalLeft
                        && !eventMovementInput.originalRight;
        boolean bl3 =
                eventMovementInput != null
                        && eventMovementInput.originalRight
                        && !eventMovementInput.originalLeft;
        return new Input(bl, bl1, bl2, bl3, false, false, false);
    }

    private void steer(LocalPlayer localPlayer) {
        boolean bl = !this.wanted();
        this.press(bl ? this.gameKeys : this.keys);
        this.sprint(localPlayer, false);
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

    private void press(Input input) {
        if (!input.equals(this.sentKeys)) {
            this.sentKeys = input;
            DirectSend.send(new ServerboundPlayerInputPacket(input));
        }
    }

    private static Input with(Input input, boolean bl, boolean bl1) {
        return new Input(
                input.forward(),
                input.backward(),
                input.left(),
                input.right(),
                bl,
                bl1,
                input.sprint());
    }

    private boolean drain() {
        Vec3 vec3 = null;
        boolean bl = false;

        Packet packet;
        while ((packet = this.next(bl)) != null) {
            if (packet instanceof ClientboundPingPacket clientboundPingPacket) {
                DirectSend.send(new ServerboundPongPacket(clientboundPingPacket.getId()));
            } else if (packet
                    instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
                vec3 = clientboundSetEntityMotionPacket.movement();
            } else if (packet
                    instanceof ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket) {
                vec3 =
                        (vec3 != null ? vec3 : this.vel)
                                .add(clientboundAddEntityMotionPacket.impulse());
            } else if (packet
                    instanceof ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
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
                bl = true;
            }
        }

        if (vec3 != null) {
            this.vel = vec3;
        }

        return bl;
    }

    private void complete(Minecraft minecraft, LocalPlayer localPlayer) {
        this.drain();
        if (this.web && !this.wanted()) {
            this.floor = this.move(minecraft, localPlayer, true);
            this.stop();
        } else if (!this.wanted()) {
            this.hand();
        } else if (this.sinking()
                || this.spot != null
                        && (this.lift
                                || this.bounce
                                || Fly.isDescendDown(minecraft)
                                || this.moving()
                                || !(this.vel.horizontalDistance() < 0.05)
                                || !(this.vel.y > -0.1))) {
            this.fall = 0.0;
            this.period =
                    Math.clamp(this.age - (this.bouncing() ? this.askedAt : this.began), 1, 14);
            this.began = this.age;
            if (this.bounce) {
                this.arc = !this.slipped;
            }

            this.travel(minecraft, localPlayer, true);
        } else {
            this.launch(localPlayer, true);
        }
    }

    private boolean sinking() {
        return !this.web && Fly.isAntiKick() && this.level >= 20;
    }

    private Packet next(boolean bl) {
        synchronized (this.held) {
            return bl && this.held.peek() instanceof ClientboundPlayerPositionPacket
                    ? null
                    : (Packet) this.held.poll();
        }
    }

    private boolean moving() {
        return this.keys.forward() || this.keys.backward() || this.keys.left() || this.keys.right();
    }

    private boolean move(Minecraft minecraft, LocalPlayer localPlayer, boolean bl) {
        boolean bl1 = this.turned();
        boolean bl2 = bl && this.brake;
        boolean bl3 = bl && this.lift;
        boolean bl4 = bl && this.bounce && !this.slipped;
        Vec3 vec3 = direction(this.keys, this.sentYaw);
        double d = this.vel.x;
        double e = this.vel.z;
        if (d * d + e * e < 9.0E-6) {
            d = 0.0;
            e = 0.0;
        }

        double f = Math.abs(this.vel.y) < 0.003 ? 0.0 : this.vel.y;
        if (bl3) {
            f = Math.max((float) localPlayer.getAttributeValue(Attributes.JUMP_STRENGTH), f);
            if (this.sprinting) {
                d -= Mth.sin(this.sentYaw * (float) (Math.PI / 180.0)) * 0.2;
                e += Mth.cos(this.sentYaw * (float) (Math.PI / 180.0)) * 0.2;
            }
        } else if (bl4) {
            f = Math.max((float) localPlayer.getAttributeValue(Attributes.JUMP_STRENGTH), f);
        } else if (bl && !bl2 && !Fly.isDescendDown(minecraft) && !this.sinking()) {
            f = f < -0.1 ? 5.0E-4 : Math.max(0.0, f);
        }

        double g = this.top();
        boolean bl5 = bl && this.spot != null && !this.slipped && !this.instant;
        double h = bl5 ? this.push(d, this.launch.x, this.spot.signX, vec3.x, g) - d : 0.0;
        double i = bl5 ? this.push(e, this.launch.z, this.spot.signZ, vec3.z, g) - e : 0.0;
        boolean bl6 =
                (this.keys.forward() || this.keys.backward())
                        && (this.keys.left() || this.keys.right());
        double j =
                bl && this.crouched && this.waited == 0
                        ? localPlayer.getAttributeValue(Attributes.SNEAKING_SPEED)
                        : 1.0;
        double k =
                vec3.lengthSqr() == 0.0
                        ? 0.0
                        : Math.min(1.0, 0.98 * j * (bl6 ? Math.sqrt(2.0) : 1.0));
        double l =
                (bl2
                                ? localPlayer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)
                                        * (this.sprinting ? 1.3 : 1.0)
                                : (this.sprinting ? 0.026F : 0.02F))
                        * k;
        Vec3 vec31 =
                bl && this.instant
                        ? new Vec3(0.0, f, 0.0)
                        : new Vec3(d + vec3.x * l, f, e + vec3.z * l);
        Vec3 vec32 = this.collide(localPlayer, vec31);
        if (vec32.x == vec31.x && vec32.z == vec31.z && (h != 0.0 || i != 0.0)) {
            for (double m = 1.0; m > 0.1; m -= 0.25) {
                Vec3 vec33 = vec31.add(h * m, 0.0, i * m);
                Vec3 vec34 = this.collide(localPlayer, vec33);
                if (vec34.x == vec33.x && vec34.z == vec33.z && vec34.y == vec32.y) {
                    vec31 = vec33;
                    vec32 = vec34;
                    break;
                }
            }
        }

        boolean bl8 = vec31.y < 0.0 && vec32.y != vec31.y;
        boolean bl7 = Math.abs(vec32.x - vec31.x) > 1.0E-5 || Math.abs(vec32.z - vec31.z) > 1.0E-5;
        this.pos = this.pos.add(vec32);
        this.fall = this.fall + Math.max(0.0, -vec32.y);
        this.dropped = vec32.y < -0.03125;
        if (vec32.lengthSqr() <= 4.0E-8) {
            if (bl1) {
                DirectSend.send(new Rot(this.sentYaw, this.sentPitch, bl8, bl7));
            } else {
                DirectSend.send(new StatusOnly(bl8, bl7));
            }
        } else if (bl1) {
            DirectSend.send(new PosRot(this.pos, this.sentYaw, this.sentPitch, bl8, bl7));
        } else {
            DirectSend.send(new Pos(this.pos, bl8, bl7));
        }

        double n = bl2 ? 0.54600006F : 0.91F;
        this.vel =
                new Vec3(
                        (vec32.x == vec31.x ? vec31.x : 0.0) * n,
                        ((vec32.y == vec31.y ? vec31.y : 0.0) - 0.08) * 0.98F,
                        (vec32.z == vec31.z ? vec31.z : 0.0) * n);
        return bl8;
    }

    private Vec3 collide(LocalPlayer localPlayer, Vec3 vec3) {
        return Entity.collideBoundingBox(
                localPlayer,
                vec3,
                localPlayer.getDimensions(Pose.STANDING).makeBoundingBox(this.pos),
                localPlayer.level(),
                List.of());
    }

    private double push(double d, double e, int i, double f, double g) {
        if (i != 0 && !(f * i <= 0.0)) {
            double h = d * i;
            double j = g * Math.abs(f);
            return h >= j
                    ? d
                    : Math.min(
                                    j,
                                    h
                                            + Math.max(
                                                    0.15,
                                                    e
                                                            * i
                                                            * (this.web || this.floor || this.bounce
                                                                    ? 0.0
                                                                    : (this.slow
                                                                            ? 0.25
                                                                            : (!this.low
                                                                                            && !this
                                                                                                    .near
                                                                                    ? 0.8
                                                                                    : 0.44))))
                                            - 0.02)
                            * i;
        } else {
            return d;
        }
    }

    private static Vec3 direction(Input input, float f) {
        double d = (input.forward() ? 1.0 : 0.0) - (input.backward() ? 1.0 : 0.0);
        double e = (input.left() ? 1.0 : 0.0) - (input.right() ? 1.0 : 0.0);
        double g = Math.hypot(d, e);
        if (g == 0.0) {
            return Vec3.ZERO;
        }

        float h = Mth.sin(f * (float) (Math.PI / 180.0));
        float i = Mth.cos(f * (float) (Math.PI / 180.0));
        return new Vec3((e * i - d * h) / g, 0.0, (d * i + e * h) / g);
    }

    private GrimFlight.Spot pad(Level level, Vec3 vec3) {
        if (this.age >= this.scanned) {
            this.scan(level);
            this.scanned = this.age + 60;
        }

        int i = Math.abs(vec3.x) > 0.35 ? (int) Math.signum(vec3.x) : 0;
        int j = Math.abs(vec3.z) > 0.35 ? (int) Math.signum(vec3.z) : 0;
        GrimFlight.Spot spotx = this.pad(level, i, j);
        if (spotx == null && i != 0 && j != 0) {
            boolean bl = Math.abs(vec3.x) > Math.abs(vec3.z);
            spotx = this.pad(level, bl ? i : 0, bl ? 0 : j);
            if (spotx == null) {
                spotx = this.pad(level, bl ? 0 : i, bl ? j : 0);
            }
        }

        if (spotx == null && (i != 0 || j != 0)) {
            spotx = this.pad(level, 0, 0);
        }

        if (spotx == null && !this.warned) {
            this.warned = true;
            Notifications.push("Fly", "No slime block is loaded nearby. Grim Bounce stays level without one", false);
        }

        return spotx;
    }

    private GrimFlight.Spot pad(Level level, int i, int j) {
        BlockPos blockPos = null;
        double d = Double.MAX_VALUE;

        for (BlockPos blockPos1 : (Iterable<BlockPos>) this.pads) {
            double e = this.pos.distanceToSqr(Vec3.atBottomCenterOf(blockPos1.above()));
            if (!(e >= d) && this.springy(level, blockPos1, i, j)) {
                d = e;
                blockPos = blockPos1;
            }
        }

        return blockPos == null
                ? null
                : new GrimFlight.Spot(
                        new Vec3(
                                rim(blockPos.getX(), i),
                                blockPos.getY() + 1.0,
                                rim(blockPos.getZ(), j)),
                        blockPos,
                        i,
                        j);
    }

    private void scan(Level level) {
        this.pads.clear();
        int i = Mth.floor(this.pos.x) >> 4;
        int j = Mth.floor(this.pos.z) >> 4;

        for (int k = 0; k <= 8; k++) {
            for (int l = -k; l <= k; l++) {
                for (int m = -k; m <= k; m++) {
                    if (Math.max(Math.abs(l), Math.abs(m)) == k) {
                        LevelChunk levelChunk = level.getChunkSource().getChunkNow(i + l, j + m);
                        if (levelChunk != null) {
                            this.scan(levelChunk);
                        }

                        if (this.pads.size() >= 256) {
                            return;
                        }
                    }
                }
            }
        }
    }

    private void scan(LevelChunk levelChunk) {
        LevelChunkSection[] levelChunkSections = levelChunk.getSections();

        for (int i = 0; i < levelChunkSections.length; i++) {
            LevelChunkSection levelChunkSection = levelChunkSections[i];
            if (!levelChunkSection.hasOnlyAir()
                    && levelChunkSection.maybeHas(
                            blockState -> blockState.is(Blocks.SLIME_BLOCK))) {
                int j = levelChunk.getSectionYFromSectionIndex(i) << 4;

                for (int k = 0; k < 4096 && this.pads.size() < 256; k++) {
                    int l = k & 15;
                    int m = k >> 4 & 15;
                    int n = k >> 8;
                    if (levelChunkSection.getBlockState(l, n, m).is(Blocks.SLIME_BLOCK)) {
                        this.pads.add(
                                new BlockPos(
                                        levelChunk.getPos().getMinBlockX() + l,
                                        j + n,
                                        levelChunk.getPos().getMinBlockZ() + m));
                    }
                }
            }
        }
    }

    private GrimFlight.Spot find(LocalPlayer localPlayer, Vec3 vec3) {
        double d = this.top();
        double e = vec3.x * d - this.vel.x;
        double f = vec3.z * d - this.vel.z;
        int i = Math.abs(vec3.x) > 0.35 ? (int) Math.signum(vec3.x) : 0;
        int j = Math.abs(vec3.z) > 0.35 ? (int) Math.signum(vec3.z) : 0;
        if (i * e <= 0.0) {
            i = 0;
        }

        if (j * f <= 0.0) {
            j = 0;
        }

        Level levelx = localPlayer.level();
        GrimFlight.Spot spotx = this.ledge(levelx, i, j);
        if (spotx == null && i != 0 && j != 0) {
            boolean bl = Math.abs(e) > Math.abs(f);
            spotx = this.ledge(levelx, bl ? i : 0, bl ? 0 : j);
            if (spotx == null) {
                spotx = this.ledge(levelx, bl ? 0 : i, bl ? j : 0);
            }
        }

        return spotx == null && (i != 0 || j != 0) ? this.ledge(levelx, 0, 0) : spotx;
    }

    private GrimFlight.Spot ledge(Level level, int i, int j) {
        int k = (i + 1) * 3 + j + 1;
        GrimFlight.Spot spotx = this.known[k];
        boolean bl = spotx != null && this.usable(level, spotx.block, i, j);
        if (bl && spotx.pos.distanceToSqr(this.pos) < 1600.0) {
            return spotx;
        }

        if (this.age < this.searched && !bl) {
            return null;
        }

        GrimFlight.Spot spot1 = this.search(level, i, j, !bl);
        if (spot1 == null && !bl) {
            this.searched = this.age + 5;
        }

        if (spot1 == null && bl) {
            return spotx;
        }

        this.known[k] = spot1;
        return spot1;
    }

    private GrimFlight.Spot search(Level level, int i, int j, boolean bl) {
        BlockPos blockPos = BlockPos.containing(this.pos);
        BlockPos blockPos1 = null;
        double d = Double.MAX_VALUE;

        for (int k = -6; k <= 6; k++) {
            for (int l = -6; l <= 6; l++) {
                for (int m = blockPos.getY() + 3; m >= blockPos.getY() - 12; m--) {
                    BlockPos blockPos2 = new BlockPos(blockPos.getX() + k, m, blockPos.getZ() + l);
                    double e = this.pos.distanceToSqr(Vec3.atBottomCenterOf(blockPos2.above()));
                    if (!(e >= d) && this.usable(level, blockPos2, i, j)) {
                        d = e;
                        blockPos1 = blockPos2;
                    }
                }
            }
        }

        for (int n = 0; blockPos1 == null && n <= 40; n++) {
            blockPos1 = this.ring(level, blockPos, n, i, j);
        }

        if (blockPos1 == null && bl && this.delay <= 3) {
            blockPos1 = this.border(level, blockPos, i, j);
        }

        return blockPos1 == null
                ? null
                : new GrimFlight.Spot(
                        new Vec3(
                                rim(blockPos1.getX(), i),
                                blockPos1.getY() + 1.0,
                                rim(blockPos1.getZ(), j)),
                        blockPos1,
                        i,
                        j);
    }

    private BlockPos ring(Level level, BlockPos blockPos, int i, int j, int k) {
        for (int l = -i; l <= i; l++) {
            for (int m = 0; m < 4; m++) {
                int n = blockPos.getX() + (m == 0 ? -i : (m == 1 ? i : l));
                int o = blockPos.getZ() + (m == 2 ? -i : (m == 3 ? i : l));
                BlockPos blockPos1 = surface(level, n, o);
                if (blockPos1 != null && this.usable(level, blockPos1, j, k)) {
                    return blockPos1;
                }
            }
        }

        return null;
    }

    private BlockPos border(Level level, BlockPos blockPos, int i, int j) {
        int k = blockPos.getX() >> 4;
        int l = blockPos.getZ() >> 4;
        if (i != 0 && j != 0) {
            while (loaded(level, k, l + j)) {
                l += j;
            }

            while (loaded(level, k + i, l)) {
                k += i;
            }

            BlockPos blockPos2 = surface(level, outermost(k, i), outermost(l, j));
            return blockPos2 != null && this.usable(level, blockPos2, i, j) ? blockPos2 : null;
        } else {
            if (i == 0 && j == 0) {
                return null;
            }

            while (loaded(level, k + i, l + j)) {
                k += i;
                l += j;
            }

            for (int m = 0; m < 16; m++) {
                BlockPos blockPos1 =
                        surface(
                                level,
                                i != 0 ? outermost(k, i) : (k << 4) + m,
                                j != 0 ? outermost(l, j) : (l << 4) + m);
                if (blockPos1 != null && this.usable(level, blockPos1, i, j)) {
                    return blockPos1;
                }
            }

            return null;
        }
    }

    private static boolean loaded(Level level, int i, int j) {
        return level.getChunkSource().getChunkNow(i, j) != null;
    }

    private static int outermost(int i, int j) {
        return (i << 4) + (j > 0 ? 15 : 0);
    }

    private static BlockPos surface(Level level, int i, int j) {
        return !loaded(level, i >> 4, j >> 4)
                ? null
                : new BlockPos(i, level.getHeight(Types.MOTION_BLOCKING, i, j) - 1, j);
    }

    private boolean usable(Level level, BlockPos blockPos, int i, int j) {
        if (!this.trusted(level, blockPos)) {
            return false;
        }

        BlockState blockState = level.getBlockState(blockPos);
        return !blockState.isAir()
                && blockState.isCollisionShapeFullBlock(level, blockPos)
                && blockState.getBlock().getFriction() == 0.6F
                && blockState.getBlock().getSpeedFactor() == 1.0F
                && exposed(level, blockPos, i, j);
    }

    private boolean springy(Level level, BlockPos blockPos, int i, int j) {
        return this.trusted(level, blockPos)
                && level.getBlockState(blockPos).is(Blocks.SLIME_BLOCK)
                && exposed(level, blockPos, i, j);
    }

    private boolean trusted(Level level, BlockPos blockPos) {
        return loaded(level, blockPos.getX() >> 4, blockPos.getZ() >> 4)
                && (!blockPos.equals(this.distrusted) || this.age >= this.distrustedUntil);
    }

    private static boolean exposed(Level level, BlockPos blockPos, int i, int j) {
        MutableBlockPos mutableBlockPos = new MutableBlockPos();
        int k = blockPos.getX();
        int l = blockPos.getY();
        int m = blockPos.getZ();
        return clear(level, mutableBlockPos, k, l + 1, m, 2)
                && (i == 0 || edge(level, mutableBlockPos, k, l, m, i, 0))
                && (j == 0 || edge(level, mutableBlockPos, k, l, m, 0, j))
                && (i == 0 || j == 0 || edge(level, mutableBlockPos, k, l, m, i, j));
    }

    private static double rim(int i, int j) {
        return j > 0 ? i + 1.0 + 0.29 : (j < 0 ? i - 0.29 : i + 0.5);
    }

    private static boolean edge(
            Level level, MutableBlockPos mutableBlockPos, int i, int j, int k, int l, int m) {
        return clear(level, mutableBlockPos, i + l, j, k + m, 3);
    }

    private static boolean clear(
            Level level, MutableBlockPos mutableBlockPos, int i, int j, int k, int l) {
        for (int m = 0; m < l; m++) {
            if (!level.getBlockState(mutableBlockPos.set(i, j + m, k)).isAir()) {
                return false;
            }
        }

        return true;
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

    private boolean refused() {
        synchronized (this.held) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                if (packet
                        instanceof
                        ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
                    return clientboundPlayerPositionPacket
                                    .change()
                                    .position()
                                    .distanceToSqr(this.pos)
                            > 1.0E-6;
                }
            }

            return false;
        }
    }

    private boolean external() {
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

    private Vec3 smooth() {
        if (!this.trail.isEmpty()
                && ((Vec3) this.trail.getFirst()).distanceToSqr(this.pos) > 256.0) {
            this.trail.clear();
        }

        this.trail.addFirst(this.pos);

        while (this.trail.size() > 14) {
            this.trail.removeLast();
        }

        int i = Math.min(this.period, this.trail.size());
        Vec3 vec3 = Vec3.ZERO;
        int j = 0;

        for (Vec3 vec31 : (Iterable<Vec3>) this.trail) {
            if (j++ == i) {
                break;
            }

            vec3 = vec3.add(vec31);
        }

        return vec3.scale(1.0 / i);
    }

    private void hold(LocalPlayer localPlayer) {
        localPlayer.setPos(this.smooth());
        localPlayer.setDeltaMovement(Vec3.ZERO);
        localPlayer.fallDistance = 0.0;
    }

    private void drop() {
        this.lost = false;
        this.landed = false;
        this.active = false;
        this.falling = false;
        synchronized (this.held) {
            this.held.clear();
        }
    }

    private void stop() {
        if (this.active) {
            DirectSend.flush();
            this.landed = false;
            this.falling = false;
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
                localPlayer.setOnGround(this.floor);
                localPlayer.input.keyPresses = this.sentKeys;

                for (Packet packet : (Iterable<Packet>) list) {
                    packet.handle(clientPacketListener);
                }
            }
        }
    }

    private record Spot(Vec3 pos, BlockPos block, int signX, int signZ) {}
}
