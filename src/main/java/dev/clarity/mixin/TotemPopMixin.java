package dev.clarity.mixin;

import dev.clarity.modules.visual.Spill;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.TotemPop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemPopMixin {
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
    private void clarity$totemPop(
            ClientboundEntityEventPacket clientboundEntityEventPacket, CallbackInfo callbackInfo) {
        try {
            if (clientboundEntityEventPacket.getEventId() != 35) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || !minecraft.isSameThread() || minecraft.level == null) {
                return;
            }

            Entity entity = clientboundEntityEventPacket.getEntity(minecraft.level);
            TotemPop.onPop(entity);
            Spill.onTotem(entity);
            TotemDolls.onPop(entity);
        } catch (Throwable throwable) {
        }
    }
}
