package dev.clarity.menu;

import java.nio.charset.StandardCharsets;
import dev.clarity.alts.AltStore;
import dev.clarity.alts.MicrosoftAuth;
import dev.clarity.alts.SessionSwapper;
import net.minecraft.client.Minecraft;

public final class AltSwitcher {
    private static volatile String busyUuid = null;

    private AltSwitcher() {}

    public static boolean busy() {
        return busyUuid != null;
    }

    public static String busyUuid() {
        return busyUuid;
    }

    public static String currentName() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.getUser() != null
                ? minecraft.getUser().getName()
                : "";
    }

    public static boolean switchTo(AltStore.Alt alt, boolean bl, AltSwitcher.Status status) {
        if (alt != null && busyUuid == null) {
            busyUuid = alt.uuid;
            String string = String.valueOf(alt.name);
            status.set("Switching to " + string + "…", false);
            boolean bl1 = bl || alt.offline;
            Thread thread =
                    new Thread(
                            () -> {
                                try {
                                    AltStore.Alt alt2 =
                                            bl1
                                                    ? alt
                                                    : MicrosoftAuth.ensureFresh(
                                                            alt,
                                                            string1 -> status.set(string1, false));
                                    alt2.lastUsed = System.currentTimeMillis();
                                    AltStore.put(alt2);
                                    Minecraft.getInstance()
                                            .execute(
                                                    () -> {
                                                        try {
                                                            SessionSwapper.apply(alt2);
                                                            String string1 =
                                                                    String.valueOf(alt2.name);
                                                            status.set("Now playing as " + string1, false);
                                                        } catch (Throwable throwable1) {
                                                            String string2 =
                                                                    String.valueOf(
                                                                            throwable1
                                                                                    .getMessage());
                                                            status.set("Couldn't switch session: " + string2, true);
                                                        } finally {
                                                            busyUuid = null;
                                                        }
                                                    });
                                } catch (Throwable throwable) {
                                    busyUuid = null;
                                    status.set(
                                            throwable.getMessage() == null
                                                    ? "Couldn't refresh this account"
                                                    : throwable.getMessage(),
                                            true);
                                }
                            },
                            "clarity-alt-switch");
            thread.setDaemon(true);
            thread.start();
            return true;
        } else {
            return false;
        }
    }

    public static boolean restoreOriginal(AltSwitcher.Status status) {
        if (busyUuid != null) {
            return false;
        }

        String string = SessionSwapper.originalName();

        try {
            SessionSwapper.restoreOriginal();
            String string1 = String.valueOf(string == null ? currentName() : string);
            status.set("Now playing as " + string1, false);
            return true;
        } catch (Throwable throwable) {
            String string2 = String.valueOf(throwable.getMessage());
            status.set("Couldn't switch session: " + string2, true);
            return false;
        }
    }

    public interface Status {
        void set(String string, boolean bl);
    }
}
