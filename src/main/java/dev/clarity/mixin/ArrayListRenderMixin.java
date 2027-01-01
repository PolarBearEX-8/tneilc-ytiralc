package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.nvg.ArrayListRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class ArrayListRenderMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void clarity$arrayListOverlay(
            GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && !Unload.isUnloaded()) {
            ArrayListRenderer.render(
                    guiGraphicsExtractor,
                    minecraft.getWindow().getGuiScaledWidth(),
                    minecraft.getWindow().getGuiScaledHeight(),
                    minecraft.getWindow().getWidth(),
                    minecraft.getWindow().getHeight());
            EmoteWheel.render(guiGraphicsExtractor);
        }
    }
}
