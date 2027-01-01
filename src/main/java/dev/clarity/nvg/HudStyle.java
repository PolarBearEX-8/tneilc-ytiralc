package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import dev.clarity.clickgui.GuiData;
import dev.clarity.config.ClarityConfig;
import dev.clarity.util.Chroma;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class HudStyle {
    public static final String MODULE = "HUD";
    public static final String[] BACKGROUNDS =
            new String[] {"Solid", "Gradient", "Blur", "Glass", "Liquid", "Outline", "None"};
    private static final float[] XF = new float[6];
    private static boolean blurUsedNow;
    private static boolean blurUsedLast;
    private static boolean animNow;
    private static boolean animLast;
    public static final int AUTO = -1;
    private static final int THEME1 = -2;
    private static final int THEME2 = -3;
    private static final int SH_ROUNDED = 0;
    private static final int SH_SQUIRCLE = 1;
    private static final int SH_CHAMFER = 2;
    private static final int SH_SCOOP = 3;
    private static final int SH_SHARP = 4;
    public static final String ISLANDS = "Islands";
    private static final int ISLANDS_TEXT = 16777215;
    private static final int ISLANDS_MUTED = 10132132;
    private static final int ISLANDS_TRACK = 2894897;
    private static final Map<String, HudStyle.Look> CACHE = new HashMap<>();
    private static int cacheRev = Integer.MIN_VALUE;
    private static final HudStyle.Look[] STACK = new HudStyle.Look[8];
    private static int depth = 0;
    private static final float[][] PIVOT = new float[8][3];
    private static final Map<String, double[]> VIS = new HashMap<>();
    private static final Map<String, float[]> LAST_BOX = new HashMap<>();
    private static final Map<String, float[]> FRAME_BOX = new HashMap<>();
    private static final HudStyle.NumberFill NUMBER_FILL = new HudStyle.NumberFill();
    private static float[] PTS = new float[512];
    private static int ptN;
    private static float cornerLim;
    private static final Map<String, Integer> PATTERN_IMG = new HashMap<>();
    private static long patternVg = 0L;

    private HudStyle() {}

    public static boolean islands() {
        return global().islands;
    }

    public static boolean statusRings() {
        return bool("HUD", "Status Rings", true);
    }

    private static HudStyle.Panel islandsPanel() {
        HudStyle.Panel panel = new HudStyle.Panel();
        int i = colour("HUD", "Islands Color");
        panel.panelRgb = i == -1 ? 0 : i;
        panel.opacity = num("HUD", "Islands Opacity", 1.0F, 0.2F, 1.0F);
        panel.border = false;
        panel.shine = false;
        panel.radius = 14.0F;
        return panel;
    }

    private static HudStyle.Look global() {
        return look("HUD");
    }

    private static HudStyle.Look cur() {
        return depth > 0 ? STACK[depth - 1] : global();
    }

    public static boolean inElement() {
        return depth > 0;
    }

    private static HudStyle.Look look(String string) {
        int i = ClarityConfig.revision();
        if (i != cacheRev) {
            CACHE.clear();
            cacheRev = i;
        }

        HudStyle.Look look = (HudStyle.Look) CACHE.get(string);
        if (look == null) {
            look = load(string);
            CACHE.put(string, look);
        }

        return look;
    }

    private static Object raw(String string, String string1) {
        try {
            return ClarityConfig.getSetting(string, string1);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static boolean truthy(Object object) {
        return object instanceof Boolean boolean_
                ? boolean_
                : "true".equalsIgnoreCase(String.valueOf(object));
    }

    private static boolean bool(String string, String string1, boolean bl) {
        Object object = raw(string, string1);
        return object == null ? bl : truthy(object);
    }

    private static float num(String string, String string1, float f, float g, float h) {
        Object object = raw(string, string1);
        float i = f;
        if (object instanceof Number number) {
            i = number.floatValue();
        } else if (object != null) {
            try {
                i = Float.parseFloat(String.valueOf(object).trim());
            } catch (NumberFormatException numberFormatException) {
            }
        }

        if (Float.isNaN(i)) {
            i = f;
        }

        return i < g ? g : (i > h ? h : i);
    }

    private static String str(String string, String string1, String string2) {
        Object object = raw(string, string1);
        return object == null ? string2 : String.valueOf(object);
    }

    private static int colour(String string, String string1) {
        Object object = raw(string, string1);
        if (object == null) {
            return -1;
        }

        String string2 = String.valueOf(object).trim();
        if (string2.isEmpty()
                || string2.equalsIgnoreCase("auto")
                || string2.equalsIgnoreCase("default")) {
            return -1;
        }

        if (string2.equalsIgnoreCase("theme")) {
            return -2;
        }

        if (string2.equalsIgnoreCase("theme2")) {
            return -3;
        }

        int i = ThemeColors.parseHexRgb(string2, Integer.MIN_VALUE);
        return i == Integer.MIN_VALUE ? -1 : i & 16777215;
    }

    private static int themed(int i) {
        if (i == -2) {
            return ThemeColors.getAccentRgb();
        } else {
            return i == -3 ? ThemeColors.getAccent2Rgb() : i;
        }
    }

    private static HudStyle.Bg parseBg(String string) {
        if (string == null) {
            return null;
        }

        switch (string) {
            case "Solid":
                return HudStyle.Bg.SOLID;
            case "Gradient":
                return HudStyle.Bg.GRADIENT;
            case "Blur":
                return HudStyle.Bg.BLUR;
            case "Glass":
                return HudStyle.Bg.GLASS;
            case "Liquid":
                return HudStyle.Bg.LIQUID;
            case "Outline":
                return HudStyle.Bg.OUTLINE;
            case "None", "false":
                return HudStyle.Bg.NONE;
            default:
                return null;
        }
    }

    private static int parseShape(String string) {
        if (string == null) {
            return 0;
        }

        return switch (string) {
            case "Squircle" -> 1;
            case "Chamfer" -> 2;
            case "Scoop" -> 3;
            case "Sharp" -> 4;
            default -> 0;
        };
    }

    private static HudStyle.Panel loadPanel(String string, boolean bl) {
        HudStyle.Panel panel = new HudStyle.Panel();
        HudStyle.Bg bg = parseBg(str(string, bl ? "Background" : "Panel Style", "Solid"));
        if (bg == null && bl) {
            if (truthy(raw(string, "Liquid Glass"))) {
                bg = HudStyle.Bg.GLASS;
            } else if (truthy(raw(string, "Blur"))) {
                bg = HudStyle.Bg.BLUR;
            }
        }

        panel.bg = bg == null ? HudStyle.Bg.SOLID : bg;
        panel.panelRgb = colour(string, "Panel Color");
        panel.gradRgb = colour(string, "Gradient Color");
        panel.gradDir = str(string, "Gradient Direction", "Vertical");
        panel.gradAngle = num(string, "Gradient Angle", 90.0F, 0.0F, 360.0F);
        panel.gradSpeed = num(string, "Gradient Speed", 1.0F, -10.0F, 10.0F);
        panel.opacity = num(string, bl ? "Background Opacity" : "Panel Opacity", 0.85F, 0.0F, 1.0F);
        Object object = raw(string, bl ? "Effect" : "Panel Effect");
        if (object == null && bl) {
            object = raw(string, "Shader");
        }

        panel.effect = object == null ? 0 : HudFx.styleIndex(String.valueOf(object));
        panel.effectStrength = num(string, "Effect Strength", 0.55F, 0.05F, 1.0F);
        panel.expand = num(string, "Panel Expand", 0.0F, -12.0F, 32.0F);
        panel.lqRefraction = num(string, "Liquid Refraction", 1.0F, 0.0F, 3.0F);
        panel.lqDispersion = num(string, "Liquid Dispersion", 0.25F, 0.0F, 1.0F);
        panel.lqLens = num(string, "Liquid Lens Size", 14.0F, 4.0F, 40.0F);
        panel.lqFrost = num(string, "Liquid Frost", 0.0F, 0.0F, 20.0F);
        panel.lqTint = num(string, "Liquid Tint", 0.25F, 0.0F, 1.0F);
        panel.lqHighlight = num(string, "Liquid Highlight", 1.0F, 0.0F, 2.0F);
        panel.radius = num(string, "Corner Radius", 8.0F, 0.0F, 48.0F);
        panel.shape = parseShape(str(string, "Corner Shape", "Rounded"));
        panel.customCorners = bool(string, "Custom Corners", false);
        panel.rtl = num(string, "Top Left Radius", panel.radius, 0.0F, 64.0F);
        panel.rtr = num(string, "Top Right Radius", panel.radius, 0.0F, 64.0F);
        panel.rbr = num(string, "Bottom Right Radius", panel.radius, 0.0F, 64.0F);
        panel.rbl = num(string, "Bottom Left Radius", panel.radius, 0.0F, 64.0F);
        Object object1 = raw(string, "Border");
        panel.border = object1 == null || truthy(object1);
        panel.borderStyle = str(string, "Border Style", "Solid");
        panel.borderRgb = colour(string, "Border Color");
        panel.border2Rgb = colour(string, "Border Color 2");
        panel.borderWidth = num(string, "Border Width", 1.0F, 0.25F, 8.0F);
        panel.borderOpacity = num(string, "Border Opacity", 1.0F, 0.0F, 1.0F);
        panel.dashLen = num(string, "Dash Length", 6.0F, 0.5F, 60.0F);
        panel.dashGap = num(string, "Dash Gap", 4.0F, 0.5F, 60.0F);
        panel.borderSpeed = num(string, "Border Speed", 1.0F, -10.0F, 10.0F);
        panel.snakeLen = num(string, "Snake Length", 0.3F, 0.02F, 1.0F);
        panel.shadow = bool(string, "Shadow", false);
        panel.shadowRgb = colour(string, "Shadow Color");
        panel.shadowSize = num(string, "Shadow Size", 10.0F, 1.0F, 80.0F);
        panel.shadowOpacity = num(string, "Shadow Opacity", 0.35F, 0.0F, 1.0F);
        panel.shadowX = num(string, "Shadow Offset X", 0.0F, -40.0F, 40.0F);
        panel.shadowY = num(string, "Shadow Offset Y", 2.5F, -40.0F, 40.0F);
        panel.glow = bool(string, "Panel Glow", false);
        panel.glowRgb = colour(string, "Panel Glow Color");
        panel.glowSize = num(string, "Panel Glow Size", 12.0F, 1.0F, 80.0F);
        panel.glowOpacity = num(string, "Panel Glow Opacity", 0.5F, 0.0F, 1.0F);
        panel.glowPulse = bool(string, "Glow Pulse", false);
        panel.inner = bool(string, "Inner Shadow", false);
        panel.innerRgb = colour(string, "Inner Shadow Color");
        panel.innerSize = num(string, "Inner Shadow Size", 8.0F, 1.0F, 40.0F);
        panel.innerOpacity = num(string, "Inner Shadow Opacity", 0.4F, 0.0F, 1.0F);
        panel.shine = bool(string, "Shine", true);
        panel.shineStyle = str(string, "Shine Style", "Line");
        panel.shineStrength = num(string, "Shine Strength", 1.0F, 0.0F, 3.0F);
        panel.sweepSpeed = num(string, "Sweep Speed", 1.0F, 0.1F, 10.0F);
        panel.stripe = str(string, "Accent Stripe", "None");
        panel.stripeWidth = num(string, "Stripe Width", 2.0F, 0.5F, 12.0F);
        panel.stripeLength = num(string, "Stripe Length", 1.0F, 0.02F, 1.0F);
        panel.stripeRgb = colour(string, "Stripe Color");
        panel.stripeAlign = str(string, "Stripe Align", "Center");
        panel.stripeGlow = bool(string, "Stripe Glow", false);
        panel.pattern = str(string, "Pattern", "None");
        panel.patternRgb = colour(string, "Pattern Color");
        panel.patternOpacity = num(string, "Pattern Opacity", 0.08F, 0.0F, 1.0F);
        panel.patternScale = num(string, "Pattern Scale", 1.0F, 0.1F, 8.0F);
        panel.patternScrollX = num(string, "Pattern Scroll X", 0.0F, -200.0F, 200.0F);
        panel.patternScrollY = num(string, "Pattern Scroll Y", 0.0F, -200.0F, 200.0F);
        return panel;
    }

    private static HudStyle.TextFx loadTextFx(String string) {
        HudStyle.TextFx textFx = new HudStyle.TextFx();
        textFx.shadowOpacity = num(string, "Shadow Strength", 0.5F, 0.05F, 1.0F);
        textFx.shadowRgb = colour(string, "Text Shadow Color");
        textFx.shadowDist = num(string, "Text Shadow Distance", 1.0F, 0.0F, 8.0F);
        textFx.shadowBlur = num(string, "Text Shadow Blur", 0.0F, 0.0F, 16.0F);
        textFx.textCase = str(string, "Text Case", "Normal");
        textFx.weight = str(string, "Font Weight", "Default");
        textFx.spacing = num(string, "Letter Spacing", 0.0F, -3.0F, 12.0F);
        textFx.outline = bool(string, "Text Outline", false);
        textFx.outlineRgb = colour(string, "Text Outline Color");
        textFx.outlineWidth = num(string, "Text Outline Width", 0.75F, 0.25F, 4.0F);
        textFx.glow = bool(string, "Text Glow", false);
        textFx.glowRgb = colour(string, "Text Glow Color");
        textFx.glowSize = num(string, "Text Glow Size", 6.0F, 1.0F, 30.0F);
        textFx.glowOpacity = num(string, "Text Glow Opacity", 0.6F, 0.0F, 1.0F);
        textFx.fill = str(string, "Text Fill", "Solid");
        textFx.fillTarget = str(string, "Fill Target", "All Text");
        textFx.fillStrength = num(string, "Fill Strength", 1.0F, 0.0F, 1.0F);
        textFx.fillSpeed = num(string, "Fill Speed", 1.0F, 0.05F, 10.0F);
        textFx.fillSpread = num(string, "Fill Spread", 0.08F, 0.005F, 1.0F);
        return textFx;
    }

    private static HudStyle.Filter loadFilter(String string) {
        HudStyle.Filter filter = new HudStyle.Filter();
        filter.hue = num(string, "Hue Shift", 0.0F, -180.0F, 180.0F);
        filter.sat = num(string, "Saturation", 1.0F, 0.0F, 3.0F);
        filter.bright = num(string, "Brightness", 1.0F, 0.0F, 3.0F);
        filter.tintRgb = colour(string, "Tint Color");
        filter.tintAmt = num(string, "Tint Amount", 0.0F, 0.0F, 1.0F);
        filter.invert = bool(string, "Invert Colors", false);
        filter.settle();
        return filter;
    }

    private static HudStyle.Look load(String string) {
        HudStyle.Look look = new HudStyle.Look();
        look.module = string;
        boolean bl = "HUD".equals(string);
        HudStyle.Look look1 = bl ? null : global();
        look.p = !bl && !bool(string, "Custom Panel", false) ? look1.p : loadPanel(string, bl);
        look.accentRgb = colour(string, "Accent Color");
        look.accent2Rgb = colour(string, "Accent 2 Color");
        look.textRgb = colour(string, "Text Color");
        look.mutedRgb = colour(string, "Secondary Color");
        look.goodRgb = colour(string, "Good Color");
        look.warnRgb = colour(string, "Warn Color");
        look.badRgb = colour(string, "Bad Color");
        String string1 = str(string, "Color Animation", bl ? "None" : "Default");
        look.colorSpeed = num(string, "Color Speed", 1.0F, 0.05F, 10.0F);
        look.rainbowSat = num(string, "Rainbow Saturation", 0.6F, 0.0F, 1.0F);
        look.rainbowBright = num(string, "Rainbow Brightness", 1.0F, 0.05F, 1.0F);
        if (!bl) {
            if (look.accentRgb == -1) {
                look.accentRgb = look1.accentRgb;
            }

            if (look.accent2Rgb == -1) {
                look.accent2Rgb = look1.accent2Rgb;
            }

            if (look.textRgb == -1) {
                look.textRgb = look1.textRgb;
            }

            if (look.mutedRgb == -1) {
                look.mutedRgb = look1.mutedRgb;
            }

            if (look.goodRgb == -1) {
                look.goodRgb = look1.goodRgb;
            }

            if (look.warnRgb == -1) {
                look.warnRgb = look1.warnRgb;
            }

            if (look.badRgb == -1) {
                look.badRgb = look1.badRgb;
            }

            if ("Default".equals(string1)) {
                string1 = look1.colorAnim;
                look.colorSpeed = look1.colorSpeed;
                look.rainbowSat = look1.rainbowSat;
                look.rainbowBright = look1.rainbowBright;
            }
        }

        look.colorAnim = string1;
        HudStyle.Filter filter = loadFilter(string);
        if (bl) {
            look.filter = filter;
        } else {
            HudStyle.Filter filter1 = look1.filter;
            HudStyle.Filter filter2 = new HudStyle.Filter();
            filter2.hue = filter1.hue + filter.hue;
            filter2.sat = filter1.sat * filter.sat;
            filter2.bright = filter1.bright * filter.bright;
            boolean bl1 = filter.tintRgb != -1 && filter.tintAmt > 0.001F;
            filter2.tintRgb = bl1 ? filter.tintRgb : filter1.tintRgb;
            filter2.tintAmt = bl1 ? filter.tintAmt : filter1.tintAmt;
            filter2.invert = filter1.invert ^ filter.invert;
            filter2.settle();
            look.filter = filter2;
        }

        look.islands = bl ? "Islands".equals(str(string, "Design", "Modern")) : look1.islands;
        String string3 =
                bl && look.islands
                        ? str(string, "Islands Font", "Outfit")
                        : str(string, "Font", bl ? "Inter" : "Default");
        if (!bl && "Default".equals(string3)) {
            string3 = look1.fontFamily;
        }

        look.fontFamily = ClarityFonts.FAMILIES.containsKey(string3) ? string3 : "Inter";
        look.roll = bool(string, "Roll Numbers", true);
        HudStyle.TextFx textFx =
                !bl && !bool(string, "Custom Text FX", false) ? look1.tx : loadTextFx(string);
        boolean bl2;
        if (bl) {
            bl2 = bool(string, "Text Shadow", false);
        } else {
            String string2 = str(string, "Text Shadow", "Default");
            bl2 =
                    "On".equals(string2)
                            || "true".equals(string2)
                            || !"Off".equals(string2)
                                    && !"false".equals(string2)
                                    && look1.tx.shadow;
        }

        if (textFx.shadow != bl2) {
            HudStyle.TextFx textFx1 = copy(textFx);
            textFx1.shadow = bl2;
            textFx = textFx1;
        }

        look.tx = textFx;
        if (!bl && bool("HUD", "Sync All Elements", false)) {
            look.p = look1.p;
            look.accentRgb = look1.accentRgb;
            look.accent2Rgb = look1.accent2Rgb;
            look.textRgb = look1.textRgb;
            look.mutedRgb = look1.mutedRgb;
            look.goodRgb = look1.goodRgb;
            look.warnRgb = look1.warnRgb;
            look.badRgb = look1.badRgb;
            look.colorAnim = look1.colorAnim;
            look.colorSpeed = look1.colorSpeed;
            look.rainbowSat = look1.rainbowSat;
            look.rainbowBright = look1.rainbowBright;
            look.filter = look1.filter;
            look.fontFamily = look1.fontFamily;
            look.tx = look1.tx;
        }

        if (look.islands) {
            look.p = bl ? islandsPanel() : look1.p;
            look.tx = bl ? new HudStyle.TextFx() : look1.tx;
            if (look.textRgb == -1) {
                look.textRgb = 16777215;
            }

            if (look.mutedRgb == -1) {
                look.mutedRgb = 10132132;
            }
        }

        if (!bl) {
            String string4 = string;
            look.scale = num(string4, "Element Scale", 1.0F, 0.1F, 5.0F);
            look.alpha = num(string4, "Element Opacity", 1.0F, 0.02F, 1.0F);
            look.offX = num(string4, "Offset X", 0.0F, -2000.0F, 2000.0F);
            look.offY = num(string4, "Offset Y", 0.0F, -2000.0F, 2000.0F);
            look.rotation = num(string4, "Rotation", 0.0F, -180.0F, 180.0F);
            look.skewX = num(string4, "Skew X", 0.0F, -60.0F, 60.0F);
            look.skewY = num(string4, "Skew Y", 0.0F, -60.0F, 60.0F);
            look.flip = str(string4, "Flip", "None");
            look.origin = str(string4, "Transform Origin", "Center");
            look.motion = str(string4, "Idle Motion", "None");
            look.motionAmt = num(string4, "Motion Amount", 1.0F, 0.0F, 5.0F);
            look.motionSpeed = num(string4, "Motion Speed", 1.0F, 0.05F, 10.0F);
            look.motionPhase = num(string4, "Motion Offset", 0.0F, 0.0F, 1.0F);
            look.hideChat = bool(string4, "Hide In Chat", false);
            look.hideMenus = bool(string4, "Hide In Menus", false);
            look.hideThird = bool(string4, "Hide In Third Person", false);
            look.hideSneak = bool(string4, "Hide While Sneaking", false);
            look.hideSprint = bool(string4, "Hide While Sprinting", false);
            look.fadeSpeed = num(string4, "Fade Speed", 8.0F, 0.0F, 40.0F);
        }

        return look;
    }

    private static HudStyle.TextFx copy(HudStyle.TextFx textFx) {
        HudStyle.TextFx textFx1 = new HudStyle.TextFx();
        textFx1.shadow = textFx.shadow;
        textFx1.shadowOpacity = textFx.shadowOpacity;
        textFx1.shadowDist = textFx.shadowDist;
        textFx1.shadowBlur = textFx.shadowBlur;
        textFx1.shadowRgb = textFx.shadowRgb;
        textFx1.textCase = textFx.textCase;
        textFx1.weight = textFx.weight;
        textFx1.spacing = textFx.spacing;
        textFx1.outline = textFx.outline;
        textFx1.outlineRgb = textFx.outlineRgb;
        textFx1.outlineWidth = textFx.outlineWidth;
        textFx1.glow = textFx.glow;
        textFx1.glowRgb = textFx.glowRgb;
        textFx1.glowSize = textFx.glowSize;
        textFx1.glowOpacity = textFx.glowOpacity;
        textFx1.fill = textFx.fill;
        textFx1.fillTarget = textFx.fillTarget;
        textFx1.fillStrength = textFx.fillStrength;
        textFx1.fillSpeed = textFx.fillSpeed;
        textFx1.fillSpread = textFx.fillSpread;
        return textFx1;
    }

    private static boolean hiddenNow(HudStyle.Look look) {
        if (!look.hideChat
                && !look.hideMenus
                && !look.hideThird
                && !look.hideSneak
                && !look.hideSprint) {
            return false;
        }

        if (HudLayout.isEditing()) {
            return false;
        }

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                return false;
            }

            Screen screen = minecraft.gui.screen();
            if (screen != null) {
                boolean bl = screen instanceof ChatScreen;
                if (bl && look.hideChat) {
                    return true;
                }

                if (!bl && look.hideMenus) {
                    return true;
                }
            }

            if (look.hideThird
                    && minecraft.options != null
                    && !minecraft.options.getCameraType().isFirstPerson()) {
                return true;
            }

            if (minecraft.player != null) {
                if (look.hideSneak && minecraft.player.isCrouching()) {
                    return true;
                }

                if (look.hideSprint && minecraft.player.isSprinting()) {
                    return true;
                }
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    private static float visibility(HudStyle.Look look) {
        boolean bl = hiddenNow(look);
        double[] d = (double[]) VIS.get(look.module);
        long l = System.nanoTime();
        if (d == null) {
            d = new double[] {bl ? 0.0 : 1.0, l};
            VIS.put(look.module, d);
            return (float) d[0];
        }

        double e = bl ? 0.0 : 1.0;
        double f = Math.min(0.1, (l - d[1]) / 1.0E9);
        d[1] = l;
        if (look.fadeSpeed <= 0.01F) {
            d[0] = e;
        } else {
            double g = f * look.fadeSpeed;
            d[0] = d[0] < e ? Math.min(e, d[0] + g) : Math.max(e, d[0] - g);
        }

        if (d[0] > 0.001 && d[0] < 0.999) {
            animNow = true;
        }

        return (float) d[0];
    }

    public static int stateSignature() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                return 0;
            }

            int i = 7;
            Screen screen = minecraft.gui.screen();
            i = i * 31 + (screen == null ? 0 : screen.getClass().getName().hashCode());
            if (minecraft.options != null) {
                i = i * 31 + (minecraft.options.getCameraType().isFirstPerson() ? 1 : 2);
            }

            if (minecraft.player != null) {
                i =
                        i * 31
                                + (minecraft.player.isCrouching() ? 4 : 8)
                                + (minecraft.player.isSprinting() ? 16 : 32);
            }

            return i;
        } catch (Throwable throwable) {
            return 0;
        }
    }

    public static void begin(long l, String string) {
        begin(l, string, 1.0F);
    }

    private static void begin(long l, String string, float f) {
        HudStyle.Look look = look(string);
        if (depth >= STACK.length) {
            depth = STACK.length - 1;
        }

        STACK[depth] = look;
        PIVOT[depth][0] = 0.0F;
        PIVOT[depth][1] = 0.0F;
        PIVOT[depth][2] = 1.0F;
        depth++;
        NanoVG.nvgSave(l);
        float g = look.alpha * f;
        if (g < 0.999F) {
            NanoVG.nvgGlobalAlpha(l, g);
        }

        if (!"None".equals(look.colorAnim)) {
            animNow = true;
        }

        transform(l, look);
    }

    private static void transform(long l, HudStyle.Look look) {
        float f = look.offX;
        float g = look.offY;
        float h = look.rotation;
        float i = look.skewX;
        float j = look.skewY;
        float k = 1.0F;
        String string = look.origin;
        if (!"None".equals(look.motion) && look.motionAmt > 0.001F) {
            animNow = true;
            double d = now() * look.motionSpeed + look.motionPhase * 10.0;
            float m = look.motionAmt;
            switch (look.motion) {
                case "Bob":
                    g += (float) Math.sin(d * Math.PI) * 3.0F * m;
                    break;
                case "Float":
                    g += (float) Math.sin(d * 1.3) * 5.0F * m;
                    f += (float) Math.cos(d * 0.8) * 2.5F * m;
                    h += (float) Math.sin(d * 0.9) * 1.2F * m;
                    break;
                case "Sway":
                    h += (float) Math.sin(d * 2.0) * 3.0F * m;
                    break;
                case "Swing":
                    h += (float) Math.sin(d * 2.4) * 7.0F * m;
                    string = "Top Center";
                    break;
                case "Breathe":
                    k = 1.0F + (float) Math.sin(d * 2.2) * 0.035F * m;
                    break;
                case "Wobble":
                    i += (float) Math.sin(d * 3.1) * 4.0F * m;
                    k = 1.0F + (float) Math.sin(d * 6.2) * 0.012F * m;
                    break;
                case "Jelly":
                    i += (float) Math.sin(d * 4.0) * 3.0F * m;
                    j += (float) Math.cos(d * 3.3) * 2.0F * m;
                    break;
                case "Shake":
                    f += (float) (Math.sin(d * 37.0) + Math.sin(d * 53.0)) * 0.9F * m;
                    g += (float) (Math.cos(d * 41.0) + Math.sin(d * 29.0)) * 0.9F * m;
                    break;
                case "Spin":
                    h += (float) (d * 45.0 * m % 360.0);
                    break;
                case "Pendulum":
                    h += (float) Math.sin(d * 1.6) * 12.0F * m;
                    string = "Top Center";
                    break;
                case "Glitch":
                    double r = d * 1.4;
                    double t = r - Math.floor(r);
                    if (t < 0.08) {
                        double o = Math.floor(d * 30.0);
                        f += (float) (hash(o) * 2.0 - 1.0) * 6.0F * m;
                        g += (float) (hash(o + 17.0) * 2.0 - 1.0) * 2.0F * m;
                        i += (float) (hash(o + 31.0) * 2.0 - 1.0) * 8.0F * m;
                    }
                    break;
                case "Heartbeat":
                    double e = d * 1.2 % 1.0;
                    float n =
                            (float)
                                    (Math.exp(-e * 18.0)
                                            + 0.6 * Math.exp(-Math.abs(e - 0.22) * 22.0));
                    k = 1.0F + n * 0.05F * m;

                default:
                    break;
            }
        }

        if (Math.abs(f) > 1.0E-4F || Math.abs(g) > 1.0E-4F) {
            NanoVG.nvgTranslate(l, f, g);
        }

        boolean bl1 = "Horizontal".equals(look.flip) || "Both".equals(look.flip);
        boolean bl = "Vertical".equals(look.flip) || "Both".equals(look.flip);
        boolean bl2 =
                Math.abs(h) > 0.01F
                        || Math.abs(i) > 0.01F
                        || Math.abs(j) > 0.01F
                        || bl1
                        || bl
                        || Math.abs(k - 1.0F) > 1.0E-4F;
        if (bl2) {
            float[] p = (float[]) LAST_BOX.get(look.module);
            if (p != null) {
                float q = p[0] + p[2] * 0.5F;
                float s = p[1] + p[3] * 0.5F;
                switch (string) {
                    case "Top Left":
                        q = p[0];
                        s = p[1];
                        break;
                    case "Top Right":
                        q = p[0] + p[2];
                        s = p[1];
                        break;
                    case "Bottom Left":
                        q = p[0];
                        s = p[1] + p[3];
                        break;
                    case "Bottom Right":
                        q = p[0] + p[2];
                        s = p[1] + p[3];
                        break;
                    case "Top Center":
                        s = p[1];
                        break;
                    case "Bottom Center":
                        s = p[1] + p[3];

                    default:
                        break;
                }

                NanoVG.nvgTranslate(l, q, s);
                if (Math.abs(h) > 0.01F) {
                    NanoVG.nvgRotate(l, (float) Math.toRadians(h));
                }

                if (Math.abs(i) > 0.01F) {
                    NanoVG.nvgSkewX(l, (float) Math.toRadians(i));
                }

                if (Math.abs(j) > 0.01F) {
                    NanoVG.nvgSkewY(l, (float) Math.toRadians(j));
                }

                if (bl1 || bl || Math.abs(k - 1.0F) > 1.0E-4F) {
                    NanoVG.nvgScale(l, bl1 ? -k : k, bl ? -k : k);
                }

                NanoVG.nvgTranslate(l, -q, -s);
            }
        }
    }

    private static double hash(double d) {
        double e = Math.sin(d * 12.9898) * 43758.5453;
        return e - Math.floor(e);
    }

    public static void end(long l) {
        if (depth > 0) {
            depth--;
            HudStyle.Look look = STACK[depth];
            STACK[depth] = null;
            if (look != null) {
                float[] f = (float[]) FRAME_BOX.remove(look.module);
                if (f != null) {
                    LAST_BOX.put(look.module, f);
                }
            }

            NanoVG.nvgRestore(l);
        }
    }

    public static Object of(String string, Supplier supplier) {
        if (depth >= STACK.length) {
            return supplier.get();
        }

        STACK[depth] = look(string);
        PIVOT[depth][0] = 0.0F;
        PIVOT[depth][1] = 0.0F;
        PIVOT[depth][2] = 1.0F;
        int i = ++depth;

        try {
            return supplier.get();
        } finally {
            if (depth == i) {
                depth--;
                STACK[depth] = null;
            }
        }
    }

    public static float effectStrength() {
        return cur().p.effectStrength;
    }

    public static void styled(long l, String string, Runnable runnable) {
        float f = visibility(look(string));
        if (!(f <= 0.001F)) {
            begin(l, string, f);
            int i = depth;

            try {
                runnable.run();
            } finally {
                while (depth >= i) {
                    end(l);
                }
            }
        }
    }

    public static float elementScale() {
        return depth > 0 ? STACK[depth - 1].scale : 1.0F;
    }

    public static void pivot(long l, float f, float g) {
        if (depth > 0) {
            pivot(l, f, g, STACK[depth - 1].scale);
        }
    }

    public static void pivot(long l, float f, float g, float h) {
        if (depth > 0) {
            PIVOT[depth - 1][0] = f;
            PIVOT[depth - 1][1] = g;
            PIVOT[depth - 1][2] = h;
            if (!(Math.abs(h - 1.0F) < 1.0E-4F)) {
                NanoVG.nvgTranslate(l, f, g);
                NanoVG.nvgScale(l, h, h);
                NanoVG.nvgTranslate(l, -f, -g);
            }
        }
    }

    public static float[] anchorPoint(String string, float f, float g, float h, float i) {
        String string1 = string == null ? "Top Left" : string;
        float j = string1.endsWith("Center") ? h * 0.5F : (string1.endsWith("Right") ? h - f : f);
        float k = string1.startsWith("Bottom") ? i - g : g;
        return new float[] {j, k};
    }

    public static void pivotAnchor(long l, String string, float f, float g, float h, float i) {
        float[] j = anchorPoint(string, f, g, h, i);
        pivot(l, j[0], j[1]);
    }

    public static void report(String string, float f, float g, float h, float i) {
        float j = f;
        float k = g;
        float l = h;
        float m = i;
        float n = 0.0F;
        float o = 0.0F;
        if (depth > 0) {
            float[] p = PIVOT[depth - 1];
            float q = p[2];
            j = p[0] + (f - p[0]) * q;
            k = p[1] + (g - p[1]) * q;
            l = h * q;
            m = i * q;
            HudStyle.Look look = STACK[depth - 1];
            if (look != null) {
                float[] r = (float[]) FRAME_BOX.get(look.module);
                if (r == null) {
                    FRAME_BOX.put(look.module, new float[] {j, k, l, m});
                } else {
                    float s = Math.min(r[0], j);
                    float t = Math.min(r[1], k);
                    float u = Math.max(r[0] + r[2], j + l);
                    float v = Math.max(r[1] + r[3], k + m);
                    r[0] = s;
                    r[1] = t;
                    r[2] = u - s;
                    r[3] = v - t;
                }

                n = look.offX;
                o = look.offY;
            }
        }

        if (HudLayout.isEditing()) {
            HudLayout.report(string, j + n, k + o, l, m);
        }
    }

    public static float[] offsetOf(String string) {
        HudStyle.Look look = look(string);
        return new float[] {look.offX, look.offY};
    }

    public static float shown(float f) {
        return f * elementScale();
    }

    public static HudStyle.Bg background() {
        return cur().p.bg;
    }

    public static float opacity() {
        return cur().p.opacity;
    }

    public static float radius() {
        return cur().p.shape == 4 ? 0.0F : cur().p.radius;
    }

    public static boolean border() {
        return cur().p.border;
    }

    public static float scale() {
        return num("HUD", "Scale", 1.0F, 0.25F, 4.0F);
    }

    public static int effect() {
        return cur().p.effect;
    }

    public static boolean animating() {
        return animLast || animNow;
    }

    public static void migrateLegacy() {
        try {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            Object object = raw("HUD", "Background");
            boolean bl = false;
            if (object != null) {
                for (String string : BACKGROUNDS) {
                    if (string.equals(String.valueOf(object))) {
                        bl = true;
                    }
                }
            }

            if (object != null && !bl) {
                linkedHashMap.put("Background", BACKGROUNDS[global().p.bg.ordinal()]);
            }

            Object object4 = raw("HUD", "Shader");
            if (raw("HUD", "Effect") == null && object4 != null) {
                linkedHashMap.put("Effect", String.valueOf(object4));
            }

            if (!linkedHashMap.isEmpty()) {
                ClarityConfig.putSettings("HUD", linkedHashMap, false);
            }
        } catch (Throwable throwable4) {
        }

        try {
            Object object1 = raw("Clarity Icon", "Background");
            if (object1 != null && raw("Clarity Icon", "Show Background") == null) {
                LinkedHashMap<String, Object> linkedHashMap1 = new LinkedHashMap<>();
                linkedHashMap1.put("Show Background", truthy(object1));
                ClarityConfig.putSettings("Clarity Icon", linkedHashMap1, false);
            }
        } catch (Throwable throwable1) {
        }

        try {
            Object object2 = raw("Custom Crosshair", "Hit Effects");
            if (object2 != null && !truthy(object2) && raw("Custom Crosshair", "Hitmarker") == null) {
                LinkedHashMap<String, Object> linkedHashMap2 = new LinkedHashMap<>();
                linkedHashMap2.put("Hitmarker", false);
                linkedHashMap2.put("Hit Expand", false);
                linkedHashMap2.put("Hit Flash", false);
                ClarityConfig.putSettings("Custom Crosshair", linkedHashMap2, false);
            }
        } catch (Throwable throwable) {
        }

        try {
            Object object3 = raw("ArrayList", "Text Color");
            String string1 = object3 == null ? null : String.valueOf(object3);
            if ("Default".equals(string1)
                    || "Accent".equals(string1)
                    || "Rainbow".equals(string1)) {
                LinkedHashMap<String, Object> linkedHashMap3 = new LinkedHashMap<>();
                if (raw("ArrayList", "Color Mode") == null) {
                    linkedHashMap3.put("Color Mode", "Default".equals(string1) ? "Text" : string1);
                }

                linkedHashMap3.put("Text Color", "auto");
                ClarityConfig.putSettings("ArrayList", linkedHashMap3, false);
            }
        } catch (Throwable throwable3) {
        }

        try {
            GuiData guiData = GuiData.get();

            for (GuiData.Module module : guiData.categories.getOrDefault("HUD", List.of())) {
                LinkedHashMap<String, Object> linkedHashMap4 = new LinkedHashMap<>();

                for (GuiData.Setting setting : module.settings) {
                    if ("select".equals(setting.type)) {
                        Object object5 = ClarityConfig.getSetting(module.name, setting.name);
                        if (object5 != null
                                && !setting.options().contains(String.valueOf(object5))) {
                            boolean bl1 =
                                    "Notifications".equals(module.name)
                                            && "Style".equals(setting.name)
                                            && "Minimal".equals(String.valueOf(object5));
                            linkedHashMap4.put(
                                    setting.name, bl1 ? "Pill" : setting.defaultValue());
                        }
                    }
                }

                if (!linkedHashMap4.isEmpty()) {
                    ClarityConfig.putSettings(module.name, linkedHashMap4, false);
                }
            }
        } catch (Throwable throwable2) {
        }
    }

    private static int baseAccent(HudStyle.Look look) {
        return look.accentRgb == -1 ? ThemeColors.getAccentRgb() : themed(look.accentRgb);
    }

    private static int baseAccent2(HudStyle.Look look) {
        return look.accent2Rgb == -1 ? ThemeColors.getAccent2Rgb() : themed(look.accent2Rgb);
    }

    private static double now() {
        return System.nanoTime() / 1.0E9;
    }

    private static int F(int i) {
        return cur().filter.apply(i);
    }

    public static int filter(int i) {
        return F(i);
    }

    private static int rawAccentAt(float f) {
        HudStyle.Look look = cur();
        int i = baseAccent(look);
        int j = baseAccent2(look);
        double d = now() * look.colorSpeed;
        switch (look.colorAnim) {
            case "Rainbow":
                animNow = true;
                return Chroma.hsv(
                        (float) ((d * 0.12 + f) % 1.0), look.rainbowSat, look.rainbowBright);
            case "Pulse":
                animNow = true;
                float n = 0.5F + 0.5F * (float) Math.sin(d * 2.4);
                return mix(i, j, n);
            case "Wave":
                animNow = true;
                float m = 0.5F + 0.5F * (float) Math.sin(d * 2.4 - f * Math.PI * 4.0);
                return mix(i, j, m);
            case "Breathe":
                animNow = true;
                float l =
                        0.55F
                                + 0.45F
                                        * (0.5F
                                                + 0.5F
                                                        * (float)
                                                                Math.sin(
                                                                        d * 2.0
                                                                                - f * Math.PI
                                                                                        * 2.0));
                return scaleRgb(f == 0.0F ? i : mix(i, j, clamp01(f)), l);
            case "Strobe":
                animNow = true;
                return ((long) Math.floor(d * 3.0 + f * 4.0) & 1L) == 0L ? i : j;
            case "Hue Cycle":
                animNow = true;
                float[] k = toHsv(f == 0.0F ? i : mix(i, j, clamp01(f)));
                return Chroma.hsv(k[0] + (float) (d * 0.08), k[1], k[2]);
            case "Fire":
                animNow = true;
                double e = Math.sin(d * 5.0 + f * 9.0) * 0.5 + Math.sin(d * 8.3 + f * 4.0) * 0.5;
                float h = (float) (0.5 + 0.5 * e);
                return mix(16726815, 16763196, h);
            case "Ocean":
                animNow = true;
                float g = 0.5F + 0.5F * (float) Math.sin(d * 1.4 - f * Math.PI * 3.0);
                return mix(2073343, 1235139, g);
            default:
                return f == 0.0F ? i : mix(i, j, clamp01(f));
        }
    }

    public static int accentAt(float f) {
        return F(rawAccentAt(f));
    }

    public static int accent() {
        return accentAt(0.0F);
    }

    public static int accent2() {
        HudStyle.Look look = cur();
        if ("Rainbow".equals(look.colorAnim)) {
            animNow = true;
            return F(
                    Chroma.hsv(
                            (float) ((now() * look.colorSpeed * 0.12 + 0.12) % 1.0),
                            Math.min(1.0F, look.rainbowSat + 0.15F),
                            look.rainbowBright * 0.85F));
        } else {
            return !"Hue Cycle".equals(look.colorAnim)
                            && !"Fire".equals(look.colorAnim)
                            && !"Ocean".equals(look.colorAnim)
                    ? F(baseAccent2(look))
                    : F(rawAccentAt(0.5F));
        }
    }

    public static boolean accentAnimated() {
        return !"None".equals(cur().colorAnim);
    }

    public static int textOr(int i) {
        HudStyle.Look look = cur();
        return F(look.textRgb == -1 ? i : themed(look.textRgb));
    }

    public static int mutedOr(int i) {
        HudStyle.Look look = cur();
        return F(look.mutedRgb == -1 ? i : themed(look.mutedRgb));
    }

    private static int rawText() {
        HudStyle.Look look = cur();
        return look.textRgb == -1 ? ThemeColors.getTextRgb() : themed(look.textRgb);
    }

    private static int rawMuted() {
        HudStyle.Look look = cur();
        return look.mutedRgb == -1 ? ThemeColors.getMutedRgb() : themed(look.mutedRgb);
    }

    public static int text() {
        return F(rawText());
    }

    public static int muted() {
        return F(rawMuted());
    }

    public static int surface() {
        HudStyle.Look look = cur();
        return F(
                look.p.panelRgb == -1
                        ? mix(ThemeColors.getSurfaceRgb(), ThemeColors.getAccentRgb(), 0.02F)
                        : themed(look.p.panelRgb));
    }

    public static int line() {
        HudStyle.Look look = cur();
        return look.islands
                ? F(2894897)
                : F(
                        look.p.borderRgb == -1
                                ? mix(ThemeColors.getBorderRgb(), rawAccentAt(0.0F), 0.1F)
                                : themed(look.p.borderRgb));
    }

    public static int track() {
        return cur().islands ? F(2894897) : F(mix(ThemeColors.getBorderRgb(), rawText(), 0.12F));
    }

    public static int good() {
        HudStyle.Look look = cur();
        return F(look.goodRgb == -1 ? 3921530 : themed(look.goodRgb));
    }

    public static int warn() {
        HudStyle.Look look = cur();
        return F(look.warnRgb == -1 ? 16763210 : themed(look.warnRgb));
    }

    public static int bad() {
        HudStyle.Look look = cur();
        return F(look.badRgb == -1 ? 16733296 : themed(look.badRgb));
    }

    public static int resolve(Object object, int i) {
        if (object == null) {
            return i;
        } else {
            String string = String.valueOf(object).trim();
            if (string.isEmpty()
                    || string.equalsIgnoreCase("auto")
                    || string.equalsIgnoreCase("default")) {
                return i;
            } else if (string.equalsIgnoreCase("theme")) {
                return accent();
            } else {
                return string.equalsIgnoreCase("theme2")
                        ? accent2()
                        : F(ThemeColors.parseHexRgb(string, i));
            }
        }
    }

    private static String face(String string) {
        String string1 = cur().fontFamily;
        if ("Inter".equals(string1)) {
            return switch (string) {
                case "-sb" ->
                        "inter-sb";
                case "-med" ->
                        "inter-med";
                default -> "inter";
            };
        } else {
            String string4 = ClarityFonts.key(string1);
            String string3 = String.valueOf(string);
            String string2 = String.valueOf(string4);
            return string2 + string3;
        }
    }

    public static String fontFamily() {
        return cur().fontFamily;
    }

    public static String fontRegular() {
        return face("");
    }

    public static String fontMedium() {
        return face("-med");
    }

    public static String fontBold() {
        return face("-sb");
    }

    public static String font(String string) {
        return "Bold".equals(string)
                ? fontBold()
                : ("Regular".equals(string) ? fontRegular() : fontMedium());
    }

    private static String weighted(String string, HudStyle.TextFx textFx) {
        if ("Default".equals(textFx.weight) || string == null) {
            return string;
        }

        if (!string.equals(fontRegular())
                && !string.equals(fontMedium())
                && !string.equals(fontBold())) {
            return string;
        }

        return switch (textFx.weight) {
            case "Regular" ->
                    fontRegular();
            case "Medium" ->
                    fontMedium();
            case "Bold" ->
                    fontBold();
            case "Lighter" ->
                    string.equals(fontBold()) ? fontMedium() : fontRegular();
            case "Heavier" ->
                    string.equals(fontRegular()) ? fontMedium() : fontBold();
            default -> string;
        };
    }

    private static String cased(String string, HudStyle.TextFx textFx) {
        if (string != null && !string.isEmpty()) {
            switch (textFx.textCase) {
                case "UPPER":
                    return string.toUpperCase(Locale.ROOT);
                case "lower":
                    return string.toLowerCase(Locale.ROOT);
                case "Title":
                    StringBuilder stringBuilder2 = new StringBuilder(string.length());
                    boolean bl = true;

                    for (int l = 0; l < string.length(); l++) {
                        char d = string.charAt(l);
                        stringBuilder2.append(
                                bl ? Character.toUpperCase(d) : Character.toLowerCase(d));
                        bl = Character.isWhitespace(d) || d == '-' || d == '_' || d == '/';
                    }

                    return stringBuilder2.toString();
                case "sPoNgE":
                    StringBuilder stringBuilder1 = new StringBuilder(string.length());
                    int k = 0;

                    for (int j = 0; j < string.length(); j++) {
                        char c = string.charAt(j);
                        if (Character.isLetter(c)) {
                            stringBuilder1.append(
                                    (k++ & 1) == 0
                                            ? Character.toLowerCase(c)
                                            : Character.toUpperCase(c));
                        } else {
                            stringBuilder1.append(c);
                        }
                    }

                    return stringBuilder1.toString();
                case "S P A C E D":
                    StringBuilder stringBuilder = new StringBuilder(string.length() * 2);

                    for (int i = 0; i < string.length(); i++) {
                        if (i > 0) {
                            stringBuilder.append(' ');
                        }

                        stringBuilder.append(Character.toUpperCase(string.charAt(i)));
                    }

                    return stringBuilder.toString();
                default:
                    return string;
            }
        } else {
            return string;
        }
    }

    public static float drawText(
            long l,
            String string,
            float f,
            float g,
            int i,
            int j,
            float h,
            float k,
            String string1) {
        if (string1 != null && !string1.isEmpty()) {
            HudStyle.Look look = cur();
            HudStyle.TextFx textFx = look.tx;
            string1 = cased(string1, textFx);
            string = weighted(string, textFx);
            g += textFx.spacing;
            int m = i >>> 24 & 0xFF;
            float n = m / 255.0F;
            int o = i & 16777215;
            if (textFx.glow && textFx.glowOpacity > 0.01F && n > 0.01F) {
                int p = textFx.glowRgb == -1 ? o : F(themed(textFx.glowRgb));
                NanoVG.nvgFontBlur(l, textFx.glowSize);
                float q = n * textFx.glowOpacity;
                ClarityDraw.text(l, string, f, g, argb(p, q), j, h, k, string1, 0.0F);
                if (textFx.glowOpacity > 0.5F) {
                    ClarityDraw.text(l, string, f, g, argb(p, q * 0.6F), j, h, k, string1, 0.0F);
                }

                NanoVG.nvgFontBlur(l, 0.0F);
            }

            if (textFx.shadow) {
                float t = n * textFx.shadowOpacity;
                float v = Math.max(0.6F, f * 0.07F) * textFx.shadowDist;
                int r = textFx.shadowRgb == -1 ? 0 : F(themed(textFx.shadowRgb));
                if (t > 0.01F) {
                    if (textFx.shadowBlur > 0.01F) {
                        NanoVG.nvgFontBlur(l, textFx.shadowBlur);
                    }

                    ClarityDraw.text(l, string, f, g, argb(r, t), j, h + v, k + v, string1, 0.0F);
                    if (textFx.shadowBlur > 0.01F) {
                        NanoVG.nvgFontBlur(l, 0.0F);
                    }
                }
            }

            if (textFx.outline && n > 0.01F) {
                int u = textFx.outlineRgb == -1 ? 0 : F(themed(textFx.outlineRgb));
                float w = textFx.outlineWidth;
                int x = argb(u, n);

                for (int s = 0; s < 8; s++) {
                    double d = s * Math.PI / 4.0;
                    ClarityDraw.text(
                            l,
                            string,
                            f,
                            g,
                            x,
                            j,
                            h + (float) Math.cos(d) * w,
                            k + (float) Math.sin(d) * w,
                            string1,
                            0.0F);
                }
            }

            return !"Solid".equals(textFx.fill)
                            && textFx.fillStrength > 0.001F
                            && fillTargets(textFx, o)
                            && RichText.prepare(string1) instanceof String string2
                    ? fillText(l, string, f, g, i, j, h, k, string2, textFx, look)
                    : ClarityDraw.text(l, string, f, g, i, j, h, k, string1);
        } else {
            return 0.0F;
        }
    }

    private static boolean fillTargets(HudStyle.TextFx textFx, int i) {
        String string = textFx.fillTarget;
        if ("All Text".equals(string)) {
            return true;
        }

        int j = dist(i, text());
        int k = dist(i, muted());
        int l = dist(i, accent());

        return switch (string) {
            case "Main Text" ->
                    j <= k && j <= l;
            case "Secondary Text" ->
                    k < j && k <= l;
            case "Accent Text" ->
                    l < j && l < k;
            default -> true;
        };
    }

    private static int dist(int i, int j) {
        int k = (i >> 16 & 0xFF) - (j >> 16 & 0xFF);
        int l = (i >> 8 & 0xFF) - (j >> 8 & 0xFF);
        int m = (i & 0xFF) - (j & 0xFF);
        return k * k + l * l + m * m;
    }

    private static float fillText(
            long l,
            String string,
            float f,
            float g,
            int i,
            int j,
            float h,
            float k,
            String string1,
            HudStyle.TextFx textFx,
            HudStyle.Look look) {
        float m = ClarityDraw.textWidth(l, string, f, g, string1);
        float n = h;
        if ((j & 2) != 0) {
            n = h - m * 0.5F;
        } else if ((j & 4) != 0) {
            n = h - m;
        }

        int o = j & 120;
        int p = 1 | (o == 0 ? 64 : o);
        int q = i & 16777215;
        float r = (i >>> 24 & 0xFF) / 255.0F;
        double d = now() * textFx.fillSpeed;
        boolean bl = !"Gradient".equals(textFx.fill);
        if (bl) {
            animNow = true;
        }

        int s = accent();
        int t = accent2();
        int u = string1.length();
        float v = n;
        int w = 0;

        while (w < u) {
            int x = string1.codePointAt(w);
            int y = w + Character.charCount(x);
            String string2 = string1.substring(w, y);
            int z = fillRgb(textFx, look, w, u, q, d, s, t);
            ClarityDraw.text(l, string, f, g, argb(z, r), p, v, k, string2);
            v += ClarityDraw.textWidth(l, string, f, g, string2);
            w = y;
        }

        return n + m;
    }

    private static int fillRgb(
            HudStyle.TextFx textFx,
            HudStyle.Look look,
            int i,
            int j,
            int k,
            double d,
            int l,
            int m) {
        float f = j <= 1 ? 0.0F : (float) i / (j - 1);
        float g = i * textFx.fillSpread;

        return mix(
                k,
                switch (textFx.fill) {
                    case "Gradient" ->
                            mix(l, m, f);
                    case "Rainbow" ->
                            F(
                                    Chroma.hsv(
                                            (float) ((d * 0.15 + g) % 1.0),
                                            look.rainbowSat,
                                            look.rainbowBright));
                    case "Wave" ->
                            mix(l, m, 0.5F + 0.5F * (float) Math.sin(d * 3.0 - g * Math.PI * 4.0));
                    case "Shimmer" -> {
                        double p = d * 0.6 % 1.6 - 0.3;
                        float h = (float) Math.abs(f - p);
                        float n = Math.max(0.0F, 1.0F - h / 0.18F);
                        yield mix(k, 16777215, n * 0.85F);
                    }
                    case "Fire" -> {
                        double o =
                                Math.sin(d * 6.0 + g * 13.0) * 0.5
                                        + Math.sin(d * 9.7 + g * 7.0) * 0.5;
                        yield F(mix(16726815, 16765500, (float) (0.5 + 0.5 * o)));
                    }
                    case "Flicker" -> {
                        double e = hash(Math.floor(d * 12.0) + i * 7.0);
                        yield mix(k, l, e > 0.7 ? 1.0F : 0.0F);
                    }
                    case "Accent" ->
                            l;
                    default -> k;
                },
                textFx.fillStrength);
    }

    public static float drawNumber(
            long l,
            String string,
            float f,
            float g,
            int i,
            int j,
            float h,
            float k,
            String string1,
            boolean bl,
            String string2) {
        if (string2 != null && !string2.isEmpty()) {
            HudStyle.Look look = cur();
            HudStyle.TextFx textFx = look.tx;
            string2 = cased(string2, textFx);
            string = weighted(string, textFx);
            g += textFx.spacing;
            int m = j & 120;
            if (m == 0) {
                m = 64;
            }

            Reel reel = Reel.of(string1);
            reel.sync(string2, bl && look.roll);
            Reel.Metrics metrics = Reel.metrics(l, string, f, g, m);
            float n = reel.width(metrics);
            float o = (j & 2) != 0 ? 0.5F : ((j & 4) != 0 ? 1.0F : 0.0F);
            float p = h - n * o;
            float q = (i >>> 24 & 0xFF) / 255.0F;
            int r = i & 16777215;
            boolean bl1 = reel.moving();
            float s = 0.0F;
            if (bl1) {
                animNow = true;
                if (textFx.shadow) {
                    s = Math.max(0.6F, f * 0.07F) * textFx.shadowDist + textFx.shadowBlur;
                }

                if (textFx.outline) {
                    s = Math.max(s, textFx.outlineWidth);
                }
            }

            float t = f * 0.22F;
            float u = f * 0.72F;
            float v = u + t * 2.0F + s;
            metrics.bind(l);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                if (textFx.glow && textFx.glowOpacity > 0.01F && q > 0.01F) {
                    int w = textFx.glowRgb == -1 ? r : F(themed(textFx.glowRgb));
                    float x = q * textFx.glowOpacity;
                    NanoVG.nvgFontBlur(l, textFx.glowSize);
                    reel.paint(l, metrics, p, k, v, o, argb(w, x), null, nVGColor);
                    if (textFx.glowOpacity > 0.5F) {
                        reel.paint(l, metrics, p, k, v, o, argb(w, x * 0.6F), null, nVGColor);
                    }

                    NanoVG.nvgFontBlur(l, 0.0F);
                }

                if (bl1) {
                    float ba = metrics.baseline(m, k);
                    NanoVG.nvgSave(l);
                    NanoVG.nvgIntersectScissor(
                            l, p - f - s, ba - u - t - s, n + (f + s) * 2.0F, u + (t + s) * 2.0F);
                }

                if (textFx.shadow) {
                    float bb = q * textFx.shadowOpacity;
                    float bd = Math.max(0.6F, f * 0.07F) * textFx.shadowDist;
                    int y = textFx.shadowRgb == -1 ? 0 : F(themed(textFx.shadowRgb));
                    if (bb > 0.01F) {
                        if (textFx.shadowBlur > 0.01F) {
                            NanoVG.nvgFontBlur(l, textFx.shadowBlur);
                        }

                        reel.paint(l, metrics, p + bd, k + bd, v, o, argb(y, bb), null, nVGColor);
                        if (textFx.shadowBlur > 0.01F) {
                            NanoVG.nvgFontBlur(l, 0.0F);
                        }
                    }
                }

                if (textFx.outline && q > 0.01F) {
                    int bc = textFx.outlineRgb == -1 ? 0 : F(themed(textFx.outlineRgb));
                    float be = textFx.outlineWidth;
                    int bf = argb(bc, q);

                    for (int z = 0; z < 8; z++) {
                        double d = z * Math.PI / 4.0;
                        reel.paint(
                                l,
                                metrics,
                                p + (float) Math.cos(d) * be,
                                k + (float) Math.sin(d) * be,
                                v,
                                o,
                                bf,
                                null,
                                nVGColor);
                    }
                }

                HudStyle.NumberFill numberFill = null;
                if (!"Solid".equals(textFx.fill)
                        && textFx.fillStrength > 0.001F
                        && fillTargets(textFx, r)) {
                    HudStyle.NumberFill numberFill1 = NUMBER_FILL;
                    numberFill1.t = textFx;
                    numberFill1.l = look;
                    numberFill1.base = r;
                    numberFill1.alpha = q;
                    numberFill1.time = now() * textFx.fillSpeed;
                    numberFill1.a1 = accent();
                    numberFill1.a2 = accent2();
                    if (!"Gradient".equals(textFx.fill)) {
                        animNow = true;
                    }

                    numberFill = numberFill1;
                }

                reel.paint(l, metrics, p, k, v, o, i, numberFill, nVGColor);
            }

            if (bl1) {
                NanoVG.nvgRestore(l);
            }

            return p + n;
        } else {
            return h;
        }
    }

    public static float numberWidth(
            long l, String string, float f, float g, String string1, boolean bl, String string2) {
        if (string2 != null && !string2.isEmpty()) {
            HudStyle.Look look = cur();
            HudStyle.TextFx textFx = look.tx;
            string2 = cased(string2, textFx);
            Reel reel = Reel.of(string1);
            reel.sync(string2, bl && look.roll);
            return reel.width(Reel.metrics(l, weighted(string, textFx), f, g + textFx.spacing, 64));
        } else {
            return 0.0F;
        }
    }

    public static float textWidth(long l, String string, float f, float g, String string1) {
        if (string1 != null && !string1.isEmpty()) {
            HudStyle.TextFx textFx = cur().tx;
            return ClarityDraw.textWidth(
                    l, weighted(string, textFx), f, g + textFx.spacing, cased(string1, textFx));
        } else {
            return 0.0F;
        }
    }

    public static void beginFrame() {
        blurUsedLast = blurUsedNow;
        blurUsedNow = false;
        animLast = animNow;
        animNow = false;
        depth = 0;
        FRAME_BOX.clear();
    }

    public static int blurStrength() {
        return !blurUsedLast && !blurUsedNow ? 0 : 2;
    }

    public static void panel(long l, float f, float g, float h, float i, float j, float k) {
        panel(l, f, g, h, i, j, j, j, j, k);
    }

    public static void panel(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o) {
        panel(l, f, g, h, i, j, k, m, n, o, true);
    }

    public static void panel(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o,
            boolean bl) {
        if (!(o <= 0.003F) && !(h <= 0.5F) && !(i <= 0.5F)) {
            HudStyle.Look look = cur();
            HudStyle.Panel panel = look.p;
            HudStyle.Bg bg = panel.bg;
            if (bg != HudStyle.Bg.NONE) {
                if ((bg == HudStyle.Bg.GLASS || bg == HudStyle.Bg.LIQUID) && !bl) {
                    bg = HudStyle.Bg.BLUR;
                }

                if (Math.abs(panel.expand) > 0.01F) {
                    float p = panel.expand;
                    f -= p;
                    g -= p;
                    h += p * 2.0F;
                    i += p * 2.0F;
                    if (h <= 0.5F || i <= 0.5F) {
                        return;
                    }

                    j = Math.max(0.0F, j + p);
                    k = Math.max(0.0F, k + p);
                    m = Math.max(0.0F, m + p);
                    n = Math.max(0.0F, n + p);
                }

                int w = panel.shape;
                if (panel.customCorners) {
                    j = panel.rtl;
                    k = panel.rtr;
                    m = panel.rbr;
                    n = panel.rbl;
                }

                if (w == 4) {
                    n = 0.0F;
                    m = 0.0F;
                    k = 0.0F;
                    j = 0.0F;
                    w = 0;
                }

                float q = Math.min(h, i) * 0.5F;
                j = Math.min(j, q);
                k = Math.min(k, q);
                m = Math.min(m, q);
                n = Math.min(n, q);
                float r = Math.max(Math.max(j, k), Math.max(m, n));
                float s = panel.opacity;
                int t = surface();
                double d = now();
                if (panel.glow && panel.glowOpacity > 0.01F) {
                    float u = panel.glowOpacity * o;
                    if (panel.glowPulse) {
                        animNow = true;
                        u *=
                                0.55F
                                        + 0.45F
                                                * (0.5F
                                                        + 0.5F
                                                                * (float)
                                                                        Math.sin(
                                                                                d
                                                                                        * 2.6
                                                                                        * panel.borderSpeed));
                    }

                    int v = panel.glowRgb == -1 ? accent() : F(themed(panel.glowRgb));
                    halo(l, f, g, h, i, r, panel.glowSize, v, u, 0.0F, 0.0F);
                }

                if (panel.shadow && panel.shadowOpacity > 0.01F) {
                    int x = panel.shadowRgb == -1 ? 0 : F(themed(panel.shadowRgb));
                    halo(
                            l,
                            f,
                            g,
                            h,
                            i,
                            r,
                            panel.shadowSize,
                            x,
                            panel.shadowOpacity * o,
                            panel.shadowX,
                            panel.shadowY);
                }

                boolean bl1 = bg == HudStyle.Bg.OUTLINE;
                if (bg == HudStyle.Bg.GLASS && w == 0 && j == k && k == m && m == n) {
                    bl1 = LiquidGlass.panel(l, f, g, h, i, j, o, 1.0F, 1.5F, s * 0.6F);
                }

                if (bg == HudStyle.Bg.LIQUID) {
                    bl1 =
                            LiquidGlass.lens(
                                    l,
                                    f,
                                    g,
                                    h,
                                    i,
                                    w == 0 ? (j + k + m + n) * 0.25F : r,
                                    o,
                                    panel.lqRefraction,
                                    panel.lqDispersion,
                                    panel.lqLens,
                                    panel.lqFrost,
                                    panel.lqTint,
                                    panel.lqHighlight);
                }

                if (!bl1 && bg == HudStyle.Bg.LIQUID) {
                    bg = HudStyle.Bg.BLUR;
                }

                if (!bl1 && bg == HudStyle.Bg.BLUR) {
                    blurUsedNow = true;
                    if (fillBlur(l, f, g, h, i, j, k, m, n, w, o)) {
                        fillColor(l, f, g, h, i, j, k, m, n, w, argb(t, s * 0.75F * o));
                        bl1 = true;
                    }
                }

                if (!bl1 && bg == HudStyle.Bg.GRADIENT) {
                    int y =
                            panel.gradRgb == -1
                                    ? mix(t, accent(), 0.28F)
                                    : F(themed(panel.gradRgb));
                    fillGradient(
                            l, panel, f, g, h, i, j, k, m, n, w, argb(t, s * o), argb(y, s * o), d);
                    bl1 = true;
                }

                if (!bl1) {
                    fillColor(l, f, g, h, i, j, k, m, n, w, argb(t, s * o));
                }

                if (!"None".equals(panel.pattern) && panel.patternOpacity > 0.003F) {
                    pattern(l, panel, f, g, h, i, j, k, m, n, w, o, d);
                }

                if (panel.effect > 0) {
                    HudFx.panel(l, panel.effect, panel.effectStrength, f, g, h, i, j, k, m, n, o);
                }

                if (panel.inner && panel.innerOpacity > 0.01F) {
                    int z = panel.innerRgb == -1 ? 0 : F(themed(panel.innerRgb));
                    innerShadow(
                            l,
                            f,
                            g,
                            h,
                            i,
                            j,
                            k,
                            m,
                            n,
                            w,
                            r,
                            panel.innerSize,
                            z,
                            panel.innerOpacity * o);
                }

                if (!"None".equals(panel.stripe)) {
                    stripes(l, panel, f, g, h, i, r, o);
                }

                if ((panel.border || bg == HudStyle.Bg.OUTLINE) && panel.borderOpacity > 0.003F) {
                    float ba =
                            panel.borderRgb == -1
                                    ? o * (0.45F + 0.55F * (bg == HudStyle.Bg.OUTLINE ? 1.0F : s))
                                    : o;
                    border(l, panel, f, g, h, i, j, k, m, n, w, ba * panel.borderOpacity, d);
                }

                if (panel.shine
                        && bg != HudStyle.Bg.GLASS
                        && bg != HudStyle.Bg.LIQUID
                        && bg != HudStyle.Bg.OUTLINE
                        && panel.shineStrength > 0.01F) {
                    shine(l, panel, f, g, h, i, j, k, m, n, w, o, s, d);
                }
            }
        }
    }

    private static void pt(float f, float g) {
        if (ptN * 2 + 2 > PTS.length) {
            PTS = Arrays.copyOf(PTS, PTS.length * 2);
        }

        PTS[ptN * 2] = f;
        PTS[ptN * 2 + 1] = g;
        ptN++;
    }

    private static void outline(
            float f, float g, float h, float i, float j, float k, float l, float m, int n) {
        ptN = 0;
        cornerLim = Math.max(0.0F, Math.min(h, i) * 0.5F);
        corner(f, g, 0.0F, 1.0F, 1.0F, 0.0F, j, n);
        corner(f + h, g, -1.0F, 0.0F, 0.0F, 1.0F, k, n);
        corner(f + h, g + i, 0.0F, -1.0F, -1.0F, 0.0F, l, n);
        corner(f, g + i, 1.0F, 0.0F, 0.0F, -1.0F, m, n);
    }

    private static void corner(
            float f, float g, float h, float i, float j, float k, float l, int m) {
        if (!(l <= 0.05F) && m != 4) {
            float n = f + h * l;
            float o = g + i * l;
            float p = f + j * l;
            float q = g + k * l;
            switch (m) {
                case 1:
                    float bf = Math.min(l * 1.6F, cornerLim);
                    n = f + h * bf;
                    o = g + i * bf;
                    p = f + j * bf;
                    q = g + k * bf;
                    int bh = Math.max(4, Math.min(24, (int) Math.ceil(bf * 0.7F)));
                    float bi = 0.64F;
                    float bj = n + (f - n) * bi;
                    float bk = o + (g - o) * bi;
                    float v = p + (f - p) * bi;
                    float w = q + (g - q) * bi;

                    for (int x = 0; x <= bh; x++) {
                        float y = (float) x / bh;
                        float z = 1.0F - y;
                        float ba = z * z * z;
                        float bb = 3.0F * z * z * y;
                        float bc = 3.0F * z * y * y;
                        float bd = y * y * y;
                        pt(ba * n + bb * bj + bc * v + bd * p, ba * o + bb * bk + bc * w + bd * q);
                    }
                    break;
                case 2:
                    pt(n, o);
                    pt(p, q);
                    break;
                case 3:
                    int be = Math.max(3, Math.min(18, (int) Math.ceil(l * 0.6F)));

                    for (int bg = 0; bg <= be; bg++) {
                        double e = (Math.PI / 2) * bg / be;
                        pt(
                                f + (float) (h * l * Math.cos(e) + j * l * Math.sin(e)),
                                g + (float) (i * l * Math.cos(e) + k * l * Math.sin(e)));
                    }
                    break;
                default:
                    int r = Math.max(3, Math.min(18, (int) Math.ceil(l * 0.6F)));
                    float s = f + (h + j) * l;
                    float t = g + (i + k) * l;

                    for (int u = 0; u <= r; u++) {
                        double d = (Math.PI / 2) * u / r;
                        pt(
                                s - (float) (j * l * Math.cos(d) + h * l * Math.sin(d)),
                                t - (float) (k * l * Math.cos(d) + i * l * Math.sin(d)));
                    }
            }
        } else {
            pt(f, g);
        }
    }

    private static void path(
            long l, float f, float g, float h, float i, float j, float k, float m, float n, int o) {
        NanoVG.nvgBeginPath(l);
        if (o == 0) {
            NanoVG.nvgRoundedRectVarying(l, f, g, h, i, j, k, m, n);
        } else {
            outline(f, g, h, i, j, k, m, n, o);
            polyPath(l, true);
        }
    }

    private static void polyPath(long l, boolean bl) {
        if (ptN != 0) {
            NanoVG.nvgMoveTo(l, PTS[0], PTS[1]);

            for (int i = 1; i < ptN; i++) {
                NanoVG.nvgLineTo(l, PTS[i * 2], PTS[i * 2 + 1]);
            }

            if (bl) {
                NanoVG.nvgClosePath(l);
            }
        }
    }

    private static void fillColor(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            int p) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            path(l, f, g, h, i, j, k, m, n, o);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(p, nVGColor));
            NanoVG.nvgFill(l);
        }
    }

    private static void fillGradient(
            long l,
            HudStyle.Panel panel,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            int p,
            int q,
            double d) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            ClarityNvg.argb(p, nVGColor);
            ClarityNvg.argb(q, nVGColor1);
            String string = panel.gradDir;
            if (!"Radial".equals(string) && !"Radial Pulse".equals(string)) {
                float bc = f;
                float s = g;
                float t = f;
                float u = g + i;
                switch (string) {
                    case "Horizontal":
                        t = f + h;
                        u = g;
                        break;
                    case "Diagonal":
                        t = f + h;
                        u = g + i;
                        break;
                    case "Reverse":
                        s = g + i;
                        u = g;
                        break;
                    case "Angle", "Spin":
                        double e = Math.toRadians(panel.gradAngle);
                        if ("Spin".equals(string)) {
                            animNow = true;
                            e += d * panel.gradSpeed * 1.2;
                        }

                        float x = (float) Math.cos(e);
                        float y = (float) Math.sin(e);
                        float z = (Math.abs(x) * h + Math.abs(y) * i) * 0.5F;
                        float ba = f + h * 0.5F;
                        float bb = g + i * 0.5F;
                        bc = ba - x * z;
                        s = bb - y * z;
                        t = ba + x * z;
                        u = bb + y * z;
                        break;
                    case "Flow":
                        animNow = true;
                        float v = (float) (d * 0.25 * panel.gradSpeed % 2.0);
                        float w = v < 1.0F ? v : 2.0F - v;
                        bc = f - h + w * h * 2.0F;
                        s = g;
                        t = bc + h;
                        u = g;

                    default:
                        break;
                }

                NanoVG.nvgLinearGradient(l, bc, s, t, u, nVGColor, nVGColor1, nVGPaint);
            } else {
                float r = Math.max(h, i) * 0.75F;
                if ("Radial Pulse".equals(string)) {
                    animNow = true;
                    r *=
                            0.75F
                                    + 0.35F
                                            * (0.5F
                                                    + 0.5F
                                                            * (float)
                                                                    Math.sin(
                                                                            d
                                                                                    * 2.0
                                                                                    * panel.gradSpeed));
                }

                NanoVG.nvgRadialGradient(
                        l,
                        f + h * 0.5F,
                        g + i * 0.5F,
                        0.0F,
                        Math.max(1.0F, r),
                        nVGColor,
                        nVGColor1,
                        nVGPaint);
            }

            path(l, f, g, h, i, j, k, m, n, o);
            NanoVG.nvgFillPaint(l, nVGPaint);
            NanoVG.nvgFill(l);
        }
    }

    private static void halo(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int m,
            float n,
            float o,
            float p) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
            NanoVG.nvgBoxGradient(
                    l,
                    f + o,
                    g + p,
                    h,
                    i,
                    j + k * 0.3F,
                    k,
                    ClarityNvg.argb(argb(m, n), nVGColor),
                    ClarityNvg.argb(argb(m, 0.0F), nVGColor1),
                    nVGPaint);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgRect(
                    l,
                    f - k * 1.5F + Math.min(0.0F, o),
                    g - k * 1.5F + Math.min(0.0F, p),
                    h + k * 3.0F + Math.abs(o),
                    i + k * 3.0F + Math.abs(p));
            NanoVG.nvgRoundedRect(l, f, g, h, i, j);
            NanoVG.nvgPathWinding(l, 2);
            NanoVG.nvgFillPaint(l, nVGPaint);
            NanoVG.nvgFill(l);
        }
    }

    private static void innerShadow(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p,
            float q,
            int r,
            float s) {
        float t = Math.min(q, Math.min(h, i) * 0.5F);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
            NanoVG.nvgBoxGradient(
                    l,
                    f + t * 0.5F,
                    g + t * 0.5F,
                    h - t,
                    i - t,
                    Math.max(0.0F, p - t * 0.5F),
                    t,
                    ClarityNvg.argb(argb(r, 0.0F), nVGColor),
                    ClarityNvg.argb(argb(r, s), nVGColor1),
                    nVGPaint);
            path(l, f, g, h, i, j, k, m, n, o);
            NanoVG.nvgFillPaint(l, nVGPaint);
            NanoVG.nvgFill(l);
        }
    }

    private static void stripes(
            long l, HudStyle.Panel panel, float f, float g, float h, float i, float j, float k) {
        int m = panel.stripeRgb == -1 ? accent() : F(themed(panel.stripeRgb));
        float n = panel.stripeWidth;
        float o = Math.min(j, Math.min(h, i) * 0.5F) * 0.8F;
        boolean bl = false;
        boolean bl1 = false;
        boolean bl2 = false;
        boolean bl3 = false;
        switch (panel.stripe) {
            case "Top":
                bl = true;
                break;
            case "Bottom":
                bl1 = true;
                break;
            case "Left":
                bl2 = true;
                break;
            case "Right":
                bl3 = true;
                break;
            case "Top + Bottom":
                bl1 = true;
                bl = true;
                break;
            case "Left + Right":
                bl3 = true;
                bl2 = true;
                break;
            case "Frame":
                bl3 = true;
                bl2 = true;
                bl1 = true;
                bl = true;

            default:
                break;
        }

        if (bl) {
            hStripe(l, panel, f + o, g, h - o * 2.0F, n, m, k);
        }

        if (bl1) {
            hStripe(l, panel, f + o, g + i - n, h - o * 2.0F, n, m, k);
        }

        if (bl2) {
            vStripe(l, panel, f, g + o, i - o * 2.0F, n, m, k);
        }

        if (bl3) {
            vStripe(l, panel, f + h - n, g + o, i - o * 2.0F, n, m, k);
        }
    }

    private static float stripeStart(HudStyle.Panel panel, float f, float g, float h) {
        return switch (panel.stripeAlign) {
            case "Start" -> f;
            case "End" ->
                    f + g - h;
            default -> f + (g - h) * 0.5F;
        };
    }

    private static void hStripe(
            long l, HudStyle.Panel panel, float f, float g, float h, float i, int j, float k) {
        h = Math.max(i, h);
        float m = Math.max(i, h * panel.stripeLength);
        float n = stripeStart(panel, f, h, m);
        if (panel.stripeGlow) {
            halo(l, n, g, m, i, i * 0.5F, i * 3.0F + 4.0F, j, 0.55F * k, 0.0F, 0.0F);
        }

        ClarityDraw.fillRRect(l, n, g, m, i, i * 0.5F, argb(j, k));
    }

    private static void vStripe(
            long l, HudStyle.Panel panel, float f, float g, float h, float i, int j, float k) {
        h = Math.max(i, h);
        float m = Math.max(i, h * panel.stripeLength);
        float n = stripeStart(panel, g, h, m);
        if (panel.stripeGlow) {
            halo(l, f, n, i, m, i * 0.5F, i * 3.0F + 4.0F, j, 0.55F * k, 0.0F, 0.0F);
        }

        ClarityDraw.fillRRect(l, f, n, i, m, i * 0.5F, argb(j, k));
    }

    private static void border(
            long l,
            HudStyle.Panel panel,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p,
            double d) {
        float q = panel.borderWidth;
        float r = q * 0.5F;
        float s = f + r;
        float t = g + r;
        float u = h - q;
        float v = i - q;
        if (!(u <= 0.5F) && !(v <= 0.5F)) {
            float w = Math.max(0.0F, j - r);
            float x = Math.max(0.0F, k - r);
            float y = Math.max(0.0F, m - r);
            float z = Math.max(0.0F, n - r);
            int ba = line();
            int bb = panel.border2Rgb == -1 ? accent2() : F(themed(panel.border2Rgb));
            String string = panel.borderStyle;

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgStrokeWidth(l, q);
                switch (string) {
                    case "Gradient":
                        double e = Math.PI / 4;
                        if (Math.abs(panel.borderSpeed) > 0.001F) {
                            animNow = true;
                            e += d * panel.borderSpeed * 1.4;
                        }

                        float bj = (float) Math.cos(e);
                        float bk = (float) Math.sin(e);
                        float bf = (Math.abs(bj) * h + Math.abs(bk) * i) * 0.5F;
                        float bg = f + h * 0.5F;
                        float bh = g + i * 0.5F;
                        NanoVG.nvgLinearGradient(
                                l,
                                bg - bj * bf,
                                bh - bk * bf,
                                bg + bj * bf,
                                bh + bk * bf,
                                ClarityNvg.argb(argb(ba, p), nVGColor),
                                ClarityNvg.argb(argb(bb, p), nVGColor1),
                                nVGPaint);
                        path(l, s, t, u, v, w, x, y, z, o);
                        NanoVG.nvgStrokePaint(l, nVGPaint);
                        NanoVG.nvgStroke(l);
                        break;
                    case "Pulse":
                        animNow = true;
                        float bi = 0.5F + 0.5F * (float) Math.sin(d * 3.0 * panel.borderSpeed);
                        path(l, s, t, u, v, w, x, y, z, o);
                        NanoVG.nvgStrokeColor(
                                l,
                                ClarityNvg.argb(
                                        argb(mix(ba, bb, bi), p * (0.55F + 0.45F * bi)), nVGColor));
                        NanoVG.nvgStroke(l);
                        break;
                    case "Dashed", "Dotted":
                        boolean bl = "Dotted".equals(string);
                        float bc = bl ? 0.01F : panel.dashLen;
                        float bd = bl ? panel.dashGap + q : panel.dashGap;
                        float be = 0.0F;
                        if (Math.abs(panel.borderSpeed) > 0.001F) {
                            animNow = true;
                            be = (float) (d * panel.borderSpeed * 20.0);
                        }

                        outline(s, t, u, v, w, x, y, z, o);
                        NanoVG.nvgBeginPath(l);
                        dashes(l, bc, bd, be);
                        NanoVG.nvgLineCap(l, bl ? 1 : 0);
                        NanoVG.nvgStrokeColor(l, ClarityNvg.argb(argb(ba, p), nVGColor));
                        NanoVG.nvgStroke(l);
                        NanoVG.nvgLineCap(l, 0);
                        break;
                    case "Rainbow", "Snake":
                        outline(s, t, u, v, w, x, y, z, o);
                        colouredBorder(l, panel, "Snake".equals(string), ba, bb, p, d, nVGColor);
                        break;
                    default:
                        path(l, s, t, u, v, w, x, y, z, o);
                        NanoVG.nvgStrokeColor(l, ClarityNvg.argb(argb(ba, p), nVGColor));
                        NanoVG.nvgStroke(l);
                }
            }
        }
    }

    private static float perimeter() {
        float f = 0.0F;

        for (int i = 0; i < ptN; i++) {
            int j = (i + 1) % ptN;
            f += (float) Math.hypot(PTS[j * 2] - PTS[i * 2], PTS[j * 2 + 1] - PTS[i * 2 + 1]);
        }

        return f;
    }

    private static void dashes(long l, float f, float g, float h) {
        float i = f + g;
        if (!(i <= 0.01F) && ptN >= 2) {
            float j = (h % i + i) % i;
            boolean bl = j < f;
            float k = bl ? f - j : i - j;
            if (bl) {
                NanoVG.nvgMoveTo(l, PTS[0], PTS[1]);
            }

            for (int m = 0; m < ptN; m++) {
                int n = (m + 1) % ptN;
                float o = PTS[m * 2];
                float p = PTS[m * 2 + 1];
                float q = PTS[n * 2];
                float r = PTS[n * 2 + 1];
                float s = (float) Math.hypot(q - o, r - p);

                float t;
                for (t = 0.0F; s - t > k; k = bl ? f : g) {
                    t += k;
                    float u = t / s;
                    float v = o + (q - o) * u;
                    float w = p + (r - p) * u;
                    if (bl) {
                        NanoVG.nvgLineTo(l, v, w);
                    } else {
                        NanoVG.nvgMoveTo(l, v, w);
                    }

                    bl = !bl;
                }

                k -= s - t;
                if (bl) {
                    NanoVG.nvgLineTo(l, q, r);
                }
            }
        }
    }

    private static void colouredBorder(
            long l,
            HudStyle.Panel panel,
            boolean bl,
            int i,
            int j,
            float f,
            double d,
            NVGColor nVGColor) {
        animNow = true;
        float g = perimeter();
        if (!(g < 1.0F) && ptN >= 2) {
            HudStyle.Look look = cur();
            double e = (d * panel.borderSpeed * 0.25 % 1.0 + 1.0) % 1.0;
            if (bl) {
                NanoVG.nvgBeginPath(l);
                polyPath(l, true);
                NanoVG.nvgStrokeColor(l, ClarityNvg.argb(argb(j, f * 0.22F), nVGColor));
                NanoVG.nvgStroke(l);
            }

            NanoVG.nvgLineCap(l, 1);
            float h = 0.0F;

            for (int k = 0; k < ptN; k++) {
                int m = (k + 1) % ptN;
                float n = PTS[k * 2];
                float o = PTS[k * 2 + 1];
                float p = PTS[m * 2];
                float q = PTS[m * 2 + 1];
                float r = (float) Math.hypot(p - n, q - o);
                if (!(r < 0.01F)) {
                    int s = Math.max(1, (int) Math.ceil(r / 6.0F));

                    for (int t = 0; t < s; t++) {
                        float u = (float) t / s;
                        float v = (float) (t + 1) / s;
                        float w = (h + r * (u + v) * 0.5F) / g;
                        int x;
                        float y;
                        if (bl) {
                            float z = (float) (((e - w) % 1.0 + 1.0) % 1.0);
                            if (z > panel.snakeLen) {
                                continue;
                            }

                            float ba = 1.0F - z / panel.snakeLen;
                            x = mix(j, i, ba);
                            y = f * ba;
                        } else {
                            x =
                                    F(
                                            Chroma.hsv(
                                                    (float) ((w - e) % 1.0 + 1.0) % 1.0F,
                                                    Math.max(0.35F, look.rainbowSat),
                                                    look.rainbowBright));
                            y = f;
                        }

                        NanoVG.nvgBeginPath(l);
                        NanoVG.nvgMoveTo(l, n + (p - n) * u, o + (q - o) * u);
                        NanoVG.nvgLineTo(l, n + (p - n) * v, o + (q - o) * v);
                        NanoVG.nvgStrokeColor(l, ClarityNvg.argb(argb(x, y), nVGColor));
                        NanoVG.nvgStroke(l);
                    }

                    h += r;
                }
            }

            NanoVG.nvgLineCap(l, 0);
        }
    }

    private static void shine(
            long l,
            HudStyle.Panel panel,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p,
            float q,
            double d) {
        int r = mix(ThemeColors.getSurfaceRgb(), ThemeColors.isLight() ? 0 : 16777215, 0.12F);
        float s = panel.shineStrength;
        switch (panel.shineStyle) {
            case "Sheen":
                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
                    NVGColor nVGColor = NVGColor.malloc(memoryStack);
                    NanoVG.nvgLinearGradient(
                            l,
                            f,
                            g,
                            f,
                            g + i * 0.6F,
                            ClarityNvg.argb(
                                    argb(16777215, Math.min(1.0F, 0.1F * s) * p), nVGColor1),
                            ClarityNvg.argb(argb(16777215, 0.0F), nVGColor),
                            nVGPaint);
                    path(l, f, g, h, i, j, k, m, n, o);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                    break;
                }
            case "Sweep":
                animNow = true;
                float t = Math.max(12.0F, Math.min(h, i) * 0.9F);
                float u = h + i + t * 2.0F;
                float v = f - t - i + (float) (d * panel.sweepSpeed * 0.35 % 1.6 / 1.6) * u;
                sweepHalf(
                        l,
                        f,
                        g,
                        h,
                        i,
                        j,
                        k,
                        m,
                        n,
                        o,
                        v - t,
                        v,
                        0.0F,
                        Math.min(1.0F, 0.16F * s) * p);
                sweepHalf(
                        l,
                        f,
                        g,
                        h,
                        i,
                        j,
                        k,
                        m,
                        n,
                        o,
                        v,
                        v + t,
                        Math.min(1.0F, 0.16F * s) * p,
                        0.0F);
                break;
            case "Edge":
                ClarityDraw.topHighlight(
                        l,
                        f,
                        g,
                        h,
                        i,
                        Math.max(j, k),
                        argb(r, Math.min(1.0F, 0.6F * s) * p * Math.max(0.3F, q)));
                ClarityDraw.bottomShadow(
                        l, f, g, h, i, Math.max(n, m), argb(0, Math.min(1.0F, 0.25F * s) * p));
                break;
            default:
                ClarityDraw.topHighlight(
                        l,
                        f,
                        g,
                        h,
                        i,
                        Math.max(j, k),
                        argb(r, Math.min(1.0F, 0.6F * s) * p * Math.max(0.3F, q)));
        }
    }

    private static void sweepHalf(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p,
            float q,
            float r,
            float s) {
        if (!(q <= p)) {
            float t = (float) Math.toRadians(-25.0);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
                NanoVG.nvgSave(l);
                NanoVG.nvgTranslate(l, 0.0F, g);
                NanoVG.nvgSkewX(l, t);
                NanoVG.nvgIntersectScissor(l, p, -2.0F, q - p, i + 4.0F);
                NanoVG.nvgLinearGradient(
                        l,
                        p,
                        0.0F,
                        q,
                        0.0F,
                        ClarityNvg.argb(argb(16777215, r), nVGColor),
                        ClarityNvg.argb(argb(16777215, s), nVGColor1),
                        nVGPaint);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgSkewX(l, -t);
                NanoVG.nvgTranslate(l, 0.0F, -g);
                path(l, f, g, h, i, j, k, m, n, o);
                NanoVG.nvgFill(l);
                NanoVG.nvgRestore(l);
            }
        }
    }

    public static void onContextDestroyed() {
        PATTERN_IMG.clear();
        patternVg = 0L;
        Reel.onContextDestroyed();
    }

    private static int patternImage(long l, String string) {
        if (patternVg != l) {
            PATTERN_IMG.clear();
            patternVg = l;
        }

        Integer integer = (Integer) PATTERN_IMG.get(string);
        if (integer != null) {
            return integer;
        }

        int i = patternTile(string);
        ByteBuffer byteBuffer = BufferUtils.createByteBuffer(i * i * 4);
        Random random = new Random(1337L);

        for (int j = 0; j < i; j++) {
            for (int k = 0; k < i; k++) {
                float f =
                        switch (string) {
                            case "Dots" -> {
                                float p = k + 0.5F - i * 0.5F;
                                float q = j + 0.5F - i * 0.5F;
                                yield clamp01(2.2F - (float) Math.sqrt(p * p + q * q));
                            }
                            case "Grid" -> {
                                if (k != 0 && j != 0) {
                                    yield 0.0F;
                                }

                                yield 1.0F;
                            }
                            case "Diagonal" ->
                                    (k + j) % i < 2 ? 1.0F : 0.0F;
                            case "Crosshatch" -> {
                                if ((k + j) % i >= 1 && ((k - j) % i + i) % i >= 1) {
                                    yield 0.0F;
                                }

                                yield 1.0F;
                            }
                            case "Scanlines" ->
                                    j < 1 ? 1.0F : 0.0F;
                            case "Checker" ->
                                    (k / 8 + j / 8 & 1) == 0 ? 1.0F : 0.0F;
                            case "Noise" ->
                                    random.nextFloat();
                            case "Waves" -> {
                                float o =
                                        i * 0.5F
                                                + (float) Math.sin((float) k / i * Math.PI * 2.0)
                                                        * i
                                                        * 0.22F;
                                yield clamp01(1.2F - Math.abs(j + 0.5F - o));
                            }
                            case "Hex" -> {
                                float g = 1.0E9F;
                                float[][] h =
                                        new float[][] {
                                            {0.0F, 0.0F},
                                            {i, 0.0F},
                                            {0.0F, i},
                                            {i, i},
                                            {i * 0.5F, i * 0.5F}
                                        };

                                for (float[] m : h) {
                                    g =
                                            Math.min(
                                                    g,
                                                    (float)
                                                            Math.hypot(
                                                                    k + 0.5F - m[0],
                                                                    j + 0.5F - m[1]));
                                }

                                yield g > i * 0.3F && g < i * 0.36F ? 1.0F : 0.0F;
                            }
                            case "Stars" ->
                                    random.nextFloat() > 0.985F ? 1.0F : 0.0F;
                            default -> 0.0F;
                        };
                byte b = (byte) Math.round(clamp01(f) * 255.0F);
                byteBuffer.put((byte) -1).put((byte) -1).put((byte) -1).put(b);
            }
        }

        byteBuffer.flip();
        int n = 0;

        try {
            n = NanoVG.nvgCreateImageRGBA(l, i, i, 6, byteBuffer);
        } catch (Throwable throwable) {
        }

        PATTERN_IMG.put(string, n);
        return n;
    }

    private static int patternTile(String string) {
        return switch (string) {
            case "Noise" -> 64;
            case "Scanlines" -> 4;
            case "Checker" -> 16;
            case "Hex" -> 24;
            default -> 12;
        };
    }

    private static void pattern(
            long l,
            HudStyle.Panel panel,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p,
            double d) {
        int q = patternImage(l, panel.pattern);
        if (q > 0) {
            float r = patternTile(panel.pattern) * panel.patternScale;
            float s = f;
            float t = g;
            if (Math.abs(panel.patternScrollX) > 0.01F || Math.abs(panel.patternScrollY) > 0.01F) {
                animNow = true;
                s += (float) (d * panel.patternScrollX % r);
                t += (float) (d * panel.patternScrollY % r);
            }

            int u = panel.patternRgb == -1 ? text() : F(themed(panel.patternRgb));

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NVGColor nVGColor = NVGColor.malloc(memoryStack);
                NanoVG.nvgImagePattern(l, s, t, r, r, 0.0F, q, 1.0F, nVGPaint);
                nVGPaint.innerColor(ClarityNvg.argb(argb(u, panel.patternOpacity * p), nVGColor));
                nVGPaint.outerColor(ClarityNvg.argb(argb(u, panel.patternOpacity * p), nVGColor));
                path(l, f, g, h, i, j, k, m, n, o);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        }
    }

    private static boolean fillBlur(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            int o,
            float p) {
        int q = HudElements.backdropImage(l);
        if (q <= 0) {
            return false;
        }

        NanoVG.nvgCurrentTransform(l, XF);
        float r = XF[0];
        float s = XF[3];
        float t = XF[4];
        float u = XF[5];
        if (!(Math.abs(r) < 1.0E-6F) && !(Math.abs(s) < 1.0E-6F)) {
            int v = HudFx.fbWidth();
            int w = HudFx.fbHeight();

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(
                        l, -t / r, -u / s, v / r, w / s, 0.0F, q, Math.min(1.0F, p), nVGPaint);
                path(l, f, g, h, i, j, k, m, n, o);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }

            return true;
        } else {
            return false;
        }
    }

    public static float[] anchor(
            String string, float f, float g, float h, float i, float j, float k) {
        String string1 = string == null ? "Top Left" : string;
        boolean bl = string1.startsWith("Bottom");
        float l;
        if (string1.endsWith("Center")) {
            l = (j - h) * 0.5F;
        } else if (string1.endsWith("Right")) {
            l = j - h - f;
        } else {
            l = f;
        }

        float m = bl ? k - i - g : g;
        return new float[] {Math.round(l), Math.round(m)};
    }

    public static float[] place(
            long l,
            String string,
            String string1,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        pivotAnchor(l, string1, f, g, j, k);
        float[] m = anchor(string1, f, g, h, i, j, k);
        report(string, m[0], m[1], h, i);
        return m;
    }

    public static int argb(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    public static int mix(int i, int j, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = j >> 16 & 0xFF;
        int o = j >> 8 & 0xFF;
        int p = j & 0xFF;
        return Math.round(k + (n - k) * f) << 16
                | Math.round(l + (o - l) * f) << 8
                | Math.round(m + (p - m) * f);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static int scaleRgb(int i, float f) {
        int j = Math.min(255, Math.round((i >> 16 & 0xFF) * f));
        int k = Math.min(255, Math.round((i >> 8 & 0xFF) * f));
        int l = Math.min(255, Math.round((i & 0xFF) * f));
        return j << 16 | k << 8 | l;
    }

    static float[] toHsv(int i) {
        float f = (i >> 16 & 0xFF) / 255.0F;
        float g = (i >> 8 & 0xFF) / 255.0F;
        float h = (i & 0xFF) / 255.0F;
        float j = Math.max(f, Math.max(g, h));
        float k = Math.min(f, Math.min(g, h));
        float l = j - k;
        float m = 0.0F;
        if (l > 1.0E-6F) {
            if (j == f) {
                m = (g - h) / l % 6.0F;
            } else if (j == g) {
                m = (h - f) / l + 2.0F;
            } else {
                m = (f - g) / l + 4.0F;
            }

            m /= 6.0F;
            if (m < 0.0F) {
                m++;
            }
        }

        return new float[] {m, j <= 1.0E-6F ? 0.0F : l / j, j};
    }

    public static String ellipsize(long l, String string, float f, String string1, float g) {
        if (string1 == null) {
            return "";
        }

        if (g <= 0.0F) {
            return "";
        }

        if (textWidth(l, string, f, 0.0F, string1) <= g) {
            return string1;
        }

        int i = string1.length();

        while (i > 1) {
            String string3 = String.valueOf(string1.substring(0, --i).stripTrailing());
            String string2 = string3 + "…";
            if (textWidth(l, string, f, 0.0F, string2) <= g) {
                return string2;
            }
        }

        return "…";
    }

    public enum Bg {
        SOLID,
        GRADIENT,
        BLUR,
        GLASS,
        LIQUID,
        OUTLINE,
        NONE;

        private static HudStyle.Bg[] $values() {
            return new HudStyle.Bg[] {SOLID, GRADIENT, BLUR, GLASS, LIQUID, OUTLINE, NONE};
        }

    }

    static final class Filter {
        float hue = 0.0F;
        float sat = 1.0F;
        float bright = 1.0F;
        float tintAmt = 0.0F;
        int tintRgb = -1;
        boolean invert = false;
        boolean identity = true;

        void settle() {
            this.identity =
                    Math.abs(this.hue) < 0.01F
                            && Math.abs(this.sat - 1.0F) < 0.001F
                            && Math.abs(this.bright - 1.0F) < 0.001F
                            && !this.invert
                            && (this.tintRgb == -1 || this.tintAmt <= 0.001F);
        }

        int apply(int i) {
            if (this.identity) {
                return i & 16777215;
            }

            int j = i & 16777215;
            if (this.invert) {
                j = ~j & 16777215;
            }

            if (Math.abs(this.hue) >= 0.01F
                    || Math.abs(this.sat - 1.0F) >= 0.001F
                    || Math.abs(this.bright - 1.0F) >= 0.001F) {
                float[] f = HudStyle.toHsv(j);
                float g = f[0] + this.hue / 360.0F;
                float h = Math.max(0.0F, Math.min(1.0F, f[1] * this.sat));
                float k = Math.max(0.0F, Math.min(1.0F, f[2] * this.bright));
                j = Chroma.hsv(g, h, k) & 16777215;
            }

            if (this.tintRgb != -1 && this.tintAmt > 0.001F) {
                j = HudStyle.mix(j, HudStyle.themed(this.tintRgb), Math.min(1.0F, this.tintAmt));
            }

            return j;
        }
    }

    static final class Look {
        String module;
        HudStyle.Panel p;
        HudStyle.TextFx tx;
        HudStyle.Filter filter;
        int accentRgb = -1;
        int accent2Rgb = -1;
        int textRgb = -1;
        int mutedRgb = -1;
        int goodRgb = -1;
        int warnRgb = -1;
        int badRgb = -1;
        String colorAnim = "None";
        float colorSpeed = 1.0F;
        float rainbowSat = 0.6F;
        float rainbowBright = 1.0F;
        String fontFamily = "Inter";
        boolean roll = true;
        float scale = 1.0F;
        float alpha = 1.0F;
        float offX = 0.0F;
        float offY = 0.0F;
        float rotation = 0.0F;
        float skewX = 0.0F;
        float skewY = 0.0F;
        String flip = "None";
        String origin = "Center";
        String motion = "None";
        float motionAmt = 1.0F;
        float motionSpeed = 1.0F;
        float motionPhase = 0.0F;
        boolean hideChat;
        boolean hideMenus;
        boolean hideThird;
        boolean hideSneak;
        boolean hideSprint;
        float fadeSpeed = 8.0F;
        boolean islands;

    }

    private static final class NumberFill implements Reel.Tint {
        HudStyle.TextFx t;
        HudStyle.Look l;
        int base;
        int a1;
        int a2;
        float alpha;
        double time;

        @Override
        public int argb(int i, int j) {
            return HudStyle.argb(
                    HudStyle.fillRgb(this.t, this.l, i, j, this.base, this.time, this.a1, this.a2),
                    this.alpha);
        }
    }

    static final class Panel {
        HudStyle.Bg bg = HudStyle.Bg.SOLID;
        int panelRgb = -1;
        int gradRgb = -1;
        String gradDir = "Vertical";
        float gradAngle = 90.0F;
        float gradSpeed = 1.0F;
        float opacity = 0.85F;
        int effect = 0;
        float effectStrength = 0.55F;
        float expand = 0.0F;
        float lqRefraction = 1.0F;
        float lqDispersion = 0.25F;
        float lqLens = 14.0F;
        float lqFrost = 0.0F;
        float lqTint = 0.25F;
        float lqHighlight = 1.0F;
        float radius = 8.0F;
        int shape = 0;
        boolean customCorners = false;
        float rtl = 8.0F;
        float rtr = 8.0F;
        float rbr = 8.0F;
        float rbl = 8.0F;
        boolean border = true;
        String borderStyle = "Solid";
        int borderRgb = -1;
        int border2Rgb = -1;
        float borderWidth = 1.0F;
        float borderOpacity = 1.0F;
        float dashLen = 6.0F;
        float dashGap = 4.0F;
        float borderSpeed = 1.0F;
        float snakeLen = 0.3F;
        boolean shadow = false;
        int shadowRgb = -1;
        float shadowSize = 10.0F;
        float shadowOpacity = 0.35F;
        float shadowX = 0.0F;
        float shadowY = 2.5F;
        boolean glow = false;
        int glowRgb = -1;
        float glowSize = 12.0F;
        float glowOpacity = 0.5F;
        boolean glowPulse = false;
        boolean inner = false;
        int innerRgb = -1;
        float innerSize = 8.0F;
        float innerOpacity = 0.4F;
        boolean shine = true;
        String shineStyle = "Line";
        float shineStrength = 1.0F;
        float sweepSpeed = 1.0F;
        String stripe = "None";
        float stripeWidth = 2.0F;
        float stripeLength = 1.0F;
        int stripeRgb = -1;
        String stripeAlign = "Center";
        boolean stripeGlow = false;
        String pattern = "None";
        int patternRgb = -1;
        float patternOpacity = 0.08F;
        float patternScale = 1.0F;
        float patternScrollX = 0.0F;
        float patternScrollY = 0.0F;

    }

    static final class TextFx {
        boolean shadow = false;
        float shadowOpacity = 0.5F;
        float shadowDist = 1.0F;
        float shadowBlur = 0.0F;
        int shadowRgb = -1;
        String textCase = "Normal";
        String weight = "Default";
        float spacing = 0.0F;
        boolean outline = false;
        int outlineRgb = -1;
        float outlineWidth = 0.75F;
        boolean glow = false;
        int glowRgb = -1;
        float glowSize = 6.0F;
        float glowOpacity = 0.6F;
        String fill = "Solid";
        String fillTarget = "All Text";
        float fillStrength = 1.0F;
        float fillSpeed = 1.0F;
        float fillSpread = 0.08F;

    }
}
