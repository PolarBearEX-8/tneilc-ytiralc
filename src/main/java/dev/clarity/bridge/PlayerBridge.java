package dev.clarity.bridge;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.Reach;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PlayerBridge {
    private PlayerBridge() {}

    public static Vec3 redirectSwimmingLookVector(Player player) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (player == minecraft.player
                    && LocalPlayerRotationState.silentActive
                    && MoveFix.shouldApplyRotationFix()) {
                return AimAssist.getRotationVector(
                        LocalPlayerRotationState.tickServerPitch,
                        LocalPlayerRotationState.tickServerYaw);
            }
        } catch (Throwable throwable) {
        }

        return player.getLookAngle();
    }

    public static double blockReach(Player player) {
        try {
            if (player != Minecraft.getInstance().player) {
                return -1.0;
            }

            float f = Reach.getBlockReach();
            return f > 0.0F ? f : -1.0;
        } catch (Throwable throwable) {
            return -1.0;
        }
    }

    public static double entityReach(Player player) {
        try {
            if (player != Minecraft.getInstance().player) {
                return -1.0;
            }

            float f = Reach.getEntityReach();
            return f > 0.0F ? f : -1.0;
        } catch (Throwable throwable) {
            return -1.0;
        }
    }
}
