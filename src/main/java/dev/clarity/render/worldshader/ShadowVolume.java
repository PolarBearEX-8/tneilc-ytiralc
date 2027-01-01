package dev.clarity.render.worldshader;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import dev.clarity.modules.visual.Spill;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class ShadowVolume {
    public static final int SX = 96;
    public static final int SY = 64;
    public static final int SZ = 96;
    private static final int COLS = 9216;
    private static final int BUDGET = 256;
    public static final int LEAF = 150;
    public static final int WATER = 105;
    private static final byte[] vox = new byte[589824];
    private static final float[] top = new float[9216];
    private static final int[] colTop = new int[9216];
    private static float topH = 64.0F;
    private static final long[] stamp = new long[9216];
    private static final boolean[] rowsStale = new boolean[9216];
    private static final int[] order = new int[9216];
    private static int originX;
    private static int originY;
    private static int originZ;
    private static boolean valid = false;
    private static boolean dirty = false;
    private static boolean sunDim = true;
    private static int cursor = 0;
    private static Level lastLevel;
    private static long lastUse = 0L;
    private static final long EMPTY = Long.MIN_VALUE;
    private static final long ZEROED = -9223372036854775807L;
    private static final ConcurrentLinkedQueue<Long> touched = new ConcurrentLinkedQueue<>();
    private static final IdentityHashMap<BlockState, Integer> MASKS = new IdentityHashMap<>();
    private static int tex = 0;
    private static int topTex = 0;
    private static ByteBuffer buf;
    private static FloatBuffer topBuf;

    private ShadowVolume() {}

    private static int d2(int i) {
        int j = i % 96 - 48;
        int k = i / 96 - 48;
        return j * j + k * k;
    }

    private static int idx(int i, int j, int k) {
        return (k * 64 + j) * 96 + i;
    }

    private static int wrap(int i, int j) {
        int k = i % j;
        return k < 0 ? k + j : k;
    }

    private static long key(int i, int j) {
        return (long) i << 32 ^ j & 4294967295L;
    }

    public static void touch(BlockPos blockPos) {
        if (valid && touched.size() < 4096) {
            touched.add(key(blockPos.getX(), blockPos.getZ()));
        }
    }

    public static void tick() {
        tick(256);
    }

    public static void tick(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            sunDim =
                    minecraft.level.dimension() != Level.NETHER
                            && minecraft.level.dimension() != Level.END;
            if (!sunDim && !Spill.wantsVolume()) {
                valid = false;
            } else {
                lastUse = System.nanoTime();
                if (minecraft.level != lastLevel) {
                    lastLevel = minecraft.level;
                    valid = false;
                    MASKS.clear();
                }

                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                int j = (int) Math.floor(vec3.x);
                int k = (int) Math.floor(vec3.y);
                int l = (int) Math.floor(vec3.z);
                if (!valid) {
                    Arrays.fill(stamp, Long.MIN_VALUE);
                    Arrays.fill(vox, (byte) 0);
                    Arrays.fill(top, -10000.0F);
                    Arrays.fill(colTop, Integer.MIN_VALUE);
                    Arrays.fill(rowsStale, false);
                    originY = k - 32;
                    touched.clear();
                    dirty = true;
                }

                originX = j - 48;
                originZ = l - 48;
                int m = k - 32;
                if (valid && Math.abs(m - originY) > 8) {
                    int n = m - originY;
                    if (Math.abs(n) >= 64) {
                        Arrays.fill(vox, (byte) 0);
                    } else {
                        int o = n > 0 ? originY + 64 : m;
                        int p = n > 0 ? m + 64 : originY;

                        for (int q = o; q < p; q++) {
                            int r = wrap(q, 64);

                            for (int s = 0; s < 96; s++) {
                                Arrays.fill(vox, idx(0, r, s), idx(0, r, s) + 96, (byte) 0);
                            }
                        }
                    }

                    originY = m;
                    Arrays.fill(rowsStale, true);
                    dirty = true;
                }

                valid = true;
                ClientLevel clientLevel = minecraft.level;
                int bb = 0;

                Long long1;
                while ((long1 = (Long) touched.poll()) != null && bb < 512) {
                    int bc = (int) (long1 >> 32);
                    int bf = (int) long1.longValue();
                    if (bc >= originX && bf >= originZ && bc < originX + 96 && bf < originZ + 96) {
                        fillColumn(clientLevel, bc, bf);
                        bb++;
                    }
                }

                for (int bd = 0; bd < 9216; bd++) {
                    int bg = order[bd];
                    int bh = bg % 96;
                    int t = bg / 96;
                    int u = originX + bh;
                    int v = originZ + t;
                    int w = wrap(u, 96);
                    int x = wrap(v, 96);
                    long y = stamp[x * 96 + w];
                    long z = key(u, v);
                    if (y == z) {
                        if (rowsStale[x * 96 + w] && bb < 256) {
                            fillColumn(clientLevel, u, v);
                            bb++;
                        }
                    } else if (bb < 256) {
                        fillColumn(clientLevel, u, v);
                        bb++;
                    } else if (y != -9223372036854775807L) {
                        for (int ba = 0; ba < 64; ba++) {
                            vox[idx(w, ba, x)] = 0;
                        }

                        top[x * 96 + w] = -10000.0F;
                        colTop[x * 96 + w] = Integer.MIN_VALUE;
                        stamp[x * 96 + w] = -9223372036854775807L;
                        dirty = true;
                    }
                }

                for (int be = 0; be < 9216 && bb < i; be++) {
                    cursor = (cursor + 1) % 9216;
                    fillColumn(clientLevel, originX + cursor % 96, originZ + cursor / 96);
                    bb++;
                }
            }
        } else {
            valid = false;
        }
    }

    private static void fillColumn(Level level, int i, int j) {
        int k = wrap(i, 96);
        int l = wrap(j, 96);
        LevelChunk levelChunk = level.getChunk(i >> 4, j >> 4);
        LevelChunkSection[] levelChunkSections = levelChunk.getSections();
        int m = levelChunk.getMinY();
        int n = i & 15;
        int o = j & 15;
        int p = Integer.MIN_VALUE;

        for (int q = 0; q < 64; q++) {
            int r = originY + q;
            int s = r - m >> 4;
            int t = 0;
            if (s >= 0 && s < levelChunkSections.length) {
                LevelChunkSection levelChunkSection = levelChunkSections[s];
                if (levelChunkSection != null && !levelChunkSection.hasOnlyAir()) {
                    t = maskOf(levelChunkSection.getBlockState(n, r & 15, o));
                }
            }

            int u = idx(k, wrap(r, 64), l);
            if (vox[u] != (byte) t) {
                vox[u] = (byte) t;
                dirty = true;
            }

            if (t != 0 && t != 105) {
                p = r + 1;
            }
        }

        colTop[l * 96 + k] = p;
        float f = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, i, j);
        if (top[l * 96 + k] != f) {
            top[l * 96 + k] = f;
            dirty = true;
        }

        stamp[l * 96 + k] = key(i, j);
        rowsStale[l * 96 + k] = false;
    }

    private static int maskOf(BlockState blockState) {
        if (blockState.isAir()) {
            return 0;
        }

        Integer integer = (Integer) MASKS.get(blockState);
        if (integer != null) {
            return integer;
        }

        int i = 0;

        try {
            if (blockState.getBlock() instanceof LeavesBlock) {
                i = 150;
            } else if (blockState.getBlock() instanceof LiquidBlock
                    && blockState.getFluidState().is(FluidTags.WATER)) {
                i = 105;
            } else if (blockState.canOcclude()) {
                VoxelShape voxelShape =
                        blockState.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                if (!voxelShape.isEmpty()) {
                    List<AABB> list = voxelShape.toAabbs();

                    for (int j = 0; j < 8; j++) {
                        double d = (j & 1) != 0 ? 0.75 : 0.25;
                        double e = (j & 2) != 0 ? 0.75 : 0.25;
                        double f = (j & 4) != 0 ? 0.75 : 0.25;

                        for (AABB aABB : (Iterable<AABB>) list) {
                            if (aABB.contains(d, e, f)) {
                                i |= 1 << j;
                                break;
                            }
                        }
                    }

                    if (i == 150 || i == 105) {
                        i = 255;
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        MASKS.put(blockState, i);
        return i;
    }

    public static float[] info() {
        return sunDim ? anyInfo() : null;
    }

    public static float[] anyInfo() {
        if (valid && System.nanoTime() - lastUse <= 2000000000L) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            return new float[] {
                (float) (originX - vec3.x),
                (float) (originY - vec3.y),
                (float) (originZ - vec3.z),
                wrap(originX, 96),
                wrap(originY, 64),
                wrap(originZ, 96),
                originY,
                topH
            };
        } else {
            return null;
        }
    }

    public static int topTexture() {
        return valid ? topTex : 0;
    }

    public static int texture() {
        if (!valid) {
            return 0;
        }

        if (tex != 0 && !dirty) {
            return tex;
        }

        if (buf == null) {
            buf = MemoryUtil.memAlloc(vox.length);
            topBuf = MemoryUtil.memAllocFloat(9216);
        }

        buf.clear();
        buf.put(vox).flip();
        topBuf.clear();
        topBuf.put(top).flip();
        int i = Integer.MIN_VALUE;

        for (int j : colTop) {
            if (j > i) {
                i = j;
            }
        }

        topH = i == Integer.MIN_VALUE ? 0.0F : Math.max(0.0F, Math.min(64, i - originY));
        int n = GL11.glGetInteger(35055);
        int o = GL11.glGetInteger(3314);
        int p = GL11.glGetInteger(3316);
        int q = GL11.glGetInteger(3315);
        int k = GL11.glGetInteger(3317);
        int l = GL11.glGetInteger(32878);
        int m = GL11.glGetInteger(32877);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 1);
        GL11.glPixelStorei(32878, 0);
        GL11.glPixelStorei(32877, 0);
        GlStateManager._activeTexture(33990);
        boolean bl = tex == 0;
        if (bl) {
            tex = GL11.glGenTextures();
        }

        GL11.glBindTexture(32879, tex);
        if (bl) {
            GL11.glTexParameteri(32879, 10241, 9728);
            GL11.glTexParameteri(32879, 10240, 9728);
            GL11.glTexParameteri(32879, 33085, 0);
            GL12.glTexImage3D(32879, 0, 33330, 96, 64, 96, 0, 36244, 5121, buf);
        } else {
            GL12.glTexSubImage3D(32879, 0, 0, 0, 0, 96, 64, 96, 36244, 5121, buf);
        }

        GlStateManager._activeTexture(33988);
        boolean bl1 = topTex == 0;
        if (bl1) {
            topTex = GL11.glGenTextures();
        }

        GlStateManager._bindTexture(topTex);
        if (bl1) {
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 33326, 96, 96, 0, 6403, 5126, topBuf);
        } else {
            GL11.glTexSubImage2D(3553, 0, 0, 0, 96, 96, 6403, 5126, topBuf);
        }

        GL11.glPixelStorei(3314, o);
        GL11.glPixelStorei(3316, p);
        GL11.glPixelStorei(3315, q);
        GL11.glPixelStorei(3317, k);
        GL11.glPixelStorei(32878, l);
        GL11.glPixelStorei(32877, m);
        GL15.glBindBuffer(35052, n);
        dirty = false;
        return tex;
    }

    public static void close() {
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
            tex = 0;
        }

        if (topTex != 0) {
            GL11.glDeleteTextures(topTex);
            topTex = 0;
        }

        if (buf != null) {
            MemoryUtil.memFree(buf);
            buf = null;
            MemoryUtil.memFree(topBuf);
            topBuf = null;
        }

        valid = false;
    }

    static {
        Integer[] integers = new Integer[9216];

        for (int i = 0; i < 9216; i++) {
            integers[i] = i;
        }

        Arrays.sort(integers, (integer, integer1) -> Integer.compare(d2(integer), d2(integer1)));

        for (int j = 0; j < 9216; j++) {
            order[j] = integers[j];
        }
    }
}
