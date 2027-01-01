package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ScanFx {
    private static final int MAX_BLOCKS = 14000;
    private static final int MAX_DRAWN = 2600;
    private static final float TRAIL = 1.6F;
    private static final List<ScanFx.Scan> scans = new ArrayList<>();

    private ScanFx() {}

    public static void clear() {
        scans.clear();
    }

    public static void spawn(double d, double e, double f, float g, float h) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if (clientLevel != null) {
            g = Math.max(2.0F, Math.min(40.0F, g));
            int i = (int) Math.ceil(g);
            int j = (int) Math.floor(d);
            int k = (int) Math.floor(e);
            int l = (int) Math.floor(f);
            ArrayList<float[]> arrayList = new ArrayList<>();
            MutableBlockPos mutableBlockPos = new MutableBlockPos();
            MutableBlockPos mutableBlockPos1 = new MutableBlockPos();
            int[][] m =
                    new int[][] {
                        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
                    };
            double n = (double) g * g;

            for (int o = -i; o <= i; o++) {
                for (int p = -i; p <= i; p++) {
                    for (int q = -i; q <= i; q++) {
                        double r =
                                (o + 0.5) * (o + 0.5)
                                        + (p + 0.5) * (p + 0.5)
                                        + (q + 0.5) * (q + 0.5);
                        if (!(r > n)) {
                            mutableBlockPos.set(j + o, k + p, l + q);
                            BlockState blockState = clientLevel.getBlockState(mutableBlockPos);
                            if (!blockState.isAir()) {
                                int t = 0;

                                for (int u = 0; u < 6; u++) {
                                    int[] v = m[u];
                                    mutableBlockPos1.set(
                                            mutableBlockPos.getX() + v[0],
                                            mutableBlockPos.getY() + v[1],
                                            mutableBlockPos.getZ() + v[2]);
                                    if (!clientLevel.getBlockState(mutableBlockPos1).canOcclude()) {
                                        t |= 1 << u;
                                    }
                                }

                                if (t != 0) {
                                    VoxelShape voxelShape =
                                            blockState.getShape(clientLevel, mutableBlockPos);
                                    if (!voxelShape.isEmpty()) {
                                        AABB aABB = voxelShape.bounds();
                                        float w = (float) (mutableBlockPos.getX() + aABB.minX);
                                        float x = (float) (mutableBlockPos.getY() + aABB.minY);
                                        float y = (float) (mutableBlockPos.getZ() + aABB.minZ);
                                        float z = (float) (mutableBlockPos.getX() + aABB.maxX);
                                        float ba = (float) (mutableBlockPos.getY() + aABB.maxY);
                                        float bb = (float) (mutableBlockPos.getZ() + aABB.maxZ);
                                        double bc = (w + z) * 0.5 - d;
                                        double bd = (x + ba) * 0.5 - e;
                                        double be = (y + bb) * 0.5 - f;
                                        arrayList.add(
                                                new float[] {
                                                    w,
                                                    x,
                                                    y,
                                                    z,
                                                    ba,
                                                    bb,
                                                    (float) Math.sqrt(bc * bc + bd * bd + be * be),
                                                    t
                                                });
                                    }
                                }
                            }
                        }
                    }
                }
            }

            arrayList.sort((bj, bk) -> Float.compare(bj[6], bk[6]));
            int bf = Math.min(arrayList.size(), 14000);
            float[] bg = new float[bf * 7];
            float[] bh = new float[bf];

            for (int bi = 0; bi < bf; bi++) {
                float[] s = (float[]) arrayList.get(bi);
                System.arraycopy(s, 0, bg, bi * 7, 6);
                bg[bi * 7 + 6] = s[7];
                bh[bi] = s[6];
            }

            scans.add(
                    new ScanFx.Scan(d, e, f, g, Math.max(1.0F, h), System.nanoTime(), bg, bh, bf));
        }
    }

    public static boolean isEmpty() {
        return scans.isEmpty();
    }

    public static void render(float f, float g, boolean bl, float[] h, float[] i) {
        if (!scans.isEmpty()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null) {
                scans.clear();
            } else {
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                long l = System.nanoTime();
                float j = 0.0F;
                WorldFx.begin();
                Iterator<ScanFx.Scan> iterator = scans.iterator();

                while (iterator.hasNext()) {
                    ScanFx.Scan scan = (ScanFx.Scan) iterator.next();
                    float k = (float) (l - scan.t) / 1.0E9F;
                    float m = k * scan.speed;
                    if (m > scan.range + 8.0F) {
                        iterator.remove();
                    } else {
                        j = Math.max(j, scan.range);
                        float n = (float) (scan.x - vec3.x);
                        float o = (float) (scan.y - vec3.y);
                        float p = (float) (scan.z - vec3.z);
                        int q = lowerBound(scan.dist, scan.n, m - 8.0F);
                        int r = 0;

                        for (int s = q;
                                s < scan.n
                                        && scan.dist[s] <= m + 1.2F
                                        && r < 2600
                                        && !(scan.dist[s] > scan.range);
                                s++) {
                            int t = s * 7;
                            faces(
                                    scan.bx[t],
                                    scan.bx[t + 1],
                                    scan.bx[t + 2],
                                    scan.bx[t + 3],
                                    scan.bx[t + 4],
                                    scan.bx[t + 5],
                                    (int) scan.bx[t + 6],
                                    0.004F,
                                    vec3,
                                    n,
                                    o,
                                    p,
                                    m);
                            r++;
                        }

                        AABB aABB1 =
                                new AABB(
                                        scan.x - scan.range,
                                        scan.y - scan.range,
                                        scan.z - scan.range,
                                        scan.x + scan.range,
                                        scan.y + scan.range,
                                        scan.z + scan.range);

                        for (Entity entity :
                                minecraft.level.getEntities(
                                        (Entity) null,
                                        aABB1,
                                        entity1 ->
                                                entity1 instanceof LivingEntity
                                                        && entity1 != minecraft.player
                                                        && entity1.isAlive())) {
                            Vec3 vec31 = entity.getPosition(f);
                            AABB aABB =
                                    entity.getBoundingBox()
                                            .move(
                                                    vec31.x - entity.getX(),
                                                    vec31.y - entity.getY(),
                                                    vec31.z - entity.getZ())
                                            .inflate(0.04);
                            faces(
                                    (float) aABB.minX,
                                    (float) aABB.minY,
                                    (float) aABB.minZ,
                                    (float) aABB.maxX,
                                    (float) aABB.maxY,
                                    (float) aABB.maxZ,
                                    63,
                                    0.0F,
                                    vec3,
                                    n,
                                    o,
                                    p,
                                    m);
                        }
                    }
                }

                if (!WorldFx.isEmpty()) {
                    float u = g;
                    float v = j;
                    float w = (float) (l / 1.0E9 % 3600.0);
                    WorldFx.flush(
                            "scan",
                            bl,
                            shader -> {
                                shader.setUniform3f("uColor1", h[0], h[1], h[2]);
                                shader.setUniform3f("uColor2", i[0], i[1], i[2]);
                                shader.setUniform1f("uRange", v);
                                shader.setUniform1f("uTrail", 1.6F);
                                shader.setUniform1f("uOpacity", u);
                                shader.setUniform1f("uTime", w);
                            });
                }
            }
        }
    }

    static void faces(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            float m,
            Vec3 vec3,
            float n,
            float o,
            float p,
            float q) {
        float r = (float) vec3.x;
        float s = (float) vec3.y;
        float t = (float) vec3.z;
        f -= r;
        i -= r;
        g -= s;
        j -= s;
        h -= t;
        k -= t;
        float u = i - f;
        float v = j - g;
        float w = k - h;
        if ((l & 1) != 0) {
            quad(i + m, g, h, 0.0F, v, 0.0F, 0.0F, 0.0F, w, v, w, n, o, p, q);
        }

        if ((l & 2) != 0) {
            quad(f - m, g, h, 0.0F, v, 0.0F, 0.0F, 0.0F, w, v, w, n, o, p, q);
        }

        if ((l & 4) != 0) {
            quad(f, j + m, h, u, 0.0F, 0.0F, 0.0F, 0.0F, w, u, w, n, o, p, q);
        }

        if ((l & 8) != 0) {
            quad(f, g - m, h, u, 0.0F, 0.0F, 0.0F, 0.0F, w, u, w, n, o, p, q);
        }

        if ((l & 16) != 0) {
            quad(f, g, k + m, u, 0.0F, 0.0F, 0.0F, v, 0.0F, u, v, n, o, p, q);
        }

        if ((l & 32) != 0) {
            quad(f, g, h - m, u, 0.0F, 0.0F, 0.0F, v, 0.0F, u, v, n, o, p, q);
        }
    }

    static void quad(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r,
            float s,
            float t) {
        WorldFx.vertex(f, g, h, 0.0F, 0.0F, q, r, s, t, o, p);
        WorldFx.vertex(f + i, g + j, h + k, 1.0F, 0.0F, q, r, s, t, o, p);
        WorldFx.vertex(f + i + l, g + j + m, h + k + n, 1.0F, 1.0F, q, r, s, t, o, p);
        WorldFx.vertex(f, g, h, 0.0F, 0.0F, q, r, s, t, o, p);
        WorldFx.vertex(f + i + l, g + j + m, h + k + n, 1.0F, 1.0F, q, r, s, t, o, p);
        WorldFx.vertex(f + l, g + m, h + n, 0.0F, 1.0F, q, r, s, t, o, p);
    }

    private static int lowerBound(float[] f, int i, float g) {
        int j = 0;
        int k = i;

        while (j < k) {
            int l = j + k >>> 1;
            if (f[l] < g) {
                j = l + 1;
            } else {
                k = l;
            }
        }

        return j;
    }

    private record Scan(
            double x,
            double y,
            double z,
            float range,
            float speed,
            long t,
            float[] bx,
            float[] dist,
            int n) {}
}
