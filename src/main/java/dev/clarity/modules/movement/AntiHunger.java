package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;

public class AntiHunger extends ModuleBase {
    public static AntiHunger INSTANCE;

    public AntiHunger() {
        super("Anti Hunger", "Movement");
        INSTANCE = this;
    }

    public boolean shouldSpoof() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        } else if (!minecraft.player.onGround()) {
            return false;
        } else {
            return minecraft.player.fallDistance > 0.5
                    ? false
                    : minecraft.gameMode == null || !minecraft.gameMode.isDestroying();
        }
    }
}
