package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class AntiPowderSnow extends ModuleBase {
    public static AntiPowderSnow INSTANCE;

    public AntiPowderSnow() {
        super("Anti Powder Snow", "Movement");
        INSTANCE = this;
    }
}
