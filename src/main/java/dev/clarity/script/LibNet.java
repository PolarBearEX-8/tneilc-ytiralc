package dev.clarity.script;

import need.clarity.lib.luau.LuaState;
import java.io.InputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import need.clarity.lib.luau.LuaError;

final class LibNet {
    private static final int MAX_REPLY = 1048576;
    private static final int MAX_BODY = 65536;
    private static final int PER_MINUTE = 60;
    private static final Set<String> HEADERS = Set.of("accept", "content-type", "authorization", "x-api-key");
    private static final Map<String, ArrayDeque<Long>> USE = new HashMap<>();
    private static HttpClient client;

    private LibNet() {}

    static boolean internal(InetAddress inetAddress) {
        if (!inetAddress.isLoopbackAddress()
                && !inetAddress.isAnyLocalAddress()
                && !inetAddress.isLinkLocalAddress()
                && !inetAddress.isSiteLocalAddress()
                && !inetAddress.isMulticastAddress()) {
            byte[] b = inetAddress.getAddress();
            if (inetAddress instanceof Inet6Address) {
                return (b[0] & 254) == 252;
            }

            int i = b[0] & 255;
            int j = b[1] & 255;
            return i == 0
                    || i == 100 && j >= 64 && j < 128
                    || i == 192 && j == 0
                    || i == 198 && (j == 18 || j == 19)
                    || i >= 240;
        } else {
            return true;
        }
    }

    static URI check(String string, Set set) {
        URI uRI;
        try {
            uRI = new URI(string);
        } catch (URISyntaxException uRISyntaxException) {
            throw new LuaError("That is not a valid link");
        }

        if (!"https".equalsIgnoreCase(uRI.getScheme())) {
            throw new LuaError("Links should start with https://");
        }

        String string1 = uRI.getHost() == null ? "" : uRI.getHost().toLowerCase(Locale.ROOT);
        if (uRI.getUserInfo() == null && (uRI.getPort() == -1 || uRI.getPort() == 443)) {
            if (!set.contains(string1)) {
                String string3 = String.valueOf(string1);
                String string2 = String.valueOf(string1);
                throw new LuaError("This script may not open " + string2 + ". Add this line at the top of the script: --@site " + string3);
            } else {
                return uRI;
            }
        } else {
            throw new LuaError("That link is not allowed");
        }
    }

    static void register() {
        Api.lib("http", "Talks to websites. List every site at the top of the script, like --@site api.example.com. Only https works.");
        Api.fn(
                "http",
                "request(options: {url: string, method: string?, headers: {[string]: string}?, body: string?}, done: (reply: {ok: boolean, status: number?, body: string?, error: string?}) -> ())",
                "Sends a request and runs a function with the answer.",
                Perm.WEB,
                args -> {
                    Script script = Script.current();
                    Map<String, Object> map = args.opts();
                    int i = args.fn();
                    URI uRI =
                            check(
                                    String.valueOf(map.get("url")),
                                    script.header.permissions().contains(Perm.WEB)
                                            ? script.header.sites()
                                            : Set.of());
                    String string =
                            String.valueOf(map.getOrDefault("method", "GET"))
                                    .toUpperCase(Locale.ROOT);
                    String string1 = map.get("body") instanceof String string2 ? string2 : null;
                    if (!Set.of("GET", "POST", "PUT", "PATCH", "DELETE")
                            .contains(string)) {
                        throw new LuaError("The method should be GET, POST, PUT, PATCH or DELETE");
                    }

                    byte[] b =
                            string1 == null
                                    ? new byte[0]
                                    : string1.getBytes(StandardCharsets.UTF_8);
                    if (b.length > 65536) {
                        throw new LuaError("A script can send at most 64 KB");
                    }

                    ArrayDeque<Long> arrayDeque =
                            USE.computeIfAbsent(script.id, string5 -> new ArrayDeque<>());
                    long l = System.currentTimeMillis();

                    while (!arrayDeque.isEmpty() && l - arrayDeque.peekFirst() > 60000L) {
                        arrayDeque.pollFirst();
                    }

                    if (arrayDeque.size() >= 60) {
                        throw new LuaError("A script can send at most 60 requests a minute");
                    }

                    Builder builder;
                    try {
                        builder =
                                HttpRequest.newBuilder(uRI)
                                        .timeout(Duration.ofSeconds(15L))
                                        .method(
                                                string,
                                                b.length == 0
                                                        ? BodyPublishers.noBody()
                                                        : BodyPublishers.ofByteArray(b));
                        builder.header("User-Agent", "ClarityScript");
                        if (map.get("headers") instanceof Map map1) {
                            for (Entry entry : (Set<Map.Entry>) map1.entrySet()) {
                                String string3 = String.valueOf(entry.getKey());
                                if (!HEADERS.contains(string3.toLowerCase(Locale.ROOT))) {
                                    String string4 = String.valueOf(string3);
                                    throw new LuaError("Scripts cannot set the " + string4 + " header");
                                }

                                builder.header(string3, String.valueOf(entry.getValue()));
                            }
                        }
                    } catch (IllegalArgumentException illegalArgumentException) {
                        throw new LuaError("That request is not valid");
                    }

                    arrayDeque.addLast(l);
                    int j = args.L.ref(i);
                    int k = script.runs;
                    HttpRequest httpRequest = builder.build();
                    ScriptManager.io(
                            () -> {
                                Map<String, Object> map2 = send(httpRequest);
                                ScriptManager.main(
                                        () -> {
                                            if (script.runs == k && script.running()) {
                                                script.call(
                                                        j, luaState -> Lua.push(luaState, map2));
                                                script.unref(j);
                                            }
                                        });
                            });
                    return 0;
                });
    }

    private static Map<String, Object> send(HttpRequest httpRequest) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("ok", false);

        try {
            for (InetAddress inetAddress : InetAddress.getAllByName(httpRequest.uri().getHost())) {
                if (internal(inetAddress)) {
                    linkedHashMap.put("error", "That site points at a private network");
                    return linkedHashMap;
                }
            }

            synchronized (LibNet.class) {
                if (client == null) {
                    client =
                            HttpClient.newBuilder()
                                    .followRedirects(Redirect.NEVER)
                                    .connectTimeout(Duration.ofSeconds(10L))
                                    .build();
                }
            }

            var httpResponse = client.send(httpRequest, BodyHandlers.ofInputStream());

            byte[] b;
            try (InputStream inputStream = (InputStream) httpResponse.body()) {
                b = inputStream.readNBytes(1048577);
            }

            if (b.length > 1048576) {
                linkedHashMap.put("error", "The answer is bigger than 1 MB");
                return linkedHashMap;
            }

            linkedHashMap.put("ok", httpResponse.statusCode() / 100 == 2);
            linkedHashMap.put("status", httpResponse.statusCode());
            linkedHashMap.put("body", new String(b, StandardCharsets.UTF_8));
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            linkedHashMap.put("error", "Stopped");
        } catch (Exception exception) {
            linkedHashMap.put("error", "Could not reach the site");
        }

        return linkedHashMap;
    }
}
