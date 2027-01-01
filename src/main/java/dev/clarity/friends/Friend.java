package dev.clarity.friends;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class Friend {
    private volatile String uuid;
    private volatile String name;
    private final long addedAt;
    private final Map<String, Object> options = new ConcurrentHashMap<>();

    Friend(String string, String string1, long l) {
        this.uuid = normUuid(string);
        this.name = string1 == null ? "" : string1.trim();
        this.addedAt = l;
    }

    public String uuid() {
        return this.uuid;
    }

    public String name() {
        return this.name;
    }

    public long addedAt() {
        return this.addedAt;
    }

    public boolean hasUuid() {
        return this.uuid != null && !this.uuid.isEmpty();
    }

    void setUuid(String string) {
        this.uuid = normUuid(string);
    }

    void setName(String string) {
        if (string != null && !string.isBlank()) {
            this.name = string.trim();
        }
    }

    public String key() {
        String string1;
        if (this.hasUuid()) {
            string1 = this.uuid;
        } else {
            String string = String.valueOf(this.name.toLowerCase(Locale.ROOT));
            string1 = "name:" + string;
        }

        return string1;
    }

    public Object option(String string) {
        Object object = this.options.get(string);
        return object != null ? object : FriendSettings.perFriendDefault(string);
    }

    public boolean bool(String string) {
        Object object = this.option(string);
        if (object instanceof Boolean boolean_) {
            return boolean_;
        } else if (object instanceof String string1) {
            return Boolean.parseBoolean(string1);
        } else {
            return object instanceof Number number ? number.doubleValue() != 0.0 : false;
        }
    }

    public String str(String string) {
        Object object = this.option(string);
        return object == null ? "" : String.valueOf(object);
    }

    void setOption(String string, Object object) {
        if (object == null) {
            this.options.remove(string);
        } else {
            this.options.put(string, object);
        }
    }

    void resetOptions() {
        this.options.clear();
    }

    public String displayName() {
        String string = this.str("Nickname").trim();
        return !string.isEmpty() && this.bool("Use Nickname") ? string : this.name;
    }

    public boolean favourite() {
        return this.bool("Favourite");
    }

    JsonObject toJson() {
        JsonObject jsonObject = new JsonObject();
        if (this.hasUuid()) {
            jsonObject.addProperty("uuid", this.uuid);
        }

        jsonObject.addProperty("name", this.name);
        jsonObject.addProperty("addedAt", this.addedAt);
        JsonObject jsonObject1 = new JsonObject();

        for (var entry : this.options.entrySet()) {
            Object object = entry.getValue();
            if (object instanceof Boolean boolean_) {
                jsonObject1.addProperty((String) entry.getKey(), boolean_);
            } else if (object instanceof Number number) {
                jsonObject1.addProperty((String) entry.getKey(), number);
            } else {
                jsonObject1.addProperty((String) entry.getKey(), String.valueOf(object));
            }
        }

        jsonObject.add("options", jsonObject1);
        return jsonObject;
    }

    static Friend fromJson(JsonObject jsonObject) {
        String string =
                jsonObject.has("uuid") && !jsonObject.get("uuid").isJsonNull()
                        ? jsonObject.get("uuid").getAsString()
                        : null;
        String string1 = jsonObject.has("name") ? jsonObject.get("name").getAsString() : "";
        long l =
                jsonObject.has("addedAt")
                        ? jsonObject.get("addedAt").getAsLong()
                        : System.currentTimeMillis();
        if ((string == null || string.isEmpty()) && string1.isBlank()) {
            return null;
        }

        Friend friend = new Friend(string, string1, l);
        if (jsonObject.has("options") && jsonObject.get("options").isJsonObject()) {
            for (var entry : jsonObject.getAsJsonObject("options").entrySet()) {
                if (((JsonElement) entry.getValue()).isJsonPrimitive()) {
                    JsonPrimitive jsonPrimitive =
                            ((JsonElement) entry.getValue()).getAsJsonPrimitive();
                    Serializable serializable =
                            jsonPrimitive.isBoolean()
                                    ? jsonPrimitive.getAsBoolean()
                                    : (jsonPrimitive.isNumber()
                                            ? jsonPrimitive.getAsDouble()
                                            : jsonPrimitive.getAsString());
                    friend.options.put((String) entry.getKey(), serializable);
                }
            }
        }

        return friend;
    }

    static String normUuid(String string) {
        if (string == null) {
            return null;
        }

        String string1 = string.trim().toLowerCase(Locale.ROOT);
        if (string1.isEmpty()) {
            return null;
        }

        if (string1.length() == 32 && string1.indexOf(45) < 0) {
            String string7 = string1.substring(0, 8);
            String string8 = string1.substring(8, 12);
            String string9 = string1.substring(12, 16);
            String string10 = string1.substring(16, 20);
            String string6 = String.valueOf(string1.substring(20));
            String string5 = String.valueOf(string10);
            String string4 = String.valueOf(string9);
            String string3 = String.valueOf(string8);
            String string2 = String.valueOf(string7);
            string1 =
                    string2 + "-" + string3 + "-" + string4 + "-" + string5
                            + "-" + string6;
        }

        return string1;
    }
}
