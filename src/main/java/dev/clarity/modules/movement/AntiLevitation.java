package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

public class AntiLevitation extends ModuleBase {
    public AntiLevitation() {
        super("Anti Levitation", "Movement");
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.removeEffect(MobEffects.LEVITATION);
        }
    }
}
