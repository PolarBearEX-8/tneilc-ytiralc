package dev.clarity.friends;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import dev.clarity.Unload;
import dev.clarity.util.ThemeColors;
import net.fabricmc.loader.api.FabricLoader;

public final class FriendManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Object LOCK = new Object();
    private static final List<Friend> friends = new ArrayList<>();
    private static final Map<String, Object> settings = new ConcurrentHashMap<>();
    private static volatile Map<Object, Friend> index = Map.of();
    private static volatile List<Friend> snapshot = List.of();
    private static final AtomicLong revision = new AtomicLong();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final ScheduledExecutorService WRITER =
            Executors.newSingleThreadScheduledExecutor(
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-friends-writer");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static volatile ScheduledFuture pendingWrite;
    private static volatile boolean loaded = false;
    private static final List<Runnable> settingListeners = new CopyOnWriteArrayList<>();

    private FriendManager() {}

    public static Path file() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path.resolve("friends.json");
    }

    public static void load() {
        synchronized (LOCK) {
            friends.clear();
            settings.clear();
            Path path = file();
            if (Files.exists(path)) {
                try (BufferedReader bufferedReader =
                        Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    JsonElement jsonElement = JsonParser.parseReader(bufferedReader);
                    if (jsonElement.isJsonObject()) {
                        readJson(jsonElement.getAsJsonObject());
                    }
                } catch (Exception exception1) {
                    try {
                        Files.copy(
                                path,
                                path.resolveSibling("friends.broken.json"),
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (Exception exception) {
                    }
                }
            }

            loaded = true;
            rebuild();
        }
    }

    private static void readJson(JsonObject jsonObject) {
        if (jsonObject.has("settings") && jsonObject.get("settings").isJsonObject()) {
            for (var entry : jsonObject.getAsJsonObject("settings").entrySet()) {
                if (((JsonElement) entry.getValue()).isJsonPrimitive()) {
                    JsonPrimitive jsonPrimitive =
                            ((JsonElement) entry.getValue()).getAsJsonPrimitive();
                    settings.put(
                            (String) entry.getKey(),
                            jsonPrimitive.isBoolean()
                                    ? jsonPrimitive.getAsBoolean()
                                    : (jsonPrimitive.isNumber()
                                            ? jsonPrimitive.getAsDouble()
                                            : jsonPrimitive.getAsString()));
                }
            }
        }

        if (jsonObject.has("friends") && jsonObject.get("friends").isJsonArray()) {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray("friends")) {
                if (jsonElement.isJsonObject()) {
                    Friend friend = Friend.fromJson(jsonElement.getAsJsonObject());
                    if (friend != null && findLocked(friend.uuid(), friend.name()) == null) {
                        friends.add(friend);
                    }
                }
            }
        }
    }

    public static JsonObject toJson() {
        synchronized (LOCK) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("version", 1);
            JsonObject jsonObject1 = new JsonObject();

            for (var entry : settings.entrySet()) {
                Object object = entry.getValue();
                if (object instanceof Boolean boolean_) {
                    jsonObject1.addProperty((String) entry.getKey(), boolean_);
                } else if (object instanceof Number number) {
                    jsonObject1.addProperty((String) entry.getKey(), number);
                } else {
                    jsonObject1.addProperty((String) entry.getKey(), String.valueOf(object));
                }
            }

            jsonObject.add("settings", jsonObject1);
            JsonArray jsonArray = new JsonArray();

            for (Friend friend : (Iterable<Friend>) friends) {
                jsonArray.add(friend.toJson());
            }

            jsonObject.add("friends", jsonArray);
            return jsonObject;
        }
    }

    private static void scheduleWrite() {
        ScheduledFuture scheduledFuture = pendingWrite;
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
        }

        pendingWrite = WRITER.schedule(FriendManager::writeNow, 300L, TimeUnit.MILLISECONDS);
    }

    public static void shutdownWriter() {
        try {
            WRITER.shutdown();
        } catch (Throwable throwable) {
        }
    }

    public static void flushSync() {
        ScheduledFuture scheduledFuture = pendingWrite;
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
        }

        if (loaded) {
            writeNow();
        }
    }

    private static void writeNow() {
        try {
            Path path = file();
            Path path1 = path.resolveSibling("friends.json.tmp");
            Files.writeString(path1, GSON.toJson(toJson()), StandardCharsets.UTF_8);

            try {
                Files.move(
                        path1,
                        path,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
                Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception exception) {
        }
    }

    private static void rebuild() {
        HashMap<String, Friend> hashMap = new HashMap<>();

        for (Friend friend : (Iterable<Friend>) friends) {
            if (friend.hasUuid()) {
                String string = String.valueOf(friend.uuid());
                hashMap.put("u:" + string, friend);
            }

            if (!friend.name().isEmpty()) {
                String string1 = String.valueOf(friend.name().toLowerCase(Locale.ROOT));
                hashMap.putIfAbsent("n:" + string1, friend);
            }
        }

        index = Map.copyOf(hashMap);
        snapshot = List.copyOf(friends);
        revision.incrementAndGet();
    }

    private static void changed(boolean bl) {
        rebuild();
        scheduleWrite();
        if (bl) {
            for (Runnable runnable : (Iterable<Runnable>) listeners) {
                try {
                    runnable.run();
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static void addListener(Runnable runnable) {
        listeners.add(runnable);
    }

    public static long revision() {
        return revision.get();
    }

    private static Friend findLocked(String string, String string1) {
        String string2 = Friend.normUuid(string);

        for (Friend friend : (Iterable<Friend>) friends) {
            if (string2 != null && string2.equals(friend.uuid())) {
                return friend;
            }
        }

        if (string1 != null && !string1.isBlank()) {
            for (Friend friend1 : (Iterable<Friend>) friends) {
                if (friend1.name().equalsIgnoreCase(string1.trim())
                        && (string2 == null || !friend1.hasUuid())) {
                    return friend1;
                }
            }
        }

        return null;
    }

    public static List<Friend> all() {
        return snapshot;
    }

    public static int count() {
        return snapshot.size();
    }

    public static Friend get(String string, String string1) {
        Map<Object, Friend> map = index;
        String string2 = Friend.normUuid(string);
        if (string2 != null) {
            String string3 = String.valueOf(string2);
            Friend friend = (Friend) map.get("u:" + string3);
            if (friend != null) {
                return friend;
            }
        }

        if (string1 != null && !string1.isEmpty()) {
            String string4 = String.valueOf(string1.toLowerCase(Locale.ROOT));
            Friend friend1 = (Friend) map.get("n:" + string4);
            if (friend1 == null) {
                return null;
            } else {
                return string2 != null && friend1.hasUuid() && !string2.equals(friend1.uuid())
                        ? null
                        : friend1;
            }
        } else {
            return null;
        }
    }

    public static Friend byKey(String string) {
        if (string == null) {
            return null;
        } else {
            return string.startsWith("name:") ? get(null, string.substring(5)) : get(string, null);
        }
    }

    public static boolean isFriend(String string, String string1) {
        return enabled() && get(string, string1) != null;
    }

    public static FriendManager.AddResult add(String string, String string1) {
        if (string != null && !string.isBlank() || string1 != null && validName(string1)) {
            synchronized (LOCK) {
                Friend friend = findLocked(string, string1);
                if (friend != null) {
                    boolean bl = false;
                    if (!friend.hasUuid() && string != null && !string.isBlank()) {
                        friend.setUuid(string);
                        bl = true;
                    }

                    if (string1 != null && !string1.isBlank() && !friend.name().equals(string1)) {
                        friend.setName(string1);
                    }

                    if (bl) {
                        changed(true);
                    }

                    return FriendManager.AddResult.ALREADY;
                } else {
                    friends.add(new Friend(string, string1, System.currentTimeMillis()));
                    changed(true);
                    return FriendManager.AddResult.ADDED;
                }
            }
        } else {
            return FriendManager.AddResult.INVALID;
        }
    }

    public static boolean remove(String string, String string1) {
        synchronized (LOCK) {
            Friend friend = findLocked(string, string1);
            if (friend == null) {
                return false;
            }

            friends.remove(friend);
            changed(true);
            return true;
        }
    }

    public static boolean removeByKey(String string) {
        Friend friend = byKey(string);
        return friend != null && remove(friend.uuid(), friend.name());
    }

    public static boolean toggle(String string, String string1) {
        if (get(string, string1) != null) {
            remove(string, string1);
            return false;
        } else {
            return add(string, string1) != FriendManager.AddResult.INVALID;
        }
    }

    public static void clear() {
        synchronized (LOCK) {
            friends.clear();
            changed(true);
        }
    }

    public static void observe(String string, String string1) {
        if (string != null && string1 != null && !string1.isEmpty()) {
            Friend friend = get(string, string1);
            if (friend != null) {
                boolean bl = !friend.hasUuid();
                boolean bl1 = friend.hasUuid() && !friend.name().equals(string1);
                if (bl || bl1) {
                    synchronized (LOCK) {
                        if (bl) {
                            friend.setUuid(string);
                        }

                        friend.setName(string1);
                        changed(bl);
                    }
                }
            }
        }
    }

    public static void setFriendOption(String string, String string1, Object object) {
        Friend friend = byKey(string);
        if (friend != null) {
            synchronized (LOCK) {
                friend.setOption(string1, object);
                changed(false);
            }
        }
    }

    public static void resetFriend(String string) {
        Friend friend = byKey(string);
        if (friend != null) {
            synchronized (LOCK) {
                friend.resetOptions();
                changed(false);
            }
        }
    }

    public static Object setting(String string) {
        Object object = settings.get(string);
        return object != null ? object : FriendSettings.globalDefault(string);
    }

    public static boolean bool(String string) {
        if (Unload.isUnloaded()) {
            return false;
        } else {
            Object object = setting(string);
            if (object instanceof Boolean boolean_) {
                return boolean_;
            } else if (object instanceof String string1) {
                return Boolean.parseBoolean(string1);
            } else {
                return object instanceof Number number ? number.doubleValue() != 0.0 : false;
            }
        }
    }

    public static double num(String string, double d) {
        Object object = setting(string);
        if (object instanceof Number number) {
            return number.doubleValue();
        } else {
            try {
                return Double.parseDouble(String.valueOf(object));
            } catch (Exception exception) {
                return d;
            }
        }
    }

    public static String str(String string) {
        Object object = setting(string);
        return object == null ? "" : String.valueOf(object);
    }

    public static void setSetting(String string, Object object) {
        if (object == null) {
            settings.remove(string);
        } else {
            settings.put(string, object);
        }

        revision.incrementAndGet();
        scheduleWrite();

        for (Runnable runnable : (Iterable<Runnable>) settingListeners) {
            try {
                runnable.run();
            } catch (Throwable throwable) {
            }
        }
    }

    public static void addSettingListener(Runnable runnable) {
        settingListeners.add(runnable);
    }

    public static boolean enabled() {
        return bool("Friends Enabled");
    }

    public static boolean isProtected(String string, String string1) {
        if (enabled() && bool("Protect Friends")) {
            Friend friend = get(string, string1);
            return friend != null && friend.bool("Protect");
        } else {
            return false;
        }
    }

    public static boolean avoidExplosions(String string, String string1) {
        if (enabled() && bool("Protect Friends") && bool("Explosion Safety")) {
            Friend friend = get(string, string1);
            return friend != null && friend.bool("Protect") && friend.bool("Avoid Explosion Damage");
        } else {
            return false;
        }
    }

    public static boolean blockHits(String string, String string1) {
        if (!enabled()) {
            return false;
        }

        Friend friend = get(string, string1);
        return friend != null && friend.bool("Block My Hits");
    }

    public static int nameColour(Friend friend) {
        return friend != null && enabled() && bool("Recolour Names") && friend.bool("Colour Name")
                ? parseRgb(friend.str("Name Colour"), 5636095)
                : -1;
    }

    public static int espColour(String string, String string1) {
        if (enabled() && bool("ESP Colours")) {
            Friend friend = get(string, string1);
            return friend != null && friend.bool("Colour In ESP")
                    ? parseRgb(friend.str("Name Colour"), 5636095)
                    : -1;
        } else {
            return -1;
        }
    }

    public static String tag(Friend friend) {
        return friend != null && friend.bool("Show Tag") ? str("Friend Tag").trim() : "";
    }

    public static int parseRgb(String string, int i) {
        if (string == null) {
            return i;
        }

        String string1 = string.trim();
        if (!string1.equalsIgnoreCase("theme") && !string1.equalsIgnoreCase("theme2")) {
            if (string1.startsWith("#")) {
                string1 = string1.substring(1);
            }

            if (string1.length() == 8) {
                string1 = string1.substring(2);
            }

            if (string1.length() == 3) {
                char c = string1.charAt(0);
                char d = string1.charAt(0);
                char e = string1.charAt(1);
                char f = string1.charAt(1);
                String string7 = String.valueOf(string1.charAt(2));
                String string6 = String.valueOf(string1.charAt(2));
                String string5 = String.valueOf(f);
                String string4 = String.valueOf(e);
                String string3 = String.valueOf(d);
                String string2 = String.valueOf(c);
                string1 = string2 + string3 + string4 + string5 + string6 + string7;
            }

            try {
                return Integer.parseInt(string1, 16) & 16777215;
            } catch (Exception exception) {
                return i;
            }
        } else {
            try {
                return ThemeColors.resolveArgb(
                                string1, 0xFF000000 | i, string1.equalsIgnoreCase("theme2"))
                        & 16777215;
            } catch (Throwable throwable) {
                return i;
            }
        }
    }

    public static boolean validName(String string) {
        if (string == null) {
            return false;
        }

        String string1 = string.trim();
        return string1.length() >= 1 && string1.length() <= 16 && string1.matches("[A-Za-z0-9_]+");
    }

    public static List<Friend> sorted(Predicate<Friend> predicate) {
        ArrayList<Friend> arrayList = new ArrayList<>(snapshot);
        var comparator =
                Comparator.comparing((Friend friend) -> friend.displayName().toLowerCase(Locale.ROOT));

        Comparator comparator1 =
                switch (str("Sort By")) {
                    case "Name" ->
                            comparator;
                    case "Recently Added" ->
                            Comparator.comparingLong(Friend::addedAt).reversed();
                    case "Online First" ->
                            Comparator.<Friend, Boolean>comparing(friend -> !predicate.test(friend))
                                    .thenComparing(comparator);
                    default ->
                            Comparator.<Friend, Boolean>comparing(friend -> !friend.favourite())
                                    .thenComparing(friend -> !predicate.test(friend))
                                    .thenComparing(comparator);
                };
        arrayList.sort(comparator1);
        return arrayList;
    }

    public enum AddResult {
        ADDED,
        ALREADY,
        INVALID;

        private static FriendManager.AddResult[] $values() {
            return new FriendManager.AddResult[] {ADDED, ALREADY, INVALID};
        }

    }
}
