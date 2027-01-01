package dev.clarity.fakebase;

import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.serialization.Dynamic;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;
import dev.clarity.compat.Moves;
import dev.clarity.util.ClResource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Schematic {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int MAX_CELLS = 24000000;
    public int w;
    public int h;
    public int l;
    public BlockState[] cells;
    public final Map<Integer, CompoundTag> tiles = new HashMap<>();
    public final List<Schematic.Placed> entities = new ArrayList<>();
    public int standX;
    public int standY;
    public int standZ;
    public int face;
    public String stock;
    private boolean[] outside;

    public int at(int i, int j, int k) {
        return (j * this.l + k) * this.w + i;
    }

    private boolean in(int i, int j, int k) {
        return i >= 0 && j >= 0 && k >= 0 && i < this.w && j < this.h && k < this.l;
    }

    public static Path folder() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("schematics");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    public static List<String> files() {
        Path path = folder();
        ArrayList<String> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.walk(path, 3)) {
            stream.filter(path1 -> path1.toString().toLowerCase(Locale.ROOT).endsWith(".litematic"))
                    .forEach(
                            path2 ->
                                    arrayList.add(
                                            path.relativize(path2).toString().replace('\\', '/')));
        } catch (Exception exception) {
        }

        arrayList.sort(String.CASE_INSENSITIVE_ORDER);
        return arrayList;
    }

    public static Schematic custom(String string) throws IOException {
        if (string != null && !string.isBlank()) {
            Path path = folder();
            Path path1 = path.resolve(string.trim()).normalize();
            if (!path1.startsWith(path)) {
                throw new IOException("The schematic must be in the schematics folder");
            }

            if (!Files.exists(path1)) {
                String string1 = String.valueOf(string.trim());
                if (Files.exists(path.resolve(string1 + ".litematic"))) {
                    String string2 = String.valueOf(string.trim());
                    path1 = path.resolve(string2 + ".litematic");
                }
            }

            if (!Files.exists(path1)) {
                String string3 = String.valueOf(string.trim());
                throw new IOException("Can't find " + string3);
            }

            try (InputStream inputStream = Files.newInputStream(path1)) {
                return read(inputStream);
            }
        } else {
            throw new IOException("Pick a schematic file first");
        }
    }

    public static Schematic builtin(String string) throws IOException {
        if (string.equals("ely_spam")) {
            return ElySpam.build();
        }

        String string1 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(Schematic.class, "/assets/clarity/bases/" + string1 + ".litematic")) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("Missing base " + string2);
            }

            Schematic schematic = read(inputStream);
            if (string.equals("ruined_cathedral")) {
                schematic.standX = 39;
                schematic.standY = 7;
                schematic.standZ = 37;
                schematic.face = 0;
            }

            return schematic;
        }
    }

    private static CompoundTag fix(TypeReference typeReference, CompoundTag compoundTag, int i) {
        int j = SharedConstants.getCurrentVersion().dataVersion().version();
        if (i > 0 && i < j) {
            try {
                return (CompoundTag)
                        DataFixers.getDataFixer()
                                .update(
                                        typeReference,
                                        new Dynamic<>(NbtOps.INSTANCE, compoundTag),
                                        i,
                                        j)
                                .getValue();
            } catch (Throwable throwable) {
                return compoundTag;
            }
        } else {
            return compoundTag;
        }
    }

    private static Schematic read(InputStream inputStream) throws IOException {
        CompoundTag compoundTag =
                NbtIo.readCompressed(inputStream, NbtAccounter.create(536870912L));
        CompoundTag compoundTag1 = compoundTag.getCompoundOrEmpty("Regions");
        int i = compoundTag.getIntOr("MinecraftDataVersion", 0);
        if (compoundTag1.isEmpty()) {
            throw new IOException("That file isn't a litematic schematic");
        }

        int[] j = new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] k = new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};

        for (String string : compoundTag1.keySet()) {
            int[][] lx = bounds(compoundTag1.getCompoundOrEmpty(string));

            for (int m = 0; m < 3; m++) {
                j[m] = Math.min(j[m], lx[0][m]);
                k[m] = Math.max(k[m], lx[0][m] + lx[1][m]);
            }
        }

        Schematic schematic = new Schematic();
        schematic.w = k[0] - j[0];
        schematic.h = k[1] - j[1];
        schematic.l = k[2] - j[2];
        if ((long) schematic.w * schematic.h * schematic.l > 24000000L) {
            throw new IOException("That schematic is too big");
        }

        schematic.cells = new BlockState[schematic.w * schematic.h * schematic.l];

        for (String string1 : compoundTag1.keySet()) {
            schematic.region(compoundTag1.getCompoundOrEmpty(string1), j, i);
        }

        schematic.findOutside();
        schematic.findSpot();
        return schematic;
    }

    private static int[][] bounds(CompoundTag compoundTag) {
        CompoundTag compoundTag1 = compoundTag.getCompoundOrEmpty("Position");
        CompoundTag compoundTag2 = compoundTag.getCompoundOrEmpty("Size");
        int[] i =
                new int[] {
                    compoundTag1.getIntOr("x", 0),
                    compoundTag1.getIntOr("y", 0),
                    compoundTag1.getIntOr("z", 0)
                };
        int[] j =
                new int[] {
                    compoundTag2.getIntOr("x", 0),
                    compoundTag2.getIntOr("y", 0),
                    compoundTag2.getIntOr("z", 0)
                };

        for (int k = 0; k < 3; k++) {
            if (j[k] < 0) {
                i[k] += j[k] + 1;
                j[k] = -j[k];
            }
        }

        return new int[][] {i, j};
    }

    private void region(CompoundTag compoundTag, int[] i, int j) {
        int[][] k = bounds(compoundTag);
        int lx = k[0][0] - i[0];
        int m = k[0][1] - i[1];
        int n = k[0][2] - i[2];
        int o = k[1][0];
        int p = k[1][1];
        int q = k[1][2];
        ListTag listTag = compoundTag.getListOrEmpty("BlockStatePalette");
        long[] r = compoundTag.getLongArray("BlockStates").orElse(new long[0]);
        BlockState[] blockStates = new BlockState[Math.max(1, listTag.size())];

        for (int s = 0; s < listTag.size(); s++) {
            blockStates[s] =
                    NbtUtils.readBlockState(
                            BuiltInRegistries.BLOCK,
                            fix(References.BLOCK_STATE, listTag.getCompoundOrEmpty(s), j));
        }

        int bb = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, listTag.size() - 1)));
        long t = (1L << bb) - 1L;
        int u = 0;

        for (int v = o * p * q; u < v; u++) {
            long wx = (long) u * bb;
            int x = (int) (wx >> 6);
            int y = (int) (wx & 63L);
            if (x >= r.length) {
                break;
            }

            long z = r[x] >>> y;
            if (y + bb > 64 && x + 1 < r.length) {
                z |= r[x + 1] << 64 - y;
            }

            int ba = (int) (z & t);
            BlockState blockState =
                    ba < blockStates.length && blockStates[ba] != null ? blockStates[ba] : AIR;
            if (!blockState.is(Blocks.STRUCTURE_VOID)) {
                this.cells[this.at(lx + u % o, m + u / (o * q), n + u / o % q)] = blockState;
            }
        }

        ListTag listTag1 = compoundTag.getListOrEmpty("TileEntities");
        ListTag listTag2 = compoundTag.getListOrEmpty("Entities");

        for (int bc = 0; bc < listTag1.size(); bc++) {
            CompoundTag compoundTag1 = listTag1.getCompoundOrEmpty(bc);
            int be = lx + compoundTag1.getIntOr("x", 0);
            int bf = m + compoundTag1.getIntOr("y", 0);
            int bg = n + compoundTag1.getIntOr("z", 0);
            if (this.in(be, bf, bg)) {
                this.tiles.put(this.at(be, bf, bg), fix(References.BLOCK_ENTITY, compoundTag1, j));
            }
        }

        for (int bd = 0; bd < listTag2.size(); bd++) {
            CompoundTag compoundTag2 = listTag2.getCompoundOrEmpty(bd);
            ListTag listTag3 = compoundTag2.getListOrEmpty("Pos");
            this.entities.add(
                    new Schematic.Placed(
                            lx + listTag3.getDoubleOr(0, 0.0),
                            m + listTag3.getDoubleOr(1, 0.0),
                            n + listTag3.getDoubleOr(2, 0.0),
                            fix(References.ENTITY, compoundTag2, j)));
        }
    }

    public boolean keepsWorld(int i) {
        return this.cells[i] == null
                || this.cells[i].isAir()
                        && this.outside[i]
                        && !this.outside[this.at(this.standX, this.standY, this.standZ)];
    }

    private static boolean blocks(BlockState blockState) {
        return blockState != null && Moves.blocksMotion(blockState);
    }

    private static boolean floor(BlockState blockState) {
        return blockState != null
                && Moves.blocksMotion(blockState)
                && blockState.getFluidState().isEmpty()
                && !(blockState.getBlock() instanceof FenceBlock)
                && !(blockState.getBlock() instanceof WallBlock);
    }

    private boolean clear(int i, int j, int k) {
        if (!this.in(i, j, k)) {
            return true;
        }

        BlockState blockState = this.cells[this.at(i, j, k)];
        return blockState == null
                || !Moves.blocksMotion(blockState) && blockState.getFluidState().isEmpty();
    }

    void findOutside() {
        this.outside = new boolean[this.cells.length];
        ArrayDeque<Integer> arrayDeque = new ArrayDeque<>();

        for (int i = 0; i < this.h; i++) {
            for (int j = 0; j < this.l; j++) {
                for (int k = 0; k < this.w; k++) {
                    if ((k == 0 || j == 0 || i == this.h - 1 || k == this.w - 1 || j == this.l - 1)
                            && !blocks(this.cells[this.at(k, i, j)])) {
                        int lx = this.at(k, i, j);
                        if (!this.outside[lx]) {
                            this.outside[lx] = true;
                            arrayDeque.add(lx);
                        }
                    }
                }
            }
        }

        while (!arrayDeque.isEmpty()) {
            int r = (Integer) arrayDeque.poll();
            int s = r % this.w;
            int t = r / this.w % this.l;
            int u = r / (this.w * this.l);

            for (int m = 0; m < 6; m++) {
                int n = s + (m == 0 ? 1 : (m == 1 ? -1 : 0));
                int o = u + (m == 2 ? 1 : (m == 3 ? -1 : 0));
                int p = t + (m == 4 ? 1 : (m == 5 ? -1 : 0));
                if (this.in(n, o, p)) {
                    int q = this.at(n, o, p);
                    if (!this.outside[q] && !blocks(this.cells[q])) {
                        this.outside[q] = true;
                        arrayDeque.add(q);
                    }
                }
            }
        }
    }

    private boolean stands(int i, int j, int k) {
        return j > 0
                && this.in(i, j, k)
                && floor(this.cells[this.at(i, j - 1, k)])
                && this.clear(i, j, k)
                && this.clear(i, j + 1, k);
    }

    private void findSpot() {
        int[] i = new int[this.cells.length];
        ArrayList<List> arrayList = new ArrayList<>();
        ArrayList<Double> arrayList1 = new ArrayList<>();
        int j = 0;

        for (int k = 0; k < this.cells.length; k++) {
            int lx = k % this.w;
            int m = k / this.w % this.l;
            int n = k / (this.w * this.l);
            if (i[k] == 0 && this.stands(lx, n, m)) {
                j++;
                ArrayList<Integer> arrayList2 = new ArrayList<>();
                ArrayDeque<Integer> arrayDeque = new ArrayDeque<>();
                arrayDeque.add(k);
                i[k] = j;
                double d = 0.0;

                while (!arrayDeque.isEmpty()) {
                    int p = (Integer) arrayDeque.poll();
                    int q = p % this.w;
                    int r = p / this.w % this.l;
                    int s = p / (this.w * this.l);
                    arrayList2.add(p);
                    boolean bl = true;

                    for (int t = s + 2; t < this.h && bl; t++) {
                        bl = !blocks(this.cells[this.at(q, t, r)]);
                    }

                    d +=
                            !this.outside[p]
                                    ? 6.0
                                    : (!bl ? 2.0 : Math.max(0.05, 1.0 - (double) s / this.h));

                    for (int bq = 0; bq < 4; bq++) {
                        for (int u = 1; u >= -2; u--) {
                            int v = q + (bq == 0 ? 1 : (bq == 1 ? -1 : 0));
                            int wx = r + (bq == 2 ? 1 : (bq == 3 ? -1 : 0));
                            int x = s + u;
                            if (this.stands(v, x, wx) && i[this.at(v, x, wx)] == 0) {
                                i[this.at(v, x, wx)] = j;
                                arrayDeque.add(this.at(v, x, wx));
                            }
                        }
                    }
                }

                arrayList.add(arrayList2);
                arrayList1.add(d);
            }
        }

        for (int z : this.tiles.keySet()) {
            int ba = z % this.w;
            int bb = z / this.w % this.l;
            int bd = z / (this.w * this.l);
            HashSet<Integer> hashSet = new HashSet<>();

            for (int be = -3; be <= 1; be++) {
                for (int o = -3; o <= 3; o++) {
                    for (int bg = -3; bg <= 3; bg++) {
                        if (this.in(ba + o, bd + be, bb + bg)
                                && i[this.at(ba + o, bd + be, bb + bg)] > 0) {
                            hashSet.add(i[this.at(ba + o, bd + be, bb + bg)]);
                        }
                    }
                }
            }

            for (int bf : (Iterable<Integer>) hashSet) {
                arrayList1.set(bf - 1, (Double) arrayList1.get(bf - 1) + 14.0);
            }
        }

        List<Integer> list = List.of();
        double e = -1.0;

        for (int bc = 0; bc < arrayList.size(); bc++) {
            if ((Double) arrayList1.get(bc) > e) {
                e = (Double) arrayList1.get(bc);
                list = (List) arrayList.get(bc);
            }
        }

        if (list.isEmpty()) {
            this.standX = this.w / 2;
            this.standZ = this.l / 2;
            this.standY = this.h;
        } else {
            double f = 0.0;
            double g = 0.0;

            for (int bh : (Iterable<Integer>) list) {
                f += bh % this.w;
                g += bh / this.w % this.l;
            }

            f /= list.size();
            g /= list.size();
            double hx = -1.0E9;

            for (int bj : (Iterable<Integer>) list) {
                int bm = bj % this.w;
                int bo = bj / this.w % this.l;
                int br = bj / (this.w * this.l);
                int bt = 0;

                for (int bu = 1; bu <= 5; bt = bu++) {
                    boolean bl1 = true;

                    for (int bw = 0; bw < 8 && bl1; bw++) {
                        bl1 =
                                this.in(
                                                bm
                                                        + Math.round(
                                                                (float) Math.cos(bw * Math.PI / 4.0)
                                                                        * bu),
                                                br,
                                                bo
                                                        + Math.round(
                                                                (float) Math.sin(bw * Math.PI / 4.0)
                                                                        * bu))
                                        && this.clear(
                                                bm
                                                        + Math.round(
                                                                (float) Math.cos(bw * Math.PI / 4.0)
                                                                        * bu),
                                                br,
                                                bo
                                                        + Math.round(
                                                                (float) Math.sin(bw * Math.PI / 4.0)
                                                                        * bu))
                                        && this.clear(
                                                bm
                                                        + Math.round(
                                                                (float) Math.cos(bw * Math.PI / 4.0)
                                                                        * bu),
                                                br + 1,
                                                bo
                                                        + Math.round(
                                                                (float) Math.sin(bw * Math.PI / 4.0)
                                                                        * bu));
                    }

                    if (!bl1) {
                        break;
                    }
                }

                BlockState blockState = this.cells[this.at(bm, br - 1, bo)];
                int bv = 0;
                if (bt > 1) {
                    for (int y : this.tiles.keySet()) {
                        if (Math.abs(y % this.w - bm) < 8
                                && Math.abs(y / this.w % this.l - bo) < 8
                                && Math.abs(y / (this.w * this.l) - br) < 5) {
                            bv++;
                        }
                    }
                }

                double bx =
                        Math.min(bv, 24) * 0.25
                                + bt * 3
                                - Math.hypot(bm - f, bo - g) * 0.16
                                - br * 0.1
                                + (blockState.isCollisionShapeFullBlock(
                                                EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                                        ? 2
                                        : 0);
                if (bx > hx) {
                    hx = bx;
                    this.standX = bm;
                    this.standY = br;
                    this.standZ = bo;
                }
            }

            int bi = -1;

            for (int bk = 0; bk < 4; bk++) {
                int bn = 0;
                int bp = this.standX;
                int bs = this.standZ;

                while (bn < 64) {
                    bp += bk == 1 ? -1 : (bk == 3 ? 1 : 0);
                    bs += bk == 0 ? 1 : (bk == 2 ? -1 : 0);
                    if (!this.in(bp, this.standY, bs) || !this.clear(bp, this.standY + 1, bs)) {
                        break;
                    }

                    bn++;
                }

                if (bn > bi) {
                    bi = bn;
                    this.face = bk;
                }
            }
        }
    }

    public void swapMain(Block block) {
        HashMap<Block, Integer> hashMap = new HashMap<>();

        for (BlockState blockState : this.cells) {
            if (blockState != null
                    && !blockState.isAir()
                    && blockState.getFluidState().isEmpty()
                    && blockState.isSolidRender()
                    && !blockState.hasBlockEntity()) {
                hashMap.merge(blockState.getBlock(), 1, Integer::sum);
            }
        }

        Block block1 =
                hashMap.entrySet().stream()
                        .max(Entry.comparingByValue())
                        .map(Entry::getKey)
                        .orElse(null);
        if (block1 != null && block1 != block) {
            BlockState blockState1 = block.defaultBlockState();

            for (int i = 0; i < this.cells.length; i++) {
                if (this.cells[i] != null && this.cells[i].is(block1)) {
                    this.cells[i] = blockState1;
                }
            }
        }
    }

    public record Placed(double x, double y, double z, CompoundTag tag) {}
}
