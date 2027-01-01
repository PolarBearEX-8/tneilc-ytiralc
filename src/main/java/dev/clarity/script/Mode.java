package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.clickgui.GuiData;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;

final class Mode implements Script.Owner {
    final Script script;
    final String module;
    final String setting;
    final String name;
    final boolean keep;
    final List<GuiData.Setting> extra = new ArrayList<>();
    final Set<String> hidden = new HashSet<>();
    boolean was;
    boolean disposed;

    Mode(Script script, String string, String string1, String string2, boolean bl) {
        this.script = script;
        this.module = string;
        this.setting = string1;
        this.name = string2;
        this.keep = bl;
    }

    ModuleBase owner() {
        return ModuleRegistry.get(this.module);
    }

    boolean chosen() {
        return !this.disposed && this.name.equals(LibCore.value(this.module, this.setting));
    }

    @Override
    public boolean live() {
        ModuleBase moduleBase = this.owner();
        return moduleBase != null && moduleBase.isOn() && !moduleBase.isPaused() && this.chosen();
    }

    ScriptModule.Setting add(String string, String string1, Object object, Object... objects) {
        GuiData.Module modulex = (GuiData.Module) GuiData.get().modules.get(this.module);
        if (modulex != null && !this.disposed) {
            ScriptModule.Setting settingx =
                    ScriptModule.add(
                            this.owner(),
                            modulex,
                            string,
                            string1,
                            object,
                            Map.of("showif", List.of(this.setting, this.name)),
                            objects);
            this.extra.add((GuiData.Setting) modulex.settings.getLast());
            return settingx;
        } else {
            String string2 = String.valueOf(this.module);
            throw new LuaError(string2 + " is not there anymore");
        }
    }

    void dispose() {
        if (!this.disposed) {
            this.disposed = true;
            GuiData.Module modulex = (GuiData.Module) GuiData.get().modules.get(this.module);
            if (modulex != null) {
                for (GuiData.Setting settingx : (Iterable<GuiData.Setting>) this.extra) {
                    modulex.settings.removeIf(setting2 -> setting2.name.equals(settingx.name));
                }

                Modes.option(modulex, this.setting, this.name, false);
            }

            if (this.script.aim.owner == this) {
                this.script.aim.release();
            }

            Modes.gone(this);
        }
    }

    @Override
    public String toString() {
        String string2 = this.module;
        String string1 = String.valueOf(this.name);
        String string = String.valueOf(string2);
        return "Mode(" + string + ", " + string1 + ")";
    }
}
