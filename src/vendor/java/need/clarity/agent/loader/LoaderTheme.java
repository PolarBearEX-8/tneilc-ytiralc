package need.clarity.agent.loader;

import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

final class LoaderTheme {
    private float[] bg = rgb(LoaderTheme.Palette.DEFAULT.bg);
    private float[] surface = rgb(LoaderTheme.Palette.DEFAULT.surface);
    private float[] border = rgb(LoaderTheme.Palette.DEFAULT.border);
    private float[] text = rgb(LoaderTheme.Palette.DEFAULT.text);
    private float[] muted = rgb(LoaderTheme.Palette.DEFAULT.muted);
    private float[] accent = rgb(LoaderTheme.Palette.DEFAULT.accent);
    private float[] accent2 = rgb(LoaderTheme.Palette.DEFAULT.accent2);
    private LoaderTheme.Palette target = LoaderTheme.Palette.DEFAULT;

    LoaderTheme.Palette target() {
        return this.target;
    }

    void setTarget(LoaderTheme.Palette palette) {
        this.target = palette;
    }

    void snap() {
        this.update(1.0F, 0.0);
    }

    void update(float f, double d) {
        LoaderTheme.Palette palette = this.target;
        lerp(this.bg, palette.bg, f);
        lerp(this.surface, palette.surface, f);
        lerp(this.border, palette.border, f);
        lerp(this.text, palette.text, f);
        lerp(this.muted, palette.muted, f);
        if (palette.chroma) {
            double e = d / 12.0;
            lerp(this.accent, hsv((float) (e % 1.0), 0.62F, 1.0F), Math.min(1.0F, f * 3.0F));
            lerp(
                    this.accent2,
                    hsv((float) ((e + 0.07) % 1.0), 0.78F, 0.78F),
                    Math.min(1.0F, f * 3.0F));
        } else {
            lerp(this.accent, palette.accent, f);
            lerp(this.accent2, palette.accent2, f);
        }
    }

    boolean settled() {
        LoaderTheme.Palette palette = this.target;
        return palette.chroma
                ? false
                : near(this.bg, palette.bg)
                        && near(this.surface, palette.surface)
                        && near(this.border, palette.border)
                        && near(this.text, palette.text)
                        && near(this.muted, palette.muted)
                        && near(this.accent, palette.accent)
                        && near(this.accent2, palette.accent2);
    }

    private static boolean near(float[] f, int i) {
        float[] g = rgb(i);

        for (int j = 0; j < 3; j++) {
            if (Math.abs(g[j] - f[j]) > 0.5F) {
                return false;
            }
        }

        return true;
    }

    Color bg() {
        return c(this.bg, 255);
    }

    Color surface() {
        return c(this.surface, 255);
    }

    Color border() {
        return c(this.border, 255);
    }

    Color text() {
        return c(this.text, 255);
    }

    Color muted() {
        return c(this.muted, 255);
    }

    Color accent() {
        return c(this.accent, 255);
    }

    Color accent2() {
        return c(this.accent2, 255);
    }

    Color accent(int i) {
        return c(this.accent, i);
    }

    Color accent2(int i) {
        return c(this.accent2, i);
    }

    Color border(int i) {
        return c(this.border, i);
    }

    Color surface(int i) {
        return c(this.surface, i);
    }

    Color text(int i) {
        return c(this.text, i);
    }

    Color onAccent() {
        float f =
                (0.299F * this.accent[0] + 0.587F * this.accent[1] + 0.114F * this.accent[2])
                        / 255.0F;
        return f > 0.62F ? new Color(1053466) : Color.WHITE;
    }

    private static Color c(float[] f, int i) {
        return new Color(clamp(f[0]), clamp(f[1]), clamp(f[2]), i);
    }

    private static int clamp(float f) {
        return Math.max(0, Math.min(255, Math.round(f)));
    }

    private static float[] rgb(int i) {
        return new float[] {i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF};
    }

    private static void lerp(float[] f, int i, float g) {
        float[] h = rgb(i);

        for (int j = 0; j < 3; j++) {
            f[j] += (h[j] - f[j]) * g;
        }
    }

    static int hsv(float f, float g, float h) {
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

    static String toPref(LoaderTheme.Palette palette) {
        String string9 = palette.name().replace('|', ' ');
        int i = palette.bg();
        int j = palette.surface();
        int k = palette.border();
        int l = palette.text();
        int m = palette.muted();
        int n = palette.accent();
        String string8 = String.valueOf(palette.chroma());
        String string7 = String.valueOf(palette.accent2());
        String string6 = String.valueOf(n);
        String string5 = String.valueOf(m);
        String string4 = String.valueOf(l);
        String string3 = String.valueOf(k);
        String string2 = String.valueOf(j);
        String string1 = String.valueOf(i);
        String string = String.valueOf(string9);
        return string + "|" + string1 + "|" + string2 + "|" + string3 + "|"
                + string4 + "|" + string5 + "|" + string6 + "|" + string7
                + "|" + string8;
    }

    static LoaderTheme.Palette fromPref(String string) {
        try {
            if (string != null && !string.isEmpty()) {
                String[] strings = string.split("\\|");
                return strings.length < 9
                        ? null
                        : new LoaderTheme.Palette(
                                strings[0],
                                Integer.parseInt(strings[1]),
                                Integer.parseInt(strings[2]),
                                Integer.parseInt(strings[3]),
                                Integer.parseInt(strings[4]),
                                Integer.parseInt(strings[5]),
                                Integer.parseInt(strings[6]),
                                Integer.parseInt(strings[7]),
                                Boolean.parseBoolean(strings[8]),
                                true);
            } else {
                return null;
            }
        } catch (Exception exception) {
            return null;
        }
    }

    static LoaderTheme.Palette read(Path path) {
        if (path == null) {
            return LoaderTheme.Palette.DEFAULT;
        }

        try {
            Path path1 = path.resolve("clarity_config.json");
            if (!Files.isRegularFile(path1)) {
                return LoaderTheme.Palette.DEFAULT;
            }

            Object object = JsonLite.parse(Files.readString(path1, StandardCharsets.UTF_8));
            Map map = JsonLite.obj(object, "__theme");
            Map map1 = JsonLite.obj(object, "Click GUI");
            Map map2 = JsonLite.obj(map1, "values");
            String string = JsonLite.str(map2, "Theme");
            if (map == null) {
                return new LoaderTheme.Palette(
                        string != null ? string : "TokyoNight",
                        LoaderTheme.Palette.DEFAULT.bg,
                        LoaderTheme.Palette.DEFAULT.surface,
                        LoaderTheme.Palette.DEFAULT.border,
                        LoaderTheme.Palette.DEFAULT.text,
                        LoaderTheme.Palette.DEFAULT.muted,
                        LoaderTheme.Palette.DEFAULT.accent,
                        LoaderTheme.Palette.DEFAULT.accent2,
                        false,
                        true);
            }

            if (Boolean.FALSE.equals(JsonLite.bool(map, "enabled"))) {
                return LoaderTheme.Palette.DEFAULT;
            }

            int i = hex(JsonLite.str(map, "accent"), LoaderTheme.Palette.DEFAULT.accent);
            int j = hex(JsonLite.str(map, "accent2"), LoaderTheme.Palette.DEFAULT.accent2);
            int k = hex(JsonLite.str(map, "surface"), LoaderTheme.Palette.DEFAULT.surface);
            int l = hex(JsonLite.str(map, "border"), LoaderTheme.Palette.DEFAULT.border);
            boolean bl = luma(k) > 140;
            int m = bl ? mix(k, 16777215, 0.45F) : mix(k, 0, 0.45F);
            int n = map.get("background") instanceof String string1 ? hex(string1, m) : m;
            int o = hex(JsonLite.str(map, "text"), bl ? 1447965 : 15592944);
            int p = hex(JsonLite.str(map, "muted"), bl ? 6120048 : 9145235);
            boolean bl1 =
                    Boolean.TRUE.equals(JsonLite.bool(map, "chroma")) || "Chroma".equals(string);
            if (string == null) {
                string = bl1 ? "Chroma" : "Custom";
            }

            return new LoaderTheme.Palette(string, n, k, l, o, p, i, j, bl1, true);
        } catch (Exception exception) {
            return LoaderTheme.Palette.DEFAULT;
        }
    }

    static int hex(String string, int i) {
        if (string == null) {
            return i;
        }

        try {
            String string1 = string.trim();
            if (string1.startsWith("#")) {
                string1 = string1.substring(1);
            }

            if (string1.length() == 8) {
                string1 = string1.substring(2);
            }

            if (string1.length() == 3) {
                char c = string1.charAt(0);
                char d = string1.charAt(0);
                char e = string1.charAt(1);
                char f = string1.charAt(1);
                String string7 = String.valueOf(string1.charAt(2));
                String string6 = String.valueOf(string1.charAt(2));
                String string5 = String.valueOf(f);
                String string4 = String.valueOf(e);
                String string3 = String.valueOf(d);
                String string2 = String.valueOf(c);
                string1 = string2 + string3 + string4 + string5 + string6 + string7;
            }

            return Integer.parseInt(string1, 16) & 16777215;
        } catch (Exception exception) {
            return i;
        }
    }

    static int luma(int i) {
        return (int) (0.299 * (i >> 16 & 0xFF) + 0.587 * (i >> 8 & 0xFF) + 0.114 * (i & 0xFF));
    }

    static int mix(int i, int j, float f) {
        int k = Math.round((i >> 16 & 0xFF) * (1.0F - f) + (j >> 16 & 0xFF) * f);
        int l = Math.round((i >> 8 & 0xFF) * (1.0F - f) + (j >> 8 & 0xFF) * f);
        int m = Math.round((i & 0xFF) * (1.0F - f) + (j & 0xFF) * f);
        return k << 16 | l << 8 | m;
    }

    record Palette(
            String name,
            int bg,
            int surface,
            int border,
            int text,
            int muted,
            int accent,
            int accent2,
            boolean chroma,
            boolean fromConfig) {
        static final LoaderTheme.Palette DEFAULT =
                new LoaderTheme.Palette(
                        "Mono", 657932, 1381656, 2829107, 16053495, 9211029, 15592946, 11842750,
                        false, false);

    }
}
