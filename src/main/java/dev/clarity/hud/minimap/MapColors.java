package dev.clarity.hud.minimap;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;

final class MapColors {
    static final int NONE = 0;
    static final int WATER_DEFAULT = 4159204;
    private static boolean mapColorBroken;
    private static boolean biomeBroken;
    static final int K_PLAIN = 0;
    static final int K_GRASS = 1;
    static final int K_FOLIAGE = 2;
    static final int K_WATER = 3;
    static final int K_LAVA = 4;
    static int kind;

    private MapColors() {}

    static int rgb(BlockState blockState, ClientLevel clientLevel, BlockPos blockPos, boolean bl) {
        kind = 0;
        if (blockState != null && !blockState.isAir()) {
            int i;
            if (!mapColorBroken) {
                try {
                    MapColor mapColor = blockState.getMapColor(clientLevel, blockPos);
                    if (mapColor == null || mapColor == MapColor.NONE) {
                        return 0;
                    }

                    i = mapColor.col;
                    if (mapColor == MapColor.GRASS) {
                        kind = 1;
                    } else if (mapColor == MapColor.PLANT) {
                        if (!(blockState.getBlock() instanceof LeavesBlock)) {
                            return 0;
                        }

                        kind = 2;
                    } else if (mapColor == MapColor.WATER) {
                        kind = 3;
                    } else if (mapColor == MapColor.FIRE) {
                        kind = 4;
                    }
                } catch (Throwable throwable1) {
                    mapColorBroken = true;
                    i = fallback(blockState);
                }
            } else {
                i = fallback(blockState);
            }

            if (i == 0) {
                return 0;
            }

            if (bl && !biomeBroken && kind != 0 && kind != 4) {
                try {
                    int j =
                            switch (kind) {
                                case 1 -> BiomeColors.getAverageGrassColor(clientLevel, blockPos);
                                case 2 -> BiomeColors.getAverageFoliageColor(clientLevel, blockPos);
                                default -> BiomeColors.getAverageWaterColor(clientLevel, blockPos);
                            };
                    if (j != -1) {
                        j &= 16777215;
                        i = kind == 3 ? j : mix(i, darken(j, kind == 1 ? 0.86F : 0.8F), 0.78F);
                    }
                } catch (Throwable throwable) {
                    biomeBroken = true;
                }
            } else if (kind == 3) {
                i = 4159204;
            }

            return i == 0 ? 65793 : i;
        } else {
            return 0;
        }
    }

    static boolean isWater(BlockState blockState) {
        try {
            FluidState fluidState = blockState.getFluidState();
            return fluidState != null && !fluidState.isEmpty() && fluidState.is(FluidTags.WATER);
        } catch (Throwable throwable) {
            return false;
        }
    }

    static int water(ClientLevel clientLevel, BlockPos blockPos, boolean bl) {
        if (bl && !biomeBroken) {
            try {
                return BiomeColors.getAverageWaterColor(clientLevel, blockPos) & 16777215;
            } catch (Throwable throwable) {
                biomeBroken = true;
            }
        }

        return 4159204;
    }

    private static int fallback(BlockState blockState) {
        try {
            if (isWater(blockState)) {
                kind = 3;
                return 4159204;
            } else {
                FluidState fluidState = blockState.getFluidState();
                if (fluidState != null && !fluidState.isEmpty()) {
                    kind = 4;
                    return 13916690;
                } else if (blockState.getBlock() instanceof LeavesBlock) {
                    kind = 2;
                    return 4095781;
                } else {
                    String string = String.valueOf(blockState.getBlock()).toLowerCase(Locale.ROOT);
                    if (string.contains("glass")
                            || string.contains("torch")
                            || string.contains("barrier")) {
                        return 0;
                    } else if (string.contains("grass_block")) {
                        kind = 1;
                        return 8368696;
                    } else if (string.contains("sand")) {
                        return 14273684;
                    } else if (string.contains("snow")) {
                        return 16120058;
                    } else if (string.contains("dirt") || string.contains("mud")) {
                        return 9136714;
                    } else if (string.contains("log")
                            || string.contains("plank")
                            || string.contains("wood")) {
                        return 9402184;
                    } else if (string.contains("netherrack")) {
                        return 7348256;
                    } else {
                        return string.contains("deepslate") ? 5197653 : 7368816;
                    }
                }
            }
        } catch (Throwable throwable) {
            return 7368816;
        }
    }

    static int mix(int i, int j, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = j >> 16 & 0xFF;
        int o = j >> 8 & 0xFF;
        int p = j & 0xFF;
        return Math.round(k + (n - k) * f) << 16
                | Math.round(l + (o - l) * f) << 8
                | Math.round(m + (p - m) * f);
    }

    static int darken(int i, float f) {
        int j = Math.min(255, Math.max(0, Math.round((i >> 16 & 0xFF) * f)));
        int k = Math.min(255, Math.max(0, Math.round((i >> 8 & 0xFF) * f)));
        int l = Math.min(255, Math.max(0, Math.round((i & 0xFF) * f)));
        return j << 16 | k << 8 | l;
    }
}
