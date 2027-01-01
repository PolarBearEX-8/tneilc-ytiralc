package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.ImageParticles;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.render.worldfx.ShapeFx;
import dev.clarity.render.worldfx.SkyFx;
import dev.clarity.render.worldfx.VolFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HitParticles extends ModuleBase {
    private final Random random = new Random();
    private final List<HitParticles.Hit> hits = new ArrayList<>();
    private final float[] box = new float[6];
    private final float[] params = new float[4];
    private final float[] extra = new float[4];
    private final float[] parts = new float[90];
    private final float[] bodyU = new float[72];
    private final float[] bMin = new float[3];
    private final float[] bMax = new float[3];
    private final float[] hit0 = new float[3];
    private static boolean spawningOwn;
    private final List<HitParticles.Ring> rings = new ArrayList<>();
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    public static HitParticles INSTANCE;

    public static boolean noHurtFlash() {
        HitParticles hitParticles = INSTANCE;
        return hitParticles != null
                && hitParticles.isEnabled()
                && (Boolean) hitParticles.getSetting("Hide Hurt Flash", false);
    }

    public static boolean hideVanilla() {
        HitParticles hitParticles = INSTANCE;
        return hitParticles != null
                && hitParticles.isEnabled()
                && (Boolean) hitParticles.getSetting("Hide Vanilla Particles", true)
                && !spawningOwn;
    }

    public HitParticles() {
        super("Hit Particles", "Visual");
        INSTANCE = this;
        PerAttackEvents.register(this::onAttack);
        this.registerListener();
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.rings.clear();
        this.hits.clear();
        SkyFx.clearHits();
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

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            Entity entity = eventStartAttack.getTarget();
            if (entity != null) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level != null) {
                    this.spawnHitEffect(minecraft, entity);
                    String string = (String) this.getSetting("Particle", "Crit");
                    if ("None".equals(string)) {
                        if ((Boolean) this.getSetting("Ring", false)) {
                            this.rings.add(
                                    new HitParticles.Ring(
                                            new Vec3(entity.getX(), entity.getY(), entity.getZ()),
                                            System.nanoTime()));
                        }
                    } else {
                        int i = GpuFx.hitStyle(string);
                        if (i >= 0) {
                            float u = (Float) this.getSetting("Spread", 0.3F);
                            GpuFx.addBurst(
                                    i,
                                    entity.getX(),
                                    entity.getY() + entity.getBbHeight() * 0.5,
                                    entity.getZ(),
                                    0.55F + u);
                            if ((Boolean) this.getSetting("Ring", false)) {
                                this.rings.add(
                                        new HitParticles.Ring(
                                                new Vec3(
                                                        entity.getX(),
                                                        entity.getY(),
                                                        entity.getZ()),
                                                System.nanoTime()));
                            }
                        } else {
                            int j = (Integer) this.getSetting("Count", 10);
                            float f = (Float) this.getSetting("Spread", 0.3F);
                            float g =
                                    Math.max(
                                            0.5F,
                                            Math.min(
                                                    3.0F,
                                                    (Float) this.getSetting("Size", 1.0F)));
                            int k =
                                    ThemeColors.resolveRgb(
                                            this.getSetting("Colour", "#FF0000"), 16711680, false);
                            String string1 = (String) this.getSetting("Second Particle", "None");
                            String string2 = ImageParticles.textureFor(string);
                            String string3 = ImageParticles.textureFor(string1);
                            ParticleOptions particleOptions =
                                    string2 == null ? resolveParticle(string, k, g) : null;
                            if (string2 != null || particleOptions != null) {
                                ParticleOptions particleOptions1 =
                                        string3 == null ? resolveParticle(string1, k, g) : null;
                                boolean bl = string3 != null || particleOptions1 != null;
                                int l =
                                        ThemeColors.resolveRgb(
                                                        this.getSetting("Image Colour", "#FFFFFF"),
                                                        16777215,
                                                        false)
                                                & 16777215;
                                double d = entity.getX();
                                double e = entity.getY() + entity.getBbHeight() * 0.5;
                                double h = entity.getZ();
                                double m = (f + 0.2) * g;

                                for (int n = 0; n < j; n++) {
                                    double o = (this.random.nextDouble() - 0.5) * f * 2.0;
                                    double p = (this.random.nextDouble() - 0.5) * f * 2.0;
                                    double q = (this.random.nextDouble() - 0.5) * f * 2.0;
                                    double r = (this.random.nextDouble() - 0.5) * 0.3 * m;
                                    double s = this.random.nextDouble() * 0.2 * m;
                                    double t = (this.random.nextDouble() - 0.5) * 0.3 * m;
                                    boolean bl1 = bl && (n & 1) == 1;
                                    String string4 = bl1 ? string3 : string2;
                                    if (string4 != null) {
                                        ImageParticles.spawn(
                                                string4,
                                                d + o,
                                                e + p,
                                                h + q,
                                                r * 20.0,
                                                s * 20.0 + 0.4,
                                                t * 20.0,
                                                0.45F + this.random.nextFloat() * 0.35F,
                                                0.22F * g * (0.7F + this.random.nextFloat() * 0.6F),
                                                3.0F,
                                                l,
                                                false);
                                    } else {
                                        ParticleOptions particleOptions2 =
                                                bl1 ? particleOptions1 : particleOptions;
                                        spawningOwn = true;

                                        try {
                                            minecraft.level.addParticle(
                                                    particleOptions2, d + o, e + p, h + q, r, s, t);
                                        } finally {
                                            spawningOwn = false;
                                        }
                                    }
                                }

                                if ((Boolean) this.getSetting("Ring", false)) {
                                    this.rings.add(
                                            new HitParticles.Ring(
                                                    new Vec3(
                                                            entity.getX(),
                                                            entity.getY(),
                                                            entity.getZ()),
                                                    System.nanoTime()));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void spawnHitEffect(Minecraft minecraft, Entity entity) {
        int i = VolFx.hitStyle((String) this.getSetting("Hit Effect", "None"));
        int j = SkyFx.hitStyle((String) this.getSetting("Hit Effect", "None"));
        if ((i >= 0 || j >= 0) && minecraft.player != null) {
            boolean bl =
                    minecraft.player.fallDistance > 0.0
                            && !minecraft.player.onGround()
                            && !minecraft.player.isInWater()
                            && !minecraft.player.isPassenger();
            if (!(Boolean) this.getSetting("Effect Only Crits", false) || bl) {
                Vec3 vec3 = minecraft.player.getEyePosition();
                float f = entity.getBbHeight();
                float g = entity.getBbWidth();
                Vec3 vec31 = minecraft.player.getViewVector(1.0F);
                AABB aABB = entity.getBoundingBox();
                Vec3 vec32 = (Vec3) aABB.clip(vec3, vec3.add(vec31.scale(8.0))).orElse(null);
                if (vec32 == null) {
                    Vec3 vec33 = aABB.getCenter();
                    double d = Math.max(0.0, vec33.subtract(vec3).dot(vec31));
                    Vec3 vec34 = vec3.add(vec31.scale(d));
                    vec32 =
                            new Vec3(
                                    Nums.clamp(vec34.x, aABB.minX, aABB.maxX),
                                    Nums.clamp(vec34.y, aABB.minY, aABB.maxY),
                                    Nums.clamp(vec34.z, aABB.minZ, aABB.maxZ));
                }

                double q = vec32.x - vec3.x;
                double e = vec32.z - vec3.z;
                double h = Math.sqrt(q * q + e * e);
                if (h < 1.0E-4) {
                    q = -Math.sin(Math.toRadians(minecraft.player.getYRot()));
                    e = Math.cos(Math.toRadians(minecraft.player.getYRot()));
                    h = 1.0;
                }

                if (j >= 0) {
                    SkyFx.hit(
                            j,
                            entity,
                            vec32,
                            (float) (q / h),
                            (float) (e / h),
                            Math.max(0.4F, Math.min(2.5F, (Float) this.getSetting("Effect Size", 1.0F))),
                            Math.max(0.1F, Math.min(1.0F, (Float) this.getSetting("Effect Opacity", 1.0F)))
                                    * (bl ? 1.25F : 1.0F));
                } else {
                    float k =
                            (float) Math.max(f * 0.05, Math.min(f * 0.97, vec32.y - entity.getY()));
                    double l =
                            (vec32.x - entity.getX()) * (e / h)
                                    - (vec32.z - entity.getZ()) * (q / h);
                    float[] m = null;
                    if (PoseCapture.body(entity, this.parts)) {
                        byte b = 15;
                        double n = vec32.x - this.parts[b];
                        double o = vec32.y - this.parts[b + 1];
                        double p = vec32.z - this.parts[b + 2];
                        if (n * n + o * o + p * p < 9.0) {
                            m =
                                    new float[] {
                                        (float)
                                                (n * this.parts[b + 3]
                                                        + o * this.parts[b + 4]
                                                        + p * this.parts[b + 5]),
                                        (float)
                                                (n * this.parts[b + 6]
                                                        + o * this.parts[b + 7]
                                                        + p * this.parts[b + 8]),
                                        (float)
                                                (n * this.parts[b + 9]
                                                        + o * this.parts[b + 10]
                                                        + p * this.parts[b + 11])
                                    };
                        }
                    }

                    if (this.hits.size() > 16) {
                        this.hits.remove(0);
                    }

                    this.hits.add(
                            new HitParticles.Hit(
                                    new WeakReference<>(entity),
                                    entity.getX(),
                                    entity.getY(),
                                    entity.getZ(),
                                    g,
                                    f,
                                    k / f,
                                    (float) l,
                                    m,
                                    (float) (q / h),
                                    (float) (e / h),
                                    entity instanceof Player,
                                    System.nanoTime(),
                                    this.random.nextFloat(),
                                    bl));
                }
            }
        }
    }

    private void renderHitEffects(float f) {
        if (!this.hits.isEmpty()) {
            int i = VolFx.hitStyle((String) this.getSetting("Hit Effect", "None"));
            long l = System.nanoTime();
            if (i < 0) {
                this.hits.clear();
            } else {
                float g = VolFx.HIT_SECONDS[i];
                this.hits.removeIf(hit1 -> (l - hit1.time()) / 1.0E9 > g);
                if (!this.hits.isEmpty()) {
                    float[] h =
                            CosmeticRender.rgb(
                                    ThemeColors.resolveRgb(
                                                    this.getSetting("Effect Color", "#FF3B3B"),
                                                    16726843,
                                                    false)
                                            & 16777215);
                    float[] j =
                            CosmeticRender.rgb(
                                    ThemeColors.resolveRgb(
                                                    this.getSetting("Effect Second Color", "#FFD36B"),
                                                    16765803,
                                                    true)
                                            & 16777215);
                    float k =
                            Math.max(0.4F, Math.min(2.5F, (Float) this.getSetting("Effect Size", 1.0F)));
                    float m =
                            Math.max(0.1F, Math.min(1.0F, (Float) this.getSetting("Effect Opacity", 1.0F)));
                    boolean bl = (Boolean) this.getSetting("Effect Through Walls", false);

                    for (HitParticles.Hit hit : (Iterable<HitParticles.Hit>) this.hits) {
                        float n = (float) (l - hit.time()) / 1.0E9F;
                        Entity entity = (Entity) hit.target().get();
                        double d = hit.x();
                        double e = hit.y();
                        double o = hit.z();
                        float p = 0.0F;
                        float q = hit.w();
                        float r = hit.h();
                        boolean bl1 = entity != null && !entity.isRemoved();
                        if (bl1) {
                            d = Mth.lerp(f, entity.xOld, entity.getX());
                            e = Mth.lerp(f, entity.yOld, entity.getY());
                            o = Mth.lerp(f, entity.zOld, entity.getZ());
                            p =
                                    entity instanceof LivingEntity livingEntity
                                            ? Mth.rotLerp(
                                                    f,
                                                    livingEntity.yBodyRotO,
                                                    livingEntity.yBodyRot)
                                            : entity.getYRot();
                            q = entity.getBbWidth();
                            r = entity.getBbHeight();
                        }

                        Attach.Frame frame =
                                Attach.FEET.frame(Attach.Subject.standing(d, e, o, p, r));
                        float s = (float) (hit.dx() * frame.rx + hit.dz() * frame.rz);
                        float t = (float) (hit.dx() * frame.fx + hit.dz() * frame.fz);
                        float u = q / k;
                        float v = r / k;
                        boolean bl2 =
                                bl1
                                        && hit.torso() != null
                                        && this.posedBody(entity, frame, k, d, e, o, hit);
                        this.params[0] = v;
                        this.params[1] = u;
                        this.params[2] = hit.frac() * v;
                        this.params[3] = bl2 ? 2.0F : (hit.player() ? 1.0F : 0.0F);
                        if (!bl2) {
                            float w = -t;
                            float x = s;
                            float y = (float) Math.sqrt(w * w + x * x) + 1.0E-6F;
                            float z =
                                    Math.max(
                                                    -0.5F,
                                                    Math.min(
                                                            0.5F,
                                                            hit.side() / Math.max(0.2F, hit.w())))
                                            * u;
                            this.hit0[0] = w / y * z;
                            this.hit0[1] = this.params[2];
                            this.hit0[2] = x / y * z;
                        }

                        this.extra[0] = Math.min(1.0F, n / g);
                        this.extra[1] = hit.seed();
                        this.extra[2] = s;
                        this.extra[3] = t;
                        float ba = m * (hit.crit() ? 1.0F : 0.9F);
                        float[] bb = bl2 ? this.boundBox(this.box) : VolFx.hitBox(u, v, this.box);
                        float[] bc = (float[]) this.hit0.clone();
                        CosmeticRender.sdf(
                                "volhit",
                                i,
                                bb,
                                frame,
                                k,
                                h,
                                j,
                                this.params,
                                this.extra,
                                ba,
                                bl,
                                n,
                                shader -> {
                                    shader.setUniform3f("uHit0", bc[0], bc[1], bc[2]);
                                    if (bl2) {
                                        shader.setUniform4fv("uBody", this.bodyU);
                                        shader.setUniform3f(
                                                "uBMin", this.bMin[0], this.bMin[1], this.bMin[2]);
                                        shader.setUniform3f(
                                                "uBMax", this.bMax[0], this.bMax[1], this.bMax[2]);
                                    }
                                });
                    }
                }
            }
        }
    }

    private boolean posedBody(
            Entity entity,
            Attach.Frame frame,
            float f,
            double d,
            double e,
            double g,
            HitParticles.Hit hit) {
        if (!PoseCapture.body(entity, this.parts)) {
            return false;
        }

        byte b = 15;
        double h = this.parts[b] - d;
        double i = this.parts[b + 1] - e;
        double j = this.parts[b + 2] - g;
        if (h * h + i * i + j * j > 9.0) {
            return false;
        }

        this.bMin[0] = this.bMin[1] = this.bMin[2] = 1.0E9F;
        this.bMax[0] = this.bMax[1] = this.bMax[2] = -1.0E9F;

        for (int k = 0; k < 6; k++) {
            int l = k * b;
            int m = k * 12;
            float[] n =
                    local(
                            frame,
                            this.parts[l] - d,
                            this.parts[l + 1] - e,
                            this.parts[l + 2] - g,
                            f);
            float[] o = local(frame, this.parts[l + 3], this.parts[l + 4], this.parts[l + 5], 1.0F);
            float[] p = local(frame, this.parts[l + 6], this.parts[l + 7], this.parts[l + 8], 1.0F);
            float[] q =
                    local(frame, this.parts[l + 9], this.parts[l + 10], this.parts[l + 11], 1.0F);
            float r = this.parts[l + 12] / f;
            float s = this.parts[l + 13] / f;
            float t = this.parts[l + 14] / f;
            this.bodyU[m] = n[0];
            this.bodyU[m + 1] = n[1];
            this.bodyU[m + 2] = n[2];
            this.bodyU[m + 3] = r;
            this.bodyU[m + 4] = o[0];
            this.bodyU[m + 5] = o[1];
            this.bodyU[m + 6] = o[2];
            this.bodyU[m + 7] = s;
            this.bodyU[m + 8] = p[0];
            this.bodyU[m + 9] = p[1];
            this.bodyU[m + 10] = p[2];
            this.bodyU[m + 11] = t;

            for (int u = 0; u < 3; u++) {
                float v = Math.abs(o[u]) * r + Math.abs(p[u]) * s + Math.abs(q[u]) * t;
                this.bMin[u] = Math.min(this.bMin[u], n[u] - v);
                this.bMax[u] = Math.max(this.bMax[u], n[u] + v);
            }
        }

        byte c = b;
        float[] w = hit.torso();
        double x = this.parts[c];
        double y = this.parts[c + 1];
        double z = this.parts[c + 2];
        if (w != null) {
            x += this.parts[c + 3] * w[0] + this.parts[c + 6] * w[1] + this.parts[c + 9] * w[2];
            y += this.parts[c + 4] * w[0] + this.parts[c + 7] * w[1] + this.parts[c + 10] * w[2];
            z += this.parts[c + 5] * w[0] + this.parts[c + 8] * w[1] + this.parts[c + 11] * w[2];
        }

        float[] ba = local(frame, x - d, y - e, z - g, f);
        this.hit0[0] = ba[0];
        this.hit0[1] = ba[1];
        this.hit0[2] = ba[2];
        return true;
    }

    private static float[] local(Attach.Frame frame, double d, double e, double f, float g) {
        return new float[] {
            (float) ((d * frame.rx + e * frame.ry + f * frame.rz) / g),
            (float) ((d * frame.ux + e * frame.uy + f * frame.uz) / g),
            (float) ((d * frame.fx + e * frame.fy + f * frame.fz) / g)
        };
    }

    private float[] boundBox(float[] f) {
        for (int i = 0; i < 3; i++) {
            f[i] = (this.bMin[i] + this.bMax[i]) * 0.5F;
            f[i + 3] = (this.bMax[i] - this.bMin[i]) * 0.5F + (i == 1 ? 0.9F : 1.1F);
        }

        return f;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            this.renderHitEffects(f);
            if (GpuFx.hasBursts()) {
                int i = GpuFx.hitStyle((String) this.getSetting("Particle", "Crit"));
                if (i >= 0) {
                    int j =
                            ThemeColors.resolveRgb(
                                            this.getSetting("Colour", "#FF0000"), 16711680, false)
                                    & 16777215;
                    int k =
                            ThemeColors.resolveRgb(
                                            this.getSetting("Second Colour", "#FFD36B"), 16765803, true)
                                    & 16777215;
                    GpuFx.renderBursts(
                            i,
                            (Integer) this.getSetting("Count", 10) * 2,
                            Math.max(
                                    0.5F, Math.min(3.0F, (Float) this.getSetting("Size", 1.0F))),
                            ShapeFx.rgb(j),
                            ShapeFx.rgb(k),
                            (Boolean) this.getSetting("Natural Colors", true),
                            (Boolean) this.getSetting("Through Walls", false));
                }
            }

            if (!this.rings.isEmpty()) {
                double p = ((Float) this.getSetting("Ring TTL", 0.6F)).floatValue();
                double q = ((Float) this.getSetting("Ring Speed", 7.0F)).floatValue();
                double d = ((Float) this.getSetting("Ring Radius", 2.5F)).floatValue();
                int l = (Integer) this.getSetting("Ring Points", 40);
                boolean bl = (Boolean) this.getSetting("Ring Through Walls", true);
                int m = ThemeColors.resolveRgb(this.getSetting("Ring Color", ""), -50373, false);
                long n = System.nanoTime();
                this.rings.removeIf(ring1 -> (n - ring1.time()) / 1.0E9 > p);

                for (HitParticles.Ring ring : (Iterable<HitParticles.Ring>) this.rings) {
                    double e = (n - ring.time()) / 1.0E9;
                    double g = q * e;
                    if (!(g > d)) {
                        float h = (float) (1.0 - g / d);
                        int o = Math.round(h * 220.0F) << 24 | m & 16777215;
                        ClarityRenderUtils.drawGroundRing(poseStack, ring.origin(), g, o, bl, l);
                    }
                }
            }
        }
    }

    private static ParticleOptions resolveParticle(String string, int i, float f) {
        if (string != null && !"None".equalsIgnoreCase(string)) {
            switch (string) {
                case "Enchanted":
                    return ParticleTypes.ENCHANTED_HIT;
                case "Enchant":
                    return ParticleTypes.ENCHANT;
                case "Flame":
                    return ParticleTypes.FLAME;
                case "Soul Flame":
                    return ParticleTypes.SOUL_FIRE_FLAME;
                case "Heart":
                    return ParticleTypes.HEART;
                case "Smoke":
                    return ParticleTypes.SMOKE;
                case "Large Smoke":
                    return ParticleTypes.LARGE_SMOKE;
                case "Cloud":
                    return ParticleTypes.CLOUD;
                case "Electric":
                    return ParticleTypes.ELECTRIC_SPARK;
                case "Lava":
                    return ParticleTypes.LAVA;
                case "Snowflake":
                    return ParticleTypes.SNOWFLAKE;
                case "Totem":
                    return ParticleTypes.TOTEM_OF_UNDYING;
                case "Note":
                    return ParticleTypes.NOTE;
                case "Dust":
                    return new DustParticleOptions(i & 16777215, f);
                case "Crit":
                default:
                    return ParticleTypes.CRIT;
            }
        } else {
            return null;
        }
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        int i = VolFx.hitStyle((String) this.getSetting("Hit Effect", "None"));
        if (i >= 0) {
            plan.sdf("volhit", i, (Boolean) this.getSetting("Effect Through Walls", false));
        }

        switch (SkyFx.hitStyle((String) this.getSetting("Hit Effect", "None"))) {
            case 0:
                plan.program("skylink", "scene");
                break;
            case 1:
                plan.program("skylink", "scene");
                plan.program("worldfx", "skythread");
                plan.program("worldfx", "skycut");
        }

        String string = (String) this.getSetting("Particle", "Crit");
        if (GpuFx.hitStyle(string) >= 0) {
            plan.instanced("burst", (Boolean) this.getSetting("Through Walls", false));
        }

        plan.texture(ImageParticles.textureFor(string));
        plan.texture(ImageParticles.textureFor((String) this.getSetting("Second Particle", "None")));
    }

    private record Hit(
            WeakReference<Entity> target,
            double x,
            double y,
            double z,
            float w,
            float h,
            float frac,
            float side,
            float[] torso,
            float dx,
            float dz,
            boolean player,
            long time,
            float seed,
            boolean crit) {}

    private record Ring(Vec3 origin, long time) {}
}
