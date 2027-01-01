package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class FakeFps extends ModuleBase {
    public static FakeFps INSTANCE;

    public FakeFps() {
        super("Fake FPS", "Visual");
        INSTANCE = this;
    }

    public static int show(int i) {
        FakeFps fakeFps = INSTANCE;
        return fakeFps != null && fakeFps.isEnabled()
                ? Math.round(i * Math.clamp((Float) fakeFps.getSetting("Multiplier", 2.0F), 1.0F, 10.0F))
                : i;
    }
}
