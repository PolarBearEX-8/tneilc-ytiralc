package dev.clarity.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import dev.clarity.config.ClarityConfig;

public final class ThemeColors {
    public static final int DEFAULT_ACCENT_RGB = 8037111;
    public static final int DEFAULT_ACCENT2_RGB = 4020641;

    private ThemeColors() {}

    private static JsonObject themeObject() {
        try {
            JsonElement jsonElement = ClarityConfig.getCurrent().get("__theme");
            if (jsonElement != null && jsonElement.isJsonObject()) {
                return jsonElement.getAsJsonObject();
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    public static boolean isEnabled() {
        JsonObject jsonObject = themeObject();
        if (jsonObject == null) {
            return true;
        }

        try {
            JsonElement jsonElement = jsonObject.get("enabled");
            return jsonElement != null && jsonElement.isJsonPrimitive()
                    ? jsonElement.getAsBoolean()
                    : true;
        } catch (Throwable throwable) {
            return true;
        }
    }

    private static int readHex(String string, int i) {
        JsonObject jsonObject = themeObject();
        if (jsonObject == null) {
            return i;
        }

        try {
            JsonElement jsonElement = jsonObject.get(string);
            if (jsonElement != null && jsonElement.isJsonPrimitive()) {
                return parseHexRgb(jsonElement.getAsString(), i);
            }
        } catch (Throwable throwable) {
        }

        return i;
    }

    public static int getAccentRgb() {
        return Chroma.active() ? Chroma.accent() : readHex("fx1", readHex("accent", 8037111));
    }

    public static int getAccent2Rgb() {
        return Chroma.active() ? Chroma.accent2() : readHex("fx2", readHex("accent2", 4020641));
    }

    public static boolean isMultiColor() {
        if (isEnabled() && !Chroma.active()) {
            JsonObject jsonObject = themeObject();
            return jsonObject != null && jsonObject.has("fx1") && jsonObject.has("fx2")
                    ? readHex("fx1", -1) != readHex("accent", -2)
                            || readHex("fx2", -1) != readHex("accent2", -2)
                    : false;
        } else {
            return false;
        }
    }

    public static boolean followsTheme(Object object) {
        return isThemeValue(object) || isEnabled();
    }

    public static int getAccentArgb() {
        return 0xFF000000 | getAccentRgb();
    }

    public static int getAccent2Argb() {
        return 0xFF000000 | getAccent2Rgb();
    }

    public static int getSurfaceRgb() {
        return readHex("surface", 1448742);
    }

    public static int getBorderRgb() {
        return readHex("border", 2765122);
    }

    public static int getTextRgb() {
        return readHex("text", 15592944);
    }

    public static int getMutedRgb() {
        return readHex("muted", 9145235);
    }

    public static boolean isLight() {
        int i = getSurfaceRgb();
        int j = i >> 16 & 0xFF;
        int k = i >> 8 & 0xFF;
        int l = i & 0xFF;
        return 0.299 * j + 0.587 * k + 0.114 * l > 140.0;
    }

    public static int resolveRgb(Object object, int i, boolean bl) {
        int j = themedRgb(object, bl);
        return j >= 0 ? j : parseHexRgb(object, i);
    }

    public static int resolveArgb(Object object, int i, boolean bl) {
        if (isThemeValue(object)) {
            String string = object.toString().trim();
            return string.equalsIgnoreCase("theme2") ? getAccent2Argb() : getAccentArgb();
        } else if (isEnabled()) {
            return bl ? getAccent2Argb() : getAccentArgb();
        } else {
            return parseArgb(object, i);
        }
    }

    public static int flashRgb(Object object, int i) {
        return isThemeValue(object)
                ? themedRgb(object, false) & 16777215
                : parseHexRgb(object, i) & 16777215;
    }

    public static int contrastFlash(int i, int j) {
        if (colourDistance(i, j) >= 110) {
            return i & 16777215;
        } else {
            int k = luma(j) > 175 ? 16724016 : 16777215;
            if (colourDistance(k, j) >= 110) {
                return k;
            } else {
                return luma(j) > 128 ? 1052688 : 16777215;
            }
        }
    }

    private static int luma(int i) {
        return (int) (0.299 * (i >> 16 & 0xFF) + 0.587 * (i >> 8 & 0xFF) + 0.114 * (i & 0xFF));
    }

    private static int colourDistance(int i, int j) {
        int k = (i >> 16 & 0xFF) - (j >> 16 & 0xFF);
        int l = (i >> 8 & 0xFF) - (j >> 8 & 0xFF);
        int m = (i & 0xFF) - (j & 0xFF);
        return (int) Math.sqrt(k * k * 0.3 + l * l * 0.59 + m * m * 0.11) * 2;
    }

    public static boolean isThemeValue(Object object) {
        if (object == null) {
            return false;
        }

        String string = object.toString().trim();
        return string.equalsIgnoreCase("theme") || string.equalsIgnoreCase("theme2");
    }

    private static int themedRgb(Object object, boolean bl) {
        if (isThemeValue(object)) {
            String string = object.toString().trim();
            return string.equalsIgnoreCase("theme2") ? getAccent2Rgb() : getAccentRgb();
        } else if (isEnabled()) {
            return bl ? getAccent2Rgb() : getAccentRgb();
        } else {
            return -1;
        }
    }

    private static boolean looksLikeHex(String string) {
        if (string == null) {
            return false;
        }

        String string1 = string.startsWith("#") ? string.substring(1) : string;
        if (string1.length() != 6 && string1.length() != 8) {
            return false;
        }

        for (int i = 0; i < string1.length(); i++) {
            if (Character.digit(string1.charAt(i), 16) < 0) {
                return false;
            }
        }

        return true;
    }

    public static int parseHexRgb(Object object, int i) {
        if (object == null) {
            return i;
        }

        String string = object.toString().trim();
        if (string.startsWith("#")) {
            string = string.substring(1);
        }

        try {
            if (string.length() == 6) {
                return (int) Long.parseLong(string, 16) & 16777215;
            }

            if (string.length() == 8) {
                return (int) Long.parseLong(string, 16) & 16777215;
            }
        } catch (NumberFormatException numberFormatException) {
        }

        return i;
    }

    public static int parseArgb(Object object, int i) {
        if (object == null) {
            return i;
        }

        String string = object.toString().trim();
        if (string.startsWith("#")) {
            string = string.substring(1);
        }

        try {
            if (string.length() == 6) {
                return (int) (4278190080L | Long.parseLong(string, 16));
            }

            if (string.length() == 8) {
                return (int) Long.parseLong(string, 16);
            }
        } catch (NumberFormatException numberFormatException) {
        }

        return i;
    }
}
