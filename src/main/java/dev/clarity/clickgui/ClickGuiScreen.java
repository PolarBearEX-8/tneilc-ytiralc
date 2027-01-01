package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.TextInput;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.menu.MenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ClickGuiScreen extends Screen {
    private final ClickGui gui;
    private final long openedAt = System.nanoTime();
    private boolean shiftArmed = false;
    private final Screen parent;
    private float mx = -1.0F;
    private float my = -1.0F;

    public ClickGuiScreen() {
        this(null);
    }

    public ClickGuiScreen(Screen screen) {
        super(Component.literal("Clarity"));
        this.parent = screen;
        if (this.parent instanceof MenuScreen menuScreen) {
            this.mx = menuScreen.mouseDX();
            this.my = menuScreen.mouseDY();
        }

        GuiData guiData = GuiData.get();
        ClickGuiRenderer.resetFailure();
        this.gui = new ClickGui(guiData, new ConfigStore(guiData));
        ClickGuiRenderer.resetScene();
    }

    public ClickGui gui() {
        return this.gui;
    }

    private float dx(double d) {
        Minecraft minecraft = Minecraft.getInstance();
        return (float)
                (d * minecraft.getWindow().getGuiScale() / ClickGuiRenderer.designScale(this.gui));
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor) {
        boolean bl = this.parent instanceof MenuScreen;
        ClickGuiRenderer.overMenu = bl;
        if (bl) {
            MenuRenderer.render(guiGraphicsExtractor, this.mx, this.my, (canvas, f, g) -> {});
        } else if (this.parent != null) {
            try {
                guiGraphicsExtractor.extractWithoutMouse(
                        () -> this.parent.extractRenderState(guiGraphicsExtractor));
            } catch (Throwable throwable) {
            }
        }

        ClickGuiRenderer.render(guiGraphicsExtractor, this.gui);
        if (ClickGuiRenderer.hasFailed()) {
            Minecraft minecraft1 = Minecraft.getInstance();
            minecraft1.execute(
                    () -> {
                        if (minecraft1.gui.screen() == this) {
                            minecraft1.gui.setScreen(this.parent);
                        }

                        try {
                            new ConfigStore(GuiData.get()).switchToWebGui();
                        } catch (Throwable throwable1) {
                        }

                        if (minecraft1.player != null) {
                            minecraft1.player.sendSystemMessage(Component.literal("§c[Clarity] The ClickGUI failed to draw, so GUI was switched to Web and opened in your browser. The error is in logs/latest.log (search \"ClickGUI frame failed\")."));
                        }
                    });
        } else {
            if (this.gui.isClosed()) {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.execute(
                        () -> {
                            if (minecraft.gui.screen() == this) {
                                minecraft.gui.setScreen(this.parent);
                            }
                        });
            }
        }
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor) {}

    public void mouseMoved(double d, double e) {
        this.gui.mouseMove(this.dx(d), this.dx(e));
        this.mx = MenuRenderer.toDesign(d);
        this.my = MenuRenderer.toDesign(e);
    }

    protected void init() {
        TextInput.start(this);
    }

    public void removed() {
        ClickGuiRenderer.overMenu = false;
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        this.gui.mouseDown(
                this.dx(mouseButtonEvent.x()),
                this.dx(mouseButtonEvent.y()),
                GLFW.button(mouseButtonEvent.button()));
        return true;
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        this.gui.mouseUp(
                this.dx(mouseButtonEvent.x()),
                this.dx(mouseButtonEvent.y()),
                GLFW.button(mouseButtonEvent.button()));
        return true;
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double e) {
        this.gui.mouseMove(this.dx(mouseButtonEvent.x()), this.dx(mouseButtonEvent.y()));
        return true;
    }

    public boolean mouseScrolled(double d, double e, double g, double f) {
        this.gui.scroll(this.dx(d), this.dx(e), (float) f);
        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() != 229
                || this.shiftArmed && System.nanoTime() - this.openedAt >= 250000000L) {
            this.gui.key(GLFW.key(keyEvent.key()), GLFW.mods(keyEvent.modifiers()));
            return true;
        } else {
            return true;
        }
    }

    public boolean keyReleased(KeyEvent keyEvent) {
        if (keyEvent.key() == 229) {
            this.shiftArmed = true;
        }

        return true;
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        this.gui.chars(characterEvent.codepointAsString());
        return true;
    }

    public boolean shouldCloseOnEsc() {
        return false;
    }

    public boolean isPauseScreen() {
        return this.parent != null && this.parent.isPauseScreen();
    }

    public void onClose() {
        this.gui.close();
    }
}
