package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class FakeBaseThrowMixin {
    @Inject(
            method =
                    "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"))
    private void cl$throwLocally(
            ItemStack itemStack,
            boolean bl,
            Prediction prediction,
            CallbackInfoReturnable callbackInfoReturnable) {
        if ((Object) this instanceof LocalPlayer localPlayer) {
            FakeSurroundings.dropped(localPlayer, itemStack);
        }
    }
}
