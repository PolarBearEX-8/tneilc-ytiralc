package dev.clarity.modules.combat;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Relative;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.PullBack;
import dev.clarity.modules.utility.NoWeb;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class GrimAntiKnockback {
    private static final int PATIENCE = 40;
    private static final int LONGEST = 400;
    private static final int PAUSE = 10;
    private static final int EMPTY = 2;
    private static final int REST = 25;
    private static final double RISING = 0.5;
    private static final int LOOK = 10;
    private static final double NEAR = 8.0;
    private static final double INCOMING = 24.0;
    private static final double FOREIGN = 4.0;
    private static final double STILL = 2.0E-4;
    private static final int BLOCKS = 3;
    private static final int SETTLE = 12;
    private static final double STEPS = 3.0;
    private static final double REACH = 2.9;
    private static final double INSET = 0.1;
    private static final Set<Holder<MobEffect>> MOVES =
            Set.of(
                    MobEffects.SPEED,
                    MobEffects.SLOWNESS,
                    MobEffects.JUMP_BOOST,
                    MobEffects.SLOW_FALLING,
                    MobEffects.LEVITATION);
    private final AntiKnockback module;
    private final Deque<Packet> held = new ArrayDeque<>();
    private volatile boolean holding;
    private volatile boolean stale;
    private volatile boolean gone;
    private GrimAntiKnockback.Stage stage = GrimAntiKnockback.Stage.IDLE;
    private int waited;
    private int age;
    private int pause;
    private int empty;
    private boolean resting;
    private boolean moved;
    private boolean checkMove;
    private boolean thawed;
    private ServerboundMovePlayerPacket turn;
    private boolean stayDown;
    private Vec3 spot = Vec3.ZERO;
    private Vec3 speed = Vec3.ZERO;
    private boolean ground;
    private final Map<Integer, Vec3> seen = new HashMap<>();
    private final List<Packet> later = new ArrayList<>();
    private int settle;
    private float yaw;
    private float pitch;

    GrimAntiKnockback(AntiKnockback antiKnockback) {
        this.module = antiKnockback;
        PerPacketEvents.register(this::onReceive);
        PerPacketSendEvents.register(this::onSend);
        PerMovementEvents.register(this::onInput);
    }

    private boolean frozen() {
        return this.stage == GrimAntiKnockback.Stage.FIRST
                || this.stage == GrimAntiKnockback.Stage.AGAIN
                || this.stage == GrimAntiKnockback.Stage.SECOND;
    }

    boolean blind() {
        return this.stage != GrimAntiKnockback.Stage.IDLE || this.settle > 0;
    }

    void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        this.moved = false;
        this.checkMove = false;
        this.thawed = false;
        this.stayDown = false;
        if (!this.gone
                && localPlayer != null
                && minecraft.level != null
                && minecraft.getConnection() != null) {
            if (this.settle > 0) {
                this.settle--;
                this.follow(minecraft);
            }

            if (this.stage == GrimAntiKnockback.Stage.IDLE) {
                if (this.pause > 0) {
                    this.pause--;
                } else {
                    this.resting = false;
                    if (!blocked(minecraft, localPlayer) && threatened(minecraft, localPlayer)) {
                        this.begin(localPlayer);
                    }
                }
            } else if (localPlayer.isAlive()
                    && (this.frozen() || !this.stale && !blocked(minecraft, localPlayer))) {
                this.age++;
                switch (this.stage) {
                    case FIRST:
                        if (!this.arrived(localPlayer)) {
                            return;
                        }

                        this.replay(localPlayer);
                        this.stage = GrimAntiKnockback.Stage.AGAIN;
                        break;
                    case AGAIN:
                        this.ask(localPlayer, GrimAntiKnockback.Stage.SECOND);
                        break;
                    case SECOND:
                        if (!this.arrived(localPlayer)) {
                            return;
                        }

                        Vec3 vec3 = this.replay(localPlayer);
                        if (vec3 == null) {
                            this.stage = GrimAntiKnockback.Stage.AGAIN;
                            if (++this.empty <= 2) {
                                return;
                            }

                            this.release();
                            this.pause = 25;
                            this.resting = true;
                            this.empty = 0;
                            return;
                        }

                        this.empty = 0;
                        this.sendLater();
                        localPlayer.setDeltaMovement(vec3);
                        this.stage = GrimAntiKnockback.Stage.ARMED;
                        this.age = 0;
                        this.checkMove = true;
                        this.thawed = true;
                        this.stayDown = true;
                        this.remember(minecraft, localPlayer);
                        break;
                    default:
                        if (this.hits() > 1) {
                            this.ask(localPlayer, GrimAntiKnockback.Stage.FIRST);
                        } else if (this.age > 400
                                || this.age % 10 == 0 && !threatened(minecraft, localPlayer)) {
                            this.release();
                        }
                }
            } else {
                this.release();
                this.pause = 10;
            }
        } else {
            this.drop();
        }
    }

    private void remember(Minecraft minecraft, LocalPlayer localPlayer) {
        this.seen.clear();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity != localPlayer) {
                this.seen.put(entity.getId(), heading(entity));
            }
        }
    }

    private void follow(Minecraft minecraft) {
        this.seen
                .entrySet()
                .removeIf(entry -> minecraft.level.getEntity((Integer) entry.getKey()) == null);
        this.seen.replaceAll(
                (integer, vec3) ->
                        vec3.add(
                                heading(minecraft.level.getEntity(integer))
                                        .subtract(vec3)
                                        .scale(0.3333333333333333)));
    }

    private static Vec3 heading(Entity entity) {
        InterpolationHandler interpolationHandler = entity.getInterpolation();
        return interpolationHandler != null
                        && interpolationHandler.hasActiveInterpolation()
                        && interpolationHandler.target() != null
                ? interpolationHandler.target().position()
                : entity.position();
    }

    private boolean reachable(LocalPlayer localPlayer, int i) {
        Entity entity = localPlayer.level().getEntity(i);
        if (entity == null) {
            return false;
        }

        Vec3 vec3 = this.seen.getOrDefault(i, entity.position());
        return this.aimed(
                        localPlayer,
                        entity.getDimensions(entity.getPose()).makeBoundingBox(vec3).deflate(0.1))
                && this.aimed(localPlayer, entity.getBoundingBox());
    }

    private boolean aimed(LocalPlayer localPlayer, AABB aABB) {
        Vec3 vec3 = localPlayer.getEyePosition();
        return aABB.contains(vec3)
                || aABB.clip(
                                vec3,
                                vec3.add(
                                        Vec3.directionFromRotation(this.pitch, this.yaw)
                                                .scale(2.9)))
                        .isPresent();
    }

    private void begin(LocalPlayer localPlayer) {
        synchronized (this.held) {
            this.held.clear();
            this.stale = false;
            this.holding = true;
        }

        this.empty = 0;
        this.ask(localPlayer, GrimAntiKnockback.Stage.FIRST);
    }

    private void ask(LocalPlayer localPlayer, GrimAntiKnockback.Stage stage) {
        this.stage = stage;
        this.waited = 0;
        this.keep(localPlayer);
        DirectSend.send(new ServerboundPlayerCommandPacket(localPlayer, Action.START_FALL_FLYING));
    }

    private void keep(LocalPlayer localPlayer) {
        this.spot = localPlayer.position();
        this.speed = localPlayer.getDeltaMovement();
        this.ground = localPlayer.onGround();
    }

    private boolean arrived(LocalPlayer localPlayer) {
        ClientboundPlayerPositionPacket clientboundPlayerPositionPacket = this.teleport();
        if (clientboundPlayerPositionPacket == null) {
            if (++this.waited > 40) {
                this.release();
                Notifications.push("Anti Knockback", "This server did not answer. Grim mode only works on Grim", false);
                this.module.setEnabled(false);
            }

            return false;
        } else {
            boolean bl =
                    clientboundPlayerPositionPacket.relatives().stream()
                                    .allMatch(
                                            relative ->
                                                    relative.name().equals("X_ROT")
                                                            || relative.name().equals("Y_ROT"))
                            && clientboundPlayerPositionPacket
                                            .change()
                                            .position()
                                            .distanceToSqr(this.spot)
                                    <= 16.0;
            if (!bl) {
                this.release();
                this.pause = 10;
            }

            return bl;
        }
    }

    private ClientboundPlayerPositionPacket teleport() {
        synchronized (this.held) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                if (packet
                        instanceof
                        ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
                    return clientboundPlayerPositionPacket;
                }
            }

            return null;
        }
    }

    private int hits() {
        int i = 0;
        synchronized (this.held) {
            for (Packet packet : (Iterable<Packet>) this.held) {
                if (packet instanceof ClientboundPlayerPositionPacket) {
                    this.stale = true;
                }

                if (packet instanceof ClientboundSetEntityMotionPacket
                        || packet instanceof ClientboundAddEntityMotionPacket) {
                    i++;
                }
            }

            return i;
        }
    }

    private Vec3 replay(LocalPlayer localPlayer) {
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        Vec3 vec3 = null;
        int i = 0;

        Packet packet;
        while ((packet = this.next()) != null) {
            if (packet
                    instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
                vec3 = clientboundSetEntityMotionPacket.movement();
                i++;
            } else if (packet instanceof ClientboundAddEntityMotionPacket) {
                i++;
            } else {
                handle(packet, clientPacketListener);
                if (packet instanceof ClientboundPlayerPositionPacket) {
                    break;
                }
            }
        }

        this.keep(localPlayer);
        return i == 1 ? vec3 : null;
    }

    private Packet next() {
        synchronized (this.held) {
            return (Packet) this.held.poll();
        }
    }

    private void sendLater() {
        for (Packet packet : (Iterable<Packet>) this.later) {
            DirectSend.send(packet);
        }

        this.later.clear();
    }

    private void clean() {
        if (this.stage == GrimAntiKnockback.Stage.IDLE) {
            this.stayDown = false;
            this.checkMove = false;
            this.thawed = false;
            this.settle = 0;
            this.resting = false;
            this.turn = null;
        }
    }

    boolean yields() {
        if (this.frozen() || this.resting) {
            return false;
        } else if (this.stage == GrimAntiKnockback.Stage.IDLE) {
            this.pause = Math.max(this.pause, 10);
            return true;
        } else {
            this.release();
            this.pause = 10;
            return false;
        }
    }

    void release() {
        if (this.stage != GrimAntiKnockback.Stage.IDLE || this.holding) {
            List<Packet> list;
            synchronized (this.held) {
                list = List.copyOf(this.held);
                this.held.clear();
                this.holding = false;
                this.stale = false;
            }

            this.stage = GrimAntiKnockback.Stage.IDLE;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            ClientPacketListener clientPacketListener = minecraft.getConnection();
            if (localPlayer != null && clientPacketListener != null) {
                for (Packet packet : (Iterable<Packet>) list) {
                    handle(packet, clientPacketListener);
                }

                this.sendLater();
                this.settle = 12;
                this.checkMove = true;
                this.stayDown = true;
            }
        }
    }

    private static void handle(Packet packet, ClientPacketListener clientPacketListener) {
        packet.handle(clientPacketListener);
    }

    private void drop() {
        synchronized (this.held) {
            this.held.clear();
            this.holding = false;
            this.stale = false;
            this.gone = false;
        }

        this.stage = GrimAntiKnockback.Stage.IDLE;
        this.pause = 10;
        this.later.clear();
        this.settle = 0;
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (this.holding && !eventPacketReceive.isCancelled()) {
            Packet packet = eventPacketReceive.getPacket();
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (packet instanceof ClientboundStartConfigurationPacket
                    || packet instanceof ClientboundDisconnectPacket) {
                this.gone = true;
            } else if (localPlayer != null) {
                if (packet instanceof ClientboundRespawnPacket
                        || packet instanceof ClientboundPlayerAbilitiesPacket
                        || packet
                                        instanceof
                                        ClientboundUpdateMobEffectPacket
                                                        clientboundUpdateMobEffectPacket
                                && clientboundUpdateMobEffectPacket.getEntityId()
                                        == localPlayer.getId()
                                && changes(localPlayer, clientboundUpdateMobEffectPacket)
                        || packet
                                        instanceof
                                        ClientboundRemoveMobEffectPacket
                                                        clientboundRemoveMobEffectPacket
                                && clientboundRemoveMobEffectPacket.entityId()
                                        == localPlayer.getId()
                                && MOVES.contains(clientboundRemoveMobEffectPacket.effect())
                        || packet
                                        instanceof
                                        ClientboundBlockUpdatePacket clientboundBlockUpdatePacket
                                && changes(
                                        localPlayer,
                                        clientboundBlockUpdatePacket.getPos(),
                                        clientboundBlockUpdatePacket.getBlockState())) {
                    this.stale = true;
                } else if (packet
                        instanceof
                        ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                    clientboundSectionBlocksUpdatePacket.runUpdates(
                            (blockPos, blockState) -> {
                                if (changes(localPlayer, blockPos, blockState)) {
                                    this.stale = true;
                                }
                            });
                } else {
                    boolean bl =
                            packet
                                                    instanceof
                                                    ClientboundAddEntityMotionPacket
                                                                    clientboundAddEntityMotionPacket
                                            && clientboundAddEntityMotionPacket.id()
                                                    == localPlayer.getId()
                                    || packet instanceof ClientboundPingPacket
                                    || packet instanceof ClientboundPlayerPositionPacket
                                    || packet
                                                    instanceof
                                                    ClientboundSetEntityMotionPacket
                                                                    clientboundSetEntityMotionPacket
                                            && clientboundSetEntityMotionPacket.id()
                                                    == localPlayer.getId();
                    if (bl) {
                        synchronized (this.held) {
                            if (this.holding) {
                                this.held.add(packet);
                                eventPacketReceive.cancel();
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean changes(
            LocalPlayer localPlayer, BlockPos blockPos, BlockState blockState) {
        return localPlayer.blockPosition().distChessboard(blockPos) <= 3
                && localPlayer.level().getBlockState(blockPos) != blockState;
    }

    private static boolean changes(
            LocalPlayer localPlayer,
            ClientboundUpdateMobEffectPacket clientboundUpdateMobEffectPacket) {
        if (!MOVES.contains(clientboundUpdateMobEffectPacket.getEffect())) {
            return false;
        }

        MobEffectInstance mobEffectInstance =
                localPlayer.getEffect(clientboundUpdateMobEffectPacket.getEffect());
        return mobEffectInstance == null
                || mobEffectInstance.getAmplifier()
                        != clientboundUpdateMobEffectPacket.getEffectAmplifier();
    }

    private void onSend(EventPacketSend eventPacketSend) {
        if (!eventPacketSend.isCancelled()) {
            Packet packet = eventPacketSend.getPacket();
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket
                        && !this.frozen()) {
                    this.yaw = serverboundMovePlayerPacket.getYRot(this.yaw);
                    this.pitch = serverboundMovePlayerPacket.getXRot(this.pitch);
                }

                if (this.stage != GrimAntiKnockback.Stage.IDLE
                        || this.checkMove
                        || this.settle != 0) {
                    if (packet instanceof ServerboundClientTickEndPacket) {
                        if (this.frozen()) {
                            localPlayer.setPos(this.spot);
                            localPlayer.setDeltaMovement(this.speed);
                            localPlayer.setOnGround(this.ground);
                        } else if (this.thawed && !this.moved) {
                            if (localPlayer.position().distanceToSqr(this.spot) > 4.0E-8) {
                                DirectSend.send(
                                        new PosRot(
                                                localPlayer.position(),
                                                this.yaw,
                                                this.pitch,
                                                localPlayer.onGround(),
                                                localPlayer.horizontalCollision));
                            } else if (this.turn != null) {
                                DirectSend.send(this.turn);
                            }
                        }

                        this.turn = null;
                        this.checkMove = false;
                        this.thawed = false;
                    } else if (packet
                            instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket1) {
                        if (this.frozen()) {
                            eventPacketSend.cancel();
                        } else if (this.thawed && !serverboundMovePlayerPacket1.hasPosition()) {
                            this.turn = serverboundMovePlayerPacket1;
                            eventPacketSend.cancel();
                        } else {
                            this.moved = this.moved | serverboundMovePlayerPacket1.hasPosition();
                        }
                    } else if (packet instanceof ServerboundAttackPacket serverboundAttackPacket) {
                        boolean bl =
                                this.stage == GrimAntiKnockback.Stage.IDLE
                                        || this.stage == GrimAntiKnockback.Stage.ARMED
                                                && this.hits() < 2;
                        if (!bl
                                || !this.reachable(
                                        localPlayer, serverboundAttackPacket.entityId())) {
                            eventPacketSend.cancel();
                        }
                    } else if (packet instanceof ServerboundInteractPacket) {
                        this.pause = 10;
                        if (this.frozen()) {
                            eventPacketSend.cancel();
                        } else {
                            this.release();
                        }
                    } else if (packet instanceof ServerboundUseItemPacket
                            || packet instanceof ServerboundUseItemOnPacket
                            || packet instanceof ServerboundPlayerActionPacket) {
                        this.pause = 10;
                        if (!this.frozen()) {
                            this.release();
                        } else if (!this.later.isEmpty()
                                || !(packet instanceof ServerboundPlayerActionPacket)) {
                            this.later.add(packet);
                            eventPacketSend.cancel();
                        }
                    }
                }
            }
        }
    }

    private void onInput(MoveFix.EventMovementInput eventMovementInput) {
        if (!this.module.isGrim()) {
            this.clean();
        }

        if (this.frozen() || this.stayDown) {
            eventMovementInput.jump = false;
        }
    }

    private static boolean blocked(Minecraft minecraft, LocalPlayer localPlayer) {
        return minecraft.isLocalServer()
                || !localPlayer.isAlive()
                || localPlayer.isSpectator()
                || localPlayer.getAbilities().invulnerable
                || localPlayer.getAbilities().flying
                || localPlayer.isPassenger()
                || localPlayer.isSleeping()
                || localPlayer.isFallFlying()
                || localPlayer.isUsingItem()
                || localPlayer.isInWater()
                || localPlayer.isInLava()
                || localPlayer.onClimbable()
                || localPlayer.hasEffect(MobEffects.LEVITATION)
                || localPlayer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                || NoWeb.inside(localPlayer, localPlayer.position())
                || localPlayer.getDeltaMovement().y > 0.5
                || PullBack.busy()
                || on("Fly")
                || on("TP Aura");
    }

    private static boolean on(String string) {
        ModuleBase moduleBase = ModuleRegistry.get(string);
        return moduleBase != null && moduleBase.isEnabled();
    }

    private static boolean threatened(Minecraft minecraft, LocalPlayer localPlayer) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity != localPlayer) {
                double d = entity.distanceToSqr(localPlayer);
                if (!(d > 576.0)) {
                    if (entity instanceof PrimedTnt) {
                        return true;
                    }

                    if (!(entity instanceof Projectile projectile)) {
                        if (!(d > 64.0)
                                && entity instanceof LivingEntity livingEntity
                                && livingEntity.isAlive()
                                && !livingEntity.isSpectator()
                                && (entity instanceof Player
                                        || entity instanceof Enemy
                                        || entity instanceof Mob mob && mob.isAggressive())) {
                            return true;
                        }
                    } else if (projectile.getOwner() != localPlayer
                            && projectile
                                            .position()
                                            .distanceToSqr(
                                                    projectile.xo, projectile.yo, projectile.zo)
                                    > 0.01) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private enum Stage {
        IDLE,
        FIRST,
        AGAIN,
        SECOND,
        ARMED;

        private static GrimAntiKnockback.Stage[] $values() {
            return new GrimAntiKnockback.Stage[] {IDLE, FIRST, AGAIN, SECOND, ARMED};
        }

    }
}
