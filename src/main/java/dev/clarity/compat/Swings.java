package dev.clarity.compat;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.entity.LivingEntity.SwingState;

public final class Swings {
    private static Field stateField;
    private static Field ticksField;
    private static boolean failed;

    private Swings() {}

    public static void attack(LocalPlayer localPlayer) {
        local(localPlayer);
        localPlayer.connection.send(ServerboundPunchPacket.INSTANCE);
    }

    public static void local(LivingEntity livingEntity) {
        livingEntity.swing(
                InteractionHand.MAIN_HAND,
                livingEntity.getMainHandItem().getAttackAnimation(),
                false);
    }

    public static void use(LivingEntity livingEntity, InteractionHand interactionHand) {
        livingEntity.swing(
                interactionHand,
                livingEntity.getItemInHand(interactionHand).getInteractAnimation(),
                false);
    }

    public static float anim(LivingEntity livingEntity, float f) {
        return livingEntity.getSwingAnimation(f);
    }

    public static boolean offHand(LivingEntity livingEntity) {
        SwingDescription swingDescription = livingEntity.getCurrentSwing();
        return swingDescription != null && swingDescription.hand() == InteractionHand.OFF_HAND;
    }

    public static int time(LivingEntity livingEntity) {
        if (!failed && livingEntity.isSwinging()) {
            try {
                if (stateField == null) {
                    Field field = LivingEntity.class.getDeclaredField("swingState");
                    Field field1 = SwingState.class.getDeclaredField("ticks");
                    field.setAccessible(true);
                    field1.setAccessible(true);
                    ticksField = field1;
                    stateField = field;
                }

                return ticksField.getInt(stateField.get(livingEntity)) - 1;
            } catch (Throwable throwable) {
                failed = true;
                return 0;
            }
        } else {
            return 0;
        }
    }
}
