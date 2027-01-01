package dev.clarity.bridge;

import dev.clarity.menu.LaunchIntro;
import dev.clarity.menu.MainMenuScreen;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.menu.NightScene;
import dev.clarity.modules.utility.MouseTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.server.packs.resources.ReloadInstance;

public final class ScreenBridge {
    private ScreenBridge() {}

    public static void mousePress(Object object, Object object1) {
        try {
            MouseTweaks.onPress((AbstractContainerScreen) object, (MouseButtonEvent) object1);
        } catch (Throwable throwable) {
        }
    }

    public static void mouseDrag(Object object, Object object1) {
        try {
            MouseTweaks.onDrag((AbstractContainerScreen) object, (MouseButtonEvent) object1);
        } catch (Throwable throwable) {
        }
    }

    public static void mouseRelease(Object object) {
        try {
            MouseTweaks.onRelease((MouseButtonEvent) object);
        } catch (Throwable throwable) {
        }
    }

    public static boolean launchWaiting() {
        try {
            return LaunchIntro.waiting();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean launchIntro(Object object, Object object1, long l, boolean bl) {
        try {
            if (!LaunchIntro.waiting()) {
                return false;
            }

            if (bl) {
                LaunchIntro.cancel();
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            boolean bl1 = l > -1L;
            boolean bl2 = bl1 && NightScene.prepare();
            LaunchIntro.loading(
                    bl2 ? 1.0F : ((ReloadInstance) object1).getActualProgress() * 0.96F);
            if (bl1 && !(minecraft.gui.screen() instanceof MainMenuScreen)) {
                LaunchIntro.cancel();
                return false;
            }

            MenuRenderer.bare((GuiGraphicsExtractor) object, LaunchIntro::text);
            if (bl2 && LaunchIntro.loaded()) {
                LaunchIntro.handOver();
                minecraft.gui.setOverlay(null);
            }

            if (MenuRenderer.hasFailed()) {
                LaunchIntro.cancel();
                return false;
            } else {
                return true;
            }
        } catch (Throwable throwable) {
            LaunchIntro.cancel();
            return false;
        }
    }
}
