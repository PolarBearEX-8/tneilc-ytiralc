package dev.clarity.mixin;

import dev.clarity.modules.combat.AutoCrystal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class CrystalKillMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
    private void clarity$crystalKill(
            ClientboundEntityEventPacket clientboundEntityEventPacket, CallbackInfo callbackInfo) {
        try {
            if (clientboundEntityEventPacket.getEventId() != 3) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || !minecraft.isSameThread() || minecraft.level == null) {
                return;
            }

            AutoCrystal.onEntityDeath(clientboundEntityEventPacket.getEntity(minecraft.level));
        } catch (Throwable throwable) {
        }
    }
}
