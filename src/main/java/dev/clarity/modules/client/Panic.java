package dev.clarity.modules.client;

import java.nio.charset.StandardCharsets;
import dev.clarity.clickgui.GuiData;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;

public class Panic extends ModuleBase {
    public static final String[] CATEGORIES =
            new String[] {
                "Combat", "Bots", "Visual", "Cosmetics", "Utility", "Movement", "HUD"
            };
    private boolean releaseNextTick = false;

    public Panic() {
        super("Panic", "Client");
    }

    @Override
    public void onEnable() {
        for (ModuleBase moduleBase : ModuleRegistry.all()) {
            if (moduleBase != this
                    && moduleBase.isEnabled()
                    && !"Targets".equals(moduleBase.getName())) {
                String string = categoryOf(moduleBase);
                if (string != null && (Boolean) this.getSetting(string, true)) {
                    try {
                        moduleBase.setEnabled(false);
                    } catch (Throwable throwable) {
                    }
                }
            }
        }

        this.releaseNextTick = true;
    }

    @Override
    public void onTick() {
        if (this.releaseNextTick) {
            this.releaseNextTick = false;
            this.setEnabled(false);
        }
    }

    private static String categoryOf(ModuleBase moduleBase) {
        try {
            GuiData.Module module =
                    (GuiData.Module) GuiData.get().modules.get(moduleBase.getName());
            if (module != null) {
                return match(module.category);
            }
        } catch (Throwable throwable) {
        }

        return match(moduleBase.getCategory());
    }

    private static String match(String string) {
        if (string == null) {
            return null;
        }

        for (String string1 : CATEGORIES) {
            if (string1.equalsIgnoreCase(string.trim())) {
                return string1;
            }
        }

        return null;
    }
}
