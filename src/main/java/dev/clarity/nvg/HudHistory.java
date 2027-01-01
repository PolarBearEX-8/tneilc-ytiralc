package dev.clarity.nvg;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import dev.clarity.config.ClarityConfig;

final class HudHistory {
    private static final int MAX = 80;
    private static final Deque<HudHistory.Step> STEPS = new ArrayDeque<>();
    private static Map<String, HudHistory.State> pending;

    private HudHistory() {}

    private static HudHistory.State read(ConfigStore configStore, String string) {
        JsonElement jsonElement = ClarityConfig.getCurrent().get(string);
        JsonElement jsonElement1 =
                jsonElement != null && jsonElement.isJsonObject()
                        ? jsonElement.getAsJsonObject().get("values")
                        : null;
        return new HudHistory.State(
                jsonElement1 != null && jsonElement1.isJsonObject()
                        ? jsonElement1.getAsJsonObject().deepCopy()
                        : new JsonObject(),
                configStore.isEnabled(string));
    }

    static void begin(ConfigStore configStore, Iterable<String> iterable) {
        LinkedHashMap<String, HudHistory.State> linkedHashMap = new LinkedHashMap<>();

        for (String string : (Iterable<String>) iterable) {
            if (GuiData.get().modules.containsKey(string)) {
                linkedHashMap.put(string, read(configStore, string));
            }
        }

        pending = linkedHashMap;
    }

    static void commit(ConfigStore configStore, String string) {
        Map<String, HudHistory.State> map = pending;
        pending = null;
        if (map != null) {
            map.entrySet()
                    .removeIf(
                            entry ->
                                    ((HudHistory.State) entry.getValue())
                                            .equals(read(configStore, (String) entry.getKey())));
            if (!map.isEmpty()) {
                long l = System.currentTimeMillis();
                HudHistory.Step step = (HudHistory.Step) STEPS.peek();
                if (string != null
                        && step != null
                        && string.equals(step.tag)
                        && l - step.at < 900L) {
                    STEPS.pop();
                    STEPS.push(new HudHistory.Step(step.before, string, l));
                } else {
                    STEPS.push(new HudHistory.Step(map, string, l));

                    while (STEPS.size() > 80) {
                        STEPS.removeLast();
                    }
                }
            }
        }
    }

    static boolean canUndo() {
        return !STEPS.isEmpty();
    }

    static boolean undo(ConfigStore configStore) {
        HudHistory.Step step = (HudHistory.Step) STEPS.poll();
        if (step == null) {
            return false;
        }

        for (var entry : step.before.entrySet()) {
            String string = (String) entry.getKey();
            HudHistory.State state = (HudHistory.State) entry.getValue();
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

            for (var entry1 : state.values.entrySet()) {
                if (((JsonElement) entry1.getValue()).isJsonPrimitive()) {
                    JsonPrimitive jsonPrimitive =
                            ((JsonElement) entry1.getValue()).getAsJsonPrimitive();
                    linkedHashMap.put(
                            (String) entry1.getKey(),
                            jsonPrimitive.isBoolean()
                                    ? jsonPrimitive.getAsBoolean()
                                    : (jsonPrimitive.isNumber()
                                            ? jsonPrimitive.getAsNumber()
                                            : jsonPrimitive.getAsString()));
                }
            }

            ClarityConfig.putSettings(string, linkedHashMap, true);
            ClarityConfig.mutate(
                    jsonObject -> {
                        JsonElement jsonElement = jsonObject.get(string);
                        if (jsonElement != null && jsonElement.isJsonObject()) {
                            jsonElement.getAsJsonObject().add("values", state.values.deepCopy());
                        }
                    });
            if (configStore.isEnabled(string) != state.on) {
                configStore.setEnabled(string, state.on);
            }
        }

        return true;
    }

    static void clear() {
        STEPS.clear();
        pending = null;
    }

    private record State(JsonObject values, boolean on) {}

    private record Step(Map<String, HudHistory.State> before, String tag, long at) {}
}
