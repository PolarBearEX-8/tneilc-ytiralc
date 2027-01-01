package dev.clarity.render.world;

import dev.clarity.render.Shader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class GrassField {
    private static final int INST_PER_ROW = 256;
    private static final int INDEX_W = 1024;
    private static final int MAX_INST = 24576;
    private static final int KIND_MEADOW = 0;
    private static final int KIND_SHORT = 1;
    private static final int KIND_TALL = 2;
    private static final Map<Long, GrassField.Sec> secs = new HashMap<>();
    private static boolean layoutDirty = true;
    private static int originX = Integer.MIN_VALUE;
    private static int originY;
    private static int originZ;
    private static int instTex;
    private static int indexTex;
    private static int instRows;
    private static int indexRows;
    private static FloatBuffer instBuf;
    private static FloatBuffer indexBuf;
    private static int total;
    private static ClientLevel lastLevel;
    private static boolean maybeHasWorks = true;
    private static final float[] pushA = new float[96];
    private static final float[] pushB = new float[96];
    private static int pushN;
    private static final float[][] prints = new float[40][];
    private static int printHead;
    private static final Map<Integer, double[]> lastStep = new HashMap<>();
    private static final MutableBlockPos P = new MutableBlockPos();
    private static final MutableBlockPos Q = new MutableBlockPos();

    private GrassField() {}

    public static void clear() {
        secs.clear();
        layoutDirty = true;
        total = 0;
        lastStep.clear();
        Arrays.fill(prints, null);
    }

    private static long key(int i, int j, int k) {
        return (long) (i & 4194303) << 42 | (long) (k & 4194303) << 20 | j & 1048575;
    }

    public static boolean canDraw() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            try {
                if (!minecraft
                        .gameRenderer
                        .mainCamera()
                        .getFogType()
                        .toString()
                        .contains("NONE")) {
                    return false;
                }
            } catch (Throwable throwable) {
            }

            return true;
        } else {
            return false;
        }
    }

    public static void render(
            float f,
            float g,
            float h,
            boolean bl,
            boolean bl1,
            double d,
            float i,
            float j,
            float k,
            float l,
            float[] m,
            float n) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if (clientLevel != null && minecraft.player != null) {
            if (clientLevel != lastLevel) {
                clear();
                lastLevel = clientLevel;
            }

            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int o = (int) Math.ceil(f);
            int p = (int) Math.floor(vec3.x) >> 4;
            int q = (int) Math.floor(vec3.y) >> 4;
            int r = (int) Math.floor(vec3.z) >> 4;
            int s = (o >> 4) + 1;
            long t = System.nanoTime();
            Iterator<Map.Entry<Long, GrassField.Sec>> iterator = secs.entrySet().iterator();

            while (iterator.hasNext()) {
                GrassField.Sec sec = (GrassField.Sec) (iterator.next()).getValue();
                if (secDist(sec.sx, sec.sy, sec.sz, vec3) > o + 20) {
                    iterator.remove();
                    layoutDirty = true;
                }
            }

            long bo = t + 1200000L;
            ArrayList<int[]> arrayList = new ArrayList<>();
            ArrayList<GrassField.Sec> arrayList1 = new ArrayList<>();

            for (int u = -s; u <= s; u++) {
                for (int v = -s; v <= s; v++) {
                    for (int w = -s; w <= s; w++) {
                        int x = p + u;
                        int y = q + w;
                        int z = r + v;
                        double e = secDist(x, y, z, vec3);
                        if (!(e > o + 12)) {
                            GrassField.Sec sec2 = (GrassField.Sec) secs.get(key(x, y, z));
                            if (sec2 == null) {
                                arrayList.add(new int[] {x, y, z, (int) e});
                            } else {
                                sec2.overdue =
                                        (t - sec2.scannedAt)
                                                / (e < 14.0 ? 2.5E8 : (e < 28.0 ? 1.0E9 : 3.0E9));
                                if (sec2.overdue > 1.0) {
                                    arrayList1.add(sec2);
                                }
                            }
                        }
                    }
                }
            }

            arrayList.sort((ch, ci) -> Integer.compare(ch[3], ci[3]));

            for (int[] bq : (Iterable<int[]>) arrayList) {
                if (System.nanoTime() > bo) {
                    break;
                }

                GrassField.Sec sec5 = new GrassField.Sec(bq[0], bq[1], bq[2]);
                scan(clientLevel, sec5, bl);
                secs.put(key(bq[0], bq[1], bq[2]), sec5);
                layoutDirty = true;
            }

            arrayList1.sort((sec7, sec8) -> Double.compare(sec8.overdue, sec7.overdue));

            for (GrassField.Sec sec4 : (Iterable<GrassField.Sec>) arrayList1) {
                if (System.nanoTime() > bo + 600000L) {
                    break;
                }

                int bs = sec4.n;
                float[] bu = sec4.data;
                int[] bv = sec4.pos;
                scan(clientLevel, sec4, bl);
                if (bs != sec4.n
                        || !Arrays.equals(bu, 0, bs * 5, sec4.data, 0, sec4.n * 5)
                        || !Arrays.equals(bv, 0, bs * 3, sec4.pos, 0, sec4.n * 3)) {
                    layoutDirty = true;
                }
            }

            int bp = (int) Math.floor(vec3.x / 256.0) * 256;
            int br = (int) Math.floor(vec3.y / 256.0) * 256;
            int bt = (int) Math.floor(vec3.z / 256.0) * 256;
            if (bp != originX || br != originY || bt != originZ) {
                originX = bp;
                originY = br;
                originZ = bt;
                layoutDirty = true;
            }

            if (layoutDirty) {
                upload(vec3);
            }

            if (total != 0) {
                Matrix4f matrix4f = new Matrix4f();
                if (SkyShaderRenderer.levelViewProjection(matrix4f)) {
                    FrustumIntersection frustumIntersection = new FrustumIntersection(matrix4f);
                    ArrayList<GrassField.Sec> arrayList2 = new ArrayList<>();

                    for (GrassField.Sec sec1 : secs.values()) {
                        if (sec1.up != 0) {
                            float by = (float) (sec1.sx * 16 - vec3.x);
                            float ba = (float) (sec1.sy * 16 - vec3.y);
                            float bb = (float) (sec1.sz * 16 - vec3.z);
                            if (!(secDist(sec1.sx, sec1.sy, sec1.sz, vec3) > o + 12)
                                    && frustumIntersection.testAab(
                                            by - 2.0F,
                                            ba,
                                            bb - 2.0F,
                                            by + 18.0F,
                                            ba + 18.0F,
                                            bb + 18.0F)) {
                                arrayList2.add(sec1);
                            }
                        }
                    }

                    if (!arrayList2.isEmpty()) {
                        arrayList2.sort(
                                (sec7, sec8) ->
                                        Double.compare(
                                                secDist(sec7.sx, sec7.sy, sec7.sz, vec3),
                                                secDist(sec8.sx, sec8.sy, sec8.sz, vec3)));
                        int[] bw = new int[3];

                        for (GrassField.Sec sec6 :
                                (Iterable<GrassField.Sec>) arrayList2) {
                            for (int ca = 0; ca < sec6.up; ca++) {
                                bw[sec6.kinds[ca]]++;
                            }
                        }

                        int[] bx = new int[] {0, bw[0], bw[0] + bw[1]};
                        int bz = bw[0] + bw[1] + bw[2];
                        if (bz != 0) {
                            int cb = (bz + 1024 - 1) / 1024;
                            if (indexBuf == null || indexBuf.capacity() < cb * 1024) {
                                if (indexBuf != null) {
                                    MemoryUtil.memFree(indexBuf);
                                }

                                indexBuf = MemoryUtil.memAllocFloat(Math.max(cb, 4) * 1024);
                            }

                            int[] cc = (int[]) bx.clone();

                            for (GrassField.Sec sec3 :
                                    (Iterable<GrassField.Sec>) arrayList2) {
                                for (int bc = 0; bc < sec3.up; bc++) {
                                    indexBuf.put((int) (cc[sec3.kinds[bc]]++), sec3.base + bc);
                                }
                            }

                            indexBuf.limit(cb * 1024).position(0);
                            if (indexTex == 0 || cb > indexRows) {
                                indexRows = Math.max(cb, indexRows);
                                indexTex = texture(indexTex, 33326, 6403, 1024, indexRows, null);
                            }

                            texture(indexTex, -1, 6403, 1024, cb, indexBuf);
                            indexBuf.clear();
                            pushers(clientLevel, vec3, o, d);
                            float cd = Math.max(0.25F, Math.min(2.0F, g));
                            int[] ce =
                                    new int[] {
                                        Math.round(12.0F * cd),
                                        Math.round(22.0F * cd),
                                        Math.round(26.0F * cd)
                                    };
                            int[][] cf = new int[3][];

                            for (int bd = 0; bd < 3; bd++) {
                                cf[bd] = new int[] {ce[bd] * 15, bd != 0 && !bl1 ? 0 : bw[bd]};
                            }

                            float cg = 70.0F;

                            try {
                                cg = ((Integer) minecraft.options.fov().get()).floatValue();
                            } catch (Throwable throwable) {
                            }

                            int be = Math.max(1, minecraft.getWindow().getHeight());
                            float bf = (float) (2.0 * Math.tan(Math.toRadians(cg) * 0.5) / be);
                            float[] bg = ring(f);
                            float bh = (float) (originX - vec3.x);
                            float bi = (float) (originY - vec3.y);
                            float bj = (float) (originZ - vec3.z);
                            float bk = (float) (vec3.x - Math.floor(vec3.x / 1024.0) * 1024.0);
                            float bm = (float) (vec3.y - Math.floor(vec3.y / 1024.0) * 1024.0);
                            float bn = (float) (vec3.z - Math.floor(vec3.z / 1024.0) * 1024.0);
                            WorldFx.drawProcedural(
                                    "grass",
                                    new int[] {instTex, indexTex},
                                    shader -> {
                                        shader.setUniform1i("uInst", 0);
                                        shader.setUniform1i("uIndex", 1);
                                        shader.setUniform3f("uOrigin", bh, bi, bj);
                                        shader.setUniform3f("uCamW", bk, bm, bn);
                                        shader.setUniform4f("uWind", i, j, k, l);
                                        shader.setUniform1f("uTime", (float) (d % 3600.0));
                                        shader.setUniform2f("uFade", bg[0], bg[1]);
                                        shader.setUniform1f("uHeightK", h);
                                        shader.setUniform1f("uPixK", bf);
                                        shader.setUniform1i("uPushN", pushN);
                                        shader.setUniform4fv("uPushA", pushA);
                                        shader.setUniform4fv("uPushB", pushB);
                                        shader.setUniform3f("uSun", m[0], m[1], m[2]);
                                        shader.setUniform1f("uDay", n);
                                    },
                                    cf,
                                    (shader, integer) -> {
                                        shader.setUniform1i("uIndexBase", bx[integer]);
                                        shader.setUniform1i("uBlades", ce[integer]);
                                    });
                        }
                    }
                }
            }
        }
    }

    public static float[] ring(float f) {
        return new float[] {Math.max(4.0F, f - 8.0F), Math.max(6.0F, f - 1.0F)};
    }

    private static double secDist(int i, int j, int k, Vec3 vec3) {
        double d = Math.max(Math.max(i * 16 - vec3.x, vec3.x - (i * 16 + 16)), 0.0);
        double e = Math.max(Math.max(j * 16 - vec3.y, vec3.y - (j * 16 + 16)), 0.0);
        double f = Math.max(Math.max(k * 16 - vec3.z, vec3.z - (k * 16 + 16)), 0.0);
        return Math.sqrt(d * d + e * e + f * f);
    }

    private static void scan(ClientLevel clientLevel, GrassField.Sec sec, boolean bl) {
        sec.n = 0;
        sec.scannedAt = System.nanoTime();

        LevelChunkSection levelChunkSection;
        try {
            LevelChunk levelChunk = clientLevel.getChunk(sec.sx, sec.sz);
            int i = levelChunk.getSectionIndexFromSectionY(sec.sy);
            if (i < 0 || i >= levelChunk.getSections().length) {
                return;
            }

            levelChunkSection = levelChunk.getSection(i);
            if (levelChunkSection == null || levelChunkSection.hasOnlyAir()) {
                return;
            }

            if (maybeHasWorks) {
                try {
                    if (!levelChunkSection.maybeHas(
                            blockState2 ->
                                    blockState2.is(Blocks.GRASS_BLOCK)
                                            || blockState2.is(Blocks.SHORT_GRASS)
                                            || blockState2.is(Blocks.TALL_GRASS))) {
                        LevelChunkSection levelChunkSection1 =
                                i + 1 < levelChunk.getSections().length
                                        ? levelChunk.getSection(i + 1)
                                        : null;
                        if (levelChunkSection1 == null
                                || levelChunkSection1.hasOnlyAir()
                                || !levelChunkSection1.maybeHas(
                                        blockState2 ->
                                                blockState2.is(Blocks.SHORT_GRASS)
                                                        || blockState2.is(Blocks.TALL_GRASS))) {
                            return;
                        }
                    }
                } catch (Throwable throwable2) {
                    maybeHasWorks = false;
                }
            }
        } catch (Throwable throwable3) {
            return;
        }

        float[] f = new float[320];
        int[] z = new int[192];
        byte[] c = new byte[64];
        int j = 0;
        int k = sec.sx * 16;
        int l = sec.sy * 16;
        int m = sec.sz * 16;

        for (int n = 0; n < 16; n++) {
            for (int o = 0; o < 16; o++) {
                for (int p = 0; p < 16; p++) {
                    BlockState blockState = levelChunkSection.getBlockState(p, n, o);
                    if (!blockState.isAir()
                            && !blockState.is(Blocks.SHORT_GRASS)
                            && !blockState.is(Blocks.TALL_GRASS)) {
                        BlockState blockState1 =
                                n < 15
                                        ? levelChunkSection.getBlockState(p, n + 1, o)
                                        : clientLevel.getBlockState(P.set(k + p, l + n + 1, m + o));
                        byte b;
                        if (blockState1.is(Blocks.SHORT_GRASS)) {
                            b = 1;
                        } else if (blockState1.is(Blocks.TALL_GRASS)) {
                            b = 2;
                        } else {
                            if (!bl || !blockState1.isAir() || !blockState.is(Blocks.GRASS_BLOCK)) {
                                continue;
                            }

                            b = 0;
                        }

                        int q = k + p;
                        int r = l + n;
                        int s = m + o;
                        int t = sides(clientLevel, q, r + 1, s);
                        if (b != 0) {
                            t |= sides(clientLevel, q, r + 2, s);
                        }

                        boolean bl1 =
                                b == 2
                                        ? !solid(clientLevel, q, r + 3, s)
                                        : !solid(clientLevel, q, r + 2, s);
                        P.set(q, r + 1, s);
                        int u = 15;
                        int v = 0;

                        try {
                            u = clientLevel.getBrightness(LightLayer.SKY, P);
                            v = clientLevel.getBrightness(LightLayer.BLOCK, P);
                        } catch (Throwable throwable1) {
                        }

                        int w = 7979098;

                        try {
                            w = BiomeColors.getAverageGrassColor(clientLevel, Q.set(q, r, s));
                        } catch (Throwable throwable) {
                        }

                        if (j == c.length) {
                            f = Arrays.copyOf(f, f.length * 2);
                            z = Arrays.copyOf(z, z.length * 2);
                            c = Arrays.copyOf(c, c.length * 2);
                        }

                        int x = j * 5;
                        z[j * 3] = q;
                        z[j * 3 + 1] = r + 1;
                        z[j * 3 + 2] = s;
                        f[x] = b | t << 2 | (u & 15) << 6 | (v & 15) << 10 | (bl1 ? 1 : 0) << 14;
                        f[x + 1] = (w >> 16 & 0xFF) / 255.0F;
                        f[x + 2] = (w >> 8 & 0xFF) / 255.0F;
                        f[x + 3] = (w & 0xFF) / 255.0F;
                        long y = q * 73856093L ^ r * 19349663L ^ s * 83492791L;
                        f[x + 4] = (float) ((y & 16777215L) / 1.6777216E7);
                        c[j] = (byte) b;
                        j++;
                    }
                }
            }
        }

        sec.data = f;
        sec.pos = z;
        sec.kinds = c;
        sec.n = j;
    }

    private static int sides(ClientLevel clientLevel, int i, int j, int k) {
        return (solid(clientLevel, i + 1, j, k) ? 1 : 0)
                | (solid(clientLevel, i - 1, j, k) ? 2 : 0)
                | (solid(clientLevel, i, j, k + 1) ? 4 : 0)
                | (solid(clientLevel, i, j, k - 1) ? 8 : 0);
    }

    private static boolean solid(ClientLevel clientLevel, int i, int j, int k) {
        try {
            Q.set(i, j, k);
            BlockState blockState = clientLevel.getBlockState(Q);
            return !blockState.isAir() && !blockState.getCollisionShape(clientLevel, Q).isEmpty();
        } catch (Throwable throwable) {
            return true;
        }
    }

    private static void upload(Vec3 vec3) {
        layoutDirty = false;
        int i = 0;

        for (GrassField.Sec sec : secs.values()) {
            i += sec.n;
            sec.up = 0;
        }

        i = Math.min(i, 24576);
        total = i;
        if (i != 0) {
            int p = (i + 256 - 1) / 256;
            short s = 512;
            if (instBuf == null || instBuf.capacity() < p * s * 4) {
                if (instBuf != null) {
                    MemoryUtil.memFree(instBuf);
                }

                instBuf = MemoryUtil.memAllocFloat(Math.max(p, 8) * s * 4);
            }

            ArrayList<GrassField.Sec> arrayList = new ArrayList<>(secs.values());
            arrayList.sort(
                    (sec2, sec3) ->
                            Double.compare(
                                    secDist(sec2.sx, sec2.sy, sec2.sz, vec3),
                                    secDist(sec3.sx, sec3.sy, sec3.sz, vec3)));
            int j = 0;

            for (GrassField.Sec sec1 : (Iterable<GrassField.Sec>) arrayList) {
                int k = Math.min(sec1.n, 24576 - j);
                sec1.base = j;
                sec1.up = k;

                for (int l = 0; l < k; l++) {
                    int m = l * 5;
                    int n = (j + l) * 8;
                    instBuf.put(n, sec1.pos[l * 3] - originX);
                    instBuf.put(n + 1, sec1.pos[l * 3 + 1] - originY);
                    instBuf.put(n + 2, sec1.pos[l * 3 + 2] - originZ);

                    for (int o = 0; o < 5; o++) {
                        instBuf.put(n + 3 + o, sec1.data[m + o]);
                    }
                }

                j += k;
            }

            instBuf.limit(p * s * 4).position(0);
            if (instTex == 0 || p > instRows) {
                instRows = Math.max(p, instRows);
                instTex = texture(instTex, 34836, 6408, s, instRows, null);
            }

            texture(instTex, -1, 6408, s, p, instBuf);
            instBuf.clear();
        }
    }

    private static int texture(int i, int j, int k, int l, int m, FloatBuffer floatBuffer) {
        GlStateManager._activeTexture(33984);
        int n = GL11.glGetInteger(32873);
        int o = GL11.glGetInteger(35055);
        int[] p = WorldWave.unpackState();
        GL15.glBindBuffer(35052, 0);
        WorldWave.unpackPlain(4);
        if (j >= 0) {
            if (i != 0) {
                GL11.glDeleteTextures(i);
            }

            i = GL11.glGenTextures();
            GL11.glBindTexture(3553, i);
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, j, l, m, 0, k, 5126, (FloatBuffer) null);
        } else {
            GL11.glBindTexture(3553, i);
            GL11.glTexSubImage2D(3553, 0, 0, 0, l, m, k, 5126, floatBuffer);
        }

        WorldWave.unpackRestore(p);
        GL15.glBindBuffer(35052, o);
        GL11.glBindTexture(3553, n);
        return i;
    }

    private static double d2(Entity entity, Vec3 vec3) {
        double d = entity.getX() - vec3.x;
        double e = entity.getY() - vec3.y;
        double f = entity.getZ() - vec3.z;
        return d * d + e * e + f * f;
    }

    private static void pushers(ClientLevel clientLevel, Vec3 vec3, int i, double d) {
        int j = 0;
        ArrayList<LivingEntity> arrayList = new ArrayList<>();

        for (Entity entity : clientLevel.entitiesForRendering()) {
            if (entity instanceof LivingEntity livingEntity
                    && !entity.isSpectator()
                    && entity.isAlive()) {
                double e = entity.getX() - vec3.x;
                double g = entity.getY() - vec3.y;
                double h = entity.getZ() - vec3.z;
                if (!(e * e + h * h > (i + 2) * (i + 2)) && !(Math.abs(g) > i)) {
                    arrayList.add(livingEntity);
                }
            }
        }

        if (arrayList.size() > 16) {
            arrayList.sort(
                    (livingEntity3, livingEntity4) ->
                            Double.compare(d2(livingEntity3, vec3), d2(livingEntity4, vec3)));
        }

        for (LivingEntity livingEntity1 : (Iterable<LivingEntity>) arrayList) {
            if (j >= 16) {
                break;
            }

            LivingEntity livingEntity2 = livingEntity1;
            double p = livingEntity2.getX() - vec3.x;
            double q = livingEntity2.getY() - vec3.y;
            double r = livingEntity2.getZ() - vec3.z;
            float k = (float) (livingEntity1.getBbWidth() * 0.5 + 0.12);
            pushA[j * 4] = (float) p;
            pushA[j * 4 + 1] = (float) q;
            pushA[j * 4 + 2] = (float) r;
            pushA[j * 4 + 3] = k;
            pushB[j * 4] = 1.0F;
            j++;
            if (livingEntity2.onGround()) {
                double[] l = (double[]) lastStep.get(livingEntity2.getId());
                if (l == null
                        || Math.hypot(livingEntity2.getX() - l[0], livingEntity2.getZ() - l[1])
                                > 0.4) {
                    lastStep.put(
                            livingEntity2.getId(),
                            new double[] {livingEntity2.getX(), livingEntity2.getZ()});
                    prints[printHead] =
                            new float[] {
                                (float) livingEntity2.getX(),
                                (float) livingEntity2.getY(),
                                (float) livingEntity2.getZ(),
                                k * 0.9F,
                                (float) d
                            };
                    printHead = (printHead + 1) % prints.length;
                }
            }
        }

        for (int m = 0; m < prints.length && j < 24; m++) {
            float[] n = prints[(printHead - 1 - m + prints.length * 2) % prints.length];
            if (n != null) {
                double o = d - n[4];
                if (!(o < 0.0) && !(o > 2.5)) {
                    float f = (float) (Math.exp(-o * 1.6) * 0.8);
                    if (!(f < 0.04)) {
                        pushA[j * 4] = (float) (n[0] - vec3.x);
                        pushA[j * 4 + 1] = (float) (n[1] - vec3.y);
                        pushA[j * 4 + 2] = (float) (n[2] - vec3.z);
                        pushA[j * 4 + 3] = n[3];
                        pushB[j * 4] = f;
                        j++;
                    }
                }
            }
        }

        if (lastStep.size() > 256) {
            lastStep.clear();
        }

        pushN = j;
    }

    private static final class Sec {
        final int sx;
        final int sy;
        final int sz;
        float[] data = new float[0];
        int[] pos = new int[0];
        byte[] kinds = new byte[0];
        int n;
        long scannedAt;
        double overdue;
        int base;
        int up;

        Sec(int i, int j, int k) {
            this.sx = i;
            this.sy = j;
            this.sz = k;
        }
    }
}
