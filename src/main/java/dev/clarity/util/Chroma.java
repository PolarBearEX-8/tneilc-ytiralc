package dev.clarity.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import dev.clarity.config.ClarityConfig;

public final class Chroma {
    private static boolean cached;
    private static long checkedAt;
    private static float speed = 1.0F;

    private Chroma() {}

    public static boolean active() {
        long l = System.nanoTime();
        if (l - checkedAt < 250000000L) {
            return cached;
        }

        checkedAt = l;
        boolean bl = false;
        float f = 1.0F;

        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            JsonElement jsonElement = jsonObject.get("__theme");
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("chroma");
                if (jsonElement1 != null && jsonElement1.isJsonPrimitive()) {
                    bl = jsonElement1.getAsBoolean();
                }

                JsonElement jsonElement2 = jsonElement.getAsJsonObject().get("enabled");
                if (jsonElement2 != null
                        && jsonElement2.isJsonPrimitive()
                        && !jsonElement2.getAsBoolean()) {
                    bl = false;
                }
            }

            JsonElement jsonElement5 = jsonObject.get("Click GUI");
            if (jsonElement5 != null && jsonElement5.isJsonObject()) {
                JsonElement jsonElement6 = jsonElement5.getAsJsonObject().get("values");
                if (jsonElement6 != null && jsonElement6.isJsonObject()) {
                    JsonElement jsonElement3 = jsonElement6.getAsJsonObject().get("Chroma Speed");
                    if (jsonElement3 != null && jsonElement3.isJsonPrimitive()) {
                        f = jsonElement3.getAsFloat();
                    }

                    JsonElement jsonElement4 = jsonElement6.getAsJsonObject().get("Theme");
                    if (jsonElement4 != null && jsonElement4.isJsonPrimitive()) {
                        bl = "Chroma".equals(jsonElement4.getAsString()) && themeOn(jsonObject);
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        speed = Math.max(0.05F, Math.min(5.0F, f));
        cached = bl;
        return bl;
    }

    private static boolean themeOn(JsonObject jsonObject) {
        JsonElement jsonElement = jsonObject.get("__theme");
        if (jsonElement != null && jsonElement.isJsonObject()) {
            JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("enabled");
            return jsonElement1 == null
                    || !jsonElement1.isJsonPrimitive()
                    || jsonElement1.getAsBoolean();
        } else {
            return true;
        }
    }

    public static float hue(float f) {
        double d = System.nanoTime() / 1.0E9 * speed / 12.0;
        return (float) ((d + f) % 1.0);
    }

    public static int accent() {
        return hsv(hue(0.0F), 0.62F, 1.0F);
    }

    public static int accent2() {
        return hsv(hue(0.07F), 0.78F, 0.78F);
    }

    public static int hsv(float f, float g, float h) {
        f = (f % 1.0F + 1.0F) % 1.0F;
        int l = (int) (f * 6.0F);
        float m = f * 6.0F - l;
        float n = h * (1.0F - g);
        float o = h * (1.0F - m * g);
        float p = h * (1.0F - (1.0F - m) * g);
        float i;
        float j;
        float k;
        switch (l % 6) {
            case 0:
                i = h;
                j = p;
                k = n;
                break;
            case 1:
                i = o;
                j = h;
                k = n;
                break;
            case 2:
                i = n;
                j = h;
                k = p;
                break;
            case 3:
                i = n;
                j = o;
                k = h;
                break;
            case 4:
                i = p;
                j = n;
                k = h;
                break;
            default:
                i = h;
                j = n;
                k = o;
        }

        return Math.round(i * 255.0F) << 16 | Math.round(j * 255.0F) << 8 | Math.round(k * 255.0F);
    }
}
