package dev.clarity.modules.utility;

import com.mojang.datafixers.util.Pair;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.AABB;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import dev.clarity.compat.Lerp;
import dev.clarity.compat.Nums;
import dev.clarity.render.glow.GhostMesh;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket.AttributeSnapshot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class OvertickGhosts {
    private static final int FIRST_ID = -1700000000;
    private static final double VIEW = 96.0;
    private final ConcurrentLinkedQueue<OvertickGhosts.Feed> feed = new ConcurrentLinkedQueue<>();
    private final Map<Integer, Entity> clones = new ConcurrentHashMap<>();
    private final Map<Integer, Boolean> frozen = new HashMap<>();
    private volatile Map<EntityRenderState, OvertickGhosts.Drawn> drawn = Map.of();
    private volatile boolean wipe;
    private volatile long releasedSeq;
    private CameraRenderState camera;
    private int ids;

    void offer(Packet packet, long l) {
        this.feed.add(new OvertickGhosts.Feed(packet, l));
    }

    void released(long l) {
        this.releasedSeq = l;
    }

    void clear() {
        this.feed.clear();
        this.wipe = true;
    }

    boolean has(int i) {
        return !this.wipe && this.clones.containsKey(i);
    }

    boolean isGhost(Object object) {
        return object != null && this.drawn.containsKey(object);
    }

    float fade(Object object) {
        OvertickGhosts.Drawn drawnx = (OvertickGhosts.Drawn) this.drawn.get(object);
        return drawnx == null ? 0.0F : drawnx.fade();
    }

    private void wipe() {
        if (this.wipe) {
            this.wipe = false;
            this.clones.clear();
            this.frozen.clear();
        }
    }

    void tick(Minecraft minecraft) {
        this.wipe();

        OvertickGhosts.Feed feedx;
        while ((feedx = (OvertickGhosts.Feed) this.feed.poll()) != null) {
            try {
                this.apply(minecraft, feedx);
            } catch (Exception exception) {
            }
        }

        for (var entry : this.clones.entrySet()) {
            Entity entity = (Entity) entry.getValue();
            entity.setOldPosAndRot();
            entity.tickCount++;
            Entity entity1 = minecraft.level.getEntity((Integer) entry.getKey());
            Entity entity2 = entity1 == null ? null : entity1.getVehicle();
            Entity entity3 = entity2 == null ? null : (Entity) this.clones.get(entity2.getId());

            try {
                if (entity instanceof LivingEntity && !this.frozen.containsKey(entry.getKey())) {
                    entity.noPhysics = true;
                    entity.tick();
                } else {
                    InterpolationHandler interpolationHandler = entity.getInterpolation();
                    if (interpolationHandler != null
                            && interpolationHandler.hasActiveInterpolation()) {
                        interpolationHandler.interpolate();
                    }
                }
            } catch (Exception exception1) {
                this.frozen.put((Integer) entry.getKey(), true);
            }

            if (entity3 != null) {
                entity.setPos(
                        entity3.position().add(entity1.position()).subtract(entity2.position()));
            }
        }
    }

    private void apply(Minecraft minecraft, OvertickGhosts.Feed feed) {
        var packet = feed.pkt();
        if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
            this.spawn(minecraft, clientboundAddEntityPacket);
        } else if (!(packet
                instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket)) {
            if (packet instanceof ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
                Entity entity = clientboundMoveEntityPacket.getEntity(minecraft.level);
                Entity entity1 =
                        entity != null ? this.clone(minecraft, entity.getId(), feed) : null;
                if (entity1 == null) {
                    return;
                }

                if (clientboundMoveEntityPacket.hasPosition()) {
                    PositionPath positionPath =
                            clientboundMoveEntityPacket
                                    .getPositionDelta()
                                    .decode(entity1.getPositionCodec());
                    entity1.getPositionCodec().setBase(positionPath.endPosition());
                    if (clientboundMoveEntityPacket.hasRotation()) {
                        entity1.moveOrInterpolateTo(
                                positionPath,
                                clientboundMoveEntityPacket.getYRot(),
                                clientboundMoveEntityPacket.getXRot());
                    } else {
                        entity1.moveOrInterpolateTo(positionPath);
                    }
                } else if (clientboundMoveEntityPacket.hasRotation()) {
                    entity1.moveOrInterpolateTo(
                            clientboundMoveEntityPacket.getYRot(),
                            clientboundMoveEntityPacket.getXRot());
                }

                entity1.setOnGround(clientboundMoveEntityPacket.isOnGround());
            } else if (packet
                    instanceof
                    ClientboundEntityPositionSyncPacket clientboundEntityPositionSyncPacket) {
                Entity entity2 =
                        this.clone(minecraft, clientboundEntityPositionSyncPacket.id(), feed);
                if (entity2 == null) {
                    return;
                }

                Vec3 vec3 = clientboundEntityPositionSyncPacket.position().endPosition();
                entity2.getPositionCodec().setBase(vec3);
                if (entity2.position().distanceToSqr(vec3) > 4096.0) {
                    entity2.snapTo(
                            vec3,
                            clientboundEntityPositionSyncPacket.yRot(),
                            clientboundEntityPositionSyncPacket.xRot());
                } else {
                    entity2.moveOrInterpolateTo(
                            clientboundEntityPositionSyncPacket.position(),
                            clientboundEntityPositionSyncPacket.yRot(),
                            clientboundEntityPositionSyncPacket.xRot());
                }

                entity2.lerpHeadTo(clientboundEntityPositionSyncPacket.yHeadRot());
                entity2.setOnGround(clientboundEntityPositionSyncPacket.onGround());
            } else if (packet
                    instanceof ClientboundTeleportEntityPacket clientboundTeleportEntityPacket) {
                Entity entity3 = this.clone(minecraft, clientboundTeleportEntityPacket.id(), feed);
                if (entity3 == null) {
                    return;
                }

                place(
                        entity3,
                        PositionMoveRotation.calculateAbsolute(
                                PositionMoveRotation.of(entity3),
                                clientboundTeleportEntityPacket.change(),
                                clientboundTeleportEntityPacket.relatives()));
                entity3.setOnGround(clientboundTeleportEntityPacket.onGround());
            } else if (packet instanceof ClientboundRotateHeadPacket clientboundRotateHeadPacket) {
                Entity entity4 = clientboundRotateHeadPacket.getEntity(minecraft.level);
                Entity entity7 =
                        entity4 != null ? this.clone(minecraft, entity4.getId(), feed) : null;
                if (entity7 != null) {
                    entity7.lerpHeadTo(clientboundRotateHeadPacket.getYHeadRot());
                }
            } else if (packet
                    instanceof ClientboundSetEntityDataPacket clientboundSetEntityDataPacket) {
                Entity entity5 = this.clone(minecraft, clientboundSetEntityDataPacket.id(), feed);
                if (entity5 != null) {
                    entity5.getEntityData()
                            .assignValues(clientboundSetEntityDataPacket.packedItems());
                }
            } else if (packet
                    instanceof ClientboundSetEquipmentPacket clientboundSetEquipmentPacket) {
                if (this.clone(minecraft, clientboundSetEquipmentPacket.getEntity(), feed)
                        instanceof LivingEntity livingEntity) {
                    clientboundSetEquipmentPacket
                            .getSlots()
                            .forEach(
                                    pair ->
                                            livingEntity.setItemSlot(
                                                    (EquipmentSlot) pair.getFirst(),
                                                    ((ItemStack) pair.getSecond()).copy()));
                }
            } else if (packet
                    instanceof
                    ClientboundUpdateAttributesPacket clientboundUpdateAttributesPacket) {
                if (this.clone(minecraft, clientboundUpdateAttributesPacket.getEntityId(), feed)
                        instanceof LivingEntity livingEntity1) {
                    attributes(livingEntity1, clientboundUpdateAttributesPacket);
                }
            } else if (packet
                    instanceof ClientboundSwingAnimationPacket clientboundSwingAnimationPacket) {
                if (this.clones.get(clientboundSwingAnimationPacket.entityId())
                        instanceof LivingEntity livingEntity2) {
                    livingEntity2.swing(
                            clientboundSwingAnimationPacket.hand(),
                            clientboundSwingAnimationPacket.animation(),
                            false);
                }
            } else if (packet
                    instanceof ClientboundHurtAnimationPacket clientboundHurtAnimationPacket) {
                if (this.clones.get(clientboundHurtAnimationPacket.id())
                        instanceof LivingEntity livingEntity3) {
                    livingEntity3.animateHurt(clientboundHurtAnimationPacket.yaw());
                }
            } else if (packet
                    instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
                if (this.clones.get(clientboundDamageEventPacket.entityId())
                        instanceof LivingEntity livingEntity4) {
                    livingEntity4.handleDamageEvent(
                            clientboundDamageEventPacket.getSource(minecraft.level));
                }
            } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket
                    && clientboundEntityEventPacket.getEventId() == 3) {
                Entity entity6 = clientboundEntityEventPacket.getEntity(minecraft.level);
                if (entity6 != null
                        && this.clones.get(entity6.getId()) instanceof LivingEntity livingEntity5) {
                    livingEntity5.handleEntityEvent((byte) 3);
                }
            }
        } else {
            IntListIterator intListIterator =
                    clientboundRemoveEntitiesPacket.entityIds().iterator();

            while (intListIterator.hasNext()) {
                int i = (Integer) intListIterator.next();
                this.clones.remove(i);
                this.frozen.remove(i);
            }
        }
    }

    private static void place(Entity entity, PositionMoveRotation positionMoveRotation) {
        if (entity.position().distanceToSqr(positionMoveRotation.position()) > 4096.0) {
            entity.snapTo(
                    positionMoveRotation.position(),
                    positionMoveRotation.yRot(),
                    positionMoveRotation.xRot());
        } else {
            entity.moveOrInterpolateTo(
                    positionMoveRotation.position(),
                    positionMoveRotation.yRot(),
                    positionMoveRotation.xRot());
        }
    }

    private static void attributes(
            LivingEntity livingEntity,
            ClientboundUpdateAttributesPacket clientboundUpdateAttributesPacket) {
        for (AttributeSnapshot attributeSnapshot : clientboundUpdateAttributesPacket.getValues()) {
            AttributeInstance attributeInstance =
                    livingEntity.getAttributes().getInstance(attributeSnapshot.attribute());
            if (attributeInstance != null) {
                attributeInstance.setBaseValue(attributeSnapshot.base());
                attributeInstance.removeModifiers();

                for (AttributeModifier attributeModifier : attributeSnapshot.modifiers()) {
                    attributeInstance.addTransientModifier(attributeModifier);
                }
            }
        }
    }

    private Entity clone(Minecraft minecraft, int i, OvertickGhosts.Feed feed) {
        Entity entity = (Entity) this.clones.get(i);
        if (entity == null && feed.seq() != 0L && feed.seq() > this.releasedSeq) {
            Entity entity1 = minecraft.level.getEntity(i);
            if (entity1 != null
                    && entity1 != minecraft.player
                    && !entity1.hasIndirectPassenger(minecraft.player)) {
                GameProfile gameProfile =
                        entity1 instanceof AbstractClientPlayer abstractClientPlayer
                                ? abstractClientPlayer.getGameProfile()
                                : null;
                Entity entity2 = create(minecraft, entity1.getType(), gameProfile);
                if (entity2 == null) {
                    return null;
                }

                entity2.setUUID(entity1.getUUID());
                entity2.snapTo(entity1.position(), entity1.getYRot(), entity1.getXRot());
                entity2.getPositionCodec().setBase(entity1.getPositionCodec().getBase());
                List<SynchedEntityData.DataValue<?>> list = entity1.getEntityData().getNonDefaultValues();
                if (list != null) {
                    entity2.getEntityData().assignValues(list);
                }

                if (entity2 instanceof LivingEntity livingEntity
                        && entity1 instanceof LivingEntity livingEntity1) {
                    livingEntity.getAttributes().assignAllValues(livingEntity1.getAttributes());

                    for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                        livingEntity.setItemSlot(
                                equipmentSlot, livingEntity1.getItemBySlot(equipmentSlot).copy());
                    }

                    livingEntity.yBodyRot = livingEntity1.yBodyRot;
                    livingEntity.yBodyRotO = livingEntity1.yBodyRotO;
                    livingEntity.yHeadRot = livingEntity1.yHeadRot;
                    livingEntity.yHeadRotO = livingEntity1.yHeadRotO;
                    SwingDescription swingDescription = livingEntity1.getCurrentSwing();
                    if (swingDescription != null) {
                        livingEntity.swing(
                                swingDescription.hand(), swingDescription.animation(), false);
                    }

                    livingEntity.hurtTime = livingEntity1.hurtTime;
                    livingEntity.hurtDuration = livingEntity1.hurtDuration;
                }

                entity2.tickCount = entity1.tickCount;
                entity2.setOnGround(entity1.onGround());
                entity2.refreshDimensions();
                InterpolationHandler interpolationHandler = entity1.getInterpolation();
                if (interpolationHandler != null
                        && interpolationHandler.hasActiveInterpolation()
                        && interpolationHandler.target() != null) {
                    entity2.moveOrInterpolateTo(
                            interpolationHandler.target().position(),
                            interpolationHandler.target().yRot(),
                            interpolationHandler.target().xRot());
                }

                return this.keep(i, entity2);
            } else {
                return null;
            }
        } else {
            return entity;
        }
    }

    private void spawn(Minecraft minecraft, ClientboundAddEntityPacket clientboundAddEntityPacket) {
        GameProfile gameProfile = null;
        if (clientboundAddEntityPacket.getType() == EntityTypes.PLAYER) {
            PlayerInfo playerInfo =
                    minecraft.getConnection() == null
                            ? null
                            : minecraft
                                    .getConnection()
                                    .getPlayerInfo(clientboundAddEntityPacket.getUUID());
            if (playerInfo == null) {
                return;
            }

            gameProfile = playerInfo.getProfile();
        }

        Entity entity = create(minecraft, clientboundAddEntityPacket.getType(), gameProfile);
        if (entity != null) {
            entity.recreateFromPacket(clientboundAddEntityPacket);
            this.keep(clientboundAddEntityPacket.getId(), entity);
        }
    }

    private static Entity create(
            Minecraft minecraft, EntityType entityType, GameProfile gameProfile) {
        if (entityType == EntityTypes.PLAYER) {
            return gameProfile == null
                    ? null
                    : new OvertickGhosts.Body(minecraft.level, gameProfile);
        }

        Entity entity = entityType.create(minecraft.level, EntitySpawnReason.LOAD);
        return !(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)
                ? entity
                : null;
    }

    private Entity keep(int i, Entity entity) {
        entity.setId(-1700000000 - (this.ids++ & 1048575));
        entity.setSilent(true);
        entity.noPhysics = true;
        Lerp.quick(entity);
        this.frozen.remove(i);
        this.clones.put(i, entity);
        return entity;
    }

    void newFrame() {
        if (!this.drawn.isEmpty()) {
            this.drawn = Map.of();
        }
    }

    private void mesh(EntityRenderState entityRenderState, int i, float f) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();

        try {
            Minecraft.getInstance()
                    .getEntityRenderDispatcher()
                    .submit(
                            entityRenderState,
                            this.camera,
                            entityRenderState.x - vec3.x,
                            entityRenderState.y - vec3.y,
                            entityRenderState.z - vec3.z,
                            new PoseStack(),
                            new GhostMesh(i, f));
        } catch (Exception exception) {
        }
    }

    void addStates(LevelRenderState levelRenderState, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!this.wipe
                && !this.clones.isEmpty()
                && minecraft.level != null
                && minecraft.player != null) {
            this.camera = levelRenderState.cameraRenderState;
            Vec3 vec3 = this.camera.pos;
            IdentityHashMap<EntityRenderState, OvertickGhosts.Drawn> identityHashMap = new IdentityHashMap<>();

            for (var entry : this.clones.entrySet()) {
                Entity entity = (Entity) entry.getValue();
                Entity entity1 = minecraft.level.getEntity((Integer) entry.getKey());
                if (!(entity.position().distanceToSqr(vec3) > 9216.0)) {
                    float g = fade(entity, entity1, f);
                    if (!(g <= 0.01F)) {
                        try {
                            EntityRenderState entityRenderState =
                                    minecraft.getEntityRenderDispatcher().extractEntity(entity, f);
                            entityRenderState.nameTag = null;
                            entityRenderState.scoreText = null;
                            entityRenderState.shadowRadius = 0.0F;
                            entityRenderState.shadowPieces.clear();
                            if (entityRenderState
                                    instanceof LivingEntityRenderState livingEntityRenderState) {
                                livingEntityRenderState.isInvisible = false;
                                livingEntityRenderState.isInvisibleToPlayer = false;
                            }

                            if (entityRenderState instanceof HumanoidRenderState humanoidRenderState
                                    && entity1 != null) {
                                humanoidRenderState.isPassenger = entity1.isPassenger();
                            }

                            identityHashMap.put(
                                    entityRenderState,
                                    new OvertickGhosts.Drawn(entityRenderState, g));
                            levelRenderState.entityRenderStates.add(entityRenderState);
                        } catch (Exception exception) {
                        }
                    }
                }
            }

            this.drawn = identityHashMap;
        }
    }

    private static float fade(Entity entity, Entity entity1, float f) {
        if (entity1 == null) {
            return 1.0F;
        }

        double d = entity.getPosition(f).distanceTo(entity1.getPosition(f));
        return Nums.clamp((float) (d - 0.08) / 0.35F, 0.0F, 1.0F);
    }

    void glow(int i, float f) {
        Map<EntityRenderState, OvertickGhosts.Drawn> map = this.drawn;
        if (!map.isEmpty() && this.camera != null) {
            GlowBoxes.begin();

            for (OvertickGhosts.Drawn drawnx : map.values()) {
                this.mesh(drawnx.state(), i, drawnx.fade());
            }

            GlowBoxes.draw(new GlowBoxes.Style(f, 0.8F, 0.12F, true));
        }
    }

    void boxes(Minecraft minecraft, PoseStack poseStack, float f, int i, int j) {
        if (!this.wipe) {
            ArrayList<AABB> arrayList = new ArrayList<>();

            for (var entry : this.clones.entrySet()) {
                Entity entity = (Entity) entry.getValue();
                Entity entity1 = minecraft.level.getEntity((Integer) entry.getKey());
                if (!(fade(entity, entity1, f) <= 0.01F)) {
                    Vec3 vec3 = entity.getPosition(f);
                    arrayList.add(entity.getBoundingBox().move(vec3.subtract(entity.position())));
                    if (entity1 != null) {
                        double d = entity.getBbHeight() * 0.5;
                        ClarityRenderUtils.drawWorldLine(
                                poseStack,
                                entity1.getPosition(f).add(0.0, d, 0.0),
                                vec3.add(0.0, d, 0.0),
                                j,
                                2.0F);
                    }
                }
            }

            if (!arrayList.isEmpty()) {
                ClarityRenderUtils.drawBoxes(poseStack, arrayList, i, j);
            }
        }
    }

    private static final class Body extends RemotePlayer {
        Body(ClientLevel clientLevel, GameProfile gameProfile) {
            super(clientLevel, gameProfile);
        }

        protected void pushEntities() {}

        public boolean isPushable() {
            return false;
        }

        public boolean isPickable() {
            return false;
        }
    }

    private record Drawn(EntityRenderState state, float fade) {}

    private record Feed(Packet<?> pkt, long seq) {}
}
