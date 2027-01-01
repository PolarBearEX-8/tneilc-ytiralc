package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AntiKnockback;

public class AntiPush extends ModuleBase {
    public static AntiPush INSTANCE;

    public AntiPush() {
        super("Anti Push", "Movement");
        INSTANCE = this;
    }

    public static boolean shouldCancel() {
        return INSTANCE != null && INSTANCE.isEnabled() || AntiKnockback.ignoresPush();
    }
}
