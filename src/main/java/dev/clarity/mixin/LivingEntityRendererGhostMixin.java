package dev.clarity.mixin;

import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.Emotes;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererGhostMixin {
    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState livingEntityRenderState);

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void cl$ghostRenderType(
            LivingEntityRenderState livingEntityRenderState,
            boolean bl,
            boolean bl1,
            boolean bl2,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (Emotes.isEmoteBody(livingEntityRenderState)) {
            callbackInfoReturnable.setReturnValue(null);
        } else {
            Overtick overtick = cl$overtick();
            if (overtick != null && overtick.isGhostState(livingEntityRenderState)) {
                callbackInfoReturnable.setReturnValue(
                        RenderTypes.entityTranslucentCull(
                                this.getTextureLocation(livingEntityRenderState)));
            }
        }
    }

    @Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
    private void cl$ghostModelTint(
            LivingEntityRenderState livingEntityRenderState,
            CallbackInfoReturnable callbackInfoReturnable) {
        Overtick overtick = cl$overtick();
        if (overtick != null && overtick.isGhostState(livingEntityRenderState)) {
            int i = overtick.ghostAlpha(livingEntityRenderState);
            callbackInfoReturnable.setReturnValue(i << 24 | 16777215);
        }
    }

    @Unique
    private static Overtick cl$overtick() {
        return (Overtick) ModuleRegistry.get("Overtick");
    }
}
