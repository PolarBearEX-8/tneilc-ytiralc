package dev.clarity.friends.online;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DiscordAvatars {
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> MISSED = ConcurrentHashMap.newKeySet();
    private static final Set<String> INFLIGHT = ConcurrentHashMap.newKeySet();
    private static final int MAX_BYTES = 524288;
    private static final int MAX_CACHE = 256;

    private DiscordAvatars() {}

    public static byte[] bytes(String string) {
        if (string != null && !string.isEmpty()) {
            byte[] b = (byte[]) CACHE.get(string);
            if (b != null) {
                return b;
            }

            if (MISSED.contains(string)) {
                return null;
            }

            fetch(string);
            return null;
        } else {
            return null;
        }
    }

    private static void fetch(String string) {
        if (allowed(string) && INFLIGHT.add(string)) {
            Thread thread =
                    new Thread(
                            () -> {
                                try {
                                    var httpResponse =
                                            HTTP.send(
                                                    HttpRequest.newBuilder(URI.create(string))
                                                            .timeout(Duration.ofSeconds(10L))
                                                            .GET()
                                                            .build(),
                                                    BodyHandlers.ofByteArray());
                                    if (httpResponse.statusCode() / 100 == 2
                                            && httpResponse.body() != null
                                            && ((byte[]) httpResponse.body()).length > 0
                                            && ((byte[]) httpResponse.body()).length <= 524288) {
                                        if (CACHE.size() >= 256) {
                                            CACHE.clear();
                                        }

                                        CACHE.put(string, (byte[]) httpResponse.body());
                                    } else {
                                        MISSED.add(string);
                                    }
                                } catch (Throwable throwable) {
                                    MISSED.add(string);
                                } finally {
                                    INFLIGHT.remove(string);
                                }
                            },
                            "clarity-pfp");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static boolean allowed(String string) {
        try {
            URI uRI = URI.create(string);
            if (!"https".equalsIgnoreCase(uRI.getScheme())) {
                return false;
            }

            String string1 = uRI.getHost() == null ? "" : uRI.getHost().toLowerCase(Locale.ROOT);
            return string1.equals("cdn.discordapp.com") || string1.equals("media.discordapp.net");
        } catch (Throwable throwable) {
            return false;
        }
    }
}
