package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.WorldRenderEvent;
import dev.clarity.render.Shader;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.world.phys.Vec3;

public final class BodyFx {
    public static final int BASE = 32;
    public static final String[] STYLES =
            new String[] {
                "Overload", "Disintegrate", "Incinerate", "Glitch", "Freeze Shatter", "Implode", "Melt", "Soul Leave"
            };
    public static final float[] LIFE =
            new float[] {2.4F, 2.9F, 2.7F, 1.75F, 2.7F, 2.0F, 3.0F, 3.1F};
    static final int[] GRID = new int[] {42, 104, 80, 72, 20, 64, 72, 80};
    public static final int[][] NATURAL =
            new int[][] {
                {16757575, 16774358},
                {16742958, 7039851},
                {16747038, 16766044},
                {3801056, 16722902},
                {10479359, 15268863},
                {11562239, 2756188},
                {16730731, 3802644},
                {9435135, 14076159}
            };
    private static final Map<Integer, Long> dying = new ConcurrentHashMap<>();
    private static final BodyFx.Look DEFAULT_LOOK =
            new BodyFx.Look(
                    1.0F,
                    0.9F,
                    false,
                    true,
                    new float[] {1.0F, 0.7F, 0.3F},
                    new float[] {1.0F, 1.0F, 1.0F});
    private static final Map<Integer, BodyFx.Look> looks = new ConcurrentHashMap<>();
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> renderAll();
    private static final List<BodyFx.Body> bodies = new ArrayList<>();
    private static int counter = 0;
    private static final float[] R = new float[3];
    private static final float[] U = new float[3];
    private static final float[] F = new float[3];

    private BodyFx() {}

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

    public static boolean isBodyStyle(int i) {
        return i >= 32 && i < 32 + STYLES.length;
    }

    public static void markDying(int i) {
        dying.put(i, System.nanoTime());
    }

    public static boolean suppress(int i) {
        if (dying.isEmpty()) {
            return false;
        } else {
            Long long_ = (Long) dying.get(i);
            if (long_ == null) {
                return false;
            } else if (System.nanoTime() - long_ > 6000000000L) {
                dying.remove(i);
                return false;
            } else {
                return true;
            }
        }
    }

    public static void prepare(int i, BodyFx.Look look) {
        if (look != null) {
            looks.put(i, look);
        }
    }

    private static void listen(boolean bl) {
        if (bl) {
            WorldRenderEvent.register(LISTENER);
        } else {
            WorldRenderEvent.unregister(LISTENER);
        }
    }

    static void add(
            CorpseFx.Slot slot,
            double[] d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            int l,
            int m) {
        int n = l - 32;
        if (n >= 0 && n < STYLES.length) {
            BodyFx.Look look = (BodyFx.Look) looks.remove(m);
            synchronized (bodies) {
                bodies.add(
                        new BodyFx.Body(
                                slot,
                                d,
                                e,
                                f,
                                g,
                                h,
                                i,
                                j,
                                k,
                                System.nanoTime(),
                                n,
                                counter++ * 0.6180339F % 1.0F,
                                look != null ? look : DEFAULT_LOOK));

                while (bodies.size() > 6) {
                    bodies.remove(0);
                }
            }

            listen(true);
        }
    }

    static boolean uses(CorpseFx.Slot slot) {
        synchronized (bodies) {
            for (BodyFx.Body body : (Iterable<BodyFx.Body>) bodies) {
                if (body.slot == slot) {
                    return true;
                }
            }

            return false;
        }
    }

    static CorpseFx.Slot evictOldest() {
        synchronized (bodies) {
            return bodies.isEmpty() ? null : ((BodyFx.Body) bodies.remove(0)).slot;
        }
    }

    public static boolean isEmpty() {
        synchronized (bodies) {
            return bodies.isEmpty();
        }
    }

    public static void clear() {
        synchronized (bodies) {
            bodies.clear();
        }

        dying.clear();
        looks.clear();
        listen(false);
    }

    static void renderAll() {
        long l = System.nanoTime();
        ArrayList<BodyFx.Body> arrayList;
        synchronized (bodies) {
            bodies.removeIf(body2 -> (l - body2.t) / 1.0E9 > LIFE[body2.style]);
            if (bodies.isEmpty()) {
                listen(false);
                return;
            }

            arrayList = new ArrayList<>(bodies);
        }

        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        WorldFx.axes(R, U, F);
        float f = (float) (l / 1.0E9 % 3600.0);

        for (BodyFx.Body body : (Iterable<BodyFx.Body>) arrayList) {
            float g = (float) ((l - body.t) / 1.0E9);
            BodyFx.Look look = body.look;
            float h = look.scale();
            float i = look.opacity();
            boolean bl = look.throughWalls();
            float[] j = look.natural() ? rgb(NATURAL[body.style][0]) : look.c1();
            float[] k = look.natural() ? rgb(NATURAL[body.style][1]) : look.c2();
            double[] d = new double[3];
            double[] e = new double[3];
            double[] m = new double[3];

            for (int n = 0; n < 3; n++) {
                d[n] =
                        body.anchor[n]
                                + R[n] * (body.offR - body.W / 2.0)
                                + U[n] * (body.offU - body.H / 2.0)
                                - camComp(vec3, n);
                e[n] = R[n] * body.W;
                m[n] = U[n] * body.H;
            }

            float x = (float) (0.5 - body.offR / body.W);
            float o = (float) (0.5 - body.offU / body.H);
            float p =
                    (float)
                            Math.max(
                                    0.0,
                                    Math.min(
                                            1.0,
                                            o - body.bodyH * 0.5 / body.H / Math.max(0.25, U[1])));
            float q = (float) (body.groundY - vec3.y);
            BodyFx.Body body1 = body;
            float r = g;
            WorldFx.begin();
            emitBody(body, g, d, e, m, x, o, i);
            emitExtras(body, g, d, e, m, x, o, q, h, i);
            if (!WorldFx.isEmpty()) {
                WorldFx.flushTextured(
                        "bodyfx",
                        bl,
                        body.slot.tex,
                        shader -> {
                            shader.setUniform1i("uTex", 0);
                            common(shader, body1, r, f, j, k, d, e, m, x, o, p, q);
                        });
            }

            int s = GRID[body.style];
            int t = s;
            int u = (int) Math.max(4L, Math.round(s * (body.H / Math.max(0.001, body.W))));
            int v = t;
            int w = u;
            WorldFx.drawInstanced(
                    "bodyparts",
                    t * u,
                    bl,
                    body.slot.tex,
                    shader -> {
                        shader.setUniform1i("uTex", 0);
                        shader.setUniform2f("uGrid", v, w);
                        shader.setUniform1f("uScale", h);
                        shader.setUniform1f("uOpacity", i);
                        common(shader, body1, r, f, j, k, d, e, m, x, o, p, q);
                    });
        }
    }

    private static double camComp(Vec3 vec3, int i) {
        return i == 0 ? vec3.x : (i == 1 ? vec3.y : vec3.z);
    }

    private static void common(
            Shader shader,
            BodyFx.Body body,
            float f,
            float g,
            float[] h,
            float[] i,
            double[] d,
            double[] e,
            double[] j,
            float k,
            float l,
            float m,
            float n) {
        shader.setUniform1i("uStyle", body.style);
        shader.setUniform1f("uT", f);
        shader.setUniform1f("uLife", LIFE[body.style]);
        shader.setUniform1f("uSeed", body.seed);
        shader.setUniform1f("uTime", g);
        shader.setUniform3f("uColor1", h[0], h[1], h[2]);
        shader.setUniform3f("uColor2", i[0], i[1], i[2]);
        shader.setUniform3f("uO", (float) d[0], (float) d[1], (float) d[2]);
        shader.setUniform3f("uU", (float) e[0], (float) e[1], (float) e[2]);
        shader.setUniform3f("uV", (float) j[0], (float) j[1], (float) j[2]);
        shader.setUniform2f("uCenter", k, l);
        shader.setUniform1f("uFeetV", m);
        shader.setUniform1f("uGround", n);
        shader.setUniform2f("uBody", (float) body.bodyW, (float) body.bodyH);
        shader.setUniform2f("uQuad", (float) body.W, (float) body.H);
    }

    private static void emitBody(
            BodyFx.Body body,
            float f,
            double[] d,
            double[] e,
            double[] g,
            float h,
            float i,
            float j) {
        if (!(f >= bodyEnd(body.style))) {
            double[] k = shake(body.style, f, body.seed);
            double l = swell(body.style, f);
            double[][] m = new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};
            double[][] n = new double[4][];

            for (int o = 0; o < 4; o++) {
                double p = (m[o][0] - h) * l + h;
                double q = (m[o][1] - i) * l + i;
                n[o] =
                        new double[] {
                            d[0] + e[0] * p + g[0] * q + R[0] * k[0] + U[0] * k[1],
                            d[1] + e[1] * p + g[1] * q + R[1] * k[0] + U[1] * k[1],
                            d[2] + e[2] * p + g[2] * q + R[2] * k[0] + U[2] * k[1]
                        };
            }

            quad(n, m, j, 0);
        }
    }

    public static float bodyEnd(int i) {
        return switch (i) {
            case 0 -> 0.95F;
            default -> LIFE[i];
            case 3 -> 1.45F;
            case 4 -> 1.08F;
            case 5 -> 1.45F;
        };
    }

    public static double[] shake(int i, double d, double e) {
        double f;
        double g;
        switch (i) {
            case 0:
                double h = smooth(0.0, 0.95, d);
                f = 0.075 * h * h;
                g = 38.0 + 30.0 * h;
                break;
            case 1:
            case 2:
            default:
                return new double[] {0.0, 0.0};
            case 3:
                f =
                        d > 0.2 && d < 1.15
                                ? 0.03 * step(0.62, hash(Math.floor(d * 14.0) + e * 9.0))
                                : 0.0;
                g = 0.0;
                break;
            case 4:
                f = d < 0.85 ? 0.012 * smooth(0.0, 0.3, d) : 0.03 * smooth(0.85, 1.05, d);
                g = 55.0;
        }

        if (g == 0.0) {
            double l = Math.floor(d * 14.0);
            return new double[] {
                (hash(l * 1.3 + e) - 0.5) * 2.0 * f, (hash(l * 2.7 + e * 3.0) - 0.5) * f
            };
        } else {
            double k = Math.sin(d * g + e * 17.0) * 0.6 + Math.sin(d * g * 1.73 + 2.1) * 0.4;
            double j =
                    Math.sin(d * g * 1.21 + 4.7 + e * 5.0) * 0.6
                            + Math.sin(d * g * 2.13 + 1.3) * 0.4;
            return new double[] {k * f, j * f * 0.7};
        }
    }

    public static double swell(int i, double d) {
        if (i == 0) {
            double e = smooth(0.0, 0.95, d);
            return 1.0 + 0.11 * e * e * e;
        } else {
            return i == 3 && d > 1.15 ? 1.0 : 1.0;
        }
    }

    private static void emitExtras(
            BodyFx.Body body,
            float f,
            double[] d,
            double[] e,
            double[] g,
            float h,
            float i,
            float j,
            float k,
            float l) {
        double[] m =
                new double[] {
                    d[0] + e[0] * h + g[0] * i,
                    d[1] + e[1] * h + g[1] * i,
                    d[2] + e[2] * h + g[2] * i
                };
        double n = Math.max(body.bodyH, body.bodyW * 2.0);
        switch (body.style) {
            case 0:
                if (f > 0.9 && f < 1.5) {
                    billboard(m, n * 1.6 * k, l, 1);
                }

                if (f > 0.92 && f < 1.9) {
                    ground(m[0], j, m[2], n * 2.4 * k, l, 2);
                }
                break;
            case 1:
                if (f > 0.4) {
                    ground(m[0], j, m[2], Math.max(1.0, body.bodyW * 2.8) * k, l, 8);
                }
                break;
            case 2:
                if (f > 0.2) {
                    ground(m[0], j, m[2], Math.max(1.0, body.bodyW * 2.8) * k, l, 7);
                }
            case 3:
            default:
                break;
            case 4:
                if (f > 1.0 && f < 1.35) {
                    billboard(m, n * 1.1 * k, l, 1);
                }

                if (f > 0.0) {
                    ground(m[0], j, m[2], n * 1.1 * k, l, 5);
                }
                break;
            case 5:
                if (f < 1.5) {
                    billboard(m, n * 0.9 * k, l, 3);
                }

                if (f > 1.38 && f < 1.95) {
                    billboard(m, n * 1.4 * k, l, 1);
                }

                if (f > 1.42) {
                    ground(m[0], j, m[2], n * 2.0 * k, l, 2);
                }
                break;
            case 6:
                if (f > 0.35) {
                    ground(m[0], j, m[2], Math.max(0.9, body.bodyW * 2.6) * k, l, 6);
                }
                break;
            case 7:
                if (f > 0.25) {
                    double o = 1.7 * smooth(0.25, 3.1, f) * Math.max(0.6, body.bodyH / 1.8) * k;
                    double p = Math.sin(f * 2.4 + body.seed * 6.0F) * 0.08;
                    double[][] q = new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};
                    double[][] r = new double[4][];
                    double s = 1.0 + 0.08 * smooth(0.25, 3.0, f);

                    for (int t = 0; t < 4; t++) {
                        double u = (q[t][0] - h) * s + h;
                        double v = (q[t][1] - i) * s + i;
                        r[t] =
                                new double[] {
                                    d[0] + e[0] * u + g[0] * v + R[0] * p,
                                    d[1] + e[1] * u + g[1] * v + o,
                                    d[2] + e[2] * u + g[2] * v + R[2] * p
                                };
                    }

                    quad(r, q, l, 4);
                }
        }
    }

    private static void billboard(double[] d, double e, float f, int i) {
        double g = e * 0.5;
        double[][] h = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
        double[][] j = new double[4][];

        for (int k = 0; k < 4; k++) {
            j[k] =
                    new double[] {
                        d[0] + (R[0] * h[k][0] + U[0] * h[k][1]) * g,
                        d[1] + (R[1] * h[k][0] + U[1] * h[k][1]) * g,
                        d[2] + (R[2] * h[k][0] + U[2] * h[k][1]) * g
                    };
        }

        quad(j, h, f, i);
    }

    private static void ground(double d, double e, double f, double g, float h, int i) {
        double j = g * 0.5;
        double[][] k = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
        double[][] l = new double[4][];

        for (int m = 0; m < 4; m++) {
            l[m] = new double[] {d + k[m][0] * j, e + 0.03, f + k[m][1] * j};
        }

        quad(l, k, h, i);
    }

    private static void quad(double[][] d, double[][] e, float f, int i) {
        int[] j = new int[] {0, 1, 2, 0, 2, 3};

        for (int k : j) {
            WorldFx.vertex(
                    (float) d[k][0],
                    (float) d[k][1],
                    (float) d[k][2],
                    (float) e[k][0],
                    (float) e[k][1],
                    1.0F,
                    1.0F,
                    1.0F,
                    f,
                    i,
                    0.0F);
        }
    }

    static double smooth(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }

    private static double step(double d, double e) {
        return e < d ? 0.0 : 1.0;
    }

    private static double hash(double d) {
        double e = Math.sin(d * 127.1) * 43758.5453;
        return e - Math.floor(e);
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private record Body(
            CorpseFx.Slot slot,
            double[] anchor,
            double offR,
            double offU,
            double W,
            double H,
            double groundY,
            double bodyW,
            double bodyH,
            long t,
            int style,
            float seed,
            BodyFx.Look look) {}

    public record Look(
            float scale,
            float opacity,
            boolean throughWalls,
            boolean natural,
            float[] c1,
            float[] c2) {}
}
