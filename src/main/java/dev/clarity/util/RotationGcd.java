package dev.clarity.util;

import dev.clarity.compat.Nums;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class RotationGcd {
    private RotationGcd() {}

    public static float step() {
        try {
            double d = (Double) Minecraft.getInstance().options.sensitivity().get();
            double e = d * 0.6 + 0.2;
            return (float) (e * e * e * 8.0 * 0.15);
        } catch (Throwable throwable) {
            return 0.15F;
        }
    }

    public static float unwrap(float f, float g) {
        return Float.isFinite(f) && Float.isFinite(g) ? f + Mth.wrapDegrees(g - f) : g;
    }

    public static float snapYaw(float f, float g) {
        float h = step();
        if (h < 1.0E-4F) {
            return g;
        }

        float i = Mth.wrapDegrees(g - f);
        return f + Math.round(i / h) * h;
    }

    public static float snapPitch(float f, float g) {
        float h = step();
        if (h < 1.0E-4F) {
            return Nums.clamp(g, -90.0F, 90.0F);
        }

        float i = g - f;
        float j = f + Math.round(i / h) * h;

        while (j > 90.0F) {
            j -= h;
        }

        while (j < -90.0F) {
            j += h;
        }

        return j;
    }
}
