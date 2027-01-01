package dev.clarity.mixin;

import dev.clarity.modules.utility.NameProtect;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderer.class, priority = 900)
public abstract class NameProtectNametagMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void cl$nameProtectNametag(
            Entity entity,
            EntityRenderState entityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        if (NameProtect.hidesNametag(entity)) {
            try {
                Component component = entityRenderState.nameTag;
                if (component == null) {
                    return;
                }

                Component component1 = NameProtect.replaceInTree(component);
                if (component1 != component) {
                    entityRenderState.nameTag = component1;
                }
            } catch (Exception exception) {
            }
        }
    }
}
