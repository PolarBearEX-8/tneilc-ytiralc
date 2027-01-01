package dev.clarity.mixin;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import java.util.List;
import dev.clarity.modules.visual.CustomChat;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class CustomChatMixin {
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List trimmedMessages;

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Component cl$customChatAdd(Component component) {
        try {
            return CustomChat.onAdd(component, this.allMessages, this.trimmedMessages);
        } catch (Throwable throwable) {
            return component;
        }
    }

    @Inject(method = "addMessage", at = @At("TAIL"))
    private void cl$customChatAfter(CallbackInfo callbackInfo) {
        try {
            CustomChat.afterAdd(this.allMessages);
        } catch (Throwable throwable) {
        }
    }

    @ModifyConstant(
            method = {"addMessageToQueue", "addMessageToDisplayQueue"},
            constant = @Constant(intValue = 100))
    private int cl$customChatHistory(int i) {
        return CustomChat.historyLimit(i);
    }

    @ModifyVariable(
            method =
                    "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private ChatGraphicsAccess cl$customChatDraw(ChatGraphicsAccess chatGraphicsAccess) {
        try {
            return CustomChat.decorate(chatGraphicsAccess);
        } catch (Throwable throwable) {
            return chatGraphicsAccess;
        }
    }

    @Inject(method = "lambda$extractRenderState$1", at = @At("HEAD"), require = 0)
    private static void cl$customChatBgLine(
            int i,
            int j,
            ChatGraphicsAccess chatGraphicsAccess,
            int k,
            float g,
            Line line,
            int l,
            float f,
            CallbackInfo callbackInfo) {
        CustomChat.currentLine = line;
        CustomChat.currentAlpha = f;
    }

    @Inject(method = "lambda$extractRenderState$1", at = @At("RETURN"), require = 0)
    private static void cl$customChatBgLineEnd(
            int i,
            int j,
            ChatGraphicsAccess chatGraphicsAccess,
            int k,
            float f,
            Line line,
            int l,
            float g,
            CallbackInfo callbackInfo) {
        CustomChat.currentLine = null;
    }
}
