package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.world.GrassField;
import dev.clarity.render.world.Ripples;
import dev.clarity.render.world.WorldWave;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class World extends ModuleBase {
    public static World INSTANCE;
    private final long start = System.nanoTime();
    private final Matrix4f vp = new Matrix4f();
    private double windDir = 0.6;
    private double windK = 0.7;
    private float ws;
    private float wx = 1.0F;
    private float wz;
    private float gust;
    private double frameT;
    private double windAt = -1.0;
    private boolean grassOn;
    private boolean replace;
    private boolean windDone;
    private final float[] lastWind = new float[2];
    private double lastT;
    private final Map<Integer, double[]> lastIn = new HashMap<>();
    public static final int MAX_WAKES = 48;

    public World() {
        super("World", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        WorldWave.off();
        GrassField.clear();
        Ripples.clear();
        this.lastIn.clear();
    }

    private float f(String string, float f, float g, float h) {
        return Math.max(g, Math.min(h, (Float) this.getSetting(string, f)));
    }

    private boolean b(String string, boolean bl) {
        return (Boolean) this.getSetting(string, bl);
    }

    private double seconds() {
        return (System.nanoTime() - this.start) / 1.0E9;
    }

    public static void beforeTerrain() {
        World world = INSTANCE;
        if (world != null) {
            if (world.isEnabled() && !Unload.isUnloaded()) {
                try {
                    world.wind();
                } catch (Throwable throwable) {
                    WorldWave.off();
                }
            } else {
                WorldWave.off();
            }
        }
    }

    public static void beforeComposite(float f) {
        World world = INSTANCE;
        if (world != null) {
            if (world.isEnabled() && !Unload.isUnloaded()) {
                try {
                    if (!world.windDone) {
                        world.wind();
                    }

                    world.windDone = false;
                    world.frame();
                } catch (Throwable throwable) {
                    WorldWave.off();
                }
            } else {
                WorldWave.off();
            }
        }
    }

    private void wind() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if (clientLevel != null && minecraft.player != null) {
            double d = this.seconds();
            double[] e = this.b("Follow Weather Wind", true) ? Weather.windNow() : null;
            double f = e != null ? e[0] : Math.toRadians(this.f("Wind Direction", 35.0F, 0.0F, 360.0F));
            double g = this.f("Wind", 0.5F, 0.0F, 2.0F);
            double h = e != null ? Math.min(1.4, e[1] * 0.6) * (g / 0.5) : g;
            double i =
                    this.windAt < 0.0
                            ? 1.0
                            : 1.0 - Math.exp(-Math.max(0.0, Math.min(0.5, d - this.windAt)) * 1.2);
            this.windAt = d;
            double j = Math.atan2(Math.sin(f - this.windDir), Math.cos(f - this.windDir));
            this.windDir += j * i;
            this.windK = this.windK + (h - this.windK) * i;
            double k = 0.82 + 0.12 * Math.sin(d * 0.21) + 0.06 * Math.sin(d * 0.053 + 1.3);
            this.ws = (float) (this.windK * k);
            this.wx = (float) Math.cos(this.windDir);
            this.wz = (float) Math.sin(this.windDir);
            this.gust = this.f("Gusts", 0.45F, 0.0F, 1.0F);
            this.frameT = d;
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            boolean bl = SkyShaderRenderer.levelViewProjection(this.vp);
            this.grassOn = this.b("Real Grass", true) && bl && GrassField.canDraw();
            this.replace = this.grassOn && WorldWave.available();
            float[] l = this.replace ? GrassField.ring(this.grassDistance()) : null;
            boolean bl1 = this.b("Swaying Leaves", true);
            boolean bl2 = this.b("Swaying Plants", true);
            boolean bl3 = this.b("Water Waves", true);
            boolean bl4 = (bl1 || bl2 || bl3 || l != null) && bl;
            if (bl4) {
                WorldWave.update(
                        true,
                        d,
                        this.ws,
                        this.gust,
                        this.wx,
                        this.wz,
                        bl1 ? this.f("Leaf Sway", 0.7F, 0.0F, 2.0F) : 0.0F,
                        bl2 ? this.f("Plant Sway", 0.75F, 0.0F, 2.0F) : 0.0F,
                        bl3 ? this.f("Wave Height", 1.0F, 0.0F, 2.0F) : 0.0F,
                        l != null ? l[0] : 0.0F,
                        l != null ? l[1] : 0.0F,
                        this.vp,
                        vec3.x,
                        vec3.y,
                        vec3.z);
            } else {
                WorldWave.off();
            }

            this.windDone = true;
        } else {
            WorldWave.off();
            this.grassOn = false;
        }
    }

    private float grassDistance() {
        return this.f("Grass Distance", 32.0F, 12.0F, 64.0F);
    }

    private void frame() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        if (clientLevel != null && minecraft.player != null) {
            double d = this.frameT;
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            if (this.grassOn) {
                float[] f = CosmeticRender.sun();
                GrassField.render(
                        this.grassDistance(),
                        this.f("Grass Density", 1.0F, 0.25F, 2.0F),
                        this.f("Grass Height", 1.0F, 0.5F, 1.6F),
                        this.b("Meadow", false),
                        this.replace,
                        d,
                        this.wx,
                        this.wz,
                        this.ws,
                        this.gust,
                        f,
                        CosmeticRender.day());
            } else if (!this.b("Real Grass", true)) {
                GrassField.clear();
            }

            if (this.b("Water Detail", true)) {
                GpuFx.tickHeightmap();
                if (this.b("Wakes", true)) {
                    this.wakes(clientLevel, vec3, d);
                }
            }

            this.lastWind[0] = this.wx * this.ws;
            this.lastWind[1] = this.wz * this.ws;
            this.lastT = d;
        }
    }

    public static boolean waterActive() {
        World world = INSTANCE;
        return world != null && world.isEnabled() && world.b("Water Detail", true);
    }

    public static int waterSteps() {
        World world = INSTANCE;
        if (world == null) {
            return 0;
        }

        return switch ((String) world.getSetting("Water Reflections", "Medium")) {
            case "Off" -> 0;
            case "Low" -> 16;
            case "High" -> 40;
            default -> 24;
        };
    }

    public static float[] waterState() {
        World world = INSTANCE;
        return world == null
                ? new float[4]
                : new float[] {
                    world.f("Water Detail Strength", 1.0F, 0.0F, 1.5F),
                    world.lastWind[0],
                    world.lastWind[1],
                    (float) (world.lastT % 3600.0)
                };
    }

    private void wakes(ClientLevel clientLevel, Vec3 vec3, double d) {
        for (Entity entity : clientLevel.entitiesForRendering()) {
            double e = entity.getX() - vec3.x;
            double f = entity.getZ() - vec3.z;
            if (!(e * e + f * f > 3136.0)) {
                boolean bl = entity.isInWater() && (!entity.isUnderWater() || entity.isSwimming());
                double[] g = (double[]) this.lastIn.get(entity.getId());
                double h = bl ? surfaceY(clientLevel, entity) : Double.NaN;
                if (bl && Double.isNaN(h)) {
                    bl = false;
                }

                if (bl) {
                    Vec3 vec31 = entity.getDeltaMovement();
                    double i = Math.hypot(vec31.x, vec31.z) * 20.0;
                    if (g == null) {
                        this.lastIn.put(
                                entity.getId(),
                                new double[] {entity.getX(), entity.getZ(), d, 1.0});
                    } else if (g[3] == 0.0) {
                        float k =
                                (float)
                                        Math.max(
                                                0.35,
                                                Math.min(
                                                        1.8,
                                                        -vec31.y * 3.0
                                                                + entity.getBbWidth() * 0.4));
                        Ripples.add(entity.getX(), h, entity.getZ(), k);
                        this.lastIn.put(
                                entity.getId(),
                                new double[] {entity.getX(), entity.getZ(), d, 1.0});
                    } else if (Math.hypot(entity.getX() - g[0], entity.getZ() - g[1]) > 0.32
                            || d - g[2] > 0.9 && i > 0.05) {
                        float j =
                                (float) Math.max(0.08, Math.min(0.75, 0.1 + i * 0.12))
                                        * Math.min(1.5F, 0.6F + entity.getBbWidth());
                        Ripples.add(entity.getX(), h, entity.getZ(), j);
                        this.lastIn.put(
                                entity.getId(),
                                new double[] {entity.getX(), entity.getZ(), d, 1.0});
                    }
                } else if (g != null && g[3] != 0.0) {
                    this.lastIn.put(
                            entity.getId(), new double[] {entity.getX(), entity.getZ(), d, 0.0});
                } else if (g == null) {
                    this.lastIn.put(
                            entity.getId(), new double[] {entity.getX(), entity.getZ(), d, 0.0});
                }
            }
        }

        if (this.lastIn.size() > 512) {
            this.lastIn.clear();
        }
    }

    private static double surfaceY(ClientLevel clientLevel, Entity entity) {
        try {
            MutableBlockPos mutableBlockPos = new MutableBlockPos();
            int i = (int) Math.floor(entity.getX());
            int j = (int) Math.floor(entity.getZ());
            int k = (int) Math.floor(entity.getY());

            for (int l = k - 1; l <= k + 3; l++) {
                mutableBlockPos.set(i, l, j);
                FluidState fluidState = clientLevel.getFluidState(mutableBlockPos);
                if (!fluidState.isEmpty()) {
                    mutableBlockPos.set(i, l + 1, j);
                    if (clientLevel.getFluidState(mutableBlockPos).isEmpty()) {
                        mutableBlockPos.set(i, l, j);
                        double d = l + fluidState.getHeight(clientLevel, mutableBlockPos);
                        return !(d - entity.getY() > entity.getBbHeight() + 0.3)
                                        && !(d < entity.getY() - 0.5)
                                ? d
                                : Double.NaN;
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return Double.NaN;
    }

    public static int wakeData(float[] f, float[] g) {
        return Ripples.data(f, g);
    }
}
