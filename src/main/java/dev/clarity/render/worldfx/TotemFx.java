package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;

public final class TotemFx {
    public static final String[] STYLES =
            new String[] {
                "Ascension", "Shockwave", "Halo Burst", "Rune Circle", "Supernova", "Soul Spiral", "Reform"
            };
    public static final float[] LIFE = new float[] {1.9F, 1.3F, 1.7F, 2.2F, 1.4F, 2.0F, 2.4F};
    static final int P_GLOW = 0;
    static final int P_RING = 1;
    static final int P_PILLAR = 2;
    static final int P_RIBBON = 3;
    static final int P_SPARK = 4;
    static final int P_RUNE = 5;
    static final int P_SHARD = 6;
    static final int P_RAY = 7;
    static final int P_MOTE = 8;
    private static float[] body;
    private static float bx;
    private static float by;
    private static float bz;
    private static float H;
    private static float S;
    private static float[] c1;
    private static float[] c2;
    private static final float[] DEF = new float[90];

    private TotemFx() {}

    public static int style(String string) {
        if (string != null) {
            for (int i = 0; i < STYLES.length; i++) {
                if (STYLES[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return 0;
    }

    public static void setBody(float[] f) {
        body = f;
    }

    public static void build(
            TargetFx.Sink sink,
            int i,
            float f,
            float g,
            float h,
            float j,
            float k,
            float l,
            float m,
            float[] n,
            float[] o,
            float[] p,
            float[] q,
            float r) {
        if (i >= 0 && i < STYLES.length && !(k < 0.0F) && !(k > LIFE[i])) {
            FxPrims.begin(sink, p, q);
            bx = f;
            by = g;
            bz = h;
            H = j;
            S = m;
            c1 = n;
            c2 = o;
            float s = k / LIFE[i];
            switch (i) {
                case 0:
                    ascension(k, s, l, r);
                    break;
                case 1:
                    shockwave(k, s, l, r);
                    break;
                case 2:
                    halo(k, s, l, r);
                    break;
                case 3:
                    runes(k, s, l, r);
                    break;
                case 4:
                    supernova(k, s, l, r);
                    break;
                case 5:
                    spiral(k, s, l, r);
                    break;
                case 6:
                    reform(k, l, r);
            }
        }
    }

    private static void ground(float f, float g, float h, int i, float j) {
        FxPrims.plane(bx, by + f, bz, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, g, g, h, i, j);
    }

    private static void pillar(float f, float g, float h, float i, float j, float k) {
        byte b = 28;

        for (int l = 0; l < b; l++) {
            double d = l * Math.PI * 2.0 / b;
            double e = (l + 1) * Math.PI * 2.0 / b;
            float m = (float) Math.cos(d);
            float n = (float) Math.sin(d);
            float o = (float) Math.cos(e);
            float p = (float) Math.sin(e);
            float q = (float) l / b;
            float r = (float) (l + 1) / b;
            FxPrims.tri(
                    bx + m * f,
                    by + h,
                    bz + n * f,
                    q,
                    0.0F,
                    bx + o * f,
                    by + h,
                    bz + p * f,
                    r,
                    0.0F,
                    bx + o * g,
                    by + i,
                    bz + p * g,
                    r,
                    1.0F,
                    j,
                    2,
                    k);
            FxPrims.tri(
                    bx + m * f,
                    by + h,
                    bz + n * f,
                    q,
                    0.0F,
                    bx + o * g,
                    by + i,
                    bz + p * g,
                    r,
                    1.0F,
                    bx + m * g,
                    by + i,
                    bz + n * g,
                    q,
                    1.0F,
                    j,
                    2,
                    k);
        }
    }

    private static void helix(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float[] o,
            float[] p) {
        byte b = 34;
        float q = Math.max(0.0F, k - l);
        if (!(k <= q)) {
            float r = 0.0F;
            float s = 0.0F;
            float t = 0.0F;

            for (int u = 0; u <= b; u++) {
                float v = q + (k - q) * u / b;
                double d = f + v * g * Math.PI * 2.0;
                float w = h * (1.0F - 0.35F * v);
                float x = bx + (float) Math.cos(d) * w;
                float y = by + i + (j - i) * v;
                float z = bz + (float) Math.sin(d) * w;
                if (u > 0) {
                    float ba = (float) u / b;
                    FxPrims.mixColor(o, p, v);
                    float bb = m * (0.25F + 0.75F * ba);
                    FxPrims.taper(r, s, t, x, y, z, bb * 0.8F, bb, ba - 1.0F / b, ba, n, 3, ba);
                }

                r = x;
                s = y;
                t = z;
            }

            FxPrims.color(p);
            FxPrims.whiten(0.5F);
            FxPrims.bill(r, s, t, m * 1.8F, n, 0, 0.0F);
        }
    }

    private static void ascension(float f, float g, float h, float i) {
        float j = FxPrims.smooth(0.0F, 0.12F, g);
        float k = 1.0F - FxPrims.smooth(0.55F, 1.0F, g);
        FxPrims.color(c1);
        FxPrims.whiten(0.35F);
        pillar(0.55F * S, 0.3F * S, 0.0F, (H + 1.6F) * S * (0.4F + 0.6F * j), i * 0.5F * j * k, g);

        for (int l = 0; l < 3; l++) {
            float m = (float) (l * Math.PI * 2.0 / 3.0) + h;
            float n = FxPrims.smooth(0.0F, 0.75F, g - l * 0.04F);
            helix(m, 1.35F, 0.75F * S, 0.05F, (H + 0.9F) * S, n, 0.55F, 0.22F * S, i * k, c2, c1);
        }

        FxPrims.color(c1);
        FxPrims.whiten(0.2F);
        ground(
                0.02F,
                (0.5F + 1.6F * FxPrims.smooth(0.0F, 0.6F, g)) * S,
                i * (1.0F - FxPrims.smooth(0.2F, 0.9F, g)),
                1,
                g);
        sparks(f, g, h, 22, i * k);
        FxPrims.color(c2);
        FxPrims.whiten(0.6F);
        FxPrims.bill(
                bx,
                by + H * 0.6F * S,
                bz,
                (0.9F + 0.6F * j) * S,
                i * (1.0F - FxPrims.smooth(0.0F, 0.35F, g)) * 0.9F,
                0,
                0.0F);
    }

    private static void sparks(float f, float s, float g, int i, float h) {
        for (int j = 0; j < i; j++) {
            float k = FxPrims.hash(g + j * 1.37F);
            float l = FxPrims.hash(g * 2.1F + j * 0.71F);
            float m = FxPrims.hash(g + j * 4.3F);
            float n = m * 0.35F;
            float o = f - n;
            if (!(o < 0.0F)) {
                double d = k * Math.PI * 2.0 + o * (1.2F + l);
                float p = (0.35F + 0.7F * l) * S * (1.0F + 0.4F * o);
                float q = (0.1F + 0.8F * k) * H * S + o * (0.9F + 1.4F * l) * S;
                float r = 1.0F - FxPrims.smooth(0.6F, 1.25F, o + n * 0.5F);
                FxPrims.mixColor(c1, c2, l);
                FxPrims.whiten(0.45F);
                FxPrims.bill(
                        bx + (float) Math.cos(d) * p,
                        by + q,
                        bz + (float) Math.sin(d) * p,
                        (0.07F + 0.06F * k) * S,
                        h * r * (0.6F + 0.4F * (float) Math.sin(o * 18.0F + j)),
                        4,
                        k);
            }
        }
    }

    private static void shockwave(float f, float g, float h, float i) {
        float j = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, g * 1.3F), 3.0);
        FxPrims.color(c1);
        FxPrims.whiten(0.15F);
        ground(
                0.03F,
                (0.4F + 3.6F * j) * S,
                i * 0.7F * (1.0F - FxPrims.smooth(0.35F, 1.0F, g)),
                1,
                0.35F + 0.65F * g);
        FxPrims.color(c2);
        float k =
                1.0F
                        - (float)
                                Math.pow(
                                        1.0F - Math.min(1.0F, Math.max(0.0F, g - 0.08F) * 1.5F),
                                        3.0);
        ground(
                0.05F,
                (0.3F + 2.4F * k) * S,
                i * 0.55F * (1.0F - FxPrims.smooth(0.25F, 0.9F, g)),
                1,
                Math.min(1.0F, 0.4F + g * 1.2F));
        FxPrims.color(c1);
        FxPrims.whiten(0.4F);
        FxPrims.bill(
                bx,
                by + H * 0.55F * S,
                bz,
                (0.6F + 1.9F * j) * S,
                i * (1.0F - FxPrims.smooth(0.1F, 0.7F, g)),
                1,
                g);
        FxPrims.color(c2);
        FxPrims.whiten(0.7F);
        FxPrims.bill(
                bx,
                by + H * 0.55F * S,
                bz,
                1.4F * S,
                i * (1.0F - FxPrims.smooth(0.0F, 0.3F, g)),
                0,
                0.0F);
        byte b = 18;

        for (int l = 0; l < b; l++) {
            float m = (float) (l * Math.PI * 2.0 / b) + FxPrims.hash(h + l) * 0.4F;
            float n = (3.2F + 2.0F * FxPrims.hash(h * 1.9F + l)) * S;
            float o = 0.3F * S + n * f * (1.0F - 0.35F * g);
            float p = Math.max(0.2F * S, o - 0.5F * S * (1.0F - g));
            float q = 0.15F + 0.9F * FxPrims.hash(h + l * 2.2F) * f - 2.2F * f * f;
            FxPrims.mixColor(c1, c2, FxPrims.hash(h + l * 3.3F));
            FxPrims.whiten(0.35F);
            float r = (float) Math.cos(m);
            float s = (float) Math.sin(m);
            FxPrims.line(
                    bx + r * p,
                    by + Math.max(0.05F, q * 0.6F),
                    bz + s * p,
                    bx + r * o,
                    by + Math.max(0.05F, q),
                    bz + s * o,
                    0.06F * S,
                    i * (1.0F - FxPrims.smooth(0.5F, 1.0F, g)),
                    7,
                    0.0F);
        }
    }

    private static void halo(float f, float g, float h, float i) {
        float j = (H + 0.32F) * S;
        float k = FxPrims.smooth(0.0F, 0.18F, g);
        float l = FxPrims.smooth(0.42F, 0.55F, g);
        FxPrims.color(c1);
        FxPrims.whiten(0.25F);
        float m = (0.4F + 0.1F * k + 0.5F * l) * S;
        FxPrims.plane(
                bx,
                by + j + 0.25F * l * S,
                bz,
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                0.0F,
                1.0F,
                m,
                m,
                i * k * (1.0F - l),
                1,
                0.0F);
        FxPrims.bill(bx, by + j + 0.25F * l * S, bz, m * 0.9F, i * 0.35F * k * (1.0F - l), 1, 0.1F);
        FxPrims.color(c2);
        FxPrims.whiten(0.6F);
        FxPrims.bill(
                bx,
                by + j,
                bz,
                (0.3F + 0.25F * k) * S,
                i * 0.6F * k * (1.0F - FxPrims.smooth(0.3F, 0.6F, g)),
                0,
                0.0F);
        FxPrims.color(c1);
        FxPrims.whiten(0.3F);
        pillar(
                0.36F * S,
                0.48F * S,
                0.0F,
                j,
                i * 0.45F * k * (1.0F - FxPrims.smooth(0.35F, 0.8F, g)),
                1.0F - g);
        if (l > 0.0F) {
            byte b = 16;
            float n = Math.max(0.0F, f - 0.42F * LIFE[2]);

            for (int o = 0; o < b; o++) {
                double d = o * Math.PI * 2.0 / b + FxPrims.hash(h + o) * 0.3F;
                float p = (0.6F + 0.9F * FxPrims.hash(h * 3.1F + o)) * S;
                float q = m * 0.9F + p * n;
                float r = j + 0.25F * S + (0.8F * FxPrims.hash(h + o * 1.3F) - 4.5F * n) * n * S;
                FxPrims.mixColor(c1, c2, FxPrims.hash(h + o * 0.9F));
                FxPrims.whiten(0.4F);
                FxPrims.billRot(
                        bx + (float) Math.cos(d) * q,
                        by + r,
                        bz + (float) Math.sin(d) * q,
                        (0.07F + 0.05F * FxPrims.hash(h + o * 7.0F)) * S,
                        n * (5.0F + 4.0F * FxPrims.hash(h + o)),
                        i * (1.0F - FxPrims.smooth(0.7F, 1.0F, g)),
                        6,
                        0.0F);
            }
        }

        sparks(f * 0.8F, g, h, 10, i * (1.0F - FxPrims.smooth(0.5F, 1.0F, g)));
    }

    private static void runes(float f, float g, float h, float i) {
        float j = FxPrims.smooth(0.0F, 0.15F, g);
        float k = 1.0F - FxPrims.smooth(0.7F, 1.0F, g);
        FxPrims.color(c1);
        ground(0.025F, (1.15F + 0.15F * j) * S, i * j * k, 5, f);

        for (int l = 0; l < 3; l++) {
            float m = 0.12F + l * 0.14F;
            float n = FxPrims.smooth(m, m + 0.45F, g);
            if (!(n <= 0.0F)) {
                float o = (0.1F + n * (H + 0.2F)) * S;
                FxPrims.mixColor(c1, c2, l / 2.0F);
                FxPrims.plane(
                        bx,
                        by + o,
                        bz,
                        1.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        1.0F,
                        (0.85F - 0.18F * l) * S * (1.0F - 0.3F * n),
                        (0.85F - 0.18F * l) * S * (1.0F - 0.3F * n),
                        i * (1.0F - FxPrims.smooth(0.6F, 1.0F, n)) * k,
                        5,
                        -f * (1.5F + l));
            }
        }

        FxPrims.color(c2);
        FxPrims.whiten(0.3F);
        pillar(0.62F * S, 0.62F * S, 0.0F, 0.5F * S, i * 0.55F * j * k, 0.5F);
        sparks(f, g, h, 16, i * k);
    }

    private static void supernova(float f, float g, float h, float i) {
        float j = by + H * 0.55F * S;
        float k = 1.0F - FxPrims.smooth(0.0F, 0.45F, g);
        FxPrims.color(c2);
        FxPrims.whiten(0.85F);
        FxPrims.bill(bx, j, bz, (0.6F + 2.2F * FxPrims.smooth(0.0F, 0.25F, g)) * S, i * k, 0, 0.0F);
        FxPrims.color(c1);
        FxPrims.whiten(0.3F);
        FxPrims.bill(
                bx,
                j,
                bz,
                (1.0F + 1.6F * FxPrims.smooth(0.0F, 0.6F, g)) * S,
                i * (1.0F - FxPrims.smooth(0.2F, 0.85F, g)) * 0.7F,
                0,
                0.0F);
        byte b = 14;

        for (int l = 0; l < b; l++) {
            float m = (float) (l * Math.PI * 2.0 / b) + (FxPrims.hash(h + l) - 0.5F) * 0.3F;
            float n =
                    (1.2F + 1.3F * FxPrims.hash(h * 1.3F + l)) * S * FxPrims.smooth(0.0F, 0.3F, g);
            float o = 0.25F * S;
            float p = (float) Math.cos(m);
            float q = (float) Math.sin(m);
            FxPrims.mixColor(c1, c2, FxPrims.hash(h + l * 2.7F));
            FxPrims.whiten(0.5F);
            FxPrims.taper(
                    bx + FxPrims.R[0] * p * o + FxPrims.U[0] * q * o,
                    j + FxPrims.R[1] * p * o + FxPrims.U[1] * q * o,
                    bz + FxPrims.R[2] * p * o + FxPrims.U[2] * q * o,
                    bx + FxPrims.R[0] * p * (o + n) + FxPrims.U[0] * q * (o + n),
                    j + FxPrims.R[1] * p * (o + n) + FxPrims.U[1] * q * (o + n),
                    bz + FxPrims.R[2] * p * (o + n) + FxPrims.U[2] * q * (o + n),
                    0.16F * S,
                    0.0F,
                    0.0F,
                    1.0F,
                    i * (1.0F - FxPrims.smooth(0.15F, 0.7F, g)),
                    7,
                    0.0F);
        }

        FxPrims.color(c1);
        FxPrims.bill(
                bx, j, bz, (0.5F + 2.6F * FxPrims.smooth(0.0F, 0.8F, g)) * S, i * (1.0F - g), 1, g);
        FxPrims.color(c2);
        ground(
                0.03F,
                (0.4F + 2.2F * FxPrims.smooth(0.0F, 0.8F, g)) * S,
                i * (1.0F - FxPrims.smooth(0.3F, 1.0F, g)),
                1,
                g);
        sparks(f * 1.4F, g, h, 18, i * (1.0F - FxPrims.smooth(0.5F, 1.0F, g)));
    }

    private static void spiral(float f, float g, float h, float i) {
        float j = 1.0F - FxPrims.smooth(0.75F, 1.0F, g);
        byte b = 26;

        for (int k = 0; k < 2; k++) {
            for (int l = 0; l < b; l++) {
                float m = f * 0.9F - l * 0.045F;
                if (!(m < 0.0F)) {
                    float n = m * (H + 0.8F) * S * 0.75F;
                    if (!(n > (H + 1.4F) * S)) {
                        double d = h + k * Math.PI + m * 7.0;
                        float o = (0.62F - 0.18F * Math.min(1.0F, m)) * S;
                        float p =
                                (1.0F - FxPrims.smooth((H + 0.6F) * S, (H + 1.4F) * S, n))
                                        * (1.0F - (float) l / b);
                        FxPrims.mixColor(k == 0 ? c1 : c2, k == 0 ? c2 : c1, (float) l / b);
                        FxPrims.whiten(0.35F * (1.0F - (float) l / b));
                        FxPrims.bill(
                                bx + (float) Math.cos(d) * o,
                                by + 0.1F * S + n,
                                bz + (float) Math.sin(d) * o,
                                (0.16F - 0.004F * l) * S,
                                i * p * j,
                                l == 0 ? 0 : 4,
                                0.3F);
                    }
                }
            }
        }

        FxPrims.color(c1);
        FxPrims.whiten(0.2F);
        ground(
                0.02F,
                (0.75F + 0.25F * (float) Math.sin(f * 6.0F)) * S,
                i * 0.8F * (1.0F - FxPrims.smooth(0.3F, 0.9F, g)),
                1,
                0.35F);
        FxPrims.color(c2);
        FxPrims.whiten(0.5F);
        FxPrims.bill(
                bx,
                by + H * 0.5F * S,
                bz,
                1.0F * S,
                i * 0.5F * (1.0F - FxPrims.smooth(0.0F, 0.3F, g)),
                0,
                0.0F);
    }

    private static float[] figure() {
        if (body != null) {
            return body;
        }

        float f = H / 1.8F * S;
        float[][] g =
                new float[][] {
                    {0.0F, 1.75F, 0.0F, 0.25F, 0.25F, 0.25F},
                    {0.0F, 1.125F, 0.0F, 0.25F, 0.375F, 0.125F},
                    {-0.375F, 1.125F, 0.0F, 0.125F, 0.375F, 0.125F},
                    {0.375F, 1.125F, 0.0F, 0.125F, 0.375F, 0.125F},
                    {-0.125F, 0.375F, 0.0F, 0.125F, 0.375F, 0.125F},
                    {0.125F, 0.375F, 0.0F, 0.125F, 0.375F, 0.125F}
                };

        for (int i = 0; i < 6; i++) {
            float[] h = g[i];
            int j = i * 15;
            DEF[j] = bx + h[0] * f;
            DEF[j + 1] = by + h[1] * f;
            DEF[j + 2] = bz + h[2] * f;
            DEF[j + 3] = 1.0F;
            DEF[j + 4] = 0.0F;
            DEF[j + 5] = 0.0F;
            DEF[j + 6] = 0.0F;
            DEF[j + 7] = 1.0F;
            DEF[j + 8] = 0.0F;
            DEF[j + 9] = 0.0F;
            DEF[j + 10] = 0.0F;
            DEF[j + 11] = 1.0F;
            DEF[j + 12] = h[3] * f;
            DEF[j + 13] = h[4] * f;
            DEF[j + 14] = h[5] * f;
        }

        return DEF;
    }

    private static float ss(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * f * (f * (f * 6.0F - 15.0F) + 10.0F);
    }

    private static boolean target(float[] f, float g, int i, float[] h) {
        float[] j = new float[6];
        float k = 0.0F;

        for (int l = 0; l < 6; l++) {
            float m = f[l * 15 + 12];
            float n = f[l * 15 + 13];
            float o = f[l * 15 + 14];
            j[l] = m * n + n * o + m * o;
            k += j[l];
        }

        float bj = FxPrims.hash(g + i * 1.37F) * k;

        int bk;
        for (bk = 0; bk < 5 && bj > j[bk]; bk++) {
            bj -= j[bk];
        }

        int bl = bk * 15;
        float bm = f[bl + 12];
        float p = f[bl + 13];
        float q = f[bl + 14];
        float r = p * q;
        float s = bm * q;
        float t = bm * p;
        float u = FxPrims.hash(g + i * 2.71F) * (r + s + t);
        float v = FxPrims.hash(g + i * 3.33F) * 2.0F - 1.0F;
        float w = FxPrims.hash(g + i * 4.91F) * 2.0F - 1.0F;
        float x = FxPrims.hash(g + i * 5.17F) < 0.5F ? -1.0F : 1.0F;
        float y;
        float z;
        float ba;
        if (u < r) {
            y = x;
            z = v;
            ba = w;
        } else if (u < r + s) {
            y = v;
            z = x;
            ba = w;
        } else {
            y = v;
            z = w;
            ba = x;
        }

        if (FxPrims.hash(g + i * 6.29F) < 0.6F) {
            float bb = FxPrims.hash(g + i * 8.53F) < 0.5F ? -1.0F : 1.0F;
            if (Math.abs(y) == 1.0F) {
                if (FxPrims.hash(g + i * 9.97F) < 0.5F) {
                    z = bb;
                } else {
                    ba = bb;
                }
            } else if (Math.abs(z) == 1.0F) {
                if (FxPrims.hash(g + i * 9.97F) < 0.5F) {
                    y = bb;
                } else {
                    ba = bb;
                }
            } else if (FxPrims.hash(g + i * 9.97F) < 0.5F) {
                y = bb;
            } else {
                z = bb;
            }
        }

        for (int bn = 0; bn < 3; bn++) {
            h[bn] =
                    f[bl + bn]
                            + f[bl + 3 + bn] * y * bm
                            + f[bl + 6 + bn] * z * p
                            + f[bl + 9 + bn] * ba * q;
        }

        for (int bo = 0; bo < 6; bo++) {
            if (bo != bk) {
                int bc = bo * 15;
                float bd = h[0] - f[bc];
                float be = h[1] - f[bc + 1];
                float bf = h[2] - f[bc + 2];
                float bg = Math.abs(bd * f[bc + 3] + be * f[bc + 4] + bf * f[bc + 5]);
                float bh = Math.abs(bd * f[bc + 6] + be * f[bc + 7] + bf * f[bc + 8]);
                float bi = Math.abs(bd * f[bc + 9] + be * f[bc + 10] + bf * f[bc + 11]);
                if (bg < f[bc + 12] * 0.97F && bh < f[bc + 13] * 0.97F && bi < f[bc + 14] * 0.97F) {
                    return false;
                }
            }
        }

        return true;
    }

    private static void reform(float f, float g, float h) {
        float[] i = figure();
        float j = i[15];
        float k = i[16];
        float l = i[17];
        short s = 340;
        float m = 0.42F;
        float n = 1.15F;
        float o = 1.7F;
        float p = 2.4F;
        float[] q = new float[3];

        for (int r = 0; r < 340; r++) {
            if (target(i, g, r, q)) {
                float t = FxPrims.hash(g + r * 7.7F);
                float u = FxPrims.hash(g + r * 9.1F);
                float v = FxPrims.hash(g + r * 11.3F);
                float w = q[0] - j + (t - 0.5F) * 0.9F * S;
                float x = q[1] - k + (u - 0.3F) * 0.9F * S;
                float y = q[2] - l + (v - 0.5F) * 0.9F * S;
                float z = (float) Math.sqrt(w * w + x * x + y * y) + 1.0E-4F;
                float ba = (2.4F + 2.6F * FxPrims.hash(g + r * 13.9F)) * S;
                float bb = w / z * ba;
                float bc = x / z * ba + 1.3F * S;
                float bd = y / z * ba;
                float be = j + (q[0] - j) * 0.25F;
                float bf = k + (q[1] - k) * 0.25F;
                float bg = l + (q[2] - l) * 0.25F;
                float bh = FxPrims.hash(g + r * 15.1F) * 0.18F;
                float bi =
                        (FxPrims.hash(g + r * 17.3F) < 0.5F ? -1.0F : 1.0F)
                                * (0.9F + 0.8F * FxPrims.hash(g + r * 19.7F));
                FxPrims.mixColor(c1, c2, FxPrims.hash(g + r * 21.1F));
                float bj = (0.045F + 0.03F * FxPrims.hash(g + r * 23.9F)) * S;

                for (int bk = 0; bk < 3; bk++) {
                    float bl = f - bk * 0.022F;
                    if (!(bl < 0.0F)) {
                        float bp = h;
                        float bq = bj;
                        float br = 3.4F;
                        float bs = (1.0F - (float) Math.exp(-br * Math.min(bl, 0.42F))) / br;
                        float bt = be + bb * bs;
                        float bu = bf + bc * bs - 0.9F * Math.min(bl, 0.42F) * Math.min(bl, 0.42F);
                        float bv = bg + bd * bs;
                        float bm;
                        float bn;
                        float bo;
                        if (bl < 0.42F) {
                            bm = bt;
                            bn = bu;
                            bo = bv;
                            bp *= Math.min(1.0F, bl / 0.05F) * 0.9F;
                            bq *= 1.15F;
                        } else if (bl < 1.15F) {
                            float bw = ss((bl - 0.42F - bh) / (0.73F - bh));
                            float bxx = bt + (q[0] - bt) * bw;
                            float byx = bu + (q[1] - bu) * bw;
                            float bzx = bv + (q[2] - bv) * bw;
                            float ca = (1.0F - bw) * 1.3F * bi;
                            float cb = bxx - j;
                            float cc = bzx - l;
                            float cd = (float) Math.cos(ca);
                            float ce = (float) Math.sin(ca);
                            bm = j + cb * cd - cc * ce;
                            bn = byx + (float) Math.sin(bw * Math.PI) * 0.25F * S;
                            bo = l + cb * ce + cc * cd;
                            bp *= 0.85F + 0.15F * bw;
                        } else if (bl < 1.7F) {
                            bm = q[0];
                            bn = q[1];
                            bo = q[2];
                            bp *= 0.8F + 0.2F * (float) Math.sin(bl * 14.0F + r);
                            bq *= 0.85F;
                        } else {
                            float cf = (bl - 1.7F) / 0.70000005F;
                            bm = q[0] + (q[0] - j) * cf * 0.4F;
                            bn = q[1] + cf * cf * 1.3F * S;
                            bo = q[2] + (q[2] - l) * cf * 0.4F;
                            bp *= (1.0F - cf) * (1.0F - cf);
                            bq *= 1.0F - 0.5F * cf;
                        }

                        if (bk > 0) {
                            if (bl >= 0.42F && bl < 0.9F) {
                                bp *= 0.45F / bk;
                                bq *= 0.8F;
                            } else {
                                if (!(bl < 0.42F)) {
                                    continue;
                                }

                                bp *= 0.4F / bk;
                            }
                        }

                        if (!(bp < 0.01F)) {
                            if (bk == 0 && bl >= 1.15F && bl < 1.7F) {
                                FxPrims.whiten(0.15F);
                            }

                            FxPrims.bill(bm, bn, bo, bq, bp, 8, 0.0F);
                            if (bk == 0 && bl >= 1.15F && bl < 1.7F) {
                                FxPrims.mixColor(c1, c2, FxPrims.hash(g + r * 21.1F));
                            }
                        }
                    }
                }
            }
        }

        FxPrims.color(c1);
        FxPrims.whiten(0.5F);
        FxPrims.bill(
                j, k, l, 1.1F * S, h * 0.35F * (1.0F - FxPrims.smooth(0.0F, 0.25F, f)), 0, 0.0F);
    }
}
