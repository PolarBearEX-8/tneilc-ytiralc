package dev.clarity.server;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.config.ClarityConfig;
import dev.clarity.preview.Previews;
import dev.clarity.util.ClResource;

final class PreviewRoutes {
    private static final Set<String> SOUND_DIRS = Set.of("hit", "kill", "ui");
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9_\\-]+\\.ogg");

    private PreviewRoutes() {}

    static boolean handle(HttpExchange httpExchange, String string, String string1)
            throws IOException {
        if (string.startsWith("/sound/") && string1.equals("GET")) {
            String[] strings = string.substring(7).split("/");
            if (strings.length == 2
                    && SOUND_DIRS.contains(strings[0])
                    && SAFE.matcher(strings[1]).matches()) {
                String string8 = strings[0];
                String string6 = String.valueOf(strings[1]);
                String string5 = String.valueOf(string8);
                resource(httpExchange, "assets/clarity/sounds/" + string5 + "/" + string6, "audio/ogg");
                return true;
            } else {
                send(httpExchange, 400, "text/plain", "Bad request");
                return true;
            }
        } else if (string.equals("/preview/sound")) {
            if (!string1.equals("POST")) {
                send(httpExchange, 405, "text/plain", "POST only");
                return true;
            }

            String string2 = httpExchange.getRequestHeaders().getFirst("Origin");
            if (string2 != null && !string2.equals("http://127.0.0.1:7420") && !string2.equals("http://localhost:7420")) {
                send(httpExchange, 403, "text/plain", "Forbidden");
                return true;
            }

            if (!ClarityConfig.webGuiActive()) {
                send(httpExchange, 423, "text/plain", "Web GUI is locked");
                return true;
            }

            String string3 =
                    new String(
                            httpExchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            String string4;
            try {
                string4 =
                        Previews.playSound(
                                field(string3, "module"),
                                field(string3, "setting"),
                                field(string3, "value"));
            } catch (Throwable throwable) {
                string4 = "Couldn't preview that";
            }

            httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
            String string9 = "application/json; charset=utf-8";
            String string10;
            if (string4 == null) {
                string10 = "{\"ok\":true}";
            } else {
                String string7 =
                        String.valueOf(
                                string4.replace("\\", "\\\\").replace("\"", "\\\""));
                string10 = "{\"ok\":false,\"error\":\"" + string7 + "\"}";
            }

            send(httpExchange, 200, string9, string10);
            return true;
        } else {
            return false;
        }
    }

    static String field(String string, String string1) {
        if (string == null) {
            return null;
        }

        String string2 = String.valueOf(Pattern.quote(string1));
        Matcher matcher = Pattern.compile("\"" + string2 + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(string);
        return !matcher.find()
                ? null
                : matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static void resource(HttpExchange httpExchange, String string, String string1)
            throws IOException {
        String string2 = String.valueOf(string);

        try (InputStream inputStream = ClResource.stream(PreviewRoutes.class, "/" + string2)) {
            if (inputStream == null) {
                send(httpExchange, 404, "text/plain", "Not found");
                return;
            }

            byte[] b = inputStream.readAllBytes();
            httpExchange.getResponseHeaders().add("Content-Type", string1);
            httpExchange.getResponseHeaders().add("Cache-Control", "no-cache");
            httpExchange.sendResponseHeaders(200, b.length);

            try (OutputStream outputStream = httpExchange.getResponseBody()) {
                outputStream.write(b);
            }
        }
    }

    private static void send(HttpExchange httpExchange, int i, String string, String string1)
            throws IOException {
        byte[] b = string1.getBytes(StandardCharsets.UTF_8);
        httpExchange.getResponseHeaders().add("Content-Type", string);
        httpExchange.sendResponseHeaders(i, b.length > 0 ? b.length : -1L);
        if (b.length > 0) {
            try (OutputStream outputStream = httpExchange.getResponseBody()) {
                outputStream.write(b);
            }
        } else {
            httpExchange.close();
        }
    }
}
