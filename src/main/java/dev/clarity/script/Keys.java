package dev.clarity.script;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.compat.GLFW;
import dev.clarity.keybind.KeybindHandler;
import need.clarity.lib.luau.LuaError;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

final class Keys {
    static final String NAMES = "forward, back, left, right, jump, sneak, sprint, attack, use";
    private static final Map<KeyMapping, Script> HELD = new HashMap<>();

    private Keys() {}

    static KeyMapping mapping(String string) {
        Options options = Minecraft.getInstance().options;

        return switch (string) {
            case "forward" ->
                    options.keyUp;
            case "back" ->
                    options.keyDown;
            case "left" ->
                    options.keyLeft;
            case "right" ->
                    options.keyRight;
            case "jump" ->
                    options.keyJump;
            case "sneak" ->
                    options.keyShift;
            case "sprint" ->
                    options.keySprint;
            case "attack" ->
                    options.keyAttack;
            case "use" ->
                    options.keyUse;
            default -> {
                String string1 = String.valueOf(string);
                throw new LuaError("There is no action called " + string1 + ". Actions: forward, back, left, right, jump, sneak, sprint, attack, use");
            }
        };
    }

    static void hold(Script script, String string, boolean bl) {
        KeyMapping keyMapping = mapping(string);
        if (bl) {
            HELD.put(keyMapping, script);
            if (Minecraft.getInstance().gui.screen() == null) {
                keyMapping.setDown(true);
            }
        } else if (HELD.remove(keyMapping) != null) {
            keyMapping.setDown(real(keyMapping));
        }
    }

    static void tick() {
        if (!HELD.isEmpty() && Minecraft.getInstance().gui.screen() == null) {
            for (KeyMapping keyMapping : HELD.keySet()) {
                keyMapping.setDown(true);
            }
        }
    }

    static void release(Script script) {
        HELD.entrySet()
                .removeIf(
                        entry -> {
                            if (entry.getValue() != script) {
                                return false;
                            }

                            ((KeyMapping) entry.getKey())
                                    .setDown(real((KeyMapping) entry.getKey()));
                            return true;
                        });
    }

    private static boolean real(KeyMapping keyMapping) {
        try {
            Key key = InputConstants.getKey(keyMapping.saveString());
            long l = Minecraft.getInstance().getWindow().handle();
            if (l == 0L) {
                return false;
            } else {
                return key.getType() == Type.MOUSE
                        ? GLFW.glfwGetMouseButton(l, GLFW.button(key.getValue())) == 1
                        : GLFW.glfwGetKey(l, GLFW.key(key.getValue())) == 1;
            }
        } catch (Throwable throwable) {
            return false;
        }
    }

    static boolean down(String string) {
        long l = Minecraft.getInstance().getWindow().handle();
        if (l != 0L && string != null && !string.isEmpty() && !string.equals("NONE")) {
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                return GLFW.glfwGetMouseButton(l, i) == 1;
            }

            int j = KeybindHandler.glfwKeyCode(string);
            return j != -1 && GLFW.glfwGetKey(l, j) == 1;
        } else {
            return false;
        }
    }
}
