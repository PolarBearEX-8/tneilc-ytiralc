package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.ImageParticles;
import dev.clarity.render.worldfx.AmbientFx;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class Particles extends ModuleBase {
    public static Particles INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private final long startNanos = System.nanoTime();
    private double clock = 0.0;
    private long lastNanos = 0L;
    private final Map<Long, Integer> heights = new HashMap<>();
    private long heightsAt = 0L;

    public Particles() {
        super("Particles", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            WorldRenderEvent.register(this.renderListener);
        }
    }

    @Override
    public void onEnable() {
        WorldRenderEvent.register(this.renderListener);
    }

    @Override
    public void onDisable() {
        WorldRenderEvent.unregister(this.renderListener);
        AmbientFx.clear();
    }

    private void renderAmbient(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            long l = System.nanoTime();
            double d = this.lastNanos == 0L ? 0.0 : Math.min(0.1, (l - this.lastNanos) / 1.0E9);
            this.lastNanos = l;
            if (l - this.heightsAt > 2000000000L) {
                this.heights.clear();
                this.heightsAt = l;
            }

            Vec3 vec3 = minecraft.player.position();
            AmbientFx.update(
                    i,
                    (Integer) this.getSetting("Amount", 18),
                    ((Float) this.getSetting("Area", 18.0F)).floatValue(),
                    ((Float) this.getSetting("Speed", 1.0F)).floatValue(),
                    d,
                    vec3.x,
                    vec3.y,
                    vec3.z,
                    (e, o) -> {
                        int p = (int) Math.floor(e);
                        int q = (int) Math.floor(o);
                        long r = (long) p << 32 ^ q & 4294967295L;
                        Integer integer = (Integer) this.heights.get(r);
                        if (integer == null) {
                            integer = minecraft.level.getHeight(Types.MOTION_BLOCKING, p, q);
                            this.heights.put(r, integer);
                        }

                        return integer.intValue();
                    });
            float[] f;
            float[] g;
            if ((Boolean) this.getSetting("Natural Colors", true)) {
                int[] j = AmbientFx.NATURAL[i];
                f = rgb(j[0]);
                g = rgb(j[1]);
            } else {
                f =
                        rgb(
                                ThemeColors.resolveRgb(
                                                this.getSetting("Colour", "#8FD3FF"), 9425919, false)
                                        & 16777215);
                g =
                        rgb(
                                ThemeColors.resolveRgb(
                                                this.getSetting("Second Colour", "#FF9AE6"),
                                                16751334,
                                                true)
                                        & 16777215);
            }

            Vec3 vec31 = ClarityRenderUtils.getCameraPos();
            float[] h = new float[3];
            float[] k = new float[3];
            float[] m = new float[3];
            WorldFx.axes(h, k, m);
            WorldFx.begin();
            AmbientFx.build(
                    WorldFx::vertex,
                    vec31.x,
                    vec31.y,
                    vec31.z,
                    h,
                    k,
                    (Float) this.getSetting("Particle Size", 1.0F),
                    (Float) this.getSetting("Trail Length", 1.0F),
                    Math.max(0.05F, Math.min(1.0F, (Float) this.getSetting("Opacity", 1.0F))),
                    f,
                    g);
            float n = AmbientFx.clock();
            WorldFx.flush(
                    "ambientfx",
                    (Boolean) this.getSetting("Through Walls", false),
                    shader -> shader.setUniform1f("uTime", n));
        }
    }

    private void onWorldRender(PoseStack poseStack, float g) {
        if (this.isEnabled()) {
            int i = AmbientFx.style((String) this.getSetting("Particle", "Snowflake"));
            if (i >= 0) {
                this.renderAmbient(i);
            } else {
                int j = GpuFx.skyStyle((String) this.getSetting("Particle", "Snowflake"));
                if (j >= 0) {
                    long l = System.nanoTime();
                    double d =
                            this.lastNanos == 0L
                                    ? 0.0
                                    : Math.min(0.1, (l - this.lastNanos) / 1.0E9);
                    this.lastNanos = l;
                    this.clock = (this.clock + d) % 3600.0;
                    float f = (Float) this.getSetting("Fall Speed", 0.05F);
                    int k =
                            ThemeColors.resolveRgb(
                                            this.getSetting("Colour", "#8FD3FF"), 9425919, false)
                                    & 16777215;
                    int m =
                            ThemeColors.resolveRgb(
                                            this.getSetting("Second Colour", "#FF9AE6"), 16751334, true)
                                    & 16777215;
                    GpuFx.sky(
                            j,
                            Math.max(
                                    100,
                                    Math.min(12000, (Integer) this.getSetting("Density", 2500))),
                            (Float) this.getSetting("Radius", 24.0F),
                            (Float) this.getSetting("Height", 8.0F),
                            f / 0.05F,
                            (Float) this.getSetting("Particle Size", 1.0F),
                            rgb(k),
                            rgb(m),
                            (Boolean) this.getSetting("Natural Colors", true),
                            Math.max(
                                    0.05F,
                                    Math.min(1.0F, (Float) this.getSetting("Opacity", 1.0F))),
                            (Boolean) this.getSetting("Land On Blocks", true),
                            (float) this.clock);
                }
            }
        }
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            String string = (String) this.getSetting("Particle", "Snowflake");
            if (AmbientFx.style(string) < 0) {
                if (GpuFx.skyStyle(string) >= 0) {
                    if ((Boolean) this.getSetting("Land On Blocks", true)) {
                        GpuFx.tickHeightmap();
                    }
                } else {
                    String string1 = ImageParticles.textureFor(string);
                    ParticleOptions particleOptions =
                            string1 == null ? this.resolveParticle() : null;
                    if (string1 != null || particleOptions != null) {
                        int i = (Integer) this.getSetting("Rate", 4);
                        float f = (Float) this.getSetting("Radius", 24.0F);
                        float g = (Float) this.getSetting("Height", 8.0F);
                        float h = (Float) this.getSetting("Fall Speed", 0.05F);
                        double d = minecraft.player.getX();
                        double e = minecraft.player.getY();
                        double j = minecraft.player.getZ();
                        float k = (Float) this.getSetting("Image Size", 0.18F);
                        int l =
                                ThemeColors.resolveRgb(
                                                this.getSetting("Image Colour", "#FFFFFF"),
                                                16777215,
                                                false)
                                        & 16777215;
                        float m =
                                (float)
                                        Math.max(
                                                0.5,
                                                Math.min(
                                                        10.0,
                                                        (g + 1.0) / Math.max(0.01, h * 20.0)));

                        for (int n = 0; n < i; n++) {
                            double o = (Math.random() - 0.5) * 2.0 * f;
                            double p = (Math.random() - 0.5) * 2.0 * f;
                            double q = e + Math.random() * g;
                            if (string1 != null) {
                                double r = 0.25;
                                ImageParticles.spawn(
                                        string1,
                                        d + o,
                                        q,
                                        j + p,
                                        (Math.random() - 0.5) * r,
                                        -h * 20.0,
                                        (Math.random() - 0.5) * r,
                                        m,
                                        k * (0.7F + (float) Math.random() * 0.6F),
                                        0.0F,
                                        l,
                                        true);
                            } else {
                                minecraft.level.addParticle(
                                        particleOptions, d + o, q, j + p, 0.0, -h, 0.0);
                            }
                        }
                    }
                }
            }
        }
    }

    private ParticleOptions resolveParticle() {
        return switch ((String) this.getSetting("Particle", "Snowflake")) {
            case "Dust" ->
                    ParticleTypes.CRIT;
            case "Flame" ->
                    ParticleTypes.FLAME;
            case "Soul Flame" ->
                    ParticleTypes.SOUL_FIRE_FLAME;
            case "Heart" ->
                    ParticleTypes.HEART;
            case "Cloud" ->
                    ParticleTypes.CLOUD;
            case "Electric" ->
                    ParticleTypes.ELECTRIC_SPARK;
            case "Lava" ->
                    ParticleTypes.LAVA;
            case "Note" ->
                    ParticleTypes.NOTE;
            case "Totem" ->
                    ParticleTypes.TOTEM_OF_UNDYING;
            case "End Rod" ->
                    ParticleTypes.END_ROD;
            case "None" -> null;
            default -> ParticleTypes.SNOWFLAKE;
        };
    }
}
