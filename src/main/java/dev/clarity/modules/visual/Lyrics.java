package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import dev.clarity.audio.AudioDemand;
import dev.clarity.audio.BeatAnalyzer;
import dev.clarity.compat.GLFW;
import dev.clarity.config.ClarityConfig;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.media.LyricOffsets;
import dev.clarity.media.MediaBridge;
import dev.clarity.media.SpotifyApi;
import dev.clarity.modules.ModuleBase;
import dev.clarity.nvg.HudStyle;
import net.minecraft.client.Minecraft;

public class Lyrics extends ModuleBase {
    public static Lyrics INSTANCE;
    private boolean earlierWas;
    private boolean laterWas;
    public static volatile long offsetNudgedAt;
    public static final String DEFAULT_SPOTIFY_CLIENT_ID = "f7a28d7e88c84d73974bfee8b811191f";
    private boolean logoutWas;

    public Lyrics() {
        super("Lyrics", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    @Override
    public void onEnable() {
        MediaBridge.ensureStarted();
    }

    @Override
    public void onDisable() {
        this.earlierWas = this.laterWas = false;
        MediaBridge.preferSpotify = false;
        SpotifyApi.stop();
        if ((MusicPlayer.INSTANCE == null || !MusicPlayer.INSTANCE.isEnabled())
                && !DynamicIsland.wantsMedia()
                && !Boombox.wantsMedia()) {
            MediaBridge.stop();
        }
    }

    public static String spotifyClientId() {
        String string =
                INSTANCE == null ? "" : String.valueOf(INSTANCE.getSetting("Spotify Client ID", "")).trim();
        return string.isEmpty() ? "f7a28d7e88c84d73974bfee8b811191f" : string;
    }

    public static boolean wantsSpotify() {
        return active() && !simpleSync() ? (Boolean) INSTANCE.getSetting("Spotify Timing", true) : false;
    }

    @Override
    public void onTick() {
        MediaBridge.ensureStarted();
        boolean bl = wantsSpotify();
        MediaBridge.preferSpotify = bl;
        if (bl) {
            SpotifyApi.ensure(spotifyClientId());
        } else {
            SpotifyApi.stop();
        }

        boolean bl1 = (Boolean) this.getSetting("Spotify Log Out", false);
        if (bl1 && !this.logoutWas) {
            SpotifyApi.logout();
            LinkedHashMap<String, Comparable> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("Spotify Log Out", false);
            ClarityConfig.putSettings("Lyrics", linkedHashMap, true);
        }

        this.logoutWas = bl1;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.gui.screen() == null) {
            boolean bl2 = down(minecraft, (String) this.getSetting("Offset Earlier Key", "NONE"));
            boolean bl3 = down(minecraft, (String) this.getSetting("Offset Later Key", "NONE"));
            if (bl2 && !this.earlierWas) {
                this.nudge(-0.1F);
            }

            if (bl3 && !this.laterWas) {
                this.nudge(0.1F);
            }

            if (this.autoSync() && MediaBridge.get().active && MediaBridge.get().playing) {
                Object object = ClarityConfig.getSetting("Music Player", "Audio Device");
                if (BeatAnalyzer.desktopCaptureAvailable(
                        object == null ? "" : String.valueOf(object))) {
                    AudioDemand.want(1.0F);
                }
            }

            this.earlierWas = bl2;
            this.laterWas = bl3;
        } else {
            this.earlierWas = this.laterWas = true;
        }
    }

    private void nudge(float f) {
        MediaBridge.Snapshot snapshot = MediaBridge.get();
        if (snapshot.active) {
            String string = LyricOffsets.key(snapshot.title, snapshot.artist);
            double d = Math.round((LyricOffsets.manual(string) + f) * 100.0) / 100.0;
            LyricOffsets.setManual(string, d);
            offsetNudgedAt = System.nanoTime();
        }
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

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String layout() {
        return (String) this.getSetting("Layout", "Scroll");
    }

    public float textSize() {
        return clamp((Float) this.getSetting("Text Size", 15.0F), 10.0F, 28.0F);
    }

    public String textAlign() {
        return (String) this.getSetting("Text Align", "Center");
    }

    public String colorMode() {
        return (String) this.getSetting("Color", "Theme");
    }

    public boolean showTrack() {
        return (Boolean) this.getSetting("Show Track", false);
    }

    public boolean hideWhenIdle() {
        return (Boolean) this.getSetting("Hide When Idle", true);
    }

    public float syncOffset() {
        return clamp((Float) this.getSetting("Sync Offset", 0.0F), -10.0F, 10.0F);
    }

    public static double leadSeconds() {
        Lyrics lyrics = INSTANCE;
        return lyrics != null && !simpleSync()
                ? ((Float) lyrics.getSetting("Lead", 0.15F)).floatValue()
                : 0.0;
    }

    public boolean autoSync() {
        return !simpleSync() && (Boolean) this.getSetting("Auto Sync", true);
    }

    public static boolean simpleSync() {
        return INSTANCE == null || !"Smart".equals(INSTANCE.getSetting("Sync Mode", "Simple"));
    }

    public boolean showSyncInfo() {
        return (Boolean) this.getSetting("Show Sync Info", false);
    }

    public float scale() {
        return 1.0F;
    }

    public float opacity() {
        return 1.0F;
    }

    public float width() {
        float f = (Float) this.getSetting("Box Width", 0.0F);
        return f > 0.0F ? Math.max(120.0F, f) : Math.max(220.0F, this.textSize() * 21.5F);
    }

    public float height() {
        float f = (Float) this.getSetting("Box Height", 0.0F);
        return f > 0.0F ? Math.max(40.0F, f) : Math.max(70.0F, this.textSize() * 8.0F);
    }

    public int linesBefore() {
        return Math.round(clamp((Float) this.getSetting("Lines Before", 1.0F), 0.0F, 4.0F));
    }

    public int linesAfter() {
        return Math.round(clamp((Float) this.getSetting("Lines After", 2.0F), 0.0F, 6.0F));
    }

    public float padding() {
        return clamp((Float) this.getSetting("Padding", 12.0F), 2.0F, 30.0F);
    }

    public String font() {
        return HudStyle.fontFamily();
    }

    public float inactiveScale() {
        return clamp((Float) this.getSetting("Inactive Size", 0.82F), 0.4F, 1.0F);
    }

    public float inactiveAlpha() {
        return clamp((Float) this.getSetting("Inactive Opacity", 0.45F), 0.0F, 1.0F);
    }

    public float lineSpacing() {
        return clamp((Float) this.getSetting("Line Spacing", 6.0F), 0.0F, 20.0F);
    }

    public boolean textShadow() {
        return (Boolean) this.getSetting("Lyrics Shadow", true);
    }

    public boolean fadeEdges() {
        return (Boolean) this.getSetting("Fade Edges", true);
    }

    public float blurInactive() {
        return clamp((Float) this.getSetting("Blur Inactive", 0.0F), 0.0F, 6.0F);
    }

    public String activeEffect() {
        return (String) this.getSetting("Active Effect", "Sweep");
    }

    public float glowStrength() {
        return clamp((Float) this.getSetting("Glow Strength", 1.0F), 0.0F, 3.0F);
    }

    public String transition() {
        return (String) this.getSetting("Transition", "Slide");
    }

    public float scrollSpeed() {
        return clamp((Float) this.getSetting("Scroll Speed", 9.0F), 1.0F, 20.0F);
    }

    public boolean showBreaks() {
        return (Boolean) this.getSetting("Show Breaks", true);
    }

    public float breakThreshold() {
        return clamp((Float) this.getSetting("Break Threshold", 5.0F), 2.0F, 20.0F);
    }

    public boolean showProgress() {
        return (Boolean) this.getSetting("Show Progress", false);
    }

    public boolean estimateUnsynced() {
        return (Boolean) this.getSetting("Estimate Unsynced", true);
    }

    public boolean showStatus() {
        return (Boolean) this.getSetting("Show Status", true);
    }

    public boolean hideWhenPaused() {
        return (Boolean) this.getSetting("Hide When Paused", false);
    }

    public String worldMode() {
        return (String) this.getSetting("World Lyrics", "Off");
    }

    public float worldSize() {
        return clamp((Float) this.getSetting("World Size", 1.0F), 0.5F, 2.0F);
    }

    public float worldDistance() {
        return clamp((Float) this.getSetting("World Distance", 3.0F), 1.5F, 8.0F);
    }

    public float worldLight() {
        return clamp((Float) this.getSetting("World Light", 1.0F), 0.0F, 2.0F);
    }

    public boolean hideWhenNoLyrics() {
        return (Boolean) this.getSetting("Hide Without Lyrics", false);
    }

    public boolean dimWhenPaused() {
        return (Boolean) this.getSetting("Dim When Paused", true);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Bottom Center");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 0);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 78);
    }
}
