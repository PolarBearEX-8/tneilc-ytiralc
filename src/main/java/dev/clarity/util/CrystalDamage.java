package dev.clarity.util;

import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Nums;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class CrystalDamage {
    private static final double POWER_DIAMETER = 12.0;

    private CrystalDamage() {}

    public static float worstCase(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity) {
        float f = damage(minecraft, vec3, livingEntity, Vec3.ZERO);
        if (f <= 0.0F) {
            return 0.0F;
        }

        double d = (livingEntity.getX() - livingEntity.xo) * 2.0;
        double e = (livingEntity.getZ() - livingEntity.zo) * 2.0;
        double g = Math.sqrt(d * d + e * e);
        if (g > 0.7) {
            d *= 0.7 / g;
            e *= 0.7 / g;
        }

        return d * d + e * e < 0.0025
                ? f
                : Math.max(f, damage(minecraft, vec3, livingEntity, new Vec3(d, 0.0, e)));
    }

    public static float damage(
            Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity, Vec3 vec31) {
        if (minecraft.level == null) {
            return 0.0F;
        }

        double d = livingEntity.position().add(vec31).distanceTo(vec3) / 12.0;
        if (d > 1.0) {
            return 0.0F;
        }

        double e =
                seenPercent(
                        minecraft, vec3, livingEntity.getBoundingBox().move(vec31), livingEntity);
        double f = (1.0 - d) * e;
        float g = (int) ((f * f + f) / 2.0 * 7.0 * 12.0 + 1.0);
        Difficulty difficulty = minecraft.level.getDifficulty();
        if (difficulty == Difficulty.PEACEFUL) {
            g = 0.0F;
        } else if (difficulty == Difficulty.EASY) {
            g = Math.min(g / 2.0F + 1.0F, g);
        } else if (difficulty == Difficulty.HARD) {
            g *= 1.5F;
        }

        float h = (float) livingEntity.getAttributeValue(Attributes.ARMOR);
        float i = (float) livingEntity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float j = 2.0F + i / 4.0F;
        float k = Nums.clamp(h - g / j, h * 0.2F, 20.0F);
        g *= 1.0F - k / 25.0F;
        g = protection(minecraft, livingEntity, g);
        return Math.max(0.0F, g);
    }

    private static float protection(Minecraft minecraft, LivingEntity livingEntity, float f) {
        try {
            for (MobEffectInstance mobEffectInstance : livingEntity.getActiveEffects()) {
                if (((MobEffect) mobEffectInstance.getEffect().value())
                        .getDescriptionId()
                        .endsWith("resistance")) {
                    int i = (mobEffectInstance.getAmplifier() + 1) * 5;
                    f *= Math.max(0, 25 - i) / 25.0F;
                }
            }
        } catch (Throwable throwable1) {
        }

        try {
            var registry =
                    minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Holder holder = (Holder) registry.get(Enchantments.PROTECTION).orElse(null);
            Holder holder1 = (Holder) registry.get(Enchantments.BLAST_PROTECTION).orElse(null);
            int j = 0;
            EquipmentSlot[] equipmentSlots =
                    new EquipmentSlot[] {
                        EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS,
                        EquipmentSlot.FEET
                    };

            for (EquipmentSlot equipmentSlot : equipmentSlots) {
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

        return f;
    }

    private static double seenPercent(
            Minecraft minecraft, Vec3 vec3, AABB aABB, LivingEntity livingEntity) {
        double d = 1.0 / ((aABB.maxX - aABB.minX) * 2.0 + 1.0);
        double e = 1.0 / ((aABB.maxY - aABB.minY) * 2.0 + 1.0);
        double f = 1.0 / ((aABB.maxZ - aABB.minZ) * 2.0 + 1.0);
        if (!(d < 0.0) && !(e < 0.0) && !(f < 0.0)) {
            double g = (1.0 - Math.floor(1.0 / d) * d) / 2.0;
            double h = (1.0 - Math.floor(1.0 / f) * f) / 2.0;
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
                        BlockHitResult blockHitResult =
                                minecraft.level.clip(
                                        new ClipContext(
                                                vec31,
                                                vec3,
                                                Block.COLLIDER,
                                                Fluid.NONE,
                                                livingEntity));
                        if (blockHitResult.getType() == Type.MISS) {
                            i++;
                        }

                        j++;
                    }
                }
            }

            return j == 0 ? 0.0 : (double) i / j;
        } else {
            return 0.0;
        }
    }
}
