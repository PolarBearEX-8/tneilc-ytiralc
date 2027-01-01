package dev.clarity.bridge;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.utility.FakePlayer;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class MultiPlayerGameModeBridge {
    private MultiPlayerGameModeBridge() {}

    public static Object noSlowBlocksUse() {
        try {
            return NoSlow.blocksUse() ? InteractionResult.PASS : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static void noSlowAfterUse(Object object) {
        try {
            NoSlow.afterUse((InteractionHand) object);
        } catch (Throwable throwable) {
        }
    }

    public static float[] useItemHead(Player player) {
        try {
            if (!AimAssist.hasSilentRotation()) {
                return null;
            }

            float[] f = LocalPlayerRotationState.upcoming(player);
            float g = f[0];
            float h = f[1];
            float i = player.getYRot();
            float j = player.getXRot();
            if (g == i && h == j) {
                return null;
            }

            AimAssist.commitUseItemRotation(g, h);
            player.setYRot(g);
            player.setXRot(h);
            return new float[] {i, j};
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static void useItemReturn(Player player, float[] f) {
        try {
            if (f == null) {
                return;
            }

            player.setYRot(f[0]);
            player.setXRot(f[1]);
        } catch (Throwable throwable) {
        }
    }

    public static boolean attackHead(Player player, Entity entity) {
        try {
            if (player instanceof LocalPlayer localPlayer
                    && FakeSurroundings.punch(localPlayer, entity)) {
                player.resetAttackStrengthTicker();
                return true;
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (FakePlayer.onLocalAttack(entity)) {
                player.resetAttackStrengthTicker();
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }
}
