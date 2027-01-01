package dev.clarity.compat;

import net.minecraft.client.Minecraft;

public final class TextInput {
    private TextInput() {}

    public static void start(Object object) {
        try {
            Minecraft.getInstance().textInputManager().startTextInput(object);
        } catch (Throwable throwable) {
        }
    }

    public static void stop(Object object) {
        try {
            Minecraft.getInstance().textInputManager().stopTextInput(object);
        } catch (Throwable throwable) {
        }
    }
}
