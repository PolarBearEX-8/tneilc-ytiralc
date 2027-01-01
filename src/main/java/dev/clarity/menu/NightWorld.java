package dev.clarity.menu;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

final class NightWorld {
    static final int STRIDE = 28;
    static final int LX = 64;
    static final int LY = 16;
    static final int LZ = 8;
    private static final int X0 = -76;
    private static final int X1 = 76;
    private static final int Z0 = -84;
    private static final int Z1 = 10;
    private static final int Y0 = -3;
    private static final int Y1 = 34;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final Direction[] DIRS = Direction.values();
    private static final String[][] FONT =
            new String[][] {
                {"###", "#..", "#..", "#..", "###"},
                {"#..", "#..", "#..", "#..", "###"},
                {"###", "#.#", "###", "#.#", "#.#"},
                {"##.", "#.#", "##.", "#.#", "#.#"},
                {"#", "#", "#", "#", "#"},
                {"###", ".#.", ".#.", ".#.", ".#."},
                {"#.#", "#.#", ".#.", ".#.", ".#."}
            };
    final NightWorld.Mesh land = new NightWorld.Mesh();
    final NightWorld.Mesh[] letters = new NightWorld.Mesh[FONT.length];
    final NightWorld.Mesh[] toys;
    final ByteBuffer light = ByteBuffer.allocateDirect(16384);
    private final BlockStateModelSet models;
    private final NightWorld.Grid g = new NightWorld.Grid(-76, -3, -84, 152, 37, 94, STONE);
    private final Random rng = new Random(26L);
    private final List<BlockStateModelPart> parts = new ArrayList<>();
    private final float[] sample = new float[3];
    private final float[][] corner = new float[4][3];

    static String[] letter(int i) {
        return FONT[i];
    }

    static BlockState[] toys() {
        return new BlockState[] {
            Blocks.TNT.defaultBlockState(),
            Blocks.DIAMOND_BLOCK.defaultBlockState(),
            Blocks.CRAFTING_TABLE.defaultBlockState(),
            Blocks.GOLD_BLOCK.defaultBlockState(),
            (BlockState)
                    Blocks.JACK_O_LANTERN
                            .defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH),
            Blocks.EMERALD_BLOCK.defaultBlockState(),
            Blocks.BOOKSHELF.defaultBlockState(),
            Blocks.OAK_LOG.defaultBlockState(),
            Blocks.MELON.defaultBlockState(),
            (BlockState)
                    Blocks.FURNACE
                            .defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH),
            Blocks.GRASS_BLOCK.defaultBlockState()
        };
    }

    NightWorld(BlockStateModelSet blockStateModelSet) {
        this.models = blockStateModelSet;
        this.terrain();
        this.village();
        this.nature();
        this.skyLight();
        this.blockLight();
        this.mesh(this.g, this.land, 0.5F, 0.0F, 0.5F);

        for (int i = 0; i < FONT.length; i++) {
            String[] strings = FONT[i];
            NightWorld.Grid grid =
                    new NightWorld.Grid(0, 0, 0, strings[0].length(), strings.length, 1, AIR);

            for (int j = 0; j < strings.length; j++) {
                for (int k = 0; k < strings[j].length(); k++) {
                    if (strings[j].charAt(k) == '#') {
                        grid.set(
                                k,
                                strings.length - 1 - j,
                                0,
                                Blocks.QUARTZ_BLOCK.defaultBlockState());
                    }
                }
            }

            this.mesh(
                    grid,
                    this.letters[i] = new NightWorld.Mesh(),
                    strings[0].length() / 2.0F,
                    strings.length / 2.0F,
                    0.5F);
        }

        BlockState[] blockStates = toys();
        this.toys = new NightWorld.Mesh[blockStates.length];

        for (int o = 0; o < blockStates.length; o++) {
            NightWorld.Grid grid1 = new NightWorld.Grid(0, 0, 0, 1, 1, 1, AIR);
            grid1.set(0, 0, 0, blockStates[o]);
            this.mesh(grid1, this.toys[o] = new NightWorld.Mesh(), 0.5F, 0.5F, 0.5F);
        }

        for (int p = 0; p < 8; p++) {
            for (int q = 0; q < 16; q++) {
                for (int r = 0; r < 64; r++) {
                    int s = r - 32;
                    int l = p - 4;
                    int m = this.g.block(s, q, l);
                    int n = this.g.sky(s, q, l);
                    if (this.g.get(s, q, l).isSolidRender()) {
                        for (Direction direction : DIRS) {
                            m =
                                    Math.max(
                                            m,
                                            this.g.block(
                                                            s + direction.getStepX(),
                                                            q + direction.getStepY(),
                                                            l + direction.getStepZ())
                                                    - 1);
                            n =
                                    Math.max(
                                            n,
                                            this.g.sky(
                                                            s + direction.getStepX(),
                                                            q + direction.getStepY(),
                                                            l + direction.getStepZ())
                                                    - 1);
                        }
                    }

                    this.light.put((byte) (m * 17)).put((byte) (n * 17));
                }
            }
        }

        this.light.flip();
    }

    private static double smooth(double d) {
        d = Math.max(0.0, Math.min(1.0, d));
        return d * d * (3.0 - 2.0 * d);
    }

    private static double lattice(int i, int j, int k) {
        int l = i * 374761393 + j * 668265263 + k * 1274126177;
        l = (l ^ l >>> 13) * 1274126177;
        return ((l ^ l >>> 16) & 65535) / 65535.0;
    }

    private static double noise(double d, double e, int i) {
        int j = (int) Math.floor(d);
        int k = (int) Math.floor(e);
        double f = smooth(d - j);
        double gx = smooth(e - k);
        double h = lattice(j, k, i);
        double l = lattice(j + 1, k, i);
        double m = lattice(j, k + 1, i);
        double n = lattice(j + 1, k + 1, i);
        return h + (l - h) * f + (m - h) * gx + (h - l - m + n) * f * gx;
    }

    static int height(int i, int j) {
        double d = Math.max(0, Math.abs(i) - 37);
        double e = Math.max(0, -40 - j);
        double f = Math.sqrt(d * d + e * e);
        double gx =
                noise(i / 23.0 + 40.0, j / 23.0 + 40.0, 3) * 0.7
                        + noise(i / 9.0, j / 9.0, 5) * 0.22
                        + noise(i / 4.0, j / 4.0, 9) * 0.08;
        return (int)
                Math.round(
                        smooth(f / 30.0) * (3.0 + gx * 15.0)
                                + smooth(f / 8.0) * Math.max(0.0, gx - 0.35) * 2.2);
    }

    private void terrain() {
        BlockState blockState = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState blockState1 = Blocks.DIRT.defaultBlockState();

        for (int i = -76; i < 76; i++) {
            for (int j = -84; j < 10; j++) {
                int k = height(i, j);

                for (int l = -3; l < k; l++) {
                    this.g.set(
                            i, l, j, l == k - 1 ? blockState : (l >= k - 4 ? blockState1 : STONE));
                }
            }
        }
    }

    private void path(int i, int j) {
        if (this.g.get(i, -1, j).is(Blocks.GRASS_BLOCK) && this.g.get(i, 0, j).isAir()) {
            this.g.set(i, -1, j, Blocks.DIRT_PATH.defaultBlockState());
        }
    }

    private void house(String string, int i, int j, Rotation rotation) {
        String string1 = String.valueOf(string);
        this.place("houses/plains_" + string1, i, j, rotation);
    }

    private void place(String string, int i, int j, Rotation rotation) {
        CompoundTag compoundTag;
        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(Minecraft.class, "/data/minecraft/structure/village/plains/" + string1 + ".nbt")) {
                compoundTag = NbtIo.readCompressed(inputStream, NbtAccounter.unlimitedHeap());
            }
        } catch (Exception exception1) {
            return;
        }

        ListTag listTag3 = compoundTag.getListOrEmpty("palette");
        ListTag listTag = compoundTag.getListOrEmpty("blocks");
        BlockState[] blockStates = new BlockState[listTag3.size()];

        for (int k = 0; k < blockStates.length; k++) {
            blockStates[k] =
                    NbtUtils.readBlockState(
                            BuiltInRegistries.BLOCK, listTag3.getCompoundOrEmpty(k));
        }

        int t = 1;
        int l = 0;
        int m = 1;

        for (int n = 0; n < listTag.size(); n++) {
            CompoundTag compoundTag1 = listTag.getCompoundOrEmpty(n);
            if (compoundTag1
                    .getCompoundOrEmpty("nbt")
                    .getStringOr("name", "")
                    .contains("entrance")) {
                ListTag listTag1 = compoundTag1.getListOrEmpty("pos");
                t = listTag1.getIntOr(0, 0);
                l = listTag1.getIntOr(1, 0);
                m = listTag1.getIntOr(2, 0);
            }
        }

        for (int u = 0; u < listTag.size(); u++) {
            CompoundTag compoundTag2 = listTag.getCompoundOrEmpty(u);
            BlockState blockState = blockStates[compoundTag2.getIntOr("state", 0)];
            if (blockState.is(Blocks.JIGSAW)) {
                try {
                    blockState =
                            BlockStateParser.parseForBlock(
                                            BuiltInRegistries.BLOCK,
                                            compoundTag2
                                                    .getCompoundOrEmpty("nbt")
                                                    .getStringOr("final_state", "minecraft:air"),
                                            false)
                                    .blockState();
                } catch (Exception exception) {
                    continue;
                }
            }

            if (!blockState.is(Blocks.STRUCTURE_VOID)) {
                ListTag listTag2 = compoundTag2.getListOrEmpty("pos");
                int o = listTag2.getIntOr(0, 0) - t;
                int p = listTag2.getIntOr(1, 0) - l;
                int q = listTag2.getIntOr(2, 0) - m;
                int r =
                        rotation == Rotation.CLOCKWISE_90
                                ? -q
                                : (rotation == Rotation.CLOCKWISE_180
                                        ? -o
                                        : (rotation == Rotation.COUNTERCLOCKWISE_90 ? q : o));
                int s =
                        rotation == Rotation.CLOCKWISE_90
                                ? o
                                : (rotation == Rotation.CLOCKWISE_180
                                        ? -q
                                        : (rotation == Rotation.COUNTERCLOCKWISE_90 ? -o : q));
                if (p >= 0 || !blockState.isAir()) {
                    this.g.set(i + r, p, j + s, blockState.rotate(rotation));
                }
            }
        }
    }

    private void village() {
        Rotation rotation = Rotation.COUNTERCLOCKWISE_90;
        Rotation rotation1 = Rotation.CLOCKWISE_180;
        Rotation rotation2 = Rotation.NONE;
        this.house("small_house_5", -14, -8, rotation);
        this.house("medium_house_1", -27, -8, rotation);
        this.house("temple_4", 14, -8, rotation);
        this.house("medium_house_2", 27, -8, rotation);
        this.house("small_house_3", -4, -23, rotation1);
        this.house("small_house_7", 6, -24, rotation2);
        this.house("big_house_1", -4, -35, rotation1);
        this.house("library_1", 6, -37, rotation2);
        this.house("weaponsmith_1", -24, -26, rotation);
        this.house("small_house_1", 26, -27, rotation);

        for (int[] i : new int[][] {{-8, -3}, {9, -3}, {-21, -3}, {21, -3}, {-3, -16}, {4, -30}}) {
            this.place("plains_lamp_1", i[0], i[1], Rotation.NONE);
        }

        for (int j = -44; j <= 44; j++) {
            for (int l = -7; l <= -5; l++) {
                if (l == -6 || noise(j / 2.0, l, 21) > 0.24) {
                    this.path(j, l);
                }
            }
        }

        for (int k = -46; k < -7; k++) {
            for (int m = -1; m <= 2; m++) {
                if (m == 0 || m == 1 || noise(m, k / 2.0, 22) > 0.4) {
                    this.path(m, k);
                }
            }
        }

        for (int[] n :
                new int[][] {
                    {-13, 1}, {-7, 2}, {-2, 2}, {3, 2}, {7, 2}, {12, 2}, {-18, 1}, {18, 2}
                }) {
            this.g.set(n[0], 0, n[1], Blocks.TORCH.defaultBlockState());
        }
    }

    private boolean open(int i, int j, int k) {
        for (int l = -k; l <= k; l++) {
            for (int m = -k; m <= k; m++) {
                int n = height(i + l, j + m);
                if (this.g.get(i + l, n - 1, j + m).is(Blocks.DIRT_PATH)) {
                    return false;
                }

                for (int o = n; o < n + 7; o++) {
                    if (!this.g.get(i + l, o, j + m).isAir()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void tree(int i, int j, boolean bl) {
        int k = height(i, j);
        int l = bl ? 5 + this.rng.nextInt(3) : 4 + this.rng.nextInt(3);
        BlockState blockState = (bl ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState blockState1 =
                (BlockState)
                        (bl ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES)
                                .defaultBlockState()
                                .setValue(LeavesBlock.DISTANCE, 1);

        for (int m = 0; m >= -3; m--) {
            int n = Math.max(0, 1 - m / 2);

            for (int o = -n; o <= n; o++) {
                for (int p = -n; p <= n; p++) {
                    if ((Math.abs(o) != n || Math.abs(p) != n || m != 0 && this.rng.nextInt(2) != 0)
                            && this.g.get(i + o, k + l + m, j + p).isAir()) {
                        this.g.set(i + o, k + l + m, j + p, blockState1);
                    }
                }
            }
        }

        for (int q = 0; q < l; q++) {
            this.g.set(i, k + q, j, blockState);
        }

        this.g.set(i, k - 1, j, Blocks.DIRT.defaultBlockState());
    }

    private void nature() {
        for (int[] i : new int[][] {{-33, -1}, {34, -2}, {-19, -17}, {20, -18}, {-36, -13}}) {
            if (this.open(i[0], i[1], 1)) {
                this.tree(i[0], i[1], false);
            }
        }

        for (int j = 0; j < 2600; j++) {
            int k = -73 + this.rng.nextInt(146);
            int m = -81 + this.rng.nextInt(80);
            double gx = Math.max(Math.abs(k) - 36, -44 - m) / 16.0;
            double e = noise(k / 13.0, m / 13.0, 31);
            if (!(gx <= 0.0)
                    && !(this.rng.nextDouble() > Math.min(1.0, gx) * smooth((e - 0.3) * 3.0))
                    && this.open(k, m, 1)) {
                this.tree(k, m, noise(k / 17.0, m / 17.0, 33) > 0.62);
            }
        }

        Block[] blocks =
                new Block[] {
                    Blocks.DANDELION,
                    Blocks.POPPY,
                    Blocks.CORNFLOWER,
                    Blocks.OXEYE_DAISY,
                    Blocks.AZURE_BLUET
                };

        for (int l = -76; l < 76; l++) {
            for (int n = -84; n < 10; n++) {
                int o = height(l, n);
                if (this.g.get(l, o - 1, n).is(Blocks.GRASS_BLOCK)
                        && this.g.get(l, o, n).isAir()
                        && (Math.abs(n) > 1 || Math.abs(l) >= 34)) {
                    double d = noise(l / 6.0, n / 6.0, 41);
                    double f = this.rng.nextDouble();
                    if (f < 0.02 + smooth((d - 0.35) * 2.2) * 0.38) {
                        if (this.rng.nextInt(14) == 0 && n < -2) {
                            this.g.set(l, o, n, Blocks.TALL_GRASS.defaultBlockState());
                            this.g.set(
                                    l,
                                    o + 1,
                                    n,
                                    (BlockState)
                                            Blocks.TALL_GRASS
                                                    .defaultBlockState()
                                                    .setValue(
                                                            DoublePlantBlock.HALF,
                                                            DoubleBlockHalf.UPPER));
                        } else {
                            this.g.set(l, o, n, Blocks.SHORT_GRASS.defaultBlockState());
                        }
                    } else if (n < 4
                            && (f > 0.985 || noise(l / 5.0, n / 5.0, 43) > 0.8 && f > 0.7)) {
                        this.g.set(
                                l,
                                o,
                                n,
                                blocks[(int) (noise(l / 14.0, n / 14.0, 45) * 4.99)]
                                        .defaultBlockState());
                    }
                }
            }
        }
    }

    private void skyLight() {
        for (int i = -76; i < 76; i++) {
            for (int j = -84; j < 10; j++) {
                for (int k = 33; k >= -3; k--) {
                    int l = this.g.index(i, k, j);
                    if (!this.g.states[l].propagatesSkylightDown()) {
                        break;
                    }

                    this.g.sky[l] = 15;
                }
            }
        }

        this.spread(this.g.sky);
    }

    private void blockLight() {
        for (int i = 0; i < this.g.states.length; i++) {
            this.g.block[i] = (byte) this.g.states[i].getLightEmission();
        }

        this.spread(this.g.block);
    }

    private void spread(byte[] b) {
        int i = this.g.nx * this.g.nz;

        for (int j = 15; j > 1; j--) {
            for (int k = 0; k < b.length; k++) {
                if (b[k] == j) {
                    int l = k % this.g.nx;
                    int m = k / this.g.nx % this.g.nz;
                    int n = k / i;

                    for (Direction direction : DIRS) {
                        int o = l + direction.getStepX();
                        int p = n + direction.getStepY();
                        int q = m + direction.getStepZ();
                        if (o >= 0
                                && p >= 0
                                && q >= 0
                                && o < this.g.nx
                                && p < this.g.ny
                                && q < this.g.nz) {
                            int r = (p * this.g.nz + q) * this.g.nx + o;
                            int s = j - Math.max(1, this.g.states[r].getLightDampening());
                            if (s > b[r]) {
                                b[r] = (byte) s;
                            }
                        }
                    }
                }
            }
        }
    }

    private static int tint(BlockState blockState, int i) {
        if (blockState.is(Blocks.OAK_LEAVES) || blockState.is(Blocks.VINE)) {
            return 7842607;
        } else if (blockState.is(Blocks.BIRCH_LEAVES)) {
            return 8431445;
        } else if (!blockState.is(Blocks.GRASS_BLOCK)
                && !blockState.is(Blocks.SHORT_GRASS)
                && !blockState.is(Blocks.TALL_GRASS)
                && !blockState.is(Blocks.FERN)) {
            BlockTintSource blockTintSource =
                    Minecraft.getInstance().getBlockColors().getTintSource(blockState, i);
            return blockTintSource == null ? 16777215 : blockTintSource.color(blockState);
        } else {
            return 9551193;
        }
    }

    private void mesh(NightWorld.Grid grid, NightWorld.Mesh mesh, float f, float g, float h) {
        RandomSource randomSource = RandomSource.create();

        for (int i = grid.y0; i < grid.y0 + grid.ny; i++) {
            for (int j = grid.z0; j < grid.z0 + grid.nz; j++) {
                for (int k = grid.x0; k < grid.x0 + grid.nx; k++) {
                    BlockState blockState = grid.get(k, i, j);
                    if (!blockState.isAir() && blockState.getRenderShape() == RenderShape.MODEL) {
                        BlockPos blockPos = new BlockPos(k, i, j);
                        boolean bl = true;
                        boolean[] bl1 = new boolean[6];

                        for (Direction direction : DIRS) {
                            bl &=
                                    !(bl1[direction.ordinal()] =
                                            Block.shouldRenderFace(
                                                    blockState,
                                                    grid.get(
                                                            k + direction.getStepX(),
                                                            i + direction.getStepY(),
                                                            j + direction.getStepZ()),
                                                    direction));
                        }

                        if (!bl || !blockState.isSolidRender()) {
                            Vec3 vec3 = blockState.getOffset(blockPos);
                            randomSource.setSeed(blockState.getSeed(blockPos));
                            this.parts.clear();
                            this.models.get(blockState).collectParts(randomSource, this.parts);

                            for (BlockStateModelPart blockStateModelPart :
                                    (Iterable<BlockStateModelPart>) this.parts) {
                                boolean bl2 =
                                        blockStateModelPart.useAmbientOcclusion()
                                                && blockState.getLightEmission() == 0;

                                for (Direction direction1 : DIRS) {
                                    if (bl1[direction1.ordinal()]) {
                                        for (BakedQuad bakedQuad :
                                                blockStateModelPart.getQuads(direction1)) {
                                            this.quad(
                                                    grid,
                                                    mesh,
                                                    blockState,
                                                    bakedQuad,
                                                    k,
                                                    i,
                                                    j,
                                                    vec3,
                                                    bl2,
                                                    f,
                                                    g,
                                                    h);
                                        }
                                    }
                                }

                                for (BakedQuad bakedQuad1 : blockStateModelPart.getQuads(null)) {
                                    this.quad(
                                            grid,
                                            mesh,
                                            blockState,
                                            bakedQuad1,
                                            k,
                                            i,
                                            j,
                                            vec3,
                                            bl2,
                                            f,
                                            g,
                                            h);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static int face(BakedQuad bakedQuad, Direction direction) {
        Direction direction1 = bakedQuad.materialInfo().shadeDirectionOverride();
        return direction1 == null
                ? direction.ordinal()
                : (direction1 == Direction.UP ? 6 : direction1.ordinal());
    }

    private void quad(
            NightWorld.Grid grid,
            NightWorld.Mesh mesh,
            BlockState blockState,
            BakedQuad bakedQuad,
            int i,
            int j,
            int k,
            Vec3 vec3,
            boolean bl,
            float f,
            float g,
            float h) {
        Direction direction = bakedQuad.direction();
        int l =
                bakedQuad.materialInfo().isTinted()
                        ? tint(blockState, bakedQuad.materialInfo().tintIndex())
                        : 16777215;
        int m = face(bakedQuad, direction);
        int n = Math.max(blockState.getLightEmission(), bakedQuad.materialInfo().lightEmission());
        float o = 0.0F;

        for (int p = 0; p < 4; p++) {
            Vector3fc vector3fc = bakedQuad.position(p);
            float q =
                    direction.getAxis() == Axis.X
                            ? vector3fc.x()
                            : (direction.getAxis() == Axis.Y ? vector3fc.y() : vector3fc.z());
            o += direction.getAxisDirection() == AxisDirection.POSITIVE ? 1.0F - q : q;
        }

        boolean bl1 =
                o < 0.02F
                        || blockState.isCollisionShapeFullBlock(
                                EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        int x = bl1 ? i + direction.getStepX() : i;
        int y = bl1 ? j + direction.getStepY() : j;
        int r = bl1 ? k + direction.getStepZ() : k;
        if (bl1 && grid.get(x, y, r).isSolidRender()) {
            x = i;
            y = j;
            r = k;
        }

        float[][] s = new float[4][];

        for (int t = 0; t < 4; t++) {
            Vector3fc vector3fc1 = bakedQuad.position(t);
            if (bl) {
                this.smooth(grid, direction, x, y, r, vector3fc1);
            } else {
                this.sample[0] = 1.0F;
                this.sample[1] = grid.block(x, y, r);
                this.sample[2] = grid.sky(x, y, r);
            }

            long u = bakedQuad.packedUV(t);
            s[t] =
                    new float[] {
                        (float) (i + vector3fc1.x() + vec3.x) - f,
                        (float) (j + vector3fc1.y() + vec3.y) - g,
                        (float) (k + vector3fc1.z() + vec3.z) - h,
                        UVPair.unpackU(u),
                        UVPair.unpackV(u),
                        this.sample[0],
                        Math.max(n, this.sample[1]),
                        this.sample[2]
                    };
        }

        int z = s[0][5] + s[2][5] < s[1][5] + s[3][5] ? 1 : 0;

        for (int v : new int[] {0, 1, 2, 0, 2, 3}) {
            float[] w = s[(v + z) % 4];
            mesh.vertex(w[0], w[1], w[2], w[3], w[4], l, w[5], w[6], w[7], m);
        }
    }

    private void smooth(
            NightWorld.Grid grid, Direction direction, int i, int j, int k, Vector3fc vector3fc) {
        Axis axis = direction.getAxis();
        int l = axis == Axis.X ? 0 : 1;
        int m = axis == Axis.X ? 1 : 0;
        int n = axis == Axis.Z ? 0 : 1;
        int o = axis == Axis.Z ? 1 : 0;
        float f = Math.max(0.0F, Math.min(1.0F, l == 1 ? vector3fc.x() : vector3fc.y()));
        float gx = Math.max(0.0F, Math.min(1.0F, n == 1 ? vector3fc.z() : vector3fc.y()));

        for (int p = 0; p < 4; p++) {
            int q = (p & 1) == 0 ? -1 : 1;
            int r = p < 2 ? -1 : 1;
            boolean bl = grid.get(i + l * q, j + m * q, k).isSolidRender();
            boolean bl1 = grid.get(i, j + o * r, k + n * r).isSolidRender();
            float h = 0.0F;
            float s = 0.0F;
            float t = 0.0F;
            int u = grid.block(i, j, k);
            int v = grid.sky(i, j, k);

            for (int w = 0; w < 4; w++) {
                int x = (w & 1) != 0 ? q : 0;
                int y = (w & 2) != 0 ? r : 0;
                if (w == 3 && bl && bl1) {
                    y = 0;
                }

                int z = i + l * x;
                int ba = j + m * x + o * y;
                int bb = k + n * y;
                BlockState blockState = grid.get(z, ba, bb);
                boolean bl2 = blockState.isSolidRender();
                h +=
                        !bl2
                                        && (!blockState.isCollisionShapeFullBlock(
                                                        EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                                                || blockState.getBlock() instanceof LeavesBlock
                                                        && grid == this.g
                                                        && w == 0)
                                ? 1.0F
                                : 0.2F;
                s += bl2 ? u : grid.block(z, ba, bb);
                t += bl2 ? v : grid.sky(z, ba, bb);
            }

            this.corner[p][0] = h / 4.0F;
            this.corner[p][1] = s / 4.0F;
            this.corner[p][2] = t / 4.0F;
        }

        for (int bc = 0; bc < 3; bc++) {
            this.sample[bc] =
                    (this.corner[0][bc] * (1.0F - f) + this.corner[1][bc] * f) * (1.0F - gx)
                            + (this.corner[2][bc] * (1.0F - f) + this.corner[3][bc] * f) * gx;
        }
    }

    static final class Grid {
        final int x0;
        final int y0;
        final int z0;
        final int nx;
        final int ny;
        final int nz;
        final BlockState outside;
        final BlockState[] states;
        final byte[] block;
        final byte[] sky;

        Grid(int i, int j, int k, int l, int m, int n, BlockState blockState) {
            this.x0 = i;
            this.y0 = j;
            this.z0 = k;
            this.nx = l;
            this.ny = m;
            this.nz = n;
            this.outside = blockState;
            this.states = new BlockState[l * m * n];
            Arrays.fill(this.states, NightWorld.AIR);
            this.block = new byte[this.states.length];
            this.sky = new byte[this.states.length];
        }

        int index(int i, int j, int k) {
            i -= this.x0;
            j -= this.y0;
            k -= this.z0;
            return i >= 0 && j >= 0 && k >= 0 && i < this.nx && j < this.ny && k < this.nz
                    ? (j * this.nz + k) * this.nx + i
                    : -1;
        }

        BlockState get(int i, int j, int k) {
            int l = this.index(i, j, k);
            return l < 0
                    ? (j >= this.y0 + this.ny ? NightWorld.AIR : this.outside)
                    : this.states[l];
        }

        void set(int i, int j, int k, BlockState blockState) {
            int l = this.index(i, j, k);
            if (l >= 0) {
                this.states[l] = blockState;
            }
        }

        int block(int i, int j, int k) {
            int l = this.index(i, j, k);
            return l < 0 ? 0 : this.block[l];
        }

        int sky(int i, int j, int k) {
            int l = this.index(i, j, k);
            return l < 0 ? (j >= this.y0 + this.ny ? 15 : 0) : this.sky[l];
        }
    }

    static final class Mesh {
        ByteBuffer data = ByteBuffer.allocateDirect(1048576).order(ByteOrder.nativeOrder());

        void vertex(
                float f,
                float g,
                float h,
                float i,
                float j,
                int k,
                float l,
                float m,
                float n,
                int o) {
            if (this.data.remaining() < 28) {
                this.data =
                        ByteBuffer.allocateDirect(this.data.capacity() * 2)
                                .order(ByteOrder.nativeOrder())
                                .put(this.data.flip());
            }

            this.data.putFloat(f).putFloat(g).putFloat(h).putFloat(i).putFloat(j);
            this.data
                    .put((byte) Math.round((k >> 16 & 0xFF) * l))
                    .put((byte) Math.round((k >> 8 & 0xFF) * l))
                    .put((byte) Math.round((k & 0xFF) * l))
                    .put((byte) -1);
            this.data
                    .put((byte) Math.round(m * 17.0F))
                    .put((byte) Math.round(n * 17.0F))
                    .put((byte) o)
                    .put((byte) 0);
        }

        int count() {
            return this.data.position() / 28;
        }
    }
}
