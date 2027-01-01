package dev.clarity.fakebase;

import java.nio.charset.StandardCharsets;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;

final class ElySpam {
    private static final int SIZE = 13;
    private static final int HIGH = 8;
    private static final int MID = 6;

    private ElySpam() {}

    static Schematic build() {
        Schematic schematic = new Schematic();
        schematic.w = schematic.l = 13;
        schematic.h = 8;
        schematic.cells = new BlockState[1352];

        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 13; j++) {
                for (int k = 0; k < 13; k++) {
                    schematic.cells[schematic.at(k, i, j)] = shell(k - 6, i, j - 6);
                }
            }
        }

        for (Direction direction : Plane.HORIZONTAL) {
            wall(schematic, direction);
        }

        schematic.stock = "elytra spam";
        schematic.standX = schematic.standZ = 6;
        schematic.standY = 1;
        schematic.face = 0;
        schematic.findOutside();
        return schematic;
    }

    private static BlockState of(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState shell(int i, int j, int k) {
        int l = Math.abs(i);
        int m = Math.abs(k);
        int n = Math.max(l, m);
        int o = Math.min(l, m);
        int p = l + m;
        if (j == 0) {
            if (n == 6) {
                return of(o == 6 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE);
            }

            if (p == 0) {
                return of(Blocks.PEARLESCENT_FROGLIGHT);
            }

            if (l == 3 && m == 3) {
                return of(Blocks.PEARLESCENT_FROGLIGHT);
            }

            if (p != 1 && (p != 4 || o != 0)) {
                if (p <= 2) {
                    return of(Blocks.CRYING_OBSIDIAN);
                } else {
                    return p == 3
                            ? of(Blocks.PURPUR_BLOCK)
                            : of(
                                    n == 4 && o < 4
                                            ? Blocks.POLISHED_DEEPSLATE
                                            : Blocks.DEEPSLATE_TILES);
                }
            } else {
                return of(Blocks.AMETHYST_BLOCK);
            }
        } else {
            if (j == 7) {
                return n == 6
                        ? null
                        : of(n <= 2 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.DEEPSLATE_TILES);
            }

            if (j == 6) {
                if (n == 6) {
                    return of(o == 6 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE);
                } else if (n <= 2) {
                    return of(
                            (Block)
                                    BuiltInRegistries.BLOCK.getValue(
                                            Identifier.withDefaultNamespace(
                                                    o == n ? "magenta_stained_glass" : "purple_stained_glass")));
                } else {
                    return n == 3
                            ? of(o == 3 ? Blocks.CRYING_OBSIDIAN : Blocks.PURPUR_BLOCK)
                            : of(Blocks.DEEPSLATE_TILES);
                }
            } else if (n == 6) {
                return of(
                        o == 6
                                ? Blocks.PURPUR_PILLAR
                                : (o == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.DEEPSLATE_TILES));
            } else if (o == 5 && n == 5) {
                return of(Blocks.PURPUR_PILLAR);
            } else if (j == 5 && o == 4 && n == 4) {
                return (BlockState)
                        of(Blocks.END_ROD).setValue(BlockStateProperties.FACING, Direction.DOWN);
            } else {
                return j == 1 && l == 3 && m == 3
                        ? of(
                                (Block)
                                        BuiltInRegistries.BLOCK.getValue(
                                                Identifier.withDefaultNamespace("purple_carpet")))
                        : of(Blocks.AIR);
            }
        }
    }

    private static void wall(Schematic schematic, Direction direction) {
        Direction direction1 = direction.getOpposite();
        Direction direction2 = direction1.getCounterClockWise();

        for (int i = 1; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                if (j != 0) {
                    boolean bl = j == -4 || j == -2 || j == 1 || j == 3;
                    set(
                            schematic,
                            direction,
                            direction2,
                            j,
                            i,
                            (BlockState)
                                    ((BlockState)
                                                    of(Blocks.CHEST)
                                                            .setValue(
                                                                    BlockStateProperties
                                                                            .HORIZONTAL_FACING,
                                                                    direction1))
                                            .setValue(
                                                    BlockStateProperties.CHEST_TYPE,
                                                    bl ? ChestType.RIGHT : ChestType.LEFT));
                }
            }
        }

        for (int k = -4; k <= 4; k++) {
            if (k != 0) {
                set(
                        schematic,
                        direction,
                        direction2,
                        k,
                        5,
                        (BlockState)
                                ((BlockState)
                                                of(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)
                                                        .setValue(
                                                                BlockStateProperties
                                                                        .HORIZONTAL_FACING,
                                                                direction))
                                        .setValue(BlockStateProperties.HALF, Half.TOP));
            }
        }

        set(schematic, direction, direction2, 0, 1, of(Blocks.PURPUR_PILLAR));
        set(
                schematic,
                direction,
                direction2,
                0,
                2,
                (BlockState) of(Blocks.BARREL).setValue(BlockStateProperties.FACING, direction1));
        set(schematic, direction, direction2, 0, 3, of(Blocks.PEARLESCENT_FROGLIGHT));
        set(schematic, direction, direction2, 0, 4, of(Blocks.PURPUR_PILLAR));
        set(schematic, direction, direction2, 0, 5, of(Blocks.PURPUR_PILLAR));
        frame(schematic, direction, direction1);
    }

    private static void frame(Schematic schematic, Direction direction, Direction direction1) {
        int i = 6 + direction.getStepX() * 4;
        int j = 6 + direction.getStepZ() * 4;
        CompoundTag compoundTag = new CompoundTag();
        CompoundTag compoundTag1 = new CompoundTag();
        compoundTag.putString("id", "minecraft:glow_item_frame");
        compoundTag.putByte("Facing", (byte) direction1.get3DDataValue());
        compoundTag.putIntArray("block_pos", new int[] {i, 4, j});
        compoundTag1.putString("id", "minecraft:elytra");
        compoundTag1.putInt("count", 1);
        compoundTag.put("Item", compoundTag1);
        ListTag listTag = new ListTag();

        for (double d : new double[] {i + 0.5, 4.5, j + 0.5}) {
            listTag.add(DoubleTag.valueOf(d));
        }

        compoundTag.put("Pos", listTag);
        schematic.entities.add(new Schematic.Placed(i + 0.5, 4.5, j + 0.5, compoundTag));
    }

    private static void set(
            Schematic schematic,
            Direction direction,
            Direction direction1,
            int i,
            int j,
            BlockState blockState) {
        schematic
                        .cells[
                        schematic.at(
                                6 + direction.getStepX() * 5 + direction1.getStepX() * i,
                                j,
                                6 + direction.getStepZ() * 5 + direction1.getStepZ() * i)] =
                blockState;
    }
}
