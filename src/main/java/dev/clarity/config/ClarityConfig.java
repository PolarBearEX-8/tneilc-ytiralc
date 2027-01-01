package dev.clarity.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import dev.clarity.Clarity;
import dev.clarity.clickgui.GuiData;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.server.ClarityServer;
import dev.clarity.util.ClResource;
import net.fabricmc.loader.api.FabricLoader;

public class ClarityConfig {
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getGameDir().resolve("clarity_config.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile JsonObject current = new JsonObject();
    private static volatile int revision = 0;
    private static volatile String cachedJson = "{}";
    private static final ConcurrentHashMap<String, Boolean> moduleEnabled = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-config-writer");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static volatile ScheduledFuture pendingWrite = null;
    private static final String[] GAME_OWNED = new String[] {"__activeProfile", "__rev"};
    private static final ConcurrentHashMap<String, ConcurrentHashMap<String, Object>> readCache = new ConcurrentHashMap<>();
    private static volatile int readCacheRev = -1;
    private static final Object MISSING = new Object();
    private static final Map<String, HashMap<String, Object>> recentLayout = new HashMap<>();
    private static volatile long recentLayoutAt = 0L;
    private static final long LAYOUT_PROTECT_MS = 2000L;
    private static volatile boolean frozen = false;

    public static int revision() {
        return revision;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            loadBundledDefault();
        } else {
            try (BufferedReader bufferedReader =
                    Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                JsonElement jsonElement = JsonParser.parseReader(bufferedReader);
                if (jsonElement.isJsonObject()) {
                    JsonObject jsonObject = jsonElement.getAsJsonObject();
                    String string = GSON.toJson(jsonObject);
                    LegacyConfigMigration.migrateChinaHat(jsonObject, true);
                    ConfigSchema.normalizeRoot(jsonObject);
                    current = jsonObject;
                    rebuildLiveState();
                    cachedJson = GSON.toJson(current);
                    revision++;
                    if (!cachedJson.equals(string)) {
                        scheduleWrite();
                    }
                }
            } catch (Exception exception) {
            }
        }
    }

    private static void loadBundledDefault() {
        try (InputStream inputStream = ClResource.stream(ClarityConfig.class, "/assets/clarity/default_config.json")) {
            if (inputStream != null) {
                JsonElement jsonElement =
                        JsonParser.parseReader(
                                new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                if (jsonElement.isJsonObject()) {
                    JsonObject jsonObject = jsonElement.getAsJsonObject();
                    ConfigSchema.normalizeRoot(jsonObject);
                    current = jsonObject;
                    rebuildLiveState();
                    cachedJson = GSON.toJson(current);
                    revision++;
                    scheduleWrite();
                }
            }
        } catch (Exception exception) {
        }
    }

    private static void rebuildLiveState() {
        moduleEnabled.clear();

        for (var entry : current.entrySet()) {
            String string = (String) entry.getKey();
            if (!string.startsWith("__")) {
                JsonElement jsonElement = (JsonElement) entry.getValue();
                if (jsonElement.isJsonObject()) {
                    JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("enabled");
                    Boolean boolean_ = ConfigSchema.bool(jsonElement1);
                    moduleEnabled.put(
                            string,
                            boolean_ != null ? boolean_ : ConfigSchema.defaultEnabled(string));
                }
            }
        }
    }

    public static JsonObject getCurrent() {
        return current;
    }

    public static String getCurrentJson() {
        return cachedJson;
    }

    public static synchronized void update(String string) {
        try {
            JsonElement jsonElement = JsonParser.parseString(string);
            if (!jsonElement.isJsonObject()) {
                return;
            }

            JsonObject jsonObject = jsonElement.getAsJsonObject();
            JsonObject jsonObject1 = current;

            for (var entry : jsonObject1.entrySet()) {
                String string1 = (String) entry.getKey();
                if (!string1.startsWith("__") && !jsonObject.has(string1)) {
                    jsonObject.add(string1, ((JsonElement) entry.getValue()).deepCopy());
                }
            }

            for (String string2 : GAME_OWNED) {
                if (!jsonObject.has(string2) && jsonObject1.has(string2)) {
                    jsonObject.add(string2, jsonObject1.get(string2).deepCopy());
                }
            }

            keepMissingSecrets(jsonObject1, jsonObject);
            jsonObject.addProperty("__rev", System.currentTimeMillis());
            LegacyConfigMigration.migrateChinaHat(jsonObject, true);
            ConfigSchema.normalizeRoot(jsonObject);
            current = jsonObject;
            reapplyRecentLayout(current);
            rebuildLiveState();
            cachedJson = GSON.toJson(current);
            revision++;
            scheduleWrite();

            try {
                ModuleRegistry.syncFromConfig();
            } catch (Throwable throwable) {
            }

            guiModeMayHaveChanged();
        } catch (Exception exception) {
        }
    }

    public static synchronized void stampRev(long l) {
        try {
            current.addProperty("__rev", l);
            cachedJson = GSON.toJson(current);
            scheduleWrite();
        } catch (Exception exception) {
        }
    }

    public static synchronized void applyCloud(JsonObject jsonObject, long l) {
        try {
            JsonObject jsonObject1 = jsonObject.deepCopy();
            JsonObject jsonObject2 = current;

            for (String string : new String[] {"__activeProfile"}) {
                if (!jsonObject1.has(string) && jsonObject2.has(string)) {
                    jsonObject1.add(string, jsonObject2.get(string).deepCopy());
                }
            }

            keepMissingSecrets(jsonObject2, jsonObject1);
            jsonObject1.addProperty("__rev", l);
            LegacyConfigMigration.migrateChinaHat(jsonObject1, true);
            ConfigSchema.normalizeRoot(jsonObject1);
            current = jsonObject1;
            rebuildLiveState();
            cachedJson = GSON.toJson(current);
            revision++;
            scheduleWrite();

            try {
                ModuleRegistry.syncFromConfig();
            } catch (Throwable throwable) {
            }
        } catch (Exception exception) {
        }

        guiModeMayHaveChanged();
    }

    public static synchronized void mutate(Consumer<JsonObject> consumer) {
        try {
            consumer.accept(current);
            current.addProperty("__rev", System.currentTimeMillis());
            rebuildLiveState();
            cachedJson = GSON.toJson(current);
            revision++;
            scheduleWrite();
        } catch (Exception exception) {
        }

        guiModeMayHaveChanged();
    }

    private static void guiModeMayHaveChanged() {
        try {
            ClarityServer.sync();
        } catch (Throwable throwable) {
        }
    }

    public static boolean isEnabled(String string) {
        Boolean boolean_ = (Boolean) moduleEnabled.get(string);
        return boolean_ != null ? boolean_ : ConfigSchema.defaultEnabled(string);
    }

    public static boolean webGuiActive() {
        return "Web".equals(getSetting("Click GUI", "GUI"));
    }

    public static void setModuleEnabled(String string, boolean bl) {
        moduleEnabled.put(string, bl);
        JsonElement jsonElement = current.get(string);
        JsonObject jsonObject;
        if (jsonElement != null && jsonElement.isJsonObject()) {
            jsonObject = jsonElement.getAsJsonObject();
        } else {
            jsonObject = ConfigSchema.defaultModule(string);
            current.add(string, jsonObject);
        }

        jsonObject.addProperty("enabled", bl);
        current.addProperty("__rev", System.currentTimeMillis());
        cachedJson = GSON.toJson(current);
        revision++;
        scheduleWrite();
    }

    public static int valuesHash(String string) {
        try {
            JsonElement jsonElement = current.get(string);
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("values");
                return jsonElement1 == null ? 0 : jsonElement1.hashCode();
            } else {
                return 0;
            }
        } catch (Exception exception) {
            return 0;
        }
    }

    public static Object getSetting(String string, String string1) {
        int i = revision;
        if (i != readCacheRev) {
            readCache.clear();
            readCacheRev = i;
        }

        ConcurrentHashMap<String, Object> concurrentHashMap = readCache.get(string);
        Object object = concurrentHashMap == null ? null : concurrentHashMap.get(string1);
        if (object != null) {
            return object == MISSING ? null : object;
        }

        Object object1 = readSetting(string, string1);
        if (revision == i) {
            readCache
                    .computeIfAbsent(string, string2 -> new ConcurrentHashMap<>())
                    .put(string1, object1 == null ? MISSING : object1);
        }

        return object1;
    }

    private static Object readSetting(String string, String string1) {
        try {
            JsonElement jsonElement = current.get(string);
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("values");
                if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                    JsonElement jsonElement2 = jsonElement1.getAsJsonObject().get(string1);
                    if (jsonElement2 != null && !jsonElement2.isJsonNull()) {
                        JsonPrimitive jsonPrimitive = jsonElement2.getAsJsonPrimitive();
                        if (jsonPrimitive.isBoolean()) {
                            return jsonPrimitive.getAsBoolean();
                        } else {
                            return jsonPrimitive.isNumber()
                                    ? jsonPrimitive.getAsDouble()
                                    : jsonPrimitive.getAsString();
                        }
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } catch (Exception exception) {
            return null;
        }
    }

    public static String getString(String string, String string1, String string2) {
        try {
            JsonObject jsonObject = current.getAsJsonObject(string);
            JsonObject jsonObject1 = jsonObject.getAsJsonObject("values");
            JsonElement jsonElement = jsonObject1.get(string1);
            return jsonElement != null && jsonElement.isJsonPrimitive()
                    ? jsonElement.getAsString()
                    : string2;
        } catch (Exception exception) {
            return string2;
        }
    }

    public static void putSetting(String string, String string1, Object object) {
        try {
            JsonElement jsonElement = current.get(string);
            JsonObject jsonObject;
            if (jsonElement != null && jsonElement.isJsonObject()) {
                jsonObject = jsonElement.getAsJsonObject();
            } else {
                jsonObject = ConfigSchema.defaultModule(string);
                current.add(string, jsonObject);
            }

            JsonElement jsonElement1 = jsonObject.get("values");
            JsonObject jsonObject1;
            if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                jsonObject1 = jsonElement1.getAsJsonObject();
            } else {
                jsonObject1 = new JsonObject();
                jsonObject.add("values", jsonObject1);
            }

            if (object instanceof Boolean boolean_) {
                jsonObject1.addProperty(string1, boolean_);
            } else if (object instanceof Number number) {
                jsonObject1.addProperty(string1, number);
            } else {
                jsonObject1.addProperty(string1, object.toString());
            }

            current.addProperty("__rev", System.currentTimeMillis());
            cachedJson = GSON.toJson(current);
            revision++;
            scheduleWrite();
        } catch (Exception exception) {
        }
    }

    public static void putSettings(String string, Map<String, ?> map, boolean bl) {
        if (map != null && !map.isEmpty()) {
            try {
                writeValues(current, string, map);
                if (bl) {
                    synchronized (recentLayout) {
                        recentLayout.computeIfAbsent(string, string1 -> new HashMap<>()).putAll(map);
                        recentLayoutAt = System.currentTimeMillis();
                    }
                }

                current.addProperty("__rev", System.currentTimeMillis());
                cachedJson = GSON.toJson(current);
                revision++;
                scheduleWrite();
            } catch (Exception exception) {
            }
        }
    }

    private static void writeValues(JsonObject jsonObject, String string, Map<String, ?> map) {
        JsonElement jsonElement = jsonObject.get(string);
        JsonObject jsonObject1;
        if (jsonElement != null && jsonElement.isJsonObject()) {
            jsonObject1 = jsonElement.getAsJsonObject();
        } else {
            jsonObject1 = ConfigSchema.defaultModule(string);
            jsonObject.add(string, jsonObject1);
        }

        JsonElement jsonElement1 = jsonObject1.get("values");
        JsonObject jsonObject2;
        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
            jsonObject2 = jsonElement1.getAsJsonObject();
        } else {
            jsonObject2 = new JsonObject();
            jsonObject1.add("values", jsonObject2);
        }

        for (var entry : map.entrySet()) {
            Object object = entry.getValue();
            if (object != null) {
                if (object instanceof Boolean boolean_) {
                    jsonObject2.addProperty((String) entry.getKey(), boolean_);
                } else if (object instanceof Number number) {
                    jsonObject2.addProperty((String) entry.getKey(), number);
                } else {
                    jsonObject2.addProperty((String) entry.getKey(), object.toString());
                }
            }
        }
    }

    private static void reapplyRecentLayout(JsonObject jsonObject) {
        synchronized (recentLayout) {
            if (!recentLayout.isEmpty()) {
                if (System.currentTimeMillis() - recentLayoutAt > 2000L) {
                    recentLayout.clear();
                } else {
                    for (var entry : recentLayout.entrySet()) {
                        writeValues(jsonObject, (String) entry.getKey(), entry.getValue());
                    }
                }
            }
        }
    }

    public static void setActiveProfile(String string) {
        try {
            current.addProperty("__activeProfile", string == null ? "" : string);
            current.addProperty("__rev", System.currentTimeMillis());
            cachedJson = GSON.toJson(current);
            revision++;
            scheduleWrite();
        } catch (Exception exception) {
        }
    }

    public static void applyProfileSnapshot(JsonObject jsonObject) {
        if (jsonObject != null) {
            try {
                jsonObject = jsonObject.deepCopy();
                LegacyConfigMigration.migrateChinaHat(jsonObject, false);
                ConfigSchema.normalizeSnapshot(jsonObject);

                for (String string : new String[] {"__customCapes", "__customSkins"}) {
                    JsonElement jsonElement = jsonObject.get(string);
                    if (jsonElement != null && jsonElement.isJsonArray()) {
                        current.add(string, jsonElement.deepCopy());
                    }
                }

                for (var entry1 : jsonObject.entrySet()) {
                    String string1 = (String) entry1.getKey();
                    if (string1 != null
                            && !string1.isEmpty()
                            && !string1.startsWith("__")
                            && !"Click GUI".equals(string1)) {
                        JsonElement jsonElement3 = (JsonElement) entry1.getValue();
                        if (jsonElement3 != null && jsonElement3.isJsonObject()) {
                            JsonObject jsonObject3 = jsonElement3.getAsJsonObject();
                            JsonObject jsonObject1 = new JsonObject();

                            for (var entry : jsonObject3.entrySet()) {
                                JsonElement jsonElement1 = (JsonElement) entry.getValue();
                                jsonObject1.add(
                                        (String) entry.getKey(),
                                        (JsonElement)
                                                (jsonElement1 == null
                                                        ? JsonNull.INSTANCE
                                                        : jsonElement1.deepCopy()));
                            }

                            JsonElement jsonElement5 = current.get(string1);
                            if (jsonElement5 != null && jsonElement5.isJsonObject()) {
                                for (var entry2 : jsonElement5.getAsJsonObject().entrySet()) {
                                    if (!jsonObject1.has((String) entry2.getKey())) {
                                        JsonElement jsonElement2 = (JsonElement) entry2.getValue();
                                        jsonObject1.add(
                                                (String) entry2.getKey(),
                                                (JsonElement)
                                                        (jsonElement2 == null
                                                                ? JsonNull.INSTANCE
                                                                : jsonElement2.deepCopy()));
                                    }
                                }
                            }

                            JsonElement jsonElement6 = jsonObject3.get("enabled");
                            if (jsonElement6 != null && jsonElement6.isJsonPrimitive()) {
                                boolean bl;
                                try {
                                    bl = jsonElement6.getAsBoolean();
                                } catch (Exception exception) {
                                    bl = isEnabled(string1);
                                }

                                moduleEnabled.put(string1, bl);
                                jsonObject1.addProperty("enabled", bl);
                            } else if (!jsonObject1.has("enabled")) {
                                jsonObject1.addProperty("enabled", isEnabled(string1));
                            }

                            keepSecrets(string1, jsonObject1);
                            current.add(string1, jsonObject1);
                        }
                    }
                }

                JsonObject jsonObject2 = jsonObject;
                LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

                for (String string2 : current.keySet()) {
                    if (!string2.startsWith("__")) {
                        linkedHashSet.add(string2);
                    }
                }

                try {
                    linkedHashSet.addAll(GuiData.get().modules.keySet());
                } catch (Throwable throwable) {
                }

                try {
                    for (ModuleBase moduleBase : ModuleRegistry.all()) {
                        linkedHashSet.add(moduleBase.getName());
                    }
                } catch (Throwable throwable1) {
                }

                for (String string3 : (Iterable<String>) linkedHashSet) {
                    if (!"Click GUI".equals(string3) && !jsonObject2.has(string3)) {
                        JsonElement jsonElement4 = current.get(string3);
                        JsonObject jsonObject4 =
                                jsonElement4 != null && jsonElement4.isJsonObject()
                                        ? jsonElement4.getAsJsonObject()
                                        : ConfigSchema.defaultModule(string3);
                        jsonObject4.addProperty("enabled", false);
                        current.add(string3, jsonObject4);
                        moduleEnabled.put(string3, false);
                    }
                }

                current.addProperty("__rev", System.currentTimeMillis());
                rebuildLiveState();
                cachedJson = GSON.toJson(current);
                revision++;
                scheduleWrite();
            } catch (Exception exception1) {
            }
        }
    }

    private static void keepMissingSecrets(JsonObject jsonObject, JsonObject jsonObject1) {
        for (var entry : ConfigSchema.secrets().entrySet()) {
            JsonElement jsonElement = jsonObject.get((String) entry.getKey());
            JsonElement jsonElement1 = jsonObject1.get((String) entry.getKey());
            if (jsonElement != null
                    && jsonElement.isJsonObject()
                    && jsonElement1 != null
                    && jsonElement1.isJsonObject()) {
                JsonElement jsonElement2 = jsonElement.getAsJsonObject().get("values");
                if (jsonElement2 != null && jsonElement2.isJsonObject()) {
                    JsonElement jsonElement3 = jsonElement1.getAsJsonObject().get("values");
                    JsonObject jsonObject2 =
                            jsonElement3 != null && jsonElement3.isJsonObject()
                                    ? jsonElement3.getAsJsonObject()
                                    : new JsonObject();

                    for (String string : entry.getValue()) {
                        if (!jsonObject2.has(string)
                                && jsonElement2.getAsJsonObject().has(string)) {
                            jsonObject2.add(
                                    string, jsonElement2.getAsJsonObject().get(string).deepCopy());
                        }
                    }

                    jsonElement1.getAsJsonObject().add("values", jsonObject2);
                }
            }
        }
    }

    private static void keepSecrets(String string, JsonObject jsonObject) {
        Set<String> set = (Set) ConfigSchema.secrets().get(string);
        if (set != null && !set.isEmpty()) {
            JsonElement jsonElement = current.get(string);
            JsonElement jsonElement1 =
                    jsonElement != null && jsonElement.isJsonObject()
                            ? jsonElement.getAsJsonObject().get("values")
                            : null;
            if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                JsonElement jsonElement2 = jsonObject.get("values");
                JsonObject jsonObject1 =
                        jsonElement2 != null && jsonElement2.isJsonObject()
                                ? jsonElement2.getAsJsonObject()
                                : new JsonObject();

                for (String string1 : (Iterable<String>) set) {
                    JsonElement jsonElement3 = jsonElement1.getAsJsonObject().get(string1);
                    if (jsonElement3 != null && !jsonElement3.isJsonNull()) {
                        jsonObject1.add(string1, jsonElement3.deepCopy());
                    }
                }

                jsonObject.add("values", jsonObject1);
            }
        }
    }

    public static JsonObject getBlockColors(String string) {
        try {
            JsonElement jsonElement = current.get(string);
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("blockColors");
                return jsonElement1 != null && jsonElement1.isJsonObject()
                        ? jsonElement1.getAsJsonObject()
                        : new JsonObject();
            } else {
                return new JsonObject();
            }
        } catch (Exception exception) {
            return new JsonObject();
        }
    }

    public static Map<String, String> getKeybinds() {
        HashMap<String, String> hashMap = new HashMap<>();

        for (var entry : current.entrySet()) {
            String string = (String) entry.getKey();
            if (!string.startsWith("__")) {
                JsonElement jsonElement = (JsonElement) entry.getValue();
                if (jsonElement.isJsonObject() && isRegisteredModule(string)) {
                    JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("bind");
                    if (jsonElement1 != null && jsonElement1.isJsonPrimitive()) {
                        String string1 = jsonElement1.getAsString();
                        if (string1 != null && !string1.isEmpty() && !string1.equals("null")) {
                            hashMap.put(string, string1);
                        }
                    }
                }
            }
        }

        return hashMap;
    }

    private static boolean isRegisteredModule(String string) {
        List<ModuleBase> list = ModuleRegistry.all();
        return list.isEmpty() || ModuleRegistry.get(string) != null;
    }

    public static void pruneStaleBinds() {
        if (!ModuleRegistry.all().isEmpty()) {
            ArrayList<String> arrayList = new ArrayList<>();

            for (var entry : current.entrySet()) {
                String string = (String) entry.getKey();
                if (!string.startsWith("__")
                        && ((JsonElement) entry.getValue()).isJsonObject()
                        && ModuleRegistry.get(string) == null) {
                    JsonElement jsonElement =
                            ((JsonElement) entry.getValue()).getAsJsonObject().get("bind");
                    if (jsonElement != null && !jsonElement.isJsonNull()) {
                        arrayList.add(string);
                    }
                }
            }

            if (!arrayList.isEmpty()) {
                mutate(
                        jsonObject -> {
                            for (String string1 : (Iterable<String>) arrayList) {
                                JsonElement jsonElement1 = jsonObject.get(string1);
                                if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                                    jsonElement1
                                            .getAsJsonObject()
                                            .add("bind", JsonNull.INSTANCE);
                                }
                            }
                        });
                Clarity.LOGGER.info("[Clarity] Cleared binds of removed modules: {}", arrayList);
            }
        }
    }

    public static void freeze() {
        frozen = true;
        ScheduledFuture scheduledFuture = pendingWrite;
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
        }

        SCHEDULER.shutdownNow();
    }

    private static synchronized void scheduleWrite() {
        if (!frozen) {
            if (pendingWrite != null) {
                pendingWrite.cancel(false);
            }

            pendingWrite =
                    SCHEDULER.schedule(ClarityConfig::writeToDisk, 300L, TimeUnit.MILLISECONDS);
        }
    }

    private static void writeToDisk() {
        if (!frozen) {
            try {
                String string = GSON.toJson(current);
                Files.writeString(CONFIG_PATH, string, StandardCharsets.UTF_8);
            } catch (Exception exception) {
            }
        }
    }

    public static void flushSync() {
        if (!frozen) {
            if (pendingWrite != null) {
                pendingWrite.cancel(false);
            }

            writeToDisk();
        }
    }

    public static String getCustomCapeUrl(String string) {
        return findCustomAsset("__customCapes", string);
    }

    public static String getCustomSkinUrl(String string) {
        return findCustomAsset("__customSkins", string);
    }

    private static String findCustomAsset(String string, String string1) {
        try {
            JsonElement jsonElement = current.get(string);
            if (jsonElement == null || !jsonElement.isJsonArray()) {
                return null;
            }

            for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                if (jsonElement1.isJsonObject()) {
                    JsonObject jsonObject = jsonElement1.getAsJsonObject();
                    JsonElement jsonElement2 = jsonObject.get("id");
                    if (jsonElement2 != null && string1.equals(jsonElement2.getAsString())) {
                        JsonElement jsonElement3 = jsonObject.get("url");
                        return jsonElement3 != null ? jsonElement3.getAsString() : null;
                    }
                }
            }
        } catch (Exception exception) {
        }

        return null;
    }
}
