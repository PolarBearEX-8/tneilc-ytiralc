package dev.clarity.hud.minimap;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import dev.clarity.modules.visual.Minimap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class MinimapData {
    public static final MinimapData.Layer SURFACE = new MinimapData.Layer(false);
    public static final MinimapData.Layer CAVES = new MinimapData.Layer(true);
    private static final Map<Long, Long> TOUCHED = new ConcurrentHashMap<>();
    private static Object lastLevel;
    private static int composeRev = 1;
    private static int lastSettingsHash;
    private static int[][] spiral = new int[0][];
    private static int spiralR = -1;
    private static boolean biome;
    private static boolean waterDepth;
    private static boolean heightTint;
    private static boolean grid;
    private static float shading;
    private static int cell = 1;
    private static int seaLevel = 63;
    private static boolean nether;
    private static final MutableBlockPos MP = new MutableBlockPos();
    private static final int[] TMP = new int[256];
    private static final float LX = -0.55F;
    private static final float LY = 0.63F;
    private static final float LZ = -0.55F;

    private MinimapData() {}

    static long key(int i, int j) {
        return (long) i << 32 ^ j & 4294967295L;
    }

    public static void touch(int i, int j) {
        TOUCHED.put(key(i >> 4, j >> 4), System.nanoTime());
    }

    public static void touchChunk(int i, int j) {
        TOUCHED.put(key(i, j), System.nanoTime());
    }

    public static void release() {
        for (MinimapData.Layer layer : new MinimapData.Layer[] {SURFACE, CAVES}) {
            layer.tiles.clear();
            layer.pixels = null;
            layer.size = 0;
            layer.slotKey = null;
            layer.slotVer = null;
            layer.slotRev = null;
            layer.slotDirty = null;
            layer.fullUpload = true;
        }

        TOUCHED.clear();
        lastLevel = null;
    }

    public static int sizeFor(float f) {
        return f <= 216.0F ? 512 : 1024;
    }

    public static float maxRadius(int i) {
        return i / 2.0F - 24.0F;
    }

    public static void update(
            Minecraft minecraft, Minimap minimap, MinimapData.Layer layer, float f, int i) {
        ClientLevel clientLevel = minecraft.level;
        LocalPlayer localPlayer = minecraft.player;
        if (clientLevel != null && localPlayer != null) {
            if (clientLevel != lastLevel) {
                lastLevel = clientLevel;
                SURFACE.reset();
                CAVES.reset();
                TOUCHED.clear();

                try {
                    seaLevel = clientLevel.getSeaLevel();
                } catch (Throwable throwable1) {
                    seaLevel = 63;
                }

                try {
                    nether = clientLevel.dimensionType().hasCeiling();
                } catch (Throwable throwable) {
                    nether = false;
                }
            }

            layer.ensure(sizeFor(f));
            readSettings(minimap);
            long l = System.nanoTime();
            long m = (long) (minimap.updateSpeed() * 250000.0F);
            int j = (int) Math.floor(localPlayer.getX()) >> 4;
            int k = (int) Math.floor(localPlayer.getZ()) >> 4;
            int n = Math.min(layer.slots() / 2 - 1, (int) Math.ceil(f / 16.0F) + 1);
            if (!TOUCHED.isEmpty()) {
                long o = System.nanoTime();
                Iterator<Map.Entry<Long, Long>> iterator = TOUCHED.entrySet().iterator();

                while (iterator.hasNext()) {
                    Map.Entry<Long, Long> entry = iterator.next();
                    if (o - (Long) entry.getValue() >= 60000000L) {
                        iterator.remove();
                        long q = (Long) entry.getKey();

                        for (MinimapData.Layer layer1 : new MinimapData.Layer[] {SURFACE, CAVES}) {
                            MinimapData.Tile tile = (MinimapData.Tile) layer1.tiles.get(q);
                            if (tile != null) {
                                tile.scannedAt = -2305843009213693952L;
                            }
                        }
                    }
                }
            }

            int[][] s = spiral(n);
            long p = System.nanoTime();
            int t = layer.slots();

            for (int[] u : s) {
                if (Math.max(Math.abs(u[0]), Math.abs(u[1])) <= n) {
                    int v = j + u[0];
                    int w = k + u[1];
                    long x = key(v, w);
                    int r = Math.floorMod(v, t) + Math.floorMod(w, t) * t;
                    MinimapData.Tile tile1 = (MinimapData.Tile) layer.tiles.get(x);
                    boolean bl = System.nanoTime() - l > m;
                    if (!bl
                            && (tile1 == null || stale(layer, tile1, i, p, u))
                            && clientLevel.hasChunk(v, w)) {
                        MinimapData.Tile tile2 = scan(clientLevel, layer, v, w, i);
                        if (tile2 != null) {
                            tile1 = tile2;
                        }
                    }

                    if (tile1 == null) {
                        if (layer.slotKey[r] != x) {
                            clearSlot(layer, r, x);
                        }
                    } else if (layer.slotKey[r] != x
                            || layer.slotVer[r] != tile1.version
                            || layer.slotRev[r] != composeRev) {
                        if (!bl) {
                            compose(layer, tile1, r);
                        } else if (layer.slotKey[r] != x) {
                            clearSlot(layer, r, x);
                        }
                    }
                }
            }
        }
    }

    private static boolean stale(
            MinimapData.Layer layer, MinimapData.Tile tile, int i, long l, int[] j) {
        if (layer.cave && Math.abs(tile.slice - i) >= 3) {
            return true;
        }

        long m = l - tile.scannedAt;
        int k = Math.max(Math.abs(j[0]), Math.abs(j[1]));
        return m > (k <= 2 ? 4000000000L : 25000000000L);
    }

    private static void readSettings(Minimap minimap) {
        biome = minimap.biomeColors();
        waterDepth = minimap.waterDepth();
        heightTint = minimap.heightTint();
        grid = minimap.chunkGrid();
        shading = minimap.heightShading();

        cell =
                switch (minimap.colorAccuracy()) {
                    case "2x2 Blocks" ->
                            2;
                    case "4x4 Blocks" ->
                            4;
                    case "Per Chunk" ->
                            16;
                    default -> 1;
                };
        int i =
                (biome ? 1 : 0)
                        | (waterDepth ? 2 : 0)
                        | (heightTint ? 4 : 0)
                        | (grid ? 8 : 0)
                        | cell << 4
                        | Math.round(shading * 100.0F) << 10;
        if (i != lastSettingsHash) {
            if (lastSettingsHash != 0 && (i & 1) != (lastSettingsHash & 1)) {
                for (MinimapData.Layer layer : new MinimapData.Layer[] {SURFACE, CAVES}) {
                    for (MinimapData.Tile tile : layer.tiles.values()) {
                        tile.scannedAt = -2305843009213693952L;
                    }
                }
            }

            lastSettingsHash = i;
            composeRev++;
        }
    }

    private static int[][] spiral(int i) {
        if (i == spiralR) {
            return spiral;
        }

        ArrayList<int[]> arrayList = new ArrayList<>();

        for (int j = -i; j <= i; j++) {
            for (int k = -i; k <= i; k++) {
                arrayList.add(new int[] {k, j});
            }
        }

        arrayList.sort(
                (l, m) -> Integer.compare(l[0] * l[0] + l[1] * l[1], m[0] * m[0] + m[1] * m[1]));
        spiral = arrayList.toArray(new int[0][]);
        spiralR = i;
        return spiral;
    }

    private static BlockState stateAt(
            LevelChunkSection[] levelChunkSections, int i, int j, int k, int l) {
        int m = k - i >> 4;
        if (m >= 0 && m < levelChunkSections.length) {
            LevelChunkSection levelChunkSection = levelChunkSections[m];
            return levelChunkSection != null && !levelChunkSection.hasOnlyAir()
                    ? levelChunkSection.getBlockState(j, k - i & 15, l)
                    : null;
        } else {
            return null;
        }
    }

    private static MinimapData.Tile scan(
            ClientLevel clientLevel, MinimapData.Layer layer, int i, int j, int k) {
        LevelChunk levelChunk;
        try {
            levelChunk = clientLevel.getChunk(i, j);
        } catch (Throwable throwable1) {
            return null;
        }

        if (levelChunk == null) {
            return null;
        }

        long l = key(i, j);
        MinimapData.Tile tile = (MinimapData.Tile) layer.tiles.get(l);
        if (tile == null) {
            tile = new MinimapData.Tile(i, j);
        }

        try {
            if (layer.cave) {
                scanCave(clientLevel, levelChunk, tile, k);
            } else {
                scanSurface(clientLevel, levelChunk, tile);
            }
        } catch (Throwable throwable) {
            return null;
        }

        tile.version++;
        tile.scannedAt = System.nanoTime();
        tile.slice = k;
        layer.tiles.put(l, tile);
        int m = layer.slots();
        int[][] n = new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int[] o : n) {
            int p = i + o[0];
            int q = j + o[1];
            int r = Math.floorMod(p, m) + Math.floorMod(q, m) * m;
            if (layer.slotKey[r] == key(p, q)) {
                layer.slotVer[r] = -1;
            }
        }

        return tile;
    }

    private static void scanSurface(
            ClientLevel clientLevel, LevelChunk levelChunk, MinimapData.Tile tile) {
        LevelChunkSection[] levelChunkSections = levelChunk.getSections();
        int i = levelChunk.getMinY();
        int j = tile.cx << 4;
        int k = tile.cz << 4;

        for (int l = 0; l < 16; l++) {
            for (int m = 0; m < 16; m++) {
                int n = l * 16 + m;
                int o = j + m;
                int p = k + l;
                int q = clientLevel.getHeight(Types.WORLD_SURFACE, o, p) - 1;
                tile.rgb[n] = 0;
                tile.depth[n] = 0;
                tile.wall[n] = 0;
                tile.h[n] = (short) q;
                if (q >= i) {
                    int r = 0;
                    int s = q;
                    int t = 0;
                    int u = q;

                    for (int v = 0; u >= i && v < 96; v++) {
                        BlockState blockState = stateAt(levelChunkSections, i, m, u, l);
                        if (blockState != null && !blockState.isAir()) {
                            MP.set(o, u, p);
                            if (MapColors.isWater(blockState)) {
                                if (r == 0) {
                                    s = u;
                                    tile.wcol[n] = MapColors.water(clientLevel, MP, biome);
                                }

                                if (++r >= 40) {
                                    break;
                                }
                            } else {
                                int w = MapColors.rgb(blockState, clientLevel, MP, biome);
                                if (w != 0) {
                                    t = w;
                                    if (r == 0) {
                                        s = u;
                                    }
                                    break;
                                }
                            }
                        }

                        u--;
                    }

                    if (t != 0 || r != 0) {
                        if (t == 0) {
                            t = 5918784;
                        }

                        tile.rgb[n] = t;
                        tile.depth[n] = (byte) Math.min(127, r);
                        tile.h[n] = (short) s;
                    }
                }
            }
        }
    }

    private static void scanCave(
            ClientLevel clientLevel, LevelChunk levelChunk, MinimapData.Tile tile, int i) {
        LevelChunkSection[] levelChunkSections = levelChunk.getSections();
        int j = levelChunk.getMinY();
        int k = tile.cx << 4;
        int l = tile.cz << 4;
        int m = i + 1;

        for (int n = 0; n < 16; n++) {
            for (int o = 0; o < 16; o++) {
                int p = n * 16 + o;
                int q = k + o;
                int r = l + n;
                tile.rgb[p] = 0;
                tile.depth[p] = 0;
                tile.wall[p] = 0;
                tile.h[p] = (short) m;
                BlockState blockState = stateAt(levelChunkSections, j, o, m, n);
                if (blockState != null && !blockState.isAir() && !MapColors.isWater(blockState)) {
                    MP.set(q, m, r);
                    int s = MapColors.rgb(blockState, clientLevel, MP, false);
                    if (s != 0) {
                        tile.rgb[p] = s;
                        tile.wall[p] = 1;
                        tile.h[p] = (short) (m + 2);
                        continue;
                    }
                }

                int w = 0;
                int t = m;

                for (int u = m; u >= j && u > m - 48; u--) {
                    BlockState blockState1 = stateAt(levelChunkSections, j, o, u, n);
                    if (blockState1 != null && !blockState1.isAir()) {
                        MP.set(q, u, r);
                        if (MapColors.isWater(blockState1)) {
                            if (w == 0) {
                                t = u;
                                tile.wcol[p] = MapColors.water(clientLevel, MP, biome);
                            }

                            if (++w >= 24) {
                                break;
                            }
                        } else {
                            int v = MapColors.rgb(blockState1, clientLevel, MP, biome);
                            if (v != 0) {
                                tile.rgb[p] = v;
                                tile.depth[p] = (byte) w;
                                tile.h[p] = (short) (w > 0 ? t : u);
                                break;
                            }
                        }
                    }
                }

                if (tile.rgb[p] == 0 && w > 0) {
                    tile.rgb[p] = 4210752;
                    tile.depth[p] = (byte) w;
                    tile.h[p] = (short) t;
                }
            }
        }
    }

    private static void clearSlot(MinimapData.Layer layer, int i, long l) {
        int j = layer.slots();
        int k = layer.size;
        int m = i % j << 4;
        int n = i / j << 4;
        ByteBuffer byteBuffer = layer.pixels;

        for (int o = 0; o < 16; o++) {
            int p = ((n + o) * k + m) * 4;

            for (int q = 0; q < 16; q++) {
                byteBuffer.putInt(p + q * 4, 0);
            }
        }

        layer.slotKey[i] = l;
        layer.slotVer[i] = -1;
        layer.slotRev[i] = composeRev;
        markDirty(layer, i);
    }

    private static void markDirty(MinimapData.Layer layer, int i) {
        if (!layer.slotDirty[i]) {
            layer.slotDirty[i] = true;
            layer.dirtyCount++;
        }
    }

    private static int heightAt(MinimapData.Layer layer, MinimapData.Tile tile, int i, int j) {
        if (i >= 0 && i < 16 && j >= 0 && j < 16) {
            return tile.h[j * 16 + i];
        }

        int k = tile.cx + (i < 0 ? -1 : (i > 15 ? 1 : 0));
        int l = tile.cz + (j < 0 ? -1 : (j > 15 ? 1 : 0));
        MinimapData.Tile tile1 = (MinimapData.Tile) layer.tiles.get(key(k, l));
        int m = Math.max(0, Math.min(15, i));
        int n = Math.max(0, Math.min(15, j));
        if (tile1 == null) {
            return tile.h[n * 16 + m];
        }

        int o = (j & 15) * 16 + (i & 15);
        return tile1.rgb[o] == 0 ? tile.h[n * 16 + m] : tile1.h[o];
    }

    private static boolean dryAt(MinimapData.Layer layer, MinimapData.Tile tile, int i, int j) {
        if (i >= 0 && i < 16 && j >= 0 && j < 16) {
            int n = j * 16 + i;
            return tile.rgb[n] != 0 && tile.depth[n] == 0;
        }

        int k = tile.cx + (i < 0 ? -1 : (i > 15 ? 1 : 0));
        int l = tile.cz + (j < 0 ? -1 : (j > 15 ? 1 : 0));
        MinimapData.Tile tile1 = (MinimapData.Tile) layer.tiles.get(key(k, l));
        if (tile1 == null) {
            return false;
        }

        int m = (j & 15) * 16 + (i & 15);
        return tile1.rgb[m] != 0 && tile1.depth[m] == 0;
    }

    private static void compose(MinimapData.Layer layer, MinimapData.Tile tile, int i) {
        boolean bl = layer.cave;
        float f = shading * 0.5F;

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                int l = j * 16 + k;
                int m = tile.rgb[l];
                if (m == 0) {
                    TMP[l] = 0;
                } else {
                    short s = tile.h[l];
                    byte b = tile.depth[l];
                    float g = 1.0F;
                    if (tile.wall[l] != 0) {
                        TMP[l] =
                                0xFF000000
                                        | MapColors.darken(MapColors.mix(m, 2763312, 0.55F), 0.42F);
                    } else {
                        if (b == 0 && f > 0.0F) {
                            float h =
                                    heightAt(layer, tile, k + 1, j)
                                            - heightAt(layer, tile, k - 1, j);
                            float n =
                                    heightAt(layer, tile, k, j + 1)
                                            - heightAt(layer, tile, k, j - 1);
                            float o = -h * f;
                            float p = -n * f;
                            float q = (float) (1.0 / Math.sqrt(o * o + 1.0F + p * p));
                            g = (o * -0.55F + 0.63F + p * -0.55F) * q / 0.63F;
                            g = Math.max(0.42F, Math.min(1.42F, g));
                        }

                        if (bl) {
                            int ba = Math.max(0, layer == CAVES ? tile.slice + 1 - s : 0);
                            g *= Math.max(0.45F, 1.0F - ba * 0.035F);
                        } else if (heightTint && !nether) {
                            g *= 1.0F + Math.max(-0.14F, Math.min(0.14F, (s - seaLevel) * 0.0022F));
                        }

                        int bb = MapColors.darken(m, g);
                        if (b > 0) {
                            int bd = tile.wcol[l] == 0 ? 4159204 : tile.wcol[l];
                            float bf = waterDepth ? (float) (1.0 - Math.exp(-b / 5.0)) : 0.65F;
                            bb = MapColors.mix(MapColors.darken(m, 0.9F), bd, 0.42F + 0.55F * bf);
                            bb = MapColors.darken(bb, 1.06F - 0.36F * bf);
                            if (dryAt(layer, tile, k + 1, j)
                                    || dryAt(layer, tile, k - 1, j)
                                    || dryAt(layer, tile, k, j + 1)
                                    || dryAt(layer, tile, k, j - 1)) {
                                bb = MapColors.mix(bb, 16777215, 0.16F);
                            }
                        }

                        TMP[l] = 0xFF000000 | bb;
                    }
                }
            }
        }

        if (cell > 1) {
            average(TMP, cell);
        }

        if (grid) {
            for (int u = 0; u < 16; u++) {
                if (TMP[u] >>> 24 != 0) {
                    TMP[u] = 0xFF000000 | MapColors.darken(TMP[u], 0.78F);
                }

                if (u > 0 && TMP[u * 16] >>> 24 != 0) {
                    TMP[u * 16] = 0xFF000000 | MapColors.darken(TMP[u * 16], 0.78F);
                }
            }
        }

        int v = layer.slots();
        int w = layer.size;
        int x = i % v << 4;
        int y = i / v << 4;
        ByteBuffer byteBuffer = layer.pixels;
        boolean bl1 = byteBuffer.order() == ByteOrder.LITTLE_ENDIAN;

        for (int z = 0; z < 16; z++) {
            int bc = ((y + z) * w + x) * 4;

            for (int be = 0; be < 16; be++) {
                int bg = TMP[z * 16 + be];
                int bh = bg >>> 24;
                int bi = bg >> 16 & 0xFF;
                int r = bg >> 8 & 0xFF;
                int t = bg & 0xFF;
                byteBuffer.putInt(
                        bc + be * 4,
                        bl1 ? bh << 24 | t << 16 | r << 8 | bi : bi << 24 | r << 16 | t << 8 | bh);
            }
        }

        layer.slotKey[i] = key(tile.cx, tile.cz);
        layer.slotVer[i] = tile.version;
        layer.slotRev[i] = composeRev;
        markDirty(layer, i);
    }

    private static void average(int[] i, int j) {
        int k = 0;

        while (k < 16) {
            for (int l = 0; l < 16; l += j) {
                long m = 0L;
                long n = 0L;
                long o = 0L;
                int p = 0;

                for (int q = k; q < k + j; q++) {
                    for (int r = l; r < l + j; r++) {
                        int s = i[q * 16 + r];
                        if (s >>> 24 != 0) {
                            m += s >> 16 & 0xFF;
                            n += s >> 8 & 0xFF;
                            o += s & 0xFF;
                            p++;
                        }
                    }
                }

                int t =
                        p == 0
                                ? 0
                                : 0xFF000000
                                        | (int) (m / p) << 16
                                        | (int) (n / p) << 8
                                        | (int) (o / p);
                if (p * 2 < j * j) {
                    t = 0;
                }

                for (int u = k; u < k + j; u++) {
                    for (int v = l; v < l + j; v++) {
                        i[u * 16 + v] = t;
                    }
                }
            }

            k += j;
        }
    }

    public static boolean underground(Minecraft minecraft) {
        if (nether) {
            return true;
        }

        try {
            LocalPlayer localPlayer = minecraft.player;
            ClientLevel clientLevel = minecraft.level;
            int i = (int) Math.floor(localPlayer.getX());
            int j = (int) Math.floor(localPlayer.getZ());
            int k = (int) Math.floor(localPlayer.getEyeY());
            int l = clientLevel.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, i, j);
            if (k >= l - 1) {
                return false;
            }

            int m = 0;

            for (int n = k + 1; n < Math.min(l, k + 24); n++) {
                BlockState blockState = clientLevel.getBlockState(MP.set(i, n, j));
                if (blockState != null && !blockState.isAir() && !MapColors.isWater(blockState)) {
                    m++;
                }

                if (m >= 3) {
                    return true;
                }
            }

            return false;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean inNether() {
        return nether;
    }

    public static final class Layer {
        final boolean cave;
        final Map<Long, MinimapData.Tile> tiles;
        int size;
        ByteBuffer pixels;
        long[] slotKey;
        int[] slotVer;
        int[] slotRev;
        boolean[] slotDirty;
        int dirtyCount;
        boolean fullUpload = true;
        public int image;
        public long imageVg;
        public int imageFlags = -1;
        public int imageSize;

        Layer(boolean bl) {
            this.cave = bl;
            final int i = bl ? 1200 : 3600;
            this.tiles =
                    new LinkedHashMap(256, 0.75F, true) {
                        @Override
                        protected boolean removeEldestEntry(Entry entry) {
                            return this.size() > i;
                        }
                    };
        }

        public int size() {
            return this.size;
        }

        public ByteBuffer pixels() {
            return this.pixels;
        }

        public boolean wantsFullUpload() {
            return this.fullUpload;
        }

        public int dirtyCount() {
            return this.dirtyCount;
        }

        int slots() {
            return this.size >> 4;
        }

        void ensure(int i) {
            if (this.size != i || this.pixels == null) {
                this.size = i;
                this.pixels = ByteBuffer.allocateDirect(i * i * 4).order(ByteOrder.nativeOrder());
                int j = i >> 4;
                this.slotKey = new long[j * j];
                Arrays.fill(this.slotKey, Long.MIN_VALUE);
                this.slotVer = new int[j * j];
                this.slotRev = new int[j * j];
                this.slotDirty = new boolean[j * j];
                this.dirtyCount = 0;
                this.fullUpload = true;
            }
        }

        public void forEachDirty(BiConsumer<Integer, Integer> biConsumer) {
            int i = this.slots();

            for (int j = 0; j < this.slotDirty.length; j++) {
                if (this.slotDirty[j]) {
                    this.slotDirty[j] = false;
                    biConsumer.accept(j % i << 4, j / i << 4);
                }
            }

            this.dirtyCount = 0;
        }

        public void uploaded() {
            if (this.slotDirty != null) {
                Arrays.fill(this.slotDirty, false);
            }

            this.dirtyCount = 0;
            this.fullUpload = false;
        }

        void reset() {
            this.tiles.clear();
            if (this.slotKey != null) {
                Arrays.fill(this.slotKey, Long.MIN_VALUE);
            }

            if (this.pixels != null) {
                for (int b = 0; b < this.pixels.capacity(); b += 4) {
                    this.pixels.putInt(b, 0);
                }
            }

            this.fullUpload = true;
        }
    }

    static final class Tile {
        final int cx;
        final int cz;
        final int[] rgb = new int[256];
        final int[] wcol = new int[256];
        final short[] h = new short[256];
        final byte[] depth = new byte[256];
        final byte[] wall = new byte[256];
        int version;
        long scannedAt;
        int slice;

        Tile(int i, int j) {
            this.cx = i;
            this.cz = j;
        }
    }
}
