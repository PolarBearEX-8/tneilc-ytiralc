package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.world.phys.Vec3;

public final class KillFx {
    public static final String[] STYLES =
            new String[] {"Supernova", "Thunderbolt", "Soul Ascend", "Event Horizon", "Light Pillar", "Crystal Burst"};
    private static final float[] LIFE = new float[] {1.3F, 1.0F, 2.2F, 1.7F, 2.2F, 1.2F};
    private static final int[][] NATURAL =
            new int[][] {
                {16765562, 16738877},
                {10475775, 5930239},
                {6087167, 2780159},
                {11820287, 3807884},
                {16770442, 16777215},
                {8382719, 13169919}
            };
    private static final List<KillFx.Kill> kills = new ArrayList<>();
    private static int counter = 0;
    private static final float[] R = new float[3];
    private static final float[] U = new float[3];
    private static final float[] F = new float[3];
    private static final float[] uBurst = new float[128];
    private static final float[] uInfo = new float[128];

    private KillFx() {}

    public static int style(String string) {
        if (string != null) {
            for (int i = 0; i < STYLES.length; i++) {
                if (STYLES[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static void spawn(int i, double d, double e, double f, float g, float h) {
        kills.add(
                new KillFx.Kill(
                        i, d, e, f, g, h, System.nanoTime(), counter++ * 0.6180339F % 1.0F));

        while (kills.size() > 24) {
            kills.remove(0);
        }
    }

    public static void clear() {
        kills.clear();
    }

    public static void render(float f, float g, boolean bl, boolean bl1, float[] h, float[] i) {
        long l = System.nanoTime();
        kills.removeIf(kill1 -> (l - kill1.t) / 1.0E9 > LIFE[kill1.style]);
        if (!kills.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            WorldFx.axes(R, U, F);
            float j = R[0];
            float k = R[2];
            float m = (float) Math.sqrt(j * j + k * k);
            if (m < 1.0E-4F) {
                j = 1.0F;
                k = 0.0F;
            } else {
                j /= m;
                k /= m;
            }

            float n = (float) (l / 1.0E9 % 3600.0);

            for (int o = 0; o < STYLES.length; o++) {
                float[] p = bl1 ? rgb(NATURAL[o][0]) : h;
                float[] q = bl1 ? rgb(NATURAL[o][1]) : i;
                WorldFx.begin();
                int r = 0;

                for (KillFx.Kill kill : (Iterable<KillFx.Kill>) kills) {
                    if (kill.style == o) {
                        float s = (float) Math.min(1.0, (l - kill.t) / 1.0E9 / LIFE[o]);
                        float t = (float) (kill.x - vec3.x);
                        float u = (float) (kill.y - vec3.y);
                        float v = (float) (kill.z - vec3.z);
                        float w = u + kill.h * 0.5F;
                        float x = f;
                        switch (o) {
                            case 0:
                                bb(t, w, v, 2.2F * x, 1.3F, p, g, s, 0, kill.seed);
                                ground(t, u, v, 4.0F * x, 1.25F, p, g, s, 1, kill.seed);
                                break;
                            case 1:
                                upright(t, u, v, j, k, 1.6F * x, 30.0F, p, g, s, 0, kill.seed);
                                ground(t, u, v, 2.0F * x, 1.25F, p, g, s, 1, kill.seed);
                                break;
                            case 2:
                                upright(
                                        t,
                                        u,
                                        v,
                                        j,
                                        k,
                                        0.9F * x,
                                        kill.h * 2.6F * x,
                                        p,
                                        g,
                                        s,
                                        0,
                                        kill.seed);
                                break;
                            case 3:
                                bb(t, w, v, 1.8F * x, 1.2F, p, g, s, 0, kill.seed);
                                break;
                            case 4:
                                upright(t, u, v, j, k, 0.9F * x, 24.0F, p, g, s, 0, kill.seed);
                                ground(t, u, v, 1.3F * x, 1.25F, p, g, s, 1, kill.seed);
                                break;
                            default:
                                bb(t, w, v, 1.4F * x, 1.0F, p, g, s, 0, kill.seed);
                                if (r < 32) {
                                    int y = r++;
                                    uBurst[y * 4] = t;
                                    uBurst[y * 4 + 1] = w;
                                    uBurst[y * 4 + 2] = v;
                                    uBurst[y * 4 + 3] = (float) ((l - kill.t) / 1.0E9);
                                    uInfo[y * 4] = kill.seed;
                                    uInfo[y * 4 + 1] = (0.8F + kill.w) * x;
                                    uInfo[y * 4 + 2] = LIFE[o];
                                }
                        }
                    }
                }

                if (!WorldFx.isEmpty()) {
                    int z = o;
                    float[] ba = q;
                    WorldFx.flush(
                            "killfx",
                            bl,
                            shader -> {
                                shader.setUniform1f("uTime", n);
                                shader.setUniform1i("uStyle", z);
                                shader.setUniform3f("uColor2", ba[0], ba[1], ba[2]);
                            });
                    if (r > 0) {
                        int bb = r;
                        float[] bc = p;

                        for (int bd = bb; bd < 32; bd++) {
                            uBurst[bd * 4 + 3] = 99.0F;
                        }

                        WorldFx.drawInstanced(
                                "burst",
                                bb * 48,
                                bl,
                                0,
                                shader -> {
                                    shader.setUniform4fv("uBurst", uBurst);
                                    shader.setUniform4fv("uInfo", uInfo);
                                    shader.setUniform1i("uPer", 48);
                                    shader.setUniform1i("uStyle", 3);
                                    shader.setUniform1f("uSize", 1.5F * f);
                                    shader.setUniform3f("uColor1", bc[0], bc[1], bc[2]);
                                    shader.setUniform3f("uColor2", ba[0], ba[1], ba[2]);
                                    shader.setUniform1i("uNatural", 0);
                                });
                    }
                }
            }
        }
    }

    private static void bb(
            float f,
            float g,
            float h,
            float i,
            float j,
            float[] k,
            float l,
            float m,
            int n,
            float o) {
        quad(
                f,
                g,
                h,
                R[0],
                R[1],
                R[2],
                U[0],
                U[1],
                U[2],
                i * j,
                i * j,
                -j,
                -j,
                j,
                j,
                k,
                l,
                m,
                n + o * 0.99F);
    }

    private static void ground(
            float f,
            float g,
            float h,
            float i,
            float j,
            float[] k,
            float l,
            float m,
            int n,
            float o) {
        quad(
                f,
                g + 0.02F,
                h,
                1.0F,
                0.0F,
                0.0F,
                0.0F,
                0.0F,
                1.0F,
                i * j,
                i * j,
                -j,
                -j,
                j,
                j,
                k,
                l,
                m,
                n + o * 0.99F);
    }

    private static void upright(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float[] m,
            float n,
            float o,
            int p,
            float q) {
        quad(
                f,
                g + l * 0.5F,
                h,
                i,
                0.0F,
                j,
                0.0F,
                1.0F,
                0.0F,
                k,
                l * 0.5F,
                -1.0F,
                0.0F,
                1.0F,
                1.0F,
                m,
                n,
                o,
                p + q * 0.99F);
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
            float[] u,
            float v,
            float w,
            float x) {
        float[][] y = new float[][] {{q, r}, {s, r}, {s, t}, {q, t}};
        float[][] z = new float[4][];
        float ba = (q + s) * 0.5F;
        float bb = (r + t) * 0.5F;
        float bc = (s - q) * 0.5F;
        float bd = (t - r) * 0.5F;

        for (int be = 0; be < 4; be++) {
            float bf = (y[be][0] - ba) / bc;
            float bg = (y[be][1] - bb) / bd;
            z[be] =
                    new float[] {
                        f + i * o * bf + l * p * bg,
                        g + j * o * bf + m * p * bg,
                        h + k * o * bf + n * p * bg
                    };
        }

        int[] bi = new int[] {0, 1, 2, 0, 2, 3};

        for (int bh : bi) {
            WorldFx.vertex(
                    z[bh][0], z[bh][1], z[bh][2], y[bh][0], y[bh][1], u[0], u[1], u[2], v, w, x);
        }
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private record Kill(
            int style, double x, double y, double z, float w, float h, long t, float seed) {}
}
