package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.clarity.render.StreamProofOverlay;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class StreamProofGuiSplitMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$streamProofGuiSplit(CallbackInfo callbackInfo) {
        try {
            if (!StreamProofOverlay.wantsGuiSplit()) {
                return;
            }

            GuiRenderer guiRenderer = (GuiRenderer) (Object) this;
            if (StreamProofOverlay.guiSplit(() -> guiRenderer.render())) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @WrapWithCondition(
            method = "*",
            require = 0,
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;reset()V"))
    private boolean clarity$keepGuiStateForSplit(GuiRenderState guiRenderState) {
        return !StreamProofOverlay.keepGuiState();
    }
}
