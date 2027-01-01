package dev.clarity.clickgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.stream.Stream;
import dev.clarity.config.ClarityConfig;
import dev.clarity.config.ConfigFiles;
import dev.clarity.config.ConfigSchema;
import dev.clarity.friends.online.CloudConfigs;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.visual.SkinChanger;
import dev.clarity.server.ClarityServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class ConfigStore implements GuiStore {
    private final GuiData data;
    private static final Map<String, String> THEME_ALIAS =
            Map.of(
                    "OneDark",
                    "Ocean",
                    "Midnight",
                    "Ocean",
                    "Graphite",
                    "Zinc",
                    "Slate",
                    "Zinc",
                    "Fog",
                    "Zinc",
                    "Wheat",
                    "Gold",
                    "Gruvbox",
                    "Gold",
                    "Radioactive",
                    "Lime");
    private List filesCache = List.of();
    private long filesAt = 0L;

    public ConfigStore(GuiData guiData) {
        this.data = guiData;
    }

    private static JsonObject root() {
        return ClarityConfig.getCurrent();
    }

    private static JsonObject obj(JsonObject jsonObject, String string) {
        JsonElement jsonElement = jsonObject.get(string);
        if (jsonElement != null && jsonElement.isJsonObject()) {
            return jsonElement.getAsJsonObject();
        }

        JsonObject jsonObject1 = new JsonObject();
        jsonObject.add(string, jsonObject1);
        return jsonObject1;
    }

    private static JsonObject peek(JsonObject jsonObject, String string) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get(string);
        return jsonElement != null && jsonElement.isJsonObject()
                ? jsonElement.getAsJsonObject()
                : null;
    }

    private static Object fromJson(JsonElement jsonElement) {
        if (jsonElement != null && !jsonElement.isJsonNull()) {
            if (jsonElement.isJsonArray()) {
                ArrayList<String> arrayList = new ArrayList<>();

                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()) {
                        arrayList.add(jsonElement1.getAsString());
                    }
                }

                return arrayList;
            } else if (jsonElement.isJsonPrimitive()) {
                JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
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
    }

    private static JsonElement toJson(Object object) {
        if (object == null) {
            return JsonNull.INSTANCE;
        } else if (object instanceof Boolean boolean_) {
            return new JsonPrimitive(boolean_);
        } else if (object instanceof Number number) {
            return new JsonPrimitive(number);
        } else if (!(object instanceof List list)) {
            return new JsonPrimitive(String.valueOf(object));
        } else {
            JsonArray jsonArray = new JsonArray();

            for (Object object1 : list) {
                jsonArray.add(String.valueOf(object1));
            }

            return jsonArray;
        }
    }

    @Override
    public boolean isEnabled(String string) {
        ModuleBase moduleBase = ModuleRegistry.get(string);
        return moduleBase != null ? moduleBase.isOn() : ClarityConfig.isEnabled(string);
    }

    @Override
    public void setEnabled(String string, boolean bl) {
        ModuleBase moduleBase = ModuleRegistry.get(string);
        if (moduleBase != null) {
            moduleBase.setEnabled(bl);
        } else {
            ClarityConfig.setModuleEnabled(string, bl);
        }

        ClarityConfig.mutate(jsonObject -> {});
    }

    @Override
    public Object value(String string, String string1) {
        JsonObject jsonObject = peek(peek(root(), string), "values");
        return jsonObject == null ? null : fromJson(jsonObject.get(string1));
    }

    @Override
    public void setValue(String string, String string1, Object object) {
        ClarityConfig.mutate(
                jsonObject -> obj(obj(jsonObject, string), "values").add(string1, toJson(object)));
    }

    @Override
    public void resetModule(String string) {
        Object object = "HUD".equals(string) ? this.value(string, "Design") : null;
        ClarityConfig.mutate(
                jsonObject -> {
                    JsonObject jsonObject1 = ConfigSchema.defaultValues(string);
                    if (object != null) {
                        jsonObject1.add("Design", toJson(object));
                    }

                    obj(jsonObject, string).add("values", jsonObject1);
                });
    }

    @Override
    public String bind(String string) {
        JsonObject jsonObject = peek(root(), string);
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("bind");
        return jsonElement != null && !jsonElement.isJsonNull() ? jsonElement.getAsString() : null;
    }

    @Override
    public String bindMode(String string) {
        JsonObject jsonObject = peek(root(), string);
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("bindMode");
        return jsonElement != null && !jsonElement.isJsonNull()
                ? jsonElement.getAsString()
                : "toggle";
    }

    @Override
    public void setBind(String string, String string1, String string2) {
        ClarityConfig.mutate(
                jsonObject -> {
                    JsonObject jsonObject1 = obj(jsonObject, string);
                    if (string1 == null) {
                        jsonObject1.add("bind", JsonNull.INSTANCE);
                    } else {
                        jsonObject1.addProperty("bind", string1);
                    }

                    jsonObject1.addProperty("bindMode", string2 == null ? "toggle" : string2);
                });
    }

    @Override
    public Object gui(String string) {
        return this.value("Click GUI", string);
    }

    @Override
    public void setGui(String string, Object object) {
        ClarityConfig.mutate(
                jsonObject -> {
                    JsonObject jsonObject1 = obj(jsonObject, "Click GUI");
                    if (!jsonObject1.has("enabled")) {
                        jsonObject1.addProperty("enabled", true);
                    }

                    obj(jsonObject1, "values").add(string, toJson(object));
                });
    }

    @Override
    public Map<String, String> theme() {
        HashMap<String, String> hashMap = new HashMap<>();
        JsonObject jsonObject = peek(root(), "__theme");
        if (jsonObject != null && jsonObject.has("accent")) {
            for (String string :
                    new String[] {
                        "accent", "accent2", "background", "surface", "border", "text", "muted"
                    }) {
                JsonElement jsonElement = jsonObject.get(string);
                if (jsonElement != null && jsonElement.isJsonPrimitive()) {
                    hashMap.put(string, jsonElement.getAsString());
                }
            }

            if (!hashMap.containsKey("background") && hashMap.containsKey("surface")) {
                int i = Theme.hex((String) hashMap.get("surface"), 1448742);
                hashMap.put("background", Theme.toHex(Theme.mix(0xFF000000 | i, -16777216, 0.45F)));
            }

            return hashMap;
        } else {
            List<String> list =
                    this.data.themes.getOrDefault(
                            "TokyoNight",
                            this.data.themes.isEmpty()
                                    ? null
                                    : (List) this.data.themes.values().iterator().next());
            if (list != null) {
                hashMap.put("accent", (String) list.get(0));
                hashMap.put("accent2", (String) list.get(1));
                hashMap.put("background", (String) list.get(2));
                hashMap.put("surface", (String) list.get(3));
                hashMap.put("border", (String) list.get(4));
            }

            return hashMap;
        }
    }

    @Override
    public String themeName() {
        if (this.gui("Theme") instanceof String string) {
            String string1 = THEME_ALIAS.getOrDefault(string, string);
            if (this.data.themes.containsKey(string1)) {
                return string1;
            }
        }

        String string2 = (String) this.theme().get("accent");
        if (string2 != null) {
            for (var entry : this.data.themes.entrySet()) {
                if (((String) (entry.getValue()).get(0)).equalsIgnoreCase(string2)) {
                    return (String) entry.getKey();
                }
            }
        }

        return "";
    }

    @Override
    public void applyTheme(String string, List<String> list) {
        ClarityConfig.mutate(
                jsonObject -> {
                    JsonObject jsonObject1 = obj(jsonObject, "__theme");
                    if (!jsonObject1.has("enabled")) {
                        jsonObject1.addProperty("enabled", true);
                    }

                    jsonObject1.addProperty("accent", (String) list.get(0));
                    jsonObject1.addProperty("accent2", (String) list.get(1));
                    jsonObject1.addProperty("background", (String) list.get(2));
                    jsonObject1.addProperty("surface", (String) list.get(3));
                    jsonObject1.addProperty("border", (String) list.get(4));
                    jsonObject1.addProperty(
                            "fx1",
                            list.size() > 7 ? (String) list.get(6) : (String) list.get(0));
                    jsonObject1.addProperty(
                            "fx2",
                            list.size() > 7 ? (String) list.get(7) : (String) list.get(1));
                    jsonObject1.addProperty("chroma", "Chroma".equals(string));
                    boolean bl =
                            Theme.luma(0xFF000000 | Theme.hex((String) list.get(3), 0)) > 0.55F;
                    jsonObject1.addProperty("text", bl ? "#16181d" : "#ededf0");
                    jsonObject1.addProperty("muted", bl ? "#5d6270" : "#8b8b93");
                    JsonObject jsonObject2 = obj(jsonObject, "Click GUI");
                    obj(jsonObject2, "values").addProperty("Theme", string);
                });
    }

    @Override
    public boolean themeColorsEnabled() {
        JsonObject jsonObject = peek(root(), "__theme");
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("enabled");
        return jsonElement == null || !jsonElement.isJsonPrimitive() || jsonElement.getAsBoolean();
    }

    @Override
    public void setThemeColorsEnabled(boolean bl) {
        ClarityConfig.mutate(jsonObject -> obj(jsonObject, "__theme").addProperty("enabled", bl));
    }

    @Override
    public List profiles() {
        JsonObject jsonObject = peek(root(), "__profiles");
        return jsonObject == null ? new ArrayList<>() : new ArrayList<>(jsonObject.keySet());
    }

    @Override
    public String activeProfile() {
        JsonElement jsonElement = root().get("__activeProfile");
        return jsonElement != null && jsonElement.isJsonPrimitive()
                ? jsonElement.getAsString()
                : "";
    }

    @Override
    public void loadProfile(String string) {
        JsonObject jsonObject = peek(root(), "__profiles");
        JsonObject jsonObject1 = jsonObject == null ? null : peek(jsonObject, string);
        if (jsonObject1 != null) {
            ClarityConfig.applyProfileSnapshot(jsonObject1);
            ClarityConfig.setActiveProfile(string);
            ClarityConfig.mutate(jsonObject2 -> {});

            try {
                ModuleRegistry.syncFromConfig();
            } catch (Throwable throwable) {
            }
        }
    }

    @Override
    public void saveProfile(String string) {
        ClarityConfig.mutate(
                jsonObject -> {
                    JsonObject jsonObject1 =
                            ConfigSchema.snapshot(jsonObject, this.data.modules.keySet());
                    obj(jsonObject, "__profiles").add(string, jsonObject1);
                    jsonObject.addProperty("__activeProfile", string);
                });
        CloudConfigs.onProfileSaved(string);
    }

    @Override
    public void deleteProfile(String string) {
        ClarityConfig.mutate(
                jsonObject -> {
                    obj(jsonObject, "__profiles").remove(string);
                    if (string.equals(this.activeProfile())) {
                        jsonObject.addProperty("__activeProfile", "");
                    }
                });
        CloudConfigs.onProfileDeleted(string);
    }

    static String nameOf(JsonElement jsonElement) {
        JsonElement jsonElement1 =
                jsonElement.isJsonObject() ? jsonElement.getAsJsonObject().get("name") : null;
        return jsonElement1 != null && jsonElement1.isJsonPrimitive()
                ? jsonElement1.getAsString()
                : null;
    }

    @Override
    public String currentServer() {
        try {
            ServerData serverData = Minecraft.getInstance().getCurrentServer();
            if (serverData != null && serverData.ip != null) {
                return serverData.ip;
            }
        } catch (Throwable throwable) {
        }

        return "";
    }

    private static List<String> assetIds(String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        JsonElement jsonElement = root().get(string);
        if (jsonElement != null && jsonElement.isJsonArray()) {
            for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                if (jsonElement1.isJsonObject() && jsonElement1.getAsJsonObject().has("id")) {
                    arrayList.add(jsonElement1.getAsJsonObject().get("id").getAsString());
                }
            }
        }

        return arrayList;
    }

    @Override
    public List<String> customSkins() {
        List<String> list = assetIds("__customSkins");

        try (Stream<Path> stream = Files.list(ConfigFiles.skinsDir())) {
            stream.filter(
                            path ->
                                    path.getFileName()
                                            .toString()
                                            .toLowerCase(Locale.ROOT)
                                            .endsWith(".png"))
                    .sorted()
                    .forEach(
                            path -> {
                                String string = String.valueOf(String.valueOf(path.getFileName()));
                                list.add("file:" + string);
                            });
        } catch (Exception exception) {
        }

        return list;
    }

    @Override
    public String addCustomSkin(Path path) throws Exception {
        byte[] b = Files.readAllBytes(path);
        if (b.length > 2097152) {
            throw new IllegalArgumentException("That file is too big for a skin");
        } else {
            int[] i = SkinChanger.pngSize(b);
            if (i == null) {
                throw new IllegalArgumentException("That isn't a PNG image");
            } else if (i[0] == 64 && (i[1] == 64 || i[1] == 32)) {
                String string4 = String.valueOf(System.currentTimeMillis());
                String string = "custom_" + string4;
                String string1 =
                        path.getFileName().toString().replaceAll("\\.[^.]+$", "").replace('_', ' ');
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("id", string);
                jsonObject.addProperty("name", string1);
                String string6 = "url";
                String string5 = String.valueOf(Base64.getEncoder().encodeToString(b));
                jsonObject.addProperty(string6, "data:image/png;base64," + string5);
                jsonObject.addProperty("category", "Custom");
                ClarityConfig.mutate(
                        jsonObject2 -> {
                            JsonElement jsonElement = jsonObject2.get("__customSkins");
                            JsonArray jsonArray =
                                    jsonElement != null && jsonElement.isJsonArray()
                                            ? jsonElement.getAsJsonArray()
                                            : new JsonArray();
                            jsonArray.add(jsonObject);
                            jsonObject2.add("__customSkins", jsonArray);
                        });
                return string;
            } else {
                int j = i[0];
                String string3 = String.valueOf(i[1]);
                String string2 = String.valueOf(j);
                throw new IllegalArgumentException(
                        "Skins must be 64x64 or 64x32 (that one is " + string2 + "x" + string3 + ")");
            }
        }
    }

    @Override
    public String assetName(String string) {
        if (string == null) {
            return null;
        }

        if (string.startsWith("file:")) {
            return string.substring(5).replaceAll("(?i)\\.png$", "");
        }

        for (String string1 : new String[] {"__customSkins", "__customCapes"}) {
            JsonElement jsonElement = root().get(string1);
            if (jsonElement != null && jsonElement.isJsonArray()) {
                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonObject()
                            && jsonElement1.getAsJsonObject().has("id")
                            && string.equals(
                                    jsonElement1.getAsJsonObject().get("id").getAsString())
                            && jsonElement1.getAsJsonObject().has("name")) {
                        return jsonElement1.getAsJsonObject().get("name").getAsString();
                    }
                }
            }
        }

        return null;
    }

    @Override
    public List<String> customCapes() {
        return assetIds("__customCapes");
    }

    @Override
    public String exportProfile(String string) throws Exception {
        JsonObject jsonObject = peek(root(), "__profiles");
        JsonObject jsonObject1 = jsonObject == null ? null : peek(jsonObject, string);
        if (jsonObject1 == null) {
            String string1 = String.valueOf(string);
            throw new IllegalArgumentException("No profile called " + string1);
        } else {
            return ConfigFiles.export(string, jsonObject1).getFileName().toString();
        }
    }

    @Override
    public String importProfile(Path path, boolean bl) {
        ConfigFiles.Imported imported = ConfigFiles.read(path);
        JsonObject jsonObject = peek(root(), "__profiles");
        String string = imported.name();
        boolean bl1 =
                jsonObject != null
                        && jsonObject.get(string) != null
                        && jsonObject.get(string).equals(imported.snapshot());
        if (!bl1) {
            string =
                    ConfigFiles.uniqueName(
                            jsonObject == null ? Set.of() : jsonObject.keySet(), string);
        }

        String string1 = string;
        if (!bl1) {
            ClarityConfig.mutate(
                    jsonObject1 -> obj(jsonObject1, "__profiles").add(string1, imported.snapshot()));
        }

        if (bl) {
            this.loadProfile(string1);
        }

        this.filesAt = 0L;
        return string1;
    }

    @Override
    public List configFiles() {
        long l = System.currentTimeMillis();
        if (l - this.filesAt > 1500L) {
            this.filesCache = ConfigFiles.list();
            this.filesAt = l;
        }

        return this.filesCache;
    }

    @Override
    public void openConfigFolder(Consumer<Boolean> consumer) {
        ConfigFiles.openFolder(consumer);
    }

    @Override
    public String configFolderPath() {
        return ConfigFiles.dir().toAbsolutePath().normalize().toString();
    }

    @Override
    public void setClipboard(String string) {
        try {
            Minecraft.getInstance().keyboardHandler.setClipboard(string);
        } catch (Throwable throwable) {
        }
    }

    @Override
    public boolean pickConfigFile(Consumer<Path> consumer) {
        return ConfigFiles.pickFile(consumer);
    }

    @Override
    public boolean webMode() {
        return ClarityConfig.webGuiActive();
    }

    @Override
    public void switchToWebGui() {
        this.setGui("GUI", "Web");
        ClarityConfig.flushSync();
        this.openWebGui();
    }

    @Override
    public void openWebGui() {
        if (this.webMode()) {
            try {
                ClarityServer.sync();
            } catch (Throwable throwable) {
            }

            ConfigFiles.openUrl("http://localhost:7420/");
        }
    }

    @Override
    public String clipboard() {
        try {
            return Minecraft.getInstance().keyboardHandler.getClipboard();
        } catch (Throwable throwable) {
            return "";
        }
    }
}
