package dev.clarity;

import dev.clarity.compat.Nums;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationGcd;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class LocalPlayerRotationState {
    public static float tickServerYaw;
    public static float tickServerPitch;
    public static float realYaw;
    public static boolean silentActive;
    public static boolean sentAny;
    public static volatile boolean teleported;
    public static float sentYaw;
    public static float sentPitch;
    private static float turn;
    private static float placedTurn;
    private static boolean turned;

    private LocalPlayerRotationState() {}

    public static void resync(LocalPlayer localPlayer) {
        if (teleported) {
            teleported = false;
            AccessorCompat.rotLast(localPlayer, localPlayer.getYRot(), localPlayer.getXRot());
        }
    }

    public static void sent(float f, float g) {
        float h = sentAny ? Math.abs(f - sentYaw) : 0.0F;
        if (h > 0.0F) {
            turn = h;
            turned = true;
        }

        if (turned && PlaceArbiter.used()) {
            placedTurn = turn;
            turned = false;
        }

        sentYaw = f;
        sentPitch = g;
        sentAny = true;
    }

    public static float freshTurn(float f) {
        if (!sentAny) {
            return f;
        }

        for (int i = 0; i < 3; i++) {
            float g = Math.abs(Mth.wrapDegrees(f - sentYaw));
            if (g < 1.9F || Math.abs(g - placedTurn) > 0.002F) {
                break;
            }

            f += RotationGcd.step();
        }

        return f;
    }

    public static float[] upcoming(Player player) {
        float f = sentAny ? sentYaw : player.getYRot();
        float g = sentAny ? sentPitch : player.getXRot();
        return new float[] {
            RotationGcd.snapYaw(f, AimAssist.getSilentServerYaw()),
            RotationGcd.snapPitch(g, Nums.clamp(AimAssist.getSilentServerPitch(), -90.0F, 90.0F))
        };
    }
}
