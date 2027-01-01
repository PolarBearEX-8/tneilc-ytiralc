package dev.clarity.modules.utility;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.Reach;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class Clutch extends ModuleBase {
    public static Clutch INSTANCE;
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private static final double FACE_MARGIN = 0.05;
    private final Random rng = new Random();
    private boolean aiming = false;
    private float curYaw = 0.0F;
    private float curPitch = 0.0F;
    private int savedSlot = -1;
    private int delay = 0;
    private int reaction = 0;
    private boolean swapPending = false;
    private long swapBackAt = 0L;
    private float cachedDistToGround = 512.0F;
    private BlockPos lastCell = null;
    private Direction lastDir = null;

    public Clutch() {
        super("Clutch", "Utility");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
    }

    private void onFrame() {
        if (this.isEnabled() && this.aiming && this.rotate() && this.silent()) {
            if (Minecraft.getInstance().player != null) {
                AimAssist.setSilentRotation(this.curYaw, this.curPitch);
            }
        }
    }

    private double threshold() {
        return clamp((Double) this.getSetting("Fall Threshold", 6.0), 1.0, 30.0);
    }

    private boolean rotate() {
        return (Boolean) this.getSetting("Rotate", true);
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Rotations", true);
    }

    private double rotSpeed() {
        return clamp((Double) this.getSetting("Rotation Speed", 10.0), 1.0, 20.0);
    }

    private boolean swing() {
        return (Boolean) this.getSetting("Swing", true);
    }

    private int searchRadius() {
        return (int) Math.round(clamp((Double) this.getSetting("Search Radius", 3.0), 1.0, 4.0));
    }

    private int searchDepth() {
        return (int) Math.round(clamp((Double) this.getSetting("Search Depth", 3.0), 1.0, 5.0));
    }

    private int placeDelay() {
        return (int) Math.round(clamp((Double) this.getSetting("Place Delay", 0.0), 0.0, 10.0));
    }

    private int attempts() {
        return (int) Math.round(clamp((Double) this.getSetting("Attempts", 2.0), 1.0, 5.0));
    }

    private boolean swapBack() {
        return (Boolean) this.getSetting("Swap Back", true);
    }

    private int swapBackMs() {
        return (int) Math.round(clamp((Double) this.getSetting("Swap Back Delay", 0.0), 0.0, 500.0));
    }

    @Override
    public void onEnable() {
        this.fullReset();
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && this.savedSlot >= 0) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        AimAssist.clearSilentRotation();
        this.fullReset();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        ClientLevel clientLevel = minecraft.level;
        if (localPlayer != null && clientLevel != null && minecraft.gameMode != null) {
            this.handleSwapBack(minecraft);
            if (findBlockSlot(minecraft) < 0) {
                this.returnToCamera(minecraft, localPlayer);
            } else {
                Clutch.Placement placement = this.clutchTarget(minecraft, localPlayer, clientLevel);
                if (placement != null) {
                    this.lastCell = placement.cell;
                    this.lastDir = placement.hit.getDirection().getOpposite();
                    this.driveAim(minecraft, localPlayer, clientLevel, placement);
                } else {
                    this.lastCell = null;
                    this.lastDir = null;
                    this.returnToCamera(minecraft, localPlayer);
                }
            }
        }
    }

    private Clutch.Placement clutchTarget(
            Minecraft minecraft, LocalPlayer localPlayer, Level level) {
        if (localPlayer.onGround()
                || localPlayer.isInWater()
                || localPlayer.isInLava()
                || localPlayer.getAbilities().flying
                || localPlayer.isPassenger()
                || localPlayer.onClimbable()) {
            return null;
        } else if (!(localPlayer.getDeltaMovement().y < 0.0) && !(localPlayer.fallDistance > 0.0)) {
            return null;
        } else {
            this.cachedDistToGround = this.raycastDistToGround(minecraft);
            float f = (float) localPlayer.fallDistance + this.cachedDistToGround;
            if (f < this.threshold()) {
                return null;
            } else {
                return this.cachedDistToGround <= 2.5F
                        ? null
                        : this.searchClutchSpot(minecraft, localPlayer, level);
            }
        }
    }

    private void driveAim(
            Minecraft minecraft, LocalPlayer localPlayer, Level level, Clutch.Placement placement) {
        if (!this.rotate()) {
            if (this.delay > 0) {
                this.delay--;
            } else {
                if (this.place(minecraft, localPlayer, level, placement)) {
                    this.delay = this.nextDelay();
                }
            }
        } else {
            if (!this.aiming) {
                this.beginAiming(localPlayer);
            }

            float f = this.ticksToReach(localPlayer, placement.cell.getY() + 1.0);
            boolean bl = f <= 3.0F;
            boolean bl1 = f <= 1.0F;
            if (!bl) {
                if (this.reaction > 0) {
                    this.reaction--;
                    this.rampTo(minecraft, localPlayer, placement.yaw, placement.pitch, false);
                    return;
                }

                if (this.delay > 0) {
                    this.delay--;
                    this.rampTo(minecraft, localPlayer, placement.yaw, placement.pitch, false);
                    return;
                }
            }

            boolean bl2 =
                    this.rampTo(minecraft, localPlayer, placement.yaw, placement.pitch, false);
            if ((bl2 || bl1) && this.place(minecraft, localPlayer, level, placement)) {
                this.delay = this.nextDelay();
                this.reaction = 0;
            }
        }
    }

    private void returnToCamera(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.aiming) {
            if (this.rotate() && this.silent()) {
                boolean bl =
                        this.rampTo(
                                minecraft,
                                localPlayer,
                                localPlayer.getYRot(),
                                localPlayer.getXRot(),
                                false);
                if (bl) {
                    this.stopAiming();
                }
            } else {
                this.stopAiming();
            }
        }
    }

    private void beginAiming(LocalPlayer localPlayer) {
        this.aiming = true;
        this.reaction = 0;
        if (this.silent() && AimAssist.hasSilentRotation()) {
            this.curYaw = AimAssist.getSilentServerYaw();
            this.curPitch = AimAssist.getSilentServerPitch();
        } else {
            this.curYaw = localPlayer.getYRot();
            this.curPitch = localPlayer.getXRot();
        }
    }

    private boolean rampTo(
            Minecraft minecraft, LocalPlayer localPlayer, float f, float g, boolean bl) {
        float h = f;
        float i = g;
        float j = bl ? 360.0F : (float) this.rotSpeed() * 4.5F;
        float k = step(this.curYaw, h, j);
        float l = (float) clamp(step(this.curPitch, i, j), -90.0, 90.0);
        if (!bl) {
            float[] m = CustomRotations.shape(this, this.curYaw, this.curPitch, h, i, k, l);
            k = m[0];
            l = (float) clamp(m[1], -90.0, 90.0);
        }

        this.curYaw = k;
        this.curPitch = l;
        if (this.silent()) {
            AimAssist.setSilentRotation(this.curYaw, this.curPitch);
        } else {
            minecraft.player.setYRot(this.curYaw);
            minecraft.player.setXRot(this.curPitch);
        }

        return Math.abs(wrap(this.curYaw - f)) <= 8.0F && Math.abs(this.curPitch - g) <= 8.0F;
    }

    private boolean place(
            Minecraft minecraft, LocalPlayer localPlayer, Level level, Clutch.Placement placement) {
        int i = findBlockSlot(minecraft);
        if (i < 0) {
            return false;
        }

        int j = InventoryHelper.getSelected(localPlayer.getInventory());
        if (j != i) {
            if (this.savedSlot < 0) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(localPlayer.getInventory(), i);
        }

        boolean bl = this.doPlace(minecraft, localPlayer, placement.hit);
        if (bl && this.savedSlot >= 0 && this.swapBack()) {
            this.swapPending = true;
            this.swapBackAt = System.currentTimeMillis() + this.swapBackMs();
        }

        return bl;
    }

    private boolean doPlace(
            Minecraft minecraft, LocalPlayer localPlayer, BlockHitResult blockHitResult) {
        if (!PlaceArbiter.tryPlace()) {
            return false;
        }

        for (int i = 0; i < this.attempts(); i++) {
            setRightClickDelay(minecraft, 0);
            InteractionResult interactionResult =
                    minecraft.gameMode.useItemOn(
                            localPlayer, InteractionHand.MAIN_HAND, blockHitResult);
            if (interactionResult.consumesAction()) {
                setRightClickDelay(minecraft, 4);
                if (this.swing()) {
                    Swings.use(localPlayer, InteractionHand.MAIN_HAND);
                }

                return true;
            }
        }

        return false;
    }

    private void handleSwapBack(Minecraft minecraft) {
        if (this.swapPending && this.savedSlot >= 0 && minecraft.player != null) {
            if (System.currentTimeMillis() >= this.swapBackAt) {
                InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
                this.savedSlot = -1;
                this.swapPending = false;
            }
        }
    }

    private Clutch.Placement searchClutchSpot(
            Minecraft minecraft, LocalPlayer localPlayer, Level level) {
        BlockPos blockPos = localPlayer.blockPosition();
        if (this.lastCell != null
                && this.lastCell.getY() < blockPos.getY()
                && isAir(level, this.lastCell)) {
            Clutch.Placement placement =
                    this.findPlacement(minecraft, localPlayer, level, this.lastCell);
            if (placement != null) {
                return placement;
            }
        }

        int m = this.searchRadius();
        int i = this.searchDepth();
        Clutch.Placement placement1 = null;
        double d = Double.MAX_VALUE;

        for (int j = 1; j <= i; j++) {
            for (int k = -m; k <= m; k++) {
                for (int l = -m; l <= m; l++) {
                    BlockPos blockPos1 = blockPos.offset(k, -j, l);
                    if (isAir(level, blockPos1)) {
                        Clutch.Placement placement2 =
                                this.findPlacement(minecraft, localPlayer, level, blockPos1);
                        if (placement2 != null) {
                            double e = (k * k + l * l) * 10.0 + j;
                            if (e < d) {
                                d = e;
                                placement1 = placement2;
                            }
                        }
                    }
                }
            }

            if (placement1 != null && d < 1.0) {
                break;
            }
        }

        return placement1;
    }

    private Clutch.Placement findPlacement(
            Minecraft minecraft, LocalPlayer localPlayer, Level level, BlockPos blockPos) {
        double d = Reach.vanillaBlockReach(localPlayer) * Reach.vanillaBlockReach(localPlayer);
        Vec3 vec3 = localPlayer.getEyePosition();
        Direction[] directions = Direction.values();
        if (this.lastDir != null) {
            Direction[] directions1 = new Direction[directions.length];
            directions1[0] = this.lastDir;
            int i = 1;

            for (Direction direction : directions) {
                if (direction != this.lastDir) {
                    directions1[i++] = direction;
                }
            }

            directions = directions1;
        }

        for (Direction direction1 : directions) {
            BlockPos blockPos1 = blockPos.relative(direction1);
            if (isSupport(level, blockPos1)) {
                Direction direction2 = direction1.getOpposite();
                if (level.getBlockState(blockPos1).isFaceSturdy(level, blockPos1, direction2)) {
                    Vec3 vec31 =
                            Vec3.atCenterOf(blockPos1)
                                    .add(
                                            direction2.getStepX() * 0.5,
                                            direction2.getStepY() * 0.5,
                                            direction2.getStepZ() * 0.5);
                    Clutch.Placement placement =
                            this.visiblePoint(
                                    level,
                                    localPlayer,
                                    vec3,
                                    d,
                                    blockPos,
                                    blockPos1,
                                    direction2,
                                    vec31);
                    if (placement != null) {
                        return placement;
                    }
                }
            }
        }

        return null;
    }

    private Clutch.Placement visiblePoint(
            Level level,
            LocalPlayer localPlayer,
            Vec3 vec3,
            double d,
            BlockPos blockPos,
            BlockPos blockPos1,
            Direction direction,
            Vec3 vec31) {
        Vec3 vec32 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        if (vec3.subtract(vec31).dot(vec32) < 0.05) {
            return null;
        }

        ArrayList<Vec3> arrayList = new ArrayList<>();
        arrayList.add(vec31);
        double[] e = new double[] {-0.3, 0.0, 0.3};

        for (double f : e) {
            for (double h : e) {
                if (f != 0.0 || h != 0.0) {
                    arrayList.add(offsetOnFace(vec31, direction, f, h));
                }
            }
        }

        for (Vec3 vec33 : (Iterable<Vec3>) arrayList) {
            if (!(vec3.distanceToSqr(vec33) > d)) {
                Vec3 vec34 = vec33.add(vec33.subtract(vec3).normalize().scale(0.05));
                BlockHitResult blockHitResult =
                        level.clip(
                                new ClipContext(
                                        vec3, vec34, Block.OUTLINE, Fluid.NONE, localPlayer));
                if (blockHitResult.getType() == Type.BLOCK
                        && blockHitResult.getBlockPos().equals(blockPos1)
                        && blockHitResult.getDirection() == direction) {
                    float[] g = lookAngles(vec3, vec33);
                    return new Clutch.Placement(
                            blockPos,
                            new BlockHitResult(vec33, direction, blockPos1, false),
                            g[0],
                            g[1]);
                }
            }
        }

        return null;
    }

    private float raycastDistToGround(Minecraft minecraft) {
        Vec3 vec3 = minecraft.player.position();
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(
                                vec3,
                                vec3.add(0.0, -512.0, 0.0),
                                Block.COLLIDER,
                                Fluid.NONE,
                                minecraft.player));
        return blockHitResult.getType() == Type.MISS
                ? 512.0F
                : (float) (vec3.y - blockHitResult.getLocation().y);
    }

    private float ticksToReach(LocalPlayer localPlayer, double d) {
        double e = localPlayer.getY() - d;
        if (e <= 0.0) {
            return 0.0F;
        }

        double f = localPlayer.getDeltaMovement().y;
        double g = 0.0;

        for (int i = 1; i <= 200; i++) {
            f = (f - 0.08) * 0.98;
            g += f;
            if (-g >= e) {
                return i;
            }
        }

        return 200.0F;
    }

    private static Vec3 offsetOnFace(Vec3 vec3, Direction direction, double d, double e) {
        return switch (direction.getAxis()) {
            case X -> vec3.add(0.0, d, e);
            case Y -> vec3.add(d, 0.0, e);
            case Z -> vec3.add(d, e, 0.0);
            default -> throw new MatchException(null, null);
        };
    }

    private static boolean isSupport(Level level, BlockPos blockPos) {
        BlockState blockState = level.getBlockState(blockPos);
        return blockState.isSolid()
                && !blockState.canBeReplaced()
                && blockState.getFluidState().isEmpty();
    }

    private static boolean isAir(Level level, BlockPos blockPos) {
        BlockState blockState = level.getBlockState(blockPos);
        return blockState.canBeReplaced() && blockState.getFluidState().isEmpty();
    }

    private static boolean isPlaceableBlock(ItemStack itemStack) {
        if (!itemStack.isEmpty() && itemStack.getItem() instanceof BlockItem blockItem) {
            net.minecraft.world.level.block.Block block = blockItem.getBlock();
            return block instanceof EntityBlock
                    ? false
                    : block.defaultBlockState()
                            .isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } else {
            return false;
        }
    }

    private static int findBlockSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 9; i++) {
            if (isPlaceableBlock(inventory.getItem(i))) {
                return i;
            }
        }

        return -1;
    }

    private static float[] lookAngles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (-Math.atan2(vec32.y, d) * 180.0 / Math.PI)
        };
    }

    private int nextDelay() {
        return this.placeDelay();
    }

    private static float step(float f, float g, float h) {
        float i = wrap(g - f);
        return Math.abs(i) <= h ? g : f + Math.signum(i) * h;
    }

    private static float wrap(float f) {
        f %= 360.0F;
        if (f >= 180.0F) {
            f -= 360.0F;
        }

        if (f < -180.0F) {
            f += 360.0F;
        }

        return f;
    }

    private static double clamp(double d, double e, double f) {
        return d < e ? e : (d > f ? f : d);
    }

    private static void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    private void stopAiming() {
        this.aiming = false;
        this.reaction = 0;
        this.delay = 0;
        AimAssist.clearSilentRotation();
    }

    private void fullReset() {
        this.stopAiming();
        this.lastCell = null;
        this.lastDir = null;
        this.savedSlot = -1;
        this.swapPending = false;
        this.swapBackAt = 0L;
        this.cachedDistToGround = 512.0F;
    }

    static {
        Field field = null;

        try {
            field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
        } catch (NoSuchFieldException noSuchFieldException) {
        }

        RIGHT_CLICK_DELAY_FIELD = field;
    }

    private record Placement(BlockPos cell, BlockHitResult hit, float yaw, float pitch) {}
}
