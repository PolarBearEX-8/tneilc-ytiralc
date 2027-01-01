package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.modules.visual.CustomChat;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.PlayerSkin;

public final class ChatHud {
    private static final Map<GuiMessage, ChatHud.Wrapped> CACHE = new WeakHashMap<>();
    private static final List<McText.Hit> HITS = new ArrayList<>();
    private static float panelH = 0.0F;
    private static float panelA = 0.0F;
    private static long lastNanos = 0L;
    private static float canvasW = 1.0F;
    private static float canvasH = 1.0F;
    private static final Map<GuiMessage, Optional<PlayerSkin>> SENDERS = new WeakHashMap<>();

    private ChatHud() {}

    public static boolean active() {
        return CustomChat.customRenderer();
    }

    private static boolean focused() {
        return Minecraft.getInstance().gui.screen() instanceof ChatScreen;
    }

    public static boolean animating() {
        if (!active()) {
            return false;
        }

        if (focused()) {
            return true;
        }

        if (panelA > 0.003F) {
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        List<GuiMessage> list = messages(minecraft);
        return list.isEmpty()
                ? false
                : minecraft.gui.hud.getGuiTicks() - ((GuiMessage) list.getFirst()).addedTime()
                        < 205;
    }

    private static List<GuiMessage> messages(Minecraft minecraft) {
        try {
            return AccessorCompat.chatMessages(minecraft.gui.hud.getChat());
        } catch (Throwable throwable) {
            return List.of();
        }
    }

    public static int blurStrength() {
        return active() && CustomChat.bool("Blur", false) && !(panelA <= 0.01F)
                ? Math.round(CustomChat.num("Blur Strength", 2.0F))
                : 0;
    }

    public static void draw(long l, float f, float g) {
        HITS.clear();
        canvasW = f;
        canvasH = g;
        if (active()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.options.chatVisibility().get() != ChatVisiblity.HIDDEN) {
                int i = minecraft.getWindow().getGuiScaledHeight();
                if (i > 0) {
                    float h = g / i;
                    float j = HudStyle.islands() ? Math.min(h, 1.5F) : h;
                    double d = (Double) minecraft.options.chatScale().get();
                    boolean bl = focused();
                    float k = CustomChat.num("Width", 0.0F);
                    float m =
                            (k > 1.0F
                                            ? k
                                            : ChatComponent.getWidth(
                                                            (Double)
                                                                    minecraft
                                                                            .options
                                                                            .chatWidth()
                                                                            .get())
                                                    * (float) d)
                                    * h;
                    float n = CustomChat.num("Text Size", 8.5F) * j * (float) Math.max(0.5, d);
                    float o = n * CustomChat.num("Line Height", 1.32F);
                    float p = 4.0F * j;
                    float q = (2.0F + CustomChat.num("X Offset", 0.0F)) * h;
                    float r = (i - 40 - CustomChat.num("Y Offset", 0.0F)) * h;
                    float s =
                            ChatComponent.getHeight(
                                            bl
                                                    ? (Double)
                                                            minecraft
                                                                    .options
                                                                    .chatHeightFocused()
                                                                    .get()
                                                    : (Double)
                                                            minecraft
                                                                    .options
                                                                    .chatHeightUnfocused()
                                                                    .get())
                                    * (float) d
                                    * h;
                    boolean bl1 = HudStyle.islands();
                    String[] strings =
                            McText.faces(
                                    bl1
                                            ? HudStyle.fontFamily()
                                            : CustomChat.str("Font", "Inter"));
                    boolean bl2 = CustomChat.bool("Text Shadow", false);
                    boolean bl3 = CustomChat.bool("Timestamps", false);
                    String string = bl1 ? "Bubbles" : CustomChat.str("Background", "Panel");
                    float t = Math.max(0.0F, Math.min(1.0F, CustomChat.num("Background Opacity", 0.45F)));
                    float u = CustomChat.num("Corner Radius", 6.0F) * j;
                    int v = ThemeColors.getAccentRgb();
                    int w = ThemeColors.getSurfaceRgb();
                    int x = ThemeColors.getMutedRgb();
                    float y = (float) ((Double) minecraft.options.chatOpacity().get() * 0.9 + 0.1);
                    long z = System.nanoTime();
                    float ba =
                            lastNanos == 0L
                                    ? 0.0F
                                    : Math.min(0.1F, (float) (z - lastNanos) / 1.0E9F);
                    lastNanos = z;
                    float bb = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                    int bc = minecraft.gui.hud.getGuiTicks();
                    float bd =
                            bl3
                                    ? ClarityDraw.textWidth(
                                                    l,
                                                    strings[1],
                                                    n * 0.82F,
                                                    0.0F,
                                                    CustomChat.formatTime(0L))
                                            + 6.0F * j
                                    : 0.0F;
                    float be = bl1 ? n * 0.42F : 1.0F * j;
                    float bf = bl1 ? 3.5F * j : 0.0F;
                    float bg = o * 1.02F;
                    float bh = bl1 ? bg + 5.0F * j : 0.0F;
                    if (bl1) {
                        p = n * 0.95F;
                        n *= 1.06F;
                        o = n * 1.3F;
                        q += 4.0F * j;
                    }

                    float bi = m - bd - bh;
                    float bj = 0.0F;
                    int bk =
                            bl
                                    ? Math.max(
                                            0,
                                            AccessorCompat.chatScroll(minecraft.gui.hud.getChat()))
                                    : 0;

                    record Block(
                            GuiMessage m,
                            List<List<McText.Run>> lines,
                            float alpha,
                            float age,
                            int count,
                            long time) {}

                    ArrayList<Block> arrayList = new ArrayList<>();
                    for (GuiMessage guiMessage : messages(minecraft)) {
                        float bm = bc - guiMessage.addedTime() + bb;
                        float bn;
                        if (bl) {
                            bn = 1.0F;
                        } else {
                            if (bm >= 200.0F) {
                                break;
                            }

                            float bo = Math.max(0.0F, Math.min(1.0F, (1.0F - bm / 200.0F) * 10.0F));
                            bn = bo * bo;
                        }

                        List<List<McText.Run>> list2 = wrapped(l, guiMessage, strings, n, bi - p);
                        if (bk > 0) {
                            bk -= list2.size();
                            if (bk >= 0) {
                                continue;
                            }
                        }

                        float bp = list2.size() * o;
                        if (bj + bp > s + 0.5F && !arrayList.isEmpty()) {
                            break;
                        }

                        bj += bp + (string.equals("Bubbles") ? be * 2.0F + bf : 0.0F);
                        arrayList.add(
                                new Block(
                                        guiMessage,
                                        list2,
                                        bn * y,
                                        bm,
                                        CustomChat.countOf(guiMessage),
                                        CustomChat.timeOf(guiMessage)));
                    }

                    float bz = 1.0F - (float) Math.exp(-ba * 14.0F);
                    float ca = arrayList.isEmpty() ? 0.0F : bj + p * 2.0F;
                    float cb = 0.0F;

                    for (Block var72 : (Iterable<Block>) arrayList) {
                        cb = Math.max(cb, var72.alpha);
                    }

                    panelH =
                            panelH
                                    + (ca - panelH)
                                            * (CustomChat.str("Animation", "Slide")
                                                            .equals("None")
                                                    ? 1.0F
                                                    : bz);
                    panelA = panelA + (cb - panelA) * bz;
                    if (arrayList.isEmpty() && panelA < 0.003F) {
                        panelH = 0.0F;
                    } else {
                        if ("Panel".equals(string) && panelH > 1.0F && panelA > 0.003F) {
                            float cc = q;
                            float ce = m + p * 2.0F;
                            float cf = r - panelH;
                            float bq = panelH;
                            background(l, cc, cf, ce, bq, u, panelA, t, w, v);
                        }

                        float cd = r - p;

                        for (Block var76 : (Iterable<Block>) arrayList) {
                            float cg = var76.lines.size() * o;
                            float br = CustomChat.entryProgress(var76.age);
                            float bs = CustomChat.slideOffset(br) * j;
                            float bt = var76.alpha * CustomChat.fadeFactor(br);
                            float bu = cd - cg;
                            PlayerSkin playerSkin = null;
                            if (!"Bubbles".equals(string)) {
                                if ("Lines".equals(string)) {
                                    ClarityDraw.fillRRect(
                                            l,
                                            q + bs,
                                            bu,
                                            m + p * 2.0F,
                                            cg,
                                            0.0F,
                                            tintA(w, t * bt));
                                }
                            } else {
                                float bv = 0.0F;

                                for (List list : var76.lines) {
                                    bv = Math.max(bv, McText.width(l, strings, n, list));
                                }

                                float ci =
                                        Math.min(
                                                m + p * 2.0F,
                                                bd
                                                        + bv
                                                        + p * 2.0F
                                                        + (var76.count > 1 ? 26.0F * j : 0.0F));
                                if (bl1) {
                                    playerSkin = sender(minecraft, var76.m);
                                    if (playerSkin != null) {
                                        ci += bh - p * 0.45F;
                                    }

                                    float ck = cg + be * 2.0F;
                                    HudStyle.panel(
                                            l,
                                            q + bs,
                                            bu - be,
                                            ci,
                                            ck,
                                            Math.min(ck * 0.5F, (o + be * 2.0F) * 0.5F),
                                            bt);
                                    if (playerSkin != null) {
                                        MinimapHud.head(
                                                l,
                                                minecraft,
                                                playerSkin,
                                                q + bs + p * 0.55F,
                                                bu + (o - bg) * 0.5F,
                                                bg,
                                                bg * 0.5F,
                                                bt);
                                    }
                                } else {
                                    background(
                                            l,
                                            q + bs,
                                            bu - 1.0F * j,
                                            ci,
                                            cg + 2.0F * j,
                                            Math.min(u, (cg + 2.0F * j) / 2.0F),
                                            bt,
                                            t,
                                            w,
                                            v);
                                }
                            }

                            if (CustomChat.bool("Accent Bar", false)) {
                                ClarityDraw.fillRRect(
                                        l,
                                        q + bs + 1.0F * j,
                                        bu + 1.0F * j,
                                        1.5F * j,
                                        cg - 2.0F * j,
                                        1.0F * j,
                                        tintA(v, 0.9F * bt));
                            }

                            float ch = q + p + bs + (playerSkin != null ? bh - p * 0.45F : 0.0F);
                            if (bl3 && var76.time > 0L) {
                                ClarityDraw.text(
                                        l,
                                        strings[1],
                                        n * 0.82F,
                                        0.0F,
                                        tintA(x, 0.85F * bt),
                                        17,
                                        ch,
                                        bu + o / 2.0F,
                                        CustomChat.formatTime(var76.time));
                            }

                            float cj = bu + o / 2.0F;
                            float cl = ch + bd;

                            for (List list1 : var76.lines) {
                                cl =
                                        McText.draw(
                                                l,
                                                strings,
                                                n,
                                                list1,
                                                ch + bd,
                                                cj,
                                                bt,
                                                bl2,
                                                bl ? HITS : null);
                                cj += o;
                            }

                            if (var76.count > 1) {
                                String string1 = String.valueOf(var76.count);
                                String string2 = "x" + string1;
                                float cm = n * 0.78F;
                                float bw =
                                        ClarityDraw.textWidth(l, strings[2], cm, 0.0F, string2)
                                                + 7.0F * j;
                                float bx = cl + 4.0F * j;
                                float by = cj - o;
                                ClarityDraw.fillRRect(
                                        l,
                                        bx,
                                        by - cm * 0.68F,
                                        bw,
                                        cm * 1.36F,
                                        cm * 0.68F,
                                        tintA(v, 0.28F * bt));
                                ClarityDraw.text(
                                        l,
                                        strings[2],
                                        cm,
                                        0.0F,
                                        tintA(v, bt),
                                        18,
                                        bx + bw / 2.0F,
                                        by,
                                        string2);
                            }

                            cd = bu - ("Bubbles".equals(string) ? be * 2.0F + bf : 0.0F);
                        }

                        if (bl) {
                            drawHover(l, strings, n, j);
                        }
                    }
                }
            }
        }
    }

    private static void background(
            long l, float f, float g, float h, float i, float j, float k, float m, int n, int o) {
        if (!LiquidGlass.panel(l, "Custom Chat", f, g, h, i, j, k)) {
            boolean bl =
                    CustomChat.bool("Blur", false)
                            && HudElements.fillBlurRRect(l, f, g, h, i, j, k);
            ClarityDraw.fillRRect(
                    l, f, g, h, i, j, tintA(n, (bl ? CustomChat.num("Blur Tint", 0.35F) : m) * k));
            HudFx.panel(l, "Custom Chat", f, g, h, i, j, k);
            if (CustomChat.bool("Border", false)) {
                ClarityDraw.strokeRRect(
                        l,
                        f,
                        g,
                        h,
                        i,
                        j,
                        1.0F,
                        tintA(mix(ThemeColors.getBorderRgb(), o, 0.15F), 0.8F * k));
            }
        }
    }

    private static List<List<McText.Run>> wrapped(long l, GuiMessage guiMessage, String[] strings, float f, float g) {
        String string4 = strings[0];
        int i = Math.round(f * 10.0F);
        String string3 = String.valueOf(Math.round(g));
        String string2 = String.valueOf(i);
        String string1 = String.valueOf(string4);
        String string = string1 + "|" + string2 + "|" + string3;
        ChatHud.Wrapped wrapped = (ChatHud.Wrapped) CACHE.get(guiMessage);
        if (wrapped != null && wrapped.key.equals(string)) {
            return wrapped.lines;
        }

        List list = McText.runs(guiMessage.content(), 16777215);
        List<List<McText.Run>> list1 = McText.wrap(l, strings, f, list, Math.max(20.0F, g));
        CACHE.put(guiMessage, new ChatHud.Wrapped(string, list1));
        return list1;
    }

    private static PlayerSkin sender(Minecraft minecraft, GuiMessage guiMessage) {
        Optional<PlayerSkin> optional = SENDERS.get(guiMessage);
        if (optional != null) {
            return (PlayerSkin) optional.orElse(null);
        }

        PlayerSkin playerSkin = null;

        try {
            String string = guiMessage.content().getString();
            int i = 41;

            for (PlayerInfo playerInfo : minecraft.getConnection().getOnlinePlayers()) {
                String string1 = NameProtect.maybeReplace(playerInfo.getProfile().name());
                int j = string1.length() < 3 ? -1 : string.indexOf(string1);
                if (j >= 0
                        && j < i
                        && (j <= 0
                                || !Character.isLetterOrDigit(string.charAt(j - 1))
                                        && string.charAt(j - 1) != '_')) {
                    String string2 = string.substring(j + string1.length()).stripLeading();
                    if (!string2.isEmpty() && ">:»›➤→|]".indexOf(string2.charAt(0)) >= 0) {
                        i = j;
                        playerSkin = playerInfo.getSkin();
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        SENDERS.put(guiMessage, Optional.ofNullable(playerSkin));
        return playerSkin;
    }

    private static float[] mouse() {
        Minecraft minecraft = Minecraft.getInstance();
        double d = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double e = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        float f = canvasH / Math.max(1, minecraft.getWindow().getGuiScaledHeight());
        return new float[] {(float) d * f, (float) e * f};
    }

    private static Style styleAt(float f, float g) {
        for (McText.Hit hit : (Iterable<McText.Hit>) HITS) {
            if (f >= hit.x() && f <= hit.x() + hit.w() && g >= hit.y() && g <= hit.y() + hit.h()) {
                return hit.style();
            }
        }

        return null;
    }

    public static Style hovered() {
        if (active() && !HITS.isEmpty()) {
            float[] f = mouse();
            return styleAt(f[0], f[1]);
        } else {
            return null;
        }
    }

    private static void drawHover(long l, String[] strings, float f, float g) {
        Style style = hovered();
        if (style != null && style.getHoverEvent() instanceof ShowText showText) {
            float[] o = mouse();
            List list = McText.runs(showText.value(), 16777215);
            List<List<McText.Run>> list1 = McText.wrap(l, strings, f, list, 220.0F * g);
            float h = f * 1.35F;
            float i = 5.0F * g;
            float j = 0.0F;

            for (List list2 : list1) {
                j = Math.max(j, McText.width(l, strings, f, list2));
            }

            float p = j + i * 2.0F;
            float q = list1.size() * h + i * 2.0F;
            float k = Math.min(o[0] + 10.0F * g, canvasW - p - 4.0F);
            float m = Math.max(4.0F, o[1] - q - 6.0F * g);
            ClarityDraw.fillRRect(
                    l, k, m, p, q, 6.0F * g, tintA(ThemeColors.getSurfaceRgb(), 0.95F));
            ClarityDraw.strokeRRect(
                    l, k, m, p, q, 6.0F * g, 1.0F, tintA(ThemeColors.getAccentRgb(), 0.6F));
            float n = m + i + h / 2.0F;

            for (List list3 : list1) {
                McText.draw(l, strings, f, list3, k + i, n, 1.0F, false, null);
                n += h;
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

    private record Wrapped(String key, List<List<McText.Run>> lines) {}
}
