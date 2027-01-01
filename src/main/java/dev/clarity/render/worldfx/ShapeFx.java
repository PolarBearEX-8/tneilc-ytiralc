package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.world.phys.Vec3;

public final class ShapeFx {
    public static final String[] TARGET =
            new String[] {
                "Plasma Ring",
                "Reticle",
                "Vortex",
                "Energy Shield",
                "Marker",
                "Triangle Slice",
                "Reaper",
                "Shatter Lock",
                "Halo",
                "Ground Glow",
                "Brackets",
                "Comet Ring"
            };
    public static final String[] AURA =
            new String[] {
                "Plasma Shield", "Flame Aura", "Galaxy Ring", "Spirit Orbs", "Rising Sparks", "Soft Halo", "Silhouette Glow", "Drift Lines"
            };
    private static final float[] R = new float[3];
    private static final float[] U = new float[3];
    private static final float[] F = new float[3];
    private static float alpha = 1.0F;

    private ShapeFx() {}

    public static int comboStyle(String string) {
        int i = targetStyle(string);
        return i >= 5 && i <= 7 ? i - 5 : -1;
    }

    public static int targetStyle(String string) {
        return indexOf(TARGET, string);
    }

    public static int auraStyle(String string) {
        return indexOf(AURA, string);
    }

    public static void target(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float[] j,
            float[] k,
            float l,
            float m,
            float n,
            boolean bl) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        WorldFx.axes(R, U, F);
        float o = (float) (d - vec3.x);
        float p = (float) (e - vec3.y);
        float q = (float) (f - vec3.z);
        float r = Math.max(h, g);
        WorldFx.begin();
        switch (i) {
            case 0:
                float bo = (g * 0.7F + 0.35F) * 1.25F;
                quad(
                        o, p + 0.02F, q, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, bo, bo, -1.25F, -1.25F,
                        1.25F, 1.25F, j);
                break;
            case 1:
                float bn = r * 0.62F * 1.3F * (1.0F + (1.0F - n) * 0.8F);
                quad(
                        o,
                        p + h * 0.5F,
                        q,
                        R[0],
                        R[1],
                        R[2],
                        U[0],
                        U[1],
                        U[2],
                        bn,
                        bn,
                        -1.3F,
                        -1.3F,
                        1.3F,
                        1.3F,
                        j);
                break;
            case 2:
                float bm = g * 0.85F + 0.1F;
                float bq = h * 1.2F;
                byte b = 24;

                for (int bt = 0; bt < b; bt++) {
                    double bv = (Math.PI * 2) * bt / b;
                    double bw = (Math.PI * 2) * (bt + 1) / b;
                    float bx = o + (float) Math.cos(bv) * bm;
                    float by = q + (float) Math.sin(bv) * bm;
                    float bc = o + (float) Math.cos(bw) * bm;
                    float bd = q + (float) Math.sin(bw) * bm;
                    float be = (float) bt / b;
                    float bf = (float) (bt + 1) / b;
                    v(bx, p, by, be, 0.0F, j);
                    v(bc, p, bd, bf, 0.0F, j);
                    v(bc, p + bq, bd, bf, 1.0F, j);
                    v(bx, p, by, be, 0.0F, j);
                    v(bc, p + bq, bd, bf, 1.0F, j);
                    v(bx, p + bq, by, be, 1.0F, j);
                }
                break;
            case 3:
                float bk = r * 0.62F;
                quad(
                        o,
                        p + h * 0.5F,
                        q,
                        R[0],
                        R[1],
                        R[2],
                        U[0],
                        U[1],
                        U[2],
                        bk,
                        bk,
                        -1.0F,
                        -1.0F,
                        1.0F,
                        1.0F,
                        j);
                break;
            case 4:
                float bj = 0.364F;
                quad(
                        o,
                        p + h + 0.55F,
                        q,
                        R[0],
                        R[1],
                        R[2],
                        U[0],
                        U[1],
                        U[2],
                        bj,
                        bj,
                        -1.3F,
                        -1.3F,
                        1.3F,
                        1.3F,
                        j);
                break;
            case 5:
            case 6:
                float bi = R[0];
                float bp = R[2];
                float br = (float) Math.sqrt(bi * bi + bp * bp);
                if (br < 1.0E-4F) {
                    bi = 1.0F;
                    bp = 0.0F;
                } else {
                    bi /= br;
                    bp /= br;
                }

                float bs = F[0];
                float bu = F[2];
                float x = (float) Math.sqrt(bs * bs + bu * bu);
                if (x < 1.0E-4F) {
                    bs = 0.0F;
                    bu = 1.0F;
                } else {
                    bs /= x;
                    bu /= x;
                }

                float y = 0.6F;
                float z = (float) Math.cos(y);
                float ba = (float) Math.sin(y);
                float bb = (g * 0.9F + 0.5F) * 1.3F;
                quad(
                        o,
                        p + h * 0.55F,
                        q,
                        bi,
                        0.0F,
                        bp,
                        bs * z,
                        ba,
                        bu * z,
                        bb,
                        bb,
                        -1.3F,
                        -1.3F,
                        1.3F,
                        1.3F,
                        j);
                break;
            case 7:
                float bh = r * 0.62F * 1.3F;
                quad(
                        o,
                        p + h * 0.5F,
                        q,
                        R[0],
                        R[1],
                        R[2],
                        U[0],
                        U[1],
                        U[2],
                        bh,
                        bh,
                        -1.3F,
                        -1.3F,
                        1.3F,
                        1.3F,
                        j);
                break;
            case 8:
            case 9:
            case 11:
                float bg = (g * 0.7F + 0.45F) * 1.25F;
                quad(
                        o, p + 0.03F, q, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, bg, bg, -1.25F, -1.25F,
                        1.25F, 1.25F, j);
                break;
            case 10:
                float s = R[0];
                float t = R[2];
                float u = (float) Math.sqrt(s * s + t * t);
                if (u < 1.0E-4F) {
                    s = 1.0F;
                    t = 0.0F;
                } else {
                    s /= u;
                    t /= u;
                }

                float v = (g * 0.5F + 0.22F) * 1.15F;
                float w = (h * 0.5F + 0.12F) * 1.15F;
                quad(
                        o,
                        p + h * 0.5F,
                        q,
                        s,
                        0.0F,
                        t,
                        0.0F,
                        1.0F,
                        0.0F,
                        v,
                        w,
                        -1.15F,
                        -1.15F,
                        1.15F,
                        1.15F,
                        j);
        }

        WorldFx.flush(
                "target",
                bl,
                shader -> {
                    shader.setUniform1f("uTime", l);
                    shader.setUniform1i("uStyle", i);
                    shader.setUniform3f("uColor2", k[0], k[1], k[2]);
                    shader.setUniform1f("uFlash", m);
                    shader.setUniform1f("uIn", n);
                });
    }

    public static void aura(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float j,
            int k,
            float[] l,
            float[] m,
            float n,
            float o,
            boolean bl) {
        if (i != 3 && i != 4) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            WorldFx.axes(R, U, F);
            float p = (float) (d - vec3.x);
            float q = (float) (e - vec3.y);
            float r = (float) (f - vec3.z);
            float[] s = new float[] {l[0], l[1], l[2]};
            alpha = n;
            WorldFx.begin();
            switch (i) {
                case 0:
                    float bi = 1.05F * h;
                    quad(
                            p,
                            q + g * 0.5F,
                            r,
                            R[0],
                            R[1],
                            R[2],
                            U[0],
                            U[1],
                            U[2],
                            bi,
                            bi,
                            -1.0F,
                            -1.0F,
                            1.0F,
                            1.0F,
                            s);
                    break;
                case 1:
                    float bh = R[0];
                    float bk = R[2];
                    float bn = (float) Math.sqrt(bh * bh + bk * bk);
                    if (bn < 1.0E-4F) {
                        bh = 1.0F;
                        bk = 0.0F;
                        bn = 1.0F;
                    }

                    bh /= bn;
                    bk /= bn;
                    float bp = 1.0F * h;
                    float br = 1.4F * h;
                    quad(
                            p,
                            q + br - 0.05F,
                            r,
                            bh,
                            0.0F,
                            bk,
                            0.0F,
                            1.0F,
                            0.0F,
                            bp,
                            br,
                            -1.0F,
                            0.0F,
                            1.0F,
                            1.0F,
                            s);
                    break;
                case 2:
                    float bg = 1.5F * h * 1.2F;
                    quad(
                            p,
                            q + g * 0.5F,
                            r,
                            1.0F,
                            0.0F,
                            0.0F,
                            0.0F,
                            0.0F,
                            1.0F,
                            bg,
                            bg,
                            -1.2F,
                            -1.2F,
                            1.2F,
                            1.2F,
                            s);
                case 3:
                case 4:
                default:
                    break;
                case 5:
                    float bf = 0.75F * h * j * 1.25F;
                    quad(
                            p, q + 0.03F, r, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, bf, bf, -1.25F,
                            -1.25F, 1.25F, 1.25F, s);
                    break;
                case 6:
                    float be = R[0];
                    float bj = R[2];
                    float bm = (float) Math.sqrt(be * be + bj * bj);
                    if (bm < 1.0E-4F) {
                        be = 1.0F;
                        bj = 0.0F;
                        bm = 1.0F;
                    }

                    be /= bm;
                    bj /= bm;
                    float bo = 0.62F * h;
                    float bq = g * 0.5F + 0.22F;
                    quad(
                            p,
                            q + g * 0.5F,
                            r,
                            be,
                            0.0F,
                            bj,
                            0.0F,
                            1.0F,
                            0.0F,
                            bo,
                            bq,
                            -1.0F,
                            -1.0F,
                            1.0F,
                            1.0F,
                            s);
                    break;
                case 7:
                    float t = 0.55F * h * j;
                    float u = g * 1.05F;
                    byte b = 28;

                    for (int v = 0; v < b; v++) {
                        double w = (Math.PI * 2) * v / b;
                        double x = (Math.PI * 2) * (v + 1) / b;
                        float y = p + (float) Math.cos(w) * t;
                        float z = r + (float) Math.sin(w) * t;
                        float ba = p + (float) Math.cos(x) * t;
                        float bb = r + (float) Math.sin(x) * t;
                        float bc = (float) v / b;
                        float bd = (float) (v + 1) / b;
                        v(y, q, z, bc, 0.0F, s);
                        v(ba, q, bb, bd, 0.0F, s);
                        v(ba, q + u, bb, bd, 1.0F, s);
                        v(y, q, z, bc, 0.0F, s);
                        v(ba, q + u, bb, bd, 1.0F, s);
                        v(y, q + u, z, bc, 1.0F, s);
                    }
            }

            alpha = 1.0F;
            WorldFx.flush(
                    "aura",
                    bl,
                    shader -> {
                        shader.setUniform1f("uTime", o);
                        shader.setUniform1i("uStyle", i);
                        shader.setUniform3f("uColor2", m[0], m[1], m[2]);
                    });
        } else {
            GpuFx.auraParticles(
                    i == 3 ? 0 : 1,
                    d,
                    e,
                    f,
                    g,
                    j * h,
                    i == 3 ? Math.max(1, k) : Math.round(140.0F * h),
                    h,
                    l,
                    m,
                    n,
                    o,
                    bl);
        }
    }

    private static void quad(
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
            float t,
            float[] u) {
        float v = (q + s) * 0.5F;
        float w = (r + t) * 0.5F;
        float x = f;
        float y = g;
        float z = h;
        float[][] ba = new float[4][];
        float[][] bb = new float[][] {{q, r}, {s, r}, {s, t}, {q, t}};

        for (int bc = 0; bc < 4; bc++) {
            float bd = (bb[bc][0] - v) / ((s - q) * 0.5F);
            float be = (bb[bc][1] - w) / ((t - r) * 0.5F);
            ba[bc] =
                    new float[] {
                        x + i * o * bd + l * p * be,
                        y + j * o * bd + m * p * be,
                        z + k * o * bd + n * p * be
                    };
        }

        v(ba[0][0], ba[0][1], ba[0][2], q, r, u);
        v(ba[1][0], ba[1][1], ba[1][2], s, r, u);
        v(ba[2][0], ba[2][1], ba[2][2], s, t, u);
        v(ba[0][0], ba[0][1], ba[0][2], q, r, u);
        v(ba[2][0], ba[2][1], ba[2][2], s, t, u);
        v(ba[3][0], ba[3][1], ba[3][2], q, t, u);
    }

    private static void v(float f, float g, float h, float i, float j, float[] k) {
        WorldFx.vertex(f, g, h, i, j, k[0], k[1], k[2], alpha, 0.0F, 0.0F);
    }

    private static int indexOf(String[] strings, String string) {
        if (string != null) {
            for (int i = 0; i < strings.length; i++) {
                if (strings[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }
}
