package dev.clarity.nvg;

import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.Clarity;
import dev.clarity.modules.utility.NameProtect;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class RichText {
    private static final int CACHE = 4096;
    private static final Map<String, Object> cache =
            new LinkedHashMap(256, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Entry entry) {
                    return this.size() > 4096;
                }
            };
    private static volatile boolean emojiOff = false;
    private static final float EMOJI_EM = 1.18F;
    private static final float EMOJI_ADV = 1.3F;
    private static final float[] B = new float[4];

    private RichText() {}

    public static void emojiFailed(Throwable throwable) {
        if (!emojiOff) {
            emojiOff = true;
            synchronized (cache) {
                cache.clear();
            }

            try {
                Clarity.LOGGER.error("[Clarity] Emoji drawing failed; emoji are shown as text from now on", throwable);
            } catch (Throwable throwable1) {
            }
        }
    }

    public static Object prepare(String string) {
        if (string != null && !string.isEmpty()) {
            if (NameProtect.active()) {
                string = NameProtect.maybeReplace(string);
            }

            if (simple(string)) {
                return string;
            }

            synchronized (cache) {
                Object object = cache.get(string);
                if (object != null) {
                    return object;
                }
            }

            Object object1 = build(string);
            synchronized (cache) {
                cache.put(string, object1);
                return object1;
            }
        } else {
            return string == null ? "" : string;
        }
    }

    private static boolean simple(String string) {
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (c >= 592 || c == ':') {
                return false;
            }
        }

        return true;
    }

    private static Object build(String string) {
        ArrayList arrayList = new ArrayList<>();
        StringBuilder stringBuilder = new StringBuilder(string.length());
        boolean bl = false;
        int i = 0;
        int j = string.length();

        while (i < j) {
            int k = string.codePointAt(i);
            if (!emojiOff
                    && k == 58
                    && (i == 0 || !Character.isLetterOrDigit(string.charAt(i - 1)))) {
                int l = shortcodeEnd(string, i);
                if (l > 0 && l + 1 < j && Character.isLetterOrDigit(string.charAt(l + 1))) {
                    l = -1;
                }

                if (l > 0) {
                    Emoji.Entry entry = Emoji.byName(string.substring(i + 1, l));
                    if (entry != null) {
                        if (stringBuilder.length() > 0) {
                            arrayList.add(stringBuilder.toString());
                            stringBuilder.setLength(0);
                        }

                        arrayList.add(entry.index());
                        bl = true;
                        i = l + 1;
                        continue;
                    }
                }
            }

            boolean bl1 =
                    k < 169
                            && i + 1 < j
                            && (string.charAt(i + 1) == '️' || string.charAt(i + 1) == 8419);
            if (!emojiOff && (k >= 169 || bl1) && Emoji.mayStart(k)) {
                int[] n = Emoji.match(string, i);
                if (n != null) {
                    if (stringBuilder.length() > 0) {
                        arrayList.add(stringBuilder.toString());
                        stringBuilder.setLength(0);
                    }

                    arrayList.add(n[0]);
                    bl = true;
                    i += n[1];
                    if (i < j) {
                        int m = string.codePointAt(i);
                        if (m >= 127995 && m <= 127999) {
                            i += Character.charCount(m);
                        }
                    }
                    continue;
                }
            }

            int o = Character.charCount(k);
            if (k < 592 || Glyphs.covered(k)) {
                stringBuilder.appendCodePoint(k);
            } else if (!Glyphs.invisible(k)) {
                stringBuilder.append(Glyphs.substitute(k));
            }

            i += o;
        }

        if (!bl) {
            return stringBuilder.toString();
        }

        if (stringBuilder.length() > 0) {
            arrayList.add(stringBuilder.toString());
        }

        return new RichText.Layout(arrayList.toArray());
    }

    private static int shortcodeEnd(String string, int i) {
        int j = i + 1;

        for (int k = Math.min(string.length(), i + 42); j < k; j++) {
            char c = string.charAt(j);
            if (c == ':') {
                return j > i + 1 ? j : -1;
            }

            if ((c < 'a' || c > 'z')
                    && (c < 'A' || c > 'Z')
                    && (c < '0' || c > '9')
                    && c != '_'
                    && c != '+'
                    && c != '-') {
                return -1;
            }
        }

        return -1;
    }

    public static float width(long l, RichText.Layout layout, float f) {
        float g = 0.0F;

        for (Object object : layout.items) {
            if (object instanceof String string) {
                g += NanoVG.nvgTextBounds(l, 0.0F, 0.0F, string, B);
            } else {
                g += f * 1.3F;
            }
        }

        return g;
    }

    public static float draw(
            long l, RichText.Layout layout, float f, float g, int i, float h, float j) {
        float k = width(l, layout, h);
        float m = f;
        if ((i & 2) != 0) {
            m = f - k / 2.0F;
        } else if ((i & 4) != 0) {
            m = f - k;
        }

        float n;
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            FloatBuffer floatBuffer = memoryStack.floats(0.0F);
            FloatBuffer floatBuffer1 = memoryStack.floats(0.0F);
            FloatBuffer floatBuffer2 = memoryStack.floats(0.0F);
            NanoVG.nvgTextMetrics(l, floatBuffer, floatBuffer1, floatBuffer2);
            float o = floatBuffer.get(0);
            float p = floatBuffer1.get(0);
            if ((i & 8) != 0) {
                n = g + o;
            } else if ((i & 16) != 0) {
                n = g + (o + p) / 2.0F;
            } else if ((i & 32) != 0) {
                n = g + p;
            } else {
                n = g;
            }
        }

        float r = h * 1.18F;
        float s = n - h * 0.36F - r / 2.0F;
        int t = i & 120;
        NanoVG.nvgTextAlign(l, 1 | (t == 0 ? 64 : t));
        float u = m;

        for (Object object : layout.items) {
            if (object instanceof String string) {
                u = NanoVG.nvgText(l, u, g, string);
            } else {
                float q = h * 1.3F;
                Emoji.draw(l, (Integer) object, u + (q - r) / 2.0F, s, r, j);
                u += q;
            }
        }

        NanoVG.nvgTextAlign(l, i);
        return u;
    }

    public static final class Layout {
        final Object[] items;

        Layout(Object[] objects) {
            this.items = objects;
        }
    }
}
