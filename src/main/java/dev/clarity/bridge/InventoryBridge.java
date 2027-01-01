package dev.clarity.bridge;

import dev.clarity.Unload;
import dev.clarity.render.glide.SlotMotion;
import dev.clarity.render.inventory.InventoryFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InventoryBridge {
    private InventoryBridge() {}

    public static void closing(Object object) {
        try {
            if (!Unload.isUnloaded()) {
                InventoryFx.onSetScreen(object);
            }
        } catch (Throwable throwable) {
        }
    }

    public static void drawGhost(Object object) {
        try {
            if (!Unload.isUnloaded()) {
                InventoryFx.drawGhost((GuiGraphicsExtractor) object);
            }
        } catch (Throwable throwable) {
        }
    }

    public static void beginScreen(Object object, Object object1) {
        try {
            if (!Unload.isUnloaded()) {
                InventoryFx.beginScreen(object, (GuiGraphicsExtractor) object1);
            }
        } catch (Throwable throwable) {
        }
    }

    public static void endScreen(Object object, Object object1) {
        try {
            InventoryFx.endScreen(object, (GuiGraphicsExtractor) object1);
        } catch (Throwable throwable) {
        }
    }

    public static boolean hidesBackground(Object object) {
        try {
            return InventoryFx.cancelVanillaBackground(object);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean beforeHighlight(Object object) {
        try {
            if (InventoryFx.cancelVanillaHighlight(Minecraft.getInstance().gui.screen())) {
                return true;
            }

            InventoryFx.beforeHighlight((GuiGraphicsExtractor) object);
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void afterHighlight(Object object) {
        try {
            InventoryFx.afterHighlight((GuiGraphicsExtractor) object);
        } catch (Throwable throwable) {
        }
    }

    public static void beforeSlot(Object object, Object object1) {
        try {
            if (((Slot) object1).isActive()) {
                InventoryFx.beforeSlot(
                        Minecraft.getInstance().gui.screen(),
                        (GuiGraphicsExtractor) object,
                        (Slot) object1);
            }
        } catch (Throwable throwable) {
        }
    }

    public static void afterSlot(Object object) {
        try {
            InventoryFx.afterSlot((GuiGraphicsExtractor) object);
        } catch (Throwable throwable) {
        }
    }

    public static void nextFrame() {
        try {
            SlotMotion.nextFrame();
        } catch (Throwable throwable) {
        }
    }

    public static Object shownHud(Object object, int i) {
        try {
            if (i >= 1 && i <= 9) {
                return SlotMotion.shownHud(i - 1, (ItemStack) object);
            }

            if (i == 10) {
                return SlotMotion.shownHud(40, (ItemStack) object);
            }
        } catch (Throwable throwable) {
        }

        return object;
    }

    public static void drawHud(Object object) {
        try {
            SlotMotion.drawHud((GuiGraphicsExtractor) object);
        } catch (Throwable throwable) {
        }
    }

    public static Object shownSlot(Object object) {
        return shownSlot(object, Minecraft.getInstance().gui.screen());
    }

    public static Object shownSlot(Object object, Object object1) {
        ItemStack itemStack = ((Slot) object).getItem();

        try {
            return SlotMotion.shownSlot(object1, (Slot) object, itemStack);
        } catch (Throwable throwable) {
            return itemStack;
        }
    }

    public static Object shownCarried(Object object, Object object1) {
        try {
            return SlotMotion.shownCarried(object1, (ItemStack) object);
        } catch (Throwable throwable) {
            return object;
        }
    }

    public static void drawScreen(Object object, Object object1) {
        try {
            SlotMotion.drawScreen(object, (GuiGraphicsExtractor) object1);
        } catch (Throwable throwable) {
        }
    }
}
