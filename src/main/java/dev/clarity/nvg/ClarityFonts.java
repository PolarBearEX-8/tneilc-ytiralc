package dev.clarity.nvg;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import dev.clarity.util.ClResource;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryUtil;

public final class ClarityFonts {
    public static final String INTER = "inter";
    public static final String INTER_MEDIUM = "inter-med";
    public static final String INTER_SEMIBOLD = "inter-sb";
    public static final LinkedHashMap<String, String> FAMILIES = new LinkedHashMap<>();
    private static final List<ByteBuffer> RETAINED = new ArrayList<>();
    private static boolean loaded = false;
    private static final String[][] FALLBACKS =
            new String[][] {
                {"clarity-symbols", "ClaritySymbols"},
                {"clarity-ext", "ClarityExtended"},
                {"clarity-ext2", "ClarityExtended2"},
                {"clarity-cjk", "ClarityCJK"}
            };
    private static final Map<Long, List> CHAINS = new HashMap<>();
    public static final String SYMBOLS = "clarity-symbols";

    public static String key(String string) {
        String string1 = string == null ? null : (String) FAMILIES.get(string);
        return string1 != null && !"Inter".equals(string1)
                ? string1.toLowerCase(Locale.ROOT)
                : "inter";
    }

    private ClarityFonts() {}

    public static void loadAll(long l) {
        if (!loaded) {
            loadInterInto(l);
            loaded = true;
        }
    }

    public static void loadInterInto(long l) {
        tryLoad(l, "inter", "Inter-Regular");
        tryLoad(l, "inter-med", "Inter-Medium");
        tryLoad(l, "inter-sb", "Inter-SemiBold");
        List list = loadFallbacks(l);

        for (String string : new String[] {"inter", "inter-med", "inter-sb"}) {
            addChain(l, string, list);
        }
    }

    public static void loadInto(long l) {
        loadInterInto(l);
        List list = loadFallbacks(l);

        for (var entry : FAMILIES.entrySet()) {
            if (!"Inter".equals(entry.getKey())) {
                String string = key((String) entry.getKey());
                String string1 = (String) entry.getValue();
                String[][] strings2 = new String[3][];
                String[] strings3 = new String[] {string, null, null};
                String string2 = String.valueOf(string1);
                strings3[1] = string2 + "-Regular";
                strings3[2] = "inter";
                strings2[0] = strings3;
                strings3 = new String[3];
                String string3 = String.valueOf(string);
                strings3[0] = string3 + "-med";
                String string4 = String.valueOf(string1);
                strings3[1] = string4 + "-Medium";
                strings3[2] = "inter-med";
                strings2[1] = strings3;
                strings3 = new String[3];
                String string5 = String.valueOf(string);
                strings3[0] = string5 + "-sb";
                String string6 = String.valueOf(string1);
                strings3[1] = string6 + "-SemiBold";
                strings3[2] = "inter-sb";
                strings2[2] = strings3;
                String[][] strings = strings2;

                for (String[] strings1 : strings) {
                    if (tryLoad(l, strings1[0], strings1[1])) {
                        NanoVG.nvgAddFallbackFont(l, strings1[0], strings1[2]);
                        addChain(l, strings1[0], list);
                    }
                }
            }
        }
    }

    private static List loadFallbacks(long l) {
        List list = (List) CHAINS.get(l);
        if (list != null
                && NanoVG.nvgFindFont(l, list.isEmpty() ? "clarity-symbols" : (CharSequence) list.get(0))
                        >= 0) {
            return list;
        }

        ArrayList arrayList = new ArrayList<>();

        for (String[] strings : FALLBACKS) {
            if (NanoVG.nvgFindFont(l, strings[0]) >= 0 || tryLoad(l, strings[0], strings[1])) {
                arrayList.add(strings[0]);
            }
        }

        CHAINS.put(l, arrayList);
        return arrayList;
    }

    private static void addChain(long l, String string, List list) {
        if (NanoVG.nvgFindFont(l, string) >= 0) {
            for (String string1 : (Iterable<String>) list) {
                NanoVG.nvgAddFallbackFont(l, string, string1);
            }
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static void free() {
        for (ByteBuffer byteBuffer : (Iterable<ByteBuffer>) RETAINED) {
            MemoryUtil.memFree(byteBuffer);
        }

        RETAINED.clear();
        loaded = false;
    }

    private static boolean tryLoad(long l, String string, String string1) {
        String string2 = String.valueOf(string1);
        ByteBuffer byteBuffer = readQuietly("/fonts/" + string2 + ".ttf");
        if (byteBuffer == null) {
            String string3 = String.valueOf(string1);
            byteBuffer = readQuietly("/assets/clarity/fonts/" + string3 + ".ttf");
        }

        if (byteBuffer == null) {
            return false;
        }

        RETAINED.add(byteBuffer);
        return NanoVG.nvgCreateFontMem(l, string, byteBuffer, false) >= 0;
    }

    private static ByteBuffer readQuietly(String string) {
        byte[] b = readBytes(string);
        if (b == null) {
            return null;
        }

        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);
        byteBuffer.put(b).flip();
        return byteBuffer;
    }

    private static byte[] readBytes(String string) {
        try (InputStream inputStream = ClResource.stream(ClarityFonts.class, string)) {
            if (inputStream != null) {
                return inputStream.readAllBytes();
            }
        } catch (IOException iOException2) {
        }

        String string1 = string.startsWith("/") ? string.substring(1) : string;
        ClassLoader[] classLoaders =
                new ClassLoader[] {
                    Thread.currentThread().getContextClassLoader(),
                    ClarityFonts.class.getClassLoader(),
                    ClassLoader.getSystemClassLoader()
                };

        for (ClassLoader classLoader : classLoaders) {
            if (classLoader != null) {
                try (InputStream inputStream1 = classLoader.getResourceAsStream(string1)) {
                    if (inputStream1 != null) {
                        return inputStream1.readAllBytes();
                    }
                } catch (IOException iOException1) {
                }
            }
        }

        String string2 = System.getProperty("clarity.resources.jar");
        if (string2 != null) {
            try (ZipFile zipFile = new ZipFile(string2)) {
                ZipEntry zipEntry = zipFile.getEntry(string1);
                if (zipEntry != null) {
                    try (InputStream inputStream2 = zipFile.getInputStream(zipEntry)) {
                        return inputStream2.readAllBytes();
                    }
                }
            } catch (IOException iOException) {
            }
        }

        return null;
    }

    static {
        FAMILIES.put("Inter", "Inter");
        FAMILIES.put("Roboto", "Roboto");
        FAMILIES.put("Poppins", "Poppins");
        FAMILIES.put("Montserrat", "Montserrat");
        FAMILIES.put("Outfit", "Outfit");
        FAMILIES.put("JetBrains Mono", "JetBrainsMono");
        FAMILIES.put("Pixelify Sans", "PixelifySans");
    }
}
