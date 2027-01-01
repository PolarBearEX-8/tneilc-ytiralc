package dev.clarity.mixin;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.utility.FakePlayer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    @Unique private boolean mpgm$swapActive = false;
    @Unique private float mpgm$savedYRot = 0.0F;
    @Unique private float mpgm$savedXRot = 0.0F;

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void mpgm$attackHead(Player player, Entity entity, CallbackInfo callbackInfo) {
        if (FakePlayer.onLocalAttack(entity)) {
            player.resetAttackStrengthTicker();
            callbackInfo.cancel();
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void mpgm$useItemHead(
            Player player,
            InteractionHand interactionHand,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (NoSlow.blocksUse()) {
            callbackInfoReturnable.setReturnValue(InteractionResult.PASS);
        } else if (!AimAssist.hasSilentRotation()) {
            this.mpgm$swapActive = false;
        } else {
            float[] f = LocalPlayerRotationState.upcoming(player);
            float g = f[0];
            float h = f[1];
            float i = player.getYRot();
            float j = player.getXRot();
            if (g == i && h == j) {
                this.mpgm$swapActive = false;
            } else {
                this.mpgm$savedYRot = i;
                this.mpgm$savedXRot = j;
                this.mpgm$swapActive = true;
                AimAssist.commitUseItemRotation(g, h);
                player.setYRot(g);
                player.setXRot(h);
            }
        }
    }

    @Inject(method = "useItem", at = @At("RETURN"))
    private void mpgm$useItemReturn(
            Player player,
            InteractionHand interactionHand,
            CallbackInfoReturnable callbackInfoReturnable) {
        NoSlow.afterUse(interactionHand);
        if (this.mpgm$swapActive) {
            this.mpgm$swapActive = false;
            player.setYRot(this.mpgm$savedYRot);
            player.setXRot(this.mpgm$savedXRot);
        }
    }
}
