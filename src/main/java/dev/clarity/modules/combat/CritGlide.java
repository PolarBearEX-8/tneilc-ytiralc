package dev.clarity.modules.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class CritGlide {
    private static final double KEEP = 0.8;
    private static final double LIMIT = 0.3;
    private static Vec3 before = Vec3.ZERO;
    private static Vec3 now = Vec3.ZERO;
    private static float fovBefore;
    private static float fovNow;

    private CritGlide() {}

    static void tick(LocalPlayer localPlayer, Vec3 vec3, boolean bl) {
        before = now;
        Vec3 vec31 = now.scale(0.8).add(vec3);
        double d = vec31.length();
        now = d < 0.001 ? Vec3.ZERO : (d > 0.3 ? vec31.scale(0.3 / d) : vec31);
        float f = localPlayer.getAbilities().getWalkingSpeed();
        float g =
                bl && f != 0.0F
                        ? (float) localPlayer.getAttributeValue(Attributes.MOVEMENT_SPEED)
                                / f
                                * 0.15F
                        : 0.0F;
        fovBefore = fovNow;
        fovNow = fovNow + (g - fovNow) * 0.5F;
        if (fovNow < 1.0E-4F) {
            fovNow = 0.0F;
        }
    }

    static void clear() {
        before = now = Vec3.ZERO;
        fovNow = 0.0F;
        fovBefore = 0.0F;
    }

    public static Vec3 offset(Entity entity) {
        if (before == Vec3.ZERO && now == Vec3.ZERO) {
            return null;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return entity != null
                        && entity == minecraft.player
                        && minecraft.options.getCameraType().isFirstPerson()
                ? before.lerp(now, partial(minecraft))
                : null;
    }

    public static float fov(float f) {
        if (fovBefore == 0.0F && fovNow == 0.0F) {
            return f;
        }

        Minecraft minecraft = Minecraft.getInstance();
        float g = fovBefore + (fovNow - fovBefore) * partial(minecraft);
        return f * (1.0F + g * ((Double) minecraft.options.fovEffectScale().get()).floatValue());
    }

    private static float partial(Minecraft minecraft) {
        return minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }
}
