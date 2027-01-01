package dev.clarity.mixin;

import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin {
    @Inject(method = "genericsFtw", at = @At("HEAD"), cancellable = true)
    private static void cl$onPacketReceive(
            Packet packet, PacketListener packetListener, CallbackInfo callbackInfo) {
        EventPacketReceive eventPacketReceive =
                PerPacketEvents.fire(new EventPacketReceive(packet));
        if (eventPacketReceive.isCancelled()) {
            callbackInfo.cancel();
        }
    }
}
