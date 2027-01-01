package dev.clarity.menu;

import dev.clarity.clickgui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class MenuScreen extends Screen {
    protected float mx = -1.0F;
    protected float my = -1.0F;
    protected float w = 1920.0F;
    protected float h = 1080.0F;
    protected final long openedAt = System.nanoTime();
    private long lastFrame = 0L;
    protected float dt = 0.0F;
    private final MenuRenderer.Ui ui =
            (canvas, f, g) -> {
                this.w = f;
                this.h = g;
                this.draw(canvas, f, g);
            };

    protected MenuScreen(String string) {
        super(Component.literal(string));
    }

    protected abstract void draw(Canvas canvas, float f, float g);

    protected abstract void click(float f, float g);

    protected void drawOver(GuiGraphicsExtractor guiGraphicsExtractor) {}

    public float mouseDX() {
        return this.mx;
    }

    public float mouseDY() {
        return this.my;
    }

    protected float age() {
        return (float) (System.nanoTime() - this.openedAt) / 1.0E9F;
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor) {
        long l = System.nanoTime();
        this.dt =
                this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float) (l - this.lastFrame) / 1.0E9F);
        this.lastFrame = l;
        MenuRenderer.render(guiGraphicsExtractor, this.mx, this.my, this.ui);
        if (!MenuRenderer.hasFailed()) {
            this.drawOver(guiGraphicsExtractor);
        }

        if (MenuRenderer.hasFailed()) {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(
                    () -> {
                        if (minecraft.gui.screen() == this) {
                            minecraft.gui.setScreen(new TitleScreen());
                        }
                    });
        }
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor) {}

    public void mouseMoved(double d, double e) {
        this.mx = MenuRenderer.toDesign(d);
        this.my = MenuRenderer.toDesign(e);
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        this.mx = MenuRenderer.toDesign(mouseButtonEvent.x());
        this.my = MenuRenderer.toDesign(mouseButtonEvent.y());
        if (mouseButtonEvent.button() == 1) {
            this.click(this.mx, this.my);
        }

        return true;
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected boolean over(float f, float g, float h, float i) {
        return this.mx >= f && this.mx <= f + h && this.my >= g && this.my <= g + i;
    }

    protected float approach(float f, float g, float h) {
        return f + (g - f) * (1.0F - (float) Math.exp(-this.dt * h * 1.25F));
    }

    protected static float easeOut(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        float g = 1.0F - f;
        return 1.0F - g * g * g * g;
    }

    protected static int white(float f) {
        int i = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return i << 24 | 16777215;
    }

    protected static int black(float f) {
        int i = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return i << 24;
    }
}
