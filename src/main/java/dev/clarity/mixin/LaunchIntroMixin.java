package dev.clarity.mixin;

import dev.clarity.menu.LaunchIntro;
import dev.clarity.menu.MainMenuScreen;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.menu.NightScene;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class LaunchIntroMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ReloadInstance reload;
    @Shadow private long fadeOutStart;
    @Shadow @Final private boolean fadeIn;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void cl$hold(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (LaunchIntro.waiting()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void cl$launch(GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (LaunchIntro.waiting()) {
            if (this.fadeIn) {
                LaunchIntro.cancel();
            } else {
                boolean bl = this.fadeOutStart > -1L;
                boolean bl1 = bl && NightScene.prepare();
                LaunchIntro.loading(bl1 ? 1.0F : this.reload.getActualProgress() * 0.96F);
                if (bl && !(this.minecraft.gui.screen() instanceof MainMenuScreen)) {
                    LaunchIntro.cancel();
                } else {
                    MenuRenderer.bare(guiGraphicsExtractor, LaunchIntro::text);
                    if (bl1 && LaunchIntro.loaded()) {
                        LaunchIntro.handOver();
                        this.minecraft.gui.setOverlay(null);
                    }

                    if (MenuRenderer.hasFailed()) {
                        LaunchIntro.cancel();
                    } else {
                        callbackInfo.cancel();
                    }
                }
            }
        }
    }
}
