package dev.clarity.nvg;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import dev.clarity.util.ClResource;

public final class Glyphs {
    private static int[] starts;
    private static int[] ends;
    private static boolean loaded;

    private Glyphs() {}

    private static synchronized void load() {
        if (!loaded) {
            loaded = true;

            try (InputStream inputStream = ClResource.stream(Glyphs.class, "/assets/clarity/fonts/coverage.bin")) {
                if (inputStream != null) {
                    DataInputStream dataInputStream =
                            new DataInputStream(new BufferedInputStream(inputStream));
                    int i = dataInputStream.readInt();
                    int[] j = new int[i];
                    int[] k = new int[i];

                    for (int l = 0; l < i; l++) {
                        j[l] = dataInputStream.readInt();
                        k[l] = dataInputStream.readInt();
                    }

                    starts = j;
                    ends = k;
                }
            } catch (Throwable throwable) {
                starts = null;
                ends = null;
            }
        }
    }

    public static boolean covered(int i) {
        if (i < 592) {
            return true;
        }

        if (!loaded) {
            load();
        }

        int[] j = starts;
        int[] k = ends;
        if (j == null) {
            return true;
        }

        int l = 0;
        int m = j.length - 1;

        while (l <= m) {
            int n = l + m >>> 1;
            if (i < j[n]) {
                m = n - 1;
            } else {
                if (i <= k[n]) {
                    return true;
                }

                l = n + 1;
            }
        }

        return false;
    }

    public static boolean invisible(int i) {
        if (i == 8205 || i == 8204 || i == 8203 || i == 8288 || i == 65279) {
            return true;
        } else if (i >= 65024 && i <= 65039) {
            return true;
        } else if (i >= 917504 && i <= 917999) {
            return true;
        } else if (i >= 8206 && i <= 8207) {
            return true;
        } else if (i >= 8234 && i <= 8238) {
            return true;
        } else {
            return i >= 8294 && i <= 8297 ? true : Character.getType(i) == 16 && i != 173;
        }
    }

    public static String substitute(int i) {
        String string = Normalizer.normalize(new String(Character.toChars(i)), Form.NFKC);
        boolean bl = !string.isEmpty();
        int j = 0;

        while (bl && j < string.length()) {
            int k = string.codePointAt(j);
            if (!covered(k) && !invisible(k)) {
                bl = false;
            }

            j += Character.charCount(k);
        }

        if (bl) {
            return string;
        }

        String string1 = Normalizer.normalize(string, Form.NFD).replaceAll("\\p{M}+", "");
        return !string1.isEmpty() && string1.codePoints().allMatch(Glyphs::covered)
                ? string1
                : "?";
    }
}
