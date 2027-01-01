package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.modules.utility.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class KillAura extends ModuleBase {
    private static volatile KillAura INSTANCE;
    private static final double HIT_MARGIN = 0.03;
    private static final double SPEED_MARGIN = 0.6;
    private static final double MAX_MARGIN = 0.15;
    private final Random rng = new Random();
    private long lastFrameTime = -1L;
    private boolean rotating = false;
    private volatile LivingEntity target = null;
    private boolean waiting = false;
    private long fireAtMs = -1L;

    public KillAura() {
        super("Kill Aura", "Combat");
        INSTANCE = this;
        PerFrameEvents.register(this::onRenderFrame);
    }

    public static boolean isActive() {
        KillAura killAura = INSTANCE;
        return killAura != null && killAura.isEnabled();
    }

    public static LivingEntity getTarget() {
        KillAura killAura = INSTANCE;
        return killAura == null ? null : killAura.target;
    }

    @Override
    public void onEnable() {
        this.lastFrameTime = -1L;
        this.resetWait();
    }

    @Override
    public void onDisable() {
        this.target = null;
        this.resetWait();
        AimAssist.releaseSharedTarget();
    }

    private void onRenderFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        long l = System.currentTimeMillis();
        long m = this.lastFrameTime < 0L ? 1L : Math.min(l - this.lastFrameTime, 100L);
        this.lastFrameTime = l;
        if (minecraft.player == null || minecraft.level == null) {
            this.rotating = false;
            this.target = null;
            AimAssist.releaseSharedTarget();
        } else if (!this.isEnabled()) {
            this.target = null;
            AimAssist.releaseSharedTarget();
            if (this.rotating) {
                this.returnToCamera(minecraft, m);
            }
        } else if (!this.canRun(minecraft)) {
            this.target = null;
            AimAssist.releaseSharedTarget();
            if (this.rotating) {
                this.returnToCamera(minecraft, m);
            }
        } else {
            LivingEntity livingEntity = this.findTarget(minecraft);
            this.target = livingEntity;
            if (livingEntity == null) {
                AimAssist.releaseSharedTarget();
                if (this.rotating) {
                    this.returnToCamera(minecraft, m);
                }
            } else {
                AimAssist.setCurrentTarget(livingEntity);
                boolean bl = "Snap".equals(this.getSetting("Aim Mode", "Smooth"));
                Vec3 vec3 = minecraft.player.getEyePosition();
                AABB aABB = livingEntity.getBoundingBox();
                Vec3 vec31 =
                        aABB.contains(vec3)
                                ? aABB.getCenter()
                                : this.idealPoint(
                                        livingEntity,
                                        vec3,
                                        (String) this.getSetting("Aim At", "Dynamic"));
                Vec3 vec32 = vec31.subtract(vec3);
                if (!(vec32.lengthSqr() < 1.0E-6)) {
                    double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
                    float f;
                    float g;
                    if (this.rotating) {
                        f = AimAssist.getSilentServerYaw();
                        g = AimAssist.getSilentServerPitch();
                    } else {
                        f = minecraft.player.getYRot();
                        g = minecraft.player.getXRot();
                    }

                    float h = (Float) this.getSetting("Max Pitch", 90.0F);
                    float i =
                            d < 0.05
                                    ? f
                                    : (float)
                                            (Math.atan2(vec32.x * -1.0, vec32.z) * 180.0 / Math.PI);
                    float j =
                            (float)
                                    (Math.atan2(vec32.y, Math.max(d, 1.0E-4))
                                            * -1.0
                                            * 180.0
                                            / Math.PI);
                    j = Math.max(-h, Math.min(h, j));
                    if (Float.isFinite(j)) {
                        int k = (Integer) this.getSetting("Horizontal Speed", 15);
                        int n = (Integer) this.getSetting("Vertical Speed", 15);
                        boolean bl1 = (Boolean) this.getSetting("Aim Horizontally", true);
                        boolean bl2 = (Boolean) this.getSetting("Aim Vertically", true);
                        float o;
                        float p;
                        if (bl) {
                            o = bl1 ? i : f;
                            p = bl2 ? j : g;
                        } else {
                            double e = bl1 && bl2 ? (k + n) / 2.0 : (bl1 ? k : n);
                            float[] q =
                                    bl1 && bl2 && h >= 90.0F
                                            ? CustomRotations.trackBox(
                                                    this,
                                                    f,
                                                    g,
                                                    vec3,
                                                    livingEntity.getBoundingBox(),
                                                    vec31,
                                                    e)
                                            : CustomRotations.track(
                                                    this, f, g, bl1 ? i : f, bl2 ? j : g, e);
                            o = q[0];
                            p = q[1];
                        }

                        p = Math.max(-90.0F, Math.min(90.0F, p));
                        if (Float.isFinite(o) && Float.isFinite(p)) {
                            AimAssist.setSilentRotation(o, p);
                            this.rotating = true;
                        }
                    }
                }
            }
        }
    }

    private Vec3 idealPoint(LivingEntity livingEntity, Vec3 vec3, String string) {
        AABB aABB = livingEntity.getBoundingBox();
        double d = (aABB.minX + aABB.maxX) / 2.0;
        double e = (aABB.minZ + aABB.maxZ) / 2.0;
        double f = aABB.maxY - aABB.minY;

        return switch (string) {
            case "Center" ->
                    aABB.getCenter();
            case "Head" ->
                    new Vec3(d, aABB.minY + f * 0.88, e);
            case "Chest" ->
                    new Vec3(d, aABB.minY + f * 0.62, e);
            case "Legs" ->
                    new Vec3(d, aABB.minY + f * 0.25, e);
            case "Closest" ->
                    this.aimPoint(livingEntity, vec3);
            default -> {
                Vec3 vec31 = this.aimPoint(livingEntity, vec3);
                yield new Vec3(
                        vec31.x,
                        Math.max(aABB.minY + f * 0.35, Math.min(aABB.minY + f * 0.8, vec3.y)),
                        vec31.z);
            }
        };
    }

    private void returnToCamera(Minecraft minecraft, long l) {
        float f = minecraft.player.getYRot();
        float g = minecraft.player.getXRot();
        float h = AimAssist.getSilentServerYaw();
        float i = AimAssist.getSilentServerPitch();
        float j = wrapDegrees(f - h);
        float k = wrapDegrees(g - i);
        if (Math.abs(j) < 0.5F && Math.abs(k) < 0.5F) {
            this.rotating = false;
            AimAssist.clearSilentRotation();
        } else {
            int m = (Integer) this.getSetting("Horizontal Speed", 15);
            int n = (Integer) this.getSetting("Vertical Speed", 15);
            float o = clampAbs(j * (m / 20.0F) * ((float) l / 50.0F), Math.abs(j));
            float p = clampAbs(k * (n / 20.0F) * ((float) l / 50.0F), Math.abs(k));
            float[] q = CustomRotations.shape(this, h, i, f, g, h + o, i + p);
            AimAssist.setSilentRotation(q[0], q[1]);
            AimAssist.clearSilentRotation();
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
            this.resetWait();
        } else if (!this.canRun(minecraft)) {
            this.resetWait();
        } else {
            LivingEntity livingEntity = this.target;
            if (livingEntity != null && livingEntity.isAlive() && !livingEntity.isRemoved()) {
                if ((Boolean) this.getSetting("Check Shielding", true) && livingEntity.isBlocking()) {
                    this.resetWait();
                } else {
                    float f = (Float) this.getSetting("Cooldown Threshold_lo", 0.85F);
                    float g = (Float) this.getSetting("Cooldown Threshold_hi", 1.0F);
                    float h = f + this.rng.nextFloat() * Math.max(0.0F, g - f);
                    if (Criticals.isArmed()
                            && minecraft.player.getAttackStrengthScale(0.5F) > 0.9F) {
                        h = Math.min(h, f);
                    }

                    if (minecraft.player.getAttackStrengthScale(0.0F) < h) {
                        if (this.canHit(minecraft, livingEntity)) {
                            Criticals.prepare();
                        }

                        if (minecraft.player.getAttackStrengthScale(1.0F) >= g
                                && (!(Boolean) this.getSetting("Prioritize Criticals", true)
                                        || this.canCrit(minecraft))
                                && this.canHit(minecraft, livingEntity)) {
                            KeepSprint.prepare(livingEntity);
                        }

                        this.resetWait();
                    } else if ((Boolean) this.getSetting("Prioritize Criticals", true)
                            && !this.canCrit(minecraft)) {
                        this.resetWait();
                    } else if (!this.canHit(minecraft, livingEntity)) {
                        this.resetWait();
                    } else {
                        int i = (Integer) this.getSetting("Extra Delay_lo", 0);
                        int j = (Integer) this.getSetting("Extra Delay_hi", 0);
                        long l = System.currentTimeMillis();
                        if (!this.waiting) {
                            long m = j > i ? (long) (this.rng.nextFloat() * (j - i)) + i : i;
                            this.fireAtMs = l + m;
                            this.waiting = true;
                        }

                        if (l >= this.fireAtMs
                                && !SilentTotem.holdsClicks()
                                && !Criticals.delaysHit()
                                && !KeepSprint.delaysHit(livingEntity)) {
                            attack(minecraft, livingEntity);
                            this.resetWait();
                        }
                    }
                }
            } else {
                this.resetWait();
            }
        }
    }

    private boolean canHit(Minecraft minecraft, LivingEntity livingEntity) {
        float f = (Float) this.getSetting("Attack Range", 3.0F);
        double d = f;
        Vec3 vec3 = minecraft.player.getEyePosition();
        AABB aABB = livingEntity.getBoundingBox();
        Vec3 vec31;
        if (aABB.deflate(hitMargin(livingEntity, aABB)).contains(vec3)) {
            vec31 = vec3;
        } else if ((Boolean) this.getSetting("Only When Aimed", true)) {
            if (!this.rotating) {
                return false;
            }

            Vec3 vec32 =
                    AimAssist.getRotationVector(
                            AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw());
            Vec3 vec33 = vec3.add(vec32.scale(d + 1.0));
            Optional<Vec3> optional = aABB.deflate(hitMargin(livingEntity, aABB)).clip(vec3, vec33);
            if (optional.isEmpty()) {
                return false;
            }

            vec31 = (Vec3) optional.get();
        } else {
            vec31 = closestPoint(aABB, vec3);
        }

        if (vec3.distanceToSqr(vec31) > d * d) {
            return false;
        }

        if ((Boolean) this.getSetting("Attack Through Walls", false)) {
            return true;
        }

        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.OUTLINE, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.MISS;
    }

    static double hitMargin(LivingEntity livingEntity, AABB aABB) {
        double d =
                Math.hypot(
                        livingEntity.getX() - livingEntity.xOld,
                        livingEntity.getZ() - livingEntity.zOld);
        double e = Math.min(aABB.maxX - aABB.minX, aABB.maxY - aABB.minY);
        return Math.min(Math.min(0.15, e * 0.25), 0.03 + d * 0.6);
    }

    public static void attack(Minecraft minecraft, Entity entity) {
        PerAttackEvents.fire(new EventStartAttack(minecraft.player, entity));
        minecraft.gameMode.attack(minecraft.player, entity);
        Swings.attack(minecraft.player);
    }

    private boolean canRun(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null) {
            if ((Boolean) this.getSetting("Not in GUI", true) && minecraft.gui.screen() != null) {
                return false;
            } else {
                return this.getSetting("Not While Using", true) && minecraft.player.isUsingItem()
                        ? false
                        : !(Boolean) this.getSetting("Only Weapon", false)
                                || isWeapon(minecraft.player.getMainHandItem());
            }
        } else {
            return false;
        }
    }

    private LivingEntity findTarget(Minecraft minecraft) {
        int i = (Integer) this.getSetting("Range", 6);
        double d = (double) i * i;
        int j = (Integer) this.getSetting("FOV", 360);
        float f = minecraft.player.getYRot();
        float g = minecraft.player.getXRot();
        Vec3 vec3 = minecraft.player.getEyePosition();
        boolean bl = (Boolean) this.getSetting("Attack Through Walls", false);
        List<Entity> list =
                StreamSupport.<Entity>stream(
                                minecraft.level.entitiesForRendering().spliterator(), false)
                        .filter(
                                entity ->
                                        entity instanceof LivingEntity livingEntity
                                                && Targets.isTypeAllowed(livingEntity)
                                                && !AimAssist.isSelfLike(entity)
                                                && entity.isAlive()
                                                && !entity.isSpectator()
                                                && entity.distanceToSqr(minecraft.player) <= d
                                                && !AntiBot.isBot((LivingEntity) entity)
                                                && (j >= 360
                                                        || this.withinFov(
                                                                (LivingEntity) entity,
                                                                vec3,
                                                                f,
                                                                g,
                                                                j))
                                                && (bl
                                                        || isVisible(
                                                                minecraft,
                                                                vec3,
                                                                (LivingEntity) entity)))
                        .map(entity -> (LivingEntity) entity)
                        .collect(Collectors.toList());
        return list.isEmpty() ? null : Targets.getTarget(list, minecraft.player);
    }

    private static boolean isVisible(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity) {
        AABB aABB = livingEntity.getBoundingBox();
        double d = (aABB.minX + aABB.maxX) * 0.5;
        double e = (aABB.minZ + aABB.maxZ) * 0.5;
        double[] f =
                new double[] {aABB.maxY - 0.15, (aABB.minY + aABB.maxY) * 0.5, aABB.minY + 0.25};

        for (double g : f) {
            BlockHitResult blockHitResult =
                    minecraft.level.clip(
                            new ClipContext(
                                    vec3,
                                    new Vec3(d, g, e),
                                    Block.OUTLINE,
                                    Fluid.NONE,
                                    minecraft.player));
            if (blockHitResult.getType() == Type.MISS) {
                return true;
            }
        }

        return false;
    }

    private boolean withinFov(LivingEntity livingEntity, Vec3 vec3, float f, float g, int i) {
        Vec3 vec31 = this.aimPoint(livingEntity, vec3);
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        float h = (float) (Math.atan2(vec32.x * -1.0, vec32.z) * 180.0 / Math.PI);
        float j = (float) (Math.atan2(vec32.y, d) * -1.0 * 180.0 / Math.PI);
        float k = wrapDegrees(h - f);
        float l = wrapDegrees(j - g);
        return Math.sqrt(k * k + l * l) <= i / 2.0F;
    }

    private Vec3 aimPoint(LivingEntity livingEntity, Vec3 vec3) {
        AABB aABB = livingEntity.getBoundingBox();
        if ("Center".equals(this.getSetting("Aim At", "Closest"))) {
            return new Vec3(
                    (aABB.minX + aABB.maxX) / 2.0,
                    (aABB.minY + aABB.maxY) / 2.0,
                    (aABB.minZ + aABB.maxZ) / 2.0);
        }

        if (vec3.x > aABB.minX - 0.25
                && vec3.x < aABB.maxX + 0.25
                && vec3.z > aABB.minZ - 0.25
                && vec3.z < aABB.maxZ + 0.25) {
            return new Vec3(
                    (aABB.minX + aABB.maxX) / 2.0,
                    aABB.minY + (aABB.maxY - aABB.minY) * 0.6,
                    (aABB.minZ + aABB.maxZ) / 2.0);
        }

        double d = Math.min(0.08, (aABB.maxX - aABB.minX) * 0.25);
        double e = Math.min(0.08, (aABB.maxY - aABB.minY) * 0.25);
        double f = Math.min(0.08, (aABB.maxZ - aABB.minZ) * 0.25);
        return new Vec3(
                Math.max(aABB.minX + d, Math.min(vec3.x, aABB.maxX - d)),
                Math.max(aABB.minY + e, Math.min(vec3.y, aABB.maxY - e)),
                Math.max(aABB.minZ + f, Math.min(vec3.z, aABB.maxZ - f)));
    }

    private static Vec3 closestPoint(AABB aABB, Vec3 vec3) {
        return new Vec3(
                Math.max(aABB.minX, Math.min(vec3.x, aABB.maxX)),
                Math.max(aABB.minY, Math.min(vec3.y, aABB.maxY)),
                Math.max(aABB.minZ, Math.min(vec3.z, aABB.maxZ)));
    }

    private boolean canCrit(Minecraft minecraft) {
        if (minecraft.player.onGround() || Criticals.isArmed()) {
            return true;
        } else if (minecraft.player.isInWater() || minecraft.player.isInLava()) {
            return false;
        } else {
            return minecraft.player.isPassenger()
                    ? false
                    : minecraft.player.getDeltaMovement().y <= -0.1;
        }
    }

    public static boolean isWeapon(ItemStack itemStack) {
        return itemStack.isEmpty()
                ? false
                : itemStack.getItem() instanceof TridentItem
                        || itemStack.is(ItemTags.SWORDS)
                        || itemStack.is(ItemTags.AXES)
                        || itemStack.is(ItemTags.MACE_ENCHANTABLE);
    }

    private void resetWait() {
        this.waiting = false;
        this.fireAtMs = -1L;
    }

    private static float wrapDegrees(float f) {
        f %= 360.0F;
        if (f >= 180.0F) {
            f -= 360.0F;
        }

        if (f < -180.0F) {
            f += 360.0F;
        }

        return f;
    }

    private static float clampAbs(float f, float g) {
        if (f > g) {
            return g;
        }

        float h = g * -1.0F;
        return f < h ? h : f;
    }
}
