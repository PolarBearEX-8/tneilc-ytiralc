package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.Map.Entry;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.CrystalDamage;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoCrystal extends ModuleBase {
    private AutoCrystal.Stage stage = AutoCrystal.Stage.IDLE;
    private long stageReadyAt = 0L;
    private long placeReadyAt = 0L;
    private long breakReadyAt = 0L;
    private long swapBackReadyAt = 0L;
    private int savedSlot = -1;
    private int lastAttackedCrystalId = -1;
    private final SplittableRandom rng = new SplittableRandom();
    private static AutoCrystal INSTANCE;
    private static final double KILL_RANGE = 24.0;
    private boolean killStopped = false;
    private final Map<Integer, Float> killWatch = new HashMap<>();
    private long killWatchUntil = 0L;
    private final Set<Integer> aliveSeen = new HashSet<>();
    private AutoCrystal.Bob bob = AutoCrystal.Bob.NONE;
    private BlockPos lastBase = null;
    private int bobCrystalId = -1;
    private long bobStartMs = 0L;
    private boolean aiming = false;
    private float aimYaw;
    private float aimPitch;
    private static final long BOB_TIMEOUT_MS = 750L;
    private static final float BACK_DONE_DEG = 0.5F;

    public AutoCrystal() {
        super("Auto Crystal", "Combat");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onDisable() {
        AimAssist.clearSilentRotation();
        this.swapBackReadyAt = 0L;
        this.restoreSlotNow(Minecraft.getInstance());
        this.resetState();
        this.clearKillState();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                if (minecraft.gui.screen() == null) {
                    if (!minecraft.options.keyUse.isDown()) {
                        this.clearKillState();
                    } else {
                        this.pollKills(minecraft);
                    }

                    if (!minecraft.player.isUsingItem()) {
                        long l = System.currentTimeMillis();
                        if (this.swapBackReadyAt > 0L && l >= this.swapBackReadyAt) {
                            this.restoreSlotNow(minecraft);
                            this.swapBackReadyAt = 0L;
                        }

                        boolean bl = minecraft.options.keyUse.isDown();
                        if (CrystalAura.busy()) {
                            if (this.stage != AutoCrystal.Stage.IDLE) {
                                this.savedSlot = -1;
                                this.resetState();
                            }
                        } else if (!bl && this.stage != AutoCrystal.Stage.IDLE) {
                            AimAssist.clearSilentRotation();
                            this.beginRestoreSlot(minecraft, l);
                            this.resetState();
                        } else if (bl) {
                            switch (this.stage) {
                                case IDLE:
                                    this.tickIdle(minecraft, l);
                                    break;
                                case SWITCH_CRYSTAL:
                                    this.tickSwitchCrystal(minecraft, l);
                                    break;
                                case NORMAL:
                                    this.tickNormal(minecraft, l);
                            }
                        }
                    }
                }
            }
        }
    }

    private void tickIdle(Minecraft minecraft, long l) {
        if (this.canActivateHitCrystal(minecraft)) {
            if (this.workWithAllows(minecraft)) {
                this.activateHitCrystal(minecraft, l);
            }
        }
    }

    private boolean canActivateHitCrystal(Minecraft minecraft) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() instanceof EndCrystal) {
            return this.hasCrystalInHotbar(minecraft);
        } else if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (blockState.isAir()) {
                return false;
            } else {
                return !blockState.is(Blocks.OBSIDIAN) && !blockState.is(Blocks.BEDROCK)
                        ? false
                        : this.hasCrystalInHotbar(minecraft);
            }
        } else {
            return false;
        }
    }

    private void activateHitCrystal(Minecraft minecraft, long l) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() instanceof EndCrystal) {
            this.stageReadyAt = l + this.switchDelayMs();
            this.stage = AutoCrystal.Stage.SWITCH_CRYSTAL;
        } else if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK)) {
                this.stageReadyAt = l + this.switchDelayMs();
                this.stage = AutoCrystal.Stage.SWITCH_CRYSTAL;
            }
        }
    }

    private void tickSwitchCrystal(Minecraft minecraft, long l) {
        if (l >= this.stageReadyAt) {
            int i = this.findSlot(minecraft, Items.END_CRYSTAL);
            if (i == -1) {
                this.resetState();
            } else {
                this.swapTo(minecraft, i);
                this.placeReadyAt = 0L;
                this.breakReadyAt = l + this.breakDelayMs();
                this.stage = AutoCrystal.Stage.NORMAL;
            }
        }
    }

    private void tickNormal(Minecraft minecraft, long l) {
        if (!minecraft.player.getMainHandItem().is(Items.END_CRYSTAL)) {
            int i = this.findSlot(minecraft, Items.END_CRYSTAL);
            if (i == -1) {
                this.resetState();
            } else {
                this.swapTo(minecraft, i);
            }
        } else if (this.actionsBlocked(minecraft, l)) {
            if (this.aiming) {
                AimAssist.clearSilentRotation();
                this.aiming = false;
                this.bob = AutoCrystal.Bob.NONE;
                this.lastBase = null;
            }
        } else {
            if ((Boolean) this.getSetting("Head Bob", false)) {
                this.updateHeadBob(minecraft, l);
            }

            HitResult hitResult = minecraft.hitResult;
            if (hitResult instanceof BlockHitResult blockHitResult) {
                BlockPos blockPos = blockHitResult.getBlockPos();
                BlockState blockState = minecraft.level.getBlockState(blockPos);
                boolean bl = blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK);
                if (bl && l >= this.placeReadyAt && this.bob == AutoCrystal.Bob.NONE) {
                    if (this.lastAttackedCrystalId != -1) {
                        if (this.crystalIsAlive(minecraft, this.lastAttackedCrystalId)) {
                            return;
                        }

                        this.lastAttackedCrystalId = -1;
                    }

                    if (!this.hasCrystalOnBlock(minecraft, blockPos)) {
                        this.simulateUse(minecraft);
                        this.placeReadyAt = l + this.placeDelayMs();
                        this.lastBase = blockPos.immutable();
                    }
                }
            }

            if (hitResult instanceof EntityHitResult entityHitResult
                    && entityHitResult.getEntity() instanceof EndCrystal endCrystal
                    && !endCrystal.isRemoved()
                    && endCrystal.isAlive()
                    && l >= this.breakReadyAt) {
                this.watchIfLethal(minecraft, endCrystal, l);
                this.simulateAttack(minecraft);
                this.lastAttackedCrystalId = endCrystal.getId();
                this.breakReadyAt = l + this.breakDelayMs();
            }
        }
    }

    private void updateHeadBob(Minecraft minecraft, long l) {
        switch (this.bob) {
            case NONE:
                if (this.lastBase == null) {
                    return;
                }

                EndCrystal endCrystal1 = this.findCrystalAbove(minecraft, this.lastBase);
                if (endCrystal1 == null
                        || !endCrystal1.isAlive()
                        || crosshairOn(minecraft, endCrystal1)
                        || !inReach(minecraft, endCrystal1)) {
                    return;
                }

                this.bob = AutoCrystal.Bob.TO_CRYSTAL;
                this.bobCrystalId = endCrystal1.getId();
                this.bobStartMs = l;
                this.aiming = false;
                this.tickToCrystal(minecraft, l, endCrystal1);
                break;
            case TO_CRYSTAL:
                EndCrystal endCrystal = crystalById(minecraft, this.bobCrystalId);
                if (endCrystal == null
                        || endCrystal.isRemoved()
                        || !endCrystal.isAlive()
                        || l - this.bobStartMs > 750L) {
                    this.bob = AutoCrystal.Bob.BACK;
                    this.tickBack(minecraft);
                    return;
                }

                this.tickToCrystal(minecraft, l, endCrystal);
                break;
            case BACK:
                this.tickBack(minecraft);
        }
    }

    private void tickToCrystal(Minecraft minecraft, long l, EndCrystal endCrystal) {
        float[] f = this.aiming ? new float[] {this.aimYaw, this.aimPitch} : null;
        float[] g = crystalAim(minecraft, endCrystal);
        this.stepAim(minecraft, g[0], g[1]);
        if (f != null && l >= this.breakReadyAt) {
            if (rayHitsEntity(minecraft, f[0], f[1], endCrystal)) {
                this.watchIfLethal(minecraft, endCrystal, l);
                minecraft.gameMode.attack(minecraft.player, endCrystal);
                PlaceArbiter.strike();
                Swings.attack(minecraft.player);
                this.lastAttackedCrystalId = endCrystal.getId();
                this.breakReadyAt = l + this.breakDelayMs();
            }
        }
    }

    private void tickBack(Minecraft minecraft) {
        if (!this.aiming) {
            this.finishBob();
        } else {
            float f = minecraft.player.getYRot();
            float g = minecraft.player.getXRot();
            this.stepAim(minecraft, f, g);
            float h = Mth.wrapDegrees(f - this.aimYaw);
            if (Math.abs(h) < 0.5F && Math.abs(g - this.aimPitch) < 0.5F) {
                this.finishBob();
            }
        }
    }

    private void finishBob() {
        if (this.aiming) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
        this.bob = AutoCrystal.Bob.NONE;
        this.lastBase = null;
    }

    private void stepAim(Minecraft minecraft, float f, float g) {
        float h = this.aiming ? this.aimYaw : minecraft.player.getYRot();
        float i = this.aiming ? this.aimPitch : minecraft.player.getXRot();
        float j = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
        float k = stepAngle(h, f, j);
        float l = Nums.clamp(stepAngle(i, g, j), -90.0F, 90.0F);
        float[] m = CustomRotations.shape(this, h, i, f, g, k, l);
        this.aimYaw = m[0];
        this.aimPitch = Nums.clamp(m[1], -90.0F, 90.0F);
        this.aiming = true;
        AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
    }

    private static float stepAngle(float f, float g, float h) {
        float i = Mth.wrapDegrees(g - f);
        return Math.abs(i) <= h ? f + i : f + Math.signum(i) * h;
    }

    private void onFrame() {
        if (this.isEnabled()) {
            if (this.aiming && !this.killStopped) {
                AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
            }
        }
    }

    private static boolean rayHitsEntity(
            Minecraft minecraft, float f, float g, EndCrystal endCrystal) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = minecraft.player.entityInteractionRange();
        Vec3 vec31 = vec3.add(AimAssist.getRotationVector(g, f).scale(d));
        Optional<Vec3> optional =
                endCrystal.getBoundingBox().inflate(endCrystal.getPickRadius()).clip(vec3, vec31);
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

    private static float[] crystalAim(Minecraft minecraft, EndCrystal endCrystal) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        AABB aABB = endCrystal.getBoundingBox().deflate(0.25);
        Vec3 vec31 = aABB.getCenter();
        double d = vec3.distanceTo(vec31);
        Vec3 vec32 = vec3.add(minecraft.player.getViewVector(1.0F).scale(d));
        Vec3 vec33 =
                new Vec3(
                        Nums.clamp(vec32.x, aABB.minX, aABB.maxX),
                        Nums.clamp(vec32.y, aABB.minY, aABB.maxY),
                        Nums.clamp(vec32.z, aABB.minZ, aABB.maxZ));
        Vec3 vec34 = vec33.subtract(vec3);
        double e = Math.sqrt(vec34.x * vec34.x + vec34.z * vec34.z);
        return new float[] {
            (float) (Math.atan2(-vec34.x, vec34.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec34.y, e) * -180.0 / Math.PI)
        };
    }

    private static boolean crosshairOn(Minecraft minecraft, EndCrystal endCrystal) {
        return minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() == endCrystal;
    }

    private static boolean inReach(Minecraft minecraft, EndCrystal endCrystal) {
        double d = minecraft.player.entityInteractionRange();
        Vec3 vec3 = minecraft.player.getEyePosition();
        AABB aABB = endCrystal.getBoundingBox();
        double e = Nums.clamp(vec3.x, aABB.minX, aABB.maxX);
        double f = Nums.clamp(vec3.y, aABB.minY, aABB.maxY);
        double g = Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ);
        return vec3.distanceToSqr(e, f, g) <= d * d;
    }

    private static EndCrystal crystalById(Minecraft minecraft, int i) {
        return minecraft.level.getEntity(i) instanceof EndCrystal endCrystal ? endCrystal : null;
    }

    private boolean stopOnKill() {
        return (Boolean) this.getSetting("Stop On Kill", true);
    }

    private void clearKillState() {
        this.killStopped = false;
        this.killWatch.clear();
        this.killWatchUntil = 0L;
        this.aliveSeen.clear();
    }

    public static void onEntityDeath(Entity entity) {
        AutoCrystal autoCrystal = INSTANCE;
        Minecraft minecraft = Minecraft.getInstance();
        if (autoCrystal != null && autoCrystal.isEnabled() && autoCrystal.stopOnKill()) {
            if (entity instanceof Player player && minecraft.player != null) {
                if (!AimAssist.isSelfLike(player)) {
                    if (minecraft.options.keyUse.isDown()) {
                        if (!(player.distanceToSqr(minecraft.player) > 576.0)) {
                            autoCrystal.killStopped = true;
                            autoCrystal.killWatch.clear();
                        }
                    }
                }
            }
        }
    }

    private void pollKills(Minecraft minecraft) {
        if (this.stopOnKill()
                && !this.killStopped
                && minecraft.level != null
                && minecraft.player != null) {
            for (Player player : minecraft.level.players()) {
                if (player != minecraft.player
                        && !(player.distanceToSqr(minecraft.player) > 576.0)) {
                    if (!player.isDeadOrDying() && !(player.getHealth() <= 0.0F)) {
                        this.aliveSeen.add(player.getId());
                    } else if (this.aliveSeen.contains(player.getId())) {
                        this.killStopped = true;
                        this.killWatch.clear();
                        return;
                    }
                }
            }
        }
    }

    private void watchIfLethal(Minecraft minecraft, EndCrystal endCrystal, long l) {
        if (this.stopOnKill()
                && !this.killStopped
                && minecraft.level != null
                && minecraft.player != null) {
            Vec3 vec3 = endCrystal.position();
            boolean bl = false;

            for (Player player : minecraft.level.players()) {
                if (player != minecraft.player
                        && !player.isDeadOrDying()
                        && !player.isSpectator()
                        && !(player.distanceToSqr(vec3) > 144.0)) {
                    float f = player.getHealth() + player.getAbsorptionAmount();
                    float g = CrystalDamage.worstCase(minecraft, vec3, player);
                    if (g > 0.0F && g * 1.15F + 0.5F >= f) {
                        this.killWatch.put(player.getId(), f);
                        bl = true;
                    }
                }
            }

            if (bl) {
                int i = 0;

                try {
                    PlayerInfo playerInfo =
                            minecraft.getConnection() == null
                                    ? null
                                    : minecraft
                                            .getConnection()
                                            .getPlayerInfo(minecraft.player.getUUID());
                    if (playerInfo != null) {
                        i = playerInfo.getLatency();
                    }
                } catch (Throwable throwable) {
                }

                this.killWatchUntil = l + Math.max(600L, i * 2L + 350L);
            }
        }
    }

    private boolean actionsBlocked(Minecraft minecraft, long l) {
        if (!this.stopOnKill()) {
            return false;
        }

        if (this.killStopped) {
            return true;
        }

        if (this.killWatch.isEmpty()) {
            return false;
        }

        if (l >= this.killWatchUntil) {
            this.killWatch.clear();
            return false;
        }

        Iterator<Map.Entry<Integer, Float>> iterator = this.killWatch.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<Integer, Float> entry = iterator.next();
            if ((minecraft.level == null
                                    ? null
                                    : minecraft.level.getEntity((Integer) entry.getKey()))
                            instanceof Player player
                    && !player.isRemoved()) {
                if (player.isDeadOrDying() || player.getHealth() <= 0.0F) {
                    this.killStopped = true;
                    this.killWatch.clear();
                    return true;
                }

                float f = player.getHealth() + player.getAbsorptionAmount();
                if (f < (Float) entry.getValue() - 0.01F) {
                    iterator.remove();
                }
            } else {
                iterator.remove();
            }
        }

        return !this.killWatch.isEmpty();
    }

    public void beginHandoff(int i) {
        if (this.isEnabled()) {
            if (this.stage == AutoCrystal.Stage.IDLE) {
                long l = System.currentTimeMillis();
                this.savedSlot = i;
                this.lastAttackedCrystalId = -1;
                this.placeReadyAt = 0L;
                this.breakReadyAt = l + this.breakDelayMs();
                this.stage = AutoCrystal.Stage.NORMAL;
            }
        }
    }

    private void resetState() {
        if (this.aiming) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
        this.bob = AutoCrystal.Bob.NONE;
        this.lastBase = null;
        this.bobCrystalId = -1;
        this.stage = AutoCrystal.Stage.IDLE;
        this.stageReadyAt = 0L;
        this.lastAttackedCrystalId = -1;
        this.placeReadyAt = 0L;
        this.breakReadyAt = 0L;
    }

    private void beginRestoreSlot(Minecraft minecraft, long l) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            if (!(Boolean) this.getSetting("Swap Back", true)) {
                this.savedSlot = -1;
            } else {
                long m = this.swapBackDelayMs();
                if (m <= 0L) {
                    this.restoreSlotNow(minecraft);
                } else {
                    this.swapBackReadyAt = l + m;
                }
            }
        }
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.swapBackReadyAt = 0L;
    }

    private void simulateUse(Minecraft minecraft) {
        if (PlaceArbiter.tryPlace()) {
            AccessorCompat.addClick(minecraft.options.keyUse);
        }
    }

    private void simulateAttack(Minecraft minecraft) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            minecraft.gameMode.attack(minecraft.player, entityHitResult.getEntity());
            PlaceArbiter.strike();
            Swings.attack(minecraft.player);
        }
    }

    private EndCrystal findCrystalAbove(Minecraft minecraft, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos.above()).inflate(0.2, 1.0, 0.2);

        for (EndCrystal endCrystal : minecraft.level.getEntitiesOfClass(EndCrystal.class, aABB)) {
            if (!endCrystal.isRemoved()
                    && BlockPos.containing(endCrystal.position()).below().equals(blockPos)) {
                return endCrystal;
            }
        }

        return null;
    }

    private boolean hasCrystalOnBlock(Minecraft minecraft, BlockPos blockPos) {
        return this.findCrystalAbove(minecraft, blockPos) != null;
    }

    private boolean crystalIsAlive(Minecraft minecraft, int i) {
        return minecraft.level.getEntity(i) instanceof EndCrystal endCrystal
                && !endCrystal.isRemoved()
                && endCrystal.isAlive();
    }

    private boolean workWithAllows(Minecraft minecraft) {
        boolean bl = (Boolean) this.getSetting("Work with Crystal", true);
        boolean bl1 = (Boolean) this.getSetting("Work with Sword", true);
        boolean bl2 = (Boolean) this.getSetting("Work with Totem", true);
        boolean bl3 = (Boolean) this.getSetting("Work with Fist", true);
        if (!bl && !bl1 && !bl2 && !bl3) {
            return true;
        } else {
            ItemStack itemStack = minecraft.player.getMainHandItem();
            if (bl && itemStack.is(Items.END_CRYSTAL)) {
                return true;
            } else if (bl1 && itemStack.is(ItemTags.SWORDS)) {
                return true;
            } else {
                return bl2 && itemStack.is(Items.TOTEM_OF_UNDYING)
                        ? true
                        : bl3 && itemStack.isEmpty();
            }
        }
    }

    private boolean hasCrystalInHotbar(Minecraft minecraft) {
        return this.findSlot(minecraft, Items.END_CRYSTAL) != -1;
    }

    private int findSlot(Minecraft minecraft, Item item) {
        for (int i = 0; i < 9; i++) {
            if (minecraft.player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }

        return -1;
    }

    private void swapTo(Minecraft minecraft, int i) {
        if (this.savedSlot == -1) {
            this.savedSlot = getSelected(minecraft.player.getInventory());
        }

        setSelected(minecraft.player.getInventory(), i);
    }

    private static int getSelected(Inventory inventory) {
        return InventoryHelper.getSelected(inventory);
    }

    private static void setSelected(Inventory inventory, int i) {
        InventoryHelper.setSelected(inventory, i);
    }

    private long switchDelayMs() {
        return this.randomMs("Switch Delay", 1L, 50L);
    }

    private long placeDelayMs() {
        return this.randomMs("Place Delay", 50L, 100L);
    }

    private long breakDelayMs() {
        return this.randomMs("Break Delay", 50L, 100L);
    }

    private long swapBackDelayMs() {
        return this.randomMs("Swap Back Delay", 50L, 100L);
    }

    private long randomMs(String string, long l, long m) {
        String string1 = String.valueOf(string);
        long n = toLong(this.getSetting(string1 + "_lo", l));
        String string2 = String.valueOf(string);
        long o = toLong(this.getSetting(string2 + "_hi", m));
        if (o < n) {
            o = n;
        }

        return n == o ? n : n + this.rng.nextLong(o - n + 1L);
    }

    private static long toLong(Object object) {
        if (object == null) {
            return 0L;
        } else if (object instanceof Number number) {
            return number.longValue();
        } else {
            try {
                return Long.parseLong(object.toString());
            } catch (NumberFormatException numberFormatException) {
                return 0L;
            }
        }
    }

    private enum Bob {
        NONE,
        TO_CRYSTAL,
        BACK;

        private static AutoCrystal.Bob[] $values() {
            return new AutoCrystal.Bob[] {NONE, TO_CRYSTAL, BACK};
        }

    }

    private enum Stage {
        IDLE,
        SWITCH_CRYSTAL,
        NORMAL;

        private static AutoCrystal.Stage[] $values() {
            return new AutoCrystal.Stage[] {IDLE, SWITCH_CRYSTAL, NORMAL};
        }

    }
}
