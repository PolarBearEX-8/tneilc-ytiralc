package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.render.worldfx.TotemFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class TotemPop extends ModuleBase {
    public static TotemPop INSTANCE;
    private static final List<TotemPop.Pop> pops = new ArrayList<>();
    private final WorldRenderEvent.Listener listener = this::onWorldRender;
    private static final float[] AX_R = new float[3];
    private static final float[] AX_U = new float[3];
    private static final float[] AX_F = new float[3];

    public TotemPop() {
        super("Totem Pop", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(this.listener);
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean hideVanillaParticles() {
        return active() && (Boolean) INSTANCE.getSetting("Hide Vanilla Particles", true);
    }

    public static void onPop(Entity entity) {
        if (active() && entity != null) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = entity == minecraft.player;
            if (!bl || (Boolean) INSTANCE.getSetting("Self", true)) {
                if (bl || (Boolean) INSTANCE.getSetting("Others", true)) {
                    synchronized (pops) {
                        if (pops.size() > 24) {
                            pops.remove(0);
                        }

                        float[] f = new float[90];
                        if (!PoseCapture.body(entity, f)) {
                            f = null;
                        }

                        pops.add(
                                new TotemPop.Pop(
                                        new WeakReference<>(entity),
                                        entity.getX(),
                                        entity.getY(),
                                        entity.getZ(),
                                        entity.getBbHeight(),
                                        System.nanoTime(),
                                        (float) Math.random() * 100.0F,
                                        bl,
                                        f));
                    }
                }
            }
        }
    }

    @Override
    public void onDisable() {
        synchronized (pops) {
            pops.clear();
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            synchronized (pops) {
                if (!pops.isEmpty()) {
                    Minecraft minecraft = Minecraft.getInstance();
                    int i = TotemFx.style((String) this.getSetting("Style", "Reform"));
                    float g = clamp((Float) this.getSetting("Duration", 1.0F), 0.4F, 2.5F);
                    float h = TotemFx.LIFE[i] * g;
                    long l = System.nanoTime();
                    pops.removeIf(pop1 -> (float) (l - pop1.start()) / 1.0E9F > h);
                    if (!pops.isEmpty()) {
                        boolean bl =
                                minecraft.options.getCameraType().isFirstPerson()
                                        && !Freecam.isActive();
                        float j = clamp((Float) this.getSetting("Size", 1.0F), 0.4F, 2.5F);
                        float k = clamp((Float) this.getSetting("Opacity", 1.0F), 0.1F, 1.0F);
                        int m;
                        int n;
                        switch ((String) this.getSetting("Color Mode", "Totem")) {
                            case "Theme":
                                m = ThemeColors.getAccentRgb();
                                n = ThemeColors.getAccent2Rgb();
                                break;
                            case "Custom":
                                m =
                                        ThemeColors.resolveRgb(
                                                        this.getSetting("Color", "#FFD34D"),
                                                        16765773,
                                                        false)
                                                & 16777215;
                                n =
                                        ThemeColors.resolveRgb(
                                                        this.getSetting("Second Color", "#6EE06A"),
                                                        7266410,
                                                        true)
                                                & 16777215;
                                break;
                            default:
                                m = 16765773;
                                n = 7266410;
                        }

                        float[] w = rgb(m);
                        float[] x = rgb(n);
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        WorldFx.axes(AX_R, AX_U, AX_F);
                        WorldFx.begin();
                        boolean bl1 = i == 6;
                        if (bl1) {
                            GlowBoxes.begin();
                        }

                        for (TotemPop.Pop pop : (Iterable<TotemPop.Pop>) pops) {
                            float o = k * (pop.self() && bl ? 0.45F : 1.0F);
                            Entity entity = (Entity) pop.who().get();
                            double d = pop.x();
                            double e = pop.y();
                            double p = pop.z();
                            if (!bl1
                                    && entity != null
                                    && entity.isAlive()
                                    && entity.level() == minecraft.level) {
                                d = entity.xOld + (entity.getX() - entity.xOld) * f;
                                e = entity.yOld + (entity.getY() - entity.yOld) * f;
                                p = entity.zOld + (entity.getZ() - entity.zOld) * f;
                            }

                            float q = (float) (l - pop.start()) / 1.0E9F / g;
                            TotemFx.setBody(null);
                            float[] r = pop.pose();
                            if (bl1 && r != null) {
                                byte b = 15;
                                float[] s = new float[r.length];
                                System.arraycopy(r, 0, s, 0, r.length);

                                for (int t = 0; t < 6; t++) {
                                    s[t * b] = s[t * b] - (float) vec3.x;
                                    s[t * b + 1] = s[t * b + 1] - (float) vec3.y;
                                    s[t * b + 2] = s[t * b + 2] - (float) vec3.z;
                                }

                                TotemFx.setBody(s);
                                if ((Boolean) this.getSetting("Body Glow", true)) {
                                    float z =
                                            smooth(0.95F, 1.2F, q)
                                                    * (1.0F - smooth(1.6F, 2.1F, q))
                                                    * 0.6F
                                                    * o;
                                    if (z > 0.01F) {
                                        for (int u = 0; u < 6; u++) {
                                            int v = u * b;
                                            GlowBoxes.obb(
                                                    s[v],
                                                    s[v + 1],
                                                    s[v + 2],
                                                    s[v + 3],
                                                    s[v + 4],
                                                    s[v + 5],
                                                    s[v + 6],
                                                    s[v + 7],
                                                    s[v + 8],
                                                    s[v + 9],
                                                    s[v + 10],
                                                    s[v + 11],
                                                    s[v + 12] + 0.01F,
                                                    s[v + 13] + 0.01F,
                                                    s[v + 14] + 0.01F,
                                                    m & 16777215,
                                                    z,
                                                    false);
                                        }
                                    }
                                }
                            }

                            TotemFx.build(
                                    WorldFx::vertex,
                                    i,
                                    (float) (d - vec3.x),
                                    (float) (e - vec3.y),
                                    (float) (p - vec3.z),
                                    pop.height(),
                                    q,
                                    pop.seed(),
                                    j,
                                    w,
                                    x,
                                    AX_R,
                                    AX_U,
                                    o);
                        }

                        TotemFx.setBody(null);
                        float y = (float) (l % 3600000000000L) / 1.0E9F;
                        WorldFx.flush(
                                "totemfx",
                                (Boolean) this.getSetting("Through Walls", false),
                                shader -> shader.setUniform1f("uTime", y));
                        if (bl1 && !GlowBoxes.isEmpty()) {
                            GlowBoxes.draw(new GlowBoxes.Style(12.0F, 1.0F, 0.1F, false));
                        }
                    }
                }
            }
        }
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        plan.flush("totemfx", (Boolean) this.getSetting("Through Walls", false), false);
    }

    private record Pop(
            WeakReference<Entity> who,
            double x,
            double y,
            double z,
            float height,
            long start,
            float seed,
            boolean self,
            float[] pose) {}
}
