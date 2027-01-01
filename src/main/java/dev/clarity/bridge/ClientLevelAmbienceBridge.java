package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.Ambience;
import net.minecraft.core.Holder;

public final class ClientLevelAmbienceBridge {
    private ClientLevelAmbienceBridge() {}

    public static long overrideClockTime(long l, boolean bl) {
        try {
            return bl && Ambience.isOverrideTimeEnabled() ? Ambience.getOverriddenDayTime() : l;
        } catch (Throwable throwable) {
            return l;
        }
    }

    public static void noteClock(Object object, Object object1) {
        try {
            Ambience.noteClock(object, (Holder) object1);
        } catch (Throwable throwable) {
        }
    }

    public static long overrideClock(long l, Object object) {
        try {
            return Ambience.overrideClock(l, object);
        } catch (Throwable throwable) {
            return l;
        }
    }

    public static float overrideRainLevel(float f, boolean bl) {
        try {
            if (bl && Ambience.isOverrideWeatherEnabled()) {
                return "Clear".equals(Ambience.getWeatherMode()) ? 0.0F : 1.0F;
            } else {
                return f;
            }
        } catch (Throwable throwable) {
            return f;
        }
    }

    public static float overrideThunderLevel(float f, boolean bl) {
        try {
            if (bl && Ambience.isOverrideWeatherEnabled()) {
                return "Thunder".equals(Ambience.getWeatherMode()) ? 1.0F : 0.0F;
            } else {
                return f;
            }
        } catch (Throwable throwable) {
            return f;
        }
    }
}
