package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public class FakeBaseLevelMixin {
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"), cancellable = true)
    private void cl$fakeBase(
            BlockPos blockPos, BlockState blockState, int i, CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.serverChanged(blockPos, blockState)) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"))
    private void cl$beforeLocalChange(
            BlockPos blockPos,
            BlockState blockState,
            int i,
            int j,
            CallbackInfoReturnable callbackInfoReturnable) {
        FakeSurroundings.localChange((ClientLevel) (Object) this, blockPos);
    }

    @Inject(
            method =
                    "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("RETURN"))
    private void cl$afterLocalChange(
            BlockPos blockPos,
            BlockState blockState,
            int i,
            int j,
            CallbackInfoReturnable callbackInfoReturnable) {
        FakeSurroundings.localChanged((ClientLevel) (Object) this, blockPos);
    }
}
