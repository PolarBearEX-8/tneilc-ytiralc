package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import dev.clarity.clickgui.Anim;
import dev.clarity.clickgui.Canvas;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import dev.clarity.clickgui.KeyNames;
import dev.clarity.clickgui.NvgCanvas;
import dev.clarity.util.Chroma;
import dev.clarity.util.ThemeColors;
import dev.clarity.util.UiSounds;

public final class HudEditorPanel {
    static final int BG = 657932;
    static final int WHITE = 16777215;
    static final int MUTED = 10132132;
    private static final int CARD = 1513243;
    private static final int LINE = 2434346;
    private static final int TRACK = 3158070;
    private static final int RED = 16743045;
    private static final float BG_A = 0.96F;
    private static final float BAR_H = 44.0F;
    private static final float BAR_IN = 6.0F;
    private static final float BAR_BOTTOM = 10.0F;
    private static final float CARD_W = 284.0F;
    private static final float CARD_R = 24.0F;
    private static final float HEAD_H = 54.0F;
    private static final float PAD = 10.0F;
    private static final float ROW = 36.0F;
    private static final float ROW_RANGE = 48.0F;
    private static final float SEC_H = 30.0F;
    private static final float LIST_W = 500.0F;
    private static final float LIST_ROW = 33.0F;
    private static final float POP_ROW = 27.0F;
    private static final float POP_PAD = 6.0F;
    private static final int POP_MAX_ROWS = 8;
    private static final int[] SWATCHES =
            new int[] {
                16777215, 16733296, 16752451, 16106818, 3921530, 3065343, 8037111, 11820287,
                16743094, 1052688
            };
    private static final Set<String> ISLANDS_SETS =
            Set.of(
                    "Panel",
                    "Liquid Glass",
                    "Shape",
                    "Panel Border",
                    "Glow & Shadow",
                    "Highlights",
                    "Panel Pattern",
                    "Text Effects");
    private static NvgCanvas canvas;
    private static Canvas lastCanvas;
    private static long canvasVg;
    private static ConfigStore store;
    private static final Anim AN = new Anim();
    private static long lastNanos;
    private static String selected;
    private static String shown;
    private static boolean listOpen;
    private static float scroll;
    private static float scrollTarget;
    private static float contentH;
    private static float bodyTop;
    private static float bodyBot;
    private static float cardX;
    private static float cardY;
    private static float cardH;
    private static float movedX = Float.NaN;
    private static float movedY = Float.NaN;
    private static float listScroll;
    private static float listScrollTarget;
    private static float listMax;
    private static boolean cardDrag;
    private static float grabX;
    private static float grabY;
    private static String focusText;
    private static String textBuf = "";
    private static String openColor;
    private static String listen;
    private static String dragSlider;
    private static String dragHsv;
    private static int dragHsvPart;
    private static float dragX0;
    private static float dragW;
    private static double dragMin;
    private static double dragMax;
    private static double dragStep;
    private static boolean mouseDown;
    private static final Map<String, float[]> HSV = new HashMap<>();
    private static final Set<String> SECTION_FLIP = new HashSet<>();
    private static String popId;
    private static String popCur;
    private static List<String> popOpts;
    private static Consumer<String> popPick;
    private static float popX;
    private static float popY;
    private static float popW;
    private static float popH;
    private static float popScroll;
    private static String note;
    private static long noteAt;
    private static float lastW = 1280.0F;
    private static float lastH = 720.0F;
    private static float lastMx;
    private static float lastMy;
    private static final List<HudEditorPanel.Hit> HITS = new ArrayList<>();
    private static final List<float[]> AREAS = new ArrayList<>();
    private static String lastTipA = "";
    private static String lastTipB = "";
    private static final float PICK_H = 122.0F;

    private HudEditorPanel() {}

    public static boolean isHudModule(String string) {
        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(string);
        return module != null && ("HUD".equals(module.category) || "Custom Chat".equals(string));
    }

    public static void select(String string) {
        commitText();
        closePop();
        openColor = null;
        listen = null;
        if (string != null && isHudModule(string)) {
            if (!string.equals(selected)) {
                scrollTarget = 0.0F;
                scroll = 0.0F;
                movedY = Float.NaN;
                movedX = Float.NaN;
                if (selected == null) {
                    AN.reset("cardX");
                }

                AN.set("body", 0.0F);
            }

            shown = string;
            selected = string;
            listOpen = false;
        } else {
            selected = null;
        }
    }

    public static String selected() {
        return selected;
    }

    public static void reset() {
        shown = null;
        selected = null;
        note = null;
        listen = null;
        openColor = null;
        dragHsv = null;
        dragSlider = null;
        focusText = null;
        listOpen = false;
        cardDrag = false;
        mouseDown = false;
        movedY = Float.NaN;
        movedX = Float.NaN;
        AN.set("card", 0.0F);
        AN.set("list", 0.0F);
        closePop();
        HudHistory.clear();
    }

    static void openList() {
        listOpen = true;
        selected = null;
    }

    static void dismiss() {
        select(null);
        listOpen = false;
    }

    static void say(String string) {
        note = string;
        noteAt = System.currentTimeMillis();
    }

    static ConfigStore store() {
        if (store == null) {
            store = new ConfigStore(GuiData.get());
        }

        return store;
    }

    static List<String> hudModules() {
        GuiData guiData = GuiData.get();
        ArrayList<String> arrayList = new ArrayList<>();

        for (GuiData.Module module : guiData.categories.getOrDefault("HUD", List.of())) {
            arrayList.add(module.name);
        }

        if (guiData.modules.containsKey("Custom Chat") && !arrayList.contains("Custom Chat")) {
            arrayList.add("Custom Chat");
        }

        return arrayList;
    }

    static String title(String string) {
        return switch (string) {
            case "HUD" ->
                    "HUD & Info Bar";
            case "ArrayList" ->
                    "Module List";
            case "Target Hud" ->
                    "Target HUD";
            case "BPS" ->
                    "Speed";
            default -> string;
        };
    }

    private static Canvas canvas(long l) {
        if (canvas == null || canvasVg != l) {
            canvas = new NvgCanvas(l);
            canvasVg = l;
        }

        canvas.begin(1, 1);
        canvas.setFontFamily("Outfit");
        return canvas;
    }

    static int a(int i, float f) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F) << 24 | i & 16777215;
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

    private static float luma(int i) {
        return (0.299F * (i >> 16 & 0xFF) + 0.587F * (i >> 8 & 0xFF) + 0.114F * (i & 0xFF))
                / 255.0F;
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    private static boolean in(float f, float g, float h, float i, float j, float k) {
        return f >= h && f <= h + j && g >= i && g <= i + k;
    }

    public static void draw(long l, float f, float g, float h, float i) {
        draw(canvas(l), f, g, h, i);
    }

    public static void draw(Canvas canvas, float f, float g, float h, float i) {
        HITS.clear();
        AREAS.clear();
        lastCanvas = canvas;
        lastW = f;
        lastH = g;
        long l = System.nanoTime();
        float j = lastNanos == 0L ? 0.016666668F : (float) (l - lastNanos) / 1.0E9F;
        lastNanos = l;
        AN.frame(j, 1.0F);
        if (mouseDown && dragSlider != null) {
            updateSlider(h);
        }

        if (mouseDown && dragHsv != null) {
            updateHsv(h);
        }

        if (cardDrag && mouseDown) {
            movedX = h - grabX;
            movedY = i - grabY;
        }

        if (selected != null && GuiData.get().modules.get(selected) == null) {
            selected = null;
        }

        float k = AN.to("busy", HudLayout.draggingElement() ? 1.0F : 0.0F, 16.0F);
        drawBar(canvas, f, g, h, i, k);
        drawList(canvas, f, g, h, i, k);
        drawCard(canvas, f, g, h, i, k);
        if (popId != null) {
            drawPop(canvas, h, i);
        }
    }

    private static void panel(Canvas canvas, float f, float g, float h, float i, float j) {
        canvas.shadow(f, g + 5.0F, h, i, j, 26.0F, a(0, 0.42F));
        canvas.rect(f, g, h, i, j, a(657932, 0.96F));
    }

    private static void drawBar(Canvas canvas, float f, float g, float h, float i, float bt) {
        float j = 32.0F;
        float k = g - 10.0F - 44.0F;
        float l = k + 22.0F;
        float m = 12.5F;
        List<String> list = designs();
        String string =
                String.valueOf(
                        cur(
                                "HUD",
                                (GuiData.Module) GuiData.get().modules.get("HUD"),
                                "Design"));
        int n = 0;

        for (String string1 : hudModules()) {
            if (store().isEnabled(string1)) {
                n++;
            }
        }

        String string6 = String.valueOf(n);
        float bn =
                35.0F
                        + canvas.textWidth("inter-med", 12.5F, "Elements")
                        + 8.0F
                        + Math.max(20.0F, canvas.textWidth("inter-sb", 10.5F, string6) + 12.0F)
                        + 6.0F;
        float[] o = new float[list.size()];
        float p = 0.0F;

        for (int q = 0; q < o.length; q++) {
            p += o[q] = canvas.textWidth("inter-med", 12.5F, (String) list.get(q)) + 26.0F;
        }

        float bo = 35.0F + canvas.textWidth("inter-med", 12.5F, "Tidy up") + 14.0F;
        float r = canvas.textWidth("inter-sb", 12.5F, "Done") + 36.0F;
        float s = 6.0F;
        float t = 12.0F + bn + 6.0F + p + 6.0F + bo + 6.0F + 32.0F + 6.0F + r;
        String string2 = null;
        String string3 = "";
        if (HudLayout.draggingElement()) {
            string2 = title(HudLayout.activeId());
            string3 = HudLayout.activeHint();
        } else if (note != null) {
            if (System.currentTimeMillis() - noteAt > 1500L) {
                note = null;
            } else {
                string2 = note;
            }
        }

        if (string2 != null) {
            lastTipA = string2;
            lastTipB = string3;
        }

        float u = AN.to("tip", string2 != null ? 1.0F : 0.0F, 15.0F);
        float v = canvas.textWidth("inter-sb", 12.5F, lastTipA);
        float w = lastTipB.isEmpty() ? 0.0F : 10.0F + canvas.textWidth("inter", 12.0F, lastTipB);
        float x = AN.to("barW", string2 != null ? v + w + 40.0F : t, 17.0F);
        float y = (f - x) / 2.0F;
        panel(canvas, y, k, x, 44.0F, 22.0F);
        AREAS.add(new float[] {y, k, x, 44.0F});
        canvas.save();
        canvas.scissor(y + 2.0F, k, x - 4.0F, 44.0F);
        if (u > 0.01F) {
            canvas.save();
            canvas.alpha(clamp(u * 2.0F - 1.0F, 0.0F, 1.0F));
            float z = f / 2.0F - (v + w) / 2.0F;
            canvas.text("inter-sb", 12.5F, z, l + 0.5F, 17, a(16777215, 1.0F), lastTipA);
            if (w > 0.0F) {
                canvas.text(
                        "inter",
                        12.0F,
                        z + v + 10.0F,
                        l + 0.5F,
                        17,
                        a(10132132, 1.0F),
                        lastTipB);
            }

            canvas.restore();
        }

        if (u < 0.99F) {
            canvas.save();
            canvas.alpha(clamp(1.0F - u * 2.0F, 0.0F, 1.0F));
            boolean bl1 = string2 == null;
            float ba = f / 2.0F - t / 2.0F + 6.0F;
            float bb = k + 6.0F;
            float bc = AN.to("bl", listOpen ? 1.0F : 0.0F, 18.0F);
            barButton(
                    canvas,
                    "list",
                    ba,
                    bb,
                    bn,
                    32.0F,
                    h,
                    i,
                    bc,
                    bl1,
                    () -> {
                        boolean bl3 = !listOpen;
                        select(null);
                        listOpen = bl3;
                    });
            int bd = mix(16777215, 657932, bc);

            for (int be = 0; be < 4; be++) {
                canvas.rect(
                        ba + 14.0F + be % 2 * 7.0F,
                        l - 6.5F + be / 2 * 7.0F,
                        5.5F,
                        5.5F,
                        1.8F,
                        a(bd, 0.9F));
            }

            float bp = ba + 14.0F + 13.0F + 8.0F;
            bp += canvas.text("inter-med", 12.5F, bp, l + 0.5F, 17, a(bd, 1.0F), "Elements") + 8.0F;
            float bf = ba + bn - 6.0F - bp;
            canvas.rect(bp, l - 10.0F, bf, 20.0F, 10.0F, a(mix(3158070, 14277086, bc), 1.0F));
            canvas.text("inter-sb", 10.5F, bp + bf / 2.0F, l + 0.5F, 18, a(bd, 1.0F), string6);
            ba += bn + 6.0F;
            canvas.rect(ba, bb, p, 32.0F, 16.0F, a(1513243, 1.0F));
            int bg = Math.max(0, list.indexOf(string));
            float bh = ba;
            float bi = 0.0F;

            for (int bj = 0; bj < bg; bj++) {
                bi += o[bj];
            }

            float bq = AN.to("segX", bi, 18.0F);
            float bk = AN.to("segW", o[bg], 18.0F);
            canvas.rect(ba + bq, bb, bk, 32.0F, 16.0F, a(16777215, 1.0F));

            for (int bl = 0; bl < o.length; bl++) {
                String string4 = (String) list.get(bl);
                Anim anim = AN;
                String string5 = String.valueOf(string4);
                float bm =
                        anim.to(
                                "sg:" + string5,
                                bl == bg ? 1.0F : (in(h, i, bh, bb, o[bl], 32.0F) ? 0.5F : 0.0F),
                                18.0F);
                canvas.text(
                        "inter-med",
                        12.5F,
                        bh + o[bl] / 2.0F,
                        l + 0.5F,
                        18,
                        a(bl == bg ? mix(16777215, 657932, bm) : mix(10132132, 16777215, bm), 1.0F),
                        string4);
                if (bl1) {
                    HITS.add(
                            new HudEditorPanel.Hit(
                                    bh,
                                    bb,
                                    o[bl],
                                    32.0F,
                                    () -> {
                                        if (!string4.equals(string)) {
                                            change(
                                                    "HUD",
                                                    null,
                                                    () -> set("HUD", "Design", string4));
                                        }
                                    },
                                    null));
                }

                bh += o[bl];
            }

            ba += p + 6.0F;
            barButton(canvas, "tidy", ba, bb, bo, 32.0F, h, i, 0.0F, bl1, HudLayout::tidy);

            for (int br = 0; br < 3; br++) {
                canvas.rect(
                        ba + 14.0F,
                        l - 5.5F + br * 4.6F,
                        br == 0 ? 13.0F : (br == 1 ? 8.0F : 10.5F),
                        2.0F,
                        1.0F,
                        a(16777215, 0.9F));
            }

            canvas.text(
                    "inter-med",
                    12.5F,
                    ba + 14.0F + 13.0F + 8.0F,
                    l + 0.5F,
                    17,
                    a(16777215, 1.0F),
                    "Tidy up");
            ba += bo + 6.0F;
            boolean bl2 = HudHistory.canUndo();
            barButton(
                    canvas,
                    "undo",
                    ba,
                    bb,
                    32.0F,
                    32.0F,
                    h,
                    i,
                    0.0F,
                    bl1 && bl2,
                    HudEditorPanel::undo);
            undoIcon(
                    canvas,
                    ba + 16.0F,
                    l,
                    a(16777215, AN.to("undoA", bl2 ? 0.95F : 0.28F, 14.0F)));
            ba += 38.0F;
            float bs = AN.to("doneH", in(h, i, ba, bb, r, 32.0F) ? 1.0F : 0.0F, 18.0F);
            canvas.rect(ba, bb, r, 32.0F, 16.0F, a(mix(16777215, 14277086, bs), 1.0F));
            canvas.text("inter-sb", 12.5F, ba + r / 2.0F, l + 0.5F, 18, a(657932, 1.0F), "Done");
            if (bl1) {
                HITS.add(new HudEditorPanel.Hit(ba, bb, r, 32.0F, HudLayout::exit, null));
            }

            canvas.restore();
        }

        canvas.restore();
    }

    private static void barButton(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            boolean bl,
            HudEditorPanel.Action action) {
        Anim anim = AN;
        String string1 = String.valueOf(string);
        float m = anim.to("bb:" + string1, bl && in(j, k, f, g, h, i) ? 1.0F : 0.0F, 18.0F);
        canvas.rect(f, g, h, i, i / 2.0F, a(mix(mix(1513243, 2500139, m), 16777215, l), 1.0F));
        if (bl) {
            HITS.add(new HudEditorPanel.Hit(f, g, h, i, action, null));
        }
    }

    private static List<String> designs() {
        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get("HUD");
        if (module != null) {
            for (GuiData.Setting setting : module.settings) {
                if ("Design".equals(setting.name)) {
                    return setting.options();
                }
            }
        }

        return List.of("Modern");
    }

    static void undo() {
        commitText();
        closePop();
        HSV.clear();
        if (HudHistory.undo(store())) {
            UiSounds.tick(0.6F);
        }
    }

    private static void drawList(Canvas canvas, float f, float g, float h, float i, float j) {
        float k = AN.to("list", listOpen ? 1.0F : 0.0F, 17.0F);
        if (!(k < 0.01F)) {
            List<String> list = hudModules();
            int l = (list.size() + 1) / 2;
            int m = 0;

            for (String string : (Iterable<String>) list) {
                if (store().isEnabled(string)) {
                    m++;
                }
            }

            float bd = 44.0F;
            float be = 34.0F;
            float n = l * 33.0F;
            float o = Math.min(n, g - 10.0F - 44.0F - 24.0F - bd - be);
            float p = Math.min(500.0F, f - 24.0F);
            float q = bd + o + be;
            float r = (f - p) / 2.0F;
            float s = g - 10.0F - 44.0F - 9.0F - q;
            listMax = Math.max(0.0F, n - o);
            listScrollTarget = clamp(listScrollTarget, 0.0F, listMax);
            listScroll = listScroll + (listScrollTarget - listScroll) * 0.35F;
            boolean bl = listOpen && popId == null;
            canvas.save();
            canvas.alpha(k * (1.0F - j));
            canvas.translate(0.0F, (1.0F - k) * 10.0F);
            panel(canvas, r, s, p, q, 24.0F);
            if (listOpen && j < 0.5F) {
                AREAS.add(new float[] {r, s, p, q});
            }

            canvas.text("inter-sb", 14.5F, r + 20.0F, s + 24.0F, 17, a(16777215, 1.0F), "Elements");
            String string7 = "inter";
            float bf = r + p - 20.0F;
            float bg = s + 24.0F;
            int bh = a(10132132, 1.0F);
            String string3 = String.valueOf(list.size());
            String string2 = String.valueOf(m);
            canvas.text(string7, 12.0F, bf, bg, 20, bh, string2 + " of " + string3 + " on");
            float t = s + bd;
            float u = (p - 20.0F) / 2.0F;
            canvas.save();
            canvas.scissor(r, t, p, o);

            for (int v = 0; v < list.size(); v++) {
                String string1 = (String) list.get(v);
                float w = r + 10.0F + v / l * u;
                float x = t + v % l * 33.0F - listScroll;
                if (!(x + 33.0F < t) && !(x > t + o)) {
                    boolean bl1 = store().isEnabled(string1);
                    boolean bl2 = bl && in(h, i, w, x, u, 33.0F) && in(h, i, r, t, p, o);
                    Anim anim = AN;
                    String string4 = String.valueOf(string1);
                    float y = anim.to("lh:" + string4, bl2 ? 1.0F : 0.0F, 18.0F);
                    anim = AN;
                    String string5 = String.valueOf(string1);
                    float z = anim.to("lo:" + string5, bl1 ? 1.0F : 0.0F, 14.0F);
                    float ba = x + 16.5F;
                    if (y > 0.01F) {
                        canvas.rect(w, x + 1.0F, u - 2.0F, 31.0F, 15.5F, a(1513243, y));
                    }

                    canvas.text(
                            "inter-med",
                            12.5F,
                            w + 12.0F,
                            ba + 0.5F,
                            17,
                            a(mix(10132132, 16777215, z), 1.0F),
                            title(string1));
                    String string6 = String.valueOf(string1);
                    drawSwitch(canvas, "ls:" + string6, w + u - 12.0F - 28.0F, ba, bl1);
                    float bb = Math.max(x, t);
                    float bc = Math.min(x + 33.0F, t + o);
                    if (bl && bc - bb > 4.0F) {
                        HITS.add(
                                new HudEditorPanel.Hit(
                                        w,
                                        bb,
                                        u - 50.0F,
                                        bc - bb,
                                        () -> select(string1),
                                        () -> toggleEnabled(string1)));
                        HITS.add(
                                new HudEditorPanel.Hit(
                                        w + u - 50.0F,
                                        bb,
                                        48.0F,
                                        bc - bb,
                                        () -> toggleEnabled(string1),
                                        null));
                    }
                }
            }

            canvas.restore();
            canvas.text(
                    "inter",
                    11.5F,
                    r + 20.0F,
                    s + q - be / 2.0F - 1.0F,
                    17,
                    a(10132132, 0.85F),
                    "Click a name for its settings. Drag anything on screen to move it.");
            canvas.restore();
        }
    }

    private static void drawCard(Canvas canvas, float f, float g, float h, float i, float j) {
        float k = AN.to("card", selected != null ? 1.0F : 0.0F, 17.0F);
        if (!(k < 0.01F) && shown != null) {
            GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(shown);
            if (module != null) {
                boolean bl = selected != null;
                float l = Math.min(500.0F, g - 10.0F - 44.0F - 24.0F);
                float m =
                        AN.to(
                                "cardH",
                                Math.min(l, 54.0F + Math.max(50.0F, contentH) + 10.0F),
                                20.0F);
                float[] n = cardPos(f, g, m);
                if (cardDrag) {
                    AN.set("cardX", n[0]);
                    AN.set("cardY", n[1]);
                } else if (k < 0.05F) {
                    AN.set("cardX", n[0]);
                    AN.set("cardY", n[1]);
                }

                float o = cardX = AN.to("cardX", n[0], 16.0F);
                float p = cardY = AN.to("cardY", n[1], 16.0F);
                cardH = m;
                canvas.save();
                canvas.alpha(k * (1.0F - j));
                canvas.translate(0.0F, (1.0F - k) * 8.0F);
                panel(canvas, o, p, 284.0F, m, 24.0F);
                if (bl) {
                    if (j < 0.5F) {
                        AREAS.add(new float[] {o, p, 284.0F, m});
                    }

                    HITS.add(
                            new HudEditorPanel.Hit(
                                    o,
                                    p,
                                    284.0F,
                                    54.0F,
                                    () -> {
                                        cardDrag = true;
                                        grabX = lastMx - cardX;
                                        grabY = lastMy - cardY;
                                    },
                                    null));
                }

                String string = shown;
                float q = p + 27.0F + 1.0F;
                float r = 26.0F;
                float s = o + 284.0F - 14.0F - r;
                float t =
                        AN.to("closeH", bl && in(h, i, s, q - r / 2.0F, r, r) ? 1.0F : 0.0F, 18.0F);
                canvas.circle(s + r / 2.0F, q, r / 2.0F, a(mix(1513243, 3158070, t), 1.0F));
                float u = 3.6F;
                canvas.line(
                        s + r / 2.0F - u, q - u, s + r / 2.0F + u, q + u, 1.6F, a(16777215, 0.85F));
                canvas.line(
                        s + r / 2.0F + u, q - u, s + r / 2.0F - u, q + u, 1.6F, a(16777215, 0.85F));
                float v = s - 10.0F - 32.0F;
                String string1 = String.valueOf(string);
                drawSwitch(
                        canvas, "hdr:" + string1, v, q, 32.0F, 18.0F, store().isEnabled(string));
                canvas.text(
                        "inter-sb",
                        15.5F,
                        o + 20.0F,
                        q + 0.5F,
                        17,
                        a(16777215, 1.0F),
                        ellipsize(canvas, "inter-sb", 15.5F, title(string), v - o - 30.0F));
                if (bl) {
                    HITS.add(
                            new HudEditorPanel.Hit(
                                    v - 6.0F,
                                    q - 14.0F,
                                    44.0F,
                                    28.0F,
                                    () -> toggleEnabled(string),
                                    null));
                    HITS.add(
                            new HudEditorPanel.Hit(
                                    s - 2.0F,
                                    q - r / 2.0F - 2.0F,
                                    r + 4.0F,
                                    r + 4.0F,
                                    () -> select(null),
                                    null));
                }

                bodyTop = p + 54.0F;
                bodyBot = p + m - 10.0F;
                canvas.save();
                canvas.scissor(o, bodyTop, 284.0F, Math.max(0.0F, bodyBot - bodyTop));
                canvas.alpha(AN.to("body", 1.0F, 14.0F));
                drawSettings(canvas, string, module, o + 10.0F, 264.0F, h, i, bl);
                canvas.restore();
                float w = bodyBot - bodyTop;
                if (scroll > 1.0F) {
                    canvas.gradient(
                            o + 6.0F,
                            bodyTop,
                            272.0F,
                            14.0F,
                            0.0F,
                            a(657932, 1.0F),
                            a(657932, 0.0F),
                            false);
                }

                if (scroll < contentH - w - 1.0F) {
                    canvas.gradient(
                            o + 6.0F,
                            bodyBot - 18.0F,
                            272.0F,
                            18.0F,
                            0.0F,
                            a(657932, 0.0F),
                            a(657932, 1.0F),
                            false);
                    float x = Math.max(24.0F, w * w / contentH);
                    float y = bodyTop + (w - x) * (scroll / Math.max(1.0F, contentH - w));
                    canvas.rect(o + 284.0F - 6.0F, y, 2.5F, x, 1.25F, a(16777215, 0.22F));
                }

                canvas.restore();
            }
        }
    }

    private static float[] cardPos(float f, float g, float h) {
        float i = Math.max(10.0F, f - 284.0F - 10.0F);
        float j = Math.max(10.0F, g - 10.0F - 44.0F - 10.0F - h);
        if (!Float.isNaN(movedX)) {
            return new float[] {clamp(movedX, 10.0F, i), clamp(movedY, 10.0F, j)};
        }

        float[] k = HudLayout.rectOf(shown);
        if (k == null) {
            return new float[] {i - 20.0F, clamp((g - h) / 2.0F - 20.0F, 10.0F, j)};
        }

        float l = HudStyle.scale();
        float m = k[0] * l;
        float n = k[1] * l;
        float o = k[2] * l;
        float p = k[3] * l;
        float q = 18.0F;
        boolean bl = m + o / 2.0F < f / 2.0F;
        float r = m + o + q;
        float s = m - q - 284.0F;
        float t;
        if (bl) {
            t = r <= i ? r : s;
        } else {
            t = s >= 10.0F ? s : r;
        }

        return new float[] {
            clamp(t, 10.0F, i), clamp(n + p / 2.0F < g / 2.0F ? n : n + p - h, 10.0F, j)
        };
    }

    private static void drawSettings(
            Canvas canvas,
            String string,
            GuiData.Module module,
            float f,
            float g,
            float h,
            float i,
            boolean bl) {
        float j = bodyBot - bodyTop;
        scrollTarget = clamp(scrollTarget, 0.0F, Math.max(0.0F, contentH - j));
        scroll = scroll + (scrollTarget - scroll) * 0.35F;
        if (!bl) {
            i = -10000.0F;
            h = -10000.0F;
        }

        boolean bl1 = HudStyle.islands() && !"HUD".equals(string);
        ArrayList<HudEditorPanel.Group> arrayList = new ArrayList<>();
        HudEditorPanel.Group group = new HudEditorPanel.Group(null, new ArrayList<>());
        boolean bl2 = false;

        for (GuiData.Setting setting : module.settings) {
            if ("section".equals(setting.type)) {
                if (!group.rows.isEmpty()) {
                    arrayList.add(group);
                }

                group = new HudEditorPanel.Group(setting, new ArrayList<>());
            } else if (bl1 && group.section != null && ISLANDS_SETS.contains(group.section.name)) {
                bl2 = true;
            } else if (visible(string, module, setting)) {
                group.rows.add(setting);
            }
        }

        if (!group.rows.isEmpty()) {
            arrayList.add(group);
        }

        float o = bodyTop - scroll;
        float p = o;

        for (int k = 0; k < arrayList.size(); k++) {
            HudEditorPanel.Group group1 = (HudEditorPanel.Group) arrayList.get(k);
            if (group1.section != null && sectionCollapsed(string, group1.section)) {
                int s = k;

                while (s < arrayList.size()
                        && ((HudEditorPanel.Group) arrayList.get(s)).section != null
                        && sectionCollapsed(
                                string, ((HudEditorPanel.Group) arrayList.get(s)).section)) {
                    s++;
                }

                if (k > 0) {
                    o += 8.0F;
                }

                float t = (s - k) * 36.0F;
                canvas.rect(f, o, g, t, 15.0F, a(1513243, 1.0F));

                for (int u = k; u < s; o += 36.0F) {
                    if (u > k) {
                        canvas.rect(f + 13.0F, o - 0.5F, g - 26.0F, 1.0F, 0.0F, a(2434346, 1.0F));
                    }

                    if (rowVisible(o, 36.0F)) {
                        GuiData.Setting setting4 =
                                ((HudEditorPanel.Group) arrayList.get(u)).section;
                        Anim anim = AN;
                        String string2 = String.valueOf(setting4.name);
                        String string1 = String.valueOf(string);
                        float v =
                                anim.to(
                                        "fo:" + string1 + string2,
                                        in(h, i, f, Math.max(o, bodyTop), g, 36.0F)
                                                        && in(h, i, f, bodyTop, g, j)
                                                ? 1.0F
                                                : 0.0F,
                                        18.0F);
                        canvas.text(
                                "inter-med",
                                12.5F,
                                f + 13.0F,
                                o + 18.0F + 0.5F,
                                17,
                                a(mix(14013915, 16777215, v), 1.0F),
                                setting4.name);
                        chevron(
                                canvas,
                                f + g - 17.0F,
                                o + 18.0F,
                                7.5F,
                                0.0F,
                                a(mix(10132132, 16777215, v), 1.0F));
                        hit(f, o, g, 36.0F, () -> flip(string, setting4), null);
                    }

                    u++;
                }

                k = s - 1;
            } else {
                if (group1.section != null) {
                    GuiData.Setting setting1 = group1.section;
                    if (k > 0) {
                        o += 6.0F;
                    }

                    if (rowVisible(o, 30.0F)) {
                        boolean bl3 = in(h, i, f, o, g, 30.0F) && i > bodyTop && i < bodyBot;
                        Anim anim2 = AN;
                        String string4 = String.valueOf(setting1.name);
                        String string3 = String.valueOf(string);
                        float l =
                                anim2.to("se:" + string3 + string4, bl3 ? 1.0F : 0.0F, 18.0F);
                        float m =
                                canvas.text(
                                        "inter-med",
                                        12.0F,
                                        f + 13.0F,
                                        o + 15.0F + 1.0F,
                                        17,
                                        a(mix(10132132, 16777215, l), 1.0F),
                                        setting1.name);
                        if (l > 0.01F) {
                            chevron(
                                    canvas,
                                    f + 13.0F + m + 10.0F,
                                    o + 15.0F + 1.0F,
                                    6.5F,
                                    (float) (Math.PI / 2),
                                    a(16777215, 0.8F * l));
                        }

                        hit(f, o, g, 30.0F, () -> flip(string, setting1), null);
                    }

                    o += 30.0F;
                } else if (k > 0) {
                    o += 8.0F;
                }

                float r = 0.0F;

                for (GuiData.Setting setting2 : group1.rows) {
                    r += rowHeight(string, setting2);
                }

                canvas.rect(f, o, g, r, 15.0F, a(1513243, 1.0F));
                boolean bl4 = true;

                for (GuiData.Setting setting3 : group1.rows) {
                    float n = rowHeight(string, setting3);
                    if (!bl4) {
                        canvas.rect(f + 13.0F, o - 0.5F, g - 26.0F, 1.0F, 0.0F, a(2434346, 1.0F));
                    }

                    bl4 = false;
                    if (rowVisible(o, n)) {
                        drawSetting(canvas, string, setting3, f + 13.0F, o, g - 26.0F, n, h, i);
                    }

                    o += n;
                }
            }
        }

        if (bl2) {
            o += 9.0F;
            canvas.text("inter", 11.5F, f + 13.0F, o + 8.0F, 17, a(10132132, 0.85F), "Islands sets the panel look for every element.");
            o += 18.0F;
        }

        o += 8.0F;
        canvas.rect(f, o, g, 36.0F, 15.0F, a(1513243, 1.0F));
        if (rowVisible(o, 36.0F)) {
            Anim anim1 = AN;
            String string5 = String.valueOf(string);
            float q =
                    anim1.to(
                            "rs:" + string5,
                            in(h, i, f, o, g, 36.0F) && i < bodyBot ? 1.0F : 0.0F,
                            18.0F);
            if (q > 0.01F) {
                canvas.rect(f, o, g, 36.0F, 15.0F, a(16743045, 0.12F * q));
            }

            canvas.text(
                    "inter-med",
                    12.5F,
                    f + g / 2.0F,
                    o + 18.0F + 0.5F,
                    18,
                    a(16743045, 1.0F),
                    "Reset to defaults");
            hit(
                    f,
                    o,
                    g,
                    36.0F,
                    () -> {
                        change(string, null, () -> store().resetModule(string));
                        HSV.clear();
                        String string7 = String.valueOf(title(string));
                        say(string7 + " reset");
                    },
                    null);
        }

        o += 36.0F;
        contentH = o - p + 2.0F;
    }

    private static void flip(String string, GuiData.Setting setting) {
        String string3 = String.valueOf(setting.name);
        String string2 = String.valueOf(string);
        String string1 = string2 + "|" + string3;
        if (!SECTION_FLIP.remove(string1)) {
            SECTION_FLIP.add(string1);
        }

        openColor = null;
        UiSounds.toggle(!sectionCollapsed(string, setting));
    }

    private static float rowHeight(String string, GuiData.Setting setting) {
        return switch (setting.type) {
            case "range" ->
                    48.0F;
            case "color" -> {
                Anim anim = AN;
                String string2 = String.valueOf(setting.name);
                String string1 = String.valueOf(string);
                String string5 = "co:" + string1 + "|" + string2;
                String string4 = String.valueOf(setting.name);
                String string3 = String.valueOf(string);
                yield 36.0F
                        + 122.0F
                                * anim.to(
                                        string5,
                                        (string3 + "|" + string4).equals(openColor)
                                                ? 1.0F
                                                : 0.0F,
                                        18.0F);
            }
            default -> 36.0F;
        };
    }

    private static boolean rowVisible(float f, float g) {
        return f + g > bodyTop && f < bodyBot;
    }

    private static void hit(
            float f,
            float g,
            float h,
            float i,
            HudEditorPanel.Action action,
            HudEditorPanel.Action action1) {
        if (selected != null) {
            float j = Math.max(g, bodyTop);
            float k = Math.min(g + i, bodyBot);
            if (k - j >= 3.0F) {
                HITS.add(new HudEditorPanel.Hit(f, j, h, k - j, action, action1));
            }
        }
    }

    private static void label(Canvas canvas, float f, float g, String string, float h) {
        canvas.text(
                "inter",
                12.5F,
                f,
                g + 0.5F,
                17,
                a(15263980, 1.0F),
                ellipsize(canvas, "inter", 12.5F, string, h));
    }

    private static void drawSetting(
            Canvas canvas,
            String string,
            GuiData.Setting setting,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        String string7 = String.valueOf(setting.name);
        String string6 = String.valueOf(string);
        String string1 = string6 + "|" + string7;
        Object object = value(string, setting);
        float l = g + 18.0F;
        if (popId != null || k < bodyTop || k > bodyBot) {
            j = -10000.0F;
        }

        switch (setting.type) {
            case "check":
                boolean bl3 = Boolean.TRUE.equals(object) || "true".equals(String.valueOf(object));
                label(canvas, f, l, setting.name, h - 40.0F);
                String string8 = String.valueOf(string1);
                drawSwitch(canvas, "s:" + string8, f + h - 28.0F, l, bl3);
                hit(
                        f - 13.0F,
                        g,
                        h + 26.0F,
                        i,
                        () -> change(string, null, () -> set(string, setting.name, !bl3)),
                        null);
                break;
            case "range":
                double d = setting.num(0, 0.0);
                double e = setting.num(1, 1.0);
                double ba = setting.num(3, 0.0);
                double bh =
                        object instanceof Number number ? number.doubleValue() : setting.num(2, d);
                boolean bl4 = string1.equals(dragSlider);
                float bp = g + 33.0F;
                Anim anim2 = AN;
                String string9 = String.valueOf(string1);
                float bq =
                        anim2.to(
                                "rh:" + string9,
                                !bl4 && !in(j, k, f - 6.0F, bp - 10.0F, h + 12.0F, 20.0F)
                                        ? 0.0F
                                        : 1.0F,
                                18.0F);
                label(canvas, f, g + 15.0F, setting.name, h - 54.0F);
                canvas.text(
                        "inter-med",
                        12.0F,
                        f + h,
                        g + 15.5F,
                        20,
                        a(mix(10132132, 16777215, bq), 1.0F),
                        fmt(bh, ba, d, e));
                anim2 = AN;
                String string10 = String.valueOf(string1);
                float r =
                        anim2.to(
                                "rv:" + string10,
                                clamp((float) ((bh - d) / Math.max(1.0E-9, e - d)), 0.0F, 1.0F),
                                26.0F);
                float s = 5.5F + 1.0F * bq;
                float t = f + s + (h - s * 2.0F) * r;
                canvas.rect(f, bp - 2.0F, h, 4.0F, 2.0F, a(3158070, 1.0F));
                canvas.rect(f, bp - 2.0F, t - f, 4.0F, 2.0F, a(16777215, 1.0F));
                canvas.circle(t, bp, s + 2.0F, a(1513243, 1.0F));
                canvas.circle(t, bp, s, a(16777215, 1.0F));
                hit(
                        f - 6.0F,
                        bp - 11.0F,
                        h + 12.0F,
                        22.0F,
                        () -> {
                            HudHistory.begin(store(), List.of(string));
                            dragSlider = string1;
                            dragX0 = f + 5.5F;
                            dragW = h - 11.0F;
                            dragMin = d;
                            dragMax = e;
                            dragStep = ba;
                            updateSlider(lastMx);
                        },
                        null);
                break;
            case "select":
                List<String> list = setting.options();
                String string17 =
                        object == null
                                ? String.valueOf(setting.defaultValue())
                                : String.valueOf(object);
                int v = Math.max(0, list.indexOf(string17));
                float x = canvas.textWidth("inter", 12.5F, setting.name);
                float z = 0.0F;
                float[] bc = new float[list.size()];

                for (int be = 0; be < bc.length; be++) {
                    z += bc[be] = canvas.textWidth("inter-med", 11.5F, (String) list.get(be)) + 18.0F;
                }

                if (list.size() >= 2 && list.size() <= 3 && z + x + 12.0F <= h) {
                    float bg = f + h - z;
                    float bj = l - 12.0F;
                    float bm = 0.0F;
                    label(canvas, f, l, setting.name, x + 2.0F);
                    canvas.rect(bg, bj, z, 24.0F, 12.0F, a(3158070, 1.0F));

                    for (int bn = 0; bn < v; bn++) {
                        bm += bc[bn];
                    }

                    Anim anim4 = AN;
                    String string11 = String.valueOf(string1);
                    float br = bg + anim4.to("sx:" + string11, bm, 20.0F);
                    Anim anim5 = AN;
                    String string12 = String.valueOf(string1);
                    canvas.rect(
                            br,
                            bj,
                            anim5.to("sw:" + string12, bc[v], 20.0F),
                            24.0F,
                            12.0F,
                            a(16777215, 1.0F));

                    for (int bo = 0; bo < bc.length; bo++) {
                        String string5 = (String) list.get(bo);
                        canvas.text(
                                "inter-med",
                                11.5F,
                                bg + bc[bo] / 2.0F,
                                l + 0.5F,
                                18,
                                a(bo == v ? 657932 : 12434885, 1.0F),
                                string5);
                        hit(
                                bg,
                                bj,
                                bc[bo],
                                24.0F,
                                () ->
                                        change(
                                                string,
                                                null,
                                                () -> set(string, setting.name, string5)),
                                null);
                        bg += bc[bo];
                    }

                    return;
                }

                float bf =
                        Math.min(
                                h * 0.6F,
                                Math.max(
                                        74.0F,
                                        canvas.textWidth("inter-med", 12.0F, string17) + 38.0F));
                float bi = f + h - bf;
                float bk = l - 12.0F;
                label(canvas, f, l, setting.name, h - bf - 10.0F);
                Anim anim1 = AN;
                String string13 = String.valueOf(string1);
                float q =
                        anim1.to(
                                "dd:" + string13,
                                !string1.equals(popId) && !in(j, k, bi, bk, bf, 24.0F)
                                        ? 0.0F
                                        : 1.0F,
                                18.0F);
                canvas.rect(bi, bk, bf, 24.0F, 12.0F, a(mix(3158070, 4079173, q), 1.0F));
                canvas.text(
                        "inter-med",
                        12.0F,
                        bi + 12.0F,
                        l + 0.5F,
                        17,
                        a(16777215, 1.0F),
                        ellipsize(canvas, "inter-med", 12.0F, string17, bf - 36.0F));
                chevron(canvas, bi + bf - 14.0F, l, 7.0F, (float) (Math.PI / 2), a(16777215, 0.7F));
                if (!list.isEmpty()) {
                    hit(
                            bi,
                            bk,
                            bf,
                            24.0F,
                            () ->
                                    openPop(
                                            string1,
                                            list,
                                            string17,
                                            string22 ->
                                                    change(
                                                            string,
                                                            null,
                                                            () ->
                                                                    set(
                                                                            string,
                                                                            setting.name,
                                                                            string22)),
                                            bi,
                                            bk,
                                            bf,
                                            24.0F),
                            () ->
                                    change(
                                            string,
                                            null,
                                            () ->
                                                    set(
                                                            string,
                                                            setting.name,
                                                            list.get((v + 1) % list.size()))));
                }
                break;
            case "color":
                drawColor(canvas, string, setting, string1, object, f, g, h, i, j, k);
                break;
            case "text":
                boolean bl2 = string1.equals(focusText);
                String string16 =
                        bl2
                                ? textBuf
                                : (object == null
                                        ? String.valueOf(setting.defaultValue())
                                        : String.valueOf(object));
                float u =
                        Math.min(
                                172.0F,
                                h - canvas.textWidth("inter", 12.5F, setting.name) - 12.0F);
                float w = f + h - u;
                float y = l - 13.0F;
                label(canvas, f, l, setting.name, h - u - 8.0F);
                Anim anim = AN;
                String string14 = String.valueOf(string1);
                float bb = anim.to("tf:" + string14, bl2 ? 1.0F : 0.0F, 18.0F);
                canvas.rect(w, y, u, 26.0F, 13.0F, a(3158070, 1.0F));
                if (bb > 0.01F) {
                    canvas.stroke(w, y, u, 26.0F, 13.0F, 1.4F, a(16777215, bb));
                }

                canvas.save();
                canvas.scissor(w + 10.0F, y, u - 20.0F, 26.0F);
                float bd =
                        bl2
                                ? Math.max(
                                        0.0F,
                                        canvas.textWidth("inter", 12.0F, string16) - (u - 26.0F))
                                : 0.0F;
                String string4 =
                        bl2 ? string16 : ellipsize(canvas, "inter", 12.0F, string16, u - 24.0F);
                float p =
                        w
                                + 12.0F
                                - bd
                                + (string4.isEmpty()
                                        ? 0.0F
                                        : canvas.text(
                                                "inter",
                                                12.0F,
                                                w + 12.0F - bd,
                                                l + 0.5F,
                                                17,
                                                a(16777215, 1.0F),
                                                string4));
                if (bl2 && System.currentTimeMillis() / 500L % 2L == 0L) {
                    canvas.rect(p + 1.0F, l - 7.0F, 1.3F, 14.0F, 0.6F, a(16777215, 1.0F));
                }

                canvas.restore();
                hit(
                        w,
                        y,
                        u,
                        26.0F,
                        () -> {
                            commitText();
                            focusText = string1;
                            textBuf = string16;
                        },
                        null);
                break;
            case "keybind":
                String string2 = object == null ? "" : String.valueOf(object);
                boolean bl =
                        string2.isEmpty() || "NONE".equals(string2) || "null".equals(string2);
                boolean bl1 = string1.equals(listen);
                String string3 = bl1 ? "Press a key" : (bl ? "None" : string2);
                float m = Math.max(52.0F, canvas.textWidth("inter-med", 12.0F, string3) + 24.0F);
                float n = f + h - m;
                Anim anim3 = AN;
                String string15 = String.valueOf(string1);
                float o = anim3.to("bd:" + string15, bl1 ? 1.0F : 0.0F, 18.0F);
                label(canvas, f, l, setting.name, h - m - 10.0F);
                canvas.rect(n, l - 12.0F, m, 24.0F, 12.0F, a(mix(3158070, 16777215, o), 1.0F));
                canvas.text(
                        "inter-med",
                        12.0F,
                        n + m / 2.0F,
                        l + 0.5F,
                        18,
                        a(mix(bl ? 10132132 : 16777215, 657932, o), 1.0F),
                        string3);
                hit(
                        n,
                        l - 12.0F,
                        m,
                        24.0F,
                        () -> {
                            commitText();
                            listen = string1;
                        },
                        () -> change(string, null, () -> set(string, setting.name, "NONE")));
                break;
            default:
                label(canvas, f, l, setting.name, h - 90.0F);
                canvas.text("inter", 11.5F, f + h, l + 0.5F, 20, a(10132132, 1.0F), "In the ClickGUI");
        }
    }

    private static void drawColor(
            Canvas canvas,
            String string,
            GuiData.Setting setting,
            String string1,
            Object object,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        float l = g + 18.0F;
        String string2 =
                object == null ? String.valueOf(setting.defaultValue()) : String.valueOf(object);
        boolean bl = "auto".equalsIgnoreCase(String.valueOf(setting.defaultValue()));
        boolean bl1 = string2.isEmpty() || "auto".equalsIgnoreCase(string2);
        int m = bl1 ? 16777215 : resolve(string2);
        String string3 =
                bl1
                        ? "Auto"
                        : ("theme".equalsIgnoreCase(string2)
                                ? "Theme"
                                : ("theme2".equalsIgnoreCase(string2)
                                        ? "Theme 2"
                                        : string2.toUpperCase(Locale.ROOT)));
        label(canvas, f, l, setting.name, h - 100.0F);
        canvas.text("inter-med", 12.0F, f + h - 28.0F, l + 0.5F, 20, a(10132132, 1.0F), string3);
        if (bl1) {
            canvas.circle(f + h - 10.0F, l, 10.0F, a(3158070, 1.0F));
            canvas.text(
                    "inter-sb", 10.0F, f + h - 10.0F, l + 0.5F, 18, a(16777215, 0.9F), "A");
        } else {
            canvas.circle(f + h - 10.0F, l, 10.0F, a(m, 1.0F));
            if (luma(m) < 0.2F) {
                canvas.ring(f + h - 10.0F, l, 9.5F, 1.0F, a(16777215, 0.3F));
            }
        }

        hit(
                f - 13.0F,
                g,
                h + 26.0F,
                36.0F,
                () -> openColor = string1.equals(openColor) ? null : string1,
                null);
        float n = (i - 36.0F) / 122.0F;
        if (!(n < 0.02F)) {
            canvas.save();
            canvas.alpha(n);
            canvas.scissor(
                    f - 13.0F,
                    Math.max(g + 36.0F, bodyTop),
                    h + 26.0F,
                    Math.max(0.0F, Math.min(g + i, bodyBot) - Math.max(g + 36.0F, bodyTop)));
            ArrayList<Object[]> arrayList = new ArrayList<>();
            if (bl) {
                arrayList.add(new Object[] {"auto", 3158070, "A"});
            }

            arrayList.add(new Object[] {"theme", ThemeColors.getAccentRgb(), "T"});
            arrayList.add(new Object[] {"theme2", ThemeColors.getAccent2Rgb(), "T2"});

            for (int o : SWATCHES) {
                arrayList.add(new Object[] {String.format("#%06X", o), o, null});
            }

            float v = 7.0F;
            float w = (h - v * 2.0F) / (arrayList.size() - 1);
            float x = f + v;
            float y = g + 36.0F + 10.0F;

            for (Object[] objects : (Iterable<Object[]>) arrayList) {
                String string4 = (String) objects[0];
                int p = (Integer) objects[1];
                boolean bl2 = string4.equalsIgnoreCase(string2) || "auto".equals(string4) && bl1;
                canvas.circle(
                        x,
                        y,
                        bl2
                                ? v - 2.0F
                                : (in(j, k, x - v, y - v, v * 2.0F, v * 2.0F) ? v + 0.8F : v),
                        a(p, 1.0F));
                if (bl2) {
                    canvas.ring(x, y, v, 1.4F, a(16777215, 1.0F));
                } else if (luma(p) < 0.15F) {
                    canvas.ring(x, y, v - 0.5F, 1.0F, a(16777215, 0.25F));
                }

                if (objects[2] != null) {
                    canvas.text(
                            "inter-sb",
                            7.5F,
                            x,
                            y + 0.3F,
                            18,
                            a(luma(p) > 0.6F ? 657932 : 16777215, 1.0F),
                            (String) objects[2]);
                }

                hit(
                        x - w / 2.0F,
                        y - 10.0F,
                        w,
                        20.0F,
                        () -> {
                            HSV.remove(string1);
                            change(string, null, () -> set(string, setting.name, string4));
                        },
                        null);
                x += w;
            }

            float[] z = hsvOf(string1, m);
            float ba = g + 36.0F + 30.0F;

            for (int bb = 0; bb < 3; ba += 19.0F) {
                float bc = ba + 6.0F;
                float bd = 9.0F;
                if (bb == 0) {
                    for (int q = 0; q < 6; q++) {
                        int r = Chroma.hsv(q / 6.0F, 1.0F, 1.0F);
                        int s = Chroma.hsv((q + 1) / 6.0F, 1.0F, 1.0F);
                        if (q == 0) {
                            canvas.circle(f + bd / 2.0F, bc, bd / 2.0F, a(r, 1.0F));
                        }

                        if (q == 5) {
                            canvas.circle(f + h - bd / 2.0F, bc, bd / 2.0F, a(s, 1.0F));
                        }

                        float t = f + bd / 2.0F;
                        float u = (h - bd) / 6.0F;
                        canvas.gradient(
                                t + u * q,
                                bc - bd / 2.0F,
                                u + (q < 5 ? 0.5F : 0.0F),
                                bd,
                                0.0F,
                                a(r, 1.0F),
                                a(s, 1.0F),
                                true);
                    }
                } else if (bb == 1) {
                    canvas.gradient(
                            f,
                            bc - bd / 2.0F,
                            h,
                            bd,
                            bd / 2.0F,
                            a(Chroma.hsv(z[0], 0.0F, z[2]), 1.0F),
                            a(Chroma.hsv(z[0], 1.0F, Math.max(0.05F, z[2])), 1.0F),
                            true);
                } else {
                    canvas.gradient(
                            f,
                            bc - bd / 2.0F,
                            h,
                            bd,
                            bd / 2.0F,
                            a(0, 1.0F),
                            a(Chroma.hsv(z[0], z[1], 1.0F), 1.0F),
                            true);
                }

                float be = f + 6.0F + (h - 12.0F) * z[bb];
                canvas.circle(be, bc, 7.0F, a(1513243, 1.0F));
                canvas.circle(be, bc, 5.8F, a(16777215, 1.0F));
                canvas.circle(be, bc, 3.4F, a(m, 1.0F));
                int bg = bb;
                hit(
                        f - 6.0F,
                        bc - 9.0F,
                        h + 12.0F,
                        18.0F,
                        () -> {
                            HudHistory.begin(store(), List.of(string));
                            dragHsv = string1;
                            dragHsvPart = bg;
                            dragX0 = f + 6.0F;
                            dragW = h - 12.0F;
                            updateHsv(lastMx);
                        },
                        null);
                bb++;
            }

            String string5 = String.valueOf(string1);
            String string6 = "hex:" + string5;
            String string7 = String.format("#%06X", m & 16777215);
            boolean bl3 = string6.equals(focusText);
            float bf = ba + 2.0F;
            float bh = 92.0F;
            canvas.text("inter", 12.0F, f, bf + 12.0F, 17, a(10132132, 1.0F), "Hex");
            canvas.rect(f + h - bh, bf, bh, 23.0F, 11.5F, a(3158070, 1.0F));
            if (bl3) {
                canvas.stroke(f + h - bh, bf, bh, 23.0F, 11.5F, 1.4F, a(16777215, 1.0F));
            }

            float bi =
                    f
                            + h
                            - bh
                            + 12.0F
                            + canvas.text(
                                    "inter-med",
                                    12.0F,
                                    f + h - bh + 12.0F,
                                    bf + 12.0F,
                                    17,
                                    a(16777215, 1.0F),
                                    bl3 ? textBuf : string7);
            if (bl3 && System.currentTimeMillis() / 500L % 2L == 0L) {
                canvas.rect(bi + 1.0F, bf + 5.0F, 1.3F, 13.0F, 0.6F, a(16777215, 1.0F));
            }

            hit(
                    f + h - bh,
                    bf,
                    bh,
                    23.0F,
                    () -> {
                        commitText();
                        focusText = string6;
                        textBuf = string7;
                    },
                    null);
            canvas.restore();
        }
    }

    private static void drawSwitch(Canvas canvas, String string, float f, float g, boolean bl) {
        drawSwitch(canvas, string, f, g, 28.0F, 16.0F, bl);
    }

    private static void drawSwitch(
            Canvas canvas, String string, float f, float g, float h, float i, boolean bl) {
        float j = AN.spring(string, bl ? 1.0F : 0.0F, 420.0F, 30.0F);
        float k = clamp(j, 0.0F, 1.0F);
        float l = i / 2.0F - 2.5F;
        canvas.rect(f, g - i / 2.0F, h, i, i / 2.0F, a(mix(3158070, 16777215, k), 1.0F));
        canvas.circle(
                f + 2.5F + l + (h - 5.0F - 2.0F * l) * j, g, l, a(mix(9211030, 657932, k), 1.0F));
    }

    private static void chevron(Canvas canvas, float f, float g, float h, float i, int j) {
        float k = (float) Math.cos(i);
        float l = (float) Math.sin(i);
        float m = f + k * h * 0.25F;
        float n = g + l * h * 0.25F;
        float o = f - k * h * 0.25F;
        float p = g - l * h * 0.25F;
        float q = -l * h * 0.5F;
        float r = k * h * 0.5F;
        canvas.strokeLines(new float[] {o + q, p + r, m, n, o - q, p - r}, false, 1.6F, j);
    }

    private static void undoIcon(Canvas canvas, float f, float g, int i) {
        canvas.arc(
                f + 0.5F,
                g + 1.5F,
                5.0F,
                (float) (-Math.PI * 3.0 / 4.0),
                (float) (Math.PI * 3.0 / 5.0),
                1.7F,
                i);
        float h = f - 3.4F;
        float j = g - 2.2F;
        canvas.strokeLines(
                new float[] {h - 0.6F, j - 4.2F, h - 0.6F, j + 0.6F, h + 4.2F, j + 0.6F},
                false,
                1.7F,
                i);
    }

    private static void openPop(
            String string,
            List<String> list,
            String string1,
            Consumer<String> consumer,
            float f,
            float g,
            float h,
            float i) {
        if (string.equals(popId)) {
            closePop();
        } else {
            popId = string;
            popOpts = list;
            popCur = string1;
            popPick = consumer;
            float j = 0.0F;
            if (lastCanvas != null) {
                for (String string2 : (Iterable<String>) list) {
                    j = Math.max(j, lastCanvas.textWidth("inter-med", 12.5F, string2));
                }
            }

            popW = Math.max(h, Math.min(240.0F, j + 58.0F));
            popH = Math.min(list.size(), 8) * 27.0F + 12.0F;
            popX = clamp(f + h - popW, 8.0F, Math.max(8.0F, lastW - popW - 8.0F));
            popY = g + i + 5.0F;
            if (popY + popH > lastH - 8.0F) {
                popY = g - 5.0F - popH;
            }

            popY = Math.max(8.0F, popY);
            popScroll =
                    list.size() > 8
                            ? clamp(
                                    (list.indexOf(string1) - 4.0F) * 27.0F,
                                    0.0F,
                                    (list.size() - 8) * 27.0F)
                            : 0.0F;
            AN.set("pop", 0.0F);
        }
    }

    private static void closePop() {
        popId = null;
        popOpts = null;
        popPick = null;
    }

    private static void drawPop(Canvas canvas, float f, float g) {
        float h = AN.to("pop", 1.0F, 22.0F);
        canvas.save();
        canvas.alpha(h);
        canvas.translate(0.0F, (1.0F - h) * -5.0F);
        canvas.shadow(popX, popY + 5.0F, popW, popH, 18.0F, 26.0F, a(0, 0.6F));
        canvas.rect(popX, popY, popW, popH, 18.0F, a(2302760, 1.0F));
        canvas.save();
        canvas.scissor(popX, popY + 6.0F, popW, popH - 12.0F);
        float i = popY + 6.0F - popScroll;

        for (String string : (Iterable<String>) popOpts) {
            if (i + 27.0F > popY && i < popY + popH) {
                boolean bl = string.equals(popCur);
                boolean bl1 =
                        in(f, g, popX, i, popW, 27.0F)
                                && in(f, g, popX, popY + 6.0F, popW, popH - 12.0F);
                if (bl || bl1) {
                    canvas.rect(
                            popX + 6.0F,
                            i + 0.5F,
                            popW - 12.0F,
                            26.0F,
                            13.0F,
                            a(bl ? 16777215 : 3421242, 1.0F));
                }

                canvas.text(
                        "inter-med",
                        12.5F,
                        popX + 6.0F + 12.0F,
                        i + 13.5F + 0.5F,
                        17,
                        a(bl ? 657932 : 16777215, 1.0F),
                        ellipsize(canvas, "inter-med", 12.5F, string, popW - 40.0F));
                float j = Math.max(i, popY + 6.0F);
                float k = Math.min(i + 27.0F, popY + popH - 6.0F);
                Consumer<String> consumer = popPick;
                if (k - j > 2.0F) {
                    HITS.add(
                            new HudEditorPanel.Hit(
                                    popX,
                                    j,
                                    popW,
                                    k - j,
                                    () -> {
                                        consumer.accept(string);
                                        closePop();
                                    },
                                    null));
                }
            }

            i += 27.0F;
        }

        canvas.restore();
        float l = popOpts.size() * 27.0F;
        float m = popH - 12.0F;
        if (l > m + 1.0F) {
            float n = Math.max(18.0F, m * m / l);
            canvas.rect(
                    popX + popW - 5.0F,
                    popY + 6.0F + (m - n) * (popScroll / (l - m)),
                    2.5F,
                    n,
                    1.25F,
                    a(16777215, 0.3F));
        }

        canvas.restore();
    }

    static void change(String string, String string1, HudEditorPanel.Action action) {
        HudHistory.begin(store(), List.of(string));
        action.run();
        HudHistory.commit(store(), string1);
    }

    private static void set(String string, String string1, Object object) {
        if (object instanceof Boolean boolean_) {
            UiSounds.toggle(boolean_);
        } else if (object instanceof Number number
                && dragSlider != null
                && !(store().value(string, string1) instanceof Number number1
                        && !(Math.abs(number1.doubleValue() - number.doubleValue()) > 1.0E-9))) {
            UiSounds.tick(
                    (float)
                            ((number.doubleValue() - dragMin)
                                    / Math.max(1.0E-9, dragMax - dragMin)));
        }

        store().setValue(string, string1, object);
    }

    private static void toggleEnabled(String string) {
        boolean bl = !store().isEnabled(string);
        UiSounds.toggle(bl);
        change(string, null, () -> store().setEnabled(string, bl));
    }

    private static Object value(String string, GuiData.Setting setting) {
        Object object = store().value(string, setting.name);
        return object != null ? object : setting.defaultValue();
    }

    private static String fmt(double d, double e, double f, double g) {
        if (!(e >= 1.0) && (e != 0.0 || !(g - f > 20.0))) {
            return e > 0.0 && e >= 0.1 && Math.abs(e * 10.0 - Math.round(e * 10.0)) < 1.0E-6
                    ? String.format(Locale.ROOT, "%.1f", d)
                    : String.format(Locale.ROOT, "%.2f", d);
        } else {
            return String.valueOf(Math.round(d));
        }
    }

    private static int resolve(String string) {
        if ("theme".equalsIgnoreCase(string)) {
            return ThemeColors.getAccentRgb();
        }

        if ("theme2".equalsIgnoreCase(string)) {
            return ThemeColors.getAccent2Rgb();
        }

        try {
            String string1 = string.startsWith("#") ? string.substring(1) : string;
            if (string1.length() == 8) {
                string1 = string1.substring(2);
            }

            return Integer.parseInt(string1, 16) & 16777215;
        } catch (Exception exception) {
            return 16777215;
        }
    }

    private static boolean sectionCollapsed(String string, GuiData.Setting setting) {
        boolean bl = setting.meta != null && Boolean.TRUE.equals(setting.meta.get("collapsed"));
        Set<String> set = SECTION_FLIP;
        String string2 = String.valueOf(setting.name);
        String string1 = String.valueOf(string);
        return bl != set.contains(string1 + "|" + string2);
    }

    private static float[] hsvOf(String string, int i) {
        float[] f = (float[]) HSV.get(string);
        if (f != null && (Chroma.hsv(f[0], f[1], f[2]) & 16777215) == (i & 16777215)) {
            return f;
        }

        float g = (i >> 16 & 0xFF) / 255.0F;
        float h = (i >> 8 & 0xFF) / 255.0F;
        float j = (i & 0xFF) / 255.0F;
        float k = Math.max(g, Math.max(h, j));
        float l = Math.min(g, Math.min(h, j));
        float m = k - l;
        float n = 0.0F;
        if (m > 1.0E-6F) {
            if (k == g) {
                n = (h - j) / m % 6.0F;
            } else if (k == h) {
                n = (j - g) / m + 2.0F;
            } else {
                n = (g - h) / m + 4.0F;
            }

            n /= 6.0F;
            if (n < 0.0F) {
                n++;
            }
        } else if (f != null) {
            n = f[0];
        }

        float[] o = new float[] {n, k <= 1.0E-6F ? (f != null ? f[1] : 0.0F) : m / k, k};
        HSV.put(string, o);
        return o;
    }

    private static void updateHsv(float f) {
        String[] strings = dragHsv.split("\\|", 2);
        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(strings[0]);
        int i = 16777215;
        if (module != null) {
            for (GuiData.Setting setting : module.settings) {
                if (setting.name.equals(strings[1])) {
                    String string = String.valueOf(value(strings[0], setting));
                    i =
                            !"auto".equalsIgnoreCase(string) && !string.isEmpty()
                                    ? resolve(string)
                                    : 16777215;
                }
            }
        }

        float[] g = (float[]) hsvOf(dragHsv, i).clone();
        g[dragHsvPart] =
                Math.max(
                        0.0F,
                        Math.min(
                                dragHsvPart == 0 ? 0.999F : 1.0F,
                                (f - dragX0) / Math.max(1.0F, dragW)));
        HSV.put(dragHsv, g);
        int j = Chroma.hsv(g[0], g[1], g[2]) & 16777215;
        store().setValue(strings[0], strings[1], String.format("#%06X", j));
    }

    private static boolean visible(String string, GuiData.Module module, GuiData.Setting setting) {
        Map map = setting.meta;
        if (map == null) {
            return true;
        }

        if (map.get("showall") instanceof List list4) {
            for (Object object2 : list4) {
                if (object2 instanceof List list6 && list6.size() >= 2) {
                    Object object3 = cur(string, module, String.valueOf(list6.get(0)));
                    if (list6.get(1) instanceof List list1) {
                        boolean bl = false;

                        for (Object object1 : list1) {
                            if (match(object3, object1)) {
                                bl = true;
                                break;
                            }
                        }

                        if (!bl) {
                            return false;
                        }
                    } else if (!match(object3, list6.get(1))) {
                        return false;
                    }
                }
            }

            return true;
        } else if (map.get("showifOr") instanceof List list
                && list.size() >= 2
                && list.get(1) instanceof List list5) {
            String string1 = String.valueOf(cur(string, module, String.valueOf(list.get(0))));

            for (Object object : list5) {
                if (string1.equals(js(object))) {
                    return true;
                }
            }

            return false;
        } else if (map.get("showif2") instanceof List list2 && list2.size() >= 4) {
            return match(cur(string, module, String.valueOf(list2.get(0))), list2.get(1))
                    && match(cur(string, module, String.valueOf(list2.get(2))), list2.get(3));
        } else {
            return map.get("showif") instanceof List list3 && list3.size() >= 2
                    ? match(cur(string, module, String.valueOf(list3.get(0))), list3.get(1))
                    : true;
        }
    }

    private static Object cur(String string, GuiData.Module module, String string1) {
        Object object = store().value(string, string1);
        if (object != null) {
            return object;
        }

        for (GuiData.Setting setting : module.settings) {
            if (setting.name.equals(string1)) {
                return setting.defaultValue();
            }
        }

        return null;
    }

    private static String js(Object object) {
        return object instanceof Double double_ && double_ == Math.floor(double_)
                ? String.valueOf(double_.longValue())
                : String.valueOf(object);
    }

    private static boolean match(Object object, Object object1) {
        if (object1 instanceof Boolean boolean_x) {
            return object instanceof Boolean actualBoolean
                    ? actualBoolean.booleanValue() == boolean_x.booleanValue()
                    : String.valueOf(boolean_x).equals(String.valueOf(object));
        } else {
            return js(object1).equals(js(object));
        }
    }

    private static void updateSlider(float f) {
        String[] strings = dragSlider.split("\\|", 2);
        double d = Math.max(0.0F, Math.min(1.0F, (f - dragX0) / Math.max(1.0F, dragW)));
        double e = dragMin + d * (dragMax - dragMin);
        if (dragStep > 0.0) {
            e = Math.round((e - dragMin) / dragStep) * dragStep + dragMin;
        }

        e = Math.max(dragMin, Math.min(dragMax, Math.round(e * 1000000.0) / 1000000.0));
        set(strings[0], strings[1], e);
    }

    private static void commitText() {
        if (focusText != null) {
            if (focusText.startsWith("hex:")) {
                String[] strings1 = focusText.substring(4).split("\\|", 2);
                String string9 = textBuf.trim();
                if (string9.startsWith("#")) {
                    string9 = string9.substring(1);
                }

                if (string9.length() == 3) {
                    char c = string9.charAt(0);
                    char d = string9.charAt(0);
                    char e = string9.charAt(1);
                    char f = string9.charAt(1);
                    String string7 = String.valueOf(string9.charAt(2));
                    String string6 = String.valueOf(string9.charAt(2));
                    String string5 = String.valueOf(f);
                    String string4 = String.valueOf(e);
                    String string3 = String.valueOf(d);
                    String string2 = String.valueOf(c);
                    string9 = string2 + string3 + string4 + string5 + string6 + string7;
                }

                if (string9.matches("[0-9a-fA-F]{6}")) {
                    HSV.remove(focusText.substring(4));
                    String string8 = String.valueOf(string9.toUpperCase(Locale.ROOT));
                    String string1 = "#" + string8;
                    change(strings1[0], null, () -> set(strings1[0], strings1[1], string1));
                }

                focusText = null;
            } else {
                String[] strings = focusText.split("\\|", 2);
                String string = textBuf;
                focusText = null;
                change(strings[0], null, () -> set(strings[0], strings[1], string));
            }
        }
    }

    private static String ellipsize(
            Canvas canvas, String string, float f, String string1, float g) {
        if (string1 == null) {
            return "";
        }

        if (g <= 8.0F) {
            return "";
        }

        if (canvas.textWidth(string, f, string1) <= g) {
            return string1;
        }

        String string2;
        for (string2 = string1;
                string2.length() > 1;
                string2 = string2.substring(0, string2.length() - 1)) {
            String string3 = String.valueOf(string2);
            if (!(canvas.textWidth(string, f, string3 + "…") > g)) {
                break;
            }
        }

        String string4 = String.valueOf(string2);
        return string4 + "…";
    }

    public static boolean over(float f, float g) {
        if (popId != null && in(f, g, popX, popY, popW, popH)) {
            return true;
        }

        for (float[] h : (Iterable<float[]>) AREAS) {
            if (in(f, g, h[0], h[1], h[2], h[3])) {
                return true;
            }
        }

        return false;
    }

    static boolean covers(float f, float g, float h) {
        if (popId != null && f + h > popX && f < popX + popW && g + h > popY && g < popY + popH) {
            return true;
        }

        for (float[] i : (Iterable<float[]>) AREAS) {
            if (f + h > i[0] && f < i[0] + i[2] && g + h > i[1] && g < i[1] + i[3]) {
                return true;
            }
        }

        return false;
    }

    public static boolean onMouse(int i, int j, float f, float g) {
        lastMx = f;
        lastMy = g;
        if (j == 0) {
            mouseDown = false;
            if (cardDrag) {
                cardDrag = false;
                return true;
            } else if (dragSlider != null) {
                updateSlider(f);
                dragSlider = null;
                HudHistory.commit(store(), null);
                return true;
            } else if (dragHsv != null) {
                updateHsv(f);
                dragHsv = null;
                HudHistory.commit(store(), null);
                return true;
            } else {
                return !HudLayout.draggingElement() && over(f, g);
            }
        } else {
            if (j != 1) {
                return false;
            }

            listen = null;
            if (popId != null && !in(f, g, popX, popY, popW, popH)) {
                closePop();
                return true;
            }

            if (!over(f, g)) {
                commitText();
                return false;
            }

            mouseDown = i == 0;

            for (int k = HITS.size() - 1; k >= 0; k--) {
                HudEditorPanel.Hit hit = (HudEditorPanel.Hit) HITS.get(k);
                if (in(f, g, hit.x, hit.y, hit.w, hit.h)) {
                    HudEditorPanel.Action action = i == 1 ? hit.right : hit.left;
                    if (action != null) {
                        commitText();
                        UiSounds.beginClick();

                        try {
                            action.run();
                        } finally {
                            UiSounds.endClick(cardDrag || dragSlider != null || dragHsv != null);
                        }

                        return true;
                    }
                }
            }

            commitText();
            return true;
        }
    }

    public static boolean onScroll(float f, float g, double d) {
        if (popId != null && in(f, g, popX, popY, popW, popH)) {
            popScroll =
                    clamp(
                            popScroll - (float) d * 27.0F * 2.0F,
                            0.0F,
                            Math.max(0.0F, popOpts.size() * 27.0F - (popH - 12.0F)));
            return true;
        }

        closePop();
        if (!over(f, g)) {
            return false;
        }

        if (selected != null) {
            scrollTarget -= (float) d * 40.0F;
        } else {
            listScrollTarget -= (float) d * 40.0F;
        }

        return true;
    }

    public static boolean onKey(int i) {
        if (listen != null) {
            String string = listen;
            listen = null;
            int j = string.indexOf(124);
            String string1 = string.substring(0, j);
            change(
                    string1,
                    null,
                    () ->
                            set(
                                    string1,
                                    string.substring(j + 1),
                                    i == 256 ? "NONE" : KeyNames.name(i)));
            UiSounds.tick(0.8F);
            return true;
        }

        if (popId != null && i == 256) {
            closePop();
            return true;
        }

        if (focusText == null) {
            return HudLayout.onEditorKey(i);
        }

        switch (i) {
            case 256:
                focusText = null;
                break;
            case 257:
            case 335:
                commitText();
                break;
            case 259:
                if (!textBuf.isEmpty()) {
                    textBuf =
                            textBuf.substring(0, textBuf.offsetByCodePoints(textBuf.length(), -1));
                }
        }

        return true;
    }

    public static boolean onChar(String string) {
        if (focusText != null
                && string != null
                && !string.isEmpty()
                && !Character.isISOControl(string.charAt(0))) {
            if (textBuf.length() < 120) {
                String string3 = textBuf;
                String string2 = String.valueOf(string);
                String string1 = String.valueOf(string3);
                textBuf = string1 + string2;
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean typing() {
        return focusText != null;
    }

    interface Action {
        void run();
    }

    private record Group(GuiData.Setting section, List<GuiData.Setting> rows) {}

    private record Hit(
            float x,
            float y,
            float w,
            float h,
            HudEditorPanel.Action left,
            HudEditorPanel.Action right) {}
}
