package dev.clarity.bridge;

import dev.clarity.modules.visual.Weather;

public final class WeatherBridge {
    private WeatherBridge() {}

    public static boolean shouldHideVanillaRain() {
        try {
            return Weather.hideVanilla();
        } catch (Throwable throwable) {
            return false;
        }
    }
}
