package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ConfigMigrate;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.Body3dFx;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.KillCredit;
import dev.clarity.render.worldfx.StatueFx;
import dev.clarity.render.worldfx.VolFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class KillEffect extends ModuleBase {
    public static KillEffect INSTANCE;
    private static final int MAX_ACTIVE = 6;
    private final Map<Integer, Float> lastHealth = new HashMap<>();
    private final ArrayDeque<KillEffect.Active> active = new ArrayDeque<>();
    private Object lastLevel = null;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private final float[] box = new float[6];
    private final float[] params = new float[4];
    private final float[] extra = new float[4];

    public KillEffect() {
        super("Kill Effect", "Visual");
        ConfigMigrate.value("Kill Effect", "Effect", KillEffect::map);
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }

        KillCredit.init();
    }

    private String effectName() {
        return map((String) this.getSetting("Effect", "Soul"));
    }

    static String map(String string) {
        return switch (string) {
            case "Soul Ascend", "Soul Leave", "Phoenix", "Glitch", "Melt" ->
                    "Soul";
            case "Shockwave", "Supernova", "Crystal Burst", "Overload", "Freeze Shatter", "Wireframe Scan" ->
                    "Nova";
            case "Lightning Strike", "Thunderbolt" ->
                    "Lightning";
            case "Event Horizon", "Implode" ->
                    "Black Hole";
            case "Light Pillar" -> "Ascend";
            case "Rend", "Reaper's Descent" ->
                    "Reaper";
            case "Cleave", "Frenzy" ->
                    "Slam";
            default -> string;
        };
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
        Body3dFx.clear();
        GoreFx.clear();
        StatueFx.clear();
        this.lastHealth.clear();
        this.active.clear();
        this.lastLevel = null;
    }

    private void registerListener() {
        if (!this.listenerRegistered) {
            this.listenerRegistered = true;
            WorldRenderEvent.register(this.renderListener);
        }
    }

    private void unregisterListener() {
        if (this.listenerRegistered) {
            this.listenerRegistered = false;
            WorldRenderEvent.unregister(this.renderListener);
        }
    }

    @Override
    public void onTick() {
        GoreFx.tick();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            if (minecraft.level != this.lastLevel) {
                this.lastLevel = minecraft.level;
                this.lastHealth.clear();
                this.active.clear();
                GoreFx.clear();
                KillCredit.clear();
            }

            double d = ((Float) this.getSetting("Max Distance", 0.0F)).floatValue();
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            this.lastHealth
                    .keySet()
                    .removeIf(integer -> minecraft.level.getEntity(integer) == null);

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity livingEntity) {
                    float f = livingEntity.getHealth();
                    Float float1 = this.lastHealth.put(livingEntity.getId(), f);
                    if (float1 != null
                            && float1 > 0.0F
                            && f <= 0.0F
                            && (!(d > 0.5) || !(vec3.distanceTo(livingEntity.position()) > d))) {
                        this.spawn(livingEntity);
                    }
                }
            }
        }
    }

    private void spawn(LivingEntity livingEntity) {
        String string = this.effectName();
        KillCredit.Credit credit = KillCredit.of(livingEntity);
        int i = StatueFx.style(string);
        if (i >= 0) {
            if (StatueFx.start(livingEntity, i, credit)) {
                return;
            }

            string = "Nova";
        }

        int j = GoreFx.kind(string);
        if (j >= 0) {
            if (this.spawnGore(livingEntity, j, credit)) {
                return;
            }

            string = "Nova";
        }

        int k = Body3dFx.style(string);
        if (k >= 0) {
            if (this.spawnBody(livingEntity, k, credit)) {
                return;
            }
            string =
                    switch (k) {
                        case 0 -> "Ascend";
                        default -> "Soul";
                        case 2, 3 -> "Nova";
                        case 5 -> "Black Hole";
                    };
        }

        int l = VolFx.index(VolFx.KILLS, string);
        if (l < 0) {
            l = 0;
        }

        KillEffect.Active activex = new KillEffect.Active();
        Vec3 vec3 = livingEntity.position();
        activex.style = l;
        activex.x = vec3.x;
        activex.y = vec3.y;
        activex.z = vec3.z;
        activex.width = livingEntity.getBbWidth();
        activex.height = livingEntity.getBbHeight();
        activex.startNanos = System.nanoTime();
        activex.seed =
                (float) (livingEntity.getId() * 2654435761L + activex.startNanos / 1000000L & 1023L)
                        / 1023.0F;
        if (this.active.size() >= 6) {
            this.active.pollFirst();
        }

        this.active.addLast(activex);
    }

    private boolean spawnGore(LivingEntity livingEntity, int i, KillCredit.Credit credit) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean bl =
                credit != null
                        && minecraft.player != null
                        && minecraft.player.distanceTo(livingEntity) < 12.0F
                        && minecraft.player.isAlive();
        boolean bl1 = (Boolean) this.getSetting("Natural Colors", true);
        int j =
                ThemeColors.resolveRgb(this.getSetting("Blood Color", "#7A0A0F"), -8779249, false)
                        & 16777215;
        int k =
                bl1
                        ? 10390783
                        : ThemeColors.resolveRgb(this.getSetting("Color", ""), -4197377, false)
                                & 16777215;
        float f = Math.max(0.0F, Math.min(1.5F, (Float) this.getSetting("Blood", 1.0F)));
        return GoreFx.start(
                livingEntity,
                i,
                new GoreFx.Look(
                        f,
                        CosmeticRender.rgb(j),
                        (Boolean) this.getSetting("Stains", true),
                        CosmeticRender.rgb(k),
                        (Boolean) this.getSetting("Cutscene Camera", true),
                        (Boolean) this.getSetting("Skip When Hit", true)),
                bl);
    }

    private boolean spawnBody(LivingEntity livingEntity, int i, KillCredit.Credit credit) {
        boolean bl = Body3dFx.isSky(i);
        float f =
                bl
                        ? Math.max(0.0F, (Float) this.getSetting("World Reaction", 1.0F))
                        : Math.max(0.1F, (Float) this.getSetting("Scale", 1.0F));
        float g = bl ? 1.0F : clamp01((Float) this.getSetting("Opacity", 0.9F));
        boolean bl1 = (Boolean) this.getSetting("Through Walls", true);
        boolean bl2 = (Boolean) this.getSetting("Natural Colors", true);
        int j = ThemeColors.resolveRgb(this.getSetting("Color", ""), -4197377, false) & 16777215;
        int k = ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -9455361, true) & 16777215;
        float[] h =
                credit == null
                        ? null
                        : new float[] {
                            (float) credit.dx(),
                            (float) credit.dy(),
                            (float) credit.dz(),
                            credit.push()
                        };
        return Body3dFx.start(
                livingEntity,
                i,
                new Body3dFx.Look(f, g, bl1, bl2, CosmeticRender.rgb(j), CosmeticRender.rgb(k)),
                h);
    }

    private void onWorldRender(PoseStack poseStack, float v) {
        if (!this.isEnabled()) {
            this.unregisterListener();
        } else if (!this.active.isEmpty()) {
            float f = Math.max(0.1F, (Float) this.getSetting("Scale", 1.0F));
            float g = clamp01((Float) this.getSetting("Opacity", 0.9F));
            float h = Math.max(0.1F, (Float) this.getSetting("Speed", 1.0F));
            boolean bl = (Boolean) this.getSetting("Through Walls", true);
            boolean bl1 = (Boolean) this.getSetting("Natural Colors", true);
            int i =
                    ThemeColors.resolveRgb(this.getSetting("Color", ""), -4197377, false)
                            & 16777215;
            int j =
                    ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -9455361, true)
                            & 16777215;
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float k = this.active.size() <= 2 ? 1.0F : (float) Math.sqrt(2.0 / this.active.size());
            long l = System.nanoTime();
            Iterator<KillEffect.Active> iterator = this.active.iterator();

            while (iterator.hasNext()) {
                KillEffect.Active activex = (KillEffect.Active) iterator.next();
                float m = VolFx.KILL_SECONDS[activex.style] / h;
                float n = (float) (l - activex.startNanos) / 1.0E9F;
                float o = n / m;
                if (o >= 1.0F) {
                    iterator.remove();
                } else {
                    float p = activex.width / f;
                    float q = activex.height / f;
                    float[] r = VolFx.killBox(activex.style, p, q, this.box);
                    this.params[0] = q;
                    this.params[1] = p;
                    this.params[2] = 0.0F;
                    this.params[3] = 0.0F;
                    this.extra[0] = o;
                    this.extra[1] = activex.seed;
                    this.extra[2] = 0.0F;
                    this.extra[3] = 0.0F;
                    int s = bl1 ? VolFx.KILL_COLORS[activex.style][0] : i;
                    int t = bl1 ? VolFx.KILL_COLORS[activex.style][1] : j;
                    float u = Math.max(0.5F, stepScale(r, activex, f, vec3) * k);
                    Attach.Frame frame =
                            new Attach.Frame(
                                    activex.x, activex.y, activex.z, 1.0, 0.0, 0.0, 0.0, 1.0, 0.0,
                                    0.0, 0.0, 1.0);
                    CosmeticRender.sdf(
                            "volkill",
                            activex.style,
                            r,
                            frame,
                            f,
                            CosmeticRender.rgb(s),
                            CosmeticRender.rgb(t),
                            this.params,
                            this.extra,
                            g,
                            bl,
                            n,
                            shader -> shader.setUniform1f("uStepScale", u));
                }
            }
        }
    }

    private static float stepScale(float[] f, KillEffect.Active active, float g, Vec3 vec3) {
        float h = f[3] * g;
        float i = f[4] * g;
        float j = f[5] * g;
        float k = (float) Math.sqrt(h * h + i * i + j * j);
        double d = active.x - vec3.x;
        double e = active.y + f[1] * g - vec3.y;
        double l = active.z - vec3.z;
        float m = (float) Math.max(0.75, Math.sqrt(d * d + e * e + l * l));
        float n = k / m / 0.75F;
        float o = 1.0F / (1.0F + 0.5F * n * n);
        return o < 0.6F ? 0.6F : (o > 1.0F ? 1.0F : o);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        String string = this.effectName();
        boolean bl = (Boolean) this.getSetting("Through Walls", true);
        if (StatueFx.style(string) >= 0) {
            plan.flush("statue", false, true);
        } else if (GoreFx.kind(string) >= 0) {
            plan.flush("gore", false, true);
        } else if (Body3dFx.isSky(Body3dFx.style(string))) {
            plan.program("worldfx", "skykill");
            plan.program("worldfx", "skykillp");
        } else if (Body3dFx.style(string) >= 0) {
            plan.flush("body3d", false, true);
            plan.instanced("body3dparts", bl);
        } else {
            plan.sdf("volkill", Math.max(0, VolFx.index(VolFx.KILLS, string)), bl);
        }
    }

    private static final class Active {
        int style;
        double x;
        double y;
        double z;
        float width;
        float height;
        float seed;
        long startNanos;
    }
}
