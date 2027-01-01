package dev.clarity.modules.client;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.SkeletonESP;
import dev.clarity.modules.visual.StorageESP;
import dev.clarity.render.StreamProofOverlay;

public class StreamProof extends ModuleBase {
    public static StreamProof INSTANCE;

    public StreamProof() {
        super("Stream Proof", "Client");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean hides(int i) {
        if (!active()) {
            return false;
        }

        return switch (i) {
            case 0 -> INSTANCE.getSetting("Hide HUD", true);
            case 1 -> INSTANCE.getSetting("Hide Click GUI", true);
            case 2 -> INSTANCE.getSetting("Hide World Effects", false);
            case 3 -> INSTANCE.getSetting("Hide Hand Shaders", true);
            case 4 -> INSTANCE.getSetting("Hide Hotbar & Crosshair", true);
            default -> false;
        };
    }

    public static String mode() {
        return INSTANCE == null ? "Overlay" : (String) INSTANCE.getSetting("Mode", "Overlay");
    }

    public static boolean silentTotem() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && (Boolean) INSTANCE.getSetting("Silent Totem", false);
    }

    public static boolean cursorHuman() {
        return INSTANCE == null || !"Constant".equals(INSTANCE.getSetting("Cursor Motion", "Human"));
    }

    public static double cursorHumanSpeed() {
        double d = INSTANCE == null ? 1.0 : (Double) INSTANCE.getSetting("Human Speed", 1.0);
        return Math.max(0.25, Math.min(4.0, d));
    }

    public static double cursorCurve() {
        double d = INSTANCE == null ? 0.5 : (Double) INSTANCE.getSetting("Curve", 0.5);
        return Math.max(0.0, Math.min(1.0, d));
    }

    public static boolean cursorOvershoot() {
        return INSTANCE == null || (Boolean) INSTANCE.getSetting("Overshoot", true);
    }

    public static double cursorJitter() {
        double d = INSTANCE == null ? 0.6 : (Double) INSTANCE.getSetting("Hand Jitter", 0.6);
        return Math.max(0.0, Math.min(3.0, d));
    }

    public static double silentTotemCursorSpeed() {
        if (INSTANCE == null) {
            return 18.0;
        }

        double d = (Double) INSTANCE.getSetting("Cursor Speed", 18.0);
        return Math.max(1.0, Math.min(200.0, d));
    }

    public static boolean hideSkyShaders() {
        return active() && "Clean Window".equals(mode()) && (Boolean) INSTANCE.getSetting("Hide Sky Shaders", true);
    }

    public static boolean anyEspStreamProof() {
        if (!active()) {
            return false;
        }

        try {
            if (StorageESP.isStreamProof()) {
                return true;
            }

            if (SkeletonESP.isStreamProof()) {
                return true;
            }

            if (PlayerModel.isStreamProof()) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    @Override
    public void onEnable() {
        StreamProofOverlay.reset();
    }
}
