package dev.clarity.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.loader.api.FabricLoader;

public final class LyricOffsets {
    private static final Map<String, double[]> MAP = new HashMap<>();
    private static boolean loaded = false;
    private static long dirtyAt = 0L;

    private LyricOffsets() {}

    public static String key(String string, String string1) {
        String string4 = string == null ? "" : string.trim();
        String string3 = String.valueOf(string1 == null ? "" : string1.trim());
        String string2 = String.valueOf(string4);
        return (string2 + " — " + string3).toLowerCase(Locale.ROOT);
    }

    public static synchronized double manual(String string) {
        load();
        double[] d = (double[]) MAP.get(string);
        return d == null ? 0.0 : d[0];
    }

    public static synchronized double auto(String string) {
        load();
        double[] d = (double[]) MAP.get(string);
        return d == null ? Double.NaN : d[1];
    }

    public static synchronized void setManual(String string, double d) {
        load();
        MAP.computeIfAbsent(string, string1 -> new double[] {0.0, Double.NaN})[0] =
                Math.max(-10.0, Math.min(10.0, d));
        dirtyAt = System.nanoTime();
    }

    public static synchronized void setAuto(String string, double d) {
        load();
        MAP.computeIfAbsent(string, string1 -> new double[] {0.0, Double.NaN})[1] = d;
        dirtyAt = System.nanoTime();
    }

    public static synchronized void flush() {
        if (dirtyAt != 0L && System.nanoTime() - dirtyAt >= 2000000000L) {
            dirtyAt = 0L;
            JsonObject jsonObject = new JsonObject();

            for (var entry : MAP.entrySet()) {
                JsonObject jsonObject1 = new JsonObject();
                if (((double[]) entry.getValue())[0] != 0.0) {
                    jsonObject1.addProperty(
                            "manual",
                            Math.round(((double[]) entry.getValue())[0] * 1000.0) / 1000.0);
                }

                if (!Double.isNaN(((double[]) entry.getValue())[1])) {
                    jsonObject1.addProperty(
                            "auto",
                            Math.round(((double[]) entry.getValue())[1] * 1000.0) / 1000.0);
                }

                if (jsonObject1.size() > 0) {
                    jsonObject.add((String) entry.getKey(), jsonObject1);
                }
            }

            try {
                Files.writeString(file(), jsonObject.toString(), StandardCharsets.UTF_8);
            } catch (Exception exception) {
            }
        }
    }

    private static void load() {
        if (!loaded) {
            loaded = true;

            try {
                Path path = file();
                if (!Files.exists(path)) {
                    return;
                }

                JsonObject jsonObject =
                        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                                .getAsJsonObject();

                for (String string : jsonObject.keySet()) {
                    JsonObject jsonObject1 = jsonObject.getAsJsonObject(string);
                    MAP.put(
                            string,
                            new double[] {
                                jsonObject1.has("manual")
                                        ? jsonObject1.get("manual").getAsDouble()
                                        : 0.0,
                                jsonObject1.has("auto")
                                        ? jsonObject1.get("auto").getAsDouble()
                                        : Double.NaN
                            });
                }
            } catch (Exception exception) {
            }
        }
    }

    private static Path file() throws Exception {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity");
        Files.createDirectories(path);
        return path.resolve("lyric_offsets.json");
    }
}
