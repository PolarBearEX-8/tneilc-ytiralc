package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.compat.Nums;
import dev.clarity.modules.visual.playermodel.DokiModel;
import dev.clarity.modules.visual.playermodel.ImportedModel;
import dev.clarity.modules.visual.playermodel.ImportedModelRenderer;

public final class EmoteModels {
    private static final EmoteModels.Shape KENNY = kenny();
    private static final Map<Object, EmoteModels.Shape> CUSTOM = new WeakHashMap<>();
    private static EmoteModels.Shape shape;
    private static ImportedModel model;
    private static DokiModel doki;
    private static float unit = 1.0F;
    private static float size = 1.0F;
    private static float height = 1.0F;
    private static final float[][] FRAME = new float[6][9];
    private static final float[][] ROT = new float[6][9];
    private static final float[][] POS = new float[6][3];
    private static final float[][] TIP = new float[2][3];
    private static final float[][] FOOT = new float[2][3];
    private static final double[][] KRIG = new double[6][12];
    private static final float[][] POSED = new float[6][15];
    private static final int[] DOKI = new int[] {1, 0, 3, 2, 5, 4};
    private static final int[] BONE = new int[] {0, 1, 3, 2, 5, 4};
    private static final float[] RT = new float[9];
    private static final float[] RU = new float[9];
    private static final float[] RL = new float[9];
    private static final float[] V = new float[3];
    private static final float[] HC = new float[3];
    private static final float[] HOOD = new float[] {0.0F, 0.28F, 0.0F};
    private static final float[] HB = new float[9];
    private static final float[] GROUND = new float[2];
    private static final float[] MT2 = new float[9];
    private static final float[] PICK = new float[9];
    private static final float[] SE = new float[7];
    private static final float[] E = new float[3];
    private static final float[] RA = new float[9];
    private static final float[] RB = new float[9];
    private static final float[] MT = new float[9];

    private EmoteModels() {}

    public static boolean active() {
        return shape != null;
    }

    public static float scale() {
        refresh();
        return shape == null ? 1.0F : unit * size / 0.05625F;
    }

    private static void refresh() {
        shape = null;
        model = null;
        doki = null;
        PlayerModel playerModel = PlayerModel.INSTANCE;
        if (playerModel != null && PlayerModel.isActive() && !PlayerModel.gothic()) {
            float f = (Float) playerModel.setting("Scale", 1.0F);
            if (playerModel.isCustomMode()) {
                ImportedModel importedModel =
                        ImportedModelRenderer.get(
                                playerModel.customModelFile(), playerModel.customZUp());
                if (importedModel == null || !importedModel.rigged) {
                    return;
                }

                EmoteModels.Shape shapex = of(importedModel);
                if (shapex == null || shapex.root[1] <= 0.0F) {
                    return;
                }

                shape = shapex;
                model = importedModel;
                height = Nums.clamp((Float) playerModel.setting("Model Height", 1.85F), 0.2F, 8.0F) * f;
                size = height;
                unit = shapex.root[1] / 12.0F;
            } else if (playerModel.dokiModel() != null) {
                DokiModel dokiModel = DokiModel.get(playerModel.dokiModel());
                EmoteModels.Shape shape1 = dokiModel == null ? null : of(dokiModel);
                if (shape1 == null || shape1.root[1] <= 0.0F) {
                    return;
                }

                shape = shape1;
                doki = dokiModel;
                height =
                        Nums.clamp((Float) playerModel.setting("Model Height", 1.85F), 0.2F, 8.0F)
                                * 1.08F
                                * f;
                size = height;
                unit = shape1.root[1] / 12.0F;
            } else {
                shape = KENNY;
                size = f;
                unit = 0.0225F;
            }
        }
    }

    private static EmoteModels.Shape kenny() {
        EmoteModels.Shape shapex = new EmoteModels.Shape();
        float f = 0.27F;
        float g = 0.3F;
        float h = 0.1F;
        float i = 0.28F;
        shapex.root[1] = 0.27F;
        set(shapex.joint[1], 0.0F, 0.4F, 0.0F);
        set(shapex.joint[2], -f, g, 0.0F);
        set(shapex.joint[3], f, g, 0.0F);
        set(shapex.joint[4], -h, 0.0F, 0.0F);
        set(shapex.joint[5], h, 0.0F, 0.0F);
        shapex.reach[2] = shapex.reach[3] = 0.3F;
        shapex.reach[4] = shapex.reach[5] = 0.27F;
        shapex.hand = 0.085F;
        shapex.roll = true;
        set(shapex.eye, 0.0F, i, 0.3F);
        set(shapex.crown, 0.0F, i + 0.36F, 0.0F);
        set(shapex.back, 0.0F, 0.3F, -0.2F);
        set(shapex.nape, 0.0F, 0.36F, -0.17F);
        shapex.headHalf = 0.33F;
        shapex.backHalf = 0.25F;
        set(shapex.boxC[0], 0.0F, 0.19F, 0.0F);
        set(shapex.boxH[0], 0.27F, 0.24F, 0.21F);
        set(shapex.boxC[1], 0.0F, i, 0.0F);
        set(shapex.boxH[1], 0.38F, 0.36F, 0.36F);

        for (int j = 2; j < 4; j++) {
            set(shapex.boxC[j], 0.0F, -0.15F, 0.0F);
            set(shapex.boxH[j], 0.085F, 0.235F, 0.085F);
        }

        for (int k = 4; k < 6; k++) {
            set(shapex.boxC[k], 0.0F, -0.135F, 0.02F);
            set(shapex.boxH[k], 0.09F, 0.135F, 0.12F);
        }

        shapex.solid =
                new float[][] {
                    {0.0F, 0.0F, 0.19F, 0.0F, 0.28F, 0.25F, 0.22F},
                    {1.0F, 0.0F, i, 0.0F, 0.39F, 0.37F, 0.37F},
                    {2.0F, 0.0F, -0.13F, 0.0F, 0.085F, 0.165F, 0.085F},
                    {2.0F, 0.0F, -0.3F, 0.0F, 0.095F, 0.095F, 0.095F},
                    {3.0F, 0.0F, -0.13F, 0.0F, 0.085F, 0.165F, 0.085F},
                    {3.0F, 0.0F, -0.3F, 0.0F, 0.095F, 0.095F, 0.095F},
                    {4.0F, 0.0F, -0.09F, 0.0F, 0.1F, 0.12F, 0.1F},
                    {4.0F, 0.0F, -0.215F, 0.04F, 0.11F, 0.056F, 0.16F},
                    {5.0F, 0.0F, -0.09F, 0.0F, 0.1F, 0.12F, 0.1F},
                    {5.0F, 0.0F, -0.215F, 0.04F, 0.11F, 0.056F, 0.16F}
                };
        return shapex;
    }

    public static EmoteModels.Shape kennyShape() {
        return KENNY;
    }

    public static EmoteModels.Shape of(ImportedModel importedModel) {
        return CUSTOM.computeIfAbsent(
                importedModel,
                object -> {
                    ArrayList<EmoteModels.Cloud> arrayList = new ArrayList<>();

                    for (ImportedModel.Part part : importedModel.parts) {
                        arrayList.add(new EmoteModels.Cloud(part.pos, part.bone, part.count));
                    }

                    return build(importedModel.pivot, arrayList);
                });
    }

    public static EmoteModels.Shape of(DokiModel dokiModel) {
        return CUSTOM.computeIfAbsent(
                dokiModel,
                object -> {
                    byte[] b = new byte[dokiModel.vertCount];

                    for (int i = 0; i < b.length; i++) {
                        int j =
                                dokiModel.wB[i] > dokiModel.wA[i]
                                        ? dokiModel.b1[i]
                                        : dokiModel.b0[i];
                        b[i] = (byte) (j >= 0 && j <= 5 ? DOKI[j] : 0);
                    }

                    float[] f = new float[18];

                    for (int k = 0; k < 6; k++) {
                        System.arraycopy(dokiModel.joints, k * 3, f, DOKI[k] * 3, 3);
                    }

                    return build(
                            f,
                            List.of(new EmoteModels.Cloud(dokiModel.pos, b, dokiModel.vertCount)));
                });
    }

    private static EmoteModels.Shape build(float[] f, List<EmoteModels.Cloud> list) {
        int[] i = new int[6];

        for (EmoteModels.Cloud cloud : (Iterable<EmoteModels.Cloud>) list) {
            if (cloud.bone != null) {
                for (int j = 0; j < cloud.count; j++) {
                    i[cloud.bone[j]]++;
                }
            }
        }

        for (int v = 2; v < 6; v++) {
            if (i[v] == 0) {
                return null;
            }
        }

        EmoteModels.Shape shapex = new EmoteModels.Shape();
        shapex.root[0] = (f[12] + f[15]) / 2.0F;
        shapex.root[1] = (f[13] + f[16]) / 2.0F;
        shapex.root[2] = (f[14] + f[17]) / 2.0F;
        float[][] w = new float[6][3];

        for (EmoteModels.Cloud cloud1 : (Iterable<EmoteModels.Cloud>) list) {
            if (cloud1.bone != null) {
                for (int k = 0; k < cloud1.count; k++) {
                    byte b = cloud1.bone[k];
                    if (b >= 2) {
                        for (int l = 0; l < 3; l++) {
                            w[b][l] = w[b][l] + (cloud1.pos[k * 3 + l] - f[b * 3 + l]);
                        }
                    }
                }
            }
        }

        for (int x = 2; x < 6; x++) {
            float bb = (float) Math.sqrt(w[x][0] * w[x][0] + w[x][1] * w[x][1] + w[x][2] * w[x][2]);
            if (bb < 1.0E-6F) {
                set(w[x], 0.0F, -1.0F, 0.0F);
            } else {
                set(w[x], w[x][0] / bb, w[x][1] / bb, w[x][2] / bb);
            }
        }

        for (EmoteModels.Cloud cloud2 : (Iterable<EmoteModels.Cloud>) list) {
            if (cloud2.bone != null) {
                for (int bd = 0; bd < cloud2.count; bd++) {
                    byte d = cloud2.bone[bd];
                    if (d >= 2) {
                        float bj =
                                (cloud2.pos[bd * 3] - f[d * 3]) * w[d][0]
                                        + (cloud2.pos[bd * 3 + 1] - f[d * 3 + 1]) * w[d][1]
                                        + (cloud2.pos[bd * 3 + 2] - f[d * 3 + 2]) * w[d][2];
                        if (bj > shapex.reach[d]) {
                            shapex.reach[d] = bj;
                        }
                    }
                }
            }
        }

        for (int y = 1; y < 6; y++) {
            if (i[y] > 0) {
                set(
                        shapex.joint[y],
                        f[y * 3] - shapex.root[0],
                        f[y * 3 + 1] - shapex.root[1],
                        f[y * 3 + 2] - shapex.root[2]);
            } else {
                set(shapex.joint[y], 0.0F, shapex.root[1] * 0.9F, 0.0F);
            }
        }

        for (int z = 2; z < 6; z++) {
            align(w[z][0], w[z][1], w[z][2], 0.0F, -1.0F, 0.0F, shapex.rest[z]);
        }

        float[][] ba = new float[6][3];
        float[][] bc = new float[6][3];

        for (int be = 0; be < 6; be++) {
            set(ba[be], Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
            set(bc[be], -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE);
        }

        for (EmoteModels.Cloud cloud3 : (Iterable<EmoteModels.Cloud>) list) {
            for (int bk = 0; bk < cloud3.count; bk++) {
                byte c = cloud3.bone == null ? 0 : cloud3.bone[bk];
                float g = c == 0 ? shapex.root[0] : f[c * 3];
                float h = c == 0 ? shapex.root[1] : f[c * 3 + 1];
                float m = c == 0 ? shapex.root[2] : f[c * 3 + 2];
                float n = cloud3.pos[bk * 3] - g;
                float o = cloud3.pos[bk * 3 + 1] - h;
                float p = cloud3.pos[bk * 3 + 2] - m;
                float[] q = shapex.rest[c];
                float r = q[0] * n + q[1] * o + q[2] * p;
                float s = q[3] * n + q[4] * o + q[5] * p;
                float t = q[6] * n + q[7] * o + q[8] * p;
                ba[c][0] = Math.min(ba[c][0], r);
                ba[c][1] = Math.min(ba[c][1], s);
                ba[c][2] = Math.min(ba[c][2], t);
                bc[c][0] = Math.max(bc[c][0], r);
                bc[c][1] = Math.max(bc[c][1], s);
                bc[c][2] = Math.max(bc[c][2], t);
            }
        }

        for (int bf = 0; bf < 6; bf++) {
            if (!(ba[bf][0] > bc[bf][0])) {
                for (int bh = 0; bh < 3; bh++) {
                    shapex.boxC[bf][bh] = (ba[bf][bh] + bc[bf][bh]) / 2.0F;
                    shapex.boxH[bf][bh] = (bc[bf][bh] - ba[bf][bh]) / 2.0F;
                }
            }
        }

        shapex.hand = Math.max(0.01F, Math.min(shapex.boxH[2][0], shapex.boxH[2][2]));
        if (i[1] > 0) {
            set(shapex.eye, shapex.boxC[1][0], shapex.boxC[1][1], shapex.boxC[1][2]);
            set(shapex.crown, shapex.boxC[1][0], bc[1][1], shapex.boxC[1][2]);
        } else {
            set(shapex.eye, 0.0F, bc[0][1] * 0.9F - shapex.joint[1][1], shapex.boxC[0][2]);
            set(shapex.crown, 0.0F, bc[0][1] - shapex.joint[1][1], shapex.boxC[0][2]);
        }

        float bg = (shapex.joint[2][1] + shapex.joint[3][1]) / 2.0F;
        float bi = Math.abs(shapex.joint[2][0] - shapex.joint[3][0]) / 2.0F;
        shapex.backHalf = bi * 0.8F;
        shapex.headHalf = i[1] > 0 ? Math.min(shapex.boxH[1][0], shapex.boxH[1][2]) : bi * 0.6F;
        float bl = -Float.MAX_VALUE;
        float bm = Float.MAX_VALUE;
        float bn = Float.MAX_VALUE;
        float bo = f[3];
        float bp = f[5];
        float bq = Math.max(0.02F, shapex.headHalf);

        for (EmoteModels.Cloud cloud4 : (Iterable<EmoteModels.Cloud>) list) {
            if (cloud4.bone != null) {
                for (int br = 0; br < cloud4.count; br++) {
                    float bs = cloud4.pos[br * 3];
                    float bt = cloud4.pos[br * 3 + 1];
                    float bu = cloud4.pos[br * 3 + 2];
                    if (cloud4.bone[br] == 1
                            && Math.abs(bs - bo) < bq * 0.35F
                            && Math.abs(bu - bp) < bq * 0.6F) {
                        bl = Math.max(bl, bt - f[4]);
                    }

                    if (cloud4.bone[br] == 0 && !(Math.abs(bs - shapex.root[0]) > bi * 0.6F)) {
                        float u = (bt - shapex.root[1]) / Math.max(1.0E-4F, bg);
                        if (u > 0.55F && u < 0.95F) {
                            bm = Math.min(bm, bu - shapex.root[2]);
                        }

                        if (u > 0.85F && u < 1.15F) {
                            bn = Math.min(bn, bu - shapex.root[2]);
                        }
                    }
                }
            }
        }

        if (bl > 0.0F) {
            shapex.crown[1] = bl;
        }

        if (bm == Float.MAX_VALUE) {
            bm = ba[0][2];
        }

        if (bn == Float.MAX_VALUE) {
            bn = bm;
        }

        set(shapex.back, 0.0F, bg * 0.86F, bm);
        set(shapex.nape, 0.0F, bg, bn);
        swap(shapex, 2, 3);
        swap(shapex, 4, 5);
        return shapex;
    }

    private static void swap(EmoteModels.Shape shape, int i, int j) {
        float[][][] f = new float[][][] {shape.joint, shape.rest, shape.boxC, shape.boxH};

        for (float[][] g : f) {
            float[] h = g[i];
            g[i] = g[j];
            g[j] = h;
        }

        float k = shape.reach[i];
        shape.reach[i] = shape.reach[j];
        shape.reach[j] = k;
    }

    static void solve(float[] f, boolean bl) {
        EmoteModels.Shape shapex = shape;
        if (shapex != null) {
            rot(f, 3, RT);
            System.arraycopy(RT, 0, FRAME[0], 0, 9);
            rot(f, 10, FRAME[1]);
            float g = f[0] * unit;
            float h = f[1] * unit;
            float i = f[2] * unit;
            set(POS[0], g, h, i);

            for (int j = 1; j < 6; j++) {
                float[] k = shapex.joint[j];
                set(
                        POS[j],
                        g + RT[0] * k[0] + RT[1] * k[1] + RT[2] * k[2],
                        h + RT[3] * k[0] + RT[4] * k[1] + RT[5] * k[2],
                        i + RT[6] * k[0] + RT[7] * k[1] + RT[8] * k[2]);
            }

            float bn = 0.0F;
            float bo = 0.0F;

            for (int l = 0; l < 2; l++) {
                boolean bl1 = l == 0;
                int m = bl1 ? 14 : 22;
                float n = bl1 ? -1.0F : 1.0F;
                float o = bl ? 0.5F : 1.0F;
                rot(f, m + 3, RU);
                bend(RU, f[m + 7], RL);
                float p = f[m] + RU[0] * n * o - RU[1] * 4.0F;
                float q = f[m + 1] + RU[3] * n * o - RU[4] * 4.0F;
                float r = f[m + 2] + RU[6] * n * o - RU[7] * 4.0F;
                float s = p - RL[1] * 7.0F;
                float t = q - RL[4] * 7.0F;
                float u = r - RL[7] * 7.0F;
                float v = 1.0F - smooth(1.5F, 3.5F, t);
                float[] w = FRAME[2 + l];
                aim(RL, s - f[m], t - f[m + 1], u - f[m + 2], w);
                if (shapex.roll) {
                    float x = RT[1] * -w[1] + RT[4] * -w[4] + RT[7] * -w[7];
                    rollAbout(
                            RT[2],
                            RT[5],
                            RT[8],
                            0.28F * Math.max(0.0F, Math.min(1.0F, 1.0F - x)) * n,
                            w);
                }

                float[] cj = TIP[l];
                float[] y = POS[2 + l];
                float z = shapex.reach[2 + l];
                set(cj, y[0] - w[1] * z, y[1] - w[4] * z, y[2] - w[7] * z);
                if (shapex.roll) {
                    clearHood(shapex, l, 1.0F);
                }

                GROUND[l] = v;
                if (v > 0.0F) {
                    bn += v * (0.95F * shapex.hand - cj[1]);
                    bo += v;
                }

                int ba = bl1 ? 30 : 38;
                rot(f, ba + 3, RU);
                bend(RU, f[ba + 7], RL);
                float bb = f[ba] - RU[1] * 6.0F;
                float bc = f[ba + 1] - RU[4] * 6.0F;
                float bd = f[ba + 2] - RU[7] * 6.0F;
                float be = bb - RL[1] * 6.0F;
                float bf = bc - RL[4] * 6.0F;
                float bg = bd - RL[7] * 6.0F;
                float[] bh = FRAME[4 + l];
                aim(RL, be - f[ba], bf - f[ba + 1], bg - f[ba + 2], bh);
                float[] bi = FOOT[l];
                float[] bj = POS[4 + l];
                float bk = shapex.reach[4 + l];
                set(bi, bj[0] - bh[1] * bk, bj[1] - bh[4] * bk, bj[2] - bh[7] * bk);
                float bm = 1.0F - smooth(2.5F, 4.5F, bf);
                if (bm > 0.0F) {
                    bn += bm * -bi[1];
                    bo += bm;
                }
            }

            float bp = bn / Math.max(bo, 1.0F);

            for (int bq = 0; bq < 6; bq++) {
                POS[bq][1] = POS[bq][1] + bp;
            }

            for (int br = 0; br < 2; br++) {
                TIP[br][1] = TIP[br][1] + bp;
                FOOT[br][1] = FOOT[br][1] + bp;
            }

            clearHead(shapex);
            float bs = 0.0F;
            if (shapex.solid != null) {
                for (float[] ca : shapex.solid) {
                    bs = Math.min(bs, lowest(ca, FRAME[(int) ca[0]], POS[(int) ca[0]], false));
                }
            } else {
                for (int bt = 0; bt < 6; bt++) {
                    bs = Math.min(bs, lowest(shapex, bt, FRAME[bt], true));
                }
            }

            if (bs < 0.0F) {
                for (int bu = 0; bu < 6; bu++) {
                    POS[bu][1] = POS[bu][1] - bs;
                }

                for (int bv = 0; bv < 2; bv++) {
                    TIP[bv][1] = TIP[bv][1] - bs;
                    FOOT[bv][1] = FOOT[bv][1] - bs;
                }
            }

            for (int bw = 0; bw < 6; bw++) {
                mul(FRAME[bw], shapex.rest[bw], ROT[bw]);
            }

            for (int bx = 0; bx < 2; bx++) {
                float by = GROUND[bx];
                if (!(by <= 0.0F)) {
                    float[] bz = POS[2 + bx];
                    float[] cb = TIP[bx];
                    float[] cc = FRAME[2 + bx];
                    float cd = cb[0];
                    float ce = cb[1] + (0.95F * shapex.hand - cb[1]) * by;
                    float cf = cb[2];
                    float cg = cd - bz[0];
                    float ch = ce - bz[1];
                    float ci = cf - bz[2];
                    float ck = (float) Math.sqrt(cg * cg + ch * ch + ci * ci);
                    float cl = shapex.reach[2 + bx];
                    if (!(ck < 1.0E-4F) && !(cl < 1.0E-4F)) {
                        float cm = Math.max(0.8F, Math.min(1.4F, ck / cl));
                        System.arraycopy(cc, 0, RU, 0, 9);
                        aim(RU, cg, ch, ci, cc);
                        set(
                                cb,
                                bz[0] - cc[1] * cl * cm,
                                bz[1] - cc[4] * cl * cm,
                                bz[2] - cc[7] * cl * cm);

                        for (int cn = 0; cn < 3; cn++) {
                            cc[cn * 3 + 1] = cc[cn * 3 + 1] * cm;
                        }

                        mul(cc, shapex.rest[2 + bx], ROT[2 + bx]);

                        for (int co = 0; co < 3; co++) {
                            cc[co * 3 + 1] = cc[co * 3 + 1] / cm;
                        }
                    }
                }
            }
        }
    }

    public static float handPx() {
        return shape == null ? 2.0F : shape.hand / unit;
    }

    private static void clearHood(EmoteModels.Shape shape, int i, float f) {
        if (!(f <= 0.0F)) {
            point(1, HOOD, HC);
            float[] g = TIP[i];
            float[] h = POS[2 + i];
            float[] j = FRAME[2 + i];
            float k = 0.38F + shape.hand + 0.01F;
            float l = shape.reach[2 + i];

            for (int m = 0; m < 3; m++) {
                float n = g[0] - HC[0];
                float o = g[1] - HC[1];
                float p = g[2] - HC[2];
                float q = (float) Math.sqrt(n * n + o * o + p * p);
                if (q >= k || q < 1.0E-4F) {
                    return;
                }

                float r = (k - q) / q * f;
                System.arraycopy(j, 0, RU, 0, 9);
                aim(RU, g[0] + n * r - h[0], g[1] + o * r - h[1], g[2] + p * r - h[2], j);
                set(g, h[0] - j[1] * l, h[1] - j[4] * l, h[2] - j[7] * l);
            }
        }
    }

    private static void clearHead(EmoteModels.Shape shape) {
        if (!(headLow(shape, FRAME[1]) >= 0.0F)) {
            float f = RT[0];
            float g = RT[3];
            float h = RT[6];
            float i = -Float.MAX_VALUE;
            System.arraycopy(FRAME[1], 0, HB, 0, 9);
            boolean bl = false;

            for (int j = 1; j <= 24 && i < 0.0F; j++) {
                for (int b = -1; b <= 1; b += 2) {
                    System.arraycopy(HB, 0, MT2, 0, 9);
                    rollAbout(f, g, h, b * j * 0.05F, MT2);
                    float k = headLow(shape, MT2);
                    if (k > i) {
                        i = k;
                        bl = true;
                        System.arraycopy(MT2, 0, PICK, 0, 9);
                    }
                }
            }

            if (bl) {
                System.arraycopy(PICK, 0, FRAME[1], 0, 9);
            }
        }
    }

    private static float headLow(EmoteModels.Shape shape, float[] f) {
        return shape.solid != null
                ? lowest(shape.solid[1], f, POS[1], false)
                : lowest(shape, 1, f, true);
    }

    private static float lowest(EmoteModels.Shape shape, int i, float[] f, boolean bl) {
        float[] g = shape.boxC[i];
        float[] h = shape.boxH[i];
        SE[1] = g[0];
        SE[2] = g[1];
        SE[3] = g[2];
        SE[4] = h[0];
        SE[5] = h[1];
        SE[6] = h[2];
        return lowest(SE, f, POS[i], bl);
    }

    private static float lowest(float[] f, float[] g, float[] h, boolean bl) {
        float i = h[1] + g[3] * f[1] + g[4] * f[2] + g[5] * f[3];
        float j = g[3] * f[4];
        float k = g[4] * f[5];
        float l = g[5] * f[6];
        return i
                - (bl
                        ? Math.abs(j) + Math.abs(k) + Math.abs(l)
                        : (float) Math.sqrt(j * j + k * k + l * l));
    }

    public static float[] eye() {
        point(1, shape.eye, E);

        for (int i = 0; i < 3; i++) {
            E[i] = E[i] / unit;
        }

        return E;
    }

    public static void hand(boolean bl, float[] f, float[] g) {
        System.arraycopy(FRAME[bl ? 2 : 3], 0, f, 0, 9);
        float[] h = TIP[bl ? 0 : 1];
        float i = size / 0.05625F;
        g[0] = h[0] * i;
        g[1] = h[1] * i;
        g[2] = h[2] * i;
    }

    public static void frame(int i, float[] f, float[] g) {
        EmoteModels.Shape shapex = shape;
        if (i == 4) {
            System.arraycopy(FRAME[0], 0, f, 0, 9);
            point(0, shapex.nape, g);
        } else if (i >= 2) {
            System.arraycopy(FRAME[i], 0, f, 0, 9);
            float[] h = TIP[i - 2];
            set(g, h[0], h[1], h[2]);
        } else if (i == 0) {
            System.arraycopy(FRAME[1], 0, f, 0, 9);
            V[0] = shapex.crown[0];
            V[1] = shapex.crown[1] - 0.225F / size;
            V[2] = shapex.crown[2];
            point(1, V, g);
        } else {
            System.arraycopy(FRAME[0], 0, f, 0, 9);
            point(0, shapex.back, g);
        }

        for (int j = 0; j < 3; j++) {
            g[j] /= unit;
        }
    }

    public static void box(int i, float[] f, float[] g, float[] h) {
        EmoteModels.Shape shapex = shape;
        System.arraycopy(FRAME[i], 0, f, 0, 9);
        point(i, shapex.boxC[i], g);

        for (int j = 0; j < 3; j++) {
            g[j] /= unit;
            h[j] = Math.max(shapex.boxH[i][j], 0.001F) / unit;
        }
    }

    private static void point(int i, float[] f, float[] g) {
        float[] h = FRAME[i];
        float[] j = POS[i];
        g[0] = j[0] + h[0] * f[0] + h[1] * f[1] + h[2] * f[2];
        g[1] = j[1] + h[3] * f[0] + h[4] * f[1] + h[5] * f[2];
        g[2] = j[2] + h[6] * f[0] + h[7] * f[1] + h[8] * f[2];
    }

    static void render(PoseStack poseStack, double d, double e, double f, double g) {
        EmoteModels.Shape shapex = shape;
        if (shapex != null) {
            if (model != null) {
                for (int q = 0; q < 6; q++) {
                    float[] r = POSED[q];
                    float[] t = ROT[BONE[q]];
                    float[] v = POS[BONE[q]];
                    System.arraycopy(t, 0, r, 0, 9);
                    r[9] = v[0];
                    r[10] = v[1];
                    r[11] = v[2];
                    if (q == 0) {
                        r[12] = shapex.root[0];
                        r[13] = shapex.root[1];
                        r[14] = shapex.root[2];
                    } else {
                        r[12] = model.pivot[q * 3];
                        r[13] = model.pivot[q * 3 + 1];
                        r[14] = model.pivot[q * 3 + 2];
                    }
                }

                PlayerModel.drawPosed(poseStack, d, e, f, g, null, model, null, height, POSED);
            } else if (doki != null) {
                for (int p = 0; p < 6; p++) {
                    byte b = (byte) (DOKI[p] == 1 ? 1 : (DOKI[p] == 0 ? 0 : p));
                    float[] s = POSED[p];
                    float[] u = POS[b];
                    System.arraycopy(ROT[b], 0, s, 0, 9);
                    s[9] = u[0];
                    s[10] = u[1];
                    s[11] = u[2];
                    if (b == 0) {
                        s[12] = shapex.root[0];
                        s[13] = shapex.root[1];
                        s[14] = shapex.root[2];
                    } else {
                        System.arraycopy(doki.joints, p * 3, s, 12, 3);
                    }
                }

                PlayerModel.drawPosed(poseStack, d, e, f, g, null, null, doki, height, POSED);
            } else {
                int[] i = new int[] {0, 1, 2, 3, 4, 5};

                for (int j = 0; j < 6; j++) {
                    double[] h = KRIG[i[j]];
                    float[] k = ROT[j];
                    float[] l = POS[j];

                    for (int m = 0; m < 3; m++) {
                        float n = m == 0 ? -1.0F : 1.0F;

                        for (int o = 0; o < 3; o++) {
                            h[m * 4 + o] = n * (o == 0 ? -1.0F : 1.0F) * k[m * 3 + o];
                        }

                        h[m * 4 + 3] = n * l[m];
                    }
                }

                PlayerModel.drawPosed(poseStack, d, e, f, g, KRIG, null, null, 0.0F, null);
            }
        }
    }

    private static void aim(float[] f, float g, float h, float i, float[] j) {
        float k = (float) Math.sqrt(g * g + h * h + i * i);
        if (k < 1.0E-4F) {
            System.arraycopy(f, 0, j, 0, 9);
        } else {
            align(-f[1], -f[4], -f[7], g / k, h / k, i / k, RA);
            mul(RA, f, j);
        }
    }

    private static void align(float f, float g, float h, float i, float j, float k, float[] l) {
        float m = g * k - h * j;
        float n = h * i - f * k;
        float o = f * j - g * i;
        float p = f * i + g * j + h * k;
        if (p < -0.9999F) {
            float w = Math.abs(f) < 0.9F ? 1.0F : 0.0F;
            float r = w == 1.0F ? 0.0F : 1.0F;
            float s = g * 0.0F - h * r;
            float t = h * w - f * 0.0F;
            float u = f * r - g * w;
            float v = (float) Math.sqrt(s * s + t * t + u * u);
            s /= v;
            t /= v;
            u /= v;
            l[0] = 2.0F * s * s - 1.0F;
            l[1] = 2.0F * s * t;
            l[2] = 2.0F * s * u;
            l[3] = 2.0F * t * s;
            l[4] = 2.0F * t * t - 1.0F;
            l[5] = 2.0F * t * u;
            l[6] = 2.0F * u * s;
            l[7] = 2.0F * u * t;
            l[8] = 2.0F * u * u - 1.0F;
        } else {
            float q = 1.0F / (1.0F + p);
            l[0] = p + q * m * m;
            l[1] = q * m * n - o;
            l[2] = q * m * o + n;
            l[3] = q * m * n + o;
            l[4] = p + q * n * n;
            l[5] = q * n * o - m;
            l[6] = q * m * o - n;
            l[7] = q * n * o + m;
            l[8] = p + q * o * o;
        }
    }

    private static void rollAbout(float f, float g, float h, float i, float[] j) {
        if (i != 0.0F) {
            float k = (float) Math.cos(i);
            float l = (float) Math.sin(i);
            float m = 1.0F - k;
            RB[0] = m * f * f + k;
            RB[1] = m * f * g - l * h;
            RB[2] = m * f * h + l * g;
            RB[3] = m * f * g + l * h;
            RB[4] = m * g * g + k;
            RB[5] = m * g * h - l * f;
            RB[6] = m * f * h - l * g;
            RB[7] = m * g * h + l * f;
            RB[8] = m * h * h + k;
            mul(RB, j, j);
        }
    }

    private static void mul(float[] f, float[] g, float[] h) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                MT[i * 3 + j] = f[i * 3] * g[j] + f[i * 3 + 1] * g[3 + j] + f[i * 3 + 2] * g[6 + j];
            }
        }

        System.arraycopy(MT, 0, h, 0, 9);
    }

    private static void bend(float[] f, float g, float[] h) {
        double d = Math.toRadians(g);
        float i = (float) Math.cos(d);
        float j = (float) Math.sin(d);

        for (int k = 0; k < 3; k++) {
            float l = f[k * 3 + 1];
            float m = f[k * 3 + 2];
            h[k * 3] = f[k * 3];
            h[k * 3 + 1] = l * i + m * j;
            h[k * 3 + 2] = -l * j + m * i;
        }
    }

    private static void rot(float[] f, int i, float[] g) {
        float h = f[i];
        float j = f[i + 1];
        float k = f[i + 2];
        float l = f[i + 3];
        g[0] = 1.0F - 2.0F * (j * j + k * k);
        g[1] = 2.0F * (h * j - k * l);
        g[2] = 2.0F * (h * k + j * l);
        g[3] = 2.0F * (h * j + k * l);
        g[4] = 1.0F - 2.0F * (h * h + k * k);
        g[5] = 2.0F * (j * k - h * l);
        g[6] = 2.0F * (h * k - j * l);
        g[7] = 2.0F * (j * k + h * l);
        g[8] = 1.0F - 2.0F * (h * h + j * j);
    }

    private static void set(float[] f, float g, float h, float i) {
        f[0] = g;
        f[1] = h;
        f[2] = i;
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private record Cloud(float[] pos, byte[] bone, int count) {}

    public static final class Shape {
        public final float[][] joint = new float[6][3];
        public final float[][] rest = new float[6][9];
        final float[] reach = new float[6];
        final float[][] boxC = new float[6][3];
        final float[][] boxH = new float[6][3];
        public final float[] root = new float[3];
        public final float[] eye = new float[3];
        public final float[] crown = new float[3];
        public final float[] back = new float[3];
        public final float[] nape = new float[3];
        public float headHalf;
        public float backHalf;
        float[][] solid;
        float hand;
        boolean roll;

        Shape() {
            for (float[] f : this.rest) {
                f[0] = 1.0F;
                f[4] = 1.0F;
                f[8] = 1.0F;
            }
        }
    }
}
