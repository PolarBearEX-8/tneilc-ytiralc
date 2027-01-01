package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.sky.SkyLink;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class Body3dFx {
    public static final String[] STYLES =
            new String[] {
                "Ascension",
                "Stardust",
                "Incinerate",
                "Shatter",
                "Disintegrate",
                "Void",
                "Dissolve",
                "Meltdown",
                "Singularity"
            };
    public static final float[] LIFE =
            new float[] {3.6F, 3.8F, 3.8F, 3.4F, 4.0F, 3.6F, 4.2F, 5.6F, 3.0F};
    public static final int[][] NATURAL =
            new int[][] {
                {16769696, 11065599},
                {9425919, 11562239},
                {16742938, 16760906},
                {13169919, 6269183},
                {3811874, 16747066},
                {11562239, 1706032}
            };
    private static final int PARTICLES = 2600;
    private static final int SKY = 6;
    private static final int DISSOLVE = 6;
    private static final int MELTDOWN = 7;
    private static final int SINGULARITY = 8;
    public static final String SKY_BODY = "skykill";
    public static final String SKY_THREADS = "skykillp";
    private static final float[] BODY_UNTIL = new float[] {3.2F, 2.6F, 1.25F};
    private static final float[] THREADS_UNTIL = new float[] {4.2F, 0.0F, 1.1F};
    private static final int[] THREADS = new int[] {7000, 0, 4200};
    private static final List<Body3dFx.Kill> kills = new ArrayList<>();
    private static int counter = 0;
    private static final int[][] BASE =
            new int[][] {{0, 0}, {16, 16}, {40, 16}, {32, 48}, {0, 16}, {16, 48}};
    private static final int[][] OUTER =
            new int[][] {{32, 0}, {16, 32}, {40, 32}, {48, 48}, {0, 32}, {0, 48}};
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> renderAll();
    private static boolean listening = false;
    private static final int[][] ARM_OUTER = new int[][] {{0}, {1, 2}, {1}, {1}, {3, 2}, {3, 2}};
    private static final float[][] ST =
            new float[][] {
                {0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}
            };

    private Body3dFx() {}

    public static boolean isSky(int i) {
        return i >= 6;
    }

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

    public static boolean start(LivingEntity livingEntity, int i, Body3dFx.Look look) {
        return start(livingEntity, i, look, null);
    }

    public static boolean start(LivingEntity livingEntity, int i, Body3dFx.Look look, float[] f) {
        if (i >= 0 && i < STYLES.length) {
            float[] g = new float[90];
            int j =
                    livingEntity instanceof AbstractClientPlayer abstractClientPlayer
                                    && PoseCapture.body(livingEntity, g)
                            ? skinTexture(abstractClientPlayer)
                            : 0;
            if (j > 0) {
                byte b = 15;
                boolean bl = g[2 * b + 12] < g[4 * b + 12] * 0.87F;
                int[][] k = new int[6][];
                int[][] l =
                        new int[][] {
                            {8, 8, 8},
                            {8, 12, 4},
                            {bl ? 3 : 4, 12, 4},
                            {bl ? 3 : 4, 12, 4},
                            {4, 12, 4},
                            {4, 12, 4}
                        };

                for (int m = 0; m < 6; m++) {
                    k[m] =
                            new int[] {
                                BASE[m][0],
                                BASE[m][1],
                                OUTER[m][0],
                                OUTER[m][1],
                                l[m][0],
                                l[m][1],
                                l[m][2]
                            };
                }

                Vec3 vec3 = livingEntity.position();
                float h = 1.0F;

                try {
                    h =
                            livingEntity
                                            .level()
                                            .getMaxLocalRawBrightness(
                                                    BlockPos.containing(
                                                            vec3.x,
                                                            vec3.y
                                                                    + livingEntity.getBbHeight()
                                                                            * 0.6,
                                                            vec3.z))
                                    / 15.0F;
                } catch (Throwable throwable) {
                }

                ArmourSnap.Atlas atlas = ArmourSnap.atlas(livingEntity.getId(), j);
                Body3dFx.Kill kill =
                        new Body3dFx.Kill(
                                g,
                                k,
                                j,
                                new double[] {vec3.x, vec3.y, vec3.z},
                                livingEntity.getBbHeight(),
                                livingEntity.getBbWidth(),
                                Math.max(0.15F, h),
                                System.nanoTime(),
                                i,
                                (counter++ * 0.6180339F + (livingEntity.getId() & 0xFF) * 0.013F)
                                        % 1.0F,
                                look,
                                f == null ? new float[4] : (float[]) f.clone(),
                                atlas != null ? atlas.texture : j,
                                atlas != null ? 128.0F : 64.0F,
                                atlas,
                                drop(livingEntity, i));
                add(kill);
                ShaderEspRenderer.hide(livingEntity.getId());
                BodyFx.markDying(livingEntity.getId());
                return true;
            } else {
                if (i < 6) {
                    return false;
                }

                add(
                        new Body3dFx.Kill(
                                null,
                                null,
                                0,
                                new double[] {
                                    livingEntity.getX(), livingEntity.getY(), livingEntity.getZ()
                                },
                                livingEntity.getBbHeight(),
                                livingEntity.getBbWidth(),
                                1.0F,
                                System.nanoTime(),
                                i,
                                counter++ * 0.6180339F % 1.0F,
                                look,
                                new float[4],
                                0,
                                64.0F,
                                null,
                                drop(livingEntity, i)));
                return true;
            }
        } else {
            return false;
        }
    }

    private static void add(Body3dFx.Kill kill) {
        synchronized (kills) {
            kills.add(kill);

            while (kills.size() > 6) {
                Body3dFx.Kill kill1 = (Body3dFx.Kill) kills.remove(0);
                if (kill1.atlas() != null) {
                    kill1.atlas().close();
                }
            }
        }

        listen(true);
    }

    private static float drop(LivingEntity livingEntity, int i) {
        return i == 7
                ? (float) Math.max(0.0, livingEntity.getY() - SkyFx.floor(livingEntity))
                : 0.0F;
    }

    private static float fallen(Body3dFx.Kill kill, float f) {
        if (kill.drop <= 0.0F) {
            return 0.0F;
        }

        float g = Math.min(1.0F, f / Math.max(0.12F, (float) Math.sqrt(kill.drop / 14.0F)));
        return kill.drop * g * g;
    }

    private static int skinTexture(AbstractClientPlayer abstractClientPlayer) {
        try {
            Texture texture = abstractClientPlayer.getSkin().body();
            if (texture == null) {
                return 0;
            }

            TextureHandle textureHandle =
                    Minecraft.getInstance().getTextureManager().getTexture(texture.texturePath());
            return textureHandle != null && textureHandle.textureView() != null
                    ? RawFramebufferUtil.getGlId(textureHandle.textureView().texture())
                    : 0;
        } catch (Throwable throwable) {
            return 0;
        }
    }

    public static void clear() {
        synchronized (kills) {
            for (Body3dFx.Kill kill : (Iterable<Body3dFx.Kill>) kills) {
                if (kill.atlas() != null) {
                    kill.atlas().close();
                }
            }

            kills.clear();
        }

        listen(false);
    }

    static void renderAll() {
        long l = System.nanoTime();
        ArrayList<Body3dFx.Kill> arrayList;
        synchronized (kills) {
            kills.removeIf(
                    kill1 -> {
                        boolean bl = (l - kill1.t) / 1.0E9 > LIFE[kill1.style];
                        if (bl && kill1.atlas() != null) {
                            kill1.atlas().close();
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
        float f = (float) (l / 1.0E9 % 3600.0);

        for (Body3dFx.Kill kill : (Iterable<Body3dFx.Kill>) arrayList) {
            float g = (float) ((l - kill.t) / 1.0E9);
            if (kill.style >= 6) {
                drawSky(kill, vec3, g);
            } else {
                float[] h = kill.look.natural() ? rgb(NATURAL[kill.style][0]) : kill.look.c1();
                float[] i = kill.look.natural() ? rgb(NATURAL[kill.style][1]) : kill.look.c2();
                float j = (float) (kill.feet[0] - vec3.x);
                float k = (float) (kill.feet[1] - vec3.y);
                float m = (float) (kill.feet[2] - vec3.z);
                float n = kill.look.scale();
                Consumer<Shader> consumer =
                        shader -> {
                            shader.setUniform1i("uTex", 0);
                            shader.setUniform1i("uStyle", kill.style);
                            shader.setUniform1f("uT", g);
                            shader.setUniform1f("uLife", LIFE[kill.style]);
                            shader.setUniform1f("uSeed", kill.seed);
                            shader.setUniform1f("uTime", f);
                            shader.setUniform3f("uColor1", h[0], h[1], h[2]);
                            shader.setUniform3f("uColor2", i[0], i[1], i[2]);
                            shader.setUniform3f("uOrigin", j, k, m);
                            shader.setUniform1f("uHeight", kill.height);
                            shader.setUniform1f("uLight", kill.light);
                            shader.setUniform1f("uOpacity", kill.look.opacity());
                            shader.setUniform1f("uScale", n);
                            shader.setUniform4f(
                                    "uPush",
                                    kill.push[0],
                                    kill.push[1],
                                    kill.push[2],
                                    kill.push[3]);
                        };
                if (g < 2.5F) {
                    WorldFx.begin();
                    emitBody(kill, vec3, false);
                    WorldFx.flushTextured("body3d", false, true, kill.texture(), true, consumer);
                }

                if (kill.style == 0) {
                    WorldFx.begin();
                    float o = Math.max(0.3F, kill.width * 0.55F) * n;
                    float p = Math.max(2.6F, kill.height * 2.4F) * n;
                    cylinder(j, k, m, o, p);
                    pool(j, k + 0.03F, m, Math.max(1.4F, kill.width * 3.6F) * n);
                    WorldFx.flushTextured(
                            "body3d",
                            kill.look.throughWalls(),
                            false,
                            kill.texture(),
                            true,
                            consumer);
                }

                float[] x = new float[24];
                float[] y = new float[24];
                float[] q = new float[24];
                float[] r = new float[24];
                float[] s = new float[24];
                float[] t = new float[6];
                boxUniforms(kill, vec3, x, y, q, r, s, t);
                float[] u = new float[24];
                float[] v = new float[24];
                armourUniforms(kill, u, v);
                float w = kill.boxes[73] / 6.0F;
                WorldFx.drawInstanced(
                        "body3dparts",
                        2600,
                        kill.look.throughWalls(),
                        kill.texture(),
                        shader -> {
                            consumer.accept(shader);
                            shader.setUniform1i("uCount", 2600);
                            shader.setUniform4fv("uBC", x);
                            shader.setUniform4fv("uBX", y);
                            shader.setUniform4fv("uBY", q);
                            shader.setUniform4fv("uBZ", r);
                            shader.setUniform4fv("uBT", s);
                            shader.setUniform1fv("uBD", t);
                            shader.setUniform1f("uTexSize", kill.texSize());
                            shader.setUniform1f("uPx", w);
                            shader.setUniform4fv("uArmO", u);
                            shader.setUniform4fv("uArmI", v);
                        });
            }
        }
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static void drawSky(Body3dFx.Kill kill, Vec3 vec3, float f) {
        int i = kill.style - 6;
        float g = fallen(kill, f);
        float h = LIFE[kill.style];
        Vec3 vec31 = g == 0.0F ? vec3 : new Vec3(vec3.x, vec3.y + g, vec3.z);
        float j = (float) (kill.feet[0] - vec31.x);
        float k = (float) (kill.feet[1] - vec31.y);
        float l = (float) (kill.feet[2] - vec31.z);
        float[][] m = SkyLink.tint();
        float n = kill.look.opacity() * (i == 0 ? 1.0F - smooth(h - 0.6F, h, f) : 1.0F);

        try (SkyLink.Env env = SkyLink.env(5)) {
            Consumer<Shader> consumer =
                    shader -> {
                        env.set(shader);
                        shader.setUniform1i("uTex", 0);
                        shader.setUniform1i("uStyle", i);
                        shader.setUniform1f("uT", f);
                        shader.setUniform1f("uLife", h);
                        shader.setUniform1f("uSeed", kill.seed);
                        shader.setUniform1f("uTime", SkyLink.time());
                        shader.setUniform3f("uColor1", m[0][0], m[0][1], m[0][2]);
                        shader.setUniform3f("uColor2", m[1][0], m[1][1], m[1][2]);
                        shader.setUniform3f("uOrigin", j, k, l);
                        shader.setUniform1f("uHeight", kill.height);
                        shader.setUniform1f("uLight", kill.light);
                        shader.setUniform1f("uOpacity", n);
                        shader.setUniform4f(
                                "uPush", kill.push[0], kill.push[1], kill.push[2], kill.push[3]);
                    };
            if (kill.boxes != null && f < BODY_UNTIL[i]) {
                WorldFx.begin();
                emitBody(kill, vec31, true);
                WorldFx.flushTextured("skykill", false, true, kill.texture(), true, consumer);
            }

            if (kill.style == 7) {
                WorldFx.begin();
                pool(j, k + 0.03F, l, 3.4F, 1.0F);
                WorldFx.flush("skykill", false, consumer);
            }

            Matrix4f matrix4f = new Matrix4f();
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (kill.boxes != null
                    && !(f >= THREADS_UNTIL[i])
                    && renderTarget != null
                    && SkyShaderRenderer.projection(matrix4f)) {
                float o = Math.max(1.0F, Math.abs(matrix4f.m11()) * renderTarget.height * 0.5F);
                float[] p = new float[24];
                float[] q = new float[24];
                float[] r = new float[24];
                float[] s = new float[24];
                float[] t = new float[24];
                float[] u = new float[6];
                boxUniforms(kill, vec31, p, q, r, s, t, u);
                float[] v = new float[24];
                float[] w = new float[24];
                armourUniforms(kill, v, w);
                WorldFx.drawInstanced(
                        "skykillp",
                        THREADS[i],
                        false,
                        kill.texture(),
                        shader -> {
                            consumer.accept(shader);
                            shader.setUniform4fv("uBC", p);
                            shader.setUniform4fv("uBX", q);
                            shader.setUniform4fv("uBY", r);
                            shader.setUniform4fv("uBZ", s);
                            shader.setUniform4fv("uBT", t);
                            shader.setUniform1fv("uBD", u);
                            shader.setUniform1f("uTexSize", kill.texSize());
                            shader.setUniform1f("uPx", kill.boxes[73] / 6.0F);
                            shader.setUniform4fv("uArmO", v);
                            shader.setUniform4fv("uArmI", w);
                            shader.setUniform1f("uFocal", o);
                            shader.setUniform1f("uScale", 1.0F);
                        });
                return;
            }
        }
    }

    public static boolean skyKillsLive() {
        synchronized (kills) {
            long l = System.nanoTime();

            for (Body3dFx.Kill kill : (Iterable<Body3dFx.Kill>) kills) {
                if (kill.style >= 6 && (l - kill.t) / 1.0E9 < LIFE[kill.style]) {
                    return true;
                }
            }

            return false;
        }
    }

    static void waves(SkyFx.Scene scene, Vec3 vec3, Matrix4f matrix4f) {
        long l = System.nanoTime();
        synchronized (kills) {
            for (int i = kills.size() - 1; i >= 0; i--) {
                Body3dFx.Kill kill = (Body3dFx.Kill) kills.get(i);
                float f = (float) ((l - kill.t) / 1.0E9);
                float g = kill.look.scale();
                if (kill.style >= 6 && !(f >= LIFE[kill.style]) && !(g <= 0.001F)) {
                    float h = (float) (kill.feet[0] - vec3.x);
                    float j = (float) (kill.feet[1] - vec3.y) - fallen(kill, f);
                    float k = (float) (kill.feet[2] - vec3.z);
                    if (kill.style == 6) {
                        scene.wave(
                                h,
                                j + 0.1F,
                                k,
                                Math.max(0.0F, f - 0.45F) * 3.4F,
                                g * 0.62F * smooth(0.45F, 0.9F, f) * (1.0F - smooth(2.2F, 4.2F, f)),
                                g * 0.3F * smooth(0.3F, 1.0F, f) * (1.0F - smooth(1.6F, 3.2F, f)),
                                1.6F,
                                1.5F);
                    } else if (kill.style == 7) {
                        scene.wave(
                                h,
                                j + 0.1F,
                                k,
                                Math.max(0.0F, f - 1.5F) * 2.2F,
                                g * 0.6F * smooth(1.5F, 2.2F, f) * (1.0F - smooth(3.4F, 5.4F, f)),
                                g * 0.22F * smooth(0.4F, 1.4F, f) * (1.0F - smooth(3.6F, 5.4F, f)),
                                1.8F,
                                1.4F);
                    } else {
                        float m = f - 1.02F;
                        float n = kill.height * 0.58F;
                        boolean bl = m > 0.0F;
                        scene.wave(
                                h,
                                j + n,
                                k,
                                Math.max(0.0F, m) * 13.0F,
                                bl
                                        ? g
                                                * 1.35F
                                                * SkyFx.exp(-m * 1.5F)
                                                * (1.0F - smooth(1.2F, 1.95F, m))
                                        : 0.0F,
                                g
                                        * (bl
                                                ? 2.2F * SkyFx.exp(-m * 4.5F)
                                                : 0.25F * smooth(0.2F, 1.0F, f)),
                                bl ? 3.4F : 1.3F,
                                1.7F);
                        float[] o = SkyFx.onScreen(matrix4f, h, j + n, k);
                        if (o != null) {
                            if (scene.lens[3] == 0.0F) {
                                scene.lens[0] = o[0];
                                scene.lens[1] = o[1];
                                scene.lens[2] = 1.55F * o[2];
                                scene.lens[3] =
                                        g
                                                * 0.95F
                                                * (bl
                                                        ? Math.max(0.0F, 1.0F - m / 0.06F)
                                                        : (float)
                                                                Math.pow(
                                                                        smooth(0.08F, 1.0F, f),
                                                                        1.5));
                            }

                            if (bl) {
                                scene.shock(
                                        o[0],
                                        o[1],
                                        m * 7.5F * o[2],
                                        g * 0.13F * SkyFx.exp(-m * 2.7F) * smooth(0.0F, 0.03F, m));
                            }
                        }
                    }
                }
            }
        }
    }

    private static void boxUniforms(
            Body3dFx.Kill kill,
            Vec3 vec3,
            float[] f,
            float[] g,
            float[] h,
            float[] i,
            float[] j,
            float[] k) {
        byte b = 15;
        float[] l = new float[6];
        float m = 0.0F;

        for (int n = 0; n < 6; n++) {
            int[] o = kill.tex[n];
            l[n] = 2.0F * (o[4] * o[5] + o[6] * o[5] + o[4] * o[6]);
            m += l[n];
        }

        float t = 0.0F;

        for (int u = 0; u < 6; u++) {
            float[] p = kill.boxes;
            int q = u * b;
            int r = u * 4;
            t += l[u] / m;
            f[r] = (float) (p[q] - vec3.x);
            f[r + 1] = (float) (p[q + 1] - vec3.y);
            f[r + 2] = (float) (p[q + 2] - vec3.z);
            f[r + 3] = p[q + 12];
            g[r] = p[q + 3];
            g[r + 1] = p[q + 4];
            g[r + 2] = p[q + 5];
            g[r + 3] = p[q + 13];
            h[r] = p[q + 6];
            h[r + 1] = p[q + 7];
            h[r + 2] = p[q + 8];
            h[r + 3] = p[q + 14];
            i[r] = p[q + 9];
            i[r + 1] = p[q + 10];
            i[r + 2] = p[q + 11];
            i[r + 3] = u == 5 ? 1.0001F : t;
            int[] s = kill.tex[u];
            j[r] = s[0];
            j[r + 1] = s[1];
            j[r + 2] = s[4];
            j[r + 3] = s[5];
            k[u] = s[6];
        }
    }

    private static void armourUniforms(Body3dFx.Kill kill, float[] f, float[] g) {
        Arrays.fill(f, -1.0F);
        Arrays.fill(g, -1.0F);
        ArmourSnap.Atlas atlas = kill.atlas();
        if (atlas != null) {
            for (ArmourSnap.Piece piece : ArmourSnap.pieces()) {
                if (atlas.has[piece.slot()]) {
                    int[] i = ARM_OUTER[piece.part()];
                    float[] h =
                            i[0] == piece.slot()
                                    ? f
                                    : (i.length > 1 && i[1] == piece.slot() ? g : null);
                    if (h != null) {
                        int j = piece.part() * 4;
                        int[] k = ArmourSnap.SLOT_ORIGIN[piece.slot()];
                        h[j] = k[0] + piece.u();
                        h[j + 1] = k[1] + piece.v();
                        h[j + 2] = piece.inflate();
                        h[j + 3] = piece.mirror() ? 1.0F : 0.0F;
                    }
                }
            }
        }
    }

    private static void emitBody(Body3dFx.Kill kill, Vec3 vec3, boolean bl) {
        byte b = 15;
        float[] f = kill.boxes;
        float g = f[4 * b + 13] / 6.0F;
        float h = kill.texSize();

        for (int i = 0; i < 6; i++) {
            int j = i * b;
            int[] k = kill.tex[i];

            for (int l = 0; l < 2; l++) {
                float m = l == 0 ? 0.0F : (i == 0 ? 0.5F : 0.25F) * g;
                cuboid(
                        f[j] - vec3.x,
                        f[j + 1] - vec3.y,
                        f[j + 2] - vec3.z,
                        new float[] {f[j + 3], f[j + 4], f[j + 5]},
                        new float[] {f[j + 6], f[j + 7], f[j + 8]},
                        new float[] {f[j + 9], f[j + 10], f[j + 11]},
                        f[j + 12] + m,
                        f[j + 13] + m,
                        f[j + 14] + m,
                        l == 0 ? k[0] : k[2],
                        l == 0 ? k[1] : k[3],
                        k[4],
                        k[5],
                        k[6],
                        h,
                        false,
                        0.0F,
                        !bl ? 1 : (i == 0 ? 5 : 8));
            }
        }

        ArmourSnap.Atlas atlas = kill.atlas();
        if (atlas != null) {
            for (ArmourSnap.Piece piece : ArmourSnap.pieces()) {
                if (atlas.has[piece.slot()]) {
                    int n = piece.part() * b;
                    float o = piece.inflate() * g;
                    int[] p = ArmourSnap.SLOT_ORIGIN[piece.slot()];
                    cuboid(
                            f[n] - vec3.x,
                            f[n + 1] - vec3.y,
                            f[n + 2] - vec3.z,
                            new float[] {f[n + 3], f[n + 4], f[n + 5]},
                            new float[] {f[n + 6], f[n + 7], f[n + 8]},
                            new float[] {f[n + 9], f[n + 10], f[n + 11]},
                            f[n + 12] + o,
                            f[n + 13] + o,
                            f[n + 14] + o,
                            p[0] + piece.u(),
                            p[1] + piece.v(),
                            piece.dx(),
                            piece.dy(),
                            piece.dz(),
                            h,
                            piece.mirror(),
                            bl ? 0.0F : (atlas.glint[piece.slot()] ? 1.0F : 0.0F),
                            !bl ? 1 : (piece.part() == 0 ? 5 : 8));
                }
            }
        }
    }

    private static void cuboid(
            double d,
            double e,
            double f,
            float[] g,
            float[] h,
            float[] i,
            float j,
            float k,
            float l,
            int m,
            int n,
            int o,
            int p,
            int q,
            float r,
            boolean bl,
            float s,
            int t) {
        float[] u = new float[3];
        float[] v = new float[2];

        for (int w = 0; w < 6; w++) {
            float[] x =
                    switch (w) {
                        case 0 -> neg(i);
                        case 1 -> i;
                        case 2 -> neg(g);
                        case 3 -> g;
                        case 4 -> neg(h);
                        default -> h;
                    };
            int y = t > 1 ? 2 : 1;
            int z = w < 4 ? t : y;

            for (int ba = 0; ba < y * z; ba++) {
                for (float[] bb : ST) {
                    ArmourSnap.faceMap(
                            w, (ba % y + bb[0]) / y, (ba / y + bb[1]) / z, m, n, o, p, q, bl, u, v);
                    float bc = (float) (d + g[0] * j * u[0] + h[0] * k * u[1] + i[0] * l * u[2]);
                    float bd = (float) (e + g[1] * j * u[0] + h[1] * k * u[1] + i[1] * l * u[2]);
                    float be = (float) (f + g[2] * j * u[0] + h[2] * k * u[1] + i[2] * l * u[2]);
                    WorldFx.vertex(
                            bc,
                            bd,
                            be,
                            v[0] / r,
                            v[1] / r,
                            x[0] * 0.5F + 0.5F,
                            x[1] * 0.5F + 0.5F,
                            x[2] * 0.5F + 0.5F,
                            1.0F,
                            0.0F,
                            s);
                }
            }
        }
    }

    static void facePoint(
            int i, float f, float g, int j, int k, int l, int m, int n, float[] h, float[] o) {
        switch (i) {
            case 0:
                h[0] = -1.0F + 2.0F * f;
                h[1] = -1.0F + 2.0F * g;
                h[2] = -1.0F;
                o[0] = j + n + f * l;
                o[1] = k + n + g * m;
                break;
            case 1:
                h[0] = 1.0F - 2.0F * f;
                h[1] = -1.0F + 2.0F * g;
                h[2] = 1.0F;
                o[0] = j + 2 * n + l + f * l;
                o[1] = k + n + g * m;
                break;
            case 2:
                h[0] = -1.0F;
                h[1] = -1.0F + 2.0F * g;
                h[2] = 1.0F - 2.0F * f;
                o[0] = j + f * n;
                o[1] = k + n + g * m;
                break;
            case 3:
                h[0] = 1.0F;
                h[1] = -1.0F + 2.0F * g;
                h[2] = -1.0F + 2.0F * f;
                o[0] = j + n + l + f * n;
                o[1] = k + n + g * m;
                break;
            case 4:
                h[0] = -1.0F + 2.0F * f;
                h[1] = -1.0F;
                h[2] = 1.0F - 2.0F * g;
                o[0] = j + n + f * l;
                o[1] = k + g * n;
                break;
            default:
                h[0] = -1.0F + 2.0F * f;
                h[1] = 1.0F;
                h[2] = -1.0F + 2.0F * g;
                o[0] = j + n + l + f * l;
                o[1] = k + g * n;
        }
    }

    private static void cylinder(float f, float g, float h, float i, float j) {
        byte b = 24;

        for (int k = 0; k < b; k++) {
            double d = k * Math.PI * 2.0 / b;
            double e = (k + 1) * Math.PI * 2.0 / b;
            float l = (float) Math.cos(d);
            float m = (float) Math.sin(d);
            float n = (float) Math.cos(e);
            float o = (float) Math.sin(e);
            float[][] p =
                    new float[][] {
                        {l, m, 0.0F},
                        {n, o, 0.0F},
                        {n, o, 1.0F},
                        {l, m, 0.0F},
                        {n, o, 1.0F},
                        {l, m, 1.0F}
                    };

            for (float[] q : p) {
                WorldFx.vertex(
                        f + q[0] * i,
                        g + q[2] * j,
                        h + q[1] * i,
                        (float) k / b,
                        q[2],
                        q[0] * 0.5F + 0.5F,
                        0.5F,
                        q[1] * 0.5F + 0.5F,
                        1.0F,
                        1.0F,
                        0.0F);
            }
        }
    }

    private static void pool(float f, float g, float h, float i) {
        pool(f, g, h, i, 2.0F);
    }

    private static void pool(float f, float g, float h, float i, float j) {
        float k = i * 0.5F;
        float[][] l =
                new float[][] {
                    {-1.0F, -1.0F},
                    {1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, 1.0F}
                };

        for (float[] m : l) {
            WorldFx.vertex(
                    f + m[0] * k, g, h + m[1] * k, m[0], m[1], 0.5F, 1.0F, 0.5F, 1.0F, j, 0.0F);
        }
    }

    private static float[] neg(float[] f) {
        return new float[] {-f[0], -f[1], -f[2]};
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private record Kill(
            float[] boxes,
            int[][] tex,
            int skin,
            double[] feet,
            float height,
            float width,
            float light,
            long t,
            int style,
            float seed,
            Body3dFx.Look look,
            float[] push,
            int texture,
            float texSize,
            ArmourSnap.Atlas atlas,
            float drop) {}

    public record Look(
            float scale,
            float opacity,
            boolean throughWalls,
            boolean natural,
            float[] c1,
            float[] c2) {}
}
