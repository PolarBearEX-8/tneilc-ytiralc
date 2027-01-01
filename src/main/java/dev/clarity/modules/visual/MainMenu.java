package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class MainMenu extends ModuleBase {
    public static MainMenu INSTANCE;
    public static final String[] SCENES =
            new String[] {"Rainy Village", "Golden Hour", "Clear Day", "Snowy Evening", "Foggy Dawn", "Starry Night"};
    private static final String[] OLD_SCENES =
            new String[] {"Cliffside", "Aurora Peak", "Neon City", "Event Horizon", "Sakura Hill"};
    private static final String[] TIMES =
            new String[] {"Dawn", "Day", "Golden Hour", "Dusk", "Night"};
    private static final String[] WEATHERS =
            new String[] {"Clear", "Rain", "Thunderstorm", "Snow", "Fog"};
    public static final String DEFAULT_CLIENT_ID = "54fd49e4-2103-4044-9603-2b028c814ec3";

    public MainMenu() {
        super("Main Menu", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static String background() {
        String string = (String) get("Background", "Rainy Village");

        return switch (string) {
            case "Grain", "Dots", "Aurora", "Nebula", "Contours", "Rain", "Bokeh" ->
                    string;
            default -> "Silk";
        };
    }

    public static int scene() {
        String string = (String) get("Background", "Rainy Village");

        for (int i = 0; i < SCENES.length; i++) {
            if (SCENES[i].equals(string)) {
                return i + 1;
            }
        }

        for (String string1 : OLD_SCENES) {
            if (string1.equals(string)) {
                return 1;
            }
        }

        return 0;
    }

    public static int timeOverride() {
        return indexOf(TIMES, (String) get("Time", "Preset"));
    }

    public static int weatherOverride() {
        return indexOf(WEATHERS, (String) get("Weather", "Preset"));
    }

    public static String cameraMode() {
        String string = (String) get("Camera", "Showcase");

        return switch (string) {
            case "Orbit", "Flyover", "Static" ->
                    string;
            default -> "Showcase";
        };
    }

    public static float cameraSpeed() {
        return clamp((Float) get("Camera Speed", 1.0F), 0.0F, 3.0F);
    }

    public static boolean showPlayer() {
        return (Boolean) get("Show Player", true);
    }

    public static String skinOverride() {
        String string = (String) get("Player Skin", "");
        return string == null ? "" : string.trim();
    }

    public static boolean altRowsInManager() {
        return !"Never".equals(get("Alts In Scene", "Alt Manager"));
    }

    public static boolean altRowsOnMenu() {
        return "Always".equals(get("Alts In Scene", "Alt Manager"));
    }

    public static boolean nameTags() {
        return (Boolean) get("Name Tags", true);
    }

    public static boolean cinematicBars() {
        return (Boolean) get("Cinematic Bars", false);
    }

    public static boolean launchAnimation() {
        return active() && (Boolean) get("Launch Animation", true);
    }

    public static boolean interactable() {
        return active() && "Interactable".equals(get("Background", "Rainy Village"));
    }

    public static boolean introAnimation() {
        return (Boolean) get("Intro Animation", true);
    }

    public static int worldQuality() {
        return switch ((String) get("World Quality", "High")) {
            case "Ultra" -> 3;
            case "Balanced" -> 1;
            case "Low" -> 0;
            default -> 2;
        };
    }

    public static float worldScale() {
        return switch ((String) get("Render Scale", "Auto")) {
            case "100%" -> 1.0F;
            case "75%" -> 0.75F;
            case "50%" -> 0.5F;
            case "35%" -> 0.35F;
            default -> 0.0F;
        };
    }

    public static float worldFps() {
        return clamp((Float) get("World FPS", 60.0F), 10.0F, 360.0F);
    }

    public static float worldBloom() {
        return clamp((Float) get("Bloom", 1.0F), 0.0F, 2.0F);
    }

    private static int indexOf(String[] strings, String string) {
        for (int i = 0; i < strings.length; i++) {
            if (strings[i].equals(string)) {
                return i;
            }
        }

        return -1;
    }

    public static String layout() {
        String string = (String) get("Layout", "Center");

        return switch (string) {
            case "Left", "Minimal" ->
                    string;
            default -> "Center";
        };
    }

    public static boolean inlineLists() {
        return (Boolean) get("Inline Lists", true);
    }

    public static float quality() {
        return switch ((String) get("Shader Quality", "High")) {
            case "Ultra" -> 1.0F;
            case "Balanced" ->
                    0.35F;
            default -> 0.5F;
        };
    }

    public static float glow() {
        return clamp((Float) get("Logo Glow", 1.0F), 0.0F, 2.0F);
    }

    public static float speed() {
        return clamp((Float) get("Shader Speed", 1.0F), 0.0F, 3.0F);
    }

    public static float spotlight() {
        return clamp((Float) get("Cursor Light", 1.0F), 0.0F, 2.0F);
    }

    public static boolean parallax() {
        return (Boolean) get("Parallax", true);
    }

    public static String clientId() {
        String string = (String) get("Azure Client ID", "");
        string = string == null ? "" : string.trim();
        return string.isEmpty() ? "54fd49e4-2103-4044-9603-2b028c814ec3" : string;
    }

    private static Object get(String string, Object object) {
        MainMenu mainMenu = INSTANCE;
        if (mainMenu == null) {
            return object;
        } else {
            Object object1 = mainMenu.getSetting(string, object);
            if (object instanceof Float && object1 instanceof Number number) {
                return number.floatValue();
            } else {
                return object.getClass().isInstance(object1) ? object1 : object;
            }
        }
    }

    private static float clamp(float f, float g, float h) {
        return Float.isNaN(f) ? g : Math.max(g, Math.min(h, f));
    }
}
