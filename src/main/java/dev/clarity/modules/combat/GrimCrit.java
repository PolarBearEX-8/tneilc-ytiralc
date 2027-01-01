package dev.clarity.modules.combat;

import net.minecraft.network.protocol.game.ServerGamePacketListener;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.friends.Friends;
import dev.clarity.modules.movement.Fly;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class GrimCrit {
    private static final double LIFT = 1.5E-4;
    private static final double DROP = 5.0E-5;
    private static final double NUDGE = 3.0E-4;
    private static final double REACH = 5.0;
    private static final int LINGER = 20;
    private static final int PATIENCE = 6;
    private static final int REMINDER = 17;
    private static final float SOON = 8.0F;
    private static final int TRIES = 2;
    private static final double APEX = 0.17;
    private static final double EDGE = 2.9;
    private static final double LOSS = 0.45;
    private static final double FLEEING = 0.08;
    private static final Vec3[] SIDES =
            new Vec3[] {
                new Vec3(3.0E-4, 0.0, 0.0),
                new Vec3(-3.0E-4, 0.0, 0.0),
                new Vec3(0.0, 0.0, 3.0E-4),
                new Vec3(0.0, 0.0, -3.0E-4)
            };
    private final Criticals module;
    private final GrimTrail trail = new GrimTrail();
    private GrimCrit.Phase phase = GrimCrit.Phase.GROUNDED;
    private LocalPlayer owner;
    private Vec3 startPos = Vec3.ZERO;
    private Vec3 startVel = Vec3.ZERO;
    private Vec3 sent = Vec3.ZERO;
    private double floor;
    private double fallen;
    private ServerboundMovePlayerPacket move;
    private ServerboundMovePlayerPacket heldMove;
    private boolean holding;
    private boolean ticking;
    private volatile boolean pushed;
    private boolean struck;
    private boolean requested;
    private boolean resumeSprint;
    private boolean sprintSent;
    private boolean sending;
    private boolean joining;
    private Vec3 stride = Vec3.ZERO;
    private Vec3 missing = Vec3.ZERO;
    private float yaw;
    private float pitch;
    private float sentYaw;
    private float sentPitch;
    private int waited;
    private int tries;
    private int age;
    private int linger;

    GrimCrit(Criticals criticals) {
        this.module = criticals;
        PerMovementEvents.register(this::onInput);
        PerPacketEvents.register(this::onReceive);
        PerPacketSendEvents.register(this::onSend);
    }

    boolean isArmed() {
        if (this.phase == GrimCrit.Phase.ARMED && this.holding) {
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return this.trail.isActive()
                && minecraft.player != null
                && this.trail.fits(minecraft.player, target(minecraft));
    }

    boolean delays() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null || !this.module.isGrim() || this.isArmed()) {
            return false;
        }

        if (this.phase == GrimCrit.Phase.GROUNDED && !localPlayer.onGround()) {
            return !escapes(localPlayer, target(minecraft), 0.0)
                    && this.awaitsFall(minecraft, localPlayer);
        }

        if (!usable(localPlayer)) {
            return false;
        }

        if (this.phase == GrimCrit.Phase.RELEASED) {
            return true;
        }

        if (this.tries < 2 && !escapes(localPlayer, target(minecraft), 0.45)) {
            if (!this.requested) {
                this.requested = true;
                this.waited = 0;
            }

            this.linger = 20;
            return this.waited <= 6;
        } else {
            this.requested = false;
            return false;
        }
    }

    void prepare() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && localPlayer.onGround()
                && !this.trail.isActive()
                && this.tries == 0
                && charged(localPlayer, 2.5F)) {
            this.delays();
        }
    }

    boolean yields() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                        && !this.isArmed()
                        && this.phase != GrimCrit.Phase.RELEASED
                        && !this.trail.isActive()
                        && !this.trail.isStriking()
                        && !this.requested
                ? escapes(
                        minecraft.player,
                        target(minecraft),
                        minecraft.player.onGround() ? 0.45 : 0.0)
                : false;
    }

    void release() {
        this.flush(false);
        this.trail.release();
        CritGlide.clear();
        this.requested = false;
        this.linger = 0;
    }

    private void onInput(MoveFix.EventMovementInput eventMovementInput) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null) {
            this.trail.finish(localPlayer, null);
            this.ticking = true;
            this.startPos = localPlayer.position();
            this.startVel = localPlayer.getDeltaMovement();
            boolean bl =
                    this.fallsIntoHit(localPlayer)
                            && (charged(localPlayer, 1.5F) || lands(localPlayer));
            if (this.phase == GrimCrit.Phase.ARMED
                    && this.holding
                    && eventMovementInput.jump
                    && !this.sprintSent
                    && this.module.isEnabled()
                    && this.module.isGrim()) {
                var list =
                        List.of(
                                this.heldMove != null
                                        ? this.heldMove
                                        : new StatusOnly(false, false),
                                ServerboundClientTickEndPacket.INSTANCE);
                this.holding = false;
                this.heldMove = null;
                this.joining = true;
                this.trail.begin(localPlayer, this.sent, this.yaw, this.pitch, list);
            }

            if (bl
                    || this.requested
                            && this.module.isGrim()
                            && this.waited <= 6
                            && usable(localPlayer)) {
                if (localPlayer.isSprinting()) {
                    this.resumeSprint = true;
                }

                eventMovementInput.sprint = false;
                localPlayer.setSprinting(false);
            } else if (this.resumeSprint && this.phase != GrimCrit.Phase.RELEASED) {
                this.resumeSprint = false;
                if (localPlayer.input.keyPresses.forward()) {
                    eventMovementInput.sprint = true;
                }
            }
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        Packet packet = eventPacketReceive.getPacket();
        if (packet instanceof ClientboundPlayerPositionPacket
                || packet instanceof ClientboundExplodePacket
                || packet
                                instanceof
                                ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket
                        && localPlayer != null
                        && clientboundSetEntityMotionPacket.id() == localPlayer.getId()) {
            this.pushed = true;
        }
    }

    private void onSend(EventPacketSend eventPacketSend) {
        Packet packet = eventPacketSend.getPacket();
        Minecraft minecraft = Minecraft.getInstance();
        if (packet instanceof ServerboundPlayerCommandPacket serverboundPlayerCommandPacket) {
            if (serverboundPlayerCommandPacket.getAction() == Action.START_SPRINTING) {
                this.sprintSent = true;
            } else if (serverboundPlayerCommandPacket.getAction() == Action.STOP_SPRINTING) {
                this.sprintSent = false;
            }
        }

        if (DirectSend.isDirect()) {
            if (!this.sending && !this.trail.isSending() && minecraft.isSameThread()) {
                this.trail.release();
            }
        } else if (!eventPacketSend.isCancelled()) {
            if (!(packet instanceof ServerboundKeepAlivePacket) && minecraft.isSameThread()) {
                if (this.trail.isStriking() && minecraft.player == this.owner) {
                    this.trail.finish(this.owner, packet);
                }

                if (!(packet instanceof ServerboundPongPacket)) {
                    LocalPlayer localPlayer = minecraft.player;
                    if (localPlayer != this.owner) {
                        this.owner = localPlayer;
                        this.reset();
                    }

                    if (localPlayer != null) {
                        if (this.joining
                                && this.trail.isActive()
                                && packet
                                        instanceof
                                        ServerboundMovePlayerPacket serverboundMovePlayerPacket3) {
                            this.yaw = serverboundMovePlayerPacket3.getYRot(this.yaw);
                            this.pitch = serverboundMovePlayerPacket3.getXRot(this.pitch);
                            this.move = serverboundMovePlayerPacket3;
                            eventPacketSend.cancel();
                        } else {
                            if (this.joining && packet instanceof ServerboundClientTickEndPacket) {
                                this.joining = false;
                                if (this.trail.isActive()) {
                                    this.endTick(minecraft, localPlayer);
                                    this.move = null;
                                }

                                this.phase = GrimCrit.Phase.GROUNDED;
                            }

                            if (this.trail.isActive()) {
                                if (packet
                                                instanceof
                                                ServerboundAttackPacket serverboundAttackPacket
                                        && charged(localPlayer, 0.5F)
                                        && this.trail.fits(
                                                localPlayer,
                                                localPlayer
                                                        .level()
                                                        .getEntity(
                                                                serverboundAttackPacket
                                                                        .entityId()))) {
                                    this.trail.strike(localPlayer);
                                    this.requested = false;
                                    this.tries = 0;
                                    return;
                                }

                                if (packet
                                                instanceof
                                                ServerboundMovePlayerPacket
                                                                serverboundMovePlayerPacket1
                                        && this.falls(localPlayer, serverboundMovePlayerPacket1)) {
                                    this.trail.release();
                                } else if (this.trail.take(localPlayer, packet)) {
                                    eventPacketSend.cancel();
                                    if (packet
                                            instanceof
                                            ServerboundMovePlayerPacket
                                                            serverboundMovePlayerPacket) {
                                        this.follow(serverboundMovePlayerPacket);
                                    } else if (packet instanceof ServerboundClientTickEndPacket) {
                                        this.ticking = this.pushed = false;
                                        this.glide(localPlayer);
                                    }

                                    return;
                                }
                            }

                            if (packet instanceof ServerboundAttackPacket
                                    && this.holding
                                    && !this.sprintSent
                                    && localPlayer.isSprinting()) {
                                this.resumeSprint = true;
                                localPlayer.setSprinting(false);
                            }

                            this.flush(
                                    packet instanceof ServerboundAttackPacket
                                            || packet instanceof ServerboundSetCarriedItemPacket);
                            if (packet instanceof ServerboundAttackPacket) {
                                this.struck = true;
                                this.requested = false;
                                this.tries = 0;
                            } else if (packet
                                    instanceof
                                    ServerboundMovePlayerPacket serverboundMovePlayerPacket2) {
                                this.yaw = serverboundMovePlayerPacket2.getYRot(this.yaw);
                                this.pitch = serverboundMovePlayerPacket2.getXRot(this.pitch);
                                if (this.ticking
                                        && this.phase == GrimCrit.Phase.GROUNDED
                                        && this.falls(localPlayer, serverboundMovePlayerPacket2)
                                        && this.fallsIntoHit(localPlayer)
                                        && !this.sprintSent) {
                                    Vec3 vec3 =
                                            new Vec3(
                                                    serverboundMovePlayerPacket2.getX(this.sent.x),
                                                    serverboundMovePlayerPacket2.getY(this.sent.y),
                                                    serverboundMovePlayerPacket2.getZ(this.sent.z));
                                    this.passed(serverboundMovePlayerPacket2);
                                    this.trail.begin(
                                            localPlayer,
                                            vec3,
                                            this.yaw,
                                            this.pitch,
                                            List.of(serverboundMovePlayerPacket2));
                                    eventPacketSend.cancel();
                                } else if (!this.ticking) {
                                    this.phase = GrimCrit.Phase.GROUNDED;
                                    this.passed(serverboundMovePlayerPacket2);
                                } else if (this.phase == GrimCrit.Phase.GROUNDED
                                        && !this.engaged(localPlayer)) {
                                    this.passed(serverboundMovePlayerPacket2);
                                } else {
                                    this.move = serverboundMovePlayerPacket2;
                                    eventPacketSend.cancel();
                                }
                            } else if (packet instanceof ServerboundClientTickEndPacket) {
                                if (this.ticking) {
                                    this.endTick(minecraft, localPlayer);
                                }

                                this.glide(localPlayer);
                                this.ticking = false;
                                this.move = null;
                                this.pushed = false;
                                if (this.holding) {
                                    eventPacketSend.cancel();
                                }
                            }
                        }
                    }
                } else if (this.trail.isActive() && minecraft.player == this.owner) {
                    this.trail.take(this.owner, packet);
                    eventPacketSend.cancel();
                } else {
                    if (this.pushed) {
                        this.flush(false);
                    }
                }
            }
        }
    }

    private void glide(LocalPlayer localPlayer) {
        CritGlide.tick(localPlayer, this.missing, this.resumeSprint);
        this.missing = Vec3.ZERO;
    }

    private void follow(ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
        this.yaw = serverboundMovePlayerPacket.getYRot(this.yaw);
        this.pitch = serverboundMovePlayerPacket.getXRot(this.pitch);
        this.passed(serverboundMovePlayerPacket);
    }

    private boolean falls(
            LocalPlayer localPlayer, ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
        return !serverboundMovePlayerPacket.isOnGround()
                && !localPlayer.onGround()
                && serverboundMovePlayerPacket.hasPosition()
                && serverboundMovePlayerPacket.getY(this.sent.y) < this.sent.y;
    }

    private boolean fallsIntoHit(LocalPlayer localPlayer) {
        Minecraft minecraft = Minecraft.getInstance();
        return this.module.isEnabled()
                        && this.module.isGrim()
                        && !localPlayer.onGround()
                        && !(localPlayer.getDeltaMovement().y >= 0.0)
                ? drops(localPlayer) && charged(localPlayer, 8.0F) && near(minecraft, localPlayer)
                : false;
    }

    private static boolean escapes(LocalPlayer localPlayer, LivingEntity livingEntity, double d) {
        if (livingEntity == null) {
            return false;
        }

        Vec3 vec3 = localPlayer.getEyePosition();
        double e = Math.sqrt(livingEntity.getBoundingBox().distanceToSqr(vec3));
        Vec3 vec31 =
                new Vec3(
                                livingEntity.getX() - localPlayer.getX(),
                                0.0,
                                livingEntity.getZ() - localPlayer.getZ())
                        .normalize();
        double f =
                new Vec3(
                                livingEntity.getX() - livingEntity.xOld,
                                0.0,
                                livingEntity.getZ() - livingEntity.zOld)
                        .dot(vec31);
        double g =
                f
                        - new Vec3(
                                        localPlayer.getX() - localPlayer.xOld,
                                        0.0,
                                        localPlayer.getZ() - localPlayer.zOld)
                                .dot(vec31);
        return e + Math.max(0.0, g) * 3.0 > 2.9 ? true : d > 0.0 && f > 0.08 && e + d > 2.9;
    }

    private boolean awaitsFall(Minecraft minecraft, LocalPlayer localPlayer) {
        return (!(this.fallen > 0.0) || this.sprintSent)
                        && !(localPlayer.getDeltaMovement().y > 0.17)
                ? drops(localPlayer) && near(minecraft, localPlayer)
                : false;
    }

    private static boolean lands(LocalPlayer localPlayer) {
        double d = localPlayer.getDeltaMovement().y;
        Vec3 vec3 = new Vec3(0.0, d + (d - 0.08) * 0.98, 0.0);
        return Entity.collideBoundingBox(
                                localPlayer,
                                vec3,
                                localPlayer.getBoundingBox(),
                                localPlayer.level(),
                                List.of())
                        .y
                > vec3.y + 1.0E-6;
    }

    private static boolean drops(LocalPlayer localPlayer) {
        return Criticals.canCritHere(localPlayer)
                && !localPlayer.isSpectator()
                && !Fly.isActive()
                && !localPlayer.hasEffect(MobEffects.LEVITATION)
                && !localPlayer.hasEffect(MobEffects.SLOW_FALLING);
    }

    private static boolean charged(LocalPlayer localPlayer, float f) {
        return localPlayer.getAttackStrengthScale(f) > 0.9F;
    }

    private void endTick(Minecraft minecraft, LocalPlayer localPlayer) {
        boolean bl = near(minecraft, localPlayer);
        this.age++;
        this.linger = bl ? 20 : Math.max(0, this.linger - 1);
        if (this.linger == 0) {
            this.tries = 0;
        }

        if (this.requested && ++this.waited > 8) {
            this.requested = false;
        }

        boolean bl1 = this.engaged(localPlayer);
        if (this.phase == GrimCrit.Phase.GROUNDED && !bl1) {
            this.pass();
        } else {
            boolean bl2 = localPlayer.onGround() && standing(localPlayer, localPlayer.position());
            boolean bl3 =
                    localPlayer.getX() == this.startPos.x && localPlayer.getZ() == this.startPos.z;
            switch (this.phase) {
                case GROUNDED:
                case LIFTED:
                    if (!bl1 || !bl2) {
                        this.pass();
                    } else if (!bl3) {
                        this.walk(localPlayer);
                    } else if (this.phase == GrimCrit.Phase.LIFTED
                            && localPlayer.getY() == this.floor) {
                        this.release(localPlayer);
                    } else {
                        this.land(localPlayer, true);
                    }
                    break;
                case RELEASED:
                    if (bl2 && localPlayer.getY() == this.floor) {
                        if (this.struck) {
                            Vec3 vec3 =
                                    this.far(localPlayer.position())
                                            ? localPlayer.position()
                                            : this.nudge(localPlayer);
                            if (vec3 == null) {
                                this.pass();
                            } else {
                                this.position(localPlayer, vec3.add(0.0, 5.0E-5, 0.0), false);
                            }

                            this.phase = GrimCrit.Phase.GROUNDED;
                        } else {
                            Vec3 vec32 =
                                    this.far(localPlayer.position())
                                            ? localPlayer.position()
                                            : this.nudge(localPlayer);
                            if (vec32 == null) {
                                this.freeze(localPlayer);
                            } else {
                                Vec3 vec31 = localPlayer.position().subtract(this.startPos);
                                if (vec31.dot(this.stride) > 0.0) {
                                    this.missing =
                                            new Vec3(
                                                    this.stride.x - vec31.x,
                                                    0.0,
                                                    this.stride.z - vec31.z);
                                }

                                this.arm(localPlayer, vec32);
                            }
                        }
                    } else {
                        if (this.move != null && this.move.hasPosition()) {
                            this.pass();
                        } else {
                            this.position(
                                    localPlayer, localPlayer.position(), localPlayer.onGround());
                        }

                        this.phase = GrimCrit.Phase.GROUNDED;
                    }
                    break;
                case ARMED:
                    if (bl2 && localPlayer.getY() == this.floor) {
                        if (bl3 && !this.struck && bl1 && this.age < 17) {
                            if (this.turned()) {
                                this.heldMove = this.look(false, localPlayer.horizontalCollision);
                            }

                            this.holding = true;
                            localPlayer.setOnGround(false);
                        } else {
                            if (!this.struck && !bl3) {
                                this.tries++;
                                this.requested = false;
                            }

                            this.land(localPlayer, bl3);
                        }
                    } else {
                        if (this.move != null && this.move.hasPosition()) {
                            this.pass();
                        } else {
                            this.position(
                                    localPlayer, localPlayer.position(), localPlayer.onGround());
                        }

                        this.phase = GrimCrit.Phase.GROUNDED;
                    }
            }

            this.struck = false;
        }
    }

    private void walk(LocalPlayer localPlayer) {
        if (this.phase == GrimCrit.Phase.LIFTED
                && this.requested
                && !localPlayer.isSprinting()
                && localPlayer.getY() == this.floor
                && this.startPos.y == this.floor) {
            this.stride =
                    new Vec3(
                            localPlayer.getX() - this.startPos.x,
                            0.0,
                            localPlayer.getZ() - this.startPos.z);
            this.missing = this.stride;
            this.freeze(localPlayer);
            this.release(localPlayer);
        } else if (this.far(localPlayer.position())) {
            this.land(localPlayer, false);
        } else if (this.turned()) {
            this.send(this.look(true, localPlayer.horizontalCollision));
        }
    }

    private void land(LocalPlayer localPlayer, boolean bl) {
        Vec3 vec3 = bl ? this.nudge(localPlayer) : localPlayer.position();
        if (vec3 == null) {
            this.pass();
        } else {
            this.floor = localPlayer.getY();
            this.position(localPlayer, vec3.add(0.0, 1.5E-4, 0.0), true);
            this.phase = GrimCrit.Phase.LIFTED;
        }
    }

    private void release(LocalPlayer localPlayer) {
        this.send(this.look(false, localPlayer.horizontalCollision));
        localPlayer.setOnGround(false);
        this.phase = GrimCrit.Phase.RELEASED;
    }

    private void arm(LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = vec3.add(0.0, 5.0E-5, 0.0);
        this.heldMove = this.place(vec31, false, localPlayer.horizontalCollision);
        this.sent = vec31;
        this.age = 0;
        this.holding = true;
        localPlayer.setOnGround(false);
        this.phase = GrimCrit.Phase.ARMED;
    }

    private void freeze(LocalPlayer localPlayer) {
        localPlayer.setPos(this.startPos);
        localPlayer.setDeltaMovement(this.startVel);
        localPlayer.setOnGround(false);
    }

    private void pass() {
        if (this.move != null) {
            if (this.move.hasPosition()) {
                this.sent =
                        new Vec3(
                                this.move.getX(this.sent.x),
                                this.move.getY(this.sent.y),
                                this.move.getZ(this.sent.z));
            }

            this.send(
                    this.move.hasPosition()
                            ? this.place(
                                    this.sent,
                                    this.move.isOnGround(),
                                    this.move.horizontalCollision())
                            : this.look(this.move.isOnGround(), this.move.horizontalCollision()));
        }

        this.phase = GrimCrit.Phase.GROUNDED;
        this.fallen = 0.0;
    }

    private void passed(ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
        double d = this.sent.y - serverboundMovePlayerPacket.getY(this.sent.y);
        if (!serverboundMovePlayerPacket.isOnGround() && !(d < 0.0)) {
            this.fallen += d;
        } else {
            this.fallen = 0.0;
        }

        if (serverboundMovePlayerPacket.hasPosition()) {
            this.sent =
                    new Vec3(
                            serverboundMovePlayerPacket.getX(this.sent.x),
                            serverboundMovePlayerPacket.getY(this.sent.y),
                            serverboundMovePlayerPacket.getZ(this.sent.z));
        }

        this.sentYaw = this.yaw;
        this.sentPitch = this.pitch;
    }

    private boolean turned() {
        return this.yaw != this.sentYaw || this.pitch != this.sentPitch;
    }

    private void position(LocalPlayer localPlayer, Vec3 vec3, boolean bl) {
        this.send(this.place(vec3, bl, localPlayer.horizontalCollision));
        this.sent = vec3;
        this.age = 0;
    }

    private ServerboundMovePlayerPacket place(Vec3 vec3, boolean bl, boolean bl1) {
        if (!this.turned()) {
            return new Pos(vec3, bl, bl1);
        }

        this.sentYaw = this.yaw;
        this.sentPitch = this.pitch;
        return new PosRot(vec3, this.yaw, this.pitch, bl, bl1);
    }

    private ServerboundMovePlayerPacket look(boolean bl, boolean bl1) {
        if (!this.turned()) {
            return new StatusOnly(bl, bl1);
        }

        this.sentYaw = this.yaw;
        this.sentPitch = this.pitch;
        return new Rot(this.yaw, this.pitch, bl, bl1);
    }

    private void send(Packet packet) {
        if (this.trail.isActive()) {
            this.trail.add(packet);
        } else {
            this.sending = true;

            try {
                DirectSend.send(packet);
            } finally {
                this.sending = false;
            }
        }
    }

    private void flush(boolean bl) {
        if (this.holding) {
            this.holding = false;
            if (this.heldMove != null) {
                this.send(this.heldMove);
            } else if (bl) {
                this.send(new StatusOnly(false, false));
            }

            this.heldMove = null;
            this.send(ServerboundClientTickEndPacket.INSTANCE);
        }
    }

    private boolean far(Vec3 vec3) {
        double d = vec3.x - this.sent.x;
        double e = vec3.z - this.sent.z;
        return d * d + e * e > 7.2E-8;
    }

    private Vec3 nudge(LocalPlayer localPlayer) {
        Vec3 vec3 = localPlayer.position();

        for (Vec3 vec31 : SIDES) {
            Vec3 vec32 = vec3.add(vec31);
            if (this.far(vec32)
                    && Entity.collideBoundingBox(
                                    localPlayer,
                                    vec31,
                                    localPlayer.getBoundingBox(),
                                    localPlayer.level(),
                                    List.of())
                            .equals(vec31)
                    && standing(localPlayer, vec32)) {
                return vec32;
            }
        }

        return null;
    }

    private static boolean standing(LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = new Vec3(0.0, -1.5E-4, 0.0);
        return Entity.collideBoundingBox(
                                localPlayer,
                                vec31,
                                localPlayer
                                        .getBoundingBox()
                                        .move(vec3.subtract(localPlayer.position())),
                                localPlayer.level(),
                                List.of())
                        .y
                > -1.0E-6;
    }

    private boolean engaged(LocalPlayer localPlayer) {
        return this.module.isEnabled()
                && this.module.isGrim()
                && this.linger > 0
                && usable(localPlayer);
    }

    private static LivingEntity target(Minecraft minecraft) {
        LivingEntity livingEntity = KillAura.isActive() ? KillAura.getTarget() : null;
        if (livingEntity == null
                && minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() instanceof LivingEntity livingEntity1) {
            livingEntity = livingEntity1;
        }

        return livingEntity;
    }

    private static boolean near(Minecraft minecraft, LocalPlayer localPlayer) {
        LivingEntity livingEntity = target(minecraft);
        return livingEntity != null
                && livingEntity.isAlive()
                && !Friends.isProtected(livingEntity)
                && localPlayer.distanceToSqr(livingEntity) < 25.0;
    }

    private static boolean usable(LocalPlayer localPlayer) {
        if (!Criticals.canCritHere(localPlayer)
                || localPlayer.isSpectator()
                || localPlayer.input.keyPresses.jump()
                || Fly.isActive()) {
            return false;
        } else if (!localPlayer.hasEffect(MobEffects.LEVITATION)
                && !localPlayer.hasEffect(MobEffects.SLOW_FALLING)) {
            BlockState blockState =
                    localPlayer
                            .level()
                            .getBlockState(
                                    BlockPos.containing(
                                            localPlayer.getX(),
                                            localPlayer.getY() - 0.01,
                                            localPlayer.getZ()));
            return !blockState.is(Blocks.SLIME_BLOCK)
                    && !blockState.is(Blocks.HONEY_BLOCK)
                    && !blockState.is(BlockTags.BEDS);
        } else {
            return false;
        }
    }

    private void reset() {
        this.phase = GrimCrit.Phase.GROUNDED;
        this.heldMove = null;
        this.move = null;
        this.holding =
                this.ticking =
                        this.pushed = this.struck = this.requested = this.resumeSprint = false;
        this.waited = this.age = this.linger = this.tries = 0;
        this.sprintSent = this.joining = false;
        this.fallen = 0.0;
        this.stride = this.missing = Vec3.ZERO;
        this.trail.drop();
        CritGlide.clear();
        if (this.owner != null) {
            this.sent = this.owner.position();
            this.yaw = this.sentYaw = this.owner.getYRot();
            this.pitch = this.sentPitch = this.owner.getXRot();
        }
    }

    private enum Phase {
        GROUNDED,
        LIFTED,
        RELEASED,
        ARMED;

        private static GrimCrit.Phase[] $values() {
            return new GrimCrit.Phase[] {GROUNDED, LIFTED, RELEASED, ARMED};
        }

    }
}
