package dev.clarity.modules.movement;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import dev.clarity.event.EventPacketSend;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class GrimFullNoSlow {
    private static final int MAX_HOLD_TICKS = 200;
    private static final int MAX_IDLE_TICKS = 20;
    private static final double CONTACT_RANGE = 1.5;
    private static final double FACING_MARGIN = 0.5;
    private static final double BLOCK_RANGE = 5.0;
    private static final Identifier SPRINTING = Identifier.withDefaultNamespace("sprinting");
    private static final List<Holder<Attribute>> STATS =
            List.of(
                    Attributes.MOVEMENT_SPEED,
                    Attributes.JUMP_STRENGTH,
                    Attributes.GRAVITY,
                    Attributes.STEP_HEIGHT,
                    Attributes.SCALE,
                    Attributes.MOVEMENT_EFFICIENCY,
                    Attributes.WATER_MOVEMENT_EFFICIENCY);
    private static final List<Holder<MobEffect>> EFFECTS =
            List.of(
                    MobEffects.JUMP_BOOST,
                    MobEffects.LEVITATION,
                    MobEffects.SLOW_FALLING,
                    MobEffects.DOLPHINS_GRACE);
    private static final int LIVING_FLAGS = 8;
    private static final byte FINISHED_USING = 9;
    private static final Set<ItemUseAnimation> RELEASED_FIRST =
            EnumSet.of(
                    ItemUseAnimation.EAT,
                    ItemUseAnimation.DRINK,
                    ItemUseAnimation.BLOCK,
                    ItemUseAnimation.SPYGLASS,
                    ItemUseAnimation.TRIDENT);
    private static final Set<ItemUseAnimation> HELD_ONLY =
            EnumSet.of(ItemUseAnimation.BOW, ItemUseAnimation.CROSSBOW);
    private final ArrayDeque<ServerboundPongPacket> replies = new ArrayDeque<>();
    private final ArrayDeque<GrimFullNoSlow.Hit> hits = new ArrayDeque<>();
    private LocalPlayer owner;
    private ClientPacketListener connection;
    private int queued;
    private int sent;
    private int releaseIn;
    private int ticks;
    private int idleTicks;
    private double knownStats;
    private volatile boolean blocksChanged;
    private boolean holding;
    private boolean draining;
    private boolean releasable;
    private boolean serverStopped;
    private boolean finished;
    private boolean usedAgain;
    private boolean landing;
    private boolean sprintKnown;
    private boolean acted;
    private boolean releaseAgain;

    boolean fullSpeed() {
        return this.holding && !this.draining;
    }

    boolean hasHits() {
        return !this.hits.isEmpty();
    }

    void afterUse(LocalPlayer localPlayer, InteractionHand interactionHand) {
        if (this.holding && (this.serverStopped || this.finished)) {
            this.usedAgain = true;
            this.releaseIn = 0;
        }

        if (localPlayer.isUsingItem()
                && localPlayer.getUsedItemHand() == interactionHand
                && !localPlayer.isPassenger()) {
            ItemUseAnimation itemUseAnimation = localPlayer.getUseItem().getUseAnimation();
            this.releasable = RELEASED_FIRST.contains(itemUseAnimation);
            if (!this.releasable && !HELD_ONLY.contains(itemUseAnimation)) {
                this.stop();
            } else {
                if (!this.holding) {
                    if (crowded(localPlayer)) {
                        return;
                    }

                    this.holding = true;
                    this.blocksChanged = false;
                    this.knownStats = movementStats(localPlayer);
                    this.sprintKnown = sprintInSync(localPlayer);
                    this.owner = localPlayer;
                    this.connection = localPlayer.connection;
                    this.ticks = 0;
                    this.idleTicks = 0;
                    this.releaseIn = this.releasable ? 2 : 0;
                } else if (!this.serverStopped && !this.finished && this.releasable) {
                    this.releaseIn = 2;
                }
            }
        }
    }

    boolean blocksUse(LocalPlayer localPlayer) {
        if (!this.holding) {
            return false;
        }

        if (this.hasHits() && (this.serverStopped || this.finished) && !localPlayer.isUsingItem()) {
            this.draining = true;
        }

        return this.draining;
    }

    boolean delayHit(Runnable runnable) {
        if (this.holding && !this.landing && (!this.replies.isEmpty() || !this.hits.isEmpty())) {
            this.hits.addLast(new GrimFullNoSlow.Hit(this.queued, runnable));
            return true;
        } else {
            return false;
        }
    }

    void beforeMovement(LocalPlayer localPlayer) {
        if (this.acted) {
            if (this.releaseIn == 2) {
                this.releaseIn = 1;
            }
        } else {
            boolean bl = this.releaseAgain && !localPlayer.isUsingItem();
            this.releaseAgain = false;
            if (bl) {
                this.release();
            } else if (this.holding && this.draining) {
                if (!localPlayer.isUsingItem()) {
                    this.release();
                }
            } else if (this.holding
                    && this.releaseIn > 0
                    && --this.releaseIn == 0
                    && (localPlayer.isUsingItem() || this.serverStopped)) {
                this.release();
            }
        }
    }

    void onSend(EventPacketSend eventPacketSend) {
        Packet packet = eventPacketSend.getPacket();
        if (packet instanceof ServerboundInteractPacket
                || packet instanceof ServerboundAttackPacket
                || packet instanceof ServerboundUseItemOnPacket
                || packet instanceof ServerboundUseItemPacket) {
            this.acted = true;
        }

        if (this.holding
                && !eventPacketSend.isCancelled()
                && packet instanceof ServerboundPongPacket serverboundPongPacket) {
            if (Minecraft.getInstance().isSameThread()) {
                this.replies.addLast(serverboundPongPacket);
                this.queued++;
                eventPacketSend.cancel();
            }
        }
    }

    void onFlags(ClientboundSetEntityDataPacket clientboundSetEntityDataPacket) {
        if (this.holding && clientboundSetEntityDataPacket.id() == this.owner.getId()) {
            for (DataValue dataValue : clientboundSetEntityDataPacket.packedItems()) {
                if (dataValue.id() == 8 && dataValue.value() instanceof Byte byte_) {
                    this.serverStopped = (byte_ & 1) == 0;
                }
            }
        }
    }

    void onEntityEvent(ClientboundEntityEventPacket clientboundEntityEventPacket) {
        if (this.holding
                && clientboundEntityEventPacket.getEventId() == 9
                && clientboundEntityEventPacket.getEntity(this.owner.level()) == this.owner) {
            this.finished = true;
        }
    }

    void tick(Minecraft minecraft) {
        this.acted = false;
        if (this.holding) {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer == null || localPlayer != this.owner || !localPlayer.isAlive()) {
                this.abort();
            } else if (this.disturbed(localPlayer)) {
                this.finish();
            } else if (this.draining) {
                this.drain();
            } else {
                this.idleTicks = localPlayer.isUsingItem() ? 0 : this.idleTicks + 1;
                this.ticks++;
                if (this.idleTicks <= 20
                        && (!this.finished && !this.serverStopped
                                || this.idleTicks <= 0
                                || minecraft.options.keyUse.isDown())
                        && (!this.finished || this.idleTicks <= 1)) {
                    if (this.ticks == 200) {
                        if (this.releasable
                                && localPlayer.getUseItem().getUseAnimation()
                                        != ItemUseAnimation.TRIDENT) {
                            this.releaseIn = 2;
                        } else {
                            this.stop();
                        }
                    }
                } else {
                    this.stop();
                }
            }
        }
    }

    void endTick(LocalPlayer localPlayer) {
        if (this.holding && !this.draining && this.usedAgain && localPlayer == this.owner) {
            this.send(this.replies.size());
            this.knownStats = movementStats(localPlayer);
            this.sprintKnown = sprintInSync(localPlayer);
            this.usedAgain = false;
            this.serverStopped = false;
            this.finished = false;
            this.ticks = 0;
            if (!localPlayer.isUsingItem()) {
                this.stop();
            }
        }
    }

    void finish() {
        while (this.holding && this.hasHits()) {
            this.landNext();
        }

        this.abort();
    }

    void abort() {
        this.releaseAgain =
                this.holding
                        && this.owner == Minecraft.getInstance().player
                        && !this.owner.isUsingItem();
        this.send(this.replies.size());
        this.replies.clear();
        this.hits.clear();
        this.owner = null;
        this.connection = null;
        this.queued = 0;
        this.sent = 0;
        this.releaseIn = 0;
        this.holding = false;
        this.draining = false;
        this.serverStopped = false;
        this.finished = false;
        this.usedAgain = false;
    }

    void onReceive(Packet packet) {
        LocalPlayer localPlayer = this.owner;
        if (this.holding && localPlayer != null) {
            if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                this.checkBlock(
                        localPlayer,
                        clientboundBlockUpdatePacket.getPos(),
                        clientboundBlockUpdatePacket.getBlockState());
            } else if (packet
                    instanceof
                    ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                clientboundSectionBlocksUpdatePacket.runUpdates(
                        (blockPos, blockState) ->
                                this.checkBlock(localPlayer, blockPos, blockState));
            }
        }
    }

    private void checkBlock(LocalPlayer localPlayer, BlockPos blockPos, BlockState blockState) {
        if (blockPos.closerToCenterThan(localPlayer.position(), 5.0)) {
            Level level = localPlayer.level();
            BlockState blockState1 = level.getBlockState(blockPos);
            if (blockState1.getBlock() != blockState.getBlock()
                    || !blockState1
                            .getCollisionShape(level, blockPos)
                            .equals(blockState.getCollisionShape(level, blockPos))) {
                this.blocksChanged = true;
            }
        }
    }

    private static boolean sprintInSync(LocalPlayer localPlayer) {
        AttributeInstance attributeInstance = localPlayer.getAttribute(Attributes.MOVEMENT_SPEED);
        return attributeInstance == null
                || !localPlayer.isSprinting()
                || attributeInstance.hasModifier(SPRINTING);
    }

    private boolean disturbed(LocalPlayer localPlayer) {
        boolean bl = this.sprintKnown;
        this.sprintKnown = sprintInSync(localPlayer);
        bl &= !this.sprintKnown;
        return this.blocksChanged
                || bl
                || crowded(localPlayer)
                || !localPlayer.isUsingItem() && facingEntity(localPlayer)
                || movementStats(localPlayer) != this.knownStats;
    }

    private static double movementStats(LocalPlayer localPlayer) {
        double d = 0.0;

        for (Holder holder : STATS) {
            AttributeInstance attributeInstance = localPlayer.getAttribute(holder);
            if (attributeInstance != null) {
                d = d * 31.0 + attributeInstance.getBaseValue();

                for (AttributeModifier attributeModifier : attributeInstance.getModifiers()) {
                    if (!attributeModifier.id().equals(SPRINTING)) {
                        d +=
                                attributeModifier.amount()
                                        * (attributeModifier.operation().ordinal() + 1);
                    }
                }
            }
        }

        for (Holder holder1 : EFFECTS) {
            MobEffectInstance mobEffectInstance = localPlayer.getEffect(holder1);
            d = d * 31.0 + (mobEffectInstance == null ? 0 : mobEffectInstance.getAmplifier() + 1);
        }

        return d;
    }

    private static boolean facingEntity(LocalPlayer localPlayer) {
        Vec3 vec3 = localPlayer.getEyePosition();
        Vec3 vec31 =
                localPlayer.getViewVector(1.0F).scale(localPlayer.entityInteractionRange() + 1.0);
        return !localPlayer
                .level()
                .getEntities(
                        localPlayer,
                        localPlayer.getBoundingBox().expandTowards(vec31).inflate(1.0),
                        entity ->
                                entity.isPickable()
                                        && entity.getBoundingBox()
                                                .inflate(0.5)
                                                .clip(vec3, vec3.add(vec31))
                                                .isPresent())
                .isEmpty();
    }

    private static boolean crowded(LocalPlayer localPlayer) {
        return !localPlayer
                .level()
                .getEntities(
                        localPlayer, localPlayer.getBoundingBox().inflate(1.5), Entity::isPushable)
                .isEmpty();
    }

    private void stop() {
        if (this.hits.isEmpty()) {
            this.abort();
        } else {
            this.draining = true;
        }
    }

    private void drain() {
        if (this.hits.isEmpty()) {
            this.abort();
        } else {
            this.landNext();
        }
    }

    private void landNext() {
        GrimFullNoSlow.Hit hit = (GrimFullNoSlow.Hit) this.hits.removeFirst();
        this.send(hit.after() - this.sent);
        this.landing = true;

        try {
            hit.land().run();
        } finally {
            this.landing = false;
        }
    }

    private void send(int i) {
        boolean bl =
                this.connection != null
                        && this.connection == Minecraft.getInstance().getConnection();

        for (int j = 0; j < i && !this.replies.isEmpty(); j++) {
            ServerboundPongPacket serverboundPongPacket =
                    (ServerboundPongPacket) this.replies.removeFirst();
            if (bl) {
                DirectSend.send(serverboundPongPacket);
            }

            this.sent++;
        }
    }

    private void release() {
        Minecraft.getInstance()
                .getConnection()
                .send(
                        new ServerboundPlayerActionPacket(
                                Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
    }

    private record Hit(int after, Runnable land) {}
}
