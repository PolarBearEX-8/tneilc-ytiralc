package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import dev.clarity.compat.GLFW;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public class MouseTweaks extends ModuleBase {
    private static MouseTweaks INSTANCE;
    private final Set<Slot> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    private final ArrayDeque<Slot> pending = new ArrayDeque<>();
    private AbstractContainerScreen screen;
    private boolean dragging;
    private double lastX;
    private double lastY;
    private long nextClickAt;

    public MouseTweaks() {
        super("Mouse Tweaks", "Utility");
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private void reset() {
        this.dragging = false;
        this.screen = null;
        this.visited.clear();
        this.pending.clear();
        this.nextClickAt = 0L;
    }

    private static boolean shiftDown(Minecraft minecraft) {
        long l = minecraft.getWindow().handle();
        return GLFW.glfwGetKey(l, 340) == 1 || GLFW.glfwGetKey(l, 344) == 1;
    }

    private static boolean cursorEmpty(AbstractContainerScreen abstractContainerScreen) {
        return abstractContainerScreen.getMenu().getCarried().isEmpty();
    }

    public static void onPress(
            AbstractContainerScreen abstractContainerScreen, MouseButtonEvent mouseButtonEvent) {
        MouseTweaks mouseTweaks = INSTANCE;
        if (mouseTweaks != null) {
            mouseTweaks.reset();
            if (mouseTweaks.isEnabled() && GLFW.button(mouseButtonEvent.button()) == 0) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null
                        && shiftDown(minecraft)
                        && cursorEmpty(abstractContainerScreen)) {
                    mouseTweaks.dragging = true;
                    mouseTweaks.screen = abstractContainerScreen;
                    mouseTweaks.lastX = mouseButtonEvent.x();
                    mouseTweaks.lastY = mouseButtonEvent.y();
                    Slot slot =
                            AccessorCompat.slotAt(
                                    abstractContainerScreen,
                                    mouseButtonEvent.x(),
                                    mouseButtonEvent.y());
                    if (slot != null) {
                        mouseTweaks.visited.add(slot);
                    }
                }
            }
        }
    }

    public static void onDrag(
            AbstractContainerScreen abstractContainerScreen, MouseButtonEvent mouseButtonEvent) {
        MouseTweaks mouseTweaks = INSTANCE;
        if (mouseTweaks != null
                && mouseTweaks.dragging
                && mouseTweaks.screen == abstractContainerScreen
                && GLFW.button(mouseButtonEvent.button()) == 0) {
            Minecraft minecraft = Minecraft.getInstance();
            double d = mouseButtonEvent.x();
            double e = mouseButtonEvent.y();
            if (minecraft.player != null
                    && mouseTweaks.isEnabled()
                    && shiftDown(minecraft)
                    && cursorEmpty(abstractContainerScreen)) {
                double f = d - mouseTweaks.lastX;
                double g = e - mouseTweaks.lastY;
                int i = Math.max(1, (int) Math.ceil(Math.sqrt(f * f + g * g) / 4.0));

                for (int j = 1; j <= i; j++) {
                    double h = (double) j / i;
                    Slot slot =
                            AccessorCompat.slotAt(
                                    abstractContainerScreen,
                                    mouseTweaks.lastX + f * h,
                                    mouseTweaks.lastY + g * h);
                    if (slot != null && mouseTweaks.visited.add(slot)) {
                        mouseTweaks.pending.add(slot);
                    }
                }

                mouseTweaks.lastX = d;
                mouseTweaks.lastY = e;
                mouseTweaks.flush(minecraft, abstractContainerScreen);
            } else {
                mouseTweaks.lastX = d;
                mouseTweaks.lastY = e;
            }
        }
    }

    public static void onRelease(MouseButtonEvent mouseButtonEvent) {
        MouseTweaks mouseTweaks = INSTANCE;
        if (mouseTweaks != null && GLFW.button(mouseButtonEvent.button()) == 0) {
            mouseTweaks.dragging = false;
            mouseTweaks.pending.clear();
            mouseTweaks.visited.clear();
            mouseTweaks.screen = null;
        }
    }

    private void flush(Minecraft minecraft, AbstractContainerScreen abstractContainerScreen) {
        long l = Math.max(0, Math.round((Float) this.getSetting("Interval", 0.0F)));

        while (!this.pending.isEmpty()) {
            long m = System.currentTimeMillis();
            if (m < this.nextClickAt) {
                return;
            }

            Slot slot = (Slot) this.pending.poll();
            if (slot.hasItem()
                    && slot.allowModification(minecraft.player)
                    && slot.mayPickup(minecraft.player)) {
                AccessorCompat.slotClicked(
                        abstractContainerScreen, slot, slot.index, 0, ContainerInput.QUICK_MOVE);
                if (l > 0L) {
                    this.nextClickAt = m + l;
                    return;
                }
            }
        }
    }

    @Override
    public void onTick() {
        if (this.dragging) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.gui.screen() == this.screen) {
                this.flush(minecraft, this.screen);
            } else {
                this.reset();
            }
        }
    }
}
