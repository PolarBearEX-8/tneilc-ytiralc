package dev.clarity.script;

import need.clarity.lib.luau.LuaState;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.config.ClarityConfig;
import dev.clarity.nvg.HudLayout;
import org.lwjgl.nanovg.NanoVG;

public final class ScriptHud {
    private static final Map<String, ScriptHud.Box> BOXES = new LinkedHashMap<>();

    private ScriptHud() {}

    static void add(Script script, ScriptModule scriptModule, float f, float g, int i) {
        ScriptHud.Box box =
                BOXES.put(scriptModule.getName(), new ScriptHud.Box(script, scriptModule, f, g, i));
        if (box != null) {
            script.unref(box.ref);
        }
    }

    static void resize(ScriptModule scriptModule, float f, float g) {
        ScriptHud.Box box = (ScriptHud.Box) BOXES.get(scriptModule.getName());
        if (box != null) {
            box.w = Math.max(1.0F, Math.min(2000.0F, f));
            box.h = Math.max(1.0F, Math.min(2000.0F, g));
        }
    }

    static void drop(Script script) {
        BOXES.values().removeIf(box -> box.script == script);
    }

    public static boolean owns(String string) {
        return BOXES.containsKey(string);
    }

    public static boolean active() {
        for (ScriptHud.Box box : BOXES.values()) {
            if (box.module.isEnabled()) {
                return true;
            }
        }

        return ScriptManager.listening("hud");
    }

    public static void place(String string, float f, float g, float h, float i, float j, float k) {
        LinkedHashMap<String, Comparable> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put(
                "Hud X", Math.round((f + h / 2.0F) / Math.max(1.0F, j) * 10000.0F) / 10000.0F);
        linkedHashMap.put(
                "Hud Y", Math.round((g + i / 2.0F) / Math.max(1.0F, k) * 10000.0F) / 10000.0F);
        ClarityConfig.putSettings(string, linkedHashMap, true);
    }

    private static void settle(ScriptHud.Box box, float f, float g) {
        float h = Math.max(8.0F, f * 0.12F - box.w / 2.0F);
        float i = g * 0.35F;
        float j = i;

        for (int k = 0; k < 64; k++) {
            ScriptHud.Box box1 = null;

            for (ScriptHud.Box box2 : BOXES.values()) {
                float l = (Float) box2.module.setting("Hud X", -1.0F);
                float m = (Float) box2.module.setting("Hud Y", -1.0F);
                if (box2 != box
                        && !(l < 0.0F)
                        && !(m < 0.0F)
                        && Math.abs(l * f - h - box.w / 2.0F) < (box2.w + box.w) / 2.0F + 4.0F
                        && Math.abs(m * g - j - box.h / 2.0F) < (box2.h + box.h) / 2.0F + 4.0F) {
                    box1 = box2;
                    break;
                }
            }

            if (box1 == null) {
                break;
            }

            j = (Float) box1.module.setting("Hud Y", 0.0F) * g + box1.h / 2.0F + 8.0F;
            if (j + box.h > g - 8.0F) {
                j = i;
                h += box1.w + 8.0F;
                if (h + box.w > f - 8.0F) {
                    break;
                }
            }
        }

        place(box.module.getName(), h, j, box.w, box.h, f, g);
    }

    public static void boxes(long l, float f, float g) {
        for (ScriptHud.Box box : List.copyOf(BOXES.values())) {
            if (box.module.isEnabled() && box.script.running()) {
                float h = (Float) box.module.setting("Hud X", -1.0F);
                float i = (Float) box.module.setting("Hud Y", -1.0F);
                if (!(h < 0.0F) && !(i < 0.0F)) {
                    float j = h * f;
                    float k = i * g;
                    float m = Math.max(0.0F, Math.min(f - box.w, j - box.w / 2.0F));
                    float n = Math.max(0.0F, Math.min(g - box.h, k - box.h / 2.0F));
                    LibDraw.hud(
                            l,
                            f,
                            g,
                            () -> {
                                NanoVG.nvgTranslate(l, m, n);
                                box.script.call(
                                        box.ref,
                                        luaState -> {
                                            luaState.pushNumber(box.w);
                                            luaState.pushNumber(box.h);
                                        });
                            });
                    HudLayout.report(box.module.getName(), m, n, box.w, box.h);
                } else {
                    settle(box, f, g);
                }
            }
        }
    }

    public static void screen(long l, float f, float g) {
        if (ScriptManager.listening("hud")) {
            for (Script script : ScriptManager.running()) {
                if (script.listens("hud")) {
                    LibDraw.hud(
                            l,
                            f,
                            g,
                            () ->
                                    script.fire(
                                            "hud",
                                            null,
                                            luaState -> {
                                                luaState.pushNumber(f);
                                                luaState.pushNumber(g);
                                            }));
                }
            }
        }
    }

    private static final class Box {
        final Script script;
        final ScriptModule module;
        float w;
        float h;
        final int ref;

        Box(Script script, ScriptModule scriptModule, float f, float g, int i) {
            this.script = script;
            this.module = scriptModule;
            this.w = f;
            this.h = g;
            this.ref = i;
        }
    }
}
