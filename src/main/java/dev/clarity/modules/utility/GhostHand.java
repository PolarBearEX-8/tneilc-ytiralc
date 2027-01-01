package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhostHand extends ModuleBase {
    private static GhostHand instance;
    private static final double STEP = 0.1;

    public GhostHand() {
        super("Ghost Hand", "Utility");
        instance = this;
    }

    public static GhostHand getInstance() {
        return instance;
    }

    public void onPick(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null) {
            if (minecraft.gui.screen() == null) {
                if (!this.isVanillaHitContainer(minecraft)) {
                    double d = minecraft.player.blockInteractionRange();
                    Vec3 vec3 = minecraft.player.getEyePosition();
                    Vec3 vec31 = minecraft.player.getLookAngle();
                    Vec3 vec32 = vec3.add(vec31.scale(d));
                    BlockHitResult blockHitResult =
                            this.findContainerThroughWalls(minecraft, vec3, vec32);
                    if (blockHitResult != null) {
                        minecraft.hitResult = blockHitResult;
                    }
                }
            }
        }
    }

    private BlockHitResult findContainerThroughWalls(Minecraft minecraft, Vec3 vec3, Vec3 vec31) {
        double d = vec31.x - vec3.x;
        double e = vec31.y - vec3.y;
        double f = vec31.z - vec3.z;
        double g = Math.sqrt(d * d + e * e + f * f);
        if (g < 0.001) {
            return null;
        }

        int i = (int) Math.ceil(g / 0.1);
        BlockPos blockPos = null;

        for (int j = 1; j <= i; j++) {
            double h = (double) j / i;
            BlockPos blockPos1 =
                    BlockPos.containing(vec3.x + d * h, vec3.y + e * h, vec3.z + f * h);
            if (!blockPos1.equals(blockPos)) {
                blockPos = blockPos1;
                BlockState blockState = minecraft.level.getBlockState(blockPos1);
                if (!blockState.isAir()) {
                    BlockEntity blockEntity = minecraft.level.getBlockEntity(blockPos1);
                    if (blockEntity instanceof MenuProvider) {
                        Vec3 vec32 =
                                this.computeHitPoint(minecraft, blockPos1, blockState, vec3, vec31);
                        Direction direction = this.computeFace(vec32, blockPos1);
                        return new BlockHitResult(vec32, direction, blockPos1, false);
                    }
                }
            }
        }

        return null;
    }

    private boolean isVanillaHitContainer(Minecraft minecraft) {
        if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
            if (blockHitResult.getType() == Type.MISS) {
                return false;
            }

            BlockEntity blockEntity = minecraft.level.getBlockEntity(blockHitResult.getBlockPos());
            return blockEntity instanceof MenuProvider;
        } else {
            return false;
        }
    }

    private Vec3 computeHitPoint(
            Minecraft minecraft, BlockPos blockPos, BlockState blockState, Vec3 vec3, Vec3 vec31) {
        VoxelShape voxelShape = blockState.getShape(minecraft.level, blockPos);
        if (!voxelShape.isEmpty()) {
            AABB aABB = voxelShape.bounds().move(blockPos);
            Optional<Vec3> optional = aABB.clip(vec3, vec31);
            if (optional.isPresent()) {
                return (Vec3) optional.get();
            }
        }

        return new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
    }

    private Direction computeFace(Vec3 vec3, BlockPos blockPos) {
        double d = vec3.x - (blockPos.getX() + 0.5);
        double e = vec3.y - (blockPos.getY() + 0.5);
        double f = vec3.z - (blockPos.getZ() + 0.5);
        double g = Math.abs(d);
        double h = Math.abs(e);
        double i = Math.abs(f);
        if (g >= h && g >= i) {
            return d > 0.0 ? Direction.EAST : Direction.WEST;
        } else if (h >= g && h >= i) {
            return e > 0.0 ? Direction.UP : Direction.DOWN;
        } else {
            return f > 0.0 ? Direction.SOUTH : Direction.NORTH;
        }
    }
}
