package dev.clarity.audio.spatial;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WorldVoxels implements Voxels {
    private ClientLevel level;
    private final MutableBlockPos pos = new MutableBlockPos();
    private final Map<BlockState, Integer> byState = new IdentityHashMap<>();
    private final Map<Block, Integer> byBlock = new IdentityHashMap<>();
    private static Method getValue;
    private static Object openProp;
    private static boolean openLookedUp;

    public void bind(ClientLevel clientLevel) {
        if (clientLevel != this.level) {
            this.level = clientLevel;
            this.byState.clear();
        }
    }

    @Override
    public int cell(int i, int j, int k) {
        if (this.level == null) {
            return 0;
        }

        BlockState blockState;
        try {
            blockState = this.level.getBlockState(this.pos.set(i, j, k));
        } catch (Throwable throwable) {
            return 0;
        }

        if (blockState == null) {
            return 0;
        }

        Integer integer = (Integer) this.byState.get(blockState);
        if (integer == null) {
            integer = this.classify(blockState);
            if (this.byState.size() > 20000) {
                this.byState.clear();
            }

            this.byState.put(blockState, integer);
        }

        return integer;
    }

    public int matAt(int i, int j, int k) {
        return Mat.mat(this.cell(i, j, k));
    }

    private int classify(BlockState blockState) {
        try {
            if (blockState.isAir()) {
                return 0;
            }
        } catch (Throwable throwable2) {
        }

        Block block = null;

        try {
            block = blockState.getBlock();
        } catch (Throwable throwable1) {
        }

        int i = block == null ? 2 : this.byBlock.computeIfAbsent(block, WorldVoxels::materialOf);
        boolean bl = false;

        try {
            bl = !blockState.getFluidState().isEmpty();
        } catch (Throwable throwable) {
        }

        int j = 15;
        if (i == 15 || i == 16 || i == 14) {
            return Mat.pack(i, 15);
        }

        if (i != 17 && i != 18) {
            if (i != 8 && i != 19 && i != 11) {
                try {
                    if (!blockState.isCollisionShapeFullBlock(this.level, this.pos)) {
                        VoxelShape voxelShape = blockState.getCollisionShape(this.level, this.pos);
                        if (voxelShape != null && !voxelShape.isEmpty()) {
                            double d = 0.0;

                            for (AABB aABB : voxelShape.toAabbs()) {
                                d +=
                                        (aABB.maxX - aABB.minX)
                                                * (aABB.maxY - aABB.minY)
                                                * (aABB.maxZ - aABB.minZ);
                            }

                            j = (int) Math.round(Math.max(0.0, Math.min(1.0, d)) * 15.0);
                        } else {
                            j = 0;
                        }
                    }
                } catch (Throwable throwable3) {
                    j = 8;
                }

                if (j == 0) {
                    return bl ? Mat.pack(15, 15) : 0;
                } else {
                    return Mat.pack(i, Math.max(1, j));
                }
            } else {
                return Mat.pack(i, 2);
            }
        } else if (isOpen(blockState)) {
            return bl ? Mat.pack(15, 15) : 0;
        } else {
            return Mat.pack(i, 3);
        }
    }

    private static boolean isOpen(BlockState blockState) {
        try {
            if (!openLookedUp) {
                openLookedUp = true;
                openProp = Class.forName("net.minecraft.world.level.block.state.properties.BlockStateProperties").getField("OPEN").get(null);

                for (Method method : blockState.getClass().getMethods()) {
                    if (method.getName().equals("getValue") && method.getParameterCount() == 1) {
                        getValue = method;
                        break;
                    }
                }
            }

            if (openProp != null && getValue != null) {
                Object object = getValue.invoke(blockState, openProp);
                return Boolean.TRUE.equals(object);
            } else {
                return false;
            }
        } catch (Throwable throwable) {
            return false;
        }
    }

    static int materialOf(Block block) {
        String string;
        try {
            string = BuiltInRegistries.BLOCK.getKey(block).getPath().toLowerCase(Locale.ROOT);
        } catch (Throwable throwable) {
            string = "";
        }

        if (block instanceof LeavesBlock) {
            return 14;
        } else if (!(block instanceof DoorBlock)
                && !(block instanceof TrapDoorBlock)
                && !(block instanceof FenceGateBlock)) {
            return materialOf(string);
        } else {
            return !string.contains("iron") && !string.contains("copper") ? 17 : 18;
        }
    }

    public static int materialOf(String string) {
        if (string.isEmpty()) {
            return 2;
        }

        if (string.equals("water") || string.equals("bubble_column")) {
            return 15;
        }

        if (string.equals("lava")) {
            return 16;
        }

        if (!string.endsWith("_leaves")
                && !string.equals("mangrove_roots")
                && (!string.contains("azalea") || string.contains("potted"))) {
            if (string.endsWith("_door")
                    || string.endsWith("_trapdoor")
                    || string.endsWith("fence_gate")) {
                return !string.contains("iron") && !string.contains("copper") ? 17 : 18;
            } else if (string.endsWith("glass_pane")) {
                return 8;
            } else if (string.contains("glass")
                    || string.equals("glowstone")
                    || string.equals("sea_lantern")
                    || string.equals("beacon")) {
                return 7;
            } else if (string.contains("ice")) {
                return 9;
            } else if (string.equals("iron_bars")
                    || string.contains("chain")
                    || string.endsWith("_fence") && !string.contains("nether_brick")
                    || string.equals("scaffolding")
                    || string.equals("ladder")
                    || string.contains("copper_bars")
                    || string.equals("cobweb")) {
                return 19;
            } else if (string.endsWith("_carpet")) {
                return 11;
            } else if (string.endsWith("_wool") || string.endsWith("_bed")) {
                return 10;
            } else if (string.equals("snow")
                    || string.equals("snow_block")
                    || string.equals("powder_snow")) {
                return 13;
            } else if (string.contains("sculk")
                    || string.contains("sponge")
                    || string.equals("hay_block")
                    || string.equals("moss_block")
                    || string.equals("pale_moss_block")
                    || string.equals("slime_block")
                    || string.equals("honey_block")
                    || string.contains("mushroom_block")
                    || string.equals("target")
                    || string.equals("dried_kelp_block")
                    || string.contains("melon")
                    || string.contains("pumpkin")
                    || string.equals("cactus")
                    || string.contains("wart_block")
                    || string.equals("shroomlight")) {
                return 12;
            } else if (string.contains("_ore")) {
                return 1;
            } else if (string.contains("iron")
                    || string.contains("gold_block")
                    || string.contains("copper")
                    || string.contains("netherite_block")
                    || string.contains("anvil")
                    || string.equals("cauldron")
                    || string.endsWith("_cauldron")
                    || string.equals("hopper")
                    || string.contains("lantern")
                    || string.equals("bell")
                    || string.equals("heavy_core")
                    || string.equals("lodestone")
                    || string.equals("lightning_rod")
                    || string.contains("rail")) {
                return 6;
            } else if (string.contains("planks")
                    || string.endsWith("_log")
                    || string.endsWith("_wood")
                    || string.endsWith("_stem")
                    || string.endsWith("_hyphae")
                    || string.contains("bookshelf")
                    || string.contains("crafting_table")
                    || string.equals("barrel")
                    || string.contains("chest")
                    || string.contains("bamboo")
                    || string.equals("note_block")
                    || string.equals("jukebox")
                    || string.equals("lectern")
                    || string.equals("composter")
                    || string.contains("beehive")
                    || string.contains("bee_nest")
                    || string.contains("table")
                    || string.contains("loom")
                    || string.contains("_sign")
                    || string.equals("chiseled_bookshelf")) {
                return 5;
            } else if (string.contains("dirt")
                    || string.equals("grass_block")
                    || string.equals("podzol")
                    || string.equals("mycelium")
                    || string.equals("farmland")
                    || string.equals("mud")
                    || string.contains("clay") && !string.contains("terracotta")
                    || string.equals("soul_soil")
                    || string.equals("muddy_mangrove_roots")) {
                return 3;
            } else if ((!string.contains("sand") || string.contains("sandstone"))
                    && !string.contains("gravel")
                    && !string.equals("soul_sand")) {
                return !string.equals("stone")
                                && !string.contains("cobble")
                                && !string.equals("deepslate")
                                && !string.equals("tuff")
                                && !string.equals("andesite")
                                && !string.equals("diorite")
                                && !string.equals("granite")
                                && !string.equals("calcite")
                                && !string.contains("dripstone")
                                && !string.equals("basalt")
                                && !string.equals("blackstone")
                                && !string.contains("_ore")
                                && !string.equals("netherrack")
                                && !string.equals("end_stone")
                                && !string.equals("bedrock")
                                && !string.equals("magma_block")
                                && !string.equals("obsidian")
                                && !string.equals("amethyst_block")
                                && !string.contains("budding")
                        ? 2
                        : 1;
            } else {
                return 4;
            }
        } else {
            return 14;
        }
    }
}
