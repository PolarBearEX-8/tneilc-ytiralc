package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.utility.AntiCheatDetector;
import dev.clarity.modules.visual.ArmorHud;
import dev.clarity.modules.visual.BpsCounter;
import dev.clarity.modules.visual.HUD;
import dev.clarity.modules.visual.KeybindList;
import dev.clarity.modules.visual.MusicPlayer;
import dev.clarity.modules.visual.PotionHud;
import dev.clarity.modules.visual.TargetHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

final class IslandsHud {
    static final float PILL = 34.0F;
    static final float GAP = 6.0F;
    static final float RING = 28.0F;
    static final float STRIP = 41.0F;
    static final int SLOT = 2500139;
    private static final int LEFT = 17;
    private static final int CENTER = 18;
    private static final int RIGHT = 20;
    private static final Map<String, Float> KEY_ANIM = new HashMap<>();
    private static boolean keysMoving;
    private static final int PER_ROW = 6;
    static final float NOTE = 30.0F;

    private IslandsHud() {}

    static void pill(long l, float f, float g, float h, float i, float j) {
        HudStyle.panel(l, f, g, h, i, Math.min(h, i) * 0.5F, j);
    }

    static void ring(long l, float f, float g, float h, float i, float j, int k, float m) {
        j = clamp01(j);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgLineCap(l, 1);
            NanoVG.nvgStrokeWidth(l, i);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, f, g, h);
            NanoVG.nvgStrokeColor(l, ClarityNvg.argb(HudStyle.argb(HudStyle.track(), m), nVGColor));
            NanoVG.nvgStroke(l);
            if (j > 0.004F) {
                NanoVG.nvgBeginPath(l);
                if (j > 0.996F) {
                    NanoVG.nvgCircle(l, f, g, h);
                } else {
                    NanoVG.nvgArc(
                            l,
                            f,
                            g,
                            h,
                            (float) (-Math.PI / 2),
                            (float) ((-Math.PI / 2) + (Math.PI * 2) * j),
                            2);
                }

                NanoVG.nvgStrokeColor(l, ClarityNvg.argb(HudStyle.argb(k, m), nVGColor));
                NanoVG.nvgStroke(l);
            }

            NanoVG.nvgLineCap(l, 0);
        }
    }

    private static void disc(long l, float f, float g, float h, int i, float j) {
        ClarityDraw.fillRRect(l, f - h, g - h, h * 2.0F, h * 2.0F, h, HudStyle.argb(i, j));
    }

    private static void text(
            long l,
            String string,
            float f,
            int i,
            float g,
            int j,
            float h,
            float k,
            String string1) {
        HudStyle.drawText(l, string, f, 0.0F, HudStyle.argb(i, g), j, h, k, string1);
    }

    private static float width(long l, String string, float f, String string1) {
        return HudStyle.textWidth(l, string, f, 0.0F, string1);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static boolean rightHalf(String string) {
        return string != null && string.endsWith("Right");
    }

    static void info(long l, Minecraft minecraft, HUD hUD, String string, List<String[]> list) {
        ArrayList<List> arrayList = new ArrayList<>();
        if (!string.isEmpty()) {
            arrayList.add(List.of(new IslandsHud.Part(string, true, null)));
        }

        ArrayList<IslandsHud.Part> arrayList1 = new ArrayList<>();

        for (String[] strings : (Iterable<String[]>) list) {
            switch (strings[0]) {
                case "FPS":
                    arrayList1.add(new IslandsHud.Part(strings[1], true, "info.FPS"));
                    arrayList1.add(new IslandsHud.Part("fps", false, null));
                    break;
                case "Ping":
                    arrayList1.add(
                            new IslandsHud.Part(
                                    strings[1].replace("ms", ""), true, "info.Ping"));
                    arrayList1.add(new IslandsHud.Part("ms", false, null));

                default:
                    break;
            }
        }

        if (!arrayList1.isEmpty()) {
            arrayList.add(arrayList1);
        }

        for (String[] strings1 : (Iterable<String[]>) list) {
            if (!"FPS".equals(strings1[0]) && !"Ping".equals(strings1[0])) {
                String string3 = strings1[1];
                String string2 = String.valueOf(strings1[0]);
                arrayList.add(List.of(new IslandsHud.Part(string3, true, "info." + string2)));
            }
        }

        if (!arrayList.isEmpty()) {
            float s = hUD.infoTextSize() / 12.0F;
            float t = 12.5F * s;
            float u = 34.0F * s;
            float v = 13.5F * s;
            float f = 6.0F * s;
            float g = hUD.x();
            float h = hUD.y();
            float i = -f;
            float[] j = new float[arrayList.size()];

            for (int k = 0; k < j.length; k++) {
                List<IslandsHud.Part> list1 = (List) arrayList.get(k);
                float m = v * 2.0F;

                for (int n = 0; n < list1.size(); n++) {
                    m += partWidth(l, (IslandsHud.Part) list1.get(n), t) + spacing(list1, n, t);
                }

                j[k] = m;
                i += m + f;
            }

            HudStyle.pivot(l, g, h, hUD.infoScale());
            HudStyle.report("HUD", g, h, i, u);
            int w = lively(HudStyle.accent());
            int x = HudStyle.text();
            int y = HudStyle.muted();

            for (int z = 0; z < j.length; z++) {
                pill(l, g, h, j[z], u, 1.0F);
                float o = g + v;
                float p = h + u * 0.5F + 0.5F;
                List<IslandsHud.Part> list2 = (List) arrayList.get(z);
                boolean bl = z == 0 && !string.isEmpty();

                for (int q = 0; q < list2.size(); q++) {
                    IslandsHud.Part part = (IslandsHud.Part) list2.get(q);
                    int r =
                            bl
                                    ? ("Text".equals(hUD.watermarkColor()) ? x : w)
                                    : (part.strong ? x : y);
                    String string1 = part.strong ? HudStyle.fontMedium() : HudStyle.fontRegular();
                    if (bl && "Gradient".equals(hUD.watermarkColor())) {
                        HudElements.gradientText(
                                l,
                                HudStyle.fontBold(),
                                t,
                                1,
                                o,
                                p,
                                part.text,
                                w,
                                HudStyle.accent2(),
                                1.0F);
                    } else if (part.key != null) {
                        HudStyle.drawNumber(
                                l,
                                string1,
                                t,
                                0.0F,
                                HudStyle.argb(r, 1.0F),
                                17,
                                o,
                                p,
                                part.key,
                                false,
                                part.text);
                    } else {
                        text(
                                l,
                                bl ? HudStyle.fontBold() : string1,
                                t,
                                r,
                                1.0F,
                                17,
                                o,
                                p,
                                part.text);
                    }

                    o += partWidth(l, part, t) + spacing(list2, q, t);
                }

                g += j[z] + f;
            }
        }
    }

    private static float spacing(List<IslandsHud.Part> list, int i, float f) {
        return i == list.size() - 1
                ? 0.0F
                : (((IslandsHud.Part) list.get(i)).strong ? f * 0.34F : f * 0.85F);
    }

    private static float partWidth(long l, IslandsHud.Part part, float f) {
        String string = part.strong ? HudStyle.fontMedium() : HudStyle.fontRegular();
        return part.key != null
                ? HudStyle.numberWidth(l, string, f, 0.0F, part.key, false, part.text)
                : width(l, string, f, part.text);
    }

    static boolean animating() {
        return keysMoving;
    }

    private static String shortKey(String string) {
        String string1 = string.toUpperCase(Locale.ROOT).replace('_', ' ');

        for (String[] strings :
                new String[][] {
                    {"LEFT ", "L "},
                    {"RIGHT ", "R "},
                    {"NUMPAD ", "NUM "},
                    {"KEYPAD ", "NUM "}
                }) {
            if (string1.startsWith(strings[0]) && string1.length() > strings[0].length()) {
                String string4 = strings[1];
                String string3 =
                        String.valueOf(
                                string.substring(strings[0].length())
                                        .replace("CONTROL", "CTRL")
                                        .replace("Control", "Ctrl"));
                String string2 = String.valueOf(string4);
                return string2 + string3;
            }
        }
        return switch (string1) {
            case "PAGE UP" ->
                    "PG UP";
            case "PAGE DOWN" ->
                    "PG DN";
            case "CAPS LOCK" ->
                    "CAPS";
            case "BACKSPACE" ->
                    "BACK";
            default -> string;
        };
    }

    private static int lively(int i) {
        int j = i >> 16 & 0xFF;
        int k = i >> 8 & 0xFF;
        int l = i & 0xFF;
        return Math.max(j, Math.max(k, l)) - Math.min(j, Math.min(k, l)) < 26 ? HudStyle.text() : i;
    }

    static void keybinds(long l, KeybindList keybindList, List<KeybindList.Row> list, float f, float g) {
        float h = keybindList.nameSize() / 12.0F;
        float i = 24.0F * h;
        float j = Math.max(4.0F * h, keybindList.rowGap());
        float k = 12.0F * h;
        float m = 10.5F * (keybindList.keySize() / 11.0F);
        float n = 10.5F * h;
        float o = 5.0F * h;
        String string = HudStyle.font(keybindList.nameWeight());
        String string1 = HudStyle.fontBold();
        String string2 =
                keybindList.showTitle() && keybindList.titleText() != null
                        ? keybindList.titleText().trim()
                        : "";
        float p = Math.max(8.0F, keybindList.titleSize() - 0.5F);
        float q = Math.max(i, p * 1.9F);
        boolean bl = rightHalf(keybindList.anchor());
        String[] strings = new String[list.size()];
        String[] strings1 = new String[list.size()];
        float[] r = new float[list.size()];
        float s = 32.0F * h;
        float t = 0.0F;

        for (int u = 0; u < strings.length; u++) {
            KeybindList.Row row = (KeybindList.Row) list.get(u);
            String string3 = row.key == null ? "?" : shortKey(row.key);

            strings[u] =
                    switch (keybindList.keyCase()) {
                        case "Lower" ->
                                string3.toLowerCase(Locale.ROOT);
                        case "As Bound" ->
                                string3;
                        default -> string3.toUpperCase(Locale.ROOT);
                    };
            String string6;
            if (keybindList.showBindMode()) {
                string6 = row.name;
                String string5 = String.valueOf("hold".equals(row.mode) ? "  hold" : "  toggle");
                String string4 = String.valueOf(string6);
                string6 = string4 + string5;
            } else {
                string6 = row.name;
            }

            strings1[u] = string6;
            s = Math.max(s, width(l, string1, m, strings[u]) + 15.0F * h);
            r[u] = width(l, string, k, strings1[u]) + n * 2.0F;
            t = Math.max(t, r[u]);
        }

        float bf = string2.isEmpty() ? 0.0F : width(l, HudStyle.fontBold(), p, string2) + n * 2.2F;
        float bg = Math.max(s + o + t, bf);
        float bh = (string2.isEmpty() ? 0.0F : q + j) + list.size() * (i + j) - j;
        float[] bi =
                HudStyle.place(
                        l,
                        "Keybind List",
                        keybindList.anchor(),
                        keybindList.offsetX(),
                        keybindList.offsetY(),
                        bg,
                        bh,
                        f,
                        g);
        float bj = bi[0];
        float v = bi[0] + bg;
        float w = bi[1];
        if (!string2.isEmpty()) {
            float x =
                    switch (keybindList.titleAlign()) {
                        case "Center" ->
                                bj + (bg - bf) * 0.5F;
                        case "Right" ->
                                v - bf;
                        default -> bl ? v - bf : bj;
                    };
            pill(l, x, w, bf, q, 1.0F);
            text(
                    l,
                    HudStyle.fontBold(),
                    p,
                    HudStyle.text(),
                    1.0F,
                    18,
                    x + bf * 0.5F,
                    w + q * 0.5F + 0.5F,
                    string2);
            w += q + j;
        }

        float bk = keybindList.animate() ? Math.min(1.0F, 0.18F * keybindList.animSpeed()) : 1.0F;
        int bm = HudStyle.text();
        int bn = HudStyle.muted();
        int y = HudStyle.surface();
        keysMoving = false;
        HashSet<String> hashSet = new HashSet<>();

        for (int z = 0; z < strings.length; z++) {
            KeybindList.Row row1 = (KeybindList.Row) list.get(z);
            float ba = row1.on ? 1.0F : 0.0F;
            float bb = KEY_ANIM.getOrDefault(row1.name, ba);
            bb += (ba - bb) * bk;
            if (Math.abs(ba - bb) < 0.004F) {
                bb = ba;
            } else {
                keysMoving = true;
            }

            KEY_ANIM.put(row1.name, bb);
            hashSet.add(row1.name);
            float bc = bl ? v - s : bj;
            float bd = bl ? bc - o - r[z] : bc + s + o;
            float be = w + i * 0.5F + 0.5F;
            pill(l, bc, w, s, i, 1.0F);
            if (bb > 0.004F) {
                ClarityDraw.fillRRect(l, bc, w, s, i, i * 0.5F, HudStyle.argb(bm, bb));
            }

            text(l, string1, m, HudStyle.mix(bn, y, bb), 1.0F, 18, bc + s * 0.5F, be, strings[z]);
            pill(l, bd, w, r[z], i, 1.0F);
            text(l, string, k, HudStyle.mix(bn, bm, bb), 1.0F, 17, bd + n, be, strings1[z]);
            w += i + j;
        }

        KEY_ANIM.keySet().retainAll(hashSet);
    }

    static void effects(long l, PotionHud potionHud, List<HudElements.Fx> list, float f, float g, float h) {
        float i = potionHud.textSize() / 12.0F;
        float j = 28.0F * i;
        float k = 41.0F * i;
        float m = (k - j) * 0.5F;
        float n = 11.5F * i;
        float o = 9.0F * i;
        float p = 5.0F * i;
        String string = HudStyle.fontMedium();
        int q = (list.size() + 6 - 1) / 6;
        float[] r = new float[list.size()];
        float[] s = new float[q];
        float t = 0.0F;

        for (int u = 0; u < r.length; u++) {
            HudElements.Fx fx = (HudElements.Fx) list.get(u);
            float bq = j + 5.0F * i;
            String string1 = String.valueOf(fx.name);
            r[u] = bq + HudStyle.numberWidth(l, string, n, 0.0F, "effect." + string1, true, fx.time);
            s[u / 6] = s[u / 6] + (r[u] + o);
        }

        for (int bk = 0; bk < q; bk++) {
            s[bk] += m + m + 5.0F * i - o;
            t = Math.max(t, s[bk]);
        }

        float bm = q * k + (q - 1) * p;
        float[] bn =
                HudStyle.place(
                        l,
                        "Potion HUD",
                        potionHud.anchor(),
                        potionHud.offsetX(),
                        potionHud.offsetY(),
                        t,
                        bm,
                        g,
                        h);
        int v = HudStyle.text();
        int w = HudStyle.accent();
        long x = System.currentTimeMillis();

        for (int y = 0; y < q; y++) {
            float z = bn[1] + y * (k + p);
            float ba = z + k * 0.5F;
            float bb =
                    rightHalf(potionHud.anchor())
                            ? bn[0] + t - s[y]
                            : (potionHud.anchor().endsWith("Center")
                                    ? bn[0] + (t - s[y]) * 0.5F
                                    : bn[0]);
            pill(l, bb, z, s[y], k, f);
            float bc = bb + m;

            for (int bd = y * 6; bd < Math.min(list.size(), (y + 1) * 6); bd++) {
                HudElements.Fx fx1 = (HudElements.Fx) list.get(bd);
                boolean bl = !fx1.infinite && fx1.ticks < 200;
                float be =
                        f
                                * (bl && potionHud.blink()
                                        ? 0.6F + 0.4F * (float) Math.cos(x / 160.0)
                                        : 1.0F);
                int bf = HudElements.brighten(fx1.rgb);
                int bg =
                        !fx1.good
                                ? HudStyle.bad()
                                : ("Accent".equals(potionHud.barColor()) ? w : bf);
                float bh = j * 0.5F;
                if (potionHud.showBar()) {
                    ring(
                            l,
                            bc + bh,
                            ba,
                            bh - 1.25F * i,
                            2.5F * i,
                            fx1.infinite ? 1.0F : fx1.frac,
                            bg,
                            be);
                }

                if (potionHud.showIcons()) {
                    float bi = 15.0F * i;
                    HudElements.drawEffectIcon(
                            l, fx1, bc + bh - bi * 0.5F, ba - bi * 0.5F, bi, bf, be);
                }

                if (fx1.amp > 1 && potionHud.showLevel()) {
                    float bo = bc + j - 4.0F * i;
                    float bj = ba + bh - 4.0F * i;
                    disc(l, bo, bj, 5.4F * i, HudStyle.surface(), be);
                    text(
                            l,
                            HudStyle.fontBold(),
                            8.0F * i,
                            v,
                            be,
                            18,
                            bo,
                            bj + 0.4F,
                            String.valueOf(fx1.amp));
                }

                int bp = "Effect Color".equals(potionHud.timeColor()) ? bf : (bl ? HudStyle.bad() : v);
                int br = HudStyle.argb(bp, be);
                float bs = bc + j + 5.0F * i;
                float bt = ba + 0.5F;
                String string2 = String.valueOf(fx1.name);
                HudStyle.drawNumber(
                        l, string, n, 0.0F, br, 17, bs, bt, "effect." + string2, true, fx1.time);
                bc += r[bd] + o;
            }
        }
    }

    static void armor(long l, ArmorHud armorHud, List<HudElements.ArmorPiece> list, float f, float g, float h) {
        float i = armorHud.iconSize() / 20.0F;
        float j = 33.0F * i;
        float k = 4.0F * i;
        float m = Math.max(3.0F, armorHud.spacing()) * i;
        float n = 17.0F * i;
        boolean bl = "Vertical".equals(armorHud.layout());
        int o = list.size();
        boolean bl1 =
                "Percent".equals(armorHud.durability()) || "Number".equals(armorHud.durability());
        float p = bl1 ? 10.0F * i : 0.0F;
        float q = j;
        float r = j + p;
        float s = k * 2.0F + (bl ? q : o * q + (o - 1) * m);
        float t = k * 2.0F + (bl ? o * r + (o - 1) * m : r);
        float[] u =
                HudStyle.place(
                        l,
                        "Armor HUD",
                        armorHud.anchor(),
                        armorHud.offsetX(),
                        armorHud.offsetY(),
                        s,
                        t,
                        g,
                        h);
        HudStyle.panel(l, u[0], u[1], s, t, (j + k * 2.0F) * 0.5F, f);
        long v = System.currentTimeMillis();

        for (int w = 0; w < o; w++) {
            HudElements.ArmorPiece armorPiece = (HudElements.ArmorPiece) list.get(w);
            float x = u[0] + k + j * 0.5F + (bl ? 0.0F : w * (q + m));
            float y = u[1] + k + j * 0.5F + (bl ? w * (r + m) : 0.0F);
            boolean bl2 =
                    armorPiece.damageable
                            && armorPiece.durability * 100.0F <= armorHud.lowThreshold();
            float z =
                    f
                            * (bl2 && armorHud.blinkLow()
                                    ? 0.6F + 0.4F * (float) Math.cos(v / 160.0)
                                    : 1.0F);
            int ba =
                    "Accent".equals(armorHud.barColor())
                            ? HudStyle.accent()
                            : (bl2
                                    ? HudStyle.bad()
                                    : (armorPiece.durability < 0.45F
                                            ? HudStyle.warn()
                                            : HudStyle.text()));
            disc(l, x, y, j * 0.5F - 4.0F * i, 2500139, f);
            ring(
                    l,
                    x,
                    y,
                    j * 0.5F - 1.4F * i,
                    2.8F * i,
                    armorPiece.stack.isEmpty() ? 0.0F : armorPiece.durability,
                    ba,
                    z);
            if (!armorPiece.stack.isEmpty()) {
                HudElements.icon(l, armorPiece.stack, x - n * 0.5F, y - n * 0.5F, n);
                if (bl1 && armorPiece.damageable) {
                    String string1 = HudStyle.fontMedium();
                    float bd = 8.5F * i;
                    float be = y + j * 0.5F + p * 0.5F;
                    String string2;
                    if ("Percent".equals(armorHud.durability())) {
                        String string = String.valueOf(Math.round(armorPiece.durability * 100.0F));
                        string2 = string + "%";
                    } else {
                        string2 = String.valueOf(armorPiece.leftPoints);
                    }

                    text(l, string1, bd, ba, z, 18, x, be, string2);
                } else if (armorHud.showCount() && armorPiece.stack.getCount() > 1) {
                    float bb = x + j * 0.5F - 5.0F * i;
                    float bc = y + j * 0.5F - 5.0F * i;
                    disc(l, bb, bc, 6.5F * i, HudStyle.surface(), f);
                    text(
                            l,
                            HudStyle.fontBold(),
                            8.0F * i,
                            HudStyle.text(),
                            f,
                            18,
                            bb,
                            bc + 0.4F,
                            String.valueOf(armorPiece.stack.getCount()));
                }
            }
        }
    }

    static float[] targetSize(
            long l, TargetHud targetHud, String string, float f, float g, String string1) {
        float h = targetHud.width() / 224.0F;
        float i = 59.0F * h;
        boolean bl = targetHud.showHead() || targetHud.showHealth();
        float j =
                Math.max(
                        width(l, HudStyle.fontBold(), 14.5F * h, string),
                        width(l, HudStyle.fontRegular(), 12.0F * h, string1));
        float k =
                targetHud.showHealth()
                        ? Math.max(
                                        width(l, HudStyle.fontBold(), 18.0F * h, hpText(f)),
                                        width(l, HudStyle.fontMedium(), 12.0F * h, diffText(f, g)))
                                + 20.0F * h
                        : 0.0F;
        j = Math.min(j, 170.0F * h);
        return new float[] {
            (bl ? 5.5F * h + 48.0F * h + 9.0F * h : 18.0F * h) + j + k + 18.0F * h, i, h, k
        };
    }

    private static String hpText(float f) {
        return String.format(Locale.ROOT, "%.1f", f);
    }

    private static String diffText(float f, float g) {
        return String.format(Locale.ROOT, "%+.1f", g - f);
    }

    static void target(
            long l,
            Minecraft minecraft,
            TargetHud targetHud,
            LivingEntity livingEntity,
            String string,
            float f,
            float g,
            int i,
            float h,
            String string1,
            float[] j,
            float k,
            float m,
            float n) {
        float o = j[2];
        float p = j[0];
        float q = j[1];
        float r = m + q * 0.5F;
        float s = k + 18.0F * o;
        pill(l, k, m, p, q, n);
        if (targetHud.showHead() || targetHud.showHealth()) {
            float t = 48.0F * o;
            float u = k + 5.5F * o + t * 0.5F;
            float v = 31.0F * o;
            if (targetHud.showHealth()) {
                ring(l, u, r, t * 0.5F - 1.7F * o, 3.4F * o, g, i, n);
            }

            if (targetHud.showHead()) {
                float w =
                        switch (targetHud.headShape()) {
                            case "Square" ->
                                    0.1F;
                            default -> 0.5F;
                        };
                if (livingEntity instanceof AbstractClientPlayer) {
                    HudElements.drawPlayerHead(
                            l, minecraft, livingEntity, u - v * 0.5F, r - v * 0.5F, v, v * w);
                } else {
                    ClarityDraw.fillRRect(
                            l, u - v * 0.5F, r - v * 0.5F, v, v, v * w, HudStyle.argb(2500139, n));
                    text(
                            l,
                            HudStyle.fontBold(),
                            15.0F * o,
                            HudStyle.text(),
                            n,
                            18,
                            u,
                            r + 0.5F,
                            string.isEmpty()
                                    ? "?"
                                    : string.substring(0, 1).toUpperCase(Locale.ROOT));
                }
            }

            s = u + t * 0.5F + 9.0F * o;
        }

        float x = k + p - 18.0F * o;
        float y = x - j[3] - s;
        boolean bl = !string1.isEmpty();
        text(
                l,
                HudStyle.fontBold(),
                14.5F * o,
                HudStyle.text(),
                n,
                17,
                s,
                r - (bl ? 7.5F * o : 0.0F) + 0.5F,
                HudStyle.ellipsize(l, HudStyle.fontBold(), 14.5F * o, string, y));
        if (bl) {
            text(
                    l,
                    HudStyle.fontRegular(),
                    12.0F * o,
                    HudStyle.muted(),
                    n,
                    17,
                    s,
                    r + 8.5F * o,
                    HudStyle.ellipsize(l, HudStyle.fontRegular(), 12.0F * o, string1, y));
        }

        if (targetHud.showHealth()) {
            String string3 = HudStyle.fontBold();
            float ba = 18.0F * o;
            int bb = HudStyle.argb(HudStyle.text(), n);
            float bc = r - 7.0F * o;
            String string2 = String.valueOf(string);
            HudStyle.drawNumber(
                    l, string3, ba, 0.0F, bb, 20, x, bc, "target.hp." + string2, true, hpText(f));
            float z = h - f;
            text(
                    l,
                    HudStyle.fontMedium(),
                    12.0F * o,
                    z >= 0.0F ? HudStyle.good() : HudStyle.bad(),
                    n,
                    20,
                    x,
                    r + 9.5F * o,
                    diffText(f, h));
        }
    }

    static float noteWidth(long l, String string, String string1) {
        return 30.0F
                + width(l, HudStyle.fontMedium(), 12.5F, string)
                + (string1.isEmpty()
                        ? 0.0F
                        : 7.0F + width(l, HudStyle.fontRegular(), 12.5F, string1))
                + 13.0F;
    }

    static void note(
            long l,
            String string,
            String string1,
            boolean bl,
            int i,
            float f,
            boolean bl1,
            float g,
            float h,
            float j,
            float k) {
        pill(l, g, h, j, 30.0F, k);
        float m = g + 7.0F + 8.0F;
        float n = h + 15.0F;
        float o = g + 30.0F;
        disc(l, m, n, 7.5F, i, k);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NanoVG.nvgBeginPath(l);
            if (bl) {
                NanoVG.nvgMoveTo(l, m - 3.0F, n + 0.2F);
                NanoVG.nvgLineTo(l, m - 0.8F, n + 2.4F);
                NanoVG.nvgLineTo(l, m + 3.2F, n - 2.2F);
            } else {
                NanoVG.nvgMoveTo(l, m - 2.3F, n - 2.3F);
                NanoVG.nvgLineTo(l, m + 2.3F, n + 2.3F);
                NanoVG.nvgMoveTo(l, m + 2.3F, n - 2.3F);
                NanoVG.nvgLineTo(l, m - 2.3F, n + 2.3F);
            }

            NanoVG.nvgLineCap(l, 1);
            NanoVG.nvgLineJoin(l, 1);
            NanoVG.nvgStrokeWidth(l, 1.7F);
            NanoVG.nvgStrokeColor(
                    l,
                    ClarityNvg.argb(
                            HudStyle.argb(HudStyle.surface(), k), NVGColor.malloc(memoryStack)));
            NanoVG.nvgStroke(l);
            NanoVG.nvgLineCap(l, 0);
            NanoVG.nvgLineJoin(l, 4);
        }

        if (bl1) {
            ring(l, m, n, 9.6F, 1.4F, f, i, k);
        }

        text(l, HudStyle.fontMedium(), 12.5F, HudStyle.text(), k, 17, o, n + 0.5F, string);
        if (!string1.isEmpty()) {
            text(
                    l,
                    HudStyle.fontRegular(),
                    12.5F,
                    HudStyle.muted(),
                    k,
                    17,
                    o + width(l, HudStyle.fontMedium(), 12.5F, string) + 7.0F,
                    n + 0.5F,
                    string1);
        }
    }

    static void bps(long l, BpsCounter bpsCounter, float f, float g) {
        float h = bpsCounter.valueSize() / 13.0F;
        float i = 53.0F * h;
        float j = 43.0F * h;
        float k = (i - j) * 0.5F;
        boolean bl = "km/h".equals(bpsCounter.unit());
        float m = bl ? 3.6F : 1.0F;
        boolean bl1 = bpsCounter.graph();
        float n = bl1 ? Math.max(40.0F, bpsCounter.graphWidth() * 0.7F) * h : 0.0F;
        float o = 21.0F * h;
        String string =
                "None".equals(bpsCounter.unit())
                        ? (bpsCounter.showLabel() ? bpsCounter.labelText() : "")
                        : (bl ? "km/h" : "b/s");
        float p = 11.0F * h;
        float q = width(l, HudStyle.fontRegular(), p, string);
        float r =
                k
                        + j
                        + (bl1
                                ? 9.0F * h + n + 17.0F * h
                                : (string.isEmpty() ? k : 8.0F * h + q + 17.0F * h));
        float[] s =
                HudStyle.place(
                        l,
                        "BPS",
                        bpsCounter.anchor(),
                        bpsCounter.offsetX(),
                        bpsCounter.offsetY(),
                        r,
                        i,
                        f,
                        g);
        float t = s[0];
        float u = s[1];
        float v = t + k + j * 0.5F;
        float w = u + i * 0.5F;
        int x = HudStyle.accent();
        pill(l, t, u, r, i, 1.0F);
        float y = Math.max(7.2F, bpsCounter.peak());
        ring(l, v, w, j * 0.5F - 1.6F * h, 3.2F * h, bpsCounter.bps() / y, x, 1.0F);
        String string2 = HudStyle.fontBold();
        float ba = 13.0F * h;
        int bb = HudStyle.argb(HudStyle.text(), 1.0F);
        float bc = w + 0.5F;
        String string3 = "bps.value";
        Locale locale = Locale.ROOT;
        String string1 = String.valueOf(Math.min(1, bpsCounter.decimals()));
        HudStyle.drawNumber(
                l,
                string2,
                ba,
                0.0F,
                bb,
                18,
                v,
                bc,
                string3,
                false,
                String.format(locale, "%." + string1 + "f", bpsCounter.bps() * m));
        float z = t + k + j + 9.0F * h;
        if (!bl1) {
            text(l, HudStyle.fontRegular(), p, HudStyle.muted(), 1.0F, 17, z, w + 0.5F, string);
        } else {
            text(
                    l,
                    HudStyle.fontRegular(),
                    p,
                    HudStyle.muted(),
                    1.0F,
                    17,
                    z,
                    u + 13.0F * h,
                    string);
            if (bpsCounter.showPeak()) {
                text(
                        l,
                        HudStyle.fontRegular(),
                        p,
                        HudStyle.muted(),
                        1.0F,
                        20,
                        z + n,
                        u + 13.0F * h,
                        String.format(Locale.ROOT, "max %.1f", bpsCounter.peak() * m));
            }

            MiscHud.drawGraph(l, bpsCounter, z, u + i - 8.0F * h - o, n, o, x, 1.0F, h, false);
        }
    }

    static void antiCheat(
            long l,
            AntiCheatDetector antiCheatDetector,
            String string,
            String string1,
            float f,
            float g) {
        float h = antiCheatDetector.textSize();
        float i = h / 12.5F;
        float j = 41.0F * i;
        float k = 31.0F * i;
        float m = (j - k) * 0.5F;
        float n = 8.0F * i;
        boolean bl = !antiCheatDetector.found().isEmpty();
        boolean bl1 = antiCheatDetector.scanning() || bl && antiCheatDetector.showConfidence();
        String string2 = HudStyle.fontMedium();
        float o = bl1 ? m + k + n : 17.0F * i;
        float p = o + width(l, string2, h, string) + 17.0F * i;
        float[] q =
                HudStyle.place(
                        l,
                        "AC Detector",
                        antiCheatDetector.anchor(),
                        antiCheatDetector.offsetX(),
                        antiCheatDetector.offsetY(),
                        p,
                        j,
                        f,
                        g);
        float r = q[1] + j * 0.5F;
        pill(l, q[0], q[1], p, j, 1.0F);
        if (bl1) {
            float s = q[0] + m + k * 0.5F;
            ring(
                    l,
                    s,
                    r,
                    k * 0.5F - 1.4F * i,
                    2.8F * i,
                    antiCheatDetector.scanning()
                            ? antiCheatDetector.progress()
                            : antiCheatDetector.confidence(),
                    antiCheatDetector.scanning() ? HudStyle.muted() : HudStyle.accent(),
                    1.0F);
            if (!string1.isEmpty()) {
                HudStyle.drawNumber(
                        l,
                        HudStyle.fontBold(),
                        (string1.length() > 3 ? 8.0F : 9.0F) * i,
                        0.0F,
                        HudStyle.argb(HudStyle.text(), 1.0F),
                        18,
                        s,
                        r + 0.5F,
                        "ac.value",
                        false,
                        string1);
            }
        }

        text(
                l,
                string2,
                h,
                bl ? HudStyle.text() : HudStyle.muted(),
                1.0F,
                17,
                q[0] + o,
                r + 0.5F,
                string);
    }

    static void music(
            long l,
            MusicPlayer musicPlayer,
            MediaBridge.Snapshot snapshot,
            String string,
            String string1,
            float f,
            float g,
            float h) {
        boolean bl = !snapshot.active;
        boolean bl1 = !bl && musicPlayer.showTimes();
        boolean bl2 = !bl && musicPlayer.showProgress();
        float i = musicPlayer.titleSize() / 13.0F;
        float j = 48.0F * i;
        float k = 6.0F * i;
        float m = j - k * 2.0F;
        float n = 13.0F * i;
        float o = 11.5F * i;
        String string2 = bl1 ? time(snapshot.position()) : "";
        float p =
                bl1
                        ? Math.max(
                                width(l, HudStyle.fontMedium(), 13.0F * i, string2),
                                width(l, HudStyle.fontMedium(), 13.0F * i, "0:00"))
                        : 0.0F;
        float q = musicPlayer.showArt() ? k + m + 10.0F * i : 18.0F * i;
        float r =
                (bl1 ? 14.0F * i + p : 0.0F)
                        + (bl2 ? 11.0F * i + 25.0F * i + 11.0F * i : 18.0F * i);
        float s =
                Math.max(
                        width(l, HudStyle.fontMedium(), n, string),
                        musicPlayer.showArtist()
                                ? width(l, HudStyle.fontRegular(), o, string1)
                                : 0.0F);
        s =
                musicPlayer.width() > 0.0F
                        ? Math.max(40.0F, musicPlayer.width() - q - r)
                        : Math.max(70.0F * i, Math.min(150.0F * i, s));
        float t = q + s + r;
        float[] u =
                HudStyle.place(
                        l,
                        "Music Player",
                        musicPlayer.anchor(),
                        musicPlayer.offsetX(),
                        musicPlayer.offsetY(),
                        t,
                        j,
                        g,
                        h);
        float v = u[0];
        float w = u[1];
        float x = w + j * 0.5F;
        float y = !bl && !snapshot.playing && musicPlayer.dimWhenPaused() ? 0.6F : 1.0F;
        pill(l, v, w, t, j, f);
        if (musicPlayer.showArt()) {
            DynamicIslandHud.art(l, snapshot, v + k, w + k, m, m * 0.5F, HudStyle.accent(), f * y);
        }

        boolean bl3 = musicPlayer.showArtist() && !string1.isEmpty();
        HudElements.drawScrollText(
                l,
                HudStyle.fontMedium(),
                n,
                HudStyle.argb(HudStyle.text(), f * y),
                v + q,
                x + (bl3 ? -7.0F * i : 0.0F) + 0.5F,
                s,
                n * 1.6F,
                string,
                musicPlayer.scrollTitle());
        if (bl3) {
            text(
                    l,
                    HudStyle.fontRegular(),
                    o,
                    HudStyle.muted(),
                    f,
                    17,
                    v + q,
                    x + 8.0F * i,
                    HudStyle.ellipsize(l, HudStyle.fontRegular(), o, string1, s));
        }

        float z = v + t - (bl2 ? 11.0F * i + 25.0F * i : 18.0F * i);
        if (bl1) {
            text(
                    l,
                    HudStyle.fontMedium(),
                    13.0F * i,
                    HudStyle.text(),
                    f * y,
                    20,
                    z - (bl2 ? 11.0F * i : 0.0F),
                    x + 0.5F,
                    string2);
        }

        if (bl2) {
            ring(
                    l,
                    z + 12.5F * i,
                    x,
                    11.0F * i,
                    3.0F * i,
                    snapshot.durSec > 0.0 ? (float) (snapshot.position() / snapshot.durSec) : 0.0F,
                    "Text".equals(musicPlayer.progressColor())
                            ? HudStyle.text()
                            : HudStyle.accent(),
                    f * y);
        }
    }

    static String time(double d) {
        int i = (int) Math.max(0.0, Math.floor(d));
        return i >= 3600
                ? String.format(Locale.ROOT, "%d:%02d:%02d", i / 3600, i / 60 % 60, i % 60)
                : String.format(Locale.ROOT, "%d:%02d", i / 60, i % 60);
    }

    private record Part(String text, boolean strong, String key) {}
}
