package dev.clarity.util;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.client.Debug;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class RotDebug {
    public static final float LIMIT = 80.0F;
    private static long last = 0L;

    private RotDebug() {}

    public static boolean enabled() {
        return Debug.on("Rotations");
    }

    public static String callers(int i, int j) {
        StackTraceElement[] stackTraceElements = new Throwable().getStackTrace();
        StringBuilder stringBuilder = new StringBuilder();

        for (int k = i; k < stackTraceElements.length && k < i + j; k++) {
            String string = stackTraceElements[k].getClassName();
            string = string.substring(string.lastIndexOf(46) + 1);
            if (stringBuilder.length() > 0) {
                stringBuilder.append(" <- ");
            }

            stringBuilder
                    .append(string)
                    .append('.')
                    .append(stackTraceElements[k].getMethodName())
                    .append(':')
                    .append(stackTraceElements[k].getLineNumber());
        }

        return stringBuilder.toString();
    }

    public static void report(String string) {
        try {
            long l = System.currentTimeMillis();
            if (l - last < 1000L) {
                return;
            }

            last = l;
            String string2 = String.valueOf(string);
            String string1 = "[Clarity rot] " + string2;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.sendSystemMessage(Component.literal(string1));
            }
        } catch (Throwable throwable) {
        }
    }
}
