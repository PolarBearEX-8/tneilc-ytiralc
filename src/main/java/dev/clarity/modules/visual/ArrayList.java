package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.nvg.ClarityDraw;
import dev.clarity.nvg.HudLayout;
import dev.clarity.nvg.HudStyle;
import dev.clarity.util.Chroma;

public class ArrayList extends ModuleBase {
    public static ArrayList INSTANCE;
    private static final float ANIM = 0.12F;
    private static final float MODE_GAP = 0.4F;
    private static final Map<String, Float> animWidths = new HashMap<>();
    private static final Map<String, Float> measuredWidths = new HashMap<>();
    private static final Map<String, Float> animAlpha = new HashMap<>();
    private static final Map<String, String> modeStrs = new HashMap<>();
    private static String lastSig = "";
    private static boolean rainbowNow;

    public ArrayList() {
        super("ArrayList", "HUD");
        INSTANCE = this;
    }

    public float textSize() {
        return islands()
                ? clamp((Float) this.getSetting("Text Size", 12.0F), 8.0F, 20.0F) + 0.5F
                : clamp((Float) this.getSetting("Text Size", 12.0F), 8.0F, 20.0F);
    }

    public boolean showMode() {
        return (Boolean) this.getSetting("Show Mode", true);
    }

    public String modeFormat() {
        return (String) this.getSetting("Mode Format", "Plain");
    }

    public String modeColor() {
        return (String) this.getSetting("Mode Color", "Secondary");
    }

    public boolean accentBar() {
        return !islands() && (Boolean) this.getSetting("Accent Bar", true);
    }

    public boolean barInner() {
        return "Inner".equals(this.getSetting("Bar Side", "Outer"));
    }

    public float barWidth() {
        return clamp((Float) this.getSetting("Bar Width", 2.0F), 1.0F, 6.0F);
    }

    public float barHeight() {
        return clamp((Float) this.getSetting("Bar Height", 0.6F), 0.2F, 1.0F);
    }

    public String textColor() {
        return (String) this.getSetting("Color Mode", "Text");
    }

    public float colorSpread() {
        return clamp((Float) this.getSetting("Color Spread", 0.045F), 0.005F, 0.25F);
    }

    public boolean hideVisuals() {
        return (Boolean) this.getSetting("Hide Visuals", false);
    }

    public String sort() {
        return (String) this.getSetting("Sort", "Length");
    }

    public String letterCase() {
        return (String) this.getSetting("Letter Case", "Normal");
    }

    public boolean alignEdge() {
        return "Edge".equals(this.getSetting("Text Align", "Center"));
    }

    public float rowHeightK() {
        return islands() ? 1.78F : clamp((Float) this.getSetting("Row Height", 1.8F), 1.2F, 3.0F);
    }

    public float sidePadK() {
        return islands() ? 1.75F : clamp((Float) this.getSetting("Side Padding", 1.5F), 0.3F, 3.0F);
    }

    public float rowGap() {
        return islands()
                ? Math.max(3.5F, clamp((Float) this.getSetting("Row Gap", 0.0F), 0.0F, 10.0F))
                : clamp((Float) this.getSetting("Row Gap", 0.0F), 0.0F, 10.0F);
    }

    public boolean rowPanels() {
        return islands() || !"None".equals(this.getSetting("Row Background", "Panels"));
    }

    public String animation() {
        return (String) this.getSetting("Animation", "Slide");
    }

    public float animSpeed() {
        return clamp((Float) this.getSetting("Animation Speed", 1.0F), 0.2F, 3.0F);
    }

    private static boolean islands() {
        return HudStyle.islands();
    }

    public boolean rightSide() {
        return !"Left".equalsIgnoreCase((String) this.getSetting("Side", "Right"));
    }

    public int marginX() {
        return (Integer) this.getSetting("Margin X", 6);
    }

    public int marginY() {
        return (Integer) this.getSetting("Margin Y", 12);
    }

    private boolean listed(ModuleBase moduleBase) {
        if (moduleBase.isEnabled() && !(moduleBase instanceof ArrayList)) {
            if (this.hideVisuals()) {
                String string = moduleBase.getCategory();
                if ("Visual".equalsIgnoreCase(string) || "HUD".equalsIgnoreCase(string)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public static void draw(long l, float f, float bx) {
        ArrayList arrayList = INSTANCE;
        if (arrayList != null) {
            boolean bl = arrayList.rightSide();
            float g = arrayList.marginX();
            float h = arrayList.marginY();
            float i = arrayList.textSize();
            float j = Math.round(i * arrayList.rowHeightK());
            float k = Math.round(i * arrayList.sidePadK());
            float m = arrayList.rowGap();
            boolean bl1 = arrayList.showMode();
            boolean bl2 = arrayList.accentBar();
            String string = arrayList.textColor();
            float n = arrayList.colorSpread();
            float o = islands() ? j * 0.5F : Math.min(j * 0.5F, HudStyle.radius() * 0.5F);
            String string1 = arrayList.animation();
            float p =
                    "None".equals(string1) ? 1.0F : Math.min(1.0F, 0.12F * arrayList.animSpeed());
            String string2 = islands() ? HudStyle.fontMedium() : HudStyle.fontBold();
            int q = HudStyle.text();
            int r = HudStyle.accent();
            int s = HudStyle.accent2();
            int t = HudStyle.muted();

            int u =
                    switch (arrayList.modeColor()) {
                        case "Accent" ->
                                r;
                        case "Text" ->
                                q;
                        default -> islands() ? r : t;
                    };
            List<ModuleBase> list = ModuleRegistry.all();
            java.util.ArrayList<ModuleBase> arrayList1 = new java.util.ArrayList<>(list.size());

            for (ModuleBase moduleBase : (Iterable<ModuleBase>) list) {
                if (arrayList.listed(moduleBase)) {
                    arrayList1.add(moduleBase);
                }
            }

            float bk = bl ? f - g : g;
            HudStyle.pivot(l, bk, h);
            if (arrayList1.isEmpty() && HudLayout.isEditing()) {
                float bm = 90.0F;
                HudStyle.report("ArrayList", bl ? f - g - bm : g, h, bm, j);
            }

            if (!arrayList1.isEmpty() || !animWidths.isEmpty()) {
                String string17 = arrayList.letterCase();
                String string18 = arrayList.modeFormat();
                String string10 = String.valueOf(string2);
                String string9 = String.valueOf(string18);
                String string8 = String.valueOf(string17);
                String string7 = String.valueOf(bl1);
                String string6 = String.valueOf(i);
                String string11 =
                        string6 + "|" + string7 + "|" + string8 + "|" + string9
                                + "|" + string10;
                if (!string11.equals(lastSig)) {
                    measuredWidths.clear();
                    lastSig = string11;
                }

                for (ModuleBase moduleBase1 : arrayList1) {
                    String string3 = moduleBase1.getName();
                    String string4 = bl1 ? ArrayListModes.modeOf(string3) : null;
                    if (!measuredWidths.containsKey(string3)
                            || !Objects.equals(string4, modeStrs.get(string3))) {
                        measuredWidths.put(
                                string3,
                                rowTextWidth(
                                        l,
                                        string2,
                                        arrayList.label(string3),
                                        arrayList.modeLabel(string4),
                                        i));
                        if (string4 == null) {
                            modeStrs.remove(string3);
                        } else {
                            modeStrs.put(string3, string4);
                        }
                    }
                }

                switch (arrayList.sort()) {
                    case "Alphabetical":
                        arrayList1.sort(
                                (moduleBase4, moduleBase5) ->
                                        moduleBase4
                                                .getName()
                                                .compareToIgnoreCase(moduleBase5.getName()));
                        break;
                    case "Category":
                        arrayList1.sort(
                                (moduleBase4, moduleBase5) -> {
                                    int categoryOrder =
                                            moduleBase4
                                                    .getCategory()
                                                    .compareToIgnoreCase(moduleBase5.getCategory());
                                    return categoryOrder != 0
                                            ? categoryOrder
                                            : Float.compare(
                                                    measuredWidths.getOrDefault(
                                                            moduleBase5.getName(), 0.0F),
                                                    measuredWidths.getOrDefault(
                                                            moduleBase4.getName(), 0.0F));
                                });
                        break;
                    default:
                        arrayList1.sort(
                                (moduleBase4, moduleBase5) ->
                                        Float.compare(
                                                measuredWidths.getOrDefault(
                                                        moduleBase5.getName(), 0.0F),
                                                measuredWidths.getOrDefault(
                                                        moduleBase4.getName(), 0.0F)));
                }

                HashSet<String> hashSet = new HashSet<>();

                for (ModuleBase moduleBase2 : arrayList1) {
                    String string12 = moduleBase2.getName();
                    hashSet.add(string12);
                    float v = measuredWidths.getOrDefault(string12, 0.0F) + k;
                    float w = animWidths.getOrDefault(string12, 0.0F);
                    if (w == 0.0F || !"Slide".equals(string1)) {
                        w = v;
                    }

                    animWidths.put(string12, w + (v - w) * p);
                    float x = animAlpha.getOrDefault(string12, 0.0F);
                    animAlpha.put(string12, x + (1.0F - x) * p);
                }

                for (String string14 : animWidths.keySet().toArray(new String[0])) {
                    if (!hashSet.contains(string14)) {
                        float bq =
                                "Slide".equals(string1)
                                        ? (Float) animWidths.get(string14) * (1.0F - p)
                                        : (Float) animWidths.get(string14);
                        float br = animAlpha.getOrDefault(string14, 1.0F) * (1.0F - p);
                        animAlpha.put(string14, br);
                        if ((bq < 0.5F || !"Slide".equals(string1)) && br < 0.03F) {
                            forget(string14);
                        } else {
                            animWidths.put(string14, bq);
                        }
                    }
                }

                java.util.ArrayList<String> arrayList2 = new java.util.ArrayList<>();

                for (ModuleBase moduleBase3 : arrayList1) {
                    arrayList2.add(moduleBase3.getName());
                }

                for (String string13 : animWidths.keySet()) {
                    if (!hashSet.contains(string13)) {
                        arrayList2.add(string13);
                    }
                }

                float bn = h;
                float bo = 0.0F;
                float bp = bn;
                double d = System.nanoTime() / 1.0E9;
                boolean bl3 = false;

                for (int y = 0; y < arrayList2.size(); y++) {
                    String string5 = (String) arrayList2.get(y);
                    float z = animWidths.getOrDefault(string5, 0.0F);
                    if (z < 1.0F) {
                        bn += j + m;
                    } else {
                        float ba = clamp(animAlpha.getOrDefault(string5, 1.0F), 0.0F, 1.0F);
                        bo = Math.max(bo, z);
                        bp = bn + j;
                        float bb =
                                "Slide".equals(string1)
                                        ? (1.0F - ba) * (bl ? 12.0F : -12.0F)
                                        : 0.0F;
                        float bc = (bl ? bk - z : bk) + bb;
                        if (arrayList.rowPanels()) {
                            HudStyle.panel(l, bc, bn, z, j, o, o, o, o, ba, false);
                        }
                        int bd =
                                switch (string) {
                                    case "Accent" ->
                                            HudStyle.accentAt(0.0F);
                                    case "Rainbow" -> {
                                        bl3 = true;
                                        yield Chroma.hsv(
                                                (float) ((d * 0.12 + y * n) % 1.0), 0.55F, 1.0F);
                                    }
                                    case "Gradient" ->
                                            HudStyle.mix(r, s, Math.min(1.0F, y * n * 4.0F));
                                    case "Wave" -> {
                                        bl3 = true;
                                        yield HudStyle.mix(
                                                r,
                                                s,
                                                0.5F
                                                        + 0.5F
                                                                * (float)
                                                                        Math.sin(
                                                                                d * 2.4
                                                                                        - y * n
                                                                                                * 12.0F));
                                    }
                                    default -> q;
                                };
                        if (bl2) {
                            float bs = arrayList.barWidth();
                            float bu = j * arrayList.barHeight();
                            boolean bl4 = bl != arrayList.barInner();
                            float be = bl4 ? bc + z - bs : bc;
                            int bf = "Text".equals(string) ? r : bd;
                            ClarityDraw.fillRRect(
                                    l,
                                    be,
                                    bn + (j - bu) * 0.5F,
                                    bs,
                                    bu,
                                    Math.min(1.0F, bs * 0.5F),
                                    HudStyle.argb(bf, ba));
                        }

                        float bt = Math.round(bn + j * 0.5F);
                        String string15 = arrayList.label(string5);
                        String string16 =
                                bl1 ? arrayList.modeLabel((String) modeStrs.get(string5)) : null;
                        float bv = HudStyle.textWidth(l, string2, i, 0.0F, string15);
                        float bw =
                                string16 == null
                                        ? 0.0F
                                        : HudStyle.textWidth(l, string2, i, 0.0F, string16);
                        float bg = string16 == null ? 0.0F : i * 0.4F;
                        float bh = bv + bg + bw;
                        float bi;
                        if (!arrayList.alignEdge()) {
                            bi = bc + z * 0.5F - bh * 0.5F;
                        } else {
                            float bj =
                                    k * 0.5F
                                            + (bl2 && bl != arrayList.barInner() == bl
                                                    ? arrayList.barWidth()
                                                    : 0.0F);
                            bi = bl ? bc + z - bj - bh : bc + bj;
                        }

                        bi = Math.round(bi);
                        HudStyle.drawText(
                                l, string2, i, 0.0F, HudStyle.argb(bd, ba), 17, bi, bt, string15);
                        if (string16 != null) {
                            HudStyle.drawText(
                                    l,
                                    string2,
                                    i,
                                    0.0F,
                                    HudStyle.argb(u, ba),
                                    17,
                                    bi + bv + bg,
                                    bt,
                                    string16);
                        }

                        bn += j + m;
                    }
                }

                rainbowNow = bl3 || HudStyle.accentAnimated();
                if (bo > 0.0F) {
                    HudStyle.report("ArrayList", bl ? bk - bo : bk, h, bo, bp - h);
                }
            }
        }
    }

    private String label(String string) {
        return switch (this.letterCase()) {
            case "lower" ->
                    string.toLowerCase(Locale.ROOT);
            case "UPPER" ->
                    string.toUpperCase(Locale.ROOT);
            default -> string;
        };
    }

    private String modeLabel(String string) {
        if (string == null) {
            return null;
        }

        String string1 = this.label(string);

        return switch (this.modeFormat()) {
            case "[Brackets]" -> {
                String string2 = String.valueOf(string1);
                yield "[" + string2 + "]";
            }
            case "(Parens)" -> {
                String string3 = String.valueOf(string1);
                yield "(" + string3 + ")";
            }
            case "- Dash" -> {
                String string4 = String.valueOf(string1);
                yield "- " + string4;
            }
            case "| Bar" -> {
                String string5 = String.valueOf(string1);
                yield "| " + string5;
            }
            default -> string1;
        };
    }

    private static float rowTextWidth(
            long l, String string, String string1, String string2, float f) {
        float g = HudStyle.textWidth(l, string, f, 0.0F, string1);
        if (string2 != null) {
            g += f * 0.4F + HudStyle.textWidth(l, string, f, 0.0F, string2);
        }

        return g;
    }

    public static boolean areAnimationsSettled() {
        for (float f : animAlpha.values()) {
            if (f < 0.985F && f > 0.015F) {
                return false;
            }
        }

        ArrayList arrayList = INSTANCE;
        if (arrayList != null) {
            if (rainbowNow) {
                return false;
            }

            for (ModuleBase moduleBase : ModuleRegistry.all()) {
                if (arrayList.listed(moduleBase)) {
                    float g = measuredWidths.getOrDefault(moduleBase.getName(), 0.0F);
                    if (g != 0.0F) {
                        float h = animWidths.getOrDefault(moduleBase.getName(), 0.0F);
                        if (Math.abs(
                                        g
                                                + Math.round(
                                                        arrayList.textSize() * arrayList.sidePadK())
                                                - h)
                                > 0.05F) {
                            return false;
                        }
                    }
                }
            }
        }

        for (var entry : animWidths.entrySet()) {
            if (!measuredWidths.containsKey(entry.getKey()) && (Float) entry.getValue() > 0.5F) {
                return false;
            }
        }

        return true;
    }

    private static void forget(String string) {
        animWidths.remove(string);
        measuredWidths.remove(string);
        animAlpha.remove(string);
        modeStrs.remove(string);
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : Math.min(f, h);
    }
}
