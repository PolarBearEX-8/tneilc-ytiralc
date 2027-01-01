package dev.clarity.modules.utility;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class NoWeb extends ModuleBase {
    public static NoWeb INSTANCE;
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private int savedSlot = -1;
    private boolean placed = false;
    private int timer = 0;
    private BlockPos waterPos = null;

    public NoWeb() {
        super("No Web", "Utility");
        INSTANCE = this;
    }

    public static boolean isGrim() {
        return INSTANCE != null && INSTANCE.isEnabled() && "Grim".equals(INSTANCE.mode());
    }

    public static boolean inside(LocalPlayer localPlayer, Vec3 vec3) {
        AABB aABB =
                localPlayer
                        .getDimensions(localPlayer.getPose())
                        .makeBoundingBox(vec3)
                        .deflate(1.0E-5);

        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        BlockPos.containing(aABB.minX, aABB.minY, aABB.minZ),
                        BlockPos.containing(aABB.maxX, aABB.maxY, aABB.maxZ))) {
            if (localPlayer.level().getBlockState(blockPos).is(Blocks.COBWEB)) {
                return true;
            }
        }

        return false;
    }

    private String mode() {
        return (String) this.getSetting("Mode", "Water");
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Rotations", true);
    }

    private int pickUpDelay() {
        return Math.max(1, (Integer) this.getSetting("Pick Up Delay", 10));
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.savedSlot =
                minecraft.player == null
                        ? -1
                        : InventoryHelper.getSelected(minecraft.player.getInventory());
        this.placed = false;
        this.timer = 0;
        this.waterPos = null;
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && this.savedSlot != -1) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        if (this.silent()) {
            AimAssist.clearSilentRotation();
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && !isGrim()) {
            BlockPos blockPos = minecraft.player.blockPosition();
            boolean bl =
                    minecraft.level.getBlockState(blockPos).is(Blocks.COBWEB)
                            || minecraft.level.getBlockState(blockPos.above()).is(Blocks.COBWEB);
            if (!bl) {
                this.placed = false;
                this.timer = 0;
            } else if ("Teleport".equalsIgnoreCase(this.mode())) {
                try {
                    minecraft.player.setPos(
                            minecraft.player.getX(),
                            minecraft.player.getY() + 1.2,
                            minecraft.player.getZ());
                } catch (Throwable throwable) {
                }
            } else {
                if (!this.placed) {
                    int i = findSlot(minecraft, Items.WATER_BUCKET);
                    if (i < 0) {
                        return;
                    }

                    if (this.savedSlot == -1) {
                        this.savedSlot =
                                InventoryHelper.getSelected(minecraft.player.getInventory());
                    }

                    InventoryHelper.setSelected(minecraft.player.getInventory(), i);
                    BlockHitResult blockHitResult = findSupportHit(minecraft, blockPos);
                    if (blockHitResult == null) {
                        return;
                    }

                    if (this.silent()) {
                        float[] f =
                                lookAngles(
                                        minecraft.player.getEyePosition(),
                                        blockHitResult.getLocation());
                        AimAssist.setSilentRotation(f[0], f[1]);
                    }

                    setRightClickDelay(minecraft, 0);
                    if (!PlaceArbiter.tryPlace()) {
                        return;
                    }

                    InteractionResult interactionResult =
                            minecraft.gameMode.useItemOn(
                                    minecraft.player, InteractionHand.MAIN_HAND, blockHitResult);
                    if (interactionResult.consumesAction()) {
                        Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
                        this.placed = true;
                        this.timer = 0;
                        this.waterPos = blockPos;
                    }
                } else {
                    this.timer++;
                    if (this.timer >= this.pickUpDelay()) {
                        int j = findSlot(minecraft, Items.BUCKET);
                        if (j >= 0 && this.waterPos != null) {
                            InventoryHelper.setSelected(minecraft.player.getInventory(), j);
                            BlockHitResult blockHitResult1 =
                                    findSupportHit(minecraft, this.waterPos);
                            if (blockHitResult1 != null) {
                                setRightClickDelay(minecraft, 0);
                                if (!PlaceArbiter.tryPlace()) {
                                    return;
                                }

                                InteractionResult interactionResult1 =
                                        minecraft.gameMode.useItemOn(
                                                minecraft.player,
                                                InteractionHand.MAIN_HAND,
                                                blockHitResult1);
                                if (interactionResult1.consumesAction()) {
                                    Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
                                }
                            }
                        }

                        this.placed = false;
                        this.timer = 0;
                        this.waterPos = null;
                    }
                }
            }
        }
    }

    private static int findSlot(Minecraft minecraft, Item item) {
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && itemStack.is(item)) {
                return i;
            }
        }

        return -1;
    }

    private static BlockHitResult findSupportHit(Minecraft minecraft, BlockPos blockPos) {
        double d =
                minecraft.player.blockInteractionRange() * minecraft.player.blockInteractionRange();
        Vec3 vec3 = minecraft.player.getEyePosition();

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            if (minecraft.level.getBlockState(blockPos1).isSolid()) {
                Direction direction1 = direction.getOpposite();
                Vec3 vec31 =
                        new Vec3(
                                direction1.getStepX(),
                                direction1.getStepY(),
                                direction1.getStepZ());
                Vec3 vec32 = Vec3.atCenterOf(blockPos1).add(vec31.scale(0.5));
                if (!(vec3.distanceToSqr(vec32) > d)) {
                    return new BlockHitResult(vec32, direction1, blockPos1, false);
                }
            }
        }

        return null;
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
}
