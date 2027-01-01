package dev.clarity.util;

import net.minecraft.world.item.enchantment.Enchantment;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.compat.Nums;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Blast {
    private static final EquipmentSlot[] ARMOR =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private static final Map<Integer, Blast.Guard> GUARDS = new HashMap<>();

    private Blast() {}

    public static double exposure(
            Level level,
            Vec3 vec3,
            AABB aABB,
            LivingEntity livingEntity,
            BlockPos blockPos,
            BlockPos blockPos1) {
        double d = 1.0 / ((aABB.maxX - aABB.minX) * 2.0 + 1.0);
        double e = 1.0 / ((aABB.maxY - aABB.minY) * 2.0 + 1.0);
        double f = 1.0 / ((aABB.maxZ - aABB.minZ) * 2.0 + 1.0);
        double g = (1.0 - Math.floor(1.0 / d) * d) / 2.0;
        double h = (1.0 - Math.floor(1.0 / f) * f) / 2.0;
        CollisionContext collisionContext =
                livingEntity == null ? CollisionContext.empty() : CollisionContext.of(livingEntity);
        AABB aABB1 = blockPos1 == null ? null : new AABB(blockPos1);
        int i = 0;
        int j = 0;

        for (double k = 0.0; k <= 1.0; k += d) {
            for (double l = 0.0; l <= 1.0; l += e) {
                for (double m = 0.0; m <= 1.0; m += f) {
                    Vec3 vec31 =
                            new Vec3(
                                    Mth.lerp(k, aABB.minX, aABB.maxX) + g,
                                    Mth.lerp(l, aABB.minY, aABB.maxY),
                                    Mth.lerp(m, aABB.minZ, aABB.maxZ) + h);
                    j++;
                    if (aABB1 == null || !aABB1.clip(vec31, vec3).isPresent()) {
                        Boolean boolean_ =
                                (Boolean)
                                        BlockGetter.traverseBlocks(
                                                vec31,
                                                vec3,
                                                null,
                                                (object, blockPos3) -> {
                                                    if (blockPos3.equals(blockPos)) {
                                                        return null;
                                                    }

                                                    BlockState blockState =
                                                            level.getBlockState(blockPos3);
                                                    if (blockState.isAir()) {
                                                        return null;
                                                    }

                                                    VoxelShape voxelShape =
                                                            blockState.getCollisionShape(
                                                                    level,
                                                                    blockPos3,
                                                                    collisionContext);
                                                    return !voxelShape.isEmpty()
                                                                    && voxelShape.clip(
                                                                                    vec31, vec3,
                                                                                    blockPos3)
                                                                            != null
                                                            ? Boolean.TRUE
                                                            : null;
                                                },
                                                object -> Boolean.FALSE);
                        if (!boolean_) {
                            i++;
                        }
                    }
                }
            }
        }

        return j == 0 ? 0.0 : (double) i / j;
    }

    public static float raw(Vec3 vec3, float f, Vec3 vec31, double d) {
        double e = f * 2.0;
        double g = vec31.distanceTo(vec3) / e;
        if (g > 1.0) {
            return 0.0F;
        }

        double h = (1.0 - g) * d;
        return (int) ((h * h + h) / 2.0 * 7.0 * e + 1.0);
    }

    public static float damage(Minecraft minecraft, LivingEntity livingEntity, float f) {
        if (!(f <= 0.0F) && minecraft.level != null) {
            float g = f;
            if (livingEntity instanceof Player) {
                Difficulty difficulty = minecraft.level.getDifficulty();
                if (difficulty == Difficulty.PEACEFUL) {
                    return 0.0F;
                }

                if (difficulty == Difficulty.EASY) {
                    g = Math.min(g / 2.0F + 1.0F, g);
                } else if (difficulty == Difficulty.HARD) {
                    g *= 1.5F;
                }
            }

            Blast.Guard guard = guard(minecraft, livingEntity);
            g *=
                    1.0F
                            - Nums.clamp(
                                            guard.armor - g / (2.0F + guard.tough / 4.0F),
                                            guard.armor * 0.2F,
                                            20.0F)
                                    / 25.0F;
            return Math.max(0.0F, g * guard.rest);
        } else {
            return 0.0F;
        }
    }

    private static Blast.Guard guard(Minecraft minecraft, LivingEntity livingEntity) {
        int i = minecraft.player == null ? -1 : minecraft.player.tickCount;
        Blast.Guard guard = (Blast.Guard) GUARDS.get(livingEntity.getId());
        if (guard != null && guard.tick == i && i >= 0) {
            return guard;
        }

        if (GUARDS.size() > 64) {
            GUARDS.clear();
        }

        Blast.Guard guard1 = new Blast.Guard();
        guard1.tick = i;
        guard1.armor = (float) livingEntity.getAttributeValue(Attributes.ARMOR);
        guard1.tough = (float) livingEntity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float f = 1.0F;
        MobEffectInstance mobEffectInstance = livingEntity.getEffect(MobEffects.RESISTANCE);
        if (mobEffectInstance != null) {
            f *= Math.max(0, 25 - (mobEffectInstance.getAmplifier() + 1) * 5) / 25.0F;
        }

        try {
            var registry =
                    minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Holder holder = (Holder) registry.get(Enchantments.PROTECTION).orElse(null);
            Holder holder1 = (Holder) registry.get(Enchantments.BLAST_PROTECTION).orElse(null);
            int j = 0;

            for (EquipmentSlot equipmentSlot : ARMOR) {
                ItemStack itemStack = livingEntity.getItemBySlot(equipmentSlot);
                if (!itemStack.isEmpty()) {
                    if (holder != null) {
                        j += EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack);
                    }

                    if (holder1 != null) {
                        j += EnchantmentHelper.getItemEnchantmentLevel(holder1, itemStack) * 2;
                    }
                }
            }

            f *= 1.0F - Nums.clamp(j, 0, 20) / 25.0F;
        } catch (Throwable throwable) {
        }

        guard1.rest = f;
        GUARDS.put(livingEntity.getId(), guard1);
        return guard1;
    }

    public static float damageAt(
            Minecraft minecraft,
            LivingEntity livingEntity,
            Vec3 vec3,
            Vec3 vec31,
            float f,
            BlockPos blockPos,
            BlockPos blockPos1) {
        Vec3 vec32 = livingEntity.position().add(vec3);
        if (vec32.distanceTo(vec31) > f * 2.0) {
            return 0.0F;
        }

        double d =
                exposure(
                        minecraft.level,
                        vec31,
                        livingEntity.getBoundingBox().move(vec3),
                        livingEntity,
                        blockPos,
                        blockPos1);
        return damage(minecraft, livingEntity, raw(vec31, f, vec32, d));
    }

    public static float damageAt(
            Minecraft minecraft,
            LivingEntity livingEntity,
            Vec3 vec3,
            float f,
            BlockPos blockPos,
            BlockPos blockPos1) {
        if (livingEntity.position().distanceTo(vec3) > f * 2.0) {
            return 0.0F;
        }

        double d =
                exposure(
                        minecraft.level,
                        vec3,
                        livingEntity.getBoundingBox(),
                        livingEntity,
                        blockPos,
                        blockPos1);
        return damage(minecraft, livingEntity, raw(vec3, f, livingEntity.position(), d));
    }

    private static final class Guard {
        int tick;
        float armor;
        float tough;
        float rest;
    }
}
