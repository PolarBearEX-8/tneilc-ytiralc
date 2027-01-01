package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.GpuFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class Weather extends ModuleBase {
    public static Weather INSTANCE;
    public static final int RAIN = 0;
    public static final int SNOW = 1;
    public static final int HAIL = 2;
    public static final int SAND = 3;
    public static final int ASH = 4;
    public static final int BOLT = 5;
    private static final int KINDS = 5;
    private final WorldRenderEvent.Listener listener = this::onWorldRender;
    private final double[] amt = new double[5];
    private double wetness = 0.0;
    private double puddleFill = 0.0;
    private double cover = 0.0;
    private double haze = 0.0;
    private double mist = 0.0;
    private double freeze = 0.0;
    private double gust = 1.0;
    private double gustT = 0.0;
    private float[] coverCol = new float[] {0.96F, 0.97F, 1.0F};
    private int coverKind = 1;
    private boolean thunderNow = false;
    private boolean blizzardNow = false;
    private final long start = System.nanoTime();
    private double nextStrike = 4.0;
    private double strikeAt = -100.0;
    private float boltX;
    private float boltZ;
    private float boltY;
    private float boltSeed;
    private final Random rnd = new Random();
    private static final float[] WHITE = new float[] {1.0F, 1.0F, 1.0F};
    private static final Weather.Ground NONE =
            new Weather.Ground(
                    0.0F, 0.0F, 0.0F, 0.0F, 0, 16777215, 0.0F, WHITE, 1, 0.0F, 0.0F, 0.0F, 0.0F,
                    0.0F, 0.0F, 0.0F, WHITE, 0.0F, 6.0F, 1.0F, WHITE, 0.0F, WHITE, 0.0F, 12.0F,
                    0.0F, 0.0F, 0.0F);
    private double windVX;
    private double windVZ;
    private String lastType = "Rain";

    public Weather() {
        super(migrateFromRain(), "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            WorldRenderEvent.register(this.listener);
        }
    }

    private static String migrateFromRain() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject != null
                    && jsonObject.has("Rain")
                    && !jsonObject.has("Weather")
                    && jsonObject.get("Rain").isJsonObject()) {
                ClarityConfig.mutate(
                        jsonObject1 -> {
                            JsonObject jsonObject2 =
                                    jsonObject1.getAsJsonObject("Rain").deepCopy();
                            if (jsonObject2.has("values")
                                    && jsonObject2.get("values").isJsonObject()) {
                                JsonObject jsonObject3 = jsonObject2.getAsJsonObject("values");
                                if (jsonObject3.has("Weather")) {
                                    String string = jsonObject3.get("Weather").getAsString();
                                    jsonObject3.addProperty(
                                            "Active", "Wet Only".equals(string) ? "Ground Only" : string);
                                    jsonObject3.remove("Weather");
                                }

                                if (jsonObject3.has("Hide Vanilla Rain")) {
                                    jsonObject3.add("Hide Vanilla Weather", jsonObject3.get("Hide Vanilla Rain"));
                                    jsonObject3.remove("Hide Vanilla Rain");
                                }

                                if (!jsonObject3.has("Type")) {
                                    jsonObject3.addProperty("Type", "Rain");
                                }
                            }

                            jsonObject1.add("Weather", jsonObject2);
                        });
            }
        } catch (Throwable throwable) {
        }

        return "Weather";
    }

    @Override
    public void onEnable() {
        WorldRenderEvent.register(this.listener);
    }

    @Override
    public void onDisable() {
        WorldRenderEvent.unregister(this.listener);
        Arrays.fill(this.amt, 0.0);
        this.wetness = this.puddleFill = this.cover = this.haze = this.mist = this.freeze = 0.0;
        this.strikeAt = -100.0;
    }

    private float f(String string, float f, float g, float h) {
        return clamp((Float) this.getSetting(string, f), g, h);
    }

    private boolean b(String string, boolean bl) {
        return (Boolean) this.getSetting(string, bl);
    }

    private String s(String string, String string1) {
        return (String) this.getSetting(string, string1);
    }

    private boolean natural() {
        return this.b("Natural Colors", true);
    }

    private int colour(String string, String string1, int i) {
        return this.natural()
                ? i
                : ThemeColors.parseHexRgb(this.getSetting(string, string1), i) & 16777215;
    }

    private String effectiveType(Minecraft minecraft) {
        String string = this.s("Type", "Auto");
        if (!"Auto".equals(string)) {
            return string;
        }

        boolean bl = false;

        try {
            bl = minecraft.level.getThunderLevel(1.0F) > 0.5F;
        } catch (Throwable throwable) {
        }

        switch (precipitationAtPlayer(minecraft)) {
            case "SNOW":
                return bl ? "Blizzard" : "Snow";
            case "RAIN":
                return bl ? "Thunderstorm" : "Rain";
            default:
                return this.b("Desert Sandstorms", false) ? "Sandstorm" : "None";
        }
    }

    private static String precipitationAtPlayer(Minecraft minecraft) {
        try {
            BlockPos blockPos = minecraft.player.blockPosition();
            Object object = minecraft.level.getBiome(blockPos).value();
            int i = 63;

            try {
                i = (Integer) minecraft.level.getClass().getMethod("getSeaLevel").invoke(minecraft.level);
            } catch (Throwable throwable) {
            }

            for (Method method : object.getClass().getMethods()) {
                if (method.getName().equals("getPrecipitationAt")) {
                    Object object1 =
                            method.getParameterCount() == 2
                                    ? method.invoke(object, blockPos, i)
                                    : (method.getParameterCount() == 1
                                            ? method.invoke(object, blockPos)
                                            : null);
                    if (object1 != null) {
                        return object1.toString().toUpperCase(Locale.ROOT);
                    }
                }
            }

            return ((Biome) minecraft.level.getBiome(blockPos).value()).hasPrecipitation()
                    ? "RAIN"
                    : "NONE";
        } catch (Throwable throwable1) {
            return "RAIN";
        }
    }

    private double strength(Minecraft minecraft, String string) {
        if ("None".equals(string)) {
            return 0.0;
        }

        String string1 = this.s("Active", "Follow Game");
        if ("Always".equals(string1)) {
            return 1.0;
        }

        if ("Ground Only".equals(string1)) {
            return 0.0;
        }

        try {
            return minecraft.level.getRainLevel(1.0F);
        } catch (Throwable throwable) {
            return 0.0;
        }
    }

    private static int kindOf(String string) {
        return switch (string) {
            case "Snow", "Blizzard" ->
                    1;
            case "Hail" -> 2;
            case "Sandstorm" -> 3;
            case "Ash Fall" -> 4;
            case "Rain", "Thunderstorm" ->
                    0;
            default -> -1;
        };
    }

    private static double baseHaze(String string) {
        return switch (string) {
            case "Blizzard" -> 0.6;
            case "Sandstorm" -> 0.7;
            case "Ash Fall" -> 0.45;
            case "Thunderstorm" -> 0.15;
            case "Snow" -> 0.12;
            case "Hail" -> 0.1;
            case "Rain" -> 0.08;
            default -> 0.0;
        };
    }

    private int naturalCover(int i) {
        return switch (i) {
            case 2 -> 15003898;
            case 3 -> 14201466;
            case 4 -> 7236198;
            default -> 16054527;
        };
    }

    private int hazeColour(String string) {
        int i =
                switch (string) {
                    case "Sandstorm" ->
                            13209166;
                    case "Ash Fall" ->
                            5920080;
                    case "Blizzard", "Snow" ->
                            14477040;
                    default -> 10134706;
                };
        return this.colour("Haze Color", "#9AA4B2", i);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            GpuFx.tickHeightmap();
            double d = 0.05;
            String string = this.effectiveType(minecraft);
            double e = this.strength(minecraft, string);
            int i = kindOf(string);
            boolean bl = "Ground Only".equals(this.s("Active", "Follow Game"));
            this.thunderNow = "Thunderstorm".equals(string) || "Blizzard".equals(string);
            this.blizzardNow = "Blizzard".equals(string);

            for (int j = 0; j < 5; j++) {
                double f = j == i ? e : 0.0;
                this.amt[j] = this.amt[j] + (f - this.amt[j]) * 0.05;
                if (this.amt[j] < 1.0E-4) {
                    this.amt[j] = 0.0;
                }
            }

            this.gustT = this.gustT + 0.05 * (0.25 + 0.5 * this.f("Gusts", 0.3F, 0.0F, 1.5F));
            this.gust =
                    1.0
                            + this.f("Gusts", 0.3F, 0.0F, 1.5F)
                                    * (0.5
                                            + 0.5
                                                    * Math.sin(this.gustT * 1.3)
                                                    * Math.sin(this.gustT * 0.37 + 1.1))
                                    * (this.thunderNow ? 1.5 : 1.0);
            double u = Math.max(2.0, ((Float) this.getSetting("Wet Up Time", 20.0F)).floatValue());
            double g = Math.max(5.0, ((Float) this.getSetting("Dry Time", 90.0F)).floatValue());
            if (!bl || i != 0 && i >= 0) {
                double h = this.amt[0] + this.amt[2] * 0.4;
                if (h > 0.15) {
                    this.wetness = Math.min(1.0, this.wetness + 0.05 / u * h);
                } else {
                    this.wetness = Math.max(0.0, this.wetness - 0.05 / g);
                }

                double l = this.wetness * this.wetness;
                this.puddleFill =
                        this.puddleFill
                                + (l - this.puddleFill)
                                        * (l > this.puddleFill ? 0.05 / (u * 1.5) : 0.05 / g)
                                        * 4.0;
                this.puddleFill = Math.max(0.0, Math.min(1.0, this.puddleFill));
            } else {
                this.wetness = 1.0;
                this.puddleFill = 1.0;
            }

            boolean bl1 = this.b("Ground Cover", true) && (i == 1 || i == 3 || i == 4 || i == 2);
            double k =
                    this.f("Cover Amount", 0.85F, 0.0F, 1.0F)
                            * (i == 2 ? this.f("Ice Cover", 0.5F, 0.0F, 1.0F) : 1.0F);
            double m = Math.max(2.0, ((Float) this.getSetting("Build Up Time", 60.0F)).floatValue());
            double n = Math.max(2.0, ((Float) this.getSetting("Melt Time", 180.0F)).floatValue());
            if (bl && bl1) {
                this.cover = k;
            } else if (bl1 && this.amt[i] > 0.1 && this.cover < k) {
                this.cover =
                        Math.min(k, this.cover + 0.05 / m * this.amt[i] * (i == 2 ? 2.5 : 1.0));
                this.coverKind = i;
            } else {
                double o = n * (this.coverKind == 2 ? 0.25 : 1.0);
                if (this.amt[0] > 0.15) {
                    o /= 3.0;
                }

                this.cover = Math.max(0.0, this.cover - 0.05 / o);
            }

            float[] v = rgb(this.colour("Cover Color", "#F4F8FF", this.naturalCover(this.coverKind)));

            for (int p = 0; p < 3; p++) {
                this.coverCol[p] = this.coverCol[p] + (v[p] - this.coverCol[p]) * 0.05F;
            }

            if (bl1 && this.amt[i] > 0.1) {
                this.coverKind = i;
            }

            double w =
                    this.b("Frozen Puddles", true) && (i == 1 || i == 2) && this.amt[i] > 0.1 ? 1.0 : 0.0;
            this.freeze = this.freeze + (w - this.freeze) * 0.01;
            double q = baseHaze(string) * this.f("Haze", 1.0F, 0.0F, 2.0F) * e;
            if (this.blizzardNow) {
                q += this.f("Whiteout", 0.55F, 0.0F, 1.0F) * e;
            }

            this.haze = this.haze + (q - this.haze) * 0.03;
            double r = this.f("Mist", 0.0F, 0.0F, 2.0F) * e;
            if ("Mist".equals(string)) {
                r += Math.max(1.0, this.f("Mist", 0.0F, 0.0F, 2.0F)) * (bl ? 1.0 : e);
            }

            this.mist = this.mist + (r - this.mist) * 0.02;
            double s = this.seconds();
            if (this.thunderNow && this.b("Lightning", true) && e > 0.3) {
                if (s >= this.nextStrike) {
                    this.strike(minecraft);
                    double t =
                            this.f("Lightning Rate", 6.0F, 0.5F, 40.0F) * (this.blizzardNow ? 0.35 : 1.0);
                    this.nextStrike = s + -Math.log(1.0 - this.rnd.nextDouble() * 0.999) * 60.0 / t;
                }
            } else if (s > this.nextStrike) {
                this.nextStrike = s + 3.0;
            }
        }
    }

    private void strike(Minecraft minecraft) {
        double d = this.rnd.nextDouble() * Math.PI * 2.0;
        double e = 28.0 + this.rnd.nextDouble() * 70.0;
        this.boltX = (float) (Math.cos(d) * e);
        this.boltZ = (float) (Math.sin(d) * e);
        this.boltY = -12.0F;

        try {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int i =
                    minecraft.level.getHeight(
                            Types.MOTION_BLOCKING,
                            (int) Math.floor(vec3.x + this.boltX),
                            (int) Math.floor(vec3.z + this.boltZ));
            this.boltY = (float) (i - vec3.y);
        } catch (Throwable throwable) {
        }

        this.boltSeed = this.rnd.nextFloat() * 100.0F;
        this.strikeAt = this.seconds();
    }

    private double seconds() {
        return (System.nanoTime() - this.start) / 1.0E9;
    }

    private float flash() {
        double d = this.seconds() - this.strikeAt;
        if (!(d < 0.0) && !(d > 1.2)) {
            double e = Math.exp(-d * 7.0) + 0.6 * Math.exp(-Math.pow((d - 0.16) / 0.05, 2.0));
            return (float) (e * this.f("Flash Brightness", 1.0F, 0.0F, 2.0F));
        } else {
            return 0.0F;
        }
    }

    public static boolean groundActive() {
        Weather weather = INSTANCE;
        if (weather != null && weather.isEnabled()) {
            boolean bl = weather.b("Wet Ground", true) && weather.wetness > 0.002;
            return bl
                    || weather.cover > 0.002
                    || weather.haze > 0.002
                    || weather.mist > 0.002
                    || weather.flash() > 0.002;
        } else {
            return false;
        }
    }

    public static boolean wetActive() {
        return groundActive();
    }

    public static Weather.Ground groundState() {
        Weather weather = INSTANCE;
        if (!groundActive()) {
            return NONE;
        }

        boolean bl = weather.b("Wet Ground", true);

        byte b =
                switch (weather.s("Reflection Quality", "Medium")) {
                    case "Low" ->
                            16;
                    case "High" ->
                            40;
                    default -> 24;
                };
        if ((Float) weather.getSetting("Reflections", 1.0F) <= 0.01F) {
            b = 0;
        }

        int i = ThemeColors.parseHexRgb(weather.getSetting("Water Tint", "#C8DCF0"), 13163760);
        double d = Math.toRadians(((Float) weather.getSetting("Wind Direction", 30.0F)).floatValue());
        float[] f = rgb(weather.colour("Mist Color", "#C8D0DA", 13160666));
        return new Weather.Ground(
                bl ? (float) (weather.wetness * weather.f("Wetness", 1.0F, 0.0F, 1.5F)) : 0.0F,
                bl ? (float) (weather.puddleFill * weather.f("Puddles", 0.45F, 0.0F, 1.0F)) : 0.0F,
                (float)
                        (Math.min(1.0, weather.amt[0] * 1.4)
                                * weather.f("Ripples", 1.0F, 0.0F, 1.5F)),
                weather.f("Reflections", 1.0F, 0.0F, 1.5F),
                b,
                i,
                (float) weather.cover,
                (float[]) weather.coverCol.clone(),
                weather.coverKind,
                weather.f("Sparkle", 1.0F, 0.0F, 2.0F),
                weather.f("Cover on Sides", 0.35F, 0.0F, 1.0F),
                weather.f("Blue Shadows", 0.5F, 0.0F, 1.0F),
                (float) Math.cos(d),
                (float) Math.sin(d),
                (float) weather.freeze,
                (float) Math.min(1.5, weather.haze),
                rgb(weather.hazeColour(weather.lastType)),
                (float) weather.mist,
                weather.f("Mist Height", 6.0F, 1.0F, 40.0F),
                weather.f("Mist Drift", 1.0F, 0.0F, 3.0F),
                f,
                weather.flash(),
                rgb(weather.colour("Flash Color", "#CFD8FF", 13621503)),
                weather.rainClock(),
                weather.rainSpeed(),
                weather.rainDensity(),
                (float) weather.windVX,
                (float) weather.windVZ);
    }

    float rainClock() {
        return (float) (this.seconds() % 3600.0);
    }

    float rainSpeed() {
        return 12.0F * this.f("Fall Speed", 1.0F, 0.2F, 3.0F) * (this.thunderNow ? 1.15F : 1.0F);
    }

    float rainDensity() {
        return (float)
                Math.max(
                        0.0,
                        Math.min(
                                4.0,
                                0.65
                                        * this.amt[0]
                                        * (this.thunderNow ? 1.6 : 1.0)
                                        * this.f("Intensity", 1.0F, 0.05F, 4.0F)));
    }

    public static double[] windNow() {
        Weather weather = INSTANCE;
        return weather != null && weather.isEnabled()
                ? new double[] {
                    Math.toRadians(((Float) weather.getSetting("Wind Direction", 30.0F)).floatValue()),
                    weather.f("Wind", 0.6F, 0.0F, 3.0F) * weather.gust
                }
                : null;
    }

    private void onWorldRender(PoseStack poseStack, float k) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null) {
                this.lastType = this.effectiveType(minecraft);
                float f = (float) (this.seconds() % 3600.0);
                float g = brightness(minecraft);
                float h = (Float) this.getSetting("Wind Direction", 30.0F);
                double d = Math.toRadians(h);
                float i = (float) (this.f("Wind", 0.6F, 0.0F, 3.0F) * this.gust);
                double e = i * this.rainSpeed() * 0.6;
                this.windVX = Math.cos(d) * e;
                this.windVZ = Math.sin(d) * e;
                if (this.amt[0] > 0.01) {
                    this.drawRain(minecraft, f, g, d, i);
                }

                for (int j = 1; j <= 4; j++) {
                    if (this.amt[j] > 0.01) {
                        this.drawKind(j, f, g, d, i);
                    }
                }

                this.drawBolt(f);
            }
        }
    }

    private void drawRain(Minecraft minecraft, float ba, float f, double e, float bb) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float g = this.f("Area", 36.0F, 8.0F, 64.0F);
        float h = this.rainDensity();
        if (!(h <= 0.001F)) {
            double d = 0.5;
            int i = Math.min(192, (int) Math.ceil(g * 2.0F / 0.5) + 2 & -2);
            float j = Math.min(g, (float) (i * 0.5 * 0.5 - 0.5));
            int k = Math.max(1, Math.min(4, (int) Math.ceil(h)));
            int l = i * i * k * 2;
            float m = this.rainSpeed();
            float n = (float) this.windVX;
            float o = (float) this.windVZ;
            long p = (long) Math.floor(vec3.x / 0.5);
            long q = (long) Math.floor(vec3.z / 0.5);
            float r = (float) (vec3.x - p * 0.5);
            float s = (float) (vec3.z - q * 0.5);
            float t = (float) Math.floorMod(p, 65536L);
            float u = (float) Math.floorMod(q, 65536L);
            int v = GpuFx.heightTextureForRain();
            float[] w = GpuFx.heightmapInfo();
            int x =
                    this.natural()
                            ? 13228266
                            : ThemeColors.resolveRgb(
                                            this.getSetting("Drop Color", "#C9D8EA"), 13228266, false)
                                    & 16777215;
            float y =
                    this.f("Drop Opacity", 0.7F, 0.05F, 1.0F) * (float) Math.min(1.0, this.amt[0] * 1.3);
            boolean bl = this.b("Splashes", true);
            float z = this.rainClock();
            WorldFx.drawInstanced(
                    "rainfx",
                    l,
                    false,
                    v,
                    shader -> {
                        shader.setUniform1f("uRainTime", z);
                        shader.setUniform1f("uRainSpeed", m);
                        shader.setUniform1f("uRainDensity", h);
                        shader.setUniform2f("uCamCell", t, u);
                        shader.setUniform2f("uCamFrac", r, s);
                        shader.setUniform1i("uCells", i);
                        shader.setUniform1i("uLayers", k);
                        shader.setUniform1f("uArea", j);
                        shader.setUniform2f("uWind", n, o);
                        shader.setUniform1f("uSize", this.f("Drop Size", 1.0F, 0.2F, 4.0F));
                        shader.setUniform1f("uLen", this.f("Drop Length", 1.0F, 0.2F, 4.0F));
                        shader.setUniform1f("uSplashSize", this.f("Splash Size", 1.0F, 0.2F, 3.0F));
                        shader.setUniform1f("uSplashTime", 0.28F);
                        shader.setUniform1i("uSplash", bl ? 1 : 0);
                        shader.setUniform1i("uHeight", 0);
                        shader.setUniform2f("uHmOff", w[0], w[1]);
                        shader.setUniform1f("uHmCamY", w[2]);
                        shader.setUniform1i("uUseHeight", v != 0 ? 1 : 0);
                        shader.setUniform1i("uHmSize", (int) w[3]);
                        shader.setUniform3f(
                                "uColor",
                                (x >> 16 & 0xFF) / 255.0F,
                                (x >> 8 & 0xFF) / 255.0F,
                                (x & 0xFF) / 255.0F);
                        shader.setUniform1f("uOpacity", y);
                        shader.setUniform1f("uLight", f);
                    });
        }
    }

    private void drawKind(int i, float f, float g, double d, float h) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float j = this.f("Area", 36.0F, 8.0F, 64.0F);
        float k = j * 2.0F;
        float l = i == 3 ? 14.0F : 26.0F;
        float m = (float) this.amt[i];
        float n = this.f("Intensity", 1.0F, 0.05F, 4.0F);
        float o = k * k / 3136.0F;
        float p = this.f("Fall Speed", 1.0F, 0.2F, 3.0F);
        float v = 0.0F;
        float w = 0.0F;
        float x = 0.0F;
        float y = 0.0F;
        int q;
        float r;
        float s;
        float t;
        float u;
        int z;
        switch (i) {
            case 1:
                q = this.blizzardNow ? 11000 : 6500;
                r = (this.blizzardNow ? 3.2F : 1.5F) * p;
                s =
                        this.blizzardNow
                                ? (0.6F + h) * 9.0F * this.f("Blizzard Wind", 1.0F, 0.2F, 3.0F)
                                : h * 2.2F;
                t = this.f("Flake Size", 1.0F, 0.2F, 4.0F);
                u = this.f("Flake Opacity", 0.85F, 0.05F, 1.0F);
                v = this.f("Flutter", 1.0F, 0.0F, 3.0F) * (this.blizzardNow ? 0.4F : 1.0F);
                w = this.f("Settle Time", 2.5F, 0.0F, 10.0F);
                z = this.colour("Flake Color", "#F6F9FF", 16185855);
                break;
            case 2:
                q = 3200;
                r = 17.0F * p;
                s = h * 4.0F;
                t = this.f("Hail Size", 1.0F, 0.3F, 4.0F);
                u = 0.95F;
                x = this.f("Bounce", 0.6F, 0.0F, 1.5F);
                w = 0.9F;
                z = this.colour("Flake Color", "#F6F9FF", 15267071);
                break;
            case 3:
                q = 14000;
                r = 1.0F * p;
                s = (5.0F + 10.0F * h) * this.f("Dust Speed", 1.0F, 0.2F, 3.0F);
                t = this.f("Dust Size", 1.0F, 0.2F, 4.0F);
                u = this.f("Dust Opacity", 0.55F, 0.05F, 1.0F);
                v = 1.0F;
                z = this.colour("Dust Color", "#D9A766", 14264166);
                break;
            default:
                q = 5000;
                r = 0.9F * p;
                s = h * 1.8F;
                t = this.f("Flake Size", 1.0F, 0.2F, 4.0F) * 1.3F;
                u = this.f("Flake Opacity", 0.85F, 0.05F, 1.0F);
                v = this.f("Flutter", 1.0F, 0.0F, 3.0F) * 1.3F;
                w = this.f("Settle Time", 2.5F, 0.0F, 10.0F) * 0.6F;
                y = this.f("Embers", 0.35F, 0.0F, 1.0F);
                z = this.colour("Flake Color", "#F6F9FF", 9078144);
        }

        int ba = (int) Math.min(60000.0F, q * m * n * o);
        if (ba > 0) {
            float bb = r;
            float bc = t;
            float bd = v;
            float be = w;
            float bf = x;
            float bg = y;
            float bh = (float) Math.cos(d) * s;
            float bi = (float) Math.sin(d) * s;
            float bj = u * Math.min(1.0F, m * 1.3F);
            float bk = (float) mod(vec3.x, k);
            float bl = (float) mod(vec3.y, l);
            float bm = (float) mod(vec3.z, k);
            int bn = GpuFx.heightTextureForRain();
            float[] bo = GpuFx.heightmapInfo();
            float[] bp = rgb(z);
            float[] bq = rgb(this.colour("Ember Color", "#FF7A2A", 16742954));

            byte b =
                    switch (this.s("Flake Shape", "Mixed")) {
                        case "Soft" ->
                                0;
                        case "Star" ->
                                1;
                        default -> 2;
                    };
            WorldFx.drawInstanced(
                    "weatherfx",
                    ba,
                    false,
                    bn,
                    shader -> {
                        shader.setUniform1i("uKind", i);
                        shader.setUniform1f("uTime", f);
                        shader.setUniform2f("uBox", k, l);
                        shader.setUniform3f("uCamMod", bk, bl, bm);
                        shader.setUniform1f("uSpeed", bb);
                        shader.setUniform2f("uWind", bh, bi);
                        shader.setUniform1f("uSize", bc);
                        shader.setUniform1f("uFlutter", bd);
                        shader.setUniform1f("uSettle", be);
                        shader.setUniform1f("uBounce", bf);
                        shader.setUniform1f("uEmbers", bg);
                        shader.setUniform1i("uShape", b);
                        shader.setUniform1i("uHeight", 0);
                        shader.setUniform2f("uHmOff", bo[0], bo[1]);
                        shader.setUniform1f("uHmCamY", bo[2]);
                        shader.setUniform1i("uUseHeight", bn != 0 ? 1 : 0);
                        shader.setUniform1i("uHmSize", (int) bo[3]);
                        shader.setUniform3f("uColor", bp[0], bp[1], bp[2]);
                        shader.setUniform3f("uColor2", bq[0], bq[1], bq[2]);
                        shader.setUniform1f("uOpacity", bj);
                        shader.setUniform1f("uLight", g);
                    });
        }
    }

    private void drawBolt(float f) {
        double d = this.seconds() - this.strikeAt;
        if (this.b("Bolts", true) && !(d < 0.0) && !(d > 0.45)) {
            float[] g = rgb(this.colour("Bolt Color", "#E6ECFF", 15133951));
            float h = (float) d;
            byte b = 40;
            WorldFx.drawInstanced(
                    "weatherfx",
                    80,
                    false,
                    0,
                    shader -> {
                        shader.setUniform1i("uKind", 5);
                        shader.setUniform1f("uTime", f);
                        shader.setUniform4f(
                                "uBolt", this.boltX, this.boltY, this.boltZ, this.boltSeed);
                        shader.setUniform1f("uBoltAge", h);
                        shader.setUniform1i("uSegs", 40);
                        shader.setUniform1f("uSize", this.f("Bolt Width", 1.0F, 0.3F, 4.0F));
                        shader.setUniform3f("uColor", g[0], g[1], g[2]);
                        shader.setUniform3f("uColor2", g[0], g[1], g[2]);
                        shader.setUniform1f("uOpacity", 1.0F);
                        shader.setUniform1f("uLight", 1.0F);
                        shader.setUniform1i("uUseHeight", 0);
                    });
        }
    }

    private static float brightness(Minecraft minecraft) {
        float f = 1.0F - 0.9F * StreetLights.nightLinear(WorldShaderRenderer.dayFactor());

        try {
            float g = minecraft.level.getSkyDarken() / 11.0F;
            return (0.22F + 0.78F * (1.0F - g)) * f;
        } catch (Throwable throwable) {
            return 0.8F * f;
        }
    }

    public static float rainNow() {
        Weather weather = INSTANCE;
        return weather != null && weather.isEnabled()
                ? (float)
                        Math.min(1.0, weather.amt[0] + weather.amt[1] * 0.6 + weather.amt[3] * 0.8)
                : 0.0F;
    }

    public static boolean hideVanilla() {
        Weather weather = INSTANCE;
        return weather != null
                && weather.isEnabled()
                && (Boolean) weather.getSetting("Hide Vanilla Weather", true);
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    private static double mod(double d, double e) {
        double f = d % e;
        return f < 0.0 ? f + e : f;
    }

    public record Ground(
            float wet,
            float puddles,
            float ripples,
            float gloss,
            int ssrSteps,
            int tint,
            float cover,
            float[] coverCol,
            int coverKind,
            float sparkle,
            float sides,
            float blueShadows,
            float windX,
            float windZ,
            float freeze,
            float haze,
            float[] hazeCol,
            float mist,
            float mistHeight,
            float mistDrift,
            float[] mistCol,
            float flash,
            float[] flashCol,
            float rainTime,
            float rainSpeed,
            float rainDensity,
            float windVX,
            float windVZ) {}
}
