package dev.clarity.mixin;

import dev.clarity.nvg.ChatHud;
import dev.clarity.nvg.DynamicIslandHud;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class CustomChatScreenMixin {
    @Shadow
    private boolean insertionClickMode() {
        throw new AssertionError();
    }

    @Shadow
    private boolean handleComponentClicked(Style style, boolean bl) {
        throw new AssertionError();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void cl$customChatClick(
            MouseButtonEvent mouseButtonEvent,
            boolean bl,
            CallbackInfoReturnable callbackInfoReturnable) {
        if (mouseButtonEvent.button() == 1 && DynamicIslandHud.mouseClicked()) {
            callbackInfoReturnable.setReturnValue(true);
        } else if (mouseButtonEvent.button() == 1 && ChatHud.active()) {
            Style style = ChatHud.hovered();
            if (style != null && this.handleComponentClicked(style, this.insertionClickMode())) {
                callbackInfoReturnable.setReturnValue(true);
            }
        }
    }
}
