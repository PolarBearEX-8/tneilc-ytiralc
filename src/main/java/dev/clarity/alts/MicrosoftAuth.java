package dev.clarity.alts;

import com.sun.net.httpserver.HttpExchange;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import dev.clarity.config.ConfigFiles;

public final class MicrosoftAuth {
    private static final String AUTHORIZE = "https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize";
    private static final String TOKEN = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
    private static final String XBL = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final String MC_LOGIN = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private static final String MC_PROFILE = "https://api.minecraftservices.com/minecraft/profile";
    private static final String REDIRECT_PATH = "/in_game_account_switcher_long_enough_uri_to_prevent_accidental_leaks_on_screensharing_even_if_you_have_like_extremely_big_screen_though_it_might_not_mork_but_we_will_try_it_anyway_to_prevent_funny_things_from_happening_or_something";
    private static final String SCOPE = "XboxLive.signin offline_access";
    public static final String LAUNCHER_CLIENT_ID = "00000000402b5328";
    private static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
    private static final SecureRandom RNG = new SecureRandom();
    private static volatile HttpServer pending;
    private static volatile CompletableFuture<Map<String, String>> pendingCallback;
    public static final String CANCELLED = "Cancelled";

    private MicrosoftAuth() {}

    public static CompletableFuture<AltStore.Alt> browserLogin(String string, Consumer<String> consumer) {
        CompletableFuture<AltStore.Alt> completableFuture = new CompletableFuture<>();
        if (string != null && !string.isBlank()) {
            cancel();
            Thread thread =
                    new Thread(
                            () -> {
                                HttpServer httpServer = null;

                                try {
                                    String string2 = randomUrlSafe(64);
                                    String string12 =
                                            base64Url(
                                                    MessageDigest.getInstance("SHA-256")
                                                            .digest(
                                                                    string2.getBytes(
                                                                            StandardCharsets
                                                                                    .US_ASCII)));
                                    String string3 = randomUrlSafe(24);
                                    httpServer =
                                            HttpServer.create(
                                                    new InetSocketAddress(
                                                            InetAddress.getLoopbackAddress(), 0),
                                                    0);
                                    pending = httpServer;
                                    int i = httpServer.getAddress().getPort();
                                    String string6 = String.valueOf(i);
                                    String string4 = "http://localhost:" + string6 + "/in_game_account_switcher_long_enough_uri_to_prevent_accidental_leaks_on_screensharing_even_if_you_have_like_extremely_big_screen_though_it_might_not_mork_but_we_will_try_it_anyway_to_prevent_funny_things_from_happening_or_something";
                                    CompletableFuture<Map<String, String>> completableFuture2 = new CompletableFuture<>();
                                    pendingCallback = completableFuture2;
                                    httpServer.createContext(
                                            "/",
                                            httpExchange -> {
                                                Map<String, String> map1 =
                                                        parseQuery(
                                                                httpExchange
                                                                        .getRequestURI()
                                                                        .getRawQuery());
                                                boolean bl =
                                                        map1.containsKey("code")
                                                                && string3.equals(
                                                                        map1.get("state"));
                                                byte[] b =
                                                        page(bl).getBytes(StandardCharsets.UTF_8);
                                                httpExchange
                                                        .getResponseHeaders()
                                                        .add("Content-Type", "text/html; charset=utf-8");
                                                httpExchange.sendResponseHeaders(200, b.length);

                                                try (OutputStream outputStream =
                                                        httpExchange.getResponseBody()) {
                                                    outputStream.write(b);
                                                }

                                                if (map1.containsKey("code")
                                                        || map1.containsKey("error")) {
                                                    completableFuture2.complete(map1);
                                                }
                                            });
                                    httpServer.start();
                                    String string13 = enc(string);
                                    String string14 = enc(string4);
                                    String string15 = enc("XboxLive.signin offline_access");
                                    String string11 = String.valueOf(string3);
                                    String string10 = String.valueOf(string12);
                                    String string9 = String.valueOf(string15);
                                    String string8 = String.valueOf(string14);
                                    String string7 = String.valueOf(string13);
                                    String string5 =
                                            "https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize?client_id=" + string7 + "&response_type=code&redirect_uri=" + string8 + "&response_mode=query&scope="
                                                    + string9 + "&code_challenge=" + string10 + "&code_challenge_method=S256&state="
                                                    + string11 + "&prompt=select_account";
                                    consumer.accept("Continue in your browser…");
                                    ConfigFiles.openUrl(string5);
                                    Map<String, String> map = completableFuture2.get(5L, TimeUnit.MINUTES);
                                    if (map.containsKey("error")) {
                                        throw new MicrosoftAuth.AuthException(
                                                (String)
                                                        map.getOrDefault(
                                                                "error_description",
                                                                (String) map.get("error")));
                                    }

                                    if (!string3.equals(map.get("state"))) {
                                        throw new MicrosoftAuth.AuthException("Sign-in response didn't match this request");
                                    }

                                    consumer.accept("Signing in…");
                                    JsonObject jsonObject =
                                            postForm(
                                                    "https://login.microsoftonline.com/consumers/oauth2/v2.0/token",
                                                    Map.of(
                                                            "client_id",
                                                            string,
                                                            "grant_type",
                                                            "authorization_code",
                                                            "code",
                                                            (String) map.get("code"),
                                                            "redirect_uri",
                                                            string4,
                                                            "code_verifier",
                                                            string2,
                                                            "scope",
                                                            "XboxLive.signin offline_access"));
                                    AltStore.Alt alt = finish(string, jsonObject, consumer);
                                    completableFuture.complete(alt);
                                } catch (ExecutionException executionException) {
                                    Throwable throwable = executionException.getCause();
                                    completableFuture.completeExceptionally(
                                            throwable instanceof MicrosoftAuth.AuthException
                                                    ? throwable
                                                    : new MicrosoftAuth.AuthException(
                                                            friendly(
                                                                    throwable == null
                                                                            ? executionException
                                                                            : throwable)));
                                } catch (TimeoutException timeoutException) {
                                    completableFuture.completeExceptionally(
                                            new MicrosoftAuth.AuthException("Sign-in timed out"));
                                } catch (Throwable throwable1) {
                                    completableFuture.completeExceptionally(
                                            throwable1 instanceof MicrosoftAuth.AuthException
                                                    ? throwable1
                                                    : new MicrosoftAuth.AuthException(
                                                            friendly(throwable1)));
                                } finally {
                                    if (httpServer != null) {
                                        httpServer.stop(0);
                                    }

                                    if (pending == httpServer) {
                                        pending = null;
                                    }
                                }
                            },
                            "clarity-ms-login");
            thread.setDaemon(true);
            thread.start();
            return completableFuture;
        } else {
            completableFuture.completeExceptionally(new MicrosoftAuth.AuthException("No Azure Client ID configured (build has no default; set one in Main Menu settings)"));
            return completableFuture;
        }
    }

    public static CompletableFuture<AltStore.Alt> tokenLogin(String string, Consumer<String> consumer) {
        CompletableFuture<AltStore.Alt> completableFuture = new CompletableFuture<>();
        String string1 = string == null ? "" : string.trim();
        if (string1.regionMatches(true, 0, "Bearer ", 0, 7)) {
            string1 = string1.substring(7).trim();
        }

        if (string1.isEmpty()) {
            completableFuture.completeExceptionally(new MicrosoftAuth.AuthException("No token found on the clipboard"));
            return completableFuture;
        } else if (!string1.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")) {
            completableFuture.completeExceptionally(new MicrosoftAuth.AuthException("The clipboard doesn't hold a session token"));
            return completableFuture;
        } else {
            String string2 = string1;
            Thread thread =
                    new Thread(
                            () -> {
                                try {
                                    completableFuture.complete(fromMcToken(string2, consumer));
                                } catch (Throwable throwable) {
                                    completableFuture.completeExceptionally(
                                            throwable instanceof MicrosoftAuth.AuthException
                                                    ? throwable
                                                    : new MicrosoftAuth.AuthException(
                                                            friendly(throwable)));
                                }
                            },
                            "clarity-token-login");
            thread.setDaemon(true);
            thread.start();
            return completableFuture;
        }
    }

    private static AltStore.Alt fromMcToken(String string, Consumer<String> consumer) throws Exception {
        consumer.accept("Checking token…");
        HttpClient httpClient = HTTP;
        Builder builder = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"));
        String string3 = "Authorization";
        String string1 = String.valueOf(string);
        var httpResponse =
                httpClient.send(
                        builder.header(string3, "Bearer " + string1)
                                .timeout(Duration.ofSeconds(15L))
                                .GET()
                                .build(),
                        BodyHandlers.ofString());
        if (httpResponse.statusCode() == 401 || httpResponse.statusCode() == 403) {
            throw new MicrosoftAuth.AuthException("This token is invalid or expired");
        } else if (httpResponse.statusCode() == 404) {
            throw new MicrosoftAuth.AuthException("This account doesn't own Minecraft");
        } else if (httpResponse.statusCode() / 100 != 2) {
            String string2 = String.valueOf(httpResponse.statusCode());
            throw new MicrosoftAuth.AuthException("Couldn't verify the token (" + string2 + ")");
        } else {
            JsonObject jsonObject =
                    JsonParser.parseString((String) httpResponse.body()).getAsJsonObject();
            if (jsonObject.has("name") && jsonObject.has("id")) {
                AltStore.Alt alt = new AltStore.Alt();
                alt.name = jsonObject.get("name").getAsString();
                alt.uuid = jsonObject.get("id").getAsString();
                alt.refreshToken = "";
                alt.clientId = "";
                alt.mcToken = string;
                alt.mcTokenExpiry = expiryFromToken(string);
                alt.source = "token";
                return alt;
            } else {
                throw new MicrosoftAuth.AuthException("This token isn't a Minecraft session token");
            }
        }
    }

    public static AltStore.Alt importRefresh(String string, String string1, Consumer<String> consumer)
            throws MicrosoftAuth.AuthException {
        String string2 = string == null ? "" : string.trim();
        String string3 = string1 != null && !string1.isBlank() ? string1.trim() : "00000000402b5328";
        if (string2.isEmpty()) {
            throw new MicrosoftAuth.AuthException("No refresh token");
        }

        try {
            JsonObject jsonObject =
                    postForm(
                            "https://login.microsoftonline.com/consumers/oauth2/v2.0/token",
                            Map.of(
                                    "client_id", string3, "grant_type", "refresh_token", "refresh_token", string2,
                                    "scope", "XboxLive.signin offline_access"));
            AltStore.Alt alt = finish(string3, jsonObject, consumer);
            alt.source = "microsoft";
            return alt;
        } catch (MicrosoftAuth.AuthException authException) {
            throw authException;
        } catch (Throwable throwable) {
            throw new MicrosoftAuth.AuthException(friendly(throwable));
        }
    }

    private static long expiryFromToken(String string) {
        try {
            String[] strings = string.split("\\.");
            if (strings.length >= 2) {
                String string1 =
                        new String(
                                Base64.getUrlDecoder().decode(strings[1]), StandardCharsets.UTF_8);
                JsonObject jsonObject = JsonParser.parseString(string1).getAsJsonObject();
                if (jsonObject.has("exp")) {
                    return jsonObject.get("exp").getAsLong() * 1000L;
                }
            }
        } catch (Throwable throwable) {
        }

        return System.currentTimeMillis() + 82800000L;
    }

    public static void cancel() {
        HttpServer httpServer = pending;
        pending = null;
        CompletableFuture<Map<String, String>> completableFuture = pendingCallback;
        pendingCallback = null;
        if (completableFuture != null) {
            completableFuture.completeExceptionally(new MicrosoftAuth.AuthException("Cancelled"));
        }

        if (httpServer != null) {
            try {
                httpServer.stop(0);
            } catch (Throwable throwable) {
            }
        }
    }

    public static AltStore.Alt ensureFresh(AltStore.Alt alt, Consumer<String> consumer)
            throws MicrosoftAuth.AuthException {
        if (alt.hasFreshToken()) {
            return alt;
        }

        if (!alt.refreshToken.isEmpty() && !alt.clientId.isEmpty()) {
            String string = String.valueOf(alt.name);
            consumer.accept("Refreshing " + string + "…");

            try {
                JsonObject jsonObject =
                        postForm(
                                "https://login.microsoftonline.com/consumers/oauth2/v2.0/token",
                                Map.of(
                                        "client_id",
                                        alt.clientId,
                                        "grant_type",
                                        "refresh_token",
                                        "refresh_token",
                                        alt.refreshToken,
                                        "scope",
                                        "XboxLive.signin offline_access"));
                AltStore.Alt alt1 = finish(alt.clientId, jsonObject, consumer);
                alt1.lastUsed = alt.lastUsed;
                return alt1;
            } catch (MicrosoftAuth.AuthException authException) {
                throw authException;
            } catch (Throwable throwable) {
                throw new MicrosoftAuth.AuthException(friendly(throwable));
            }
        } else {
            throw new MicrosoftAuth.AuthException("Session expired, sign in again");
        }
    }

    private static AltStore.Alt finish(String string, JsonObject jsonObject, Consumer<String> consumer)
            throws Exception {
        if (!jsonObject.has("access_token")) {
            throw new MicrosoftAuth.AuthException(describeMsError(jsonObject));
        }

        String string1 = jsonObject.get("access_token").getAsString();
        String string2 = jsonObject.has("refresh_token") ? jsonObject.get("refresh_token").getAsString() : "";
        consumer.accept("Xbox Live…");
        JsonObject jsonObject1 = new JsonObject();
        JsonObject jsonObject2 = new JsonObject();
        jsonObject2.addProperty("AuthMethod", "RPS");
        jsonObject2.addProperty("SiteName", "user.auth.xboxlive.com");
        String string15 = "RpsTicket";
        String string7 = String.valueOf(string1);
        jsonObject2.addProperty(string15, "d=" + string7);
        jsonObject1.add("Properties", jsonObject2);
        jsonObject1.addProperty("RelyingParty", "http://auth.xboxlive.com");
        jsonObject1.addProperty("TokenType", "JWT");
        JsonObject jsonObject3 = postJson("https://user.auth.xboxlive.com/user/authenticate", jsonObject1, null);
        if (!jsonObject3.has("Token")) {
            throw new MicrosoftAuth.AuthException("Xbox Live sign-in failed");
        }

        String string3 = jsonObject3.get("Token").getAsString();
        String string4 =
                jsonObject3
                        .getAsJsonObject("DisplayClaims")
                        .getAsJsonArray("xui")
                        .get(0)
                        .getAsJsonObject()
                        .get("uhs")
                        .getAsString();
        JsonObject jsonObject4 = new JsonObject();
        JsonObject jsonObject5 = new JsonObject();
        jsonObject5.addProperty("SandboxId", "RETAIL");
        JsonArray jsonArray = new JsonArray();
        jsonArray.add(string3);
        jsonObject5.add("UserTokens", jsonArray);
        jsonObject4.add("Properties", jsonObject5);
        jsonObject4.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        jsonObject4.addProperty("TokenType", "JWT");
        JsonObject jsonObject6 = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", jsonObject4, null);
        if (jsonObject6.has("XErr")) {
            throw new MicrosoftAuth.AuthException(
                    describeXErr(jsonObject6.get("XErr").getAsLong()));
        }

        String string5 = jsonObject6.get("Token").getAsString();
        consumer.accept("Minecraft…");
        JsonObject jsonObject7 = new JsonObject();
        string15 = "identityToken";
        String string9 = String.valueOf(string5);
        String string8 = String.valueOf(string4);
        jsonObject7.addProperty(string15, "XBL3.0 x=" + string8 + ";" + string9);
        JsonObject jsonObject8 = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", jsonObject7, null);
        if (!jsonObject8.has("access_token")) {
            String string14;
            if (jsonObject8.has("errorMessage")) {
                String string10 = String.valueOf(jsonObject8.get("errorMessage").getAsString());
                string14 = ": " + string10;
            } else {
                string14 = " (is this Azure app approved for Minecraft?)";
            }

            String string11 = String.valueOf(string14);
            MicrosoftAuth.AuthException authException =
                    new MicrosoftAuth.AuthException("Minecraft rejected the sign-in" + string11);
            throw authException;
        } else {
            String string6 = jsonObject8.get("access_token").getAsString();
            long l = jsonObject8.has("expires_in") ? jsonObject8.get("expires_in").getAsLong() : 86400L;
            HttpClient httpClient = HTTP;
            Builder builder = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"));
            String string16 = "Authorization";
            String string12 = String.valueOf(string6);
            var httpResponse =
                    httpClient.send(
                            builder.header(string16, "Bearer " + string12)
                                    .timeout(Duration.ofSeconds(15L))
                                    .GET()
                                    .build(),
                            BodyHandlers.ofString());
            if (httpResponse.statusCode() == 404) {
                throw new MicrosoftAuth.AuthException("This account doesn't own Minecraft");
            } else if (httpResponse.statusCode() / 100 != 2) {
                String string13 = String.valueOf(httpResponse.statusCode());
                throw new MicrosoftAuth.AuthException("Profile lookup failed (" + string13 + ")");
            } else {
                JsonObject jsonObject9 =
                        JsonParser.parseString((String) httpResponse.body()).getAsJsonObject();
                AltStore.Alt alt = new AltStore.Alt();
                alt.name = jsonObject9.get("name").getAsString();
                alt.uuid = jsonObject9.get("id").getAsString();
                alt.refreshToken = string2;
                alt.clientId = string;
                alt.mcToken = string6;
                alt.mcTokenExpiry = System.currentTimeMillis() + l * 1000L;
                alt.source = "microsoft";
                return alt;
            }
        }
    }

    private static JsonObject postForm(String string, Map<String, String> map) throws Exception {
        StringBuilder stringBuilder = new StringBuilder();

        for (var entry : map.entrySet()) {
            if (stringBuilder.length() > 0) {
                stringBuilder.append('&');
            }

            stringBuilder
                    .append(enc((String) entry.getKey()))
                    .append('=')
                    .append(enc((String) entry.getValue()));
        }

        var httpResponse =
                HTTP.send(
                        HttpRequest.newBuilder(URI.create(string))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .header("Accept", "application/json")
                                .timeout(Duration.ofSeconds(20L))
                                .POST(BodyPublishers.ofString(stringBuilder.toString()))
                                .build(),
                        BodyHandlers.ofString());
        return parse((String) httpResponse.body());
    }

    private static JsonObject postJson(String string, JsonObject jsonObject, String string1)
            throws Exception {
        Builder builder =
                HttpRequest.newBuilder(URI.create(string))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(20L))
                        .POST(BodyPublishers.ofString(jsonObject.toString()));
        if (string1 != null) {
            String string3 = "Authorization";
            String string2 = String.valueOf(string1);
            builder.header(string3, "Bearer " + string2);
        }

        var httpResponse = HTTP.send(builder.build(), BodyHandlers.ofString());
        if (httpResponse.statusCode() == 403 && string.equals("https://api.minecraftservices.com/authentication/login_with_xbox")) {
            throw new MicrosoftAuth.AuthException("Minecraft refused this Azure app (403). New app IDs need Mojang's approval.");
        } else {
            return parse((String) httpResponse.body());
        }
    }

    private static JsonObject parse(String string) {
        try {
            return string != null && !string.isBlank()
                    ? JsonParser.parseString(string).getAsJsonObject()
                    : new JsonObject();
        } catch (Throwable throwable) {
            return new JsonObject();
        }
    }

    private static String describeMsError(JsonObject jsonObject) {
        String string =
                jsonObject.has("error") ? jsonObject.get("error").getAsString() : "unknown_error";
        if ("invalid_grant".equals(string)) {
            return "Session expired, sign in again";
        } else if (!"invalid_client".equals(string) && !"unauthorized_client".equals(string)) {
            String string1 = String.valueOf(string);
            return "Microsoft sign-in failed (" + string1 + ")";
        } else {
            return "Azure app rejected: check the Client ID and that public client flows are on";
        }
    }

    private static String describeXErr(long l) {
        if (l == 2148916233L) {
            return "This Microsoft account has no Xbox profile yet";
        }

        if (l == 2148916235L) {
            return "Xbox Live isn't available in this account's country";
        }

        if (l == 2148916236L || l == 2148916237L) {
            return "This account needs adult verification on xbox.com";
        }

        if (l == 2148916238L) {
            return "Child account: add it to a Microsoft family first";
        }

        String string = String.valueOf(l);
        return "Xbox sign-in failed (" + string + ")";
    }

    private static String friendly(Throwable throwable) {
        String string = throwable.getMessage();
        return string != null && !string.isBlank() ? string : throwable.getClass().getSimpleName();
    }

    private static Map<String, String> parseQuery(String string) {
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

    private static String enc(String string) {
        return URLEncoder.encode(string, StandardCharsets.UTF_8);
    }

    private static String randomUrlSafe(int i) {
        byte[] b = new byte[i];
        RNG.nextBytes(b);
        return base64Url(b);
    }

    private static String base64Url(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String page(boolean bl) {
        String string = bl ? "Signed in" : "Sign-in cancelled";
        String string1 = bl ? "You can close this tab and return to Minecraft." : "Head back to Minecraft and try again.";
        String string3 = String.valueOf(string1);
        String string2 = String.valueOf(string);
        return "<!doctype html><html><head><meta charset=utf-8><title>Clarity</title><style>html,body{height:100%;margin:0;background:#000;color:#fff;font:15px/1.5 -apple-system,Segoe UI,Inter,sans-serif}body{display:flex;align-items:center;justify-content:center}.c{text-align:center}.d{width:10px;height:10px;border-radius:50%;background:#fff;margin:0 auto 22px;box-shadow:0 0 18px 4px rgba(255,255,255,.55)}h1{font-weight:600;font-size:22px;margin:0 0 6px}p{margin:0;color:rgba(255,255,255,.5)}</style></head><body><div class=c><div class=d></div><h1>" + string2 + "</h1><p>" + string3 + "</p></div></body></html>";
    }

    public static final class AuthException extends Exception {
        public AuthException(String string) {
            super(string);
        }
    }
}
