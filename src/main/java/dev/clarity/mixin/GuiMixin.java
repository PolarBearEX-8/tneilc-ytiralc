package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.hotbar.HotbarRenderer;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.render.CrosshairRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class GuiMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void clarity$customCrosshair(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()
                && (GothicArms.hidesCrosshair()
                        || CrosshairRenderer.render(guiGraphicsExtractor))) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractCrosshair", at = @At("TAIL"))
    private void clarity$customCrosshairOverVanilla(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            CrosshairRenderer.renderOverVanilla(guiGraphicsExtractor);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void clarity$hotbarLateFallback(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            try {
                HotbarRenderer.lateFallback(
                        guiGraphicsExtractor, guiGraphicsExtractor.deltaTracker());
            } catch (Throwable throwable) {
            }
        }
    }

    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void clarity$noNausea(
            GuiGraphicsExtractor guiGraphicsExtractor, float f, CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelNausea()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void clarity$noPortal(
            GuiGraphicsExtractor guiGraphicsExtractor, float f, CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelPortal()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractSpyglassOverlay", at = @At("HEAD"), cancellable = true)
    private void clarity$noSpyglass(
            GuiGraphicsExtractor guiGraphicsExtractor, float f, CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelSpyglass()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void clarity$noScoreboard(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelScoreboard()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
    private void clarity$noVignette(
            GuiGraphicsExtractor guiGraphicsExtractor, Entity entity, CallbackInfo callbackInfo) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.shouldCancelVignette()) {
            callbackInfo.cancel();
        }
    }
}
