package dev.clarity.mixin;

import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.Unload;
import dev.clarity.friends.Friends;
import dev.clarity.modules.combat.CrystalAura;
import dev.clarity.modules.combat.HitSelect;
import dev.clarity.modules.combat.HitSwap;
import dev.clarity.modules.combat.StunWeb;
import dev.clarity.modules.combat.Triggerbot;
import dev.clarity.modules.utility.SilentTotem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftStartAttackMixin {
    @Shadow public LocalPlayer player;
    @Shadow public HitResult hitResult;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void cl$onStartAttack(CallbackInfoReturnable callbackInfoReturnable) {
        if (this.player != null && !Unload.isUnloaded()) {
            if (!CrystalAura.suppressAttack() && !SilentTotem.holdsClicks()) {
                HitResult hitResultx = HitSwap.spearReachHit(this.player, this.hitResult);
                if (hitResultx != null) {
                    this.hitResult = hitResultx;
                }

                Entity entity = null;
                if (this.hitResult != null && this.hitResult.getType() == Type.ENTITY) {
                    entity = ((EntityHitResult) (Object) this.hitResult).getEntity();
                }

                if (entity != null && Friends.blockHits(entity)) {
                    callbackInfoReturnable.setReturnValue(false);
                } else if (HitSelect.blocks(this.player, this.hitResult)) {
                    callbackInfoReturnable.setReturnValue(false);
                } else {
                    if (entity != null) {
                        Triggerbot.onManualAttack(entity);
                    }

                    if (entity != null && StunWeb.onManualAttack(entity)) {
                        callbackInfoReturnable.setReturnValue(false);
                    } else {
                        EventStartAttack eventStartAttack =
                                new EventStartAttack(this.player, entity);
                        PerAttackEvents.fire(eventStartAttack);
                        if (eventStartAttack.isCancelled()) {
                            callbackInfoReturnable.setReturnValue(false);
                        }
                    }
                }
            } else {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }
}
