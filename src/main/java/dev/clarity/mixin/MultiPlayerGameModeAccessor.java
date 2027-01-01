package dev.clarity.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Accessor("destroyDelay")
    int getDestroyDelay();

    @Accessor("destroyDelay")
    void setDestroyDelay(int i);

    @Accessor("destroyProgress")
    float getDestroyProgress();

    @Accessor("destroyProgress")
    void setDestroyProgress(float f);

    @Accessor("destroyingItem")
    ItemStack getDestroyingItem();

    @Accessor("destroyingItem")
    void setDestroyingItem(ItemStack itemStack);

    @Accessor("destroyBlockPos")
    BlockPos getDestroyBlockPos();

    @Accessor("carriedIndex")
    int clarity$carriedIndex();

    @Accessor("carriedIndex")
    void clarity$carriedIndex(int i);

    @Invoker("ensureHasSentCarriedItem")
    void clarity$ensureHasSentCarriedItem();
}
