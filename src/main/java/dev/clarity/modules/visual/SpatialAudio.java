package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.audio.spatial.SpatialAudioEngine;
import dev.clarity.modules.ModuleBase;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class SpatialAudio extends ModuleBase {
    public static SpatialAudio INSTANCE;
    private int overlayTick = 0;
    private boolean overlayShown = false;

    public SpatialAudio() {
        super("Spatial Audio", "Visual");
        INSTANCE = this;
        SpatialAudioEngine.setActive(this.isEnabled() && !conflict());
    }

    private static boolean conflict() {
        try {
            return FabricLoader.getInstance().isModLoaded("sound_physics_remastered");
        } catch (Throwable throwable) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        SpatialAudioEngine.setActive(!conflict());
    }

    @Override
    public void onDisable() {
        SpatialAudioEngine.setActive(false);
        this.clearOverlay();
    }

    @Override
    public void onTick() {
        if (Unload.isUnloaded()) {
            SpatialAudioEngine.setActive(false);
        } else {
            boolean bl = !conflict();
            SpatialAudioEngine.setActive(bl);
            String string = (String) this.getSetting("Quality", "Medium");
            SpatialAudioEngine.configure(
                    (Float) this.getSetting("Reverb", 0.6F),
                    (Float) this.getSetting("Occlusion", 1.0F),
                    (Float) this.getSetting("Underwater Muffle", 0.8F),
                    (Boolean) this.getSetting("Footsteps", true),
                    (Boolean) this.getSetting("Rain", true),
                    (Boolean) this.getSetting("Echoes", true),
                    "Low".equals(string) ? 0 : ("High".equals(string) ? 2 : 1));
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null) {
                if (bl) {
                    try {
                        SpatialAudioEngine.tick(minecraft);
                    } catch (Throwable throwable1) {
                    }
                }

                if ((Boolean) this.getSetting("Debug Overlay", false)) {
                    if (++this.overlayTick % 10 == 0 && minecraft.player != null) {
                        String string1 = bl ? SpatialAudioEngine.debugLine() : "Spatial Audio: off (Sound Physics Remastered is installed)";

                        try {
                            minecraft.player.sendOverlayMessage(Component.literal(string1));
                            this.overlayShown = true;
                        } catch (Throwable throwable) {
                        }
                    }
                } else {
                    this.clearOverlay();
                }
            }
        }
    }

    private void clearOverlay() {
        if (this.overlayShown) {
            this.overlayShown = false;

            try {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft != null && minecraft.player != null) {
                    minecraft.player.sendOverlayMessage(Component.literal(""));
                }
            } catch (Throwable throwable) {
            }
        }
    }
}
