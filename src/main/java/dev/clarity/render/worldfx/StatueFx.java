package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StatueFx {
    public static final String[] STYLES = new String[] {"Trophy", "Petrify", "Puppet Cut"};
    private static final float[] LIFE = new float[] {3.0F, 2.8F, 2.95F};
    private static final double G = 9.8;
    private static final double[] FULL = new double[] {-1.0, 1.0, -1.0, 1.0, -1.0, 1.0};
    private static final int[][] GRID =
            new int[][] {{3, 2, 3}, {3, 4, 2}, {2, 4, 2}, {2, 4, 2}, {2, 5, 2}, {2, 5, 2}};
    private static final List<StatueFx.Kill> kills = new ArrayList<>();
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> renderAll();
    private static boolean listening;
    private static long seed = -7046029254386353131L;
    private static final int[][] FACE =
            new int[][] {{2, -1}, {2, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 1}};
    private static final int[] QUAD = new int[] {0, 1, 2, 0, 2, 3};
    private static final double[][] ST =
            new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};
    private static final Map<Character, String> GLYPH = new HashMap<>();

    private StatueFx() {}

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

    private static double rnd() {
        seed = seed ^ seed << 13;
        seed = seed ^ seed >>> 7;
        seed = seed ^ seed << 17;
        return (seed >>> 11 & 9007199254740991L) / 9.007199E15F;
    }

    private static void listen(boolean bl) {
        if (bl != listening) {
            listening = bl;
            if (bl) {
                WorldRenderEvent.register(LISTENER);
            } else {
                WorldRenderEvent.unregister(LISTENER);
            }
        }
    }

    public static void clear() {
        synchronized (kills) {
            for (StatueFx.Kill kill : (Iterable<StatueFx.Kill>) kills) {
                if (kill.atlas != null) {
                    kill.atlas.close();
                }
            }

            kills.clear();
        }

        listen(false);
    }

    public static boolean start(LivingEntity livingEntity, int i, KillCredit.Credit credit) {
        if (i >= 0 && i < STYLES.length) {
            if (!(livingEntity instanceof AbstractClientPlayer abstractClientPlayer)) {
                return false;
            } else {
                float[] f = new float[90];
                if (!PoseCapture.body(livingEntity, f)) {
                    return false;
                }

                int j = GoreFx.skinTexture(abstractClientPlayer);
                if (j <= 0) {
                    return false;
                }

                byte b = 15;
                StatueFx.Kill kill = new StatueFx.Kill();
                kill.style = i;
                kill.t0 = System.nanoTime();
                kill.slim = f[2 * b + 12] < f[4 * b + 12] * 0.87F;
                kill.px = f[4 * b + 13] / 6.0;
                kill.atlas = ArmourSnap.atlas(livingEntity.getId(), j);
                kill.texture = kill.atlas != null ? kill.atlas.texture : j;
                kill.ts = kill.atlas != null ? 128.0F : 64.0F;
                Vec3 vec3 = livingEntity.position();
                kill.feet = new double[] {vec3.x, vec3.y, vec3.z};
                kill.height = livingEntity.getBbHeight();
                kill.ground = groundBelow(livingEntity, vec3);

                try {
                    kill.light =
                            Math.max(
                                    0.15F,
                                    livingEntity
                                                    .level()
                                                    .getMaxLocalRawBrightness(
                                                            BlockPos.containing(
                                                                    vec3.x,
                                                                    vec3.y + kill.height * 0.6,
                                                                    vec3.z))
                                            / 15.0F);
                } catch (Throwable throwable1) {
                    kill.light = 1.0F;
                }

                double[] d = new double[] {f[b + 9], 0.0, f[b + 11]};
                double e = Math.hypot(d[0], d[2]);
                kill.fwd =
                        e < 1.0E-4
                                ? new double[] {0.0, 0.0, 1.0}
                                : new double[] {-d[0] / e, 0.0, -d[2] / e};
                kill.left = new double[] {kill.fwd[2], 0.0, -kill.fwd[0]};
                if (f[b + 3] * kill.left[0] + f[b + 5] * kill.left[2] < 0.0) {
                    kill.left[0] = -kill.left[0];
                    kill.left[2] = -kill.left[2];
                }

                int[][] k = PuppetRig.tex(kill.slim);
                kill.parts = new StatueFx.Part[6];

                for (int l = 0; l < 6; l++) {
                    int m = l * b;
                    StatueFx.Part part = new StatueFx.Part();
                    part.c = new double[] {f[m], f[m + 1], f[m + 2]};
                    part.X = new double[] {f[m + 3], f[m + 4], f[m + 5]};
                    part.Y = new double[] {f[m + 6], f[m + 7], f[m + 8]};
                    part.Z = new double[] {f[m + 9], f[m + 10], f[m + 11]};
                    part.h = new double[] {f[m + 12], f[m + 13], f[m + 14]};
                    int[] n = k[l];
                    part.layers.add(
                            new StatueFx.Layer(
                                    n[0], n[1], n[4], n[5], n[6], 0.0, false, false, true));
                    part.layers.add(
                            new StatueFx.Layer(
                                    n[2],
                                    n[3],
                                    n[4],
                                    n[5],
                                    n[6],
                                    (l == 0 ? 0.5 : 0.25) * kill.px,
                                    false,
                                    false,
                                    false));
                    kill.parts[l] = part;
                }

                if (kill.atlas != null) {
                    for (ArmourSnap.Piece piece : ArmourSnap.pieces()) {
                        if (kill.atlas.has[piece.slot()]) {
                            int[] o = ArmourSnap.SLOT_ORIGIN[piece.slot()];
                            kill.parts[piece.part()].layers.add(
                                    new StatueFx.Layer(
                                            o[0] + piece.u(),
                                            o[1] + piece.v(),
                                            piece.dx(),
                                            piece.dy(),
                                            piece.dz(),
                                            piece.inflate() * kill.px,
                                            piece.mirror(),
                                            kill.atlas.glint[piece.slot()],
                                            false));
                        }
                    }
                }

                Vec3 vec31 = ClarityRenderUtils.getCameraPos();
                double v = vec31.x - vec3.x;
                double w = vec31.z - vec3.z;
                double g = Math.hypot(v, w);
                kill.plinthFwd =
                        g < 0.001 ? (double[]) kill.fwd.clone() : new double[] {v / g, 0.0, w / g};

                try {
                    kill.name = NameProtect.maybeReplace(livingEntity.getName().getString());
                } catch (Throwable throwable) {
                }

                double[] h = kill.plinthFwd;
                if (credit != null) {
                    double p = Math.hypot(credit.dx(), credit.dz());
                    if (p > 0.001) {
                        h = new double[] {-credit.dx() / p, 0.0, -credit.dz() / p};
                    }

                    kill.push = new double[] {credit.dx(), credit.dy(), credit.dz(), credit.push()};
                }

                kill.hit =
                        new double[] {
                            vec3.x + h[0] * 0.16, vec3.y + kill.height * 0.64, vec3.z + h[2] * 0.16
                        };
                kill.restLo = Double.MAX_VALUE;
                kill.restHi = -Double.MAX_VALUE;

                for (StatueFx.Part part1 : kill.parts) {
                    for (StatueFx.Layer layer : part1.layers) {
                        for (int q = 0; q < 8; q++) {
                            double r = (q & 1) != 0 ? 1.0 : -1.0;
                            double s = (q & 2) != 0 ? 1.0 : -1.0;
                            double t = (q & 4) != 0 ? 1.0 : -1.0;
                            double u =
                                    part1.c[1]
                                            + part1.X[1] * (part1.h[0] + layer.grow) * r
                                            + part1.Y[1] * (part1.h[1] + layer.grow) * s
                                            + part1.Z[1] * (part1.h[2] + layer.grow) * t;
                            kill.restLo = Math.min(kill.restLo, u);
                            kill.restHi = Math.max(kill.restHi, u);
                        }
                    }
                }

                if (i == 1) {
                    buildChunks(kill);
                }

                if (i == 2) {
                    kill.puppet = new StatueFx.Puppet(kill);
                }

                synchronized (kills) {
                    kills.add(kill);

                    while (kills.size() > 4) {
                        StatueFx.Kill kill1 = (StatueFx.Kill) kills.remove(0);
                        if (kill1.atlas != null) {
                            kill1.atlas.close();
                        }
                    }
                }

                ShaderEspRenderer.hide(livingEntity.getId());
                BodyFx.markDying(livingEntity.getId());
                listen(true);
                return true;
            }
        } else {
            return false;
        }
    }

    private static double groundBelow(LivingEntity livingEntity, Vec3 vec3) {
        try {
            Level level = livingEntity.level();
            MutableBlockPos mutableBlockPos = new MutableBlockPos();

            for (int i = 0; i <= 6; i++) {
                mutableBlockPos.set(
                        Math.floor(vec3.x), Math.floor(vec3.y + 0.01) - i, Math.floor(vec3.z));
                VoxelShape voxelShape =
                        level.getBlockState(mutableBlockPos)
                                .getCollisionShape(level, mutableBlockPos);
                if (!voxelShape.isEmpty()) {
                    double d = mutableBlockPos.getY() + voxelShape.max(Axis.Y);
                    if (d <= vec3.y + 0.01) {
                        return d;
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return vec3.y;
    }

    static void renderAll() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            clear();
        } else {
            long l = System.nanoTime();
            ArrayList<StatueFx.Kill> arrayList;
            synchronized (kills) {
                kills.removeIf(
                        kill1 -> {
                            boolean bl = (l - kill1.t0) / 1.0E9 > LIFE[kill1.style];
                            if (bl && kill1.atlas != null) {
                                kill1.atlas.close();
                            }

                            return bl;
                        });
                if (kills.isEmpty()) {
                    listen(false);
                    return;
                }

                arrayList = new ArrayList<>(kills);
            }

            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float[] f = CosmeticRender.sun();
            float g = CosmeticRender.day();
            float h = (float) (l / 1.0E9 % 3600.0);
            float[] i = new float[3];
            float[] j = new float[3];
            float[] k = new float[3];
            WorldFx.axes(i, j, k);

            for (StatueFx.Kill kill : (Iterable<StatueFx.Kill>) arrayList) {
                double d = (l - kill.t0) / 1.0E9;
                double e = kill.last < 0.0 ? 0.0 : Math.min(0.05, d - kill.last);
                kill.last = d;
                float[] m = new float[4];
                WorldFx.begin();
                switch (kill.style) {
                    case 0:
                        trophy(kill, d, e, vec3, m);
                        break;
                    case 1:
                        petrify(kill, d, e, vec3, m);
                        break;
                    default:
                        kill.puppet.render(d, e, vec3);
                }

                int n = kill.style;
                float o = (float) Math.max(0.0, 1.0 - d / 0.25);
                Consumer<Shader> consumer =
                        shader -> {
                            shader.setUniform1i("uTex", 0);
                            shader.setUniform1i("uMode", n);
                            shader.setUniform1f("uSeam", m[0]);
                            shader.setUniform1f("uGlow", m[1]);
                            shader.setUniform1f("uR", m[2]);
                            shader.setUniform1f("uCrack", m[3]);
                            shader.setUniform1f("uHurt", o);
                            shader.setUniform1f("uLight", kill.light);
                            shader.setUniform1f("uDay", g);
                            shader.setUniform1f("uTime", h);
                            shader.setUniform3f("uSun", f[0], f[1], f[2]);
                        };
                WorldFx.flushTextured("statue", false, true, kill.texture, true, consumer);
                WorldFx.begin();
                decals(kill, vec3);
                motes(kill, e, vec3, i, j);
                WorldFx.flushTextured("statue", false, false, kill.texture, true, consumer);
            }
        }
    }

    static double ss(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }

    static double easeOut(double d) {
        d = Math.max(0.0, Math.min(1.0, d));
        return 1.0 - Math.pow(1.0 - d, 3.0);
    }

    static double easeInOut(double d) {
        d = Math.max(0.0, Math.min(1.0, d));
        return d < 0.5 ? 4.0 * d * d * d : 1.0 - Math.pow(-2.0 * d + 2.0, 3.0) / 2.0;
    }

    static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    static double[] add(double[] d, double[] e) {
        return new double[] {d[0] + e[0], d[1] + e[1], d[2] + e[2]};
    }

    static double[] sub(double[] d, double[] e) {
        return new double[] {d[0] - e[0], d[1] - e[1], d[2] - e[2]};
    }

    static double[] scl(double[] d, double e) {
        return new double[] {d[0] * e, d[1] * e, d[2] * e};
    }

    static double dot(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1] + d[2] * e[2];
    }

    static double[] cross(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    static double len(double[] d) {
        return Math.sqrt(dot(d, d));
    }

    static double[] mv(double[] d, double[] e) {
        return new double[] {
            d[0] * e[0] + d[1] * e[1] + d[2] * e[2],
            d[3] * e[0] + d[4] * e[1] + d[5] * e[2],
            d[6] * e[0] + d[7] * e[1] + d[8] * e[2]
        };
    }

    static double[] mtv(double[] d, double[] e) {
        return new double[] {
            d[0] * e[0] + d[3] * e[1] + d[6] * e[2],
            d[1] * e[0] + d[4] * e[1] + d[7] * e[2],
            d[2] * e[0] + d[5] * e[1] + d[8] * e[2]
        };
    }

    static double[] mm(double[] d, double[] e) {
        double[] f = new double[9];

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                f[i * 3 + j] = d[i * 3] * e[j] + d[i * 3 + 1] * e[3 + j] + d[i * 3 + 2] * e[6 + j];
            }
        }

        return f;
    }

    static double[] rotX(double d) {
        double e = Math.cos(d);
        double f = Math.sin(d);
        return new double[] {1.0, 0.0, 0.0, 0.0, e, -f, 0.0, f, e};
    }

    static double[] rotZ(double d) {
        double e = Math.cos(d);
        double f = Math.sin(d);
        return new double[] {e, -f, 0.0, f, e, 0.0, 0.0, 0.0, 1.0};
    }

    static double[] axisAngle(double[] d, double e) {
        double f = Math.cos(e);
        double g = Math.sin(e);
        double h = 1.0 - f;
        double i = d[0];
        double j = d[1];
        double k = d[2];
        return new double[] {
            h * i * i + f,
            h * i * j - g * k,
            h * i * k + g * j,
            h * i * j + g * k,
            h * j * j + f,
            h * j * k - g * i,
            h * i * k - g * j,
            h * j * k + g * i,
            h * k * k + f
        };
    }

    static void orthonormalize(double[] d) {
        double[] e = new double[] {d[0], d[3], d[6]};
        double[] f = new double[] {d[1], d[4], d[7]};
        double g = len(e);
        e = scl(e, 1.0 / g);
        f = sub(f, scl(e, dot(e, f)));
        f = scl(f, 1.0 / len(f));
        double[] h = cross(e, f);
        d[0] = e[0];
        d[3] = e[1];
        d[6] = e[2];
        d[1] = f[0];
        d[4] = f[1];
        d[7] = f[2];
        d[2] = h[0];
        d[5] = h[1];
        d[8] = h[2];
    }

    static void box(
            double[] d,
            double[] e,
            double[] f,
            double[] g,
            double[] h,
            double[] i,
            double[] j,
            double[] k,
            double l,
            double m,
            double n,
            double[] o,
            StatueFx.Layer layer,
            float p,
            StatueFx.RestMap restMap,
            Vec3 vec3,
            double[] q) {
        float[] r = new float[3];
        float[] s = new float[2];
        float[] t = new float[3];
        double[] u = new double[3];
        float[][] v = new float[4][8];

        for (int w = 0; w < 6; w++) {
            int x = FACE[w][0];
            int y = FACE[w][1];
            boolean bl = y < 0 ? o[x * 2] <= -0.999 : o[x * 2 + 1] >= 0.999;
            if (bl || layer.solid) {
                double z = y < 0 ? o[x * 2] : o[x * 2 + 1];
                int ba = x == 0 ? 2 : 0;
                int bb = x == 1 ? 2 : 1;
                double[] bc = x == 0 ? e : (x == 1 ? f : g);
                double bd = len(bc) + 1.0E-12;
                double be = bc[0] / bd * y;
                double bf = bc[1] / bd * y;
                double bg = bc[2] / bd * y;
                if (q != null) {
                    double bh = q[0] * be + q[1] * bf + q[2] * bg;
                    double bj = q[3] * be + q[4] * bf + q[5] * bg;
                    double bm = q[6] * be + q[7] * bf + q[8] * bg;
                    be = bh;
                    bf = bj;
                    bg = bm;
                }

                float bw = (float) (be * 0.5 + 0.5);
                float bi = (float) (bf * 0.5 + 0.5);
                float bx = (float) (bg * 0.5 + 0.5);

                for (int bk = 0; bk < 4; bk++) {
                    u[x] = z;
                    u[ba] = ST[bk][0] == 0.0 ? o[ba * 2] : o[ba * 2 + 1];
                    u[bb] = ST[bk][1] == 0.0 ? o[bb * 2] : o[bb * 2 + 1];
                    double by = u[0];
                    double bn = u[1];
                    double bo = u[2];
                    double bp = d[0] + e[0] * l * by + f[0] * m * bn + g[0] * n * bo;
                    double bq = d[1] + e[1] * l * by + f[1] * m * bn + g[1] * n * bo;
                    double br = d[2] + e[2] * l * by + f[2] * m * bn + g[2] * n * bo;
                    restMap.map(
                            h[0] + i[0] * l * by + j[0] * m * bn + k[0] * n * bo,
                            h[1] + i[1] * l * by + j[1] * m * bn + k[1] * n * bo,
                            h[2] + i[2] * l * by + j[2] * m * bn + k[2] * n * bo,
                            t);
                    float bs;
                    float bt;
                    if (bl) {
                        float bu;
                        float bv;
                        switch (w) {
                            case 0:
                                bu = (float) ((by + 1.0) / 2.0);
                                bv = (float) ((bn + 1.0) / 2.0);
                                break;
                            case 1:
                                bu = (float) ((1.0 - by) / 2.0);
                                bv = (float) ((bn + 1.0) / 2.0);
                                break;
                            case 2:
                                bu = (float) ((1.0 - bo) / 2.0);
                                bv = (float) ((bn + 1.0) / 2.0);
                                break;
                            case 3:
                                bu = (float) ((bo + 1.0) / 2.0);
                                bv = (float) ((bn + 1.0) / 2.0);
                                break;
                            case 4:
                                bu = (float) ((by + 1.0) / 2.0);
                                bv = (float) ((1.0 - bo) / 2.0);
                                break;
                            default:
                                bu = (float) ((by + 1.0) / 2.0);
                                bv = (float) ((bo + 1.0) / 2.0);
                        }

                        ArmourSnap.faceMap(
                                w,
                                bu,
                                bv,
                                layer.U,
                                layer.V,
                                layer.dx,
                                layer.dy,
                                layer.dz,
                                layer.mirror,
                                r,
                                s);
                        bs = s[0] / p + (layer.glint ? 2.0F : 0.0F);
                        bt = s[1] / p;
                    } else {
                        bs = -1.0F;
                        bt = 0.0F;
                    }

                    v[bk][0] = (float) (bp - vec3.x);
                    v[bk][1] = (float) (bq - vec3.y);
                    v[bk][2] = (float) (br - vec3.z);
                    v[bk][3] = bs;
                    v[bk][4] = bt;
                    v[bk][5] = t[0];
                    v[bk][6] = t[1];
                    v[bk][7] = t[2];
                }

                for (int bz : QUAD) {
                    WorldFx.vertex(
                            v[bz][0], v[bz][1], v[bz][2], v[bz][3], v[bz][4], bw, bi, bx, v[bz][5],
                            v[bz][6], v[bz][7]);
                }
            }
        }
    }

    static void solid(
            double[] d,
            double[] e,
            double[] f,
            double[] g,
            double h,
            double i,
            double j,
            int k,
            float l,
            Vec3 vec3) {
        double[] m = new double[3];
        float[][] n = new float[4][5];
        double[] o = new double[] {h, i, j};

        for (int p = 0; p < 6; p++) {
            int q = FACE[p][0];
            int r = FACE[p][1];
            int s = q == 0 ? 2 : 0;
            int t = q == 1 ? 2 : 1;
            double[] u = q == 0 ? e : (q == 1 ? f : g);
            float v = (float) (u[0] * r * 0.5 + 0.5);
            float w = (float) (u[1] * r * 0.5 + 0.5);
            float x = (float) (u[2] * r * 0.5 + 0.5);

            for (int y = 0; y < 4; y++) {
                m[q] = r;
                m[s] = ST[y][0] * 2.0 - 1.0;
                m[t] = ST[y][1] * 2.0 - 1.0;
                double z = d[0] + e[0] * h * m[0] + f[0] * i * m[1] + g[0] * j * m[2];
                double ba = d[1] + e[1] * h * m[0] + f[1] * i * m[1] + g[1] * j * m[2];
                double bb = d[2] + e[2] * h * m[0] + f[2] * i * m[1] + g[2] * j * m[2];
                n[y][0] = (float) (z - vec3.x);
                n[y][1] = (float) (ba - vec3.y);
                n[y][2] = (float) (bb - vec3.z);
                n[y][3] = (float) (m[s] * o[s]);
                n[y][4] = (float) (m[t] * o[t]);
            }

            for (int bc : QUAD) {
                WorldFx.vertex(
                        n[bc][0], n[bc][1], n[bc][2], -k, 0.0F, v, w, x, l, n[bc][3], n[bc][4]);
            }
        }
    }

    static void rod(double[] d, double[] e, double f, int i, float g, Vec3 vec3) {
        double[] h = sub(e, d);
        double j = len(h);
        if (!(j < 1.0E-5) && !(f <= 1.0E-5)) {
            double[] k = scl(h, 1.0 / j);
            double[] l =
                    Math.abs(k[1]) < 0.9
                            ? new double[] {0.0, 1.0, 0.0}
                            : new double[] {1.0, 0.0, 0.0};
            double[] m = cross(l, k);
            m = scl(m, 1.0 / len(m));
            double[] n = cross(m, k);
            solid(scl(add(d, e), 0.5), m, k, n, f, j / 2.0, f, i, g, vec3);
        }
    }

    private static void sprite(
            double d,
            double e,
            double f,
            double g,
            float[] h,
            float[] i,
            int j,
            float k,
            float l,
            float m,
            float n,
            Vec3 vec3) {
        float o = (float) (d - vec3.x);
        float p = (float) (e - vec3.y);
        float q = (float) (f - vec3.z);
        float r = (float) g;

        for (int s : QUAD) {
            float t = (float) (ST[s][0] * 2.0 - 1.0);
            float u = (float) (ST[s][1] * 2.0 - 1.0);
            WorldFx.vertex(
                    o + (h[0] * t + i[0] * u) * r,
                    p + (h[1] * t + i[1] * u) * r,
                    q + (h[2] * t + i[2] * u) * r,
                    -j,
                    0.0F,
                    k,
                    l,
                    m,
                    n,
                    t,
                    u);
        }
    }

    private static void flat(
            double d,
            double e,
            double f,
            double g,
            int i,
            float h,
            float j,
            float k,
            float l,
            Vec3 vec3) {
        float m = (float) (d - vec3.x);
        float n = (float) (e - vec3.y);
        float o = (float) (f - vec3.z);
        float p = (float) g;

        for (int q : QUAD) {
            float r = (float) (ST[q][0] * 2.0 - 1.0);
            float s = (float) (ST[q][1] * 2.0 - 1.0);
            WorldFx.vertex(m + r * p, n, o + s * p, -i, 0.0F, h, j, k, l, r, s);
        }
    }

    private static void decals(StatueFx.Kill kill, Vec3 vec3) {
        if (kill.shadowA > 0.005F && kill.shadowR > 0.01) {
            flat(
                    kill.feet[0],
                    kill.base + 0.0015,
                    kill.feet[2],
                    kill.shadowR,
                    7,
                    0.0F,
                    0.0F,
                    0.0F,
                    kill.shadowA,
                    vec3);
        }

        if (kill.glow > 0.005F) {
            flat(
                    kill.feet[0],
                    kill.ground + 0.012,
                    kill.feet[2],
                    0.75,
                    9,
                    1.0F,
                    0.78F,
                    0.42F,
                    kill.glow * 0.55F,
                    vec3);
        }

        if (kill.flash > 0.005F) {
            flat(
                    kill.feet[0],
                    kill.base + 0.003,
                    kill.feet[2],
                    0.9,
                    9,
                    1.0F,
                    0.82F,
                    0.5F,
                    kill.flash * 0.6F,
                    vec3);
        }
    }

    private static StatueFx.Mote mote(int i) {
        StatueFx.Mote mote = new StatueFx.Mote();
        mote.kind = i;
        return mote;
    }

    private static void motes(StatueFx.Kill kill, double d, Vec3 vec3, float[] f, float[] g) {
        for (int i = kill.motes.size() - 1; i >= 0; i--) {
            StatueFx.Mote mote = (StatueFx.Mote) kill.motes.get(i);
            mote.age += d;
            if (mote.age >= mote.life) {
                kill.motes.remove(i);
            } else {
                double e = mote.age / mote.life;
                float h;
                if (mote.kind == 6) {
                    mote.vx *= 1.0 - 3.2 * d;
                    mote.vy *= 1.0 - 3.2 * d;
                    mote.vz *= 1.0 - 3.2 * d;
                    mote.vy -= 0.7 * d;
                    h =
                            (float)
                                    ((1.0 - e)
                                            * (1.0 - e)
                                            * (0.7
                                                    + 0.3
                                                            * Math.sin(
                                                                    mote.age * 34.0
                                                                            + mote.s0 * 50.0)));
                } else if (mote.kind == 5) {
                    mote.vx *= 1.0 - 3.0 * d;
                    mote.vz *= 1.0 - 3.0 * d;
                    mote.vy *= 1.0 - 2.0 * d;
                    mote.size = mote.s0 * (1.0 + e * 2.4);
                    h = (float) (0.5 * Math.min(1.0, e * 6.0) * (1.0 - e) * (1.0 - e));
                } else {
                    mote.vy -= 9.8 * d;
                    h = (float) (1.0 - ss(0.3, 1.0, e));
                }

                mote.x = mote.x + mote.vx * d;
                mote.y = mote.y + mote.vy * d;
                mote.z = mote.z + mote.vz * d;
                if (mote.kind == 3 && mote.y < kill.ground + 0.012) {
                    mote.y = kill.ground + 0.012;
                    mote.vy *= -0.2;
                    mote.vx *= 0.5;
                    mote.vz *= 0.5;
                }

                if (mote.kind == 6) {
                    sprite(mote.x, mote.y, mote.z, mote.size, f, g, 6, 1.0F, 0.76F, 0.28F, h, vec3);
                } else if (mote.kind == 5) {
                    sprite(
                            mote.x, mote.y, mote.z, mote.size, f, g, 5, 0.89F, 0.88F, 0.84F, h,
                            vec3);
                } else {
                    sprite(
                            mote.x,
                            mote.y,
                            mote.z,
                            mote.size,
                            f,
                            g,
                            5,
                            0.5F,
                            0.5F,
                            0.49F,
                            Math.min(1.0F, h * 1.6F),
                            vec3);
                }
            }
        }
    }

    private static void trophy(StatueFx.Kill kill, double d, double bp, Vec3 vec3, float[] f) {
        double e = 0.92;
        double g = 0.42;
        double h = Math.max(0.0, Math.min(1.0, (d - 0.15) / 0.55));
        f[0] = (float) lerp(-0.04, kill.restHi - kill.restLo + 0.04, easeInOut(h));
        f[1] = (float) (ss(0.14, 0.2, d) * (1.0 - ss(0.62, 0.78, d)));
        double i = easeInOut((d - 0.5) / 0.5);
        double j = lerp(-0.44, 0.0, i);
        if (d > 2.3) {
            j = -easeInOut((d - 2.3) / 0.55) * 0.62;
        }

        double k = lerp(1.0, 0.4, easeInOut((d - 0.78) / 0.42));
        double l = Math.max(0.0, d - 0.95);
        double m = 0.3;
        double n = 6.8 * (l < m ? l * l / (2.0 * m) : l - m / 2.0);
        double o = 1.0;
        double p = 1.0;
        double q = d - 2.1;
        if (q > 0.0) {
            if (q < 0.08) {
                double r = easeOut(q / 0.08);
                p = lerp(1.0, 0.76, r);
                o = lerp(1.0, 1.16, r);
            } else if (q < 0.14) {
                double bf = easeOut((q - 0.08) / 0.06);
                p = lerp(0.76, 1.32, bf);
                o = lerp(1.16, 0.7, bf);
            } else {
                double bg = Math.min(1.0, (q - 0.14) / 0.01);
                p = lerp(1.32, 0.0, bg);
                o = lerp(0.7, 0.0, bg);
            }
        }

        double bh = kill.ground + j + 0.42;
        double s = i > 0.0 ? Math.max(0.0, bh - kill.feet[1]) : 0.0;
        kill.base = kill.feet[1] + s;
        double t = Math.cos(n);
        double u = Math.sin(n);
        double[] v =
                new double[] {
                    t * k * o, 0.0, u * k * o, 0.0, k * p, 0.0, -u * k * o, 0.0, t * k * o
                };
        double[] w = new double[] {t, 0.0, u, 0.0, 1.0, 0.0, -u, 0.0, t};
        double x = kill.restLo;
        StatueFx.RestMap restMap =
                (bs, bq, bt, br) -> {
                    br[0] = 0.0F;
                    br[1] = (float) (bq - x);
                    br[2] = 0.0F;
                };
        if (p > 0.001) {
            for (StatueFx.Part part : kill.parts) {
                double[] y = add(kill.feet, mv(v, sub(part.c, kill.feet)));
                y[1] += s;
                double[] z = mv(v, part.X);
                double[] ba = mv(v, part.Y);
                double[] bb = mv(v, part.Z);

                for (StatueFx.Layer layer : part.layers) {
                    box(
                            y,
                            z,
                            ba,
                            bb,
                            part.c,
                            part.X,
                            part.Y,
                            part.Z,
                            part.h[0] + layer.grow,
                            part.h[1] + layer.grow,
                            part.h[2] + layer.grow,
                            FULL,
                            layer,
                            kill.ts,
                            restMap,
                            vec3,
                            w);
                }
            }
        }

        double[] bi = kill.plinthFwd;
        double[] bj = new double[] {bi[2], 0.0, -bi[0]};
        double[] bk = new double[] {0.0, 1.0, 0.0};
        double bl = kill.ground + j;
        if (j > -0.435) {
            solid(
                    new double[] {kill.feet[0], bl + 0.42 - 0.035, kill.feet[2]},
                    bj,
                    bk,
                    bi,
                    0.5,
                    0.035,
                    0.5,
                    4,
                    0.0F,
                    vec3);
            solid(
                    new double[] {kill.feet[0], bl + 0.05 + 0.15, kill.feet[2]},
                    bj,
                    bk,
                    bi,
                    0.46,
                    0.15,
                    0.46,
                    4,
                    0.0F,
                    vec3);
            solid(
                    new double[] {kill.feet[0], bl + 0.025, kill.feet[2]},
                    bj,
                    bk,
                    bi,
                    0.5,
                    0.025,
                    0.5,
                    4,
                    0.0F,
                    vec3);
            engrave(
                    kill.name,
                    new double[] {
                        kill.feet[0] + bi[0] * 0.463, bl + 0.2, kill.feet[2] + bi[2] * 0.463
                    },
                    bi,
                    bj,
                    vec3);
        }

        kill.shadowR = p > 0.001 && i > 0.0 ? 0.38 * k * o : 0.0;
        kill.shadowA = (float) ss(0.0, 0.4, i);
        kill.glow = f[1] * (float) ss(0.08, 0.3, f[0]) * (i > 0.05 ? 0.0F : 1.0F);
        if (q > 0.15 && !kill.popped) {
            kill.popped = true;
            double bm = kill.base + 0.34;

            for (int bn = 0; bn < 150; bn++) {
                double bo = rnd() * Math.PI * 2.0;
                double bc = rnd() * 2.0 - 1.0;
                double bd = Math.sqrt(1.0 - bc * bc);
                double be = 1.0 + Math.pow(rnd(), 0.6) * 3.4;
                StatueFx.Mote mote = mote(6);
                mote.x = kill.feet[0] + Math.cos(bo) * bd * 0.04;
                mote.y = bm + bc * 0.04;
                mote.z = kill.feet[2] + Math.sin(bo) * bd * 0.04;
                mote.vx = Math.cos(bo) * bd * be;
                mote.vy = bc * be;
                mote.vz = Math.sin(bo) * bd * be;
                mote.life = 0.45 + rnd() * 0.45;
                mote.size = 0.06 + rnd() * 0.07;
                mote.s0 = rnd();
                kill.motes.add(mote);
            }
        }

        kill.flash = kill.popped ? (float) Math.exp(-(q - 0.15) * 10.0) : 0.0F;
    }

    private static void engrave(String string, double[] d, double[] e, double[] f, Vec3 vec3) {
        StringBuilder stringBuilder = new StringBuilder();

        for (char c : string.toCharArray()) {
            char g = Character.toUpperCase(c);
            if (GLYPH.containsKey(g)) {
                stringBuilder.append(g);
            }

            if (stringBuilder.length() >= 16) {
                break;
            }
        }

        if (stringBuilder.length() != 0) {
            int n = stringBuilder.length() * 6 - 1;
            double o = Math.min(0.022, 0.74 / n);
            double[] p = new double[] {0.0, 1.0, 0.0};
            double[] q = scl(f, -1.0);

            for (int i = 0; i < stringBuilder.length(); i++) {
                String string1 = (String) GLYPH.get(stringBuilder.charAt(i));

                for (int j = 0; j < 7; j++) {
                    for (int k = 0; k < 5; k++) {
                        if (string1.charAt(j * 5 + k) == '1') {
                            double h = (i * 6 + k - n / 2.0 + 0.5) * o;
                            double l = (3 - j) * o;
                            double[] m = add(add(d, scl(q, h)), scl(p, l));
                            solid(m, q, p, e, o * 0.5, o * 0.5, 0.0025, 8, 0.0F, vec3);
                        }
                    }
                }
            }
        }
    }

    private static void buildChunks(StatueFx.Kill kill) {
        kill.chunks = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            StatueFx.Part part = kill.parts[i];
            double[][] d = new double[3][];

            for (int j = 0; j < 3; j++) {
                int k = GRID[i][j];
                d[j] = new double[k + 1];
                d[j][0] = -1.0;
                d[j][k] = 1.0;

                for (int l = 1; l < k; l++) {
                    d[j][l] =
                            Math.max(
                                    -0.84,
                                    Math.min(0.84, -1.0 + 2.0 * l / k + (rnd() - 0.5) * 0.44 / k));
                }
            }

            for (int m = 0; m < GRID[i][0]; m++) {
                for (int n = 0; n < GRID[i][1]; n++) {
                    for (int o = 0; o < GRID[i][2]; o++) {
                        StatueFx.Chunk chunk = new StatueFx.Chunk();
                        chunk.part = i;
                        chunk.fr[0] = d[0][m];
                        chunk.fr[1] = d[0][m + 1];
                        chunk.fr[2] = d[1][n];
                        chunk.fr[3] = d[1][n + 1];
                        chunk.fr[4] = d[2][o];
                        chunk.fr[5] = d[2][o + 1];
                        double e = (chunk.fr[0] + chunk.fr[1]) / 2.0;
                        double f = (chunk.fr[2] + chunk.fr[3]) / 2.0;
                        double g = (chunk.fr[4] + chunk.fr[5]) / 2.0;
                        chunk.rest =
                                add(
                                        add(
                                                add(part.c, scl(part.X, part.h[0] * e)),
                                                scl(part.Y, part.h[1] * f)),
                                        scl(part.Z, part.h[2] * g));
                        chunk.pos = (double[]) chunk.rest.clone();
                        double h = 0.5 * kill.px;
                        chunk.hw[0] = part.h[0] * (chunk.fr[1] - chunk.fr[0]) / 2.0 + h;
                        chunk.hw[1] = part.h[1] * (chunk.fr[3] - chunk.fr[2]) / 2.0 + h;
                        chunk.hw[2] = part.h[2] * (chunk.fr[5] - chunk.fr[4]) / 2.0 + h;
                        chunk.radius =
                                Math.min(chunk.hw[0], Math.min(chunk.hw[1], chunk.hw[2])) * 0.92;
                        kill.chunks.add(chunk);
                    }
                }
            }
        }
    }

    private static void petrify(StatueFx.Kill kill, double d, double e, Vec3 vec3, float[] f) {
        double[] g = kill.hit;
        if (!kill.popped && d >= 0.12) {
            kill.popped = true;

            for (int i = 0; i < 14; i++) {
                double h = rnd() * Math.PI * 2.0;
                double j = rnd() * 2.0 - 1.0;
                double l = Math.sqrt(1.0 - j * j);
                StatueFx.Mote mote = mote(3);
                double[] m = scl(new double[] {g[0] - kill.feet[0], 0.0, g[2] - kill.feet[2]}, 6.0);
                mote.x = g[0];
                mote.y = g[1];
                mote.z = g[2];
                mote.vx = Math.cos(h) * l * 0.9 + m[0];
                mote.vy = j * 0.7 + 0.5;
                mote.vz = Math.sin(h) * l * 0.9 + m[2];
                mote.life = 0.45;
                mote.size = 0.025;
                kill.motes.add(mote);
            }
        }

        f[2] = (float) (d >= 0.12 ? 1.35 * ss(0.12, 0.8, d) : -1.0);
        f[3] = (float) (1.4 * ss(0.55, 1.15, d));
        double[] u = kill.left;
        double[] v = kill.fwd;
        StatueFx.RestMap restMap =
                (bh, bi, bj, bk) -> {
                    double bl = bh - g[0];
                    double bm = bi - g[1];
                    double bn = bj - g[2];
                    bk[0] = (float) (bl * u[0] + bn * u[2]);
                    bk[1] = (float) bm;
                    bk[2] = (float) (bl * v[0] + bn * v[2]);
                };
        if (!kill.freed && d >= 1.2) {
            kill.freed = true;

            for (int w = 0; w < 26; w++) {
                double k = rnd() * Math.PI * 2.0;
                puff(
                        kill,
                        kill.feet[0] + Math.cos(k) * 0.22,
                        kill.feet[2] + Math.sin(k) * 0.16,
                        1,
                        0.1,
                        0.5);
            }

            double x = kill.push != null && kill.push.length > 3 ? kill.push[3] : 0.0;

            for (StatueFx.Chunk chunk : kill.chunks) {
                double[] z = sub(chunk.rest, g);
                double bb = len(z);
                z = scl(z, 1.0 / (bb + 1.0E-6));
                double o = 0.7 / (1.0 + bb * 2.5) + rnd() * 0.1;
                double p = chunk.rest[0] - kill.feet[0];
                double q = chunk.rest[2] - kill.feet[2];
                double r = Math.hypot(p, q) + 0.05;
                double s = 0.12 + (chunk.rest[1] - kill.feet[1]) * 0.22;
                chunk.vel[0] = z[0] * o + p / r * s + (rnd() - 0.5) * 0.22;
                chunk.vel[1] = rnd() * 0.06;
                chunk.vel[2] = z[2] * o + q / r * s + (rnd() - 0.5) * 0.22;
                if (x > 0.0) {
                    double t = x * 2.2 / (1.0 + bb);
                    chunk.vel[0] = chunk.vel[0] + kill.push[0] * t;
                    chunk.vel[1] = chunk.vel[1] + (Math.max(0.0, kill.push[1]) * t + x * 0.6);
                    chunk.vel[2] = chunk.vel[2] + kill.push[2] * t;
                }

                chunk.w[0] = (rnd() - 0.5) * 5.0;
                chunk.w[1] = (rnd() - 0.5) * 2.0;
                chunk.w[2] = (rnd() - 0.5) * 5.0;
                chunk.at = 1.2 + bb * 0.03 + rnd() * 0.02;
            }
        }

        if (kill.freed && e > 0.0) {
            simulate(kill, d, e);
        }

        for (StatueFx.Chunk chunk1 : kill.chunks) {
            StatueFx.Part part = kill.parts[chunk1.part];
            double[] y = sub(part.c, chunk1.rest);
            double[] ba = add(chunk1.pos, mv(chunk1.R, y));
            double[] bc = mv(chunk1.R, part.X);
            double[] n = mv(chunk1.R, part.Y);
            double[] bd = mv(chunk1.R, part.Z);

            for (StatueFx.Layer layer : part.layers) {
                box(
                        ba,
                        bc,
                        n,
                        bd,
                        part.c,
                        part.X,
                        part.Y,
                        part.Z,
                        part.h[0] + layer.grow,
                        part.h[1] + layer.grow,
                        part.h[2] + layer.grow,
                        chunk1.fr,
                        layer,
                        kill.ts,
                        restMap,
                        vec3,
                        null);
            }
        }
    }

    private static void puff(StatueFx.Kill kill, double d, double e, int i, double f, double g) {
        for (int j = 0; j < i; j++) {
            double h = rnd() * Math.PI * 2.0;
            double k = (0.3 + rnd() * 0.7) * g;
            StatueFx.Mote mote = mote(5);
            mote.x = d + (rnd() - 0.5) * f;
            mote.y = kill.ground + 0.03 + rnd() * 0.04;
            mote.z = e + (rnd() - 0.5) * f;
            mote.vx = Math.cos(h) * k;
            mote.vy = 0.04 + rnd() * 0.12;
            mote.vz = Math.sin(h) * k;
            mote.life = 0.5 + rnd() * 0.5;
            mote.s0 = 0.08 + rnd() * 0.08;
            mote.size = mote.s0;
            kill.motes.add(mote);
        }
    }

    private static void simulate(StatueFx.Kill kill, double d, double e) {
        byte b = 10;
        double f = e / b;
        double g = 0.7 * Math.pow(ss(2.15, 2.6, d), 1.4);
        List<StatueFx.Chunk> list = kill.chunks;
        double[][] h = new double[8][];

        for (int i = 0; i < b; i++) {
            double j = d - e + f * (i + 1);

            for (StatueFx.Chunk chunk : (Iterable<StatueFx.Chunk>) list) {
                if (!(j < chunk.at)) {
                    chunk.vel[1] = chunk.vel[1] - 9.8 * f;
                    chunk.pos[0] = chunk.pos[0] + chunk.vel[0] * f;
                    chunk.pos[1] = chunk.pos[1] + chunk.vel[1] * f;
                    chunk.pos[2] = chunk.pos[2] + chunk.vel[2] * f;
                    double k = len(chunk.w);
                    if (k > 1.0E-6) {
                        chunk.R = mm(axisAngle(scl(chunk.w, 1.0 / k), k * f), chunk.R);
                        orthonormalize(chunk.R);
                    }
                }
            }

            if (g <= 0.0) {
                for (int bk = 0; bk < list.size(); bk++) {
                    StatueFx.Chunk chunk3 = (StatueFx.Chunk) list.get(bk);
                    if (!(j < chunk3.at)) {
                        for (int bm = bk + 1; bm < list.size(); bm++) {
                            StatueFx.Chunk chunk1 = (StatueFx.Chunk) list.get(bm);
                            double l = chunk1.pos[0] - chunk3.pos[0];
                            double n = chunk1.pos[1] - chunk3.pos[1];
                            double o = chunk1.pos[2] - chunk3.pos[2];
                            double q = chunk3.radius + chunk1.radius;
                            double s = l * l + n * n + o * o;
                            if (!(s >= q * q) && !(s < 1.0E-12)) {
                                double u = Math.sqrt(s);
                                double w = l / u;
                                double y = n / u;
                                double ba = o / u;
                                double bc = q - u;
                                boolean bl = j >= chunk1.at;
                                double be = bl ? 0.5 : 1.0;
                                double bf = bl ? 0.5 : 0.0;
                                chunk3.pos[0] = chunk3.pos[0] - w * bc * be;
                                chunk3.pos[1] = chunk3.pos[1] - y * bc * be;
                                chunk3.pos[2] = chunk3.pos[2] - ba * bc * be;
                                chunk1.pos[0] = chunk1.pos[0] + w * bc * bf;
                                chunk1.pos[1] = chunk1.pos[1] + y * bc * bf;
                                chunk1.pos[2] = chunk1.pos[2] + ba * bc * bf;
                                double bg =
                                        (chunk1.vel[0] - chunk3.vel[0]) * w
                                                + (chunk1.vel[1] - chunk3.vel[1]) * y
                                                + (chunk1.vel[2] - chunk3.vel[2]) * ba;
                                if (bg < 0.0) {
                                    double bh = -bg * 1.1 * (bl ? 0.5 : 1.0);
                                    chunk3.vel[0] = chunk3.vel[0] - w * bh;
                                    chunk3.vel[1] = chunk3.vel[1] - y * bh;
                                    chunk3.vel[2] = chunk3.vel[2] - ba * bh;
                                    if (bl) {
                                        chunk1.vel[0] = chunk1.vel[0] + w * bh;
                                        chunk1.vel[1] = chunk1.vel[1] + y * bh;
                                        chunk1.vel[2] = chunk1.vel[2] + ba * bh;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            for (StatueFx.Chunk chunk4 : (Iterable<StatueFx.Chunk>) list) {
                if (!(j < chunk4.at)) {
                    if (g > 0.0) {
                        scaleInPlace(chunk4.vel, 0.9);
                        scaleInPlace(chunk4.w, 0.9);
                    } else {
                        StatueFx.Part part = kill.parts[chunk4.part];
                        double[] bn = mv(chunk4.R, part.X);
                        double[] bo = mv(chunk4.R, part.Y);
                        double[] m = mv(chunk4.R, part.Z);
                        double bp = Double.MAX_VALUE;

                        for (int bq = 0; bq < 8; bq++) {
                            double p = (bq & 1) != 0 ? chunk4.hw[0] : -chunk4.hw[0];
                            double r = (bq & 2) != 0 ? chunk4.hw[1] : -chunk4.hw[1];
                            double t = (bq & 4) != 0 ? chunk4.hw[2] : -chunk4.hw[2];
                            h[bq] =
                                    new double[] {
                                        chunk4.pos[0] + bn[0] * p + bo[0] * r + m[0] * t,
                                        chunk4.pos[1] + bn[1] * p + bo[1] * r + m[1] * t,
                                        chunk4.pos[2] + bn[2] * p + bo[2] * r + m[2] * t
                                    };
                            bp = Math.min(bp, h[bq][1]);
                        }

                        double br = kill.ground;
                        boolean bl1 = bp < br + 0.004;
                        if (bp < br) {
                            double bs = -chunk4.vel[1];
                            double bv = br - bp;
                            chunk4.pos[1] = chunk4.pos[1] + bv;
                            double v = (chunk4.hw[0] + chunk4.hw[1] + chunk4.hw[2]) * 2.0 / 3.0;
                            double x = v * v / 6.0;

                            for (int z = 0; z < 8; z++) {
                                if (!(h[z][1] > bp + 0.004)) {
                                    double[] cd = sub(h[z], chunk4.pos);
                                    cd[1] += bv;
                                    double[] bb = add(cross(chunk4.w, cd), chunk4.vel);
                                    if (!(bb[1] >= 0.0)) {
                                        double[] ce = cross(cd, new double[] {0.0, 1.0, 0.0});
                                        double bd = 1.0 + dot(ce, ce) / x;
                                        double cf = -1.15 * bb[1] / bd;
                                        chunk4.vel[1] = chunk4.vel[1] + cf;
                                        chunk4.w[0] = chunk4.w[0] + ce[0] * cf / x;
                                        chunk4.w[1] = chunk4.w[1] + ce[1] * cf / x;
                                        chunk4.w[2] = chunk4.w[2] + ce[2] * cf / x;
                                        double cg = Math.hypot(bb[0], bb[2]);
                                        if (cg > 1.0E-5) {
                                            double ch = Math.min(cg / bd, 0.7 * cf);
                                            double[] ci =
                                                    new double[] {
                                                        -bb[0] / cg * ch, 0.0, -bb[2] / cg * ch
                                                    };
                                            chunk4.vel[0] = chunk4.vel[0] + ci[0];
                                            chunk4.vel[2] = chunk4.vel[2] + ci[2];
                                            double[] bi = cross(cd, ci);
                                            chunk4.w[0] = chunk4.w[0] + bi[0] / x;
                                            chunk4.w[1] = chunk4.w[1] + bi[1] / x;
                                            chunk4.w[2] = chunk4.w[2] + bi[2] / x;
                                        }
                                    }
                                }
                            }

                            if (!chunk4.landed && bs > 0.6) {
                                chunk4.landed = true;
                                puff(
                                        kill,
                                        chunk4.pos[0],
                                        chunk4.pos[2],
                                        5,
                                        0.14,
                                        Math.min(1.0, bs * 0.3));
                            }
                        }

                        if (bl1 && dot(chunk4.vel, chunk4.vel) < 1.2) {
                            double[][] bt = new double[][] {bn, bo, m};
                            int bu = 0;
                            double bw = -1.0;

                            for (int bx = 0; bx < 3; bx++) {
                                double bz = len(bt[bx]);
                                double cc = Math.abs(bt[bx][1]) / (bz + 1.0E-12);
                                if (cc > bw) {
                                    bw = cc;
                                    bu = bx;
                                }
                            }

                            double[] by = scl(bt[bu], 1.0 / (len(bt[bu]) + 1.0E-12));
                            double[] ca =
                                    by[1] > 0.0
                                            ? new double[] {0.0, 1.0, 0.0}
                                            : new double[] {0.0, -1.0, 0.0};
                            double[] cb = cross(by, ca);
                            chunk4.w[0] = chunk4.w[0] + cb[0] * 260.0 * f;
                            chunk4.w[1] = chunk4.w[1] + cb[1] * 260.0 * f;
                            chunk4.w[2] = chunk4.w[2] + cb[2] * 260.0 * f;
                            scaleInPlace(chunk4.w, 1.0 - 11.0 * f);
                            chunk4.vel[0] = chunk4.vel[0] * (1.0 - 6.0 * f);
                            chunk4.vel[2] = chunk4.vel[2] * (1.0 - 6.0 * f);
                        }
                    }
                }
            }
        }

        double bj = g - kill.sinkPrev;
        kill.sinkPrev = g;
        if (bj > 0.0) {
            for (StatueFx.Chunk chunk2 : (Iterable<StatueFx.Chunk>) list) {
                chunk2.pos[1] = chunk2.pos[1] - bj;
            }
        }
    }

    private static void scaleInPlace(double[] d, double e) {
        d[0] *= e;
        d[1] *= e;
        d[2] *= e;
    }

    static {
        String[] strings =
                new String[] {
                    "A01110100011000111111100011000110001",
                    "B11110100011000111110100011000111110",
                    "C01110100011000010000100001000101110",
                    "D11110100011000110001100011000111110",
                    "E11111100001000011110100001000011111",
                    "F11111100001000011110100001000010000",
                    "G01110100011000010111100011000101111",
                    "H10001100011000111111100011000110001",
                    "I01110001000010000100001000010001110",
                    "J00111000100001000010000101001001100",
                    "K10001100101010011000101001001010001",
                    "L10000100001000010000100001000011111",
                    "M10001110111010110101100011000110001",
                    "N10001100011100110101100111000110001",
                    "O01110100011000110001100011000101110",
                    "P11110100011000111110100001000010000",
                    "Q01110100011000110001101011001001101",
                    "R11110100011000111110101001001010001",
                    "S01111100001000001110000010000111110",
                    "T11111001000010000100001000010000100",
                    "U10001100011000110001100011000101110",
                    "V10001100011000110001100010101000100",
                    "W10001100011000110101101011010101010",
                    "X10001100010101000100010101000110001",
                    "Y10001100010101000100001000010000100",
                    "Z11111000010001000100010001000011111",
                    "001110100011001110101110011000101110",
                    "100100011000010000100001000010001110",
                    "201110100010000100010001000100011111",
                    "311111000100010000010000011000101110",
                    "400010001100101010010111110001000010",
                    "511111100001111000001000011000101110",
                    "600110010001000011110100011000101110",
                    "711111000010001000100010000100001000",
                    "801110100011000101110100011000101110",
                    "901110100011000101111000010001001100",
                    "_00000000000000000000000000000011111"
                };

        for (String string : strings) {
            GLYPH.put(string.charAt(0), string.substring(1));
        }
    }

    static final class Chunk {
        int part;
        final double[] fr = new double[6];
        double[] rest;
        double[] pos;
        double[] vel = new double[3];
        double[] w = new double[3];
        double[] hw = new double[3];
        double[] R = new double[] {1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0};
        double radius;
        double at;
        boolean landed;
    }

    static final class Kill {
        int style;
        long t0;
        double last = -1.0;
        StatueFx.Part[] parts;
        double[] feet;
        double ground;
        double height;
        double px;
        float light;
        boolean slim;
        int texture;
        float ts;
        ArmourSnap.Atlas atlas;
        double[] fwd;
        double[] left;
        double[] plinthFwd;
        double[] hit;
        double[] push;
        String name = "";
        List<StatueFx.Chunk> chunks;
        double sinkPrev;
        final List<StatueFx.Mote> motes = new ArrayList<>();
        boolean popped;
        boolean freed;
        double base;
        double shadowR;
        double restLo;
        double restHi;
        float shadowA;
        float glow;
        float flash;
        StatueFx.Puppet puppet;
    }

    static final class Layer {
        final int U;
        final int V;
        final int dx;
        final int dy;
        final int dz;
        final double grow;
        final boolean mirror;
        final boolean glint;
        final boolean solid;

        Layer(int i, int j, int k, int l, int m, double d, boolean bl, boolean bl1, boolean bl2) {
            this.U = i;
            this.V = j;
            this.dx = k;
            this.dy = l;
            this.dz = m;
            this.grow = d;
            this.mirror = bl;
            this.glint = bl1;
            this.solid = bl2;
        }
    }

    static final class Mote {
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;
        double age;
        double life;
        double size;
        double s0;
        int kind;
    }

    static final class Part {
        double[] c;
        double[] X;
        double[] Y;
        double[] Z;
        double[] h;
        final List<StatueFx.Layer> layers = new ArrayList<>();
    }

    static final class Puppet {
        final StatueFx.Kill k;
        static final int[] PART = new int[] {2, 3, 4, 5, 0};
        static final double[][] HANG =
                new double[][] {
                    {-1.3, -0.5}, {-1.1, 0.55}, {-0.62, -0.03}, {-0.32, 0.03}, {0.16, 0.0}
                };
        static final double[][] ANCHOR =
                new double[][] {
                    {-0.49, 0.0, 0.3},
                    {0.49, 0.0, 0.3},
                    {-0.24, 0.0, -0.32},
                    {0.24, 0.0, -0.32},
                    {0.0, 0.0, 0.0}
                };
        static final double[][] ATTACH =
                new double[][] {
                    {-1.0, -10.5, 0.0},
                    {1.0, -10.5, 0.0},
                    {0.0, -6.0, 2.0},
                    {0.0, -6.0, 2.0},
                    {0.0, 8.0, 0.0}
                };
        static final double[] SNAP = new double[] {0.75, 0.86, 0.96, 1.04, 1.13};
        static final double BAR_Y = 3.45;
        final double P = 0.05859375;
        final double[] jx = new double[5];
        final double[] jz = new double[5];
        final double[] vx = new double[5];
        final double[] vz = new double[5];
        final boolean[] free = new boolean[5];
        final boolean[] snapped = new boolean[5];
        final double[][] split = new double[5][];
        final double[] lowLen = new double[5];
        double lift;
        double liftV;
        double lift0;
        double phi;
        double phiV;
        double tau;
        double tauV;
        double sway;
        double swayV;
        double sink;
        int phase;
        final double[] O;
        final double[][] partC = new double[6][];
        final double[][] partR = new double[6][];
        final double[][] partH = new double[6][];
        double[] torsoR;
        double[] hipsP;
        double[] rootR;

        Puppet(StatueFx.Kill kill) {
            this.k = kill;
            this.O = new double[] {kill.feet[0], kill.ground, kill.feet[2]};
            this.lift0 = Math.max(0.0, kill.feet[1] - kill.ground);
            this.lift = this.lift0;
            boolean bl = kill.slim;
            this.partH[0] = new double[] {0.234375, 0.234375, 0.234375};
            this.partH[1] = new double[] {0.234375, 0.3515625, 0.1171875};
            this.partH[2] = new double[] {(bl ? 1.5 : 2.0) * 0.05859375, 0.3515625, 0.1171875};
            this.partH[3] = (double[]) this.partH[2].clone();
            this.partH[4] = new double[] {0.1171875, 0.3515625, 0.1171875};
            this.partH[5] = (double[]) this.partH[4].clone();
        }

        double[] world(double[] d) {
            return new double[] {
                this.O[0] + this.k.left[0] * d[0] + this.k.fwd[0] * d[2],
                this.O[1] + d[1],
                this.O[2] + this.k.left[2] * d[0] + this.k.fwd[2] * d[2]
            };
        }

        double[] wdir(double[] d) {
            return new double[] {
                this.k.left[0] * d[0] + this.k.fwd[0] * d[2],
                d[1],
                this.k.left[2] * d[0] + this.k.fwd[2] * d[2]
            };
        }

        void apply() {
            this.rootR = StatueFx.rotZ(-this.sway * 0.35);
            double[] d = new double[] {this.sway * 0.9, this.lift - this.sink, 0.0};
            this.hipsP =
                    StatueFx.add(
                            d,
                            StatueFx.mv(
                                    this.rootR,
                                    new double[] {
                                        0.0,
                                        Math.max(0.703125 * Math.cos(this.phi), 0.17578125),
                                        0.0
                                    }));
            this.torsoR = StatueFx.mm(this.rootR, StatueFx.rotX(this.tau));
            this.partR[1] = this.torsoR;
            this.partC[1] =
                    StatueFx.add(
                            this.hipsP,
                            StatueFx.mv(this.torsoR, new double[] {0.0, 0.3515625, 0.0}));
            double e = this.jx[4] >= 0.0 ? 0.17578125 : -0.17578125;
            double[] f =
                    StatueFx.add(
                            this.hipsP, StatueFx.mv(this.torsoR, new double[] {0.0, 0.703125, e}));
            this.partR[0] =
                    StatueFx.mm(
                            this.torsoR,
                            StatueFx.mm(StatueFx.rotX(this.jx[4]), StatueFx.rotZ(this.jz[4])));
            this.partC[0] =
                    StatueFx.add(f, StatueFx.mv(this.partR[0], new double[] {0.0, 0.234375, -e}));
            double g = this.k.slim ? 0.5 : 1.0;

            for (int i = 0; i < 2; i++) {
                double h = i == 0 ? -1.0 : 1.0;
                double[] j =
                        StatueFx.add(
                                this.hipsP,
                                StatueFx.mv(
                                        this.torsoR,
                                        new double[] {0.29296875 * h, 0.5859375, 0.0}));
                this.partR[2 + i] =
                        StatueFx.mm(
                                this.torsoR,
                                StatueFx.mm(StatueFx.rotX(this.jx[i]), StatueFx.rotZ(this.jz[i])));
                this.partC[2 + i] =
                        StatueFx.add(
                                j,
                                StatueFx.mv(
                                        this.partR[2 + i],
                                        new double[] {g * 0.05859375 * h, -0.234375, 0.0}));
                double[] kx =
                        StatueFx.add(
                                this.hipsP,
                                StatueFx.mv(this.rootR, new double[] {0.1171875 * h, 0.0, 0.0}));
                this.partR[4 + i] =
                        StatueFx.mm(
                                this.rootR,
                                StatueFx.mm(
                                        StatueFx.rotX(this.jx[2 + i] - this.phi),
                                        StatueFx.rotZ(this.jz[2 + i])));
                this.partC[4 + i] =
                        StatueFx.add(
                                kx,
                                StatueFx.mv(
                                        this.partR[4 + i], new double[] {0.0, -0.3515625, 0.0}));
            }
        }

        double partMin(int i) {
            double[] d = this.partR[i];
            double[] e = this.partC[i];
            double[] f = this.partH[i];
            double g = Double.MAX_VALUE;
            double h = 0.029296875;

            for (int j = 0; j < 8; j++) {
                double[] kx =
                        new double[] {
                            (j & 1) != 0 ? f[0] - h : -f[0] + h,
                            (j & 2) != 0 ? f[1] - h : -f[1] + h,
                            (j & 4) != 0 ? f[2] - h : -f[2] + h
                        };
                g = Math.min(g, e[1] + StatueFx.mv(d, kx)[1]);
            }

            return g;
        }

        double[] limbPoint(int i) {
            double[] d = ATTACH[i];
            double[] e = new double[] {d[0] * 0.05859375, d[1] * 0.05859375, d[2] * 0.05859375};
            if (i == 4) {
                double h = this.jx[4] >= 0.0 ? 0.17578125 : -0.17578125;
                double[] kx =
                        StatueFx.add(
                                this.hipsP,
                                StatueFx.mv(this.torsoR, new double[] {0.0, 0.703125, h}));
                return StatueFx.add(
                        kx, StatueFx.mv(this.partR[0], new double[] {0.0, 0.46875, -h}));
            } else {
                double f = i % 2 == 0 ? -1.0 : 1.0;
                if (i < 2) {
                    double[] j =
                            StatueFx.add(
                                    this.hipsP,
                                    StatueFx.mv(
                                            this.torsoR,
                                            new double[] {0.29296875 * f, 0.5859375, 0.0}));
                    return StatueFx.add(j, StatueFx.mv(this.partR[2 + i], e));
                } else {
                    double[] g =
                            StatueFx.add(
                                    this.hipsP,
                                    StatueFx.mv(
                                            this.rootR, new double[] {0.1171875 * f, 0.0, 0.0}));
                    return StatueFx.add(g, StatueFx.mv(this.partR[2 + i], e));
                }
            }
        }

        double[] gravity(int i) {
            double[] d = i >= 2 && i != 4 ? this.rootR : this.torsoR;
            double[] e = StatueFx.mtv(d, new double[] {0.0, -1.0, 0.0});
            return new double[] {
                Math.atan2(-e[2], -e[1]), Math.asin(Math.max(-1.0, Math.min(1.0, e[0])))
            };
        }

        void settle(int i, double d, double e) {
            this.apply();
            int j = PART[i];
            if (!(this.partMin(j) >= 0.0)) {
                this.jx[i] = d;
                this.jz[i] = e;
                this.apply();
                double f = this.partMin(j);

                for (int kx = 0; kx < 12 && f < 0.0; kx++) {
                    double[] g = null;
                    double h = f;

                    for (double[] l :
                            new double[][] {{0.06, 0.0}, {-0.06, 0.0}, {0.0, 0.06}, {0.0, -0.06}}) {
                        this.jx[i] = this.jx[i] + l[0];
                        this.jz[i] = this.jz[i] + l[1];
                        this.apply();
                        double m = this.partMin(j);
                        if (m > h) {
                            h = m;
                            g = l;
                        }

                        this.jx[i] = this.jx[i] - l[0];
                        this.jz[i] = this.jz[i] - l[1];
                    }

                    if (g == null) {
                        break;
                    }

                    this.jx[i] = this.jx[i] + g[0];
                    this.jz[i] = this.jz[i] + g[1];
                    f = h;
                }

                this.vx[i] = this.vx[i] * -0.1;
                this.vz[i] = this.vz[i] * -0.1;
                this.apply();
            }
        }

        void step(double d, double e) {
            double f = StatueFx.easeInOut((d - 0.32) / 0.3);
            if (this.phase == 0) {
                double g = this.lift0 + 0.42 * StatueFx.easeInOut((d - 0.32) / 0.32);
                this.liftV = (g - this.lift) / e;
                this.lift = g;

                for (int i = 0; i < 5; i++) {
                    if (!this.free[i]) {
                        this.jx[i] = HANG[i][0] * f;
                        this.jz[i] = HANG[i][1] * f;
                    }
                }
            }

            for (int p = 0; p < 5; p++) {
                if (!this.snapped[p] && d >= SNAP[p]) {
                    this.snapped[p] = true;
                    this.free[p] = true;
                    if (p != 4) {
                        this.vx[p] = -Math.signum(this.jx[p]) * 5.5;
                        this.vz[p] = -Math.signum(this.jz[p]) * 2.0;
                    }

                    this.swayV += p != 0 && p != 2 ? (p == 4 ? 0.0 : -0.25) : 0.25;
                }
            }

            if (this.phase == 0 && this.free[4]) {
                this.phase = 1;
            }

            this.swayV = this.swayV + (-3.2 * Math.sin(this.sway) - 1.2 * this.swayV) * e;
            this.sway = this.sway + this.swayV * e;
            if (this.phase >= 2) {
                this.sway *= 1.0 - 6.0 * e;
                this.swayV *= 1.0 - 6.0 * e;
            }

            if (this.phase == 1) {
                this.liftV -= 19.6 * e;
                this.lift = this.lift + this.liftV * e;
                if (this.lift <= 0.0) {
                    double q = -this.liftV;
                    this.lift = 0.0;
                    this.liftV = 0.0;
                    this.phase = 2;
                    this.phi = 0.14;
                    this.phiV = 1.2 + q * 0.5;

                    for (int s = 2; s < 4; s++) {
                        this.jx[s] = 0.0;
                        this.jz[s] = this.jz[s] * 0.3;
                        this.vx[s] = 0.0;
                        this.vz[s] = 0.0;
                        this.free[s] = false;
                    }
                }
            }

            if (this.phase == 2) {
                this.phiV = this.phiV + 27.875555555555557 * Math.sin(this.phi) * 0.55 * e;
                this.phi = this.phi + this.phiV * e;
                this.tau =
                        this.tau + (-0.22 * StatueFx.ss(0.1, 1.2, this.phi) - this.tau) * 10.0 * e;
                if (this.phi >= 1.5) {
                    this.phi = 1.5;
                    this.phase = 3;
                    this.tauV = -0.9;
                }
            }

            if (this.phase == 3) {
                this.tauV = this.tauV + -23.520000000000003 * Math.sin(-this.tau) * e;
                this.tau = this.tau + this.tauV * e;
                this.apply();
                if (Math.min(this.partMin(1), this.partMin(0)) < 0.0) {
                    this.tau = this.tau - this.tauV * e;
                    this.tauV = -this.tauV * 0.18;
                    if (Math.abs(this.tauV) < 0.3) {
                        this.tauV = 0.0;
                        this.phase = 4;
                    }
                }
            }

            for (int r = 0; r < 5; r++) {
                if (this.free[r]) {
                    double h = this.jx[r];
                    double j = this.jz[r];
                    this.apply();
                    double kx;
                    double l;
                    double m;
                    double n;
                    if (r == 4) {
                        kx = this.tau < -0.3 ? -0.5 : 0.42;
                        l = 0.0;
                        m = 40.0;
                        n = 9.0;
                    } else {
                        double[] o = this.gravity(r);
                        kx = o[0];
                        l = o[1];
                        m = 20.416666666666668;
                        n = 6.5;
                    }

                    this.vx[r] = this.vx[r] + (m * Math.sin(kx - this.jx[r]) - n * this.vx[r]) * e;
                    this.vz[r] = this.vz[r] + (m * Math.sin(l - this.jz[r]) - n * this.vz[r]) * e;
                    this.jx[r] = this.jx[r] + this.vx[r] * e;
                    this.jz[r] = this.jz[r] + this.vz[r] * e;
                    if (this.phase >= 1 && d < 2.15) {
                        this.settle(r, h, j);
                    }
                }
            }
        }

        void render(double d, double e, Vec3 vec3) {
            byte b = 12;
            if (e > 0.0) {
                for (int i = 0; i < b; i++) {
                    this.step(d - e + e / b * (i + 1), e / b);
                }
            }

            this.sink = 0.75 * Math.pow(StatueFx.ss(2.15, 2.65, d), 1.3);
            this.apply();
            double bm = StatueFx.easeOut(d / 0.22);
            double f = StatueFx.ss(1.18, 1.5, d);
            double[] g = new double[] {0.0, 3.45 + this.lift0 + (1.0 - bm) * 0.3 + f * 0.22, 0.0};
            float h = (float) (1.0 - bm * (1.0 - f));
            double[] j = this.wdir(new double[] {1.0, 0.0, 0.0});
            double[] kx = new double[] {0.0, 1.0, 0.0};
            double[] l = this.wdir(new double[] {0.0, 0.0, 1.0});
            if (h < 0.99F) {
                StatueFx.solid(this.world(g), j, kx, l, 0.035, 0.035, 0.39, 2, h, vec3);
                StatueFx.solid(
                        this.world(StatueFx.add(g, new double[] {0.0, 0.0, 0.3})),
                        j,
                        kx,
                        l,
                        0.49,
                        0.0325,
                        0.0325,
                        2,
                        h,
                        vec3);
                StatueFx.solid(
                        this.world(StatueFx.add(g, new double[] {0.0, -0.005, -0.32})),
                        j,
                        kx,
                        l,
                        0.25,
                        0.03,
                        0.03,
                        2,
                        h,
                        vec3);
            }

            StatueFx.RestMap restMap =
                    (by, bz, ca, bx) -> {
                        bx[0] = 0.0F;
                        bx[1] = 0.0F;
                        bx[2] = 0.0F;
                    };

            for (int m = 0; m < 6; m++) {
                double[] n = this.partR[m];
                double[] o = this.wdir(new double[] {n[0], n[3], n[6]});
                double[] p = this.wdir(new double[] {-n[1], -n[4], -n[7]});
                double[] q = this.wdir(new double[] {-n[2], -n[5], -n[8]});
                double[] r = this.world(this.partC[m]);
                StatueFx.Part part = this.k.parts[m];
                double[] s = this.partH[m];

                for (StatueFx.Layer layer : part.layers) {
                    StatueFx.box(
                            r,
                            o,
                            p,
                            q,
                            r,
                            o,
                            p,
                            q,
                            s[0] + layer.grow,
                            s[1] + layer.grow,
                            s[2] + layer.grow,
                            StatueFx.FULL,
                            layer,
                            this.k.ts,
                            restMap,
                            vec3,
                            null);
                }
            }

            float bn = (float) f;

            for (int bo = 0; bo < 5; bo++) {
                double[] bp = this.world(StatueFx.add(g, ANCHOR[bo]));
                double[] bq = this.world(this.limbPoint(bo));
                if (!this.snapped[bo]) {
                    double bs = StatueFx.easeInOut((d - 0.1) / 0.32);
                    if (bs > 0.0) {
                        StatueFx.rod(
                                bp,
                                StatueFx.add(bp, StatueFx.scl(StatueFx.sub(bq, bp), bs)),
                                0.0055,
                                3,
                                bn,
                                vec3);
                    }
                } else {
                    double br = d - SNAP[bo];
                    if (this.split[bo] == null) {
                        this.split[bo] = StatueFx.add(bp, StatueFx.scl(StatueFx.sub(bq, bp), 0.55));
                        this.lowLen[bo] = StatueFx.len(StatueFx.sub(bq, this.split[bo]));
                    }

                    double bt = StatueFx.easeOut(br / 0.16);
                    double[] bu = StatueFx.sub(this.split[bo], bp);
                    double bv = StatueFx.len(bu);
                    bu = StatueFx.scl(bu, 1.0 / (bv + 1.0E-9));
                    double[] t = new double[] {bu[2], 0.0, -bu[0]};
                    double u = StatueFx.len(t);
                    t = u > 1.0E-6 ? StatueFx.scl(t, 1.0 / u) : new double[] {1.0, 0.0, 0.0};
                    double v = 0.0055 * (1.0 - StatueFx.ss(0.1, 0.2, br));
                    double[] w = bp;

                    for (int x = 1; x <= 9; x++) {
                        double y = x / 9.0;
                        double[] ba =
                                StatueFx.add(
                                        StatueFx.add(bp, StatueFx.scl(bu, bv * (1.0 - bt) * y)),
                                        StatueFx.scl(
                                                t,
                                                Math.sin(y * Math.PI * 3.0 - br * 55.0)
                                                        * 0.09
                                                        * y
                                                        * (1.0 - bt)));
                        StatueFx.rod(w, ba, v, 3, bn, vec3);
                        w = ba;
                    }

                    double bw = 1.0 - 0.75 * StatueFx.easeOut(br / 0.14);
                    double z = this.lowLen[bo] * bw;
                    double[] bb = StatueFx.sub(this.split[bo], bq);
                    double bc = StatueFx.len(bb);
                    bb = StatueFx.scl(bb, 1.0 / (bc + 1.0E-9));
                    double bd = StatueFx.easeOut(br / 0.3);
                    double[] be =
                            StatueFx.add(
                                    StatueFx.add(bq, StatueFx.scl(bb, z * (1.0 - bd))),
                                    new double[] {0.0, -z * bd, 0.0});
                    double[] bf = StatueFx.scl(StatueFx.add(bq, be), 0.5);
                    bf[1] -= z * 0.25 * bd;
                    double bg = 0.0055 * (1.0 - StatueFx.ss(0.18, 0.4, br));
                    w = bq;

                    for (int bh = 1; bh <= 7; bh++) {
                        double bi = bh / 7.0;
                        double[] bj = StatueFx.add(bq, StatueFx.scl(StatueFx.sub(bf, bq), bi));
                        double[] bk = StatueFx.add(bf, StatueFx.scl(StatueFx.sub(be, bf), bi));
                        double[] bl = StatueFx.add(bj, StatueFx.scl(StatueFx.sub(bk, bj), bi));
                        StatueFx.rod(w, bl, bg, 3, bn, vec3);
                        w = bl;
                    }
                }
            }
        }
    }

    interface RestMap {
        void map(double d, double e, double f, float[] g);
    }
}
