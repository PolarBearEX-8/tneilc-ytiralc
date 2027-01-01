package dev.clarity.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.clickgui.GuiData;
import dev.clarity.util.ClResource;

public final class ConfigSchema {
    public static final String GUI_MODULE = "Click GUI";
    static final String[] SNAPSHOT_EXTRAS = new String[] {"__theme", "__customCapes", "__customSkins"};
    static final String[] NEVER_IN_SNAPSHOT =
            new String[] {"__profiles", "__binds", "__serverProfiles", "__activeProfile", "__rev", "__webPrefs"};
    private static final Map<String, Set<String>> SECRETS =
            Map.of("AI Assistant", Set.of("API Key"), "AI Voice", Set.of("Fish Audio Key", "Speech API Key"));
    private static volatile JsonObject bundled;

    private ConfigSchema() {}

    public static boolean isSecret(String string, String string1) {
        Set<String> set = SECRETS.get(string);
        if (set != null && set.contains(string1)) {
            return true;
        }

        GuiData guiData = data();
        GuiData.Module module =
                guiData == null ? null : (GuiData.Module) guiData.modules.get(string);
        if (module == null) {
            return false;
        }

        for (GuiData.Setting setting : module.settings) {
            if (setting.name.equals(string1)) {
                return setting.meta != null && Boolean.TRUE.equals(setting.meta.get("secret"));
            }
        }

        return false;
    }

    public static Map<String, Set<String>> secrets() {
        HashMap<String, Set<String>> hashMap = new HashMap<>();

        for (var entry : SECRETS.entrySet()) {
            hashMap.put((String) entry.getKey(), new HashSet<>(entry.getValue()));
        }

        GuiData guiData = data();
        if (guiData != null) {
            for (GuiData.Module module : guiData.modules.values()) {
                for (GuiData.Setting setting : module.settings) {
                    if (setting.meta != null && Boolean.TRUE.equals(setting.meta.get("secret"))) {
                        hashMap.computeIfAbsent(module.name, string -> new HashSet<>())
                                .add(setting.name);
                    }
                }
            }
        }

        return hashMap;
    }

    public static void stripSecrets(JsonObject jsonObject) {
        if (jsonObject != null) {
            for (var entry : secrets().entrySet()) {
                JsonElement jsonElement = jsonObject.get((String) entry.getKey());
                if (jsonElement != null && jsonElement.isJsonObject()) {
                    JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("values");
                    if (jsonElement1 != null && jsonElement1.isJsonObject()) {
                        for (String string : entry.getValue()) {
                            jsonElement1.getAsJsonObject().remove(string);
                        }
                    }
                }
            }
        }
    }

    private static GuiData data() {
        try {
            return GuiData.get();
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static boolean defaultEnabled(String string) {
        if ("Click GUI".equals(string)) {
            return true;
        }

        GuiData guiData = data();
        return guiData != null && guiData.defaultOn.contains(string);
    }

    static JsonObject bundled() {
        JsonObject jsonObject = bundled;
        if (jsonObject != null) {
            return jsonObject;
        }

        try (InputStream inputStream = ClResource.stream(ConfigSchema.class, "/assets/clarity/default_config.json")) {
            jsonObject =
                    inputStream == null
                            ? new JsonObject()
                            : JsonParser.parseReader(
                                            new InputStreamReader(
                                                    inputStream, StandardCharsets.UTF_8))
                                    .getAsJsonObject();
        } catch (Exception exception) {
            jsonObject = new JsonObject();
        }

        bundled = jsonObject;
        return jsonObject;
    }

    public static JsonObject defaultValues(String string) {
        return bundled().get(string) instanceof JsonObject jsonObject1
                        && jsonObject1.get("values") instanceof JsonObject jsonObject
                ? jsonObject.deepCopy()
                : new JsonObject();
    }

    public static JsonObject defaultModule(String string) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("enabled", defaultEnabled(string));
        jsonObject.add("values", defaultValues(string));
        jsonObject.add("bind", JsonNull.INSTANCE);
        jsonObject.addProperty("bindMode", "toggle");
        return jsonObject;
    }

    public static void normalizeRoot(JsonObject jsonObject) {
        if (jsonObject != null) {
            normalizeModules(jsonObject);
            JsonElement jsonElement = jsonObject.get("__profiles");
            if (jsonElement != null) {
                if (!jsonElement.isJsonObject()) {
                    jsonObject.remove("__profiles");
                } else {
                    JsonObject jsonObject1 = jsonElement.getAsJsonObject();

                    for (String string : new ArrayList<>(jsonObject1.keySet())) {
                        JsonElement jsonElement1 = jsonObject1.get(string);
                        if (!string.isBlank()
                                && jsonElement1 != null
                                && jsonElement1.isJsonObject()) {
                            normalizeSnapshot(jsonElement1.getAsJsonObject());
                        } else {
                            jsonObject1.remove(string);
                        }
                    }
                }
            }

            JsonElement jsonElement2 = jsonObject.get("__binds");
            if (jsonElement2 != null) {
                if (!jsonElement2.isJsonArray()) {
                    jsonObject.remove("__binds");
                } else {
                    JsonArray jsonArray = new JsonArray();

                    for (JsonElement jsonElement4 : jsonElement2.getAsJsonArray()) {
                        if (jsonElement4.isJsonObject()) {
                            JsonObject jsonObject2 = jsonElement4.getAsJsonObject();
                            String string1 = str(jsonObject2.get("name"));
                            if (string1 != null && !string1.isBlank()) {
                                if (!(jsonObject2.get("binds") instanceof JsonObject)) {
                                    jsonObject2.add("binds", new JsonObject());
                                }

                                jsonArray.add(jsonObject2);
                            }
                        }
                    }

                    jsonObject.add("__binds", jsonArray);
                }
            }

            JsonElement jsonElement3 = jsonObject.get("__serverProfiles");
            if (jsonElement3 != null) {
                if (!jsonElement3.isJsonObject()) {
                    jsonObject.remove("__serverProfiles");
                } else {
                    JsonObject jsonObject3 = jsonElement3.getAsJsonObject();

                    for (String string2 : new ArrayList<>(jsonObject3.keySet())) {
                        if (str(jsonObject3.get(string2)) == null) {
                            jsonObject3.remove(string2);
                        }
                    }
                }
            }
        }
    }

    public static void normalizeSnapshot(JsonObject jsonObject) {
        if (jsonObject != null) {
            for (String string : NEVER_IN_SNAPSHOT) {
                jsonObject.remove(string);
            }

            normalizeModules(jsonObject);
            stripSecrets(jsonObject);
        }
    }

    public static void normalizeModules(JsonObject jsonObject) {
        for (String string : new ArrayList<>(jsonObject.keySet())) {
            if (!string.startsWith("__")) {
                if (string.isBlank()) {
                    jsonObject.remove(string);
                } else {
                    jsonObject.add(string, normalizeModule(string, jsonObject.get(string)));
                }
            }
        }
    }

    public static JsonObject normalizeModule(String string, JsonElement jsonElement) {
        JsonObject jsonObject;
        if (jsonElement != null && jsonElement.isJsonObject()) {
            jsonObject = jsonElement.getAsJsonObject();
        } else {
            jsonObject = new JsonObject();
            Boolean boolean_x = bool(jsonElement);
            if (boolean_x != null) {
                jsonObject.addProperty("enabled", boolean_x);
            }
        }

        Boolean boolean_ = bool(jsonObject.get("enabled"));
        jsonObject.addProperty("enabled", boolean_ != null ? boolean_ : defaultEnabled(string));
        JsonElement jsonElement1 = jsonObject.get("values");
        JsonObject jsonObject1 =
                jsonElement1 != null && jsonElement1.isJsonObject()
                        ? jsonElement1.getAsJsonObject()
                        : new JsonObject();
        coerceValues(string, jsonObject1);
        jsonObject.add("values", jsonObject1);
        String string1 = str(jsonObject.get("bind"));
        if (string1 != null && !string1.isBlank() && !"null".equals(string1)) {
            jsonObject.addProperty("bind", string1);
        } else {
            jsonObject.add("bind", JsonNull.INSTANCE);
        }

        String string2 = str(jsonObject.get("bindMode"));
        jsonObject.addProperty("bindMode", "hold".equals(string2) ? "hold" : "toggle");
        return jsonObject;
    }

    private static void coerceValues(String string, JsonObject jsonObject) {
        GuiData guiData = data();
        GuiData.Module module =
                guiData == null ? null : (GuiData.Module) guiData.modules.get(string);
        HashMap<String, String> hashMap = new HashMap<>();
        if (module != null) {
            for (GuiData.Setting setting : module.settings) {
                hashMap.put(setting.name, setting.type);
            }
        }

        for (String string2 : new ArrayList<>(jsonObject.keySet())) {
            JsonElement jsonElement = jsonObject.get(string2);
            if (jsonElement != null && !jsonElement.isJsonNull()) {
                String string1 = (String) hashMap.get(string2);
                if (string1 != null) {
                    switch (string1) {
                        case "range":
                            if (!jsonElement.isJsonPrimitive()) {
                                jsonObject.remove(string2);
                            } else {
                                JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
                                if (!jsonPrimitive.isNumber()) {
                                    try {
                                        jsonObject.addProperty(
                                                string2,
                                                Double.parseDouble(
                                                        jsonPrimitive.getAsString().trim()));
                                    } catch (Exception exception) {
                                        jsonObject.remove(string2);
                                    }
                                }
                            }
                            break;
                        case "check":
                            Boolean boolean_ = bool(jsonElement);
                            if (boolean_ == null) {
                                jsonObject.remove(string2);
                            } else {
                                jsonObject.addProperty(string2, boolean_);
                            }
                            break;
                        case "select":
                            if (!jsonElement.isJsonPrimitive()) {
                                jsonObject.remove(string2);
                            } else if (!jsonElement.getAsJsonPrimitive().isString()) {
                                jsonObject.addProperty(string2, jsonElement.getAsString());
                            }

                        default:
                            break;
                    }
                }
            } else {
                jsonObject.remove(string2);
            }
        }
    }

    public static JsonObject snapshot(JsonObject jsonObject, Collection<String> collection) {
        JsonObject jsonObject1 = new JsonObject();

        for (var entry : jsonObject.entrySet()) {
            if (!((String) entry.getKey()).startsWith("__")) {
                jsonObject1.add(
                        (String) entry.getKey(), ((JsonElement) entry.getValue()).deepCopy());
            }
        }

        if (collection != null) {
            for (String string1 : (Iterable<String>) collection) {
                if (!jsonObject1.has(string1)) {
                    jsonObject1.add(string1, defaultModule(string1));
                }
            }
        }

        for (String string : SNAPSHOT_EXTRAS) {
            JsonElement jsonElement = jsonObject.get(string);
            if (jsonElement != null && !jsonElement.isJsonNull()) {
                jsonObject1.add(string, jsonElement.deepCopy());
            }
        }

        normalizeSnapshot(jsonObject1);
        return jsonObject1;
    }

    static Boolean bool(JsonElement jsonElement) {
        if (jsonElement != null && jsonElement.isJsonPrimitive()) {
            JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
            if (jsonPrimitive.isBoolean()) {
                return jsonPrimitive.getAsBoolean();
            } else if (jsonPrimitive.isNumber()) {
                return jsonPrimitive.getAsDouble() != 0.0;
            } else {
                String string = jsonPrimitive.getAsString().trim();
                if (string.equalsIgnoreCase("true")) {
                    return true;
                } else {
                    return string.equalsIgnoreCase("false") ? false : null;
                }
            }
        } else {
            return null;
        }
    }

    static String str(JsonElement jsonElement) {
        return jsonElement != null && jsonElement.isJsonPrimitive()
                ? jsonElement.getAsString()
                : null;
    }
}
