package dev.clarity.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

public final class DirectSend {
    private static final ThreadLocal direct = ThreadLocal.withInitial(() -> new int[1]);
    private static final ThreadLocal batch = new ThreadLocal<>();

    private DirectSend() {}

    public static void begin() {
        if (batch.get() == null) {
            batch.set(new ArrayList<>());
        }
    }

    public static void flush() {
        List<Packet> list = (List) batch.get();
        batch.remove();
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        if (list != null && clientPacketListener != null) {
            for (int i = 0; i < list.size(); i++) {
                clientPacketListener
                        .getConnection()
                        .send((Packet) list.get(i), null, i == list.size() - 1);
            }
        }
    }

    public static boolean isDirect() {
        return ((int[]) direct.get())[0] > 0;
    }

    public static void send(Packet packet) {
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        if (clientPacketListener != null) {
            List<Packet> list = (List) batch.get();
            if (list != null) {
                list.add(packet);
            } else {
                int[] i = (int[]) direct.get();
                i[0]++;

                try {
                    clientPacketListener.send(packet);
                } finally {
                    i[0]--;
                }
            }
        }
    }

    public static void sendPosition(ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
        send(serverboundMovePlayerPacket);
        if (serverboundMovePlayerPacket.hasPosition()) {
            send(ServerboundClientTickEndPacket.INSTANCE);
        }
    }
}
