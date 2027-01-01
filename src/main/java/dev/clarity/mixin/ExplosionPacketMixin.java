package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.modules.visual.Spill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ExplosionPacketMixin {
    @Inject(method = "handleExplosion", at = @At("HEAD"), require = 0)
    private void clarity$spill(
            ClientboundExplodePacket clientboundExplodePacket, CallbackInfo callbackInfo) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || !minecraft.isSameThread() || minecraft.level == null) {
                return;
            }

            Spill.onExplosion(clientboundExplodePacket);
        } catch (Throwable throwable) {
        }
    }

    @WrapWithCondition(
            method =
                    "lambda$handleExplosion$1(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/particles/ParticleOptions;)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean clarity$explosionEmitter(
            ClientLevel clientLevel,
            ParticleOptions particleOptions,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i) {
        return !NoRender.hideExplosionParticlesAt(d, e, f);
    }
}
