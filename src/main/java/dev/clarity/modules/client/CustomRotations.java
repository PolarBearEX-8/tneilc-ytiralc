package dev.clarity.modules.client;

import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.EasingCurve;
import dev.clarity.util.PathFollower;
import dev.clarity.util.RotationEngine;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CustomRotations extends ModuleBase {
    private static volatile CustomRotations INSTANCE;
    public static final String DEFAULT_PRESET = "Human";
    private static final Map<String, String> PRESETS =
            Map.of(
                    "Linear",
                    "",
                    "Ease In",
                    "25:6, 50:25, 75:56",
                    "Ease Out",
                    "25:44, 50:75, 75:94",
                    "Ease In Out",
                    "25:16, 50:50, 75:84",
                    "Snap",
                    "10:45, 25:80, 50:95",
                    "Hesitate",
                    "20:42, 40:48, 60:55, 80:75");
    private static final double FULL_SPEED = 20.0;
    private static final float UNCAPPED = 179.9F;
    private static final String FALLBACK_POINTS = (String) PRESETS.get("Ease In Out");
    private final Map<Object, PathFollower> followers = new IdentityHashMap<>();
    private final Map<Object, RotationEngine> engines = new IdentityHashMap<>();
    private final PathFollower.Params params = new PathFollower.Params();
    private final RotationEngine.Params human = new RotationEngine.Params();
    private String curveSource;
    private EasingCurve curve;

    public static String presetPoints(String string) {
        return PRESETS.getOrDefault(string, FALLBACK_POINTS);
    }

    public CustomRotations() {
        super("Custom Rotations", "Client");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.clear();
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    private void clear() {
        synchronized (this.followers) {
            this.followers.clear();
        }

        synchronized (this.engines) {
            this.engines.clear();
        }
    }

    public static boolean active() {
        return INSTANCE != null && !Unload.isUnloaded();
    }

    public static float[] shape(
            Object object, float f, float g, float h, float i, float j, float k) {
        CustomRotations customRotations = INSTANCE;
        if (customRotations != null
                && !Unload.isUnloaded()
                && Float.isFinite(f)
                && Float.isFinite(g)
                && Float.isFinite(h)
                && Float.isFinite(i)) {
            try {
                if (customRotations.curvePreset()) {
                    return customRotations.follow(object, f, g, h, i);
                }

                RotationEngine rotationEngine = customRotations.engine(object);
                synchronized (rotationEngine) {
                    rotationEngine.step(
                            System.nanoTime(),
                            f,
                            g,
                            h,
                            i,
                            j,
                            k,
                            customRotations.humanParams(),
                            rand());
                    return new float[] {
                        (float) rotationEngine.yaw(), (float) rotationEngine.pitch()
                    };
                }
            } catch (Throwable throwable) {
                return new float[] {j, k};
            }
        } else {
            return new float[] {j, k};
        }
    }

    public static float[] shapeAim(
            Object object, float f, float g, float h, float i, float j, float k) {
        return shape(object, f, g, h, i, j, k);
    }

    public static float[] shapeBox(
            Object object, float f, float g, Vec3 vec3, AABB aABB, Vec3 vec31, float h, float i) {
        CustomRotations customRotations = INSTANCE;
        double[] d = RotationEngine.angles(vec3, vec31);
        if (customRotations != null && !customRotations.curvePreset() && aABB != null) {
            try {
                RotationEngine rotationEngine = customRotations.engine(object);
                synchronized (rotationEngine) {
                    rotationEngine.stepBox(
                            System.nanoTime(),
                            f,
                            g,
                            vec3,
                            aABB,
                            vec31,
                            h,
                            i,
                            customRotations.humanParams(),
                            rand());
                    return new float[] {
                        (float) rotationEngine.yaw(), (float) rotationEngine.pitch()
                    };
                }
            } catch (Throwable throwable) {
                return new float[] {h, i};
            }
        } else {
            return shape(object, f, g, (float) d[0], (float) d[1], h, i);
        }
    }

    public static float[] trackBox(
            Object object, float f, float g, Vec3 vec3, AABB aABB, Vec3 vec31, double d) {
        double[] e = RotationEngine.angles(vec3, vec31);
        CustomRotations customRotations = INSTANCE;
        if (customRotations != null && !customRotations.curvePreset()) {
            try {
                RotationEngine rotationEngine = customRotations.engine(object);
                synchronized (rotationEngine) {
                    rotationEngine.stepBox(
                            System.nanoTime(),
                            f,
                            g,
                            vec3,
                            aABB,
                            vec31,
                            f + 179.9F,
                            g,
                            customRotations.pacedParams(d),
                            rand());
                    return new float[] {
                        (float) rotationEngine.yaw(), (float) rotationEngine.pitch()
                    };
                }
            } catch (Throwable throwable) {
                return new float[] {(float) e[0], (float) e[1]};
            }
        } else {
            return shape(object, f, g, (float) e[0], (float) e[1], (float) e[0], (float) e[1]);
        }
    }

    public static float[] track(Object object, float f, float g, float h, float i, double d) {
        CustomRotations customRotations = INSTANCE;
        if (customRotations != null && !customRotations.curvePreset()) {
            try {
                RotationEngine rotationEngine = customRotations.engine(object);
                synchronized (rotationEngine) {
                    rotationEngine.step(
                            System.nanoTime(),
                            f,
                            g,
                            h,
                            i,
                            f + 179.9F,
                            g,
                            customRotations.pacedParams(d),
                            rand());
                    return new float[] {
                        (float) rotationEngine.yaw(), (float) rotationEngine.pitch()
                    };
                }
            } catch (Throwable throwable) {
                return new float[] {h, i};
            }
        } else {
            return shape(object, f, g, h, i, h, i);
        }
    }

    public static boolean onTarget(Vec3 vec3, AABB aABB, float f, float g) {
        return aABB != null && RotationEngine.hitsWithMargin(vec3, aABB, f, g);
    }

    private static double rand() {
        return ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0;
    }

    private RotationEngine engine(Object object) {
        synchronized (this.engines) {
            return this.engines.computeIfAbsent(object, object1 -> new RotationEngine());
        }
    }

    private boolean curvePreset() {
        if (!this.isEnabled()) {
            return false;
        }

        String string = String.valueOf(this.getSetting("Preset", "Human"));
        return !"Human".equals(string);
    }

    private RotationEngine.Params humanParams() {
        boolean bl = this.isEnabled();
        this.human.baseMs = bl ? (Double) this.getSetting("Base Duration", 60.0) : 60.0;
        this.human.per90Ms = bl ? (Double) this.getSetting("Duration Per 90", 90.0) : 90.0;
        this.human.variationPct = bl ? (Double) this.getSetting("Duration Variation", 10.0) : 10.0;
        return this.human;
    }

    private RotationEngine.Params pacedParams(double d) {
        RotationEngine.Params paramsx = this.humanParams();
        double e = 20.0 / Math.max(1.0, Math.min(20.0, d));
        paramsx.baseMs *= e;
        paramsx.per90Ms *= e;
        return paramsx;
    }

    private synchronized float[] follow(Object object, float f, float g, float h, float i) {
        PathFollower pathFollower;
        synchronized (this.followers) {
            pathFollower = this.followers.computeIfAbsent(object, object1 -> new PathFollower());
        }

        this.readSettings();
        pathFollower.step(System.nanoTime(), f, g, h, i, this.params, rand());
        return new float[] {(float) pathFollower.yaw(), (float) pathFollower.pitch()};
    }

    private void readSettings() {
        String string = String.valueOf(this.getSetting("Preset", "Human"));
        boolean bl = "Custom".equals(string);
        String string1 =
                bl
                        ? String.valueOf(this.getSetting("Custom Curve", FALLBACK_POINTS))
                        : presetPoints(string);
        if (this.curveSource == null || !string1.equals(this.curveSource)) {
            this.curve = EasingCurve.parse(string1);
            this.curveSource = string1;
        }

        this.params.curve = this.curve;
        this.params.baseMs = (Double) this.getSetting("Base Duration", 60.0);
        this.params.per90Ms = (Double) this.getSetting("Duration Per 90", 90.0);
        this.params.variationPct = (Double) this.getSetting("Duration Variation", 10.0);
        this.params.retargetDeg = 12.0;
    }
}
