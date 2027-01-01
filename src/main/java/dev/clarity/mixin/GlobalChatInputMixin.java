package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.friends.online.DirectMessages;
import dev.clarity.friends.online.GlobalChat;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class GlobalChatInputMixin {
    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true, require = 0)
    private void clarity$globalChat(String string, boolean bl, CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            try {
                if (DirectMessages.intercept(string, bl) || GlobalChat.intercept(string, bl)) {
                    callbackInfo.cancel();
                }
            } catch (Throwable throwable) {
            }
        }
    }
}
