package dev.clarity.bridge;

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
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class MouseHandlerBridge {
    private MouseHandlerBridge() {}

    public static boolean onMouseButton(long l, MouseButtonInfo mouseButtonInfo, int i) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || Unload.isUnloaded()) {
                return false;
            }

            int j = GLFW.button(mouseButtonInfo.button());
            if (HudLayout.isEditing()) {
                if (minecraft.gui.screen() == null) {
                    HudLayout.onMouseButton(j, i);
                    return true;
                }

                HudLayout.exitNoGrab();
            }

            if (minecraft.gui.screen() != null) {
                return false;
            }

            if (Gui3DRenderer.onMouseButton(j, i)) {
                return true;
            }

            if (i == 1 && j == 2 && MiddleClickFriend.onMiddleClick()) {
                KeybindHandler.onMouseEvent(j, true);
                return true;
            }

            if (i == 1) {
                KeybindHandler.onMouseEvent(j, true);
            } else if (i == 0) {
                KeybindHandler.onMouseEvent(j, false);
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static boolean onScroll(long l, double e, double d) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || Unload.isUnloaded()) {
                return false;
            }

            if (HudLayout.isEditing() && minecraft.gui.screen() == null) {
                HudLayout.onScroll(d);
                return true;
            }

            if (minecraft.gui.screen() != null) {
                return false;
            }

            if (Gui3DRenderer.onScroll(d)) {
                return true;
            }

            if (d != 0.0 && GothicArms.scroll(d)) {
                return true;
            }

            if (Zoom.consumesScroll() && d != 0.0) {
                Zoom.scroll(d);
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void turnPlayer(LocalPlayer localPlayer, double d, double e) {
        try {
            if (EmoteWheel.consumeLook(d, e)) {
                return;
            }

            if (GothicArms.turn(d, e)) {
                return;
            }

            if (Freelook.isActive() && !Freecam.isActive()) {
                Freelook.turn(d, e);
                return;
            }

            if (!Freecam.isActive()) {
                double f = Zoom.sensitivity() * GothicArms.sensitivity();
                localPlayer.turn(d * f, e * f);
                return;
            }

            Freecam.cameraYaw = Mth.wrapDegrees(Freecam.cameraYaw + (float) (d * 0.15));
            Freecam.cameraPitch =
                    Nums.clamp(Freecam.cameraPitch + (float) (e * 0.15), -90.0F, 90.0F);
        } catch (Throwable throwable1) {
            try {
                localPlayer.turn(d, e);
            } catch (Throwable throwable) {
            }
        }
    }
}
