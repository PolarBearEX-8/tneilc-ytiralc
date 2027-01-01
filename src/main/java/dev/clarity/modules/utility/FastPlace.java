package dev.clarity.modules.utility;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;

public class FastPlace extends ModuleBase {
    private static final Field RIGHT_CLICK_DELAY_FIELD = resolveField();

    private static Field resolveField() {
        try {
            Field field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException noSuchFieldException) {
            return null;
        }
    }

    public FastPlace() {
        super("Fast Place", "Utility");
    }

    @Override
    public void onTick() {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                int i = (Integer) this.getSetting("Delay", 0);
                if (i < 0) {
                    i = 0;
                }

                if (i > 4) {
                    i = 4;
                }

                try {
                    int j = RIGHT_CLICK_DELAY_FIELD.getInt(minecraft);
                    if (j > i) {
                        RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
                    }
                } catch (IllegalAccessException illegalAccessException) {
                }
            }
        }
    }
}
