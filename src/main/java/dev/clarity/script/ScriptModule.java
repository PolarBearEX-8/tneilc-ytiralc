package dev.clarity.script;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import dev.clarity.config.ClarityConfig;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;

public final class ScriptModule extends ModuleBase implements Script.Owner {
    public final Script script;
    public final String description;
    private final GuiData.Module gui;
    private boolean disposed;

    ScriptModule(Script script, String string, String string1, String string2) {
        super(string, string1);
        this.script = script;
        this.description = string2;
        this.gui = GuiData.get().add(string, string2, string1);
    }

    static ScriptModule create(Script script, String string, String string1, String string2) {
        string = clean(string, 32, "module name");
        string1 = clean(string1, 20, "category name");

        for (String string3 : GuiData.get().categories.keySet()) {
            if (string3.equalsIgnoreCase(string1)) {
                string1 = string3;
            }
        }

        if (Set.of("Friends", "Themes", "Configs", "GUI", "Clarity API", "Click GUI")
                .contains(string1)) {
            String string4 = String.valueOf(string1);
            throw new LuaError(string4 + " is a page in the menu. Pick another category name");
        }

        for (String string7 : GuiData.get().modules.keySet()) {
            if (string7.equalsIgnoreCase(string)) {
                String string5 = String.valueOf(string7);
                throw new LuaError("There is already a module called " + string5);
            }
        }

        if (ModuleRegistry.get(string) != null || string.equalsIgnoreCase("Click GUI")) {
            String string6 = String.valueOf(string);
            throw new LuaError("There is already a module called " + string6);
        }

        if (script.modules.size() >= 50) {
            throw new LuaError("A script can have at most 50 modules");
        }

        if (string2.length() > 200) {
            string2 = string2.substring(0, 200);
        }

        ScriptModule scriptModule = new ScriptModule(script, string, string1, string2);
        script.modules.add(scriptModule);
        return scriptModule;
    }

    private static String clean(String string, int i, String string1) {
        string = string.trim();
        if (string.isEmpty() || string.length() > i) {
            String string3 = String.valueOf(i);
            String string2 = String.valueOf(string1);
            throw new LuaError("The " + string2 + " should be 1 to " + string3 + " letters long");
        }

        if (string.matches("[\\p{L}\\p{N} .+'&!-]+") && !string.startsWith("__")) {
            return string;
        }

        String string4 = String.valueOf(string1);
        throw new LuaError("The " + string4 + " can only use letters, numbers and spaces");
    }

    @Override
    public void onEnable() {
        if (!this.disposed) {
            this.script.fire("enable", this, null);
        }
    }

    @Override
    public void onDisable() {
        if (!this.disposed) {
            this.script.fire("disable", this, null);
            if (this.script.aim.owner == this) {
                this.script.aim.release();
            }
        }
    }

    @Override
    public boolean live() {
        return this.isEnabled();
    }

    void dispose() {
        this.disposed = true;
        ModuleRegistry.unregister(this);
        GuiData.get().remove(this.gui);
    }

    ScriptModule.Setting add(String string, String string1, Object object, Object... objects) {
        return add(this, this.gui, string, string1, object, null, objects);
    }

    static ScriptModule.Setting add(
            ModuleBase moduleBase,
            GuiData.Module module,
            String string,
            String string1,
            Object object,
            Map<String, List<String>> map,
            Object... objects) {
        if (!string.isBlank() && string.length() <= 40) {
            for (GuiData.Setting setting : module.settings) {
                if (setting.name.equals(string)) {
                    String string4 = moduleBase.getName();
                    String string3 = String.valueOf(string);
                    String string2 = String.valueOf(string4);
                    throw new LuaError(string2 + " already has a setting called " + string3);
                }
            }

            if (module.settings.size() >= 200) {
                throw new LuaError("A module can have at most 200 settings");
            }

            ArrayList arrayList = new ArrayList<>();
            arrayList.add(string);
            arrayList.add(string1);
            Collections.addAll(arrayList, objects);
            if (map != null) {
                while (arrayList.size() < 3) {
                    arrayList.add(null);
                }

                arrayList.add(map);
            }

            module.settings.add(GuiData.Setting.of(arrayList));
            return new ScriptModule.Setting(moduleBase, module, string, string1, object);
        } else {
            throw new LuaError("The setting name should be 1 to 40 letters long");
        }
    }

    static void showIf(ScriptModule.Setting setting, String string, Object object) {
        int i = setting.index();
        ArrayList arrayList = new ArrayList<>(((GuiData.Setting) setting.gui.settings.get(i)).raw);
        if (arrayList.get(arrayList.size() - 1) instanceof Map) {
            arrayList.remove(arrayList.size() - 1);
        }

        while (arrayList.size() < 3) {
            arrayList.add(null);
        }

        arrayList.add(Map.of("showif", List.of(string, (String) object)));
        setting.gui.settings.set(i, GuiData.Setting.of(arrayList));
    }

    @Override
    public String toString() {
        String string = String.valueOf(this.getName());
        return "Module(" + string + ")";
    }

    static final class Setting {
        final ModuleBase module;
        final GuiData.Module gui;
        final String key;
        final String type;
        final Object def;

        Setting(
                ModuleBase moduleBase,
                GuiData.Module module,
                String string,
                String string1,
                Object object) {
            this.module = moduleBase;
            this.gui = module;
            this.key = string;
            this.type = string1;
            this.def = object;
        }

        int index() {
            for (int i = 0; i < this.gui.settings.size(); i++) {
                if (((GuiData.Setting) this.gui.settings.get(i)).name.equals(this.key)) {
                    return i;
                }
            }

            String string = String.valueOf(this.key);
            throw new LuaError("The setting " + string + " is gone");
        }

        Object get() {
            if (!this.type.equals("multiselect")) {
                return this.module.setting(this.key, this.def);
            }

            List list =
                    new ConfigStore(GuiData.get()).value(this.module.getName(), this.key)
                                    instanceof List list1
                            ? list1
                            : (List) this.def;
            LinkedHashMap<String, Boolean> linkedHashMap = new LinkedHashMap<>();

            for (Object object : list) {
                linkedHashMap.put(String.valueOf(object), true);
            }

            return linkedHashMap;
        }

        void set(Args args) {
            Serializable serializable =
                    switch (this.type) {
                        case "check" ->
                                args.bool();
                        case "range" ->
                                Math.max(
                                        ((GuiData.Setting) this.gui.settings.get(this.index()))
                                                .num(0, -1.0E9),
                                        Math.min(
                                                ((GuiData.Setting)
                                                                this.gui.settings.get(this.index()))
                                                        .num(1, 1.0E9),
                                                args.num()));
                        case "color" ->
                                String.format("#%06X", args.color() & 16777215);
                        case "select" -> {
                            String string = args.str();
                            if (!((GuiData.Setting) this.gui.settings.get(this.index()))
                                    .options()
                                    .contains(string)) {
                                String string4 = this.key;
                                String string2 = String.valueOf(string);
                                String string1 = String.valueOf(string4);
                                throw new LuaError(string1 + " has no option called " + string2);
                            }

                            yield string;
                        }
                        case "multiselect" -> {
                            String string3 = String.valueOf(this.key);
                            throw new LuaError(string3 + " can only be changed in the menu");
                        }
                        default -> args.str();
                    };
            if (!serializable.equals(ClarityConfig.getSetting(this.module.getName(), this.key))) {
                ClarityConfig.putSetting(this.module.getName(), this.key, serializable);
            }
        }

        @Override
        public String toString() {
            String string = String.valueOf(this.key);
            return "Setting(" + string + ")";
        }

    }
}
