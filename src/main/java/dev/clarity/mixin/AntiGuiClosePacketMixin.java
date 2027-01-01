package dev.clarity.mixin;

import dev.clarity.modules.utility.AntiGuiClose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class AntiGuiClosePacketMixin {
    @Redirect(
            method = "handleContainerClose",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/player/LocalPlayer;clientSideCloseContainer()V"))
    private void cl$serverClose(LocalPlayer localPlayer) {
        boolean bl = false;

        try {
            bl = AntiGuiClose.onServerClose();
        } catch (Throwable throwable) {
        }

        if (!bl) {
            localPlayer.clientSideCloseContainer();
        }
    }

    @Inject(method = "handleOpenScreen", at = @At("HEAD"))
    private void cl$openStart(
            ClientboundOpenScreenPacket clientboundOpenScreenPacket, CallbackInfo callbackInfo) {
        if (Minecraft.getInstance().isSameThread()) {
            AntiGuiClose.serverOpening = true;
        }
    }

    @Inject(method = "handleOpenScreen", at = @At("RETURN"))
    private void cl$openEnd(
            ClientboundOpenScreenPacket clientboundOpenScreenPacket, CallbackInfo callbackInfo) {
        AntiGuiClose.serverOpening = false;
    }
}
