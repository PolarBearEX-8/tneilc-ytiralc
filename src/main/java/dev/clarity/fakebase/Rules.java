package dev.clarity.fakebase;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import dev.clarity.compat.Moves;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Rules {
    private static final EquipmentSlot[] ARMOR =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private static final int MOST_UPDATES = 4096;
    private static final Map<String, Rules.Thrown> THROWN =
            Map.of(
                    "ender_pearl",
                    new Rules.Thrown("ender_pearl", 1.5F, 0.0F, "entity.ender_pearl.throw"),
                    "snowball",
                    new Rules.Thrown("snowball", 1.5F, 0.0F, "entity.snowball.throw"),
                    "egg",
                    new Rules.Thrown("egg", 1.5F, 0.0F, "entity.egg.throw"),
                    "experience_bottle",
                    new Rules.Thrown("experience_bottle", 0.7F, -20.0F, "entity.experience_bottle.throw"),
                    "splash_potion",
                    new Rules.Thrown("splash_potion", 0.5F, -20.0F, "entity.splash_potion.throw"),
                    "lingering_potion",
                    new Rules.Thrown("lingering_potion", 0.5F, -20.0F, "entity.lingering_potion.throw"),
                    "wind_charge",
                    new Rules.Thrown("wind_charge", 1.5F, 0.0F, "entity.wind_charge.throw"));
    private final FakeSurroundings base;
    private final Map<Entity, Rules.Flight> flights = new HashMap<>();
    private final Map<Holder, Object> before = new HashMap<>();
    private final ArrayDeque<BlockPos> changed = new ArrayDeque<>();
    private final ArrayDeque<Runnable> blasts = new ArrayDeque<>();
    private LocalPlayer owner;
    private float realHealth;
    private float realSaturation;
    private float realAbsorption;
    private float realProgress;
    private float tired;
    private float lastHurt;
    private int realFood;
    private int realLevel;
    private int realTotal;
    private int gliding;
    private int safe;
    private int regen;
    private int orbDelay;
    private double fell;
    private double lastY;
    private double lastX;
    private double lastZ;
    private double speed;
    private double burst = Double.NaN;
    private boolean wasGround;
    private boolean made;
    private List<ItemStack> grid = List.of();

    public Rules(FakeSurroundings fakeSurroundings) {
        this.base = fakeSurroundings;
    }

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    private static RandomSource rng() {
        return level().getRandom();
    }

    public static void sound(
            String string,
            double d,
            double e,
            double f,
            SoundSource soundSource,
            float g,
            float h) {
        SoundEvent soundEvent =
                (SoundEvent)
                        BuiltInRegistries.SOUND_EVENT.getValue(
                                Identifier.withDefaultNamespace(string));
        if (soundEvent != null) {
            level().playLocalSound(d, e, f, soundEvent, soundSource, g, h, false);
        }
    }

    private static void sound(
            String string, Entity entity, SoundSource soundSource, float f, float g) {
        sound(string, entity.getX(), entity.getY(), entity.getZ(), soundSource, f, g);
    }

    public void begin(LocalPlayer localPlayer) {
        this.owner = localPlayer;
        FoodData foodData = localPlayer.getFoodData();
        this.realHealth = localPlayer.getHealth();
        this.realFood = foodData.getFoodLevel();
        this.realSaturation = foodData.getSaturationLevel();
        this.realAbsorption = localPlayer.getAbsorptionAmount();
        this.realLevel = localPlayer.experienceLevel;
        this.realTotal = localPlayer.totalExperience;
        this.realProgress = localPlayer.experienceProgress;
        this.clear();
        this.rest(localPlayer);
        Drops.warm(level());
    }

    public void rest(LocalPlayer localPlayer) {
        localPlayer.resetFallDistance();
        this.fell = 0.0;
        this.speed = 0.0;
        this.gliding = 0;
        this.burst = Double.NaN;
        this.lastX = localPlayer.getX();
        this.lastY = localPlayer.getY();
        this.lastZ = localPlayer.getZ();
        this.wasGround = localPlayer.onGround();
    }

    public void end(LocalPlayer localPlayer) {
        if (localPlayer.isFallFlying()) {
            localPlayer.stopFallFlying();
        }

        for (Holder holder : new ArrayList<>(this.before.keySet())) {
            this.lift(localPlayer, holder);
        }

        if (this.owner == localPlayer) {
            localPlayer.setHealth(this.realHealth);
            localPlayer.setAbsorptionAmount(this.realAbsorption);
            localPlayer.getFoodData().setFoodLevel(this.realFood);
            localPlayer.getFoodData().setSaturation(this.realSaturation);
            localPlayer.setExperienceValues(this.realProgress, this.realTotal, this.realLevel);
            localPlayer.hurtTime = 0;
        }

        this.clear();
    }

    public void clear() {
        this.before.clear();
        this.reset();
        this.tired = this.lastHurt = 0.0F;
        this.safe = this.regen = this.orbDelay = 0;
        this.grid = List.of();
        this.made = false;
    }

    public void reset() {
        this.flights.clear();
        this.changed.clear();
        this.blasts.clear();
    }

    public boolean serverHealth(float f, int i, float g) {
        boolean bl = f < this.realHealth;
        this.realHealth = f;
        this.realFood = i;
        this.realSaturation = g;
        return bl;
    }

    public void serverExperience(float f, int i, int j) {
        this.realProgress = f;
        this.realTotal = i;
        this.realLevel = j;
    }

    public void touched(BlockPos blockPos) {
        if (this.changed.size() < 4096) {
            this.changed.add(blockPos.immutable());
        }
    }

    public void tick(LocalPlayer localPlayer) {
        if (this.safe > 0) {
            this.safe--;
        }

        if (this.orbDelay > 0) {
            this.orbDelay--;
        }

        if (!level().hasChunkAt(localPlayer.blockPosition())) {
            localPlayer.setPos(this.lastX, this.lastY, this.lastZ);
            localPlayer.setDeltaMovement(Vec3.ZERO);
        }

        this.glide(localPlayer);
        this.fall(localPlayer);
        this.hunger(localPlayer);
        this.effects(localPlayer);

        for (Entity entity : new ArrayList<>(this.flights.keySet())) {
            this.fly(localPlayer, entity, (Rules.Flight) this.flights.get(entity));
        }

        for (int i = this.blasts.size(); i > 0; i--) {
            ((Runnable) this.blasts.poll()).run();
        }

        this.settle();
        this.craft(localPlayer);
        this.lastX = localPlayer.getX();
        this.lastY = localPlayer.getY();
        this.lastZ = localPlayer.getZ();
        this.wasGround = localPlayer.onGround();
    }

    private void glide(LocalPlayer localPlayer) {
        if (!localPlayer.isFallFlying()) {
            this.gliding = 0;
            this.speed = 0.0;
        } else {
            EquipmentSlot equipmentSlot = null;

            for (EquipmentSlot equipmentSlot1 : EquipmentSlot.values()) {
                if (LivingEntity.canGlideUsing(
                        localPlayer.getItemBySlot(equipmentSlot1), equipmentSlot1)) {
                    equipmentSlot = equipmentSlot1;
                }
            }

            if (equipmentSlot != null
                    && !localPlayer.onGround()
                    && !localPlayer.isPassenger()
                    && !localPlayer.getAbilities().flying
                    && !localPlayer.hasEffect(MobEffects.LEVITATION)) {
                double d = localPlayer.getDeltaMovement().horizontalDistance();
                if (localPlayer.horizontalCollision) {
                    float f = (float) ((this.speed - d) * 10.0 - 3.0);
                    if (f > 0.0F) {
                        sound(
                                f > 4.0F ? "entity.player.big_fall" : "entity.player.small_fall",
                                localPlayer,
                                SoundSource.PLAYERS,
                                1.0F,
                                1.0F);
                        this.hurt(localPlayer, f, true, false, Float.NaN);
                    }
                }

                this.speed = d;
                if (++this.gliding % 20 == 0) {
                    this.wear(localPlayer, localPlayer.getItemBySlot(equipmentSlot), 1);
                }
            } else {
                localPlayer.stopFallFlying();
                this.gliding = 0;
            }
        }
    }

    private void fall(LocalPlayer localPlayer) {
        double d = localPlayer.fallDistance;
        if (localPlayer.isInWater() || localPlayer.getAbilities().mayfly) {
            this.burst = Double.NaN;
        } else if (localPlayer.onGround() && this.fell > 0.0 && d == 0.0) {
            double e = this.fell + Math.max(0.0, this.lastY - localPlayer.getY());
            if (!Double.isNaN(this.burst)) {
                e = Math.min(e, Math.max(0.0, this.burst - localPlayer.getY()));
            }

            BlockState blockState =
                    level().getBlockState(
                                    BlockPos.containing(
                                            localPlayer.getX(),
                                            localPlayer.getY() - 0.2,
                                            localPlayer.getZ()));
            float f =
                    blockState.is(Blocks.SLIME_BLOCK) && !localPlayer.isShiftKeyDown()
                            ? 0.0F
                            : (!blockState.is(Blocks.HAY_BLOCK)
                                            && !blockState.is(Blocks.HONEY_BLOCK)
                                    ? (blockState.is(BlockTags.BEDS) ? 0.5F : 1.0F)
                                    : 0.2F);
            int i =
                    Mth.floor(
                            (e
                                            + 1.0E-6
                                            - localPlayer.getAttributeValue(
                                                    Attributes.SAFE_FALL_DISTANCE))
                                    * f
                                    * localPlayer.getAttributeValue(
                                            Attributes.FALL_DAMAGE_MULTIPLIER));
            if (i > 0) {
                this.hurt(localPlayer, i, true, false, Float.NaN);
            }
        }

        if (localPlayer.onGround()) {
            this.burst = Double.NaN;
        }

        this.fell = d;
    }

    private void hunger(LocalPlayer localPlayer) {
        if (!localPlayer.getAbilities().invulnerable) {
            double d = localPlayer.getX() - this.lastX;
            double e = localPlayer.getZ() - this.lastZ;
            double f = Math.sqrt(d * d + e * e);
            if (f < 4.0) {
                if (localPlayer.isSwimming() || localPlayer.isInWater()) {
                    this.tired += (float) (0.01 * f);
                } else if (localPlayer.onGround() && localPlayer.isSprinting()) {
                    this.tired += (float) (0.1 * f);
                }

                if (this.wasGround
                        && !localPlayer.onGround()
                        && localPlayer.getY() - this.lastY > 0.3) {
                    this.tired = this.tired + (localPlayer.isSprinting() ? 0.2F : 0.05F);
                }
            }

            FoodData foodData = localPlayer.getFoodData();
            if (this.tired >= 4.0F) {
                this.tired -= 4.0F;
                if (foodData.getSaturationLevel() > 0.0F) {
                    foodData.setSaturation(Math.max(0.0F, foodData.getSaturationLevel() - 1.0F));
                } else if (level().getDifficulty() != Difficulty.PEACEFUL) {
                    foodData.setFoodLevel(Math.max(0, foodData.getFoodLevel() - 1));
                }
            }

            if (!(localPlayer.getHealth() >= localPlayer.getMaxHealth())
                    && foodData.getFoodLevel() >= 18) {
                this.regen++;
                if (foodData.getFoodLevel() >= 20 && foodData.getSaturationLevel() > 0.0F) {
                    if (this.regen < 10) {
                        return;
                    }

                    float g = Math.min(foodData.getSaturationLevel(), 6.0F);
                    localPlayer.heal(g / 6.0F);
                    this.tired += g;
                } else {
                    if (this.regen < 80) {
                        return;
                    }

                    localPlayer.heal(1.0F);
                    this.tired += 6.0F;
                }

                this.regen = 0;
            } else {
                this.regen = 0;
            }
        }
    }

    public void hurt(LocalPlayer localPlayer, float f, boolean bl, boolean bl1, float g) {
        if (!localPlayer.getAbilities().invulnerable
                && !(f <= 0.0F)
                && !(localPlayer.getHealth() <= 0.0F)) {
            float h = f;
            if (this.safe > 0) {
                if (f <= this.lastHurt) {
                    return;
                }

                f -= this.lastHurt;
            } else {
                this.safe = 10;
            }

            this.lastHurt = h;
            if (!bl) {
                float i = localPlayer.getArmorValue();
                float j = (float) localPlayer.getAttributeValue(Attributes.ARMOR_TOUGHNESS);

                for (EquipmentSlot equipmentSlot : ARMOR) {
                    ItemStack itemStack = localPlayer.getItemBySlot(equipmentSlot);
                    Equippable equippable = (Equippable) itemStack.get(DataComponents.EQUIPPABLE);
                    if (equippable != null && equippable.damageOnHurt()) {
                        this.wear(localPlayer, itemStack, Math.max(1, (int) (f / 4.0F)));
                    }
                }

                f *= 1.0F - Math.max(i / 5.0F, Math.min(20.0F, i - f / (2.0F + j / 4.0F))) / 25.0F;
            }

            MobEffectInstance mobEffectInstance = localPlayer.getEffect(MobEffects.RESISTANCE);
            if (mobEffectInstance != null) {
                f *= Math.max(0.0F, 1.0F - 0.2F * (mobEffectInstance.getAmplifier() + 1));
            }

            int k = 0;

            for (EquipmentSlot equipmentSlot1 : ARMOR) {
                ItemStack itemStack2 = localPlayer.getItemBySlot(equipmentSlot1);
                k +=
                        Drops.level(itemStack2, "protection")
                                + (bl1 ? 2 * Drops.level(itemStack2, "blast_protection") : 0)
                                + (bl ? 3 * Drops.level(itemStack2, "feather_falling") : 0);
            }

            f *= 1.0F - Math.min(20, k) / 25.0F;
            if (!(f <= 0.0F)) {
                this.tired += 0.1F;
                float l = Math.min(f, localPlayer.getAbsorptionAmount());
                localPlayer.setAbsorptionAmount(localPlayer.getAbsorptionAmount() - l);
                float m = localPlayer.getHealth() - (f - l);
                localPlayer.animateHurt(Float.isNaN(g) ? 0.0F : g);
                sound(
                        "entity.player.hurt",
                        localPlayer,
                        SoundSource.PLAYERS,
                        1.0F,
                        (rng().nextFloat() - rng().nextFloat()) * 0.2F + 1.0F);
                if (m > 0.0F) {
                    localPlayer.setHealth(m);
                } else {
                    localPlayer.setHealth(1.0F);

                    for (InteractionHand interactionHand : InteractionHand.values()) {
                        ItemStack itemStack1 = localPlayer.getItemInHand(interactionHand);
                        if (itemStack1.has(DataComponents.DEATH_PROTECTION)) {
                            Minecraft.getInstance()
                                    .getConnection()
                                    .handleEntityEvent(
                                            new ClientboundEntityEventPacket(
                                                    localPlayer, (byte) 35));
                            itemStack1.shrink(1);

                            for (Holder holder : new ArrayList<>(this.before.keySet())) {
                                this.lift(localPlayer, holder);
                            }

                            this.affect(
                                    localPlayer,
                                    new MobEffectInstance(MobEffects.REGENERATION, 900, 1),
                                    1.0);
                            this.affect(
                                    localPlayer,
                                    new MobEffectInstance(MobEffects.ABSORPTION, 100, 1),
                                    1.0);
                            this.affect(
                                    localPlayer,
                                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0),
                                    1.0);
                            return;
                        }
                    }
                }
            }
        }
    }

    public void wear(LocalPlayer localPlayer, ItemStack itemStack, int i) {
        if (itemStack.isDamageableItem() && !localPlayer.hasInfiniteMaterials()) {
            int j = Drops.level(itemStack, "unbreaking");
            Equippable equippable = (Equippable) itemStack.get(DataComponents.EQUIPPABLE);
            float f =
                    equippable != null && equippable.damageOnHurt()
                            ? 0.4F * j / (j + 1.0F)
                            : j / (j + 1.0F);
            int k = 0;

            for (int l = 0; l < i; l++) {
                if (j == 0 || rng().nextFloat() >= f) {
                    k++;
                }
            }

            if (k != 0) {
                if (itemStack.getDamageValue() + k < itemStack.getMaxDamage()) {
                    itemStack.setDamageValue(itemStack.getDamageValue() + k);
                } else {
                    sound(
                            "entity.item.break",
                            localPlayer,
                            SoundSource.PLAYERS,
                            0.8F,
                            0.8F + rng().nextFloat() * 0.4F);
                    itemStack.shrink(1);
                }
            }
        }
    }

    public void affect(LocalPlayer localPlayer, MobEffectInstance mobEffectInstance, double d) {
        var holder = mobEffectInstance.getEffect();
        int i = mobEffectInstance.getAmplifier();
        if (holder.is(MobEffects.INSTANT_HEALTH)) {
            localPlayer.heal((float) (d * (4 << i)));
        } else if (holder.is(MobEffects.INSTANT_DAMAGE)) {
            this.hurt(localPlayer, (float) (d * (6 << i)), true, false, Float.NaN);
        } else if (!((MobEffect) holder.value()).isInstantaneous()) {
            int j =
                    mobEffectInstance.isInfiniteDuration()
                            ? mobEffectInstance.getDuration()
                            : (int) (mobEffectInstance.getDuration() * d);
            if (mobEffectInstance.isInfiniteDuration() || j > 20) {
                if (!this.before.containsKey(holder)) {
                    MobEffectInstance mobEffectInstance1 = localPlayer.getEffect(holder);
                    this.before.put(
                            holder,
                            mobEffectInstance1 == null
                                    ? null
                                    : new MobEffectInstance(mobEffectInstance1));
                }

                localPlayer.addEffect(
                        new MobEffectInstance(
                                holder,
                                j,
                                i,
                                mobEffectInstance.isAmbient(),
                                mobEffectInstance.isVisible(),
                                mobEffectInstance.showIcon()));
                MobEffectInstance mobEffectInstance2 = localPlayer.getEffect(holder);
                if (mobEffectInstance2 != null) {
                    ((MobEffect) holder.value())
                            .addAttributeModifiers(
                                    localPlayer.getAttributes(), mobEffectInstance2.getAmplifier());
                    if (holder.is(MobEffects.ABSORPTION)) {
                        localPlayer.setAbsorptionAmount(
                                Math.max(localPlayer.getAbsorptionAmount(), 4 * (i + 1)));
                    }
                }
            }
        }
    }

    private void lift(LocalPlayer localPlayer, Holder holder) {
        MobEffectInstance mobEffectInstance = (MobEffectInstance) this.before.remove(holder);
        localPlayer.removeEffectNoUpdate(holder);
        ((MobEffect) holder.value()).removeAttributeModifiers(localPlayer.getAttributes());
        if (holder.is(MobEffects.ABSORPTION)) {
            localPlayer.setAbsorptionAmount(0.0F);
        }

        if (mobEffectInstance != null) {
            localPlayer.addEffect(mobEffectInstance);
            ((MobEffect) holder.value())
                    .addAttributeModifiers(
                            localPlayer.getAttributes(), mobEffectInstance.getAmplifier());
        }
    }

    private void effects(LocalPlayer localPlayer) {
        for (Holder holder : new ArrayList<>(this.before.keySet())) {
            MobEffectInstance mobEffectInstance = localPlayer.getEffect(holder);
            if (mobEffectInstance != null
                    && (mobEffectInstance.isInfiniteDuration()
                            || mobEffectInstance.getDuration() > 1)) {
                int i =
                        holder.is(MobEffects.REGENERATION)
                                ? 50 >> mobEffectInstance.getAmplifier()
                                : (holder.is(MobEffects.POISON)
                                        ? 25 >> mobEffectInstance.getAmplifier()
                                        : -1);
                if (i >= 0 && (i <= 0 || mobEffectInstance.getDuration() % i == 0)) {
                    if (holder.is(MobEffects.REGENERATION)) {
                        localPlayer.heal(1.0F);
                    } else if (localPlayer.getHealth() > 1.0F) {
                        this.hurt(localPlayer, 1.0F, true, false, Float.NaN);
                    }
                }
            } else {
                this.lift(localPlayer, holder);
            }
        }
    }

    public void finish(LocalPlayer localPlayer, ItemStack itemStack) {
        PotionContents potionContents =
                (PotionContents) itemStack.get(DataComponents.POTION_CONTENTS);
        Consumable consumable = (Consumable) itemStack.get(DataComponents.CONSUMABLE);
        if (potionContents != null) {
            for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                this.affect(localPlayer, mobEffectInstance, 1.0);
            }
        }

        if (consumable != null) {
            for (ConsumeEffect consumeEffect : consumable.onConsumeEffects()) {
                if (consumeEffect
                                instanceof
                                ApplyStatusEffectsConsumeEffect applyStatusEffectsConsumeEffect
                        && rng().nextFloat() < applyStatusEffectsConsumeEffect.probability()) {
                    for (MobEffectInstance mobEffectInstance1 :
                            applyStatusEffectsConsumeEffect.effects()) {
                        this.affect(localPlayer, mobEffectInstance1, 1.0);
                    }
                }

                if (consumeEffect instanceof ClearAllStatusEffectsConsumeEffect) {
                    for (Holder holder : new ArrayList<>(this.before.keySet())) {
                        this.lift(localPlayer, holder);
                    }
                }
            }
        }

        if (itemStack.is(Items.CHORUS_FRUIT)) {
            for (int i = 0; i < 16; i++) {
                BlockPos blockPos =
                        BlockPos.containing(
                                localPlayer.getX() + (rng().nextDouble() - 0.5) * 16.0,
                                localPlayer.getY() + rng().nextInt(16) - 8.0,
                                localPlayer.getZ() + (rng().nextDouble() - 0.5) * 16.0);

                while (blockPos.getY() > level().getMinY()
                        && !Moves.blocksMotion(level().getBlockState(blockPos.below()))) {
                    blockPos = blockPos.below();
                }

                Vec3 vec3 = Vec3.atBottomCenterOf(blockPos);
                if (level().noCollision(
                                        localPlayer,
                                        localPlayer
                                                .getBoundingBox()
                                                .move(vec3.subtract(localPlayer.position())))
                        && level().getFluidState(blockPos).isEmpty()) {
                    this.jump(localPlayer, vec3, "item.chorus_fruit.teleport");
                    break;
                }
            }
        }
    }

    private void jump(LocalPlayer localPlayer, Vec3 vec3, String string) {
        localPlayer.setPos(vec3.x, vec3.y, vec3.z);
        localPlayer.setOldPosAndRot();
        localPlayer.setDeltaMovement(Vec3.ZERO);
        localPlayer.resetFallDistance();
        this.rest(localPlayer);
        sound(string, localPlayer, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static String id(ItemStack itemStack) {
        return BuiltInRegistries.ITEM.getKey(itemStack.getItem()).getPath();
    }

    private static void spend(LocalPlayer localPlayer, InteractionHand interactionHand) {
        if (!localPlayer.hasInfiniteMaterials()) {
            localPlayer.getItemInHand(interactionHand).shrink(1);
        }
    }

    private static void boom(FireworkRocketEntity fireworkRocketEntity) {
        fireworkRocketEntity.handleEntityEvent((byte) 17);
    }

    private void rocket(FireworkRocketEntity fireworkRocketEntity, ItemStack itemStack) {
        Fireworks fireworks = (Fireworks) itemStack.get(DataComponents.FIREWORKS);
        int i =
                10 * (1 + (fireworks == null ? 0 : fireworks.flightDuration()))
                        + rng().nextInt(6)
                        + rng().nextInt(7);
        this.base.add(fireworkRocketEntity);
        this.flights.put(
                fireworkRocketEntity,
                new Rules.Flight("rocket", itemStack, fireworkRocketEntity.position(), i));
        sound("entity.firework_rocket.launch", fireworkRocketEntity, SoundSource.AMBIENT, 3.0F, 1.0F);
    }

    public void used(
            LocalPlayer localPlayer,
            InteractionHand interactionHand,
            ItemStack itemStack,
            boolean bl) {
        if (!bl && !itemStack.isEmpty()) {
            if (!itemStack.is(Items.FIREWORK_ROCKET)) {
                ChargedProjectiles chargedProjectiles =
                        (ChargedProjectiles) itemStack.get(DataComponents.CHARGED_PROJECTILES);
                if (itemStack.getItem() instanceof CrossbowItem
                        && chargedProjectiles != null
                        && !chargedProjectiles.isEmpty()) {
                    ItemStack itemStack1 = localPlayer.getItemInHand(interactionHand);
                    float f = Drops.level(itemStack, "multishot") > 0 ? -10.0F : 0.0F;

                    do {
                        this.arrow(localPlayer, 3.15F, f, true, itemStack);
                        f += 10.0F;
                    } while (f <= 10.0F && Drops.level(itemStack, "multishot") > 0);

                    itemStack1.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
                    this.wear(localPlayer, itemStack1, 1);
                    sound(
                            "item.crossbow.shoot",
                            localPlayer,
                            SoundSource.PLAYERS,
                            1.0F,
                            1.0F / (rng().nextFloat() * 0.5F + 1.8F) + 0.53F);
                } else {
                    Rules.Thrown thrown = (Rules.Thrown) THROWN.get(id(itemStack));
                    if (thrown != null
                            && this.base.create(thrown.entity) instanceof Projectile projectile) {
                        ItemStack itemStack2 = itemStack.copyWithCount(1);
                        if (projectile instanceof ThrowableItemProjectile throwableItemProjectile) {
                            throwableItemProjectile.setItem(itemStack2);
                        }

                        projectile.setPos(
                                localPlayer.getX(),
                                localPlayer.getEyeY()
                                        - (thrown.entity.equals("wind_charge") ? 0.0 : 0.1),
                                localPlayer.getZ());
                        this.launch(
                                localPlayer,
                                projectile,
                                localPlayer.getYRot(),
                                thrown.lift,
                                thrown.power);
                        this.flights.put(
                                projectile,
                                new Rules.Flight(
                                        thrown.entity, itemStack2, projectile.position(), 1200));
                        sound(
                                thrown.sound,
                                localPlayer,
                                SoundSource.PLAYERS,
                                0.5F,
                                0.4F / (rng().nextFloat() * 0.4F + 0.8F));
                    }
                }
            } else if (localPlayer.isFallFlying()) {
                this.rocket(
                        new FireworkRocketEntity(level(), itemStack.copyWithCount(1), localPlayer),
                        itemStack.copyWithCount(1));
                spend(localPlayer, interactionHand);
            }
        }
    }

    private void launch(LocalPlayer localPlayer, Projectile projectile, float f, float g, float h) {
        projectile.setOwner(localPlayer);
        projectile.shootFromRotation(localPlayer, localPlayer.getXRot(), f, g, h, 1.0F);
        this.base.add(projectile);
    }

    private void arrow(LocalPlayer localPlayer, float f, float g, boolean bl, ItemStack itemStack) {
        if (this.base.create("arrow") instanceof AbstractArrow abstractArrow) {
            abstractArrow.setPos(
                    localPlayer.getX(), localPlayer.getEyeY() - 0.1, localPlayer.getZ());
            abstractArrow.setCritArrow(bl);
            this.launch(localPlayer, abstractArrow, localPlayer.getYRot() + g, 0.0F, f);
            Rules.Flight flight =
                    new Rules.Flight(
                            "arrow", new ItemStack(Items.ARROW), abstractArrow.position(), 1200);
            int i = Drops.level(itemStack, "power");
            flight.damage = 2.0F + (i > 0 ? 0.5F * i + 0.5F : 0.0F);
            this.flights.put(abstractArrow, flight);
        }
    }

    public void release(LocalPlayer localPlayer) {
        if (localPlayer.isUsingItem()) {
            ItemStack itemStack = localPlayer.getUseItem();
            ItemStack itemStack1 = localPlayer.getProjectile(itemStack);
            boolean bl = localPlayer.hasInfiniteMaterials();
            if (itemStack.getItem() instanceof CrossbowItem) {
                if (CrossbowItem.isCharged(itemStack) && !bl) {
                    itemStack1.shrink(1);
                }
            } else if (itemStack.getItem() instanceof BowItem && !itemStack1.isEmpty()) {
                float f = BowItem.getPowerForTime(localPlayer.getTicksUsingItem());
                if (!(f < 0.1F)) {
                    this.arrow(localPlayer, f * 3.0F, 0.0F, f >= 1.0F, itemStack);
                    sound(
                            "entity.arrow.shoot",
                            localPlayer,
                            SoundSource.PLAYERS,
                            1.0F,
                            1.0F / (rng().nextFloat() * 0.4F + 1.2F) + f * 0.5F);
                    this.wear(localPlayer, itemStack, 1);
                    if (!bl
                            && (Drops.level(itemStack, "infinity") <= 0
                                    || !itemStack1.is(Items.ARROW))
                            && itemStack1.getCount() > 1) {
                        itemStack1.shrink(1);
                    }
                }
            }
        }
    }

    public void usedOn(
            LocalPlayer localPlayer,
            InteractionHand interactionHand,
            BlockHitResult blockHitResult,
            ItemStack itemStack,
            BlockState blockState) {
        ClientLevel clientLevel = level();
        BlockPos blockPos = blockHitResult.getBlockPos();
        BlockState blockState1 = clientLevel.getBlockState(blockPos);
        if (blockState != null
                && blockState1.is(Blocks.RESPAWN_ANCHOR)
                && blockState.is(Blocks.RESPAWN_ANCHOR)
                && (Integer) blockState1.getValue(RespawnAnchorBlock.CHARGE)
                        > (Integer) blockState.getValue(RespawnAnchorBlock.CHARGE)) {
            sound(
                    "block.respawn_anchor.charge",
                    blockPos.getX() + 0.5,
                    blockPos.getY() + 0.5,
                    blockPos.getZ() + 0.5,
                    SoundSource.BLOCKS,
                    1.0F,
                    1.0F);
        } else if (!itemStack.isEmpty() && blockState == blockState1) {
            Direction direction = blockHitResult.getDirection();
            BlockPos blockPos1 = blockPos.relative(direction);
            boolean bl =
                    localPlayer.hasInfiniteMaterials()
                            || localPlayer.getItemInHand(interactionHand).getCount()
                                    < itemStack.getCount();
            if (itemStack.is(Items.FIREWORK_ROCKET) && !localPlayer.isFallFlying()) {
                Vec3 vec3 = blockHitResult.getLocation();
                this.rocket(
                        new FireworkRocketEntity(
                                clientLevel,
                                localPlayer,
                                vec3.x + direction.getStepX() * 0.15,
                                vec3.y + direction.getStepY() * 0.15,
                                vec3.z + direction.getStepZ() * 0.15,
                                itemStack.copyWithCount(1)),
                        itemStack.copyWithCount(1));
                spend(localPlayer, interactionHand);
            } else if (itemStack.is(Items.END_CRYSTAL)
                    && bl
                    && (blockState1.is(Blocks.OBSIDIAN) || blockState1.is(Blocks.BEDROCK))) {
                BlockPos blockPos3 = blockPos.above();
                if (!clientLevel.isEmptyBlock(blockPos3)
                        || !clientLevel
                                .getEntities(null, new AABB(blockPos3).expandTowards(0.0, 1.0, 0.0))
                                .isEmpty()) {
                    return;
                }

                EndCrystal endCrystal =
                        new EndCrystal(
                                clientLevel,
                                blockPos3.getX() + 0.5,
                                blockPos3.getY(),
                                blockPos3.getZ() + 0.5);
                endCrystal.setShowBottom(false);
                this.base.add(endCrystal);
            } else if (itemStack.is(Items.ARMOR_STAND)
                    && bl
                    && this.base.create("armor_stand") instanceof ArmorStand armorStand) {
                BlockPos blockPos2 = blockState1.canBeReplaced() ? blockPos : blockPos1;
                armorStand.snapTo(
                        blockPos2.getX() + 0.5,
                        blockPos2.getY(),
                        blockPos2.getZ() + 0.5,
                        Mth.floor((Mth.wrapDegrees(localPlayer.getYRot() - 180.0F) + 22.5F) / 45.0F)
                                * 45.0F,
                        0.0F);
                armorStand.yBodyRot =
                        armorStand.yBodyRotO =
                                armorStand.yHeadRot = armorStand.yHeadRotO = armorStand.getYRot();
                this.base.add(armorStand);
                sound("entity.armor_stand.place", armorStand, SoundSource.BLOCKS, 0.75F, 0.8F);
            } else if ((itemStack.is(Items.ITEM_FRAME) || itemStack.is(Items.GLOW_ITEM_FRAME))
                    && bl) {
                ItemFrame object =
                        itemStack.is(Items.ITEM_FRAME)
                                ? new ItemFrame(clientLevel, blockPos1, direction)
                                : new GlowItemFrame(clientLevel, blockPos1, direction);
                if (!object.survives()) {
                    return;
                }

                this.base.add((Entity) object);
                sound("entity.item_frame.place", (Entity) object, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
    }

    public boolean press(
            LocalPlayer localPlayer, InteractionHand interactionHand, BlockPos blockPos) {
        ClientLevel clientLevel = level();
        BlockState blockState = clientLevel.getBlockState(blockPos);
        ItemStack itemStack = localPlayer.getItemInHand(interactionHand);
        if (blockState.is(Blocks.RESPAWN_ANCHOR)) {
            int i = (Integer) blockState.getValue(RespawnAnchorBlock.CHARGE);
            if (i != 0
                    && (i >= 4
                            || !localPlayer.getMainHandItem().is(Items.GLOWSTONE)
                                    && !localPlayer.getOffhandItem().is(Items.GLOWSTONE))) {
                if (clientLevel.dimension() == Level.NETHER) {
                    sound(
                            "block.respawn_anchor.set_spawn",
                            blockPos.getX() + 0.5,
                            blockPos.getY() + 0.5,
                            blockPos.getZ() + 0.5,
                            SoundSource.BLOCKS,
                            1.0F,
                            1.0F);
                    return true;
                } else {
                    clientLevel.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
                    this.explode(localPlayer, Vec3.atCenterOf(blockPos), 5.0F, true);
                    return true;
                }
            } else {
                return false;
            }
        } else if (blockState.is(Blocks.TNT)
                && (itemStack.is(Items.FLINT_AND_STEEL) || itemStack.is(Items.FIRE_CHARGE))) {
            clientLevel.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 11);
            if (itemStack.is(Items.FLINT_AND_STEEL)) {
                this.wear(localPlayer, itemStack, 1);
            } else {
                spend(localPlayer, interactionHand);
            }

            this.prime(blockPos, 80);
            return true;
        } else {
            return false;
        }
    }

    private void prime(BlockPos blockPos, int i) {
        if (this.base.create("tnt") instanceof PrimedTnt primedTnt) {
            primedTnt.setPos(blockPos.getX() + 0.5, blockPos.getY(), blockPos.getZ() + 0.5);
            double d = rng().nextDouble() * Math.PI * 2.0;
            primedTnt.setDeltaMovement(-Math.sin(d) * 0.02, 0.2, -Math.cos(d) * 0.02);
            primedTnt.setFuse(i + 5);
            this.base.add(primedTnt);
            this.flights.put(
                    primedTnt,
                    new Rules.Flight("tnt", ItemStack.EMPTY, primedTnt.position(), i));
            sound("entity.tnt.primed", primedTnt, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    private void fly(LocalPlayer localPlayer, Entity entity, Rules.Flight flight) {
        if (entity.isRemoved()) {
            this.flights.remove(entity);
        } else {
            flight.age++;
            Vec3 vec3 = entity.position();
            if (entity instanceof FireworkRocketEntity fireworkRocketEntity) {
                if (flight.age > flight.life) {
                    boom(fireworkRocketEntity);
                    this.drop(entity);
                }
            } else if (flight.kind.equals("tnt")) {
                if (flight.age >= flight.life) {
                    this.drop(entity);
                    this.explode(localPlayer, vec3.add(0.0, 0.06125, 0.0), 4.0F, false);
                }
            } else if (entity instanceof FallingBlockEntity fallingBlockEntity) {
                this.land(fallingBlockEntity, flight);
            } else if (flight.age <= flight.life && !(vec3.y < level().getMinY() - 64)) {
                if (flight.done) {
                    if (flight.age > 7
                            && localPlayer
                                    .getBoundingBox()
                                    .inflate(1.0, 0.5, 1.0)
                                    .intersects(entity.getBoundingBox())
                            && (localPlayer.hasInfiniteMaterials()
                                    || localPlayer.getInventory().add(flight.stack))) {
                        this.take(localPlayer, entity, 1);
                        this.drop(entity);
                    }
                } else {
                    Vec3 vec31 = vec3.subtract(flight.from);
                    Vec3 vec32 =
                            vec31.lengthSqr() < 1.0E-8
                                    ? vec3
                                    : vec3.add(vec31.normalize().scale(0.08));
                    LivingEntity livingEntity = null;

                    for (Entity entity1 : this.base.things()) {
                        if (entity1 instanceof LivingEntity livingEntity1
                                && !(entity1 instanceof ArmorStand)
                                && (livingEntity1.getBoundingBox().inflate(0.3).contains(vec3)
                                        || livingEntity1
                                                .getBoundingBox()
                                                .inflate(0.3)
                                                .clip(flight.from, vec32)
                                                .isPresent())) {
                            livingEntity = livingEntity1;
                        }
                    }

                    BlockHitResult blockHitResult =
                            level().clip(
                                            new ClipContext(
                                                    flight.from,
                                                    vec32,
                                                    Block.COLLIDER,
                                                    Fluid.NONE,
                                                    entity));
                    boolean bl = livingEntity != null || blockHitResult.getType() != Type.MISS;
                    if (flight.kind.equals("arrow")) {
                        if (livingEntity != null) {
                            this.base.strike(
                                    localPlayer,
                                    livingEntity,
                                    (float)
                                            Math.ceil(
                                                    Math.max(
                                                                    vec31.length(),
                                                                    entity.getDeltaMovement()
                                                                            .length())
                                                            * flight.damage));
                            sound("entity.arrow.hit_player", localPlayer, SoundSource.PLAYERS, 0.18F, 0.45F);
                            this.drop(entity);
                        } else if (bl) {
                            flight.done = true;
                            flight.age = 0;
                        }

                        flight.from = vec3;
                    } else if (!bl) {
                        flight.from = vec3;
                    } else {
                        Vec3 vec33 =
                                blockHitResult.getType() != Type.MISS
                                        ? blockHitResult.getLocation()
                                        : vec3;
                        this.drop(entity);
                        this.burst(localPlayer, flight, vec33, livingEntity);
                    }
                }
            } else {
                this.drop(entity);
            }
        }
    }

    private void burst(
            LocalPlayer localPlayer, Rules.Flight flight, Vec3 vec3, LivingEntity livingEntity) {
        ClientLevel clientLevel = level();
        BlockPos blockPos = BlockPos.containing(vec3);
        switch (flight.kind) {
            case "ender_pearl":
                if (localPlayer.isFallFlying()) {
                    localPlayer.stopFallFlying();
                }

                this.jump(localPlayer, flight.from, "entity.player.teleport");
                this.hurt(localPlayer, 5.0F, true, false, Float.NaN);
                break;
            case "experience_bottle":
                clientLevel.levelEvent(2002, blockPos, -13083194);
                this.orbs(vec3, 3 + rng().nextInt(5) + rng().nextInt(5));
                break;
            case "splash_potion", "lingering_potion":
                PotionContents potionContents =
                        (PotionContents)
                                flight.stack.getOrDefault(
                                        DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                boolean bl = false;

                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    bl |= ((MobEffect) mobEffectInstance.getEffect().value()).isInstantaneous();
                }

                clientLevel.levelEvent(bl ? 2007 : 2002, blockPos, potionContents.getColor());
                double e = Math.sqrt(localPlayer.distanceToSqr(vec3));
                if (e < 4.0) {
                    for (MobEffectInstance mobEffectInstance1 : potionContents.getAllEffects()) {
                        this.affect(localPlayer, mobEffectInstance1, 1.0 - e / 4.0);
                    }
                }
                break;
            case "wind_charge":
                clientLevel.addParticle(
                        ParticleTypes.GUST_EMITTER_SMALL, vec3.x, vec3.y, vec3.z, 1.0, 0.0, 0.0);
                sound(
                        "entity.wind_charge.wind_burst",
                        vec3.x,
                        vec3.y,
                        vec3.z,
                        SoundSource.BLOCKS,
                        4.0F,
                        (1.0F + (rng().nextFloat() - rng().nextFloat()) * 0.2F) * 0.7F);
                double d = Math.sqrt(localPlayer.distanceToSqr(vec3)) / 2.4;
                if (d <= 1.0) {
                    localPlayer.push(
                            localPlayer
                                    .getEyePosition()
                                    .subtract(vec3)
                                    .normalize()
                                    .scale(
                                            (1.0 - d)
                                                    * ServerExplosion.getSeenPercent(
                                                            vec3, localPlayer)
                                                    * 1.22));
                    this.burst = localPlayer.getY();
                }

                if (livingEntity != null) {
                    this.base.strike(localPlayer, livingEntity, 1.0F);
                }
                break;
            case "snowball", "egg":
                ItemParticleOption itemParticleOption =
                        new ItemParticleOption(
                                ParticleTypes.ITEM,
                                ItemStackTemplate.fromNonEmptyStack(flight.stack));

                for (int i = 0; i < 8; i++) {
                    clientLevel.addParticle(
                            itemParticleOption,
                            vec3.x,
                            vec3.y,
                            vec3.z,
                            (rng().nextFloat() - 0.5) * 0.08,
                            (rng().nextFloat() - 0.5) * 0.08,
                            (rng().nextFloat() - 0.5) * 0.08);
                }

            default:
                break;
        }
    }

    private void drop(Entity entity) {
        this.flights.remove(entity);
        this.base.gone(entity);
    }

    public void take(LocalPlayer localPlayer, Entity entity, int i) {
        Minecraft.getInstance()
                .getConnection()
                .handleTakeItemEntity(
                        new ClientboundTakeItemEntityPacket(
                                entity.getId(), localPlayer.getId(), i));
    }

    public void orbs(Vec3 vec3, int i) {
        while (i > 0) {
            int j = ExperienceOrb.getExperienceValue(i);
            i -= j;
            ExperienceOrb experienceOrb = new ExperienceOrb(level(), vec3.x, vec3.y, vec3.z, j);
            experienceOrb.setDeltaMovement(
                    (rng().nextDouble() * 0.2 - 0.1) * 2.0,
                    rng().nextDouble() * 0.4,
                    (rng().nextDouble() * 0.2 - 0.1) * 2.0);
            this.base.add(experienceOrb);
        }
    }

    public void orb(LocalPlayer localPlayer, ExperienceOrb experienceOrb) {
        if (this.orbDelay <= 0
                && localPlayer
                        .getBoundingBox()
                        .inflate(1.0, 0.5, 1.0)
                        .intersects(experienceOrb.getBoundingBox())) {
            this.orbDelay = 2;
            this.take(localPlayer, experienceOrb, 1);
            this.base.gone(experienceOrb);
            int i = experienceOrb.getValue();
            ArrayList<ItemStack> arrayList = new ArrayList<>();

            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                ItemStack itemStack = localPlayer.getItemBySlot(equipmentSlot);
                if (itemStack.isDamaged() && Drops.level(itemStack, "mending") > 0) {
                    arrayList.add(itemStack);
                }
            }

            if (!arrayList.isEmpty()) {
                ItemStack itemStack1 = (ItemStack) arrayList.get(rng().nextInt(arrayList.size()));
                int k = Math.min(i * 2, itemStack1.getDamageValue());
                itemStack1.setDamageValue(itemStack1.getDamageValue() - k);
                i -= k / 2;
            }

            int j = localPlayer.experienceLevel;
            if (i > 0) {
                localPlayer.giveExperiencePoints(i);
            }

            if (localPlayer.experienceLevel / 5 > j / 5) {
                sound(
                        "entity.player.levelup",
                        localPlayer,
                        SoundSource.PLAYERS,
                        Math.min(1.0F, localPlayer.experienceLevel / 30.0F) * 0.75F,
                        1.0F);
            }
        }
    }

    public static int worth(BlockState blockState) {
        String string =
                BuiltInRegistries.BLOCK
                        .getKey(blockState.getBlock())
                        .getPath()
                        .replace("deepslate_", "");

        int[] i =
                switch (string) {
                    case "coal_ore" ->
                            new int[] {0, 2};
                    case "diamond_ore", "emerald_ore" ->
                            new int[] {3, 7};
                    case "lapis_ore", "nether_quartz_ore" ->
                            new int[] {2, 5};
                    case "redstone_ore" ->
                            new int[] {1, 5};
                    case "nether_gold_ore" ->
                            new int[] {0, 1};
                    case "spawner" ->
                            new int[] {15, 43};
                    case "sculk" ->
                            new int[] {1, 1};
                    case "sculk_sensor", "sculk_shrieker", "sculk_catalyst", "calibrated_sculk_sensor" ->
                            new int[] {5, 5};
                    default -> new int[] {0, 0};
                };
        return i[0] + rng().nextInt(i[1] - i[0] + 1);
    }

    public void explode(LocalPlayer localPlayer, Vec3 vec3, float f, boolean bl) {
        ClientLevel clientLevel = level();
        RandomSource randomSource = rng();
        clientLevel.addParticle(
                ParticleTypes.EXPLOSION_EMITTER, vec3.x, vec3.y, vec3.z, 1.0, 0.0, 0.0);
        sound(
                "entity.generic.explode",
                vec3.x,
                vec3.y,
                vec3.z,
                SoundSource.BLOCKS,
                4.0F,
                (1.0F + (randomSource.nextFloat() - randomSource.nextFloat()) * 0.2F) * 0.7F);
        LinkedHashSet<BlockPos> linkedHashSet = new LinkedHashSet<>();

        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                for (int k = 0; k < 16; k++) {
                    if (i == 0 || i == 15 || j == 0 || j == 15 || k == 0 || k == 15) {
                        Vec3 vec31 =
                                new Vec3(i / 7.5 - 1.0, j / 7.5 - 1.0, k / 7.5 - 1.0)
                                        .normalize()
                                        .scale(0.3);
                        Vec3 vec32 = vec3;

                        for (float g = f * (0.7F + randomSource.nextFloat() * 0.6F);
                                g > 0.0F;
                                vec32 = vec32.add(vec31)) {
                            BlockPos blockPos = BlockPos.containing(vec32);
                            if (blockPos.getY() < clientLevel.getMinY()
                                    || blockPos.getY() > clientLevel.getMaxY()) {
                                break;
                            }

                            BlockState blockState = clientLevel.getBlockState(blockPos);
                            if (!blockState.isAir()) {
                                g -=
                                        (Math.max(
                                                                blockState
                                                                        .getBlock()
                                                                        .getExplosionResistance(),
                                                                blockState.getFluidState().isEmpty()
                                                                        ? 0.0F
                                                                        : 100.0F)
                                                        + 0.3F)
                                                * 0.3F;
                                if (g > 0.0F) {
                                    linkedHashSet.add(blockPos);
                                }
                            }

                            g -= 0.225F;
                        }
                    }
                }
            }
        }

        float h = f * 2.0F;
        double d = Math.sqrt(localPlayer.distanceToSqr(vec3)) / h;
        if (d <= 1.0) {
            float m = ServerExplosion.getSeenPercent(vec3, localPlayer);
            double e = (1.0 - d) * m;
            float p = (float) ((e * e + e) / 2.0 * 7.0 * h + 1.0);

            p =
                    switch (clientLevel.getDifficulty()) {
                        case PEACEFUL -> 0.0F;
                        case EASY -> Math.min(p / 2.0F + 1.0F, p);
                        case HARD -> p * 1.5F;
                        default -> p;
                    };
            this.hurt(
                    localPlayer,
                    p,
                    false,
                    true,
                    (float)
                                    Math.toDegrees(
                                            Math.atan2(
                                                    vec3.z - localPlayer.getZ(),
                                                    vec3.x - localPlayer.getX()))
                            - localPlayer.getYRot());
            if (!localPlayer.getAbilities().flying) {
                localPlayer.push(
                        localPlayer
                                .getEyePosition()
                                .subtract(vec3)
                                .normalize()
                                .scale(
                                        e
                                                * (1.0
                                                        - localPlayer.getAttributeValue(
                                                                Attributes
                                                                        .EXPLOSION_KNOCKBACK_RESISTANCE))));
            }
        }

        for (Entity entity : new ArrayList<>(this.base.things())) {
            double n = Math.sqrt(entity.distanceToSqr(vec3)) / h;
            if (!(n > 1.0) && !entity.isRemoved()) {
                if (entity instanceof EndCrystal) {
                    this.drop(entity);
                    Vec3 vec33 = entity.position();
                    this.blasts.add(() -> this.explode(localPlayer, vec33, 6.0F, false));
                } else {
                    double q = (1.0 - n) * ServerExplosion.getSeenPercent(vec3, entity);
                    if (!(q <= 0.0)) {
                        if (!(entity instanceof ItemEntity) && !(entity instanceof ArmorStand)) {
                            entity.push(
                                    entity.getEyePosition().subtract(vec3).normalize().scale(q));
                            if (entity instanceof LivingEntity livingEntity) {
                                this.base.strike(
                                        localPlayer,
                                        livingEntity,
                                        (float) ((q * q + q) / 2.0 * 7.0 * h + 1.0));
                            }
                        } else {
                            this.drop(entity);
                        }
                    }
                }
            }
        }

        ArrayList<ItemStack> arrayList = new ArrayList<>();
        ArrayList<BlockPos> arrayList1 = new ArrayList<>();

        for (BlockPos blockPos1 : (Iterable<BlockPos>) linkedHashSet) {
            BlockState blockState1 = clientLevel.getBlockState(blockPos1);
            if (!blockState1.isAir()) {
                if (blockState1.is(Blocks.TNT)) {
                    clientLevel.setBlock(blockPos1, Blocks.AIR.defaultBlockState(), 3);
                    this.prime(blockPos1, 10 + randomSource.nextInt(20));
                } else {
                    for (ItemStack itemStack1 :
                            this.base.take(blockPos1, blockState1, ItemStack.EMPTY, f)) {
                        for (ItemStack itemStack : (Iterable<ItemStack>) arrayList) {
                            if (ItemStack.isSameItemSameComponents(itemStack, itemStack1)
                                    && itemStack.getCount()
                                            < Math.min(16, itemStack.getMaxStackSize())) {
                                int l =
                                        Math.min(
                                                itemStack1.getCount(),
                                                Math.min(16, itemStack.getMaxStackSize())
                                                        - itemStack.getCount());
                                itemStack.grow(l);
                                itemStack1.shrink(l);
                            }
                        }

                        if (!itemStack1.isEmpty()) {
                            arrayList.add(itemStack1);
                            arrayList1.add(blockPos1);
                        }
                    }

                    clientLevel.setBlock(blockPos1, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int o = 0; o < arrayList.size(); o++) {
            this.base.pop((BlockPos) arrayList1.get(o), (ItemStack) arrayList.get(o));
        }

        if (bl) {
            for (BlockPos blockPos2 : (Iterable<BlockPos>) linkedHashSet) {
                if (randomSource.nextInt(3) == 0
                        && clientLevel.getBlockState(blockPos2).isAir()
                        && clientLevel.getBlockState(blockPos2.below()).isSolidRender()) {
                    clientLevel.setBlock(
                            blockPos2, BaseFireBlock.getState(clientLevel, blockPos2), 3);
                }
            }
        }
    }

    private void settle() {
        ClientLevel clientLevel = level();
        HashSet<BlockPos> hashSet = new HashSet<>();

        for (int i = 0; i < 4096 && !this.changed.isEmpty(); i++) {
            BlockPos blockPos = (BlockPos) this.changed.poll();
            if (hashSet.add(blockPos)) {
                this.loose(clientLevel, blockPos);
                this.loose(clientLevel, blockPos.above());

                for (Direction direction : Direction.values()) {
                    BlockPos blockPos1 = blockPos.relative(direction);
                    BlockState blockState = clientLevel.getBlockState(blockPos1);
                    if (!blockState.isAir()
                            && (blockState.getFluidState().isEmpty()
                                    || blockState.getFluidState().createLegacyBlock() != blockState)
                            && (!blockState.canSurvive(clientLevel, blockPos1)
                                    || net.minecraft.world.level.block.Block
                                            .updateFromNeighbourShapes(
                                                    blockState, clientLevel, blockPos1)
                                            .isAir())) {
                        clientLevel.levelEvent(
                                2001,
                                blockPos1,
                                net.minecraft.world.level.block.Block.getId(blockState));
                        List<ItemStack> list = this.base.take(blockPos1, blockState, ItemStack.EMPTY, 0.0F);
                        clientLevel.setBlock(
                                blockPos1, blockState.getFluidState().createLegacyBlock(), 3);
                        if (!this.owner.hasInfiniteMaterials()
                                || !(blockState.getBlock() instanceof DoorBlock)
                                        && !(blockState.getBlock() instanceof BedBlock)
                                        && !(blockState.getBlock() instanceof DoublePlantBlock)) {
                            for (ItemStack itemStack : (Iterable<ItemStack>) list) {
                                this.base.pop(blockPos1, itemStack);
                            }
                        }
                    }
                }

                for (Entity entity : new ArrayList<>(this.base.things())) {
                    if (entity instanceof ItemFrame itemFrame
                            && itemFrame.blockPosition().distManhattan(blockPos) <= 1
                            && !itemFrame.survives()) {
                        this.base.unhang(itemFrame);
                    }
                }
            }
        }
    }

    private void loose(ClientLevel clientLevel, BlockPos blockPos) {
        BlockState blockState = clientLevel.getBlockState(blockPos);
        if (blockState.getBlock() instanceof FallingBlock
                && blockPos.getY() > clientLevel.getMinY()
                && FallingBlock.isFree(clientLevel.getBlockState(blockPos.below()))) {
            FallingBlockEntity fallingBlockEntity =
                    FallingBlockEntity.fall(clientLevel, blockPos, blockState);
            this.base.add(fallingBlockEntity);
            this.flights.put(
                    fallingBlockEntity,
                    new Rules.Flight(
                            "falling", ItemStack.EMPTY, fallingBlockEntity.position(), 600));
        }
    }

    private void land(FallingBlockEntity fallingBlockEntity, Rules.Flight flight) {
        ClientLevel clientLevel = level();
        if (!fallingBlockEntity.onGround()) {
            if (flight.age > flight.life || fallingBlockEntity.getY() < clientLevel.getMinY() - 8) {
                this.drop(fallingBlockEntity);
            }
        } else {
            BlockPos blockPos = fallingBlockEntity.blockPosition();
            BlockState blockState = fallingBlockEntity.getBlockState();
            this.drop(fallingBlockEntity);
            if (clientLevel.getBlockState(blockPos).canBeReplaced()
                    && blockState.canSurvive(clientLevel, blockPos)) {
                clientLevel.setBlock(blockPos, blockState, 3);
                if (blockState.is(BlockTags.ANVIL)) {
                    clientLevel.levelEvent(1031, blockPos, 0);
                }
            } else {
                this.base.pop(blockPos, new ItemStack(blockState.getBlock()));
            }
        }
    }

    private void craft(LocalPlayer localPlayer) {
        if (!(localPlayer.containerMenu instanceof AbstractCraftingMenu abstractCraftingMenu)) {
            this.grid = List.of();
        } else {
            for (int j = 0; j < 64; j++) {
                boolean bl = this.grid.size() == abstractCraftingMenu.getInputGridSlots().size();
                boolean bl1 = true;

                for (int i = 0; i < abstractCraftingMenu.getInputGridSlots().size(); i++) {
                    ItemStack itemStack =
                            ((Slot) abstractCraftingMenu.getInputGridSlots().get(i)).getItem();
                    bl1 &= itemStack.isEmpty();
                    bl = bl && ItemStack.matches(itemStack, (ItemStack) this.grid.get(i));
                }

                if (bl) {
                    return;
                }

                Slot slot1 = abstractCraftingMenu.getResultSlot();
                boolean bl2 = this.made && !slot1.hasItem();
                ArrayList<ItemStack> arrayList = new ArrayList<>();

                for (Slot slot : abstractCraftingMenu.getInputGridSlots()) {
                    arrayList.add(slot.getItem().copy());
                }

                this.grid = arrayList;
                slot1.set(
                        bl1
                                ? ItemStack.EMPTY
                                : Drops.craft(
                                        CraftingInput.of(
                                                abstractCraftingMenu.getGridWidth(),
                                                abstractCraftingMenu.getGridHeight(),
                                                arrayList),
                                        level()));
                this.made = slot1.hasItem();
                if (!bl2
                        || !this.made
                        || !Minecraft.getInstance().hasShiftDown()
                        || !abstractCraftingMenu.getCarried().isEmpty()) {
                    return;
                }

                abstractCraftingMenu.quickMoveStack(localPlayer, slot1.index);
            }
        }
    }

    private static final class Flight {
        final String kind;
        final ItemStack stack;
        Vec3 from;
        int age;
        int life;
        float damage;
        boolean done;

        Flight(String string, ItemStack itemStack, Vec3 vec3, int i) {
            this.kind = string;
            this.stack = itemStack;
            this.from = vec3;
            this.life = i;
        }
    }

    private record Thrown(String entity, float power, float lift, String sound) {}
}
