package dev.clarity.bridge;

import dev.clarity.PerPacketSendEvents;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.movement.AntiHunger;
import dev.clarity.util.DirectSend;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;

public final class PacketListenerBridge {
    private PacketListenerBridge() {}

    public static boolean onPacketSend(Packet packet) {
        try {
            if (DirectSend.isDirect()) {
                return false;
            }

            EventPacketSend eventPacketSend = PerPacketSendEvents.fire(new EventPacketSend(packet));
            return eventPacketSend.isCancelled();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static Packet antiHungerModify(Packet packet) {
        try {
            if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket
                    && !DirectSend.isDirect()) {
                AntiHunger antiHunger = AntiHunger.INSTANCE;
                return (Packet)
                        (antiHunger != null && antiHunger.isEnabled() && antiHunger.shouldSpoof()
                                ? modifyOnGround(serverboundMovePlayerPacket, false)
                                : packet);
            } else {
                return packet;
            }
        } catch (Throwable throwable) {
            return packet;
        }
    }

    private static ServerboundMovePlayerPacket modifyOnGround(
            ServerboundMovePlayerPacket serverboundMovePlayerPacket, boolean bl) {
        if (serverboundMovePlayerPacket instanceof PosRot posRot) {
            return new PosRot(
                    posRot.getX(0.0),
                    posRot.getY(0.0),
                    posRot.getZ(0.0),
                    posRot.getYRot(0.0F),
                    posRot.getXRot(0.0F),
                    bl,
                    posRot.horizontalCollision());
        } else if (serverboundMovePlayerPacket instanceof Pos pos) {
            return new Pos(
                    pos.getX(0.0), pos.getY(0.0), pos.getZ(0.0), bl, pos.horizontalCollision());
        } else {
            return (ServerboundMovePlayerPacket)
                    (serverboundMovePlayerPacket instanceof Rot rot
                            ? new Rot(
                                    rot.getYRot(0.0F),
                                    rot.getXRot(0.0F),
                                    bl,
                                    rot.horizontalCollision())
                            : new StatusOnly(
                                    bl, serverboundMovePlayerPacket.horizontalCollision()));
        }
    }
}
