package dev.clarity.modules.visual;

import dev.clarity.event.EventPacketReceive;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import dev.clarity.PerPacketEvents;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldshader.LightVolume;
import dev.clarity.render.worldshader.ShadowVolume;
import dev.clarity.util.ThemeColors;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;

public class WorldShaders extends ModuleBase {
    public static final String[] PRESETS =
            new String[] {
                "Realistic",
                "Golden",
                "Misty",
                "Cinematic",
                "Dreamy",
                "Stormy",
                "Neon",
                "Drowned",
                "Noir",
                "Custom"
            };
    public static WorldShaders INSTANCE;
    private static final Map<String, String> RENAMED =
            Map.of("Golden Hour", "Golden", "Misty Morning", "Misty", "Neon Night", "Neon");

    public WorldShaders() {
        super(migratePresetName(), "Visual");
        INSTANCE = this;
        PerPacketEvents.register(
                eventPacketReceive -> {
                    if (this.isEnabled()) {
                        Packet packet = eventPacketReceive.getPacket();
                        if (packet
                                instanceof
                                ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                            ShadowVolume.touch(clientboundBlockUpdatePacket.getPos());
                        } else if (packet
                                instanceof
                                ClientboundSectionBlocksUpdatePacket
                                                clientboundSectionBlocksUpdatePacket) {
                            clientboundSectionBlocksUpdatePacket.runUpdates(
                                    (blockPos, blockState) -> ShadowVolume.touch(blockPos));
                        }
                    }
                });
    }

    @Override
    public void onTick() {
        ShadowVolume.tick();
        LightVolume.tick();
    }

    private static String migratePresetName() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject != null
                    && jsonObject.has("World Shaders")
                    && jsonObject.get("World Shaders").isJsonObject()) {
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("World Shaders");
                if (jsonObject1.has("values")
                        && jsonObject1.get("values").isJsonObject()
                        && jsonObject1.getAsJsonObject("values").has("Preset")) {
                    String string =
                            (String)
                                    RENAMED.get(
                                            jsonObject1
                                                    .getAsJsonObject("values")
                                                    .get("Preset")
                                                    .getAsString());
                    if (string != null) {
                        ClarityConfig.mutate(
                                jsonObject2 ->
                                        jsonObject2
                                                .getAsJsonObject("World Shaders")
                                                .getAsJsonObject("values")
                                                .addProperty("Preset", string));
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return "World Shaders";
    }

    public static boolean active() {
        WorldShaders worldShaders = INSTANCE;
        return worldShaders != null && worldShaders.isEnabled();
    }

    public static String preset() {
        String string =
                INSTANCE != null ? (String) INSTANCE.getSetting("Preset", "Realistic") : "Realistic";
        string = RENAMED.getOrDefault(string, string);

        for (String string1 : PRESETS) {
            if (string1.equals(string)) {
                return string1;
            }
        }

        return "Realistic";
    }

    public static WorldShaders.Look look(String string) {
        return switch (string) {
            case "Golden" ->
                    new WorldShaders.Look(
                            1.1F, 1.0F, 1.4F, 0.7F, 1.35F, 1.04F, 1.04F, 1.1F, 0.3F, 0.4F, 16761466,
                            16765600, 9215184, 13161727, 16770756);
            case "Misty" ->
                    new WorldShaders.Look(
                            0.85F, 0.8F, 1.4F, 2.6F, 1.1F, 1.02F, 0.95F, 0.9F, -0.04F, 0.3F,
                            16773340, 14476526, 10136264, 16777215, 16777215);
            case "Cinematic" ->
                    new WorldShaders.Look(
                            1.0F, 1.05F, 1.0F, 0.8F, 1.0F, 0.98F, 1.1F, 0.96F, 0.06F, 0.75F,
                            16771272, 12109008, 8427720, 11063520, 16767152);
            case "Dreamy" ->
                    new WorldShaders.Look(
                            0.95F, 0.75F, 1.3F, 1.1F, 2.3F, 1.06F, 0.92F, 1.12F, 0.1F, 0.3F,
                            16770288, 15390975, 11049176, 14733567, 16771312);
            case "Stormy" ->
                    new WorldShaders.Look(
                            0.75F, 0.8F, 0.6F, 1.7F, 0.8F, 0.94F, 1.06F, 0.78F, -0.25F, 0.5F,
                            15002872, 10134704, 8425640, 13162736, 16777215);
            case "Neon" ->
                    new WorldShaders.Look(
                            0.85F,
                            0.9F,
                            1.0F,
                            1.0F,
                            2.2F,
                            1.04F,
                            1.08F,
                            1.2F,
                            -0.1F,
                            0.45F,
                            ThemeColors.getAccentRgb(),
                            ThemeColors.getAccent2Rgb(),
                            8022736,
                            ThemeColors.getAccent2Rgb(),
                            ThemeColors.getAccentRgb());
            case "Drowned" ->
                    new WorldShaders.Look(
                            1.0F, 0.85F, 1.0F, 0.0F, 1.5F, 1.1F, 1.04F, 1.12F, -0.1F, 0.6F,
                            15268607, 3126998, 7386320, 16777215, 16777215);
            case "Noir" ->
                    new WorldShaders.Look(
                            0.9F, 1.05F, 0.8F, 0.9F, 1.35F, 0.96F, 1.14F, 1.0F, 0.0F, 0.95F,
                            16054015, 11844292, 10002608, 16777215, 16777215);
            case "Custom" ->
                    new WorldShaders.Look(
                            1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.03F, 1.04F, 0.04F, 0.35F,
                            16774374, 13161698, 9480408, 16777215, 16777215);
            default ->
                    new WorldShaders.Look(
                            1.0F, 1.0F, 1.0F, 0.25F, 1.0F, 1.0F, 1.06F, 1.04F, 0.04F, 0.35F,
                            16774374, 13161698, 9480408, 16777215, 16777215);
        };
    }

    public static float sunLight() {
        return get("Sun Light", 1.0F, 0.0F, 2.0F);
    }

    public static float shadows() {
        return get("Shadows", 1.0F, 0.0F, 2.0F);
    }

    public static float godRays() {
        return get("God Rays", 1.0F, 0.0F, 3.0F);
    }

    public static float fog() {
        return get("Fog", 1.0F, 0.0F, 3.0F);
    }

    public static float fogHeight() {
        return get("Fog Height", 12.0F, 1.0F, 64.0F);
    }

    public static float fogStart() {
        return get("Clear Radius", 6.0F, 0.0F, 64.0F);
    }

    public static float fogDrift() {
        return get("Fog Drift", 1.0F, 0.0F, 4.0F);
    }

    public static float bloom() {
        return get("Bloom", 1.0F, 0.0F, 3.0F);
    }

    public static float exposure() {
        return get("Exposure", 1.0F, 0.4F, 2.5F);
    }

    public static float contrast() {
        return get("Contrast", 1.0F, 0.5F, 1.6F);
    }

    public static float saturation() {
        return get("Saturation", 1.0F, 0.0F, 2.0F);
    }

    public static float warmth() {
        return get("Warmth", 0.0F, -1.0F, 1.0F);
    }

    public static float vignette() {
        return get("Vignette", 1.0F, 0.0F, 2.0F);
    }

    public static float ambientOcclusion() {
        return get("Ambient Occlusion", 1.0F, 0.0F, 2.0F);
    }

    public static float softness() {
        return get("Shadow Softness", 1.0F, 0.2F, 3.0F);
    }

    public static float sharpen() {
        return get("Sharpen", 0.35F, 0.0F, 1.0F);
    }

    public static float adaptation() {
        return get("Eye Adaptation", 1.0F, 0.0F, 1.0F);
    }

    public static float moodRain() {
        return get("Rain", 1.0F, 0.0F, 2.0F);
    }

    public static float caustics() {
        return get("Caustics", 1.0F, 0.0F, 2.0F);
    }

    public static boolean keepPlayerColor() {
        return getBool("Keep Player Color", true);
    }

    public static int waterColor() {
        return moodColor("Water Color", 3126998);
    }

    public static int deepColor() {
        return moodColor("Deep Color", 271932);
    }

    private static int moodColor(String string, int i) {
        return INSTANCE == null
                ? i
                : ThemeColors.resolveRgb(INSTANCE.getSetting(string, ""), i, false) & 16777215;
    }

    public static boolean fogTowardSun() {
        return getBool("Sun Glow In Fog", true);
    }

    public static String quality() {
        return INSTANCE != null ? (String) INSTANCE.getSetting("Quality", "Medium") : "High";
    }

    public static int fogColor(WorldShaders.Look look) {
        return INSTANCE != null && !getBool("Natural Colors", true)
                ? ThemeColors.resolveRgb(INSTANCE.getSetting("Fog Color", ""), look.fogColor(), false)
                        & 16777215
                : look.fogColor();
    }

    public static int sunColor(WorldShaders.Look look) {
        return INSTANCE != null && !getBool("Natural Colors", true)
                ? ThemeColors.resolveRgb(INSTANCE.getSetting("Sun Color", ""), look.sunColor(), true)
                        & 16777215
                : look.sunColor();
    }

    private static float get(String string, float f, float g, float h) {
        WorldShaders worldShaders = INSTANCE;
        if (worldShaders == null) {
            return f;
        }

        float i =
                worldShaders.getSetting(string, f) instanceof Number number
                        ? number.floatValue()
                        : f;
        return Float.isNaN(i) ? f : Math.max(g, Math.min(h, i));
    }

    private static boolean getBool(String string, boolean bl) {
        WorldShaders worldShaders = INSTANCE;
        if (worldShaders == null) {
            return bl;
        } else {
            return worldShaders.getSetting(string, bl) instanceof Boolean boolean1 ? boolean1 : bl;
        }
    }

    public record Look(
            float sun,
            float shadows,
            float rays,
            float fog,
            float bloom,
            float exposure,
            float contrast,
            float saturation,
            float warmth,
            float vignette,
            int sunColor,
            int fogColor,
            int shadeColor,
            int shadowTint,
            int highTint) {}
}
