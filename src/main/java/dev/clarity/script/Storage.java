package dev.clarity.script;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import need.clarity.lib.luau.LuaError;

final class Storage {
    private static final int LIMIT = 262144;
    private static final Map<String, Storage> OPEN = new HashMap<>();
    private final Path file;
    private JsonObject data = new JsonObject();
    private boolean dirty;
    private int size;

    private Storage(String string) {
        Path path = ScriptManager.dir().resolve(".data");
        String string1 = String.valueOf(string);
        this.file = path.resolve(string1 + ".json");

        try {
            if (Files.isRegularFile(this.file) && Files.size(this.file) <= 524288L) {
                this.data = JsonParser.parseString(Files.readString(this.file)).getAsJsonObject();
            }
        } catch (Exception exception) {
        }

        this.size = this.data.toString().length();
    }

    static Storage of(Script script) {
        return OPEN.computeIfAbsent(script.id, Storage::new);
    }

    Object get(String string) {
        return Lua.unjson(this.data.get(string));
    }

    void set(String string, JsonElement jsonElement) {
        if (string.length() > 100) {
            throw new LuaError("The key is too long");
        }

        JsonElement jsonElement1 = this.data.get(string);
        if (!jsonElement.equals(jsonElement1)) {
            int i =
                    this.size
                            + jsonElement.toString().length()
                            + string.length()
                            + 4
                            - (jsonElement1 == null
                                    ? 0
                                    : jsonElement1.toString().length() + string.length() + 4);
            if (i > 262144) {
                throw new LuaError("A script can save at most 256 KB");
            }

            this.size = i;
            if (jsonElement.isJsonNull()) {
                this.data.remove(string);
            } else {
                this.data.add(string, jsonElement);
            }

            this.dirty = true;
        }
    }

    static void flush() {
        for (Storage storage : OPEN.values()) {
            if (storage.dirty) {
                storage.dirty = false;
                String string = storage.data.toString();
                ScriptManager.io(() -> ScriptManager.write(storage.file, string));
            }
        }
    }

    static void forget(String string) {
        Storage storage = (Storage) OPEN.remove(string);
        Path path1;
        if (storage != null) {
            path1 = storage.file;
        } else {
            path1 = ScriptManager.dir().resolve(".data");
            String string1 = String.valueOf(string);
            path1 = path1.resolve(string1 + ".json");
        }

        Path path = path1;
        ScriptManager.io(() -> Files.deleteIfExists(path));
    }
}
