package dev.clarity.nvg;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import dev.clarity.util.ClResource;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class Emoji {
    private static final Map<String, Emoji.Entry> BY_NAME = new HashMap<>();
    private static final Map<String, Emoji.Entry> BY_SEQ = new HashMap<>();
    private static final Set<Integer> STARTS = new HashSet<>();
    private static final List<Emoji.Entry> ALL = new ArrayList<>();
    private static int cell = 48;
    private static int pad = 4;
    private static int cols = 1;
    private static int rows = 1;
    private static int maxSeq = 1;
    private static boolean loaded;
    private static boolean ok;
    private static byte[] sheetBytes;
    private static final Map<Long, Integer> IMAGES = new HashMap<>();

    private Emoji() {}

    private static synchronized void load() {
        if (!loaded) {
            loaded = true;

            try (InputStream inputStream = ClResource.stream(Emoji.class, "/assets/clarity/emoji/emoji.txt")) {
                if (inputStream != null) {
                    BufferedReader bufferedReader =
                            new BufferedReader(
                                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));

                    String string;
                    while ((string = bufferedReader.readLine()) != null) {
                        if (!string.isEmpty()) {
                            String[] strings = string.split("\t");
                            if (strings[0].startsWith("#")) {
                                cell = Integer.parseInt(strings[1]);
                                pad = Integer.parseInt(strings[2]);
                                cols = Integer.parseInt(strings[3]);
                                rows = Integer.parseInt(strings[4]);
                            } else {
                                int i = Integer.parseInt(strings[0]);
                                String[] strings1 = strings[1].split(",");
                                List<String> list =
                                        strings.length > 2 && !strings[2].isEmpty()
                                                ? List.of(strings[2].split(","))
                                                : List.of();
                                String string1 = chars(strings1[0]);
                                Emoji.Entry entry =
                                        new Emoji.Entry(
                                                i,
                                                string1,
                                                list.isEmpty() ? "" : (String) list.get(0),
                                                list);
                                ALL.add(entry);

                                for (String string2 : (Iterable<String>) list) {
                                    BY_NAME.putIfAbsent(string2, entry);
                                }

                                for (int k = 0; k < strings1.length; k++) {
                                    String string3 = chars(strings1[k]);
                                    int j = string3.codePointAt(0);
                                    if (k <= 0 || j >= 126976) {
                                        BY_SEQ.putIfAbsent(string3, entry);
                                        STARTS.add(j);
                                        maxSeq =
                                                Math.max(
                                                        maxSeq,
                                                        string3.codePointCount(
                                                                0, string3.length()));
                                    }
                                }
                            }
                        }
                    }

                    ok = !ALL.isEmpty();
                }
            } catch (Throwable throwable) {
                ok = false;
            }
        }
    }

    private static String chars(String string) {
        StringBuilder stringBuilder = new StringBuilder();

        for (String string1 : string.split("-")) {
            stringBuilder.appendCodePoint(Integer.parseInt(string1, 16));
        }

        return stringBuilder.toString();
    }

    public static boolean available() {
        if (!loaded) {
            load();
        }

        return ok;
    }

    public static Emoji.Entry byName(String string) {
        if (!loaded) {
            load();
        }

        return string == null ? null : (Emoji.Entry) BY_NAME.get(string.toLowerCase(Locale.ROOT));
    }

    static boolean mayStart(int i) {
        if (!loaded) {
            load();
        }

        return STARTS.contains(i);
    }

    static int[] match(String string, int i) {
        if (!loaded) {
            load();
        }

        int j = -1;
        int k = -1;
        int l = i;
        StringBuilder stringBuilder = new StringBuilder();

        for (int m = 0; m < maxSeq && l < string.length(); m++) {
            int n = string.codePointAt(l);
            stringBuilder.appendCodePoint(n);
            l += Character.charCount(n);
            Emoji.Entry entry = (Emoji.Entry) BY_SEQ.get(stringBuilder.toString());
            if (entry != null) {
                j = entry.index();
                k = l;
            }
        }

        if (j < 0) {
            return null;
        }

        if (k < string.length() && string.charAt(k) == '️') {
            k++;
        }

        return new int[] {j, k - i};
    }

    public static String partialAtEnd(String string) {
        if (string == null) {
            return null;
        }

        int i = string.lastIndexOf(58);
        if (i < 0 || i == string.length() - 1) {
            return null;
        }

        if (i > 0 && !Character.isWhitespace(string.charAt(i - 1))) {
            return null;
        }

        String string1 = string.substring(i + 1);
        if (string1.length() >= 2 && string1.length() <= 32) {
            for (int j = 0; j < string1.length(); j++) {
                char c = string1.charAt(j);
                if (!Character.isLetterOrDigit(c) && c != '_' && c != '+' && c != '-') {
                    return null;
                }
            }

            return string1.toLowerCase(Locale.ROOT);
        } else {
            return null;
        }
    }

    public static List<Emoji.Entry> search(String string, int i) {
        if (!loaded) {
            load();
        }

        ArrayList<Emoji.Entry> arrayList = new ArrayList<>();
        if (string != null && !string.isEmpty()) {
            string = string.toLowerCase(Locale.ROOT);
            Set<Emoji.Entry> set = Collections.newSetFromMap(new IdentityHashMap<>());
            Emoji.Entry entry = (Emoji.Entry) BY_NAME.get(string);
            if (entry != null) {
                arrayList.add(entry);
                set.add(entry);
            }

            for (int j = 0; j < 2 && arrayList.size() < i; j++) {
                label52:
                for (var entry1 : (Iterable<Emoji.Entry>) ALL) {
                    if (arrayList.size() < i) {
                        if (!set.contains(entry1)) {
                            for (String string1 : entry1.names()) {
                                boolean bl =
                                        j == 0
                                                ? string1.startsWith(string)
                                                : string1.contains(string);
                                if (bl) {
                                    arrayList.add(entry1);
                                    set.add(entry1);
                                    continue label52;
                                }
                            }
                        }
                        continue;
                    }
                }
            }

            return arrayList;
        } else {
            return arrayList;
        }
    }

    public static String bestName(Emoji.Entry entry, String string) {
        for (String string1 : entry.names()) {
            if (string1.startsWith(string)) {
                return string1;
            }
        }

        for (String string2 : entry.names()) {
            if (string2.contains(string)) {
                return string2;
            }
        }

        return entry.name();
    }

    private static int image(long l) {
        Integer integer = (Integer) IMAGES.get(l);
        if (integer != null && integer > 0) {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.ints(0);
                IntBuffer intBuffer1 = memoryStack.ints(0);
                NanoVG.nvgImageSize(l, integer, intBuffer, intBuffer1);
                if (intBuffer.get(0) == sheetW() && intBuffer1.get(0) == sheetH()) {
                    return integer;
                }
            }
        }

        if (integer != null && integer < 0) {
            return -1;
        }

        try {
            if (sheetBytes == null) {
                try (InputStream inputStream = ClResource.stream(Emoji.class, "/assets/clarity/emoji/sheet.png")) {
                    sheetBytes = inputStream == null ? new byte[0] : inputStream.readAllBytes();
                }
            }

            if (sheetBytes.length == 0) {
                IMAGES.put(l, -1);
                return -1;
            }

            ByteBuffer byteBuffer = MemoryUtil.memAlloc(sheetBytes.length);

            try {
                byteBuffer.put(sheetBytes).flip();
                int i = NanoVG.nvgCreateImageMem(l, 1, byteBuffer);
                IMAGES.put(l, i > 0 ? i : -1);
                return i > 0 ? i : -1;
            } finally {
                MemoryUtil.memFree(byteBuffer);
            }
        } catch (Throwable throwable1) {
            IMAGES.put(l, -1);
            return -1;
        }
    }

    public static void forget(long l) {
        IMAGES.remove(l);
    }

    private static int stride() {
        return cell + pad * 2;
    }

    private static int sheetW() {
        return cols * stride();
    }

    private static int sheetH() {
        return rows * stride();
    }

    static void draw(long l, int i, float f, float g, float h, float j) {
        if (!(j <= 0.003F)) {
            int k = image(l);
            if (k > 0) {
                float m = h / cell;
                float n = i % cols * stride() + pad;
                float o = i / cols * stride() + pad;
                NanoVG.nvgSave(l);

                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgImagePattern(
                            l,
                            f - n * m,
                            g - o * m,
                            sheetW() * m,
                            sheetH() * m,
                            0.0F,
                            k,
                            Math.min(1.0F, j),
                            nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRect(l, f, g, h, h);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                } finally {
                    NanoVG.nvgRestore(l);
                }
            }
        }
    }

    public static final class Entry {
        private final int index;
        private final String chars;
        private final String name;
        private final List<String> names;

        Entry(int i, String string, String string1, List<String> list) {
            this.index = i;
            this.chars = string;
            this.name = string1;
            this.names = list;
        }

        public int index() {
            return this.index;
        }

        public String chars() {
            return this.chars;
        }

        public String name() {
            return this.name;
        }

        public List<String> names() {
            return this.names;
        }
    }
}
