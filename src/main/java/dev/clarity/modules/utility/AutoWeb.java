package dev.clarity.modules.utility;

import net.minecraft.world.entity.Entity;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.KillAura;
import dev.clarity.modules.combat.Reach;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoWeb extends ModuleBase {
    public static AutoWeb INSTANCE;
    private static final double FACE_MARGIN = 0.05;
    private static final int STALL_TICKS = 6;
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private int ticks = 0;
    private int nextActionTick = 0;
    private int savedSlot = -1;
    private int lastSetSlot = -1;
    private int swapBackAtTick = -1;
    private AutoWeb.Job job = null;
    private int placeAtTick = 0;
    private int jobStartedTick = 0;
    private boolean rotating = false;
    private float rotYaw;
    private float rotPitch;

    public AutoWeb() {
        super("Auto Web", "Utility");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.restoreSlotNow(Minecraft.getInstance());
        this.stopRotating();
        this.reset();
    }

    private void reset() {
        this.nextActionTick = 0;
        this.swapBackAtTick = -1;
        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.job = null;
        this.rotating = false;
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
            if (minecraft.gui.screen() != null) {
                this.stopRotating();
                this.job = null;
            } else {
                if (this.savedSlot != -1
                        && this.lastSetSlot != -1
                        && InventoryHelper.getSelected(minecraft.player.getInventory())
                                != this.lastSetSlot) {
                    this.savedSlot = -1;
                    this.swapBackAtTick = -1;
                }

                int i = findCobwebSlot(minecraft);
                LivingEntity livingEntity = i < 0 ? null : this.findTarget(minecraft);
                List<AutoWeb.Job> list =
                        livingEntity == null ? List.of() : this.buildJobs(minecraft, livingEntity);
                if (list.isEmpty()) {
                    this.job = null;
                    this.stopRotating();
                    this.scheduleSwapBack();
                    this.tickSwapBack(minecraft);
                } else {
                    this.swapBackAtTick = -1;
                    if (this.ticks >= this.nextActionTick) {
                        if (this.job != null) {
                            AutoWeb.Job jobx = null;

                            for (AutoWeb.Job job1 : (Iterable<AutoWeb.Job>) list) {
                                if (job1.pos().equals(this.job.pos())) {
                                    jobx = job1;
                                    break;
                                }
                            }

                            this.job =
                                    jobx != null && this.ticks - this.jobStartedTick <= 6
                                            ? jobx
                                            : null;
                        }

                        if (this.job == null) {
                            this.job = (AutoWeb.Job) list.get(0);
                            this.jobStartedTick = this.ticks;
                            this.placeAtTick = this.ticks + (this.silent() ? 1 : 0);
                        }

                        if (!this.selectSlot(minecraft, i)) {
                            this.job = null;
                        } else if (!this.silent()) {
                            this.stopRotating();
                            this.place(minecraft, this.job.hit());
                        } else {
                            boolean bl = this.rotating;
                            float f = this.rotYaw;
                            float g = this.rotPitch;
                            this.rotateTo(this.job.yaw(), this.job.pitch());
                            if (bl && this.ticks >= this.placeAtTick) {
                                BlockHitResult blockHitResult = rayFromRotation(minecraft, f, g);
                                if (blockHitResult != null
                                        && blockHitResult
                                                .getBlockPos()
                                                .equals(this.job.hit().getBlockPos())
                                        && blockHitResult.getDirection()
                                                == this.job.hit().getDirection()) {
                                    this.place(
                                            minecraft,
                                            new BlockHitResult(
                                                    blockHitResult.getLocation(),
                                                    blockHitResult.getDirection(),
                                                    blockHitResult.getBlockPos(),
                                                    false));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void place(Minecraft minecraft, BlockHitResult blockHitResult) {
        if (PlaceArbiter.tryPlace()) {
            setRightClickDelay(minecraft, 0);
            InteractionResult interactionResult =
                    minecraft.gameMode.useItemOn(
                            minecraft.player, InteractionHand.MAIN_HAND, blockHitResult);
            if (interactionResult.consumesAction()) {
                Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
            }

            setRightClickDelay(minecraft, 4);
            this.job = null;
            this.nextActionTick = this.ticks + Math.max(1, (Integer) this.getSetting("Place Delay", 0));
        }
    }

    private List<AutoWeb.Job> buildJobs(Minecraft minecraft, LivingEntity livingEntity) {
        if ((Boolean) this.getSetting("Only Falling", false)
                && livingEntity.getDeltaMovement().y > -0.1
                && livingEntity.getY() - livingEntity.yo > -0.05) {
            return List.of();
        }

        ArrayList<BlockPos> arrayList = new ArrayList<>();
        AABB aABB = livingEntity.getBoundingBox();
        BlockPos blockPos =
                BlockPos.containing(
                        (aABB.minX + aABB.maxX) * 0.5,
                        aABB.minY + 0.01,
                        (aABB.minZ + aABB.maxZ) * 0.5);
        arrayList.add(blockPos);
        if ((Boolean) this.getSetting("Head", false)) {
            arrayList.add(blockPos.above());
        }

        ArrayList<AutoWeb.Job> arrayList1 = new ArrayList<>();

        for (BlockPos blockPos1 : (Iterable<BlockPos>) arrayList) {
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (!blockState.is(Blocks.COBWEB)
                    && blockState.canBeReplaced()
                    && blockState.getFluidState().isEmpty()
                    && !new AABB(blockPos1).intersects(minecraft.player.getBoundingBox())) {
                AutoWeb.Job jobx = this.findPlacement(minecraft, blockPos1);
                if (jobx != null) {
                    arrayList1.add(jobx);
                }
            }
        }

        return arrayList1;
    }

    private AutoWeb.Job findPlacement(Minecraft minecraft, BlockPos blockPos) {
        double d = Reach.vanillaBlockReach(minecraft.player);
        double e = d * d;
        Vec3 vec3 = minecraft.player.getEyePosition();
        AutoWeb.Job jobx = null;
        double f = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isSolid()
                    && !blockState.canBeReplaced()
                    && !blockState.hasBlockEntity()
                    && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos1)) {
                Direction direction1 = direction.getOpposite();
                Vec3 vec31 =
                        new Vec3(
                                direction1.getStepX(),
                                direction1.getStepY(),
                                direction1.getStepZ());
                Vec3 vec32 = Vec3.atCenterOf(blockPos1).add(vec31.scale(0.5));
                if (!(vec3.subtract(vec32).dot(vec31) < 0.05)) {
                    for (Vec3 vec33 : facePoints(vec32, direction1)) {
                        double g = vec3.distanceToSqr(vec33);
                        if (!(g > e)) {
                            Vec3 vec34 = vec33.add(vec33.subtract(vec3).normalize().scale(0.05));
                            BlockHitResult blockHitResult =
                                    minecraft.level.clip(
                                            new ClipContext(
                                                    vec3,
                                                    vec34,
                                                    Block.OUTLINE,
                                                    Fluid.NONE,
                                                    minecraft.player));
                            if (blockHitResult.getType() == Type.BLOCK
                                    && blockHitResult.getBlockPos().equals(blockPos1)
                                    && blockHitResult.getDirection() == direction1) {
                                float[] h = lookAngles(vec3, vec33);
                                double i = g + this.angleCost(minecraft, h) * 0.01;
                                if (i < f) {
                                    f = i;
                                    jobx =
                                            new AutoWeb.Job(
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
        }

        return jobx;
    }

    private static List<Vec3> facePoints(Vec3 vec3, Direction direction) {
        ArrayList<Vec3> arrayList = new ArrayList<>(9);
        arrayList.add(vec3);
        double[] d = new double[] {-0.35, 0.0, 0.35};

        for (double e : d) {
            for (double f : d) {
                if (e != 0.0 || f != 0.0) {
                    arrayList.add(
                            switch (direction.getAxis()) {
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

    private float angleCost(Minecraft minecraft, float[] f) {
        float g = this.rotating ? this.rotYaw : minecraft.player.getYRot();
        float h = this.rotating ? this.rotPitch : minecraft.player.getXRot();
        float i = ((f[0] - g) % 360.0F + 540.0F) % 360.0F - 180.0F;
        return Math.abs(i) + Math.abs(f[1] - h);
    }

    private LivingEntity findTarget(Minecraft minecraft) {
        double d = (Double) this.getSetting("Range", 5.0);
        double e = d * d;
        LivingEntity livingEntity = KillAura.isActive() ? KillAura.getTarget() : null;
        if (valid(minecraft, livingEntity, e)) {
            return livingEntity;
        }

        LivingEntity livingEntity1 = AimAssist.getCurrentTarget();
        if (valid(minecraft, livingEntity1, e)) {
            return livingEntity1;
        }

        ArrayList<Entity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft, d, livingEntity2 -> valid(minecraft, livingEntity2, e), arrayList);
        return arrayList.isEmpty() ? null : Targets.getTarget(arrayList, minecraft.player);
    }

    private static boolean valid(Minecraft minecraft, LivingEntity livingEntity, double d) {
        if (livingEntity == null || !livingEntity.isAlive() || livingEntity.isRemoved()) {
            return false;
        } else {
            return !Targets.isTargetAllowed(livingEntity, minecraft.player)
                    ? false
                    : minecraft.player.distanceToSqr(livingEntity) <= d;
        }
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Aim", true);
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

    private void stopRotating() {
        if (this.rotating) {
            AimAssist.clearSilentRotation();
        }

        this.rotating = false;
    }

    private static int findCobwebSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (inventory.getItem(i).is(Items.COBWEB)) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            ItemStack itemStack = inventory.getItem(j);
            if (!itemStack.isEmpty() && itemStack.is(Items.COBWEB)) {
                return j;
            }
        }

        return -1;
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
                int i = (Integer) this.getSetting("Swap Back Delay_lo", 50);
                int j = (Integer) this.getSetting("Swap Back Delay_hi", 150);
                int k = i >= j ? i : i + (int) (Math.random() * (j - i + 1));
                this.swapBackAtTick = this.ticks + Math.max(1, (k + 49) / 50);
            }
        }
    }

    private void tickSwapBack(Minecraft minecraft) {
        if (this.swapBackAtTick != -1 && this.ticks >= this.swapBackAtTick) {
            this.restoreSlotNow(minecraft);
            this.swapBackAtTick = -1;
        }
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.lastSetSlot = -1;
    }

    private static BlockHitResult rayFromRotation(Minecraft minecraft, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 =
                vec3.add(
                        AimAssist.getRotationVector(g, f)
                                .scale(Reach.vanillaBlockReach(minecraft.player)));
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.OUTLINE, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private static float[] lookAngles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(vec32.x * -1.0, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -1.0 * 180.0 / Math.PI)
        };
    }

    private static void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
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

    private record Job(BlockPos pos, BlockHitResult hit, float yaw, float pitch) {}
}
