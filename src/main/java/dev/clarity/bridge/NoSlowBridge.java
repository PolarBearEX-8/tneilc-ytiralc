package dev.clarity.bridge;

import java.util.Optional;
import java.util.function.Consumer;
import dev.clarity.modules.movement.NoSlow;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;

public final class NoSlowBridge {
    private NoSlowBridge() {}

    public static boolean onServerPacket(Object object, Object object1) {
        try {
            return NoSlow.onServerPacket((Packet) object, (ClientPacketListener) object1);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void explosionKnockback(Optional optional, Consumer consumer) {
        NoSlow.onExplosionKnockback(optional, consumer);
    }
}
