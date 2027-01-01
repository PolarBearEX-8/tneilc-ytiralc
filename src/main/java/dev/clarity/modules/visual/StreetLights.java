package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class StreetLights extends ModuleBase {
    public static StreetLights INSTANCE;
    public static final int MAX_LAMPS = 64;
    public static final int TEX_W = 8;
    private final float[] tex = new float[2048];
    private final float[] airRect = new float[256];
    private final float[] lightRect = new float[256];
    private final ArrayList<StreetLights.Lamp> shown = new ArrayList<>();
    private int lampCount = 0;
    private float reach = 0.0F;
    private double builtX = Double.NaN;
    private double builtZ = Double.NaN;
    private long builtAt = 0L;
    private String builtSig = "";
    private final ArrayList<StreetLights.Lamp> world = new ArrayList<>();
    private final HashMap<Long, StreetLights.Lamp> lamps = new HashMap<>();
    private final MutableBlockPos probe = new MutableBlockPos();
    private int tickNo = 0;
    private float lastTime = Float.NaN;
    private static float master = 0.0F;
    private static long masterAt = 0L;
    private static final double VOID = Double.NEGATIVE_INFINITY;
    private float aspect = 1.0F;
    private int visible = 0;
    private final float[] cx = new float[8];
    private final float[] cy = new float[8];
    private final float[] cw = new float[8];

    public StreetLights() {
        super("Street Lights", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        StreetLights streetLights = INSTANCE;
        return streetLights != null && (streetLights.isEnabled() || master > 0.001F);
    }

    public static float master() {
        StreetLights streetLights = INSTANCE;
        long l = System.nanoTime();
        float f = masterAt == 0L ? 0.0F : Math.min(0.1F, (float) (l - masterAt) / 1.0E9F);
        masterAt = l;
        float g = streetLights != null && streetLights.isEnabled() ? 1.0F : 0.0F;
        float h = f / 1.2F;
        master = master + Math.max(-h, Math.min(h, g - master));
        return smooth(0.0F, 1.0F, master);
    }

    private float f(String string, float f, float g, float h) {
        float i = (Float) this.getSetting(string, f);
        return Float.isNaN(i) ? f : Math.max(g, Math.min(h, i));
    }

    private boolean b(String string, boolean bl) {
        return (Boolean) this.getSetting(string, bl);
    }

    private String s(String string, String string1) {
        return (String) this.getSetting(string, string1);
    }

    public float spacing() {
        return this.f("Spacing", 16.0F, 6.0F, 48.0F);
    }

    public int maxLamps() {
        return Math.round(this.f("Max Lamps", 32.0F, 4.0F, 64.0F));
    }

    public float range() {
        return this.f("Range", 96.0F, 24.0F, 160.0F);
    }

    public String layout() {
        return this.s("Layout", "Scattered");
    }

    public float density() {
        return this.f("Density", 1.0F, 0.1F, 1.0F);
    }

    public float poleHeight() {
        return this.f("Pole Height", 5.5F, 3.0F, 10.0F);
    }

    public float armLength() {
        return this.f("Arm Length", 1.4F, 0.0F, 3.0F);
    }

    public String poleStyle() {
        return this.s("Pole Style", "Modern");
    }

    public float brightness() {
        return this.f("Brightness", 1.2F, 0.0F, 4.0F);
    }

    public float radius() {
        return this.f("Light Radius", 14.0F, 4.0F, 30.0F);
    }

    public float coneAngle() {
        return this.f("Cone Angle", 55.0F, 15.0F, 85.0F);
    }

    public float softness() {
        return this.f("Edge Softness", 0.5F, 0.0F, 1.0F);
    }

    public String lightColor() {
        return this.s("Light Color", "Sodium");
    }

    public float colorVariation() {
        return this.f("Color Variation", 0.25F, 0.0F, 1.0F);
    }

    public float darkness() {
        return this.f("Darkness", 0.85F, 0.0F, 1.0F);
    }

    public boolean followDay() {
        return this.b("Follow Day Cycle", false);
    }

    public boolean darkenSky() {
        return this.b("Darken Sky", true);
    }

    public float skyDarkness() {
        return this.f("Sky Darkness", 0.9F, 0.0F, 1.0F);
    }

    public boolean keepBright() {
        return this.b("Keep Bright Blocks", false);
    }

    public boolean beams() {
        return this.b("Light Beams", true);
    }

    public float beamStrength() {
        return this.f("Beam Strength", 1.0F, 0.0F, 3.0F);
    }

    public float dust() {
        return this.f("Dust In Beams", 0.6F, 0.0F, 1.0F);
    }

    public float fogBoost() {
        return this.f("Fog Boost", 1.0F, 0.0F, 2.0F);
    }

    public boolean glare() {
        return this.b("Glare", true);
    }

    public float glareSize() {
        return this.f("Glare Size", 1.0F, 0.2F, 3.0F);
    }

    public float streaks() {
        return this.f("Lens Streaks", 0.5F, 0.0F, 1.5F);
    }

    public float flicker() {
        return this.f("Flicker", 0.15F, 0.0F, 1.0F);
    }

    public float broken() {
        return this.f("Broken Lamps", 0.05F, 0.0F, 0.5F);
    }

    public float wetReflections() {
        return this.f("Wet Reflections", 1.0F, 0.0F, 2.0F);
    }

    public float[] lightRgb() {
        int i =
                switch (this.lightColor()) {
                    case "Warm White" ->
                            16767400;
                    case "Cool LED" ->
                            14477567;
                    case "Neon" ->
                            ThemeColors.getAccentRgb();
                    case "Custom" ->
                            ThemeColors.parseHexRgb(this.getSetting("Custom Color", "#FFB25E"), 16757342);
                    default -> 16755021;
                };
        return new float[] {
            lin((i >> 16 & 0xFF) / 255.0F), lin((i >> 8 & 0xFF) / 255.0F), lin((i & 0xFF) / 255.0F)
        };
    }

    public float[] moonRgb() {
        int i = ThemeColors.parseHexRgb(this.getSetting("Moonlight Color", "#5A6E9C"), 5926556);
        return new float[] {
            lin((i >> 16 & 0xFF) / 255.0F), lin((i >> 8 & 0xFF) / 255.0F), lin((i & 0xFF) / 255.0F)
        };
    }

    public int palette() {
        return "Neon".equals(this.lightColor()) ? 1 : 0;
    }

    public int styleIndex() {
        return switch (this.poleStyle()) {
            case "Classic" -> 1;
            case "Twin" -> 2;
            case "Hidden" -> 3;
            default -> 0;
        };
    }

    public int lampCount() {
        return active() ? this.lampCount : 0;
    }

    public float reach() {
        return this.reach;
    }

    public float[] airRects() {
        return this.airRect;
    }

    public float[] lightRects() {
        return this.lightRect;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            GpuFx.tickHeightmap();
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float f = this.spacing();
            float g = this.range();
            String string6 = this.layout();
            float h = this.density();
            String string5 = String.valueOf(String.valueOf(minecraft.level.dimension()));
            String string4 = String.valueOf(h);
            String string3 = String.valueOf(string6);
            String string2 = String.valueOf(g);
            String string1 = String.valueOf(f);
            String string =
                    string1 + "|" + string2 + "|" + string3 + "|" + string4 + "|"
                            + string5;
            long l = System.nanoTime();
            boolean bl =
                    Double.isNaN(this.builtX)
                            || Math.abs(vec3.x - this.builtX) > this.spacing() * 0.5
                            || Math.abs(vec3.z - this.builtZ) > this.spacing() * 0.5;
            if (!string.equals(this.builtSig)) {
                this.lamps.clear();
            }

            if (bl || !string.equals(this.builtSig) || l - this.builtAt > 3000000000L) {
                this.rebuild(minecraft, vec3);
                this.builtX = vec3.x;
                this.builtZ = vec3.z;
                this.builtSig = string;
                this.builtAt = l;
            }

            this.checkBlocks(minecraft);
            this.cull(vec3);
        } else {
            this.lampCount = 0;
        }
    }

    private void rebuild(Minecraft minecraft, Vec3 vec3) {
        this.world.clear();
        float f = this.spacing();
        float g = this.range() + this.radius();
        String string = this.layout();
        float h = this.density();
        int i = (int) Math.floor((vec3.x - g) / f);
        int j = (int) Math.floor((vec3.x + g) / f);
        int k = (int) Math.floor((vec3.z - g) / f);
        int l = (int) Math.floor((vec3.z + g) / f);

        for (int m = k; m <= l; m++) {
            for (int n = i; n <= j; n++) {
                double d = hash(n, m, 1);
                double e = hash(n, m, 2);
                double o = hash(n, m, 3);
                if (!(o > h)) {
                    long p = (long) n << 32 ^ m & 4294967295L;
                    StreetLights.Lamp lamp = (StreetLights.Lamp) this.lamps.get(p);
                    if (lamp == null) {
                        double[] q =
                                switch (string) {
                                    case "Grid" ->
                                            this.place(
                                                    minecraft,
                                                    (n + 0.5) * f,
                                                    (m + 0.5) * f,
                                                    Math.floor(d * 4.0) * Math.PI * 0.5);
                                    case "Along Roads" ->
                                            this.roadLamp(minecraft, n, m, f);
                                    default ->
                                            this.place(
                                                    minecraft,
                                                    (n + 0.15 + 0.7 * d) * f,
                                                    (m + 0.15 + 0.7 * e) * f,
                                                    d * Math.PI * 8.0);
                                };
                        if (q == null) {
                            continue;
                        }

                        lamp = new StreetLights.Lamp(p, q[0], q[1], q[2], q[3]);
                        if (!this.clearAt(minecraft, lamp, lamp.ground)) {
                            continue;
                        }

                        this.lamps.put(p, lamp);
                    }

                    double s = lamp.x - vec3.x;
                    double t = lamp.z - vec3.z;
                    if (!(s * s + t * t > g * g)) {
                        this.world.add(lamp);
                    }
                }
            }
        }

        double r = g * 1.5;
        this.lamps
                .values()
                .removeIf(
                        lamp1 ->
                                (lamp1.x - vec3.x) * (lamp1.x - vec3.x)
                                                + (lamp1.z - vec3.z) * (lamp1.z - vec3.z)
                                        > r * r);
    }

    private float heightOf(StreetLights.Lamp lamp) {
        return this.poleHeight() * (0.92F + 0.16F * lamp.seed);
    }

    private double surfaceBelow(Minecraft minecraft, int i, int j, double d, boolean[] bl) {
        bl[0] = false;
        int k = (int) Math.floor(d - 0.001);
        int l = minecraft.level.getMinY();

        for (int m = k; m >= l; m--) {
            this.probe.set(i, m, j);
            BlockState blockState = minecraft.level.getBlockState(this.probe);
            if (!blockState.isAir()) {
                if (!blockState.getFluidState().isEmpty()) {
                    bl[0] = true;
                    return m + 0.85;
                }

                VoxelShape voxelShape = blockState.getCollisionShape(minecraft.level, this.probe);
                if (!voxelShape.isEmpty()) {
                    return m + voxelShape.bounds().maxY;
                }
            }
        }

        return Double.NEGATIVE_INFINITY;
    }

    private boolean solidAt(Minecraft minecraft, int i, int j, int k) {
        this.probe.set(i, j, k);
        BlockState blockState = minecraft.level.getBlockState(this.probe);
        if (blockState.isAir()) {
            return false;
        } else {
            return !blockState.getFluidState().isEmpty()
                    ? true
                    : !blockState.getCollisionShape(minecraft.level, this.probe).isEmpty();
        }
    }

    private boolean clearAt(Minecraft minecraft, StreetLights.Lamp lamp, double d) {
        return this.obstruction(minecraft, lamp, d, lamp.angle) == 0;
    }

    private int obstruction(Minecraft minecraft, StreetLights.Lamp lamp, double d, double e) {
        int i = this.styleIndex();
        float f = this.heightOf(lamp);
        float g = i == 1 ? 0.0F : this.armLength();
        int j = (int) Math.floor(lamp.x);
        int k = (int) Math.floor(lamp.z);
        if (i != 3) {
            int l = (int) Math.ceil(d - 0.02);
            int m = (int) Math.floor(d + f + (i == 1 ? 0.9 : 0.2));

            for (int n = l; n <= m; n++) {
                if (this.solidAt(minecraft, j, n, k)) {
                    return 1;
                }
            }
        }

        if (i == 1) {
            return 0;
        }

        int u = (int) Math.floor(d + f - 0.14 + 0.1);
        double v = Math.cos(e);
        double h = Math.sin(e);
        int o = i == 2 ? 2 : 1;

        for (int p = 0; p < o; p++) {
            double q = p == 0 ? 1.0 : -1.0;

            for (double r : new double[] {0.5, 1.0}) {
                if (!(g * r < 0.3) || !(r < 1.0)) {
                    int s = (int) Math.floor(lamp.x + v * g * r * q);
                    int t = (int) Math.floor(lamp.z + h * g * r * q);
                    if (this.solidAt(minecraft, s, u, t)) {
                        return 2;
                    }
                }
            }
        }

        return 0;
    }

    private void checkBlocks(Minecraft minecraft) {
        this.tickNo++;
        boolean[] bl = new boolean[1];

        for (int i = 0; i < this.world.size(); i++) {
            StreetLights.Lamp lamp = (StreetLights.Lamp) this.world.get(i);
            if (!lamp.sinking && !lamp.sinkOnLand) {
                int j = (int) Math.floor(lamp.x);
                int k = (int) Math.floor(lamp.z);

                try {
                    if (minecraft.level.hasChunk(j >> 4, k >> 4)) {
                        double d =
                                this.surfaceBelow(
                                        minecraft, j, k, Math.max(lamp.ground, lamp.y), bl);
                        if (d == Double.NEGATIVE_INFINITY) {
                            lamp.ground = lamp.y - 120.0;
                            lamp.sinkOnLand = true;
                        } else if (bl[0]) {
                            lamp.ground = d - 2.0;
                            lamp.sinkOnLand = true;
                        } else if (d < lamp.ground - 0.01) {
                            lamp.ground = d;
                        } else if (d > lamp.ground + 0.01) {
                            lamp.ground = d;
                            lamp.y = Math.max(lamp.y, d);
                        }

                        if (lamp.resting() && (lamp.justLanded || (i + this.tickNo) % 4 == 0)) {
                            int l = this.obstruction(minecraft, lamp, lamp.ground, lamp.angle);
                            if (l == 2 && lamp.justLanded) {
                                for (int m = 1; m < 4 && l != 0; m++) {
                                    double e = lamp.angle + m * Math.PI * 0.5;
                                    if (this.obstruction(minecraft, lamp, lamp.ground, e) == 0) {
                                        lamp.angle = e;
                                        l = 0;
                                    }
                                }
                            }

                            lamp.justLanded = false;
                            lamp.blocked = l != 0;
                        }
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private void step(float f, float g) {
        for (StreetLights.Lamp lamp : this.world) {
            if (lamp.y > lamp.ground + 1.0E-4) {
                if (Double.isNaN(lamp.fallFrom)) {
                    lamp.fallFrom = lamp.y;
                    lamp.blocked = false;
                }

                lamp.vy = Math.min(lamp.vy + 30.0 * g, 45.0);
                lamp.y = Math.max(lamp.ground, lamp.y - lamp.vy * g);
                if (lamp.y <= lamp.ground + 1.0E-4) {
                    double d = lamp.fallFrom - lamp.y;
                    lamp.fallFrom = Double.NaN;
                    lamp.vy = 0.0;
                    lamp.justLanded = true;
                    if (d > 0.6) {
                        lamp.landedAt = f;
                    }

                    if (d > 4.0 && hash((int) (lamp.key >> 32), (int) lamp.key, 23) < 0.5) {
                        lamp.smashed = true;
                    }

                    if (lamp.sinkOnLand) {
                        lamp.sinking = true;
                    }
                }
            }

            boolean bl =
                    lamp.blocked || lamp.sinking || lamp.sinkOnLand && lamp.fallFrom - lamp.y > 6.0;
            float h = bl ? 0.0F : 1.0F;
            float i = g / (!lamp.sinking && !lamp.sinkOnLand ? 0.4F : 0.6F);
            lamp.fade = lamp.fade + Math.max(-i, Math.min(i, h - lamp.fade));
            float j = g / 0.8F;
            lamp.vis =
                    lamp.vis + Math.max(-j, Math.min(j, (lamp.desired ? 1.0F : 0.0F) - lamp.vis));
        }
    }

    private static float presence(StreetLights.Lamp lamp) {
        return smooth(0.0F, 1.0F, lamp.fade) * smooth(0.0F, 1.0F, lamp.vis) * lamp.rangeFade;
    }

    private static float condition(StreetLights.Lamp lamp, float f) {
        float g = presence(lamp);
        int i = (int) lamp.key;
        if (!Double.isNaN(lamp.fallFrom)) {
            g *= hash((int) Math.floor(f * 30.0F), i, 31) > 0.35 ? 1.0F : 0.15F;
        } else {
            float h = f - lamp.landedAt;
            if (h >= 0.0F && h < 1.6F) {
                float j =
                        hash((int) Math.floor(f * 22.0F), i, 37) > 0.55 * (1.0F - h / 1.6F)
                                ? 1.0F
                                : 0.08F;
                g *= j;
            }
        }

        if (lamp.smashed) {
            g *= hash((int) Math.floor(f * 14.0F), i, 41) > 0.965 ? 0.5F : 0.0F;
        }

        return g;
    }

    private double[] place(Minecraft minecraft, double d, double e, double f) {
        try {
            int i = (int) Math.floor(d);
            int j = (int) Math.floor(e);
            int k = minecraft.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, i, j);
            if (k <= minecraft.level.getMinY() + 1) {
                return null;
            }

            BlockState blockState = minecraft.level.getBlockState(new BlockPos(i, k - 1, j));
            return blockState.getFluidState().isEmpty() && !blockState.isAir()
                    ? new double[] {i + 0.5, this.settle(minecraft, i, j, k), j + 0.5, f}
                    : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private double settle(Minecraft minecraft, int i, int j, int k) {
        boolean[] bl = new boolean[1];
        double d = this.surfaceBelow(minecraft, i, j, k + 0.001, bl);
        return d != Double.NEGATIVE_INFINITY && !bl[0] && !(d < k - 1.0) ? d : k;
    }

    private static boolean isRoad(BlockState blockState) {
        String string;
        try {
            string = BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).getPath();
        } catch (Throwable throwable) {
            return false;
        }

        return string.equals("dirt_path")
                || string.equals("gravel")
                || string.contains("cobblestone")
                || string.contains("stone_brick")
                || string.equals("smooth_stone")
                || string.contains("concrete")
                || string.contains("andesite")
                || string.contains("blackstone")
                || string.contains("deepslate_tile")
                || string.contains("bricks")
                || string.equals("mud_bricks")
                || string.contains("terracotta");
    }

    private double[] roadLamp(Minecraft minecraft, int i, int j, float f) {
        try {
            for (int k = 0; k < 9; k++) {
                double d = (i + 0.15 + 0.7 * hash(i, j, 10 + k)) * f;
                double e = (j + 0.15 + 0.7 * hash(i, j, 30 + k)) * f;
                int l = (int) Math.floor(d);
                int m = (int) Math.floor(e);
                int n = minecraft.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, l, m);
                BlockState blockState = minecraft.level.getBlockState(new BlockPos(l, n - 1, m));
                if (isRoad(blockState)) {
                    int[][] o = new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    int p = (int) (hash(i, j, 50) * 4.0);

                    for (int q = 0; q < 4; q++) {
                        int[] r = o[p + q & 3];

                        for (int s = 1; s <= 4; s++) {
                            int t = l + r[0] * s;
                            int u = m + r[1] * s;
                            int v =
                                    minecraft.level.getHeight(
                                            Types.MOTION_BLOCKING_NO_LEAVES, t, u);
                            BlockState blockState1 =
                                    minecraft.level.getBlockState(new BlockPos(t, v - 1, u));
                            if (!isRoad(blockState1)) {
                                if (blockState1.getFluidState().isEmpty() && Math.abs(v - n) <= 2) {
                                    double g = Math.atan2(-r[1], -r[0]);
                                    return new double[] {
                                        t + 0.5, this.settle(minecraft, t, u, v), u + 0.5, g
                                    };
                                }
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private void cull(Vec3 vec3) {
        float[] f = new float[3];
        float[] g = new float[3];
        float[] h = new float[3];
        WorldFx.axes(f, g, h);
        float i = this.range();
        float j = this.radius() + this.armLength() + 2.0F;
        int k = this.maxLamps();
        ArrayList<StreetLights.Lamp> arrayList = new ArrayList<>();
        HashMap<StreetLights.Lamp, Double> hashMap = new HashMap<>();

        for (StreetLights.Lamp lamp : this.world) {
            double d = lamp.x - vec3.x;
            double l = lamp.y + this.poleHeight() * 0.5 - vec3.y;
            double n = lamp.z - vec3.z;
            double p = Math.sqrt(d * d + l * l + n * n);
            hashMap.put(lamp, p);
            lamp.desired = false;
            lamp.rangeFade = smooth(i, i * 0.85F, (float) p);
            if (p <= i && !lamp.blocked && !lamp.sinking && !lamp.sinkOnLand) {
                arrayList.add(lamp);
            }
        }

        arrayList.sort(
                (lamp2, lamp3) ->
                        Double.compare((Double) hashMap.get(lamp2), (Double) hashMap.get(lamp3)));

        for (int s = 0; s < Math.min(k, arrayList.size()); s++) {
            ((StreetLights.Lamp) arrayList.get(s)).desired = true;
        }

        ArrayList<StreetLights.Lamp> arrayList1 = new ArrayList<>();

        for (StreetLights.Lamp lamp1 : this.world) {
            if ((lamp1.desired || !(lamp1.vis <= 0.001F))
                    && (!(lamp1.fade <= 0.001F)
                            || !lamp1.blocked && !lamp1.sinking && !lamp1.sinkOnLand)) {
                double e = (Double) hashMap.get(lamp1);
                if (!(e > i + j)) {
                    double m = lamp1.x - vec3.x;
                    double o = lamp1.y + this.poleHeight() * 0.5 - vec3.y;
                    double q = lamp1.z - vec3.z;
                    double r = (m * h[0] + o * h[1] + q * h[2]) / Math.max(e, 0.001);
                    if (!(r < -0.35) || !(e > j * 1.2)) {
                        arrayList1.add(lamp1);
                    }
                }
            }
        }

        arrayList1.sort(
                (lamp2, lamp3) ->
                        Double.compare((Double) hashMap.get(lamp2), (Double) hashMap.get(lamp3)));
        int t = Math.min(64, arrayList1.size());
        this.shown.clear();

        for (int u = 0; u < t; u++) {
            this.shown.add((StreetLights.Lamp) arrayList1.get(u));
        }

        this.lampCount = t;
    }

    public float[] frameData(Matrix4f matrix4f, float f) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        Arrays.fill(this.tex, 0.0F);
        Arrays.fill(this.airRect, 0.0F);
        Arrays.fill(this.lightRect, 0.0F);
        int i = this.styleIndex();
        float g = i == 1 ? 0.0F : this.armLength();
        float h = this.radius();
        float j = this.poleHeight();
        float k = this.brightness();
        float l = this.flicker();
        float m = this.broken();
        float n = this.colorVariation();
        float o = (float) Math.tan(Math.toRadians(this.coneAngle()));
        boolean bl = this.beams();
        float p = this.glareSize();
        float[] q = this.lightRgb();
        float r = master();
        boolean bl1 = this.palette() == 1;
        Vector4f vector4f = new Vector4f();
        float s = 0.0F;
        float t = Float.isNaN(this.lastTime) ? 0.016F : f - this.lastTime;
        if (t < 0.0F || t > 0.1F) {
            t = 0.016F;
        }

        this.lastTime = f;
        this.step(f, t);
        int u = Math.min(this.lampCount, this.shown.size());
        int v = 0;

        for (int w = 0; w < u; w++) {
            StreetLights.Lamp lamp = (StreetLights.Lamp) this.shown.get(w);
            float x = (float) (lamp.x - vec3.x);
            float y = (float) (lamp.y - vec3.y);
            float z = (float) (lamp.z - vec3.z);
            float ba = (float) lamp.angle;
            float bb = lamp.seed;
            float bc = j * (0.92F + 0.16F * bb);
            float bd = (float) Math.cos(ba);
            float be = (float) Math.sin(ba);
            float bf;
            float bg;
            float bh;
            if (i == 1) {
                bf = x;
                bg = y + bc + 0.3F;
                bh = z;
            } else {
                bf = x + bd * g;
                bg = y + bc - 0.14F;
                bh = z + be * g;
            }

            float bi = x - bd * g;
            float bj = bg;
            float bk = z - be * g;
            int bm = i == 2 ? 2 : 1;
            float bn = k;
            if (fract(bb * 7.31F) < l) {
                bn *=
                        0.84F
                                + 0.16F
                                        * (float)
                                                (Math.sin(f * (9.0 + bb * 13.0) + bb * 40.0)
                                                        * Math.sin(f * 2.3 + bb * 9.0));
            }

            if (fract(bb * 13.7F) < m) {
                bn *=
                        (hash((int) Math.floor(f * 7.0), (int) (bb * 1000000.0), 11) > 0.42
                                        ? 1.0F
                                        : 0.0F)
                                * (0.75F + 0.25F * (float) Math.sin(f * 120.0));
            }

            bn *= condition(lamp, f) * r;
            float bo = q[0];
            float bp = q[1];
            float bq = q[2];
            if (bl1) {
                bo = lin(0.55F + 0.45F * (float) Math.cos(6.2831 * bb));
                bp = lin(0.55F + 0.45F * (float) Math.cos(6.2831 * (bb + 0.33)));
                bq = lin(0.55F + 0.45F * (float) Math.cos(6.2831 * (bb + 0.67)));
            }

            bo *= 1.0F + n * (1.18F + -0.32999992F * bb - 1.0F);
            bp *= 1.0F + n * (0.9F + 0.060000002F * bb - 1.0F);
            bq *= 1.0F + n * (0.7F + 0.47999996F * bb - 1.0F);
            float br = bl ? Math.min(o * (bc + 1.0F), h) + 0.2F : 0.0F;
            float bs =
                    Math.max(
                            bc * 0.5F + g + 0.8F,
                            bl
                                    ? (float)
                                            Math.sqrt(
                                                    (bc * 0.5F + 1.5F) * (bc * 0.5F + 1.5F)
                                                            + (br + g) * (br + g))
                                    : 0.0F);
            int bt = v * 8 * 4;
            this.put(bt, x, y + bc * 0.5F, z, bs);
            this.put(bt + 4, bf, bg, bh, bc);
            this.put(bt + 8, x, y, z, ba);
            this.put(bt + 12, bo * bn, bp * bn, bq * bn, bm);
            this.glare(bt + 16, matrix4f, vector4f, bf, bg, bh, i, p);
            if (bm > 1) {
                this.glare(bt + 20, matrix4f, vector4f, bi, bj, bk, i, p);
            }

            this.put(bt + 24, bi, bj, bk, presence(lamp) * r);
            float bu = Math.max(br, 0.5F);
            float bv = Math.min(x, Math.min(bf, bm > 1 ? bi : bf)) - bu;
            float bw = Math.max(x, Math.max(bf, bm > 1 ? bi : bf)) + bu;
            float bx = Math.min(z, Math.min(bh, bm > 1 ? bk : bh)) - bu;
            float by = Math.max(z, Math.max(bh, bm > 1 ? bk : bh)) + bu;
            float[] bz = this.rect(matrix4f, vector4f, bv, y - 1.7F, bx, bw, y + bc + 1.0F, by);

            for (int ca = 0; ca < bm; ca++) {
                int cb = bt + 16 + ca * 4;
                float cc = this.tex[cb + 3];
                if (cc > 0.0F) {
                    float cd = cc * 30.0F * this.aspect;
                    float ce = cc * 10.0F;
                    bz[0] = Math.min(bz[0], this.tex[cb] - cd);
                    bz[2] = Math.max(bz[2], this.tex[cb] + cd);
                    bz[1] = Math.min(bz[1], this.tex[cb + 1] - ce);
                    bz[3] = Math.max(bz[3], this.tex[cb + 1] + ce);
                }
            }

            System.arraycopy(bz, 0, this.airRect, v * 4, 4);
            float cg = h + 0.5F;
            float ch = Math.min(bf, bi) - cg;
            float ci = Math.max(bf, bi) + cg;
            float cj = Math.min(bh, bk) - cg;
            float ck = Math.max(bh, bk) + cg;
            float[] cf = this.rect(matrix4f, vector4f, ch, bg - cg, cj, ci, bg + 1.0F, ck);
            System.arraycopy(cf, 0, this.lightRect, v * 4, 4);
            if (bz[2] < bz[0] && cf[2] < cf[0]) {
                Arrays.fill(this.tex, bt, bt + 32, 0.0F);
            } else {
                s = Math.max(s, (float) Math.sqrt(x * x + y * y + z * z) + h + g + 2.0F);
                v++;
            }
        }

        this.visible = v;
        this.reach = s;
        return this.tex;
    }

    public int visibleCount() {
        return this.visible;
    }

    public void setAspect(float f) {
        this.aspect = f;
    }

    private float[] rect(
            Matrix4f matrix4f,
            Vector4f vector4f,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        float l = 0.05F;

        for (int m = 0; m < 8; m++) {
            vector4f.set((m & 1) == 0 ? f : i, (m & 2) == 0 ? g : j, (m & 4) == 0 ? h : k, 1.0F);
            matrix4f.transform(vector4f);
            this.cx[m] = vector4f.x;
            this.cy[m] = vector4f.y;
            this.cw[m] = vector4f.w;
        }

        float w = Float.MAX_VALUE;
        float n = Float.MAX_VALUE;
        float o = -Float.MAX_VALUE;
        float p = -Float.MAX_VALUE;
        boolean bl = false;

        for (int q = 0; q < 8; q++) {
            if (this.cw[q] > 0.05F) {
                float r = this.cx[q] / this.cw[q];
                float s = this.cy[q] / this.cw[q];
                w = Math.min(w, r);
                o = Math.max(o, r);
                n = Math.min(n, s);
                p = Math.max(p, s);
                bl = true;
            }

            for (int b = 1; b < 8; b <<= 1) {
                if ((q & b) == 0) {
                    int y = q | b;
                    if (this.cw[q] > 0.05F != this.cw[y] > 0.05F) {
                        float t = (0.05F - this.cw[q]) / (this.cw[y] - this.cw[q]);
                        float u = (this.cx[q] + (this.cx[y] - this.cx[q]) * t) / 0.05F;
                        float v = (this.cy[q] + (this.cy[y] - this.cy[q]) * t) / 0.05F;
                        w = Math.min(w, u);
                        o = Math.max(o, u);
                        n = Math.min(n, v);
                        p = Math.max(p, v);
                        bl = true;
                    }
                }
            }
        }

        if (!bl) {
            return new float[] {2.0F, 2.0F, -1.0F, -1.0F};
        } else {
            w = w * 0.5F + 0.5F;
            o = o * 0.5F + 0.5F;
            n = n * 0.5F + 0.5F;
            p = p * 0.5F + 0.5F;
            if (!(o < 0.0F) && !(p < 0.0F) && !(w > 1.0F) && !(n > 1.0F)) {
                float x = 0.004F;
                return new float[] {
                    Math.max(0.0F, w - x),
                    Math.max(0.0F, n - x),
                    Math.min(1.0F, o + x),
                    Math.min(1.0F, p + x)
                };
            } else {
                return new float[] {2.0F, 2.0F, -1.0F, -1.0F};
            }
        }
    }

    private void put(int i, float f, float g, float h, float j) {
        this.tex[i] = f;
        this.tex[i + 1] = g;
        this.tex[i + 2] = h;
        this.tex[i + 3] = j;
    }

    private void glare(
            int i,
            Matrix4f matrix4f,
            Vector4f vector4f,
            float f,
            float g,
            float h,
            int j,
            float k) {
        vector4f.set(f, g, h, 1.0F);
        matrix4f.transform(vector4f);
        if (!(vector4f.w <= 0.05F)) {
            float l = vector4f.x / vector4f.w * 0.5F + 0.5F;
            float m = vector4f.y / vector4f.w * 0.5F + 0.5F;
            if (!(l < -0.15F) && !(l > 1.15F) && !(m < -0.15F) && !(m > 1.15F)) {
                float n = (float) Math.sqrt(f * f + g * g + h * h);
                float o = j == 1 ? 1.0F : smooth(-0.35F, 0.12F, g / Math.max(n, 0.001F));
                float p = 0.011F * k * Math.max(0.35F, Math.min(1.6F, 24.0F / Math.max(n, 0.001F)));
                this.put(i, l, m, o, o > 0.001F ? p : 0.0F);
            }
        }
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float fract(float f) {
        return f - (float) Math.floor(f);
    }

    private static double hash(int i, int j, int k) {
        long l = i * -7046029254386353131L ^ j * -4417276706812531889L ^ k * 1609587929392839161L;
        l ^= l >>> 31;
        l *= -4658895280553007687L;
        l ^= l >>> 29;
        return (l >>> 11 & 9007199254740991L) / 9.007199E15F;
    }

    private static float lin(float f) {
        return (float) Math.pow(Math.max(0.0F, f), 2.2);
    }

    public static float nightLinear(float f) {
        float g = Math.max(0.0F, Math.min(1.0F, night(f)));
        return 1.0F - (float) Math.pow(1.0F - g, 2.2);
    }

    public static float night(float f) {
        StreetLights streetLights = INSTANCE;
        if (!active()) {
            return 0.0F;
        }

        boolean bl = streetLights.followDay() || Ambience.isOverrideTimeEnabled();
        return streetLights.darkness() * (bl ? 1.0F - f : 1.0F) * master();
    }

    private static final class Lamp {
        final long key;
        final double x;
        final double z;
        double angle;
        boolean justLanded = false;
        final float seed;
        double ground;
        double y;
        double vy = 0.0;
        double fallFrom = Double.NaN;
        boolean blocked = false;
        boolean sinkOnLand = false;
        boolean sinking = false;
        boolean smashed = false;
        float landedAt = -100.0F;
        float fade = 0.0F;
        boolean desired = false;
        float vis = 0.0F;
        float rangeFade = 1.0F;

        Lamp(long l, double d, double e, double f, double g) {
            this.key = l;
            this.x = d;
            this.z = f;
            this.angle = g;
            this.ground = e;
            this.y = e;
            this.seed = (float) StreetLights.hash((int) Math.floor(d), (int) Math.floor(f), 7);
        }

        boolean resting() {
            return this.y <= this.ground + 1.0E-4 && Double.isNaN(this.fallFrom);
        }
    }
}
