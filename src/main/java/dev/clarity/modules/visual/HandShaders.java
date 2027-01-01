package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.handshader.HandFx;
import dev.clarity.util.ThemeColors;

public class HandShaders extends ModuleBase {
    public static final String[] SHADER_NAMES =
            new String[] {
                "None",
                "Radiance",
                "Liquid Glass",
                "Cloak",
                "Ink",
                "Glow",
                "Glass",
                "Outline",
                "Echo"
            };
    public static final String[] SKY_NAMES =
            new String[] {"Sky Glass", "Sky Chrome", "Lumen", "Filament", "Eclipse"};
    public static HandShaders INSTANCE;
    private static ModuleBase source;

    public static int skyMode(String string) {
        for (int i = 0; i < SKY_NAMES.length; i++) {
            if (SKY_NAMES[i].equals(string)) {
                return i;
            }
        }

        return -1;
    }

    public static float getSkyStrength() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Sky Strength", 1.0F), 0.0F, 1.0F);
    }

    public static float getSkyDetail() {
        return cfg() == null ? 0.75F : clampF((Float) cfg().setting("Item Detail", 0.75F), 0.0F, 1.0F);
    }

    public static float getSkyBend() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Surface Flow", 1.0F), 0.0F, 2.0F);
    }

    public static float getLightGlow() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Light Glow", 1.0F), 0.0F, 2.0F);
    }

    public static float getLightFlow() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Light Flow", 1.0F), 0.0F, 3.0F);
    }

    public static float getLightWorld() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Light The World", 1.0F), 0.0F, 2.0F);
    }

    public static float getSkyEdge() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Edge Light", 1.0F), 0.0F, 2.0F);
    }

    public static float getRadianceIntensity() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Radiance Intensity", 1.0F), 0.1F, 3.0F);
    }

    public static float getRadiancePlasma() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Plasma Amount", 1.0F), 0.0F, 2.0F);
    }

    public static float getRadiancePlasmaLength() {
        return cfg() == null ? 1.2F : clampF((Float) cfg().setting("Plasma Length", 1.2F), 0.2F, 3.0F);
    }

    public static float getRadianceTurbulence() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Plasma Turbulence", 1.0F), 0.0F, 3.0F);
    }

    public static float getRadianceHandLight() {
        return cfg() == null ? 1.0F : clampF((Float) cfg().setting("Hand Light", 1.0F), 0.0F, 2.0F);
    }

    public static float getRadianceGlowSize() {
        return cfg() == null ? 14.0F : clampF((Float) cfg().setting("Radiance Glow Size", 14.0F), 2.0F, 40.0F);
    }

    public static float[][] radianceColors() {
        String string = cfg() != null ? (String) cfg().setting("Radiance Colors", "Natural") : "Natural";
        if ("Theme".equals(string)) {
            return SkyShaders.themeBlend();
        }

        int i = 10482943;
        int j = 8019199;
        if ("Custom".equals(string)) {
            i = getThemedColorSetting("Radiance Color", 0xFF000000 | i, false) & 16777215;
            j = getThemedColorSetting("Radiance Second Color", 0xFF000000 | j, true) & 16777215;
        }

        return new float[][] {
            {(i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F},
            {(j >> 16 & 0xFF) / 255.0F, (j >> 8 & 0xFF) / 255.0F, (j & 0xFF) / 255.0F}
        };
    }

    private static float clampF(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public static void useSource(ModuleBase moduleBase) {
        source = moduleBase;
    }

    private static ModuleBase cfg() {
        return source != null ? source : INSTANCE;
    }

    public HandShaders() {
        super("Hand Shaders", "Visual");
        INSTANCE = this;
    }

    public void render() {
        ShaderHelper.render();
    }

    public static String getShader() {
        if (INSTANCE == null) {
            return "None";
        }

        String string = (String) cfg().setting("Shader", "Radiance");

        for (String string1 : SHADER_NAMES) {
            if (string1.equals(string)) {
                return string;
            }
        }

        return skyMode(string) >= 0 ? string : "Radiance";
    }

    private static int parseColor(String string, int i) {
        if (string != null && !string.isEmpty()) {
            String string1 = string.startsWith("#") ? string.substring(1) : string;

            try {
                if (string1.length() == 6) {
                    return (int) (4278190080L | Long.parseLong(string1, 16));
                }

                if (string1.length() == 8) {
                    return (int) Long.parseLong(string1, 16);
                }
            } catch (NumberFormatException numberFormatException) {
            }

            return i;
        } else {
            return i;
        }
    }

    private static int getColorSetting(String string, int i) {
        String string1 = (String) cfg().setting(string, "");
        return !string1.isEmpty() ? parseColor(string1, i) : i;
    }

    private static int getThemedColorSetting(String string, int i, boolean bl) {
        String string1 = (String) cfg().setting(string, "");
        return ThemeColors.resolveArgb(string1.isEmpty() ? null : string1, i, bl);
    }

    public static boolean getGlowApplyToArm() {
        return (Boolean) cfg().setting("Apply To Arm", true);
    }

    public static boolean getGlowApplyToItems() {
        return (Boolean) cfg().setting("Apply To Items", true);
    }

    public static int getGlowColor() {
        return getColorSetting("Glow Color", -16720641);
    }

    public static double getGlowOpacity() {
        return ((Float) cfg().setting("Opacity", 0.6F)).floatValue();
    }

    public static boolean getGlowTextured() {
        return (Boolean) cfg().setting("Textured", true);
    }

    public static boolean getGlowFullbright() {
        return (Boolean) cfg().setting("Fullbright", false);
    }

    public static boolean getGlowOutline() {
        return (Boolean) cfg().setting("Outline", true);
    }

    public static int getGlowOutlineColor() {
        return getColorSetting("Glow Outline Color", -16720641);
    }

    public static double getGlowOutlineWidth() {
        return ((Float) cfg().setting("Outline Width", 1.0F)).floatValue();
    }

    public static boolean getGlowBloom() {
        return (Boolean) cfg().setting("Bloom", true);
    }

    public static double getGlowSpread() {
        return ((Float) cfg().setting("Glow Spread", 1.0F)).floatValue();
    }

    public static boolean getGlowAntialiasing() {
        return (Boolean) cfg().setting("Antialiasing", true);
    }

    public static int getOutlineColor() {
        return !"Custom".equals(cfg().setting("Outline Colors", "Theme"))
                ? ThemeColors.getAccentArgb()
                : getThemedColorSetting("Outline Color", -1, false);
    }

    public static float getOutlineThickness() {
        return (Float) cfg().setting("Outline Thickness", 1.5F);
    }

    public static float getCloakDistortion() {
        return clampF((Float) cfg().setting("Cloak Distortion", 1.0F), 0.0F, 2.0F);
    }

    public static float getCloakShimmer() {
        return clampF((Float) cfg().setting("Cloak Shimmer", 1.0F), 0.0F, 2.0F);
    }

    public static float getInkSmokeAmount() {
        return clampF((Float) cfg().setting("Smoke Amount", 1.0F), 0.0F, 2.0F);
    }

    public static float getInkSmokeLength() {
        return clampF((Float) cfg().setting("Smoke Length", 1.0F), 0.2F, 3.0F);
    }

    public static int getEchoCopies() {
        return Math.max(1, Math.min(10, Math.round((Float) cfg().setting("Echo Copies", 5.0F))));
    }

    public static float getEchoSpacing() {
        return clampF((Float) cfg().setting("Echo Spacing", 14.0F), 4.0F, 80.0F);
    }

    public static float getEchoFade() {
        return clampF((Float) cfg().setting("Echo Fade Time", 0.35F), 0.05F, 1.5F);
    }

    public static float getEchoOpacity() {
        return clampF((Float) cfg().setting("Echo Opacity", 0.6F), 0.05F, 1.0F);
    }

    public static float getEchoSoften() {
        return clampF((Float) cfg().setting("Echo Blur", 0.0F), 0.0F, 24.0F);
    }

    public static float getEchoGlowSize() {
        return clampF((Float) cfg().setting("Echo Glow Size", 18.0F), 4.0F, 48.0F);
    }

    public static float getEchoGlow() {
        return clampF((Float) cfg().setting("Echo Glow", 0.5F), 0.0F, 2.0F);
    }

    public static float getEchoTint() {
        return "Natural".equals(getEchoColors())
                ? 0.0F
                : clampF((Float) cfg().setting("Echo Color Strength", 0.7F), 0.0F, 1.0F);
    }

    public static String getEchoColors() {
        return (String) cfg().setting("Echo Colors", "Theme");
    }

    public static boolean getEchoSwingOnly() {
        return (Boolean) cfg().setting("Only When Swinging", true);
    }

    public static int[] getEchoPair() {
        return "Custom".equals(getEchoColors())
                ? new int[] {
                    ThemeColors.flashRgb(cfg().setting("Echo Color", "#7AA2F7"), 8037111),
                    ThemeColors.flashRgb(cfg().setting("Echo Second Color", "#C77DFF"), 13073919)
                }
                : new int[] {ThemeColors.getAccentArgb(), ThemeColors.getAccent2Argb()};
    }

    public static boolean getTintEnabled() {
        return (Boolean) cfg().setting("Tint", false);
    }

    public static int getTintColor() {
        return getThemedColorSetting("Tint Color", -65536, true);
    }

    public static float getTintAmount() {
        return (Float) cfg().setting("Tint Amount", 0.4F);
    }

    public static float getGlassBlur() {
        return (Float) cfg().setting("Blur", 10.0F);
    }

    public static int getGlassTint() {
        return getThemedColorSetting("Glass Tint", -3151617, false);
    }

    public static float getGlassTintAmount() {
        return (Float) cfg().setting("Glass Tint Amount", 0.2F);
    }

    public static float getGlassRefraction() {
        return (Float) cfg().setting("Refraction", 1.0F);
    }

    public static float getGlassDetail() {
        return (Float) cfg().setting("Detail", 0.35F);
    }

    public static float getGlassRim() {
        return (Float) cfg().setting("Rim Light", 0.6F);
    }

    public static String getGlowMode() {
        return (String) cfg().setting("Glow Mode", "Custom");
    }

    public static int getGlowFxColor() {
        return getThemedColorSetting("Glow Color", -8740097, false);
    }

    public static int getGlowInnerColor() {
        return getThemedColorSetting("Glow Inner Color", -1, true);
    }

    public static float getGlowRadius() {
        return (Float) cfg().setting("Glow Radius", 18.0F);
    }

    public static float getGlowIntensity() {
        return (Float) cfg().setting("Glow Intensity", 1.0F);
    }

    public static boolean getGlowPulse() {
        return (Boolean) cfg().setting("Glow Pulse", false);
    }

    public static float getLiquidRefraction() {
        return (Float) cfg().setting("Liquid Refraction", 1.0F);
    }

    public static float getLiquidThickness() {
        return (Float) cfg().setting("Thickness", 14.0F);
    }

    public static float getLiquidDispersion() {
        return (Float) cfg().setting("Dispersion", 0.25F);
    }

    public static float getLiquidFrost() {
        return (Float) cfg().setting("Frost", 0.0F);
    }

    public static int getLiquidTint() {
        return getThemedColorSetting("Liquid Tint", -1510145, false);
    }

    public static float getLiquidTintAmount() {
        return (Float) cfg().setting("Liquid Tint Amount", 0.12F);
    }

    public static float getLiquidSpecular() {
        return (Float) cfg().setting("Specular", 1.0F);
    }

    public static float getLiquidDetail() {
        return (Float) cfg().setting("Keep Detail", 0.3F);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        if (HandFx.handles(getShader())) {
            for (String string : HandFx.PROGRAMS) {
                plan.program("hand", string);
            }
        }
    }
}
