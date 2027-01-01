package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.sky.SkyLink;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class SkyFx {
    public static final String[] JUMPS = new String[] {"Liquid", "Light Wave", "Updraft"};
    public static final String[] HITS = new String[] {"Glass Shock", "Light Cut"};
    public static final int STRANDS = 0;
    public static final int MIRROR = 1;
    public static final int ECHO = 2;
    public static final String RISE = "skyrise";
    public static final String SPRAY = "skythread";
    public static final String CUT = "skycut";
    public static final String STRAND = "skystrand";
    public static final String TRAIL = "skytrail";
    private static final float[] JUMP_LIFE = new float[] {2.4F, 1.3F, 1.5F};
    private static final float[] HIT_LIFE = new float[] {0.7F, 0.75F};
    private static final Vector4f v4 = new Vector4f();
    private static final Matrix4f proj = new Matrix4f();
    private static long handAt = Long.MIN_VALUE;
    private static float handLight;
    private static final List<SkyFx.Ev> events = new ArrayList<>();
    private static int counter;
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> render();
    private static boolean listening;
    private static final int MAX = 200;
    private static final int POINTS = 48;
    private static final double GHOST_GAP = 0.24;
    private static final double GHOST_LIFE = 1.3;
    private static final Map<Integer, SkyFx.Path> paths = new HashMap<>();
    private static final float[][] ST =
            new float[][] {
                {0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}
            };

    private SkyFx() {}

    public static int jumpStyle(String string) {
        return VolFx.index(JUMPS, string);
    }

    public static int hitStyle(String string) {
        return VolFx.index(HITS, string);
    }

    static float[] onScreen(Matrix4f matrix4f, float f, float g, float h) {
        if (!SkyShaderRenderer.projection(proj)) {
            return null;
        }

        v4.set(f, g, h, 1.0F).mul(matrix4f);
        return v4.w <= 0.3F
                ? null
                : new float[] {
                    v4.x / v4.w * 0.5F + 0.5F,
                    v4.y / v4.w * 0.5F + 0.5F,
                    Math.abs(proj.m11()) * 0.5F / Math.max(v4.w, 1.6F)
                };
    }

    public static boolean sceneLive() {
        return !events.isEmpty() || handLit() || Body3dFx.skyKillsLive();
    }

    public static void collect(SkyFx.Scene scene, Vec3 vec3, Matrix4f matrix4f) {
        scene.clear();
        Body3dFx.waves(scene, vec3, matrix4f);
        long l = System.nanoTime();

        for (int i = events.size() - 1; i >= 0; i--) {
            SkyFx.Ev ev = (SkyFx.Ev) events.get(i);
            float f = (float) ((l - ev.t) / 1.0E9);
            float g = ev.size;
            float h = ev.opacity;
            if (!(f >= ev.life())) {
                double[] d = ev.pos();
                float j = (float) (d[0] - vec3.x);
                float k = (float) (d[1] - vec3.y);
                float m = (float) (d[2] - vec3.z);
                if (ev.jump) {
                    switch (ev.style) {
                        case 0:
                            scene.pool(j, k, m, f, 1.55F * g, 2.4F, ev.seed, h);
                            scene.wave(
                                    j,
                                    k + 0.1F,
                                    m,
                                    f * 3.4F * g,
                                    0.3F * exp(-f * 2.2F) * smooth(0.0F, 0.1F, f) * h,
                                    0.5F * exp(-f * 5.0F) * h,
                                    1.0F * g,
                                    0.7F);
                            break;
                        case 1:
                            scene.wave(
                                    j,
                                    k + 0.05F,
                                    m,
                                    6.2F * g * (1.0F - exp(-f * 2.6F)),
                                    3.6F
                                            * smooth(0.0F, 0.06F, f)
                                            * (1.0F - smooth(0.25F, 1.25F, f))
                                            * h,
                                    3.2F * exp(-f * 6.0F) * h,
                                    1.3F * g,
                                    0.75F);
                            break;
                        default:
                            scene.wave(
                                    j,
                                    k + 0.1F,
                                    m,
                                    f * 2.0F * g,
                                    0.5F * exp(-f * 3.0F) * h,
                                    1.3F * exp(-f * 2.4F) * h,
                                    1.6F * g,
                                    0.8F);
                    }
                } else {
                    float[] n = onScreen(matrix4f, j, k, m);
                    switch (ev.style) {
                        case 0:
                            scene.wave(
                                    j,
                                    k,
                                    m,
                                    f * 7.0F * g,
                                    1.1F * exp(-f * 3.5F) * h,
                                    3.0F * exp(-f * 8.0F) * h,
                                    1.9F * g,
                                    1.1F);
                            if (n != null) {
                                scene.shock(
                                        n[0],
                                        n[1],
                                        (0.16F + 2.1F * (1.0F - exp(-f * 5.5F))) * n[2] * g,
                                        0.085F * exp(-f * 4.6F) * smooth(0.0F, 0.09F, f) * h);
                                scene.shock(
                                        n[0],
                                        n[1],
                                        (0.05F + 1.25F * (1.0F - exp(-f * 4.5F))) * n[2] * g,
                                        0.05F * exp(-f * 5.0F) * smooth(0.05F, 0.14F, f) * h);
                            }
                            break;
                        default:
                            scene.wave(
                                    j,
                                    k,
                                    m,
                                    f * 5.0F * g,
                                    0.6F * exp(-f * 5.0F) * h,
                                    3.4F * exp(-f * 8.0F) * h,
                                    1.8F * g,
                                    0.9F);
                            if (n != null) {
                                scene.shock(
                                        n[0],
                                        n[1],
                                        (0.06F + (1.0F - exp(-f * 8.0F))) * n[2] * g,
                                        0.022F * exp(-f * 9.0F) * h);
                            }
                    }
                }
            }
        }

        if (handLit()) {
            float[] o = new float[3];
            float[] p = new float[3];
            float[] q = new float[3];
            SkyShaderRenderer.cameraAxes(o, p, q);
            scene.wave(
                    o[0] * 0.34F - p[0] * 0.3F + q[0] * 0.75F,
                    o[1] * 0.34F - p[1] * 0.3F + q[1] * 0.75F,
                    o[2] * 0.34F - p[2] * 0.3F + q[2] * 0.75F,
                    0.0F,
                    0.0F,
                    handLight,
                    3.6F,
                    1.0F);
        }
    }

    public static void handLight(float f) {
        handLight = f;
        handAt = System.nanoTime();
    }

    private static boolean handLit() {
        return handAt != Long.MIN_VALUE
                && handLight > 0.01F
                && System.nanoTime() - handAt < 200000000L;
    }

    private static void add(SkyFx.Ev ev) {
        ev.t = System.nanoTime();
        ev.seed = (counter++ * 0.6180339F + 0.31F) % 1.0F;
        events.add(ev);

        while (events.size() > 8) {
            events.remove(0);
        }

        if (!listening) {
            listening = true;
            WorldRenderEvent.register(LISTENER);
        }
    }

    public static void jump(int i, Entity entity, float f) {
        SkyFx.Ev ev = new SkyFx.Ev();
        ev.jump = true;
        ev.style = i;
        ev.size = f;
        ev.opacity = 1.0F;
        ev.dy = 1.0F;
        ev.x = entity.getX();
        ev.z = entity.getZ();
        ev.y = floor(entity);
        add(ev);
    }

    public static void hit(int i, Entity entity, Vec3 vec3, float f, float g, float h, float j) {
        SkyFx.Ev ev = new SkyFx.Ev();
        ev.style = i;
        ev.size = h;
        ev.opacity = j;
        ev.on = new WeakReference<>(entity);
        ev.lx = entity.getX();
        ev.ly = entity.getY();
        ev.lz = entity.getZ();
        ev.x = vec3.x - entity.getX();
        ev.y = vec3.y - entity.getY();
        ev.z = vec3.z - entity.getZ();
        ev.dx = f;
        ev.dz = g;
        ev.tilt =
                (counter & 1) == 0
                        ? -(0.45F + 0.35F * (float) Math.random()) + (float) Math.PI
                        : 0.45F + 0.35F * (float) Math.random();
        add(ev);
    }

    static double floor(Entity entity) {
        try {
            Vec3 vec3 = entity.position().add(0.0, 0.1, 0.0);
            return entity.level()
                    .clip(
                            new ClipContext(
                                    vec3,
                                    vec3.add(0.0, -8.0, 0.0),
                                    Block.COLLIDER,
                                    Fluid.NONE,
                                    entity))
                    .getLocation()
                    .y;
        } catch (Throwable throwable) {
            return entity.getY();
        }
    }

    public static void clearJumps() {
        events.removeIf(ev -> ev.jump);
    }

    public static void clearHits() {
        events.removeIf(ev -> !ev.jump);
    }

    private static void render() {
        long l = System.nanoTime();
        events.removeIf(ev1 -> (l - ev1.t) / 1.0E9 > ev1.life());
        if (events.isEmpty()) {
            listening = false;
            WorldRenderEvent.unregister(LISTENER);
        } else {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();

            for (SkyFx.Ev ev : new ArrayList<>(events)) {
                float f = (float) ((l - ev.t) / 1.0E9);
                double[] d = ev.pos();
                float g = (float) (d[0] - vec3.x);
                float h = (float) (d[1] - vec3.y);
                float i = (float) (d[2] - vec3.z);
                Consumer<Shader> consumer =
                        shader -> {
                            shader.setUniform3f("uOrigin", g, h, i);
                            shader.setUniform3f("uDir", ev.dx, ev.dy, ev.dz);
                            shader.setUniform1f("uT", f);
                            shader.setUniform1f("uSeed", ev.seed);
                            shader.setUniform1f("uSize", ev.size);
                            shader.setUniform1f("uTilt", ev.tilt);
                        };
                if (ev.jump && ev.style == 2) {
                    draw("skyrise", 884, ev.opacity, consumer);
                }

                if (!ev.jump && ev.style == 1) {
                    draw("skythread", 150, ev.opacity, consumer);
                    draw("skycut", 1, ev.opacity, consumer);
                }
            }
        }
    }

    private static float focal() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return renderTarget != null && SkyShaderRenderer.projection(proj)
                ? Math.max(1.0F, Math.abs(proj.m11()) * renderTarget.height * 0.5F)
                : 540.0F;
    }

    private static Consumer<Shader> common(SkyLink.Env env, float f, Consumer<Shader> consumer) {
        float[][] g = SkyLink.tint();
        float h = focal();
        return shader -> {
            env.set(shader);
            shader.setUniform3f("uColor1", g[0][0], g[0][1], g[0][2]);
            shader.setUniform3f("uColor2", g[1][0], g[1][1], g[1][2]);
            shader.setUniform1f("uOpacity", f);
            shader.setUniform1f("uTime", SkyLink.time());
            shader.setUniform1f("uFocal", h);
            consumer.accept(shader);
        };
    }

    private static void draw(String string, int i, float f, Consumer<Shader> consumer) {
        try (SkyLink.Env env = SkyLink.env(5)) {
            WorldFx.drawInstanced(string, i, false, 0, common(env, f, consumer));
        }
    }

    public static void clearTrails() {
        paths.clear();
    }

    public static void track(
            Entity entity, double d, double e, double f, double g, double h, boolean bl) {
        SkyFx.Path path = paths.computeIfAbsent(entity.getId(), integer -> new SkyFx.Path());
        double i = e - path.cx;
        double j = f - path.cy;
        double k = g - path.cz;
        double l = Math.sqrt(i * i + j * j + k * k);
        boolean bl1 = path.count == 0;
        if (!bl1 && (l > 10.0 || d - path.seen > 1.0)) {
            path.clear();
            bl1 = true;
        }

        double m = d - path.seen;
        double n = !bl1 && !(m <= 1.0E-6) ? l / m : 0.0;
        path.seen = d;
        path.cx = e;
        path.cy = f;
        path.cz = g;
        if (!bl1) {
            path.odo = (path.odo + l) % 4096.0;
        }

        if (entity.onGround()) {
            path.ground = f;
        }

        if (bl1 || d - path.t[path.head] >= Math.max(0.016666666666666666, h * 1.5 / 192.0)) {
            path.head = (path.head + 1) % 200;
            path.count = Math.min(200, path.count + 1);
            path.x[path.head] = e;
            path.y[path.head] = f;
            path.z[path.head] = g;
            path.t[path.head] = d;
            path.o[path.head] = path.odo;
            path.g[path.head] = Double.isNaN(path.ground) ? f - 1.0 : path.ground;
        }

        while (path.count > 2 && d - path.t[path.at(path.count - 1)] > h * 1.5) {
            path.count--;
        }

        path.ghosts.removeIf(ghost -> d - ghost.t() > 1.3);
        if (bl
                && n > 1.5
                && (path.ghosts.isEmpty() || d - ((SkyFx.Ghost) path.ghosts.get(0)).t() > 0.24)) {
            float[] o = new float[90];
            if (PoseCapture.body(entity, o)) {
                path.ghosts.add(0, new SkyFx.Ghost(d, o));
            }
        }
    }

    public static void drawTrails(int i, double d, double e, float f, float g) {
        paths.values().removeIf(path2 -> d - path2.seen > Math.max(e * 1.5, 1.3) + 0.5);
        if (!paths.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int j = 0;
            if (i == 2) {
                boolean bl = false;

                for (SkyFx.Path path : paths.values()) {
                    bl |= !path.ghosts.isEmpty();
                }

                if (!bl || (j = SkyLink.grabFrame()) == 0) {
                    return;
                }
            }

            for (SkyFx.Path path1 : paths.values()) {
                switch (i) {
                    case 0:
                        strands(path1, d, e, f * 2.0F, g, vec3);
                        continue;
                    case 1:
                        if (path1.count >= 3) {
                            WorldFx.begin();
                            mirror(path1, d, e * 1.5, f * 2.4F, vec3);
                            mesh(0, 0, path1.seed, g, vec3);
                        }
                        continue;
                    default:
                        WorldFx.begin();
                }

                for (SkyFx.Ghost ghost : path1.ghosts) {
                    ghost(ghost, (float) ((d - ghost.t()) / 1.3), vec3);
                }

                mesh(1, j, path1.seed, 1.0F, vec3);
            }
        }
    }

    private static void strands(SkyFx.Path path, double d, double e, float f, float g, Vec3 vec3) {
        if (path.count >= 4) {
            double h = Math.min(e, d - path.t[path.at(path.count - 1)]);
            if (!(h < 0.05)) {
                float[] i = new float[192];
                int j = 0;
                int k = 0;

                while (j < 48) {
                    double l = d - j / 47.0 * h;
                    double m = path.cx;
                    double n = path.cy;
                    double o = path.cz;
                    double p = d;

                    while (k < path.count - 1 && path.t[path.at(k)] > l) {
                        k++;
                    }

                    int q = path.at(k);
                    if (k > 0) {
                        int r = path.at(k - 1);
                        m = path.x[r];
                        n = path.y[r];
                        o = path.z[r];
                        p = path.t[r];
                    }

                    double s =
                            p - path.t[q] < 1.0E-6
                                    ? 0.0
                                    : Nums.clamp((p - l) / (p - path.t[q]), 0.0, 1.0);
                    i[j * 4] = (float) (m + (path.x[q] - m) * s - vec3.x);
                    i[j * 4 + 1] = (float) (n + (path.y[q] - n) * s - vec3.y);
                    i[j * 4 + 2] = (float) (o + (path.z[q] - o) * s - vec3.z);
                    i[j * 4 + 3] = (float) ((d - l) / e);
                    j++;
                }

                draw(
                        "skystrand",
                        1760,
                        g,
                        shader -> {
                            shader.setUniform1i("uN", 48);
                            shader.setUniform4fv("uPath", i);
                            shader.setUniform1f("uSeed", path.seed);
                            shader.setUniform1f("uWidth", f);
                            shader.setUniform1f("uHeight", 1.8F);
                        });
            }
        }
    }

    private static void mesh(int i, int j, float f, float g, Vec3 vec3) {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (!WorldFx.isEmpty() && renderTarget != null) {
            try (SkyLink.Env env = SkyLink.env(5)) {
                Consumer<Shader> consumer =
                        common(
                                env,
                                g,
                                shader -> {
                                    shader.setUniform1i("uStyle", i);
                                    shader.setUniform1i("uScene", 0);
                                    shader.setUniform1f("uSeed", f);
                                    shader.setUniform2f(
                                            "uTexel",
                                            1.0F / renderTarget.width,
                                            1.0F / renderTarget.height);
                                    shader.setUniform3f(
                                            "uCamMod", mod(vec3.x), mod(vec3.y), mod(vec3.z));
                                });
                if (j != 0) {
                    WorldFx.flushTextured("skytrail", false, true, j, false, consumer);
                } else {
                    WorldFx.flush("skytrail", false, consumer);
                }
            }
        }
    }

    private static void mirror(SkyFx.Path path, double d, double e, float f, Vec3 vec3) {
        float[] g = null;
        float[] h = new float[9];

        for (int i = 0; i <= path.count; i++) {
            int j = i == 0 ? path.at(0) : path.at(i - 1);
            int k = i <= 1 ? j : path.at(i - 2);
            int l = path.at(Math.min(i, path.count - 1));
            double m = i == 0 ? path.cx : path.x[j];
            double n = i == 0 ? path.cz : path.z[j];
            double o = i == 0 ? path.cy : path.y[j];
            double p = i == 0 && !Double.isNaN(path.ground) ? path.ground : path.g[j];
            double q = (i <= 1 ? path.cx : path.x[k]) - path.x[l];
            double r = (i <= 1 ? path.cz : path.z[k]) - path.z[l];
            double s = Math.sqrt(q * q + r * r);
            float t = g == null ? 1.0F : g[3];
            float u = g == null ? 0.0F : g[4];
            if (s > 1.0E-4) {
                t = (float) (r / s);
                u = (float) (-q / s);
            }

            h[0] = (float) (m - vec3.x);
            h[1] = (float) (p + 0.03 - vec3.y);
            h[2] = (float) (n - vec3.z);
            h[3] = t;
            h[4] = u;
            h[5] = (float) ((i == 0 ? path.odo : path.o[j]) % 64.0);
            h[6] = (float) ((d - (i == 0 ? d : path.t[j])) / e);
            h[7] = Math.abs(o - p) < 0.2 ? 1.0F : 0.0F;
            h[8] = (float) p;
            if (g != null
                    && Math.abs(g[8] - h[8]) < 0.3F
                    && Math.abs(g[5] - h[5]) < 32.0F
                    && g[7] + h[7] > 0.0F) {
                edge(g, -1, f);
                edge(g, 1, f);
                edge(h, 1, f);
                edge(g, -1, f);
                edge(h, 1, f);
                edge(h, -1, f);
            }

            g = (float[]) h.clone();
        }
    }

    private static void edge(float[] f, int i, float g) {
        WorldFx.vertex(
                f[0] + f[3] * g * i,
                f[1],
                f[2] + f[4] * g * i,
                f[5],
                i,
                f[3] * 0.5F + 0.5F,
                0.5F,
                f[4] * 0.5F + 0.5F,
                1.0F,
                Math.max(0.0F, f[6]),
                f[7]);
    }

    private static void ghost(SkyFx.Ghost ghost, float f, Vec3 vec3) {
        if (!(f >= 1.0F)) {
            float[] g = ghost.boxes();
            float[] h = new float[3];
            float[] i = new float[2];
            double d = g[15] - vec3.x;
            double e = g[17] - vec3.z;
            if (!(d * d + e * e < 0.8)) {
                for (int j = 0; j < 6; j++) {
                    int k = j * 15;

                    for (int l = 0; l < 6; l++) {
                        int m = l < 2 ? 9 : (l < 4 ? 3 : 6);
                        float n = (l & 1) == 0 ? -1.0F : 1.0F;
                        float o = g[k + m] * n;
                        float p = g[k + m + 1] * n;
                        float q = g[k + m + 2] * n;
                        float r =
                                2.0F
                                        * (l < 2
                                                ? g[k + 12]
                                                : (l < 4
                                                        ? g[k + 14]
                                                        : Math.min(g[k + 12], g[k + 14])));

                        for (float[] s : ST) {
                            Body3dFx.facePoint(l, s[0], s[1], 0, 0, 1, 1, 1, h, i);
                            float t = g[k + 12] * h[0];
                            float u = g[k + 13] * h[1];
                            float v = g[k + 14] * h[2];
                            WorldFx.vertex(
                                    (float) (g[k] - vec3.x)
                                            + g[k + 3] * t
                                            + g[k + 6] * u
                                            + g[k + 9] * v,
                                    (float) (g[k + 1] - vec3.y)
                                            + g[k + 4] * t
                                            + g[k + 7] * u
                                            + g[k + 10] * v,
                                    (float) (g[k + 2] - vec3.z)
                                            + g[k + 5] * t
                                            + g[k + 8] * u
                                            + g[k + 11] * v,
                                    s[0],
                                    s[1],
                                    o * 0.5F + 0.5F,
                                    p * 0.5F + 0.5F,
                                    q * 0.5F + 0.5F,
                                    1.0F,
                                    f,
                                    r);
                        }
                    }
                }
            }
        }
    }

    private static float mod(double d) {
        double e = d % 64.0;
        return (float) (e < 0.0 ? e + 64.0 : e);
    }

    static float exp(float f) {
        return (float) Math.exp(f);
    }

    static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static final class Ev {
        boolean jump;
        int style;
        long t;
        double x;
        double y;
        double z;
        WeakReference on;
        float seed;
        float size;
        float opacity;
        float dx;
        float dy;
        float dz;
        float tilt;
        double lx;
        double ly;
        double lz;

        float life() {
            return (this.jump ? SkyFx.JUMP_LIFE : SkyFx.HIT_LIFE)[this.style];
        }

        double[] pos() {
            Entity entity = this.on == null ? null : (Entity) this.on.get();
            if (this.on != null && entity != null && !entity.isRemoved()) {
                float f =
                        Minecraft.getInstance()
                                .getDeltaTracker()
                                .getGameTimeDeltaPartialTick(false);
                this.lx = Mth.lerp(f, entity.xOld, entity.getX());
                this.ly = Mth.lerp(f, entity.yOld, entity.getY());
                this.lz = Mth.lerp(f, entity.zOld, entity.getZ());
            }

            return this.on == null
                    ? new double[] {this.x, this.y, this.z}
                    : new double[] {this.lx + this.x, this.ly + this.y, this.lz + this.z};
        }
    }

    private record Ghost(double t, float[] boxes) {}

    private static final class Path {
        final double[] x = new double[200];
        final double[] y = new double[200];
        final double[] z = new double[200];
        final double[] g = new double[200];
        final double[] t = new double[200];
        final double[] o = new double[200];
        int head = -1;
        int count;
        double odo;
        double seen;
        double ground = Double.NaN;
        double cx;
        double cy;
        double cz;
        final List<SkyFx.Ghost> ghosts = new ArrayList<>();
        final float seed = (float) Math.random();

        int at(int i) {
            return ((this.head - i) % 200 + 200) % 200;
        }

        void clear() {
            this.count = 0;
            this.head = -1;
            this.ghosts.clear();
        }
    }

    public static final class Scene {
        public final float[] wave = new float[16];
        public final float[] waveK = new float[16];
        public final float[] shock = new float[16];
        public final float[] pool = new float[24];
        public final float[] poolK = new float[24];
        public final float[] lens = new float[4];
        public int waves;
        public int shocks;
        public int pools;

        void clear() {
            this.waves = this.shocks = this.pools = 0;
            this.lens[0] = this.lens[1] = this.lens[3] = 0.0F;
            this.lens[2] = 1.0F;
        }

        void wave(float f, float g, float h, float i, float j, float k, float l, float m) {
            if (this.waves < 4 && !(j + k < 0.004F)) {
                int n = this.waves++ * 4;
                this.wave[n] = f;
                this.wave[n + 1] = g;
                this.wave[n + 2] = h;
                this.wave[n + 3] = i;
                this.waveK[n] = j;
                this.waveK[n + 1] = k;
                this.waveK[n + 2] = l;
                this.waveK[n + 3] = m;
            }
        }

        void shock(float f, float g, float h, float i) {
            if (this.shocks < 4 && !(i < 5.0E-4F)) {
                int j = this.shocks++ * 4;
                this.shock[j] = f;
                this.shock[j + 1] = g;
                this.shock[j + 2] = h;
                this.shock[j + 3] = i;
            }
        }

        void pool(float f, float g, float h, float i, float j, float k, float l, float m) {
            if (this.pools < 6 && !(i >= k)) {
                int n = this.pools++ * 4;
                this.pool[n] = f;
                this.pool[n + 1] = g;
                this.pool[n + 2] = h;
                this.pool[n + 3] = i;
                this.poolK[n] = j;
                this.poolK[n + 1] = k;
                this.poolK[n + 2] = l;
                this.poolK[n + 3] = m;
            }
        }
    }
}
