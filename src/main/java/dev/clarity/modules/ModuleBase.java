package dev.clarity.modules;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.Unload;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.visual.DynamicIsland;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.render.ShaderWarmup;

public abstract class ModuleBase {
    private final String name;
    private final String category;
    private boolean enabled;
    private boolean paused;
    private boolean replaced;
    private final ConcurrentHashMap<String, ModuleBase.Cached> settingCache = new ConcurrentHashMap<>();
    private volatile int settingCacheRev = -1;
    private static final Object NO_VALUE = new Object();

    protected ModuleBase(String string, String string1) {
        this.name = string;
        this.category = string1;
        this.enabled = ClarityConfig.isEnabled(string);
        ModuleRegistry.register(this);
    }

    public void onEnable() {}

    public void onDisable() {}

    public void onTick() {}

    public void warmup(ShaderWarmup.Plan plan) {}

    public boolean isEnabled() {
        return this.enabled && !this.paused && !this.replaced;
    }

    public boolean isOn() {
        return this.enabled;
    }

    public void setPaused(boolean bl) {
        if (this.paused != bl) {
            boolean bl1 = this.isEnabled();
            if (bl1) {
                this.onDisable();
            }

            this.paused = bl;
            if (!bl1 && this.isEnabled()) {
                this.onEnable();
            }
        }
    }

    public boolean isPaused() {
        return this.paused;
    }

    public void setReplaced(boolean bl) {
        if (this.replaced != bl) {
            boolean bl1 = this.isEnabled();
            if (bl1) {
                this.onDisable();
            }

            this.replaced = bl;
            if (!bl1 && this.isEnabled()) {
                this.onEnable();
            }
        }
    }

    public void setEnabled(boolean bl) {
        if (this.enabled != bl) {
            if (!bl || !Unload.isUnloaded()) {
                this.enabled = bl;
                ClarityConfig.setModuleEnabled(this.name, bl);
                if (!this.paused && !this.replaced) {
                    if (bl) {
                        this.onEnable();
                    } else {
                        this.onDisable();
                    }
                }

                if (!Unload.isUnloaded()) {
                    try {
                        Notifications.moduleToggled(this.name, bl);
                    } catch (Throwable throwable1) {
                    }

                    try {
                        DynamicIsland.moduleToggled(this.name, bl);
                    } catch (Throwable throwable) {
                    }
                }
            }
        }
    }

    public void toggle() {
        this.setEnabled(!this.enabled);
    }

    public String getName() {
        return this.name;
    }

    public String getCategory() {
        return this.category;
    }

    public <Value> Value setting(String string, Value object) {
        return this.getSetting(string, object);
    }

    protected <Value> Value getSetting(String string, Value object) {
        int i = ClarityConfig.revision();
        if (i != this.settingCacheRev) {
            this.settingCache.clear();
            this.settingCacheRev = i;
        }

        Class class_ = object == null ? null : object.getClass();
        ModuleBase.Cached cached = (ModuleBase.Cached) this.settingCache.get(string);
        if (cached != null && cached.type == class_) {
            return cached.value == NO_VALUE ? object : (Value) cached.value;
        }

        Object object1 = this.readSetting(string, object);
        Object object2 = ClarityConfig.getSetting(this.name, string);
        if (ClarityConfig.revision() == i) {
            this.settingCache.put(
                    string,
                    new ModuleBase.Cached(
                            class_,
                            object2 != null && object1 != null && object1 != object
                                    ? object1
                                    : NO_VALUE));
        }

        return (Value) object1;
    }

    private Object readSetting(String string, Object object) {
        Object object1 = ClarityConfig.getSetting(this.name, string);
        if (object1 != null && object != null) {
            try {
                if (object1 instanceof String string1 && !(object instanceof String)) {
                    String string2 = string1.trim();
                    if (object instanceof Boolean) {
                        if (!string2.equalsIgnoreCase("true")
                                && !string2.equalsIgnoreCase("false")) {
                            return object;
                        }

                        return Boolean.valueOf(string2);
                    }

                    if (object instanceof Number) {
                        object1 = Double.parseDouble(string2);
                    }
                }

                if (object1 instanceof Boolean boolean_ && object instanceof Number) {
                    object1 = boolean_ ? 1.0 : 0.0;
                }

                if (object1 instanceof Number number) {
                    if (object instanceof Integer) {
                        return number.intValue();
                    }

                    if (object instanceof Long) {
                        return number.longValue();
                    }

                    if (object instanceof Float) {
                        return number.floatValue();
                    }

                    if (object instanceof Double) {
                        return number.doubleValue();
                    }

                    if (object instanceof Boolean) {
                        return number.doubleValue() != 0.0;
                    }
                }

                if (object instanceof String && !(object1 instanceof String)) {
                    return String.valueOf(object1);
                } else {
                    return object.getClass().isInstance(object1) ? object1 : object;
                }
            } catch (RuntimeException runtimeException) {
                return object;
            }
        } else {
            return object1 == null ? object : object1;
        }
    }

    protected void putSetting(String string, Object object) {
        ClarityConfig.putSetting(this.name, string, object);
    }

    private record Cached(Class<?> type, Object value) {}
}
