package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class DollModel {
    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int R_ARM = 2;
    public static final int L_ARM = 3;
    public static final int R_LEG = 4;
    public static final int L_LEG = 5;
    public static final int PARTS = 6;
    public static final float BOTTOM = -5.0F;
    public static final float TOP = 15.25F;
    public static final float HEIGHT = 20.25F;
    public static final float MID = 5.125F;
    public static final float NECK = 7.0F;
    public static final float ARM_Y = 5.55F;
    public static final float LEG_Y = 0.6F;
    public static final float LEG_X = 2.15F;
    private static final float RING_Y = 6.04F;
    private static final float TUBE = 0.45F;
    private static final float PIVOT = 4.2F;
    private static final int[] K = new int[] {0, 0, 1, 1, 2, 2};
    private static final int[] SG = new int[] {1, -1, 1, -1, 1, -1};
    private static final int[] UA = new int[] {2, 2, 0, 0, 0, 0};
    private static final int[] US = new int[] {-1, 1, 1, 1, 1, -1};
    private static final int[] VA = new int[] {1, 1, 2, 2, 1, 1};
    private static final int[] VS = new int[] {-1, -1, 1, 1, -1, -1};

    private DollModel() {}

    public static float armHalf(boolean bl) {
        return bl ? 1.3F : 1.7F;
    }

    public static float armX(boolean bl) {
        return 4.2F + armHalf(bl);
    }

    public static float armPivot(boolean bl) {
        return 4.2F;
    }

    private static float[] nodes(float f, float g, int i, int j) {
        float h = f - g;
        float[] k = new float[2 * i + j + 1];
        int l = 0;

        for (int m = 0; m <= i; m++) {
            k[l++] = -f + g * m / i;
        }

        for (int n = 1; n < j; n++) {
            k[l++] = -h + 2.0F * h * n / j;
        }

        for (int o = i; o >= 0; o--) {
            k[l++] = f - g * o / i;
        }

        return k;
    }

    private static float[] rect(int i, int j, int k, int l, int m, int n) {
        return switch (i) {
            case 0 -> new float[] {j + n + l, k + n, n, m};
            case 1 -> new float[] {j, k + n, n, m};
            case 2 -> new float[] {j + n, k, l, n};
            case 3 -> new float[] {j + n + l, k, l, n};
            case 4 -> new float[] {j + n, k + n, l, m};
            default -> new float[] {j + 2 * n + l, k + n, l, m};
        };
    }

    private static float su(int i, DollModel.Box box, float f) {
        float g = box.h[UA[i]];
        return US[i] > 0 ? (f + g) / (2.0F * g) : (g - f) / (2.0F * g);
    }

    private static float sv(int i, DollModel.Box box, float f) {
        float g = box.h[VA[i]];
        return VS[i] > 0 ? (f + g) / (2.0F * g) : (g - f) / (2.0F * g);
    }

    private static int grey(float f) {
        int i = Math.max(0, Math.min(255, Math.round(f * 255.0F)));
        return 0xFF000000 | i << 16 | i << 8 | i;
    }

    private static int rgb(float f, float g, float h) {
        int i = Math.max(0, Math.min(255, Math.round(f * 255.0F)));
        int j = Math.max(0, Math.min(255, Math.round(g * 255.0F)));
        int k = Math.max(0, Math.min(255, Math.round(h * 255.0F)));
        return 0xFF000000 | i << 16 | j << 8 | k;
    }

    private static boolean opaque(DollModel.Pixels pixels, float f, float g, float h, float i) {
        int j = (int) Math.floor(f * 64.0F + 0.001F);
        int k = (int) Math.ceil(h * 64.0F - 0.001F);
        int l = (int) Math.floor(g * 64.0F + 0.001F);
        int m = (int) Math.ceil(i * 64.0F - 0.001F);

        for (int n = Math.max(0, l); n < Math.min(64, m); n++) {
            for (int o = Math.max(0, j); o < Math.min(64, k); o++) {
                if (pixels.argb(o, n) >>> 24 > 0) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void faces(
            DollModel.Part part,
            DollModel.Box box,
            boolean bl,
            DollModel.Pixels pixels,
            DollModel.Buf buf) {
        int i = bl ? part.ou : part.u;
        int j = bl ? part.ov : part.v;
        float[] f = new float[3];
        float[] g = new float[3];

        for (int k = 0; k < 6; k++) {
            if (bl ? !part.skipShell[k] : !part.skipBase[k]) {
                int l = UA[k];
                int m = VA[k];
                float[] h = nodes(box.h[l], box.r, part.segs[l], part.mids[l]);
                float[] n = nodes(box.h[m], box.r, part.segs[m], part.mids[m]);
                float[] o = rect(k, i, j, part.tw, part.th, part.td);
                int p = h.length;
                int q = n.length;
                float[] r = new float[p * q * 3];
                float[] s = new float[p * q * 3];
                float[] t = new float[p * q * 2];
                int[] u = new int[p * q];

                for (int v = 0; v < p; v++) {
                    for (int w = 0; w < q; w++) {
                        int x = v * q + w;
                        box.point(k, h[v], n[w], f);
                        box.normal(k, h[v], n[w], g);
                        r[x * 3] = f[0] - part.px;
                        r[x * 3 + 1] = f[1] - part.py;
                        r[x * 3 + 2] = f[2] - part.pz;
                        s[x * 3] = g[0];
                        s[x * 3 + 1] = g[1];
                        s[x * 3 + 2] = g[2];
                        t[x * 2] = (o[0] + su(k, box, h[v]) * o[2]) / 64.0F;
                        t[x * 2 + 1] = (o[1] + sv(k, box, n[w]) * o[3]) / 64.0F;
                        u[x] =
                                grey(
                                        part.shade.at(
                                                k,
                                                f[0] - part.base.c[0],
                                                f[1] - part.base.c[1],
                                                f[2] - part.base.c[2]));
                    }
                }

                for (int bo = 0; bo + 1 < p; bo++) {
                    for (int bp = 0; bp + 1 < q; bp++) {
                        int bq = bo * q + bp;
                        int y = (bo + 1) * q + bp;
                        int z = (bo + 1) * q + bp + 1;
                        int ba = bo * q + bp + 1;
                        if (bl && pixels != null) {
                            float bb = Math.min(t[bq * 2], t[z * 2]);
                            float bc = Math.max(t[bq * 2], t[z * 2]);
                            float bd = Math.min(t[bq * 2 + 1], t[z * 2 + 1]);
                            float be = Math.max(t[bq * 2 + 1], t[z * 2 + 1]);
                            if (!opaque(pixels, bb, bd, bc, be)) {
                                continue;
                            }
                        }

                        float br = r[y * 3] - r[bq * 3];
                        float bs = r[y * 3 + 1] - r[bq * 3 + 1];
                        float bt = r[y * 3 + 2] - r[bq * 3 + 2];
                        float bu = r[ba * 3] - r[bq * 3];
                        float bf = r[ba * 3 + 1] - r[bq * 3 + 1];
                        float bg = r[ba * 3 + 2] - r[bq * 3 + 2];
                        float bh = bs * bg - bt * bf;
                        float bi = bt * bu - br * bg;
                        float bj = br * bf - bs * bu;
                        float bk = bh * s[bq * 3] + bi * s[bq * 3 + 1] + bj * s[bq * 3 + 2];
                        int[] bm = bk >= 0.0F ? new int[] {bq, y, z, ba} : new int[] {bq, ba, z, y};

                        for (int bn : bm) {
                            buf.add(
                                    r[bn * 3],
                                    r[bn * 3 + 1],
                                    r[bn * 3 + 2],
                                    s[bn * 3],
                                    s[bn * 3 + 1],
                                    s[bn * 3 + 2],
                                    t[bn * 2],
                                    t[bn * 2 + 1],
                                    u[bn]);
                        }
                    }
                }
            }
        }
    }

    private static void seams(
            DollModel.Part part, DollModel.Pixels pixels, DollModel.Buf buf, DollModel.Buf buf1) {
        DollModel.Box box = part.base;
        float[] f = new float[3];
        float[] g = new float[3];
        float[] h = new float[3];
        float i = (float) (1.0 / Math.sqrt(2.0));

        for (int j = 0; j < 6; j++) {
            for (int k = j + 1; k < 6; k++) {
                if (K[j] != K[k] && !part.skipBase[j] && !part.skipBase[k]) {
                    int l = 3 - K[j] - K[k];
                    float m = 2.0F * (box.h[l] - box.r);
                    float[] n = new float[3];
                    n[K[j]] = SG[j];
                    n[K[k]] = SG[k];
                    float o = n[0] * i;
                    float p = n[1] * i;
                    float q = n[2] * i;
                    float r = l == 0 ? 1.0F : 0.0F;
                    float s = l == 1 ? 1.0F : 0.0F;
                    float t = l == 2 ? 1.0F : 0.0F;
                    float u = p * t - q * s;
                    float v = q * r - o * t;
                    float w = o * s - p * r;
                    float[] x = rect(j, part.u, part.v, part.tw, part.th, part.td);
                    float[] y = rect(j, part.ou, part.ov, part.tw, part.th, part.td);
                    float[] z = new float[3];
                    z[K[j]] = SG[j] * box.h[K[j]];
                    z[K[k]] = SG[k] * (box.h[K[k]] - 0.35F);
                    float[] ba = new float[2];
                    float[] bb = new float[2];

                    for (int bc = 0; bc < 2; bc++) {
                        z[l] = bc == 0 ? -box.h[l] + 0.2F : box.h[l] - 0.2F;
                        ba[bc] = (x[0] + su(j, box, z[UA[j]]) * x[2]) / 64.0F;
                        bb[bc] = (x[1] + sv(j, box, z[VA[j]]) * x[3]) / 64.0F;
                    }

                    f[K[j]] = SG[j] * box.h[K[j]];
                    f[K[k]] = SG[k] * box.h[K[k]];
                    f[l] = -m * 0.5F;
                    box.round(f, g);
                    f[l] = m * 0.5F;
                    box.round(f, h);
                    int by =
                            grey(
                                    0.74F
                                            * part.shade.at(
                                                    j,
                                                    (g[0] + h[0]) * 0.5F,
                                                    (g[1] + h[1]) * 0.5F,
                                                    (g[2] + h[2]) * 0.5F));
                    float bd = 0.13F;
                    float be = 0.012F;
                    float[][] bf = new float[][] {{0.0F, -bd}, {1.0F, -bd}, {1.0F, bd}, {0.0F, bd}};

                    for (float[] bg : bf) {
                        float[] bh = bg[0] == 0.0F ? g : h;
                        buf.add(
                                bh[0] + box.c[0] - part.px + o * be + u * bg[1],
                                bh[1] + box.c[1] - part.py + p * be + v * bg[1],
                                bh[2] + box.c[2] - part.pz + q * be + w * bg[1],
                                o,
                                p,
                                q,
                                ba[(int) bg[0]],
                                bb[(int) bg[0]],
                                by);
                    }

                    int bz = Math.max(1, Math.round(m / 1.15F) + 1);

                    for (int ca = 0; ca < bz; ca++) {
                        float cb = bz == 1 ? 0.0F : -m * 0.5F + m * ca / (bz - 1);
                        z[l] = cb;
                        float cc = su(j, box, z[UA[j]]);
                        float cd = sv(j, box, z[VA[j]]);
                        DollModel.Box box1 = box;
                        float[] bi = x;
                        if (pixels != null
                                && part.shell != null
                                && !part.skipShell[j]
                                && !part.skipShell[k]) {
                            int bj = Math.min(63, Math.max(0, (int) (y[0] + cc * y[2])));
                            int bk = Math.min(63, Math.max(0, (int) (y[1] + cd * y[3])));
                            if (pixels.argb(bj, bk) >>> 24 > 0) {
                                box1 = part.shell;
                                bi = y;
                            }
                        }

                        float ce = (bi[0] + cc * bi[2]) / 64.0F;
                        float cf = (bi[1] + cd * bi[3]) / 64.0F;
                        f[K[j]] = SG[j] * box1.h[K[j]];
                        f[K[k]] = SG[k] * box1.h[K[k]];
                        float bl = box1.h[l] - box1.r;
                        f[l] = Math.max(-bl, Math.min(bl, box.c[l] + cb - box1.c[l]));
                        box1.round(f, g);
                        float bm = g[0] + box1.c[0] - part.px + o * 0.03F;
                        float bn = g[1] + box1.c[1] - part.py + p * 0.03F;
                        float bo = g[2] + box1.c[2] - part.pz + q * 0.03F;
                        float bp = 0.27F;
                        float bq = 0.07F;
                        float br =
                                part.shade.at(
                                        j,
                                        g[0] + box1.c[0] - box.c[0],
                                        g[1] + box1.c[1] - box.c[1],
                                        g[2] + box1.c[2] - box.c[2]);
                        DollModel.Buf buf2;
                        int bs;
                        if (pixels != null) {
                            int bt =
                                    pixels.argb(
                                            Math.min(63, Math.max(0, (int) (ce * 64.0F))),
                                            Math.min(63, Math.max(0, (int) (cf * 64.0F))));
                            float bu = (bt >> 16 & 0xFF) / 255.0F;
                            float bv = (bt >> 8 & 0xFF) / 255.0F;
                            float bw = (bt & 0xFF) / 255.0F;
                            bs =
                                    rgb(
                                            (bu * 1.3F + 0.13F) * br,
                                            (bv * 1.3F + 0.13F) * br,
                                            (bw * 1.3F + 0.13F) * br);
                            buf2 = buf1;
                        } else {
                            bs = grey(br * 0.55F);
                            buf2 = buf;
                        }

                        float[][] cg = new float[][] {{-bp, -bq}, {bp, -bq}, {bp, bq}, {-bp, bq}};

                        for (float[] bx : cg) {
                            buf2.add(
                                    bm + r * bx[0] + u * bx[1],
                                    bn + s * bx[0] + v * bx[1],
                                    bo + t * bx[0] + w * bx[1],
                                    o,
                                    p,
                                    q,
                                    ce,
                                    cf,
                                    bs);
                        }
                    }
                }
            }
        }
    }

    private static float smooth(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * (3.0F - 2.0F * f);
    }

    private static DollModel.Part[] parts(boolean bl) {
        DollModel.Part[] parts = new DollModel.Part[6];
        DollModel.Part part = new DollModel.Part();
        part.px = 0.0F;
        part.py = 7.0F;
        part.pz = 0.0F;
        part.base = new DollModel.Box(0.0F, 11.0F, 0.0F, 4.0F, 4.0F, 4.0F, 1.6F);
        Arrays.fill(part.base.puff, 0.65F);
        part.base.puff[3] = 0.0F;
        part.u = 0;
        part.v = 0;
        part.ou = 32;
        part.ov = 0;
        part.tw = 8;
        part.th = 8;
        part.td = 8;
        part.segs = new int[] {2, 2, 2};
        part.mids = new int[] {2, 2, 2};
        part.skipShell[3] = true;
        part.shell = part.base.grow(0.25F, new boolean[] {false, false, false, true, false, false});
        part.shade = (n, p, o, q) -> n == 3 ? 0.8F : 1.0F - 0.1F * smooth((-o - 2.6F) / 1.4F);
        parts[0] = part;
        DollModel.Part part1 = new DollModel.Part();
        part1.base = new DollModel.Box(0.0F, 3.5F, 0.0F, 4.0F, 3.5F, 2.0F, 1.1F);
        part1.base.puff[4] = part1.base.puff[5] = 0.55F;
        part1.base.puff[0] = part1.base.puff[1] = 0.15F;
        part1.base.puff[3] = 0.15F;
        part1.u = 16;
        part1.v = 16;
        part1.ou = 16;
        part1.ov = 32;
        part1.tw = 8;
        part1.th = 12;
        part1.td = 4;
        part1.mids = new int[] {2, 2, 1};
        part1.skipShell[2] = part1.skipShell[3] = true;
        part1.shell = part1.base.grow(0.1F, new boolean[] {false, false, true, true, false, false});
        part1.shade =
                (n, p, o, q) -> (n < 2 ? 0.9F : 1.0F) * (1.0F - 0.2F * smooth((o - 1.4F) / 2.1F));
        parts[1] = part1;
        float f = armHalf(bl);
        float g = armX(bl);

        for (int i = 0; i < 2; i++) {
            DollModel.Part part2 = new DollModel.Part();
            float h = i == 0 ? -1.0F : 1.0F;
            part2.px = h * 4.2F;
            part2.py = 5.55F;
            part2.pz = 0.0F;
            part2.base =
                    new DollModel.Box(
                            h * g, 2.5500002F, 0.0F, f, 3.0F, 2.0F, Math.min(0.9F, f - 0.25F));
            Arrays.fill(part2.base.puff, 0.35F);
            part2.base.puff[2] = part2.base.puff[3] = 0.15F;
            int j = i == 0 ? 0 : 1;
            part2.base.puff[j] = 0.0F;
            if (i == 0) {
                part2.u = 40;
                part2.v = 16;
                part2.ou = 40;
                part2.ov = 32;
            } else {
                part2.u = 32;
                part2.v = 48;
                part2.ou = 48;
                part2.ov = 48;
            }

            part2.tw = bl ? 3 : 4;
            part2.th = 12;
            part2.td = 4;
            part2.mids = new int[] {1, 2, 1};
            part2.skipShell[j] = true;
            boolean[] bl1 = new boolean[6];
            bl1[j] = true;
            part2.shell = part2.base.grow(0.1F, bl1);
            part2.shade =
                    (o, q, p, r) ->
                            (o == j ? 0.86F : 1.0F) * (1.0F - 0.08F * smooth((p - 1.6F) / 1.4F));
            parts[2 + i] = part2;
        }

        for (int k = 0; k < 2; k++) {
            DollModel.Part part3 = new DollModel.Part();
            float l = k == 0 ? -1.0F : 1.0F;
            part3.px = l * 2.15F;
            part3.py = 0.6F;
            part3.pz = 0.0F;
            part3.base = new DollModel.Box(l * 2.15F, -2.1999998F, 0.0F, 2.0F, 2.8F, 2.0F, 0.9F);
            Arrays.fill(part3.base.puff, 0.35F);
            int m = k == 0 ? 0 : 1;
            part3.base.puff[m] = 0.0F;
            part3.base.puff[1 - m] = 0.2F;
            part3.base.puff[2] = 0.0F;
            part3.base.puff[3] = 0.15F;
            if (k == 0) {
                part3.u = 0;
                part3.v = 16;
                part3.ou = 0;
                part3.ov = 32;
            } else {
                part3.u = 16;
                part3.v = 48;
                part3.ou = 0;
                part3.ov = 48;
            }

            part3.tw = 4;
            part3.th = 12;
            part3.td = 4;
            part3.mids = new int[] {1, 2, 1};
            part3.skipBase[2] = true;
            part3.skipShell[2] = part3.skipShell[m] = true;
            boolean[] bl2 = new boolean[6];
            bl2[2] = true;
            bl2[m] = true;
            part3.shell = part3.base.grow(0.1F, bl2);
            part3.shade =
                    (o, q, p, r) ->
                            (o == m ? 0.85F : 1.0F) * (1.0F - 0.22F * smooth((p - 0.9F) / 1.9F));
            parts[4 + k] = part3;
        }

        return parts;
    }

    public static DollModel.Mesh build(boolean bl, DollModel.Pixels pixels) {
        DollModel.Mesh mesh = new DollModel.Mesh();
        DollModel.Part[] parts = parts(bl);

        for (int i = 0; i < 6; i++) {
            DollModel.Buf buf = new DollModel.Buf();
            DollModel.Buf buf1 = new DollModel.Buf();
            faces(parts[i], parts[i].base, false, pixels, buf);
            faces(parts[i], parts[i].shell, true, pixels, buf);
            seams(parts[i], pixels, buf, buf1);
            mesh.v[i] = Arrays.copyOf(buf.v, buf.n * 8);
            mesh.c[i] = Arrays.copyOf(buf.c, buf.n);
            mesh.n[i] = buf.n;
            mesh.sv[i] = Arrays.copyOf(buf1.v, buf1.n * 8);
            mesh.sc[i] = Arrays.copyOf(buf1.c, buf1.n);
            mesh.sn[i] = buf1.n;
            mesh.qv[i] = heights(mesh.v[i], buf.n, parts[i].py);
            mesh.qs[i] = heights(mesh.sv[i], buf1.n, parts[i].py);
        }

        DollModel.Buf buf2 = new DollModel.Buf();
        trim(parts[1].base, buf2);
        mesh.tv = Arrays.copyOf(buf2.v, buf2.n * 8);
        mesh.tc = Arrays.copyOf(buf2.c, buf2.n);
        mesh.tn = buf2.n;
        return mesh;
    }

    private static float[] heights(float[] f, int i, float g) {
        float[] h = new float[i / 4];

        for (int j = 0; j < h.length; j++) {
            int k = j * 32;
            h[j] = (f[k + 1] + f[k + 9] + f[k + 17] + f[k + 25]) * 0.25F + g;
        }

        return h;
    }

    private static int gold(float f, float g, float h) {
        float i = Math.max(0.0F, f * 0.25F + g * 0.9F + h * 0.36F);
        float j = 0.68F + 0.45F * i * i;
        return rgb(0.96F * j, 0.74F * j, 0.3F * j);
    }

    private static void trim(DollModel.Box box, DollModel.Buf buf) {
        byte b = 24;
        byte c = 6;
        float[][] f = new float[b][3];
        float[][] g = new float[b][3];
        float h = 0.05F;

        for (int i = 0; i < b; i++) {
            double d = (Math.PI * 2) * i / b;
            float k = (float) Math.cos(d);
            float l = (float) Math.sin(d);
            float m = 0.0F;
            float n = 6.0F;

            for (int o = 0; o < 40; o++) {
                float p = (m + n) * 0.5F;
                if (box.sdf(k * p, 6.04F, l * p) < 0.0F) {
                    m = p;
                } else {
                    n = p;
                }
            }

            float cc = k * m;
            float cf = l * m;
            float q = 0.01F;
            float r = box.sdf(cc + q, 6.04F, cf) - box.sdf(cc - q, 6.04F, cf);
            float s = box.sdf(cc, 6.04F, cf + q) - box.sdf(cc, 6.04F, cf - q);
            float t = (float) Math.sqrt(r * r + s * s);
            r /= t;
            s /= t;
            g[i][0] = r;
            g[i][2] = s;
            float u = r * r * r * r;
            float v = h - 0.37F * u;
            f[i][0] = cc + r * v;
            f[i][1] = 6.04F;
            f[i][2] = cf + s * v;
        }

        float[][][] bo = new float[b][c][3];
        float[][][] bp = new float[b][c][3];

        for (int j = 0; j < b; j++) {
            float bs = g[j][0];
            float bu = g[j][2];

            for (int bx = 0; bx < c; bx++) {
                double e = (Math.PI * 2) * bx / c;
                float cg = (float) Math.cos(e);
                float cj = (float) Math.sin(e);
                float cm = bs * cj;
                float cp = cg;
                float cs = bu * cj;
                bp[j][bx][0] = cm;
                bp[j][bx][1] = cp;
                bp[j][bx][2] = cs;
                bo[j][bx][0] = f[j][0] + cm * 0.45F;
                bo[j][bx][1] = f[j][1] + cp * 0.45F;
                bo[j][bx][2] = f[j][2] + cs * 0.45F;
            }
        }

        for (int bq = 0; bq < b; bq++) {
            for (int bt = 0; bt < c; bt++) {
                int bv = (bq + 1) % b;
                int by = (bt + 1) % c;
                int[][] ca = new int[][] {{bq, bt}, {bv, bt}, {bv, by}, {bq, by}};
                float[] cd = bo[bq][bt];
                float[] ch = bo[bv][bt];
                float[] ck = bo[bq][by];
                float[] cn = bp[bq][bt];
                float cq = ch[0] - cd[0];
                float ct = ch[1] - cd[1];
                float cv = ch[2] - cd[2];
                float cx = ck[0] - cd[0];
                float w = ck[1] - cd[1];
                float x = ck[2] - cd[2];
                boolean bl =
                        (ct * x - cv * w) * cn[0]
                                        + (cv * cx - cq * x) * cn[1]
                                        + (cq * w - ct * cx) * cn[2]
                                < 0.0F;

                for (int y = 0; y < 4; y++) {
                    int[] z = ca[bl ? (4 - y) % 4 : y];
                    float[] ba = bo[z[0]][z[1]];
                    float[] bb = bp[z[0]][z[1]];
                    buf.add(
                            ba[0],
                            ba[1],
                            ba[2],
                            bb[0],
                            bb[1],
                            bb[2],
                            0.5F,
                            0.5F,
                            gold(bb[0], bb[1], bb[2]));
                }
            }
        }

        float br = f[b / 4][2] + 0.45F;
        DollModel.Box box1 = new DollModel.Box(0.0F, 5.84F, br + 0.12F, 1.0F, 0.72F, 0.32F, 0.26F);
        box1.puff[4] = 0.16F;
        float[] bw = new float[3];
        float[] bz = new float[3];

        for (int cb = 0; cb < 6; cb++) {
            int ce = UA[cb];
            int ci = VA[cb];
            float[] cl = nodes(box1.h[ce], box1.r, 1, 1);
            float[] co = nodes(box1.h[ci], box1.r, 1, 1);

            for (int cr = 0; cr + 1 < cl.length; cr++) {
                for (int cu = 0; cu + 1 < co.length; cu++) {
                    float[][] cw =
                            new float[][] {
                                {cl[cr], co[cu]},
                                {cl[cr + 1], co[cu]},
                                {cl[cr + 1], co[cu + 1]},
                                {cl[cr], co[cu + 1]}
                            };
                    float[][] cy = new float[4][];
                    float[][] cz = new float[4][];

                    for (int da = 0; da < 4; da++) {
                        box1.point(cb, cw[da][0], cw[da][1], bw);
                        box1.normal(cb, cw[da][0], cw[da][1], bz);
                        cy[da] = (float[]) bw.clone();
                        cz[da] = (float[]) bz.clone();
                    }

                    float db = cy[1][0] - cy[0][0];
                    float dc = cy[1][1] - cy[0][1];
                    float dd = cy[1][2] - cy[0][2];
                    float de = cy[3][0] - cy[0][0];
                    float df = cy[3][1] - cy[0][1];
                    float dg = cy[3][2] - cy[0][2];
                    float bc =
                            (dc * dg - dd * df) * cz[0][0]
                                    + (dd * de - db * dg) * cz[0][1]
                                    + (db * df - dc * de) * cz[0][2];
                    int[] bd = bc >= 0.0F ? new int[] {0, 1, 2, 3} : new int[] {0, 3, 2, 1};

                    for (int be : bd) {
                        float[] bf = cy[be];
                        float[] bg = cz[be];
                        float bh = Math.max(0.0F, bg[2]);
                        float bi = bf[0] / box1.h[0];
                        float bj = (bf[1] - box1.c[1]) / box1.h[1];
                        float bk = Math.max(0.0F, 1.0F - (float) Math.sqrt(bi * bi + bj * bj));
                        float bm =
                                Math.max(
                                        0.0F,
                                        1.0F
                                                - (float)
                                                                Math.sqrt(
                                                                        (bi + 0.38F) * (bi + 0.38F)
                                                                                + (bj - 0.42F)
                                                                                        * (bj
                                                                                                - 0.42F))
                                                        * 2.6F);
                        float bn = bh * (0.45F + 0.55F * bk) + Math.max(0.0F, bg[1]) * 0.3F;
                        buf.add(
                                bf[0],
                                bf[1],
                                bf[2],
                                bg[0],
                                bg[1],
                                bg[2],
                                0.5F,
                                0.5F,
                                rgb(
                                        0.06F + 0.2F * bn + 0.7F * bm * bh,
                                        0.38F + 0.5F * bn + 0.45F * bm * bh,
                                        0.17F + 0.25F * bn + 0.6F * bm * bh));
                    }
                }
            }
        }
    }

    public static void emitSplit(
            VertexConsumer vertexConsumer,
            float[] f,
            int[] i,
            int j,
            float[] g,
            float h,
            boolean bl,
            Matrix4f matrix4f,
            Matrix3f matrix3f,
            int k,
            int l) {
        int m = 0;

        for (int n = j / 4; m < n; m++) {
            if (g[m] < h == bl) {
                emitRange(vertexConsumer, f, i, m * 4, m * 4 + 4, matrix4f, matrix3f, k, l);
            }
        }
    }

    public static void emit(
            VertexConsumer vertexConsumer,
            float[] f,
            int[] i,
            int j,
            Matrix4f matrix4f,
            Matrix3f matrix3f,
            int k,
            int l) {
        emitRange(vertexConsumer, f, i, 0, j, matrix4f, matrix3f, k, l);
    }

    private static void emitRange(
            VertexConsumer vertexConsumer,
            float[] f,
            int[] i,
            int j,
            int k,
            Matrix4f matrix4f,
            Matrix3f matrix3f,
            int l,
            int m) {
        float g = matrix4f.m00();
        float h = matrix4f.m01();
        float n = matrix4f.m02();
        float o = matrix4f.m10();
        float p = matrix4f.m11();
        float q = matrix4f.m12();
        float r = matrix4f.m20();
        float s = matrix4f.m21();
        float t = matrix4f.m22();
        float u = matrix4f.m30();
        float v = matrix4f.m31();
        float w = matrix4f.m32();
        float x = matrix3f.m00();
        float y = matrix3f.m01();
        float z = matrix3f.m02();
        float ba = matrix3f.m10();
        float bb = matrix3f.m11();
        float bc = matrix3f.m12();
        float bd = matrix3f.m20();
        float be = matrix3f.m21();
        float bf = matrix3f.m22();
        int bg = j;

        for (int bh = j * 8; bg < k; bh += 8) {
            float bi = f[bh];
            float bj = f[bh + 1];
            float bk = f[bh + 2];
            float bl = f[bh + 3];
            float bm = f[bh + 4];
            float bn = f[bh + 5];
            float bo = x * bl + ba * bm + bd * bn;
            float bp = y * bl + bb * bm + be * bn;
            float bq = z * bl + bc * bm + bf * bn;
            float br = bo * bo + bp * bp + bq * bq;
            if (br > 1.0E-12F) {
                br = (float) (1.0 / Math.sqrt(br));
                bo *= br;
                bp *= br;
                bq *= br;
            }

            vertexConsumer.addVertex(
                    g * bi + o * bj + r * bk + u,
                    h * bi + p * bj + s * bk + v,
                    n * bi + q * bj + t * bk + w,
                    i[bg],
                    f[bh + 6],
                    f[bh + 7],
                    l,
                    m,
                    bo,
                    bp,
                    bq);
            bg++;
        }
    }

    private static final class Box {
        final float[] c = new float[3];
        final float[] h = new float[3];
        final float[] puff = new float[6];
        float r;

        Box(float f, float g, float h, float i, float j, float k, float l) {
            this.c[0] = f;
            this.c[1] = g;
            this.c[2] = h;
            this.h[0] = i;
            this.h[1] = j;
            this.h[2] = k;
            this.r = l;
        }

        DollModel.Box grow(float f, boolean[] bl) {
            DollModel.Box box1 = new DollModel.Box(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, this.r + f);

            for (int i = 0; i < 3; i++) {
                float g = this.c[i] - this.h[i] - (bl[i * 2 + 1] ? 0.0F : f);
                float hx = this.c[i] + this.h[i] + (bl[i * 2] ? 0.0F : f);
                box1.c[i] = (g + hx) * 0.5F;
                box1.h[i] = (hx - g) * 0.5F;
            }

            System.arraycopy(this.puff, 0, box1.puff, 0, 6);
            return box1;
        }

        void point(int i, float f, float g, float[] h) {
            int j = DollModel.K[i];
            int k = DollModel.UA[i];
            int l = DollModel.VA[i];
            float[] m = new float[3];
            m[j] = DollModel.SG[i] * this.h[j];
            m[k] = f;
            m[l] = g;
            this.round(m, h);
            float n = Math.max(0.0F, 1.0F - f / this.h[k] * (f / this.h[k]));
            float o = Math.max(0.0F, 1.0F - g / this.h[l] * (g / this.h[l]));
            h[j] += DollModel.SG[i] * this.puff[i] * n * o;
            h[0] += this.c[0];
            h[1] += this.c[1];
            h[2] += this.c[2];
        }

        void round(float[] f, float[] g) {
            float[] hx = new float[3];

            for (int i = 0; i < 3; i++) {
                float j = this.h[i] - this.r;
                hx[i] = Math.max(-j, Math.min(j, f[i]));
            }

            float m = f[0] - hx[0];
            float n = f[1] - hx[1];
            float k = f[2] - hx[2];
            float l = (float) Math.sqrt(m * m + n * n + k * k);
            if (l < 1.0E-6F) {
                g[0] = f[0];
                g[1] = f[1];
                g[2] = f[2];
            } else {
                g[0] = hx[0] + m / l * this.r;
                g[1] = hx[1] + n / l * this.r;
                g[2] = hx[2] + k / l * this.r;
            }
        }

        float sdf(float f, float g, float h) {
            float i = f - this.c[0];
            float j = g - this.c[1];
            float k = h - this.c[2];
            float l = Math.abs(i) - (this.h[0] - this.r);
            float m = Math.abs(j) - (this.h[1] - this.r);
            float n = Math.abs(k) - (this.h[2] - this.r);
            float o = Math.max(l, 0.0F);
            float p = Math.max(m, 0.0F);
            float q = Math.max(n, 0.0F);
            float rx =
                    (float) Math.sqrt(o * o + p * p + q * q)
                            + Math.min(Math.max(l, Math.max(m, n)), 0.0F)
                            - this.r;
            float s = Math.abs(i) / this.h[0];
            float t = Math.abs(j) / this.h[1];
            float u = Math.abs(k) / this.h[2];
            int v;
            float w;
            float x;
            float y;
            float z;
            if (s >= t && s >= u) {
                v = i > 0.0F ? 0 : 1;
                w = k;
                y = this.h[2];
                x = j;
                z = this.h[1];
            } else if (t >= u) {
                v = j > 0.0F ? 2 : 3;
                w = i;
                y = this.h[0];
                x = k;
                z = this.h[2];
            } else {
                v = k > 0.0F ? 4 : 5;
                w = i;
                y = this.h[0];
                x = j;
                z = this.h[1];
            }

            return rx
                    - this.puff[v]
                            * Math.max(0.0F, 1.0F - w / y * (w / y))
                            * Math.max(0.0F, 1.0F - x / z * (x / z));
        }

        void normal(int i, float f, float g, float[] h) {
            int j = DollModel.UA[i];
            int k = DollModel.VA[i];
            float l = this.h[j] * 0.004F;
            float m = this.h[k] * 0.004F;
            float[] n = new float[3];
            float[] o = new float[3];
            float[] p = new float[3];
            float[] q = new float[3];
            this.point(i, f - l, g, n);
            this.point(i, f + l, g, o);
            this.point(i, f, g - m, p);
            this.point(i, f, g + m, q);
            float rx = o[0] - n[0];
            float s = o[1] - n[1];
            float t = o[2] - n[2];
            float u = q[0] - p[0];
            float v = q[1] - p[1];
            float w = q[2] - p[2];
            float x = s * w - t * v;
            float y = t * u - rx * w;
            float z = rx * v - s * u;
            float ba = (float) Math.sqrt(x * x + y * y + z * z);
            if (ba < 1.0E-9F) {
                x = 0.0F;
                y = 0.0F;
                z = 0.0F;
                int bb = DollModel.K[i];
                if (bb == 0) {
                    x = 1.0F;
                } else if (bb == 1) {
                    y = 1.0F;
                } else {
                    z = 1.0F;
                }

                ba = 1.0F;
            }

            x /= ba;
            y /= ba;
            z /= ba;
            float bc = DollModel.K[i] == 0 ? x : (DollModel.K[i] == 1 ? y : z);
            if (bc * DollModel.SG[i] < 0.0F) {
                x = -x;
                y = -y;
                z = -z;
            }

            h[0] = x;
            h[1] = y;
            h[2] = z;
        }
    }

    private static final class Buf {
        float[] v = new float[1024];
        int[] c = new int[128];
        int n;

        void add(float f, float g, float h, float i, float j, float k, float l, float m, int n) {
            if ((this.n + 1) * 8 > this.v.length) {
                this.v = Arrays.copyOf(this.v, this.v.length * 2);
            }

            if (this.n + 1 > this.c.length) {
                this.c = Arrays.copyOf(this.c, this.c.length * 2);
            }

            int o = this.n * 8;
            this.v[o] = f;
            this.v[o + 1] = g;
            this.v[o + 2] = h;
            this.v[o + 3] = i;
            this.v[o + 4] = j;
            this.v[o + 5] = k;
            this.v[o + 6] = l;
            this.v[o + 7] = m;
            this.c[this.n++] = n;
        }
    }

    public static final class Mesh {
        public final float[][] v = new float[6][];
        public final float[][] sv = new float[6][];
        public final int[][] c = new int[6][];
        public final int[][] sc = new int[6][];
        public final int[] n = new int[6];
        public final int[] sn = new int[6];
        public final float[][] qv = new float[6][];
        public final float[][] qs = new float[6][];
        public float[] tv;
        public int[] tc;
        public int tn;
    }

    private static final class Part {
        float px;
        float py;
        float pz;
        DollModel.Box base;
        DollModel.Box shell;
        int u;
        int v;
        int ou;
        int ov;
        int tw;
        int th;
        int td;
        int[] segs = new int[] {1, 1, 1};
        int[] mids = new int[] {1, 1, 1};
        final boolean[] skipBase = new boolean[6];
        final boolean[] skipShell = new boolean[6];
        DollModel.Shade shade = (i, f, g, h) -> 1.0F;
    }

    public interface Pixels {
        int argb(int i, int j);
    }

    private interface Shade {
        float at(int i, float f, float g, float h);
    }
}
