package dev.clarity.compat;

import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.protocol.game.VecDelta.Linear;
import net.minecraft.network.protocol.game.VecDelta.Stepped;
import net.minecraft.network.protocol.game.VecDelta.Stepped.DeltaStep;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Moves {
    private Moves() {}

    public static Vec3 decode(
            VecDeltaCodec vecDeltaCodec, ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
        return clientboundMoveEntityPacket.getPositionDelta().decode(vecDeltaCodec).endPosition();
    }

    public static Vec3 delta(ClientboundMoveEntityPacket clientboundMoveEntityPacket) {
        long l = 0L;
        long m = 0L;
        long n = 0L;
        switch (clientboundMoveEntityPacket.getPositionDelta()) {
            case Linear linear:
                l = linear.xa();
                m = linear.ya();
                n = linear.za();
                break;
            case Stepped stepped:
                for (DeltaStep deltaStep : stepped.steps()) {
                    l += deltaStep.xa();
                    m += deltaStep.ya();
                    n += deltaStep.za();
                }
                break;
            default:
                throw new MatchException(null, null);
        }

        return new Vec3(l / 4096.0, m / 4096.0, n / 4096.0);
    }

    public static boolean blocksMotion(BlockState blockState) {
        return blockState.isSolid()
                && !blockState.is(Blocks.COBWEB)
                && !blockState.is(Blocks.BAMBOO_SAPLING);
    }
}
