package dev.clarity.script;

import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

final class Colors {
    private static final Map<String, Integer> CACHE =
            new LinkedHashMap(64, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Entry entry) {
                    return this.size() > 512;
                }
            };

    private Colors() {}

    static Integer parse(String string) {
        Integer integer = (Integer) CACHE.get(string);
        if (integer != null) {
            return integer;
        }

        String string1 = string.startsWith("#") ? string.substring(1) : string;

        int i;
        try {
            if (string1.length() == 6) {
                i = 0xFF000000 | Integer.parseInt(string1, 16);
            } else if (string1.length() == 8) {
                long l = Long.parseLong(string1, 16);
                i = (int) ((l & 255L) << 24 | l >>> 8);
            } else {
                if (string1.length() != 3) {
                    return null;
                }

                int n = Integer.parseInt(string1, 16);
                int j = n >> 8 & 15;
                int k = n >> 4 & 15;
                int m = n & 15;
                i = 0xFF000000 | j * 17 << 16 | k * 17 << 8 | m * 17;
            }
        } catch (NumberFormatException numberFormatException) {
            return null;
        }

        CACHE.put(string, i);
        return i;
    }

    static double lua(int i) {
        return i & 4294967295L;
    }

    static int rgba(double d, double e, double f, double g) {
        return b(g * 255.0) << 24 | b(d) << 16 | b(e) << 8 | b(f);
    }

    static int hsv(double d, double e, double f, double g) {
        int i = Color.HSBtoRGB((float) (d - Math.floor(d)), (float) c(e), (float) c(f));
        return i & 16777215 | b(g * 255.0) << 24;
    }

    static int mix(int i, int j, double d) {
        d = c(d);
        int k = 0;

        for (int b = 0; b < 32; b += 8) {
            k |= b((i >>> b & 0xFF) + ((j >>> b & 0xFF) - (i >>> b & 0xFF)) * d) << b;
        }

        return k;
    }

    static int alpha(int i, double d) {
        return i & 16777215 | b(d * 255.0) << 24;
    }

    private static int b(double d) {
        return (int) Math.max(0L, Math.min(255L, Math.round(d)));
    }

    private static double c(double d) {
        return Math.max(0.0, Math.min(1.0, d));
    }
}
