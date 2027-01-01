package dev.clarity.bots;

import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;

public final class Echo {
    private static final Map<Integer, Long> SENT = new ConcurrentHashMap<>();
    private static volatile double ping = -1.0;
    private static Object line;

    private Echo() {}

    public static void start() {
        PerPacketSendEvents.register(eventPacketSend -> sent(eventPacketSend.getPacket()));
        PerPacketEvents.register(eventPacketReceive -> heard(eventPacketReceive.getPacket()));
    }

    static double ping(Object object) {
        if (object != line) {
            line = object;
            SENT.clear();
            ping = -1.0;
        }

        return ping;
    }

    private static void sent(Packet packet) {
        int i =
                packet instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket
                        ? serverboundUseItemOnPacket.sequence()
                        : (packet instanceof ServerboundUseItemPacket serverboundUseItemPacket
                                ? serverboundUseItemPacket.sequence()
                                : -1);
        if (i >= 0) {
            if (SENT.size() > 64) {
                SENT.clear();
            }

            SENT.put(i, System.nanoTime());
        }
    }

    private static void heard(Packet packet) {
        if (packet instanceof ClientboundBlockChangedAckPacket clientboundBlockChangedAckPacket) {
            Long long_ = (Long) SENT.remove(clientboundBlockChangedAckPacket.sequence());
            SENT.keySet()
                    .removeIf(integer -> integer < clientboundBlockChangedAckPacket.sequence());
            if (long_ != null) {
                double d = Math.max(1.0, (System.nanoTime() - long_) / 1000000.0 - 25.0);
                ping = ping < 0.0 ? d : ping + (d - ping) * 0.25;
            }
        }
    }
}
