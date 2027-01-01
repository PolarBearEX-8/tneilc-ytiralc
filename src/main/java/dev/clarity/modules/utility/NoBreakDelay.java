package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;

public class NoBreakDelay extends ModuleBase {
    private final Minecraft mc = Minecraft.getInstance();

    public NoBreakDelay() {
        super("No Break Delay", "Utility");
    }

    @Override
    public void onTick() {
        if (this.mc.gameMode != null && !FastBreak.isGrimActive()) {
            AccessorCompat.setDestroyDelay(this.mc.gameMode, 0);
        }
    }
}
