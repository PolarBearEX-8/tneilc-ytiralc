package dev.clarity.mixin;

import dev.clarity.modules.movement.NoSlow;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class NoSlowPacketMixin {
    @Unique
    private static final String ON_THREAD =
            "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V";

    @Inject(
            method = "handleSetEntityMotion",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$noSlowSetEntityMotion(
            ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket,
            CallbackInfo callbackInfo) {
        if (NoSlow.onServerPacket(clientboundSetEntityMotionPacket, (ClientPacketListener) (Object) this)) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleMovePlayer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$noSlowMovePlayer(
            ClientboundPlayerPositionPacket clientboundPlayerPositionPacket,
            CallbackInfo callbackInfo) {
        NoSlow.onServerPacket(clientboundPlayerPositionPacket, (ClientPacketListener) (Object) this);
    }

    @Inject(
            method = "handleSetEntityData",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$noSlowSetEntityData(
            ClientboundSetEntityDataPacket clientboundSetEntityDataPacket,
            CallbackInfo callbackInfo) {
        NoSlow.onServerPacket(clientboundSetEntityDataPacket, (ClientPacketListener) (Object) this);
    }

    @Inject(
            method = "handleEntityEvent",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$noSlowEntityEvent(
            ClientboundEntityEventPacket clientboundEntityEventPacket, CallbackInfo callbackInfo) {
        NoSlow.onServerPacket(clientboundEntityEventPacket, (ClientPacketListener) (Object) this);
    }

    @Inject(
            method = "handleAddEntityMotion",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$noSlowAddEntityMotion(
            ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket,
            CallbackInfo callbackInfo) {
        if (NoSlow.onServerPacket(clientboundAddEntityMotionPacket, (ClientPacketListener) (Object) this)) {
            callbackInfo.cancel();
        }
    }
}
