package dev.clarity.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.function.UnaryOperator;
import dev.clarity.script.Modes;

public final class ConfigMigrate {
    private ConfigMigrate() {}

    public static void value(String string, String string1, UnaryOperator<String> unaryOperator) {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject == null
                    || !jsonObject.has(string)
                    || !jsonObject.get(string).isJsonObject()) {
                return;
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject(string);
            if (!jsonObject1.has("values") || !jsonObject1.get("values").isJsonObject()) {
                return;
            }

            JsonElement jsonElement = jsonObject1.getAsJsonObject("values").get(string1);
            if (jsonElement == null || !jsonElement.isJsonPrimitive()) {
                return;
            }

            if (Modes.known(string, string1, jsonElement.getAsString())) {
                return;
            }

            String string2 = jsonElement.getAsString();
            String string3 = unaryOperator.apply(string2);
            if (string3 == null || string3.equals(string2)) {
                return;
            }

            ClarityConfig.mutate(
                    jsonObject2 ->
                            jsonObject2
                                    .getAsJsonObject(string)
                                    .getAsJsonObject("values")
                                    .addProperty(string1, string3));
        } catch (Throwable throwable) {
        }
    }
}
