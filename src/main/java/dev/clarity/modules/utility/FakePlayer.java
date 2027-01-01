package dev.clarity.modules.utility;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.enchantment.Enchantment;
import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.Unload;
import dev.clarity.compat.Nums;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.TotemPop;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public class FakePlayer extends ModuleBase {
    private static final int ENTITY_ID = -1337420;
    private static final UUID FAKE_UUID = UUID.fromString("c1a7f00d-0000-4000-8000-00000000fa4e");
    public static FakePlayer INSTANCE;
    private RemotePlayer fake;
    private ClientLevel spawnedIn;
    private double homeX;
    private double homeY;
    private double homeZ;
    private int ticks;
    private int deadTicks = -1;
    private double vx;
    private double vy;
    private double vz;
    private boolean onGround = true;
    private double fallStartY = Double.NaN;
    private int sinceHurt = 100;
    private float lastHurtDamage = 0.0F;
    private float absorption = 0.0F;
    private int totemsLeft = 0;
    private int regenTicks = 0;
    private static final EquipmentSlot[] ARMOR =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private int breachLevel = 0;

    public FakePlayer() {
        super("Fake Player", "Utility");
        INSTANCE = this;
        PerPacketSendEvents.register(this::onPacketSend);
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick)
                        minecraft -> {
                            if (!Unload.isUnloaded()) {
                                try {
                                    if (this.isEnabled()) {
                                        this.simulate();
                                    }
                                } catch (Throwable throwable) {
                                }
                            }
                        });
    }

    public static boolean isFake(Entity entity) {
        FakePlayer fakePlayer = INSTANCE;
        return fakePlayer != null && fakePlayer.fake != null && entity == fakePlayer.fake;
    }

    public static boolean isFakeId(int i) {
        FakePlayer fakePlayer = INSTANCE;
        return fakePlayer != null && fakePlayer.fake != null && i == -1337420;
    }

    @Override
    public void onEnable() {
        this.spawn();
    }

    @Override
    public void onDisable() {
        this.despawn();
    }

    private void onPacketSend(EventPacketSend eventPacketSend) {
        if (this.fake != null) {
            try {
                Packet packet = eventPacketSend.getPacket();
                if (packet instanceof ServerboundAttackPacket serverboundAttackPacket) {
                    if (serverboundAttackPacket.entityId() == -1337420) {
                        eventPacketSend.cancel();
                    }
                } else if (packet instanceof ServerboundInteractPacket serverboundInteractPacket
                        && serverboundInteractPacket.entityId() == -1337420) {
                    eventPacketSend.cancel();
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private void spawn() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        ClientLevel clientLevel = minecraft.level;
        if (localPlayer != null && clientLevel != null) {
            this.despawn();
            String string = (String) this.getSetting("Name", "FakePlayer");
            if (string == null || string.isBlank()) {
                string = "FakePlayer";
            }

            if (string.length() > 16) {
                string = string.substring(0, 16);
            }

            FakePlayer.Body body =
                    new FakePlayer.Body(clientLevel, new GameProfile(FAKE_UUID, string));
            body.setId(-1337420);
            this.homeX = localPlayer.getX();
            this.homeY = localPlayer.getY();
            this.homeZ = localPlayer.getZ();
            body.snapTo(
                    this.homeX,
                    this.homeY,
                    this.homeZ,
                    localPlayer.getYRot(),
                    localPlayer.getXRot());
            body.yHeadRot = body.yHeadRotO = localPlayer.getYRot();
            body.yBodyRot = body.yBodyRotO = localPlayer.getYRot();
            body.setOldPosAndRot();
            if ((Boolean) this.getSetting("Copy Gear", true)) {
                for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                    try {
                        body.setItemSlot(
                                equipmentSlot, localPlayer.getItemBySlot(equipmentSlot).copy());
                    } catch (Throwable throwable) {
                    }
                }
            }

            body.setHealth(body.getMaxHealth());
            clientLevel.addEntity(body);
            this.fake = body;
            this.spawnedIn = clientLevel;
            this.ticks = 0;
            this.deadTicks = -1;
            this.vx = this.vy = this.vz = 0.0;
            this.onGround = true;
            this.fallStartY = Double.NaN;
            this.sinceHurt = 100;
            this.lastHurtDamage = 0.0F;
            this.absorption = 0.0F;
            this.regenTicks = 0;
            this.refillTotems();
        }
    }

    private void refillTotems() {
        this.totemsLeft =
                (int)
                        Math.round(
                                Math.max(
                                        0.0,
                                        Math.min(64.0, (Double) this.getSetting("Totems", 0.0))));
        if (this.totemsLeft > 0 && this.fake != null) {
            this.fake.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        }
    }

    private void despawn() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.fake != null && minecraft.level != null && minecraft.level == this.spawnedIn) {
            try {
                minecraft.level.removeEntity(-1337420, RemovalReason.DISCARDED);
            } catch (Throwable throwable) {
            }
        }

        this.fake = null;
        this.spawnedIn = null;
    }

    private void simulate() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            this.fake = null;
            this.spawnedIn = null;
        } else if (this.fake != null
                && minecraft.level == this.spawnedIn
                && !this.fake.isRemoved()) {
            this.ticks++;
            this.sinceHurt++;
            if (this.deadTicks >= 0) {
                this.fake.deathTime = Math.min(20, this.deadTicks);
                if (++this.deadTicks > 30) {
                    this.respawn();
                }
            } else {
                if ((Boolean) this.getSetting("Infinite Health", false)) {
                    this.fake.deathTime = 0;
                    if (this.fake.getHealth() < this.fake.getMaxHealth()) {
                        this.fake.setHealth(this.fake.getMaxHealth());
                    }

                    this.fake.hurtTime = Math.max(this.fake.hurtTime, 0);
                }

                this.fake.setOldPosAndRot();
                this.fake.yBodyRotO = this.fake.yBodyRot;
                this.fake.yHeadRotO = this.fake.yHeadRot;
                double d = this.homeX;
                double e = this.homeZ;
                float f = (Float) this.getSetting("Speed", 1.0F);
                double g = this.ticks * 0.05 * f;
                String string = String.valueOf(this.getSetting("Movement", "Still"));
                switch (string) {
                    case "Circle":
                        d += Math.cos(g * 2.2) * 2.5;
                        e += Math.sin(g * 2.2) * 2.5;
                        break;
                    case "Strafe":
                        d += Math.sin(g * 3.0) * 2.0;
                        break;
                    case "Random":
                        d += Math.sin(g * 2.1) * 1.6 + Math.sin(g * 5.3 + 1.7) * 0.6;
                        e += Math.cos(g * 1.7) * 1.6 + Math.sin(g * 4.1 + 0.4) * 0.6;

                    default:
                        break;
                }

                double w = d - this.fake.getX();
                double h = e - this.fake.getZ();
                double i = Math.hypot(w, h);
                double j = 0.0;
                double k = 0.0;
                boolean bl =
                        !"Still".equals(string)
                                || (Boolean) this.getSetting("Return Home", true) && i > 0.35;
                if (bl && i > 0.05) {
                    j = w / i;
                    k = h / i;
                }

                boolean bl1 = (Boolean) this.getSetting("Sprint", false) && (j != 0.0 || k != 0.0);
                double l = this.onGround ? 0.1 * (bl1 ? 1.3 : 1.0) * Math.min(1.5, f) : 0.02;
                double m = Math.min(1.0, i / 0.6);
                this.vx += j * l * m;
                this.vz += k * l * m;
                if ((Boolean) this.getSetting("Jump", false) && this.onGround) {
                    this.vy = 0.42;
                }

                double n = this.fake.getY();
                this.fake.setDeltaMovement(this.vx, this.vy, this.vz);
                this.fake.move(MoverType.SELF, new Vec3(this.vx, this.vy, this.vz));
                Vec3 vec3 = this.fake.getDeltaMovement();
                boolean bl2 = this.onGround;
                this.onGround = this.fake.onGround();
                if (this.fake.horizontalCollision) {
                    if (Math.abs(vec3.x) < 1.0E-9) {
                        this.vx = 0.0;
                    }

                    if (Math.abs(vec3.z) < 1.0E-9) {
                        this.vz = 0.0;
                    }
                }

                if (this.onGround && this.vy < 0.0) {
                    this.vy = 0.0;
                }

                if (this.fake.verticalCollision && this.vy > 0.0) {
                    this.vy = 0.0;
                }

                this.vy = (this.vy - 0.08) * 0.98;
                double o = this.onGround ? 0.546 : 0.91;
                this.vx *= o;
                this.vz *= o;
                if (Math.abs(this.vx) < 0.003) {
                    this.vx = 0.0;
                }

                if (Math.abs(this.vz) < 0.003) {
                    this.vz = 0.0;
                }

                this.fake.setDeltaMovement(this.vx, this.vy, this.vz);
                if (!this.onGround) {
                    if (Double.isNaN(this.fallStartY) || this.fake.getY() > this.fallStartY) {
                        this.fallStartY = Math.max(this.fake.getY(), n);
                    }
                } else if (!bl2 && !Double.isNaN(this.fallStartY)) {
                    double p = this.fallStartY - this.fake.getY();
                    this.fallStartY = Double.NaN;
                    int q = (int) Math.ceil(p - 3.0);
                    if (q > 0
                            && (Boolean) this.getSetting("Take Damage", true)
                            && (Boolean) this.getSetting("Fall Damage", true)) {
                        this.damage(
                                q,
                                0.0F,
                                this.getSetting("Sounds", true)
                                        ? (q > 4
                                                ? SoundEvents.PLAYER_BIG_FALL
                                                : SoundEvents.PLAYER_SMALL_FALL)
                                        : null);
                    }
                } else {
                    this.fallStartY = Double.NaN;
                }

                double x = this.fake.getX() - this.fake.xo;
                double y = this.fake.getZ() - this.fake.zo;
                if ((Boolean) this.getSetting("Face You", true)) {
                    LocalPlayer localPlayer = minecraft.player;
                    double r = localPlayer.getX() - this.fake.getX();
                    double s = localPlayer.getZ() - this.fake.getZ();
                    double t = localPlayer.getEyeY() - this.fake.getEyeY();
                    float u = (float) Math.toDegrees(Math.atan2(s, r)) - 90.0F;
                    float v = (float) (-Math.toDegrees(Math.atan2(t, Math.hypot(r, s))));
                    this.fake.setYRot(u);
                    this.fake.setXRot(Nums.clamp(v, -90.0F, 90.0F));
                    this.fake.yHeadRot = u;
                    this.fake.yBodyRot = Mth.approachDegrees(this.fake.yBodyRot, u, 20.0F);
                } else if (x * x + y * y > 1.0E-5) {
                    float z = (float) Math.toDegrees(Math.atan2(y, x)) - 90.0F;
                    this.fake.setYRot(z);
                    this.fake.yHeadRot = z;
                    this.fake.yBodyRot = Mth.approachDegrees(this.fake.yBodyRot, z, 25.0F);
                }

                this.fake.setSprinting(bl1);
                if (this.regenTicks > 0) {
                    this.regenTicks--;
                    if (this.regenTicks % 25 == 0) {
                        this.heal(1.0F);
                    }
                } else if ((Boolean) this.getSetting("Regen", true) && this.ticks % 40 == 0) {
                    this.heal(1.0F);
                }

                if (this.fake.getY() < minecraft.level.getMinY() - 64) {
                    this.respawn();
                }
            }
        } else {
            this.spawn();
        }
    }

    private void heal(float f) {
        if (this.fake.getHealth() < this.fake.getMaxHealth()) {
            this.fake.setHealth(Math.min(this.fake.getMaxHealth(), this.fake.getHealth() + f));
        }
    }

    private void respawn() {
        this.deadTicks = -1;
        this.fake.deathTime = 0;
        this.fake.hurtTime = 0;
        this.fake.setHealth(this.fake.getMaxHealth());
        this.absorption = 0.0F;
        this.regenTicks = 0;
        this.vx = this.vy = this.vz = 0.0;
        this.fake.snapTo(
                this.homeX, this.homeY, this.homeZ, this.fake.getYRot(), this.fake.getXRot());
        this.fake.setOldPosAndRot();
        this.refillTotems();
    }

    public static boolean onLocalAttack(Object object) {
        FakePlayer fakePlayer = INSTANCE;
        if (fakePlayer != null && fakePlayer.fake != null && object == fakePlayer.fake) {
            if (fakePlayer.isEnabled()) {
                try {
                    fakePlayer.attacked(Minecraft.getInstance().player);
                } catch (Throwable throwable) {
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private void attacked(LocalPlayer localPlayer) {
        if (localPlayer != null && this.deadTicks < 0) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = (Boolean) this.getSetting("Sounds", true);
            float f = localPlayer.getAttackStrengthScale(0.5F);
            ItemStack itemStack = localPlayer.getMainHandItem();
            float g = attackDamage(localPlayer, itemStack);
            float h =
                    enchantLevel(minecraft, Enchantments.SHARPNESS, itemStack) > 0
                            ? 0.5F * enchantLevel(minecraft, Enchantments.SHARPNESS, itemStack)
                                    + 0.5F
                            : 0.0F;
            float i = g * (0.2F + f * f * 0.8F);
            h *= f;
            boolean bl1 = f > 0.9F;
            boolean bl2 = localPlayer.isSprinting() && bl1;
            boolean bl3 =
                    bl1
                            && localPlayer.fallDistance > 0.0
                            && !localPlayer.onGround()
                            && !localPlayer.onClimbable()
                            && !localPlayer.isInWater()
                            && !localPlayer.isPassenger()
                            && !localPlayer.isSprinting()
                            && !localPlayer.hasEffect(MobEffects.BLINDNESS);
            if (bl3) {
                i *= 1.5F;
            }

            i += h;
            i += maceBonus(minecraft, localPlayer, itemStack);
            this.breachLevel = enchantLevel(minecraft, Enchantments.BREACH, itemStack);
            float j =
                    (float)
                                    Math.toDegrees(
                                            Math.atan2(
                                                    localPlayer.getZ() - this.fake.getZ(),
                                                    localPlayer.getX() - this.fake.getX()))
                            - this.fake.getYRot();
            boolean bl4;
            if ((Boolean) this.getSetting("Take Damage", true)) {
                bl4 =
                        this.damage(
                                this.afterArmor(minecraft, i),
                                j,
                                bl ? SoundEvents.PLAYER_HURT : null);
            } else {
                bl4 = this.sinceHurt >= 10;
                if (bl4) {
                    this.sinceHurt = 0;
                    this.fake.animateHurt(j);
                    this.fake.hurtTime = this.fake.hurtDuration = 10;
                }
            }

            if (bl) {
                SoundEvent soundEvent =
                        !bl4
                                ? SoundEvents.PLAYER_ATTACK_NODAMAGE
                                : (bl3
                                        ? SoundEvents.PLAYER_ATTACK_CRIT
                                        : (bl2
                                                ? SoundEvents.PLAYER_ATTACK_KNOCKBACK
                                                : (bl1
                                                        ? SoundEvents.PLAYER_ATTACK_STRONG
                                                        : SoundEvents.PLAYER_ATTACK_WEAK)));
                minecraft.level.playLocalSound(
                        this.fake.getX(),
                        this.fake.getY(),
                        this.fake.getZ(),
                        soundEvent,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.0F,
                        false);
            }

            if (bl4) {
                try {
                    if (bl3) {
                        minecraft.particleEngine.createTrackingEmitter(
                                this.fake, ParticleTypes.CRIT);
                    }

                    if (h > 0.0F) {
                        minecraft.particleEngine.createTrackingEmitter(
                                this.fake, ParticleTypes.ENCHANTED_HIT);
                    }
                } catch (Throwable throwable) {
                }
            }

            if (bl4 && (Boolean) this.getSetting("Take KB", true)) {
                float m =
                        (Float) this.getSetting("KB Multiplier", 1.0F)
                                * (1.0F - this.knockbackResistance());
                this.knockback(
                        0.4 * m,
                        localPlayer.getX() - this.fake.getX(),
                        localPlayer.getZ() - this.fake.getZ());
                int k = enchantLevel(minecraft, Enchantments.KNOCKBACK, itemStack);
                float l = (bl2 ? 1.0F : 0.0F) + k;
                if (l > 0.0F) {
                    double d = Math.toRadians(localPlayer.getYRot());
                    this.knockback(l * 0.5 * m, Math.sin(d), -Math.cos(d));
                }
            }
        }
    }

    private void knockback(double d, double e, double f) {
        if (!(d <= 0.0)) {
            double g = Math.hypot(e, f);
            if (g < 1.0E-4) {
                e = Math.random() - 0.5;
                f = Math.random() - 0.5;
                g = Math.hypot(e, f);
            }

            double h = e / g * d;
            double i = f / g * d;
            this.vx = this.vx / 2.0 - h;
            this.vz = this.vz / 2.0 - i;
            if (this.onGround) {
                this.vy = Math.min(0.4, this.vy / 2.0 + d);
            }

            this.onGround = false;
        }
    }

    private boolean damage(float f, float g, SoundEvent soundEvent) {
        if (f <= 0.0F) {
            return false;
        }

        boolean bl = this.sinceHurt >= 10;
        float h;
        if (!bl) {
            if (f <= this.lastHurtDamage) {
                return false;
            }

            h = f - this.lastHurtDamage;
            this.lastHurtDamage = f;
        } else {
            h = f;
            this.lastHurtDamage = f;
            this.sinceHurt = 0;
            this.fake.animateHurt(g);
            this.fake.hurtTime = this.fake.hurtDuration = 10;
        }

        float i = Math.min(this.absorption, h);
        this.absorption -= i;
        h -= i;
        float j = this.fake.getHealth() - h;
        Minecraft minecraft = Minecraft.getInstance();
        if (j <= 0.0F) {
            if (this.totemsLeft > 0) {
                this.popTotem();
                return true;
            }

            this.fake.setHealth(0.0F);
            this.deadTicks = 0;
            if (soundEvent != null) {
                minecraft.level.playLocalSound(
                        this.fake.getX(),
                        this.fake.getY(),
                        this.fake.getZ(),
                        SoundEvents.PLAYER_DEATH,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.0F,
                        false);
            }
        } else {
            this.fake.setHealth(j);
            if (soundEvent != null && bl) {
                minecraft.level.playLocalSound(
                        this.fake.getX(),
                        this.fake.getY(),
                        this.fake.getZ(),
                        soundEvent,
                        SoundSource.PLAYERS,
                        1.0F,
                        1.0F,
                        false);
            }
        }

        return true;
    }

    private void popTotem() {
        Minecraft minecraft = Minecraft.getInstance();
        this.totemsLeft--;
        this.fake.setHealth(1.0F);
        this.absorption = 8.0F;
        this.regenTicks = 900;

        try {
            minecraft.particleEngine.createTrackingEmitter(
                    this.fake, ParticleTypes.TOTEM_OF_UNDYING, 30);
        } catch (Throwable throwable) {
        }

        TotemPop.onPop(this.fake);
        minecraft.level.playLocalSound(
                this.fake.getX(),
                this.fake.getY(),
                this.fake.getZ(),
                SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS,
                1.0F,
                1.0F,
                false);
        if (this.totemsLeft <= 0) {
            this.fake.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    public static float attackDamage(LocalPlayer localPlayer, ItemStack itemStack) {
        double d = localPlayer.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        double[] e = new double[] {0.0};
        double[] f = new double[] {0.0};
        double[] g = new double[] {1.0};
        if (itemStack != null && !itemStack.isEmpty()) {
            try {
                itemStack.forEachModifier(
                        EquipmentSlot.MAINHAND,
                        (holder, attributeModifier) -> {
                            if (Attributes.ATTACK_DAMAGE.equals(holder)) {
                                switch (attributeModifier.operation()) {
                                    case ADD_VALUE:
                                        e[0] += attributeModifier.amount();
                                        break;
                                    case ADD_MULTIPLIED_BASE:
                                        f[0] += attributeModifier.amount();
                                        break;
                                    case ADD_MULTIPLIED_TOTAL:
                                        g[0] *= 1.0 + attributeModifier.amount();
                                }
                            }
                        });
            } catch (Throwable throwable) {
            }
        }

        MobEffectInstance mobEffectInstance = localPlayer.getEffect(MobEffects.STRENGTH);
        if (mobEffectInstance != null) {
            e[0] += 3.0 * (mobEffectInstance.getAmplifier() + 1);
        }

        MobEffectInstance mobEffectInstance1 = localPlayer.getEffect(MobEffects.WEAKNESS);
        if (mobEffectInstance1 != null) {
            e[0] -= 4.0 * (mobEffectInstance1.getAmplifier() + 1);
        }

        double h = d + e[0];
        h = (h + h * f[0]) * g[0];
        return (float) Math.max(0.0, h);
    }

    private static float maceBonus(
            Minecraft minecraft, LocalPlayer localPlayer, ItemStack itemStack) {
        if (itemStack != null && itemStack.is(Items.MACE)) {
            float f = (float) localPlayer.fallDistance;
            if (!(f <= 1.5F) && !localPlayer.isFallFlying()) {
                float g =
                        f <= 3.0F
                                ? 4.0F * f
                                : (f <= 8.0F ? 12.0F + 2.0F * (f - 3.0F) : 22.0F + (f - 8.0F));
                return g + 0.5F * enchantLevel(minecraft, Enchantments.DENSITY, itemStack) * f;
            } else {
                return 0.0F;
            }
        } else {
            return 0.0F;
        }
    }

    private float afterArmor(Minecraft minecraft, float f) {
        float g = 0.0F;
        float h = 0.0F;

        try {
            g = (float) this.fake.getAttributeValue(Attributes.ARMOR);
            h = (float) this.fake.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        } catch (Throwable throwable) {
        }

        if (g <= 0.0F) {
            float[] i = this.armorFromItems();
            g = i[0];
            h = i[1];
        }

        float m = 2.0F + h / 4.0F;
        float j = Nums.clamp(g - f / m, g * 0.2F, 20.0F);
        float k = Nums.clamp(j / 25.0F - 0.15F * this.breachLevel, 0.0F, 1.0F);
        f *= 1.0F - k;
        int l = 0;

        for (EquipmentSlot equipmentSlot : ARMOR) {
            l +=
                    enchantLevel(
                            minecraft,
                            Enchantments.PROTECTION,
                            this.fake.getItemBySlot(equipmentSlot));
        }

        f *= 1.0F - Nums.clamp(l, 0, 20) / 25.0F;
        return Math.max(0.0F, f);
    }

    private float[] armorFromItems() {
        float f = 0.0F;
        float g = 0.0F;

        for (int i = 0; i < 4; i++) {
            ItemStack itemStack = this.fake.getItemBySlot(ARMOR[i]);
            if (!itemStack.isEmpty()) {
                String string =
                        String.valueOf(BuiltInRegistries.ITEM.getKey(itemStack.getItem()))
                                .toLowerCase(Locale.ROOT);
                float h = 0.0F;
                int[] j;
                if (string.contains("netherite")) {
                    j = new int[] {3, 8, 6, 3};
                    h = 3.0F;
                } else if (string.contains("diamond")) {
                    j = new int[] {3, 8, 6, 3};
                    h = 2.0F;
                } else if (string.contains("iron")) {
                    j = new int[] {2, 6, 5, 2};
                } else if (string.contains("chainmail")) {
                    j = new int[] {2, 5, 4, 1};
                } else if (string.contains("golden")) {
                    j = new int[] {2, 5, 3, 1};
                } else if (string.contains("copper")) {
                    j = new int[] {2, 4, 3, 1};
                } else if (string.contains("turtle")) {
                    j = new int[] {2, 0, 0, 0};
                } else {
                    if (!string.contains("leather")) {
                        continue;
                    }

                    j = new int[] {1, 3, 2, 1};
                }

                f += j[i];
                g += h;
            }
        }

        return new float[] {f, g};
    }

    private float knockbackResistance() {
        int i = 0;

        for (EquipmentSlot equipmentSlot : ARMOR) {
            ItemStack itemStack = this.fake.getItemBySlot(equipmentSlot);
            if (!itemStack.isEmpty()
                    && String.valueOf(BuiltInRegistries.ITEM.getKey(itemStack.getItem()))
                            .contains("netherite")) {
                i++;
            }
        }

        return Math.min(1.0F, i * 0.1F);
    }

    private static int enchantLevel(
            Minecraft minecraft, ResourceKey resourceKey, ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty() && minecraft.level != null) {
            try {
                var registry =
                        minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                Holder holder = (Holder) registry.get(resourceKey).orElse(null);
                return holder == null
                        ? 0
                        : EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack);
            } catch (Throwable throwable) {
                return 0;
            }
        } else {
            return 0;
        }
    }

    private static final class Body extends RemotePlayer {
        Body(ClientLevel clientLevel, GameProfile gameProfile) {
            super(clientLevel, gameProfile);
        }

        public boolean isPushable() {
            return false;
        }

        public void push(Entity entity) {}
    }
}
