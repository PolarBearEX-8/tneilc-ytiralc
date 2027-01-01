package dev.clarity.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;

public final class LegacyConfigMigration {
    static final String CHINA_HAT = "China Hat";
    static final String HATS = "Hats";
    static final String[] CHINA_HAT_KEYS =
            new String[] {
                "Color Mode",
                "Color Count",
                "Color 1",
                "Color 2",
                "Color 3",
                "Color 4",
                "Center Alpha",
                "Edge Alpha",
                "Rotation Speed"
            };
    private static final String[] REMOVED =
            new String[] {
                "No Swing",
                "Auto F5",
                "Perspective Smoothing",
                "Health Tags",
                "Theme Textures",
                "Fake People",
                "Aura",
                "Tentacles",
                "Player View",
                "Block Animation",
                "Enchant Glint",
                "Damage Indicators",
                "Bearings",
                "True Sight"
            };

    private LegacyConfigMigration() {}

    public static boolean migrateChinaHat(JsonObject jsonObject, boolean bl) {
        return migrateVisuals(jsonObject)
                | migrateGothicArms(jsonObject)
                | migrateSpeedMode(jsonObject)
                | migrateRemovedModes(jsonObject)
                | migrateScaffold(jsonObject)
                | migrateBackbling(jsonObject);
    }

    private static boolean migrateSpeedMode(JsonObject jsonObject) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("Speed");
        JsonElement jsonElement1 =
                jsonElement != null && jsonElement.isJsonObject()
                        ? jsonElement.getAsJsonObject().get("values")
                        : null;
        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
            JsonObject jsonObject1 = jsonElement1.getAsJsonObject();
            boolean bl = jsonObject1.remove("Sprint All Directions") != null;
            String string = primitiveString(jsonObject1.get("Mode"));
            if (!"Grim Hop".equals(string) && !"Omni Sprint".equals(string)) {
                return bl;
            }

            jsonObject1.addProperty("Mode", "Grim Collision");
            JsonObject jsonObject2 = childObject(jsonObject, "Sprint");
            childObject(jsonObject2, "values").addProperty("Mode", "Grim Omnisprint");
            if (isTrue(jsonElement.getAsJsonObject().get("enabled"))) {
                jsonObject2.addProperty("enabled", true);
            }

            return true;
        } else {
            return false;
        }
    }

    private static boolean migrateRemovedModes(JsonObject jsonObject) {
        boolean bl = renameMode(jsonObject, "High Jump", "Shulkerboat Grim", "Boat Grim");

        for (String string : new String[] {"Slime Block", "Shulker Grim", "Vehicle Grim"}) {
            bl |= renameMode(jsonObject, "High Jump", string, "Grim");
        }

        bl |= renameMode(jsonObject, "Fly", "Grim Block Entity", "Grim");
        bl |= renameMode(jsonObject, "Anti Knockback", "Grim Disarm", "Grim Hide");
        if (renameMode(jsonObject, "Mace Kill", "Grim", "Normal")) {
            jsonObject.getAsJsonObject("Mace Kill").addProperty("enabled", false);
            bl = true;
        }

        return bl;
    }

    private static boolean renameMode(
            JsonObject jsonObject, String string, String string1, String string2) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get(string);
        JsonElement jsonElement1 =
                jsonElement != null && jsonElement.isJsonObject()
                        ? jsonElement.getAsJsonObject().get("values")
                        : null;
        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
            JsonObject jsonObject1 = jsonElement1.getAsJsonObject();
            if (!string1.equals(primitiveString(jsonObject1.get("Mode")))) {
                return false;
            }

            jsonObject1.addProperty("Mode", string2);
            return true;
        } else {
            return false;
        }
    }

    private static boolean migrateScaffold(JsonObject jsonObject) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("Scaffold");
        JsonElement jsonElement1 =
                jsonElement != null && jsonElement.isJsonObject()
                        ? jsonElement.getAsJsonObject().get("values")
                        : null;
        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
            String string = primitiveString(jsonElement1.getAsJsonObject().get("Mode"));
            if (string != null
                    && !"Andromeda".equals(string)
                    && !"Telly".equals(string)
                    && !"God Bridge".equals(string)) {
                JsonObject jsonObject1 = new JsonObject();
                jsonObject1.addProperty("Mode", "Andromeda");
                jsonObject1.addProperty("Grim Boost", true);
                jsonElement.getAsJsonObject().add("values", jsonObject1);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean migrateBackbling(JsonObject jsonObject) {
        if (jsonObject == null) {
            return false;
        }

        boolean bl = rename(jsonObject);
        JsonElement jsonElement = jsonObject.get("__binds");
        if (jsonElement instanceof JsonArray) {
            for (JsonElement jsonElement1 : (JsonArray) jsonElement) {
                if (jsonElement1.isJsonObject()
                        && jsonElement1.getAsJsonObject().get("binds")
                                instanceof JsonObject jsonObject1) {
                    bl |= rename(jsonObject1);
                }
            }
        }

        return bl;
    }

    private static boolean rename(JsonObject jsonObject) {
        JsonElement jsonElement = jsonObject.remove("Wings");
        if (jsonElement == null) {
            return false;
        }

        if (!jsonObject.has("Backbling")) {
            jsonObject.add("Backbling", jsonElement);
        }

        return true;
    }

    private static boolean migrateGothicArms(JsonObject jsonObject) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get("Gothic Arms");
        JsonElement jsonElement1 =
                jsonElement != null && jsonElement.isJsonObject()
                        ? jsonElement.getAsJsonObject().get("values")
                        : null;
        if (jsonElement1 != null && jsonElement1.isJsonObject()) {
            JsonObject jsonObject1 = jsonElement1.getAsJsonObject();
            boolean bl = jsonObject1.remove("Items") != null;
            JsonElement jsonElement2 = jsonObject1.remove("Ritual Key");
            if (jsonElement2 == null) {
                return bl;
            }

            JsonElement jsonElement3 = jsonObject1.remove("Inspect Key");
            if (jsonElement3 != null) {
                jsonObject1.add("Orbit Key", jsonElement3);
            }

            jsonObject1.add("Inspect Key", jsonElement2);
            return true;
        } else {
            return false;
        }
    }

    private static boolean migrateVisuals(JsonObject jsonObject) {
        if (jsonObject == null) {
            return false;
        }

        boolean bl = false;

        for (String string : REMOVED) {
            bl |= jsonObject.remove(string) != null;
        }

        JsonElement jsonElement1 = jsonObject.remove("Shader ESP");
        if (jsonElement1 != null) {
            jsonObject.add("Player ESP", jsonElement1);
            bl = true;
        }

        if (jsonObject.remove("Music Beats") instanceof JsonObject jsonObject2) {
            bl = true;
            if (jsonObject2.get("values") instanceof JsonObject jsonObject5
                    && jsonObject5.get("Audio Device") != null) {
                childObject(childObject(jsonObject, "Music Player"), "values")
                        .add("Audio Device", jsonObject5.get("Audio Device"));
            }
        }

        if (jsonObject.remove("Armour View") instanceof JsonObject jsonObject3) {
            bl = true;
            if (isTrue(jsonObject3.get("enabled"))) {
                JsonObject jsonObject6 = childObject(jsonObject, "Armor Shaders");
                JsonObject jsonObject9 = childObject(jsonObject6, "values");
                JsonElement jsonElement =
                        jsonObject3.get("values") instanceof JsonObject jsonObject1
                                ? jsonObject1.get("Opacity")
                                : null;
                jsonObject9.addProperty(
                        "Armour Opacity",
                        jsonElement != null && jsonElement.isJsonPrimitive()
                                ? jsonElement.getAsFloat()
                                : 0.4F);
                if (!isTrue(jsonObject6.get("enabled"))) {
                    jsonObject9.addProperty("Material", "None");
                    jsonObject6.addProperty("enabled", true);
                }
            }
        }

        if (jsonObject.get("Weapon Models") instanceof JsonObject jsonObject4
                && jsonObject4.get("values") instanceof JsonObject jsonObject7
                && "Scythe".equals(primitiveString(jsonObject7.get("Model")))) {
            jsonObject7.addProperty("Model", "Karambit");
            bl = true;
        }

        if (jsonObject.get("__binds") instanceof JsonArray jsonArray) {
            for (JsonElement jsonElement2 : jsonArray) {
                if (jsonElement2.isJsonObject()
                        && jsonElement2.getAsJsonObject().get("binds")
                                instanceof JsonObject jsonObject8) {
                    for (String string1 : REMOVED) {
                        bl |= jsonObject8.remove(string1) != null;
                    }

                    bl |=
                            jsonObject8.remove("Music Beats") != null
                                    | jsonObject8.remove("Armour View") != null;
                    JsonElement jsonElement3 = jsonObject8.remove("Shader ESP");
                    if (jsonElement3 != null) {
                        jsonObject8.add("Player ESP", jsonElement3);
                        bl = true;
                    }
                }
            }
        }

        return bl;
    }

    private static JsonObject childObject(JsonObject jsonObject, String string) {
        JsonElement jsonElement = jsonObject.get(string);
        if (jsonElement != null && jsonElement.isJsonObject()) {
            return jsonElement.getAsJsonObject();
        }

        JsonObject jsonObject1 = new JsonObject();
        jsonObject.add(string, jsonObject1);
        return jsonObject1;
    }

    private static boolean isTrue(JsonElement jsonElement) {
        if (jsonElement != null && jsonElement.isJsonPrimitive()) {
            try {
                return jsonElement.getAsBoolean();
            } catch (Exception exception) {
                return false;
            }
        } else {
            return false;
        }
    }

    private static String primitiveString(JsonElement jsonElement) {
        return jsonElement != null && jsonElement.isJsonPrimitive()
                ? jsonElement.getAsString()
                : null;
    }

    private static boolean isBlankBind(String string) {
        return string == null || string.isEmpty() || "null".equals(string);
    }
}
