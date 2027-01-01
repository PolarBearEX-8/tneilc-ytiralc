package dev.clarity.mixin;

import dev.clarity.nvg.ChatHud;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class CustomChatRenderMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
            at = @At("HEAD"),
            cancellable = true)
    private void cl$hideVanillaChat(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Font font,
            int i,
            DisplayMode displayMode,
            boolean bl,
            CallbackInfo callbackInfo) {
        if (ChatHud.active()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "captureClickableText", at = @At("HEAD"), cancellable = true)
    private void cl$noVanillaHits(
            ActiveTextCollector activeTextCollector,
            int i,
            int j,
            DisplayMode displayMode,
            CallbackInfo callbackInfo) {
        if (ChatHud.active()) {
            callbackInfo.cancel();
        }
    }
}
