package dev.clarity.mixin;

import dev.clarity.modules.combat.AutoJumpReset;
import dev.clarity.modules.movement.NoSlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class KnockbackJumpMixin {
    @Inject(method = "handleSetEntityMotion", at = @At("TAIL"))
    private void clarity$motionApplied(
            ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket,
            CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.isSameThread()
                && clientboundSetEntityMotionPacket.id() == minecraft.player.getId()) {
            AutoJumpReset.onKnockback();
        }
    }

    @Inject(method = "handleAddEntityMotion", at = @At("TAIL"))
    private void clarity$impulseApplied(
            ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket,
            CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.isSameThread()
                && clientboundAddEntityMotionPacket.id() == minecraft.player.getId()
                && !NoSlow.holdsHit()) {
            AutoJumpReset.onKnockback();
        }
    }
}
