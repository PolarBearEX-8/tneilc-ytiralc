package dev.clarity.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import dev.clarity.modules.combat.FakeLag;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class FakeLagMixin implements FakeLag.Line {
    @Shadow private Channel channel;

    @Shadow
    private void doSendPacket(
            Packet packet, ChannelFutureListener channelFutureListener, boolean bl) {}

    @Override
    public Channel cl$channel() {
        return this.channel;
    }

    @Override
    public void cl$write(Packet packet, ChannelFutureListener channelFutureListener, boolean bl) {
        this.doSendPacket(packet, channelFutureListener, bl);
    }

    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void cl$hold(
            Packet packet,
            ChannelFutureListener channelFutureListener,
            boolean bl,
            CallbackInfo callbackInfo) {
        if (FakeSurroundings.mutes((Connection) (Object) this, packet)) {
            callbackInfo.cancel();
        } else {
            if (FakeLag.hold((Connection) (Object) this, packet, channelFutureListener)) {
                callbackInfo.cancel();
            }
        }
    }
}
