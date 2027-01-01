package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.clickgui.GuiData;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.TextInput;
import dev.clarity.config.ClarityConfig;
import dev.clarity.script.ScriptHud;
import dev.clarity.util.UiSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.nanovg.NanoVG;

public final class HudLayout {
    public static final String NOTIFICATIONS = "Notifications";
    public static final String ARRAYLIST = "ArrayList";
    public static final String KEYBINDS = "Keybind List";
    public static final String MUSIC = "Music Player";
    public static final String LYRICS = "Lyrics";
    public static final String TARGET = "Target Hud";
    public static final String INFO = "HUD";
    public static final String POTIONS = "Potion HUD";
    public static final String ARMOR = "Armor HUD";
    public static final String ISLAND = "Dynamic Island";
    public static final String FLAGS = "Flag Trace";
    private static final float CENTER_BAND = 8.0F;
    private static final float SNAP = 5.0F;
    private static final float MARGIN = 14.0F;
    private static final float GAP = 8.0F;
    private static final float GRID = 10.0F;
    private static final int GRID_MAJOR = 5;
    private static final Map<String, HudLayout.Rect> RECTS = new LinkedHashMap<>();
    private static long frame = 0L;
    private static float canvasW = 1.0F;
    private static float canvasH = 1.0F;
    private static boolean editing;
    private static String dragging;
    private static String hovered;
    private static float grabX;
    private static float grabY;
    private static boolean snappedCenter;
    private static float guideX = Float.NaN;
    private static float guideY = Float.NaN;
    private static String scaling;
    private static float scaleFrom;
    private static float scaleDist;
    private static float cornerX;
    private static float cornerY;
    private static boolean gridOn;
    private static String lastApplied = "";
    private static boolean moved;
    private static volatile String pendingOpen;
    private static float pressX;
    private static float pressY;
    private static final String NAME;
    private static boolean emptyShown;
    private static final Map<String, float[]> EASE = new HashMap<>();
    private static long easeAt;
    private static float easeK;
    private static final int NVG_ALIGN_CENTER_MIDDLE = 18;

    private HudLayout() {}

    public static boolean isEditing() {
        return editing;
    }

    public static float canvasW() {
        return canvasW;
    }

    public static float canvasH() {
        return canvasH;
    }

    public static void aiPlace(String string, float f, float g, float h, float i) {
        float j = canvasW;
        float k = canvasH;
        float l = clamp(f, 0.0F, Math.max(0.0F, j - h));
        float m = clamp(g, 0.0F, Math.max(0.0F, k - i));
        boolean bl = Math.abs(l + h * 0.5F - j * 0.5F) <= 2.0F;
        lastApplied = "";
        apply(string, l, m, h, i, j, k, bl);
    }

    public static boolean draggingElement() {
        return editing && activeId() != null;
    }

    static String activeId() {
        return scaling != null ? scaling : (dragging != null && moved ? dragging : null);
    }

    static String activeHint() {
        if (scaling != null) {
            String string =
                    String.valueOf(Math.round(num(scaling, scaleKey(scaling), 1.0F) * 100.0F));
            return string + "%";
        }

        float[] f = rectOf(dragging);
        String string5;
        if (f == null) {
            string5 = "";
        } else {
            int i = Math.round(f[0]);
            String string2 = String.valueOf(Math.round(f[1]));
            String string1 = String.valueOf(i);
            string5 = string1 + ", " + string2 + "   ";
        }

        String string4 = String.valueOf(gridOn ? "Snapping to the grid" : "Hold Ctrl for a grid");
        String string3 = String.valueOf(string5);
        return string3 + string4;
    }

    public static void onScroll(double d) {
        if (editing) {
            float[] f = cursor();
            float g = HudStyle.scale();
            if (f != null) {
                HudEditorPanel.onScroll(f[0] * g, f[1] * g, d);
            }
        }
    }

    public static void openAfterGui(String string) {
        pendingOpen = string == null ? "" : string;
    }

    public static void enter() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!editing
                && minecraft != null
                && minecraft.player != null
                && minecraft.gui.screen() == null) {
            editing = true;
            UiSounds.play(UiSounds.Sound.OPEN);
            scaling = null;
            dragging = null;
            hovered = null;
            lastApplied = "";
            HudEditorPanel.reset();

            try {
                KeyMapping.releaseAll();
            } catch (Throwable throwable) {
            }

            minecraft.mouseHandler.releaseMouse();
            TextInput.start(HudLayout.class);
        }
    }

    public static void toggle() {
        if (editing) {
            exit();
        } else {
            enter();
        }
    }

    public static void exit() {
        exit(true);
    }

    public static void exitNoGrab() {
        exit(false);
    }

    private static void exit(boolean bl) {
        if (editing) {
            HudEditorPanel.reset();
            UiSounds.play(UiSounds.Sound.CLOSE);
            editing = false;
            TextInput.stop(HudLayout.class);
            scaling = null;
            dragging = null;
            hovered = null;
            RECTS.clear();
            Minecraft minecraft = Minecraft.getInstance();
            if (bl
                    && minecraft != null
                    && minecraft.player != null
                    && minecraft.gui.screen() == null) {
                minecraft.mouseHandler.grabMouse();
            }
        }
    }

    public static void validate() {
        if (pendingOpen != null) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.gui.screen() == null && minecraft.player != null) {
                String string = pendingOpen;
                pendingOpen = null;
                enter();
                if (!string.isEmpty()) {
                    HudEditorPanel.select(string);
                }
            }
        }

        if (editing) {
            Minecraft minecraft1 = Minecraft.getInstance();
            if (minecraft1 == null
                    || minecraft1.player == null
                    || minecraft1.gui.screen() != null
                    || minecraft1.gui.hud.isHidden()) {
                exitNoGrab();
            }
        }
    }

    public static void beginFrame(float f, float g) {
        frame++;
        canvasW = f;
        canvasH = g;
    }

    public static float[] rectOf(String string) {
        HudLayout.Rect rect = (HudLayout.Rect) RECTS.get(string);
        return rect == null ? null : new float[] {rect.x, rect.y, rect.w, rect.h};
    }

    public static void report(String string, float f, float g, float h, float i) {
        if (editing && !(h <= 0.0F) && !(i <= 0.0F)) {
            HudLayout.Rect rect = RECTS.computeIfAbsent(string, string1 -> new HudLayout.Rect());
            rect.x = f;
            rect.y = g;
            rect.w = h;
            rect.h = i;
            rect.frame = frame;
        }
    }

    public static void onMouseButton(int i, int j) {
        if (editing) {
            float[] f = cursor();
            float g = HudStyle.scale();
            if (j == 0 && i == 0 && (dragging != null || scaling != null)) {
                if (moved || scaling != null) {
                    HudHistory.commit(HudEditorPanel.store(), null);
                }

                scaling = null;
                dragging = null;
                snappedCenter = false;
                guideY = Float.NaN;
                guideX = Float.NaN;
            } else if (f != null && HudEditorPanel.onMouse(i, j, f[0] * g, f[1] * g)) {
                scaling = null;
                dragging = null;
            } else if (j == 1 && f != null) {
                if (i == 0) {
                    String string = HudEditorPanel.selected();
                    float[] h = handle(string);
                    if (h != null && Math.hypot(f[0] - h[0], f[1] - h[1]) <= 11.0) {
                        HudHistory.begin(HudEditorPanel.store(), List.of(string));
                        scaling = string;
                        cornerX = h[2];
                        cornerY = h[3];
                        scaleFrom = num(string, scaleKey(string), 1.0F);
                        scaleDist =
                                Math.max(8.0F, (float) Math.hypot(f[0] - cornerX, f[1] - cornerY));
                        return;
                    }
                } else if (i != 1) {
                    return;
                }

                String string1 = pick(f[0], f[1]);
                if (string1 == null) {
                    HudEditorPanel.dismiss();
                } else {
                    HudEditorPanel.select(string1);
                    if (i == 0) {
                        HudLayout.Rect rect = (HudLayout.Rect) RECTS.get(string1);
                        HudHistory.begin(HudEditorPanel.store(), List.of(string1));
                        dragging = string1;
                        moved = false;
                        grabX = f[0] - rect.x;
                        grabY = f[1] - rect.y;
                        pressX = f[0];
                        pressY = f[1];
                        lastApplied = "";
                    }
                }
            }
        }
    }

    static boolean onEditorKey(int i) {
        if (i != 90 || !held(341) && !held(345)) {
            float f = i == 263 ? -1.0F : (i == 262 ? 1.0F : 0.0F);
            float g = i == 265 ? -1.0F : (i == 264 ? 1.0F : 0.0F);
            String string = HudEditorPanel.selected();
            HudLayout.Rect rect = string == null ? null : (HudLayout.Rect) RECTS.get(string);
            if ((f != 0.0F || g != 0.0F) && rect != null && rect.frame >= frame - 1L) {
                float h = !held(340) && !held(344) ? 1.0F : 10.0F;
                float j = clamp(rect.x + f * h, 0.0F, Math.max(0.0F, canvasW - rect.w));
                float k = clamp(rect.y + g * h, 0.0F, Math.max(0.0F, canvasH - rect.h));
                String string1 = String.valueOf(string);
                HudEditorPanel.change(
                        string,
                        "nudge:" + string1,
                        () ->
                                place(
                                        string,
                                        j,
                                        k,
                                        rect,
                                        f == 0.0F
                                                && Math.abs(j + rect.w * 0.5F - canvasW * 0.5F)
                                                        < 1.0F));
                return true;
            } else {
                return false;
            }
        } else {
            HudEditorPanel.undo();
            return true;
        }
    }

    private static void place(String string, float f, float g, HudLayout.Rect rect, boolean bl) {
        lastApplied = "";
        apply(string, f, g, rect.w, rect.h, canvasW, canvasH, bl);
        rect.x = f;
        rect.y = g;
    }

    private static boolean held(int i) {
        Minecraft minecraft = Minecraft.getInstance();

        try {
            return minecraft != null && GLFW.glfwGetKey(minecraft.getWindow().handle(), i) == 1;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static String scaleKey(String string) {
        return "HUD".equals(string) ? "Info Scale" : "Element Scale";
    }

    private static GuiData.Setting setting(String string, String string1) {
        GuiData.Module module = (GuiData.Module) GuiData.get().modules.get(string);
        if (module != null) {
            for (GuiData.Setting setting : module.settings) {
                if (setting.name.equals(string1)) {
                    return setting;
                }
            }
        }

        return null;
    }

    private static float num(String string, String string1, float f) {
        return HudEditorPanel.store().value(string, string1) instanceof Number number
                ? number.floatValue()
                : f;
    }

    private static float[] handle(String string) {
        HudLayout.Rect rect = string == null ? null : (HudLayout.Rect) RECTS.get(string);
        if (rect != null && rect.frame >= frame - 1L && setting(string, scaleKey(string)) != null) {
            boolean bl = rect.x + rect.w * 0.5F < canvasW * 0.5F + 1.0F;
            boolean bl1 = rect.y + rect.h * 0.5F < canvasH * 0.5F;
            float f = 5.0F;
            return new float[] {
                bl ? rect.x + rect.w + f : rect.x - f,
                bl1 ? rect.y + rect.h + f : rect.y - f,
                bl ? rect.x : rect.x + rect.w,
                bl1 ? rect.y : rect.y + rect.h
            };
        } else {
            return null;
        }
    }

    static void tidy() {
        ArrayList<String> arrayList = new ArrayList<>();

        for (var entry : RECTS.entrySet()) {
            if (((HudLayout.Rect) entry.getValue()).frame >= frame - 1L) {
                arrayList.add((String) entry.getKey());
            }
        }

        if (!arrayList.isEmpty()) {
            HudHistory.begin(HudEditorPanel.store(), arrayList);
            float j = canvasW;
            float k = canvasH;
            float f = 14.0F;
            float g = 8.0F;
            Minecraft minecraft = Minecraft.getInstance();
            float h = HudElements.bottomCenterClear(minecraft, j) + 6.0F;
            ArrayList<String> arrayList1 = new ArrayList<>();

            for (String string : new String[] {"Clarity Icon", "HUD"}) {
                if (arrayList.contains(string)) {
                    arrayList1.add(string);
                }
            }

            float l = 0.0F;
            float m = 14.0F;

            for (String string3 : (Iterable<String>) arrayList1) {
                l = Math.max(l, ((HudLayout.Rect) RECTS.get(string3)).h);
            }

            for (String string4 : (Iterable<String>) arrayList1) {
                HudLayout.Rect rect = (HudLayout.Rect) RECTS.get(string4);
                place(string4, m, 14.0F + (l - rect.h) * 0.5F, rect, false);
                m += rect.w + 8.0F;
            }

            float n = 14.0F + (l > 0.0F ? l + 8.0F : 0.0F);
            float o = k - 215.0F;
            float p = 14.0F;
            float i = k - 14.0F;
            ArrayList<String> arrayList2 = new ArrayList<>();

            for (String string1 : new String[] {"Minimap", "Music Player", "Keybind List"}) {
                if (arrayList.contains(string1)) {
                    HudLayout.Rect rect1 = (HudLayout.Rect) RECTS.get(string1);
                    if (n + rect1.h > o && n > 14.0F) {
                        arrayList2.add(string1);
                    } else {
                        place(string1, 14.0F, n, rect1, false);
                        n += rect1.h + 8.0F;
                    }
                }
            }

            if (arrayList.contains("Dynamic Island")) {
                HudLayout.Rect rect3 = (HudLayout.Rect) RECTS.get("Dynamic Island");
                place("Dynamic Island", (j - rect3.w) * 0.5F, 14.0F, rect3, true);
            }

            if (arrayList.contains("ArrayList")) {
                HudLayout.Rect rect4 = (HudLayout.Rect) RECTS.get("ArrayList");
                place("ArrayList", j - 14.0F - rect4.w, 14.0F, rect4, false);
                p = 14.0F + rect4.h + 16.0F;
            }

            ArrayList<String> arrayList3 = new ArrayList<>(List.of("Text Display", "BPS", "AC Detector"));
            arrayList3.addAll(arrayList2);
            arrayList3.add("Flag Trace");
            arrayList3.add("Notifications");

            for (String string5 : (Iterable<String>) arrayList3) {
                if (arrayList.contains(string5)) {
                    HudLayout.Rect rect7 = (HudLayout.Rect) RECTS.get(string5);
                    i -= rect7.h;
                    place(string5, j - 14.0F - rect7.w, Math.max(0.0F, i), rect7, false);
                    i -= 8.0F;
                }
            }

            if (arrayList.contains("Custom Scoreboard")) {
                HudLayout.Rect rect5 = (HudLayout.Rect) RECTS.get("Custom Scoreboard");
                place(
                        "Custom Scoreboard",
                        j - 14.0F - rect5.w,
                        clamp((k - rect5.h) * 0.5F, p, Math.max(p, i - 8.0F - rect5.h)),
                        rect5,
                        false);
            }

            float q = k - h;

            for (String string2 : new String[] {"Armor HUD", "Potion HUD", "Lyrics"}) {
                if (arrayList.contains(string2)) {
                    HudLayout.Rect rect2 = (HudLayout.Rect) RECTS.get(string2);
                    q -= rect2.h;
                    place(string2, (j - rect2.w) * 0.5F, q, rect2, true);
                    q -= 8.0F;
                }
            }

            if (arrayList.contains("Target Hud")) {
                HudLayout.Rect rect6 = (HudLayout.Rect) RECTS.get("Target Hud");
                place(
                        "Target Hud",
                        Math.min(j * 0.5F + 70.0F, j - 14.0F - rect6.w),
                        Math.min(k * 0.5F + 34.0F, Math.max(0.0F, q - rect6.h)),
                        rect6,
                        false);
            }

            HudHistory.commit(HudEditorPanel.store(), null);
            lastApplied = "";
            HudEditorPanel.select(null);
            HudEditorPanel.say("Tidied up");
            UiSounds.play(UiSounds.Sound.SUCCESS);
        }
    }

    private static float[] snap(boolean bl, float f, float g, float h, String string) {
        float[] i = new float[] {5.01F, Float.NaN};
        near(i, f, 14.0F);
        near(i, f + g, h - 14.0F);

        for (var entry : RECTS.entrySet()) {
            HudLayout.Rect rect = (HudLayout.Rect) entry.getValue();
            if (rect.frame >= frame - 1L && !((String) entry.getKey()).equals(string)) {
                float j = bl ? rect.x : rect.y;
                float k = j + (bl ? rect.w : rect.h);
                near(i, f, j);
                near(i, f + g, k);
                near(i, f, k + 8.0F);
                near(i, f + g, j - 8.0F);
                near(i, f + g * 0.5F, (j + k) * 0.5F);
            }
        }

        return Float.isNaN(i[1]) ? null : i;
    }

    private static void near(float[] f, float g, float h) {
        if (Math.abs(h - g) < Math.abs(f[0])) {
            f[0] = h - g;
            f[1] = h;
        }
    }

    private static boolean gridKeyHeld() {
        return held(341);
    }

    private static float snapAxis(float f, float g, float h, float i) {
        float j = Math.round(f / i) * i;
        float k = Math.round((f + g) / i) * i - g;
        float l = Math.abs(j - f) <= Math.abs(k - f) ? j : k;
        return clamp(l, 0.0F, Math.max(0.0F, h - g));
    }

    private static float[] cursor() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return null;
        }

        try {
            long l = minecraft.getWindow().handle();
            double[] d = new double[1];
            double[] e = new double[1];
            int[] i = new int[1];
            int[] j = new int[1];
            GLFW.glfwGetCursorPos(l, d, e);
            GLFW.glfwGetWindowSize(l, i, j);
            return i[0] > 0 && j[0] > 0
                    ? new float[] {(float) (d[0] / i[0] * canvasW), (float) (e[0] / j[0] * canvasH)}
                    : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static String pick(float f, float g) {
        String string = null;
        float h = Float.MAX_VALUE;

        for (var entry : RECTS.entrySet()) {
            HudLayout.Rect rect = (HudLayout.Rect) entry.getValue();
            if (rect.frame >= frame - 1L
                    && f >= rect.x
                    && f <= rect.x + rect.w
                    && g >= rect.y
                    && g <= rect.y + rect.h
                    && rect.w * rect.h < h) {
                string = (String) entry.getKey();
                h = rect.w * rect.h;
            }
        }

        return string;
    }

    public static void drawOverlay(long l, float f, float g) {
        if (editing) {
            gridOn = dragging != null && gridKeyHeld();
            float[] h = cursor();
            if (dragging != null && h != null) {
                if (!moved && Math.hypot(h[0] - pressX, h[1] - pressY) > 3.0) {
                    moved = true;
                }

                HudLayout.Rect rect = (HudLayout.Rect) RECTS.get(dragging);
                if (moved && rect != null && rect.frame == frame) {
                    drag(rect, h, f, g);
                }
            }

            if (scaling != null && h != null) {
                float r =
                        scaleFrom * (float) Math.hypot(h[0] - cornerX, h[1] - cornerY) / scaleDist;
                r = clamp(Math.round(r * 20.0F) / 20.0F, 0.3F, 3.0F);
                if (Math.abs(r - num(scaling, scaleKey(scaling), 1.0F)) > 0.001F) {
                    ClarityConfig.putSettings(scaling, Map.of(scaleKey(scaling), r), true);
                }
            }

            float s = HudStyle.scale();
            boolean bl = draggingElement();
            boolean bl1 = h != null && HudEditorPanel.over(h[0] * s, h[1] * s);
            String string = HudEditorPanel.selected();
            hovered = !bl && h != null && !bl1 ? pick(h[0], h[1]) : null;
            ClarityDraw.fillRRect(l, 0.0F, 0.0F, f, g, 0.0F, 1241513984);
            if (gridOn) {
                drawGrid(l, f, g);
            }

            if (bl && dragging != null) {
                int i = HudEditorPanel.a(16777215, 0.8F);
                if (!Float.isNaN(guideX)) {
                    ClarityDraw.fillRRect(l, guideX - 0.5F, 0.0F, 1.0F, g, 0.0F, i);
                }

                if (!Float.isNaN(guideY)) {
                    ClarityDraw.fillRRect(l, 0.0F, guideY - 0.5F, f, 1.0F, 0.0F, i);
                }
            }

            int t = 0;

            for (var entry : RECTS.entrySet()) {
                HudLayout.Rect rect1 = (HudLayout.Rect) entry.getValue();
                if (rect1.frame == frame) {
                    t++;
                    String string1 = (String) entry.getKey();
                    boolean bl2 =
                            string1.equals(dragging)
                                    || string1.equals(scaling)
                                    || string1.equals(string);
                    float j = ease(string1, bl2 ? 1.0F : (string1.equals(hovered) ? 0.55F : 0.0F));
                    float k = 5.0F;
                    float m = rect1.x - k;
                    float n = rect1.y - k;
                    float o = rect1.w + k * 2.0F;
                    float p = rect1.h + k * 2.0F;
                    float q = Math.min(16.0F, Math.min(o, p) * 0.5F);
                    ClarityDraw.strokeRRect(
                            l,
                            m,
                            n,
                            o,
                            p,
                            q,
                            1.0F + 0.6F * j,
                            HudEditorPanel.a(16777215, (bl && !bl2 ? 0.12F : 0.24F) + 0.76F * j));
                }
            }

            for (var entry1 : RECTS.entrySet()) {
                HudLayout.Rect rect2 = (HudLayout.Rect) entry1.getValue();
                String string2 = (String) entry1.getKey();
                boolean bl3 = string2.equals(string);
                if (rect2.frame == frame && !bl && (bl3 || string2.equals(hovered))) {
                    String string3 = HudEditorPanel.title(string2);
                    float x = ClarityDraw.textWidth(l, NAME, 11.5F, 0.0F, string3) + 20.0F;
                    float y = 21.0F;
                    float z = clamp(rect2.x + (rect2.w - x) * 0.5F, 4.0F, f - x - 4.0F);
                    float ba = rect2.y - 5.0F - y * 0.5F;
                    if (ba < 4.0F) {
                        ba = rect2.y + rect2.h + 5.0F - y * 0.5F;
                    }

                    ClarityDraw.fillRRect(
                            l,
                            z,
                            ba,
                            x,
                            y,
                            y * 0.5F,
                            HudEditorPanel.a(bl3 ? 16777215 : 657932, bl3 ? 1.0F : 0.96F));
                    ClarityDraw.text(
                            l,
                            NAME,
                            11.5F,
                            0.0F,
                            HudEditorPanel.a(bl3 ? 657932 : 16777215, 1.0F),
                            18,
                            z + x * 0.5F,
                            ba + y * 0.5F + 0.5F,
                            string3);
                }
            }

            float[] u = dragging != null && moved ? null : handle(string);
            if (u != null) {
                float v =
                        (h == null || !(Math.hypot(h[0] - u[0], h[1] - u[1]) <= 11.0))
                                        && scaling == null
                                ? 0.0F
                                : 1.0F;
                float w = 5.5F + 1.5F * ease("#handle", v);
                ClarityDraw.fillRRect(
                        l,
                        u[0] - w - 1.5F,
                        u[1] - w - 1.5F,
                        w * 2.0F + 3.0F,
                        w * 2.0F + 3.0F,
                        w + 1.5F,
                        HudEditorPanel.a(657932, 1.0F));
                ClarityDraw.fillRRect(l, u[0] - w, u[1] - w, w * 2.0F, w * 2.0F, w, -1);
            }

            if (t == 0 && !emptyShown) {
                emptyShown = true;
                HudEditorPanel.openList();
            }

            if (t > 0) {
                emptyShown = false;
            }

            NanoVG.nvgSave(l);
            NanoVG.nvgScale(l, 1.0F / s, 1.0F / s);
            HudEditorPanel.draw(
                    l, f * s, g * s, h == null ? -1.0F : h[0] * s, h == null ? -1.0F : h[1] * s);
            NanoVG.nvgRestore(l);
        }
    }

    private static float ease(String string, float f) {
        long l = System.nanoTime();
        if (l - easeAt > 2000000L) {
            easeK =
                    1.0F
                            - (float)
                                    Math.exp(
                                            -Math.min(0.05F, (float) (l - easeAt) / 1.0E9F)
                                                    * 24.0F);
            easeAt = l;
        }

        float[] g = EASE.computeIfAbsent(string, string1 -> new float[] {0.0F});
        g[0] += (f - g[0]) * easeK;
        return g[0];
    }

    private static void drag(HudLayout.Rect rect, float[] f, float g, float h) {
        float i = clamp(f[0] - grabX, 0.0F, Math.max(0.0F, g - rect.w));
        float j = clamp(f[1] - grabY, 0.0F, Math.max(0.0F, h - rect.h));
        guideY = Float.NaN;
        guideX = Float.NaN;
        if (gridOn) {
            i = snapAxis(i, rect.w, g, 10.0F);
            j = snapAxis(j, rect.h, h, 10.0F);
        } else {
            float[] k = snap(true, i, rect.w, g, dragging);
            float[] l = snap(false, j, rect.h, h, dragging);
            if (k != null) {
                i = clamp(i + k[0], 0.0F, Math.max(0.0F, g - rect.w));
                guideX = k[1];
            }

            if (l != null) {
                j = clamp(j + l[0], 0.0F, Math.max(0.0F, h - rect.h));
                guideY = l[1];
            }
        }

        snappedCenter = Math.abs(i + rect.w * 0.5F - g * 0.5F) <= (gridOn ? 5.0F : 8.0F);
        if (snappedCenter) {
            i = (g - rect.w) * 0.5F;
            guideX = g * 0.5F;
        }

        apply(dragging, i, j, rect.w, rect.h, g, h, snappedCenter);
        rect.x = i;
        rect.y = j;
    }

    private static void drawGrid(long l, float f, float g) {
        int i = HudEditorPanel.a(16777215, 0.05F);
        int j = HudEditorPanel.a(16777215, 0.13F);
        int k = 0;

        for (float h = 0.0F; h <= f; k++) {
            ClarityDraw.fillRRect(l, h - 0.5F, 0.0F, 1.0F, g, 0.0F, k % 5 == 0 ? j : i);
            h += 10.0F;
        }

        k = 0;

        for (float m = 0.0F; m <= g; k++) {
            ClarityDraw.fillRRect(l, 0.0F, m - 0.5F, f, 1.0F, 0.0F, k % 5 == 0 ? j : i);
            m += 10.0F;
        }
    }

    private static void apply(
            String string, float f, float g, float h, float i, float j, float k, boolean bl) {
        float[] l = HudStyle.offsetOf(string);
        f -= l[0];
        g -= l[1];
        float m = f + h * 0.5F;
        float n = g + i * 0.5F;
        boolean bl1 = m < j * 0.5F;
        boolean bl2 = n < k * 0.5F;
        float o = bl1 ? f : j - f - h;
        float p = bl2 ? g : k - g - i;
        LinkedHashMap<String, Comparable> linkedHashMap = new LinkedHashMap<>();
        switch (string) {
            case "Notifications":
                String string14 = "Position";
                String string17 = bl2 ? "Top " : "Bottom ";
                String string2 = String.valueOf(bl ? "Center" : (bl1 ? "Left" : "Right"));
                String string1 = String.valueOf(string17);
                linkedHashMap.put(string14, string1 + string2);
                linkedHashMap.put("X Offset", Math.max(0, Math.round(o)));
                linkedHashMap.put("Y Offset", Math.max(0, Math.round(p)));
                break;
            case "Lyrics":
                String string13 = "Anchor";
                String string16 = bl2 ? "Top " : "Bottom ";
                String string4 = String.valueOf(bl ? "Center" : (bl1 ? "Left" : "Right"));
                String string3 = String.valueOf(string16);
                linkedHashMap.put(string13, string3 + string4);
                linkedHashMap.put("X Offset", bl ? 0 : Math.max(0, Math.round(o)));
                linkedHashMap.put("Y Offset", Math.max(0, Math.round(p)));
                break;
            case "Keybind List", "Music Player", "Potion HUD", "Armor HUD", "Flag Trace", "BPS", "Clarity Icon", "Text Display", "AC Detector", "Minimap":
                String string12 = "Anchor";
                String string15 = bl2 ? "Top " : "Bottom ";
                String string6 = String.valueOf(bl ? "Center" : (bl1 ? "Left" : "Right"));
                String string5 = String.valueOf(string15);
                linkedHashMap.put(string12, string5 + string6);
                linkedHashMap.put("X Offset", bl ? 0 : Math.max(0, Math.round(o)));
                linkedHashMap.put("Y Offset", Math.max(0, Math.round(p)));
                break;
            case "Target Hud":
                if (!bl2 && bl) {
                    Minecraft minecraft = Minecraft.getInstance();
                    float q = HudElements.bottomCenterClear(minecraft, j);
                    linkedHashMap.put("Anchor", "Bottom Center");
                    linkedHashMap.put("X", 0);
                    linkedHashMap.put("Y", Math.round(k - i - q - g));
                } else {
                    String string18 = "Anchor";
                    String string19 = bl2 ? "Top " : "Bottom ";
                    String string8 = String.valueOf(bl1 ? "Left" : "Right");
                    String string7 = String.valueOf(string19);
                    linkedHashMap.put(string18, string7 + string8);
                    linkedHashMap.put("X", Math.max(0, Math.round(o)));
                    linkedHashMap.put("Y", Math.max(0, Math.round(p)));
                }
                break;
            case "Custom Scoreboard":
                linkedHashMap.put("Side", bl1 ? "Left" : "Right");
                linkedHashMap.put("X Offset", Math.max(0, Math.round(o)));
                linkedHashMap.put("Y Offset", Math.round(n - k * 0.5F));
                break;
            case "ArrayList":
                linkedHashMap.put("Side", bl1 ? "Left" : "Right");
                linkedHashMap.put("Margin X", Math.max(0, Math.round(o)));
                linkedHashMap.put("Margin Y", Math.max(0, Math.round(g)));
                break;
            case "HUD":
                linkedHashMap.put("X", Math.max(0, Math.round(f)));
                linkedHashMap.put("Y", Math.max(0, Math.round(g)));
                break;
            case "Dynamic Island":
                linkedHashMap.put(
                        "Center X",
                        bl
                                ? 0.5F
                                : Math.round((f + h * 0.5F) / Math.max(1.0F, j) * 1000.0F)
                                        / 1000.0F);
                linkedHashMap.put("Y Offset", Math.max(0, Math.round(g)));
                break;
            default:
                if (ScriptHud.owns(string)) {
                    ScriptHud.place(string, f, g, h, i, j, k);
                }

                return;
        }

        String string10 = String.valueOf(String.valueOf(linkedHashMap));
        String string9 = String.valueOf(string);
        String string11 = string9 + string10;
        if (!string11.equals(lastApplied)) {
            lastApplied = string11;
            ClarityConfig.putSettings(string, linkedHashMap, true);
        }
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    static {
        String string = String.valueOf(ClarityFonts.key("Outfit"));
        NAME = string + "-med";
    }

    private static final class Rect {
        float x;
        float y;
        float w;
        float h;
        long frame;
    }
}
