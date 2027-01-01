package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class Theme {
    public int accent;
    public int accent2;
    public int bg;
    public int surface;
    public int border;
    public int text;
    public int muted;
    public boolean light;

    public static Theme from(Map<String, String> map) {
        Theme theme = new Theme();
        theme.accent = 0xFF000000 | hex((String) map.get("accent"), 8037111);
        theme.accent2 = 0xFF000000 | hex((String) map.get("accent2"), 4020641);
        theme.bg = 0xFF000000 | hex((String) map.get("background"), 724503);
        theme.surface = 0xFF000000 | hex((String) map.get("surface"), 1448742);
        theme.border = 0xFF000000 | hex((String) map.get("border"), 2765122);
        theme.light = luma(theme.surface) > 0.55F;
        theme.text = 0xFF000000 | hex((String) map.get("text"), theme.light ? 1447965 : 15592944);
        theme.muted =
                0xFF000000 | hex((String) map.get("muted"), theme.light ? 6120048 : 9145235);
        if (theme.light && luma(theme.text) > 0.6F) {
            theme.text = -15329251;
            theme.muted = -10657168;
        }

        return theme;
    }

    public static Theme lerp(Theme theme, Theme theme1, float f) {
        Theme theme2 = new Theme();
        theme2.accent = mix(theme.accent, theme1.accent, f);
        theme2.accent2 = mix(theme.accent2, theme1.accent2, f);
        theme2.bg = mix(theme.bg, theme1.bg, f);
        theme2.surface = mix(theme.surface, theme1.surface, f);
        theme2.border = mix(theme.border, theme1.border, f);
        theme2.text = mix(theme.text, theme1.text, f);
        theme2.muted = mix(theme.muted, theme1.muted, f);
        theme2.light = f < 0.5F ? theme.light : theme1.light;
        return theme2;
    }

    public static int hex(String string, int i) {
        if (string == null) {
            return i;
        }

        string = string.trim();
        if (string.startsWith("#")) {
            string = string.substring(1);
        }

        if (string.length() == 3) {
            char c = string.charAt(0);
            char d = string.charAt(0);
            char e = string.charAt(1);
            char f = string.charAt(1);
            String string6 = String.valueOf(string.charAt(2));
            String string5 = String.valueOf(string.charAt(2));
            String string4 = String.valueOf(f);
            String string3 = String.valueOf(e);
            String string2 = String.valueOf(d);
            String string1 = String.valueOf(c);
            string = string1 + string2 + string3 + string4 + string5 + string6;
        }

        try {
            return Integer.parseInt(string.substring(0, Math.min(6, string.length())), 16)
                    & 16777215;
        } catch (Exception exception) {
            return i;
        }
    }

    public static String toHex(int i) {
        return String.format("#%06X", i & 16777215);
    }

    public static int a(int i, float f) {
        int j = i >>> 24 & 0xFF;
        int k = Math.round(j * Math.max(0.0F, Math.min(1.0F, f)));
        return k << 24 | i & 16777215;
    }

    public static int mix(int i, int j, float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        int k = Math.round((i >>> 24 & 0xFF) + ((j >>> 24 & 0xFF) - (i >>> 24 & 0xFF)) * f);
        int l = Math.round((i >> 16 & 0xFF) + ((j >> 16 & 0xFF) - (i >> 16 & 0xFF)) * f);
        int m = Math.round((i >> 8 & 0xFF) + ((j >> 8 & 0xFF) - (i >> 8 & 0xFF)) * f);
        int n = Math.round((i & 0xFF) + ((j & 0xFF) - (i & 0xFF)) * f);
        return k << 24 | l << 16 | m << 8 | n;
    }

    public static float luma(int i) {
        return ((i >> 16 & 0xFF) * 0.299F + (i >> 8 & 0xFF) * 0.587F + (i & 0xFF) * 0.114F)
                / 255.0F;
    }

    public static int onColor(int i) {
        return luma(i) > 0.62F ? -15658216 : -1;
    }

    public static float[] rgbToHsv(int i) {
        float f = (i >> 16 & 0xFF) / 255.0F;
        float g = (i >> 8 & 0xFF) / 255.0F;
        float h = (i & 0xFF) / 255.0F;
        float j = Math.max(f, Math.max(g, h));
        float k = Math.min(f, Math.min(g, h));
        float l = j - k;
        float m = 0.0F;
        if (l > 1.0E-6F) {
            if (j == f) {
                m = (g - h) / l % 6.0F;
            } else if (j == g) {
                m = (h - f) / l + 2.0F;
            } else {
                m = (f - g) / l + 4.0F;
            }

            m /= 6.0F;
            if (m < 0.0F) {
                m++;
            }
        }

        return new float[] {m, j <= 0.0F ? 0.0F : l / j, j};
    }

    public static int hsvToRgb(float f, float g, float h) {
        f = (f % 1.0F + 1.0F) % 1.0F;
        float i = h * g;
        float j = i * (1.0F - Math.abs(f * 6.0F % 2.0F - 1.0F));
        float k = h - i;
        int o = (int) (f * 6.0F);
        float l;
        float m;
        float n;
        switch (o) {
            case 0:
                l = i;
                m = j;
                n = 0.0F;
                break;
            case 1:
                l = j;
                m = i;
                n = 0.0F;
                break;
            case 2:
                l = 0.0F;
                m = i;
                n = j;
                break;
            case 3:
                l = 0.0F;
                m = j;
                n = i;
                break;
            case 4:
                l = j;
                m = 0.0F;
                n = i;
                break;
            default:
                l = i;
                m = 0.0F;
                n = j;
        }

        return Math.round((l + k) * 255.0F) << 16
                | Math.round((m + k) * 255.0F) << 8
                | Math.round((n + k) * 255.0F);
    }
}
