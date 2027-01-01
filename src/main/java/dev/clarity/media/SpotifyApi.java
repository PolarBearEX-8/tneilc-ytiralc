package dev.clarity.media;

import com.sun.net.httpserver.HttpExchange;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.config.ConfigFiles;
import net.fabricmc.loader.api.FabricLoader;

public final class SpotifyApi {
    public static final int PORT = 25588;
    public static final String REDIRECT = "http://127.0.0.1:25588/callback";
    private static final String SCOPES = "user-read-currently-playing user-read-playback-state";
    private static volatile SpotifyApi.Status status = SpotifyApi.Status.OFF;
    private static volatile String statusText = "";
    private static volatile MediaBridge.Snapshot snapshot = null;
    private static volatile long snapshotAt = 0L;
    private static volatile String clientId = "";
    private static String accessToken = null;
    private static String refreshToken = null;
    private static long accessExpires = 0L;
    private static Thread worker;
    private static volatile boolean wanted;
    private static HttpServer server;
    private static volatile boolean loginStartedThisSession;
    private static final HttpClient HTTP =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5L))
                    .version(Version.HTTP_1_1)
                    .build();
    private static final Map<String, byte[]> artCache = new HashMap<>();
    private static String lastTrackId = "";
    private static int artVersion = 5000;
    private static int seq = 0;
    private static String verifier;
    private static String expectState;

    private SpotifyApi() {}

    public static SpotifyApi.Status status() {
        return status;
    }

    public static String statusText() {
        return statusText;
    }

    public static MediaBridge.Snapshot fresh() {
        MediaBridge.Snapshot snapshotx = snapshot;
        if (snapshotx != null && wanted && snapshotx.active) {
            double d = (System.nanoTime() - snapshotAt) / 1.0E9;
            if (d < 8.0) {
                return snapshotx;
            } else {
                return !snapshotx.playing
                                || !(d < 90.0)
                                || !(snapshotx.durSec <= 0.0)
                                        && !(snapshotx.position() < snapshotx.durSec - 0.5)
                        ? null
                        : snapshotx;
            }
        } else {
            return null;
        }
    }

    public static synchronized void ensure(String string) {
        string = string == null ? "" : string.trim();
        if (string.isEmpty()) {
            stop();
            status = SpotifyApi.Status.OFF;
            statusText = "Set Spotify Client ID";
        } else {
            if (!string.equals(clientId)) {
                stop();
                clientId = string;
                loadTokens();
            }

            wanted = true;
            if (worker == null || !worker.isAlive()) {
                worker = new Thread(SpotifyApi::run, "Clarity-Spotify");
                worker.setDaemon(true);
                worker.start();
            }
        }
    }

    public static synchronized void stop() {
        wanted = false;
        Thread thread = worker;
        if (thread != null) {
            thread.interrupt();
        }

        worker = null;
        closeServer();
        snapshot = null;
    }

    public static synchronized void logout() {
        stop();
        refreshToken = null;
        accessToken = null;
        accessExpires = 0L;

        try {
            Files.deleteIfExists(tokenFile());
        } catch (Exception exception) {
        }

        loginStartedThisSession = false;
        status = SpotifyApi.Status.NEEDS_LOGIN;
    }

    private static void run() {
        int i = 0;

        while (wanted && !Thread.currentThread().isInterrupted()) {
            try {
                if (refreshToken == null) {
                    if (!loginStartedThisSession) {
                        loginStartedThisSession = true;
                        beginLogin();
                    } else if (status != SpotifyApi.Status.WAITING_FOR_BROWSER) {
                        status = SpotifyApi.Status.NEEDS_LOGIN;
                        statusText = "Spotify login needed";
                    }

                    sleep(1000);
                } else if ((accessToken == null
                                || System.currentTimeMillis() > accessExpires - 30000L)
                        && !refresh()) {
                    sleep(5000);
                } else {
                    int j = poll();
                    if (i > 0) {
                        i = 0;
                    }

                    sleep(j);
                }
            } catch (InterruptedException interruptedException1) {
                return;
            } catch (Throwable throwable) {
                status = SpotifyApi.Status.ERROR;
                String string = String.valueOf(throwable.getClass().getSimpleName());
                statusText = "Spotify: " + string;
                i = Math.min(30000, i == 0 ? 2000 : i * 2);

                try {
                    sleep(i);
                } catch (InterruptedException interruptedException) {
                    return;
                }
            }
        }
    }

    private static void sleep(int i) throws InterruptedException {
        Thread.sleep(Math.max(50, i));
    }

    private static int poll() throws Exception {
        Builder builder =
                HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/currently-playing?additional_types=track,episode")).timeout(Duration.ofSeconds(6L));
        String string10 = "Authorization";
        String string6 = String.valueOf(accessToken);
        HttpRequest httpRequest = builder.header(string10, "Bearer " + string6).GET().build();
        long l = System.nanoTime();
        var httpResponse = HTTP.send(httpRequest, BodyHandlers.ofString());
        long m = System.nanoTime();
        int i = httpResponse.statusCode();
        if (i == 401) {
            accessToken = null;
            return 100;
        }

        if (i == 429) {
            int j =
                    httpResponse
                            .headers()
                            .firstValue("Retry-After")
                            .map(
                                    string11 -> {
                                        try {
                                            return Integer.parseInt(string11.trim());
                                        } catch (Exception exception) {
                                            return 5;
                                        }
                                    })
                            .orElse(5);
            String string7 = String.valueOf(j);
            statusText = "Spotify rate limit, waiting " + string7 + " s";
            return Math.min(120, j) * 1000;
        }

        status = SpotifyApi.Status.CONNECTED;
        if (i == 204 || httpResponse.body() == null || ((String) httpResponse.body()).isBlank()) {
            publish(inactive());
            statusText = "Spotify: nothing playing";
            return 4000;
        }

        if (i != 200) {
            String string8 = String.valueOf(i);
            statusText = "Spotify HTTP " + string8;
            return 3000;
        }

        JsonObject jsonObject =
                JsonParser.parseString((String) httpResponse.body()).getAsJsonObject();
        if (jsonObject.has("item") && !jsonObject.get("item").isJsonNull()) {
            JsonObject jsonObject1 = jsonObject.getAsJsonObject("item");
            boolean bl = jsonObject.has("is_playing") && jsonObject.get("is_playing").getAsBoolean();
            double d =
                    jsonObject.has("progress_ms") && !jsonObject.get("progress_ms").isJsonNull()
                            ? jsonObject.get("progress_ms").getAsLong() / 1000.0
                            : 0.0;
            double e =
                    jsonObject1.has("duration_ms")
                            ? jsonObject1.get("duration_ms").getAsLong() / 1000.0
                            : 0.0;
            String string = str(jsonObject1, "id");
            String string1 = str(jsonObject1, "name");
            String string2 = "";
            String string3 = "";
            String string4 = null;
            if (jsonObject1.has("artists") && jsonObject1.get("artists").isJsonArray()) {
                StringBuilder stringBuilder = new StringBuilder();

                for (JsonElement jsonElement : jsonObject1.getAsJsonArray("artists")) {
                    String string5 = str(jsonElement.getAsJsonObject(), "name");
                    if (!string5.isEmpty()) {
                        if (stringBuilder.length() > 0) {
                            stringBuilder.append(", ");
                        }

                        stringBuilder.append(string5);
                    }
                }

                string2 = stringBuilder.toString();
            } else if (jsonObject1.has("show") && jsonObject1.get("show").isJsonObject()) {
                string2 = str(jsonObject1.getAsJsonObject("show"), "publisher");
            }

            JsonObject jsonObject2 =
                    jsonObject1.has("album") && jsonObject1.get("album").isJsonObject()
                            ? jsonObject1.getAsJsonObject("album")
                            : (jsonObject1.has("show")
                                            && jsonObject1.get("show").isJsonObject()
                                    ? jsonObject1.getAsJsonObject("show")
                                    : null);
            if (jsonObject2 != null) {
                string3 = str(jsonObject2, "name");
                if (jsonObject2.has("images") && jsonObject2.get("images").isJsonArray()) {
                    string4 = pickImage(jsonObject2.getAsJsonArray("images"));
                }
            }

            boolean bl1 = !string.equals(lastTrackId);
            byte[] b = null;
            MediaBridge.Snapshot snapshot1 = snapshot;
            if (!bl1 && snapshot1 != null && snapshot1.art != null) {
                b = snapshot1.art;
            } else {
                if (string4 != null) {
                    b = (byte[]) artCache.get(string4);
                    if (b == null) {
                        b = fetch(string4);
                        if (b != null) {
                            if (artCache.size() > 32) {
                                artCache.clear();
                            }

                            artCache.put(string4, b);
                        }
                    }
                }

                if (b != null || bl1) {
                    artVersion++;
                }
            }

            lastTrackId = string;
            long n = l + (m - l) / 2L;
            MediaBridge.Snapshot snapshotx =
                    new MediaBridge.Snapshot(
                            true,
                            bl,
                            string1,
                            string2,
                            string3,
                            "Spotify",
                            d,
                            e,
                            n,
                            b,
                            artVersion,
                            null);
            snapshotx.reportPos = d;
            snapshotx.reportNanos = n;
            snapshotx.reportErr = (m - l) / 2.0E9;
            snapshotx.reportSeq = ++seq;
            snapshotx.trackId = string;
            publish(snapshotx);
            String string9 = String.valueOf(Math.round((m - l) / 1000000.0));
            statusText = "Spotify connected (" + string9 + " ms)";
            return bl ? 3000 : 4000;
        } else {
            publish(inactive());
            return 2500;
        }
    }

    private static MediaBridge.Snapshot inactive() {
        return new MediaBridge.Snapshot(
                false, false, "", "", "", "", 0.0, 0.0, System.nanoTime(), null, artVersion, null);
    }

    private static void publish(MediaBridge.Snapshot snapshot) {
        snapshot = snapshot;
        snapshotAt = System.nanoTime();
    }

    private static String pickImage(JsonArray jsonArray) {
        String string = null;
        int i = 0;

        for (JsonElement jsonElement : jsonArray) {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            int j =
                    jsonObject.has("width") && !jsonObject.get("width").isJsonNull()
                            ? jsonObject.get("width").getAsInt()
                            : 300;
            String string1 = str(jsonObject, "url");
            if (!string1.isEmpty()
                    && (string == null || j >= 250 && (i < 250 || j < i) || i < 250 && j > i)) {
                string = string1;
                i = j;
            }
        }

        return string;
    }

    private static byte[] fetch(String string) {
        try {
            var httpResponse =
                    HTTP.send(
                            HttpRequest.newBuilder(URI.create(string))
                                    .timeout(Duration.ofSeconds(6L))
                                    .GET()
                                    .build(),
                            BodyHandlers.ofByteArray());
            if (httpResponse.statusCode() == 200 && ((byte[]) httpResponse.body()).length > 64) {
                return (byte[]) httpResponse.body();
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static void beginLogin() {
        try {
            SecureRandom secureRandom = new SecureRandom();
            byte[] b = new byte[48];
            secureRandom.nextBytes(b);
            verifier = b64url(b);
            byte[] c = new byte[12];
            secureRandom.nextBytes(c);
            expectState = b64url(c);
            String string =
                    b64url(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            openServer();
            String string8 = enc(clientId);
            String string9 = enc("user-read-currently-playing user-read-playback-state");
            String string10 = enc("http://127.0.0.1:25588/callback");
            String string11 = enc(expectState);
            String string6 = String.valueOf(enc(string));
            String string5 = String.valueOf(string11);
            String string4 = String.valueOf(string10);
            String string3 = String.valueOf(string9);
            String string2 = String.valueOf(string8);
            String string1 =
                    "https://accounts.spotify.com/authorize?response_type=code&client_id="
                            + string2
                            + "&scope="
                            + string3
                            + "&redirect_uri="
                            + string4
                            + "&state="
                            + string5
                            + "&code_challenge_method=S256&code_challenge="
                            + string6;
            status = SpotifyApi.Status.WAITING_FOR_BROWSER;
            statusText = "Log in to Spotify in your browser";
            ConfigFiles.openUrl(string1);
        } catch (Throwable throwable) {
            status = SpotifyApi.Status.ERROR;
            String string7 = String.valueOf(throwable.getMessage());
            statusText = "Spotify login: " + string7;
        }
    }

    private static synchronized void openServer() throws Exception {
        closeServer();
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 25588), 0);
        httpServer.createContext(
                "/callback",
                httpExchange -> {
                    Map<String, String> map = query(httpExchange.getRequestURI().getRawQuery());
                    boolean bl = false;
                    String string;
                    if (map.containsKey("error")) {
                        String string1 = String.valueOf((String) map.get("error"));
                        string = "Spotify said: " + string1;
                    } else if (map.containsKey("code")
                            && String.valueOf(expectState).equals(map.get("state"))) {
                        try {
                            bl = exchange((String) map.get("code"));
                            String string5;
                            if (bl) {
                                string5 = "Connected. You can close this tab and go back to Minecraft.";
                            } else {
                                String string2 = String.valueOf(statusText);
                                string5 = "Couldn't finish the login: " + string2;
                            }

                            string = string5;
                        } catch (Exception exception) {
                            String string3 = String.valueOf(exception.getMessage());
                            string = "Couldn't finish the login: " + string3;
                        }
                    } else {
                        string = "That login link is out of date. Try again from the game.";
                    }

                    String string4 = String.valueOf(string.replace("<", "&lt;"));
                    byte[] b = ("<!doctype html><meta charset=utf-8><title>Clarity</title><body style=\"font:16px system-ui;background:#0e1118;color:#e8e8ee;display:flex;align-items:center;justify-content:center;height:100vh;margin:0\"><div><b>Clarity · Spotify</b><br><br>" + string4 + "</div></body>").getBytes(StandardCharsets.UTF_8);
                    httpExchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                    httpExchange.sendResponseHeaders(bl ? 200 : 400, b.length);

                    try (OutputStream outputStream = httpExchange.getResponseBody()) {
                        outputStream.write(b);
                    }

                    if (bl) {
                        new Thread(SpotifyApi::closeServer, "Clarity-Spotify-Close").start();
                    }
                });
        httpServer.start();
        server = httpServer;
    }

    private static synchronized void closeServer() {
        HttpServer httpServer = server;
        server = null;
        if (httpServer != null) {
            try {
                httpServer.stop(0);
            } catch (Throwable throwable) {
            }
        }
    }

    private static boolean exchange(String string) throws Exception {
        String string6 = enc(string);
        String string7 = enc("http://127.0.0.1:25588/callback");
        String string8 = enc(clientId);
        String string5 = String.valueOf(enc(verifier));
        String string4 = String.valueOf(string8);
        String string3 = String.valueOf(string7);
        String string2 = String.valueOf(string6);
        String string1 =
                "grant_type=authorization_code&code=" + string2 + "&redirect_uri=" + string3 + "&client_id=" + string4 + "&code_verifier=" + string5;
        return tokenRequest(string1);
    }

    private static boolean refresh() throws Exception {
        String string2 = enc(refreshToken);
        String string1 = String.valueOf(enc(clientId));
        String string = String.valueOf(string2);
        boolean bl = tokenRequest("grant_type=refresh_token&refresh_token=" + string + "&client_id=" + string1);
        if (!bl && status == SpotifyApi.Status.NEEDS_LOGIN) {
            refreshToken = null;
            loginStartedThisSession = false;
        }

        return bl;
    }

    private static synchronized boolean tokenRequest(String string) throws Exception {
        var httpResponse =
                HTTP.send(
                        HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
                                .timeout(Duration.ofSeconds(8L))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(BodyPublishers.ofString(string))
                                .build(),
                        BodyHandlers.ofString());
        if (httpResponse.statusCode() != 200) {
            String string5 = "";

            try {
                string5 =
                        str(
                                JsonParser.parseString((String) httpResponse.body())
                                        .getAsJsonObject(),
                                "error_description");
            } catch (Exception exception) {
            }

            if (httpResponse.statusCode() != 400 && httpResponse.statusCode() != 401) {
                status = SpotifyApi.Status.ERROR;
            } else {
                status = SpotifyApi.Status.NEEDS_LOGIN;
            }

            String string6;
            if (string5.isEmpty()) {
                String string2 = String.valueOf(httpResponse.statusCode());
                string6 = " (" + string2 + ")";
            } else {
                String string3 = String.valueOf(string5);
                string6 = ": " + string3;
            }

            String string4 = String.valueOf(string6);
            statusText = "Spotify login failed" + string4;
            return false;
        } else {
            JsonObject jsonObject =
                    JsonParser.parseString((String) httpResponse.body()).getAsJsonObject();
            accessToken = str(jsonObject, "access_token");
            long l = jsonObject.has("expires_in") ? jsonObject.get("expires_in").getAsLong() : 3600L;
            accessExpires = System.currentTimeMillis() + l * 1000L;
            String string1 = str(jsonObject, "refresh_token");
            if (!string1.isEmpty()) {
                refreshToken = string1;
            }

            saveTokens();
            status = SpotifyApi.Status.CONNECTED;
            statusText = "Spotify connected";
            return !accessToken.isEmpty();
        }
    }

    private static Path tokenFile() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path.resolve("spotify.json");
    }

    private static void loadTokens() {
        accessToken = null;
        refreshToken = null;
        accessExpires = 0L;

        try {
            Path path = tokenFile();
            if (!Files.isRegularFile(path)) {
                return;
            }

            JsonObject jsonObject =
                    JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (!clientId.equals(str(jsonObject, "client_id"))) {
                return;
            }

            String string = str(jsonObject, "refresh_token");
            refreshToken = string.isEmpty() ? null : string;
        } catch (Exception exception) {
        }
    }

    private static void saveTokens() {
        try {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("client_id", clientId);
            if (refreshToken != null) {
                jsonObject.addProperty("refresh_token", refreshToken);
            }

            Files.writeString(tokenFile(), jsonObject.toString());
        } catch (Exception exception) {
        }
    }

    private static String str(JsonObject jsonObject, String string) {
        return jsonObject != null && jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : "";
    }

    private static String enc(String string) {
        return URLEncoder.encode(string == null ? "" : string, StandardCharsets.UTF_8);
    }

    private static String b64url(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static Map<String, String> query(String string) {
        HashMap<String, String> hashMap = new HashMap<>();
        if (string == null) {
            return hashMap;
        }

        for (String string1 : string.split("&")) {
            int i = string1.indexOf(61);
            if (i > 0) {
                hashMap.put(
                        URLDecoder.decode(string1.substring(0, i), StandardCharsets.UTF_8),
                        URLDecoder.decode(string1.substring(i + 1), StandardCharsets.UTF_8));
            }
        }

        return hashMap;
    }

    public enum Status {
        OFF,
        NEEDS_LOGIN,
        WAITING_FOR_BROWSER,
        CONNECTED,
        ERROR;

        private static SpotifyApi.Status[] $values() {
            return new SpotifyApi.Status[] {
                OFF, NEEDS_LOGIN, WAITING_FOR_BROWSER, CONNECTED, ERROR
            };
        }

    }
}
