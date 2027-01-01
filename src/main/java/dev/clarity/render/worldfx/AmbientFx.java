package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;
import java.util.Random;

public final class AmbientFx {
    public static final String[] STYLES =
            new String[] {
                "Light Streaks", "Sky Lanterns", "Paper Lanterns", "Wisps", "Jellyfish", "Circuits", "Vectors", "Grid Pulse"
            };
    public static final int[][] NATURAL =
            new int[][] {
                {8378623, 16739285},
                {16757340, 16770720},
                {16731453, 16762967},
                {8386559, 12160255},
                {9427199, 16748517},
                {3729663, 3103743},
                {16734930, 9067775},
                {8257418, 1357990}
            };
    static final int P_TRAIL = 0;
    static final int P_ORB = 1;
    static final int P_PAPER = 2;
    static final int P_FLAME = 3;
    static final int P_HALO = 4;
    static final int P_ROUND = 5;
    static final int P_WOOD = 6;
    static final int P_BELL = 8;
    static final int P_ARM = 9;
    private static final int TRAIL = 44;
    private static AmbientFx.Agent[] agents = new AmbientFx.Agent[0];
    private static int style = -1;
    private static final Random rng = new Random(1234L);
    private static double clock = 0.0;
    private static double fxClock = 0.0;
    private static TargetFx.Sink sink;
    private static float[] R;
    private static float[] U;
    private static float cR;
    private static float cG;
    private static float cB;
    private static double camX;
    private static double camY;
    private static double camZ;
    private static final float[] SA = new float[3];
    private static final float[] SB = new float[3];
    private static final float[] SC = new float[3];
    private static final float[] Q00 = new float[3];
    private static final float[] Q10 = new float[3];
    private static final float[] Q11 = new float[3];
    private static final float[] Q01 = new float[3];
    private static final float[] LP0 = new float[3];
    private static final float[] LP1 = new float[3];
    private static final float[] LP2 = new float[3];
    private static final float[] LP3 = new float[3];
    private static final float[][] BOT = new float[4][3];
    private static final float[][] TOP = new float[4][3];
    private static final int CAP_SEG = 10;
    private static final int JEL_SEG = 14;
    private static final float[] CAP_C = new float[11];
    private static final float[] CAP_S = new float[11];
    private static final float[] CAP_SHADE = new float[10];
    private static final float[] JEL_C = new float[15];
    private static final float[] JEL_S = new float[15];
    private static final float[] TEN_C = new float[8];
    private static final float[] TEN_S = new float[8];
    private static final float[] LC = new float[13];
    private static final float[] LS = new float[13];

    private AmbientFx() {}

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

    public static void clear() {
        agents = new AmbientFx.Agent[0];
        style = -1;
        AmbientFx.GeoLines.reset();
    }

    public static void update(
            int i,
            int j,
            double d,
            double e,
            double f,
            double g,
            double h,
            double k,
            AmbientFx.Ground ground) {
        if (i >= 5) {
            if (i != style) {
                agents = new AmbientFx.Agent[0];
                AmbientFx.GeoLines.reset();
                style = i;
            }

            clock += f;
            fxClock = fxClock + Math.min(f, 0.1) * e;
            AmbientFx.GeoLines.update(style, j, d, e, Math.min(f, 0.1), g, h, k, ground);
        } else {
            j = Math.max(1, Math.min(96, j));
            if (i != style || agents.length != j) {
                AmbientFx.Agent[] agentsx = agents;
                agents = new AmbientFx.Agent[j];

                for (int l = 0; l < j; l++) {
                    agents[l] =
                            i == style && l < agentsx.length ? agentsx[l] : new AmbientFx.Agent();
                }

                style = i;
            }

            clock += f;
            fxClock += f;
            f = Math.min(f, 0.1);

            for (int o = 0; o < agents.length; o++) {
                AmbientFx.Agent agent = agents[o];
                double m = Math.hypot(agent.x - g, agent.z - k);
                if (!agent.live || agent.age > agent.life || m > d * 1.6) {
                    spawn(agent, o, d, g, h, k, ground, !agent.live);
                }

                agent.age += f;
                step(agent, f * e, d, g, h, k, ground);
                agent.sinceSample += f * e;
                double n = style == 3 ? 0.035 : 0.022;
                if (style == 0 || style == 3) {
                    while (agent.sinceSample >= n) {
                        agent.sinceSample -= n;
                        agent.head = (agent.head + 1) % 44;
                        agent.tx[agent.head] = agent.x;
                        agent.ty[agent.head] = agent.y;
                        agent.tz[agent.head] = agent.z;
                        agent.filled = Math.min(44, agent.filled + 1);
                    }
                }
            }
        }
    }

    private static void spawn(
            AmbientFx.Agent agent,
            int n,
            double d,
            double e,
            double f,
            double g,
            AmbientFx.Ground ground,
            boolean bl) {
        agent.live = true;
        agent.seed = rng.nextDouble();
        agent.age = 0.0;
        agent.filled = 0;
        double h = rng.nextDouble() * Math.PI * 2.0;
        double i = d * (0.25 + 0.75 * Math.sqrt(rng.nextDouble()));
        double j = e + Math.cos(h) * i;
        double k = g + Math.sin(h) * i;
        double l = groundNear(ground, j, k, f);
        switch (style) {
            case 0:
            case 3:
                agent.x = j;
                agent.z = k;
                agent.y =
                        l
                                + (style == 0
                                        ? 1.5 + rng.nextDouble() * 6.0
                                        : 0.6 + rng.nextDouble() * 1.8);
                double m = rng.nextDouble() * Math.PI * 2.0;
                agent.vx = Math.cos(m);
                agent.vz = Math.sin(m);
                agent.vy = (rng.nextDouble() - 0.5) * 0.3;
                agent.life = 14.0 + rng.nextDouble() * 12.0;
                break;
            case 1:
                agent.x = j;
                agent.z = k;
                agent.ay = l;
                agent.y = l + 0.4 + (bl ? rng.nextDouble() * 26.0 : rng.nextDouble() * 1.5);
                agent.life = 90.0;
                agent.phase = rng.nextDouble() * 6.283;
                break;
            case 2:
                agent.ax = j;
                agent.az = k;
                agent.ay = l + 1.4 + rng.nextDouble() * 2.6;
                agent.x = j;
                agent.y = agent.ay;
                agent.z = k;
                agent.life = 40.0 + rng.nextDouble() * 30.0;
                agent.phase = rng.nextDouble() * 6.283;
                break;
            case 4:
                agent.x = j;
                agent.z = k;
                agent.y = l + 1.2 + rng.nextDouble() * 5.0;
                agent.life = 30.0 + rng.nextDouble() * 25.0;
                agent.phase = rng.nextDouble() * 6.283;
                agent.vx = (rng.nextDouble() - 0.5) * 0.25;
                agent.vz = (rng.nextDouble() - 0.5) * 0.25;
        }
    }

    private static double groundNear(AmbientFx.Ground ground, double d, double e, double f) {
        double g = ground == null ? f : ground.y(d, e);
        return Math.abs(g - f) > 12.0 ? f : g;
    }

    private static void step(
            AmbientFx.Agent agent,
            double d,
            double e,
            double f,
            double g,
            double h,
            AmbientFx.Ground ground) {
        switch (style) {
            case 0:
            case 3:
                boolean bl = style == 3;
                double j = bl ? 1.1 : 3.8;
                double l = clock * (bl ? 0.25 : 0.18) + agent.seed * 50.0;
                double m = noise(agent.x * 0.13 + l, agent.y * 0.2, agent.z * 0.13) - 0.5;
                double n = noise(agent.x * 0.13, agent.y * 0.2 + l, agent.z * 0.13 + 17.0) - 0.5;
                double o = noise(agent.x * 0.13 + 31.0, agent.y * 0.2, agent.z * 0.13 + l) - 0.5;
                double p = bl ? 3.2 : 2.6;
                agent.vx += m * p * d;
                agent.vy += n * p * 0.5 * d;
                agent.vz += o * p * d;
                double q = f - agent.x;
                double r = h - agent.z;
                double s = Math.hypot(q, r);
                if (s > e * 0.9) {
                    agent.vx += q / s * d * 1.5;
                    agent.vz += r / s * d * 1.5;
                }

                double t = groundNear(ground, agent.x, agent.z, g);
                double u = t + (bl ? 0.4 : 1.2);
                double v = t + (bl ? 2.6 : 9.0);
                if (agent.y < u) {
                    agent.vy = agent.vy + (u - agent.y) * 2.0 * d;
                } else if (agent.y > v) {
                    agent.vy = agent.vy - (agent.y - v) * 2.0 * d;
                }

                double w =
                        Math.sqrt(agent.vx * agent.vx + agent.vy * agent.vy + agent.vz * agent.vz);
                if (w > 1.0E-6) {
                    agent.vx /= w;
                    agent.vy /= w;
                    agent.vz /= w;
                }

                agent.x = agent.x + agent.vx * j * d;
                agent.y = agent.y + agent.vy * j * d;
                agent.z = agent.z + agent.vz * j * d;
                break;
            case 1:
                double x = 0.42 + 0.25 * agent.seed;
                agent.y += x * d;
                agent.x = agent.x + (Math.sin(clock * 0.3 + agent.phase) * 0.12 * d + 0.08 * d);
                agent.z = agent.z + Math.cos(clock * 0.27 + agent.phase) * 0.12 * d;
                if (agent.y > agent.ay + 46.0) {
                    agent.age = agent.life + 1.0;
                }
                break;
            case 2:
                agent.x = agent.ax + Math.sin(clock * 0.21 + agent.phase) * 0.6;
                agent.z = agent.az + Math.cos(clock * 0.17 + agent.phase * 1.3) * 0.6;
                agent.y = agent.ay + Math.sin(clock * 0.9 + agent.phase) * 0.18;
                break;
            case 4:
                double i = Math.max(0.0, Math.sin(clock * 1.6 + agent.phase));
                agent.y += (0.05 + i * i * 0.32) * d;
                agent.x = agent.x + agent.vx * d;
                agent.z = agent.z + agent.vz * d;
                double k = groundNear(ground, agent.x, agent.z, g);
                if (agent.y > k + 12.0) {
                    agent.age = agent.life + 1.0;
                }
        }
    }

    public static void build(
            TargetFx.Sink sink,
            double d,
            double e,
            double f,
            float[] g,
            float[] h,
            float i,
            float j,
            float k,
            float[] l,
            float[] m) {
        sink = sink;
        R = g;
        U = h;
        camX = d;
        camY = e;
        camZ = f;
        if (style >= 5) {
            AmbientFx.GeoLines.build(sink, d, e, f, g, h, i, j, k, l, m);
        } else {
            for (AmbientFx.Agent agent : agents) {
                if (agent.live) {
                    float n = (float) Math.min(1.0, agent.age / 1.2);
                    float o = (float) Math.min(1.0, Math.max(0.0, (agent.life - agent.age) / 1.5));
                    float p = k * n * o;
                    if (!(p <= 0.003F)) {
                        switch (style) {
                            case 0:
                                streak(agent, i, j, p, l, m, false);
                                break;
                            case 1:
                                skyLantern(agent, i, p, l, m);
                                break;
                            case 2:
                                paperLantern(agent, i, p, l, m);
                                break;
                            case 3:
                                streak(agent, i, j, p, l, m, true);
                                break;
                            case 4:
                                jelly(agent, i, p, l, m);
                        }
                    }
                }
            }
        }
    }

    private static void streak(
            AmbientFx.Agent agent, float f, float g, float h, float[] i, float[] j, boolean bl) {
        int k = Math.min(agent.filled, (int) Math.max(4.0F, Math.min(44.0F, 44.0F * g)));
        float l = (bl ? 0.15F : 0.12F) * f;
        float[] m = rel(agent.x, agent.y, agent.z, SA);
        float[] n = SB;

        for (int o = 0; o < k; o++) {
            int p = (agent.head - o + 44) % 44;
            rel(agent.tx[p], agent.ty[p], agent.tz[p], n);
            float q = (o + 1.0F) / k;
            col(i, j, q);
            line(m, n, l * (1.0F - q * 0.85F), h * (1.0F - q) * (1.0F - q), 0, q);
            float[] r = m;
            m = n;
            n = r;
        }

        col(i, j, 0.0F);
        float[] s = rel(agent.x, agent.y, agent.z, SA);
        float t = bl ? 0.8F + 0.2F * (float) Math.sin(clock * 9.0 + agent.seed * 40.0) : 1.0F;
        bill(s[0], s[1], s[2], (bl ? 0.34F : 0.28F) * f * t, h, 1, bl ? 1.0F : 0.0F);
    }

    private static void skyLantern(AmbientFx.Agent agent, float f, float g, float[] h, float[] i) {
        float j = f;
        float[] k = rel(agent.x, agent.y, agent.z, SC);
        double d = clock * 0.15 + agent.phase;
        double e = Math.sin(clock * 0.8 + agent.phase) * 0.06;
        float l = 0.21F * j;
        float m = 0.3F * j;
        float n = 0.66F * j;
        float o =
                0.85F
                        + 0.15F
                                * (float) Math.sin(clock * 11.0 + agent.seed * 30.0)
                                * (float) Math.sin(clock * 7.3 + agent.seed * 9.0);
        float[][] p = BOT;
        float[][] q = TOP;

        for (int r = 0; r < 4; r++) {
            double s = d + r * Math.PI / 2.0 + (Math.PI / 4);
            float t = (float) Math.cos(s);
            float u = (float) Math.sin(s);
            float v = (float) Math.sqrt(2.0);
            set(p[r], k[0] + t * l * v, k[1], k[2] + u * l * v);
            set(q[r], k[0] + t * m * v + (float) e * n, k[1] + n, k[2] + u * m * v);
        }

        cR = h[0] * o;
        cG = h[1] * o;
        cB = h[2] * o;

        for (int w = 0; w < 4; w++) {
            int x = (w + 1) % 4;
            quad4(p[w], p[x], q[x], q[w], 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, g, 2, w);
        }

        quad4(
                q[0], q[1], q[2], q[3], 0.0F, 1.05F, 1.0F, 1.05F, 1.0F, 2.05F, 0.0F, 2.05F, g, 2,
                4.0F);
        col(i, i, 0.0F);
        bill(k[0], k[1] + 0.07F * j, k[2], 0.09F * j * o, g, 3, (float) agent.seed);
        col(h, i, 0.3F);
        bill(k[0], k[1] + n * 0.45F, k[2], 0.95F * j, g * 0.55F * o, 4, 0.0F);
    }

    private static void paperLantern(
            AmbientFx.Agent agent, float f, float g, float[] h, float[] i) {
        float j = f;
        float[] k = rel(agent.x, agent.y, agent.z, SC);
        byte b = 12;
        byte c = 7;
        float l = 0.3F * j;
        float m = 0.5F * j;
        double d = clock * 0.2 + agent.phase;
        float n = 0.9F + 0.1F * (float) Math.sin(clock * 6.1 + agent.seed * 20.0);
        cR = h[0] * n;
        cG = h[1] * n;
        cB = h[2] * n;
        float[] o = LC;
        float[] p = LS;

        for (int q = 0; q <= b; q++) {
            double e = d + q * Math.PI * 2.0 / b;
            o[q] = (float) Math.cos(e);
            p[q] = (float) Math.sin(e);
        }

        for (int bd = 0; bd < c; bd++) {
            float bf = (float) bd / c;
            float r = (float) (bd + 1) / c;
            float s = lanternR(bf) * l;
            float t = lanternR(r) * l;
            float u = k[1] - m / 2.0F + bf * m;
            float v = k[1] - m / 2.0F + r * m;

            for (int w = 0; w < b; w++) {
                float[] x = set(Q00, k[0] + o[w] * s, u, k[2] + p[w] * s);
                float[] y = set(Q10, k[0] + o[w + 1] * s, u, k[2] + p[w + 1] * s);
                float[] z = set(Q11, k[0] + o[w + 1] * t, v, k[2] + p[w + 1] * t);
                float[] ba = set(Q01, k[0] + o[w] * t, v, k[2] + p[w] * t);
                float bb = (float) w / b;
                float bc = (float) (w + 1) / b;
                quad4(x, y, z, ba, bb, bf, bc, bf, bc, r, bb, r, g, 5, 0.0F);
            }
        }

        cR = 0.16F;
        cG = 0.09F;
        cB = 0.05F;
        cap(k[0], k[1] + m / 2.0F, k[2], l * 0.42F, 0.05F * j, g);
        cap(k[0], k[1] - m / 2.0F - 0.05F * j, k[2], l * 0.36F, 0.05F * j, g);
        col(i, i, 0.0F);
        float[] be = set(SA, k[0], k[1] - m / 2.0F - 0.05F * j, k[2]);
        float bg = (float) Math.sin(clock * 1.3 + agent.phase) * 0.04F;
        float[] bh = set(SB, k[0] + bg, be[1] - 0.32F * j, k[2]);
        line(be, bh, 0.03F * j, g, 0, 0.2F);
        col(h, i, 0.2F);
        bill(k[0], k[1], k[2], 1.0F * j, g * 0.5F * n, 4, 0.0F);
    }

    private static float lanternR(float f) {
        return 0.35F + 0.65F * (float) Math.sin(Math.PI * (0.08 + 0.84 * f));
    }

    private static void cap(float f, float g, float h, float i, float j, float k) {
        byte b = 10;

        for (int l = 0; l < b; l++) {
            float[] m = set(Q00, f + CAP_C[l] * i, g, h + CAP_S[l] * i);
            float[] n = set(Q10, f + CAP_C[l + 1] * i, g, h + CAP_S[l + 1] * i);
            float[] o = set(Q11, n[0], g + j, n[2]);
            float[] p = set(Q01, m[0], g + j, m[2]);
            float q = CAP_SHADE[l];
            float r = cR;
            float s = cG;
            float t = cB;
            cR *= q;
            cG *= q;
            cB *= q;
            quad4(m, n, o, p, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F, k, 6, 0.0F);
            cR = r;
            cG = s;
            cB = t;
        }
    }

    private static void jelly(AmbientFx.Agent agent, float f, float g, float[] h, float[] i) {
        float[] j = rel(agent.x, agent.y, agent.z, SC);
        float k = (float) Math.max(0.0, Math.sin(clock * 1.6 + agent.phase));
        float l = 1.0F - 0.18F * k * k;
        float m = 0.42F * f * l;
        float n = 0.36F * f * (1.0F + 0.12F * k);
        byte b = 14;
        byte c = 5;
        col(h, i, 0.0F);

        for (int o = 0; o < c; o++) {
            float p = (float) o / c;
            float q = (float) (o + 1) / c;
            float r = (float) Math.sin(p * Math.PI / 2.0) * m;
            float s = (float) Math.sin(q * Math.PI / 2.0) * m;
            float t = j[1] + n * (float) Math.cos(p * Math.PI / 2.0);
            float u = j[1] + n * (float) Math.cos(q * Math.PI / 2.0);

            for (int v = 0; v < b; v++) {
                float[] w = set(Q00, j[0] + JEL_C[v] * r, t, j[2] + JEL_S[v] * r);
                float[] x = set(Q10, j[0] + JEL_C[v + 1] * r, t, j[2] + JEL_S[v + 1] * r);
                float[] y = set(Q11, j[0] + JEL_C[v + 1] * s, u, j[2] + JEL_S[v + 1] * s);
                float[] z = set(Q01, j[0] + JEL_C[v] * s, u, j[2] + JEL_S[v] * s);
                quad4(
                        w,
                        x,
                        y,
                        z,
                        (float) v / b,
                        p,
                        (float) (v + 1) / b,
                        p,
                        (float) (v + 1) / b,
                        q,
                        (float) v / b,
                        q,
                        g,
                        8,
                        k);
            }
        }

        for (int ba = 0; ba < 8; ba++) {
            float bc = TEN_C[ba];
            float be = TEN_S[ba];
            float[] bg = set(SA, j[0] + bc * m * 0.92F, j[1], j[2] + be * m * 0.92F);
            float[] bh = SB;
            byte e = 9;
            float bk = (1.1F + 0.4F * (float) Math.sin(ba * 2.3 + agent.seed * 7.0)) * f;

            for (int bm = 1; bm <= e; bm++) {
                float bn = (float) bm / e;
                double bp = clock * 1.6 + agent.phase - bn * 2.2 + ba;
                set(
                        bh,
                        bg[0] + (float) Math.sin(bp) * 0.02F * f - bc * 0.006F,
                        bg[1] - bk / e * (0.8F + 0.2F * k),
                        bg[2] + (float) Math.cos(bp * 1.3) * 0.02F * f - be * 0.006F);
                col(h, i, 0.4F + 0.6F * bn);
                line(
                        bg,
                        bh,
                        0.025F * f * (1.0F - bn * 0.6F),
                        g * 0.7F * (1.0F - bn * 0.7F),
                        0,
                        0.5F + bn * 0.5F);
                float[] bq = bg;
                bg = bh;
                bh = bq;
            }
        }

        for (int bb = 0; bb < 3; bb++) {
            float[] bd = set(SA, j[0], j[1] + n * 0.1F, j[2]);
            float[] bf = SB;
            byte d = 6;

            for (int bi = 1; bi <= d; bi++) {
                float bj = (float) bi / d;
                double bl = clock * 1.2 + agent.phase - bj * 1.8 + bb * 2.1;
                set(
                        bf,
                        j[0] + (float) Math.sin(bl + bb) * 0.06F * f * bj,
                        bd[1] - 0.12F * f,
                        j[2] + (float) Math.cos(bl * 0.8 + bb) * 0.06F * f * bj);
                col(i, h, bj * 0.5F);
                ribbon(
                        bd,
                        bf,
                        0.06F * f,
                        0.06F * f * (1.0F - bj * 0.5F),
                        bj - 1.0F / d,
                        bj,
                        g * 0.8F,
                        9,
                        bb);
                float[] bo = bd;
                bd = bf;
                bf = bo;
            }
        }

        col(h, i, 0.5F);
        bill(j[0], j[1] + n * 0.4F, j[2], 0.9F * f, g * 0.35F * (0.7F + 0.3F * k), 4, 0.0F);
    }

    private static float[] set(float[] f, float g, float h, float i) {
        f[0] = g;
        f[1] = h;
        f[2] = i;
        return f;
    }

    private static float[] rel(double d, double e, double f, float[] g) {
        return set(g, (float) (d - camX), (float) (e - camY), (float) (f - camZ));
    }

    private static void col(float[] f, float[] g, float h) {
        cR = f[0] + (g[0] - f[0]) * h;
        cG = f[1] + (g[1] - f[1]) * h;
        cB = f[2] + (g[2] - f[2]) * h;
    }

    private static void line(float[] f, float[] g, float h, float i, int j, float k) {
        float l = g[0] - f[0];
        float m = g[1] - f[1];
        float n = g[2] - f[2];
        float o = (f[0] + g[0]) * 0.5F;
        float p = (f[1] + g[1]) * 0.5F;
        float q = (f[2] + g[2]) * 0.5F;
        float r = m * q - n * p;
        float s = n * o - l * q;
        float t = l * p - m * o;
        float u = (float) Math.sqrt(r * r + s * s + t * t);
        if (!(u < 1.0E-6F)) {
            float v = h * 0.5F / u;
            r *= v;
            s *= v;
            t *= v;
            float[] w = set(LP0, f[0] - r, f[1] - s, f[2] - t);
            float[] x = set(LP1, g[0] - r, g[1] - s, g[2] - t);
            float[] y = set(LP2, g[0] + r, g[1] + s, g[2] + t);
            float[] z = set(LP3, f[0] + r, f[1] + s, f[2] + t);
            quad4(w, x, y, z, 0.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, 0.0F, 1.0F, i, j, k);
        }
    }

    private static void ribbon(
            float[] f, float[] g, float h, float i, float j, float k, float l, int m, float n) {
        float o = g[0] - f[0];
        float p = g[1] - f[1];
        float q = g[2] - f[2];
        float r = (f[0] + g[0]) * 0.5F;
        float s = (f[1] + g[1]) * 0.5F;
        float t = (f[2] + g[2]) * 0.5F;
        float u = p * t - q * s;
        float v = q * r - o * t;
        float w = o * s - p * r;
        float x = (float) Math.sqrt(u * u + v * v + w * w);
        if (!(x < 1.0E-6F)) {
            u /= x;
            v /= x;
            w /= x;
            float[] y = set(LP0, f[0] - u * h, f[1] - v * h, f[2] - w * h);
            float[] z = set(LP1, g[0] - u * i, g[1] - v * i, g[2] - w * i);
            float[] ba = set(LP2, g[0] + u * i, g[1] + v * i, g[2] + w * i);
            float[] bb = set(LP3, f[0] + u * h, f[1] + v * h, f[2] + w * h);
            quad4(y, z, ba, bb, j, -1.0F, k, -1.0F, k, 1.0F, j, 1.0F, l, m, n);
        }
    }

    private static void bill(float f, float g, float h, float i, float j, int k, float l) {
        plane(f, g, h, R[0], R[1], R[2], U[0], U[1], U[2], i, i, j, k, l);
    }

    private static void plane(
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
            int r,
            float s) {
        float[] t = set(LP0, f - i * o - l * p, g - j * o - m * p, h - k * o - n * p);
        float[] u = set(LP1, f + i * o - l * p, g + j * o - m * p, h + k * o - n * p);
        float[] v = set(LP2, f + i * o + l * p, g + j * o + m * p, h + k * o + n * p);
        float[] w = set(LP3, f - i * o + l * p, g - j * o + m * p, h - k * o + n * p);
        quad4(t, u, v, w, -1.0F, -1.0F, 1.0F, -1.0F, 1.0F, 1.0F, -1.0F, 1.0F, q, r, s);
    }

    private static void quad4(
            float[] f,
            float[] g,
            float[] h,
            float[] i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r,
            int s,
            float t) {
        float u = Math.max(0.0F, Math.min(1.0F, r));
        sink.v(f[0], f[1], f[2], j, k, cR, cG, cB, u, s, t);
        sink.v(g[0], g[1], g[2], l, m, cR, cG, cB, u, s, t);
        sink.v(h[0], h[1], h[2], n, o, cR, cG, cB, u, s, t);
        sink.v(f[0], f[1], f[2], j, k, cR, cG, cB, u, s, t);
        sink.v(h[0], h[1], h[2], n, o, cR, cG, cB, u, s, t);
        sink.v(i[0], i[1], i[2], p, q, cR, cG, cB, u, s, t);
    }

    private static double noise(double d, double e, double f) {
        double g = Math.floor(d);
        double h = Math.floor(e);
        double i = Math.floor(f);
        double j = d - g;
        double k = e - h;
        double l = f - i;
        j = j * j * (3.0 - 2.0 * j);
        k = k * k * (3.0 - 2.0 * k);
        l = l * l * (3.0 - 2.0 * l);
        double m = g + h * 57.0 + i * 113.0;
        return lerp(
                lerp(lerp(h(m), h(m + 1.0), j), lerp(h(m + 57.0), h(m + 58.0), j), k),
                lerp(lerp(h(m + 113.0), h(m + 114.0), j), lerp(h(m + 170.0), h(m + 171.0), j), k),
                l);
    }

    private static double h(double d) {
        double e = Math.sin(d) * 43758.5453;
        return e - Math.floor(e);
    }

    private static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    public static float clock() {
        return (float) (fxClock % 3600.0);
    }

    static {
        for (int i = 0; i <= 10; i++) {
            double d = i * Math.PI * 2.0 / 10.0;
            CAP_C[i] = (float) Math.cos(d);
            CAP_S[i] = (float) Math.sin(d);
            if (i < 10) {
                CAP_SHADE[i] = 0.6F + 0.4F * (float) Math.cos(d - 0.8);
            }
        }

        for (int j = 0; j <= 14; j++) {
            double e = j * Math.PI * 2.0 / 14.0;
            JEL_C[j] = (float) Math.cos(e);
            JEL_S[j] = (float) Math.sin(e);
        }

        for (int k = 0; k < 8; k++) {
            double f = k * Math.PI * 2.0 / 8.0 + 0.2;
            TEN_C[k] = (float) Math.cos(f);
            TEN_S[k] = (float) Math.sin(f);
        }
    }

    private static final class Agent {
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;
        double ax;
        double ay;
        double az;
        double age;
        double life;
        double seed;
        double phase;
        final double[] tx = new double[44];
        final double[] ty = new double[44];
        final double[] tz = new double[44];
        int head = 0;
        int filled = 0;
        double sinceSample = 0.0;
        boolean live = false;
    }

    private static final class GeoLines {
        static final int FIRST = 5;
        static final int CIRCUITS = 5;
        static final int VECTORS = 6;
        static final int GRID = 7;
        static final int P_TRACE = 10;
        static final int P_NODE = 11;
        static final int P_HEAD = 12;
        static final int P_RING = 13;
        static final int DEAD = 0;
        static final int WAIT = 1;
        static final int RUN = 2;
        static final int DRAIN = 3;
        static final int MAIN = 64;
        static final int MAXL = 96;
        static final int NC = 40;
        static final int NQ = 8;
        static final int MAXG = 24;
        static final int MAXP = 256;
        static final double CELL = 0.8;
        static final double[][] AXES =
                new double[][] {
                    {1.0, 0.0, 0.0},
                    {-1.0, 0.0, 0.0},
                    {0.0, 1.0, 0.0},
                    {0.0, -1.0, 0.0},
                    {0.0, 0.0, 1.0},
                    {0.0, 0.0, -1.0}
                };
        static final AmbientFx.GeoLines.Line[] lines = new AmbientFx.GeoLines.Line[96];
        static final AmbientFx.GeoLines.Group[] groups = new AmbientFx.GeoLines.Group[24];
        static final Random rnd;
        static int nMain;
        static int nGroups;
        static int layoutFor;
        static boolean started;
        static double trailSetting;
        static boolean camKnown;
        static double ecx;
        static double ecy;
        static double ecz;
        static double upx;
        static double upy;
        static double upz;
        static double urad;
        static AmbientFx.Ground ug;
        static int ust;
        static final double[] SPOT;
        static final double[] SCORE;
        static final int[] CELLS;
        static final double[] DIR;
        static final int[] OPT_YAW;
        static final int[] OPT_PITCH;
        static final float[] PX;
        static final float[] PY;
        static final float[] PZ;
        static final float[] PS;
        static final float[] LX;
        static final float[] LY;
        static final float[] LZ;
        static final float[] RX;
        static final float[] RY;
        static final float[] RZ;
        static final float[] PA;
        static final float[] PK;
        static final float[] PR;
        static final float[] PG;
        static final float[] PB;
        static int np;
        static float SX;
        static float SY;
        static float SZ;
        static TargetFx.Sink out;
        static double bcx;
        static double bcy;
        static double bcz;
        static float[] bR;
        static float[] bU;

        static void reset() {
            for (AmbientFx.GeoLines.Line line : lines) {
                line.state = 0;
                line.cn = 0;
                line.qn = 0;
                line.ending = false;
            }

            for (AmbientFx.GeoLines.Group group : groups) {
                group.live = false;
            }

            layoutFor = -1;
            started = false;
        }

        static double speedOf(int i) {
            return i == 6 ? 6.5 : (i == 7 ? 2.3 : 3.4);
        }

        static double trailOf(int i) {
            return (i == 6 ? 4.5 : (i == 7 ? 15.0 : 6.5)) * trailSetting;
        }

        static void update(
                int i,
                int j,
                double d,
                double e,
                double f,
                double g,
                double h,
                double k,
                AmbientFx.Ground ground) {
            ust = i;
            upx = g;
            upy = h;
            upz = k;
            urad = d;
            ug = ground;
            j = Math.max(2, Math.min(64, j));
            if (j != layoutFor) {
                layout(i, j);
            }

            boolean bl = !started;
            started = true;
            double l = speedOf(i) * e;
            double m = trailOf(i);
            if (i == 6) {
                for (int n = 0; n < nGroups; n++) {
                    AmbientFx.GeoLines.Group group = groups[n];
                    if (group.live) {
                        if (group.wait > 0.0) {
                            group.wait -= f;
                        } else {
                            group.age += f;
                            double r = Math.hypot(group.x - g, group.z - k);
                            if (!(group.age > group.life)
                                    && !(r > d * 1.45)
                                    && !(Math.abs(group.y - h) > 24.0)) {
                                plan(group, l * f);
                            } else {
                                group.live = false;

                                for (int p = 0; p < group.n; p++) {
                                    lines[group.first + p].ending = true;
                                }
                            }
                        }
                    } else {
                        boolean bl1 = true;

                        for (int o = 0; o < group.n; o++) {
                            if (lines[group.first + o].state != 0) {
                                bl1 = false;
                                break;
                            }
                        }

                        if (bl1) {
                            spawnGroup(group, n, bl);
                        }
                    }
                }
            }

            for (int q = 0; q < 96; q++) {
                AmbientFx.GeoLines.Line line = lines[q];
                if (line.state == 0) {
                    if (i != 6 && q < nMain) {
                        spawnGridLine(line, bl);
                    }

                    if (line.state == 0) {
                        continue;
                    }
                }

                if (line.state == 1) {
                    line.wait -= f;
                    if (line.wait > 0.0) {
                        continue;
                    }

                    line.state = 2;
                }

                double s = Math.hypot(line.x - g, line.z - k);
                if (s > d * 3.0 + 16.0) {
                    line.state = 0;
                } else {
                    if (line.state == 2) {
                        line.age += f;
                        boolean bl2 = i == 6 ? line.group >= 0 : q < nMain || line.branch;
                        if (!bl2
                                || line.age > line.life
                                || s > d * 1.35
                                || Math.abs(line.y - h) > 24.0) {
                            line.ending = true;
                        }

                        if (i == 6) {
                            if (line.ending) {
                                drain(line);
                            } else {
                                runMember(line, l * f);
                            }
                        } else {
                            runGrid(line, l * f);
                        }

                        line.tailS = Math.max(line.tailS, line.s - m);
                    } else if (line.state == 3) {
                        line.drainT += f;
                        line.tailS = line.tailS + Math.max(l, 2.0) * (i == 7 ? 2.2 : 1.4) * f;
                        if (line.tailS >= line.s) {
                            line.state = 0;
                            continue;
                        }
                    }

                    while (line.cn > 1 && line.cs[(line.c0 + 1) % 40] <= line.tailS) {
                        line.c0 = (line.c0 + 1) % 40;
                        line.cn--;
                    }
                }
            }
        }

        static void layout(int i, int j) {
            layoutFor = j;
            if (i != 6) {
                nMain = j;
                nGroups = 0;
            } else {
                nMain = j;

                for (AmbientFx.GeoLines.Line line : lines) {
                    line.group = -1;
                }

                int l = 0;

                int m;
                for (m = 0; l < j && m < 24; m++) {
                    int n = j - l;
                    int p = Math.min(3 + rnd.nextInt(3), n);
                    if (n - p < 2) {
                        p = n <= 6 ? n : p;
                    }

                    AmbientFx.GeoLines.Group group = groups[m];
                    group.first = l;
                    group.n = p;

                    for (int k = 0; k < p; k++) {
                        lines[l + k].group = m;
                    }

                    l += p;
                }

                for (int o = m; o < 24; o++) {
                    groups[o].live = false;
                    groups[o].n = 0;
                }

                nGroups = m;
            }
        }

        static void reset(AmbientFx.GeoLines.Line line, double d, double e, double f) {
            line.x = d;
            line.y = e;
            line.z = f;
            line.s = 0.0;
            line.tailS = 0.0;
            line.age = 0.0;
            line.drainT = 0.0;
            line.ending = false;
            line.branch = false;
            line.c0 = 0;
            line.cn = 0;
            line.qn = 0;
            line.q0 = 0;
            line.seed = rnd.nextFloat();
            corner(line);
        }

        static void corner(AmbientFx.GeoLines.Line line) {
            if (line.cn == 40) {
                line.c0 = (line.c0 + 1) % 40;
                line.cn--;
                line.tailS = Math.max(line.tailS, line.cs[line.c0]);
            }

            int i = (line.c0 + line.cn) % 40;
            line.cx[i] = line.x;
            line.cy[i] = line.y;
            line.cz[i] = line.z;
            line.cs[i] = line.s;
            line.cn++;
        }

        static void move(AmbientFx.GeoLines.Line line, double d) {
            line.x = line.x + line.dx * d;
            line.y = line.y + line.dy * d;
            line.z = line.z + line.dz * d;
            line.s += d;
        }

        static void drain(AmbientFx.GeoLines.Line line) {
            line.state = 3;
            line.drainT = 0.0;
            line.span0 = Math.max(0.001, line.s - line.tailS);
        }

        static double ground(double d, double e) {
            return AmbientFx.groundNear(ug, d, e, upy);
        }

        static boolean pickSpot(double[] d, double e, double f, double g, double h, double i) {
            for (int j = 0; j < 10; j++) {
                double k = rnd.nextDouble() * Math.PI * 2.0;
                double l = urad * (e + (f - e) * Math.sqrt(rnd.nextDouble()));
                double m = upx + Math.cos(k) * l;
                double n = upz + Math.sin(k) * l;
                double o = ground(m, n) + g + rnd.nextDouble() * (h - g);
                if (!camKnown || !(sq(m - ecx) + sq(o - ecy) + sq(n - ecz) < i * i)) {
                    d[0] = m;
                    d[1] = o;
                    d[2] = n;
                    return true;
                }
            }

            return false;
        }

        static void spawnGridLine(AmbientFx.GeoLines.Line line, boolean bl) {
            boolean bl1 = ust == 7;
            if (pickSpot(SPOT, 0.12, 0.85, 1.0, bl1 ? 4.5 : 6.0, 3.5)) {
                double d = Math.round(SPOT[0] / 0.8) * 0.8;
                double e = Math.round(SPOT[1] / 0.8) * 0.8;
                double f = Math.round(SPOT[2] / 0.8) * 0.8;
                reset(line, d, e, f);
                line.dx = line.dy = line.dz = 0.0;
                line.life = bl1 ? 12.0 + rnd.nextDouble() * 9.0 : 6.0 + rnd.nextDouble() * 7.0;
                line.state = 1;
                line.wait = bl ? rnd.nextDouble() * 2.5 : 0.05 + rnd.nextDouble() * 0.6;
                turnGrid(line, true);
            }
        }

        static void runGrid(AmbientFx.GeoLines.Line line, double d) {
            for (int i = 0; i < 8 && d > 0.0; i++) {
                if (d < line.toNode) {
                    move(line, d);
                    line.toNode -= d;
                    return;
                }

                move(line, line.toNode);
                d -= line.toNode;
                line.x = Math.round(line.x / 0.8) * 0.8;
                line.y = Math.round(line.y / 0.8) * 0.8;
                line.z = Math.round(line.z / 0.8) * 0.8;
                corner(line);
                if (line.ending) {
                    drain(line);
                    return;
                }

                turnGrid(line, false);
            }
        }

        static void turnGrid(AmbientFx.GeoLines.Line line, boolean bl) {
            boolean bl1 = ust == 7;
            double d = Math.hypot(line.x - upx, line.z - upz);
            int i = -1;
            int j = -1;

            for (int k = 0; k < 6; k++) {
                double e = AXES[k][0];
                double f = AXES[k][1];
                double g = AXES[k][2];
                SCORE[k] = -1.0E9;
                if (bl || !(Math.abs(e * line.dx + f * line.dy + g * line.dz) > 0.5)) {
                    int l = bl1 ? 2 + rnd.nextInt(5) : 1 + rnd.nextInt(4);
                    CELLS[k] = l;
                    double h = l * 0.8;
                    double m = line.x + e * h;
                    double n = line.y + f * h;
                    double o = line.z + g * h;
                    double p = rnd.nextDouble() * (f != 0.0 ? 0.6 : 1.0);
                    double q =
                            Math.max(
                                    ground(m, o),
                                    ground(line.x + e * h * 0.5, line.z + g * h * 0.5));
                    if (n < q + 0.8) {
                        p -= 2.5;
                    }

                    if (n > q + (bl1 ? 6.0 : 8.0)) {
                        p -= 2.5;
                    }

                    if (d > urad * 0.55) {
                        p += (d - Math.hypot(m - upx, o - upz)) / h * 0.9;
                    }

                    if (camKnown && segDist(line.x, line.y, line.z, m, n, o, ecx, ecy, ecz) < 1.8) {
                        p -= 4.0;
                    }

                    if (segDist(line.x, line.y, line.z, m, n, o, upx, upy + 1.0, upz) < 1.3) {
                        p -= 4.0;
                    }

                    SCORE[k] = p;
                    if (i < 0 || p > SCORE[i]) {
                        j = i;
                        i = k;
                    } else if (j < 0 || p > SCORE[j]) {
                        j = k;
                    }
                }
            }

            if (i < 0) {
                i = 0;
            }

            line.dx = AXES[i][0];
            line.dy = AXES[i][1];
            line.dz = AXES[i][2];
            line.toNode = CELLS[i] * 0.8;
            if (ust == 5
                    && !bl
                    && !line.branch
                    && j >= 0
                    && SCORE[j] > -1.0
                    && rnd.nextDouble() < 0.28) {
                for (int r = 64; r < 96; r++) {
                    AmbientFx.GeoLines.Line line1 = lines[r];
                    if (line1.state == 0) {
                        reset(line1, line.x, line.y, line.z);
                        line1.branch = true;
                        line1.dx = AXES[j][0];
                        line1.dy = AXES[j][1];
                        line1.dz = AXES[j][2];
                        line1.toNode = CELLS[j] * 0.8;
                        line1.life = 1.2 + rnd.nextDouble() * 2.6;
                        line1.state = 2;
                        break;
                    }
                }
            }
        }

        static void spawnGroup(AmbientFx.GeoLines.Group group, int l, boolean bl) {
            if (group.n > 0 && pickSpot(SPOT, 0.3, 0.85, 1.8, 5.5, 5.0)) {
                group.yaw = rnd.nextInt(8);
                group.pitch = 0;
                dirOf(group.yaw, group.pitch, DIR);
                double d = DIR[0];
                double e = DIR[2];
                group.dx = d;
                group.dy = 0.0;
                group.dz = e;
                group.x = SPOT[0] + d * 2.5;
                group.y = SPOT[1];
                group.z = SPOT[2] + e * 2.5;
                group.toTurn = 0.8 + rnd.nextDouble() * 2.0;
                group.age = 0.0;
                group.life = 8.0 + rnd.nextDouble() * 6.0;
                group.live = true;
                group.wait = bl ? rnd.nextDouble() * 2.5 : 0.1 + rnd.nextDouble() * 0.7;
                double f = -e;
                double g = d;

                for (int i = 0; i < group.n; i++) {
                    AmbientFx.GeoLines.Line line = lines[group.first + i];
                    double h = (i - (group.n - 1) * 0.5) * 0.26;
                    double j = (rnd.nextDouble() - 0.5) * 0.12;
                    double k = rnd.nextDouble() * 0.7;
                    reset(line, SPOT[0] - d * k + f * h, SPOT[1] + j, SPOT[2] - e * k + g * h);
                    line.dx = d;
                    line.dy = 0.0;
                    line.dz = e;
                    line.life = 1.0E9;
                    line.state = 1;
                    line.wait = group.wait;
                }
            }
        }

        static void dirOf(int i, int j, double[] d) {
            double e = i * Math.PI / 4.0;
            double f = j == 0 ? 1.0 : Math.sqrt(0.5);
            d[0] = Math.cos(e) * f;
            d[1] = j * Math.sqrt(0.5);
            d[2] = Math.sin(e) * f;
        }

        static void plan(AmbientFx.GeoLines.Group group, double d) {
            for (int i = 0; i < 8 && d > 0.0; i++) {
                if (d < group.toTurn) {
                    group.x = group.x + group.dx * d;
                    group.y = group.y + group.dy * d;
                    group.z = group.z + group.dz * d;
                    group.toTurn -= d;
                    return;
                }

                group.x = group.x + group.dx * group.toTurn;
                group.y = group.y + group.dy * group.toTurn;
                group.z = group.z + group.dz * group.toTurn;
                d -= group.toTurn;
                int j = 0;
                if (group.pitch != 0) {
                    OPT_YAW[j] = group.yaw;
                    OPT_PITCH[j++] = 0;
                } else {
                    for (int k = -2; k <= 2; k++) {
                        if (k != 0) {
                            OPT_YAW[j] = group.yaw + k + 8 & 7;
                            OPT_PITCH[j++] = 0;
                        }
                    }

                    OPT_YAW[j] = group.yaw;
                    OPT_PITCH[j++] = 1;
                    OPT_YAW[j] = group.yaw;
                    OPT_PITCH[j++] = -1;
                }

                double x = ground(group.x, group.z);
                double e = Math.hypot(group.x - upx, group.z - upz);
                int l = 0;
                double f = -1.0E9;

                for (int m = 0; m < j; m++) {
                    dirOf(OPT_YAW[m], OPT_PITCH[m], DIR);
                    double g = 3.0;
                    double n = group.x + DIR[0] * g;
                    double p = group.y + DIR[1] * g;
                    double r = group.z + DIR[2] * g;
                    double t = rnd.nextDouble();
                    if (OPT_PITCH[m] != 0) {
                        t -= 0.55;
                    }

                    if (Math.abs(OPT_YAW[m] - group.yaw) == 2
                            || Math.abs(OPT_YAW[m] - group.yaw) == 6) {
                        t -= 0.15;
                    }

                    double v = x + 1.3;
                    double w = x + 6.5;
                    if (group.y < v) {
                        t += OPT_PITCH[m] > 0 ? 1.5 : (OPT_PITCH[m] < 0 ? -3.0 : 0.0);
                    }

                    if (group.y > w) {
                        t += OPT_PITCH[m] < 0 ? 1.5 : (OPT_PITCH[m] > 0 ? -3.0 : 0.0);
                    }

                    if (p < ground(n, r) + 1.0) {
                        t -= 2.5;
                    }

                    if (e > urad * 0.5) {
                        t += (e - Math.hypot(n - upx, r - upz)) / g * 1.3;
                    }

                    if (camKnown
                            && segDist(
                                            group.x,
                                            group.y,
                                            group.z,
                                            n + DIR[0],
                                            p + DIR[1],
                                            r + DIR[2],
                                            ecx,
                                            ecy,
                                            ecz)
                                    < 2.6) {
                        t -= 4.0;
                    }

                    if (segDist(group.x, group.y, group.z, n, p, r, upx, upy + 1.0, upz) < 2.0) {
                        t -= 4.0;
                    }

                    if (t > f) {
                        f = t;
                        l = m;
                    }
                }

                group.yaw = OPT_YAW[l];
                group.pitch = OPT_PITCH[l];
                dirOf(group.yaw, group.pitch, DIR);
                double y = group.dx + DIR[0];
                double h = group.dy + DIR[1];
                double o = group.dz + DIR[2];
                double q = Math.sqrt(y * y + h * h + o * o);
                y /= q;
                h /= q;
                o /= q;

                for (int s = 0; s < group.n; s++) {
                    AmbientFx.GeoLines.Line line = lines[group.first + s];
                    if ((line.state == 2 || line.state == 1) && !line.ending && line.qn < 8) {
                        int u = (line.q0 + line.qn) % 8 * 9;
                        line.qp[u] = group.x;
                        line.qp[u + 1] = group.y;
                        line.qp[u + 2] = group.z;
                        line.qp[u + 3] = y;
                        line.qp[u + 4] = h;
                        line.qp[u + 5] = o;
                        line.qp[u + 6] = DIR[0];
                        line.qp[u + 7] = DIR[1];
                        line.qp[u + 8] = DIR[2];
                        line.qn++;
                    }
                }

                group.dx = DIR[0];
                group.dy = DIR[1];
                group.dz = DIR[2];
                group.toTurn =
                        group.pitch != 0
                                ? 1.0 + rnd.nextDouble() * 1.2
                                : 1.8 + rnd.nextDouble() * 3.4;
            }
        }

        static void runMember(AmbientFx.GeoLines.Line line, double d) {
            int i = 0;

            while (i < 8 && d > 0.0) {
                if (line.qn > 0) {
                    int j = line.q0 * 9;
                    double[] e = line.qp;
                    double f =
                            (line.x - e[j]) * e[j + 3]
                                    + (line.y - e[j + 1]) * e[j + 4]
                                    + (line.z - e[j + 2]) * e[j + 5];
                    double g = line.dx * e[j + 3] + line.dy * e[j + 4] + line.dz * e[j + 5];
                    double h = g > 1.0E-6 ? Math.max(0.0, -f / g) : 0.0;
                    if (h <= d) {
                        move(line, h);
                        d -= h;
                        corner(line);
                        line.dx = e[j + 6];
                        line.dy = e[j + 7];
                        line.dz = e[j + 8];
                        line.q0 = (line.q0 + 1) % 8;
                        line.qn--;
                        i++;
                        continue;
                    }
                }

                move(line, d);
                return;
            }
        }

        static double segDist(
                double d,
                double e,
                double f,
                double g,
                double h,
                double i,
                double j,
                double k,
                double l) {
            double m = g - d;
            double n = h - e;
            double o = i - f;
            double p = m * m + n * n + o * o;
            double q =
                    p < 1.0E-9
                            ? 0.0
                            : Math.max(
                                    0.0,
                                    Math.min(1.0, ((j - d) * m + (k - e) * n + (l - f) * o) / p));
            return Math.sqrt(sq(d + m * q - j) + sq(e + n * q - k) + sq(f + o * q - l));
        }

        static double sq(double d) {
            return d * d;
        }

        static void build(
                TargetFx.Sink sink,
                double d,
                double e,
                double f,
                float[] g,
                float[] h,
                float i,
                float j,
                float k,
                float[] l,
                float[] m) {
            out = sink;
            bcx = d;
            bcy = e;
            bcz = f;
            bR = g;
            bU = h;
            ecx = d;
            ecy = e;
            ecz = f;
            camKnown = true;
            trailSetting = Math.max(0.05, j);
            int n = AmbientFx.style;
            double o = speedOf(n);

            for (AmbientFx.GeoLines.Line line : lines) {
                if (line.state == 2 || line.state == 3) {
                    float p = k * smooth01((float) (line.age / (line.branch ? 0.25 : 0.6)));
                    if (line.state == 3) {
                        p *=
                                (float)
                                        Math.sqrt(
                                                Math.max(
                                                        0.0,
                                                        Math.min(
                                                                1.0,
                                                                (line.s - line.tailS)
                                                                        / line.span0)));
                    }

                    if (!(p <= 0.003F)) {
                        trace(line, n, i, p, l, m);
                        if (n != 6) {
                            double q = Math.max(1.0E-4, line.s - line.tailS);

                            for (int s = 0; s < line.cn; s++) {
                                int t = (line.c0 + s) % 40;
                                double u = line.cs[t];
                                if (!(u < line.tailS - 1.0E-6) && !(u > line.s + 1.0E-6)) {
                                    float v = (float) ((line.s - u) / q);
                                    float w =
                                            (float) Math.max(0.0, 1.0 - (line.s - u) / (o * 0.45));
                                    float x = (1.0F - v) * (1.0F - v);
                                    float y = (float) (line.cx[t] - d);
                                    float z = (float) (line.cy[t] - e);
                                    float ba = (float) (line.cz[t] - f);
                                    float bb = camFade(y, z, ba);
                                    AmbientFx.col(l, m, (float) Math.pow(v, 0.7));
                                    float bc = (n == 7 ? 0.07F : 0.085F) * i * (1.0F + 0.5F * w);
                                    bc = Math.max(bc, minHalf(y, z, ba) * 3.5F);
                                    AmbientFx.bill(
                                            y, z, ba, bc, p * bb * (0.25F + 0.75F * x), 11, w);
                                    if (n == 7) {
                                        float bd = (float) ((line.s - u) / (o * 0.9));
                                        if (bd < 1.0F) {
                                            AmbientFx.bill(
                                                    y,
                                                    z,
                                                    ba,
                                                    (0.1F + 0.55F * bd) * i,
                                                    p * bb * (1.0F - bd) * (1.0F - bd),
                                                    13,
                                                    bd);
                                        }
                                    }
                                }
                            }
                        }

                        float be =
                                line.state == 2
                                        ? 1.0F
                                        : Math.max(0.0F, 1.0F - (float) line.drainT / 0.35F);
                        if (be > 0.003F) {
                            float r = (float) (line.x - d);
                            float bf = (float) (line.y - e);
                            float bg = (float) (line.z - f);
                            AmbientFx.col(l, l, 0.0F);
                            float bh =
                                    (n == 6 ? 0.15F : (n == 7 ? 0.2F : 0.26F))
                                            * i
                                            * (0.6F + 0.4F * be);
                            AmbientFx.bill(
                                    r,
                                    bf,
                                    bg,
                                    Math.max(bh, minHalf(r, bf, bg) * 6.0F),
                                    p * be * camFade(r, bf, bg),
                                    12,
                                    n == 6 ? 1.0F : 0.0F);
                        }
                    }
                }
            }
        }

        static float smooth01(float f) {
            f = Math.max(0.0F, Math.min(1.0F, f));
            return f * f * (3.0F - 2.0F * f);
        }

        static float camFade(float f, float g, float h) {
            float i = (float) Math.sqrt(f * f + g * g + h * h);
            return smooth01((i - 0.7F) / 1.4F);
        }

        static float minHalf(float f, float g, float h) {
            return (float) Math.sqrt(f * f + g * g + h * h) * 7.0E-4F;
        }

        static void addPt(double d, double e, double f, double g) {
            float h = (float) (d - bcx);
            float i = (float) (e - bcy);
            float j = (float) (f - bcz);
            if (np > 0) {
                float k = PX[np - 1];
                float l = PY[np - 1];
                float m = PZ[np - 1];
                float n = h - k;
                float o = i - l;
                float p = j - m;
                float q = (float) Math.sqrt(n * n + o * o + p * p);
                if (q < 1.0E-4F) {
                    return;
                }

                int r = (int) Math.ceil(q / 0.5F);
                float s = PS[np - 1];

                for (int t = 1; t < r && np < 255; t++) {
                    float u = (float) t / r;
                    PX[np] = k + n * u;
                    PY[np] = l + o * u;
                    PZ[np] = m + p * u;
                    PS[np] = s + ((float) g - s) * u;
                    np++;
                }
            }

            if (np < 256) {
                PX[np] = h;
                PY[np] = i;
                PZ[np] = j;
                PS[np] = (float) g;
                np++;
            }
        }

        static void trace(
                AmbientFx.GeoLines.Line line, int i, float f, float g, float[] h, float[] j) {
            double d = line.s;
            double e = line.tailS;
            double k = d - e;
            if (!(k < 0.02)) {
                np = 0;
                addPt(line.x, line.y, line.z, d);

                for (int l = line.cn - 1; l >= 0; l--) {
                    int m = (line.c0 + l) % 40;
                    double n = line.cs[m];
                    if (!(n > e)) {
                        int p = l + 1 < line.cn ? (line.c0 + l + 1) % 40 : -1;
                        double q = p >= 0 ? line.cx[p] : line.x;
                        double s = p >= 0 ? line.cy[p] : line.y;
                        double u = p >= 0 ? line.cz[p] : line.z;
                        double w = p >= 0 ? line.cs[p] : d;
                        double y = w - n < 1.0E-9 ? 0.0 : (e - n) / (w - n);
                        addPt(
                                line.cx[m] + (q - line.cx[m]) * y,
                                line.cy[m] + (s - line.cy[m]) * y,
                                line.cz[m] + (u - line.cz[m]) * y,
                                e);
                        break;
                    }

                    if (n < d) {
                        addPt(line.cx[m], line.cy[m], line.cz[m], n);
                    }
                }

                if (np >= 2) {
                    float bp = (i == 6 ? 0.014F : (i == 7 ? 0.022F : 0.028F)) * f;
                    float bq = i == 7 ? 2.0F : 0.0F;
                    boolean bl1 = line.state == 3;

                    for (int o = 0; o < np; o++) {
                        float bs = PX[o];
                        float bu = PY[o];
                        float r = PZ[o];
                        float bv = 0.0F;
                        float t = 0.0F;
                        float bw = 0.0F;
                        float v = 0.0F;
                        float bx = 0.0F;
                        float x = 0.0F;
                        float by = 0.0F;
                        float z = 0.0F;
                        float ba = (float) Math.sqrt(bs * bs + bu * bu + r * r) + 1.0E-6F;
                        if (o > 0) {
                            float bb = bs - PX[o - 1];
                            float bc = bu - PY[o - 1];
                            float bd = r - PZ[o - 1];
                            float be = (float) Math.sqrt(bb * bb + bc * bc + bd * bd) + 1.0E-9F;
                            bv = bc * r - bd * bu;
                            t = bd * bs - bb * r;
                            bw = bb * bu - bc * bs;
                            float bf = (float) Math.sqrt(bv * bv + t * t + bw * bw);
                            if (bf > 1.0E-9F) {
                                bv /= bf;
                                t /= bf;
                                bw /= bf;
                                by = smooth01((bf / (be * ba) - 0.04F) / 0.26F) + 1.0E-4F;
                            }
                        }

                        if (o < np - 1) {
                            float bz = PX[o + 1] - bs;
                            float cb = PY[o + 1] - bu;
                            float cd = PZ[o + 1] - r;
                            float cf = (float) Math.sqrt(bz * bz + cb * cb + cd * cd) + 1.0E-9F;
                            v = cb * r - cd * bu;
                            bx = cd * bs - bz * r;
                            x = bz * bu - cb * bs;
                            float ch = (float) Math.sqrt(v * v + bx * bx + x * x);
                            if (ch > 1.0E-9F) {
                                v /= ch;
                                bx /= ch;
                                x /= ch;
                                z = smooth01((ch / (cf * ba) - 0.04F) / 0.26F) + 1.0E-4F;
                            }
                        }

                        float ca = bv * by + v * z;
                        float cc = t * by + bx * z;
                        float ce = bw * by + x * z;
                        float cg = 1.0F;
                        float ci = (float) Math.sqrt(ca * ca + cc * cc + ce * ce);
                        if (ci < 1.0E-5F) {
                            if (o > 0) {
                                ca = SX;
                                cc = SY;
                                ce = SZ;
                            } else {
                                ca = bR[0];
                                cc = bR[1];
                                ce = bR[2];
                            }
                        } else {
                            ca /= ci;
                            cc /= ci;
                            ce /= ci;
                            float bg = by >= z ? bv : v;
                            float bh = by >= z ? t : bx;
                            float bi = by >= z ? bw : x;
                            cg = 1.0F / Math.max(0.45F, Math.abs(ca * bg + cc * bh + ce * bi));
                        }

                        if (o > 0 && ca * SX + cc * SY + ce * SZ < 0.0F) {
                            ca = -ca;
                            cc = -cc;
                            ce = -ce;
                        }

                        SX = ca;
                        SY = cc;
                        SZ = ce;
                        float cj = (float) ((d - PS[o]) / k);
                        float ck = bp * (1.0F - 0.35F * cj);
                        float cl = 1.0F;
                        float bj = minHalf(bs, bu, r);
                        if (ck < bj) {
                            cl = ck / bj;
                            ck = bj;
                        }

                        float bk = ck * 5.0F * cg;
                        LX[o] = bs + ca * bk;
                        LY[o] = bu + cc * bk;
                        LZ[o] = r + ce * bk;
                        RX[o] = bs - ca * bk;
                        RY[o] = bu - cc * bk;
                        RZ[o] = r - ce * bk;
                        float bl =
                                i == 7
                                        ? (float) Math.pow(1.0F - cj, 0.9)
                                        : (1.0F - cj) * (1.0F - cj) * (1.6F - 0.6F * (1.0F - cj));
                        float bm = bl1 ? smooth01((float) (d - PS[o]) / 0.25F) : 1.0F;
                        PA[o] = g * bl * cl * bm * camFade(bs, bu, r);
                        float bn = (1.0F - cj) * (1.0F - cj) * (1.0F - cj) * (1.0F - cj);
                        PK[o] = Math.min(bn, 0.999F) + bq;
                        float bo = (float) Math.pow(cj, 0.7);
                        PR[o] = h[0] + (j[0] - h[0]) * bo;
                        PG[o] = h[1] + (j[1] - h[1]) * bo;
                        PB[o] = h[2] + (j[2] - h[2]) * bo;
                    }

                    for (int br = 0; br + 1 < np; br++) {
                        int bt = br + 1;
                        vtx(LX[br], LY[br], LZ[br], PS[br], 1.0F, br);
                        vtx(RX[br], RY[br], RZ[br], PS[br], -1.0F, br);
                        vtx(RX[bt], RY[bt], RZ[bt], PS[bt], -1.0F, bt);
                        vtx(LX[br], LY[br], LZ[br], PS[br], 1.0F, br);
                        vtx(RX[bt], RY[bt], RZ[bt], PS[bt], -1.0F, bt);
                        vtx(LX[bt], LY[bt], LZ[bt], PS[bt], 1.0F, bt);
                    }
                }
            }
        }

        static void vtx(float f, float g, float h, float i, float j, int k) {
            out.v(
                    f,
                    g,
                    h,
                    i,
                    j,
                    PR[k],
                    PG[k],
                    PB[k],
                    Math.max(0.0F, Math.min(1.0F, PA[k])),
                    10.0F,
                    PK[k]);
        }

        static {
            for (int i = 0; i < 96; i++) {
                lines[i] = new AmbientFx.GeoLines.Line();
            }

            for (int j = 0; j < 24; j++) {
                groups[j] = new AmbientFx.GeoLines.Group();
            }

            rnd = new Random(77L);
            nMain = 0;
            nGroups = 0;
            layoutFor = -1;
            trailSetting = 1.0;
            SPOT = new double[3];
            SCORE = new double[6];
            CELLS = new int[6];
            DIR = new double[3];
            OPT_YAW = new int[6];
            OPT_PITCH = new int[6];
            PX = new float[256];
            PY = new float[256];
            PZ = new float[256];
            PS = new float[256];
            LX = new float[256];
            LY = new float[256];
            LZ = new float[256];
            RX = new float[256];
            RY = new float[256];
            RZ = new float[256];
            PA = new float[256];
            PK = new float[256];
            PR = new float[256];
            PG = new float[256];
            PB = new float[256];
        }

        static final class Group {
            boolean live;
            int first;
            int n;
            int yaw;
            int pitch;
            double x;
            double y;
            double z;
            double dx;
            double dy;
            double dz;
            double toTurn;
            double age;
            double life;
            double wait;
        }

        static final class Line {
            int state;
            int group = -1;
            double wait;
            double x;
            double y;
            double z;
            double dx;
            double dy;
            double dz;
            double s;
            double tailS;
            double toNode;
            double age;
            double life;
            double drainT;
            double span0;
            boolean ending;
            boolean branch;
            final double[] cx = new double[40];
            final double[] cy = new double[40];
            final double[] cz = new double[40];
            final double[] cs = new double[40];
            int c0;
            int cn;
            final double[] qp = new double[72];
            int q0;
            int qn;
            float seed;
        }
    }

    public interface Ground {
        double y(double d, double e);
    }
}
