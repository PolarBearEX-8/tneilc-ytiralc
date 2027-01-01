package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class FakeBaseDropMixin {
    @Unique private ItemStack cl$dropping = ItemStack.EMPTY;

    @Inject(method = "dropItem", at = @At("HEAD"))
    private void cl$beforeDrop(LocalPlayer localPlayer, boolean bl, CallbackInfo callbackInfo) {
        ItemStack itemStack = localPlayer.getInventory().getSelectedItem();
        this.cl$dropping =
                FakeSurroundings.frozen()
                        ? itemStack.copyWithCount(
                                bl ? itemStack.getCount() : Math.min(1, itemStack.getCount()))
                        : ItemStack.EMPTY;
    }

    @Inject(method = "dropItem", at = @At("RETURN"))
    private void cl$afterDrop(LocalPlayer localPlayer, boolean bl, CallbackInfo callbackInfo) {
        FakeSurroundings.dropped(localPlayer, this.cl$dropping);
        this.cl$dropping = ItemStack.EMPTY;
    }
}
