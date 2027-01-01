package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.clickgui.ClickGuiRenderer;
import dev.clarity.clickgui.ClickGuiScreen;
import dev.clarity.clickgui.Gui3DRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class ClickGuiSceneMixin {
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void clarity$captureClickGuiScene(CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            if (Minecraft.getInstance().gui.screen() instanceof ClickGuiScreen clickGuiScreen) {
                ClickGuiRenderer.captureScene(clickGuiScreen.gui());
            }

            Gui3DRenderer.renderWorld();
        }
    }
}
