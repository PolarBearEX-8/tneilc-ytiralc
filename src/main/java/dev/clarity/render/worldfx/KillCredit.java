package dev.clarity.render.worldfx;

import dev.clarity.EventStartAttack;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class KillCredit {
    public static final int MELEE = 0;
    public static final int EXPLOSION = 1;
    public static final int PROJECTILE = 2;
    public static final int KNOCK = 3;
    private static final long DIRECT = 1200000000L;
    private static final long KNOCK_WINDOW = 5000000000L;
    private static final Map<Integer, KillCredit.Hit> HITS = new ConcurrentHashMap<>();
    private static final Map<Integer, Long> MINE = new ConcurrentHashMap<>();
    private static final Map<Integer, Long> TAKEN = new ConcurrentHashMap<>();
    private static final CopyOnWriteArrayList<KillCredit.Spot> SPOTS = new CopyOnWriteArrayList<>();
    private static boolean init;

    private KillCredit() {}

    public static void init() {
        if (!init) {
            init = true;
            PerPacketSendEvents.register(
                    eventPacketSend -> {
                        Packet packet = eventPacketSend.getPacket();
                        if (packet instanceof ServerboundAttackPacket serverboundAttackPacket) {
                            int i = serverboundAttackPacket.entityId();
                            Minecraft.getInstance().execute(() -> attacked(i));
                        } else if (packet
                                instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket) {
                            Minecraft.getInstance().execute(() -> used(serverboundUseItemOnPacket));
                        }
                    });
            PerPacketEvents.register(
                    eventPacketReceive -> {
                        Packet packet = eventPacketReceive.getPacket();
                        if (packet
                                instanceof
                                ClientboundDamageEventPacket clientboundDamageEventPacket) {
                            Minecraft.getInstance()
                                    .execute(() -> damaged(clientboundDamageEventPacket));
                        } else if (packet
                                instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
                            Minecraft.getInstance()
                                    .execute(() -> added(clientboundAddEntityPacket));
                        }
                    });
            PerAttackEvents.register(
                    eventStartAttack -> {
                        Minecraft minecraft = Minecraft.getInstance();
                        if (eventStartAttack.getPlayer() == minecraft.player
                                && eventStartAttack.getTarget() != null) {
                            attacked(eventStartAttack.getTarget().getId());
                        }
                    });
        }
    }

    public static KillCredit.Credit of(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (livingEntity != null && minecraft.player != null && livingEntity != minecraft.player) {
            long l = System.nanoTime();
            prune(l);
            KillCredit.Hit hit = (KillCredit.Hit) HITS.remove(livingEntity.getId());
            if (hit == null) {
                return null;
            }

            long m = l - hit.at;
            if (m > 5000000000L) {
                return null;
            }

            TAKEN.put(livingEntity.getId(), l);
            int i = m <= 1200000000L ? hit.cause : 3;

            float f =
                    switch (i) {
                        case 0 -> 0.4F;
                        case 1 -> 1.0F;
                        case 2 -> 0.55F;
                        default -> 0.0F;
                    };
            return new KillCredit.Credit(i, hit.sx, hit.sy, hit.sz, hit.dx, hit.dy, hit.dz, f);
        } else {
            return null;
        }
    }

    public static boolean mine(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (livingEntity != null && minecraft.player != null && livingEntity != minecraft.player) {
            long l = System.nanoTime();
            Long long1 = (Long) TAKEN.get(livingEntity.getId());
            if (long1 != null && l - long1 <= 5000000000L) {
                return true;
            }

            KillCredit.Hit hit = (KillCredit.Hit) HITS.get(livingEntity.getId());
            return hit != null && l - hit.at <= 5000000000L;
        } else {
            return false;
        }
    }

    private static void attacked(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            Entity entity = minecraft.level.getEntity(i);
            if (entity instanceof EndCrystal) {
                MINE.put(i, System.nanoTime());
            } else {
                if (entity instanceof LivingEntity livingEntity
                        && livingEntity != minecraft.player) {
                    melee(livingEntity);
                }
            }
        }
    }

    private static void melee(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 =
                livingEntity
                        .position()
                        .add(0.0, livingEntity.getBbHeight() * 0.5, 0.0)
                        .subtract(vec3);
        put(livingEntity.getId(), 0, vec3, vec31);
    }

    private static void used(ServerboundUseItemOnPacket serverboundUseItemOnPacket) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            try {
                BlockPos blockPos = serverboundUseItemOnPacket.hitResult().getBlockPos();
                BlockState blockState = minecraft.level.getBlockState(blockPos);
                ItemStack itemStack =
                        minecraft.player.getItemInHand(serverboundUseItemOnPacket.hand());
                long l = System.nanoTime();
                if (!(blockState.getBlock() instanceof RespawnAnchorBlock)
                        && !(blockState.getBlock() instanceof BedBlock)) {
                    if (!blockState.is(Blocks.TNT)
                            || !itemStack.is(Items.FLINT_AND_STEEL)
                                    && !itemStack.is(Items.FIRE_CHARGE)) {
                        if (itemStack.is(Items.TNT)
                                || itemStack.is(Items.TNT_MINECART)
                                || itemStack.is(Items.END_CRYSTAL)) {
                            BlockPos blockPos1 =
                                    itemStack.is(Items.TNT)
                                            ? blockPos.relative(
                                                    serverboundUseItemOnPacket
                                                            .hitResult()
                                                            .getDirection())
                                            : (itemStack.is(Items.END_CRYSTAL)
                                                    ? blockPos.above()
                                                    : blockPos);
                            long m = itemStack.is(Items.TNT) ? 30000000000L : 1500000000L;
                            SPOTS.add(
                                    new KillCredit.Spot(
                                            l + m,
                                            blockPos1.getX() + 0.5,
                                            blockPos1.getY(),
                                            blockPos1.getZ() + 0.5,
                                            true));
                        }
                    } else {
                        SPOTS.add(
                                new KillCredit.Spot(
                                        l + 1500000000L,
                                        blockPos.getX() + 0.5,
                                        blockPos.getY(),
                                        blockPos.getZ() + 0.5,
                                        true));
                    }
                } else {
                    SPOTS.add(
                            new KillCredit.Spot(
                                    l + 1500000000L,
                                    blockPos.getX() + 0.5,
                                    blockPos.getY() + 0.5,
                                    blockPos.getZ() + 0.5,
                                    false));
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private static void added(ClientboundAddEntityPacket clientboundAddEntityPacket) {
        var entityType = clientboundAddEntityPacket.getType();
        if (entityType == EntityTypes.END_CRYSTAL
                || entityType == EntityTypes.TNT
                || entityType == EntityTypes.TNT_MINECART) {
            long l = System.nanoTime();

            for (KillCredit.Spot spot : (Iterable<KillCredit.Spot>) SPOTS) {
                if (spot.tnt && spot.until >= l) {
                    double d = clientboundAddEntityPacket.getX() - spot.x;
                    double e = clientboundAddEntityPacket.getY() - spot.y;
                    double f = clientboundAddEntityPacket.getZ() - spot.z;
                    if (d * d + e * e + f * f < 2.5) {
                        MINE.put(clientboundAddEntityPacket.getId(), l);
                        return;
                    }
                }
            }
        }
    }

    private static void damaged(ClientboundDamageEventPacket clientboundDamageEventPacket) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            int i = minecraft.player.getId();
            if (clientboundDamageEventPacket.entityId() != i) {
                Entity entity = minecraft.level.getEntity(clientboundDamageEventPacket.entityId());
                if (entity instanceof LivingEntity) {
                    Entity entity1 =
                            clientboundDamageEventPacket.sourceDirectId() >= 0
                                    ? minecraft.level.getEntity(
                                            clientboundDamageEventPacket.sourceDirectId())
                                    : null;
                    boolean bl =
                            clientboundDamageEventPacket
                                    .sourceType()
                                    .is(DamageTypeTags.IS_EXPLOSION);
                    Vec3 vec3 = (Vec3) clientboundDamageEventPacket.sourcePosition().orElse(null);
                    boolean bl1 =
                            clientboundDamageEventPacket.sourceCauseId() == i
                                    || MINE.containsKey(
                                            clientboundDamageEventPacket.sourceDirectId());
                    if (!bl1
                            && clientboundDamageEventPacket
                                    .sourceType()
                                    .is(DamageTypes.BAD_RESPAWN_POINT)
                            && vec3 != null) {
                        long l = System.nanoTime();

                        for (KillCredit.Spot spot : (Iterable<KillCredit.Spot>) SPOTS) {
                            if (!spot.tnt && spot.until >= l) {
                                double d = vec3.x - spot.x;
                                double e = vec3.y - spot.y;
                                double f = vec3.z - spot.z;
                                if (d * d + e * e + f * f < 4.0) {
                                    bl1 = true;
                                    break;
                                }
                            }
                        }

                        bl = true;
                    }

                    if (bl1) {
                        Vec3 vec32 = entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
                        if (bl) {
                            Vec3 vec31 =
                                    vec3 != null
                                            ? vec3
                                            : (entity1 != null ? entity1.position() : vec32);
                            put(entity.getId(), 1, vec31, vec32.subtract(vec31));
                        } else if (!(entity1 instanceof Projectile)
                                && !clientboundDamageEventPacket
                                        .sourceType()
                                        .is(DamageTypeTags.IS_PROJECTILE)) {
                            Vec3 vec34 = minecraft.player.getEyePosition();
                            put(entity.getId(), 0, vec34, vec32.subtract(vec34));
                        } else {
                            Vec3 vec33 =
                                    entity1 != null
                                            ? entity1.position()
                                            : minecraft.player.getEyePosition();
                            Vec3 vec35 =
                                    entity1 != null
                                                    && entity1.getDeltaMovement().lengthSqr()
                                                            > 1.0E-4
                                            ? entity1.getDeltaMovement()
                                            : vec32.subtract(vec33);
                            put(entity.getId(), 2, vec33, vec35);
                        }
                    }
                }
            }
        }
    }

    private static void put(int i, int j, Vec3 vec3, Vec3 vec31) {
        double d = vec31.length();
        if (d < 1.0E-5) {
            vec31 = new Vec3(0.0, 0.3, 1.0);
            d = vec31.length();
        }

        HITS.put(
                i,
                new KillCredit.Hit(
                        System.nanoTime(),
                        j,
                        vec3.x,
                        vec3.y,
                        vec3.z,
                        vec31.x / d,
                        vec31.y / d,
                        vec31.z / d));
    }

    private static void prune(long l) {
        HITS.values().removeIf(hit -> l - hit.at > 5000000000L);
        SPOTS.removeIf(spot -> spot.until < l);
        MINE.values().removeIf(long1 -> l - long1 > 120000000000L);
        TAKEN.values().removeIf(long1 -> l - long1 > 5000000000L);
    }

    public static void clear() {
        HITS.clear();
        MINE.clear();
        SPOTS.clear();
        TAKEN.clear();
    }

    public record Credit(
            int cause,
            double sx,
            double sy,
            double sz,
            double dx,
            double dy,
            double dz,
            float push) {}

    private record Hit(
            long at, int cause, double sx, double sy, double sz, double dx, double dy, double dz) {}

    private record Spot(long until, double x, double y, double z, boolean tnt) {}
}
