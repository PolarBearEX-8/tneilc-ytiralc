package dev.clarity.mixin;

import dev.clarity.modules.visual.Backbling;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class WingsElytraMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$replaceElytraWithWings(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (avatar != Minecraft.getInstance().player) {
                return;
            }

            if (!Backbling.shouldReplaceElytra()) {
                return;
            }

            if (avatarRenderState.chestEquipment != null
                    && avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                avatarRenderState.chestEquipment = ItemStack.EMPTY;
            }
        } catch (Throwable throwable) {
        }
    }
}
