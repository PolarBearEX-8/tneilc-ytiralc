package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;

public enum Perm {
    CHAT("chat", "Send chat messages and commands", "It can talk and run commands as you, including payment commands."),
    ITEMS("items", "Move and drop your items", "It can click slots in your inventory and in open containers."),
    MODULES("modules", "Change other modules", "It can turn your other modules on and off and change their settings."),
    PACKETS("packets", "Read, block and send packets", "It can see what the game sends and receives, stop some of it and send its own."),
    WEB("web", "Use the internet", "It can send and receive data from the websites listed here.");

    public final String id;
    public final String title;
    public final String detail;

    Perm(String string1, String string2, String string3) {
        this.id = string1;
        this.title = string2;
        this.detail = string3;
    }

    public static Perm of(String string) {
        for (Perm perm : values()) {
            if (perm.id.equals(string)) {
                return perm;
            }
        }

        return null;
    }

    public static Set<Perm> none() {
        return EnumSet.noneOf(Perm.class);
    }

    private static Perm[] $values() {
        return new Perm[] {CHAT, ITEMS, MODULES, PACKETS, WEB};
    }
}
