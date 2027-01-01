package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.clarity.Unload;
import dev.clarity.clickgui.Gui3DRenderer;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Nums;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.utility.MiddleClickFriend;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.Freelook;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.Zoom;
import dev.clarity.nvg.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @WrapOperation(
            method = "turnPlayer(D)V",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void clarity$freecamRedirectTurn(
            LocalPlayer localPlayer, double d, double e, Operation operation) {
        if (!EmoteWheel.consumeLook(d, e)) {
            if (!GothicArms.turn(d, e)) {
                if (Freelook.isActive() && !Freecam.isActive()) {
                    Freelook.turn(d, e);
                } else if (!Freecam.isActive()) {
                    double f = Zoom.sensitivity() * GothicArms.sensitivity();
                    operation.call(new Object[] {localPlayer, d * f, e * f});
                } else {
                    Freecam.cameraYaw = Mth.wrapDegrees(Freecam.cameraYaw + (float) (d * 0.15));
                    Freecam.cameraPitch =
                            Nums.clamp(Freecam.cameraPitch + (float) (e * 0.15), -90.0F, 90.0F);
                }
            }
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void clarity$zoomScroll(long l, double e, double d, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && !Unload.isUnloaded()) {
            if (HudLayout.isEditing() && minecraft.gui.screen() == null) {
                HudLayout.onScroll(d);
                callbackInfo.cancel();
            } else if (minecraft.gui.screen() == null) {
                if (Gui3DRenderer.onScroll(d)) {
                    callbackInfo.cancel();
                } else if (d != 0.0 && GothicArms.scroll(d)) {
                    callbackInfo.cancel();
                } else {
                    if (Zoom.consumesScroll() && d != 0.0) {
                        Zoom.scroll(d);
                        callbackInfo.cancel();
                    }
                }
            }
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onMouseButton(
            long l, MouseButtonInfo mouseButtonInfo, int i, CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !Unload.isUnloaded()) {
            int j = GLFW.button(mouseButtonInfo.button());
            if (HudLayout.isEditing()) {
                if (minecraft.gui.screen() == null) {
                    HudLayout.onMouseButton(j, i);
                    callbackInfo.cancel();
                    return;
                }

                HudLayout.exitNoGrab();
            }

            if (minecraft.gui.screen() == null) {
                if (Gui3DRenderer.onMouseButton(j, i)) {
                    callbackInfo.cancel();
                } else if (i == 1 && j == 2 && MiddleClickFriend.onMiddleClick()) {
                    KeybindHandler.onMouseEvent(j, true);
                    callbackInfo.cancel();
                } else {
                    if (i == 1) {
                        KeybindHandler.onMouseEvent(j, true);
                    } else if (i == 0) {
                        KeybindHandler.onMouseEvent(j, false);
                    }
                }
            }
        }
    }
}
