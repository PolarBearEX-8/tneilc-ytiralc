package dev.clarity.friends.online;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.HttpClient.Version;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import dev.clarity.Clarity;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.script.ScriptCloud;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class PresenceClient {
    public static final String DEFAULT_URL = "wss://62-83-164-36.sslip.io/presence";
    public static final int PROTOCOL = 1;
    private static final Gson GSON = new Gson();
    private static volatile PresenceClient.State state = PresenceClient.State.DISABLED;
    private static volatile String lastError = "";
    private static volatile int userCount = -1;
    private static volatile String myUuid;
    private static volatile String myName;
    private static volatile boolean cracked = false;
    private static volatile PresenceClient.License license;
    private static final Map<String, PresenceClient.Presence> presence = new ConcurrentHashMap<>();
    private static final Map<String, PresenceClient.Request> incoming = new ConcurrentHashMap<>();
    private static final Map<String, Long> outgoing = new ConcurrentHashMap<>();
    private static volatile WebSocket socket;
    private static volatile int generation = 0;
    private static volatile String connectedUrl;
    private static volatile long nextAttemptAt = 0L;
    private static volatile int failures = 0;
    private static volatile boolean dirtyStatus = true;
    private static volatile boolean dirtyFriends = true;
    private static volatile String lastServerSent = null;
    private static volatile String lastStatusSent = null;
    private static volatile long lastPing = 0L;
    private static volatile String phase = "";
    private static volatile long attemptStartedAt = 0L;
    private static volatile String lastLogged = "";
    private static final long ATTEMPT_TIMEOUT_MS = 25000L;
    private static final long MOJANG_TIMEOUT_MS = 12000L;
    private static final ExecutorService IO =
            Executors.newSingleThreadExecutor(
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-presence");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static final ExecutorService AUTH =
            Executors.newCachedThreadPool(
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-presence-auth");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static volatile HttpClient http;
    private static boolean initialised = false;
    private static final Set<String> features = ConcurrentHashMap.newKeySet();
    private static final Set<String> quietRequests = ConcurrentHashMap.newKeySet();
    private static Set<String> knownFriendKeys = null;

    private PresenceClient() {}

    public static PresenceClient.State state() {
        return state;
    }

    public static String lastError() {
        return lastError;
    }

    public static int userCount() {
        return state == PresenceClient.State.CONNECTED ? userCount : -1;
    }

    public static PresenceClient.Presence presenceOf(Friend friend) {
        return friend != null && friend.hasUuid() && confirmed(friend)
                ? (PresenceClient.Presence) presence.get(friend.uuid())
                : null;
    }

    public static boolean onlineOnClarity(Friend friend) {
        PresenceClient.Presence presencex = presenceOf(friend);
        return presencex != null && presencex.online();
    }

    public static String avatarFor(Friend friend) {
        if (friend != null && friend.hasUuid()) {
            PresenceClient.Presence presencex =
                    (PresenceClient.Presence) presence.get(friend.uuid());
            return presencex != null && presencex.avatar() != null ? presencex.avatar() : "";
        } else {
            return "";
        }
    }

    public static List<PresenceClient.Request> incomingRequests() {
        ArrayList<PresenceClient.Request> arrayList = new ArrayList<>(incoming.values());
        arrayList.sort(Comparator.comparingLong(PresenceClient.Request::at));
        return arrayList;
    }

    public static Set<String> outgoingRequests() {
        return new TreeSet<>(outgoing.keySet());
    }

    public static boolean serverHas(String string) {
        return state == PresenceClient.State.CONNECTED && features.contains(string);
    }

    public static PresenceClient.License license() {
        return license;
    }

    public static String myUuid() {
        return myUuid;
    }

    public static String myName() {
        return myName;
    }

    public static void sendRaw(JsonObject jsonObject) {
        if (state == PresenceClient.State.CONNECTED) {
            send(jsonObject);
        }
    }

    public static String statusLine() {
        if (!FriendManager.bool("Online Features")) {
            return "Online features are off";
        }

        return switch (state) {
            case DISABLED -> wanted() ? "Starting…" : "Online features are off";
            case CONNECTING -> {
                String string15;
                if (phase.isEmpty()) {
                    string15 = "Connecting";
                } else {
                    char c = Character.toUpperCase(phase.charAt(0));
                    String string2 = String.valueOf(phase.substring(1));
                    String string1 = String.valueOf(c);
                    string15 = string1 + string2;
                }

                String string16;
                if (failures > 0 && !lastError.isEmpty()) {
                    String string3 = String.valueOf(lastError);
                    string16 = " (last try: " + string3 + ")";
                } else {
                    string16 = "";
                }

                String string5 = String.valueOf(string16);
                String string4 = String.valueOf(string15);
                yield string4 + "…" + string5;
            }
            case CONNECTED -> {
                int i = userCount;

                String string =
                        switch (FriendManager.str("Status")) {
                            case "Appear Offline" ->
                                    "you appear offline";
                            case "Invisible" ->
                                    "you are invisible";
                            default -> {
                                String string9 =
                                        String.valueOf(
                                                FriendManager.str("Status")
                                                        .toLowerCase(Locale.ROOT));
                                yield "you are " + string9;
                            }
                        };
                String string14;
                if (i >= 0 && FriendManager.bool("Show User Count")) {
                    String string10 = String.valueOf(String.format(Locale.ROOT, "%,d using Clarity now", i));
                    string14 = string10 + " · ";
                } else {
                    string14 = "";
                }

                String string13 = string14;
                String string12 = String.valueOf(string);
                String string11 = String.valueOf(string13);
                yield "Connected · " + string11 + string12;
            }
            case RETRYING -> {
                long l = Math.max(0L, (nextAttemptAt - System.currentTimeMillis() + 999L) / 1000L);
                String string17 = lastError.isEmpty() ? "can't reach the presence server" : lastError;
                String string18;
                if (l > 0L) {
                    String string6 = String.valueOf(l);
                    string18 = " · retrying in " + string6 + "s";
                } else {
                    string18 = " · retrying";
                }

                String string8 = String.valueOf(string18);
                String string7 = String.valueOf(string17);
                yield "Not connected: " + string7 + string8;
            }
        };
    }

    public static String sendRequest(String string) {
        return sendRequest(string, null, false);
    }

    public static String sendRequest(String string, String string1, boolean bl) {
        if (string == null || !FriendManager.validName(string)) {
            return "That isn't a valid Minecraft name";
        }

        if (state != PresenceClient.State.CONNECTED) {
            return "Not connected to the presence server";
        }

        if (string.equalsIgnoreCase(myName)) {
            return "That's you";
        }

        outgoing.put(string.trim(), System.currentTimeMillis());
        if (bl) {
            quietRequests.add(string.trim().toLowerCase(Locale.ROOT));
        }

        JsonObject jsonObject = msg("request");
        jsonObject.addProperty("to", string.trim());
        if (string1 != null && !string1.isEmpty() && serverHas("request_uuid")) {
            jsonObject.addProperty("uuid", string1);
        }

        send(jsonObject);
        return null;
    }

    public static boolean confirmed(Friend friend) {
        return friend != null
                && friend.hasUuid()
                && confirmedSet().contains(friend.uuid().toLowerCase(Locale.ROOT));
    }

    private static Set<String> confirmedSet() {
        HashSet<String> hashSet = new HashSet<>();

        for (String string : FriendManager.str("Confirmed Friends").split(",")) {
            if (!string.isBlank()) {
                hashSet.add(string.trim().toLowerCase(Locale.ROOT));
            }
        }

        return hashSet;
    }

    static void confirm(String string) {
        if (string != null && !string.isEmpty()) {
            Set<String> set = confirmedSet();
            if (set.add(string.toLowerCase(Locale.ROOT))) {
                LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

                for (Friend friend : FriendManager.all()) {
                    if (friend.hasUuid() && set.contains(friend.uuid().toLowerCase(Locale.ROOT))) {
                        linkedHashSet.add(friend.uuid().toLowerCase(Locale.ROOT));
                    }
                }

                linkedHashSet.add(string.toLowerCase(Locale.ROOT));
                FriendManager.setSetting("Confirmed Friends", String.join(",", linkedHashSet));
            }
        }
    }

    private static void autoRequestNewFriends() {
        HashSet<String> hashSet = new HashSet<>();

        for (Friend friend : FriendManager.all()) {
            hashSet.add(friend.key());
        }

        if (knownFriendKeys == null) {
            knownFriendKeys = hashSet;
        } else {
            int i = 0;

            for (Friend friend1 : FriendManager.all()) {
                if (!knownFriendKeys.contains(friend1.key())
                        && !confirmed(friend1)
                        && i < 5
                        && !friend1.name().isEmpty()
                        && !friend1.name().equalsIgnoreCase(myName)) {
                    sendRequest(friend1.name(), friend1.hasUuid() ? friend1.uuid() : null, true);
                    i++;
                }
            }

            knownFriendKeys = hashSet;
        }
    }

    public static void cancelRequest(String string) {
        if (outgoing.remove(string) != null) {
            JsonObject jsonObject = msg("cancel");
            jsonObject.addProperty("to", string);
            send(jsonObject);
        }
    }

    public static void respond(PresenceClient.Request request, boolean bl) {
        if (request != null && incoming.remove(request.uuid()) != null) {
            JsonObject jsonObject = msg("respond");
            jsonObject.addProperty("from", request.uuid());
            jsonObject.addProperty("accept", bl);
            send(jsonObject);
            if (bl) {
                FriendManager.add(request.uuid(), request.name());
                confirm(request.uuid());
                Friends.alert(request.name(), "is now your friend", true, UiSounds.Sound.ACCEPTED);
            }
        }
    }

    public static synchronized void init() {
        if (!initialised) {
            initialised = true;
            FriendManager.addListener(() -> dirtyFriends = true);
            FriendManager.addSettingListener(
                    () -> {
                        dirtyStatus = true;
                        String string = url();
                        if (socket != null
                                && connectedUrl != null
                                && !connectedUrl.equals(string)) {
                            disconnect("server changed");
                        }

                        if (!wanted()) {
                            disconnect("turned off");
                        }
                    });
        }
    }

    public static void shutdown() {
        disconnect("shutting down");
        IO.shutdown();
        AUTH.shutdownNow();
    }

    private static boolean wanted() {
        return FriendManager.enabled() && FriendManager.bool("Online Features");
    }

    private static String url() {
        String string = FriendManager.str("Presence Server").trim();
        if (string.contains("169-128-191-166") || string.contains("169.128.191.166")) {
            string = "";
        }

        return string.isEmpty() ? "wss://62-83-164-36.sslip.io/presence" : string;
    }

    public static void clientTick(Minecraft minecraft) {
        if (!wanted()) {
            if (socket != null) {
                disconnect("turned off");
            }

            state = PresenceClient.State.DISABLED;
        } else if (minecraft.getUser() != null) {
            long l = System.currentTimeMillis();
            if (socket == null && state != PresenceClient.State.CONNECTING && l >= nextAttemptAt) {
                connect(minecraft);
            }

            if (state == PresenceClient.State.CONNECTING
                    && attemptStartedAt > 0L
                    && l - attemptStartedAt > 25000L) {
                String string2 = String.valueOf(phase.isEmpty() ? "connecting" : phase);
                fail("timed out while " + string2);
            } else if (state == PresenceClient.State.CONNECTED) {
                ConfigSync.tick();
                String string = currentServer(minecraft);
                String string1 = FriendManager.str("Status");
                if (dirtyStatus
                        || !Objects.equals(string, lastServerSent)
                        || !Objects.equals(string1, lastStatusSent)) {
                    dirtyStatus = false;
                    lastServerSent = string;
                    lastStatusSent = string1;
                    send(statusMessage(string));
                }

                if (dirtyFriends) {
                    dirtyFriends = false;
                    send(friendsMessage());
                    autoRequestNewFriends();
                }

                if (l - lastPing > 25000L) {
                    lastPing = l;
                    send(msg("ping"));
                }
            }
        }
    }

    private static void connect(Minecraft minecraft) {
        String string = url();

        URI uRI;
        try {
            uRI = URI.create(string);
            if (!"ws".equals(uRI.getScheme()) && !"wss".equals(uRI.getScheme())) {
                throw new IllegalArgumentException("use ws:// or wss://");
            }
        } catch (Exception exception) {
            String string2 = String.valueOf(exception.getMessage());
            fail("bad address: " + string2);
            return;
        }

        myName = MojangAuth.profileName(minecraft);
        cracked = MojangAuth.isOffline(minecraft) || MojangAuth.profileId(minecraft) == null;
        myUuid = cracked ? MojangAuth.offlineUuid(myName) : MojangAuth.profileId(minecraft);
        String string1 = System.getProperty("clarity.username");
        if (string1 != null && !string1.isEmpty()) {
            myName = string1;
            String string3 = String.valueOf(string1.toLowerCase());
            myUuid =
                    UUID.nameUUIDFromBytes(("clarity:" + string3).getBytes(StandardCharsets.UTF_8))
                            .toString();
        }

        if (myUuid != null && myName != null) {
            state = PresenceClient.State.CONNECTING;
            String string4 = String.valueOf(uRI.getHost());
            phase = "connecting to " + string4;
            attemptStartedAt = System.currentTimeMillis();
            connectedUrl = string;
            int i = ++generation;

            try {
                if (http == null) {
                    http =
                            HttpClient.newBuilder()
                                    .version(Version.HTTP_1_1)
                                    .connectTimeout(Duration.ofSeconds(10L))
                                    .build();
                }

                http.newWebSocketBuilder()
                        .connectTimeout(Duration.ofSeconds(10L))
                        .header("User-Agent", "Clarity-Presence/1")
                        .buildAsync(uRI, new PresenceClient.Listener(i))
                        .whenComplete(
                                (webSocket, throwable1) -> {
                                    if (i != generation) {
                                        if (webSocket != null) {
                                            webSocket.abort();
                                        }
                                    } else {
                                        if (throwable1 != null) {
                                            fail(rootMessage(throwable1));
                                        }
                                    }
                                });
            } catch (Throwable throwable) {
                fail(rootMessage(throwable));
            }
        } else {
            fail("no account");
        }
    }

    private static void disconnect(String string) {
        generation++;
        WebSocket webSocket = socket;
        socket = null;
        connectedUrl = null;
        presence.clear();
        incoming.clear();
        outgoing.clear();
        userCount = -1;
        phase = "";
        attemptStartedAt = 0L;

        try {
            CloudConfigs.onDisconnect();
            ScriptCloud.onDisconnect();
        } catch (Throwable throwable) {
        }

        state = wanted() ? PresenceClient.State.RETRYING : PresenceClient.State.DISABLED;
        if (webSocket != null) {
            IO.execute(
                    () -> {
                        try {
                            webSocket.sendClose(1000, string).get(3L, TimeUnit.SECONDS);
                        } catch (Exception exception) {
                        }

                        webSocket.abort();
                    });
        }
    }

    private static void fail(String string) {
        generation++;
        WebSocket webSocket = socket;
        socket = null;
        if (webSocket != null) {
            try {
                webSocket.abort();
            } catch (Throwable throwable2) {
            }
        }

        presence.clear();
        userCount = -1;
        lastError = string == null ? "" : string;

        try {
            CloudConfigs.onDisconnect();
            ScriptCloud.onDisconnect();
        } catch (Throwable throwable1) {
        }

        phase = "";
        attemptStartedAt = 0L;
        failures = Math.min(failures + 1, 8);
        if (!lastError.equals(lastLogged)) {
            lastLogged = lastError;

            try {
                Clarity.LOGGER.warn("[Clarity presence] not connected: {}", lastError);
            } catch (Throwable throwable) {
            }
        }

        long l = Math.min(120000L, 2000L * (1L << failures - 1));
        l += ThreadLocalRandom.current().nextLong(1000L);
        nextAttemptAt = System.currentTimeMillis() + l;
        state = wanted() ? PresenceClient.State.RETRYING : PresenceClient.State.DISABLED;
    }

    private static JsonObject msg(String string) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("t", string);
        return jsonObject;
    }

    private static String statusCode() {
        return switch (FriendManager.str("Status")) {
            case "Away" ->
                    "away";
            case "Busy" ->
                    "busy";
            case "Appear Offline" ->
                    "offline";
            case "Invisible" ->
                    "invisible";
            default -> "online";
        };
    }

    private static JsonObject statusMessage(String string) {
        JsonObject jsonObject = msg("status");
        jsonObject.addProperty("status", statusCode());
        if (string != null && FriendManager.bool("Show Server")) {
            jsonObject.addProperty("server", string);
        }

        jsonObject.addProperty(
                "share", "Anyone On My List".equals(FriendManager.str("Share With")) ? "list" : "mutual");
        jsonObject.addProperty(
                "requests",
                "Nobody".equals(FriendManager.str("Friend Requests")) ? "nobody" : "anyone");
        jsonObject.addProperty("chat", FriendManager.bool("Global Chat"));
        return jsonObject;
    }

    private static JsonObject friendsMessage() {
        JsonObject jsonObject = msg("friends");
        JsonArray jsonArray = new JsonArray();

        for (Friend friend : FriendManager.all()) {
            if (friend.hasUuid()) {
                jsonArray.add(friend.uuid());
            }
        }

        jsonObject.add("friends", jsonArray);
        JsonArray jsonArray1 = new JsonArray();

        for (Friend friend1 : FriendManager.all()) {
            if (!friend1.hasUuid()) {
                jsonArray1.add(friend1.name());
            }
        }

        jsonObject.add("names", jsonArray1);
        return jsonObject;
    }

    private static void send(JsonObject jsonObject) {
        WebSocket webSocket = socket;
        if (webSocket != null) {
            String string = GSON.toJson(jsonObject);
            IO.execute(
                    () -> {
                        try {
                            webSocket.sendText(string, true).get(10L, TimeUnit.SECONDS);
                        } catch (Exception exception) {
                            fail("send failed");
                        }
                    });
        }
    }

    private static String currentServer(Minecraft minecraft) {
        try {
            if (minecraft.player == null) {
                return null;
            }

            if (!minecraft.isMultiplayerServer()) {
                return "Singleplayer";
            }

            ServerData serverData = minecraft.getCurrentServer();
            if (serverData != null && serverData.ip != null && !serverData.ip.isEmpty()) {
                return serverData.ip.toLowerCase(Locale.ROOT);
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static void handle(String string) {
        JsonObject jsonObject;
        try {
            jsonObject = JsonParser.parseString(string).getAsJsonObject();
        } catch (Exception exception1) {
            return;
        }

        String string1 = s(jsonObject, "t");
        switch (string1) {
            case "challenge":
                String string9 = s(jsonObject, "serverId");
                String string13 = System.getProperty("clarity.presence.token", "");
                if (string13.isEmpty()) {
                    fail("No Clarity licence session (inject through the loader first)");
                    return;
                }

                if (myUuid == null) {
                    String string4 = String.valueOf(myName.toLowerCase());
                    myUuid =
                            UUID.nameUUIDFromBytes(
                                            ("clarity:" + string4).getBytes(StandardCharsets.UTF_8))
                                    .toString();
                }

                phase = "joining";
                JsonObject jsonObject6 = msg("hello");
                jsonObject6.addProperty("v", 1);
                jsonObject6.addProperty("uuid", myUuid);
                jsonObject6.addProperty("name", myName);
                jsonObject6.addProperty("serverId", string9);
                jsonObject6.addProperty("client", "clarity");
                jsonObject6.addProperty("token", string13);
                JsonObject jsonObject2 = statusMessage(currentServer(Minecraft.getInstance()));

                for (var entry : jsonObject2.entrySet()) {
                    if (!"t".equals(entry.getKey())) {
                        jsonObject6.add((String) entry.getKey(), (JsonElement) entry.getValue());
                    }
                }

                JsonObject jsonObject7 = friendsMessage();
                jsonObject6.add("friends", jsonObject7.get("friends"));
                jsonObject6.add("names", jsonObject7.get("names"));
                send(jsonObject6);
                break;
            case "welcome":
                state = PresenceClient.State.CONNECTED;
                phase = "";
                attemptStartedAt = 0L;
                if (!lastLogged.isEmpty()) {
                    lastLogged = "";

                    try {
                        Clarity.LOGGER.info("[Clarity presence] connected");
                    } catch (Throwable throwable) {
                    }
                }

                failures = 0;
                lastError = "";
                if (jsonObject.has("count")) {
                    userCount = jsonObject.get("count").getAsInt();
                }

                if (jsonObject.has("you") && jsonObject.get("you").isJsonObject()) {
                    String string8 = s(jsonObject.getAsJsonObject("you"), "uuid");
                    if (!string8.isEmpty()) {
                        myUuid = string8;
                    }
                }

                if (jsonObject.has("license") && jsonObject.get("license").isJsonObject()) {
                    JsonObject jsonObject5 = jsonObject.getAsJsonObject("license");

                    try {
                        license =
                                new PresenceClient.License(
                                        jsonObject5.get("uid").getAsInt(),
                                        jsonObject5.get("created").getAsLong(),
                                        jsonObject5.has("expires")
                                                        && !jsonObject5.get("expires").isJsonNull()
                                                ? jsonObject5.get("expires").getAsLong()
                                                : 0L,
                                        s(jsonObject5, "avatar"));
                    } catch (Exception exception2) {
                    }
                }

                GlobalChat.onWelcome(jsonObject);
                features.clear();
                if (jsonObject.has("features") && jsonObject.get("features").isJsonArray()) {
                    for (JsonElement jsonElement1 : jsonObject.getAsJsonArray("features")) {
                        try {
                            features.add(jsonElement1.getAsString());
                        } catch (Exception exception) {
                        }
                    }
                }

                dirtyStatus = false;
                dirtyFriends = false;
                HashSet<String> hashSet = new HashSet<>();

                for (Friend friend : FriendManager.all()) {
                    hashSet.add(friend.key());
                }

                knownFriendKeys = hashSet;
                lastServerSent = currentServer(Minecraft.getInstance());
                lastStatusSent = FriendManager.str("Status");
                ConfigSync.onWelcome();
                break;
            case "count":
                userCount = jsonObject.get("count").getAsInt();
                break;
            case "chat":
                GlobalChat.onMessage(jsonObject);
                break;
            case "chat_history":
                GlobalChat.onHistory(jsonObject);
                break;
            case "chat_delete":
                GlobalChat.onDelete(jsonObject);
                break;
            case "chat_error":
                GlobalChat.onError(s(jsonObject, "reason"));
                break;
            case "cfg_result":
                CloudConfigs.onResult(jsonObject);
                break;
            case "scr_result":
                ScriptCloud.onResult(jsonObject);
                break;
            case "scr_blocked":
                ScriptCloud.onBlocked(jsonObject);
                break;
            case "sync_result":
                ConfigSync.onResult(jsonObject);
                break;
            case "dm":
                DirectMessages.onDm(jsonObject);
                break;
            case "dm_sent":
                DirectMessages.onSent(jsonObject);
                break;
            case "presence":
                applyPresence(jsonObject, true);
                break;
            case "presence_bulk":
                if (jsonObject.has("list")) {
                    for (JsonElement jsonElement : jsonObject.getAsJsonArray("list")) {
                        if (jsonElement.isJsonObject()) {
                            applyPresence(jsonElement.getAsJsonObject(), false);
                        }
                    }
                }
                break;
            case "resolved":
                String string7 = s(jsonObject, "uuid");
                String string12 = s(jsonObject, "name");
                if (!string7.isEmpty() && !string12.isEmpty()) {
                    FriendManager.observe(string7, string12);
                }
                break;
            case "request":
                JsonObject jsonObject4 = jsonObject.getAsJsonObject("from");
                String string11 = s(jsonObject4, "uuid");
                String string14 = s(jsonObject4, "name");
                if (string11.isEmpty()) {
                    return;
                }

                if (FriendManager.get(string11, string14) != null) {
                    respondRaw(string11, true);
                    FriendManager.observe(string11, string14);
                    confirm(string11);
                    return;
                }

                incoming.put(
                        string11,
                        new PresenceClient.Request(string11, string14, System.currentTimeMillis()));
                Friends.alert(string14, "sent you a friend request", true, UiSounds.Sound.REQUEST);
                break;
            case "request_cancelled":
                incoming.remove(s(jsonObject, "from"));
                break;
            case "request_result":
                String string6 = s(jsonObject, "to");
                boolean bl =
                        jsonObject.has("ok") && jsonObject.get("ok").getAsBoolean();
                boolean bl1 = quietRequests.remove(string6.toLowerCase(Locale.ROOT));
                if (!bl) {
                    outgoing.remove(string6);
                    if (!bl1) {
                        String string5 = String.valueOf(s(jsonObject, "reason"));
                        Friends.alert(
                                string6,
                                "couldn't get your request (" + string5 + ")",
                                false,
                                UiSounds.Sound.ERROR);
                    }
                }
                break;
            case "accepted":
                JsonObject jsonObject3 = jsonObject.getAsJsonObject("by");
                String string10 = s(jsonObject3, "uuid");
                String string3 = s(jsonObject3, "name");
                outgoing.keySet().removeIf(string16 -> string16.equalsIgnoreCase(string3));
                FriendManager.add(string10, string3);
                confirm(string10);
                Friends.alert(string3, "accepted your friend request", true, UiSounds.Sound.ACCEPTED);
                break;
            case "declined":
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("by");
                String string2 = s(jsonObject1, "name");
                outgoing.keySet().removeIf(string16 -> string16.equalsIgnoreCase(string2));
                break;
            case "error":
                lastError = s(jsonObject, "msg");

            default:
                break;
        }
    }

    private static void respondRaw(String string, boolean bl) {
        JsonObject jsonObject = msg("respond");
        jsonObject.addProperty("from", string);
        jsonObject.addProperty("accept", bl);
        send(jsonObject);
    }

    private static void applyPresence(JsonObject jsonObject, boolean bl) {
        String string = s(jsonObject, "uuid");
        if (!string.isEmpty()) {
            boolean bl1 = jsonObject.has("online") && jsonObject.get("online").getAsBoolean();
            String string1 = s(jsonObject, "name");
            PresenceClient.Presence presencex = (PresenceClient.Presence) presence.get(string);
            PresenceClient.Presence presence1 =
                    new PresenceClient.Presence(
                            string,
                            string1,
                            bl1,
                            s(jsonObject, "status"),
                            jsonObject.has("server") && !jsonObject.get("server").isJsonNull()
                                    ? s(jsonObject, "server")
                                    : null,
                            System.currentTimeMillis(),
                            s(jsonObject, "avatar"));
            presence.put(string, presence1);
            if (!string1.isEmpty()) {
                FriendManager.observe(string, string1);
            }

            if (bl1) {
                confirm(string);
            }

            if (bl
                    && bl1
                    && (presencex == null || !presencex.online())
                    && FriendManager.bool("Online Alerts")) {
                Friend friend = FriendManager.get(string, string1);
                if (friend != null) {
                    String string4 = friend.displayName();
                    String string5;
                    if (presence1.server() != null) {
                        String string2 = String.valueOf(presence1.server());
                        string5 = " on " + string2;
                    } else {
                        string5 = "";
                    }

                    String string3 = String.valueOf(string5);
                    Friends.alert(string4, "is online" + string3, true, UiSounds.Sound.ONLINE);
                }
            }
        }
    }

    private static String s(JsonObject jsonObject, String string) {
        if (jsonObject != null && jsonObject.has(string) && !jsonObject.get(string).isJsonNull()) {
            try {
                return jsonObject.get(string).getAsString();
            } catch (Exception exception) {
                return "";
            }
        } else {
            return "";
        }
    }

    static String closeReason(int i, String string) {
        return switch (i) {
            case 4000 -> "this Clarity version is too old for the server";
            case 4001 -> {
                String string1 = String.valueOf(string == null ? "bad identity" : string);
                yield "the server rejected the sign-in (" + string1 + ")";
            }
            case 4002 -> "the server got no sign-in in time";
            case 4003 -> "your Clarity licence isn't active, or your username was reset. Inject again through the loader";
            default -> {
                if (string != null && !string.isBlank()) {
                    yield string;
                } else {
                    String string2 = String.valueOf(i);
                    yield "connection closed (" + string2 + ")";
                }
            }
            case 4005 -> "you signed in somewhere else";
            case 4006 -> "the presence server can't reach Mojang right now";
            case 4008 -> "rate limited";
            case 4009 -> "too many connections from your network";
        };
    }

    private static String rootMessage(Throwable throwable) {
        while (throwable.getCause() != null) {
            throwable = throwable.getCause();
        }

        String string = throwable.getMessage();
        return string != null && !string.isBlank() ? string : throwable.getClass().getSimpleName();
    }

    public record License(int uid, long created, long expires, String avatar) {
        public String summary() {
            DateTimeFormatter dateTimeFormatter =
                    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                            .withZone(ZoneId.systemDefault());
            int i = this.uid;
            String string4 = dateTimeFormatter.format(Instant.ofEpochMilli(this.created));
            String string5;
            if (this.expires <= 0L) {
                string5 = "Lifetime.";
            } else {
                String string =
                        String.valueOf(
                                dateTimeFormatter.format(Instant.ofEpochMilli(this.expires)));
                string5 = "Expires " + string + ".";
            }

            String string3 = String.valueOf(string5);
            String string2 = String.valueOf(string4);
            String string1 = String.valueOf(i);
            return "License number " + string1 + ". Created " + string2 + ". " + string3;
        }

    }

    private static final class Listener implements WebSocket.Listener {
        private final StringBuilder buf = new StringBuilder();
        private final int gen;

        Listener(int i) {
            this.gen = i;
        }

        private boolean stale() {
            return this.gen != PresenceClient.generation;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            try {
                if (this.stale()) {
                    webSocket.abort();
                    return;
                }

                PresenceClient.socket = webSocket;
                PresenceClient.phase = "waiting for the server";
                webSocket.request(1L);
            } catch (Throwable throwable) {
                if (!this.stale()) {
                    String string = String.valueOf(PresenceClient.rootMessage(throwable));
                    PresenceClient.fail("client error: " + string);
                }
            }
        }

        @Override
        public CompletionStage onText(WebSocket webSocket, CharSequence charSequence, boolean bl) {
            if (this.stale()) {
                webSocket.abort();
                return null;
            }

            this.buf.append(charSequence);
            if (this.buf.length() > 1000000) {
                this.buf.setLength(0);
                PresenceClient.fail("message too large");
                return null;
            }

            if (bl) {
                String string = this.buf.toString();
                this.buf.setLength(0);
                PresenceClient.IO.execute(
                        () -> {
                            try {
                                PresenceClient.handle(string);
                            } catch (Throwable throwable) {
                                if (!this.stale()) {
                                    String string3 =
                                            String.valueOf(PresenceClient.rootMessage(throwable));
                                    String string2 =
                                            String.valueOf(throwable.getClass().getSimpleName());
                                    PresenceClient.fail("client error: " + string2 + ": " + string3);
                                }
                            }
                        });
            }

            webSocket.request(1L);
            return null;
        }

        @Override
        public CompletionStage onClose(WebSocket webSocket, int i, String string) {
            if (!this.stale()) {
                PresenceClient.fail(PresenceClient.closeReason(i, string));
            }

            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable throwable) {
            if (!this.stale()) {
                PresenceClient.fail(PresenceClient.rootMessage(throwable));
            }
        }

    }

    public record Presence(
            String uuid,
            String name,
            boolean online,
            String status,
            String server,
            long since,
            String avatar) {}

    public record Request(String uuid, String name, long at) {}

    public enum State {
        DISABLED,
        CONNECTING,
        CONNECTED,
        RETRYING;

        private static PresenceClient.State[] $values() {
            return new PresenceClient.State[] {DISABLED, CONNECTING, CONNECTED, RETRYING};
        }

    }
}
