package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeSurroundings;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class FakeBaseUseMixin {
    @Unique private BlockState cl$breaking;

    @Inject(method = "startPrediction", at = @At("HEAD"), cancellable = true)
    private void cl$localAction(
            ClientLevel clientLevel, PredictiveAction predictiveAction, CallbackInfo callbackInfo) {
        if (FakeSurroundings.frozen()) {
            FakeSurroundings.act(predictiveAction);
            callbackInfo.cancel();
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void cl$useFake(
            LocalPlayer localPlayer,
            InteractionHand interactionHand,
            BlockHitResult blockHitResult,
            CallbackInfoReturnable callbackInfoReturnable) {
        InteractionResult interactionResult =
                FakeSurroundings.use(localPlayer, interactionHand, blockHitResult.getBlockPos());
        if (interactionResult != null) {
            callbackInfoReturnable.setReturnValue(interactionResult);
        }
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void cl$interactFake(
            Player player,
            Entity entity,
            EntityHitResult entityHitResult,
            InteractionHand interactionHand,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (player instanceof LocalPlayer localPlayer
                && FakeSurroundings.touch(localPlayer, interactionHand, entity)) {
            callbackInfoReturnable.setReturnValue(
                    FakeSurroundings.frozen() ? InteractionResult.SUCCESS : InteractionResult.FAIL);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void cl$attackFake(Player player, Entity entity, CallbackInfo callbackInfo) {
        if (player instanceof LocalPlayer localPlayer
                && FakeSurroundings.punch(localPlayer, entity)) {
            player.resetAttackStrengthTicker();
            callbackInfo.cancel();
        }
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void cl$beforeBreak(BlockPos blockPos, CallbackInfoReturnable callbackInfoReturnable) {
        this.cl$breaking = FakeSurroundings.breaking(blockPos);
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void cl$afterBreak(BlockPos blockPos, CallbackInfoReturnable callbackInfoReturnable) {
        if (this.cl$breaking != null && (Boolean) callbackInfoReturnable.getReturnValue()) {
            FakeSurroundings.broke(blockPos.immutable(), this.cl$breaking);
        }

        this.cl$breaking = null;
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void cl$digFake(
            BlockPos blockPos, Direction direction, CallbackInfoReturnable callbackInfoReturnable) {
        if (FakeSurroundings.blocksDigging(blockPos) || GothicArms.blocksDigging()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void cl$keepDiggingFake(
            BlockPos blockPos, Direction direction, CallbackInfoReturnable callbackInfoReturnable) {
        if (FakeSurroundings.blocksDigging(blockPos) || GothicArms.blocksDigging()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}
