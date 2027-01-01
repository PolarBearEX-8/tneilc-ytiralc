package dev.clarity.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

final class Musixmatch {
    private static final String ROOT = "https://apic-desktop.musixmatch.com/ws/1.1/";
    private static final String APP = "web-desktop-app-v1.0";
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Musixmatch/0.19.4 Chrome/58.0.3029.110 Electron/1.7.6 Safari/537.36";
    private static final HttpClient HTTP =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5L))
                    .followRedirects(Redirect.NORMAL)
                    .build();
    private static final Object LOCK = new Object();
    private static String token;
    private static long blockedUntil;

    private Musixmatch() {}

    static List<LyricsStore.Line> richsync(String string, String string1, String string2, double d) {
        try {
            if (System.currentTimeMillis() < blockedUntil) {
                return null;
            }

            String string3 = token();
            if (string3 == null) {
                return null;
            }

            StringBuilder stringBuilder = new StringBuilder("matcher.track.get?q_track=").append(enc(string));
            if (string1 != null && !string1.isBlank()) {
                stringBuilder.append("&q_artist=").append(enc(string1));
            }

            if (string2 != null && !string2.isBlank()) {
                stringBuilder.append("&q_album=").append(enc(string2));
            }

            if (d > 0.0) {
                stringBuilder
                        .append("&q_duration=")
                        .append(Math.round(d))
                        .append("&f_subtitle_length=")
                        .append(Math.round(d))
                        .append("&f_subtitle_length_max_deviation=3");
            }

            JsonObject jsonObject = call(stringBuilder.toString());
            if (jsonObject != null && jsonObject.has("track")) {
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("track");
                if (num(jsonObject1, "instrumental") == 1.0) {
                    return List.of();
                }

                if (num(jsonObject1, "has_richsync") != 1.0) {
                    return null;
                }

                long l = (long) num(jsonObject1, "track_id");
                double e = num(jsonObject1, "track_length");
                if (d > 0.0 && e > 0.0 && Math.abs(e - d) > 6.0) {
                    return null;
                }

                String string8;
                if (d > 0.0) {
                    String string5 = String.valueOf(Math.round(d));
                    string8 = "&f_richsync_length=" + string5 + "&f_richsync_length_max_deviation=3";
                } else {
                    string8 = "";
                }

                String string7 = String.valueOf(string8);
                String string6 = String.valueOf(l);
                JsonObject jsonObject2 = call("track.richsync.get?track_id=" + string6 + string7);
                if (jsonObject2 != null && jsonObject2.has("richsync")) {
                    String string4 = str(jsonObject2.getAsJsonObject("richsync"), "richsync_body");
                    return string4.isBlank() ? null : parse(string4);
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    static List<LyricsStore.Line> parse(String string) {
        JsonElement jsonElement = JsonParser.parseString(string);
        if (!jsonElement.isJsonArray()) {
            return null;
        }

        ArrayList<LyricsStore.Line> arrayList = new ArrayList<>();

        for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
            if (jsonElement1.isJsonObject()) {
                JsonObject jsonObject = jsonElement1.getAsJsonObject();
                double d = num(jsonObject, "ts");
                double e = num(jsonObject, "te");
                JsonArray jsonArray =
                        jsonObject.has("l") && jsonObject.get("l").isJsonArray()
                                ? jsonObject.getAsJsonArray("l")
                                : new JsonArray();
                StringBuilder stringBuilder = new StringBuilder();
                ArrayList<double[]> arrayList1 = new ArrayList<>();
                boolean bl = false;

                for (JsonElement jsonElement2 : jsonArray) {
                    if (jsonElement2.isJsonObject()) {
                        JsonObject jsonObject1 = jsonElement2.getAsJsonObject();
                        String string1 = str(jsonObject1, "c");
                        double f = d + num(jsonObject1, "o");

                        for (int i = 0; i < string1.length(); i++) {
                            char c = string1.charAt(i);
                            boolean bl1 = Character.isWhitespace(c);
                            if (bl1) {
                                if (stringBuilder.length() > 0
                                        && stringBuilder.charAt(stringBuilder.length() - 1)
                                                != ' ') {
                                    stringBuilder.append(' ');
                                }

                                bl = false;
                            } else {
                                if (!bl) {
                                    arrayList1.add(new double[] {f, stringBuilder.length()});
                                    bl = true;
                                }

                                stringBuilder.append(c);
                            }
                        }
                    }
                }

                String string2 = stringBuilder.toString().trim();
                if (string2.isEmpty()) {
                    string2 = str(jsonObject, "x").trim();
                }

                LyricsStore.Line line = new LyricsStore.Line(Math.max(0.0, d), string2, false);
                if (arrayList1.size() >= 1 && !string2.isEmpty()) {
                    int j = arrayList1.size();
                    line.kt = new double[j];
                    line.kc = new int[j];
                    line.kf = new double[j];

                    for (int k = 0; k < j; k++) {
                        line.kt[k] = Math.max(d, ((double[]) arrayList1.get(k))[0]);
                        line.kc[k] =
                                (int) Math.min(string2.length(), ((double[]) arrayList1.get(k))[1]);
                    }

                    line.end = e > d ? e : Double.NaN;
                }

                arrayList.add(line);
            }
        }

        arrayList.sort((line1, line2) -> Double.compare(line1.start, line2.start));
        return arrayList;
    }

    private static String token() {
        synchronized (LOCK) {
            if (token != null) {
                return token;
            }

            try {
                Path path = file();
                if (Files.exists(path)) {
                    String string = Files.readString(path).trim();
                    if (!string.isEmpty()) {
                        token = string;
                        return token;
                    }
                }
            } catch (Throwable throwable1) {
            }

            JsonObject jsonObject = raw("token.get?user_language=en");
            if (jsonObject == null) {
                return null;
            }

            String string1 = str(jsonObject, "user_token");
            if (!string1.isBlank() && !string1.startsWith("UpgradeOnly")) {
                token = string1;

                try {
                    Files.createDirectories(file().getParent());
                    Files.writeString(file(), string1);
                } catch (Throwable throwable) {
                }

                return token;
            } else {
                blockedUntil = System.currentTimeMillis() + 120000L;
                return null;
            }
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("mxm_token.txt");
    }

    private static JsonObject call(String string) throws Exception {
        for (int i = 0; i < 2; i++) {
            String string1 = token();
            if (string1 == null) {
                return null;
            }

            String string4 = String.valueOf(enc(string1));
            String string3 = String.valueOf(string);
            HttpResponse httpResponse = send(string3 + "&usertoken=" + string4);
            if (httpResponse == null) {
                return null;
            }

            JsonObject jsonObject = message((String) httpResponse.body());
            if (jsonObject == null) {
                return null;
            }

            int j = (int) num(jsonObject.getAsJsonObject("header"), "status_code");
            if (j == 200) {
                return jsonObject.get("body").isJsonObject()
                        ? jsonObject.getAsJsonObject("body")
                        : null;
            }

            if (j != 401) {
                return null;
            }

            String string2 = str(jsonObject.getAsJsonObject("header"), "hint");
            synchronized (LOCK) {
                token = null;

                try {
                    Files.deleteIfExists(file());
                } catch (Throwable throwable) {
                }
            }

            if ("captcha".equalsIgnoreCase(string2)) {
                blockedUntil = System.currentTimeMillis() + 300000L;
                return null;
            }
        }

        return null;
    }

    private static JsonObject raw(String string) {
        try {
            HttpResponse httpResponse = send(string);
            if (httpResponse == null) {
                return null;
            } else {
                JsonObject jsonObject = message((String) httpResponse.body());
                if (jsonObject != null
                        && (int) num(jsonObject.getAsJsonObject("header"), "status_code") == 200) {
                    return jsonObject.get("body").isJsonObject()
                            ? jsonObject.getAsJsonObject("body")
                            : null;
                } else {
                    return null;
                }
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static HttpResponse send(String string) throws Exception {
        String string5 = string.contains("?") ? "&" : "?";
        String string4 = String.valueOf(System.currentTimeMillis());
        String string3 = String.valueOf(string5);
        String string2 = String.valueOf(string);
        String string1 = "https://apic-desktop.musixmatch.com/ws/1.1/" + string2 + string3 + "app_id=web-desktop-app-v1.0&format=json&t=" + string4;
        HttpRequest httpRequest =
                HttpRequest.newBuilder(URI.create(string1))
                        .timeout(Duration.ofSeconds(8L))
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Musixmatch/0.19.4 Chrome/58.0.3029.110 Electron/1.7.6 Safari/537.36")
                        .header("Cookie", "AWSELBCORS=0; AWSELB=0")
                        .GET()
                        .build();
        var httpResponse =
                HTTP.send(httpRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
        return httpResponse.statusCode() == 200 ? httpResponse : null;
    }

    private static JsonObject message(String string) {
        JsonElement jsonElement = JsonParser.parseString(string);
        if (!jsonElement.isJsonObject()) {
            return null;
        }

        JsonObject jsonObject = jsonElement.getAsJsonObject();
        return jsonObject.has("message") && jsonObject.get("message").isJsonObject()
                ? jsonObject.getAsJsonObject("message")
                : null;
    }

    private static double num(JsonObject jsonObject, String string) {
        try {
            return jsonObject != null
                            && jsonObject.has(string)
                            && !jsonObject.get(string).isJsonNull()
                    ? jsonObject.get(string).getAsDouble()
                    : 0.0;
        } catch (Throwable throwable) {
            return 0.0;
        }
    }

    private static String str(JsonObject jsonObject, String string) {
        try {
            return jsonObject != null
                            && jsonObject.has(string)
                            && !jsonObject.get(string).isJsonNull()
                    ? jsonObject.get(string).getAsString()
                    : "";
        } catch (Throwable throwable) {
            return "";
        }
    }

    private static String enc(String string) {
        return URLEncoder.encode(string == null ? "" : string, StandardCharsets.UTF_8);
    }
}
