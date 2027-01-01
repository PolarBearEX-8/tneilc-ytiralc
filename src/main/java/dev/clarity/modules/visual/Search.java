package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import dev.clarity.PerPacketEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.GLFW;
import dev.clarity.config.ClarityConfig;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.search.SearchRenderer;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class Search extends ModuleBase {
    private static Search instance;
    private static final int HARD_CAP = 60000;
    private final Map<ChunkPos, Search.ChunkScan> scans = new HashMap<>();
    private final Set<ChunkPos> dirty = Collections.synchronizedSet(new HashSet<>());
    private static final ExecutorService POOL =
            Executors.newFixedThreadPool(
                    Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1)),
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-search");
                        thread.setDaemon(true);
                        thread.setPriority(1);
                        return thread;
                    });
    private volatile Block[] targets = new Block[0];
    private volatile int[] colours = new int[0];
    private volatile boolean onlyVisible = false;
    private String targetSig = "";
    private volatile Search.Built built;
    private Future building;
    private volatile int resultsVersion = 0;
    private int builtFromVersion = -1;
    private int buildTimer = 0;
    private boolean keyWas = true;
    private final Consumer<EventPacketReceive> packetListener = this::onPacket;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;

    public static void shutdownPool() {
        try {
            POOL.shutdownNow();
        } catch (Throwable throwable) {
        }
    }

    public Search() {
        super("Search", "Visual");
        instance = this;
    }

    public static Search getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        PerPacketEvents.register(this.packetListener);
        WorldRenderEvent.register(this.renderListener);
        this.targetSig = "";
    }

    @Override
    public void onDisable() {
        PerPacketEvents.unregister(this.packetListener);
        WorldRenderEvent.unregister(this.renderListener);
        this.cancelAll();
        this.dirty.clear();
        this.built = null;
    }

    private void refreshTargets() {
        JsonObject jsonObject = ClarityConfig.getBlockColors("Search");
        ArrayList<Block> arrayList = new ArrayList<>();
        ArrayList<Integer> arrayList1 = new ArrayList<>();
        StringBuilder stringBuilder = new StringBuilder();

        for (String string : blockIds()) {
            try {
                String string3;
                if (string.contains(":")) {
                    string3 = string;
                } else {
                    String string2 = String.valueOf(string);
                    string3 = "minecraft:" + string2;
                }

                String string1 = string3;
                Block block = (Block) BuiltInRegistries.BLOCK.getValue(Identifier.parse(string1));
                if (block != null && block != Blocks.AIR && !arrayList.contains(block)) {
                    arrayList.add(block);
                    int i = colourFor(string, jsonObject);
                    arrayList1.add(i);
                    stringBuilder
                            .append(string1)
                            .append('=')
                            .append(Integer.toHexString(i))
                            .append(';');
                }
            } catch (Exception exception) {
            }
        }

        boolean bl = (Boolean) this.getSetting("Only Visible Blocks", false);
        stringBuilder.append(bl);
        if (!stringBuilder.toString().equals(this.targetSig)) {
            this.targetSig = stringBuilder.toString();
            this.targets = arrayList.toArray(new Block[0]);
            int[] j = new int[arrayList1.size()];

            for (int k = 0; k < j.length; k++) {
                j[k] = (Integer) arrayList1.get(k);
            }

            this.colours = j;
            this.onlyVisible = bl;
            this.cancelAll();
        }
    }

    private static List<String> blockIds() {
        ArrayList<String> arrayList = new ArrayList<>();

        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Search");
            JsonObject jsonObject1 =
                    jsonObject == null ? null : jsonObject.getAsJsonObject("values");
            JsonElement jsonElement = jsonObject1 == null ? null : jsonObject1.get("Blocks");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()) {
                        arrayList.add(jsonElement1.getAsString());
                    }
                }
            }
        } catch (Exception exception) {
        }

        return arrayList;
    }

    private static int colourFor(String string, JsonObject jsonObject) {
        String string1 = string.contains(":") ? string.split(":", 2)[1] : string;
        String string2 = null;
        if (jsonObject.has(string1)) {
            string2 = jsonObject.get(string1).getAsString();
        } else {
            String string3 = String.valueOf(string1);
            if (jsonObject.has("minecraft:" + string3)) {
                String string4 = String.valueOf(string1);
                string2 = jsonObject.get("minecraft:" + string4).getAsString();
            }
        }

        return string2 == null
                ? defaultColour(string1)
                : ThemeColors.resolveRgb(string2, defaultColour(string1), false) & 16777215;
    }

    public static int defaultColour(String string) {
        if (string.contains("diamond")) {
            return 6088432;
        } else if (string.contains("emerald")) {
            return 4055162;
        } else if (string.contains("ancient_debris") || string.contains("netherite")) {
            return 11561546;
        } else if (string.contains("gold")) {
            return 16765503;
        } else if (string.contains("iron")) {
            return 15251616;
        } else if (string.contains("copper")) {
            return 15237194;
        } else if (string.contains("redstone")) {
            return 16726843;
        } else if (string.contains("lapis")) {
            return 4156415;
        } else if (string.contains("coal")) {
            return 10132134;
        } else if (string.contains("quartz")) {
            return 15920870;
        } else if (string.contains("amethyst")) {
            return 11894015;
        } else if (string.contains("spawner")) {
            return 16732120;
        } else if (string.contains("portal")) {
            return 10509567;
        } else if (string.contains("chest") || string.contains("barrel")) {
            return 16757504;
        } else if (string.contains("shulker")) {
            return 11619327;
        } else {
            return ThemeColors.isEnabled() ? ThemeColors.getAccentRgb() & 16777215 : 16758062;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            this.pollKey(minecraft);
            this.refreshTargets();
            if (this.targets.length == 0) {
                if (!this.scans.isEmpty()) {
                    this.cancelAll();
                }

                this.built = null;
            } else {
                HashSet<ChunkPos> hashSet;
                synchronized (this.dirty) {
                    hashSet = new HashSet<>(this.dirty);
                    this.dirty.clear();
                }

                for (ChunkPos chunkPos : (Iterable<ChunkPos>) hashSet) {
                    Search.ChunkScan chunkScan = (Search.ChunkScan) this.scans.remove(chunkPos);
                    if (chunkScan != null) {
                        chunkScan.cancel();
                    }
                }

                int n = (Integer) minecraft.options.renderDistance().get();
                float f = (Float) this.getSetting("Max Distance", 0.0F);
                if (f > 1.0F) {
                    n = Math.min(n, (int) Math.ceil(f / 16.0F) + 1);
                }

                ChunkPos chunkPos2 = minecraft.player.chunkPosition();
                int i = n + 1;
                boolean bl =
                        this.scans
                                .entrySet()
                                .removeIf(
                                        entry -> {
                                            ChunkPos chunkPos4 = (ChunkPos) entry.getKey();
                                            boolean bl1 =
                                                    Math.abs(chunkPos4.x() - chunkPos2.x()) > i
                                                            || Math.abs(
                                                                            chunkPos4.z()
                                                                                    - chunkPos2.z())
                                                                    > i
                                                            || !minecraft.level.hasChunk(
                                                                    chunkPos4.x(), chunkPos4.z());
                                            if (bl1) {
                                                ((Search.ChunkScan) entry.getValue()).cancel();
                                            }

                                            return bl1;
                                        });
                if (bl) {
                    this.resultsVersion++;
                }

                int j = 0;

                for (int k = 0; k <= n && j < 48; k++) {
                    for (int l = -k; l <= k && j < 48; l++) {
                        for (int m = -k; m <= k && j < 48; m++) {
                            if (Math.max(Math.abs(l), Math.abs(m)) == k) {
                                ChunkPos chunkPos1 =
                                        new ChunkPos(chunkPos2.x() + l, chunkPos2.z() + m);
                                if (!this.scans.containsKey(chunkPos1)
                                        && minecraft.level.hasChunk(chunkPos1.x(), chunkPos1.z())) {
                                    Search.ChunkScan chunkScan1 =
                                            new Search.ChunkScan(
                                                    minecraft.level.getChunk(
                                                            chunkPos1.x(), chunkPos1.z()),
                                                    this.targets,
                                                    this.onlyVisible);
                                    this.scans.put(chunkPos1, chunkScan1);
                                    chunkScan1.start();
                                    j++;
                                }
                            }
                        }
                    }
                }

                if (++this.buildTimer >= 5 && (this.building == null || this.building.isDone())) {
                    this.buildTimer = 0;
                    int o = this.resultsVersion;

                    for (Search.ChunkScan chunkScan2 : this.scans.values()) {
                        o += chunkScan2.doneStamp;
                    }

                    if (o != this.builtFromVersion) {
                        this.builtFromVersion = o;
                        this.startBuild(minecraft, o);
                    }
                }
            }
        }
    }

    private void startBuild(Minecraft minecraft, int i) {
        ArrayList<Search.ChunkScan.Result> arrayList = new ArrayList<>();

        for (Search.ChunkScan chunkScan : this.scans.values()) {
            Search.ChunkScan.Result result = chunkScan.result;
            if (result != null && result.count > 0) {
                arrayList.add(result);
            }
        }

        BlockPos blockPos = minecraft.player.blockPosition();
        int[] l = this.colours;
        boolean bl1 = (Boolean) this.getSetting("Maximum Blocks", false);
        int j = Math.max(1, Math.min(60000, (Integer) this.getSetting("Max Block Count", 500)));
        float f = (Float) this.getSetting("Max Distance", 0.0F);
        boolean bl = (Boolean) this.getSetting("Merge Veins", true);
        int k =
                this.getSetting("Show Tracers", false)
                        ? Math.max(1, Math.min(64, (Integer) this.getSetting("Max Tracers", 16)))
                        : 0;
        this.building =
                POOL.submit(
                        () -> {
                            try {
                                this.built =
                                        build(arrayList, blockPos, l, bl1 ? j : 60000, f, bl, k, i);
                            } catch (Throwable throwable) {
                            }
                        });
    }

    private static Search.Built build(
            List<Search.ChunkScan.Result> list, BlockPos blockPos, int[] i, int j, float f, boolean bl, int k, int l) {
        int m = 0;

        for (Search.ChunkScan.Result result : (Iterable<Search.ChunkScan.Result>) list) {
            m += result.count;
        }

        long[] bb = new long[m];
        int[] bc = new int[m];
        int n = 0;
        double d = f > 1.0F ? (double) f * f : Double.MAX_VALUE;
        int o = blockPos.getX();
        int p = blockPos.getY();
        int q = blockPos.getZ();

        for (Search.ChunkScan.Result result1 : (Iterable<Search.ChunkScan.Result>) list) {
            for (int r = 0; r < result1.count; r++) {
                long s = result1.pos[r];
                int u = BlockPos.getX(s);
                int v = BlockPos.getY(s);
                int w = BlockPos.getZ(s);
                double e =
                        (double) (u - o) * (u - o)
                                + (double) (v - p) * (v - p)
                                + (double) (w - q) * (w - q);
                if (!(e > d)) {
                    bb[n] = s;
                    bc[n] = result1.block[r];
                    n++;
                }
            }
        }

        Integer[] integers = null;
        if (n > j || k > 0) {
            integers = new Integer[n];
            double[] g = new double[n];

            for (int be = 0; be < n; be++) {
                int bf = BlockPos.getX(bb[be]) - o;
                int t = BlockPos.getY(bb[be]) - p;
                int bj = BlockPos.getZ(bb[be]) - q;
                g[be] = (double) bf * bf + (double) t * t + (double) bj * bj;
                integers[be] = be;
            }

            Arrays.sort(integers, Comparator.comparingDouble(integer1 -> g[integer1]));
        }

        int bd = Math.min(n, j);
        HashMap<Long, Integer> hashMap = new HashMap<>(bd * 2);

        for (int bg = 0; bg < bd; bg++) {
            int bh = integers == null ? bg : integers[bg];
            hashMap.put(bb[bh], bc[bh]);
        }

        float[] h = new float[bd * 7];
        int bi = 0;
        int[][] bk =
                new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

        for (int bm = 0; bm < bd; bm++) {
            int bo = integers == null ? bm : integers[bm];
            int bq = BlockPos.getX(bb[bo]);
            int x = BlockPos.getY(bb[bo]);
            int y = BlockPos.getZ(bb[bo]);
            int z = 0;
            if (bl) {
                for (int ba = 0; ba < 6; ba++) {
                    Integer integer =
                            (Integer)
                                    hashMap.get(
                                            BlockPos.asLong(
                                                    bq + bk[ba][0], x + bk[ba][1], y + bk[ba][2]));
                    if (integer != null && integer == bc[bo]) {
                        z |= 1 << ba;
                    }
                }
            }

            int bt = bc[bo] < i.length ? i[bc[bo]] : 16758062;
            h[bi++] = bq - o;
            h[bi++] = x - p;
            h[bi++] = y - q;
            h[bi++] = (bt >> 16 & 0xFF) / 255.0F;
            h[bi++] = (bt >> 8 & 0xFF) / 255.0F;
            h[bi++] = (bt & 0xFF) / 255.0F;
            h[bi++] = z;
        }

        int bn = Math.min(k, bd);
        double[] bp = new double[bn * 4];

        for (int br = 0; br < bn; br++) {
            int bs = integers[br];
            bp[br * 4] = BlockPos.getX(bb[bs]) + 0.5;
            bp[br * 4 + 1] = BlockPos.getY(bb[bs]) + 0.5;
            bp[br * 4 + 2] = BlockPos.getZ(bb[bs]) + 0.5;
            bp[br * 4 + 3] = bc[bs] < i.length ? i[bc[bs]] : 1.6758062E7;
        }

        return new Search.Built(h, bd, l, o, p, q, bp);
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        Packet packet = eventPacketReceive.getPacket();
        if (packet
                instanceof
                ClientboundLevelChunkWithLightPacket clientboundLevelChunkWithLightPacket) {
            this.dirty.add(
                    new ChunkPos(
                            clientboundLevelChunkWithLightPacket.x(),
                            clientboundLevelChunkWithLightPacket.z()));
        } else if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            this.dirty.add(ChunkPos.containing(clientboundBlockUpdatePacket.getPos()));
        } else if (packet
                instanceof
                ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
            HashSet<ChunkPos> hashSet = new HashSet<>();
            clientboundSectionBlocksUpdatePacket.runUpdates(
                    (blockPos, blockState) -> hashSet.add(ChunkPos.containing(blockPos)));
            this.dirty.addAll(hashSet);
        }
    }

    private void cancelAll() {
        this.scans.values().forEach(Search.ChunkScan::cancel);
        this.scans.clear();
        this.resultsVersion++;
    }

    private void pollKey(Minecraft minecraft) {
        String string = (String) this.getSetting("Add Block Key", "NONE");
        boolean bl = false;
        if (minecraft.gui.screen() == null
                && string != null
                && !string.isEmpty()
                && !"NONE".equalsIgnoreCase(string)) {
            long l = minecraft.getWindow().handle();
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                bl = GLFW.glfwGetMouseButton(l, i) == 1;
            } else {
                int j = KeybindHandler.glfwKeyCode(string);
                bl = j != -1 && GLFW.glfwGetKey(l, j) == 1;
            }
        }

        if (bl
                && !this.keyWas
                && minecraft.hitResult instanceof BlockHitResult blockHitResult
                && minecraft.hitResult.getType() == Type.BLOCK) {
            Block block = minecraft.level.getBlockState(blockHitResult.getBlockPos()).getBlock();
            String string4 = BuiltInRegistries.BLOCK.getKey(block).getPath();
            boolean[] bl1 = new boolean[] {false};
            ClarityConfig.mutate(
                    jsonObject -> {
                        JsonObject jsonObject1 = jsonObject.getAsJsonObject("Search");
                        if (jsonObject1 == null) {
                            jsonObject1 = new JsonObject();
                            jsonObject.add("Search", jsonObject1);
                        }

                        JsonObject jsonObject2 = jsonObject1.getAsJsonObject("values");
                        if (jsonObject2 == null) {
                            jsonObject2 = new JsonObject();
                            jsonObject1.add("values", jsonObject2);
                        }

                        JsonArray jsonArray =
                                jsonObject2.has("Blocks") && jsonObject2.get("Blocks").isJsonArray()
                                        ? jsonObject2.getAsJsonArray("Blocks")
                                        : new JsonArray();
                        JsonArray jsonArray1 = new JsonArray();
                        boolean bl3 = false;

                        for (JsonElement jsonElement : jsonArray) {
                            String string8 = jsonElement.getAsString();
                            String string9 =
                                    string8.contains(":")
                                            ? string8.split(":", 2)[1]
                                            : string8;
                            if (string9.equals(string4)) {
                                bl3 = true;
                            } else {
                                jsonArray1.add(string8);
                            }
                        }

                        if (!bl3) {
                            jsonArray1.add(string4);
                            JsonObject jsonObject3 =
                                    jsonObject1.has("blockColors")
                                                    && jsonObject1.get("blockColors").isJsonObject()
                                            ? jsonObject1.getAsJsonObject("blockColors")
                                            : new JsonObject();
                            if (!jsonObject3.has(string4)) {
                                jsonObject3.addProperty(
                                        string4, String.format("#%06X", defaultColour(string4)));
                            }

                            jsonObject1.add("blockColors", jsonObject3);
                        }

                        jsonObject2.add("Blocks", jsonArray1);
                        bl1[0] = !bl3;
                    });
            String string1 = block.getName().getString();

            try {
                String string5 = "Search";
                String string6 = bl1[0] ? "Added " : "Removed ";
                String string3 = String.valueOf(string1);
                String string2 = String.valueOf(string6);
                Notifications.push(string5, string2 + string3, bl1[0]);
            } catch (Throwable throwable) {
            }
        }

        this.keyWas = bl;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        Search.Built builtx = this.built;
        if (builtx != null && builtx.count != 0 && this.targets.length != 0) {
            float g = (Float) this.getSetting("Max Distance", 0.0F);
            if (g <= 1.0F) {
                g =
                        ((Integer) Minecraft.getInstance().options.renderDistance().get())
                                        .intValue()
                                * 16.0F;
            }

            SearchRenderer.draw(
                    builtx.inst,
                    builtx.count,
                    builtx.version,
                    builtx.ax,
                    builtx.ay,
                    builtx.az,
                    new SearchRenderer.Look(
                            clamp((Float) this.getSetting("Fill Amount", 0.12F)),
                            clamp((Float) this.getSetting("Outline Amount", 0.95F)),
                            clamp((Float) this.getSetting("Glow Amount", 0.6F)),
                            clamp((Float) this.getSetting("See Through Walls", 0.35F)),
                            (Boolean) this.getSetting("Pulse", false),
                            g));
            if (builtx.tracers.length > 0) {
                HashMap<Integer, ArrayList<Vec3>> hashMap = new HashMap<>();

                for (int b = 0; b < builtx.tracers.length; b += 4) {
                    hashMap.computeIfAbsent(
                                    0xFF000000 | (int) builtx.tracers[b + 3],
                                    integer -> new ArrayList<>())
                            .add(
                                    new Vec3(
                                            builtx.tracers[b],
                                            builtx.tracers[b + 1],
                                            builtx.tracers[b + 2]));
                }

                float h = (Float) this.getSetting("Tracer Thickness", 2.0F);

                for (var entry : hashMap.entrySet()) {
                    ClarityRenderUtils.drawTracers(
                            poseStack, f, entry.getValue(), (Integer) entry.getKey(), h);
                }
            }
        }
    }

    private static float clamp(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }

    private record Built(
            float[] inst, int count, int version, int ax, int ay, int az, double[] tracers) {}

    private static final class ChunkScan {
        private final ChunkAccess chunk;
        private final Block[] targets;
        private final boolean onlyVisible;
        private volatile boolean cancelled;
        private Future future;
        volatile Search.ChunkScan.Result result;
        volatile int doneStamp = 0;
        private static int stampSeq = 1;

        ChunkScan(ChunkAccess chunkAccess, Block[] blocks, boolean bl) {
            this.chunk = chunkAccess;
            this.targets = blocks;
            this.onlyVisible = bl;
        }

        void start() {
            this.future = Search.POOL.submit(this::scan);
        }

        void cancel() {
            this.cancelled = true;
            if (this.future != null) {
                this.future.cancel(false);
            }
        }

        private int indexOf(Block block) {
            for (int i = 0; i < this.targets.length; i++) {
                if (this.targets[i] == block) {
                    return i;
                }
            }

            return -1;
        }

        private void scan() {
            try {
                LevelChunkSection[] levelChunkSections = this.chunk.getSections();
                int i = this.chunk.getPos().getMinBlockX();
                int j = this.chunk.getPos().getMinBlockZ();
                int k = this.chunk.getMinY();
                long[] l = new long[64];
                int[] m = new int[64];
                int n = 0;

                for (int o = 0; o < levelChunkSections.length && !this.cancelled; o++) {
                    LevelChunkSection levelChunkSection = levelChunkSections[o];
                    if (levelChunkSection != null
                            && !levelChunkSection.hasOnlyAir()
                            && levelChunkSection.maybeHas(
                                    blockState1 -> this.indexOf(blockState1.getBlock()) >= 0)) {
                        int p = k + o * 16;

                        for (int q = 0; q < 16; q++) {
                            for (int r = 0; r < 16; r++) {
                                for (int s = 0; s < 16; s++) {
                                    BlockState blockState =
                                            levelChunkSection.getBlockState(s, q, r);
                                    int t = this.indexOf(blockState.getBlock());
                                    if (t >= 0
                                            && (!this.onlyVisible
                                                    || exposed(levelChunkSections, o, s, q, r))) {
                                        if (n == l.length) {
                                            l = Arrays.copyOf(l, n * 2);
                                            m = Arrays.copyOf(m, n * 2);
                                        }

                                        l[n] = BlockPos.asLong(i + s, p + q, j + r);
                                        m[n] = t;
                                        n++;
                                    }
                                }
                            }
                        }
                    }
                }

                if (this.cancelled) {
                    return;
                }

                Search.ChunkScan.Result resultx = new Search.ChunkScan.Result();
                resultx.pos = l;
                resultx.block = m;
                resultx.count = n;
                this.result = resultx;
                synchronized (Search.ChunkScan.class) {
                    this.doneStamp = stampSeq++;
                }
            } catch (Throwable throwable) {
            }
        }

        private static boolean exposed(
                LevelChunkSection[] levelChunkSections, int i, int j, int k, int l) {
            return j != 0 && j != 15 && l != 0 && l != 15
                    ? air(levelChunkSections, i, j + 1, k, l)
                            || air(levelChunkSections, i, j - 1, k, l)
                            || air(levelChunkSections, i, j, k, l + 1)
                            || air(levelChunkSections, i, j, k, l - 1)
                            || air(levelChunkSections, i, j, k + 1, l)
                            || air(levelChunkSections, i, j, k - 1, l)
                    : true;
        }

        private static boolean air(
                LevelChunkSection[] levelChunkSections, int i, int j, int k, int l) {
            if (k < 0) {
                i--;
                k += 16;
            } else if (k > 15) {
                i++;
                k -= 16;
            }

            if (i >= 0 && i < levelChunkSections.length) {
                LevelChunkSection levelChunkSection = levelChunkSections[i];
                return levelChunkSection == null
                        || levelChunkSection.hasOnlyAir()
                        || levelChunkSection.getBlockState(j, k, l).isAir();
            } else {
                return true;
            }
        }

        static final class Result {
            long[] pos;
            int[] block;
            int count;
        }
    }
}
