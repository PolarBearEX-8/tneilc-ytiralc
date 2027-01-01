package dev.clarity.render.light;

import dev.clarity.compat.Nums;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class LightBus {
    public static final int MAX = 24;
    public static final int CRYSTAL = 0;
    public static final int ANCHOR = 1;
    public static final int TNT = 2;
    public static final int PEARL = 3;
    public static final int PEARL_LAND = 4;
    public static final int TOTEM = 5;
    public static final int MUZZLE = 6;
    public static final int NOTE = 7;
    public static final int LAMP = 8;
    private static final float[] RADIUS =
            new float[] {9.0F, 8.5F, 11.0F, 3.8F, 5.5F, 6.5F, 8.0F, 4.6F, 7.0F};
    private static final float[] PEAK =
            new float[] {1.6F, 1.5F, 1.9F, 0.34F, 0.75F, 1.05F, 1.25F, 0.6F, 1.0F};
    private static final float[] ATTACK =
            new float[] {0.012F, 0.012F, 0.03F, 0.12F, 0.035F, 0.08F, 0.004F, 0.1F, 0.25F};
    private static final float[] TAU =
            new float[] {0.075F, 0.08F, 0.13F, 0.0F, 0.09F, 0.0F, 0.035F, 0.4F, 0.0F};
    private static final float[] EMBER =
            new float[] {0.15F, 0.17F, 0.2F, 0.0F, 0.1F, 0.0F, 0.0F, 0.12F, 0.0F};
    private static final float[] LIFE =
            new float[] {0.8F, 0.8F, 1.25F, 0.0F, 0.5F, 0.9F, 0.16F, 1.3F, 0.0F};
    private static final float[] COOL =
            new float[] {0.2F, 0.22F, 0.32F, 1.0F, 0.28F, 0.9F, 0.06F, 1.0F, 1.0F};
    private static final float[] FLICKER =
            new float[] {0.0F, 0.12F, 0.16F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F};
    private static final float[] LIFT =
            new float[] {0.85F, 0.25F, 0.45F, 0.12F, 0.3F, 0.0F, 0.0F, 0.0F, 0.0F};
    private static final int[] HOT =
            new int[] {
                16774380, 16773602, 16770242, 10185727, 14469375, 16765773, 16773584, 16777215,
                16777215
            };
    private static final int[] COLD =
            new int[] {
                16746096, 16751168, 16742950, 10185727, 10185727, 7266410, 16751168, 16777215,
                16777215
            };
    private static final float[] HOT_L = new float[HOT.length * 3];
    private static final float[] COLD_L = new float[COLD.length * 3];
    private static final boolean[] live;
    private static final int[] kind;
    private static final double[] px;
    private static final double[] py;
    private static final double[] pz;
    private static final Entity[] follow;
    private static final long[] birth;
    private static final float[] base;
    private static final float[] amp;
    private static final float[] heat;
    private static final float[] seed;
    private static final float[] fade;
    private static final float[] gain;
    private static final float[] level;
    private static final float[][] tint;
    private static final long[] holder;
    private static final long[] held;
    private static int alive;
    private static final float[] fx;
    private static final float[] fy;
    private static final float[] fz;
    private static final float[] fr;
    private static final float[] fe;
    private static final float[] fe0;
    private static final float[] fscore;
    private static final int[] fslot;
    private static final int[] order;
    private static final float[] outPos;
    private static final float[] outCol;
    private static final Vector4f corner;
    private static final MutableBlockPos probe;
    private static long seq;

    private LightBus() {}

    public static boolean any() {
        return alive > 0;
    }

    public static boolean own() {
        if (alive > 0) {
            for (int i = 0; i < 24; i++) {
                if (live[i] && kind[i] >= 6) {
                    return true;
                }
            }
        }

        return false;
    }

    public static float[] positions() {
        return outPos;
    }

    public static float[] colours() {
        return outCol;
    }

    public static void clear() {
        for (int i = 0; i < 24; i++) {
            live[i] = false;
            follow[i] = null;
        }

        alive = 0;
    }

    private static int group(int i) {
        return i <= 2 ? 0 : i;
    }

    public static void emit(int i, double d, double e, double f) {
        emit(i, d, e, f, null);
    }

    public static void emit(int i, double d, double e, double f, float[] g) {
        e += LIFT[i];
        long l = System.nanoTime();

        for (int j = 0; j < 24; j++) {
            if (live[j] && follow[j] == null && group(kind[j]) == group(i)) {
                double h = px[j] - d;
                double k = py[j] - e;
                double m = pz[j] - f;
                if (!(h * h + k * k + m * m > 2.25)) {
                    retrigger(j, i, l);
                    px[j] = d;
                    py[j] = e;
                    pz[j] = f;
                    tint[j] = linear(g);
                    return;
                }
            }
        }

        int n = slot(d, e, f);
        start(n, i, l);
        tint[n] = linear(g);
        px[n] = d;
        py[n] = e;
        pz[n] = f;
        ambient(n);
    }

    public static void hold(
            long l, double d, double e, double f, float g, float h, float i, float j) {
        if (!(j < 0.01F)) {
            long m = System.nanoTime();
            int k = -1;

            for (int n = 0; n < 24; n++) {
                if (live[n] && kind[n] == 8 && holder[n] == l) {
                    k = n;
                    break;
                }
            }

            if (k < 0) {
                k = slot(d, e, f);
                start(k, 8, m);
                holder[k] = l;
                px[k] = d;
                py[k] = e;
                pz[k] = f;
                ambient(k);
            }

            if (tint[k] == null) {
                tint[k] = new float[3];
            }

            tint[k][0] = lin(g);
            tint[k][1] = lin(h);
            tint[k][2] = lin(i);
            px[k] = d;
            py[k] = e;
            pz[k] = f;
            amp[k] = j;
            held[k] = m;
        }
    }

    private static float[] linear(float[] f) {
        return f == null ? null : new float[] {lin(f[0]), lin(f[1]), lin(f[2])};
    }

    public static void follow(int i, Entity entity) {
        long l = System.nanoTime();

        for (int j = 0; j < 24; j++) {
            if (live[j] && follow[j] == entity) {
                if (i == 5 && kind[j] == 5) {
                    retrigger(j, i, l);
                }

                return;
            }
        }

        int k = slot(entity.getX(), entity.getY(), entity.getZ());
        start(k, i, l);
        follow[k] = entity;
        px[k] = entity.getX();
        py[k] = entity.getY() + LIFT[i];
        pz[k] = entity.getZ();
        ambient(k);
    }

    private static void start(int i, int j, long l) {
        if (!live[i]) {
            alive++;
        }

        live[i] = true;
        kind[i] = j;
        birth[i] = l;
        base[i] = 0.0F;
        amp[i] = 1.0F;
        heat[i] = 1.0F;
        level[i] = 0.0F;
        follow[i] = null;
        tint[i] = null;
        seed[i] = (float) (++seq * 0.61803398875 % 1.0) * 40.0F;
    }

    private static void retrigger(int i, int j, long l) {
        float f = (float) (l - birth[i]) / 1.0E9F;
        float g = shape(i, f);
        heat[i] = heat[i] * (float) Math.exp(-f / 0.6F) + 1.0F;
        float h = 1.0F / (1.0F + 0.55F * hot(i));
        base[i] = g;
        amp[i] = Math.max(g, h);
        kind[i] = j;
        birth[i] = l;
    }

    private static int slot(double d, double e, double f) {
        for (int i = 0; i < 24; i++) {
            if (!live[i]) {
                return i;
            }
        }

        Minecraft minecraft = Minecraft.getInstance();
        double g = minecraft.player != null ? minecraft.player.getX() : d;
        double h = minecraft.player != null ? minecraft.player.getY() : e;
        double j = minecraft.player != null ? minecraft.player.getZ() : f;
        int k = 0;
        float l = Float.MAX_VALUE;

        for (int m = 0; m < 24; m++) {
            double n = px[m] - g;
            double o = py[m] - h;
            double p = pz[m] - j;
            float q =
                    (float)
                            (level[m]
                                    * PEAK[kind[m]]
                                    * RADIUS[kind[m]]
                                    / (1.0 + (n * n + o * o + p * p) / 400.0));
            if (q < l) {
                l = q;
                k = m;
            }
        }

        live[k] = false;
        follow[k] = null;
        alive--;
        return k;
    }

    private static void ambient(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if (clientLevel == null) {
            fade[i] = 1.0F;
            gain[i] = 1.0F;
        } else {
            probe.set(Mth.floor(px[i]), Mth.floor(py[i]), Mth.floor(pz[i]));
            float f = clientLevel.getBrightness(LightLayer.SKY, probe) / 15.0F;
            float g = clientLevel.getBrightness(LightLayer.BLOCK, probe) / 15.0F;
            float h = Nums.clamp(clientLevel.getSkyDarken() / 11.0F, 0.0F, 1.0F);
            float j = 1.0F - h;
            fade[i] = 1.0F - 0.75F * j * f;
            float k = Math.max(curve(f) * (1.0F - 0.8F * h), Math.min(1.0F, curve(g) * 1.5F));
            float l = 0.5F;

            try {
                l = (float) ((Double) minecraft.options.gamma().get()).doubleValue();
            } catch (Throwable throwable) {
            }

            float m = 1.0F - (float) Math.pow(1.0F - k, 4.0);
            k = Nums.clamp(k + (m - k) * l, 0.0F, 1.0F);
            k += (0.75F - k) * 0.04F;
            gain[i] = 1.0F / Math.max(lin(k), 0.02F);
        }
    }

    private static float curve(float f) {
        return f / (4.0F - 3.0F * f);
    }

    public static void tick() {
        if (alive != 0) {
            Minecraft minecraft = Minecraft.getInstance();
            long l = System.nanoTime();

            for (int i = 0; i < 24; i++) {
                if (live[i]) {
                    Entity entity = follow[i];
                    if (entity != null) {
                        if (!entity.isRemoved() && entity.level() == minecraft.level) {
                            px[i] = entity.getX();
                            py[i] = entity.getY() + LIFT[kind[i]];
                            pz[i] = entity.getZ();
                        } else {
                            follow[i] = null;
                            if (kind[i] == 3) {
                                boolean bl =
                                        minecraft.player != null
                                                && minecraft.player.distanceToSqr(
                                                                px[i], py[i], pz[i])
                                                        < 2304.0;
                                if (!bl) {
                                    kill(i);
                                    continue;
                                }

                                float f =
                                        shape(i, (float) (l - birth[i]) / 1.0E9F)
                                                * PEAK[3]
                                                / PEAK[4];
                                kind[i] = 4;
                                birth[i] = l;
                                base[i] = Math.min(1.0F, f);
                                amp[i] = 1.0F;
                                heat[i] = 1.0F;
                            }
                        }
                    }

                    if (dead(i, (float) (l - birth[i]) / 1.0E9F)) {
                        kill(i);
                    } else {
                        ambient(i);
                    }
                }
            }
        }
    }

    private static void kill(int i) {
        live[i] = false;
        follow[i] = null;
        alive--;
    }

    private static boolean dead(int i, float f) {
        int j = kind[i];
        if (j == 3) {
            return follow[i] == null;
        } else {
            return j == 8
                    ? System.nanoTime() - held[i] > 200000000L
                    : f > ATTACK[j] + LIFE[j] * stretch(i);
        }
    }

    private static float hot(int i) {
        return Math.min(2.0F, Math.max(0.0F, heat[i] - 1.0F));
    }

    private static float stretch(int i) {
        return 1.0F + 0.5F * hot(i);
    }

    private static float shape(int i, float f) {
        int j = kind[i];
        float g = ATTACK[j];
        float h = f < g ? smooth(f / g) : 1.0F;
        if (j == 3) {
            return h;
        }

        if (j == 8) {
            return h * amp[i];
        }

        float l = Math.max(0.0F, f - g);
        float k;
        if (j == 5) {
            float m = Math.min(1.0F, l / LIFE[j]);
            k = 1.0F - m * m * (3.0F - 2.0F * m);
        } else {
            float s = (float) Math.exp(-l / (TAU[j] * (1.0F + 2.0F * hot(i))));
            float n = Math.min(1.0F, l / (LIFE[j] * stretch(i)));
            float o = (1.0F - n) * (1.0F - n);
            float p = seed[i];
            float q =
                    (float)
                            (Math.sin(f * 23.0 + p) * 0.5
                                    + Math.sin(f * 37.3 + p * 2.1) * 0.3
                                    + Math.sin(f * 61.0 + p * 3.7) * 0.2);
            float r = EMBER[j] * o * (1.0F + FLICKER[j] * q);
            k = (1.0F - EMBER[j]) * s + r;
        }

        return f < g ? base[i] + (amp[i] - base[i]) * h : amp[i] * k;
    }

    public static int frame(
            float f,
            Matrix4f matrix4f,
            double d,
            double e,
            double g,
            int i,
            int j,
            float h,
            float[] k,
            int[] l) {
        if (alive == 0) {
            return 0;
        }

        long m = System.nanoTime();
        int n = 0;

        for (int o = 0; o < 24; o++) {
            if (live[o]) {
                int p = kind[o];
                float q = (float) (m - birth[o]) / 1.0E9F;
                if (!dead(o, q)) {
                    float r = Math.max(0.0F, shape(o, q));
                    level[o] = r;
                    if (!(r < 0.002F)) {
                        double s = px[o];
                        double u = py[o];
                        double w = pz[o];
                        Entity entity = follow[o];
                        if (entity != null && !entity.isRemoved()) {
                            s = Mth.lerp(f, entity.xo, entity.getX());
                            u = Mth.lerp(f, entity.yo, entity.getY()) + LIFT[p];
                            w = Mth.lerp(f, entity.zo, entity.getZ());
                        }

                        if (p == 5) {
                            float y = entity != null ? entity.getBbHeight() : 1.8F;
                            u += y * 0.55F + 1.1F * (1.0F - (float) Math.exp(-q * 1.7F));
                        }

                        fx[n] = (float) (s - d);
                        fy[n] = (float) (u - e);
                        fz[n] = (float) (w - g);
                        fr[n] =
                                RADIUS[p]
                                        * (p != 3 && p != 5
                                                ? 0.82F + 0.18F * Math.min(1.0F, r)
                                                : 1.0F);
                        fe[n] = PEAK[p] * r;
                        fslot[n] = o;
                        order[n] = n++;
                    }
                }
            }
        }

        if (n == 0) {
            return 0;
        }

        System.arraycopy(fe, 0, fe0, 0, n);

        for (int bc = 0; bc < n; bc++) {
            float bg = 0.0F;

            for (int bk = 0; bk < n; bk++) {
                float bo = fx[bc] - fx[bk];
                float bq = fy[bc] - fy[bk];
                float t = fz[bc] - fz[bk];
                float bt = (float) Math.sqrt(bo * bo + bq * bq + t * t);
                bg += fe0[bk] * Math.max(0.0F, 1.0F - bt / 4.0F);
            }

            if (bg > 2.4F) {
                fe[bc] = fe[bc] * (2.4F / bg);
            }

            if (k != null) {
                float bl = Float.MAX_VALUE;
                bl = Math.min(bl, fx[bc] - k[0]);
                bl = Math.min(bl, k[0] + 96.0F - fx[bc]);
                bl = Math.min(bl, fy[bc] - k[1]);
                bl = Math.min(bl, k[1] + 64.0F - fy[bc]);
                bl = Math.min(bl, fz[bc] - k[2]);
                bl = Math.min(bl, k[2] + 96.0F - fz[bc]);
                bl -= fr[bc];
                fe[bc] = fe[bc] * Nums.clamp(bl / 4.0F + 1.0F, 0.0F, 1.0F);
            }
        }

        for (int bd = 0; bd < n; bd++) {
            float bh = (float) Math.sqrt(fx[bd] * fx[bd] + fy[bd] * fy[bd] + fz[bd] * fz[bd]);
            fscore[bd] = fe[bd] * fr[bd] / (1.0F + bh * 0.1F);
        }

        for (int be = 1; be < n; be++) {
            int bi = order[be];

            int bm;
            for (bm = be - 1; bm >= 0 && fscore[order[bm]] < fscore[bi]; bm--) {
                order[bm + 1] = order[bm];
            }

            order[bm + 1] = bi;
        }

        int bf = i;
        int bj = j;
        int bn = 0;
        int bp = 0;
        int br = 0;

        for (int bs = 0; bs < n; bs++) {
            int bu = order[bs];
            if (!(fe[bu] < 0.002F)) {
                float v = fr[bu];
                if (bounds(matrix4f, fx[bu], fy[bu], fz[bu], v, i, j, l)) {
                    bf = Math.min(bf, l[0]);
                    bj = Math.min(bj, l[1]);
                    bn = Math.max(bn, l[2]);
                    bp = Math.max(bp, l[3]);
                    int bv = fslot[bu];
                    int x = kind[bv];
                    float bw = (float) (m - birth[bv]) / 1.0E9F;
                    float bx = smooth(Math.min(1.0F, bw / COOL[x]));
                    float z = fe[bu] * h * fade[bv];
                    outPos[br * 4] = fx[bu];
                    outPos[br * 4 + 1] = fy[bu];
                    outPos[br * 4 + 2] = fz[bu];
                    outPos[br * 4 + 3] = v;
                    float[] ba = tint[bv];
                    if (ba != null) {
                        for (int bb = 0; bb < 3; bb++) {
                            outCol[br * 4 + bb] = ba[bb] * z;
                        }
                    } else {
                        for (int by = 0; by < 3; by++) {
                            outCol[br * 4 + by] =
                                    (HOT_L[x * 3 + by]
                                                    + (COLD_L[x * 3 + by] - HOT_L[x * 3 + by]) * bx)
                                            * z;
                        }
                    }

                    outCol[br * 4 + 3] = gain[bv];
                    br++;
                }
            }
        }

        if (br != 0 && bn > bf && bp > bj) {
            l[0] = bf;
            l[1] = bj;
            l[2] = bn;
            l[3] = bp;
            return br;
        } else {
            return 0;
        }
    }

    private static boolean bounds(
            Matrix4f matrix4f, float f, float g, float h, float i, int j, int k, int[] l) {
        float m = 1.0F;
        float n = 1.0F;
        float o = -1.0F;
        float p = -1.0F;

        for (int q = 0; q < 8; q++) {
            corner.set(
                    f + ((q & 1) != 0 ? i : -i),
                    g + ((q & 2) != 0 ? i : -i),
                    h + ((q & 4) != 0 ? i : -i),
                    1.0F);
            matrix4f.transform(corner);
            if (corner.w < 0.05F) {
                l[0] = 0;
                l[1] = 0;
                l[2] = j;
                l[3] = k;
                return true;
            }

            float r = corner.x / corner.w;
            float s = corner.y / corner.w;
            m = Math.min(m, r);
            n = Math.min(n, s);
            o = Math.max(o, r);
            p = Math.max(p, s);
        }

        if (!(o < -1.0F) && !(p < -1.0F) && !(m > 1.0F) && !(n > 1.0F)) {
            l[0] = Math.max(0, (int) Math.floor((m * 0.5F + 0.5F) * j) - 1);
            l[1] = Math.max(0, (int) Math.floor((n * 0.5F + 0.5F) * k) - 1);
            l[2] = Math.min(j, (int) Math.ceil((o * 0.5F + 0.5F) * j) + 1);
            l[3] = Math.min(k, (int) Math.ceil((p * 0.5F + 0.5F) * k) + 1);
            return l[2] > l[0] && l[3] > l[1];
        } else {
            return false;
        }
    }

    private static float smooth(float f) {
        f = Nums.clamp(f, 0.0F, 1.0F);
        return f * f * (3.0F - 2.0F * f);
    }

    private static float lin(float f) {
        return (float) Math.pow(Math.max(f, 0.0F), 2.2);
    }

    static {
        for (int i = 0; i < HOT.length; i++) {
            for (int j = 0; j < 3; j++) {
                HOT_L[i * 3 + j] = lin((HOT[i] >> 16 - 8 * j & 0xFF) / 255.0F);
                COLD_L[i * 3 + j] = lin((COLD[i] >> 16 - 8 * j & 0xFF) / 255.0F);
            }
        }

        live = new boolean[24];
        kind = new int[24];
        px = new double[24];
        py = new double[24];
        pz = new double[24];
        follow = new Entity[24];
        birth = new long[24];
        base = new float[24];
        amp = new float[24];
        heat = new float[24];
        seed = new float[24];
        fade = new float[24];
        gain = new float[24];
        level = new float[24];
        tint = new float[24][];
        holder = new long[24];
        held = new long[24];
        alive = 0;
        fx = new float[24];
        fy = new float[24];
        fz = new float[24];
        fr = new float[24];
        fe = new float[24];
        fe0 = new float[24];
        fscore = new float[24];
        fslot = new int[24];
        order = new int[24];
        outPos = new float[96];
        outCol = new float[96];
        corner = new Vector4f();
        probe = new MutableBlockPos();
        seq = 0L;
    }
}
