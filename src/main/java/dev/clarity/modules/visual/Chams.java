package dev.clarity.modules.visual;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.ChamsCollector;
import dev.clarity.render.chams.ChamsFx;
import dev.clarity.render.chams.ChamsHalo;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

public class Chams extends ModuleBase {
    public static final String[] VISIBLE_STYLES =
            new String[] {
                "Normal",
                "Skin",
                "Flat",
                "Shaded",
                "Rim",
                "Hologram",
                "Skin Tint",
                "Chrome",
                "Galaxy",
                "Lava",
                "Eclipse",
                "Aurora",
                "Wraith"
            };
    public static final String[] HIDDEN_STYLES =
            new String[] {
                "Off",
                "Same",
                "Skin",
                "Flat",
                "Shaded",
                "Rim",
                "Hologram",
                "Skin Tint",
                "Chrome",
                "Galaxy",
                "Lava",
                "Eclipse",
                "Aurora",
                "Wraith"
            };
    public static final int NORMAL = 0;
    public static final int STYLED = 1;
    public static final int HIDE = 2;
    public static Chams INSTANCE;
    private static final Map<AvatarRenderState, Chams.Ctx> STATES = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Chams.Ctx current;
    private static volatile LivingEntityRenderState currentState;
    private static volatile Chams.Snap snap;

    public Chams() {
        super(migrate(), "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        Chams chams = INSTANCE;
        return chams != null && chams.isEnabled();
    }

    public static void updateState(Avatar avatar, AvatarRenderState avatarRenderState) {
        if (!active()) {
            STATES.remove(avatarRenderState);
        } else {
            Chams.Snap snapx = snap();
            if (!shouldTarget(avatar, snapx)) {
                STATES.remove(avatarRenderState);
            } else {
                Chams.Ctx ctx = (Chams.Ctx) STATES.get(avatarRenderState);
                boolean bl = ctx == null;
                if (bl) {
                    ctx = new Chams.Ctx();
                }

                fill(ctx, avatar, snapx);
                if (bl) {
                    STATES.put(avatarRenderState, ctx);
                }
            }
        }
    }

    public static RenderType beginEntity(
            LivingEntityRenderState livingEntityRenderState,
            Supplier<Identifier> supplier,
            boolean bl,
            boolean bl1,
            boolean bl2) {
        Chams.Ctx ctx = active() ? (Chams.Ctx) STATES.get(livingEntityRenderState) : null;
        current = ctx;
        currentState = livingEntityRenderState;
        ChamsCollector.inHeldItem = false;
        if (ctx == null) {
            return null;
        }

        ctx.expectBody = bl || bl1;
        if (ctx.visibleStyle >= 0 && (bl || bl1)) {
            try {
                RenderType renderType = RenderTypes.entityTranslucent((Identifier) supplier.get());
                RenderType renderType1 =
                        ChamsFx.convert(renderType, ChamsFx.Pass.VISIBLE, ctx.tuning);
                return renderType1 != renderType ? renderType1 : null;
            } catch (Throwable throwable) {
                return null;
            }
        } else {
            return null;
        }
    }

    public static Integer modelTint(LivingEntityRenderState livingEntityRenderState) {
        Chams.Ctx ctx =
                livingEntityRenderState == currentState
                        ? current
                        : (active() ? (Chams.Ctx) STATES.get(livingEntityRenderState) : null);
        return ctx != null && ctx.visibleStyle >= 0 ? -1 : null;
    }

    public static Chams.Ctx current() {
        return current;
    }

    private static void fill(Chams.Ctx ctx, Avatar avatar, Chams.Snap snap) {
        ctx.visibleStyle = snap.visibleStyle;
        ctx.hidden = snap.hidden;
        ctx.outline = snap.outline;
        ctx.armour = snap.armour;
        ctx.items = snap.items;
        ctx.armourThroughWalls = snap.armourThroughWalls;
        ctx.itemsThroughWalls = snap.itemsThroughWalls;
        ctx.tuning = snap.tuning;
        ctx.color2 = snap.color2;
        int i = colorFor(avatar, snap);
        float f = 0.0F;
        if (snap.hitFlash && avatar.hurtTime > 0) {
            f = Math.min(1.0F, avatar.hurtTime / 10.0F);
        }

        int j = snap.separateHidden ? snap.hiddenRgb : i;
        int k = mixRgb(i, ThemeColors.contrastFlash(snap.flashRgb, i), f * 0.85F);
        int l = mixRgb(j, ThemeColors.contrastFlash(snap.flashRgb, j), f * 0.85F);
        ctx.visiblePacked =
                ChamsFx.pack(
                        argb(snap.opacity, k),
                        Math.max(0, snap.visibleStyle),
                        ChamsFx.Pass.VISIBLE,
                        f);
        ctx.hiddenPacked =
                ChamsFx.pack(
                        argb(snap.hiddenOpacity, l),
                        Math.max(0, snap.hiddenStyle),
                        ChamsFx.Pass.HIDDEN,
                        f);
        ctx.outlinePacked =
                ChamsFx.pack(
                        argb(snap.outlineOpacity, snap.outlinePlayerColor ? k : snap.outlineRgb),
                        0,
                        ChamsFx.Pass.OUTLINE,
                        0.0F);
        halo(avatar, snap, ctx, k, l, f);
    }

    private static void halo(Avatar avatar, Chams.Snap snap, Chams.Ctx ctx, int i, int j, float f) {
        int k =
                snap.visibleStyle >= 9
                        ? snap.visibleStyle
                        : (snap.hidden && snap.hiddenStyle >= 9 ? snap.hiddenStyle : -1);
        if (k >= 0) {
            boolean bl = snap.visibleStyle == k;
            boolean bl1 = snap.hidden && snap.hiddenStyle == k;
            boolean bl2 =
                    ChamsHalo.want(
                            avatar,
                            k - 9,
                            bl ? i : j,
                            snap.color2,
                            snap.halo,
                            bl ? snap.opacity : 0.0F,
                            bl1 ? snap.hiddenOpacity : 0.0F,
                            snap.castLight && bl);
            if (bl2) {
                if (bl) {
                    ctx.visiblePacked =
                            ChamsFx.pack(argb(snap.opacity, i), 12, ChamsFx.Pass.VISIBLE, f);
                }

                if (bl1) {
                    ctx.hiddenPacked =
                            ChamsFx.pack(argb(snap.hiddenOpacity, j), 12, ChamsFx.Pass.HIDDEN, f);
                }
            }
        }
    }

    private static int colorFor(Avatar avatar, Chams.Snap snap) {
        switch (snap.colorMode) {
            case 1:
                int i = avatar.getTeamColor() & 16777215;
                return i == 16777215 ? snap.colorRgb : i;
            case 2:
                float f =
                        avatar.getMaxHealth() > 0.0F
                                ? Math.max(
                                        0.0F,
                                        Math.min(1.0F, avatar.getHealth() / avatar.getMaxHealth()))
                                : 1.0F;
                return f < 0.5F
                        ? mixRgb(16726832, 16756768, f * 2.0F)
                        : mixRgb(16756768, 3932010, (f - 0.5F) * 2.0F);
            case 3:
                double d = System.nanoTime() / 1.0E9;
                return hsvToRgb(
                        (float)
                                (d * snap.chromaSpeed
                                        + avatar.getX() * 0.03
                                        + avatar.getZ() * 0.03));
            default:
                return snap.colorRgb;
        }
    }

    private static boolean shouldTarget(Avatar avatar, Chams.Snap snap) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && avatar instanceof Player) {
            LocalPlayer localPlayer = minecraft.player;
            if (avatar == localPlayer && snap.hideSelf) {
                return false;
            } else if (!avatar.isAlive() || avatar.isSpectator()) {
                return false;
            } else {
                return avatar != localPlayer
                                && snap.hideTeammates
                                && isTeammate(avatar, localPlayer)
                        ? false
                        : !(snap.maxDistance > 0.5F)
                                || !(localPlayer.distanceTo(avatar) > snap.maxDistance);
            }
        } else {
            return false;
        }
    }

    private static Chams.Snap snap() {
        Chams.Snap snapx = snap;
        int i = ClarityConfig.revision();
        long l = System.nanoTime();
        if (snapx != null && snapx.rev == i && l - snapx.at < 2000000L) {
            return snapx;
        }

        Chams chams = INSTANCE;
        Chams.Snap snap1 = new Chams.Snap();
        snap1.rev = i;
        snap1.at = l;
        String string = chams.visibleStyle();
        String string1 = chams.hiddenStyle();
        snap1.visibleStyle = styleId(string);
        snap1.hiddenStyle =
                "Same".equals(string1)
                        ? (snap1.visibleStyle >= 0 ? snap1.visibleStyle : 0)
                        : styleId(string1);
        snap1.hidden = !"Off".equals(string1) && snap1.hiddenStyle >= 0;
        snap1.throughWalls = !"Off".equals(string1);
        snap1.outline = chams.b("Outline", false);
        snap1.armour = partMode(chams.s("Armour", "Normal"));
        snap1.items = partMode(chams.s("Held Items", "Normal"));
        snap1.armourThroughWalls = chams.b("Armour Through Walls", true);
        snap1.itemsThroughWalls = chams.b("Items Through Walls", true);
        snap1.hitFlash = chams.b("Hit Flash", true);
        snap1.halo = chams.f("Halo", 1.0F, 0.0F, 2.0F);
        snap1.castLight = chams.b("Cast Light", true);
        snap1.flashRgb = ThemeColors.flashRgb(chams.getSetting("Hit Flash Color", "#FF2A2A"), 16722474);
        snap1.separateHidden = chams.b("Separate Hidden Color", false);
        snap1.hiddenRgb = chams.rgb("Hidden Color", 16726876);
        snap1.opacity = chams.f("Opacity", 1.0F, 0.0F, 1.0F);
        snap1.hiddenOpacity = chams.f("Hidden Opacity", 0.85F, 0.0F, 1.0F);
        snap1.outlinePlayerColor = chams.b("Outline Player Color", false);
        snap1.outlineRgb = chams.rgb("Outline Color", 16777215);
        snap1.outlineOpacity = chams.f("Outline Opacity", 1.0F, 0.0F, 1.0F);

        snap1.colorMode =
                switch (chams.s("Color Mode", "Custom")) {
                    case "Team" ->
                            1;
                    case "Health" ->
                            2;
                    case "Chroma" ->
                            3;
                    default -> 0;
                };
        snap1.colorRgb = chams.rgb("Color", 9075967);
        snap1.chromaSpeed = chams.f("Chroma Speed", 0.3F, 0.0F, 3.0F);
        snap1.hideSelf = chams.b("Hide Self", true);
        snap1.hideTeammates = chams.b("Hide Teammates", false);
        snap1.maxDistance = chams.f("Max Distance", 0.0F, 0.0F, 1024.0F);
        snap1.color2 = chams.rgb("Second Color", 2873855);
        ChamsFx.Tuning tuning =
                new ChamsFx.Tuning(
                        q(chams.f("Rim Strength", 1.0F, 0.0F, 2.0F)),
                        q(chams.f("Skin Detail", 0.35F, 0.0F, 1.0F)),
                        q(chams.f("Brightness", 1.0F, 0.2F, 2.0F)),
                        q(chams.f("Saturation", 1.0F, 0.0F, 2.0F)),
                        chams.b("Fullbright", true),
                        q(chams.f("Animation Speed", 1.0F, 0.0F, 3.0F)),
                        q(chams.f("Outline Width", 2.0F, 0.5F, 6.0F)));
        snap1.tuning = snapx != null && tuning.equals(snapx.tuning) ? snapx.tuning : tuning;
        snap = snap1;
        return snap1;
    }

    private static float q(float f) {
        return Math.round(f * 20.0F) / 20.0F;
    }

    private float f(String string, float f, float g, float h) {
        float i = (Float) this.getSetting(string, f);
        return Float.isNaN(i) ? f : Math.max(g, Math.min(h, i));
    }

    private boolean b(String string, boolean bl) {
        return (Boolean) this.getSetting(string, bl);
    }

    private String s(String string, String string1) {
        String string2 = (String) this.getSetting(string, string1);
        return string2 == null ? string1 : string2;
    }

    private int rgb(String string, int i) {
        return ThemeColors.resolveArgb(this.getSetting(string, ""), 0xFF000000 | i, false)
                & 16777215;
    }

    private String visibleStyle() {
        String string = this.s("Visible Style", "Normal");

        for (String string1 : VISIBLE_STYLES) {
            if (string1.equals(string)) {
                return string;
            }
        }

        return "Normal";
    }

    private String hiddenStyle() {
        String string = this.s("Hidden Style", "Rim");

        for (String string1 : HIDDEN_STYLES) {
            if (string1.equals(string)) {
                return string;
            }
        }

        return "Rim";
    }

    public static boolean isThroughWalls() {
        return active() && snap().throughWalls;
    }

    public static boolean isHideSelf() {
        return INSTANCE == null || snap().hideSelf;
    }

    private static int styleId(String string) {
        return switch (string) {
            case "Skin" -> 0;
            case "Flat" -> 1;
            case "Shaded" -> 2;
            case "Rim" -> 3;
            case "Hologram" -> 4;
            case "Skin Tint" -> 5;
            case "Chrome" -> 6;
            case "Galaxy" -> 7;
            case "Lava" -> 8;
            case "Eclipse" -> 9;
            case "Aurora" -> 10;
            case "Wraith" -> 11;
            default -> -1;
        };
    }

    private static int partMode(String string) {
        return "Styled".equals(string) ? 1 : ("Hidden".equals(string) ? 2 : 0);
    }

    private static String migrate() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject == null
                    || !jsonObject.has("Chams")
                    || !jsonObject.get("Chams").isJsonObject()) {
                return "Chams";
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("Chams");
            if (!jsonObject1.has("values") || !jsonObject1.get("values").isJsonObject()) {
                return "Chams";
            }

            JsonObject jsonObject2 = jsonObject1.getAsJsonObject("values");
            if (!jsonObject2.has("Mode") || jsonObject2.has("Visible Style")) {
                return "Chams";
            }

            ClarityConfig.mutate(
                    jsonObject3 -> {
                        JsonObject jsonObject4 =
                                jsonObject3.getAsJsonObject("Chams").getAsJsonObject("values");
                        boolean bl = "Normal".equals(jsonObject4.get("Mode").getAsString());
                        jsonObject4.addProperty("Visible Style", bl ? "Skin" : "Flat");
                        boolean bl1 =
                                !jsonObject4.has("Through Walls")
                                        || jsonObject4.get("Through Walls").getAsBoolean();
                        jsonObject4.addProperty("Hidden Style", bl1 ? "Same" : "Off");
                        if (bl && jsonObject4.has("Normal Opacity")) {
                            jsonObject4.add("Opacity", jsonObject4.get("Normal Opacity"));
                        }

                        if (!bl
                                && jsonObject4.has("Render Armour")
                                && !jsonObject4.get("Render Armour").getAsBoolean()) {
                            jsonObject4.addProperty("Armour", "Hidden");
                        }

                        if (!bl
                                && jsonObject4.has("Chroma")
                                && jsonObject4.get("Chroma").getAsBoolean()) {
                            jsonObject4.addProperty("Color Mode", "Chroma");
                        }

                        if (!jsonObject4.has("Color")) {
                            jsonObject4.addProperty("Color", "#FF5500");
                        }

                        jsonObject4.remove("Mode");
                        jsonObject4.remove("Normal Opacity");
                        jsonObject4.remove("Render Armour");
                        jsonObject4.remove("Through Walls");
                        jsonObject4.remove("Chroma");
                    });
        } catch (Throwable throwable) {
        }

        return "Chams";
    }

    private static int argb(float f, int i) {
        return Math.max(1, Math.round(f * 255.0F)) << 24 | i & 16777215;
    }

    private static int mixRgb(int i, int j, float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        int k = Math.round((i >> 16 & 0xFF) * (1.0F - f) + (j >> 16 & 0xFF) * f);
        int l = Math.round((i >> 8 & 0xFF) * (1.0F - f) + (j >> 8 & 0xFF) * f);
        int m = Math.round((i & 0xFF) * (1.0F - f) + (j & 0xFF) * f);
        return k << 16 | l << 8 | m;
    }

    private static boolean isTeammate(Entity entity, Entity entity1) {
        PlayerTeam playerTeam = entity.getTeam();
        PlayerTeam playerTeam1 = entity1.getTeam();
        if (playerTeam != null && playerTeam1 != null) {
            String string = playerTeam.getName();
            return string != null && string.equals(playerTeam1.getName());
        } else {
            return false;
        }
    }

    private static int hsvToRgb(float f) {
        float g = (f - (float) Math.floor(f)) * 6.0F;
        int i = (int) g;
        float h = g - i;
        float j = 1.0F - h;
        float k = h;
        float l;
        float m;
        float n;
        switch (i % 6) {
            case 0:
                l = 1.0F;
                m = k;
                n = 0.0F;
                break;
            case 1:
                l = j;
                m = 1.0F;
                n = 0.0F;
                break;
            case 2:
                l = 0.0F;
                m = 1.0F;
                n = k;
                break;
            case 3:
                l = 0.0F;
                m = j;
                n = 1.0F;
                break;
            case 4:
                l = k;
                m = 0.0F;
                n = 1.0F;
                break;
            default:
                l = 1.0F;
                m = 0.0F;
                n = j;
        }

        return (int) (l * 255.0F) << 16 | (int) (m * 255.0F) << 8 | (int) (n * 255.0F);
    }

    public static final class Ctx {
        public int visibleStyle;
        public boolean hidden;
        public boolean outline;
        public int visiblePacked;
        public int hiddenPacked;
        public int outlinePacked;
        public int color2;
        public int armour;
        public int items;
        public boolean armourThroughWalls;
        public boolean itemsThroughWalls;
        public ChamsFx.Tuning tuning;
        public boolean expectBody;
    }

    private static final class Snap {
        int rev;
        long at;
        int visibleStyle;
        int hiddenStyle;
        int armour;
        int items;
        int colorMode;
        boolean hidden;
        boolean outline;
        boolean armourThroughWalls;
        boolean itemsThroughWalls;
        boolean hitFlash;
        boolean separateHidden;
        boolean outlinePlayerColor;
        boolean hideSelf;
        boolean hideTeammates;
        boolean throughWalls;
        boolean castLight;
        float halo;
        float opacity;
        float hiddenOpacity;
        float outlineOpacity;
        float chromaSpeed;
        float maxDistance;
        int colorRgb;
        int hiddenRgb;
        int outlineRgb;
        int flashRgb;
        int color2;
        ChamsFx.Tuning tuning;
    }
}
