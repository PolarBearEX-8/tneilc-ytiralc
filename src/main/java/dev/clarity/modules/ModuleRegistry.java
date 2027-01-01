package dev.clarity.modules;

import net.minecraft.client.Minecraft;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.clarity.Unload;
import dev.clarity.audio.AudioDemand;
import dev.clarity.config.ClarityConfig;
import dev.clarity.util.PlaceArbiter;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ModuleRegistry {
    private static final Map<String, ModuleBase> modules = new LinkedHashMap<>();
    private static volatile boolean tickRegistered = false;
    public static final List<Runnable> POST_MODULE_TICK = new CopyOnWriteArrayList<>();

    private ModuleRegistry() {}

    public static void register(ModuleBase moduleBase) {
        modules.put(moduleBase.getName(), moduleBase);
    }

    public static void unregister(ModuleBase moduleBase) {
        modules.remove(moduleBase.getName(), moduleBase);
    }

    public static ModuleBase get(String string) {
        return (ModuleBase) modules.get(string);
    }

    public static List<ModuleBase> all() {
        return List.copyOf(modules.values());
    }

    public static void registerTickEvent() {
        if (!tickRegistered) {
            tickRegistered = true;
            ClientTickEvents.START_CLIENT_TICK.register(
                    (ClientTickEvents.StartTick)
                            minecraft -> {
                                if (!Unload.isUnloaded()) {
                                    PlaceArbiter.newTick();

                                    for (ModuleBase moduleBase : all()) {
                                        if (moduleBase.isEnabled()) {
                                            try {
                                                moduleBase.onTick();
                                            } catch (Throwable throwable2) {
                                            }
                                        }
                                    }

                                    for (Runnable runnable :
                                            (Iterable<Runnable>) POST_MODULE_TICK) {
                                        try {
                                            runnable.run();
                                        } catch (Throwable throwable1) {
                                        }
                                    }

                                    try {
                                        AudioDemand.endTick();
                                    } catch (Throwable throwable) {
                                    }
                                }
                            });
        }
    }

    public static void syncFromConfig() {
        if (!Unload.isUnloaded()) {
            for (ModuleBase moduleBase : all()) {
                boolean bl = ClarityConfig.isEnabled(moduleBase.getName());
                moduleBase.setEnabled(bl);
            }
        }
    }
}
