package dev.clarity.modules.combat;

import dev.clarity.EventStartAttack;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerFrameEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.AutoWeb;
import dev.clarity.modules.utility.Targets;
import dev.clarity.render.TrapBoxRenderer;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import dev.clarity.util.ThemeColors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoTrap extends ModuleBase {
    private static AutoTrap instance;
    private static final double FACE_MARGIN = 0.05;
    private final Map<BlockPos, Integer> pendingSupports = new HashMap<>();
    private final List<AutoTrap.RenderEntry> renderEntries = new CopyOnWriteArrayList<>();
    private int ticks = 0;
    private int nextActionTick = 0;
    private int savedSlot = -1;
    private int lastSetSlot = -1;
    private int swapBackAtTick = -1;
    private AutoTrap.PlacementJob legitJob = null;
    private int legitPlaceAtTick = 0;
    private int legitStartedTick = 0;
    private static final int LEGIT_STALL_TICKS = 5;
    private volatile AutoTrap.PlacementJob pendingLegitJob = null;
    private volatile List<AutoTrap.PlacementJob> pendingInstantJobs = null;
    private long webWaitStart = 0L;
    private volatile boolean attackedThisTick = false;
    private boolean rotating = false;
    private float rotYaw;
    private float rotPitch;
    private UUID cachedTargetId = null;
    private Vec3 cachedTargetPos = null;
    private List<BlockPos> cachedCage = List.of();
    private static final double CACHE_REBUILD_DIST_SQ = 0.0025;
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private static final long RENDER_START_NS;

    public AutoTrap() {
        super("Auto Trap", "Combat");
        instance = this;
        WorldRenderEvent.register(this::onWorldRender);
        PerFrameEvents.register(this::onFrame);
        ModuleRegistry.POST_MODULE_TICK.add(this::placePending);
        PerAttackEvents.register(eventStartAttack -> this.attackedThisTick = true);
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick) minecraft -> this.attackedThisTick = false);
    }

    public static AutoTrap getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        this.hardReset();
    }

    @Override
    public void onDisable() {
        this.restoreSlotNow(Minecraft.getInstance());
        this.stopRotating();
        this.hardReset();
    }

    private void hardReset() {
        this.nextActionTick = 0;
        this.swapBackAtTick = -1;
        this.legitJob = null;
        this.pendingLegitJob = null;
        this.pendingInstantJobs = null;
        this.rotating = false;
        this.attackedThisTick = false;
        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.cachedTargetId = null;
        this.cachedTargetPos = null;
        this.cachedCage = List.of();
        this.renderEntries.clear();
        this.pendingSupports.clear();
    }

    private boolean waitForWeb(Minecraft minecraft, LivingEntity livingEntity) {
        if (ModuleRegistry.get("Auto Web") instanceof AutoWeb autoWeb
                && autoWeb.isEnabled()
                && minecraft.level != null) {
            BlockPos blockPos = livingEntity.blockPosition();
            boolean bl =
                    minecraft.level.getBlockState(blockPos).is(Blocks.COBWEB)
                            || minecraft.level.getBlockState(blockPos.above()).is(Blocks.COBWEB);
            if (bl) {
                this.webWaitStart = 0L;
                return false;
            }

            long l = System.currentTimeMillis();
            if (this.webWaitStart == 0L) {
                this.webWaitStart = l;
            }

            return l - this.webWaitStart < 1500L;
        } else {
            this.webWaitStart = 0L;
            return false;
        }
    }

    private void placePending() {
        if (!this.isEnabled()) {
            this.pendingLegitJob = null;
            this.pendingInstantJobs = null;
        } else if (this.attackedThisTick) {
            this.pendingLegitJob = null;
            this.pendingInstantJobs = null;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
                this.pendingLegitJob = null;
                this.pendingInstantJobs = null;
            } else if (this.pendingLegitJob != null || this.pendingInstantJobs != null) {
                if (minecraft.options.keyAttack.isDown() && minecraft.crosshairPickEntity != null) {
                    this.pendingLegitJob = null;
                    this.pendingInstantJobs = null;
                } else if (!PlaceArbiter.tryPlace()) {
                    this.pendingLegitJob = null;
                    this.pendingInstantJobs = null;
                } else {
                    AutoTrap.PlacementJob placementJob = this.pendingLegitJob;
                    this.pendingLegitJob = null;
                    if (placementJob != null) {
                        boolean bl = this.executePlace(minecraft, placementJob);
                        if (bl) {
                            int j = msToTicks((Integer) this.getSetting("Place Delay", 0));
                            this.nextActionTick = this.ticks + Math.max(0, j);
                        }
                    } else {
                        List<AutoTrap.PlacementJob> list = this.pendingInstantJobs;
                        this.pendingInstantJobs = null;
                        if (list != null && !list.isEmpty()) {
                            AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
                            this.setRightClickDelay(minecraft, 0);
                            Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
                            int i = 0;

                            for (AutoTrap.PlacementJob placementJob1 :
                                    (Iterable<AutoTrap.PlacementJob>) list) {
                                if (this.airPlaceNoSwing(minecraft, placementJob1)) {
                                    i++;
                                }
                            }

                            if (i > 0) {
                                int k = msToTicks((Integer) this.getSetting("Place Delay", 0));
                                this.nextActionTick = this.ticks + Math.max(0, k);
                            }
                        }
                    }
                }
            }
        }
    }

    private void onFrame() {
        if (this.isEnabled() && this.rotating) {
            AimAssist.setSilentRotation(this.rotYaw, this.rotPitch);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            this.ticks++;
            if (!this.pendingSupports.isEmpty()) {
                int i = this.confirmTicks() + 20;
                this.pendingSupports.values().removeIf(integer -> this.ticks - integer > i);
            }

            if (minecraft.gui.screen() != null) {
                this.stopRotating();
                this.legitJob = null;
            } else {
                if (this.savedSlot != -1 && this.playerChangedSlot(minecraft)) {
                    this.savedSlot = -1;
                    this.swapBackAtTick = -1;
                }

                LivingEntity livingEntity = this.findTarget(minecraft);
                if (livingEntity != null && this.waitForWeb(minecraft, livingEntity)) {
                    this.legitJob = null;
                    this.stopRotating();
                    this.scheduleSwapBack();
                    this.tickSwapBack(minecraft);
                } else {
                    if (livingEntity == null) {
                        this.invalidateCache();
                    } else {
                        this.refreshCacheIfNeeded(livingEntity);
                    }

                    List<AutoTrap.PlacementJob> list =
                            livingEntity == null
                                    ? List.of()
                                    : this.buildJobsFromCage(
                                            minecraft, livingEntity, Collections.emptySet());
                    if (livingEntity != null && !list.isEmpty()) {
                        this.swapBackAtTick = -1;
                        if (this.ticks >= this.nextActionTick) {
                            if ("Legit".equals(this.getSetting("Mode", "Instant"))) {
                                this.tickLegit(minecraft, livingEntity, list);
                            } else {
                                this.tickInstant(minecraft, livingEntity, list);
                            }
                        }
                    } else {
                        this.legitJob = null;
                        this.stopRotating();
                        this.scheduleSwapBack();
                        this.tickSwapBack(minecraft);
                    }
                }
            }
        }
    }

    private void tickInstant(Minecraft minecraft, LivingEntity livingEntity, List<AutoTrap.PlacementJob> list) {
        this.stopRotating();
        if (!this.attackedThisTick) {
            int i = this.acquireBlockSlot(minecraft);
            if (i != -1) {
                if (this.selectSlot(minecraft, i)) {
                    this.pendingInstantJobs = new ArrayList<>(list);
                }
            }
        }
    }

    private boolean airPlace(Minecraft minecraft, AutoTrap.PlacementJob placementJob) {
        Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
        InteractionResult interactionResult =
                minecraft.gameMode.useItemOn(
                        minecraft.player, InteractionHand.MAIN_HAND, placementJob.hit());
        if (interactionResult.consumesAction()) {
            this.pendingSupports.put(placementJob.pos().immutable(), this.ticks);
            this.addRenderEntry(placementJob.pos());
            return true;
        } else {
            return false;
        }
    }

    private boolean airPlaceNoSwing(Minecraft minecraft, AutoTrap.PlacementJob placementJob) {
        InteractionResult interactionResult =
                minecraft.gameMode.useItemOn(
                        minecraft.player, InteractionHand.MAIN_HAND, placementJob.hit());
        if (interactionResult.consumesAction()) {
            this.pendingSupports.put(placementJob.pos().immutable(), this.ticks);
            this.addRenderEntry(placementJob.pos());
            return true;
        } else {
            return false;
        }
    }

    private void tickLegit(Minecraft minecraft, LivingEntity livingEntity, List<AutoTrap.PlacementJob> list) {
        int i = this.acquireBlockSlot(minecraft);
        if (i == -1) {
            this.legitJob = null;
            this.stopRotating();
        } else {
            boolean bl = InventoryHelper.getSelected(minecraft.player.getInventory()) != i;
            if (this.selectSlot(minecraft, i)) {
                if (bl) {
                    this.legitPlaceAtTick =
                            this.ticks
                                    + msToTicks(
                                            randomInRange(
                                                    (Integer) this.getSetting("Swap Delay_lo", 0),
                                                    (Integer) this.getSetting("Swap Delay_hi", 0)));
                }

                AutoTrap.PlacementJob placementJob =
                        this.rotating && this.ticks >= this.legitPlaceAtTick
                                ? this.jobInSight(minecraft, list)
                                : null;
                if (placementJob != null) {
                    this.pendingLegitJob = placementJob;
                    if (this.legitJob != null && this.legitJob.pos().equals(placementJob.pos())) {
                        this.legitJob = null;
                    }
                }

                AutoTrap.PlacementJob placementJob1 = null;
                if (this.legitJob != null && this.ticks - this.legitStartedTick <= 5) {
                    for (AutoTrap.PlacementJob placementJob2 :
                            (Iterable<AutoTrap.PlacementJob>) list) {
                        if (placementJob2.pos().equals(this.legitJob.pos())) {
                            placementJob1 = placementJob2;
                            break;
                        }
                    }
                }

                if (placementJob1 == null) {
                    for (AutoTrap.PlacementJob placementJob3 :
                            (Iterable<AutoTrap.PlacementJob>) list) {
                        if ((placementJob == null
                                        || !placementJob3.pos().equals(placementJob.pos()))
                                && (this.legitJob == null
                                        || list.size() <= 1
                                        || !placementJob3.pos().equals(this.legitJob.pos()))) {
                            placementJob1 = placementJob3;
                            break;
                        }
                    }

                    this.legitStartedTick = this.ticks;
                }

                this.legitJob = placementJob1;
                if (placementJob1 != null) {
                    this.rotateToFace(minecraft, placementJob1);
                }
            }
        }
    }

    private AutoTrap.PlacementJob jobInSight(Minecraft minecraft, List<AutoTrap.PlacementJob> list) {
        if ((Boolean) this.getSetting("Piercing", false)) {
            if (this.legitJob != null
                    && !(Math.abs(wrapDegrees(this.rotYaw - this.legitJob.yaw())) > 3.0F)
                    && !(Math.abs(this.rotPitch - this.legitJob.pitch()) > 3.0F)) {
                for (AutoTrap.PlacementJob placementJob1 :
                        (Iterable<AutoTrap.PlacementJob>) list) {
                    if (placementJob1.pos().equals(this.legitJob.pos())) {
                        return placementJob1;
                    }
                }

                return null;
            } else {
                return null;
            }
        } else {
            BlockHitResult blockHitResult = rayFromRotation(minecraft, this.rotYaw, this.rotPitch);
            if (blockHitResult == null) {
                return null;
            }

            BlockPos blockPos =
                    blockHitResult.getBlockPos().relative(blockHitResult.getDirection());

            for (AutoTrap.PlacementJob placementJob :
                    (Iterable<AutoTrap.PlacementJob>) list) {
                if (placementJob.pos().equals(blockPos)
                        && this.isConfirmed(blockHitResult.getBlockPos())
                        && !isInteractable(
                                minecraft.level.getBlockState(blockHitResult.getBlockPos()))) {
                    return new AutoTrap.PlacementJob(
                            blockPos,
                            new BlockHitResult(
                                    blockHitResult.getLocation(),
                                    blockHitResult.getDirection(),
                                    blockHitResult.getBlockPos(),
                                    false),
                            this.rotYaw,
                            this.rotPitch);
                }
            }

            return null;
        }
    }

    private void invalidateCache() {
        this.cachedTargetId = null;
        this.cachedTargetPos = null;
        this.cachedCage = List.of();
    }

    private void refreshCacheIfNeeded(LivingEntity livingEntity) {
        Vec3 vec3 = livingEntity.position();
        if (!livingEntity.getUUID().equals(this.cachedTargetId)
                || this.cachedTargetPos == null
                || !(this.cachedTargetPos.distanceToSqr(vec3) < 0.0025)) {
            this.cachedTargetId = livingEntity.getUUID();
            this.cachedTargetPos = vec3;
            this.cachedCage = this.buildCage(livingEntity);
        }
    }

    private List<BlockPos> buildCage(LivingEntity livingEntity) {
        AABB aABB = livingEntity.getBoundingBox();
        int i = (int) Math.floor(aABB.minY + 0.01);
        int j = Math.max(1, (int) Math.ceil(aABB.maxY - i - 0.01));
        int k = (int) Math.floor(aABB.minX + 0.001);
        int l = (int) Math.floor(aABB.maxX - 0.001);
        int m = (int) Math.floor(aABB.minZ + 0.001);
        int n = (int) Math.floor(aABB.maxZ - 0.001);
        HashSet<Long> hashSet = new HashSet<>();

        for (int o = k; o <= l; o++) {
            for (int p = m; p <= n; p++) {
                hashSet.add(colKey(o, p));
            }
        }

        LinkedHashSet<BlockPos> linkedHashSet = new LinkedHashSet<>();
        if ((Boolean) this.getSetting("Floor", true)) {
            for (int v = k; v <= l; v++) {
                for (int q = m; q <= n; q++) {
                    linkedHashSet.add(new BlockPos(v, i - 1, q));
                }
            }
        }

        for (int w = 0; w < j; w++) {
            int y = i + w;

            for (int r = k; r <= l; r++) {
                for (int s = m; s <= n; s++) {
                    for (Direction direction : Plane.HORIZONTAL) {
                        int t = r + direction.getStepX();
                        int u = s + direction.getStepZ();
                        if (!hashSet.contains(colKey(t, u))) {
                            linkedHashSet.add(new BlockPos(t, y, u));
                        }
                    }
                }
            }
        }

        if ((Boolean) this.getSetting("Roof", true)) {
            for (int x = k; x <= l; x++) {
                for (int z = m; z <= n; z++) {
                    linkedHashSet.add(new BlockPos(x, i + j, z));
                }
            }
        }

        return new ArrayList<>(linkedHashSet);
    }

    private List<AutoTrap.PlacementJob> buildJobsFromCage(Minecraft minecraft, LivingEntity livingEntity, Set set) {
        boolean bl = "Legit".equals(this.getSetting("Mode", "Instant"));
        boolean bl1 = (Boolean) this.getSetting("Piercing", false);
        boolean bl2 = !bl || bl1;
        ArrayList<AutoTrap.PlacementJob> arrayList = new ArrayList<>();
        AABB aABB = livingEntity.getBoundingBox();

        for (BlockPos blockPos : (Iterable<BlockPos>) this.cachedCage) {
            if (!set.contains(blockPos)
                    && minecraft.level.getBlockState(blockPos).canBeReplaced()
                    && !blockedByEntity(minecraft, blockPos)) {
                AutoTrap.PlacementJob placementJob = this.findPlacement(minecraft, blockPos, bl2);
                if (placementJob != null) {
                    arrayList.add(placementJob);
                }
            }
        }

        if (arrayList.isEmpty()
                && (Boolean) this.getSetting("Roof", true)
                && !this.cachedCage.isEmpty()) {
            int i = ((BlockPos) this.cachedCage.get(this.cachedCage.size() - 1)).getY();

            for (BlockPos blockPos2 : (Iterable<BlockPos>) this.cachedCage) {
                if (blockPos2.getY() == i
                        && minecraft.level.getBlockState(blockPos2).canBeReplaced()) {
                    for (Direction direction : Plane.HORIZONTAL) {
                        BlockPos blockPos1 = blockPos2.relative(direction);
                        if (!set.contains(blockPos1)
                                && blockPos1.getY() == i
                                && !new AABB(blockPos1).intersects(aABB)
                                && minecraft.level.getBlockState(blockPos1).canBeReplaced()
                                && this.hasConfirmedSolidNeighbour(minecraft, blockPos1)
                                && !blockedByEntity(minecraft, blockPos1)) {
                            AutoTrap.PlacementJob placementJob1 =
                                    this.findPlacement(minecraft, blockPos1, bl2);
                            if (placementJob1 != null) {
                                arrayList.add(placementJob1);
                            }
                        }
                    }
                }
            }
        }

        if (bl && !arrayList.isEmpty()) {
            arrayList.sort(
                    Comparator.comparingDouble(
                            placementJob2 ->
                                    this.rotationCost(
                                            minecraft,
                                            new float[] {
                                                placementJob2.yaw(), placementJob2.pitch()
                                            })));
        } else if (!bl && !arrayList.isEmpty()) {
            Vec3 vec3 = minecraft.player.getEyePosition();
            arrayList.sort(
                    Comparator.comparingDouble(
                            placementJob2 ->
                                    vec3.distanceToSqr(Vec3.atCenterOf(placementJob2.pos()))));
        }

        return arrayList;
    }

    private static long colKey(int i, int j) {
        return (long) i << 32 ^ j & 4294967295L;
    }

    private static boolean blockedByEntity(Minecraft minecraft, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos);

        for (Entity entity : minecraft.level.getEntities((Entity) null, aABB)) {
            if (!entity.isSpectator() && entity.isAlive() && entity.blocksBuilding) {
                return true;
            }
        }

        return false;
    }

    private boolean hasConfirmedSolidNeighbour(Minecraft minecraft, BlockPos blockPos) {
        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isSolid()
                    && !blockState.canBeReplaced()
                    && this.isConfirmed(blockPos1)) {
                return true;
            }
        }

        return false;
    }

    private AutoTrap.PlacementJob findPlacement(
            Minecraft minecraft, BlockPos blockPos, boolean bl) {
        double d = Reach.vanillaBlockReach(minecraft.player);
        double e = d * d;
        Vec3 vec3 = minecraft.player.getEyePosition();
        AutoTrap.PlacementJob placementJob = null;
        double f = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isSolid()
                    && !blockState.canBeReplaced()
                    && !isInteractable(blockState)
                    && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos1)
                    && this.isConfirmed(blockPos1)) {
                Direction direction1 = direction.getOpposite();
                Vec3 vec31 =
                        new Vec3(
                                direction1.getStepX(),
                                direction1.getStepY(),
                                direction1.getStepZ());
                Vec3 vec32 = Vec3.atCenterOf(blockPos1).add(vec31.scale(0.5));
                if (bl || !(vec3.subtract(vec32).dot(vec31) < 0.0)) {
                    List<Vec3> list = facePoints(vec32, direction1);
                    int i = bl ? 1 : list.size();

                    for (int j = 0; j < i && j < list.size(); j++) {
                        Vec3 vec33 = (Vec3) list.get(j);
                        double g = vec3.distanceToSqr(vec33);
                        if (bl || !(g > e)) {
                            if (!bl) {
                                Vec3 vec34 =
                                        vec33.add(vec33.subtract(vec3).normalize().scale(0.05));
                                BlockHitResult blockHitResult =
                                        minecraft.level.clip(
                                                new ClipContext(
                                                        vec3,
                                                        vec34,
                                                        Block.OUTLINE,
                                                        Fluid.NONE,
                                                        minecraft.player));
                                if (blockHitResult.getType() != Type.BLOCK
                                        || !blockHitResult.getBlockPos().equals(blockPos1)
                                        || blockHitResult.getDirection() != direction1) {
                                    continue;
                                }
                            }

                            float[] h = lookAngles(vec3, vec33);
                            double k = bl ? g : g + this.rotationCost(minecraft, h) * 0.01;
                            if (k < f) {
                                f = k;
                                placementJob =
                                        new AutoTrap.PlacementJob(
                                                blockPos,
                                                new BlockHitResult(
                                                        vec33, direction1, blockPos1, false),
                                                h[0],
                                                h[1]);
                            }
                        }
                    }
                }
            }
        }

        return placementJob;
    }

    private static List<Vec3> facePoints(Vec3 vec3, Direction direction) {
        ArrayList<Vec3> arrayList = new ArrayList<>(10);
        arrayList.add(vec3);
        Axis axis = direction.getAxis();
        double[] d = new double[] {-0.35, 0.0, 0.35};

        for (double e : d) {
            for (double f : d) {
                if (e != 0.0 || f != 0.0) {
                    arrayList.add(
                            switch (axis) {
                                case X -> vec3.add(0.0, e, f);
                                case Y -> vec3.add(e, 0.0, f);
                                case Z -> vec3.add(e, f, 0.0);
                                default -> throw new MatchException(null, null);
                            });
                }
            }
        }

        return arrayList;
    }

    private float rotationCost(Minecraft minecraft, float[] f) {
        float g =
                this.rotating
                        ? this.rotYaw
                        : (minecraft.player != null ? minecraft.player.getYRot() : 0.0F);
        float h =
                this.rotating
                        ? this.rotPitch
                        : (minecraft.player != null ? minecraft.player.getXRot() : 0.0F);
        return Math.abs(wrapDegrees(f[0] - g)) + Math.abs(f[1] - h);
    }

    private static boolean isInteractable(BlockState blockState) {
        if (blockState.hasBlockEntity()) {
            return true;
        }

        net.minecraft.world.level.block.Block block = blockState.getBlock();
        return block instanceof CraftingTableBlock
                || block instanceof DoorBlock
                || block instanceof TrapDoorBlock
                || block instanceof FenceGateBlock
                || block instanceof ButtonBlock
                || block instanceof LeverBlock
                || block instanceof AnvilBlock
                || block == Blocks.NOTE_BLOCK
                || block == Blocks.RESPAWN_ANCHOR;
    }

    private static BlockHitResult rayFromRotation(Minecraft minecraft, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 = AimAssist.getRotationVector(g, f);
        Vec3 vec32 = vec3.add(vec31.scale(Reach.vanillaBlockReach(minecraft.player)));
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec32, Block.OUTLINE, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private boolean executePlace(Minecraft minecraft, AutoTrap.PlacementJob placementJob) {
        InteractionResult interactionResult =
                minecraft.gameMode.useItemOn(
                        minecraft.player, InteractionHand.MAIN_HAND, placementJob.hit());
        if (!interactionResult.consumesAction()) {
            return false;
        }

        Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
        this.setRightClickDelay(minecraft, 4);
        this.pendingSupports.put(placementJob.pos().immutable(), this.ticks);
        this.addRenderEntry(placementJob.pos());
        return true;
    }

    private boolean isConfirmed(BlockPos blockPos) {
        Integer integer = (Integer) this.pendingSupports.get(blockPos);
        return integer == null || this.ticks - integer >= this.confirmTicks();
    }

    private int confirmTicks() {
        if ("Legit".equals(this.getSetting("Mode", "Instant"))) {
            return 1;
        }

        int i = 0;

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.getConnection() != null && minecraft.player != null) {
                PlayerInfo playerInfo =
                        minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
                if (playerInfo != null) {
                    i = playerInfo.getLatency();
                }
            }
        } catch (Throwable throwable) {
        }

        return Math.max(2, (i + 49) / 50 + 1);
    }

    private void rotateToFace(Minecraft minecraft, AutoTrap.PlacementJob placementJob) {
        float f = this.rotating ? this.rotYaw : minecraft.player.getYRot();
        float g = this.rotating ? this.rotPitch : minecraft.player.getXRot();
        BlockHitResult blockHitResult = placementJob.hit();
        float[] h =
                CustomRotations.shapeBox(
                        this,
                        f,
                        g,
                        minecraft.player.getEyePosition(),
                        RotationEngine.faceBox(
                                blockHitResult.getBlockPos(), blockHitResult.getDirection()),
                        blockHitResult.getLocation(),
                        placementJob.yaw(),
                        placementJob.pitch());
        this.rotYaw = f + wrapDegrees(h[0] - f);
        this.rotPitch = Math.max(-90.0F, Math.min(90.0F, h[1]));
        this.rotating = true;
        AimAssist.setSilentRotation(this.rotYaw, this.rotPitch);
    }

    private void rotateTo(float f, float g) {
        Minecraft minecraft = Minecraft.getInstance();
        float h =
                this.rotating
                        ? this.rotYaw
                        : (minecraft.player != null ? minecraft.player.getYRot() : f);
        float i =
                this.rotating
                        ? this.rotPitch
                        : (minecraft.player != null ? minecraft.player.getXRot() : g);
        float[] j = CustomRotations.shape(this, h, i, f, g, f, g);
        f = j[0];
        g = j[1];
        if (this.rotating) {
            this.rotYaw = this.rotYaw + wrapDegrees(f - this.rotYaw);
        } else {
            minecraft = Minecraft.getInstance();
            h = minecraft.player != null ? minecraft.player.getYRot() : f;
            this.rotYaw = h + wrapDegrees(f - h);
        }

        this.rotPitch = Math.max(-90.0F, Math.min(90.0F, g));
        this.rotating = true;
        AimAssist.setSilentRotation(this.rotYaw, this.rotPitch);
    }

    private void stopRotating() {
        if (this.rotating) {
            AimAssist.clearSilentRotation();
        }

        this.rotating = false;
    }

    private int acquireBlockSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        boolean bl = (Boolean) this.getSetting("Block Whitelist", false);
        Set set = bl ? this.buildWhitelistSet() : Collections.emptySet();
        int i = InventoryHelper.getSelected(inventory);
        if (isUsableBlock(inventory.getItem(i), bl, set)) {
            return i;
        }

        if (!(Boolean) this.getSetting("Swap", true)) {
            return -1;
        }

        int j = -1;

        for (int k = 0; k < 9; k++) {
            ItemStack itemStack = inventory.getItem(k);
            if (isUsableBlock(itemStack, bl, set)) {
                net.minecraft.world.level.block.Block block =
                        ((BlockItem) itemStack.getItem()).getBlock();
                if (block == Blocks.OBSIDIAN || block == Blocks.CRYING_OBSIDIAN) {
                    return k;
                }

                if (j == -1) {
                    j = k;
                }
            }
        }

        return j;
    }

    private static boolean isUsableBlock(ItemStack itemStack, boolean bl, Set set) {
        if (!itemStack.isEmpty() && itemStack.getItem() instanceof BlockItem blockItem) {
            net.minecraft.world.level.block.Block block = blockItem.getBlock();
            if (bl && !set.isEmpty()) {
                String string = BuiltInRegistries.ITEM.getKey(itemStack.getItem()).getPath();
                return set.contains(string);
            }

            if (block instanceof FallingBlock) {
                return false;
            }

            BlockState blockState = block.defaultBlockState();
            return blockState.isSolid() && !isInteractable(blockState);
        } else {
            return false;
        }
    }

    private boolean selectSlot(Minecraft minecraft, int i) {
        int j = InventoryHelper.getSelected(minecraft.player.getInventory());
        if (j == i) {
            this.lastSetSlot = i;
            return true;
        }

        if (!(Boolean) this.getSetting("Swap", true)) {
            return false;
        }

        if (this.savedSlot == -1) {
            this.savedSlot = j;
        }

        InventoryHelper.setSelected(minecraft.player.getInventory(), i);
        this.lastSetSlot = i;
        return true;
    }

    private void scheduleSwapBack() {
        if (this.savedSlot != -1 && this.swapBackAtTick == -1) {
            if (!(Boolean) this.getSetting("Swap Back", true)) {
                this.savedSlot = -1;
                this.lastSetSlot = -1;
            } else {
                int i =
                        msToTicks(
                                randomInRange(
                                        (Integer) this.getSetting("Swap Back Delay_lo", 50),
                                        (Integer) this.getSetting("Swap Back Delay_hi", 150)));
                this.swapBackAtTick = this.ticks + Math.max(1, i);
            }
        }
    }

    private void tickSwapBack(Minecraft minecraft) {
        if (this.swapBackAtTick != -1 && this.ticks >= this.swapBackAtTick) {
            this.restoreSlotNow(minecraft);
            this.swapBackAtTick = -1;
        }
    }

    private boolean playerChangedSlot(Minecraft minecraft) {
        return this.lastSetSlot != -1 && minecraft.player != null
                ? InventoryHelper.getSelected(minecraft.player.getInventory()) != this.lastSetSlot
                : false;
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.lastSetSlot = -1;
    }

    private Set buildWhitelistSet() {
        List list = (List) this.getSetting("Whitelist Blocks", new ArrayList<>());
        HashSet hashSet = new HashSet<>();

        for (Object object : list) {
            if (object instanceof String string) {
                hashSet.add(
                        string.contains(":")
                                ? string.substring(string.indexOf(58) + 1)
                                : string);
            } else if (object instanceof Map map) {
                Object object1 = map.get("id");
                if (object1 != null) {
                    String string1 = object1.toString();
                    hashSet.add(
                            string1.contains(":")
                                    ? string1.substring(string1.indexOf(58) + 1)
                                    : string1);
                }
            }
        }

        return hashSet;
    }

    private LivingEntity findTarget(Minecraft minecraft) {
        double d = (Double) this.getSetting("Range", 5.0);
        ArrayList<Entity> arrayList = new ArrayList<>();
        Targets.collect(minecraft, d, null, arrayList);
        if (arrayList.isEmpty()) {
            return null;
        }

        LivingEntity livingEntity = Targets.getTarget(arrayList, minecraft.player);
        return livingEntity != null ? livingEntity : (LivingEntity) arrayList.get(0);
    }

    private void addRenderEntry(BlockPos blockPos) {
        if ((Boolean) this.getSetting("Render", false)) {
            this.renderEntries.add(
                    new AutoTrap.RenderEntry(
                            blockPos, System.currentTimeMillis(), (float) Math.random()));
        }
    }

    private void onWorldRender(PoseStack poseStack, float u) {
        if (this.isEnabled() && (Boolean) this.getSetting("Render", false)) {
            long l = System.currentTimeMillis();
            long m = Math.max(100, (Integer) this.getSetting("Fade Time", 750));
            this.renderEntries.removeIf(renderEntry3 -> l - renderEntry3.placedAtMs() > m);
            if (!this.renderEntries.isEmpty()) {
                int i = parseRgb((String) this.getSetting("Render Color", "#3a7fcc"));
                int j = parseRgb((String) this.getSetting("Second Color", "#9b6bff"));
                float f = clamp01((Float) this.getSetting("Fill Opacity", 0.35F));
                float g = clamp01((Float) this.getSetting("Outline Opacity", 0.9F));
                boolean bl = (Boolean) this.getSetting("Grow Animation", true);
                boolean bl1 = (Boolean) this.getSetting("Through Walls", false);
                String string = (String) this.getSetting("Render Mode", "Shader Glow");
                if ("Shader Glow".equals(string)) {
                    GlowBoxes.begin();

                    for (var renderEntry1 :
                            (Iterable<AutoTrap.RenderEntry>) this.renderEntries) {
                        float p = 1.0F - (float) (l - renderEntry1.placedAtMs()) / (float) m;
                        if (!(p <= 0.0F)) {
                            float r = p < 0.35F ? p / 0.35F : 1.0F;
                            AABB aABB = entryBox(renderEntry1, l, m, bl);
                            GlowBoxes.box(
                                    aABB.minX - 0.004,
                                    aABB.minY - 0.004,
                                    aABB.minZ - 0.004,
                                    aABB.maxX + 0.004,
                                    aABB.maxY + 0.004,
                                    aABB.maxZ + 0.004,
                                    i & 16777215,
                                    r * r * (3.0F - 2.0F * r),
                                    bl1);
                        }
                    }

                    GlowBoxes.draw(new GlowBoxes.Style(12.0F, 1.1F, f * 0.5F, g > 0.05F));
                } else {
                    int k = TrapBoxRenderer.style(string);
                    if (k < 0) {
                        for (var renderEntry2 :
                                (Iterable<AutoTrap.RenderEntry>) this.renderEntries) {
                            float q = 1.0F - (float) (l - renderEntry2.placedAtMs()) / (float) m;
                            if (!(q <= 0.0F)) {
                                int s = Math.round(q * f * 255.0F) & 0xFF;
                                int t = s << 24 | i & 16777215;
                                ClarityRenderUtils.drawBoxes(
                                        poseStack,
                                        List.of(entryBox(renderEntry2, l, m, bl)),
                                        t,
                                        0,
                                        true,
                                        false);
                            }
                        }
                    } else {
                        ArrayList<TrapBoxRenderer.Box> arrayList = new ArrayList<>();

                        for (var renderEntry :
                                (Iterable<AutoTrap.RenderEntry>) this.renderEntries) {
                            float h = 1.0F - (float) (l - renderEntry.placedAtMs()) / (float) m;
                            if (!(h <= 0.0F)) {
                                float n = h < 0.35F ? h / 0.35F : 1.0F;
                                n = n * n * (3.0F - 2.0F * n);
                                arrayList.add(
                                        new TrapBoxRenderer.Box(
                                                entryBox(renderEntry, l, m, bl),
                                                n,
                                                renderEntry.seed()));
                            }
                        }

                        float o = (float) ((System.nanoTime() - RENDER_START_NS) / 1.0E9 % 3600.0);
                        TrapBoxRenderer.render(
                                poseStack, arrayList, k, i & 16777215, j & 16777215, f, g, o, bl1);
                    }
                }
            }
        }
    }

    private static AABB entryBox(AutoTrap.RenderEntry renderEntry, long l, long m, boolean bl) {
        BlockPos blockPos = renderEntry.pos();
        double d = 1.0;
        if (bl) {
            double e = Math.min(1.0, (l - renderEntry.placedAtMs()) / 150.0);
            double f = 1.0 - Math.pow(1.0 - e, 3.0);
            d = 0.55 + 0.45 * f;
        }

        double g = 0.5 * d;
        return new AABB(
                blockPos.getX() + 0.5 - g,
                blockPos.getY() + 0.5 - g,
                blockPos.getZ() + 0.5 - g,
                blockPos.getX() + 0.5 + g,
                blockPos.getY() + 0.5 + g,
                blockPos.getZ() + 0.5 + g);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static float[] lookAngles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (-Math.atan2(vec32.y, d) * 180.0 / Math.PI)
        };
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

    private void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    private static int randomInRange(int i, int j) {
        return i >= j ? i : i + (int) (Math.random() * (j - i + 1));
    }

    private static int msToTicks(int i) {
        return Math.max(0, (i + 49) / 50);
    }

    private static int parseRgb(String string) {
        return ThemeColors.resolveRgb(string, 3833804, false);
    }

    static {
        Field field = null;

        try {
            field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
        } catch (NoSuchFieldException noSuchFieldException) {
        }

        RIGHT_CLICK_DELAY_FIELD = field;
        RENDER_START_NS = System.nanoTime();
    }

    private record PlacementJob(BlockPos pos, BlockHitResult hit, float yaw, float pitch) {}

    private record RenderEntry(BlockPos pos, long placedAtMs, float seed) {}
}
