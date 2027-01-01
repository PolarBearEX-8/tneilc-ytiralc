package dev.clarity.modules.visual;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.audio.AudioDemand;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.sky.CustomSky;
import dev.clarity.util.ThemeColors;

public class SkyShaders extends ModuleBase {
    public static final String[] PRESETS =
            new String[] {
                "Drape",
                "Synapse",
                "Afterglow",
                "Solstice",
                "Caustic",
                "Undertow",
                "Aurora",
                "Galaxy",
                "Black Hole",
                "Thunderstorm",
                "Nebula",
                "Synthwave",
                "Blood Moon",
                "Dream",
                "Glow",
                "Fog",
                "Music",
                "Sunset",
                "Abyss",
                "Glacier",
                "Lagoon",
                "Deep Sea",
                "Lava",
                "Beats",
                "Pulse",
                "Beat Aurora",
                "Warp",
                "Grid",
                "Flow",
                "Cells",
                "Silk",
                "Ink",
                "Neon",
                "Plasma",
                "Ion",
                "Vortex",
                "Solar",
                "Liquid",
                "Waves",
                "Rainbow",
                "Eclipse",
                "Saturn",
                "Wisps",
                "Clouds",
                "Twilight",
                "Lanterns",
                "Meteors",
                "Fireworks",
                "Matrix",
                "Pixel",
                "Oil",
                "astolfo",
                "bikini C",
                "ClarityChan",
                "bikini",
                "israel"
            };
    public static final Map<String, String> SKYBOX_IMAGES =
            Map.of(
                    "astolfo",
                    "astolfo.png",
                    "bikini C",
                    "bikini_c.png",
                    "ClarityChan",
                    "claritychan.png",
                    "bikini",
                    "bikini.png",
                    "israel",
                    "israel.png");
    private static SkyShaders INSTANCE;
    public static final LinkedHashMap<String, String[]> GROUPS = new LinkedHashMap<>();
    private static final Map<String, String> RENAMED =
            Map.ofEntries(
                    Map.entry("Prism", "Glow"),
                    Map.entry("Digital Rain", "Matrix"),
                    Map.entry("Rainbow After Rain", "Rainbow"),
                    Map.entry("Gas Giant Rise", "Saturn"),
                    Map.entry("Dreamscape", "Dream"),
                    Map.entry("Glow Lines", "Glow"),
                    Map.entry("Beat Storm", "Beats"),
                    Map.entry("Prism Grid", "Grid"),
                    Map.entry("Flow Lines", "Flow"),
                    Map.entry("Halo Rings", "Silk"),
                    Map.entry("Rings", "Silk"),
                    Map.entry("Mandala", "Ink"),
                    Map.entry("Crystal", "Ion"),
                    Map.entry("Tunnel", "Vortex"),
                    Map.entry("Neon Veil", "Neon"),
                    Map.entry("Plasma Storm", "Plasma"),
                    Map.entry("Crystal Lattice", "Ion"),
                    Map.entry("Quantum Tunnel", "Vortex"),
                    Map.entry("Liquid Light", "Liquid"),
                    Map.entry("Ether Waves", "Waves"),
                    Map.entry("Cirrus Streaks", "Wisps"),
                    Map.entry("Sea of Clouds", "Clouds"),
                    Map.entry("Noctilucent Twilight", "Twilight"),
                    Map.entry("Lantern Festival", "Lanterns"),
                    Map.entry("Meteor Shower", "Meteors"),
                    Map.entry("Pixel Dusk", "Pixel"),
                    Map.entry("Oil Slick", "Oil"),
                    Map.entry("Molten", "Lava"));
    public static volatile CustomSky custom;
    public static final Set<String> AUDIO_PRESETS =
            Set.of("Music", "Beats", "Pulse", "Beat Aurora", "Warp");
    private static float[] prismA;
    private static float[] prismB;
    private static long prismAt = 0L;

    public static boolean isSkyboxPreset(String string) {
        return SKYBOX_IMAGES.containsKey(string);
    }

    public static String skyboxImage(String string) {
        return (String) SKYBOX_IMAGES.get(string);
    }

    public static int skyboxFaceMask() {
        String string =
                INSTANCE != null ? (String) INSTANCE.getSetting("Skybox Faces", "All") : "All";

        return switch (string == null ? "All" : string) {
            case "Sides" -> 15;
            case "Top" -> 16;
            case "Bottom" -> 32;
            case "East" -> 1;
            case "West" -> 2;
            case "South" -> 4;
            case "North" -> 8;
            default -> 63;
        };
    }

    public static String styleSetting(String string) {
        String string2;
        if ("Skybox".equals(string)) {
            string2 = "Skybox Image";
        } else {
            String string1 = String.valueOf(string);
            string2 = string1 + " Style";
        }

        return string2;
    }

    public static String groupOf(String string) {
        for (var entry : GROUPS.entrySet()) {
            for (String string1 : (String[]) entry.getValue()) {
                if (string1.equals(string)) {
                    return (String) entry.getKey();
                }
            }
        }

        return null;
    }

    public SkyShaders() {
        super(migratePresetName(), "Visual");
        INSTANCE = this;
    }

    private static String migratePresetName() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject != null
                    && jsonObject.has("Sky Shaders")
                    && jsonObject.get("Sky Shaders").isJsonObject()) {
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("Sky Shaders");
                if (jsonObject1.has("values")
                        && jsonObject1.get("values").isJsonObject()
                        && jsonObject1.getAsJsonObject("values").has("Preset")) {
                    String string =
                            jsonObject1.getAsJsonObject("values").get("Preset").getAsString();
                    String string1 = RENAMED.getOrDefault(string, string);
                    String string2 = GROUPS.containsKey(string1) ? null : groupOf(string1);
                    if (string2 != null) {
                        ClarityConfig.mutate(
                                jsonObject2 -> {
                                    JsonObject jsonObject3 =
                                            jsonObject2
                                                    .getAsJsonObject("Sky Shaders")
                                                    .getAsJsonObject("values");
                                    jsonObject3.addProperty("Preset", string2);
                                    jsonObject3.addProperty(styleSetting(string2), string1);
                                });
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return "Sky Shaders";
    }

    public static boolean active() {
        if (custom != null) {
            return INSTANCE != null;
        }

        SkyShaders skyShaders = INSTANCE;
        return skyShaders != null && skyShaders.isEnabled();
    }

    public static boolean isAudioPreset(String string) {
        return AUDIO_PRESETS.contains(string);
    }

    public static boolean isScene(String string) {
        return "Scenes".equals(groupOf(string));
    }

    private static boolean when(String string, String string1) {
        if (!active()) {
            return false;
        }

        String string2 = String.valueOf(INSTANCE.getSetting(string, string1));
        return "Always".equals(string2) || "Scenes Only".equals(string2) && isScene(preset());
    }

    public static boolean linkActive() {
        return when("Sky Link", "Always");
    }

    public static boolean worldEffects() {
        return when("World Effects", "Scenes Only");
    }

    public static float linkStrength() {
        return clamp((Float) get("Link Strength", 1.0F), 0.0F, 1.0F);
    }

    public static float groundReflection() {
        return clamp((Float) get("Ground Reflection", 0.7F), 0.0F, 1.0F);
    }

    public static float horizonMelt() {
        return clamp((Float) get("Horizon Melt", 96.0F), 16.0F, 512.0F);
    }

    public static float lowestLight() {
        return clamp((Float) get("Lowest Light", 0.35F), 0.0F, 1.0F);
    }

    public static float lightShafts() {
        return clamp((Float) get("Light Shafts", 1.0F), 0.0F, 1.5F);
    }

    public static float groundMist() {
        return clamp((Float) get("Ground Mist", 1.0F), 0.0F, 1.5F);
    }

    public static float skyOnTerrain() {
        return clamp((Float) get("Sky On Terrain", 1.0F), 0.0F, 1.5F);
    }

    public static float dust() {
        return clamp((Float) get("Dust", 0.8F), 0.0F, 1.0F);
    }

    public static boolean usesAudio() {
        return active() && isAudioPreset(preset());
    }

    @Override
    public void onTick() {
        if (usesAudio()) {
            AudioDemand.want((Float) get("Audio Sensitivity", 1.0F));
        }
    }

    public static float reactivity() {
        return clamp((Float) get("Reactivity", 0.6F), 0.0F, 1.5F);
    }

    public static float idleBeat() {
        if (!(Boolean) get("Idle Beats", true)) {
            return 0.0F;
        }

        return switch (preset()) {
            case "Beats" -> 1.9F;
            case "Pulse", "Beat Aurora", "Warp" ->
                    0.95F;
            default -> 0.0F;
        };
    }

    public static String preset() {
        CustomSky customSky = custom;
        if (customSky != null) {
            return customSky.key();
        }

        String string =
                INSTANCE != null
                        ? String.valueOf(INSTANCE.getSetting("Preset", "Night"))
                        : "Night";
        String[] strings = (String[]) GROUPS.get(string);
        if (strings != null) {
            String string3 = String.valueOf(INSTANCE.getSetting(styleSetting(string), strings[0]));
            string3 = RENAMED.getOrDefault(string3, string3);

            for (String string4 : strings) {
                if (string4.equals(string3)) {
                    return string4;
                }
            }

            return strings[0];
        } else {
            String string1 = (String) RENAMED.get(string);
            if (string1 != null) {
                return string1;
            }

            for (String string2 : PRESETS) {
                if (string2.equals(string)) {
                    return string2;
                }
            }

            return "Aurora";
        }
    }

    public static String presetFile(String string) {
        if (string.startsWith("script/")) {
            return string;
        } else {
            return isSkyboxPreset(string)
                    ? "skybox"
                    : string.toLowerCase(Locale.ROOT).replace(" ", "");
        }
    }

    public static float speed() {
        return clamp((Float) get("Speed", 1.0F), 0.0F, 5.0F);
    }

    public static float brightness() {
        return clamp((Float) get("Brightness", 1.0F), 0.0F, 3.0F);
    }

    public static float intensity() {
        return clamp((Float) get("Intensity", 1.0F), 0.0F, 3.0F);
    }

    public static float scale() {
        return clamp((Float) get("Scale", 1.0F), 0.25F, 3.0F);
    }

    public static float stars() {
        return clamp((Float) get("Stars", 1.0F), 0.0F, 3.0F);
    }

    public static float rotation() {
        return clamp((Float) get("Sky Rotation", 0.3F), -5.0F, 5.0F);
    }

    public static float horizonBlend() {
        return clamp((Float) get("Horizon Blend", 0.5F), 0.0F, 1.0F);
    }

    public static boolean matchFog() {
        return (Boolean) get("Match Fog", true);
    }

    public static boolean keepSunMoon() {
        return (Boolean) get("Sun & Moon", false);
    }

    public static boolean hideClouds() {
        return active() && (Boolean) get("Hide Clouds", true);
    }

    public static boolean inTheEnd() {
        return (Boolean) get("In The End", true);
    }

    public static float fogDistance() {
        return clamp((Float) get("Fog Distance", 48.0F), 8.0F, 256.0F);
    }

    public static float resolutionScale() {
        String string =
                INSTANCE != null ? (String) INSTANCE.getSetting("Resolution", "Full") : "Full";

        return switch (string) {
            case "75%" ->
                    0.75F;
            case "50%" -> 0.5F;
            default -> 1.0F;
        };
    }

    private static int[] naturalColors(String string) {
        return switch (string) {
            case "Galaxy" ->
                    new int[] {16763274, 9413375};
            case "Black Hole" ->
                    new int[] {16767392, 16738847};
            case "Thunderstorm" ->
                    new int[] {13227775, 5923712};
            case "Nebula" ->
                    new int[] {16727450, 3065343};
            case "Synthwave" ->
                    new int[] {16722541, 383464};
            case "Blood Moon" ->
                    new int[] {16726831, 5900810};
            case "Dream" ->
                    new int[] {8300543, 16757703};
            case "Glow" ->
                    new int[] {ThemeColors.getAccentRgb(), ThemeColors.getAccent2Rgb()};
            case "Fog" ->
                    new int[] {13161727, 6055538};
            case "Music" ->
                    new int[] {4904703, 11820287};
            case "Sunset" ->
                    new int[] {16747069, 2899578};
            case "Abyss" ->
                    new int[] {8382975, 275550};
            case "Glacier" ->
                    new int[] {12580607, 667466};
            case "Lagoon" ->
                    new int[] {16773568, 1024952};
            case "Deep Sea" ->
                    new int[] {4063184, 133658};
            case "Lava" ->
                    new int[] {16747040, 3803652};
            case "Beats" ->
                    new int[] {14082303, 5134456};
            case "Pulse" ->
                    new int[] {8031487, 3874414};
            case "Beat Aurora" ->
                    new int[] {2883486, 11554303};
            case "Warp" ->
                    new int[] {10479871, 16732120};
            case "Grid" ->
                    new int[] {4583679, 11820287};
            case "Flow" ->
                    new int[] {8191922, 4029439};
            case "Cells" ->
                    new int[] {16735400, 6080767};
            case "Silk" ->
                    new int[] {15181567, 2887518};
            case "Ink" ->
                    new int[] {13628671, 1855098};
            case "Neon" ->
                    new int[] {2883541, 16727499};
            case "Plasma" ->
                    new int[] {7317759, 12598783};
            case "Ion" ->
                    new int[] {10479615, 3886079};
            case "Vortex" ->
                    new int[] {16736210, 2976767};
            case "Solar" ->
                    new int[] {16758087, 11542540};
            case "Liquid" ->
                    new int[] {16758891, 6087167};
            case "Waves" ->
                    new int[] {6094768, 6061311};
            case "Rainbow" ->
                    new int[] {14476270, 4871272};
            case "Eclipse" ->
                    new int[] {16770756, 2767470};
            case "Saturn" ->
                    new int[] {15250042, 6965818};
            case "Wisps" ->
                    new int[] {16757642, 5209288};
            case "Clouds" ->
                    new int[] {16766888, 3037864};
            case "Twilight" ->
                    new int[] {9427199, 1713240};
            case "Lanterns" ->
                    new int[] {16757575, 1975120};
            case "Meteors" ->
                    new int[] {11075544, 1713232};
            case "Fireworks" ->
                    new int[] {16765562, 1710136};
            case "Matrix" ->
                    new int[] {4063098, 667672};
            case "Pixel" ->
                    new int[] {16757322, 3809134};
            case "Oil" ->
                    new int[] {16735432, 4057343};
            case "astolfo", "bikini C", "ClarityChan", "bikini" ->
                    new int[] {16747040, 329227};
            case "israel" ->
                    new int[] {4029439, 329227};
            default -> new int[] {2883464, 9063935};
        };
    }

    public static float[][] colors() {
        CustomSky customSky = custom;
        if (customSky != null) {
            return customSky.colors() != null && get("Natural Colors", true)
                    ? customSky.colors()
                    : picked();
        }

        String string = preset();
        if (("Glow".equals(string) || isScene(string)) && (Boolean) get("Natural Colors", true)) {
            return themeBlend();
        }

        int[] i = naturalColors(string);
        int j = i[0];
        int k = i[1];
        if (!(Boolean) get("Natural Colors", true) && INSTANCE != null) {
            Object object = INSTANCE.getSetting("Color", null);
            Object object1 = INSTANCE.getSetting("Second Color", null);
            j = ThemeColors.resolveRgb(object, j, false);
            k = ThemeColors.resolveRgb(object1, k, true);
        }

        return new float[][] {rgb(j), rgb(k)};
    }

    private static float[][] picked() {
        return get("Natural Colors", true)
                ? themeBlend()
                : new float[][] {
                    rgb(
                            ThemeColors.resolveRgb(
                                    INSTANCE.getSetting("Color", null),
                                    ThemeColors.getAccentRgb(),
                                    false)),
                    rgb(
                            ThemeColors.resolveRgb(
                                    INSTANCE.getSetting("Second Color", null),
                                    ThemeColors.getAccent2Rgb(),
                                    true))
                };
    }

    public static float[] horizon(String string, float[] f, float[] g) {
        CustomSky customSky = custom;
        if (customSky != null && string.equals(customSky.key())) {
            return customSky.horizon();
        }

        return switch (string) {
            case "Afterglow", "Solstice" ->
                    scale(mix(g, f, 0.75F), 0.85F);
            case "Drape", "Synapse", "Caustic", "Undertow" ->
                    scale(mix(g, f, 0.65F), 0.5F);
            case "Galaxy" ->
                    mix(rgb(790300), g, 0.1F);
            case "Black Hole" ->
                    mix(rgb(657936), g, 0.06F);
            case "Thunderstorm" ->
                    scale(g, 0.45F);
            case "Nebula" ->
                    mix(rgb(789014), mix(f, g, 0.5F), 0.08F);
            case "Synthwave" ->
                    scale(f, 0.8F);
            case "Blood Moon" ->
                    scale(g, 0.8F);
            case "Dream" ->
                    mix(g, rgb(16769216), 0.25F);
            case "Glow" ->
                    mix(rgb(460815), mix(f, g, 0.5F), 0.14F);
            case "Fog" ->
                    scale(g, 0.78F);
            case "Music" ->
                    mix(rgb(526351), mix(f, g, 0.5F), 0.1F);
            case "Sunset" ->
                    scale(mix(f, rgb(16763296), 0.35F), 0.85F);
            case "Abyss" ->
                    scale(mix(g, f, 0.12F), 0.65F);
            case "Glacier" ->
                    scale(mix(g, f, 0.1F), 0.6F);
            case "Lagoon" ->
                    scale(g, 0.8F);
            case "Deep Sea" ->
                    scale(g, 1.2F);
            case "Lava" ->
                    scale(mix(g, f, 0.15F), 0.7F);
            case "Beats" ->
                    scale(g, 0.45F);
            case "Pulse" ->
                    mix(rgb(328969), g, 0.1F);
            case "Beat Aurora" ->
                    mix(rgb(726562), f, 0.08F);
            case "Warp" ->
                    mix(rgb(394764), g, 0.1F);
            case "Rainbow" ->
                    scale(mix(f, g, 0.5F), 0.75F);
            case "Eclipse" ->
                    mix(rgb(657940), rgb(16742970), 0.25F);
            case "Saturn" ->
                    mix(rgb(329227), f, 0.06F);
            case "Wisps" ->
                    scale(mix(f, g, 0.45F), 0.9F);
            case "Clouds" ->
                    mix(g, rgb(15132400), 0.55F);
            case "Twilight" ->
                    mix(rgb(1708064), rgb(14704682), 0.35F);
            case "Lanterns" ->
                    scale(mix(g, f, 0.35F), 0.6F);
            case "Meteors" ->
                    mix(rgb(329227), g, 0.12F);
            case "Fireworks" ->
                    scale(mix(g, f, 0.15F), 0.4F);
            case "Matrix" ->
                    scale(g, 0.15F);
            case "Pixel" ->
                    scale(mix(f, rgb(14237803), 0.5F), 0.8F);
            case "Oil" ->
                    mix(rgb(329227), mix(f, g, 0.5F), 0.1F);
            case "Solar" ->
                    scale(g, 0.35F);
            case "Ink" ->
                    scale(g, 0.45F);
            case "Grid", "Flow", "Cells", "Silk", "Neon", "Plasma", "Ion", "Vortex", "Liquid", "Waves", "astolfo", "bikini C", "ClarityChan", "bikini", "israel" ->
                    mix(rgb(329227), mix(f, g, 0.5F), 0.08F);
            default -> mix(rgb(726562), f, 0.08F);
        };
    }

    public static synchronized float[][] themeBlend() {
        float[] f = rgb(ThemeColors.getAccentRgb());
        float[] g = rgb(ThemeColors.getAccent2Rgb());
        long l = System.nanoTime();
        if (prismA == null) {
            prismA = (float[]) f.clone();
            prismB = (float[]) g.clone();
        }

        float h = prismAt == 0L ? 0.0F : Math.min(0.1F, (float) (l - prismAt) / 1.0E9F);
        prismAt = l;
        float i = 1.0F - (float) Math.exp(-h * 3.2F);
        prismA = mix(prismA, f, i);
        prismB = mix(prismB, g, i);
        return new float[][] {(float[]) prismA.clone(), (float[]) prismB.clone()};
    }

    private static <Value> Value get(String string, Value object) {
        SkyShaders skyShaders = INSTANCE;
        if (skyShaders == null) {
            return object;
        } else {
            Object object1 = skyShaders.getSetting(string, object);
            if (object instanceof Float && object1 instanceof Number number) {
                return (Value) Float.valueOf(number.floatValue());
            } else {
                return object instanceof Boolean && !(object1 instanceof Boolean)
                        ? object
                        : (Value) object1;
            }
        }
    }

    private static float clamp(float f, float g, float h) {
        return Float.isNaN(f) ? g : Math.max(g, Math.min(h, f));
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private static float[] mix(float[] f, float[] g, float h) {
        return new float[] {
            f[0] + (g[0] - f[0]) * h, f[1] + (g[1] - f[1]) * h, f[2] + (g[2] - f[2]) * h
        };
    }

    private static float[] scale(float[] f, float g) {
        return new float[] {f[0] * g, f[1] * g, f[2] * g};
    }

    static {
        GROUPS.put(
                "Scenes", new String[] {"Drape", "Synapse", "Afterglow", "Solstice", "Caustic", "Undertow"});
        GROUPS.put(
                "Daytime",
                new String[] {
                    "Sunset",
                    "Clouds",
                    "Wisps",
                    "Rainbow",
                    "Fog",
                    "Twilight",
                    "Eclipse",
                    "Dream"
                });
        GROUPS.put(
                "Night",
                new String[] {
                    "Aurora", "Galaxy", "Nebula", "Lanterns", "Meteors", "Fireworks", "Blood Moon", "Black Hole",
                    "Saturn"
                });
        GROUPS.put(
                "Elements",
                new String[] {
                    "Abyss", "Glacier", "Lagoon", "Deep Sea", "Lava", "Solar", "Thunderstorm"
                });
        GROUPS.put(
                "Neon",
                new String[] {
                    "Synthwave", "Glow", "Neon", "Plasma", "Ion", "Vortex", "Matrix", "Pixel"
                });
        GROUPS.put(
                "Abstract",
                new String[] {
                    "Grid",
                    "Flow",
                    "Cells",
                    "Silk",
                    "Ink",
                    "Waves",
                    "Liquid",
                    "Oil"
                });
        GROUPS.put("Music", new String[] {"Music", "Beats", "Pulse", "Beat Aurora", "Warp"});
        GROUPS.put("Skybox", new String[] {"astolfo", "bikini C", "ClarityChan", "bikini", "israel"});
    }
}
