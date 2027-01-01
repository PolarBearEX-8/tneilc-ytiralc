package dev.clarity.modules.movement;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class NoJumpDelay extends ModuleBase {
    private static final Field NO_JUMP_DELAY_FIELD = resolveField();

    private static Field resolveField() {
        try {
            Field field = LivingEntity.class.getDeclaredField("noJumpDelay");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException noSuchFieldException) {
            return null;
        }
    }

    public NoJumpDelay() {
        super("No Jump Delay", "Utility");
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (NO_JUMP_DELAY_FIELD != null) {
                try {
                    NO_JUMP_DELAY_FIELD.setInt(minecraft.player, 0);
                } catch (IllegalAccessException illegalAccessException) {
                }
            }
        }
    }
}
