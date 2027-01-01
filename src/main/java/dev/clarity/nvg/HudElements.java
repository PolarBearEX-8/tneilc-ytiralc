package dev.clarity.nvg;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import com.mojang.blaze3d.platform.Window;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import dev.clarity.clickgui.NvgCanvas;
import dev.clarity.config.ClarityConfig;
import dev.clarity.hud.HudCards;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.utility.AntiCheatDetector;
import dev.clarity.modules.visual.ArmorHud;
import dev.clarity.modules.visual.BpsCounter;
import dev.clarity.modules.visual.ClarityIcon;
import dev.clarity.modules.visual.CustomScoreboard;
import dev.clarity.modules.visual.DynamicIsland;
import dev.clarity.modules.visual.FlagTrace;
import dev.clarity.modules.visual.HUD;
import dev.clarity.modules.visual.HitRing;
import dev.clarity.modules.visual.ItemTags;
import dev.clarity.modules.visual.KeybindList;
import dev.clarity.modules.visual.Lyrics;
import dev.clarity.modules.visual.Minimap;
import dev.clarity.modules.visual.MusicPlayer;
import dev.clarity.modules.visual.Nametags;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.modules.visual.PotionHud;
import dev.clarity.modules.visual.TNTTimer;
import dev.clarity.modules.visual.TargetHud;
import dev.clarity.modules.visual.TextDisplay;
import dev.clarity.modules.visual.Tracers;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.script.ScriptHud;
import dev.clarity.util.Chroma;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.Holder;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

public final class HudElements {
    private static final NVGColor COL = NVGColor.create();
    private static boolean drawSeen;
    private static final Set<String> GUARD_LOGGED = new HashSet<>();
    private static int lastSig = 0;
    private static long lastDrawNanos = 0L;
    private static boolean settling = true;
    private static NvgCanvas hudCanvas;
    private static long hudCanvasVg;
    private static final Map<String, Integer> POTION_MAX = new HashMap<>();
    private static final Map<String, Integer> EFFECT_IMG = new HashMap<>();
    private static final int ENDLESS_TICKS = 1728000;
    private static float POTION_ANIM = 0.0F;
    private static int potionSig = 0;
    private static final EquipmentSlot[] ARMOR_SLOTS =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private static float ARMOR_ANIM = 0.0F;
    private static final Map<String, Float> HUD_ANIM = new HashMap<>();
    private static final Map<Integer, Integer> HEAD_IMAGE_CACHE = new HashMap<>();
    private static float CANVAS_W = 1.0F;
    private static float CANVAS_H = 1.0F;
    private static final Map<String, Float> KB_ANIM = new HashMap<>();
    private static float MUSIC_ANIM = 0.0F;
    private static int musicImg = 0;
    private static int musicImgVer = -1;
    private static int blurImg = 0;
    private static int blurImgTex = 0;
    private static int blurImgW = 0;
    private static int blurImgH = 0;
    private static float FT_P;
    private static float FT_V;
    private static long FT_LAST;
    private static boolean FT_LIVE;
    private static float TGT_ANIM = 0.0F;
    private static float TGT_HP = 1.0F;
    private static float TGT_GHOST = 1.0F;
    private static long TGT_GHOST_AT = 0L;
    private static String C_NAME = "";
    private static float C_RATIO = 1.0F;
    private static float C_HP = 20.0F;
    private static int C_DIST;
    private static String C_GEAR = "";

    private HudElements() {}

    private static void guard(String string, Runnable runnable) {
        try {
            runnable.run();
        } catch (Throwable throwable) {
            if (GUARD_LOGGED.add(string)) {
                PrintStream printStream = System.out;
                String string1 = String.valueOf(string);
                printStream.println("[Clarity] HUD element failed: " + string1);
                throwable.printStackTrace(System.out);
            }
        }
    }

    public static boolean enabled() {
        if (!HudLayout.isEditing() && !ScriptHud.active()) {
            HUD hUD = HUD.INSTANCE;
            TargetHud targetHud = TargetHud.INSTANCE;
            ItemTags itemTags = ItemTags.INSTANCE;
            TNTTimer tNTTimer = TNTTimer.INSTANCE;
            if (Nametags.active()) {
                return true;
            } else if (BpsCounter.active()
                    || ClarityIcon.active()
                    || TextDisplay.active()
                    || AntiCheatDetector.active()) {
                return true;
            } else if (HitRing.active()) {
                return true;
            } else if (Notifications.hasActive()) {
                return true;
            } else if (flagTraceWanted()) {
                return true;
            } else if (DynamicIsland.active()) {
                return true;
            } else if (KeybindList.INSTANCE != null && KeybindList.INSTANCE.isEnabled()) {
                return true;
            } else if (MusicPlayer.INSTANCE != null && MusicPlayer.INSTANCE.isEnabled()) {
                return true;
            } else if (Lyrics.active()) {
                return true;
            } else if (PotionHud.INSTANCE != null && PotionHud.INSTANCE.isEnabled()) {
                return true;
            } else if (ArmorHud.INSTANCE != null && ArmorHud.INSTANCE.isEnabled()) {
                return true;
            } else if (ChatHud.active() || ScoreboardHud.wanted()) {
                return true;
            } else {
                return Minimap.active()
                        ? true
                        : hUD != null && hUD.showInfo()
                                || targetHud != null && targetHud.isEnabled()
                                || itemTags != null && itemTags.isEnabled()
                                || tNTTimer != null && tNTTimer.isEnabled()
                                || Tracers.crosshairArrowsActive();
            }
        } else {
            return true;
        }
    }

    public static boolean needsRedraw() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.player == null) {
            return true;
        }

        if (HudLayout.isEditing() || settling || ScriptHud.active()) {
            return true;
        }

        if (Nametags.active()) {
            return true;
        }

        if (Chroma.active()) {
            return true;
        }

        if (BpsCounter.active()) {
            return true;
        }

        if (MinimapHud.wantsFrame()) {
            return true;
        }

        if (ClarityIcon.active() && ClarityIcon.INSTANCE.animated()) {
            return true;
        }

        if (TextDisplay.active() && TextDisplay.INSTANCE.animated()) {
            return true;
        }

        if (AntiCheatDetector.active() && AntiCheatDetector.getInstance().scanning()) {
            return true;
        }

        if (IslandsHud.animating() && HudStyle.islands()) {
            return true;
        }

        if (Notifications.hasActive() || Tracers.crosshairArrowsActive() || TNTTimer.active()) {
            return true;
        }

        if (flagTraceWanted()) {
            return true;
        }

        if (HitRing.animating()) {
            return true;
        }

        if (DynamicIslandHud.wantsFrame(System.nanoTime() - lastDrawNanos)) {
            return true;
        }

        if (HudFx.animating() || HudStyle.animating()) {
            return true;
        }

        if (ChatHud.animating() || ScoreboardHud.animating()) {
            return true;
        }

        if (ItemTags.INSTANCE != null && ItemTags.INSTANCE.isEnabled()) {
            return true;
        }

        if (MusicPlayer.INSTANCE != null && MusicPlayer.INSTANCE.isEnabled()) {
            return true;
        }

        if (Lyrics.active()) {
            return true;
        }

        if (potionsVisible(minecraft)) {
            return true;
        }

        if (armorVisible(minecraft)) {
            return true;
        }

        TargetHud targetHud = TargetHud.INSTANCE;
        if (targetHud != null && targetHud.isEnabled()) {
            try {
                if (TGT_ANIM > 0.005F || AimAssist.getCurrentTarget() != null) {
                    return true;
                }
            } catch (Throwable throwable) {
                return true;
            }
        }

        return System.nanoTime() - lastDrawNanos > 250000000L
                ? true
                : signature(minecraft) != lastSig;
    }

    private static int signature(Minecraft minecraft) {
        int i = 17;
        HUD hUD = HUD.INSTANCE;
        boolean bl = hUD != null && hUD.showInfo();
        if (bl) {
            i = i * 31 + minecraft.getFps();
            i = i * 31 + ping(minecraft);
            i = i * 31 + (int) Math.floor(minecraft.player.getX());
            i = i * 31 + (int) Math.floor(minecraft.player.getY());
            i = i * 31 + (int) Math.floor(minecraft.player.getZ());
        }

        i = i * 31 + ClarityConfig.revision();
        i = i * 31 + HudStyle.stateSignature();
        KeybindList keybindList = KeybindList.INSTANCE;
        if (keybindList != null && keybindList.isEnabled()) {
            for (KeybindList.Row row : keybindList.rows()) {
                i =
                        i * 31
                                + row.name.hashCode() * (row.on ? 3 : 7)
                                + (row.key == null ? 0 : row.key.hashCode());
            }

            i = i * 31 + ClarityConfig.valuesHash("Keybind List");
        }

        i = i * 31 + CustomScoreboard.signature();
        i = i * 31 + DynamicIslandHud.signature();
        i = i * 31 + ThemeColors.getAccentRgb();
        i = i * 31 + ThemeColors.getTextRgb();
        return i * 31 + (bl ? 1 : 0) + (keybindList != null && keybindList.isEnabled() ? 2 : 0);
    }

    private static boolean animSettled(Map<String, Float> map) {
        for (float f : map.values()) {
            if (f > 0.005F && f < 0.995F) {
                return false;
            }
        }

        return true;
    }

    public static void draw(long l, float f, float g) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null) {
            if (!drawSeen) {
                drawSeen = true;
                System.out.println("[Clarity] HudElements.draw running");
            }

            CANVAS_W = f;
            CANVAS_H = g;
            canvas(l).begin(1, 1);

            try {
                NametagRenderer.draw(l, canvas(l), minecraft, f, g);
            } catch (Throwable throwable) {
            }

            drawItemTags(l, minecraft, f, g);
            drawTntTimers(l, minecraft, f, g);
            drawTracerArrows(l, minecraft, f, g);
            guard("HitRing", () -> HitRing.draw(l, f, g));
            guard("ChatHud", () -> ChatHud.draw(l, f, g));
            guard("Scripts", () -> ScriptHud.screen(l, f, g));
            float h = HudStyle.scale();
            float i = f / h;
            float j = g / h;
            NanoVG.nvgSave(l);
            NanoVG.nvgScale(l, h, h);
            guard("ScoreboardHud", () -> HudStyle.styled(l, "Custom Scoreboard", () -> ScoreboardHud.draw(l, i, j)));
            guard("Info", () -> HudStyle.styled(l, "HUD", () -> drawInfo(l, minecraft)));
            guard(
                    "KeybindList",
                    () -> HudStyle.styled(l, "Keybind List", () -> drawKeybindList(l, minecraft, i, j)));
            guard("BPS", () -> HudStyle.styled(l, "BPS", () -> MiscHud.drawBps(l, i, j)));
            guard("TextDisplay", () -> HudStyle.styled(l, "Text Display", () -> MiscHud.drawText(l, i, j)));
            guard(
                    "AntiCheat",
                    () -> HudStyle.styled(l, "AC Detector", () -> MiscHud.drawAntiCheat(l, i, j)));
            guard("ClarityIcon", () -> HudStyle.styled(l, "Clarity Icon", () -> MiscHud.drawIcon(l, i, j)));
            guard(
                    "MusicPlayer",
                    () ->
                            HudStyle.styled(
                                    l, "Music Player", () -> drawMusicPlayer(l, minecraft, i, j)));
            guard(
                    "Lyrics",
                    () -> HudStyle.styled(l, "Lyrics", () -> LyricsHud.draw(l, minecraft, i, j)));
            guard(
                    "Potions",
                    () -> HudStyle.styled(l, "Potion HUD", () -> drawPotions(l, minecraft, i, j)));
            guard(
                    "ArmorHud",
                    () -> HudStyle.styled(l, "Armor HUD", () -> drawArmor(l, minecraft, i, j)));
            guard(
                    "Minimap",
                    () -> HudStyle.styled(l, "Minimap", () -> MinimapHud.draw(l, minecraft, i, j)));
            guard(
                    "TargetHud",
                    () -> HudStyle.styled(l, "Target Hud", () -> drawTarget(l, minecraft, i, j)));
            guard(
                    "DynamicIsland",
                    () ->
                            HudStyle.styled(
                                    l, "Dynamic Island", () -> DynamicIslandHud.draw(l, minecraft, i, j)));
            guard(
                    "Notifications",
                    () ->
                            HudStyle.styled(
                                    l, "Notifications", () -> drawNotifications(l, minecraft, i, j)));
            guard("FlagTrace", () -> HudStyle.styled(l, "Flag Trace", () -> drawFlagTrace(l, i, j)));
            guard("ScriptBoxes", () -> ScriptHud.boxes(l, i, j));
            HudLayout.drawOverlay(l, i, j);
            NanoVG.nvgRestore(l);
            if (HudLayout.isEditing()) {
                float k = Math.max(0.01F, canvas(l).toPixels(0.0F, 0.0F, 1.0F, 1.0F)[2]);
                canvas(l)
                        .icons()
                        .removeIf(
                                icon ->
                                        HudEditorPanel.covers(
                                                icon.x() / k, icon.y() / k, icon.size() / k));
            }

            settling = !animSettled(HUD_ANIM) || !animSettled(KB_ANIM);
            lastSig = signature(minecraft);
            lastDrawNanos = System.nanoTime();
        }
    }

    private static void drawTracerArrows(long l, Minecraft minecraft, float f, float g) {
        if (Tracers.crosshairArrowsActive()
                && minecraft.level != null
                && minecraft.player != null) {
            Tracers tracers = Tracers.getInstance();
            boolean bl = tracers.shaderArrowStyle() >= 0 && ArrowFx.ready();
            int i = bl ? 0 : ClarityImages.get(l, tracers.arrowImageName());
            if (bl || i > 0) {
                float h = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                Camera camera = minecraft.gameRenderer.mainCamera();
                if (camera != null) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    double d = Math.toRadians(camera.yRot());
                    double e = Math.toRadians(camera.xRot());
                    double j = Math.cos(e);
                    double k = Math.sin(e);
                    double m = Math.cos(d);
                    double n = Math.sin(d);
                    new Vec3(-n * j, -k, m * j);
                    Vec3 vec31 = new Vec3(-m, 0.0, -n);
                    Vec3 vec32 = new Vec3(-n * k, j, m * k).scale(1.0);
                    Window window = minecraft.getWindow();
                    int o = Math.max(1, window.getGuiScaledWidth());
                    int p = Math.max(1, window.getGuiScaledHeight());
                    float q = ((o - 15) / 2 + 7.5F) / o * f;
                    float r = ((p - 15) / 2 + 7.5F) / p * g;
                    float s = tracers.arrowDistance();
                    float t = tracers.arrowCentreBias() * tracers.arrowSize();
                    float u = tracers.arrowSize();

                    for (Tracers.ArrowTarget arrowTarget : tracers.collectCrosshairTargets(h)) {
                        Vec3 vec33 = null;

                        try {
                            vec33 = minecraft.gameRenderer.projectPointToScreen(arrowTarget.pos());
                        } catch (Throwable throwable) {
                        }

                        double v;
                        double w;
                        if (vec33 != null
                                && vec33.z > 0.0
                                && vec33.z < 1.0
                                && Double.isFinite(vec33.x)
                                && Double.isFinite(vec33.y)) {
                            double be = (vec33.x * 0.5 + 0.5) * f;
                            double y = (1.0 - (vec33.y * 0.5 + 0.5)) * g;
                            double ba = be - q;
                            double bc = y - r;
                            double bd = Math.hypot(ba, bc);
                            if (bd < 0.25) {
                                continue;
                            }

                            v = ba / bd;
                            w = bc / bd;
                        } else {
                            Vec3 vec34 = arrowTarget.pos().subtract(vec3);
                            double x = vec34.dot(vec31);
                            double z = vec34.dot(vec32);
                            double bb = Math.hypot(x, z);
                            if (bb < 1.0E-6) {
                                continue;
                            }

                            v = x / bb;
                            w = -z / bb;
                        }

                        float bf = (float) Math.atan2(v, -w);
                        double bg = s + t;
                        if (bl) {
                            ArrowFx.draw(
                                    l,
                                    (float) (q + v * bg),
                                    (float) (r + w * bg),
                                    u,
                                    bf,
                                    arrowTarget.argb());
                        } else {
                            ClarityImages.draw(
                                    l,
                                    i,
                                    (float) (q + v * bg),
                                    (float) (r + w * bg),
                                    u,
                                    bf,
                                    arrowTarget.argb());
                        }
                    }
                }
            }
        }
    }

    private static void drawTntTimers(long l, Minecraft minecraft, float f, float g) {
        if (TNTTimer.active() && minecraft.level != null) {
            float h = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof PrimedTnt primedTnt) {
                    Vec3 vec3;
                    try {
                        double d = primedTnt.xOld + (primedTnt.getX() - primedTnt.xOld) * h;
                        double e = primedTnt.yOld + (primedTnt.getY() - primedTnt.yOld) * h;
                        double k = primedTnt.zOld + (primedTnt.getZ() - primedTnt.zOld) * h;
                        vec3 = minecraft.gameRenderer.projectPointToScreen(new Vec3(d, e + 1.1, k));
                    } catch (Throwable throwable) {
                        continue;
                    }

                    if (vec3 != null && !(vec3.z <= 0.0) && !(vec3.z >= 1.0)) {
                        float m = (float) ((vec3.x * 0.5 + 0.5) * f);
                        float i = (float) ((1.0 - (vec3.y * 0.5 + 0.5)) * g);
                        String string =
                                String.format(
                                        "%.1fs",
                                        Math.max(0.0F, primedTnt.getFuse() - h) / 20.0F);
                        float j = ClarityDraw.textWidth(l, "inter-sb", 8.0F, 0.0F, string);
                        ClarityDraw.fillRRect(
                                l,
                                m - j / 2.0F - 4.0F,
                                i - 6.0F,
                                j + 8.0F,
                                12.0F,
                                3.0F,
                                -687865856 | ThemeColors.getSurfaceRgb() & 16777215);
                        HudFx.panel(
                                l,
                                "TNT Timer",
                                m - j / 2.0F - 4.0F,
                                i - 6.0F,
                                j + 8.0F,
                                12.0F,
                                3.0F,
                                1.0F);
                        ClarityDraw.strokeRRect(
                                l,
                                m - j / 2.0F - 4.0F,
                                i - 6.0F,
                                j + 8.0F,
                                12.0F,
                                3.0F,
                                1.0F,
                                0xFF000000 | ThemeColors.getBorderRgb());
                        ClarityDraw.text(
                                l,
                                "inter-sb",
                                8.0F,
                                0.0F,
                                0xFF000000 | ThemeColors.getTextRgb(),
                                18,
                                m,
                                i,
                                string);
                    }
                }
            }
        }
    }

    private static void drawItemTags(long l, Minecraft minecraft, float f, float g) {
        ItemTags itemTags = ItemTags.INSTANCE;
        if (itemTags != null && itemTags.isEnabled() && minecraft.level != null) {
            float h = itemTags.scale();
            NanoVG.nvgSave(l);
            NanoVG.nvgScale(l, h, h);

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof ItemEntity itemEntity
                        && !(minecraft.player.distanceTo(itemEntity) > itemTags.maxDistance())) {
                    Vec3 vec3;
                    try {
                        vec3 =
                                minecraft.gameRenderer.projectPointToScreen(
                                        new Vec3(
                                                itemEntity.getX(),
                                                itemEntity.getY() + 0.4,
                                                itemEntity.getZ()));
                    } catch (Throwable throwable) {
                        continue;
                    }

                    if (vec3 != null && !(vec3.z <= 0.0) && !(vec3.z >= 1.0)) {
                        float i = (float) ((vec3.x * 0.5 + 0.5) * f) / h;
                        float j = (float) ((1.0 - (vec3.y * 0.5 + 0.5)) * g) / h;
                        ItemStack itemStack = itemEntity.getItem();
                        String string = itemStack.getHoverName().getString();
                        if (string.length() > 16) {
                            string = string.substring(0, 16);
                        }

                        if (itemTags.showCount() && itemStack.getCount() > 1) {
                            String string2 = String.valueOf(itemStack.getCount());
                            String string1 = String.valueOf(string);
                            string = string1 + " x" + string2;
                        }

                        float k = ClarityDraw.textWidth(l, "inter-med", 6.5F, 0.0F, string);
                        if (itemTags.background()) {
                            setARGB(COL, ThemeColors.getSurfaceRgb(), 0.65F);
                            ClarityDraw.fillRRect(
                                    l, i - k / 2.0F - 3.0F, j - 5.0F, k + 6.0F, 10.0F, 2.0F, COL);
                            HudFx.panel(
                                    l,
                                    "Item Tags",
                                    i - k / 2.0F - 3.0F,
                                    j - 5.0F,
                                    k + 6.0F,
                                    10.0F,
                                    2.0F,
                                    1.0F);
                            ClarityDraw.strokeRRect(
                                    l,
                                    i - k / 2.0F - 3.0F,
                                    j - 5.0F,
                                    k + 6.0F,
                                    10.0F,
                                    2.0F,
                                    1.0F,
                                    0xFF000000 | ThemeColors.getBorderRgb());
                        }

                        setARGB(COL, ThemeColors.getTextRgb(), 0.95F);
                        ClarityDraw.text(l, "inter-med", 6.5F, 0.0F, COL, 18, i, j, string);
                    }
                }
            }

            NanoVG.nvgRestore(l);
        }
    }

    static boolean modern() {
        Object object = null;

        try {
            object = ClarityConfig.getSetting("HUD", "Design");
        } catch (Throwable throwable) {
        }

        return object == null || !"Classic".equals(String.valueOf(object));
    }

    private static void pieces(String string, HudCards.Pieces pieces, String string1) {
        Object object = null;
        Object object1 = null;
        Object object2 = null;

        try {
            object = ClarityConfig.getSetting(string, "Split Pieces");
            object1 = ClarityConfig.getSetting(string, "Piece Gap");
            object2 = ClarityConfig.getSetting(string, "Piece Width");
        } catch (Throwable throwable) {
        }

        pieces.split =
                object instanceof Boolean boolean_
                        ? boolean_
                        : "true".equalsIgnoreCase(String.valueOf(object));
        if (pieces.split) {
            pieces.gap =
                    object1 instanceof Number number
                            ? Math.max(0.0F, Math.min(16.0F, number.floatValue()))
                            : 4.0F;
        }

        pieces.fit = !"Full".equals(String.valueOf(object2));
        pieces.alignRight = string1 != null && string1.endsWith("Right");
    }

    private static HudCards.Colors cardColors() {
        return new HudCards.Colors(
                HudStyle.accent(),
                HudStyle.accent2(),
                HudStyle.text(),
                HudStyle.muted(),
                HudStyle.surface(),
                HudStyle.good(),
                HudStyle.bad(),
                HudStyle.warn());
    }

    private static HudCards.Panel cardPanel(long l) {
        float f = HudStyle.radius() / 8.0F;
        return (h, i, j, k, n, o) ->
                HudStyle.panel(l, h, i, j, k, Math.min(n * f, Math.min(j, k) * 0.5F), o);
    }

    private static NvgCanvas cardCanvas(long l) {
        NvgCanvas nvgCanvas = canvas(l);
        nvgCanvas.setFontFamily(HudStyle.fontFamily());
        return nvgCanvas;
    }

    private static NvgCanvas canvas(long l) {
        if (hudCanvas == null || hudCanvasVg != l) {
            hudCanvas = new NvgCanvas(l);
            hudCanvas.setCrisp(false);
            hudCanvas.setHudStyled(true);
            hudCanvasVg = l;
        }

        return hudCanvas;
    }

    static void icon(long l, ItemStack itemStack, float f, float g, float h) {
        canvas(l).recordStack(itemStack, null, f, g, h, 0);
    }

    public static List<NvgCanvas.Icon> icons() {
        return hudCanvas == null ? List.of() : hudCanvas.icons();
    }

    static boolean potionsVisible(Minecraft minecraft) {
        PotionHud potionHud = PotionHud.INSTANCE;
        return potionHud != null && potionHud.isEnabled() && minecraft.player != null
                ? HudLayout.isEditing()
                        || !minecraft.player.getActiveEffects().isEmpty()
                        || POTION_ANIM > 0.01F
                : false;
    }

    private static String fmtTicks(int i) {
        int j = Math.max(0, i / 20);
        if (j >= 3600) {
            int k = j / 3600;
            String string1 = String.valueOf(String.format("%02d:%02d", j / 60 % 60, j % 60));
            String string = String.valueOf(k);
            return string + ":" + string1;
        } else {
            String string3 = String.valueOf(String.format("%02d", j % 60));
            String string2 = String.valueOf(j / 60);
            return string2 + ":" + string3;
        }
    }

    private static String roman(int i) {
        String[] strings =
                new String[] {
                    "I",
                    "II",
                    "III",
                    "IV",
                    "V",
                    "VI",
                    "VII",
                    "VIII",
                    "IX",
                    "X"
                };
        return i >= 1 && i <= 10 ? strings[i - 1] : String.valueOf(i);
    }

    private static int effectImage(long l, String string) {
        Integer integer = (Integer) EFFECT_IMG.get(string);
        if (integer != null) {
            return integer;
        }

        int i = 0;

        try (InputStream inputStream =
                Minecraft.getInstance().getResourceManager().open(Identifier.parse(string))) {
            byte[] b = inputStream.readAllBytes();
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
            byteBuffer.put(b).flip();
            i = NanoVG.nvgCreateImageMem(l, 32, byteBuffer);
        } catch (Throwable throwable) {
        }

        EFFECT_IMG.put(string, i);
        return i;
    }

    private static List<HudElements.Fx> collectEffects(Minecraft minecraft, PotionHud potionHud) {
        ArrayList<HudElements.Fx> arrayList = new ArrayList<>();
        HashSet<String> hashSet = new HashSet<>();

        for (MobEffectInstance mobEffectInstance : minecraft.player.getActiveEffects()) {
            try {
                if (!potionHud.hideAmbient() || !mobEffectInstance.isAmbient()) {
                    MobEffect mobEffect = (MobEffect) mobEffectInstance.getEffect().value();
                    Identifier identifier = BuiltInRegistries.MOB_EFFECT.getKey(mobEffect);
                    String string =
                            identifier == null
                                    ? mobEffect.getDescriptionId()
                                    : identifier.toString();
                    String string5;
                    if (identifier == null) {
                        string5 = null;
                    } else {
                        String string4 = String.valueOf(identifier.getPath());
                        String string3 = String.valueOf(identifier.getNamespace());
                        string5 = string3 + ":textures/mob_effect/" + string4 + ".png";
                    }

                    String string1 = string5;
                    String string2 =
                            Component.translatable(mobEffect.getDescriptionId()).getString();
                    int i = mobEffectInstance.getDuration();
                    boolean bl = mobEffectInstance.isInfiniteDuration() || i > 1728000;
                    int j = Math.max(i, POTION_MAX.getOrDefault(string, 0));
                    POTION_MAX.put(string, j);
                    hashSet.add(string);
                    float f =
                            bl
                                    ? 1.0F
                                    : (j <= 0
                                            ? 0.0F
                                            : Math.max(0.0F, Math.min(1.0F, (float) i / j)));
                    HudElements.Fx fx =
                            new HudElements.Fx(
                                    string1 == null ? string : string1,
                                    string2,
                                    mobEffectInstance.getAmplifier() + 1,
                                    i,
                                    bl,
                                    mobEffect.getColor() & 16777215,
                                    mobEffect.isBeneficial(),
                                    f);
                    arrayList.add(fx);
                }
            } catch (Throwable throwable) {
            }
        }

        POTION_MAX.keySet().retainAll(hashSet);
        if (arrayList.isEmpty() && HudLayout.isEditing()) {
            arrayList.add(
                    new HudElements.Fx("minecraft:textures/mob_effect/speed.png", "Speed", 2, 1800, false, 3402751, true, 0.75F));
            arrayList.add(
                    new HudElements.Fx("minecraft:textures/mob_effect/strength.png", "Strength", 1, 900, false, 16762624, true, 0.4F));
            arrayList.add(
                    new HudElements.Fx("minecraft:textures/mob_effect/poison.png", "Poison", 1, 160, false, 8889187, false, 0.12F));
        }

        switch (potionHud.sort()) {
            case "Name":
                arrayList.sort(Comparator.comparing(fx1 -> fx1.name));
                break;
            case "Type":
                arrayList.sort(
                        Comparator.<HudElements.Fx, Boolean>comparing(fx1 -> !fx1.good)
                                .thenComparing(fx1 -> fx1.name));
                break;
            default:
                arrayList.sort(
                        Comparator.<HudElements.Fx, Boolean>comparing(fx1 -> fx1.infinite)
                                .thenComparingInt(fx1 -> fx1.ticks));
        }

        int k = potionHud.maxShown();
        if (arrayList.size() > k) {
            arrayList = new ArrayList<>(arrayList.subList(0, k));
        }

        return arrayList;
    }

    private static void drawPotions(long l, Minecraft minecraft, float f, float g) {
        PotionHud potionHud = PotionHud.INSTANCE;
        if (potionHud != null && potionHud.isEnabled() && minecraft.player != null) {
            List<HudElements.Fx> list = collectEffects(minecraft, potionHud);
            POTION_ANIM = POTION_ANIM + ((list.isEmpty() ? 0.0F : 1.0F) - POTION_ANIM) * 0.18F;
            if (!(POTION_ANIM < 0.01F) && !list.isEmpty()) {
                float h = POTION_ANIM;
                if (HudStyle.islands()) {
                    IslandsHud.effects(l, potionHud, list, h, f, g);
                } else if (modern() && !"Compact".equals(potionHud.layout())) {
                    long bi = System.currentTimeMillis();
                    HudCards.EffectOpts effectOpts = new HudCards.EffectOpts();
                    effectOpts.icons = potionHud.showIcons();
                    effectOpts.showLevel = potionHud.showLevel();
                    effectOpts.roman = potionHud.romanLevel();
                    effectOpts.bar = potionHud.showBar();
                    effectOpts.blink = potionHud.blink();
                    effectOpts.typeTint = potionHud.typeTint();
                    effectOpts.nameColor = potionHud.nameColor();
                    effectOpts.timeColor = potionHud.timeColor();
                    effectOpts.barColor = potionHud.barColor();
                    effectOpts.minWidth = potionHud.width();
                    effectOpts.rowHeight = potionHud.rowHeight();
                    effectOpts.iconSize = potionHud.iconSize();
                    effectOpts.textSize = potionHud.textSize();
                    effectOpts.padding = potionHud.padding();
                    pieces("Potion HUD", effectOpts, potionHud.anchor());
                    ArrayList<HudCards.Effect> arrayList = new ArrayList<>();

                    for (HudElements.Fx fx2 : (Iterable<HudElements.Fx>) list) {
                        HudElements.Fx fx3 = fx2;
                        int bm = brighten(fx2.rgb);
                        HudCards.Picture picture =
                                potionHud.showIcons()
                                        ? (cd, ce, cf, cg) ->
                                                drawEffectIcon(l, fx3, cd, ce, cf, bm, cg)
                                        : null;
                        arrayList.add(
                                new HudCards.Effect(
                                        fx2.name,
                                        Math.max(0, fx2.amp - 1),
                                        fx2.time,
                                        fx2.infinite ? 1.0F : fx2.frac,
                                        bm,
                                        fx2.good,
                                        !fx2.infinite && fx2.ticks < 200,
                                        picture));
                    }

                    NvgCanvas nvgCanvas = cardCanvas(l);
                    float[] bj = HudCards.effectsSize(nvgCanvas, arrayList, effectOpts);
                    float[] bk =
                            HudStyle.place(
                                    l,
                                    "Potion HUD",
                                    potionHud.anchor(),
                                    potionHud.offsetX(),
                                    potionHud.offsetY(),
                                    bj[0],
                                    bj[1],
                                    f,
                                    g);
                    HudCards.effects(
                            nvgCanvas,
                            cardPanel(l),
                            cardColors(),
                            arrayList,
                            bk[0],
                            bk[1],
                            h,
                            0.5F + 0.5F * (float) Math.cos(bi / 160.0),
                            effectOpts);
                } else {
                    boolean bl = "Compact".equals(potionHud.layout());
                    boolean bl1 = potionHud.showBar() && !bl;
                    boolean bl2 = potionHud.showIcons();
                    int i = HudStyle.text();
                    int j = HudStyle.muted();
                    int k = HudStyle.track();
                    int m = HudStyle.accent();
                    float n = potionHud.padding();
                    float o = bl2 ? potionHud.iconSize() : 0.0F;
                    float p = potionHud.textSize();
                    float q = Math.max(7.0F, p - 1.0F);
                    float r =
                            Math.max(
                                    bl ? Math.max(o, q) + 4.0F : potionHud.rowHeight(),
                                    Math.max(o, p) + (bl1 ? 6.0F : 2.0F));
                    float s = 3.0F;
                    String string = HudStyle.fontBold();
                    String string1 = HudStyle.fontMedium();
                    long t = System.currentTimeMillis();
                    float u;
                    float v;
                    if (bl) {
                        float w = 0.0F;

                        for (HudElements.Fx fx : (Iterable<HudElements.Fx>) list) {
                            float by = bl2 ? o + 4.0F : 0.0F;
                            String string5 = String.valueOf(fx.name);
                            w +=
                                    by
                                            + HudStyle.numberWidth(
                                                    l,
                                                    string1,
                                                    q,
                                                    0.0F,
                                                    "effect." + string5,
                                                    true,
                                                    fx.time)
                                            + 12.0F;
                        }

                        u = n * 2.0F + w - 12.0F;
                        v = n * 2.0F + r;
                    } else {
                        u = potionHud.width();
                        v = n * 2.0F + list.size() * r + (list.size() - 1) * 3.0F;
                    }

                    float[] bn =
                            HudStyle.place(
                                    l,
                                    "Potion HUD",
                                    potionHud.anchor(),
                                    potionHud.offsetX(),
                                    potionHud.offsetY(),
                                    u,
                                    v,
                                    f,
                                    g);
                    float bo = bn[0];
                    float bp = bn[1];
                    HudStyle.panel(l, bo, bp, u, v, HudStyle.radius(), h);
                    float x = bo + n;
                    float y = bp + n;

                    for (HudElements.Fx fx1 : (Iterable<HudElements.Fx>) list) {
                        int z = brighten(fx1.rgb);
                        boolean bl3 = !fx1.infinite && fx1.ticks < 200;
                        float ba =
                                h
                                        * (bl3 && potionHud.blink()
                                                ? 0.55F + 0.45F * (float) Math.cos(t / 160.0)
                                                : 1.0F);

                        int bb =
                                switch (potionHud.timeColor()) {
                                    case "Effect Color" ->
                                            z;
                                    case "Text" ->
                                            i;
                                    default -> bl3 ? z : j;
                                };
                        if (bl) {
                            float bs = y + (r - o) * 0.5F;
                            float bu = x;
                            if (bl2) {
                                drawEffectIcon(l, fx1, x, bs, o, z, ba);
                                bu += o + 4.0F;
                            }
                            int bv =
                                    switch (potionHud.timeColor()) {
                                        case "Effect Color" ->
                                                z;
                                        case "Text" ->
                                                i;
                                        default -> bl3 ? z : i;
                                    };
                            int bz = tintA(bv, ba);
                            float ca = y + r * 0.5F + 0.5F;
                            String string6 = String.valueOf(fx1.name);
                            x =
                                    HudStyle.drawNumber(
                                                    l,
                                                    string1,
                                                    q,
                                                    0.0F,
                                                    bz,
                                                    17,
                                                    bu,
                                                    ca,
                                                    "effect." + string6,
                                                    true,
                                                    fx1.time)
                                            + 12.0F;
                        } else {
                            if (potionHud.typeTint()) {
                                int bq = fx1.good ? HudStyle.good() : HudStyle.bad();
                                ClarityDraw.fillRRect(
                                        l,
                                        bo + 2.0F,
                                        y + 2.0F,
                                        2.0F,
                                        r - 4.0F,
                                        1.0F,
                                        tintA(bq, 0.85F * h));
                            }

                            float br = y + (r - o) * 0.5F - (bl1 ? 2.0F : 0.0F);
                            float bt = x;
                            if (bl2) {
                                drawEffectIcon(l, fx1, x, br, o, z, ba);
                                bt += o + 8.0F;
                            }

                            float bc = bo + u - n;
                            float bd =
                                    (bl2 ? br + o * 0.5F : y + r * 0.5F - (bl1 ? 2.0F : 0.0F))
                                            + 0.5F;
                            String string11;
                            if (fx1.amp > 1 && potionHud.showLevel()) {
                                String string7 =
                                        String.valueOf(
                                                potionHud.romanLevel()
                                                        ? roman(fx1.amp)
                                                        : String.valueOf(fx1.amp));
                                string11 = " " + string7;
                            } else {
                                string11 = "";
                            }

                            String string2 = string11;
                            string11 = fx1.name;
                            String string9 = String.valueOf(string2);
                            String string8 = String.valueOf(string11);
                            String string3 = string8 + string9;
                            String string10 = String.valueOf(fx1.name);
                            String string4 = "effect." + string10;
                            float be =
                                    HudStyle.numberWidth(
                                            l, string1, q, 0.0F, string4, true, fx1.time);
                            string3 =
                                    HudStyle.ellipsize(l, string, p, string3, bc - bt - be - 8.0F);

                            int bf =
                                    switch (potionHud.nameColor()) {
                                        case "Effect Color" ->
                                                z;
                                        case "Accent" ->
                                                m;
                                        default -> i;
                                    };
                            HudStyle.drawText(
                                    l, string, p, 0.0F, tintA(bf, ba), 17, bt, bd, string3);
                            HudStyle.drawNumber(
                                    l,
                                    string1,
                                    q,
                                    0.0F,
                                    tintA(bb, ba),
                                    20,
                                    bc,
                                    bd,
                                    string4,
                                    true,
                                    fx1.time);
                            if (bl1) {
                                float bw = y + r - 4.0F;
                                float bx = bc - bt;
                                float bg = 2.5F;
                                int bh = "Accent".equals(potionHud.barColor()) ? m : z;
                                ClarityDraw.fillRRect(
                                        l, bt, bw, bx, bg, bg * 0.5F, tintA(k, 0.8F * h));
                                if (fx1.frac > 0.001F) {
                                    ClarityDraw.fillRRect(
                                            l,
                                            bt,
                                            bw,
                                            Math.max(bg, bx * fx1.frac),
                                            bg,
                                            bg * 0.5F,
                                            tintA(bh, ba));
                                }
                            }

                            y += r + 3.0F;
                        }
                    }
                }
            }
        } else {
            POTION_ANIM = 0.0F;
        }
    }

    static void drawEffectIcon(
            long l, HudElements.Fx fx, float f, float g, float h, int i, float j) {
        int k = fx.key.endsWith(".png") ? effectImage(l, fx.key) : 0;
        if (k > 0) {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(l, f, g, h, h, 0.0F, k, j, nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRect(l, f, g, h, h);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        } else {
            ClarityDraw.fillRRect(l, f, g, h, h, h * 0.5F, tintA(i, 0.25F * j));
            ClarityDraw.strokeRRect(l, f, g, h, h, h * 0.5F, 1.0F, tintA(i, j));
            String string = fx.name.isEmpty() ? "?" : fx.name.substring(0, 1);
            ClarityDraw.text(
                    l,
                    "inter-sb",
                    h * 0.55F,
                    0.0F,
                    tintA(i, j),
                    18,
                    f + h * 0.5F,
                    g + h * 0.5F + 0.5F,
                    string);
        }
    }

    static int brighten(int i) {
        int j = i >> 16 & 0xFF;
        int k = i >> 8 & 0xFF;
        int l = i & 0xFF;
        int m = Math.max(j, Math.max(k, l));
        if (m < 150 && m > 0) {
            float f = 150.0F / m;
            j = Math.min(255, Math.round(j * f));
            k = Math.min(255, Math.round(k * f));
            l = Math.min(255, Math.round(l * f));
        }

        return j << 16 | k << 8 | l;
    }

    private static String potionEllipsize(long l, String string, float f, float g) {
        if (g <= 0.0F) {
            return "";
        }

        if (ClarityDraw.textWidth(l, "inter-sb", f, 0.0F, string) <= g) {
            return string;
        }

        String string1 = "…";

        int i;
        for (i = string.length(); i > 0; i--) {
            String string7 = "inter-sb";
            String string8 = string.substring(0, i);
            String string3 = String.valueOf(string1);
            String string2 = String.valueOf(string8);
            if (!(ClarityDraw.textWidth(l, string7, f, 0.0F, string2 + string3) > g)) {
                break;
            }
        }

        String string6 = string.substring(0, Math.max(0, i));
        String string5 = String.valueOf(string1);
        String string4 = String.valueOf(string6);
        return string4 + string5;
    }

    static boolean armorVisible(Minecraft minecraft) {
        ArmorHud armorHud = ArmorHud.INSTANCE;
        if (armorHud != null && armorHud.isEnabled() && minecraft.player != null) {
            if (!HudLayout.isEditing() && !(ARMOR_ANIM > 0.01F)) {
                for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
                    if (!minecraft.player.getItemBySlot(equipmentSlot).isEmpty()) {
                        return true;
                    }
                }

                return armorHud.showOffhand() && !minecraft.player.getOffhandItem().isEmpty()
                        ? true
                        : armorHud.showMainhand() && !minecraft.player.getMainHandItem().isEmpty();
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    private static List<HudElements.ArmorPiece> collectArmor(Minecraft minecraft, ArmorHud armorHud) {
        ArrayList<HudElements.ArmorPiece> arrayList = new ArrayList<>();
        boolean bl = "Reverse".equals(armorHud.order());
        EquipmentSlot[] equipmentSlots = ARMOR_SLOTS;
        int i = equipmentSlots.length;

        for (int j = 0; j < i; j++) {
            EquipmentSlot equipmentSlot = equipmentSlots[bl ? i - 1 - j : j];
            ItemStack itemStack = minecraft.player.getItemBySlot(equipmentSlot);
            if ((!itemStack.isEmpty() || !armorHud.hideEmpty() || HudLayout.isEditing())
                    && (itemStack.isEmpty()
                            || !armorHud.hideFullDura()
                            || !itemStack.isDamageableItem()
                            || itemStack.getDamageValue() != 0
                            || HudLayout.isEditing())) {
                List<String[]> list =
                        armorHud.showEnchants() && !itemStack.isEmpty()
                                ? collectEnchants(itemStack, armorHud.maxEnchants())
                                : List.of();
                arrayList.add(new HudElements.ArmorPiece(itemStack, list, arrayList.size()));
            }
        }

        if (armorHud.showMainhand()) {
            ItemStack itemStack1 = minecraft.player.getMainHandItem();
            if (!itemStack1.isEmpty() || !armorHud.hideEmpty() || HudLayout.isEditing()) {
                List<String[]> list1 =
                        armorHud.showEnchants() && !itemStack1.isEmpty()
                                ? collectEnchants(itemStack1, armorHud.maxEnchants())
                                : List.of();
                arrayList.add(new HudElements.ArmorPiece(itemStack1, list1, arrayList.size()));
            }
        }

        if (armorHud.showOffhand()) {
            ItemStack itemStack2 = minecraft.player.getOffhandItem();
            if (!itemStack2.isEmpty() || !armorHud.hideEmpty() || HudLayout.isEditing()) {
                List<String[]> list2 =
                        armorHud.showEnchants() && !itemStack2.isEmpty()
                                ? collectEnchants(itemStack2, armorHud.maxEnchants())
                                : List.of();
                arrayList.add(new HudElements.ArmorPiece(itemStack2, list2, arrayList.size()));
            }
        }

        if (arrayList.isEmpty() && HudLayout.isEditing()) {
            for (int k = 0; k < 4; k++) {
                arrayList.add(new HudElements.ArmorPiece(ItemStack.EMPTY, List.of(), k));
            }
        }

        return arrayList;
    }

    private static List<String[]> collectEnchants(ItemStack itemStack, int i) {
        ArrayList<String[]> arrayList = new ArrayList<>();

        try {
            ItemEnchantments itemEnchantments =
                    (ItemEnchantments) itemStack.get(DataComponents.ENCHANTMENTS);
            if (itemEnchantments == null || itemEnchantments.isEmpty()) {
                itemEnchantments =
                        (ItemEnchantments) itemStack.get(DataComponents.STORED_ENCHANTMENTS);
            }

            if (itemEnchantments == null || itemEnchantments.isEmpty()) {
                return arrayList;
            }

            for (var entry : itemEnchantments.entrySet()) {
                if (arrayList.size() >= i) {
                    break;
                }

                Holder holder = (Holder) entry.getKey();
                int j = entry.getIntValue();
                String string = ((Enchantment) holder.value()).description().getString();
                boolean bl = string.toLowerCase(Locale.ROOT).startsWith("curse");
                int k = 1;

                try {
                    k = ((Enchantment) holder.value()).getMaxLevel();
                } catch (Throwable throwable) {
                }

                String[] strings = new String[2];
                String string3 = abbreviateEnch(string);
                String string2 = String.valueOf(k <= 1 && j <= 1 ? "" : String.valueOf(j));
                String string1 = String.valueOf(string3);
                strings[0] = string1 + string2;
                strings[1] = bl ? "c" : null;
                arrayList.add(strings);
            }
        } catch (Throwable throwable1) {
        }

        return arrayList;
    }

    private static String abbreviateEnch(String string) {
        String string1 = string.replaceFirst("(?i)^curse of ", "").trim();
        String[] strings = string1.split("\\s+");
        if (strings.length >= 2) {
            String string2 = strings[0].length() >= 2 ? strings[0].substring(0, 2) : strings[0];
            String string4 =
                    String.valueOf(Character.toUpperCase(strings[strings.length - 1].charAt(0)));
            String string3 = String.valueOf(string2);
            return string3 + string4;
        } else {
            return string1.length() <= 3 ? string1 : string1.substring(0, 3);
        }
    }

    private static int durabilityRgb(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return Chroma.hsv(f * 0.33F, 0.62F, 0.98F);
    }

    private static void drawArmor(long l, Minecraft minecraft, float f, float g) {
        ArmorHud armorHud = ArmorHud.INSTANCE;
        if (armorHud != null && armorHud.isEnabled() && minecraft.player != null) {
            List<HudElements.ArmorPiece> list = collectArmor(minecraft, armorHud);
            ARMOR_ANIM = ARMOR_ANIM + ((list.isEmpty() ? 0.0F : 1.0F) - ARMOR_ANIM) * 0.18F;
            if (!(ARMOR_ANIM < 0.01F) && !list.isEmpty()) {
                float h = ARMOR_ANIM;
                if (HudStyle.islands()) {
                    IslandsHud.armor(l, armorHud, list, h, f, g);
                } else if (modern() && "Horizontal".equals(armorHud.layout())) {
                    HudCards.ArmorOpts armorOpts = new HudCards.ArmorOpts();
                    armorOpts.showCount = armorHud.showCount();
                    armorOpts.durability = armorHud.durability();
                    armorOpts.position = armorHud.durabilityPos();
                    armorOpts.blinkLow = armorHud.blinkLow();
                    armorOpts.lowAt = armorHud.lowThreshold() / 100.0F;
                    armorOpts.enchants = armorHud.showEnchants();
                    armorOpts.barColor = armorHud.barColor();
                    armorOpts.textColor = armorHud.textColor();
                    armorOpts.iconSize = armorHud.iconSize();
                    armorOpts.spacing = armorHud.spacing();
                    armorOpts.padding = armorHud.padding();
                    armorOpts.textSize = armorHud.textSize();
                    armorOpts.ringWidth = armorHud.barHeight();
                    pieces("Armor HUD", armorOpts, armorHud.anchor());
                    ArrayList<HudCards.Slot> arrayList = new ArrayList<>();

                    for (HudElements.ArmorPiece armorPiece3 :
                            (Iterable<HudElements.ArmorPiece>) list) {
                        HudElements.ArmorPiece armorPiece4 = armorPiece3;
                        HudCards.Picture picture =
                                armorPiece4.stack.isEmpty()
                                        ? null
                                        : (bu, bv, bw, bx) ->
                                                canvas(l)
                                                        .recordStack(
                                                                armorPiece4.stack,
                                                                null,
                                                                bu,
                                                                bv,
                                                                bw,
                                                                0);
                        String string11;
                        if (armorPiece4.stack.getCount() > 1) {
                            String string6 = String.valueOf(armorPiece4.stack.getCount());
                            string11 = "x" + string6;
                        } else {
                            string11 = "";
                        }

                        String string10 = string11;
                        ArrayList<String> arrayList1 = new ArrayList<>();

                        for (String[] strings : armorPiece3.enchants) {
                            arrayList1.add(strings[0]);
                        }

                        float br = armorPiece3.durability;
                        boolean bl9 = armorPiece3.damageable && !armorPiece3.stack.isEmpty();
                        int bs = armorPiece3.leftPoints;
                        String string8 = String.valueOf(armorPiece3.maxPoints);
                        String string7 = String.valueOf(bs);
                        arrayList.add(
                                new HudCards.Slot(
                                        picture,
                                        br,
                                        bl9,
                                        string10,
                                        string7 + "/" + string8,
                                        arrayList1,
                                        armorPiece3.key));
                    }

                    NvgCanvas nvgCanvas = cardCanvas(l);
                    float[] bj = HudCards.armorSize(nvgCanvas, arrayList, armorOpts);
                    float[] bk =
                            HudStyle.place(
                                    l,
                                    "Armor HUD",
                                    armorHud.anchor(),
                                    armorHud.offsetX(),
                                    armorHud.offsetY(),
                                    bj[0],
                                    bj[1],
                                    f,
                                    g);
                    HudCards.armor(
                            nvgCanvas,
                            cardPanel(l),
                            cardColors(),
                            arrayList,
                            bk[0],
                            bk[1],
                            h,
                            0.5F + 0.5F * (float) Math.cos(System.currentTimeMillis() / 160.0),
                            armorOpts);
                } else {
                    String string = armorHud.layout();
                    boolean bl = "Horizontal".equals(string);
                    boolean bl1 = "Vertical".equals(string);
                    boolean bl2 = "Grid".equals(string);
                    String string1 = armorHud.durability();
                    String string2 = armorHud.durabilityPos();
                    boolean bl3 = "Bar".equals(string1);
                    boolean bl4 = "Number".equals(string1) || "Percent".equals(string1);
                    boolean bl5 = "Overlay".equals(string2);
                    boolean bl6 = "Right".equals(string2) && !bl5;
                    boolean bl7 = "Top".equals(string2) && !bl5;
                    boolean bl8 = armorHud.showEnchants();
                    int i = HudStyle.text();
                    int j = HudStyle.muted();
                    int k = HudStyle.track();
                    int m = HudStyle.accent();
                    float n = armorHud.padding();
                    float o = armorHud.iconSize();
                    float p = armorHud.textSize();
                    float q = Math.max(5.0F, p * 0.82F);
                    float r = armorHud.barHeight();
                    float s = armorHud.spacing();
                    String string3 = HudStyle.fontMedium();
                    String string4 = HudStyle.fontBold();
                    long t = System.currentTimeMillis();
                    float u = q * 1.05F;
                    int v = 0;
                    if (bl8) {
                        for (HudElements.ArmorPiece armorPiece :
                                (Iterable<HudElements.ArmorPiece>) list) {
                            v = Math.max(v, armorPiece.enchants.size());
                        }
                    }

                    float bm = v * u + (v > 0 ? 2.0F : 0.0F);
                    float bn = 0.0F;
                    if (bl4 && bl6) {
                        for (HudElements.ArmorPiece armorPiece1 :
                                (Iterable<HudElements.ArmorPiece>) list) {
                            if (armorPiece1.damageable) {
                                String string5 = durabilityLabel(armorPiece1, string1);
                                String string9 = String.valueOf(armorPiece1.key);
                                bn =
                                        Math.max(
                                                bn,
                                                HudStyle.numberWidth(
                                                        l,
                                                        string3,
                                                        p,
                                                        0.0F,
                                                        "armor." + string9,
                                                        true,
                                                        string5));
                            }
                        }
                    }

                    float bo = bm + (bl4 && bl7 ? p + 2.0F : 0.0F);
                    float bp =
                            (bl3 && !bl5 ? r + 2.0F : 0.0F)
                                    + (bl4 && !bl5 && !bl6 && !bl7 ? p + 2.0F : 0.0F);
                    float bq = o + (bl6 ? bn + 4.0F : 0.0F);
                    float w = bo + o + bp;
                    int x;
                    int y;
                    if (bl) {
                        x = list.size();
                        y = 1;
                    } else if (bl1) {
                        x = 1;
                        y = list.size();
                    } else {
                        x = Math.min(2, list.size());
                        y = (list.size() + x - 1) / x;
                    }

                    float z = n * 2.0F + x * bq + (x - 1) * s;
                    float ba = n * 2.0F + y * w + (y - 1) * s;
                    float[] bb =
                            HudStyle.place(
                                    l,
                                    "Armor HUD",
                                    armorHud.anchor(),
                                    armorHud.offsetX(),
                                    armorHud.offsetY(),
                                    z,
                                    ba,
                                    f,
                                    g);
                    float bc = bb[0];
                    float bd = bb[1];
                    HudStyle.panel(l, bc, bd, z, ba, HudStyle.radius(), h);

                    for (int be = 0; be < list.size(); be++) {
                        HudElements.ArmorPiece armorPiece2 = (HudElements.ArmorPiece) list.get(be);
                        int bf = be % x;
                        int bg = be / x;
                        float bh = bc + n + bf * (bq + s);
                        float bi = bd + n + bg * (w + s);
                        drawArmorCell(
                                l,
                                armorPiece2,
                                armorHud,
                                bh,
                                bi,
                                o,
                                bq,
                                w,
                                h,
                                i,
                                j,
                                k,
                                m,
                                string3,
                                string4,
                                bl3,
                                bl4,
                                bl5,
                                bl6,
                                bl7,
                                bo,
                                bm,
                                u,
                                q,
                                p,
                                r,
                                string1,
                                t);
                    }
                }
            }
        } else {
            ARMOR_ANIM = 0.0F;
        }
    }

    private static void drawArmorCell(
            long l,
            HudElements.ArmorPiece armorPiece,
            ArmorHud armorHud,
            float f,
            float g,
            float h,
            float i,
            float bt,
            float j,
            int k,
            int bu,
            int m,
            int n,
            String string,
            String string1,
            boolean bl,
            boolean bl1,
            boolean bl2,
            boolean bl3,
            boolean bl4,
            float o,
            float p,
            float q,
            float r,
            float s,
            float t,
            String string2,
            long u) {
        float v = j;
        boolean bl5 =
                armorPiece.damageable && armorPiece.durability * 100.0F <= armorHud.lowThreshold();
        if (bl5 && armorHud.blinkLow()) {
            v *= 0.55F + 0.45F * (float) Math.cos(u / 160.0);
        }

        float w = g + o;
        float x = f + (bl3 ? 0.0F : (i - h) * 0.5F);
        int y = HudStyle.mix(m, n, 0.05F);
        ClarityDraw.fillRRect(l, x, w, h, h, Math.min(4.0F, h * 0.15F), tintA(y, 0.35F * j));
        if (!armorPiece.stack.isEmpty()) {
            canvas(l).recordStack(armorPiece.stack, null, x, w, h, 0);
            if (armorHud.showCount() && armorPiece.stack.getCount() > 1) {
                String string3 = String.valueOf(armorPiece.stack.getCount());
                String string5 = String.valueOf(armorPiece.key);
                String string4 = "armor.count." + string5;
                float z = Math.max(6.0F, h * 0.4F);
                float ba = x + h - 1.0F;
                float bb = w + h - 1.0F;
                HudStyle.drawNumber(
                        l,
                        string1,
                        z,
                        0.0F,
                        tintA(0, 0.7F * v),
                        36,
                        ba + 0.6F,
                        bb + 0.6F,
                        string4,
                        true,
                        string3);
                HudStyle.drawNumber(
                        l,
                        string1,
                        z,
                        0.0F,
                        tintA(16777215, v),
                        36,
                        ba,
                        bb,
                        string4,
                        true,
                        string3);
            }
        }

        for (int bd = 0; bd < armorPiece.enchants.size(); bd++) {
            String[] strings = (String[]) armorPiece.enchants.get(bd);
            float bg = w - 1.0F - bd * q;
            int bi = strings[1] != null ? 16733525 : HudStyle.mix(13215999, k, 0.25F);
            HudStyle.drawText(l, string, r, 0.0F, tintA(bi, v), 34, x + h * 0.5F, bg, strings[0]);
        }

        if (!armorPiece.stack.isEmpty() && armorPiece.damageable) {
            int be =
                    switch (armorHud.barColor()) {
                        case "Accent" ->
                                n;
                        case "Custom" ->
                                n;
                        default -> durabilityRgb(armorPiece.durability);
                    };

            int bf =
                    switch (armorHud.textColor()) {
                        case "Accent" ->
                                n;
                        case "Bar Color" ->
                                be;
                        default -> k;
                    };
            if (bl) {
                float bh;
                float bj;
                float bk;
                if (bl2) {
                    bk = x + 1.0F;
                    bh = h - 2.0F;
                    bj = w + h - t - 1.0F;
                } else {
                    bk = x;
                    bh = h;
                    bj = w + h + 2.0F;
                }

                ClarityDraw.fillRRect(l, bk, bj, bh, t, t * 0.5F, tintA(m, 0.7F * j));
                if (armorPiece.durability > 0.001F) {
                    ClarityDraw.fillRRect(
                            l,
                            bk,
                            bj,
                            Math.max(t, bh * armorPiece.durability),
                            t,
                            t * 0.5F,
                            tintA(be, v));
                }
            }

            if (bl1) {
                String string7 = durabilityLabel(armorPiece, string2);
                String string6 = String.valueOf(armorPiece.key);
                String string8 = "armor." + string6;
                if (bl2) {
                    float bm = x + h * 0.5F;
                    float bc = w + h - 1.0F;
                    byte b = 34;
                    HudStyle.drawNumber(
                            l,
                            string1,
                            s,
                            0.0F,
                            tintA(0, 0.75F * v),
                            b,
                            bm + 0.6F,
                            bc + 0.6F,
                            string8,
                            true,
                            string7);
                    HudStyle.drawNumber(
                            l, string1, s, 0.0F, tintA(bf, v), b, bm, bc, string8, true, string7);
                } else if (bl3) {
                    float bn = x + h + 4.0F;
                    float bq = w + h * 0.5F + 0.5F;
                    byte c = 17;
                    HudStyle.drawNumber(
                            l, string, s, 0.0F, tintA(bf, v), c, bn, bq, string8, true, string7);
                } else if (bl4) {
                    float bo = x + h * 0.5F;
                    float br = w - p - 2.0F;
                    byte d = 34;
                    HudStyle.drawNumber(
                            l, string, s, 0.0F, tintA(bf, v), d, bo, br, string8, true, string7);
                } else {
                    float bp = x + h * 0.5F;
                    float bs = w + h + (bl ? t + 3.0F : 2.0F);
                    byte e = 10;
                    HudStyle.drawNumber(
                            l, string, s, 0.0F, tintA(bf, v), e, bp, bs, string8, true, string7);
                }
            }
        }
    }

    private static String durabilityLabel(HudElements.ArmorPiece armorPiece, String string) {
        if (!armorPiece.damageable) {
            return "";
        }

        return switch (string) {
            case "Percent" -> {
                String string1 = String.valueOf(Math.round(armorPiece.durability * 100.0F));
                yield string1 + "%";
            }
            case "Number" -> {
                int i = armorPiece.leftPoints;
                String string3 = String.valueOf(armorPiece.maxPoints);
                String string2 = String.valueOf(i);
                yield string2 + "/" + string3;
            }
            default -> "";
        };
    }

    private static void drawInfo(long l, Minecraft minecraft) {
        HUD hUD = HUD.INSTANCE;
        if (hUD != null && hUD.showInfo()) {
            boolean bl = hUD.labels();
            ArrayList<String[]> arrayList = new ArrayList<>();
            if (hUD.fps()) {
                arrayList.add(new String[] {"FPS", String.valueOf(minecraft.getFps())});
            }

            if (hUD.ping()) {
                String[] strings2 = new String[] {"Ping", null};
                String string5 = String.valueOf(ping(minecraft));
                strings2[1] = string5 + "ms";
                arrayList.add(strings2);
            }

            if (hUD.coords()) {
                String string6 = String.valueOf(hUD.coordsDecimals());
                String string = "%." + string6 + "f";
                String[] strings1 = new String[] {"XYZ", null};
                Locale locale = Locale.ROOT;
                String string9 = String.valueOf(string);
                String string8 = String.valueOf(string);
                String string7 = String.valueOf(string);
                strings1[1] =
                        String.format(
                                locale,
                                string7 + " " + string8 + " " + string9,
                                minecraft.player.getX(),
                                minecraft.player.getY(),
                                minecraft.player.getZ());
                arrayList.add(strings1);
            }

            if (hUD.clock()) {
                LocalTime localTime = LocalTime.now();
                String string1 =
                        hUD.clock24()
                                ? String.format(
                                        "%02d:%02d", localTime.getHour(), localTime.getMinute())
                                : String.format(
                                        "%d:%02d %s",
                                        (localTime.getHour() + 11) % 12 + 1,
                                        localTime.getMinute(),
                                        localTime.getHour() < 12 ? "AM" : "PM");
                arrayList.add(new String[] {"Time", string1});
            }

            String string12 = hUD.watermarkText();
            boolean bl3 = hUD.watermark() && string12 != null && !string12.isBlank();
            if (bl3 || !arrayList.isEmpty()) {
                if (HudStyle.islands()) {
                    IslandsHud.info(l, minecraft, hUD, bl3 ? string12 : "", arrayList);
                } else if (modern()) {
                    NvgCanvas nvgCanvas = cardCanvas(l);
                    HudCards.InfoOpts infoOpts = new HudCards.InfoOpts();
                    infoOpts.labels = bl;
                    infoOpts.separators = hUD.separators();
                    infoOpts.labelColor = hUD.labelColor();
                    infoOpts.valueColor = hUD.valueColor();
                    infoOpts.brandColor = hUD.watermarkColor();
                    infoOpts.textSize = hUD.infoTextSize();
                    infoOpts.height = hUD.infoHeight();
                    infoOpts.padding = hUD.infoPadding();
                    infoOpts.gap = hUD.itemGap();
                    pieces("HUD", infoOpts, null);
                    HudCards.Info info = new HudCards.Info(bl3 ? string12 : "", arrayList);
                    float y = HudCards.infoWidth(nvgCanvas, info, infoOpts);
                    float ba = hUD.x();
                    float bc = hUD.y();
                    HudStyle.pivot(l, ba, bc, hUD.infoScale());
                    HudStyle.report("HUD", ba, bc, y, HudCards.infoHeight(infoOpts));
                    HudCards.info(
                            nvgCanvas, cardPanel(l), cardColors(), info, ba, bc, 1.0F, infoOpts);
                } else {
                    int i = HudStyle.accent();
                    int j = HudStyle.text();
                    int k = HudStyle.muted();

                    int m =
                            switch (hUD.labelColor()) {
                                case "Accent" ->
                                        i;
                                case "Secondary" ->
                                        k;
                                default -> j;
                            };

                    int z =
                            switch (hUD.valueColor()) {
                                case "Text" ->
                                        j;
                                case "Accent" ->
                                        i;
                                default -> k;
                            };
                    float bb = hUD.infoTextSize();
                    float bd = bb + 1.0F;
                    float f = bl ? 4.0F : 0.0F;
                    float g = hUD.itemGap();
                    float h = hUD.infoPadding();
                    float n = Math.max(hUD.infoHeight(), bd + 4.0F);
                    String string2 = HudStyle.fontBold();
                    String string3 = HudStyle.fontMedium();
                    float o = bl3 ? HudStyle.textWidth(l, string2, bd, 0.0F, string12) : 0.0F;
                    float[] p = new float[arrayList.size()];
                    float[] q = new float[arrayList.size()];

                    for (int r = 0; r < arrayList.size(); r++) {
                        p[r] =
                                bl
                                        ? HudStyle.textWidth(
                                                l,
                                                string3,
                                                bb,
                                                0.0F,
                                                ((String[]) arrayList.get(r))[0])
                                        : 0.0F;
                        String string10 = String.valueOf(((String[]) arrayList.get(r))[0]);
                        q[r] =
                                HudStyle.numberWidth(
                                        l,
                                        string3,
                                        bb,
                                        0.0F,
                                        "info." + string10,
                                        false,
                                        ((String[]) arrayList.get(r))[1]);
                    }

                    LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();
                    if (bl3) {
                        linkedHashSet.add("wm");
                    }

                    for (String[] strings : (Iterable<String[]>) arrayList) {
                        linkedHashSet.add(strings[0]);
                    }

                    LinkedHashSet<String> linkedHashSet1 = new LinkedHashSet<>(HUD_ANIM.keySet());
                    linkedHashSet1.addAll(linkedHashSet);

                    for (String string4 : (Iterable<String>) linkedHashSet1) {
                        boolean bl1 = linkedHashSet.contains(string4);
                        float s = HUD_ANIM.getOrDefault(string4, 0.0F);
                        float t = s + ((bl1 ? 1.0F : 0.0F) - s) * 0.12F;
                        if (!bl1 && t < 0.01F) {
                            HUD_ANIM.remove(string4);
                        } else {
                            HUD_ANIM.put(string4, t);
                        }
                    }

                    float be = bl3 ? HUD_ANIM.getOrDefault("wm", 0.0F) : 0.0F;
                    float bf = 0.0F;
                    int bg = 0;
                    if (bl3 && be > 0.005F) {
                        bf += o * be;
                        bg++;
                    }

                    for (int bh = 0; bh < arrayList.size(); bh++) {
                        float bj = HUD_ANIM.getOrDefault(((String[]) arrayList.get(bh))[0], 0.0F);
                        if (bj > 0.005F) {
                            bf += (p[bh] + f + q[bh]) * bj;
                            bg++;
                        }
                    }

                    float bi = h * 2.0F + bf + Math.max(0, bg - 1) * g;
                    float bk = hUD.x();
                    float u = hUD.y();
                    HudStyle.pivot(l, bk, u, hUD.infoScale());
                    HudStyle.report("HUD", bk, u, bi, n);
                    HudStyle.panel(l, bk, u, bi, n, Math.min(HudStyle.radius(), n * 0.5F), 1.0F);
                    float v = Math.round(u + n * 0.5F + 1.0F);
                    float w = bk + h;
                    int x = tintA(HudStyle.line(), 0.8F);
                    boolean bl2 = true;
                    if (bl3 && be > 0.005F) {
                        switch (hUD.watermarkColor()) {
                            case "Text":
                                HudStyle.drawText(
                                        l, string2, bd, 0.0F, tintA(j, be), 17, w, v, string12);
                                break;
                            case "Gradient":
                                gradientText(
                                        l,
                                        string2,
                                        bd,
                                        1,
                                        w,
                                        v,
                                        string12,
                                        i,
                                        HudStyle.accent2(),
                                        be);
                                break;
                            default:
                                HudStyle.drawText(
                                        l, string2, bd, 0.0F, tintA(i, be), 17, w, v, string12);
                        }

                        w += o * be;
                        bl2 = false;
                    }

                    for (int bm = 0; bm < arrayList.size(); bm++) {
                        float bn = HUD_ANIM.getOrDefault(((String[]) arrayList.get(bm))[0], 0.0F);
                        if (!(bn <= 0.005F)) {
                            if (!bl2) {
                                w += g;
                                if (hUD.separators()) {
                                    ClarityDraw.fillRRect(
                                            l,
                                            Math.round(w - g * 0.5F),
                                            v - n * 0.23F,
                                            1.0F,
                                            n * 0.46F,
                                            0.5F,
                                            x);
                                }
                            }

                            bl2 = false;
                            if (bl) {
                                HudStyle.drawText(
                                        l,
                                        string3,
                                        bb,
                                        0.0F,
                                        tintA(m, bn),
                                        17,
                                        w,
                                        v,
                                        ((String[]) arrayList.get(bm))[0]);
                                w += (p[bm] + f) * bn;
                            }

                            int bo = tintA(z, bn);
                            String string11 = String.valueOf(((String[]) arrayList.get(bm))[0]);
                            HudStyle.drawNumber(
                                    l,
                                    string3,
                                    bb,
                                    0.0F,
                                    bo,
                                    17,
                                    w,
                                    v,
                                    "info." + string11,
                                    false,
                                    ((String[]) arrayList.get(bm))[1]);
                            w += q[bm] * bn;
                        }
                    }
                }
            }
        }
    }

    private static int tintA(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static int mix(int i, int j, float f) {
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

    private static void drawPlayerHead(
            long l, Minecraft minecraft, LivingEntity livingEntity, float f, float g, float h) {
        drawPlayerHead(l, minecraft, livingEntity, f, g, h, h * 0.22F);
    }

    static void drawPlayerHead(
            long l,
            Minecraft minecraft,
            LivingEntity livingEntity,
            float f,
            float g,
            float h,
            float i) {
        if (livingEntity instanceof AbstractClientPlayer abstractClientPlayer) {
            int j = 0;

            try {
                Texture texture = abstractClientPlayer.getSkin().body();
                if (texture != null) {
                    TextureHandle textureHandle =
                            minecraft.getTextureManager().getTexture(texture.texturePath());
                    if (textureHandle != null && textureHandle.textureView() != null) {
                        int k = RawFramebufferUtil.getGlId(textureHandle.textureView().texture());
                        if (k > 0) {
                            try {
                                GL11.glBindTexture(3553, k);
                                GL11.glTexParameteri(3553, 10241, 9728);
                                GL11.glTexParameteri(3553, 10240, 9728);
                            } catch (Throwable throwable) {
                            }

                            Integer integer = (Integer) HEAD_IMAGE_CACHE.get(k);
                            if (integer != null) {
                                j = integer;
                            } else {
                                j = NanoVGGL3.nvglCreateImageFromHandle(l, k, 64, 64, 65568);
                                HEAD_IMAGE_CACHE.put(k, j);
                            }
                        }
                    }
                }
            } catch (Throwable throwable1) {
            }

            if (j <= 0) {
                setARGB(COL, ThemeColors.getBorderRgb(), 1.0F);
                ClarityDraw.fillRRect(l, f, g, h, h, i, COL);
            } else {
                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgImagePattern(
                            l, f - h, g - h, h * 8.0F, h * 8.0F, 0.0F, j, 1.0F, nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                    NanoVG.nvgImagePattern(
                            l, f - h * 5.0F, g - h, h * 8.0F, h * 8.0F, 0.0F, j, 1.0F, nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                }
            }
        }
    }

    public static boolean backdropReady() {
        return BackdropBlur.textureId() != 0;
    }

    public static int backdropStrength() {
        return Math.max(HudStyle.blurStrength(), ChatHud.blurStrength());
    }

    public static boolean fillBlurRRect(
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
            float p,
            float q,
            float r,
            float s) {
        int t = backdropImage(l);
        if (t > 0 && !(s <= 0.002F)) {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(l, o, p, q, r, 0.0F, t, Math.min(1.0F, s), nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRectVarying(l, f, g, h, i, j, k, m, n);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean fillBlurRRect(
            long l, float f, float g, float h, float i, float j, float k) {
        return fillBlurRRect(l, f, g, h, i, j, j, j, j, 0.0F, 0.0F, CANVAS_W, CANVAS_H, k);
    }

    private static String fmtTime(double d) {
        int i = (int) Math.max(0.0, Math.floor(d));
        int j = i / 3600;
        int k = i % 3600 / 60;
        int l = i % 60;
        return j > 0 ? String.format("%d:%02d:%02d", j, k, l) : String.format("%d:%02d", k, l);
    }

    private static String ellipsize(long l, String string, float f, String string1, float g) {
        if (ClarityDraw.textWidth(l, string, f, 0.0F, string1) <= g) {
            return string1;
        }

        int i = string1.length();

        while (i > 1) {
            String string3 = String.valueOf(string1.substring(0, --i).stripTrailing());
            String string2 = string3 + "…";
            if (ClarityDraw.textWidth(l, string, f, 0.0F, string2) <= g) {
                return string2;
            }
        }

        return "…";
    }

    static void drawScrollText(
            long l,
            String string,
            float f,
            int i,
            float g,
            float h,
            float j,
            float k,
            String string1,
            boolean bl) {
        float m = HudStyle.textWidth(l, string, f, 0.0F, string1);
        if (m <= j) {
            HudStyle.drawText(l, string, f, 0.0F, i, 17, g, h, string1);
        } else if (!bl) {
            HudStyle.drawText(l, string, f, 0.0F, i, 17, g, h, ellipsize(l, string, f, string1, j));
        } else {
            double d = System.nanoTime() / 1.0E9;
            float n = m - j + 14.0F;
            float o = 28.0F;
            float p = 1.6F;
            float q = n / o;
            double e = p * 2.0F + q * 2.0F;
            double r = d % e;
            float s;
            if (r < p) {
                s = 0.0F;
            } else if (r < p + q) {
                s = (float) (r - p) * o;
            } else if (r < p * 2.0F + q) {
                s = n;
            } else {
                s = n - (float) (r - p * 2.0F - q) * o;
            }

            NanoVG.nvgSave(l);
            NanoVG.nvgIntersectScissor(l, g, h - k * 0.5F, j, k);
            HudStyle.drawText(l, string, f, 0.0F, i, 17, g - s, h, string1);
            NanoVG.nvgRestore(l);
        }
    }

    private static void fillCol(long l, int i) {
        NanoVG.nvgFillColor(l, ClarityNvg.argb(i, COL));
        NanoVG.nvgFill(l);
    }

    private static void drawNote(long l, float f, float g, float h, int i) {
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgEllipse(l, f - h * 0.16F, g + h * 0.28F, h * 0.2F, h * 0.15F);
        fillCol(l, i);
        ClarityDraw.fillRRect(l, f + h * 0.02F, g - h * 0.36F, h * 0.07F, h * 0.66F, h * 0.03F, i);
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgMoveTo(l, f + h * 0.09F, g - h * 0.36F);
        NanoVG.nvgBezierTo(
                l,
                f + h * 0.36F,
                g - h * 0.28F,
                f + h * 0.4F,
                g - h * 0.02F,
                f + h * 0.26F,
                g + h * 0.12F);
        NanoVG.nvgBezierTo(
                l,
                f + h * 0.31F,
                g - h * 0.06F,
                f + h * 0.22F,
                g - h * 0.16F,
                f + h * 0.09F,
                g - h * 0.13F);
        NanoVG.nvgClosePath(l);
        fillCol(l, i);
    }

    private static void drawMusicArt(
            long l,
            float f,
            float g,
            float h,
            float i,
            MediaBridge.Snapshot snapshot,
            int j,
            int k,
            float m,
            boolean bl) {
        if (snapshot.active && snapshot.art != null && musicImg > 0) {
            float n = 1.0F;
            float o = 1.0F;

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.mallocInt(1);
                IntBuffer intBuffer1 = memoryStack.mallocInt(1);
                NanoVG.nvgImageSize(l, musicImg, intBuffer, intBuffer1);
                n = Math.max(1, intBuffer.get(0));
                o = Math.max(1, intBuffer1.get(0));
            }

            float r = Math.max(h / n, h / o);
            float t = n * r;
            float v = o * r;

            try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack1);
                NanoVG.nvgImagePattern(
                        l,
                        f - (t - h) * 0.5F,
                        g - (v - h) * 0.5F,
                        t,
                        v,
                        0.0F,
                        musicImg,
                        Math.min(1.0F, m),
                        nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        } else {
            ClarityDraw.fillRRect(l, f, g, h, h, i, tintA(mix(j, k, 0.22F), m));
            drawNote(l, f + h * 0.5F, g + h * 0.5F, h * 0.5F, tintA(k, 0.9F * m));
        }

        if (bl && snapshot.active) {
            float p = f + h * 0.5F;
            float q = g + h * 0.5F;
            float s = h * 0.24F;
            ClarityDraw.fillRRect(l, p - s, q - s, s * 2.0F, s * 2.0F, s, tintA(0, 0.55F * m));
            float u = s * 0.28F;
            float w = s * 0.9F;
            ClarityDraw.fillRRect(
                    l, p - u * 1.45F, q - w * 0.5F, u, w, u * 0.3F, tintA(16777215, 0.95F * m));
            ClarityDraw.fillRRect(
                    l, p + u * 0.45F, q - w * 0.5F, u, w, u * 0.3F, tintA(16777215, 0.95F * m));
        }
    }

    private static void drawMusicPlayer(long l, Minecraft minecraft, float f, float g) {
        MusicPlayer musicPlayer = MusicPlayer.INSTANCE;
        if (musicPlayer != null && musicPlayer.isEnabled()) {
            MediaBridge.Snapshot snapshot = MediaBridge.get();
            boolean bl = !snapshot.active;
            boolean bl1 = !bl || !musicPlayer.hideWhenIdle() || HudLayout.isEditing();
            MUSIC_ANIM = MUSIC_ANIM + ((bl1 ? 1.0F : 0.0F) - MUSIC_ANIM) * 0.18F;
            if (!(MUSIC_ANIM < 0.01F)) {
                musicImg = MediaArt.image(l, snapshot);
                float h = MUSIC_ANIM;
                boolean bl2 = "Compact".equals(musicPlayer.layout());
                boolean bl3 = !bl && !snapshot.playing;
                float i = bl3 && musicPlayer.dimWhenPaused() ? 0.62F : 1.0F;
                int j = HudStyle.accent();
                int k = HudStyle.text();
                int m = HudStyle.muted();
                int n = HudStyle.surface();
                int o = HudStyle.track();
                String string;
                String string1;
                if (bl) {
                    string = "Nothing playing";
                    string1 = snapshot.error != null ? snapshot.error : "Play something in Spotify or SoundCloud";
                } else {
                    string =
                            snapshot.title != null && !snapshot.title.isBlank()
                                    ? snapshot.title
                                    : "Unknown title";
                    string1 = snapshot.artist == null ? "" : snapshot.artist;
                }

                if (HudStyle.islands()) {
                    IslandsHud.music(l, musicPlayer, snapshot, string, string1, h, f, g);
                } else {
                    boolean bl4 = musicPlayer.showArtist() && !string1.isEmpty();
                    boolean bl5 = musicPlayer.showProgress() && !bl;
                    boolean bl6 = !bl && musicPlayer.showTimes();
                    float p = bl2 ? musicPlayer.padding() * 0.8F : musicPlayer.padding();
                    float q = bl2 ? musicPlayer.titleSize() - 1.0F : musicPlayer.titleSize();
                    float r = q - 2.0F;
                    float s = Math.max(7.0F, q - 3.0F);
                    float t = q + 4.0F;
                    float u = r + 3.0F;
                    float v = musicPlayer.progressHeight();

                    int w =
                            switch (musicPlayer.progressColor()) {
                                case "Text" ->
                                        k;
                                default -> j;
                            };
                    boolean bl7 = "Gradient".equals(musicPlayer.progressColor());
                    int bs = HudStyle.accent2();
                    float x;
                    if (bl2) {
                        x = t + (!bl4 && !bl6 ? 0.0F : u);
                    } else {
                        x = t + (bl4 ? u : 0.0F);
                        if (bl5 || bl6) {
                            x +=
                                    6.0F
                                            + (bl5 ? v : 0.0F)
                                            + (bl6 ? (bl5 ? 4.0F : 0.0F) + 11.0F : 0.0F);
                        }
                    }

                    float y =
                            musicPlayer.showArt()
                                    ? (bl2 ? Math.max(30.0F, x) : Math.max(44.0F, x))
                                    : 0.0F;
                    float z = Math.max(y, x);
                    float ba =
                            musicPlayer.width() > 0.0F
                                    ? musicPlayer.width()
                                    : (bl2 ? 220.0F : 260.0F);
                    float bb = p * 2.0F + z + (bl2 && bl5 ? v + 1.0F : 0.0F);
                    float[] bc =
                            HudStyle.place(
                                    l,
                                    "Music Player",
                                    musicPlayer.anchor(),
                                    musicPlayer.offsetX(),
                                    musicPlayer.offsetY(),
                                    ba,
                                    bb,
                                    f,
                                    g);
                    float bd = bc[0];
                    float be = bc[1];
                    float bf = HudStyle.radius();
                    HudStyle.panel(l, bd, be, ba, bb, bf, h);
                    float bg = bd + p;
                    float bh = be + p;
                    if (y > 0.0F) {
                        float bi = musicPlayer.artRounding();
                        float bj =
                                y
                                        * 0.5F
                                        * (bi <= 0.7F
                                                ? bi / 0.7F * 0.25F
                                                : 0.25F + (bi - 0.7F) / 0.3F * 0.75F);
                        drawMusicArt(
                                l, bd + p, bh + (z - y) * 0.5F, y, bj, snapshot, n, j, h * i, bl3);
                        bg += y + (bl2 ? 8.0F : 10.0F);
                    }

                    float bt = bd + ba - p - bg;
                    float bu = bh + (z - x) * 0.5F;
                    String string7;
                    if (snapshot.durSec > 0.0) {
                        String string3 = String.valueOf(fmtTime(snapshot.remaining()));
                        string7 = "-" + string3;
                    } else {
                        string7 = "--:--";
                    }

                    String string2 = string7;
                    drawScrollText(
                            l,
                            HudStyle.fontBold(),
                            q,
                            tintA(k, h * i),
                            bg,
                            bu + t * 0.5F,
                            bt,
                            t,
                            string,
                            musicPlayer.scrollTitle());
                    if (bl2) {
                        float bv = bu + t + u * 0.5F;
                        if (bl6) {
                            string7 = fmtTime(snapshot.position());
                            String string5 = String.valueOf(string2);
                            String string4 = String.valueOf(string7);
                            string7 = string4 + " / " + string5;
                        } else {
                            string7 = null;
                        }

                        String string6 = string7;
                        float bx =
                                string6 != null
                                        ? HudStyle.textWidth(
                                                l, HudStyle.fontMedium(), s, 0.0F, string6)
                                        : 0.0F;
                        if (bl4) {
                            float by = Math.max(10.0F, bt - (bx > 0.0F ? bx + 8.0F : 0.0F));
                            HudStyle.drawText(
                                    l,
                                    HudStyle.fontMedium(),
                                    r,
                                    0.0F,
                                    tintA(m, h),
                                    17,
                                    bg,
                                    bv,
                                    ellipsize(l, HudStyle.fontMedium(), r, string1, by));
                        }

                        if (string6 != null) {
                            HudStyle.drawText(
                                    l,
                                    HudStyle.fontMedium(),
                                    s,
                                    0.0F,
                                    tintA(m, h),
                                    20,
                                    bd + ba - p,
                                    bv,
                                    string6);
                        }

                        if (bl5) {
                            float bz = bd + p;
                            float bp = ba - p * 2.0F;
                            float bq = be + bb - p * 0.5F - v * 0.5F - 1.0F;
                            float br =
                                    snapshot.durSec > 0.0
                                            ? (float)
                                                    Math.min(
                                                            1.0,
                                                            snapshot.position() / snapshot.durSec)
                                            : 0.0F;
                            ClarityDraw.fillRRect(
                                    l, bz, bq, bp, v * 0.8F, v * 0.4F, tintA(o, 0.9F * h));
                            if (br > 0.0F) {
                                progressFill(
                                        l,
                                        bz,
                                        bq,
                                        Math.max(v, bp * br),
                                        v * 0.8F,
                                        bp,
                                        w,
                                        bs,
                                        bl7,
                                        h * i);
                            }
                        }
                    } else {
                        float bk = bu + t;
                        if (bl4) {
                            HudStyle.drawText(
                                    l,
                                    HudStyle.fontMedium(),
                                    r,
                                    0.0F,
                                    tintA(m, h),
                                    17,
                                    bg,
                                    bk + u * 0.5F,
                                    ellipsize(l, HudStyle.fontMedium(), r, string1, bt));
                            bk += u;
                        }

                        if (bl5 || bl6) {
                            bk += 6.0F;
                            if (bl5) {
                                float bm =
                                        snapshot.durSec > 0.0
                                                ? (float)
                                                        Math.min(
                                                                1.0,
                                                                snapshot.position()
                                                                        / snapshot.durSec)
                                                : 0.0F;
                                ClarityDraw.fillRRect(
                                        l, bg, bk, bt, v, v * 0.5F, tintA(o, 0.9F * h));
                                if (bm > 0.0F) {
                                    float bn = Math.max(v, bt * bm);
                                    progressFill(l, bg, bk, bn, v, bt, w, bs, bl7, h * i);
                                    if (musicPlayer.progressKnob()) {
                                        float bo = v * 0.95F;
                                        ClarityDraw.fillRRect(
                                                l,
                                                bg + bn - bo,
                                                bk + v * 0.5F - bo,
                                                bo * 2.0F,
                                                bo * 2.0F,
                                                bo,
                                                tintA(k, 0.95F * h * i));
                                    }
                                }

                                bk += v + 4.0F;
                            }

                            if (bl6) {
                                float bw = bk + 5.5F;
                                HudStyle.drawText(
                                        l,
                                        HudStyle.fontMedium(),
                                        s,
                                        0.0F,
                                        tintA(m, h),
                                        17,
                                        bg,
                                        bw,
                                        fmtTime(snapshot.position()));
                                HudStyle.drawText(
                                        l,
                                        HudStyle.fontMedium(),
                                        s,
                                        0.0F,
                                        tintA(m, h),
                                        20,
                                        bg + bt,
                                        bw,
                                        string2);
                            }
                        }
                    }
                }
            }
        } else {
            MUSIC_ANIM = 0.0F;
        }
    }

    private static void progressFill(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            int k,
            int m,
            boolean bl,
            float n) {
        if (bl) {
            ClarityDraw.fillRRectLinear(
                    l, f, g, h, i, i * 0.5F, f, g, f + j, g, tintA(k, n), tintA(m, n));
        } else {
            ClarityDraw.fillRRect(l, f, g, h, i, i * 0.5F, tintA(k, n));
        }
    }

    private static void drawKeybindList(long l, Minecraft minecraft, float f, float g) {
        KeybindList keybindList = KeybindList.INSTANCE;
        if (keybindList != null && keybindList.isEnabled()) {
            List<KeybindList.Row> list = keybindList.rows();
            if (list.isEmpty() && HudLayout.isEditing()) {
                list = keybindList.previewRows();
            }

            int i = list.size();
            if (i != 0) {
                if (HudStyle.islands()) {
                    IslandsHud.keybinds(l, keybindList, list, f, g);
                } else if (modern()) {
                    HudCards.BindOpts bindOpts = new HudCards.BindOpts();
                    bindOpts.title = keybindList.showTitle();
                    bindOpts.titleText =
                            keybindList.titleText() == null ? "" : keybindList.titleText();
                    bindOpts.titleAlign = keybindList.titleAlign();
                    bindOpts.titleColor = keybindList.titleColor();
                    bindOpts.titleSeparator = keybindList.titleSeparator();
                    bindOpts.indicator = keybindList.indicator();
                    bindOpts.indicatorRight = keybindList.indicatorRight();
                    bindOpts.showWhenOff = keybindList.showWhenOff();
                    switch (keybindList.statusColors()) {
                        case "Green / Red":
                            bindOpts.onRgb = 3921530;
                            bindOpts.offRgb = 16733296;
                            break;
                        case "Custom":
                            bindOpts.onRgb = HudStyle.resolve(keybindList.onColor(), 3921530);
                            bindOpts.offRgb = HudStyle.resolve(keybindList.offColor(), 16733296);

                        default:
                            break;
                    }

                    bindOpts.enabledStyle = keybindList.enabledStyle();
                    bindOpts.disabledOpacity = keybindList.disabledOpacity();
                    bindOpts.keyStyle = keybindList.keyStyle();
                    bindOpts.keyColor = keybindList.keyColor();
                    bindOpts.keyCustomRgb =
                            HudStyle.resolve(keybindList.keyCustomColor(), HudStyle.accent());
                    bindOpts.keyLeft = keybindList.keyLeft();
                    bindOpts.keyUniform = keybindList.keyUniform();
                    bindOpts.dimKeys = keybindList.dimDisabledKeys();
                    bindOpts.nameSize = keybindList.nameSize();
                    bindOpts.keySize = keybindList.keySize();
                    bindOpts.titleSize = keybindList.titleSize();

                    bindOpts.nameFont =
                            switch (keybindList.nameWeight()) {
                                case "Regular" ->
                                        "inter";
                                case "Bold" ->
                                        "inter-sb";
                                default -> "inter-med";
                            };
                    bindOpts.rowHeight = keybindList.rowHeight();
                    bindOpts.rowGap = keybindList.rowGap();
                    bindOpts.padding = keybindList.padding();
                    bindOpts.columnGap = keybindList.columnGap();
                    bindOpts.minWidth = keybindList.minWidth();
                    bindOpts.rowBackground = keybindList.rowBackground();
                    bindOpts.rowRadius = keybindList.rowRadius();
                    bindOpts.rowOpacity = keybindList.rowOpacity();
                    pieces("Keybind List", bindOpts, keybindList.anchor());
                    float cc =
                            keybindList.animate()
                                    ? Math.min(1.0F, 0.18F * keybindList.animSpeed())
                                    : 1.0F;
                    HashSet<String> hashSet1 = new HashSet<>();
                    ArrayList<HudCards.Bind> arrayList = new ArrayList<>();

                    for (KeybindList.Row row2 : (Iterable<KeybindList.Row>) list) {
                        String string8 = row2.key == null ? "?" : row2.key;

                        string8 =
                                switch (keybindList.keyCase()) {
                                    case "Lower" ->
                                            string8.toLowerCase(Locale.ROOT);
                                    case "As Bound" ->
                                            string8;
                                    default -> string8.toUpperCase(Locale.ROOT);
                                };
                        String string9 =
                                keybindList.showBindMode()
                                        ? ("hold".equals(row2.mode) ? "Hold" : "Toggle")
                                        : "";
                        hashSet1.add(row2.name);
                        float cf = KB_ANIM.getOrDefault(row2.name, row2.on ? 1.0F : 0.0F);
                        cf += ((row2.on ? 1.0F : 0.0F) - cf) * cc;
                        if (Math.abs((row2.on ? 1.0F : 0.0F) - cf) < 0.002F) {
                            cf = row2.on ? 1.0F : 0.0F;
                        }

                        KB_ANIM.put(row2.name, cf);
                        arrayList.add(new HudCards.Bind(row2.name, string8, row2.on, string9, cf));
                    }

                    KB_ANIM.keySet().retainAll(hashSet1);
                    NvgCanvas nvgCanvas = cardCanvas(l);
                    float[] cd = HudCards.bindsSize(nvgCanvas, arrayList, bindOpts);
                    float[] ce =
                            HudStyle.place(
                                    l,
                                    "Keybind List",
                                    keybindList.anchor(),
                                    keybindList.offsetX(),
                                    keybindList.offsetY(),
                                    cd[0],
                                    cd[1],
                                    f,
                                    g);
                    HudCards.binds(
                            nvgCanvas,
                            cardPanel(l),
                            cardColors(),
                            arrayList,
                            ce[0],
                            ce[1],
                            1.0F,
                            bindOpts);
                } else {
                    float h = keybindList.nameSize();
                    float j = keybindList.keySize();
                    float k = keybindList.titleSize();
                    float m = Math.max(keybindList.rowHeight(), Math.max(h, j) + 2.0F);
                    float n = keybindList.rowGap();
                    float o = keybindList.padding();
                    float p = keybindList.columnGap();
                    String string = HudStyle.font(keybindList.nameWeight());
                    String string1 = HudStyle.fontMedium();
                    String string2 = HudStyle.fontBold();
                    String string3 = keybindList.titleText() == null ? "" : keybindList.titleText();
                    boolean bl = keybindList.showTitle() && !string3.isBlank();
                    boolean bl1 = bl && keybindList.titleSeparator();
                    float q = bl ? k + (bl1 ? 12.0F : 8.0F) : 0.0F;
                    String string4 = keybindList.keyStyle();
                    boolean bl2 = !"Brackets".equals(string4) && !"Plain".equals(string4);
                    String string5 = keybindList.indicator();
                    boolean bl3 = keybindList.indicatorRight();
                    boolean bl4 = keybindList.keyLeft();
                    boolean bl5 = keybindList.showBindMode();
                    float r = Math.max(7.0F, h * 0.75F);
                    int s = HudStyle.accent();
                    int t = HudStyle.text();
                    int u = HudStyle.muted();
                    int v;
                    int w;
                    switch (keybindList.statusColors()) {
                        case "Green / Red":
                            v = 3921530;
                            w = 16733296;
                            break;
                        case "Custom":
                            v = HudStyle.resolve(keybindList.onColor(), 3921530);
                            w = HudStyle.resolve(keybindList.offColor(), 16733296);
                            break;
                        default:
                            v = s;
                            w = u;
                    }

                    int cg = HudStyle.resolve(keybindList.keyCustomColor(), s);

                    float ch =
                            switch (string5) {
                                case "Bar" ->
                                        3.0F;
                                case "Dot", "Ring", "Glow" ->
                                        7.0F;
                                case "Check" ->
                                        9.0F;
                                case "Switch" ->
                                        Math.max(16.0F, m * 0.9F);
                                default -> 0.0F;
                            };
                    float ci = ch > 0.0F ? ch + (string5.equals("Bar") ? 6.0F : 7.0F) : 0.0F;
                    String[] strings1 = new String[i];
                    String[] strings = new String[i];
                    float[] x = new float[i];
                    float[] y = new float[i];
                    float z = 0.0F;
                    float ba = 0.0F;
                    float bb = bl2 ? Math.max(4.0F, j * 0.55F) : 0.0F;
                    float bc = Math.min(m - 3.0F, j + 8.0F);

                    for (int bd = 0; bd < i; bd++) {
                        KeybindList.Row row = (KeybindList.Row) list.get(bd);
                        String string6 = row.key == null ? "?" : row.key;

                        string6 =
                                switch (keybindList.keyCase()) {
                                    case "Lower" ->
                                            string6.toLowerCase(Locale.ROOT);
                                    case "As Bound" ->
                                            string6;
                                    default -> string6.toUpperCase(Locale.ROOT);
                                };
                        String string11;
                        if ("Brackets".equals(string4)) {
                            String string7 = String.valueOf(string6);
                            string11 = "[" + string7 + "]";
                        } else {
                            string11 = string6;
                        }

                        strings1[bd] = string11;
                        strings[bd] =
                                bl5 ? ("hold".equals(row.mode) ? "hold" : "toggle") : null;
                        y[bd] =
                                HudStyle.textWidth(l, string, h, 0.0F, row.name)
                                        + (strings[bd] != null
                                                ? 5.0F
                                                        + HudStyle.textWidth(
                                                                l, string1, r, 0.0F, strings[bd])
                                                : 0.0F);
                        z = Math.max(z, y[bd]);
                        x[bd] = HudStyle.textWidth(l, string1, j, 0.0F, strings1[bd]) + bb * 2.0F;
                        if ("Keycap".equals(string4) || "Square".equals(string4)) {
                            x[bd] = Math.max(x[bd], bc);
                        }

                        ba = Math.max(ba, x[bd]);
                    }

                    if (keybindList.keyUniform()) {
                        Arrays.fill(x, ba);
                    }

                    float cj = bl ? HudStyle.textWidth(l, string2, k, 0.0F, string3) : 0.0F;
                    float ck = ci + z + p + ba;
                    float cl = Math.max(Math.max(ck, cj) + o * 2.0F, keybindList.minWidth());
                    float cm = o * 2.0F + q + i * m + (i - 1) * n;
                    HudCards.Pieces pieces = new HudCards.Pieces();
                    pieces("Keybind List", pieces, keybindList.anchor());
                    float be = Math.max(pieces.gap, n);
                    float bf = bl ? k + 12.0F : 0.0F;
                    float[] bg = new float[i];
                    if (pieces.split) {
                        float bh = bl ? cj + o * 2.0F : 0.0F;

                        for (int bi = 0; bi < i; bi++) {
                            bg[bi] = o * 2.0F + ci + y[bi] + p + x[bi];
                            bh = Math.max(bh, bg[bi]);
                        }

                        if (pieces.fit) {
                            cl = bh;
                        }

                        cm = (bl ? bf + be : 0.0F) + i * m + Math.max(0, i - 1) * be;
                    }

                    float[] cn =
                            HudStyle.place(
                                    l,
                                    "Keybind List",
                                    keybindList.anchor(),
                                    keybindList.offsetX(),
                                    keybindList.offsetY(),
                                    cl,
                                    cm,
                                    f,
                                    g);
                    float co = cn[0];
                    float bj = cl;
                    float bk = cn[0];
                    float bm = cn[1];
                    float bn = HudStyle.radius();
                    if (!pieces.split) {
                        HudStyle.panel(l, bk, bm, cl, cm, bn, 1.0F);
                    }

                    if (bl) {
                        float bo = bm + o + k * 0.5F;
                        if (pieces.split) {
                            cl = pieces.fit ? cj + o * 2.0F : bj;
                            bk = pieces.alignRight ? co + bj - cl : co;
                            HudStyle.panel(l, bk, bm, cl, bf, bf * 0.5F, 1.0F);
                            bo = bm + bf * 0.5F;
                        }
                        byte b =
                                switch (keybindList.titleAlign()) {
                                    case "Center" ->
                                            2;
                                    case "Right" ->
                                            4;
                                    default -> 1;
                                };
                        float cq = b == 2 ? bk + cl * 0.5F : (b == 4 ? bk + cl - o : bk + o);
                        switch (keybindList.titleColor()) {
                            case "Text":
                                HudStyle.drawText(
                                        l,
                                        string2,
                                        k,
                                        0.0F,
                                        tintA(t, 1.0F),
                                        b | 16,
                                        cq,
                                        bo,
                                        string3);
                                break;
                            case "Gradient":
                                gradientText(
                                        l,
                                        string2,
                                        k,
                                        b,
                                        cq,
                                        bo,
                                        string3,
                                        s,
                                        HudStyle.accent2(),
                                        1.0F);
                                break;
                            default:
                                HudStyle.drawText(
                                        l,
                                        string2,
                                        k,
                                        0.0F,
                                        tintA(s, 1.0F),
                                        b | 16,
                                        cq,
                                        bo,
                                        string3);
                        }

                        if (bl1 && !pieces.split) {
                            ClarityDraw.fillRRect(
                                    l,
                                    bk + o,
                                    bm + o + q - 5.0F,
                                    cl - o * 2.0F,
                                    1.0F,
                                    0.5F,
                                    tintA(HudStyle.line(), 0.9F));
                        }
                    }

                    float cp =
                            keybindList.animate()
                                    ? Math.min(1.0F, 0.18F * keybindList.animSpeed())
                                    : 1.0F;
                    String string10 = keybindList.rowBackground();
                    float cr = Math.min(keybindList.rowRadius(), m * 0.5F);
                    float cs = keybindList.rowOpacity();
                    float ct = keybindList.disabledOpacity();
                    HashSet<String> hashSet = new HashSet<>();

                    for (int bp = 0; bp < i; bp++) {
                        KeybindList.Row row1 = (KeybindList.Row) list.get(bp);
                        hashSet.add(row1.name);
                        float bq = KB_ANIM.getOrDefault(row1.name, row1.on ? 1.0F : 0.0F);
                        bq += ((row1.on ? 1.0F : 0.0F) - bq) * cp;
                        if (Math.abs((row1.on ? 1.0F : 0.0F) - bq) < 0.002F) {
                            bq = row1.on ? 1.0F : 0.0F;
                        }

                        KB_ANIM.put(row1.name, bq);
                        float br =
                                pieces.split
                                        ? bm + (bl ? bf + be : 0.0F) + bp * (m + be)
                                        : bm + o + q + bp * (m + n);
                        float bs = br + m * 0.5F + 0.5F;
                        float bt = ct + (1.0F - ct) * bq;
                        int bu = mix(w, v, bq);
                        float bv = ba;
                        if (pieces.split) {
                            cl = pieces.fit ? bg[bp] : bj;
                            bk = pieces.alignRight ? co + bj - cl : co;
                            if (pieces.fit) {
                                bv = x[bp];
                            }

                            HudStyle.panel(l, bk, br, cl, m, m * 0.5F, 1.0F);
                        }

                        float bw = bk + o * 0.5F;
                        float bx = cl - o;
                        if (!pieces.split) {
                            switch (string10) {
                                case "Alternate":
                                    if (bp % 2 == 1) {
                                        ClarityDraw.fillRRect(l, bw, br, bx, m, cr, tintA(t, cs));
                                    }
                                    break;
                                case "Cards":
                                    ClarityDraw.fillRRect(
                                            l,
                                            bw,
                                            br,
                                            bx,
                                            m,
                                            cr,
                                            tintA(mix(HudStyle.surface(), t, 0.5F), cs));
                                    break;
                                case "Enabled":
                                    if (bq > 0.01F) {
                                        ClarityDraw.fillRRect(
                                                l, bw, br, bx, m, cr, tintA(v, cs * bq));
                                    }

                                default:
                                    break;
                            }
                        }

                        float cu = bk + o;
                        float cv = bk + cl - o;
                        float by = 0.0F;
                        if (ci > 0.0F) {
                            if (bl3) {
                                by = cv - ch;
                                cv -= ci;
                            } else {
                                by = cu;
                                cu += ci;
                            }

                            drawIndicator(
                                    l,
                                    string5,
                                    by,
                                    bs,
                                    ch,
                                    m,
                                    bu,
                                    v,
                                    u,
                                    bq,
                                    keybindList.showWhenOff());
                        }

                        float bz = bl4 ? cu + (bv - x[bp]) * 0.5F : cv - x[bp];
                        float ca = bl4 ? cu + bv + p : cu;

                        int cb =
                                switch (keybindList.enabledStyle()) {
                                    case "Accent Name" ->
                                            mix(u, s, bq);
                                    case "Status Name" ->
                                            bu;
                                    case "None" ->
                                            t;
                                    default -> mix(u, t, bq);
                                };
                        HudStyle.drawText(l, string, h, 0.0F, tintA(cb, bt), 17, ca, bs, row1.name);
                        if (strings[bp] != null) {
                            float cw =
                                    ca + HudStyle.textWidth(l, string, h, 0.0F, row1.name) + 5.0F;
                            HudStyle.drawText(
                                    l,
                                    string1,
                                    r,
                                    0.0F,
                                    tintA(u, 0.85F * bt),
                                    17,
                                    cw,
                                    bs + 0.5F,
                                    strings[bp]);
                        }
                        int cx =
                                switch (keybindList.keyColor()) {
                                    case "Status" ->
                                            bu;
                                    case "Text" ->
                                            t;
                                    case "Secondary" ->
                                            u;
                                    case "Custom" ->
                                            cg;
                                    default -> s;
                                };
                        if (keybindList.dimDisabledKeys()) {
                            cx = mix(u, cx, 0.45F + 0.55F * bq);
                        }

                        drawKey(l, string4, string1, j, strings1[bp], bz, bs, x[bp], bc, cx, t, bt);
                    }

                    KB_ANIM.keySet().retainAll(hashSet);
                }
            }
        }
    }

    private static void drawKey(
            long l,
            String string,
            String string1,
            float f,
            String string2,
            float g,
            float h,
            float i,
            float j,
            int k,
            int m,
            float n) {
        float o = h - j * 0.5F;
        switch (string) {
            case "Pill":
                float s = Math.min(6.0F, j * 0.5F);
                ClarityDraw.fillRRect(l, g, o, i, j, s, tintA(k, 0.14F * n));
                ClarityDraw.strokeRRect(l, g, o, i, j, s, 1.0F, tintA(k, 0.35F * n));
                break;
            case "Outline":
                ClarityDraw.strokeRRect(
                        l, g, o, i, j, Math.min(4.0F, j * 0.3F), 1.0F, tintA(k, 0.75F * n));
                break;
            case "Keycap":
                float p = Math.min(4.0F, j * 0.3F);
                float q = Math.max(1.5F, j * 0.12F);
                int r = mix(HudStyle.surface(), m, 0.14F);
                ClarityDraw.fillRRect(l, g, o + q, i, j - q, p, tintA(mix(r, 0, 0.45F), n));
                ClarityDraw.fillRRect(l, g, o, i, j - q, p, tintA(r, n));
                ClarityDraw.strokeRRect(l, g, o, i, j - q, p, 1.0F, tintA(k, 0.25F * n));
                h -= q * 0.5F;
                break;
            case "Square":
                ClarityDraw.fillRRect(l, g, o, i, j, Math.min(2.0F, j * 0.2F), tintA(k, 0.2F * n));

            default:
                break;
        }

        HudStyle.drawText(l, string1, f, 0.0F, tintA(k, n), 18, g + i * 0.5F, h, string2);
    }

    private static void drawIndicator(
            long l,
            String string,
            float f,
            float g,
            float h,
            float i,
            int j,
            int k,
            int m,
            float n,
            boolean bl) {
        float o = bl ? 0.35F + 0.65F * n : n;
        if (!(o <= 0.01F) || "Switch".equals(string)) {
            switch (string) {
                case "Bar":
                    float x = i * (0.4F + 0.2F * n);
                    ClarityDraw.fillRRect(l, f, g - x * 0.5F, h, x, h * 0.5F, tintA(j, o));
                    break;
                case "Dot":
                    float w = h * 0.5F * (bl ? 1.0F : 0.6F + 0.4F * n);
                    ClarityDraw.fillRRect(
                            l, f + h * 0.5F - w, g - w, w * 2.0F, w * 2.0F, w, tintA(j, o));
                    break;
                case "Ring":
                    float v = h * 0.5F;
                    ClarityDraw.strokeRRect(l, f, g - v, h, h, v, 1.2F, tintA(j, o));
                    float y = (v - 2.0F) * n;
                    if (y > 0.3F) {
                        ClarityDraw.fillRRect(
                                l, f + v - y, g - y, y * 2.0F, y * 2.0F, y, tintA(j, o));
                    }
                    break;
                case "Glow":
                    float u = h * 0.5F;

                    try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                        NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                        NVGColor nVGColor1 = NVGColor.malloc(memoryStack);
                        NVGColor nVGColor = NVGColor.malloc(memoryStack);
                        NanoVG.nvgRadialGradient(
                                l,
                                f + u,
                                g,
                                u * 0.4F,
                                u * 2.4F,
                                ClarityNvg.argb(tintA(j, 0.55F * o), nVGColor1),
                                ClarityNvg.argb(tintA(j, 0.0F), nVGColor),
                                nVGPaint);
                        NanoVG.nvgBeginPath(l);
                        NanoVG.nvgCircle(l, f + u, g, u * 2.4F);
                        NanoVG.nvgFillPaint(l, nVGPaint);
                        NanoVG.nvgFill(l);
                    }

                    ClarityDraw.fillRRect(
                            l,
                            f + u * 0.45F,
                            g - u * 0.55F,
                            u * 1.1F,
                            u * 1.1F,
                            u * 0.55F,
                            tintA(mix(j, 16777215, 0.35F), o));
                    break;
                case "Check":
                    NanoVG.nvgLineCap(l, 1);
                    NanoVG.nvgLineJoin(l, 1);
                    NanoVG.nvgBeginPath(l);
                    float t = h;
                    if (!(n > 0.5F) && bl) {
                        NanoVG.nvgMoveTo(l, f + t * 0.15F, g);
                        NanoVG.nvgLineTo(l, f + t * 0.85F, g);
                    } else {
                        NanoVG.nvgMoveTo(l, f, g);
                        NanoVG.nvgLineTo(l, f + t * 0.38F, g + t * 0.36F);
                        NanoVG.nvgLineTo(l, f + t, g - t * 0.4F);
                    }

                    setARGB(COL, j, o);
                    NanoVG.nvgStrokeColor(l, COL);
                    NanoVG.nvgStrokeWidth(l, 1.6F);
                    NanoVG.nvgStroke(l);
                    break;
                case "Switch":
                    float p = Math.max(8.0F, h * 0.55F);
                    float q = h;
                    int r = mix(mix(m, 0, 0.35F), k, n);
                    ClarityDraw.fillRRect(l, f, g - p * 0.5F, q, p, p * 0.5F, tintA(r, 0.85F));
                    float s = p - 3.0F;
                    ClarityDraw.fillRRect(
                            l,
                            f + 1.5F + n * (q - p),
                            g - s * 0.5F,
                            s,
                            s,
                            s * 0.5F,
                            tintA(16777215, 0.95F));

                default:
                    break;
            }
        }
    }

    static void gradientText(
            long l,
            String string,
            float f,
            int i,
            float g,
            float h,
            String string1,
            int j,
            int k,
            float m) {
        if (string1 != null && !string1.isEmpty()) {
            float n = HudStyle.textWidth(l, string, f, 0.0F, string1);
            float o = (i & 2) != 0 ? g - n * 0.5F : ((i & 4) != 0 ? g - n : g);
            int p = string1.length();
            float q = 0.0F;
            int r = 0;

            while (r < p) {
                int s = string1.codePointAt(r);
                String string2 = new String(Character.toChars(s));
                float t = p <= 1 ? 0.0F : (o + q - o) / Math.max(1.0F, n);
                HudStyle.drawText(
                        l, string, f, 0.0F, tintA(mix(j, k, t), m), 17, o + q, h, string2);
                q =
                        HudStyle.textWidth(
                                l,
                                string,
                                f,
                                0.0F,
                                string1.substring(0, r + Character.charCount(s)));
                r += Character.charCount(s);
            }
        }
    }

    public static void onContextDestroyed() {
        HudStyle.onContextDestroyed();
        MinimapHud.onContextDestroyed();
        MiscHud.onContextDestroyed();
        EFFECT_IMG.clear();
        blurImg = 0;
        blurImgH = 0;
        blurImgW = 0;
        blurImgTex = 0;
        musicImg = 0;
        musicImgVer = -1;
        MediaArt.onContextDestroyed();
        DynamicIslandHud.onContextDestroyed();
        LyricsHud.onContextDestroyed();
        ArrowFx.onContextDestroyed();
        hudCanvas = null;
        hudCanvasVg = 0L;
    }

    static int backdropImage(long l) {
        int i = BackdropBlur.textureId();
        if (i == 0) {
            return 0;
        }

        int j = BackdropBlur.width();
        int k = BackdropBlur.height();
        if (blurImg != 0 && blurImgTex == i && blurImgW == j && blurImgH == k) {
            return blurImg;
        }

        if (blurImg != 0) {
            NanoVG.nvgDeleteImage(l, blurImg);
        }

        blurImg = NanoVGGL3.nvglCreateImageFromHandle(l, i, j, k, 65544);
        blurImgTex = i;
        blurImgW = j;
        blurImgH = k;
        return blurImg;
    }

    private static void statusIcon(
            long l, float f, float g, float h, boolean bl, int i, float j, float k) {
        ClarityDraw.fillRRect(l, f - h / 2.0F, g - h / 2.0F, h, h, h / 2.0F, tintA(i, 0.18F * j));
        NanoVG.nvgLineCap(l, 1);
        NanoVG.nvgLineJoin(l, 1);
        NanoVG.nvgBeginPath(l);
        if (bl) {
            NanoVG.nvgMoveTo(l, f - h * 0.24F, g + h * 0.02F);
            NanoVG.nvgLineTo(l, f - h * 0.06F, g + h * 0.2F);
            NanoVG.nvgLineTo(l, f + h * 0.26F, g - h * 0.16F);
        } else {
            NanoVG.nvgMoveTo(l, f - h * 0.18F, g - h * 0.18F);
            NanoVG.nvgLineTo(l, f + h * 0.18F, g + h * 0.18F);
            NanoVG.nvgMoveTo(l, f + h * 0.18F, g - h * 0.18F);
            NanoVG.nvgLineTo(l, f - h * 0.18F, g + h * 0.18F);
        }

        setARGB(COL, i, j);
        NanoVG.nvgStrokeColor(l, COL);
        NanoVG.nvgStrokeWidth(l, Math.max(1.4F, 1.9F * k));
        NanoVG.nvgStroke(l);
    }

    private static boolean flagTraceWanted() {
        FlagTrace flagTrace = FlagTrace.INSTANCE;
        if (flagTrace == null || !flagTrace.isEnabled()) {
            return false;
        }

        if (FT_LIVE) {
            return true;
        }

        FlagTrace.Card card = FlagTrace.card();
        return card != null && System.nanoTime() < card.untilNanos;
    }

    private static float smooth01(float f) {
        f = f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
        return f * f * f * (f * (f * 6.0F - 15.0F) + 10.0F);
    }

    private static void drawFlagTrace(long l, float f, float g) {
        FlagTrace flagTrace = FlagTrace.INSTANCE;
        if (flagTrace != null && flagTrace.isEnabled()) {
            long m = System.nanoTime();
            float h = FT_LAST == 0L ? 0.0F : Math.min(0.05F, (float) (m - FT_LAST) / 1.0E9F);
            FT_LAST = m;
            boolean bl = HudLayout.isEditing();
            FlagTrace.Card card = bl ? FlagTrace.preview() : FlagTrace.card();
            float i = card == null || !bl && m >= card.untilNanos ? 0.0F : 1.0F;
            float j = i > 0.0F ? 14.0F : 18.0F;
            float k = FT_P - i;
            float n = (float) Math.exp(-j * h);
            float o = (FT_V + j * k) * h;
            FT_P = i + (k + o) * n;
            FT_V = (FT_V - j * o) * n;
            FT_LIVE = i > 0.0F || FT_P > 0.02F;
            if (FT_LIVE && card != null) {
                float p = Math.max(0.0F, Math.min(1.0F, FT_P));
                float q = 300.0F;
                float r = 112.0F;
                float[] s =
                        HudStyle.place(
                                l,
                                "Flag Trace",
                                flagTrace.anchor(),
                                flagTrace.offsetX(),
                                flagTrace.offsetY(),
                                q,
                                r,
                                f,
                                g);
                float t = (1.0F - p) * 24.0F * (s[0] + q * 0.5F < f * 0.5F ? -1.0F : 1.0F);
                float u =
                        !bl && card.prev != null
                                ? smooth01((float) (m - card.swapNanos) / 3.4E8F)
                                : 1.0F;
                HudCards.flag(
                        cardCanvas(l),
                        cardPanel(l),
                        cardColors(),
                        card.cur,
                        bl ? null : card.prev,
                        u,
                        s[0] + t,
                        s[1],
                        p);
            } else {
                FT_P = 0.0F;
                FT_V = 0.0F;
                FT_LIVE = false;
                FT_LAST = 0L;
            }
        } else {
            FT_P = 0.0F;
            FT_V = 0.0F;
            FT_LIVE = false;
            FT_LAST = 0L;
        }
    }

    private static void drawNotifications(long l, Minecraft minecraft, float f, float g) {
        Notifications notifications = Notifications.INSTANCE;
        if (notifications != null && notifications.isEnabled()) {
            boolean bl = HudLayout.isEditing();
            List<Notifications.Entry> list = bl ? Notifications.previewSnapshot() : Notifications.snapshot();
            if (!list.isEmpty()) {
                float h = Float.MAX_VALUE;
                float i = Float.MAX_VALUE;
                float j = -Float.MAX_VALUE;
                float k = -Float.MAX_VALUE;
                String string = notifications.position();
                boolean bl1 = string.endsWith("Center");
                boolean bl2 = string.endsWith("Right");
                boolean bl3 = string.startsWith("Bottom");
                String string1 = notifications.style();
                boolean bl4 = "Pill".equals(string1) || "Minimal".equals(string1);
                boolean bl5 = "Switch".equals(string1);
                boolean bl6 = notifications.progressBar();
                float m = notifications.offsetX();
                float n = notifications.offsetY();
                String string2 = notifications.animation();
                float o = 220.0F / notifications.animSpeed();
                float p = 260.0F / notifications.animSpeed();
                long q = System.currentTimeMillis();
                int r = HudStyle.text();
                int s = ThemeColors.getBorderRgb();
                int t = HudStyle.accent();
                int u;
                int v;
                switch (notifications.statusColors()) {
                    case "Accent":
                        u = t;
                        v = HudStyle.muted();
                        break;
                    case "Custom":
                        u = HudStyle.resolve(notifications.onColor(), 3921530);
                        v = HudStyle.resolve(notifications.offColor(), 16733296);
                        break;
                    default:
                        u = 3921530;
                        v = 16733296;
                }

                boolean bl10 = notifications.showSubtitle();
                float ch = notifications.minWidth();
                float w = bl4 ? 12.0F : 13.0F;
                float x = 11.0F;
                boolean bl7 = HudStyle.islands();
                boolean bl8 = modern() && !bl7 && !bl4 && !bl5;
                float y =
                        bl7
                                ? 30.0F
                                : (bl8
                                        ? (bl10 ? 48.0F : 40.0F)
                                        : (bl4 ? 26.0F : (bl5 ? 34.0F : (bl10 ? 42.0F : 32.0F))));
                HudCards.NoteOpts noteOpts = new HudCards.NoteOpts();
                noteOpts.onRgb = u;
                noteOpts.offRgb = v;
                noteOpts.wash = notifications.cardWash();
                float z = notifications.stackGap() * (bl4 ? 0.8333333F : 1.0F);
                HudStyle.pivot(l, bl1 ? f * 0.5F : (bl2 ? f - m : m), bl3 ? g - n : n);
                int ba = notifications.maxShown();
                int bb = list.size() - 1;

                for (int bc = 0; bb >= 0 && bc < ba; bc++) {
                    Notifications.Entry entry = (Notifications.Entry) list.get(bb);
                    float bd = (float) (q - entry.bornMs);
                    float be = Math.min(1.0F, bd / o);
                    float bf = (float) entry.lifeMs - bd;
                    if (bf < p) {
                        be = Math.min(be, Math.max(0.0F, bf / p));
                    }

                    if ("None".equals(string2)) {
                        be = bf > 0.0F ? 1.0F : 0.0F;
                    }

                    float bg = 1.0F - (1.0F - be) * (1.0F - be);
                    float bh = bg;
                    if (!(bh <= 0.005F)) {
                        boolean bl9 = entry.positive;
                        int bi = bl9 ? u : v;
                        String string3 = bl10 && entry.subtitle != null ? entry.subtitle : "";
                        float bj = HudStyle.textWidth(l, HudStyle.fontBold(), w, 0.0F, entry.title);
                        String string7 = HudStyle.fontBold();
                        String string8 = entry.title;
                        String string5 = String.valueOf(string3);
                        String string4 = String.valueOf(string8);
                        float bk =
                                HudStyle.textWidth(
                                        l, string7, w, 0.0F, string4 + "  " + string5);
                        float bm = HudStyle.textWidth(l, HudStyle.fontMedium(), x, 0.0F, string3);
                        float bn = y - 16.0F;
                        HudCards.Note note = null;
                        float bo;
                        if (bl7) {
                            bo = IslandsHud.noteWidth(l, entry.title, string3);
                        } else if (bl8) {
                            note =
                                    new HudCards.Note(
                                            entry.title,
                                            string3,
                                            bl9,
                                            Math.max(
                                                    0.0F,
                                                    Math.min(1.0F, bf / (float) entry.lifeMs)));
                            bo = HudCards.noteWidth(cardCanvas(l), note, Math.max(ch, 180.0F));
                        } else if (bl4) {
                            bo = (string3.isEmpty() ? bj : bk) + 38.0F;
                        } else if (bl5) {
                            bo = bj + 14.0F + 16.0F + 32.0F + 12.0F;
                        } else {
                            bo =
                                    Math.max(
                                            bl10 ? 160.0F : 120.0F,
                                            Math.max(bj, bm) + 8.0F + bn + 9.0F + 14.0F);
                        }

                        bo = Math.max(bo, ch);
                        float bp = bl1 ? (f - bo) * 0.5F : (bl2 ? f - bo - m : m);
                        float bq = "Slide".equals(string2) ? (1.0F - bg) * 40.0F : 0.0F;
                        float br = Math.round(bp + (bl1 ? 0.0F : (bl2 ? bq : -bq)));
                        float bs = bc * (y + z);
                        float bt = bl3 ? g - y - n - bs : n + bs;
                        float bu = Math.round(bt + (bl1 ? (bl3 ? bq : -bq) : 0.0F));
                        float bv = bu + y * 0.5F;
                        float bw = Math.round(bp);
                        float bx = Math.round(bt);
                        h = Math.min(h, bw);
                        i = Math.min(i, bx);
                        j = Math.max(j, bw + bo);
                        k = Math.max(k, bx + y);
                        bw = bl4 ? y * 0.5F : Math.min(HudStyle.radius() + 2.0F, y * 0.5F);
                        boolean bl11 = "Scale".equals(string2) && bg < 0.999F;
                        if (bl11) {
                            float by = 0.7F + 0.3F * bg;
                            NanoVG.nvgSave(l);
                            NanoVG.nvgTranslate(l, br + bo * 0.5F, bv);
                            NanoVG.nvgScale(l, by, by);
                            NanoVG.nvgTranslate(l, -(br + bo * 0.5F), -bv);
                        }

                        if (note != null) {
                            HudCards.note(
                                    cardCanvas(l),
                                    cardPanel(l),
                                    cardColors(),
                                    note,
                                    br,
                                    bu,
                                    bo,
                                    y,
                                    bh,
                                    bl6,
                                    noteOpts);
                            if (bl11) {
                                NanoVG.nvgRestore(l);
                            }
                        } else if (bl7) {
                            IslandsHud.note(
                                    l,
                                    entry.title,
                                    string3,
                                    bl9,
                                    bi,
                                    Math.max(0.0F, Math.min(1.0F, bf / (float) entry.lifeMs)),
                                    bl6,
                                    br,
                                    bu,
                                    bo,
                                    bh);
                            if (bl11) {
                                NanoVG.nvgRestore(l);
                            }
                        } else {
                            HudStyle.panel(l, br, bu, bo, y, bw, bh);
                            if (bl4) {
                                float ci = 4.0F;
                                ClarityDraw.fillRRect(
                                        l,
                                        br + 11.0F - ci,
                                        bv - ci,
                                        ci * 2.0F,
                                        ci * 2.0F,
                                        ci,
                                        tintA(bi, bh));
                                float bz = bv - w * 0.5F;
                                float ca = br + 22.0F;
                                HudStyle.drawText(
                                        l,
                                        HudStyle.fontBold(),
                                        w,
                                        0.0F,
                                        tintA(r, bh),
                                        9,
                                        ca,
                                        bz,
                                        entry.title);
                                string7 = HudStyle.fontBold();
                                String string6 = String.valueOf(entry.title);
                                float cb =
                                        HudStyle.textWidth(l, string7, w, 0.0F, string6 + "  ");
                                HudStyle.drawText(
                                        l,
                                        HudStyle.fontMedium(),
                                        w,
                                        0.0F,
                                        tintA(bi, bh),
                                        9,
                                        ca + cb,
                                        bz,
                                        string3);
                            } else if (bl5) {
                                HudStyle.drawText(
                                        l,
                                        HudStyle.fontBold(),
                                        w,
                                        0.0F,
                                        tintA(r, bh),
                                        9,
                                        br + 14.0F,
                                        bv - w * 0.5F,
                                        entry.title);
                                float cj = 32.0F;
                                float cm = 18.0F;
                                float cp = br + bo - cj - 12.0F;
                                float cr = bv - cm * 0.5F;
                                float cc = Math.min(1.0F, bd / 300.0F);
                                cc = 1.0F - (1.0F - cc) * (1.0F - cc) * (1.0F - cc);
                                float cd = bl9 ? cc : 1.0F - cc;
                                int ce = mix(mix(s, 0, 0.1F), bi, cd);
                                ClarityDraw.fillRRect(l, cp, cr, cj, cm, cm * 0.5F, tintA(ce, bh));
                                float cf = cm - 4.0F;
                                float cg = cp + 2.0F + cd * (cj - cm);
                                ClarityDraw.fillRRect(
                                        l, cg, cr + 2.0F, cf, cf, cf * 0.5F, tintA(16777215, bh));
                            } else {
                                if (notifications.cardWash()) {
                                    ClarityDraw.fillRRectLinear(
                                            l,
                                            br,
                                            bu,
                                            bo,
                                            y,
                                            bw,
                                            br,
                                            bu,
                                            br + bo * 0.55F,
                                            bu,
                                            tintA(bi, 0.16F * bh),
                                            tintA(bi, 0.0F));
                                }

                                float ck = br + 8.0F + bn * 0.5F;
                                statusIcon(l, ck, bv, bn, bl9, bi, bh, 1.0F);
                                float cn = br + 8.0F + bn + 9.0F;
                                if (string3.isEmpty()) {
                                    HudStyle.drawText(
                                            l,
                                            HudStyle.fontBold(),
                                            w,
                                            0.0F,
                                            tintA(r, bh),
                                            17,
                                            cn,
                                            bv,
                                            entry.title);
                                } else {
                                    HudStyle.drawText(
                                            l,
                                            HudStyle.fontBold(),
                                            w,
                                            0.0F,
                                            tintA(r, bh),
                                            9,
                                            cn,
                                            bu + 8.0F,
                                            entry.title);
                                    HudStyle.drawText(
                                            l,
                                            HudStyle.fontMedium(),
                                            x,
                                            0.0F,
                                            tintA(bi, bh),
                                            9,
                                            cn,
                                            bu + 24.0F,
                                            string3);
                                }
                            }

                            if (bl6) {
                                float cl =
                                        Math.max(0.0F, Math.min(1.0F, bf / (float) entry.lifeMs));
                                float co = 2.0F;
                                float cq = br + bw * 0.6F;
                                float cs = (bo - bw * 1.2F) * cl;
                                if (cs > 1.0F) {
                                    ClarityDraw.fillRRect(
                                            l,
                                            cq,
                                            bu + y - co - 2.0F,
                                            cs,
                                            co,
                                            co * 0.5F,
                                            tintA(bi, bh * 0.85F));
                                }
                            }

                            if (bl11) {
                                NanoVG.nvgRestore(l);
                            }
                        }
                    }

                    bb--;
                }

                if (h < j) {
                    HudStyle.report("Notifications", h, i, j - h, k - i);
                }
            }
        }
    }

    static float bottomCenterClear(Minecraft minecraft, float f) {
        float g = minecraft.getWindow().getWidth() / Math.max(1.0F, f);
        float h = minecraft.getWindow().getGuiScale() / Math.max(0.01F, g);
        boolean bl = false;

        try {
            bl = minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer();
        } catch (Throwable throwable) {
        }

        return (22.0F + (bl ? 38.0F : 4.0F)) * h;
    }

    private static void drawTarget(long l, Minecraft minecraft, float f, float g) {
        TargetHud targetHud = TargetHud.INSTANCE;
        if (targetHud != null && targetHud.isEnabled() && minecraft.player != null) {
            LivingEntity livingEntity = null;

            try {
                livingEntity = AimAssist.getCurrentTarget();
            } catch (Throwable throwable4) {
            }

            boolean bl = livingEntity != null;
            boolean bl1 = HudLayout.isEditing();
            String string = targetHud.animation();
            float h = !bl && !bl1 ? 0.0F : 1.0F;
            TGT_ANIM = "None".equals(string) ? h : TGT_ANIM + (h - TGT_ANIM) * 0.12F;
            if (bl || bl1 || !(TGT_ANIM < 0.01F)) {
                float i = bl1 ? 1.0F : Math.max(0.0F, Math.min(1.0F, TGT_ANIM));
                String string1;
                float j;
                float k;
                int m;
                String string2;
                if (!bl && bl1) {
                    string1 = "Target";
                    j = 0.7F;
                    k = 14.0F;
                    m = 4;
                    string2 = "A10  Netherite Sword";
                } else if (bl) {
                    string1 = livingEntity.getName().getString();
                    k = Math.max(0.0F, livingEntity.getHealth());
                    float n = Math.max(1.0F, livingEntity.getMaxHealth());
                    j = Math.max(0.0F, Math.min(1.0F, k / n));
                    m = (int) minecraft.player.distanceTo(livingEntity);
                    int o = 0;

                    try {
                        o = livingEntity.getArmorValue();
                    } catch (Throwable throwable3) {
                    }

                    String string3 =
                            livingEntity
                                    .getItemInHand(InteractionHand.MAIN_HAND)
                                    .getHoverName()
                                    .getString();
                    if (string3.length() > 14) {
                        string3 = string3.substring(0, 14);
                    }

                    String string9 = String.valueOf(string3);
                    String string8 = String.valueOf(o);
                    string2 = "A" + string8 + "  " + string9;
                    C_NAME = string1;
                    C_RATIO = j;
                    C_HP = k;
                    C_DIST = m;
                    C_GEAR = string2;
                } else {
                    string1 = C_NAME;
                    j = C_RATIO;
                    k = C_HP;
                    m = C_DIST;
                    string2 = C_GEAR;
                }

                TGT_HP = targetHud.smoothHealth() ? TGT_HP + (j - TGT_HP) * 0.15F : j;
                if (Math.abs(TGT_HP - j) < 0.002F) {
                    TGT_HP = j;
                }

                float by = Math.max(0.0F, Math.min(1.0F, TGT_HP));
                String string16 = targetHud.layout();
                boolean bl11 = "Minimal".equals(string16);
                boolean bl2 = "Compact".equals(string16);
                boolean bl3 = targetHud.showGear() && !bl2 && !bl11;
                boolean bl4 = targetHud.showDist();
                boolean bl5 = targetHud.showHealth();
                boolean bl6 = targetHud.showHead() && !bl11;
                float p = targetHud.barHeight();
                boolean bl7 = modern() && !bl11 && !bl2;
                HudCards.TargetOpts targetOpts = new HudCards.TargetOpts();
                targetOpts.head = targetHud.showHead();

                targetOpts.headRound =
                        switch (targetHud.headShape()) {
                            case "Circle" ->
                                    0.5F;
                            case "Square" ->
                                    0.05F;
                            default -> 0.24F;
                        };
                targetOpts.health = bl5;
                targetOpts.distance = bl4;
                targetOpts.gear = targetHud.showGear();
                targetOpts.accentName = !"Text".equals(targetHud.nameColor());
                targetOpts.barMode = targetHud.healthBar();
                targetOpts.customRgb = HudStyle.resolve(targetHud.healthCustom(), 3921530);
                targetOpts.barHeight = p;
                targetOpts.healthText = targetHud.healthText();
                targetOpts.width = targetHud.width();
                float[] bz = HudCards.targetSize(targetOpts);
                boolean bl12 = HudStyle.islands();
                float q = minecraft.player.getHealth();
                String string4 = "";
                if (bl12) {
                    float r = bl ? minecraft.player.distanceTo(livingEntity) : m;
                    int s = 18;
                    if (bl) {
                        try {
                            s = livingEntity.getArmorValue();
                        } catch (Throwable throwable2) {
                        }
                    }

                    if (bl4) {
                        string4 = String.format(Locale.ROOT, "%.1f m", r);
                    }

                    if (targetHud.showGear()) {
                        String string22 = string4.isEmpty() ? "" : "   ";
                        String string12 = String.valueOf(s);
                        String string11 = String.valueOf(string22);
                        String string10 = String.valueOf(string4);
                        string4 = string10 + string11 + string12 + " armor";
                    }
                }

                float[] ca =
                        bl12 ? IslandsHud.targetSize(l, targetHud, string1, k, q, string4) : null;
                float cb = bl12 ? ca[0] : (bl7 ? bz[0] : targetHud.width());
                float t =
                        bl12
                                ? ca[1]
                                : (bl7
                                        ? bz[1]
                                        : (bl11
                                                ? 22.0F + (bl5 ? p + 6.0F : 0.0F)
                                                : (bl2 ? 46.0F : 65.0F)));
                float u = targetHud.x();
                float v = targetHud.y();
                String string5 = targetHud.anchor();
                boolean bl8 = "Bottom Center".equals(string5);
                float w;
                float x;
                float y;
                float z;
                switch (string5) {
                    case "Top Left":
                        w = u;
                        x = v;
                        y = u;
                        z = v;
                        break;
                    case "Top Right":
                        w = f - cb - u;
                        x = v;
                        y = f - u;
                        z = v;
                        break;
                    case "Bottom Left":
                        w = u;
                        x = g - t - v;
                        y = u;
                        z = g - v;
                        break;
                    case "Bottom Center":
                        w = (f - cb) * 0.5F;
                        x = g - t - bottomCenterClear(minecraft, f) - v;
                        y = f * 0.5F;
                        z = x + t;
                        break;
                    default:
                        w = f - cb - u;
                        x = g - t - v;
                        y = f - u;
                        z = g - v;
                }

                HudStyle.pivot(l, y, z);
                boolean bl13 = !string5.endsWith("Left");
                boolean bl14 = string5.startsWith("Bottom");
                HudStyle.report("Target Hud", Math.round(w), Math.round(x), cb, t);
                boolean bl9 = "Slide".equals(string);
                float ba =
                        Math.round(w + (bl9 && !bl8 ? (1.0F - i) * (bl13 ? 28.0F : -28.0F) : 0.0F));
                float bb = Math.round(x + (bl9 ? (1.0F - i) * (bl14 ? 16.0F : -16.0F) : 0.0F));
                boolean bl10 = "Scale".equals(string) && i < 0.999F;
                if (bl10) {
                    NanoVG.nvgSave(l);
                    float bc = 0.8F + 0.2F * i;
                    NanoVG.nvgTranslate(l, ba + cb * 0.5F, bb + t * 0.5F);
                    NanoVG.nvgScale(l, bc, bc);
                    NanoVG.nvgTranslate(l, -(ba + cb * 0.5F), -(bb + t * 0.5F));
                }

                if (bl12) {
                    IslandsHud.target(
                            l,
                            minecraft,
                            targetHud,
                            bl ? livingEntity : null,
                            string1,
                            k,
                            by,
                            healthColour(targetHud, by, HudStyle.accent()),
                            q,
                            string4,
                            ca,
                            ba,
                            bb,
                            i);
                    if (bl10) {
                        NanoVG.nvgRestore(l);
                    }
                } else if (bl7) {
                    if (by >= TGT_GHOST) {
                        TGT_GHOST = by;
                        TGT_GHOST_AT = System.nanoTime();
                    } else if (System.nanoTime() - TGT_GHOST_AT > 350000000L) {
                        TGT_GHOST = TGT_GHOST + (by - TGT_GHOST) * 0.08F;
                    }

                    float cd = bl ? Math.max(1.0F, livingEntity.getMaxHealth()) : 20.0F;
                    float ce = 0.0F;
                    float cf = 0.0F;
                    if (bl) {
                        try {
                            ce = livingEntity.getAbsorptionAmount();
                        } catch (Throwable throwable1) {
                        }

                        cf = Math.max(0.0F, livingEntity.hurtTime / 10.0F);
                    }

                    LivingEntity livingEntity1 = livingEntity;
                    boolean bl15 = bl;
                    float cg = targetOpts.headRound;
                    HudCards.Picture picture =
                            (cn, co, cp, cq) -> {
                                if (bl15) {
                                    drawPlayerHead(
                                            l, minecraft, livingEntity1, cn, co, cp, cp * cg);
                                } else {
                                    ClarityDraw.fillRRect(
                                            l,
                                            cn,
                                            co,
                                            cp,
                                            cp,
                                            cp * cg,
                                            tintA(
                                                    mix(HudStyle.surface(), HudStyle.text(), 0.08F),
                                                    cq));
                                }
                            };
                    float ci = bl ? minecraft.player.distanceTo(livingEntity) : m;
                    int cj = 0;
                    if (bl) {
                        try {
                            cj = livingEntity.getArmorValue();
                        } catch (Throwable throwable) {
                        }
                    }

                    HudCards.target(
                            cardCanvas(l),
                            cardPanel(l),
                            cardColors(),
                            new HudCards.Target(
                                    string1,
                                    k,
                                    cd,
                                    ce,
                                    by,
                                    TGT_GHOST,
                                    ci,
                                    bl ? cj : 18,
                                    string2,
                                    q,
                                    cf,
                                    picture),
                            ba,
                            bb,
                            i,
                            targetOpts);
                    if (bl10) {
                        NanoVG.nvgRestore(l);
                    }
                } else {
                    int cc = HudStyle.accent();
                    int bd = HudStyle.text();
                    int be = HudStyle.muted();
                    String string6 = HudStyle.fontBold();
                    String string7 = HudStyle.fontMedium();
                    HudStyle.panel(
                            l, ba, bb, cb, t, Math.min(HudStyle.radius() + 4.0F, t * 0.5F), i);
                    float bf = bl11 ? 9.0F : 10.0F;
                    float bg = ba + bf;
                    if (bl6) {
                        float bh = bl2 ? 28.0F : 34.0F;
                        float bi = ba + bf;
                        float bj = Math.round(bb + (t - bh) * 0.5F);

                        float bk =
                                switch (targetHud.headShape()) {
                                    case "Circle" ->
                                            bh * 0.5F;
                                    case "Square" ->
                                            Math.min(2.0F, bh * 0.1F);
                                    default -> bh * 0.22F;
                                };
                        if (bl) {
                            drawPlayerHead(l, minecraft, livingEntity, bi, bj, bh, bk);
                        } else {
                            ClarityDraw.fillRRect(
                                    l,
                                    bi,
                                    bj,
                                    bh,
                                    bh,
                                    bk,
                                    tintA(mix(HudStyle.surface(), bd, 0.08F), i));
                        }

                        ClarityDraw.strokeRRect(
                                l, bi, bj, bh, bh, bk, 1.0F, tintA(HudStyle.line(), i));
                        bg = bi + bh + 9.0F;
                    }

                    float ch = ba + cb - bf;

                    String string17 =
                            switch (targetHud.healthText()) {
                                case "Number" ->
                                        String.format(Locale.ROOT, "%.1f", k);
                                case "Percent" -> {
                                    String string13 = String.valueOf(Math.round(j * 100.0F));
                                    yield string13 + "%";
                                }
                                case "Hearts" ->
                                        String.format(Locale.ROOT, "%.1f ♥", k / 2.0F);
                                default -> null;
                            };
                    String string18 = string17 != null && bl5 ? string17 : null;
                    String string21;
                    if (bl4) {
                        String string14 = String.valueOf(m);
                        string21 = string14 + "m";
                    } else {
                        string21 = null;
                    }

                    String string19 = string21;
                    String string15 = String.valueOf(string1);
                    String string20 = "target.hp." + string15;
                    int ck = healthColour(targetHud, by, cc);
                    float bm = !bl2 && !bl11 ? 13.0F : 12.0F;
                    float bn = bl11 ? bb + 11.0F : bb + (bl2 ? 8.0F : 10.0F) + bm * 0.5F;
                    float bo =
                            string18 == null
                                    ? 0.0F
                                    : HudStyle.numberWidth(
                                            l, string7, 11.5F, 0.0F, string20, true, string18);
                    float bp =
                            string18 != null && string19 != null
                                    ? HudStyle.textWidth(l, string7, 11.5F, 0.0F, "  ")
                                    : 0.0F;
                    float bq =
                            string19 == null
                                    ? 0.0F
                                    : HudStyle.numberWidth(
                                            l, string7, 11.5F, 0.0F, "target.dist", false, string19);
                    float br = bo + bp + bq;
                    if (br > 0.0F) {
                        br += 8.0F;
                    }

                    int bs = "Text".equals(targetHud.nameColor()) ? bd : cc;
                    HudStyle.drawText(
                            l,
                            string6,
                            bm,
                            0.0F,
                            tintA(bs, i),
                            17,
                            bg,
                            bn,
                            HudStyle.ellipsize(l, string6, bm, string1, ch - bg - br));
                    if (string18 != null) {
                        HudStyle.drawNumber(
                                l,
                                string7,
                                11.5F,
                                0.0F,
                                tintA(bd, i),
                                20,
                                ch,
                                bn,
                                string20,
                                true,
                                string18);
                    }

                    if (string19 != null) {
                        HudStyle.drawNumber(
                                l,
                                string7,
                                11.5F,
                                0.0F,
                                tintA(bd, i),
                                20,
                                ch - bo - bp,
                                bn,
                                "target.dist",
                                false,
                                string19);
                    }

                    if (bl3) {
                        HudStyle.drawText(
                                l, string7, 11.0F, 0.0F, tintA(be, i), 17, bg, bb + 34.5F, string2);
                    }

                    if (bl5) {
                        float bt = bg;
                        float bu = Math.max(4.0F, ch - bg);
                        float bv =
                                bl11
                                        ? bb + t - p - 6.0F
                                        : bb + t - (bl2 ? 10.0F : 12.0F) - p * 0.5F;
                        float bw = p * 0.5F;
                        ClarityDraw.fillRRect(l, bt, bv, bu, p, bw, tintA(HudStyle.track(), i));
                        float bx = bu * by;
                        if (bx > 0.5F) {
                            if ("Gradient".equals(targetHud.healthBar())) {
                                ClarityDraw.fillRRectLinear(
                                        l,
                                        bt,
                                        bv,
                                        Math.max(p, bx),
                                        p,
                                        bw,
                                        bt,
                                        bv,
                                        bt + bu,
                                        bv,
                                        tintA(HudStyle.accent2(), i),
                                        tintA(cc, i));
                            } else {
                                ClarityDraw.fillRRect(
                                        l, bt, bv, Math.max(p, bx), p, bw, tintA(ck, i));
                            }
                        }

                        ClarityDraw.topHighlight(
                                l,
                                bt,
                                bv,
                                bu,
                                p,
                                bw,
                                tintA(
                                        mix(
                                                HudStyle.surface(),
                                                ThemeColors.isLight() ? 0 : 16777215,
                                                0.2F),
                                        0.66F * i));
                    }

                    if (bl10) {
                        NanoVG.nvgRestore(l);
                    }
                }
            }
        }
    }

    private static int healthColour(TargetHud targetHud, float f, int i) {
        return switch (targetHud.healthBar()) {
            case "Accent" -> i;
            case "Custom" ->
                    HudStyle.resolve(targetHud.healthCustom(), 3921530);
            default -> {
                float g = Math.max(0.0F, Math.min(1.0F, f));
                yield g > 0.5F
                        ? HudStyle.mix(HudStyle.warn(), HudStyle.good(), (g - 0.5F) * 2.0F)
                        : HudStyle.mix(HudStyle.bad(), HudStyle.warn(), g * 2.0F);
            }
        };
    }

    static int ping(Minecraft minecraft) {
        try {
            ClientPacketListener clientPacketListener = minecraft.getConnection();
            if (clientPacketListener == null) {
                return 0;
            }

            PlayerInfo playerInfo = clientPacketListener.getPlayerInfo(minecraft.player.getUUID());
            return playerInfo == null ? 0 : playerInfo.getLatency();
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private static void setARGB(NVGColor nVGColor, int i, float f) {
        NanoVG.nvgRGBAf(
                (i >> 16 & 0xFF) / 255.0F,
                (i >> 8 & 0xFF) / 255.0F,
                (i & 0xFF) / 255.0F,
                f,
                nVGColor);
    }

    static final class ArmorPiece {
        final ItemStack stack;
        final boolean damageable;
        final float durability;
        final int leftPoints;
        final int maxPoints;
        final List<String[]> enchants;
        final String key;

        ArmorPiece(ItemStack itemStack, List<String[]> list, int i) {
            this.stack = itemStack;
            String string1 =
                    String.valueOf(
                            Integer.toHexString(System.identityHashCode(itemStack.getItem())));
            String string = String.valueOf(i);
            this.key = string + "." + string1;
            this.damageable = itemStack.isDamageableItem() && itemStack.getMaxDamage() > 0;
            if (this.damageable) {
                this.maxPoints = itemStack.getMaxDamage();
                this.leftPoints = Math.max(0, this.maxPoints - itemStack.getDamageValue());
                this.durability =
                        Math.max(0.0F, Math.min(1.0F, (float) this.leftPoints / this.maxPoints));
            } else {
                this.maxPoints = 0;
                this.leftPoints = 0;
                this.durability = 1.0F;
            }

            this.enchants = list;
        }

    }

    static final class Fx {
        final String key;
        final String name;
        final String time;
        final int amp;
        final int rgb;
        final boolean good;
        final boolean infinite;
        final float frac;
        final int ticks;

        Fx(String string, String string1, int i, int j, boolean bl, int k, boolean bl1, float f) {
            this.key = string;
            this.name = string1;
            this.amp = i;
            this.ticks = j;
            this.infinite = bl;
            this.rgb = k;
            this.good = bl1;
            this.frac = f;
            this.time = bl ? "∞" : HudElements.fmtTicks(j);
        }

    }
}
