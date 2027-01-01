package dev.clarity.friends.online;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import dev.clarity.clickgui.GuiData;
import dev.clarity.config.ClarityConfig;
import dev.clarity.config.ConfigSchema;
import dev.clarity.config.LegacyConfigMigration;
import dev.clarity.friends.FriendManager;
import dev.clarity.modules.ModuleRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class CloudConfigs {
    public static final List<String> VISIBILITIES = List.of("Private", "Unlisted", "Public");
    public static final List<String> SORTS = List.of("Most Liked", "Most Downloaded", "Newest", "Name");
    public static final List<String> SCOPES = List.of("Everyone", "Liked By Me");
    public static final CloudConfigs.View MINE = new CloudConfigs.View();
    public static final CloudConfigs.View BROWSE = new CloudConfigs.View();
    public static volatile String query = "";
    public static volatile String sort = "Most Liked";
    public static volatile String scope = "Everyone";
    public static volatile String author = "";
    private static final AtomicInteger reqIds = new AtomicInteger();
    private static final Map<Integer, CompletableFuture> pending = new ConcurrentHashMap<>();
    private static final AtomicLong revision = new AtomicLong();
    private static final Gson GSON = new Gson();
    private static final String BACKUP = "Before cloud load";
    private static Map<String, String> links;

    private CloudConfigs() {}

    public static long revision() {
        return revision.get();
    }

    public static boolean available() {
        return PresenceClient.serverHas("configs");
    }

    public static String unavailableReason() {
        if (!FriendManager.bool("Online Features")) {
            return "Online features are off";
        } else if (PresenceClient.state() != PresenceClient.State.CONNECTED) {
            return "Not connected to Clarity";
        } else {
            return available() ? null : "The Clarity server is out of date (redeploy it, see VPS_SETUP.md section 7)";
        }
    }

    private static CompletableFuture<JsonObject> request(String string, JsonObject jsonObject) {
        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("t", string);
        int i = reqIds.incrementAndGet();
        jsonObject1.addProperty("req", i);
        if (jsonObject != null) {
            for (var entry : jsonObject.entrySet()) {
                jsonObject1.add((String) entry.getKey(), (JsonElement) entry.getValue());
            }
        }

        if (!available()) {
            JsonObject jsonObject2 = new JsonObject();
            jsonObject2.addProperty("error", unavailableReason());
            return CompletableFuture.completedFuture(jsonObject2);
        } else {
            CompletableFuture<JsonObject> completableFuture = new CompletableFuture<>();
            pending.put(i, completableFuture);
            PresenceClient.sendRaw(jsonObject1);
            return completableFuture
                    .completeOnTimeout(timeout(), 20L, TimeUnit.SECONDS)
                    .whenComplete((jsonObject3, throwable) -> pending.remove(i));
        }
    }

    private static JsonObject timeout() {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("error", "the server didn't answer");
        return jsonObject;
    }

    static void onResult(JsonObject jsonObject) {
        int i;
        try {
            i = jsonObject.get("req").getAsInt();
        } catch (Exception exception) {
            return;
        }

        CompletableFuture<JsonObject> completableFuture = (CompletableFuture) pending.remove(i);
        if (completableFuture != null) {
            completableFuture.complete(jsonObject);
        }
    }

    static void onDisconnect() {
        for (CompletableFuture<JsonObject> completableFuture : pending.values()) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("error", "disconnected");
            completableFuture.complete(jsonObject);
        }

        pending.clear();
    }

    private static void onMain(Runnable runnable) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            runnable.run();
        } else {
            minecraft.execute(
                    () -> {
                        try {
                            runnable.run();
                        } catch (Throwable throwable) {
                        }
                    });
        }
    }

    private static String error(JsonObject jsonObject) {
        return jsonObject.has("error") && !jsonObject.get("error").isJsonNull()
                ? capital(jsonObject.get("error").getAsString())
                : null;
    }

    private static String capital(String string) {
        String string3;
        if (string.isEmpty()) {
            string3 = string;
        } else {
            char c = Character.toUpperCase(string.charAt(0));
            String string2 = String.valueOf(string.substring(1));
            String string1 = String.valueOf(c);
            string3 = string1 + string2;
        }

        return string3;
    }

    public static void refreshMine() {
        MINE.loading = true;
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("scope", "mine");
        jsonObject.addProperty("sort", "new");
        request("cfg_list", jsonObject)
                .thenAccept(
                        jsonObject1 ->
                                onMain(
                                        () -> {
                                            MINE.loading = false;
                                            String string = error(jsonObject1);
                                            MINE.error = string;
                                            if (string == null) {
                                                MINE.items = parseList(jsonObject1);
                                                MINE.total = jsonObject1.get("total").getAsInt();
                                                MINE.loadedAt = System.currentTimeMillis();
                                            }

                                            revision.incrementAndGet();
                                        }));
    }

    public static void refreshBrowse(boolean bl) {
        if (!bl || !BROWSE.loading && BROWSE.hasMore()) {
            int i = bl ? BROWSE.page + 1 : 0;
            BROWSE.loading = true;
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("scope", "Liked By Me".equals(scope) ? "liked" : "public");
            String string4 = "sort";

            jsonObject.addProperty(
                    string4,
                    switch (sort) {
                        case "Most Downloaded" ->
                                "downloads";
                        case "Newest" ->
                                "new";
                        case "Name" ->
                                "name";
                        default -> "likes";
                    });
            jsonObject.addProperty("q", query);
            jsonObject.addProperty("author", author);
            jsonObject.addProperty("page", i);
            String string2 = query;
            String string3 = sort;
            String string = scope;
            String string1 = author;
            request("cfg_list", jsonObject)
                    .thenAccept(
                            jsonObject1 ->
                                    onMain(
                                            () -> {
                                                if (string2.equals(query)
                                                        && string3.equals(sort)
                                                        && string.equals(scope)
                                                        && string1.equals(author)) {
                                                    BROWSE.loading = false;
                                                    String string13 = error(jsonObject1);
                                                    BROWSE.error = string13;
                                                    if (string13 == null) {
                                                        List<CloudConfigs.Meta> list = parseList(jsonObject1);
                                                        if (bl) {
                                                            ArrayList<CloudConfigs.Meta> arrayList =
                                                                    new ArrayList<>(BROWSE.items);
                                                            arrayList.addAll(list);
                                                            BROWSE.items = arrayList;
                                                        } else {
                                                            BROWSE.items = list;
                                                        }

                                                        BROWSE.total =
                                                                jsonObject1
                                                                        .get("total")
                                                                        .getAsInt();
                                                        BROWSE.page = i;
                                                        BROWSE.loadedAt =
                                                                System.currentTimeMillis();
                                                    }

                                                    revision.incrementAndGet();
                                                }
                                            }));
        }
    }

    private static List<CloudConfigs.Meta> parseList(JsonObject jsonObject) {
        ArrayList<CloudConfigs.Meta> arrayList = new ArrayList<>();
        if (jsonObject.has("items") && jsonObject.get("items").isJsonArray()) {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray("items")) {
                CloudConfigs.Meta meta = parseMeta(jsonElement);
                if (meta != null) {
                    arrayList.add(meta);
                }
            }
        }

        return arrayList;
    }

    private static CloudConfigs.Meta parseMeta(JsonElement jsonElement) {
        if (jsonElement != null && jsonElement.isJsonObject()) {
            JsonObject jsonObject = jsonElement.getAsJsonObject();

            try {
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("owner");
                return new CloudConfigs.Meta(
                        s(jsonObject, "id"),
                        s(jsonObject, "name"),
                        s(jsonObject, "description"),
                        s(jsonObject, "server"),
                        s(jsonObject, "visibility"),
                        s(jsonObject1, "uuid"),
                        s(jsonObject1, "name"),
                        l(jsonObject, "created"),
                        l(jsonObject, "updated"),
                        (int) l(jsonObject, "size"),
                        (int) l(jsonObject, "modules"),
                        (int) l(jsonObject, "enabled"),
                        (int) l(jsonObject, "likes"),
                        b(jsonObject, "liked"),
                        (int) l(jsonObject, "downloads"),
                        b(jsonObject, "mine"));
            } catch (Exception exception) {
                return null;
            }
        } else {
            return null;
        }
    }

    private static String s(JsonObject jsonObject, String string) {
        return jsonObject != null && jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : "";
    }

    private static long l(JsonObject jsonObject, String string) {
        try {
            return jsonObject.get(string).getAsLong();
        } catch (Exception exception) {
            return 0L;
        }
    }

    private static boolean b(JsonObject jsonObject, String string) {
        try {
            return jsonObject.get(string).getAsBoolean();
        } catch (Exception exception) {
            return false;
        }
    }

    private static void replace(CloudConfigs.Meta meta) {
        if (meta != null) {
            for (CloudConfigs.View view : new CloudConfigs.View[] {MINE, BROWSE}) {
                ArrayList<CloudConfigs.Meta> arrayList = new ArrayList<>(view.items);

                for (int i = 0; i < arrayList.size(); i++) {
                    if (((CloudConfigs.Meta) arrayList.get(i)).id().equals(meta.id())) {
                        arrayList.set(i, meta);
                    }
                }

                view.items = arrayList;
            }

            revision.incrementAndGet();
        }
    }

    private static void drop(String string) {
        for (CloudConfigs.View view : new CloudConfigs.View[] {MINE, BROWSE}) {
            ArrayList<CloudConfigs.Meta> arrayList = new ArrayList<>(view.items);
            if (arrayList.removeIf(meta -> meta.id().equals(string))) {
                view.items = arrayList;
                view.total = Math.max(0, view.total - 1);
            }
        }

        revision.incrementAndGet();
    }

    public static JsonObject currentSnapshot() {
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

        try {
            linkedHashSet.addAll(GuiData.get().modules.keySet());
        } catch (Throwable throwable) {
        }

        return ConfigSchema.snapshot(ClarityConfig.getCurrent(), linkedHashSet);
    }

    public static JsonObject profileSnapshot(String string) {
        JsonElement jsonElement = ClarityConfig.getCurrent().get("__profiles");
        if (jsonElement != null && jsonElement.isJsonObject()) {
            JsonElement jsonElement1 = jsonElement.getAsJsonObject().get(string);
            return jsonElement1 != null && jsonElement1.isJsonObject()
                    ? jsonElement1.getAsJsonObject().deepCopy()
                    : null;
        } else {
            return null;
        }
    }

    public static void upload(
            String string,
            String string1,
            String string2,
            String string3,
            JsonObject jsonObject,
            String string4,
            String string5,
            Consumer<CloudConfigs.Result> consumer) {
        if (jsonObject == null) {
            consumer.accept(CloudConfigs.Result.fail("Nothing to upload"));
        } else {
            jsonObject = jsonObject.deepCopy();
            ConfigSchema.stripSecrets(jsonObject);
            JsonObject jsonObject1 = new JsonObject();
            if (string5 != null) {
                jsonObject1.addProperty("id", string5);
            }

            if (string != null) {
                jsonObject1.addProperty("name", string);
            }

            if (string1 != null) {
                jsonObject1.addProperty("description", string1);
            }

            if (string3 != null) {
                jsonObject1.addProperty("server", string3);
            }

            if (string2 != null) {
                jsonObject1.addProperty("visibility", string2.toLowerCase(Locale.ROOT));
            }

            jsonObject1.add("data", jsonObject);
            request("cfg_put", jsonObject1)
                    .thenAccept(
                            jsonObject2 ->
                                    onMain(
                                            () -> {
                                                String string10 = error(jsonObject2);
                                                if (string10 != null) {
                                                    consumer.accept(
                                                            CloudConfigs.Result.fail(string10));
                                                } else {
                                                    CloudConfigs.Meta meta =
                                                            parseMeta(jsonObject2.get("meta"));
                                                    if (meta != null
                                                            && string4 != null
                                                            && !string4.isEmpty()) {
                                                        link(string4, meta.id());
                                                    }

                                                    refreshMine();
                                                    if (meta != null
                                                            && "public".equals(meta.visibility())) {
                                                        refreshBrowse(false);
                                                    }

                                                    String string15;
                                                    if (string5 != null) {
                                                        String string11 =
                                                                String.valueOf(
                                                                        meta == null
                                                                                ? "config"
                                                                                : meta.name());
                                                        string15 = "Updated " + string11;
                                                    } else {
                                                        string15 =
                                                                meta == null
                                                                        ? "config"
                                                                        : meta.name();
                                                        String string16;
                                                        if (meta == null) {
                                                            string16 = "";
                                                        } else {
                                                            String string12 =
                                                                    String.valueOf(meta.id());
                                                            string16 = " · code " + string12;
                                                        }

                                                        String string14 = String.valueOf(string16);
                                                        String string13 = String.valueOf(string15);
                                                        string15 = "Uploaded " + string13 + string14;
                                                    }

                                                    consumer.accept(
                                                            CloudConfigs.Result.ok(string15, meta));
                                                }
                                            }));
        }
    }

    public static void setVisibility(CloudConfigs.Meta meta, String string, Consumer<CloudConfigs.Result> consumer) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("id", meta.id());
        jsonObject.addProperty("visibility", string.toLowerCase(Locale.ROOT));
        String string3 = meta.name();
        String string2 = String.valueOf(string.toLowerCase(Locale.ROOT));
        String string1 = String.valueOf(string3);
        edit(jsonObject, consumer, string1 + " is now " + string2);
    }

    public static void rename(
            CloudConfigs.Meta meta,
            String string,
            String string1,
            String string2,
            Consumer<CloudConfigs.Result> consumer) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("id", meta.id());
        if (string != null) {
            jsonObject.addProperty("name", string);
        }

        if (string1 != null) {
            jsonObject.addProperty("description", string1);
        }

        if (string2 != null) {
            jsonObject.addProperty("server", string2);
        }

        edit(jsonObject, consumer, "Saved");
    }

    private static void edit(JsonObject jsonObject, Consumer<CloudConfigs.Result> consumer, String string) {
        request("cfg_edit", jsonObject)
                .thenAccept(
                        jsonObject1 ->
                                onMain(
                                        () -> {
                                            String string3 = error(jsonObject1);
                                            if (string3 != null) {
                                                consumer.accept(CloudConfigs.Result.fail(string3));
                                            } else {
                                                CloudConfigs.Meta meta =
                                                        parseMeta(jsonObject1.get("meta"));
                                                replace(meta);
                                                refreshBrowse(false);
                                                consumer.accept(
                                                        CloudConfigs.Result.ok(string, meta));
                                            }
                                        }));
    }

    public static void like(CloudConfigs.Meta meta, boolean bl, Consumer<CloudConfigs.Result> consumer) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("id", meta.id());
        jsonObject.addProperty("like", bl);
        replace(
                new CloudConfigs.Meta(
                        meta.id(),
                        meta.name(),
                        meta.description(),
                        meta.server(),
                        meta.visibility(),
                        meta.ownerUuid(),
                        meta.ownerName(),
                        meta.created(),
                        meta.updated(),
                        meta.size(),
                        meta.modules(),
                        meta.enabled(),
                        Math.max(
                                0,
                                meta.likes()
                                        + (bl && !meta.liked() ? 1 : 0)
                                        - (!bl && meta.liked() ? 1 : 0)),
                        bl,
                        meta.downloads(),
                        meta.mine()));
        request("cfg_like", jsonObject)
                .thenAccept(
                        jsonObject1 ->
                                onMain(
                                        () -> {
                                            String string = error(jsonObject1);
                                            if (string != null) {
                                                replace(meta);
                                                consumer.accept(CloudConfigs.Result.fail(string));
                                            } else {
                                                CloudConfigs.Meta meta3 =
                                                        parseMeta(jsonObject1.get("meta"));
                                                replace(meta3);
                                                String string3;
                                                if (bl) {
                                                    String string1 = String.valueOf(meta.name());
                                                    string3 = "Liked " + string1;
                                                } else {
                                                    String string2 = String.valueOf(meta.name());
                                                    string3 = "Unliked " + string2;
                                                }

                                                consumer.accept(
                                                        CloudConfigs.Result.ok(string3, meta3));
                                            }
                                        }));
    }

    public static void delete(CloudConfigs.Meta meta, Consumer<CloudConfigs.Result> consumer) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("id", meta.id());
        request("cfg_delete", jsonObject)
                .thenAccept(
                        jsonObject1 ->
                                onMain(
                                        () -> {
                                            String string = error(jsonObject1);
                                            if (string != null) {
                                                consumer.accept(CloudConfigs.Result.fail(string));
                                            } else {
                                                drop(meta.id());
                                                unlinkId(meta.id());
                                                String string1 = String.valueOf(meta.name());
                                                consumer.accept(
                                                        CloudConfigs.Result.ok(
                                                                "Deleted " + string1, null));
                                            }
                                        }));
    }

    public static void load(String string, boolean bl, Consumer<CloudConfigs.Result> consumer) {
        String string1 =
                string == null
                        ? ""
                        : string.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (string1.isEmpty()) {
            consumer.accept(CloudConfigs.Result.fail("Type a config code"));
        } else {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("id", string1);
            request("cfg_get", jsonObject)
                    .thenAccept(
                            jsonObject1 ->
                                    onMain(
                                            () -> {
                                                String string2 = error(jsonObject1);
                                                if (string2 != null) {
                                                    consumer.accept(
                                                            CloudConfigs.Result.fail(string2));
                                                } else {
                                                    CloudConfigs.Meta meta =
                                                            parseMeta(jsonObject1.get("meta"));
                                                    if (meta != null
                                                            && jsonObject1.has("data")
                                                            && jsonObject1
                                                                    .get("data")
                                                                    .isJsonObject()) {
                                                        replace(meta);
                                                        JsonObject jsonObject3 =
                                                                jsonObject1.getAsJsonObject(
                                                                        "data");

                                                        String string3;
                                                        try {
                                                            string3 =
                                                                    importSnapshot(
                                                                            meta, jsonObject3, bl);
                                                        } catch (Exception exception) {
                                                            String string4 =
                                                                    String.valueOf(
                                                                            exception.getMessage());
                                                            consumer.accept(
                                                                    CloudConfigs.Result.fail(
                                                                            "Couldn't load it: " + string4));
                                                            return;
                                                        }

                                                        String string7 =
                                                                bl ? "Loaded " : "Saved as profile ";
                                                        String string6 = String.valueOf(string3);
                                                        String string5 = String.valueOf(string7);
                                                        consumer.accept(
                                                                CloudConfigs.Result.ok(
                                                                        string5 + string6, meta));
                                                    } else {
                                                        consumer.accept(
                                                                CloudConfigs.Result.fail(
                                                                        "Broken config"));
                                                    }
                                                }
                                            }));
        }
    }

    private static String importSnapshot(
            CloudConfigs.Meta meta, JsonObject jsonObject, boolean bl) {
        JsonObject jsonObject1 = jsonObject.deepCopy();
        LegacyConfigMigration.migrateChinaHat(jsonObject1, false);
        ConfigSchema.normalizeSnapshot(jsonObject1);
        JsonObject jsonObject2 = ClarityConfig.getCurrent();
        JsonElement jsonElement = jsonObject2.get("__profiles");
        HashSet hashSet =
                jsonElement != null && jsonElement.isJsonObject()
                        ? new HashSet<>(jsonElement.getAsJsonObject().keySet())
                        : new HashSet<>();
        String string = null;

        for (var entry : links().entrySet()) {
            if (((String) entry.getValue()).equals(meta.id()) && hashSet.contains(entry.getKey())) {
                string = (String) entry.getKey();
                break;
            }
        }

        if (string == null) {
            String string7;
            if (meta.mine()) {
                string7 = meta.name();
            } else {
                String string2 = String.valueOf(meta.ownerName());
                String string1 = String.valueOf(meta.name());
                string7 = string1 + " (" + string2 + ")";
            }

            String string5 = string7;
            string = string5;

            for (int i = 2; hashSet.contains(string); i++) {
                String string4 = String.valueOf(i);
                String string3 = String.valueOf(string5);
                string = string3 + " (" + string4 + ")";
            }
        }

        if (bl && FriendManager.bool("Backup Before Loading")) {
            JsonObject jsonObject3 = currentSnapshot();
            ClarityConfig.mutate(
                    jsonObject5 -> obj(jsonObject5, "__profiles").add("Before cloud load", jsonObject3));
        }

        String string6 = string;
        ClarityConfig.mutate(jsonObject5 -> obj(jsonObject5, "__profiles").add(string6, jsonObject1));
        if (meta.mine()) {
            link(string6, meta.id());
        }

        if (bl) {
            ClarityConfig.applyProfileSnapshot(jsonObject1);
            ClarityConfig.setActiveProfile(string6);
            ClarityConfig.mutate(jsonObject4 -> {});

            try {
                ModuleRegistry.syncFromConfig();
            } catch (Throwable throwable) {
            }
        }

        return string6;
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

    private static Path linksFile() {
        return FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("cloud.json");
    }

    public static synchronized Map<String, String> links() {
        if (links == null) {
            links = new LinkedHashMap<>();

            try {
                Path path = linksFile();
                if (Files.exists(path)) {
                    JsonObject jsonObject =
                            JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                                    .getAsJsonObject();
                    if (jsonObject.has("links")) {
                        for (var entry : jsonObject.getAsJsonObject("links").entrySet()) {
                            links.put(
                                    (String) entry.getKey(),
                                    ((JsonElement) entry.getValue()).getAsString());
                        }
                    }
                }
            } catch (Throwable throwable) {
            }
        }

        return links;
    }

    public static String linkOf(String string) {
        return string == null ? null : (String) links().get(string);
    }

    public static String profileFor(String string) {
        for (var entry : links().entrySet()) {
            if (((String) entry.getValue()).equals(string)) {
                return (String) entry.getKey();
            }
        }

        return null;
    }

    public static synchronized void link(String string, String string1) {
        links().entrySet().removeIf(entry -> ((String) entry.getValue()).equals(string1));
        links().put(string, string1);
        saveLinks();
    }

    public static synchronized void unlinkProfile(String string) {
        if (links().remove(string) != null) {
            saveLinks();
        }
    }

    private static synchronized void unlinkId(String string) {
        if (links().entrySet().removeIf(entry -> ((String) entry.getValue()).equals(string))) {
            saveLinks();
        }
    }

    private static synchronized void saveLinks() {
        try {
            JsonObject jsonObject = new JsonObject();
            JsonObject jsonObject1 = new JsonObject();

            for (var entry : links.entrySet()) {
                jsonObject1.addProperty((String) entry.getKey(), (String) entry.getValue());
            }

            jsonObject.add("links", jsonObject1);
            Path path = linksFile();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(jsonObject), StandardCharsets.UTF_8);
        } catch (Throwable throwable) {
        }

        revision.incrementAndGet();
    }

    public static void onProfileSaved(String string) {
        try {
            String string1 = linkOf(string);
            if (string1 == null || !available() || !FriendManager.bool("Auto Sync Linked Profiles")) {
                return;
            }

            JsonObject jsonObject = profileSnapshot(string);
            if (jsonObject == null) {
                return;
            }

            upload(
                    null,
                    null,
                    null,
                    null,
                    jsonObject,
                    string,
                    string1,
                    result -> {
                        if (result.error() != null
                                && result.error().toLowerCase(Locale.ROOT).contains("no longer exists")) {
                            unlinkProfile(string);
                        }
                    });
        } catch (Throwable throwable) {
        }
    }

    public static void onProfileDeleted(String string) {
        try {
            unlinkProfile(string);
        } catch (Throwable throwable) {
        }
    }

    public record Meta(
            String id,
            String name,
            String description,
            String server,
            String visibility,
            String ownerUuid,
            String ownerName,
            long created,
            long updated,
            int size,
            int modules,
            int enabled,
            int likes,
            boolean liked,
            int downloads,
            boolean mine) {
        public String visibilityLabel() {
            return switch (this.visibility) {
                case "public" ->
                        "Public";
                case "unlisted" ->
                        "Unlisted";
                default -> "Private";
            };
        }

    }

    public record Result(String error, String message, CloudConfigs.Meta meta) {
        static CloudConfigs.Result ok(String string, CloudConfigs.Meta meta) {
            return new CloudConfigs.Result(null, string, meta);
        }

        static CloudConfigs.Result fail(String string) {
            return new CloudConfigs.Result(string, null, null);
        }
    }

    public static final class View {
        public volatile List<CloudConfigs.Meta> items = List.of();
        public volatile boolean loading;
        public volatile String error;
        public volatile int total;
        public volatile int page;
        public volatile long loadedAt;

        public boolean hasMore() {
            return this.items.size() < this.total;
        }
    }
}
