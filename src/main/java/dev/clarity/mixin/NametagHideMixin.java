package dev.clarity.mixin;

import dev.clarity.modules.visual.Nametags;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class NametagHideMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void clarity$hideForNametags(
            Entity entity,
            EntityRenderState entityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (Nametags.hidesVanilla(entity)) {
                entityRenderState.nameTag = null;
                entityRenderState.scoreText = null;
            }
        } catch (Throwable throwable) {
        }
    }
}
