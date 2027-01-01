package dev.clarity.modules.combat;

import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoMace extends ModuleBase {
    public static final String KILL_AURA = "Kill Aura";
    public static final String TRIGGERBOT = "Triggerbot";
    private final Random rng = new Random();
    private int savedSlot = -1;
    private int lastSetSlot = -1;
    private long swapBackAt = 0L;
    private boolean locked = false;
    private LivingEntity lockTarget = null;
    private boolean aiming = false;
    private float aimYaw;
    private float aimPitch;
    private LivingEntity target = null;
    private int groundTick = -1;
    private double groundDist = 400.0;
    private int slamTick = -1;
    private LivingEntity slamTarget = null;
    private int lastAttackTick = -1;
    private String lastDbg = "";

    public AutoMace() {
        super("Auto Mace", "Combat");
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.restoreSlot(Minecraft.getInstance());
        this.stopAim();
        this.reset();
    }

    private void reset() {
        this.locked = false;
        this.lockTarget = null;
        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.swapBackAt = 0L;
        this.target = null;
        this.aiming = false;
        this.groundTick = -1;
        this.groundDist = 400.0;
        this.slamTick = -1;
        this.slamTarget = null;
        this.lastAttackTick = -1;
    }

    private void onFrame() {
        if (this.isEnabled() && this.aiming) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        }
    }

    public LivingEntity getTarget() {
        return this.target;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            long l = System.currentTimeMillis();
            if (this.savedSlot != -1
                    && this.lastSetSlot != -1
                    && InventoryHelper.getSelected(minecraft.player.getInventory())
                            != this.lastSetSlot) {
                this.savedSlot = -1;
                this.swapBackAt = 0L;
            }

            if (this.swapBackAt > 0L && l >= this.swapBackAt) {
                this.restoreSlot(minecraft);
            }

            if (this.slamTarget != null) {
                if (validTarget(minecraft, this.slamTarget)) {
                    if (minecraft.player.tickCount > this.slamTick) {
                        int j = this.findMaceSlot(minecraft);
                        LivingEntity livingEntity = this.slamTarget;
                        this.slamTarget = null;
                        if (j >= 0) {
                            this.dbg("stun slam: mace follow-up");
                            this.maceHit(minecraft, livingEntity, j);
                        }

                        return;
                    }

                    return;
                }

                this.slamTarget = null;
            }

            if (minecraft.gui.screen() != null || minecraft.player.isUsingItem()) {
                String string =
                        String.valueOf(minecraft.gui.screen() != null ? "a screen is open" : "using an item");
                this.dbg("paused: " + string);
                this.target = null;
                this.stopAim();
            } else if (!this.airborne(minecraft)) {
                String string2 = String.valueOf(minecraft.player.isFallFlying());
                String string1 = String.valueOf(minecraft.player.onGround());
                this.dbg("not airborne (onGround=" + string1 + " gliding=" + string2 + ")");
                this.target = null;
                this.stopAim();
            } else {
                int i = this.findMaceSlot(minecraft);
                if (i < 0) {
                    this.dbg("no mace in the hotbar");
                    this.target = null;
                    this.stopAim();
                } else {
                    if ("Triggerbot".equals(this.getSetting("Mode", "Kill Aura"))) {
                        this.stopAim();
                        this.target = null;
                        this.tickTriggerbot(minecraft, i);
                    } else {
                        this.tickKillAura(minecraft, i);
                    }
                }
            }
        }
    }

    private boolean airborne(Minecraft minecraft) {
        if (!(Boolean) this.getSetting("Only Off Ground", true)) {
            return true;
        } else {
            return minecraft.player.onGround()
                    ? false
                    : !minecraft.player.getAbilities().flying && !minecraft.player.isFallFlying();
        }
    }

    private double groundDistance(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return 400.0;
        }

        if (this.groundTick == minecraft.player.tickCount) {
            return this.groundDist;
        }

        this.groundTick = minecraft.player.tickCount;
        Vec3 vec3 = minecraft.player.position();
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(
                                vec3,
                                vec3.add(0.0, -400.0, 0.0),
                                Block.COLLIDER,
                                Fluid.NONE,
                                minecraft.player));
        this.groundDist =
                blockHitResult.getType() == Type.MISS
                        ? 400.0
                        : vec3.y - blockHitResult.getLocation().y;
        return this.groundDist;
    }

    private boolean aimWanted(Minecraft minecraft) {
        if (!(Boolean) this.getSetting("Only Off Ground", true)) {
            return true;
        }

        if (!this.airborne(minecraft)) {
            return false;
        }

        double d = minecraft.player.getDeltaMovement().y;
        double e = d > 0.0 ? d * d / 0.16 : 0.0;
        return minecraft.player.fallDistance + e + this.groundDistance(minecraft)
                >= this.requiredFall();
    }

    private boolean canSmash(Minecraft minecraft) {
        return !this.getSetting("Only Off Ground", true)
                ? true
                : minecraft.player.fallDistance >= this.requiredFall();
    }

    private double requiredFall() {
        return Math.max(1.6, (Double) this.getSetting("Min Fall Distance", 1.5));
    }

    private void dbg(String string) {
        if (Debug.on("Auto Mace")) {
            if (!string.equals(this.lastDbg)) {
                this.lastDbg = string;
                Debug.chat("Auto Mace", string);
            }
        }
    }

    private void tickTriggerbot(Minecraft minecraft, int i) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            if (entityHitResult.getEntity() instanceof LivingEntity livingEntity
                    && validTarget(minecraft, livingEntity)) {
                if (!this.canSmash(minecraft)) {
                    String string =
                            String.valueOf(String.format("%.2f", minecraft.player.fallDistance));
                    this.dbg("fall distance " + string + " too short");
                } else if (this.readyToHit(minecraft, livingEntity)) {
                    this.hit(minecraft, livingEntity, i);
                }
            }
        }
    }

    private void tickKillAura(Minecraft minecraft, int i) {
        double d = minecraft.player.entityInteractionRange();
        Vec3 vec3 = minecraft.player.getDeltaMovement();
        double e = vec3.length();
        double f = Math.max((Double) this.getSetting("Range", 4.0), d) + 1.0 + e * 4.0;
        LivingEntity livingEntity = this.findTarget(minecraft, f + 2.0);
        this.target = livingEntity;
        if (livingEntity == null) {
            String string = String.valueOf(String.format("%.1f", f));
            this.dbg("no target within " + string);
            this.stopAim();
        } else {
            if (livingEntity != this.lockTarget) {
                this.lockTarget = livingEntity;
                this.locked = false;
            }

            if (!this.aimWanted(minecraft)) {
                String string1 =
                        String.valueOf(String.format("%.2f", minecraft.player.fallDistance));
                this.dbg("fall distance " + string1 + " below aim threshold");
                this.stopAim();
            } else {
                Vec3 vec31 =
                        new Vec3(
                                livingEntity.getX() - livingEntity.xo,
                                livingEntity.getY() - livingEntity.yo,
                                livingEntity.getZ() - livingEntity.zo);
                double g = vec3.subtract(vec31).length();
                double h = distanceToBox(minecraft, livingEntity);
                boolean bl = h <= d + 2.0 + g * 4.0;
                float[] j =
                        this.aiming
                                ? new float[] {this.aimYaw, this.aimPitch}
                                : new float[] {
                                    minecraft.player.getYRot(), minecraft.player.getXRot()
                                };
                double k = Math.max(0.0, (Double) this.getSetting("Prediction", 1.0));
                Vec3 vec32 = minecraft.player.getEyePosition().add(vec3.scale(k));
                AABB aABB = livingEntity.getBoundingBox().move(vec31.scale(k));
                float[] l = lookAt(vec32, aimPoint(vec32, aABB));
                this.stepAim(minecraft, l[0], l[1], bl);
                if (!this.canSmash(minecraft)) {
                    String string2 =
                            String.valueOf(String.format("%.2f", minecraft.player.fallDistance));
                    this.dbg("fall distance " + string2 + " too short");
                } else if (!this.readyToHit(minecraft, livingEntity)) {
                    String string3 =
                            String.valueOf(
                                    String.format(
                                            "%.2f",
                                            minecraft.player.getAttackStrengthScale(0.0F)));
                    this.dbg("cooldown " + string3 + " / shield");
                } else if (!rayHits(minecraft, j[0], j[1], livingEntity)) {
                    String string8 = String.format("%.2f", h);
                    String string5 = String.valueOf(String.format("%.2f", d));
                    String string4 = String.valueOf(string8);
                    this.dbg("not on target yet dist=" + string4 + " (reach " + string5 + ")");
                } else {
                    String string9 = String.format("%.2f", h);
                    String string7 =
                            String.valueOf(String.format("%.2f", minecraft.player.fallDistance));
                    String string6 = String.valueOf(string9);
                    this.dbg("SMASH dist=" + string6 + " fall=" + string7);
                    this.hit(minecraft, livingEntity, i);
                }
            }
        }
    }

    private static double distanceToBox(Minecraft minecraft, LivingEntity livingEntity) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        AABB aABB = livingEntity.getBoundingBox();
        double d = Nums.clamp(vec3.x, aABB.minX, aABB.maxX);
        double e = Nums.clamp(vec3.y, aABB.minY, aABB.maxY);
        double f = Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ);
        return Math.sqrt(vec3.distanceToSqr(d, e, f));
    }

    private boolean aboutToLand(Minecraft minecraft) {
        double d = minecraft.player.getDeltaMovement().y;
        return d >= 0.0 ? false : this.groundDistance(minecraft) < Math.max(0.7, -d + 0.35);
    }

    private boolean readyToHit(Minecraft minecraft, LivingEntity livingEntity) {
        if (isShielding(livingEntity)
                && !this.canStunSlam(minecraft, livingEntity)
                && (Boolean) this.getSetting("Check Shield", true)) {
            return false;
        }

        if (!(Boolean) this.getSetting("Require Cooldown", true)) {
            return true;
        }

        float f = (Float) this.getSetting("Cooldown Threshold", 0.7F);
        float g = minecraft.player.getAttackStrengthScale(0.0F);
        if (g >= f) {
            return true;
        }

        boolean bl =
                this.aboutToLand(minecraft)
                        || minecraft.player.fallDistance >= this.requiredFall() + 1.0;
        return bl && g >= 0.35F;
    }

    private void hit(Minecraft minecraft, LivingEntity livingEntity, int i) {
        if (minecraft.player.tickCount != this.lastAttackTick) {
            if (this.canStunSlam(minecraft, livingEntity)) {
                int j = findAxeSlot(minecraft);
                this.select(minecraft, j);
                syncCarriedItem(minecraft);
                Targets.onHit(livingEntity);
                minecraft.gameMode.attack(minecraft.player, livingEntity);
                Swings.attack(minecraft.player);
                this.lastAttackTick = minecraft.player.tickCount;
                this.slamTarget = livingEntity;
                this.slamTick = minecraft.player.tickCount;
                this.scheduleSwapBack();
                String string = String.valueOf(j);
                this.dbg("stun slam: axe break (slot " + string + "), mace next tick");
            } else {
                this.maceHit(minecraft, livingEntity, i);
            }
        }
    }

    private void maceHit(Minecraft minecraft, LivingEntity livingEntity, int i) {
        this.maceAttack(minecraft, livingEntity, i);
        this.lastAttackTick = minecraft.player.tickCount;
        this.scheduleSwapBack();
    }

    private void maceAttack(Minecraft minecraft, LivingEntity livingEntity, int i) {
        this.select(minecraft, i);
        Targets.onHit(livingEntity);
        syncCarriedItem(minecraft);
        minecraft.gameMode.attack(minecraft.player, livingEntity);
        Swings.attack(minecraft.player);
    }

    private void select(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j != i) {
            if (this.savedSlot == -1) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(inventory, i);
        }

        this.lastSetSlot = i;
    }

    private static void syncCarriedItem(Minecraft minecraft) {
        if (minecraft.gameMode != null) {
            try {
                AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
                return;
            } catch (Throwable throwable) {
            }
        }

        minecraft.player.connection.send(
                new ServerboundSetCarriedItemPacket(
                        InventoryHelper.getSelected(minecraft.player.getInventory())));
    }

    private void scheduleSwapBack() {
        if (this.savedSlot != -1 && (Boolean) this.getSetting("Swap Back", true)) {
            this.swapBackAt = System.currentTimeMillis() + this.randomMs("Swap Back Delay", 50, 150);
        } else if (!(Boolean) this.getSetting("Swap Back", true)) {
            this.savedSlot = -1;
        }
    }

    private boolean canStunSlam(Minecraft minecraft, LivingEntity livingEntity) {
        return (Boolean) this.getSetting("Stun Slam", true)
                && isShielding(livingEntity)
                && findAxeSlot(minecraft) >= 0;
    }

    private static boolean isShielding(LivingEntity livingEntity) {
        if (livingEntity.isBlocking()) {
            return true;
        }

        if (!livingEntity.isUsingItem()) {
            return false;
        }

        ItemStack itemStack = livingEntity.getUseItem();
        return !itemStack.isEmpty()
                && (itemStack.is(Items.SHIELD)
                        || itemStack.get(DataComponents.BLOCKS_ATTACKS) != null);
    }

    private static int findAxeSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && itemStack.is(ItemTags.AXES)) {
                return i;
            }
        }

        return -1;
    }

    private LivingEntity findTarget(Minecraft minecraft, double d) {
        ArrayList<Entity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft,
                d + 2.0,
                livingEntity ->
                        validTarget(minecraft, livingEntity)
                                && distanceToBox(minecraft, livingEntity) <= d,
                arrayList);
        if (this.target != null && arrayList.contains(this.target)) {
            return this.target;
        } else {
            return arrayList.isEmpty() ? null : Targets.getTarget(arrayList, minecraft.player);
        }
    }

    private static boolean validTarget(Minecraft minecraft, LivingEntity livingEntity) {
        return livingEntity != null
                && livingEntity.isAlive()
                && !livingEntity.isRemoved()
                && Targets.isTargetAllowed(livingEntity, minecraft.player);
    }

    private static Vec3 aimPoint(Vec3 vec3, AABB aABB) {
        AABB aABB1 = aABB.deflate(0.15, 0.2, 0.15);
        return new Vec3(
                Nums.clamp(vec3.x, aABB1.minX, aABB1.maxX),
                Nums.clamp(vec3.y, aABB1.minY, aABB1.maxY),
                Nums.clamp(vec3.z, aABB1.minZ, aABB1.maxZ));
    }

    private void stepAim(Minecraft minecraft, float f, float g, boolean bl) {
        float h;
        float i;
        if (this.aiming) {
            h = this.aimYaw;
            i = this.aimPitch;
        } else {
            h = minecraft.player.getYRot();
            i = minecraft.player.getXRot();
        }

        float j = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
        float k = Mth.wrapDegrees(f - h);
        float l = g - i;
        if (Math.hypot(k, l) < 10.0) {
            this.locked = true;
        }

        boolean bl1 = bl || this.locked;
        float m = bl1 ? 1.0F : Nums.clamp((Float) this.getSetting("Smoothing", 0.45F), 0.05F, 1.0F);
        float n = h + Nums.clamp(k * m, -j, j);
        float o = Nums.clamp(i + Nums.clamp(l * m, -j, j), -90.0F, 90.0F);
        float[] p =
                bl1 && this.getSetting("Snap When Close", true)
                        ? new float[] {n, o}
                        : CustomRotations.shape(this, h, i, f, g, n, o);
        this.aimYaw = p[0];
        this.aimPitch = Nums.clamp(p[1], -90.0F, 90.0F);
        this.aiming = true;
        AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
    }

    private void stopAim() {
        if (this.aiming) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
        this.locked = false;
        this.lockTarget = null;
    }

    private static float step(float f, float g, float h) {
        float i = Mth.wrapDegrees(g - f);
        return Math.abs(i) <= h ? f + i : f + Math.signum(i) * h;
    }

    private static boolean rayHits(Minecraft minecraft, float f, float g, Entity entity) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = minecraft.player.entityInteractionRange();
        Vec3 vec31 = vec3.add(AimAssist.getRotationVector(g, f).scale(d));
        Optional<Vec3> optional =
                entity.getBoundingBox().inflate(entity.getPickRadius()).clip(vec3, vec31);
        if (optional.isEmpty()) {
            return false;
        }

        double e = vec3.distanceToSqr((Vec3) optional.get());
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(
                                vec3,
                                (Vec3) optional.get(),
                                Block.COLLIDER,
                                Fluid.NONE,
                                minecraft.player));
        return blockHitResult.getType() == Type.MISS
                || vec3.distanceToSqr(blockHitResult.getLocation()) >= e;
    }

    private static float[] lookAt(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -180.0 / Math.PI)
        };
    }

    private int findMaceSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        String string = (String) this.getSetting("Mace", "Dynamic");

        boolean bl =
                switch (string) {
                    case "Density" ->
                            true;
                    case "Dynamic" ->
                            minecraft.player.fallDistance >= this.getSetting("Density Fall Distance", 5.0);
                    default -> false;
                };
        Holder holder = null;
        if (!"Any".equals(string)) {
            try {
                var registry =
                        minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                holder =
                        (Holder)
                                (bl
                                                ? registry.get(Enchantments.DENSITY)
                                                : registry.get(Enchantments.BREACH))
                                        .orElse(null);
            } catch (Exception exception) {
            }
        }

        int j = -1;

        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && itemStack.is(Items.MACE)) {
                if (holder == null) {
                    return i;
                }

                if (EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack) > 0) {
                    return i;
                }

                if (j < 0) {
                    j = i;
                }
            }
        }

        return j;
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.swapBackAt = 0L;
    }

    private long randomMs(String string, int i, int j) {
        String string1 = String.valueOf(string);
        int k = (Integer) this.getSetting(string1 + "_lo", i);
        String string2 = String.valueOf(string);
        int l = (Integer) this.getSetting(string2 + "_hi", j);
        return l <= k ? k : k + this.rng.nextInt(l - k + 1);
    }
}
