package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VClip extends ModuleBase {
    private boolean armed = false;

    public VClip() {
        super("VClip", "Movement");
    }

    private String mode() {
        return (String) this.getSetting("Mode", "Distance");
    }

    private String direction() {
        return (String) this.getSetting("Direction", "Up");
    }

    private double distance() {
        return ((Float) this.getSetting("Distance", 3.0F)).floatValue();
    }

    private int max() {
        return Math.max(1, (Integer) this.getSetting("Max", 10));
    }

    @Override
    public void onEnable() {
        this.armed = true;
    }

    @Override
    public void onTick() {
        if (!this.armed) {
            this.setEnabled(false);
        } else {
            this.armed = false;

            try {
                this.perform();
            } catch (Throwable throwable) {
            }

            this.setEnabled(false);
        }
    }

    private void perform() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            Entity object =
                    minecraft.player.getVehicle() != null
                            ? minecraft.player.getVehicle()
                            : minecraft.player;
            String string = this.mode();
            Vec3 vec3;
            if (string.toLowerCase().startsWith("smart")) {
                Direction direction =
                        "Smart Down".equalsIgnoreCase(string) ? Direction.DOWN : Direction.UP;
                vec3 = this.smartTarget((Entity) object, direction, this.max());
                if (vec3 == null) {
                    return;
                }
            } else {
                Vec3 vec31 =
                        this.directionVector(minecraft.player.getYRot()).scale(this.distance());
                vec3 = object.position().add(vec31);
            }

            object.setPos(vec3.x, vec3.y, vec3.z);
            object.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }

    private Vec3 directionVector(float f) {
        double d = Math.toRadians(f);
        Vec3 vec3 = new Vec3(-Math.sin(d), 0.0, Math.cos(d));
        Vec3 vec31 = new Vec3(Math.cos(d), 0.0, Math.sin(d));

        return switch (this.direction()) {
            case "Down" ->
                    new Vec3(0.0, -1.0, 0.0);
            case "Forward" -> vec3;
            case "Back" ->
                    vec3.scale(-1.0);
            case "Left" ->
                    vec31.scale(-1.0);
            case "Right" ->
                    vec31;
            default -> new Vec3(0.0, 1.0, 0.0);
        };
    }

    private Vec3 smartTarget(Entity entity, Direction direction, int i) {
        Level level = entity.level();
        Vec3 vec3 = entity.position();
        AABB aABB = entity.getBoundingBox();
        boolean bl = direction.getAxis().isVertical();
        BlockPos blockPos = entity.blockPosition();
        if (direction == Direction.DOWN) {
            blockPos = blockPos.below();
        }

        for (int j = 0; j < i; j++) {
            blockPos = blockPos.relative(direction);
            BlockPos blockPos1 = bl ? blockPos : blockPos.below();
            VoxelShape voxelShape = collisionShape(level, blockPos1);
            if (this.canTpOn(level, blockPos1, voxelShape, aABB)) {
                double d = voxelShape.isEmpty() ? 0.0 : voxelShape.max(Axis.Y);
                double e = blockPos1.getY() + d;
                if (bl) {
                    double f = e - vec3.y;
                    if (Math.abs(f) > i) {
                        return null;
                    }

                    return new Vec3(vec3.x, vec3.y + f, vec3.z);
                }

                return new Vec3(blockPos.getX() + 0.5, e, blockPos.getZ() + 0.5);
            }
        }

        return null;
    }

    private boolean canTpOn(Level level, BlockPos blockPos, VoxelShape voxelShape, AABB aABB) {
        if (this.notEnoughSpaceAbove(level, blockPos, aABB, voxelShape)) {
            return false;
        }

        BlockState blockState = level.getBlockState(blockPos);
        if (blockState.isFaceSturdy(level, blockPos, Direction.UP, SupportType.CENTER)) {
            return true;
        }

        if (voxelShape.isEmpty()) {
            return false;
        }

        VoxelShape voxelShape1 = voxelShape.move(blockPos.getX(), blockPos.getY(), blockPos.getZ());
        double d = voxelShape1.min(Axis.Y) - aABB.minY;
        return Shapes.joinIsNotEmpty(
                voxelShape1, Shapes.create(aABB.move(0.0, d, 0.0)), BooleanOp.AND);
    }

    private boolean notEnoughSpaceAbove(
            Level level, BlockPos blockPos, AABB aABB, VoxelShape voxelShape) {
        double d = voxelShape.isEmpty() ? 0.0 : voxelShape.max(Axis.Y);
        double e = aABB.maxY - aABB.minY - (1.0 - d);
        double f = 0.0;
        BlockPos blockPos1 = blockPos;

        while (f < e) {
            blockPos1 = blockPos1.above();
            VoxelShape voxelShape1 = collisionShape(level, blockPos1);
            if (!voxelShape1.isEmpty()) {
                double g = voxelShape1.min(Axis.Y);
                if (g < e - f) {
                    return true;
                }
            }

            f++;
        }

        return false;
    }

    private static VoxelShape collisionShape(Level level, BlockPos blockPos) {
        try {
            return level.getBlockState(blockPos).getCollisionShape(level, blockPos);
        } catch (Throwable throwable) {
            return Shapes.empty();
        }
    }
}
