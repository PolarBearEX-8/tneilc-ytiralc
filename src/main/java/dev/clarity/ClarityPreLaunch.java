package dev.clarity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.lwjgl.sdl.SDLHints;

public class ClarityPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (string.contains("win") || string.contains("mac")) {
                return;
            }

            String string1 = System.getenv("XDG_SESSION_TYPE");
            String string2 = System.getenv("WAYLAND_DISPLAY");
            String string3 = System.getenv("DISPLAY");
            boolean bl =
                    string1 != null && string1.equalsIgnoreCase("wayland")
                            || string2 != null && !string2.isEmpty();
            if (!bl || string3 == null || string3.isEmpty()) {
                return;
            }

            if (!streamProofOverlayWanted()) {
                return;
            }

            SDLHints.SDL_SetHint("SDL_VIDEO_DRIVER", "x11");
            System.out.println(
                    "[Clarity] Stream Proof: starting the game through XWayland so the overlay can"
                            + " sit on top");
        } catch (Throwable throwable) {
            System.out.println(
                    "[Clarity] Stream Proof: couldn't pick XWayland (" + throwable + ")");
        }
    }

    private static boolean streamProofOverlayWanted() {
        try {
            Path path = FabricLoader.getInstance().getGameDir().resolve("clarity_config.json");
            if (!Files.isRegularFile(path)) {
                return false;
            }

            JsonObject jsonObject =
                    JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            JsonElement jsonElement = jsonObject.get("Stream Proof");
            if (jsonElement != null && jsonElement.isJsonObject()) {
                JsonElement jsonElement1 = jsonElement.getAsJsonObject().get("enabled");
                if (jsonElement1 != null && jsonElement1.getAsBoolean()) {
                    JsonElement jsonElement2 = jsonElement.getAsJsonObject().get("values");
                    if (jsonElement2 != null && jsonElement2.isJsonObject()) {
                        JsonElement jsonElement3 = jsonElement2.getAsJsonObject().get("Mode");
                        if (jsonElement3 != null
                                && "Clean Window".equals(jsonElement3.getAsString())) {
                            return false;
                        }
                    }

                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } catch (Throwable throwable) {
            return false;
        }
    }
}
