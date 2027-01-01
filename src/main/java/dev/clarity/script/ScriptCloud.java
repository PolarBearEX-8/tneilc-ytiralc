package dev.clarity.script;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.online.PresenceClient;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;

public final class ScriptCloud {
    public static final List<String> SORTS = List.of("Most Liked", "Most Downloaded", "Newest", "Name");
    public static final List<String> VISIBILITIES = List.of("Public", "Unlisted", "Private");
    public static final ScriptCloud.View BROWSE = new ScriptCloud.View();
    public static String query = "";
    public static String sort = "Most Liked";
    public static String scope = "Everyone";
    public static String author = "";
    private static final AtomicInteger IDS = new AtomicInteger();
    private static final Map<Integer, CompletableFuture> WAITING = new ConcurrentHashMap<>();
    private static final Map<String, ScriptCloud.Meta> LATEST = new HashMap<>();
    private static final Set<String> BLOCKED = new TreeSet<>();
    private static long checked;

    private ScriptCloud() {}

    public static boolean available() {
        return PresenceClient.serverHas("scripts");
    }

    public static String why() {
        if (available()) {
            return null;
        } else if (!FriendManager.bool("Online Features")) {
            return "Online features are off";
        } else {
            return PresenceClient.state() == PresenceClient.State.CONNECTED ? "Sharing scripts is not turned on yet" : "Not connected to Clarity";
        }
    }

    private static JsonObject fail(String string) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("error", string);
        return jsonObject;
    }

    private static CompletableFuture<JsonObject> ask(String string, JsonObject jsonObject) {
        String string1 = why();
        if (string1 != null) {
            return CompletableFuture.completedFuture(fail(string1));
        }

        int i = IDS.incrementAndGet();
        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("t", string);
        jsonObject1.addProperty("req", i);

        for (var entry : jsonObject.entrySet()) {
            jsonObject1.add((String) entry.getKey(), (JsonElement) entry.getValue());
        }

        CompletableFuture<JsonObject> completableFuture = new CompletableFuture<>();
        WAITING.put(i, completableFuture);
        PresenceClient.sendRaw(jsonObject1);
        return completableFuture
                .completeOnTimeout(fail("The server did not answer"), 20L, TimeUnit.SECONDS)
                .whenComplete((jsonObject2, throwable) -> WAITING.remove(i));
    }

    public static void onResult(JsonObject jsonObject) {
        try {
            CompletableFuture<JsonObject> completableFuture =
                    (CompletableFuture) WAITING.remove(jsonObject.get("req").getAsInt());
            if (completableFuture != null) {
                completableFuture.complete(jsonObject);
            }
        } catch (RuntimeException runtimeException) {
        }
    }

    public static void onDisconnect() {
        for (CompletableFuture<JsonObject> completableFuture : WAITING.values()) {
            completableFuture.complete(fail("Not connected to Clarity"));
        }

        WAITING.clear();
    }

    public static void onBlocked(JsonObject jsonObject) {
        ArrayList<String> arrayList = new ArrayList<>();

        try {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray("hashes")) {
                String string = jsonElement.getAsString();
                if (string.matches("[0-9a-f]{64}")) {
                    arrayList.add(string);
                }
            }
        } catch (RuntimeException runtimeException) {
            return;
        }

        Minecraft.getInstance()
                .execute(
                        () -> {
                            if (BLOCKED.addAll(arrayList)) {
                                ScriptManager.block(arrayList);
                                JsonArray jsonArray = new JsonArray();
                                BLOCKED.forEach(jsonArray::add);
                                String string1 = jsonArray.toString();
                                ScriptManager.io(() -> ScriptManager.write(file(), string1));
                            }
                        });
    }

    private static Path file() {
        return ScriptManager.dir().resolve(".data").resolve(".blocked.json");
    }

    static void load() {
        try {
            if (!Files.isRegularFile(file())) {
                return;
            }

            for (JsonElement jsonElement :
                    JsonParser.parseString(Files.readString(file())).getAsJsonArray()) {
                BLOCKED.add(jsonElement.getAsString());
            }

            ScriptManager.block(BLOCKED);
        } catch (IOException | RuntimeException iOException) {
        }
    }

    private static void then(CompletableFuture<JsonObject> completableFuture, BiConsumer<JsonObject, String> biConsumer) {
        completableFuture.thenAccept(
                jsonObject ->
                        Minecraft.getInstance()
                                .execute(
                                        () -> {
                                            String string =
                                                    jsonObject.has("error")
                                                                    && !jsonObject
                                                                            .get("error")
                                                                            .isJsonNull()
                                                            ? jsonObject.get("error").getAsString()
                                                            : null;
                                            String string3;
                                            if (string != null && !string.isEmpty()) {
                                                char c = Character.toUpperCase(string.charAt(0));
                                                String string2 =
                                                        String.valueOf(string.substring(1));
                                                String string1 = String.valueOf(c);
                                                string3 = string1 + string2;
                                            } else {
                                                string3 = string;
                                            }

                                            biConsumer.accept(jsonObject, string3);
                                            ScriptManager.touch();
                                        }));
    }

    private static JsonObject body(Object... objects) {
        JsonObject jsonObject = new JsonObject();

        for (int b = 0; b < objects.length; b += 2) {
            Object object = objects[b + 1];
            if (object != null) {
                if (object instanceof Boolean boolean_) {
                    jsonObject.addProperty((String) objects[b], boolean_);
                } else if (object instanceof Number number) {
                    jsonObject.addProperty((String) objects[b], number);
                } else {
                    jsonObject.addProperty((String) objects[b], String.valueOf(object));
                }
            }
        }

        return jsonObject;
    }

    private static String s(JsonObject jsonObject, String string) {
        return jsonObject != null
                        && jsonObject.has(string)
                        && jsonObject.get(string).isJsonPrimitive()
                ? jsonObject.get(string).getAsString()
                : "";
    }

    private static int n(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && jsonObject.get(string).isJsonPrimitive()
                ? (int) jsonObject.get(string).getAsDouble()
                : 0;
    }

    private static boolean b(JsonObject jsonObject, String string) {
        return jsonObject.has(string)
                && jsonObject.get(string).isJsonPrimitive()
                && jsonObject.get(string).getAsBoolean();
    }

    private static List<String> l(JsonObject jsonObject, String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        if (jsonObject.has(string) && jsonObject.get(string).isJsonArray()) {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray(string)) {
                if (arrayList.size() < 20) {
                    arrayList.add(jsonElement.getAsString());
                }
            }
        }

        return arrayList;
    }

    private static ScriptCloud.Meta meta(JsonElement jsonElement) {
        if (jsonElement != null && jsonElement.isJsonObject()) {
            JsonObject jsonObject = jsonElement.getAsJsonObject();

            try {
                return new ScriptCloud.Meta(
                        s(jsonObject, "id"),
                        s(jsonObject, "name"),
                        s(jsonObject, "description"),
                        s(jsonObject, "visibility"),
                        s(jsonObject.getAsJsonObject("owner"), "name"),
                        jsonObject.get("updated").getAsLong(),
                        n(jsonObject, "size"),
                        n(jsonObject, "revision"),
                        s(jsonObject, "version"),
                        s(jsonObject, "minecraft"),
                        s(jsonObject, "hash"),
                        l(jsonObject, "permissions"),
                        l(jsonObject, "sites"),
                        l(jsonObject, "notes"),
                        n(jsonObject, "likes"),
                        b(jsonObject, "liked"),
                        n(jsonObject, "downloads"),
                        b(jsonObject, "mine"),
                        b(jsonObject, "hidden"),
                        n(jsonObject, "reports"),
                        l(jsonObject, "reasons"));
            } catch (RuntimeException runtimeException) {
                return null;
            }
        } else {
            return null;
        }
    }

    private static List<ScriptCloud.Meta> metas(JsonObject jsonObject) {
        ArrayList<ScriptCloud.Meta> arrayList = new ArrayList<>();
        if (jsonObject.has("items") && jsonObject.get("items").isJsonArray()) {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray("items")) {
                ScriptCloud.Meta meta = meta(jsonElement);
                if (meta != null) {
                    arrayList.add(meta);
                }
            }
        }

        return arrayList;
    }

    private static String sortKey() {
        return switch (sort) {
            case "Most Downloaded" ->
                    "downloads";
            case "Newest" ->
                    "new";
            case "Name" ->
                    "name";
            default -> "likes";
        };
    }

    public static void browse(boolean bl) {
        if (!bl || !BROWSE.loading && BROWSE.more()) {
            int i = bl ? BROWSE.page + 1 : 0;
            String string = query;
            String string1 = sort;
            String string2 = scope;
            String string3 = author;
            BROWSE.loading = true;

            String string4 =
                    switch (string2) {
                        case "Liked By Me" ->
                                "liked";
                        case "Shared By Me" ->
                                "mine";
                        case "Reported" ->
                                "reported";
                        default -> "public";
                    };
            then(
                    ask(
                            "scr_list",
                            body(
                                    "scope",
                                    string4,
                                    "sort",
                                    sortKey(),
                                    "q",
                                    string,
                                    "author",
                                    string3,
                                    "page",
                                    i)),
                    (jsonObject, string10) -> {
                        if (string.equals(query)
                                && string1.equals(sort)
                                && string2.equals(scope)
                                && string3.equals(author)) {
                            BROWSE.loading = false;
                            BROWSE.error = string10;
                            BROWSE.loadedAt = System.currentTimeMillis();
                            if (string10 == null) {
                                List<ScriptCloud.Meta> list = metas(jsonObject);
                                if (bl) {
                                    list.addAll(0, BROWSE.items);
                                }

                                BROWSE.items = list;
                                BROWSE.total =
                                        string4.equals("reported")
                                                ? list.size()
                                                : n(jsonObject, "total");
                                BROWSE.page = i;

                                for (ScriptCloud.Meta meta :
                                        (Iterable<ScriptCloud.Meta>) list) {
                                    LATEST.put(meta.id, meta);
                                }
                            }
                        }
                    });
        }
    }

    public static void check() {
        long l = System.currentTimeMillis();
        if (available() && l - checked >= 120000L) {
            checked = l;
            JsonArray jsonArray = new JsonArray();

            for (Script script : ScriptManager.all()) {
                if (!ScriptManager.info(script.id).cloud.isEmpty()) {
                    jsonArray.add(ScriptManager.info(script.id).cloud);
                }
            }

            if (!jsonArray.isEmpty()) {
                JsonObject jsonObject = new JsonObject();
                jsonObject.add("ids", jsonArray);
                then(
                        ask("scr_check", jsonObject),
                        (jsonObject1, string) -> {
                            if (string == null) {
                                for (ScriptCloud.Meta meta : metas(jsonObject1)) {
                                    LATEST.put(meta.id, meta);
                                }
                            }
                        });
            }
        }
    }

    public static ScriptCloud.Meta latest(String string) {
        return (ScriptCloud.Meta) LATEST.get(string);
    }

    public static boolean updatable(Script script) {
        ScriptManager.Info info = ScriptManager.info(script.id);
        ScriptCloud.Meta meta =
                !info.cloud.isEmpty() && !info.mine
                        ? (ScriptCloud.Meta) LATEST.get(info.cloud)
                        : null;
        return meta != null && meta.revision > info.revision;
    }

    private static void swap(ScriptCloud.Meta meta) {
        if (meta != null) {
            LATEST.put(meta.id, meta);
            ArrayList<ScriptCloud.Meta> arrayList = new ArrayList<>(BROWSE.items);
            arrayList.replaceAll(meta2 -> meta2.id.equals(meta.id) ? meta : meta2);
            BROWSE.items = arrayList;
        }
    }

    public static String code(String string) {
        return string == null ? "" : string.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    public static void open(String string, BiConsumer<ScriptCloud.Meta, String> biConsumer, Consumer<String> consumer) {
        then(
                ask("scr_get", body("id", code(string))),
                (jsonObject, string1) -> {
                    if (string1 != null) {
                        consumer.accept(string1);
                    } else {
                        ScriptCloud.Meta meta = meta(jsonObject.get("meta"));
                        String string2 = s(jsonObject, "source");
                        if (meta != null && ScriptManager.hash(string2).equals(meta.hash)) {
                            swap(meta);
                            biConsumer.accept(meta, string2);
                        } else {
                            consumer.accept("The script does not match what was published");
                        }
                    }
                });
    }

    public static Script installed(String string) {
        for (Script script : ScriptManager.all()) {
            if (ScriptManager.info(script.id).cloud.equals(string)) {
                return script;
            }
        }

        return null;
    }

    public static void install(ScriptCloud.Meta meta, String string, Consumer<String> consumer) {
        Script script;
        try {
            script = ScriptManager.install(meta, string);
        } catch (IOException iOException) {
            consumer.accept(iOException.getMessage());
            return;
        }

        consumer.accept(null);
        then(
                ask("scr_installed", body("id", meta.id)),
                (jsonObject, string1) -> {
                    if (string1 == null) {
                        swap(meta(jsonObject.get("meta")));
                    }
                });
        ScriptManager.reload(script);
    }

    public static void publish(
            Script script, String string, String string1, String string2, BiConsumer<ScriptCloud.Meta, String> biConsumer) {
        if (Pattern.compile("\\b(image|model)\\s*\\.\\s*load\\b").matcher(script.source).find()) {
            biConsumer.accept(null, "Scripts that load image or model files cannot be shared yet");
        } else {
            ScriptManager.Info info = ScriptManager.info(script.id);
            String string3 = info.mine && !info.cloud.isEmpty() ? info.cloud : null;
            String string4 = script.source;
            then(
                    ask(
                            "scr_put",
                            body(
                                    "id",
                                    string3,
                                    "name",
                                    string,
                                    "description",
                                    string1,
                                    "visibility",
                                    string2.toLowerCase(Locale.ROOT),
                                    "source",
                                    string4,
                                    "minecraft",
                                    SharedConstants.getCurrentVersion().name())),
                    (jsonObject, string6) -> {
                        if (string6 != null) {
                            if (string3 != null && string6.contains("not online anymore")) {
                                info.cloud = "";
                                info.mine = false;
                                ScriptManager.saveInfo();
                            }

                            biConsumer.accept(null, string6);
                        } else {
                            ScriptCloud.Meta meta = meta(jsonObject.get("meta"));
                            info.cloud = meta.id;
                            info.mine = true;
                            info.author = meta.ownerName;
                            info.revision = meta.revision;
                            info.hash = meta.hash;
                            ScriptManager.saveInfo();
                            swap(meta);
                            browse(false);
                            biConsumer.accept(meta, null);
                        }
                    });
        }
    }

    public static void like(ScriptCloud.Meta meta, Consumer<String> consumer) {
        then(
                ask("scr_like", body("id", meta.id, "like", !meta.liked)),
                (jsonObject, string) -> {
                    if (string == null) {
                        swap(meta(jsonObject.get("meta")));
                    } else {
                        consumer.accept(string);
                    }
                });
    }

    public static void visibility(ScriptCloud.Meta meta, String string, Consumer<String> consumer) {
        then(
                ask("scr_edit", body("id", meta.id, "visibility", string.toLowerCase(Locale.ROOT))),
                (jsonObject, string2) -> {
                    if (string2 == null) {
                        swap(meta(jsonObject.get("meta")));
                    }

                    String string5;
                    if (string2 == null) {
                        string5 = meta.name;
                        String string4 = String.valueOf(string.toLowerCase(Locale.ROOT));
                        String string3 = String.valueOf(string5);
                        string5 = string3 + " is now " + string4;
                    } else {
                        string5 = string2;
                    }

                    consumer.accept(string5);
                });
    }

    public static void report(ScriptCloud.Meta meta, String string, Consumer<String> consumer) {
        then(
                ask("scr_report", body("id", meta.id, "reason", string)),
                (jsonObject, string1) -> consumer.accept(string1 == null ? "Thanks. A moderator will look at it" : string1));
    }

    public static void clear(ScriptCloud.Meta meta, Consumer<String> consumer) {
        then(
                ask("scr_clear", body("id", meta.id)),
                (jsonObject, string) -> {
                    browse(false);
                    String string2;
                    if (string == null) {
                        String string1 = String.valueOf(meta.name);
                        string2 = string1 + " is back";
                    } else {
                        string2 = string;
                    }

                    consumer.accept(string2);
                });
    }

    public static void remove(ScriptCloud.Meta meta, boolean bl, Consumer<String> consumer) {
        then(
                ask("scr_delete", body("id", meta.id, "block", bl)),
                (jsonObject, string) -> {
                    if (string == null) {
                        LATEST.remove(meta.id);
                        Script script = installed(meta.id);
                        if (script != null && ScriptManager.info(script.id).mine) {
                            ScriptManager.info(script.id).cloud = "";
                            ScriptManager.info(script.id).mine = false;
                            ScriptManager.saveInfo();
                        }

                        browse(false);
                    }

                    consumer.accept(string == null ? (bl ? "Removed and blocked for everyone" : "It is not shared anymore") : string);
                });
    }

    static Object search(String string) throws Exception {
        JsonObject jsonObject =
                (JsonObject)
                        ask(
                                        "scr_list",
                                        body(
                                                "scope",
                                                "public",
                                                "sort",
                                                "likes",
                                                "q",
                                                string))
                                .get(25L, TimeUnit.SECONDS);
        if (jsonObject.has("error")) {
            throw new IllegalStateException(jsonObject.get("error").getAsString());
        }

        ArrayList<LinkedHashMap<String, Object>> arrayList = new ArrayList<>();

        for (ScriptCloud.Meta meta : metas(jsonObject)) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("code", meta.id);
            linkedHashMap.put("name", meta.name);
            linkedHashMap.put("by", meta.ownerName);
            linkedHashMap.put("description", meta.description);
            if (!meta.minecraft.isEmpty()) {
                linkedHashMap.put("madeOn", meta.minecraft);
            }

            linkedHashMap.put("likes", meta.likes);
            linkedHashMap.put("downloads", meta.downloads);
            linkedHashMap.put("permissions", meta.permissions);
            arrayList.add(linkedHashMap);
        }

        return arrayList;
    }

    static Object read(String string) throws Exception {
        JsonObject jsonObject =
                (JsonObject)
                        ask("scr_get", body("id", code(string))).get(25L, TimeUnit.SECONDS);
        if (jsonObject.has("error")) {
            throw new IllegalStateException(jsonObject.get("error").getAsString());
        } else {
            return s(jsonObject, "source");
        }
    }

    public record Meta(
            String id,
            String name,
            String description,
            String visibility,
            String ownerName,
            long updated,
            int size,
            int revision,
            String version,
            String minecraft,
            String hash,
            List<String> permissions,
            List<String> sites,
            List<String> notes,
            int likes,
            boolean liked,
            int downloads,
            boolean mine,
            boolean hidden,
            int reports,
            List<String> reasons) {}

    public static final class View {
        public List<ScriptCloud.Meta> items = List.of();
        public boolean loading;
        public String error;
        public int total;
        public int page;
        public long loadedAt;

        public boolean more() {
            return this.items.size() < this.total;
        }
    }
}
