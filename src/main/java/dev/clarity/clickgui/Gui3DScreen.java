package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.TextInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class Gui3DScreen extends Screen {
    public Gui3DScreen() {
        super(Component.literal("Clarity"));
        Gui3DRenderer.cursorMode = true;
        Minecraft minecraft = Minecraft.getInstance();
        Gui3DRenderer.cursor(
                minecraft.getWindow().getWidth() / 2.0, minecraft.getWindow().getHeight() / 2.0);
    }

    private static ClickGui gui() {
        return Gui3DRenderer.gui();
    }

    private static double px(double d) {
        return d * Minecraft.getInstance().getWindow().getGuiScale();
    }

    private static float[] at(double d, double e) {
        Gui3DRenderer.cursor(px(d), px(e));
        return Gui3DRenderer.toGui(true);
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor) {
        Minecraft minecraft = Minecraft.getInstance();
        if (gui() == null || !Gui3DRenderer.wantsKeyboard()) {
            minecraft.execute(
                    () -> {
                        if (minecraft.gui.screen() == this) {
                            minecraft.gui.setScreen(null);
                        }
                    });
        }
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor) {}

    protected void init() {
        TextInput.start(this);
    }

    public void removed() {
        Gui3DRenderer.cursorMode = false;
    }

    public void mouseMoved(double d, double e) {
        ClickGui clickGui = gui();
        if (clickGui != null) {
            float[] f = at(d, e);
            clickGui.mouseMove(f[0], f[1]);
        }
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        ClickGui clickGui = gui();
        if (clickGui == null) {
            return true;
        }

        float[] f = at(mouseButtonEvent.x(), mouseButtonEvent.y());
        clickGui.mouseDown(f[0], f[1], GLFW.button(mouseButtonEvent.button()));
        return true;
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        ClickGui clickGui = gui();
        if (clickGui == null) {
            return true;
        }

        float[] f = at(mouseButtonEvent.x(), mouseButtonEvent.y());
        clickGui.mouseUp(f[0], f[1], GLFW.button(mouseButtonEvent.button()));
        return true;
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double e) {
        ClickGui clickGui = gui();
        if (clickGui == null) {
            return true;
        }

        float[] f = at(mouseButtonEvent.x(), mouseButtonEvent.y());
        clickGui.mouseMove(f[0], f[1]);
        return true;
    }

    public boolean mouseScrolled(double d, double e, double h, double f) {
        ClickGui clickGui = gui();
        if (clickGui == null) {
            return true;
        }

        float[] g = at(d, e);
        clickGui.scroll(g[0], g[1], (float) f);
        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        ClickGui clickGui = gui();
        if (clickGui != null) {
            clickGui.key(GLFW.key(keyEvent.key()), GLFW.mods(keyEvent.modifiers()));
        }

        return true;
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        ClickGui clickGui = gui();
        if (clickGui != null) {
            clickGui.chars(characterEvent.codepointAsString());
        }

        return true;
    }

    public boolean shouldCloseOnEsc() {
        return false;
    }

    public boolean isPauseScreen() {
        return false;
    }
}
