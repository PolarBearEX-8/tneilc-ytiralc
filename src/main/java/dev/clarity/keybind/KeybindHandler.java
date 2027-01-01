package dev.clarity.keybind;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.Unload;
import dev.clarity.clickgui.ClickGuiLauncher;
import dev.clarity.clickgui.KeyNames;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.script.ScriptManager;

public class KeybindHandler {
    private static final Set<Integer> heldKeys = new HashSet<>();

    public static void onKeyEvent(int i, boolean bl) {
        if (!Unload.isUnloaded()) {
            Map<String, String> map = ClarityConfig.getKeybinds();
            boolean bl1 = bl && !heldKeys.contains(i);
            if (bl) {
                heldKeys.add(i);
            } else {
                heldKeys.remove(i);
            }

            if (bl1 || !bl) {
                ScriptManager.key(KeyNames.name(i), bl);
            }

            if (bl1 && i == 344) {
                try {
                    ClickGuiLauncher.onRightShift();
                } catch (Throwable throwable) {
                }
            }

            for (var entry : map.entrySet()) {
                String string = (String) entry.getKey();
                String string1 = (String) entry.getValue();
                if (mouseButtonIndex(string1) < 0) {
                    int j = glfwKeyCode(string1);
                    if (j != -1 && j == i) {
                        String string2 = getBindMode(string);
                        applyBind(string, string2, bl, bl1);
                    }
                }
            }
        }
    }

    public static void onMouseEvent(int i, boolean bl) {
        if (!Unload.isUnloaded()) {
            Map<String, String> map = ClarityConfig.getKeybinds();
            int j = i + 10000;
            boolean bl1 = bl && !heldKeys.contains(j);
            if (bl) {
                heldKeys.add(j);
            } else {
                heldKeys.remove(j);
            }

            for (var entry : map.entrySet()) {
                String string = (String) entry.getKey();
                String string1 = (String) entry.getValue();
                int k = mouseButtonIndex(string1);
                if (k >= 0 && k == i) {
                    String string2 = getBindMode(string);
                    applyBind(string, string2, bl, bl1);
                }
            }
        }
    }

    private static void applyBind(String string, String string1, boolean bl, boolean bl1) {
        if ("hold".equals(string1)) {
            if (bl && bl1) {
                applyEnabled(string, true);
            } else if (!bl) {
                applyEnabled(string, false);
            }
        } else if (bl && bl1) {
            boolean bl2 = ClarityConfig.isEnabled(string);
            applyEnabled(string, !bl2);
        }
    }

    private static void applyEnabled(String string, boolean bl) {
        ModuleBase moduleBase = ModuleRegistry.get(string);
        if (moduleBase != null) {
            moduleBase.setEnabled(bl);
        }
    }

    private static String getBindMode(String string) {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject(string);
            if (jsonObject == null) {
                return "toggle";
            }

            JsonElement jsonElement = jsonObject.get("bindMode");
            if (jsonElement != null && jsonElement.isJsonPrimitive()) {
                return jsonElement.getAsString();
            }
        } catch (Exception exception) {
        }

        return "toggle";
    }

    public static int mouseButtonIndex(String string) {
        return switch (string) {
            case "Left Click" -> 0;
            case "Right Click" -> 1;
            case "Middle Click" -> 2;
            case "Mouse 4" -> 3;
            case "Mouse 5" -> 4;
            case "Mouse 6" -> 5;
            case "Mouse 7" -> 6;
            case "Mouse 8" -> 7;
            default -> -1;
        };
    }

    public static int glfwKeyCode(String string) {
        if (string != null && !string.isEmpty()) {
            if (string.length() == 1) {
                char c = Character.toUpperCase(string.charAt(0));
                if (c >= 'A' && c <= 'Z') {
                    return c;
                }

                if (c >= '0' && c <= '9') {
                    return c;
                }

                return switch (c) {
                    case ' ' -> 32;
                    case '\'' -> 39;
                    case ',' -> 44;
                    case '-' -> 45;
                    case '.' -> 46;
                    case '/' -> 47;
                    case ';' -> 59;
                    case '=' -> 61;
                    case '[' -> 91;
                    case '\\' -> 92;
                    case ']' -> 93;
                    case '`' -> 96;
                    default -> -1;
                };
            } else {
                return switch (string) {
                    case "Escape" ->
                            256;
                    case "Enter" ->
                            257;
                    case "Tab" ->
                            258;
                    case "Backspace" ->
                            259;
                    case "Delete" ->
                            261;
                    case "Insert" ->
                            260;
                    case "Home" ->
                            268;
                    case "End" ->
                            269;
                    case "PageUp" ->
                            266;
                    case "PageDown" ->
                            267;
                    case "ArrowUp" ->
                            265;
                    case "ArrowDown" ->
                            264;
                    case "ArrowLeft" ->
                            263;
                    case "ArrowRight" ->
                            262;
                    case "Shift" ->
                            340;
                    case "Control" ->
                            341;
                    case "Alt" ->
                            342;
                    case "CapsLock" ->
                            280;
                    case "NumLock" ->
                            282;
                    case "ScrollLock" ->
                            281;
                    case "PrintScreen" ->
                            283;
                    case "Pause" ->
                            284;
                    case "Space" ->
                            32;
                    case "F1" ->
                            290;
                    case "F2" ->
                            291;
                    case "F3" ->
                            292;
                    case "F4" ->
                            293;
                    case "F5" ->
                            294;
                    case "F6" ->
                            295;
                    case "F7" ->
                            296;
                    case "F8" ->
                            297;
                    case "F9" ->
                            298;
                    case "F10" ->
                            299;
                    case "F11" ->
                            300;
                    case "F12" ->
                            301;
                    default -> -1;
                };
            }
        } else {
            return -1;
        }
    }
}
