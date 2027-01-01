package dev.clarity.compat;

import java.nio.charset.StandardCharsets;

public final class SodiumCompat {
    private static final boolean SODIUM_PRESENT = detect();

    private SodiumCompat() {}

    private static boolean detect() {
        String[] strings = new String[] {"net.caffeinemc.mods.sodium.client.SodiumClientMod", "me.jellysquid.mods.sodium.client.SodiumClientMod"};

        for (String string : strings) {
            try {
                Class.forName(string);
                return true;
            } catch (ClassNotFoundException classNotFoundException) {
            }
        }

        return false;
    }

    public static boolean isSodiumPresent() {
        return SODIUM_PRESENT;
    }
}
