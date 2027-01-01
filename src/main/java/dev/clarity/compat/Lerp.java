package dev.clarity.compat;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;

public final class Lerp {
    private static Field handler;
    private static boolean failed;

    private Lerp() {}

    public static void quick(Entity entity) {
        if (!failed && entity.getInterpolation() != InterpolationHandler.NO_OP) {
            try {
                if (handler == null) {
                    Field field = Entity.class.getDeclaredField("interpolationHandler");
                    field.setAccessible(true);
                    handler = field;
                }

                handler.set(entity, LinearInterpolationHandler.create(entity, 1));
            } catch (Throwable throwable) {
                failed = true;
            }
        }
    }
}
