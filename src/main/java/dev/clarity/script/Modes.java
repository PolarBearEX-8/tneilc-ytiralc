package dev.clarity.script;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.Clarity;
import dev.clarity.clickgui.GuiData;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;

public final class Modes {
    private static final List<String> MAIN =
            List.of(
                    "Mode",
                    "Hat",
                    "Style",
                    "Effect",
                    "Preset",
                    "Particle",
                    "Type",
                    "Animation",
                    "Shape",
                    "Design",
                    "Pattern",
                    "Theme",
                    "Model");
    private static final Set<String> NEVER = Set.of("Self Destruct", "Click GUI");
    private static final List<Mode> LIVE = new ArrayList<>();
    private static Map<String, Set<String>> names;

    private Modes() {}

    private static Path file() {
        return ScriptManager.dir().resolve(".data").resolve(".modes.json");
    }

    private static synchronized Map<String, Set<String>> names() {
        if (names != null) {
            return names;
        }

        names = new LinkedHashMap<>();

        try {
            if (Files.isRegularFile(file())) {
                for (var entry :
                        JsonParser.parseString(Files.readString(file()))
                                .getAsJsonObject()
                                .entrySet()) {
                    LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

                    for (JsonElement jsonElement :
                            ((JsonElement) entry.getValue()).getAsJsonArray()) {
                        linkedHashSet.add(jsonElement.getAsString());
                    }

                    names.put((String) entry.getKey(), linkedHashSet);
                }
            }
        } catch (Exception exception) {
            Clarity.LOGGER.warn("[Clarity] Could not read the script modes: {}", exception.toString());
        }

        return names;
    }

    private static String key(String string, String string1) {
        String string3 = String.valueOf(string1);
        String string2 = String.valueOf(string);
        return string2 + "/" + string3;
    }

    public static boolean known(String string, String string1, String string2) {
        Set set = (Set) names().get(key(string, string1));
        return set != null && set.contains(string2);
    }

    private static void remember(Mode mode) {
        if (names().computeIfAbsent(
                        key(mode.module, mode.setting), string1 -> new LinkedHashSet<>())
                .add(mode.name)) {
            JsonObject jsonObject = new JsonObject();

            for (var entry : names().entrySet()) {
                JsonArray jsonArray = new JsonArray();
                (entry.getValue()).forEach(jsonArray::add);
                jsonObject.add((String) entry.getKey(), jsonArray);
            }

            String string = jsonObject.toString();
            ScriptManager.io(() -> ScriptManager.write(file(), string));
        }
    }

    static Mode add(Script script, String string, String string1, String string2, boolean bl) {
        if (NEVER.contains(string)) {
            String string4 = String.valueOf(string);
            throw new LuaError("Scripts cannot change " + string4);
        }

        if (ModuleRegistry.get(string) instanceof ScriptModule) {
            String string5 = String.valueOf(string);
            throw new LuaError(string5 + " is made by a script. Use module:select for modes there");
        }

        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(string);
        if (module == null) {
            String string6 = String.valueOf(string);
            throw new LuaError(string6 + " has no settings");
        }

        string1 = string1.strip();
        if (!string1.matches("[\\p{L}\\p{N} .+'&!-]{1,32}")) {
            throw new LuaError("The mode name should be 1 to 32 letters, numbers or spaces");
        }

        ArrayList<String> arrayList = new ArrayList<>();

        for (GuiData.Setting setting : module.settings) {
            if (setting.type.equals("select")) {
                arrayList.add(setting.name);
            }
        }

        if (arrayList.isEmpty()) {
            String string7 = String.valueOf(string);
            throw new LuaError(string7 + " has no mode setting. Make your own module with clarity.module and read this one with modules.get");
        }

        if (string2 == null) {
            string2 = (String) arrayList.get(0);

            for (String string14 : (Iterable<String>) MAIN) {
                if (arrayList.contains(string14)) {
                    string2 = string14;
                    break;
                }
            }
        } else if (!arrayList.contains(string2)) {
            String string10 = String.valueOf(String.join(", ", arrayList));
            String string9 = String.valueOf(string2);
            String string8 = String.valueOf(string);
            throw new LuaError(string8 + " has no mode setting called " + string9 + ". It has " + string10);
        }

        if (script.modes.size() >= 50) {
            throw new LuaError("A script can add at most 50 modes");
        }

        String string13 = string2;

        for (GuiData.Setting setting1 : module.settings) {
            if (setting1.name.equals(string13)) {
                for (String string3 : setting1.options()) {
                    if (string3.equalsIgnoreCase(string1)) {
                        String string12 = String.valueOf(string3);
                        String string11 = String.valueOf(string);
                        throw new LuaError(string11 + " already has a mode called " + string12);
                    }
                }
            }
        }

        Mode mode = new Mode(script, string, string2, string1, bl);
        option(module, string2, string1, true);
        script.modes.add(mode);
        LIVE.add(mode);
        remember(mode);
        return mode;
    }

    static void option(GuiData.Module module, String string, String string1, boolean bl) {
        for (int i = 0; i < module.settings.size(); i++) {
            GuiData.Setting setting = (GuiData.Setting) module.settings.get(i);
            if (setting.name.equals(string)) {
                ArrayList arrayList = new ArrayList<>(setting.raw);
                ArrayList<String> arrayList1 = new ArrayList<>(setting.options());
                if (bl) {
                    arrayList1.add(string1);
                } else {
                    arrayList1.remove(string1);
                }

                arrayList.set(2, arrayList1);
                if (setting.meta != null && setting.meta.get("groups") instanceof Map map) {
                    LinkedHashMap<String, Object> linkedHashMap1 = new LinkedHashMap<>(setting.meta);
                    LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

                    for (Entry entry : (Set<Map.Entry>) map.entrySet()) {
                        if (!entry.getKey().equals("Scripts")) {
                            linkedHashMap.put(String.valueOf(entry.getKey()), entry.getValue());
                        }
                    }

                    ArrayList<String> arrayList2 =
                            new ArrayList<>(map.get("Scripts") instanceof List list ? list : List.of());
                    if (bl) {
                        arrayList2.add(string1);
                    } else {
                        arrayList2.remove(string1);
                    }

                    if (!arrayList2.isEmpty()) {
                        linkedHashMap.put("Scripts", arrayList2);
                    }

                    linkedHashMap1.put("groups", linkedHashMap);
                    arrayList.set(arrayList.size() - 1, linkedHashMap1);
                }

                module.settings.set(i, GuiData.Setting.of(arrayList));
                return;
            }
        }
    }

    static void gone(Mode mode) {
        LIVE.remove(mode);
        mode.was = false;
    }

    public static boolean hides(String string, String string1) {
        if (LIVE.isEmpty()) {
            return false;
        }

        for (Mode mode : (Iterable<Mode>) LIVE) {
            if (!mode.hidden.isEmpty()
                    && mode.module.equals(string)
                    && mode.hidden.contains(string1)
                    && mode.chosen()) {
                return true;
            }
        }

        return false;
    }

    static List<Mode> of(String string) {
        return LIVE.stream().filter(mode -> mode.module.equals(string)).toList();
    }

    static void tick() {
        for (var entry : names().entrySet()) {
            int i = ((String) entry.getKey()).indexOf(47);
            String string = ((String) entry.getKey()).substring(0, i);
            String string1 = ((String) entry.getKey()).substring(i + 1);
            ModuleBase moduleBase = ModuleRegistry.get(string);
            if (moduleBase != null) {
                boolean bl = false;

                for (String string2 : names().keySet()) {
                    String string4 = String.valueOf(string);
                    if (string2.startsWith(string4 + "/")
                            && LibCore.value(string, string2.substring(i + 1))
                                    instanceof String string3
                            && ((Set) names().get(string2)).contains(string3)) {
                        boolean bl1 = false;

                        for (Mode mode : (Iterable<Mode>) LIVE) {
                            bl1 |=
                                    mode.keep
                                            && mode.module.equals(string)
                                            && mode.setting.equals(string2.substring(i + 1))
                                            && mode.name.equals(string3);
                        }

                        bl |= !bl1;
                    }
                }

                moduleBase.setReplaced(bl);
            }
        }

        for (Mode mode1 : List.copyOf(LIVE)) {
            boolean bl2 = mode1.live();
            if (bl2 != mode1.was) {
                mode1.was = bl2;
                mode1.script.fire(bl2 ? "enable" : "disable", mode1, null);
                if (!bl2 && mode1.script.aim.owner == mode1) {
                    mode1.script.aim.release();
                }
            }
        }
    }

    static void shutdown() {
        for (String string : names().keySet()) {
            ModuleBase moduleBase = ModuleRegistry.get(string.substring(0, string.indexOf(47)));
            if (moduleBase != null) {
                moduleBase.setReplaced(false);
            }
        }
    }
}
