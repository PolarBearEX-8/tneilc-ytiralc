package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

public class MaceKill extends ModuleBase {
    public MaceKill() {
        super("Mace Kill", "Combat");
        PerAttackEvents.register(this::onAttack);
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null && minecraft.gameMode != null) {
                Entity entity = eventStartAttack.getTarget();
                if (entity instanceof LivingEntity livingEntity && livingEntity.isAlive()) {
                    if (isHoldingMace(localPlayer)) {
                        double d = (Double) this.getSetting("Spoof Height", 170.0);
                        int i = entity.getId();
                        double e = getMaxClearHeight(localPlayer, d);
                        if (!(e < 3.0)) {
                            eventStartAttack.cancel();
                            spoofAndAttack(localPlayer, i, e);
                        }
                    }
                }
            }
        }
    }

    private static void spoofAndAttack(LocalPlayer localPlayer, int i, double d) {
        spoofFallDistance(localPlayer, d);
        localPlayer.connection.send(new ServerboundAttackPacket(i));
        localPlayer.connection.send(ServerboundPunchPacket.INSTANCE);
    }

    private static void spoofFallDistance(LocalPlayer localPlayer, double d) {
        double e = localPlayer.getX();
        double f = localPlayer.getY();
        double g = localPlayer.getZ();
        double h = 10.0;
        int i = Math.max(2, (int) Math.ceil(d / h));
        double j = d / i;

        for (int k = 1; k <= i; k++) {
            localPlayer.connection.send(new Pos(e, f + j * k, g, false, false));
        }

        for (int l = i - 1; l >= 1; l--) {
            localPlayer.connection.send(new Pos(e, f + j * l, g, false, false));
        }

        localPlayer.connection.send(new Pos(e, f, g, false, false));
    }

    private static double getMaxClearHeight(LocalPlayer localPlayer, double d) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return d;
        }

        double e = localPlayer.getX();
        double f = localPlayer.getY();
        double g = localPlayer.getZ();

        for (int i = 1; i <= (int) d; i++) {
            BlockPos blockPos = BlockPos.containing(e, f + i + 1.8, g);

            try {
                BlockState blockState = minecraft.level.getBlockState(blockPos);
                if (blockState.isSolid()) {
                    return Math.max(0, i - 1);
                }
            } catch (Exception exception) {
                return Math.max(0, i - 1);
            }
        }

        return d;
    }

    private static boolean isHoldingMace(LocalPlayer localPlayer) {
        return localPlayer.getMainHandItem().is(Items.MACE)
                || localPlayer.getOffhandItem().is(Items.MACE);
    }
}
