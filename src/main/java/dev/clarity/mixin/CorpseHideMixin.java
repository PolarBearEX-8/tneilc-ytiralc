package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.worldfx.GoreFx;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class CorpseHideMixin {
    @Inject(
            method =
                    "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void clarity$hideCorpse(
            Entity entity,
            Frustum frustum,
            double d,
            double e,
            double f,
            float g,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (!Unload.isUnloaded() && entity != null) {
            if (ShaderEspRenderer.isHidden(entity.getId()) || GoreFx.hides(entity)) {
                callbackInfoReturnable.setReturnValue(false);
            }
        }
    }
}
