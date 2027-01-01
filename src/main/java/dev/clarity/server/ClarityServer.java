package dev.clarity.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import dev.clarity.audio.BeatAnalyzer;
import dev.clarity.config.ClarityConfig;
import dev.clarity.friends.FriendsWeb;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

public class ClarityServer {
    private static final int PORT = 7420;
    private static final Object LOCK = new Object();
    private static HttpServer server;
    private static ExecutorService pool;
    private static volatile boolean client = false;
    private static final String LOCKED_PAGE = "<!doctype html><html><head><meta charset=\"utf-8\"><title>Clarity</title>\n<link rel=\"icon\" href=\"/icon.png\">\n<style>\n  html,body{height:100%;margin:0;background:#0b0e17;color:#ededf0;font:15px/1.6 system-ui,-apple-system,Segoe UI,sans-serif}\n  body{display:flex;align-items:center;justify-content:center}\n  .box{max-width:440px;padding:32px 36px;border:1px solid #2a3142;border-radius:16px;background:#161b26;text-align:center}\n  h1{font-size:19px;margin:0 0 10px}\n  p{color:#8b8b93;margin:0}\n  b{color:#ededf0}\n</style></head><body><div class=\"box\">\n  <h1>The web GUI is turned off</h1>\n  <p>Clarity is set to use the in-game <b>ClickGUI</b>, so only one menu edits your config at a time.<br><br>\n  To use this page, open the ClickGUI (Right Shift) &rarr; <b>GUI</b> &rarr; <b>Switch to the web GUI</b>.\n  This tab reloads by itself when you do.</p>\n</div><script>\n  setInterval(function(){fetch(\"/status\",{cache:\"no-store\"}).then(function(r){return r.json()})\n    .then(function(s){if(s&&s.gui===\"Web\")location.reload()}).catch(function(){})},1000);\n</script></body></html>\n";

    public static void init() {
        client = true;
        sync();
    }

    public static void sync() {
        if (client) {
            if (ClarityConfig.webGuiActive()) {
                start();
            } else {
                stopSoon();
            }
        }
    }

    public static void shutdown() {
        client = false;
        stop();
    }

    public static boolean running() {
        synchronized (LOCK) {
            return server != null;
        }
    }

    public static void start() {
        synchronized (LOCK) {
            if (server == null) {
                try {
                    HttpServer httpServer =
                            HttpServer.create(new InetSocketAddress("127.0.0.1", 7420), 0);
                    httpServer.createContext("/", ClarityServer::handleRequest);
                    pool =
                            Executors.newCachedThreadPool(
                                    runnable -> {
                                        Thread thread = new Thread(runnable, "clarity-web");
                                        thread.setDaemon(true);
                                        return thread;
                                    });
                    httpServer.setExecutor(pool);
                    httpServer.start();
                    server = httpServer;
                } catch (IOException iOException) {
                    retryLater();
                }
            }
        }
    }

    private static void retryLater() {
        Thread thread =
                new Thread(
                        () -> {
                            for (int i = 0; i < 10; i++) {
                                try {
                                    Thread.sleep(300L);
                                } catch (InterruptedException interruptedException) {
                                    return;
                                }

                                if (!ClarityConfig.webGuiActive() || running()) {
                                    return;
                                }

                                synchronized (LOCK) {
                                    if (server != null) {
                                        return;
                                    }

                                    try {
                                        HttpServer httpServer =
                                                HttpServer.create(
                                                        new InetSocketAddress("127.0.0.1", 7420), 0);
                                        httpServer.createContext(
                                                "/", ClarityServer::handleRequest);
                                        pool =
                                                Executors.newCachedThreadPool(
                                                        runnable -> {
                                                            Thread thread1 =
                                                                    new Thread(runnable, "clarity-web");
                                                            thread1.setDaemon(true);
                                                            return thread1;
                                                        });
                                        httpServer.setExecutor(pool);
                                        httpServer.start();
                                        server = httpServer;
                                    } catch (IOException iOException) {
                                        continue;
                                    }

                                    return;
                                }
                            }
                        },
                        "clarity-web-retry");
        thread.setDaemon(true);
        thread.start();
    }

    private static void stopSoon() {
        if (running()) {
            Thread thread =
                    new Thread(
                            () -> {
                                try {
                                    Thread.sleep(250L);
                                } catch (InterruptedException interruptedException) {
                                }

                                if (!ClarityConfig.webGuiActive()) {
                                    stop();
                                }
                            },
                            "clarity-web-stop");
            thread.setDaemon(true);
            thread.start();
        }
    }

    public static void stop() {
        HttpServer httpServer;
        ExecutorService executorService;
        synchronized (LOCK) {
            httpServer = server;
            executorService = pool;
            server = null;
            pool = null;
        }

        if (httpServer != null) {
            try {
                httpServer.stop(0);
            } catch (Throwable throwable) {
            }
        }

        if (executorService != null) {
            executorService.shutdownNow();
        }
    }

    private static void handleRequest(HttpExchange httpExchange) throws IOException {
        httpExchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        httpExchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        httpExchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, *");
        if ("OPTIONS".equalsIgnoreCase(httpExchange.getRequestMethod())) {
            httpExchange.sendResponseHeaders(204, -1L);
            httpExchange.close();
        } else {
            String string = httpExchange.getRequestURI().getPath();
            String string1 = httpExchange.getRequestMethod().toUpperCase();
            if (string.equals("/status") && string1.equals("GET")) {
                String string17 = ClarityConfig.webGuiActive() ? "Web" : "ClickGUI";
                String string5 = String.valueOf(string17);
                byte[] f = ("{\"gui\":\"" + string5 + "\"}").getBytes(StandardCharsets.UTF_8);
                httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                httpExchange.sendResponseHeaders(200, f.length);

                try (OutputStream outputStream4 = httpExchange.getResponseBody()) {
                    outputStream4.write(f);
                }
            } else if ((string.equals("/") || string.equals("/index.html"))
                    && string1.equals("GET")) {
                httpExchange.getResponseHeaders().add("Cache-Control", "no-store, no-cache, must-revalidate");
                httpExchange.getResponseHeaders().add("Pragma", "no-cache");
                if (!ClarityConfig.webGuiActive()) {
                    send(httpExchange, 200, "text/html; charset=utf-8", "<!doctype html><html><head><meta charset=\"utf-8\"><title>Clarity</title>\n<link rel=\"icon\" href=\"/icon.png\">\n<style>\n  html,body{height:100%;margin:0;background:#0b0e17;color:#ededf0;font:15px/1.6 system-ui,-apple-system,Segoe UI,sans-serif}\n  body{display:flex;align-items:center;justify-content:center}\n  .box{max-width:440px;padding:32px 36px;border:1px solid #2a3142;border-radius:16px;background:#161b26;text-align:center}\n  h1{font-size:19px;margin:0 0 10px}\n  p{color:#8b8b93;margin:0}\n  b{color:#ededf0}\n</style></head><body><div class=\"box\">\n  <h1>The web GUI is turned off</h1>\n  <p>Clarity is set to use the in-game <b>ClickGUI</b>, so only one menu edits your config at a time.<br><br>\n  To use this page, open the ClickGUI (Right Shift) &rarr; <b>GUI</b> &rarr; <b>Switch to the web GUI</b>.\n  This tab reloads by itself when you do.</p>\n</div><script>\n  setInterval(function(){fetch(\"/status\",{cache:\"no-store\"}).then(function(r){return r.json()})\n    .then(function(s){if(s&&s.gui===\"Web\")location.reload()}).catch(function(){})},1000);\n</script></body></html>\n");
                } else {
                    serveResource(httpExchange, "assets/clarity/Clarity.html", "text/html; charset=utf-8");
                }
            } else if ((string.equals("/favicon.ico") || string.equals("/icon.png"))
                    && string1.equals("GET")) {
                serveResource(httpExchange, "assets/clarity/icon.png", "image/png");
            } else if (string.startsWith("/capes/") && string1.equals("GET")) {
                String string16 = string.substring("/capes/".length());
                if (!string16.contains("..")
                        && !string16.contains("/")
                        && !string16.contains("\\")) {
                    String string6 = String.valueOf(string16);
                    serveResource(httpExchange, "assets/clarity/capes/" + string6, "image/png");
                } else {
                    send(httpExchange, 400, "text/plain", "Bad request");
                }
            } else if (string.startsWith("/skins/") && string1.equals("GET")) {
                String string15 = string.substring("/skins/".length());
                if (!string15.contains("..")
                        && !string15.contains("/")
                        && !string15.contains("\\")) {
                    String string7 = String.valueOf(string15);
                    serveResource(httpExchange, "assets/clarity/skins/" + string7, "image/png");
                } else {
                    send(httpExchange, 400, "text/plain", "Bad request");
                }
            } else if (string.startsWith("/backgrounds/") && string1.equals("GET")) {
                String string14 = string.substring("/backgrounds/".length());
                if (!string14.contains("..")
                        && !string14.contains("/")
                        && !string14.contains("\\")) {
                    String string18 = string14.endsWith(".png") ? "image/png" : "image/jpeg";
                    String string8 = String.valueOf(string14);
                    serveResource(httpExchange, "assets/clarity/backgrounds/" + string8, string18);
                } else {
                    send(httpExchange, 400, "text/plain", "Bad request");
                }
            } else if (!string.startsWith("/preview/")
                            && !string.startsWith("/shader/")
                            && !string.startsWith("/sound/")
                    || !PreviewRoutes.handle(httpExchange, string, string1)) {
                if (string.equals("/currentserver") && string1.equals("GET")) {
                    String string13 = "";

                    try {
                        ServerData serverData1 = Minecraft.getInstance().getCurrentServer();
                        if (serverData1 != null
                                && serverData1.ip != null
                                && !serverData1.ip.isEmpty()) {
                            string13 = serverData1.ip;
                        } else {
                            ClientPacketListener clientPacketListener =
                                    Minecraft.getInstance().getConnection();
                            if (clientPacketListener != null
                                    && clientPacketListener.getConnection() != null
                                    && clientPacketListener.getConnection().getRemoteAddress()
                                            instanceof InetSocketAddress inetSocketAddress) {
                                String string10 = String.valueOf(inetSocketAddress.getPort());
                                String string9 = String.valueOf(inetSocketAddress.getHostString());
                                string13 = string9 + ":" + string10;
                            }
                        }
                    } catch (Throwable throwable5) {
                    }

                    String string11 = String.valueOf(esc(string13));
                    byte[] e = ("{\"ip\":\"" + string11 + "\"}").getBytes(StandardCharsets.UTF_8);
                    httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                    httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                    httpExchange.sendResponseHeaders(200, e.length);

                    try (OutputStream outputStream3 = httpExchange.getResponseBody()) {
                        outputStream3.write(e);
                    }
                } else if (string.equals("/audiodevices") && string1.equals("GET")) {
                    StringBuilder stringBuilder1 = new StringBuilder("[");

                    try {
                        for (String string19 : BeatAnalyzer.deviceNames()) {
                            if (stringBuilder1.length() > 1) {
                                stringBuilder1.append(',');
                            }

                            stringBuilder1.append('"').append(esc(string19)).append('"');
                        }
                    } catch (Throwable throwable6) {
                    }

                    stringBuilder1.append(']');
                    byte[] d = stringBuilder1.toString().getBytes(StandardCharsets.UTF_8);
                    httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                    httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                    httpExchange.sendResponseHeaders(200, d.length);

                    try (OutputStream outputStream2 = httpExchange.getResponseBody()) {
                        outputStream2.write(d);
                    }
                } else if (string.equals("/servers") && string1.equals("GET")) {
                    StringBuilder stringBuilder = new StringBuilder("[");

                    try {
                        ServerList serverList = new ServerList(Minecraft.getInstance());
                        serverList.load();

                        for (int i = 0; i < serverList.size(); i++) {
                            ServerData serverData = serverList.get(i);
                            if (serverData != null) {
                                if (stringBuilder.length() > 1) {
                                    stringBuilder.append(',');
                                }

                                stringBuilder
                                        .append("{\"name\":\"")
                                        .append(esc(serverData.name))
                                        .append("\",\"ip\":\"")
                                        .append(esc(serverData.ip))
                                        .append("\"}");
                            }
                        }
                    } catch (Throwable throwable7) {
                    }

                    stringBuilder.append(']');
                    byte[] c = stringBuilder.toString().getBytes(StandardCharsets.UTF_8);
                    httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                    httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                    httpExchange.sendResponseHeaders(200, c.length);

                    try (OutputStream outputStream1 = httpExchange.getResponseBody()) {
                        outputStream1.write(c);
                    }
                } else if (!string.equals("/friends")
                        || !string1.equals("GET") && !string1.equals("POST")) {
                    if (string.equals("/config") && string1.equals("GET")) {
                        byte[] b = ClarityConfig.getCurrentJson().getBytes(StandardCharsets.UTF_8);
                        httpExchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
                        httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                        httpExchange.sendResponseHeaders(200, b.length);

                        try (OutputStream outputStream = httpExchange.getResponseBody()) {
                            outputStream.write(b);
                        }
                    } else if (string.equals("/config") && string1.equals("POST")) {
                        String string12 =
                                new String(
                                        httpExchange.getRequestBody().readAllBytes(),
                                        StandardCharsets.UTF_8);
                        if (!ClarityConfig.webGuiActive()) {
                            send(httpExchange, 423, "text/plain", "Web GUI is locked: GUI is set to ClickGUI");
                        } else {
                            ClarityConfig.update(string12);
                            send(httpExchange, 204, "text/plain", "");
                        }
                    } else {
                        send404(httpExchange);
                    }
                } else if (!ClarityConfig.webGuiActive()) {
                    send(httpExchange, 423, "text/plain", "Web GUI is locked: GUI is set to ClickGUI");
                } else {
                    String string2;
                    if (string1.equals("POST")) {
                        String string3 = httpExchange.getRequestHeaders().getFirst("Origin");
                        if (string3 != null
                                && !string3.equals("http://127.0.0.1:7420")
                                && !string3.equals("http://localhost:7420")) {
                            send(httpExchange, 403, "text/plain", "Forbidden");
                            return;
                        }

                        String string4 =
                                new String(
                                        httpExchange.getRequestBody().readAllBytes(),
                                        StandardCharsets.UTF_8);
                        string2 = FriendsWeb.apply(string4);
                    } else {
                        string2 = FriendsWeb.model();
                    }

                    httpExchange.getResponseHeaders().add("Cache-Control", "no-store");
                    send(httpExchange, 200, "application/json; charset=utf-8", string2);
                }
            }
        }
    }

    private static String esc(String string) {
        return string == null
                ? ""
                : string.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void serveResource(HttpExchange httpExchange, String string, String string1)
            throws IOException {
        String string2 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(ClarityServer.class, "/" + string2)) {
            if (inputStream == null) {
                send404(httpExchange);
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

    private static void send404(HttpExchange httpExchange) throws IOException {
        send(httpExchange, 404, "text/plain", "Not found");
    }
}
