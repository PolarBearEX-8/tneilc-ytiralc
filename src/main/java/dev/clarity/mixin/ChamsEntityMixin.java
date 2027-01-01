package dev.clarity.mixin;

import dev.clarity.modules.visual.Chams;
import dev.clarity.render.ChamsCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntityRenderer.class, priority = 500)
public abstract class ChamsEntityMixin {
    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState livingEntityRenderState);

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void chams$renderType(
            LivingEntityRenderState livingEntityRenderState,
            boolean bl,
            boolean bl1,
            boolean bl2,
            CallbackInfoReturnable callbackInfoReturnable) {
        RenderType renderType =
                Chams.beginEntity(
                        livingEntityRenderState,
                        () -> this.getTextureLocation(livingEntityRenderState),
                        bl,
                        bl1,
                        bl2);
        if (renderType != null) {
            callbackInfoReturnable.setReturnValue(renderType);
        }
    }

    @Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
    private void chams$modelTint(
            LivingEntityRenderState livingEntityRenderState,
            CallbackInfoReturnable callbackInfoReturnable) {
        Integer integer = Chams.modelTint(livingEntityRenderState);
        if (integer != null) {
            callbackInfoReturnable.setReturnValue(integer);
        }
    }

    @ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true)
    private SubmitNodeCollector chams$wrapCollector(SubmitNodeCollector submitNodeCollector) {
        if (!Chams.active()) {
            return submitNodeCollector;
        } else {
            return !((Object) this instanceof AvatarRenderer)
                    ? submitNodeCollector
                    : ChamsCollector.wrap(submitNodeCollector);
        }
    }
}
