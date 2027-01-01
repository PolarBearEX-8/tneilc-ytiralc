package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.GLFW;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;

public class MusicPlayer extends ModuleBase {
    public static MusicPlayer INSTANCE;
    private boolean nextWas;
    private boolean prevWas;
    private boolean pauseWas;

    public MusicPlayer() {
        super("Music Player", "HUD");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        MediaBridge.ensureStarted();
    }

    @Override
    public void onDisable() {
        this.nextWas = this.prevWas = this.pauseWas = false;
        if (!Lyrics.active() && !DynamicIsland.wantsMedia() && !Boombox.wantsMedia()) {
            MediaBridge.stop();
        }
    }

    @Override
    public void onTick() {
        MediaBridge.ensureStarted();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.gui.screen() == null) {
            boolean bl = isBindDown(minecraft, this.nextKey());
            boolean bl1 = isBindDown(minecraft, this.previousKey());
            boolean bl2 = isBindDown(minecraft, this.pauseKey());
            if (bl && !this.nextWas) {
                MediaBridge.next();
            }

            if (bl1 && !this.prevWas) {
                MediaBridge.previous();
            }

            if (bl2 && !this.pauseWas) {
                MediaBridge.playPause();
            }

            this.nextWas = bl;
            this.prevWas = bl1;
            this.pauseWas = bl2;
        } else {
            this.nextWas = this.prevWas = this.pauseWas = true;
        }
    }

    private static boolean isBindDown(Minecraft minecraft, String string) {
        if (string != null && !string.isEmpty() && !"NONE".equalsIgnoreCase(string)) {
            long l = minecraft.getWindow().handle();
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                return GLFW.glfwGetMouseButton(l, i) == 1;
            }

            int j = KeybindHandler.glfwKeyCode(string);
            return j == -1 ? false : GLFW.glfwGetKey(l, j) == 1;
        } else {
            return false;
        }
    }

    public String nextKey() {
        return (String) this.getSetting("Next Key", "NONE");
    }

    public String previousKey() {
        return (String) this.getSetting("Previous Key", "NONE");
    }

    public String pauseKey() {
        return (String) this.getSetting("Play/Pause Key", "NONE");
    }

    public String layout() {
        return (String) this.getSetting("Layout", "Card");
    }

    public boolean showArt() {
        return (Boolean) this.getSetting("Show Art", true);
    }

    public boolean showProgress() {
        return (Boolean) this.getSetting("Show Progress", true);
    }

    public boolean hideWhenIdle() {
        return (Boolean) this.getSetting("Hide When Idle", true);
    }

    public boolean showArtist() {
        return (Boolean) this.getSetting("Show Artist", true);
    }

    public boolean showTimes() {
        return (Boolean) this.getSetting("Show Times", true);
    }

    public boolean scrollTitle() {
        return (Boolean) this.getSetting("Scroll Title", true);
    }

    public boolean dimWhenPaused() {
        return (Boolean) this.getSetting("Dim When Paused", true);
    }

    public String progressColor() {
        return (String) this.getSetting("Progress Color", "Accent");
    }

    public float progressHeight() {
        return clampF((Float) this.getSetting("Progress Height", 3.0F), 1.0F, 8.0F);
    }

    public boolean progressKnob() {
        return (Boolean) this.getSetting("Progress Knob", true);
    }

    public float width() {
        return clampF((Float) this.getSetting("Width", 0.0F), 0.0F, 440.0F);
    }

    public float artRounding() {
        return clampF((Float) this.getSetting("Art Rounding", 0.7F), 0.0F, 1.0F);
    }

    public float titleSize() {
        return clampF((Float) this.getSetting("Title Size", 13.0F), 9.0F, 20.0F);
    }

    public float padding() {
        return clampF((Float) this.getSetting("Padding", 10.0F), 4.0F, 20.0F);
    }

    private static float clampF(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Left");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 12);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 12);
    }
}
