package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.GLFW;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;

public class DynamicIsland extends ModuleBase {
    public static DynamicIsland INSTANCE;
    private static volatile DynamicIsland.Toggle lastToggle;
    public static final int PREV = 0;
    public static final int PLAY = 1;
    public static final int NEXT = 2;
    public static volatile long controlAt = -4611686018427387904L;
    public static volatile int lastControl = -1;
    private boolean prevWas;
    private boolean playWas;
    private boolean nextWas;

    public DynamicIsland() {
        super("Dynamic Island", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean wantsMedia() {
        return active() && INSTANCE.showMusic();
    }

    @Override
    public void onEnable() {
        if (this.showMusic()) {
            MediaBridge.ensureStarted();
        }
    }

    @Override
    public void onDisable() {
        lastToggle = null;
        boolean bl =
                MusicPlayer.INSTANCE != null && MusicPlayer.INSTANCE.isEnabled()
                        || Lyrics.active()
                        || Boombox.wantsMedia();
        if (!bl) {
            MediaBridge.stop();
        }
    }

    public static void control(int i) {
        switch (i) {
            case 0:
                MediaBridge.previous();
                break;
            case 2:
                MediaBridge.next();
                break;
            default:
                MediaBridge.playPause();
        }

        lastControl = i;
        controlAt = System.nanoTime();
        UiSounds.tick(0.6F);
    }

    @Override
    public void onTick() {
        if (this.showMusic()) {
            MediaBridge.ensureStarted();
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.player != null && minecraft.gui.screen() == null) {
                MusicPlayer musicPlayer = MusicPlayer.INSTANCE;
                boolean bl = musicPlayer != null && musicPlayer.isEnabled();
                boolean bl1 =
                        down(minecraft, this.prevKey())
                                && (!bl || !same(this.prevKey(), musicPlayer.previousKey()));
                boolean bl2 =
                        down(minecraft, this.playKey())
                                && (!bl || !same(this.playKey(), musicPlayer.pauseKey()));
                boolean bl3 =
                        down(minecraft, this.nextKey())
                                && (!bl || !same(this.nextKey(), musicPlayer.nextKey()));
                if (bl1 && !this.prevWas) {
                    control(0);
                }

                if (bl2 && !this.playWas) {
                    control(1);
                }

                if (bl3 && !this.nextWas) {
                    control(2);
                }

                this.prevWas = bl1;
                this.playWas = bl2;
                this.nextWas = bl3;
            } else {
                this.prevWas = this.playWas = this.nextWas = true;
            }
        }
    }

    private static boolean same(String string, String string1) {
        return string != null && string.equalsIgnoreCase(string1);
    }

    private static boolean down(Minecraft minecraft, String string) {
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

    public static void moduleToggled(String string, boolean bl) {
        DynamicIsland dynamicIsland = INSTANCE;
        if (dynamicIsland != null
                && dynamicIsland.isEnabled()
                && dynamicIsland.showToggles()
                && !"Dynamic Island".equals(string)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.player != null) {
                lastToggle = new DynamicIsland.Toggle(string, bl, System.nanoTime());
            }
        }
    }

    public static DynamicIsland.Toggle lastToggle() {
        return lastToggle;
    }

    public boolean showMusic() {
        return (Boolean) this.getSetting("Show Music", true);
    }

    public String expandMusic() {
        return (String) this.getSetting("Expand Music", "On Song Change");
    }

    public boolean showTime() {
        return (Boolean) this.getSetting("Show Time", true);
    }

    public boolean clock24() {
        return (Boolean) this.getSetting("24-Hour Clock", false);
    }

    public String extraInfo() {
        return (String) this.getSetting("Extra Info", "None");
    }

    public boolean showToggles() {
        return (Boolean) this.getSetting("Show Toggles", true);
    }

    public String color() {
        return (String) this.getSetting("Color", "Black");
    }

    public float bgOpacity() {
        return Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Background Opacity", 0.95F)));
    }

    public String prevKey() {
        return (String) this.getSetting("Previous Key", "NONE");
    }

    public String playKey() {
        return (String) this.getSetting("Play/Pause Key", "NONE");
    }

    public String nextKey() {
        return (String) this.getSetting("Next Key", "NONE");
    }

    public float centerX() {
        return Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Center X", 0.5F)));
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 8);
    }

    public record Toggle(String name, boolean on, long atNanos) {}
}
