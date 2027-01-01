package dev.clarity.mixin;

import dev.clarity.PerPacketSendEvents;
import dev.clarity.event.EventPacketSend;
import dev.clarity.util.DirectSend;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class PacketSendMixin {
    @Inject(
            method = "send(Lnet/minecraft/network/protocol/Packet;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void cl$onPacketSend(Packet packet, CallbackInfo callbackInfo) {
        if (!DirectSend.isDirect()) {
            EventPacketSend eventPacketSend = PerPacketSendEvents.fire(new EventPacketSend(packet));
            if (eventPacketSend.isCancelled()) {
                callbackInfo.cancel();
            }
        }
    }
}
