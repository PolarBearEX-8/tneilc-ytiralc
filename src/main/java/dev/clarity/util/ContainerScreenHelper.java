package dev.clarity.util;

import java.lang.reflect.Method;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

public final class ContainerScreenHelper {
    private static final Method HANDLE_INV_CLICK;
    private static final Object CLICK_TYPE_SWAP;
    private static final Object CLICK_TYPE_QUICK_MOVE;
    private static final Object CLICK_TYPE_PICKUP;

    private ContainerScreenHelper() {}

    public static Slot getHoveredSlot(AbstractContainerScreen abstractContainerScreen) {
        return abstractContainerScreen == null
                ? null
                : AccessorCompat.hoveredSlot(abstractContainerScreen);
    }

    public static void swapToOffhand(
            MultiPlayerGameMode multiPlayerGameMode, int i, int j, LocalPlayer localPlayer) {
        invokeClick(multiPlayerGameMode, i, j, 40, CLICK_TYPE_SWAP, localPlayer);
    }

    public static void swapToHotbar(
            MultiPlayerGameMode multiPlayerGameMode, int i, int j, int k, LocalPlayer localPlayer) {
        invokeClick(multiPlayerGameMode, i, j, k, CLICK_TYPE_SWAP, localPlayer);
    }

    public static void pickup(
            MultiPlayerGameMode multiPlayerGameMode, int i, int j, LocalPlayer localPlayer) {
        invokeClick(multiPlayerGameMode, i, j, 0, CLICK_TYPE_PICKUP, localPlayer);
    }

    public static void shiftClick(
            MultiPlayerGameMode multiPlayerGameMode, int i, int j, LocalPlayer localPlayer) {
        invokeClick(multiPlayerGameMode, i, j, 0, CLICK_TYPE_QUICK_MOVE, localPlayer);
    }

    private static void invokeClick(
            MultiPlayerGameMode multiPlayerGameMode,
            int i,
            int j,
            int k,
            Object object,
            LocalPlayer localPlayer) {
        if (HANDLE_INV_CLICK != null && object != null && multiPlayerGameMode != null) {
            try {
                HANDLE_INV_CLICK.invoke(multiPlayerGameMode, i, j, k, object, localPlayer);
            } catch (Throwable throwable) {
            }
        }
    }

    static {
        Method method = null;
        Object object = null;
        Object object1 = null;
        Object object2 = null;

        try {
            for (Method method1 : MultiPlayerGameMode.class.getDeclaredMethods()) {
                Class[] class_ = method1.getParameterTypes();
                if (class_.length == 5
                        && class_[0] == int.class
                        && class_[1] == int.class
                        && class_[2] == int.class
                        && class_[3].isEnum()
                        && class_[4] == Player.class
                        && method1.getReturnType() == void.class) {
                    method1.setAccessible(true);
                    method = method1;
                    Object[] objects = class_[3].getEnumConstants();
                    if (objects != null && objects.length > 2) {
                        object2 = objects[0];
                        object1 = objects[1];
                        object = objects[2];
                    }
                    break;
                }
            }
        } catch (Throwable throwable) {
        }

        HANDLE_INV_CLICK = method;
        CLICK_TYPE_SWAP = object;
        CLICK_TYPE_QUICK_MOVE = object1;
        CLICK_TYPE_PICKUP = object2;
    }
}
