package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;

public final class CorpseFx {
    private static final float LIFE = 2.1F;
    private static final float CUT = 0.32F;
    private static final CorpseFx.Slot[] SLOTS =
            new CorpseFx.Slot[] {
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot(),
                new CorpseFx.Slot()
            };
    private static final List<CorpseFx.Corpse> corpses = new ArrayList<>();
    private static int counter = 0;

    private CorpseFx() {}

    public static CorpseFx.Slot acquire(int i, int j) {
        CorpseFx.Slot slot = null;

        for (CorpseFx.Slot slot1 : SLOTS) {
            boolean bl = BodyFx.uses(slot1);

            for (CorpseFx.Corpse corpse : (Iterable<CorpseFx.Corpse>) corpses) {
                if (corpse.slot == slot1) {
                    bl = true;
                    break;
                }
            }

            if (!bl) {
                slot = slot1;
                break;
            }
        }

        if (slot == null && !corpses.isEmpty()) {
            slot = ((CorpseFx.Corpse) corpses.get(0)).slot;
            corpses.remove(0);
        }

        if (slot == null) {
            slot = BodyFx.evictOldest();
        }

        if (slot == null) {
            slot = SLOTS[0];
        }

        if (slot.fbo == 0 || slot.w != i || slot.h != j) {
            if (slot.tex == 0) {
                slot.tex = GL11.glGenTextures();
            }

            GlStateManager._activeTexture(33984);
            int k = GL11.glGetInteger(32873);
            GlStateManager._bindTexture(slot.tex);
            GL11.glTexParameteri(3553, 10241, 9729);
            GL11.glTexParameteri(3553, 10240, 9729);
            GL11.glTexParameteri(3553, 10242, 33071);
            GL11.glTexParameteri(3553, 10243, 33071);
            GL11.glTexParameteri(3553, 33085, 0);
            int l = GL11.glGetInteger(35055);
            GL15.glBindBuffer(35052, 0);
            GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
            GL15.glBindBuffer(35052, l);
            GlStateManager._bindTexture(k);
            if (slot.fbo == 0) {
                slot.fbo = GL30.glGenFramebuffers();
            }

            int m = GL11.glGetInteger(36006);
            GL30.glBindFramebuffer(36160, slot.fbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, slot.tex, 0);
            GL30.glBindFramebuffer(36160, m);
            slot.w = i;
            slot.h = j;
        }

        return slot;
    }

    public static int fbo(CorpseFx.Slot slot) {
        return slot.fbo;
    }

    public static void add(
            CorpseFx.Slot slot, double[] d, double[] e, double[] f, double g, int i) {
        corpses.add(
                new CorpseFx.Corpse(
                        slot,
                        d,
                        e,
                        f,
                        g,
                        System.nanoTime(),
                        i,
                        counter++ * 0.6180339F % 1.0F,
                        null,
                        null));
    }

    public static void addAnchored(
            CorpseFx.Slot slot,
            double[] d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j,
            double k,
            double l,
            int m) {
        if (BodyFx.isBodyStyle(j)) {
            BodyFx.add(slot, d, e, f, g, h, i, k, l, j, m);
        } else {
            addAnchored(slot, d, e, f, g, h, i, j);
        }
    }

    public static void addAnchored(
            CorpseFx.Slot slot,
            double[] d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j) {
        if (BodyFx.isBodyStyle(j)) {
            BodyFx.add(slot, d, e, f, g, h, i, 0.6, 1.8, j, Integer.MIN_VALUE);
        } else {
            corpses.add(
                    new CorpseFx.Corpse(
                            slot,
                            new double[3],
                            new double[3],
                            new double[3],
                            i,
                            System.nanoTime(),
                            j,
                            counter++ * 0.6180339F % 1.0F,
                            d,
                            new double[] {e, f, g, h}));
        }
    }

    private static void place(CorpseFx.Corpse corpse) {
        if (corpse.anchor != null) {
            float[] f = new float[3];
            float[] g = new float[3];
            float[] h = new float[3];
            SkyShaderRenderer.cameraAxes(f, g, h);
            double d = corpse.box[0];
            double e = corpse.box[1];
            double i = corpse.box[2];
            double j = corpse.box[3];

            for (int k = 0; k < 3; k++) {
                corpse.o[k] = corpse.anchor[k] + f[k] * (d - i / 2.0) + g[k] * (e - j / 2.0);
                corpse.u[k] = f[k] * i;
                corpse.v[k] = g[k] * j;
            }
        }
    }

    public static boolean isEmpty() {
        return corpses.isEmpty();
    }

    public static void render(float[] f, float[] g, boolean bl) {
        long l = System.nanoTime();
        corpses.removeIf(corpse1 -> (l - corpse1.t) / 1.0E9 > 2.1F);
        if (!corpses.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float h = (float) (l / 1.0E9 % 3600.0);

            for (CorpseFx.Corpse corpse : (Iterable<CorpseFx.Corpse>) corpses) {
                float i = (float) ((l - corpse.t) / 1.0E9);
                place(corpse);
                WorldFx.begin();
                emit(corpse, i, vec3);
                if (!WorldFx.isEmpty()) {
                    WorldFx.flushTextured(
                            "corpse",
                            bl,
                            corpse.slot.tex,
                            shader -> {
                                shader.setUniform1i("uTex", 0);
                                shader.setUniform3f("uColor1", f[0], f[1], f[2]);
                                shader.setUniform3f("uColor2", g[0], g[1], g[2]);
                                shader.setUniform1f("uTime", h);
                            });
                }
            }
        }
    }

    private static void emit(CorpseFx.Corpse corpse, float f, Vec3 vec3) {
        double[] d = corpse.u;
        double[] e = corpse.v;
        double[] g = norm(cross(d, e));
        double h = Math.max(0.0F, f - 0.32F);
        float i = (float) (1.0 - smooth(1.75, 2.1F, f));
        float j = corpse.style == 2 ? (float) smooth(0.75, 1.6, f) : (float) smooth(1.0, 1.95, f);
        if (corpse.style == 2) {
            byte bn = 3;
            byte b = 5;
            int bo = 0;

            for (int bp = 0; bp < b; bp++) {
                for (int br = 0; br < bn; br++) {
                    for (int bs = 0; bs < 2; bo++) {
                        double bt = (double) br / bn;
                        double bu = (double) (br + 1) / bn;
                        double bz = (double) bp / b;
                        double cc = (double) (bp + 1) / b;
                        double[][] cd =
                                (br + bp + bs & 1) == 0
                                        ? (bs == 0
                                                ? new double[][] {{bt, bz}, {bu, bz}, {bu, cc}}
                                                : new double[][] {{bt, bz}, {bu, cc}, {bt, cc}})
                                        : (bs == 0
                                                ? new double[][] {{bt, bz}, {bu, bz}, {bt, cc}}
                                                : new double[][] {{bu, bz}, {bu, cc}, {bt, cc}});
                        double cf = (cd[0][0] + cd[1][0] + cd[2][0]) / 3.0;
                        double cg = (cd[0][1] + cd[1][1] + cd[2][1]) / 3.0;
                        double ch = hash(bo * 1.7 + corpse.seed * 13.0F);
                        double cj = hash(bo * 3.1 + corpse.seed * 7.0F);
                        double cl = hash(bo * 5.3 + 2.0);
                        double bc = Math.max(0.0, f - 0.25);
                        double[] be = norm(add(mul(d, cf - 0.5), mul(e, cg - 0.5)));
                        double cm = 1.3 + 1.6 * ch;
                        double cn = (1.0 - Math.exp(-2.2 * bc)) / 2.2;
                        double[] co =
                                add(
                                        add(mul(be, cm * cn), mul(g, (cj - 0.5) * 1.6 * cn)),
                                        new double[] {0.0, -3.5 * bc * bc, 0.0});
                        double bi = (cl - 0.5) * 9.0 * bc;
                        double bk = 1.0 - 0.35 * smooth(0.6, 1.6, f);
                        poly(corpse, cd, co, bi, bk, g, vec3, i, j, null, 0.0, true);
                        bs++;
                    }
                }
            }

            if (f > 0.15 && f < 0.6) {
                float bq = (float) (1.0 - smooth(0.25, 0.6, f)) * (float) smooth(0.15, 0.25, f);
                streak(corpse, new double[] {0.15, 0.2}, new double[] {0.85, 0.8}, 0.05, bq, vec3);
                streak(corpse, new double[] {0.85, 0.2}, new double[] {0.15, 0.8}, 0.05, bq, vec3);
            }
        } else {
            double k = corpse.style == 0 ? 0.55 + (corpse.seed - 0.5) * 0.4 : 0.0;
            double[] l = new double[] {Math.cos(k), Math.sin(k)};
            double[] m = new double[] {-l[1], l[0]};
            double[] n = new double[] {0.5, corpse.style == 0 ? 0.5 : 0.52};
            double[][] o = new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};
            double p = smooth(0.0, 0.55, h);
            boolean bl = f >= 0.32F;

            for (int c = -1; c <= 1; c += 2) {
                double[][] q = clip(o, m, n, c);
                if (q.length >= 3) {
                    double[] s;
                    double t;
                    if (corpse.style == 0) {
                        s =
                                add(
                                        mul(d, m[0] * c * 0.16 * p + l[0] * c * 0.1 * p),
                                        mul(e, m[1] * c * 0.16 * p + l[1] * c * 0.1 * p));
                        t = c * 0.55 * p;
                    } else {
                        double v = c > 0 ? 0.45 * p : 0.0;
                        s = add(mul(d, v), mul(e, c > 0 ? 0.02 * p : -0.03 * p));
                        t = c > 0 ? -0.9 * p : 0.0;
                    }

                    double ce = c <= 0 && corpse.style != 0 ? 1.0 * h * h : 3.25 * h * h;
                    double[] r = add(s, new double[] {0.0, -ce, 0.0});
                    double x = Double.MAX_VALUE;

                    for (double[] z : q) {
                        double[] ba = world(corpse, z);
                        x = Math.min(x, ba[1]);
                    }

                    if (x + r[1] < corpse.ground) {
                        r[1] = corpse.ground - x;
                    }

                    poly(corpse, q, r, t, 1.0, g, vec3, i, j, bl ? m : null, dot2(m, n), false);
                }
            }

            if (bl && h < 0.7) {
                for (int bv = 0; bv < 22; bv++) {
                    double bx = hash(bv * 2.3 + corpse.seed * 17.0F);
                    double cb = hash(bv * 4.7 + corpse.seed * 5.0F);
                    double u = hash(bv * 7.9 + 1.0);
                    double w = h - u * 0.08;
                    if (!(w <= 0.0)) {
                        double y = (bx - 0.5) * 1.1;
                        double ci = cb < 0.5 ? -1.0 : 1.0;
                        double ck = 0.6 + 0.9 * cb;
                        double bb = m[0] * ci * ck + l[0] * (u - 0.5) * 0.8;
                        double bd = m[1] * ci * ck + l[1] * (u - 0.5) * 0.8;
                        double bf = n[0] + l[0] * y + bb * w;
                        double bg = n[1] + l[1] * y + bd * w - 1.6 * w * w;
                        double bh = bf - bb * 0.045;
                        double bj = bg - (bd - 3.2 * w) * 0.045;
                        float bm = (float) (1.0 - smooth(0.15, 0.7, h)) * i;
                        streak(
                                corpse,
                                new double[] {bh, bj},
                                new double[] {bf, bg},
                                0.012,
                                bm,
                                vec3);
                    }
                }
            }

            if (f > 0.19999999284744263 && f < 0.6199999928474427) {
                float bw =
                        (float)
                                (smooth(0.19999999284744263, 0.32F, f)
                                        * (1.0
                                                - smooth(
                                                        0.3699999928474426,
                                                        0.6199999928474427,
                                                        f)));
                double[] by = new double[] {n[0] - l[0] * 0.85, n[1] - l[1] * 0.85};
                double[] ca = new double[] {n[0] + l[0] * 0.85, n[1] + l[1] * 0.85};
                streak(corpse, by, ca, 0.045, bw, vec3);
            }
        }
    }

    private static void poly(
            CorpseFx.Corpse corpse,
            double[][] d,
            double[] e,
            double f,
            double g,
            double[] h,
            Vec3 vec3,
            float i,
            float j,
            double[] k,
            double l,
            boolean bl) {
        int m = d.length;
        double[][] n = new double[m][];
        double[] o = new double[] {0.0, 0.0, 0.0};

        for (int p = 0; p < m; p++) {
            n[p] = world(corpse, d[p]);
            o = add(o, n[p]);
        }

        o = mul(o, 1.0 / m);

        for (int r = 0; r < m; r++) {
            double[] q = mul(sub(n[r], o), g);
            n[r] = add(add(o, rotate(q, h, f)), e);
        }

        for (int s = 1; s < m - 1; s++) {
            v(n[0], d[0], vec3, i, j, k, l, bl);
            v(n[s], d[s], vec3, i, j, k, l, bl);
            v(n[s + 1], d[s + 1], vec3, i, j, k, l, bl);
        }
    }

    private static void v(
            double[] d, double[] e, Vec3 vec3, float f, float g, double[] h, double i, boolean bl) {
        float j = !bl && h != null ? (float) (dot2(h, e) - i) : 99.0F;
        WorldFx.vertex(
                (float) (d[0] - vec3.x),
                (float) (d[1] - vec3.y),
                (float) (d[2] - vec3.z),
                (float) e[0],
                (float) e[1],
                1.0F,
                1.0F,
                1.0F,
                f,
                g,
                j);
    }

    private static void streak(
            CorpseFx.Corpse corpse, double[] d, double[] e, double f, float g, Vec3 vec3) {
        double[] h = world(corpse, d);
        double[] i = world(corpse, e);
        double[] j = sub(i, h);
        double[] k = norm(cross(corpse.u, corpse.v));
        double[] l = mul(norm(cross(j, k)), f * Math.sqrt(dot(corpse.u, corpse.u)));
        double[] m = mul(k, -0.03);
        double[][] n =
                new double[][] {
                    add(sub(h, l), m), add(sub(i, l), m), add(add(i, l), m), add(add(h, l), m)
                };
        double[][] o = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
        int[] p = new int[] {0, 1, 2, 0, 2, 3};

        for (int q : p) {
            WorldFx.vertex(
                    (float) (n[q][0] - vec3.x),
                    (float) (n[q][1] - vec3.y),
                    (float) (n[q][2] - vec3.z),
                    (float) o[q][0],
                    (float) o[q][1],
                    1.0F,
                    1.0F,
                    1.0F,
                    g,
                    0.0F,
                    -100.0F);
        }
    }

    private static double[] world(CorpseFx.Corpse corpse, double[] d) {
        return add(add(corpse.o, mul(corpse.u, d[0])), mul(corpse.v, d[1]));
    }

    private static double[][] clip(double[][] d, double[] e, double[] f, int i) {
        ArrayList<double[]> arrayList = new ArrayList<>();
        double g = dot2(e, f);

        for (int j = 0; j < d.length; j++) {
            double[] h = d[j];
            double[] k = d[(j + 1) % d.length];
            double l = i * (dot2(e, h) - g);
            double m = i * (dot2(e, k) - g);
            if (l >= 0.0) {
                arrayList.add(h);
            }

            if (l >= 0.0 != m >= 0.0) {
                double n = l / (l - m);
                arrayList.add(new double[] {h[0] + (k[0] - h[0]) * n, h[1] + (k[1] - h[1]) * n});
            }
        }

        return arrayList.toArray(new double[0][]);
    }

    private static double[] rotate(double[] d, double[] e, double f) {
        double g = Math.cos(f);
        double h = Math.sin(f);
        double[] i = cross(e, d);
        double j = dot(e, d);
        return new double[] {
            d[0] * g + i[0] * h + e[0] * j * (1.0 - g),
            d[1] * g + i[1] * h + e[1] * j * (1.0 - g),
            d[2] * g + i[2] * h + e[2] * j * (1.0 - g)
        };
    }

    private static double smooth(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }

    private static double hash(double d) {
        double e = Math.sin(d * 127.1) * 43758.5453;
        return e - Math.floor(e);
    }

    private static double dot2(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1];
    }

    private static double dot(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1] + d[2] * e[2];
    }

    private static double[] add(double[] d, double[] e) {
        return new double[] {d[0] + e[0], d[1] + e[1], d[2] + e[2]};
    }

    private static double[] sub(double[] d, double[] e) {
        return new double[] {d[0] - e[0], d[1] - e[1], d[2] - e[2]};
    }

    private static double[] mul(double[] d, double e) {
        return new double[] {d[0] * e, d[1] * e, d[2] * e};
    }

    private static double[] cross(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    private static double[] norm(double[] d) {
        double e = Math.sqrt(dot(d, d));
        return e < 1.0E-9 ? new double[] {0.0, 0.0, 1.0} : mul(d, 1.0 / e);
    }

    private record Corpse(
            CorpseFx.Slot slot,
            double[] o,
            double[] u,
            double[] v,
            double ground,
            long t,
            int style,
            float seed,
            double[] anchor,
            double[] box) {}

    public static final class Slot {
        int tex;
        int fbo;
        int w;
        int h;
    }
}
