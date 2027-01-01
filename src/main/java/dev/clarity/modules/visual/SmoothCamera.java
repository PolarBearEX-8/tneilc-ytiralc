package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SmoothCamera extends ModuleBase {
    private static SmoothCamera INSTANCE;
    private static boolean rotInit = false;
    private static boolean posInit = false;
    private static float yaw;
    private static float pitch;
    private static double px;
    private static double py;
    private static double pz;
    private static long lastRot = 0L;
    private static long lastPos = 0L;

    public SmoothCamera() {
        super("Smooth Camera", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        rotInit = false;
        posInit = false;
    }

    private static boolean on() {
        SmoothCamera smoothCamera = INSTANCE;
        return smoothCamera != null && smoothCamera.isEnabled() && !Freecam.isActive();
    }

    public static boolean isActive() {
        return on();
    }

    public static float[] smooth(float f, float g) {
        if (!on()) {
            rotInit = false;
            return null;
        } else {
            long l = System.nanoTime();
            double d = (l - lastRot) / 1.0E9;
            lastRot = l;
            if (rotInit && !(d > 0.25) && !(d <= 0.0)) {
                float h = clamp((Float) INSTANCE.getSetting("Follow Speed", 5.0F), 0.5F, 30.0F);
                float i = (float) (1.0 - Math.exp(-h * d));
                yaw = wrap(yaw + wrap(f - yaw) * i);
                pitch = INSTANCE.getSetting("Smooth Pitch", true) ? pitch + (g - pitch) * i : g;
                return new float[] {yaw, pitch};
            } else {
                yaw = f;
                pitch = g;
                rotInit = true;
                return null;
            }
        }
    }

    public static Vec3 smoothPosition(Vec3 vec3, Entity entity, float f) {
        if (on() && vec3 != null && entity != null) {
            if (!(Boolean) INSTANCE.getSetting("Lag Behind", true)) {
                posInit = false;
                return null;
            }

            long l = System.nanoTime();
            double d = (l - lastPos) / 1.0E9;
            lastPos = l;
            double e = vec3.x - px;
            double g = vec3.y - py;
            double h = vec3.z - pz;
            if (posInit && !(d > 0.25) && !(d <= 0.0) && !(e * e + g * g + h * h > 400.0)) {
                float i = clamp((Float) INSTANCE.getSetting("Position Speed", 4.0F), 0.5F, 30.0F);
                double j = 1.0 - Math.exp(-i * d);
                px += e * j;
                py += g * j;
                pz += h * j;
                Vec3 vec31 = new Vec3(px, py, pz);
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft != null && minecraft.level != null) {
                    Vec3 vec32 = entity.getEyePosition(f);
                    BlockHitResult blockHitResult =
                            minecraft.level.clip(
                                    new ClipContext(
                                            vec32, vec31, Block.VISUAL, Fluid.NONE, entity));
                    if (blockHitResult != null && blockHitResult.getType() != Type.MISS) {
                        Vec3 vec33 = blockHitResult.getLocation();
                        Vec3 vec34 = vec32.subtract(vec33);
                        double k = vec34.length();
                        vec31 = k > 1.0E-4 ? vec33.add(vec34.scale(Math.min(0.2, k) / k)) : vec33;
                    }
                }

                return vec31;
            } else {
                px = vec3.x;
                py = vec3.y;
                pz = vec3.z;
                posInit = true;
                return null;
            }
        } else {
            posInit = false;
            rotInit = vec3 == null ? false : rotInit;
            return null;
        }
    }

    private static float clamp(float f, float g, float h) {
        return Float.isNaN(f) ? g : Math.max(g, Math.min(h, f));
    }

    private static float wrap(float f) {
        f %= 360.0F;
        if (f >= 180.0F) {
            f -= 360.0F;
        }

        if (f < -180.0F) {
            f += 360.0F;
        }

        return f;
    }
}
