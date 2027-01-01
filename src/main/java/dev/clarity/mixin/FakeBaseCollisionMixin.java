package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockCollisions.class)
public class FakeBaseCollisionMixin {
    @Shadow @Final private CollisionGetter collisionGetter;

    @WrapOperation(
            method = "computeNext",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cl$walkThrough(
            BlockGetter blockGetter, BlockPos blockPos, Operation operation) {
        BlockState blockState = (BlockState) operation.call(new Object[] {blockGetter, blockPos});
        return this.collisionGetter instanceof ClientLevel
                ? FakeSurroundings.walkState(blockState, blockPos)
                : blockState;
    }
}
