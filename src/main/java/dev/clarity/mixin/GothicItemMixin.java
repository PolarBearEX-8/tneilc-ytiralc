package dev.clarity.mixin;

import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class GothicItemMixin {
    @Inject(method = "updateForTopItem", at = @At("RETURN"), require = 0)
    private void clarity$gothicItem(
            ItemStackRenderState itemStackRenderState,
            ItemStack itemStack,
            ItemDisplayContext itemDisplayContext,
            Level level,
            ItemOwner itemOwner,
            int i,
            CallbackInfo callbackInfo) {
        try {
            GothicArms.item(itemStackRenderState, itemStack, itemDisplayContext, itemOwner);
        } catch (Throwable throwable) {
        }
    }
}
