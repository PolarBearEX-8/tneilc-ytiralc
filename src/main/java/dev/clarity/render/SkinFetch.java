package dev.clarity.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

public final class SkinFetch {
    private static final HttpClient HTTP =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5L))
                    .followRedirects(Redirect.NORMAL)
                    .build();
    private static final ExecutorService POOL =
            Executors.newFixedThreadPool(
                    2,
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-skins");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static final Map<String, SkinFetch.Entry> CACHE = new ConcurrentHashMap<>();

    private SkinFetch() {}

    public static String key(String string, UUID uUID) {
        String string2;
        if (uUID != null) {
            string2 = uUID.toString();
        } else {
            String string1 = String.valueOf(string == null ? "" : string.toLowerCase(Locale.ROOT));
            string2 = "name:" + string1;
        }

        return string2;
    }

    public static SkinFetch.Entry request(String string, UUID uUID) {
        SkinFetch.Entry entry =
                CACHE.computeIfAbsent(key(string, uUID), string1 -> new SkinFetch.Entry());
        if (!entry.started && (string != null && !string.isBlank() || uUID != null)) {
            entry.started = true;
            POOL.submit(
                    () -> {
                        try {
                            fetch(entry, string, uUID);
                        } finally {
                            entry.done = true;
                        }
                    });
        }

        return entry;
    }

    private static void fetch(SkinFetch.Entry entry, String string, UUID uUID) {
        byte[] b = null;
        boolean bl = false;

        try {
            String string1 = uUID != null ? uUID.toString().replace("-", "") : null;
            if (string1 == null && string != null && !string.isBlank()) {
                String string4 = String.valueOf(string);
                String string2 = get("https://api.mojang.com/users/profiles/minecraft/" + string4);
                if (string2 != null) {
                    string1 =
                            JsonParser.parseString(string2)
                                    .getAsJsonObject()
                                    .get("id")
                                    .getAsString();
                }
            }

            if (string1 != null) {
                String string5 = String.valueOf(string1);
                String string7 = get("https://sessionserver.mojang.com/session/minecraft/profile/" + string5);
                if (string7 != null) {
                    JsonObject jsonObject = JsonParser.parseString(string7).getAsJsonObject();
                    String string3 =
                            jsonObject
                                    .getAsJsonArray("properties")
                                    .get(0)
                                    .getAsJsonObject()
                                    .get("value")
                                    .getAsString();
                    JsonObject jsonObject1 =
                            JsonParser.parseString(
                                            new String(
                                                    Base64.getDecoder().decode(string3),
                                                    StandardCharsets.UTF_8))
                                    .getAsJsonObject()
                                    .getAsJsonObject("textures");
                    if (jsonObject1 != null && jsonObject1.has("SKIN")) {
                        JsonObject jsonObject2 = jsonObject1.getAsJsonObject("SKIN");
                        bl =
                                jsonObject2.has("metadata")
                                        && "slim"
                                                .equals(
                                                        jsonObject2
                                                                .getAsJsonObject("metadata")
                                                                .get("model")
                                                                .getAsString());
                        b =
                                bytes(
                                        jsonObject2
                                                .get("url")
                                                .getAsString()
                                                .replace("http://", "https://"));
                    }
                }
            }
        } catch (Throwable throwable1) {
        }

        if (b == null && string != null && !string.isBlank()) {
            try {
                String string6 = String.valueOf(string);
                b = bytes("https://mc-heads.net/skin/" + string6);
            } catch (Throwable throwable) {
            }
        }

        if (b != null) {
            ByteBuffer byteBuffer = decode(b);
            if (byteBuffer != null) {
                entry.slim = bl || isSlim(byteBuffer);
                entry.rgba = byteBuffer;
            }
        }
    }

    private static String get(String string) throws Exception {
        var httpResponse =
                HTTP.send(
                        HttpRequest.newBuilder(URI.create(string))
                                .timeout(Duration.ofSeconds(8L))
                                .GET()
                                .build(),
                        BodyHandlers.ofString());
        return httpResponse.statusCode() == 200 ? (String) httpResponse.body() : null;
    }

    private static byte[] bytes(String string) throws Exception {
        var httpResponse =
                HTTP.send(
                        HttpRequest.newBuilder(URI.create(string))
                                .timeout(Duration.ofSeconds(8L))
                                .GET()
                                .build(),
                        BodyHandlers.ofByteArray());
        return httpResponse.statusCode() == 200 && ((byte[]) httpResponse.body()).length > 64
                ? (byte[]) httpResponse.body()
                : null;
    }

    public static ByteBuffer decode(byte[] b) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                return null;
            }

            try {
                int i = intBuffer.get(0);
                int j = intBuffer1.get(0);
                if (i == 64 && (j == 64 || j == 32)) {
                    ByteBuffer byteBuffer2 = BufferUtils.createByteBuffer(16384);

                    for (int k = 0; k < i * j * 4; k++) {
                        byteBuffer2.put(k, byteBuffer1.get(k));
                    }

                    if (j == 32) {
                        copy(byteBuffer2, 0, 16, 16, 48, 16, 16);
                        copy(byteBuffer2, 40, 16, 32, 48, 16, 16);
                    }

                    return byteBuffer2;
                } else {
                    return null;
                }
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void copy(ByteBuffer byteBuffer, int i, int j, int k, int l, int m, int n) {
        for (int o = 0; o < n; o++) {
            for (int p = 0; p < m; p++) {
                for (int q = 0; q < 4; q++) {
                    byteBuffer.put(
                            ((l + o) * 64 + k + p) * 4 + q,
                            byteBuffer.get(((j + o) * 64 + i + p) * 4 + q));
                }
            }
        }
    }

    private static boolean isSlim(ByteBuffer byteBuffer) {
        return (byteBuffer.get(5339) & 255) == 0 && (byteBuffer.get(6619) & 255) == 0;
    }

    public static final class Entry {
        public volatile ByteBuffer rgba;
        public volatile boolean slim;
        public volatile boolean done;
        volatile boolean started;
    }
}
