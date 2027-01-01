package dev.clarity.bridge;

import dev.clarity.Unload;
import dev.clarity.emote.EmoteWheel;
import dev.clarity.hotbar.HotbarRenderer;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.nvg.ArrayListRenderer;
import dev.clarity.render.CrosshairRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class GuiBridge {
    private GuiBridge() {}

    public static boolean onExtractCrosshair(Object object) {
        try {
            if (Unload.isUnloaded()) {
                return false;
            } else {
                return GothicArms.hidesCrosshair()
                        ? true
                        : CrosshairRenderer.render((GuiGraphicsExtractor) object);
            }
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelNausea() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelNausea();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelPortal() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelPortal();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelSpyglass() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelSpyglass();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelScoreboard() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelScoreboard();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelVignette() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelVignette();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void crosshairOverVanilla(Object object) {
        try {
            if (!Unload.isUnloaded()) {
                CrosshairRenderer.renderOverVanilla((GuiGraphicsExtractor) object);
            }
        } catch (Throwable throwable) {
        }
    }

    public static void onArrayListOverlay(Object object) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || Unload.isUnloaded()) {
                return;
            }

            ArrayListRenderer.render(
                    (GuiGraphicsExtractor) object,
                    minecraft.getWindow().getGuiScaledWidth(),
                    minecraft.getWindow().getGuiScaledHeight(),
                    minecraft.getWindow().getWidth(),
                    minecraft.getWindow().getHeight());
        } catch (Throwable throwable2) {
        }

        try {
            EmoteWheel.render((GuiGraphicsExtractor) object);
        } catch (Throwable throwable1) {
        }

        try {
            if (!Unload.isUnloaded()) {
                HotbarRenderer.lateFallback(
                        (GuiGraphicsExtractor) object,
                        ((GuiGraphicsExtractor) object).deltaTracker());
            }
        } catch (Throwable throwable) {
        }

        InventoryBridge.drawGhost(object);
    }
}
