package dev.clarity.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.Character.UnicodeScript;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LyricsStore {
    private static final Map<String, LyricsStore.Song> CACHE =
            new LinkedHashMap(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Entry entry) {
                    return this.size() > 48;
                }
            };
    private static final HttpClient HTTP =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5L))
                    .followRedirects(Redirect.NORMAL)
                    .build();
    private static final String UA = "Clarity Lyrics HUD (Minecraft mod; lrclib client)";
    private static final Pattern NOISE = Pattern.compile("\\s*[\\(\\[](?:official|lyric|lyrics|audio|video|visuali[sz]er|hd|hq|4k|mv|m/v|explicit|clean|remaster(?:ed)?[^\\)\\]]*|\\d{4} remaster[^\\)\\]]*|live[^\\)\\]]*)[^\\)\\]]*[\\)\\]]", 2);
    private static final Pattern TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern WORD = Pattern.compile("<(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?>");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*\\]", 2);

    private LyricsStore() {}

    public static LyricsStore.Song get(
            String string, String string1, String string2, double d, boolean bl, double e) {
        if (string != null && !string.isBlank()) {
            String string6 = String.valueOf(Math.round(d));
            String string5 = String.valueOf(string1);
            String string4 = String.valueOf(string);
            String string10 =
                    (string4 + "\u0001" + string5 + "\u0001" + string6).toLowerCase(Locale.ROOT);
            String string11 = bl ? "|e" : "|h";
            String string9 = String.valueOf(Math.round(e * 10.0));
            String string8 = String.valueOf(string11);
            String string7 = String.valueOf(string10);
            String string3 = string7 + string8 + "|" + string9;
            synchronized (CACHE) {
                LyricsStore.Song song = (LyricsStore.Song) CACHE.get(string3);
                if (song != null) {
                    return song;
                }

                song = new LyricsStore.Song(string3, LyricsStore.Status.LOADING);
                CACHE.put(string3, song);
                LyricsStore.Song song1 = song;
                Thread thread =
                        new Thread(
                                () -> fetch(song1, string, string1, string2, d, bl, e), "Clarity-Lyrics");
                thread.setDaemon(true);
                thread.start();
                return song;
            }
        } else {
            return null;
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    private static void fetch(
            LyricsStore.Song song,
            String string,
            String string1,
            String string2,
            double d,
            boolean bl,
            double e) {
        try {
            String string3 = cleanTitle(string);
            String string4 = cleanArtist(string1);
            List<LyricsStore.Line> list = Musixmatch.richsync(string3, string4, string2, d);
            if (list == null && !string3.equals(string)) {
                list = Musixmatch.richsync(string, string4, string2, d);
            }

            if (list != null && list.isEmpty()) {
                song.status = LyricsStore.Status.INSTRUMENTAL;
                return;
            }

            if (list != null) {
                finish(list, d, e);
                song.source = "Musixmatch";
                song.lines = list;
                song.status = LyricsStore.Status.SYNCED;
                return;
            }

            JsonObject jsonObject = null;
            if (d > 0.0) {
                String string25 = enc(string3);
                String string26 = enc(string4);
                String string27;
                if (string2 != null && !string2.isBlank()) {
                    String string5 = String.valueOf(enc(string2));
                    string27 = "&album_name=" + string5;
                } else {
                    string27 = "";
                }

                String string9 = String.valueOf(Math.round(d));
                String string8 = String.valueOf(string27);
                String string7 = String.valueOf(string26);
                String string6 = String.valueOf(string25);
                jsonObject =
                        getJson(
                                "https://lrclib.net/api/get?track_name=" + string6 + "&artist_name=" + string7 + string8 + "&duration="
                                        + string9);
            }

            if (jsonObject == null || !hasSynced(jsonObject)) {
                String string23 = enc(string3);
                String string24;
                if (string4.isEmpty()) {
                    string24 = "";
                } else {
                    String string10 = String.valueOf(enc(string4));
                    string24 = "&artist_name=" + string10;
                }

                String string12 = String.valueOf(string24);
                String string11 = String.valueOf(string23);
                JsonObject jsonObject1 = search("track_name=" + string11 + string12, d);
                if (jsonObject1 == null && !string4.isEmpty()) {
                    String string14 = String.valueOf(string4);
                    String string13 = String.valueOf(string3);
                    String string15 = String.valueOf(enc(string13 + " " + string14));
                    jsonObject1 = search("q=" + string15, d);
                }

                String[] strings = dashSplit(string3);
                if (jsonObject1 == null && strings != null) {
                    string23 = enc(strings[1]);
                    String string17 = String.valueOf(enc(cleanArtist(strings[0])));
                    String string16 = String.valueOf(string23);
                    jsonObject1 = search("track_name=" + string16 + "&artist_name=" + string17, d);
                }

                if (jsonObject1 == null && strings != null) {
                    String string18 = String.valueOf(enc(strings[1]));
                    jsonObject1 = search("track_name=" + string18, d);
                }

                if (jsonObject1 == null && !string3.equals(string)) {
                    String string20 = String.valueOf(string1);
                    String string19 = String.valueOf(string);
                    String string21 = String.valueOf(enc(string19 + " " + string20));
                    jsonObject1 = search("q=" + string21, d);
                }

                if (jsonObject1 != null && (jsonObject == null || hasSynced(jsonObject1))) {
                    jsonObject = jsonObject1;
                }
            }

            if (jsonObject == null) {
                song.status = LyricsStore.Status.NOT_FOUND;
                return;
            }

            if (jsonObject.has("instrumental") && jsonObject.get("instrumental").getAsBoolean()) {
                song.status = LyricsStore.Status.INSTRUMENTAL;
                return;
            }

            song.source = "LRCLIB";
            if (hasSynced(jsonObject)) {
                List<LyricsStore.Line> list1 = parseLrc(jsonObject.get("syncedLyrics").getAsString());
                if (!list1.isEmpty()) {
                    finish(list1, d, e);
                    song.lines = list1;
                    song.status = LyricsStore.Status.SYNCED;
                    return;
                }
            }

            String string22 = str(jsonObject, "plainLyrics");
            if (!string22.isBlank() && bl && d > 0.0) {
                List<LyricsStore.Line> list2 = estimatePlain(string22, d);
                finish(list2, d, e);
                song.lines = list2;
                song.status = LyricsStore.Status.ESTIMATED;
                return;
            }

            song.status = LyricsStore.Status.NOT_FOUND;
        } catch (Throwable throwable) {
            song.status = LyricsStore.Status.ERROR;
        }
    }

    private static boolean hasSynced(JsonObject jsonObject) {
        return jsonObject.has("syncedLyrics")
                && !jsonObject.get("syncedLyrics").isJsonNull()
                && !jsonObject.get("syncedLyrics").getAsString().isBlank();
    }

    private static JsonObject search(String string, double d) throws Exception {
        String string2 = String.valueOf(string);
        String string1 = getText("https://lrclib.net/api/search?" + string2);
        if (string1 == null) {
            return null;
        }

        JsonElement jsonElement = JsonParser.parseString(string1);
        if (!jsonElement.isJsonArray()) {
            return null;
        }

        JsonArray jsonArray = jsonElement.getAsJsonArray();
        JsonObject jsonObject = null;
        double e = -1.0E9;

        for (JsonElement jsonElement1 : jsonArray) {
            if (jsonElement1.isJsonObject()) {
                JsonObject jsonObject1 = jsonElement1.getAsJsonObject();
                double f =
                        jsonObject1.has("duration") && !jsonObject1.get("duration").isJsonNull()
                                ? jsonObject1.get("duration").getAsDouble()
                                : 0.0;
                double g =
                        (hasSynced(jsonObject1) ? 100 : 0)
                                - (d > 0.0 && f > 0.0
                                        ? Math.min(60.0, Math.abs(f - d) * 4.0)
                                        : 10.0);
                if (d > 0.0 && f > 0.0 && Math.abs(f - d) > 12.0) {
                    g -= 80.0;
                }

                if (g > e) {
                    e = g;
                    jsonObject = jsonObject1;
                }
            }
        }

        return jsonObject;
    }

    private static JsonObject getJson(String string) throws Exception {
        String string1 = getText(string);
        if (string1 == null) {
            return null;
        }

        JsonElement jsonElement = JsonParser.parseString(string1);
        return jsonElement.isJsonObject() ? jsonElement.getAsJsonObject() : null;
    }

    private static String getText(String string) throws Exception {
        HttpRequest httpRequest =
                HttpRequest.newBuilder(URI.create(string))
                        .timeout(Duration.ofSeconds(8L))
                        .header("User-Agent", "Clarity Lyrics HUD (Minecraft mod; lrclib client)")
                        .GET()
                        .build();
        var httpResponse =
                HTTP.send(httpRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
        return httpResponse.statusCode() == 200 ? (String) httpResponse.body() : null;
    }

    private static String enc(String string) {
        return URLEncoder.encode(string == null ? "" : string, StandardCharsets.UTF_8);
    }

    private static String str(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : "";
    }

    public static String cleanTitle(String string) {
        if (string == null) {
            return "";
        }

        String string1 = NOISE.matcher(string).replaceAll("");
        string1 = string1.replaceAll("(?i)\\s+-\\s+(?:\\d{4}\\s+)?remaster(?:ed)?.*$", "");
        string1 = string1.replaceAll("(?i)\\s*[\\(\\[](?:feat\\.?|ft\\.?|with)\\s[^\\)\\]]*[\\)\\]]", "");
        return string1.replaceAll("\\s{2,}", " ").trim();
    }

    static String[] dashSplit(String string) {
        int i = string.indexOf(" - ");
        return i > 0 && string.length() - i > 3
                ? new String[] {string.substring(0, i).trim(), string.substring(i + 3).trim()}
                : null;
    }

    public static String cleanArtist(String string) {
        if (string == null) {
            return "";
        }

        String string1 = string.replaceAll("(?i)\\s+-\\s+topic$", "").replaceAll("(?i)vevo$", "");
        int i = string1.indexOf(", ");
        if (i > 0) {
            string1 = string1.substring(0, i);
        }

        i = string1.indexOf(" & ");
        if (i > 0) {
            string1 = string1.substring(0, i);
        }

        return string1.replaceAll("(?i)\\s+(feat\\.?|ft\\.?)\\s.*$", "").trim();
    }

    private static double ts(String string, String string1, String string2) {
        double d = 0.0;
        if (string2 != null) {
            d = Integer.parseInt(string2) / Math.pow(10.0, string2.length());
        }

        return Integer.parseInt(string) * 60 + Integer.parseInt(string1) + d;
    }

    public static List<LyricsStore.Line> parseLrc(String string) {
        ArrayList<LyricsStore.Line> arrayList = new ArrayList<>();
        double d = 0.0;
        Matcher matcher = OFFSET.matcher(string);
        if (matcher.find()) {
            d = Integer.parseInt(matcher.group(1)) / 1000.0;
        }

        for (String string1 : string.split("\\r?\\n")) {
            Matcher matcher1 = TAG.matcher(string1);
            ArrayList<Double> arrayList1 = new ArrayList<>();

            int i;
            for (i = 0; matcher1.find() && matcher1.start() == i; i = matcher1.end()) {
                arrayList1.add(ts(matcher1.group(1), matcher1.group(2), matcher1.group(3)) - d);
            }

            if (!arrayList1.isEmpty()) {
                String string2 = string1.substring(i);
                ArrayList<double[]> arrayList2 = new ArrayList<>();
                StringBuilder stringBuilder = new StringBuilder();
                Matcher matcher2 = WORD.matcher(string2);

                int j;
                for (j = 0; matcher2.find(); j = matcher2.end()) {
                    stringBuilder.append(string2, j, matcher2.start());
                    arrayList2.add(
                            new double[] {
                                ts(matcher2.group(1), matcher2.group(2), matcher2.group(3)) - d,
                                stringBuilder.length()
                            });
                }

                stringBuilder.append(string2.substring(j));
                String string3 = stringBuilder.toString().replaceAll("\\s{2,}", " ").trim();
                int k = stringBuilder.length() - stringBuilder.toString().stripLeading().length();

                for (double e : (Iterable<Double>) arrayList1) {
                    LyricsStore.Line line = new LyricsStore.Line(Math.max(0.0, e), string3, false);
                    if (arrayList2.size() >= 2) {
                        int l = arrayList2.size();
                        line.kt = new double[l];
                        line.kf = new double[l];
                        line.kc = new int[l];

                        for (int m = 0; m < l; m++) {
                            line.kt[m] =
                                    ((double[]) arrayList2.get(m))[0]
                                            + (e - (Double) arrayList1.get(0));
                            line.kc[m] =
                                    Math.max(
                                            0,
                                            Math.min(
                                                    string3.length(),
                                                    (int) ((double[]) arrayList2.get(m))[1] - k));
                        }
                    }

                    arrayList.add(line);
                }
            }
        }

        arrayList.sort((line2, line3) -> Double.compare(line2.start, line3.start));
        ArrayList<LyricsStore.Line> arrayList3 = new ArrayList<>();

        for (int n = 0; n < arrayList.size(); n++) {
            LyricsStore.Line line1 = (LyricsStore.Line) arrayList.get(n);
            if (!line1.text.isEmpty() || !arrayList3.isEmpty() && n != arrayList.size() - 1) {
                arrayList3.add(line1);
            }
        }

        return arrayList3;
    }

    public static List<LyricsStore.Line> estimatePlain(String string, double d) {
        ArrayList<String> arrayList = new ArrayList<>();

        for (String string1 : string.split("\\r?\\n")) {
            String string2 = string1.trim();
            if (!string2.isEmpty() || !arrayList.isEmpty()) {
                arrayList.add(string2);
            }
        }

        while (!arrayList.isEmpty() && ((String) arrayList.get(arrayList.size() - 1)).isEmpty()) {
            arrayList.remove(arrayList.size() - 1);
        }

        ArrayList<LyricsStore.Line> arrayList1 = new ArrayList<>();
        if (arrayList.isEmpty()) {
            return arrayList1;
        }

        double g = Math.min(18.0, d * 0.07);
        double h = Math.min(14.0, d * 0.05);
        double e = Math.max(10.0, d - g - h);
        double f = 0.0;

        for (String string3 : (Iterable<String>) arrayList) {
            f += weight(string3);
        }

        double i = g;

        for (String string4 : (Iterable<String>) arrayList) {
            arrayList1.add(new LyricsStore.Line(i, string4, false));
            i += e * weight(string4) / f;
        }

        return arrayList1;
    }

    private static double weight(String string) {
        return string.isEmpty() ? 2.2 : 2.0 + Math.min(60, string.length()) * 0.12;
    }

    static void finish(List<LyricsStore.Line> list, double d, double e) {
        int i = list.size();
        double f = d > 0.0 ? d : (i > 0 ? ((LyricsStore.Line) list.get(i - 1)).start + 6.0 : 0.0);

        for (int j = 0; j < i; j++) {
            ((LyricsStore.Line) list.get(j)).next =
                    j + 1 < i
                            ? ((LyricsStore.Line) list.get(j + 1)).start
                            : Math.max(((LyricsStore.Line) list.get(j)).start + 4.0, f);
        }

        for (LyricsStore.Line line : (Iterable<LyricsStore.Line>) list) {
            if (line.kt != null) {
                int q = line.kt.length;
                int k = Math.max(1, line.text.length());
                double s =
                        !Double.isNaN(line.end)
                                ? Math.min(line.next, Math.max(line.end, line.kt[q - 1] + 0.05))
                                : Math.min(
                                        line.next,
                                        line.kt[q - 1]
                                                + Math.max(
                                                        0.35,
                                                        singTime(
                                                                line.text.substring(
                                                                        Math.min(
                                                                                line.kc[q - 1],
                                                                                line.text
                                                                                        .length())))));
                double[] m = new double[q + 1];
                double[] n = new double[q + 1];

                for (int o = 0; o < q; o++) {
                    m[o] = line.kt[o];
                    n[o] = (double) line.kc[o] / k;
                }

                m[q] = Math.max(s, m[q - 1] + 0.05);
                n[q] = 1.0;

                for (int t = 1; t <= q; t++) {
                    if (m[t] < m[t - 1]) {
                        m[t] = m[t - 1];
                    }

                    if (n[t] < n[t - 1]) {
                        n[t] = n[t - 1];
                    }
                }

                line.kt = m;
                line.kf = n;
            } else {
                double g = line.next - line.start;
                double h = Math.min(Math.max(0.25, g - 0.12), Math.max(0.7, singTime(line.text)));
                estimateWords(line, h);
            }
        }

        if (!(e <= 0.0)) {
            ArrayList<LyricsStore.Line> arrayList = new ArrayList<>(i + 8);
            if (i > 0 && ((LyricsStore.Line) list.get(0)).start >= e) {
                arrayList.add(breakLine(0.0, ((LyricsStore.Line) list.get(0)).start));
            }

            for (int p = 0; p < i; p++) {
                LyricsStore.Line line1 = (LyricsStore.Line) list.get(p);
                if (line1.text.isEmpty()) {
                    arrayList.add(breakLine(line1.start, line1.next));
                } else {
                    arrayList.add(line1);
                    if (p + 1 < i) {
                        double r = line1.next - line1.sungEnd();
                        if (r >= e) {
                            double l = line1.sungEnd() + 0.6;
                            line1.next = l;
                            arrayList.add(breakLine(l, ((LyricsStore.Line) list.get(p + 1)).start));
                        }
                    }
                }
            }

            list.clear();
            list.addAll(arrayList);
        }
    }

    private static void estimateWords(LyricsStore.Line line, double d) {
        String string = line.text;
        int i = Math.max(1, string.length());
        ArrayList<int[]> arrayList = new ArrayList<>();
        boolean bl =
                string.codePoints()
                        .anyMatch(
                                o ->
                                        UnicodeScript.of(o) == UnicodeScript.HAN
                                                || UnicodeScript.of(o) == UnicodeScript.HIRAGANA
                                                || UnicodeScript.of(o) == UnicodeScript.KATAKANA);
        int j = 0;

        while (j < string.length()) {
            while (j < string.length() && Character.isWhitespace(string.charAt(j))) {
                j++;
            }

            if (j >= string.length()) {
                break;
            }

            int k = j + 1;
            if (!bl) {
                while (k < string.length() && !Character.isWhitespace(string.charAt(k))) {
                    k++;
                }
            }

            arrayList.add(new int[] {j, k});
            j = k;
        }

        if (arrayList.size() < 2) {
            line.kt = new double[] {line.start, line.start + d * 0.5, line.start + d};
            line.kf = new double[] {0.0, 0.56, 1.0};
        } else {
            double[] f = new double[arrayList.size()];
            double e = 0.0;

            for (int l = 0; l < arrayList.size(); l++) {
                String string1 =
                        string.substring(
                                ((int[]) arrayList.get(l))[0], ((int[]) arrayList.get(l))[1]);
                f[l] = bl ? 1.0 : syllables(string1) + (string1.matches(".*[,.;:!?]$") ? 0.6 : 0.0);
                e += f[l];
            }

            int n = arrayList.size();
            line.kt = new double[n + 1];
            line.kf = new double[n + 1];
            double g = 0.0;

            for (int m = 0; m < n; m++) {
                line.kt[m] = line.start + d * g / e;
                line.kf[m] = (double) ((int[]) arrayList.get(m))[0] / i;
                g += f[m];
            }

            line.kt[n] = line.start + d;
            line.kf[n] = 1.0;
        }
    }

    private static double syllables(String string) {
        String string1 = string.toLowerCase(Locale.ROOT).replaceAll("[^a-zà-ɏ]", "");
        if (string1.isEmpty()) {
            return 0.6;
        }

        int i = 0;
        boolean bl = false;

        for (int j = 0; j < string1.length(); j++) {
            boolean bl1 = "aeiouyàáâäèéêëìíîïòóôöùúûü".indexOf(string1.charAt(j)) >= 0;
            if (bl1 && !bl) {
                i++;
            }

            bl = bl1;
        }

        if (string1.length() > 2
                && string1.endsWith("e")
                && !string1.endsWith("le")
                && i > 1) {
            i--;
        }

        return Math.max(1, i);
    }

    private static LyricsStore.Line breakLine(double d, double e) {
        LyricsStore.Line line = new LyricsStore.Line(d, "", true);
        line.next = e;
        line.kt = new double[] {d, Math.max(d + 0.1, e - 0.25)};
        line.kf = new double[] {0.0, 1.0};
        return line;
    }

    static double singTime(String string) {
        int i = 0;

        for (int j = 0; j < string.length(); j++) {
            if (!Character.isWhitespace(string.charAt(j))) {
                i++;
            }
        }

        boolean bl =
                string.codePoints()
                        .anyMatch(
                                k ->
                                        UnicodeScript.of(k) == UnicodeScript.HAN
                                                || UnicodeScript.of(k) == UnicodeScript.HIRAGANA
                                                || UnicodeScript.of(k) == UnicodeScript.KATAKANA
                                                || UnicodeScript.of(k) == UnicodeScript.HANGUL);
        return 0.35 + i * (bl ? 0.22 : 0.075);
    }

    public static final class Line {
        public final double start;
        public double next;
        public final String text;
        public final boolean isBreak;
        public double[] kt;
        public double[] kf;
        public int[] kc;
        public double end = Double.NaN;

        Line(double d, String string, boolean bl) {
            this.start = d;
            this.text = string;
            this.isBreak = bl;
        }

        public double progress(double d) {
            if (this.kt != null && this.kt.length != 0) {
                if (d <= this.kt[0]) {
                    return this.kf[0];
                }

                for (int i = 1; i < this.kt.length; i++) {
                    if (d < this.kt[i]) {
                        double e =
                                (d - this.kt[i - 1])
                                        / Math.max(1.0E-4, this.kt[i] - this.kt[i - 1]);
                        return this.kf[i - 1] + (this.kf[i] - this.kf[i - 1]) * e;
                    }
                }

                return this.kf[this.kf.length - 1];
            } else {
                return d >= this.start ? 1.0 : 0.0;
            }
        }

        public double sungEnd() {
            return this.kt != null && this.kt.length != 0
                    ? this.kt[this.kt.length - 1]
                    : this.start;
        }
    }

    public static final class Song {
        public final String key;
        public volatile LyricsStore.Status status;
        public volatile List<LyricsStore.Line> lines = List.of();
        public volatile String source = "";

        Song(String string, LyricsStore.Status status) {
            this.key = string;
            this.status = status;
        }

        public int indexAt(double d) {
            List<LyricsStore.Line> list = this.lines;
            int i = 0;
            int j = list.size() - 1;
            int k = -1;

            while (i <= j) {
                int l = i + j >>> 1;
                if (((LyricsStore.Line) list.get(l)).start <= d) {
                    k = l;
                    i = l + 1;
                } else {
                    j = l - 1;
                }
            }

            return k;
        }
    }

    public enum Status {
        IDLE,
        LOADING,
        SYNCED,
        ESTIMATED,
        INSTRUMENTAL,
        NOT_FOUND,
        ERROR;

        private static LyricsStore.Status[] $values() {
            return new LyricsStore.Status[] {
                IDLE, LOADING, SYNCED, ESTIMATED, INSTRUMENTAL, NOT_FOUND, ERROR
            };
        }

    }
}
