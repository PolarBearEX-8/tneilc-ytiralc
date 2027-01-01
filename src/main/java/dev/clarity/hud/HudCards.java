package dev.clarity.hud;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import dev.clarity.clickgui.Canvas;
import dev.clarity.clickgui.IconPaths;

public final class HudCards {
    public static final float PAD = 12.0F;
    public static final float TARGET_W = 236.0F;
    public static final float TARGET_H = 70.0F;
    private static final HudCards.TargetOpts TARGET_DEFAULT = new HudCards.TargetOpts();
    public static final float NOTE_H = 48.0F;
    private static final HudCards.NoteOpts NOTE_DEFAULT = new HudCards.NoteOpts();
    private static final HudCards.BindOpts BIND_DEFAULT = new HudCards.BindOpts();
    private static final HudCards.EffectOpts EFFECT_DEFAULT = new HudCards.EffectOpts();
    private static final HudCards.ArmorOpts ARMOR_DEFAULT = new HudCards.ArmorOpts();
    private static final HudCards.InfoOpts INFO_DEFAULT = new HudCards.InfoOpts();
    public static final int FLAG_TICKS = 24;
    public static final int FLAG_ROWS = 4;
    public static final float FLAG_W = 300.0F;
    public static final float FLAG_H = 112.0F;
    private static final String[] FLAG_LABELS =
            new String[] {"Move", "Rotate", "Attack", "Other"};
    private static final float FLAG_TOP = 54.0F;
    private static final float FLAG_ROW = 8.0F;
    private static final float FLAG_GAP = 4.5F;
    private static final float FLAG_LABEL = 42.0F;
    private static final float FLAG_CELL_GAP = 3.0F;
    private static final int FLAG_SCROLL = 8;
    private static final String FLAG_TAG = "· setback";

    private HudCards() {}

    static int a(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    static int mix(int i, int j, float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        int k = Math.round((i >> 16 & 0xFF) + ((j >> 16 & 0xFF) - (i >> 16 & 0xFF)) * f);
        int l = Math.round((i >> 8 & 0xFF) + ((j >> 8 & 0xFF) - (i >> 8 & 0xFF)) * f);
        int m = Math.round((i & 0xFF) + ((j & 0xFF) - (i & 0xFF)) * f);
        return k << 16 | l << 8 | m;
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    static float textL(
            Canvas canvas, String string, float f, float g, float h, int i, int j, String string1) {
        if (string1 != null && !string1.isEmpty()) {
            canvas.text(string, f, g, h, 1 | i, j, string1);
            return g + canvas.textWidth(string, f, string1);
        } else {
            return g;
        }
    }

    static float numL(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            int i,
            int j,
            String string1,
            boolean bl,
            String string2) {
        return string2 != null && !string2.isEmpty()
                ? g + canvas.number(string, f, g, h, 1 | i, j, string1, bl, string2)
                : g;
    }

    static void gradientText(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            int i,
            int j,
            int k,
            float l,
            String string1) {
        if (string1 != null && !string1.isEmpty()) {
            float m = canvas.textWidth(string, f, string1);
            float n = (i & 2) != 0 ? g - m * 0.5F : ((i & 4) != 0 ? g - m : g);
            int o = string1.length();
            int p = 0;

            while (p < o) {
                int q = p + Character.charCount(string1.codePointAt(p));
                float r = o <= 1 ? 0.0F : (float) p / (o - 1);
                canvas.text(
                        string,
                        f,
                        n + canvas.textWidth(string, f, string1.substring(0, p)),
                        h,
                        17,
                        a(mix(j, k, r), l),
                        string1.substring(p, q));
                p = q;
            }
        }
    }

    static void icon(Canvas canvas, String string, float f, float g, float h, int i) {
        List<IconPaths.Part> list = IconPaths.get(string);
        if (list != null) {
            float j = h / 24.0F;
            float k = Math.max(1.1F, h * 0.085F);

            for (IconPaths.Part part : (Iterable<IconPaths.Part>) list) {
                float[] l = part.pts();
                float[] m = new float[l.length];

                for (int b = 0; b + 1 < l.length; b += 2) {
                    m[b] = f + (l[b] - 12.0F) * j;
                    m[b + 1] = g + (l[b + 1] - 12.0F) * j;
                }

                if (part.fill()) {
                    canvas.fillPoly(m, i);
                } else {
                    canvas.strokeLines(m, part.closed(), k, i);
                }
            }
        }
    }

    static void bar(
            Canvas canvas,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            int m,
            int n,
            float o) {
        float p = i * 0.5F;
        canvas.rect(f, g, h, i, p, a(n, 0.9F * o));
        j = Math.max(0.0F, Math.min(1.0F, j));
        k = Math.max(j, Math.min(1.0F, k));
        if (k > j + 0.002F) {
            canvas.rect(f, g, Math.max(i, h * k), i, p, a(16777215, 0.28F * o));
        }

        if (j > 0.001F) {
            canvas.gradient(f, g, Math.max(i, h * j), i, p, a(l, o), a(m, o), true);
        }
    }

    public static int healthColour(float f, HudCards.Colors colors) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f > 0.5F
                ? mix(colors.warn(), colors.good(), (f - 0.5F) * 2.0F)
                : mix(colors.bad(), colors.warn(), f * 2.0F);
    }

    private static String num1(float f) {
        return String.format(Locale.ROOT, "%.1f", f);
    }

    private static boolean targetSecondLine(HudCards.TargetOpts targetOpts) {
        return targetOpts.distance || targetOpts.gear;
    }

    public static float[] targetSize(HudCards.TargetOpts targetOpts) {
        boolean bl = targetSecondLine(targetOpts);
        float f = clamp(targetOpts.barHeight, 2.0F, 14.0F);
        float g = targetOpts.health ? (bl ? 55.0F : 37.0F) + f + 10.0F : (bl ? 52.0F : 34.0F);
        if (targetOpts.head) {
            g = Math.max(g, 58.0F);
        }

        return new float[] {clamp(targetOpts.width, 120.0F, 360.0F), g};
    }

    public static void target(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Target target,
            float f,
            float g,
            float h) {
        target(canvas, panel, colors, target, f, g, h, TARGET_DEFAULT);
    }

    public static void target(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Target target,
            float f,
            float g,
            float h,
            HudCards.TargetOpts targetOpts) {
        float[] i = targetSize(targetOpts);
        float j = i[0];
        float k = i[1];
        float l = 14.0F;
        panel.paint(f, g, j, k, l, h);
        String string = "inter-sb";
        String string1 = "inter-med";
        boolean bl = targetSecondLine(targetOpts);
        float m = f + 12.0F;
        float n = f + j - 12.0F;
        if (targetOpts.head) {
            float o = Math.min(46.0F, k - 24.0F);
            float p = f + 12.0F;
            float q = g + (k - o) * 0.5F;
            float r = o * clamp(targetOpts.headRound, 0.0F, 0.5F);
            if (target.head() != null) {
                target.head().draw(p, q, o, h);
            } else {
                canvas.rect(p, q, o, o, r, a(mix(colors.surface(), colors.text(), 0.1F), h));
            }

            if (target.hurt() > 0.01F) {
                canvas.rect(p, q, o, o, r, a(16726843, 0.45F * target.hurt() * h));
            }

            canvas.stroke(p, q, o, o, r, 1.0F, a(16777215, 0.08F * h));
            m = p + o + 11.0F;
        }

        float ba = target.maxHp() > 0.0F ? target.hp() / target.maxHp() : 0.0F;
        int bb = healthColour(target.shown(), colors);

        int bc =
                switch (targetOpts.barMode) {
                    case "Accent" ->
                            colors.accent();
                    case "Custom" ->
                            targetOpts.customRgb;
                    case "Gradient" ->
                            colors.accent2();
                    default -> bb;
                };

        int bd =
                switch (targetOpts.barMode) {
                    case "Accent", "Custom" ->
                            mix(bc, 0, 0.18F);
                    case "Gradient" ->
                            colors.accent();
                    default -> mix(bb, 0, 0.18F);
                };
        float be = g + (!bl && !targetOpts.health ? k * 0.5F : 21.0F);
        String string10;
        if (!targetOpts.health) {
            string10 = null;
        } else {
            switch (targetOpts.healthText) {
                case "Number":
                    string10 = num1(target.hp());
                    break;
                case "Percent":
                    String string3 = String.valueOf(Math.round(ba * 100.0F));
                    string10 = string3 + "%";
                    break;
                case "Hearts":
                    string10 = num1(target.hp() / 2.0F);
                    break;
                default:
                    string10 = null;
            }
        }

        String string8 = string10;
        boolean bl2 = string8 != null && !"Percent".equals(targetOpts.healthText);
        String string4 = String.valueOf(target.name());
        String string9 = "target.hp." + string4;
        float s =
                string8 == null ? 0.0F : canvas.numberWidth(string, 15.0F, string9, true, string8);
        float t = string8 == null ? 0.0F : s + (bl2 ? 14.0F : 0.0F);
        float u = n - m - t - (t > 0.0F ? 8.0F : 0.0F);
        canvas.text(
                string,
                13.5F,
                m,
                be,
                17,
                a(targetOpts.accentName ? colors.accent() : colors.text(), h),
                ellipsize(canvas, string, 13.5F, target.name(), u));
        if (string8 != null) {
            int v = "Health Color".equals(targetOpts.barMode) ? bb : bc;
            canvas.number(string, 15.0F, n, be, 20, a(v, h), string9, true, string8);
            if (bl2) {
                icon(canvas, "heart", n - s - 8.0F, be, 10.0F, a(v, 0.9F * h));
            }
        }

        if (bl) {
            float bf = g + 39.0F;
            float w = m;
            if (targetOpts.distance) {
                icon(canvas, "pin", w + 5.0F, bf, 10.5F, a(colors.muted(), h));
                float bk = w + 12.0F;
                int bm = a(colors.muted(), h);
                String string11 = "target.dist";
                String string5 = String.valueOf(num1(target.dist()));
                w =
                        numL(
                                        canvas,
                                        string1,
                                        11.0F,
                                        bk,
                                        bf,
                                        16,
                                        bm,
                                        string11,
                                        false,
                                        string5 + "m")
                                + 10.0F;
            }

            if (targetOpts.gear) {
                icon(canvas, "shield", w + 5.0F, bf, 10.5F, a(colors.muted(), h));
                w =
                        numL(
                                        canvas,
                                        string1,
                                        11.0F,
                                        w + 12.0F,
                                        bf,
                                        16,
                                        a(colors.muted(), h),
                                        "target.armor",
                                        false,
                                        String.valueOf(target.armor()))
                                + 10.0F;
                float x = target.selfHp() - target.hp();
                if (Math.abs(x) >= 0.05F) {
                    boolean bl1 = x > 0.0F;
                    string10 = bl1 ? "+" : "";
                    String string7 = String.valueOf(num1(x));
                    String string6 = String.valueOf(string10);
                    String string2 = string6 + string7;
                    int y = bl1 ? colors.good() : colors.bad();
                    float z = canvas.numberWidth(string, 10.5F, "target.diff", false, string2) + 14.0F;
                    if (n - z >= w) {
                        canvas.rect(n - z, bf - 8.0F, z, 16.0F, 8.0F, a(y, 0.16F * h));
                        canvas.number(
                                string,
                                10.5F,
                                n - z * 0.5F,
                                bf,
                                18,
                                a(y, h),
                                "target.diff",
                                false,
                                string2);
                    }
                }
            }
        }

        if (targetOpts.health) {
            float bg = clamp(targetOpts.barHeight, 2.0F, 14.0F);
            float bh = g + (bl ? 55.0F : 37.0F);
            float bi = Math.max(4.0F, n - m);
            bar(
                    canvas,
                    m,
                    bh,
                    bi,
                    bg,
                    target.shown(),
                    target.ghost(),
                    bd,
                    bc,
                    mix(colors.surface(), colors.text(), 0.12F),
                    h);
            if (target.absorb() > 0.05F && target.maxHp() > 0.0F) {
                float bj = Math.min(1.0F, target.absorb() / target.maxHp());
                canvas.rect(m, bh + bg + 1.5F, bi * bj, 2.0F, 1.0F, a(colors.warn(), 0.9F * h));
            }
        }
    }

    public static float noteHeight(HudCards.Note note) {
        return note.subtitle() != null && !note.subtitle().isEmpty() ? 48.0F : 40.0F;
    }

    public static float noteWidth(Canvas canvas, HudCards.Note note, float f) {
        float g = canvas.textWidth("inter-sb", 12.5F, note.title());
        float h =
                note.subtitle() == null
                        ? 0.0F
                        : canvas.textWidth("inter-med", 11.0F, note.subtitle());
        return Math.max(f, 52.0F + Math.max(g, h) + 12.0F + 6.0F);
    }

    public static void note(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Note note,
            float f,
            float g,
            float h,
            float i,
            boolean bl) {
        note(canvas, panel, colors, note, f, g, h, 48.0F, i, bl, NOTE_DEFAULT);
    }

    public static void note(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Note note,
            float f,
            float g,
            float h,
            float i,
            float j,
            boolean bl,
            HudCards.NoteOpts noteOpts) {
        float k = 14.0F;
        panel.paint(f, g, h, i, k, j);
        int l =
                note.positive()
                        ? (noteOpts.onRgb >= 0 ? noteOpts.onRgb : colors.good())
                        : (noteOpts.offRgb >= 0 ? noteOpts.offRgb : colors.bad());
        if (noteOpts.wash) {
            canvas.gradient(f, g, h, i, k, a(l, 0.13F * j), a(l, 0.0F), true);
        }

        float m = Math.min(15.0F, i * 0.5F - 6.0F);
        float n = f + 12.0F + m;
        float o = g + i * 0.5F;
        canvas.circle(n, o, m, a(l, 0.16F * j));
        icon(canvas, note.positive() ? "check" : "close", n, o, m, a(l, j));
        float p = n + m + 10.0F;
        boolean bl1 = note.subtitle() != null && !note.subtitle().isEmpty();
        canvas.text(
                "inter-sb", 12.5F, p, bl1 ? o - 7.5F : o, 17, a(colors.text(), j), note.title());
        if (bl1) {
            canvas.text(
                    "inter-med",
                    11.0F,
                    p,
                    o + 8.5F,
                    17,
                    a(mix(colors.muted(), l, 0.55F), j),
                    note.subtitle());
        }

        if (bl) {
            float q = Math.max(0.0F, Math.min(1.0F, note.remaining()));
            float r = f + k;
            float s = h - k * 2.0F;
            canvas.rect(r, g + i - 3.5F, s, 2.0F, 1.0F, a(colors.text(), 0.06F * j));
            if (q > 0.002F) {
                canvas.rect(r, g + i - 3.5F, Math.max(2.0F, s * q), 2.0F, 1.0F, a(l, 0.75F * j));
            }
        }
    }

    private static boolean hasMode(HudCards.Bind bind) {
        return bind.mode() != null && !bind.mode().isEmpty();
    }

    private static HudCards.BindLayout bindLayout(
            Canvas canvas, List<HudCards.Bind> list, HudCards.BindOpts bindOpts) {
        HudCards.BindLayout bindLayout = new HudCards.BindLayout();
        int i = list.size();
        float f = bindOpts.nameSize;
        float g = bindOpts.keySize;
        bindLayout.rowH = Math.max(bindOpts.rowHeight, Math.max(f, g) + 4.0F);
        bindLayout.modeSz = Math.max(7.0F, f * 0.8F);
        bindLayout.title =
                bindOpts.title && bindOpts.titleText != null && !bindOpts.titleText.isBlank();
        bindLayout.titleH =
                bindLayout.title
                        ? bindOpts.titleSize + (bindOpts.titleSeparator ? 20.0F : 14.0F)
                        : 0.0F;
        String string = bindOpts.keyStyle;
        bindLayout.boxed = !"Brackets".equals(string) && !"Plain".equals(string);
        bindLayout.keyPadX = bindLayout.boxed ? Math.max(4.0F, g * 0.6F) : 0.0F;
        bindLayout.keyBoxH = Math.min(bindLayout.rowH - 4.0F, g + 6.0F);

        bindLayout.indSize =
                switch (bindOpts.indicator) {
                    case "Bar" ->
                            3.0F;
                    case "Dot", "Ring", "Glow" ->
                            6.0F;
                    case "Check" ->
                            10.0F;
                    case "Switch" ->
                            Math.max(16.0F, bindLayout.rowH * 0.85F);
                    default -> 0.0F;
                };
        bindLayout.indW = bindLayout.indSize > 0.0F ? bindLayout.indSize + 7.0F : 0.0F;
        bindLayout.keyW = new float[i];
        bindLayout.nameW = new float[i];
        bindLayout.rowW = new float[i];
        bindLayout.keyLabel = new String[i];

        for (int k = 0; k < i; k++) {
            HudCards.Bind bind = (HudCards.Bind) list.get(k);
            String string1 = bind.key() == null ? "?" : bind.key();
            String[] strings = bindLayout.keyLabel;
            String string3;
            if ("Brackets".equals(string)) {
                String string2 = String.valueOf(string1);
                string3 = "[" + string2 + "]";
            } else {
                string3 = string1;
            }

            strings[k] = string3;
            float h =
                    canvas.textWidth(bindOpts.nameFont, f, bind.name())
                            + (hasMode(bind)
                                    ? 6.0F
                                            + canvas.textWidth(
                                                    "inter-med", bindLayout.modeSz, bind.mode())
                                    : 0.0F);
            bindLayout.nameW[k] = h;
            bindLayout.nameColW = Math.max(bindLayout.nameColW, h);
            float j =
                    canvas.textWidth("inter-sb", g, bindLayout.keyLabel[k])
                            + bindLayout.keyPadX * 2.0F;
            if (bindLayout.boxed && !"Pill".equals(string)) {
                j = Math.max(j, bindLayout.keyBoxH + 4.0F);
            }

            bindLayout.keyW[k] = j;
            bindLayout.keyColW = Math.max(bindLayout.keyColW, j);
        }

        if (bindOpts.keyUniform) {
            Arrays.fill(bindLayout.keyW, bindLayout.keyColW);
        }

        float l = bindOpts.padding;
        float m = 0.0F;
        if (bindLayout.title) {
            m = canvas.textWidth("inter-sb", bindOpts.titleSize, bindOpts.titleText);
            if ("Left".equals(bindOpts.titleAlign)) {
                m +=
                        bindOpts.titleSize
                                + 7.0F
                                + 10.0F
                                + canvas.textWidth(
                                        "inter-med", bindOpts.titleSize * 0.875F, String.valueOf(i));
            }
        }

        float n = bindLayout.indW + bindLayout.nameColW + bindOpts.columnGap + bindLayout.keyColW;
        bindLayout.w = Math.max(bindOpts.minWidth, Math.max(n, m) + l * 2.0F);
        bindLayout.gap = bindOpts.rowGap;
        if (!bindOpts.split) {
            bindLayout.rowsTop =
                    bindLayout.title ? bindLayout.titleH + 2.0F : Math.max(4.0F, l * 0.6F);
            bindLayout.h =
                    bindLayout.rowsTop
                            + i * bindLayout.rowH
                            + Math.max(0, i - 1) * bindOpts.rowGap
                            + Math.max(4.0F, l * 0.5F);
            return bindLayout;
        }

        bindLayout.gap = Math.max(bindOpts.gap, bindOpts.rowGap);
        bindLayout.titleH = bindLayout.title ? bindOpts.titleSize + 14.0F : 0.0F;
        bindLayout.titleW = m + l * 2.0F;
        float o = bindLayout.title ? bindLayout.titleW : 0.0F;

        for (int p = 0; p < i; p++) {
            bindLayout.rowW[p] =
                    l * 2.0F
                            + bindLayout.indW
                            + bindLayout.nameW[p]
                            + bindOpts.columnGap
                            + bindLayout.keyW[p];
            o = Math.max(o, bindLayout.rowW[p]);
        }

        if (bindOpts.fit) {
            bindLayout.w = o;
        }

        bindLayout.rowsTop = bindLayout.title ? bindLayout.titleH + bindLayout.gap : 0.0F;
        bindLayout.h =
                bindLayout.rowsTop + i * bindLayout.rowH + Math.max(0, i - 1) * bindLayout.gap;
        return bindLayout;
    }

    public static float[] bindsSize(Canvas canvas, List<HudCards.Bind> list, boolean bl) {
        HudCards.BindOpts bindOpts = bl ? BIND_DEFAULT : copyNoTitle(BIND_DEFAULT);
        return bindsSize(canvas, list, bindOpts);
    }

    public static float[] bindsSize(Canvas canvas, List<HudCards.Bind> list, HudCards.BindOpts bindOpts) {
        HudCards.BindLayout bindLayout = bindLayout(canvas, list, bindOpts);
        return new float[] {bindLayout.w, bindLayout.h};
    }

    private static HudCards.BindOpts copyNoTitle(HudCards.BindOpts bindOpts1) {
        HudCards.BindOpts bindOpts = new HudCards.BindOpts();
        bindOpts.title = false;
        return bindOpts;
    }

    public static void binds(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Bind> list,
            boolean bl,
            float f,
            float g,
            float h) {
        binds(canvas, panel, colors, list, f, g, h, bl ? BIND_DEFAULT : copyNoTitle(BIND_DEFAULT));
    }

    public static void binds(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Bind> list,
            float f,
            float g,
            float h,
            HudCards.BindOpts bindOpts) {
        HudCards.BindLayout bindLayout = bindLayout(canvas, list, bindOpts);
        float i = bindLayout.w;
        float j = bindLayout.h;
        float k = 14.0F;
        float l = bindOpts.padding;
        if (!bindOpts.split) {
            panel.paint(f, g, i, j, k, h);
        }

        int m = bindOpts.onRgb >= 0 ? bindOpts.onRgb : colors.accent();
        int n = bindOpts.offRgb >= 0 ? bindOpts.offRgb : colors.muted();
        float o = f;
        if (bindLayout.title) {
            float p = i;
            if (bindOpts.split) {
                p = bindOpts.fit ? bindLayout.titleW : i;
                f = bindOpts.alignRight ? o + i - p : o;
                panel.paint(f, g, p, bindLayout.titleH, bindLayout.titleH * 0.5F, h);
            }

            float q = g + bindLayout.titleH * 0.5F;
            float r = bindOpts.titleSize;
            int s = "Accent".equals(bindOpts.titleColor) ? colors.accent() : colors.text();
            switch (bindOpts.titleAlign) {
                case "Center":
                    if ("Gradient".equals(bindOpts.titleColor)) {
                        gradientText(
                                canvas,
                                "inter-sb",
                                r,
                                f + p * 0.5F,
                                q,
                                2,
                                colors.accent(),
                                colors.accent2(),
                                h,
                                bindOpts.titleText);
                    } else {
                        canvas.text(
                                "inter-sb", r, f + p * 0.5F, q, 18, a(s, h), bindOpts.titleText);
                    }
                    break;
                case "Right":
                    if ("Gradient".equals(bindOpts.titleColor)) {
                        gradientText(
                                canvas,
                                "inter-sb",
                                r,
                                f + p - l,
                                q,
                                4,
                                colors.accent(),
                                colors.accent2(),
                                h,
                                bindOpts.titleText);
                    } else {
                        canvas.text("inter-sb", r, f + p - l, q, 20, a(s, h), bindOpts.titleText);
                    }
                    break;
                default:
                    float t = r + 2.0F;
                    icon(canvas, "Binds", f + l + t * 0.5F, q, t, a(colors.accent(), h));
                    float u = f + l + t + 5.0F;
                    if ("Gradient".equals(bindOpts.titleColor)) {
                        gradientText(
                                canvas,
                                "inter-sb",
                                r,
                                u,
                                q,
                                1,
                                colors.accent(),
                                colors.accent2(),
                                h,
                                bindOpts.titleText);
                    } else {
                        canvas.text("inter-sb", r, u, q, 17, a(s, h), bindOpts.titleText);
                    }

                    canvas.text(
                            "inter-med",
                            r * 0.875F,
                            f + p - l,
                            q,
                            20,
                            a(colors.muted(), h),
                            String.valueOf(list.size()));
            }

            if (bindOpts.titleSeparator && !bindOpts.split) {
                canvas.rect(
                        f + l,
                        g + bindLayout.titleH - 1.0F,
                        p - l * 2.0F,
                        1.0F,
                        0.5F,
                        a(colors.text(), 0.07F * h));
            }
        }

        float bd = Math.min(bindOpts.rowRadius, bindLayout.rowH * 0.5F);

        for (int be = 0; be < list.size(); be++) {
            HudCards.Bind bind = (HudCards.Bind) list.get(be);
            float bf = clamp(bind.onAmt(), 0.0F, 1.0F);
            float bg = g + bindLayout.rowsTop + be * (bindLayout.rowH + bindLayout.gap);
            float bh = bg + bindLayout.rowH * 0.5F;
            float bi = h * (bindOpts.disabledOpacity + (1.0F - bindOpts.disabledOpacity) * bf);
            int bj = mix(n, m, bf);
            float v = i;
            float w = bindLayout.keyColW;
            f = o;
            if (bindOpts.split) {
                v = bindOpts.fit ? bindLayout.rowW[be] : i;
                f = bindOpts.alignRight ? o + i - v : o;
                if (bindOpts.fit) {
                    w = bindLayout.keyW[be];
                }

                panel.paint(f, bg, v, bindLayout.rowH, bindLayout.rowH * 0.5F, h);
            }

            float x = f + l * 0.5F;
            float y = v - l;
            if (!bindOpts.split) {
                switch (bindOpts.rowBackground) {
                    case "Alternate":
                        if (be % 2 == 1) {
                            canvas.rect(
                                    x,
                                    bg,
                                    y,
                                    bindLayout.rowH,
                                    bd,
                                    a(colors.text(), bindOpts.rowOpacity * h));
                        }
                        break;
                    case "Cards":
                        canvas.rect(
                                x,
                                bg + 1.0F,
                                y,
                                bindLayout.rowH - 2.0F,
                                bd,
                                a(
                                        mix(colors.surface(), colors.text(), 0.5F),
                                        bindOpts.rowOpacity * h));
                        break;
                    case "Enabled":
                        if (bf > 0.01F) {
                            canvas.rect(
                                    x,
                                    bg,
                                    y,
                                    bindLayout.rowH,
                                    bd,
                                    a(m, bindOpts.rowOpacity * bf * h));
                        }

                    default:
                        break;
                }
            }

            float bk = f + l;
            float bl = f + v - l;
            if (bindLayout.indW > 0.0F) {
                float z;
                if (bindOpts.indicatorRight) {
                    z = bl - bindLayout.indSize;
                    bl -= bindLayout.indW;
                } else {
                    z = bk;
                    bk += bindLayout.indW;
                }

                indicator(
                        canvas,
                        bindOpts.indicator,
                        z,
                        bh,
                        bindLayout.indSize,
                        bindLayout.rowH,
                        bj,
                        colors.muted(),
                        bf,
                        bindOpts.showWhenOff,
                        h);
            }

            float bm = bindLayout.keyW[be];
            float ba = bindOpts.keyLeft ? bk + (w - bm) * 0.5F : bl - bm;
            float bb = bindOpts.keyLeft ? bk + w + bindOpts.columnGap : bk;

            int bc =
                    switch (bindOpts.enabledStyle) {
                        case "Accent Name" ->
                                mix(colors.muted(), colors.accent(), bf);
                        case "Status Name" ->
                                bj;
                        case "None" ->
                                colors.text();
                        default -> mix(colors.muted(), colors.text(), bf);
                    };
            float bn =
                    textL(
                            canvas,
                            bindOpts.nameFont,
                            bindOpts.nameSize,
                            bb,
                            bh,
                            16,
                            a(bc, bi),
                            bind.name());
            if (hasMode(bind)) {
                if (bindOpts.keyLeft) {
                    textL(
                            canvas,
                            "inter-med",
                            bindLayout.modeSz,
                            bn + 6.0F,
                            bh,
                            16,
                            a(colors.muted(), 0.8F * bi),
                            bind.mode());
                } else {
                    canvas.text(
                            "inter-med",
                            bindLayout.modeSz,
                            ba - 6.0F,
                            bh,
                            20,
                            a(colors.muted(), 0.8F * bi),
                            bind.mode());
                }
            }
            int bo =
                    switch (bindOpts.keyColor) {
                        case "Status" ->
                                bj;
                        case "Accent" ->
                                colors.accent();
                        case "Secondary" ->
                                colors.muted();
                        case "Custom" ->
                                bindOpts.keyCustomRgb;
                        default -> colors.text();
                    };
            if (bindOpts.dimKeys) {
                bo = mix(colors.muted(), bo, bf);
            }

            keyCap(
                    canvas,
                    colors,
                    bindOpts.keyStyle,
                    bindOpts.keySize,
                    bindLayout.keyLabel[be],
                    ba,
                    bh,
                    bm,
                    bindLayout.keyBoxH,
                    bo,
                    bi);
        }
    }

    private static void keyCap(
            Canvas canvas,
            HudCards.Colors colors,
            String string,
            float f,
            String string1,
            float g,
            float h,
            float i,
            float j,
            int k,
            float l) {
        float m = h - j * 0.5F;
        float n = h - 0.5F;
        switch (string) {
            case "Pill":
                canvas.rect(g, m, i, j, j * 0.5F, a(k, 0.14F * l));
                canvas.stroke(g, m, i, j, j * 0.5F, 1.0F, a(k, 0.3F * l));
                break;
            case "Outline":
                canvas.stroke(g, m, i, j, Math.min(5.0F, j * 0.3F), 1.0F, a(k, 0.7F * l));
                break;
            case "Keycap":
                float o = Math.min(5.0F, j * 0.32F);
                canvas.rect(g, m, i, j, o, a(mix(colors.surface(), colors.text(), 0.08F), l));
                canvas.rect(g, m + j - 1.5F, i, 1.5F, 0.75F, a(0, 0.25F * l));
                canvas.stroke(g, m, i, j, o, 1.0F, a(colors.text(), 0.1F * l));
                break;
            case "Square":
                canvas.rect(g, m, i, j, Math.min(2.5F, j * 0.2F), a(k, 0.2F * l));
                break;
            default:
                n = h;
        }

        canvas.text("inter-sb", f, g + i * 0.5F, n, 18, a(k, l), string1);
    }

    private static void indicator(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            int j,
            int k,
            float l,
            boolean bl,
            float m) {
        float n = bl ? 0.4F + 0.6F * l : l;
        if (!(n <= 0.01F) || "Switch".equals(string)) {
            float o = h * 0.5F;
            switch (string) {
                case "Bar":
                    float u = i * (0.4F + 0.2F * l);
                    canvas.rect(f, g - u * 0.5F, h, u, h * 0.5F, a(j, n * m));
                    break;
                case "Dot":
                    if (!(l > 0.5F) && bl) {
                        canvas.ring(f + o, g, o - 0.4F, 1.0F, a(k, 0.6F * m));
                    } else {
                        canvas.circle(f + o, g, o * (bl ? 1.0F : 0.6F + 0.4F * l), a(j, n * m));
                    }
                    break;
                case "Ring":
                    canvas.ring(f + o, g, o - 0.5F, 1.2F, a(j, n * m));
                    float t = (o - 2.0F) * l;
                    if (t > 0.3F) {
                        canvas.circle(f + o, g, t, a(j, n * m));
                    }
                    break;
                case "Glow":
                    canvas.glow(f + o, g, o * 2.4F, a(j, 0.5F * n * m));
                    canvas.circle(f + o, g, o * 0.55F, a(mix(j, 16777215, 0.35F), n * m));
                    break;
                case "Check":
                    if (l > 0.5F) {
                        icon(canvas, "check", f + o, g, h + 2.0F, a(j, n * m));
                    } else if (bl) {
                        icon(canvas, "close", f + o, g, h, a(k, 0.6F * m));
                    }
                    break;
                case "Switch":
                    float p = h;
                    float q = Math.max(8.0F, h * 0.55F);
                    float r = g - q * 0.5F;
                    canvas.rect(f, r, p, q, q * 0.5F, a(mix(k, j, l), (0.25F + 0.55F * l) * m));
                    float s = q * 0.5F - 1.5F;
                    canvas.circle(f + q * 0.5F + (p - q) * l, g, s, a(16777215, 0.95F * m));

                default:
                    break;
            }
        }
    }

    private static float effectRow(HudCards.EffectOpts effectOpts) {
        float f = effectOpts.icons ? effectOpts.iconSize + 8.0F : 0.0F;
        return Math.max(
                effectOpts.rowHeight,
                Math.max(f + 6.0F, effectOpts.textSize + (effectOpts.bar ? 16.0F : 8.0F)));
    }

    private static float effectTextX(HudCards.EffectOpts effectOpts) {
        return effectOpts.icons ? effectOpts.iconSize + 8.0F + 9.0F : 0.0F;
    }

    public static float[] effectsSize(Canvas canvas, List<HudCards.Effect> list) {
        return effectsSize(canvas, list, EFFECT_DEFAULT);
    }

    private static float effectW(
            Canvas canvas, HudCards.Effect effect, HudCards.EffectOpts effectOpts) {
        float f = effectOpts.textSize;
        float g = Math.max(7.0F, f - 0.5F);
        return effectOpts.padding
                + effectTextX(effectOpts)
                + canvas.textWidth("inter-med", f, label(effect, effectOpts))
                + 14.0F
                + canvas.numberWidth("inter-sb", g, effectKey(effect), true, effect.time())
                + effectOpts.padding;
    }

    public static float[] effectsSize(Canvas canvas, List<HudCards.Effect> list, HudCards.EffectOpts effectOpts) {
        float f = effectOpts.split && effectOpts.fit ? 0.0F : effectOpts.minWidth;

        for (HudCards.Effect effect : (Iterable<HudCards.Effect>) list) {
            f = Math.max(f, effectW(canvas, effect, effectOpts));
        }

        return effectOpts.split
                ? new float[] {
                    f,
                    list.size() * effectRow(effectOpts)
                            + Math.max(0, list.size() - 1) * effectOpts.gap
                }
                : new float[] {f, 8.0F + list.size() * effectRow(effectOpts)};
    }

    private static String effectKey(HudCards.Effect effect) {
        String string = String.valueOf(effect.name());
        return "effect." + string;
    }

    private static String label(HudCards.Effect effect, HudCards.EffectOpts effectOpts) {
        if (effectOpts.showLevel && effect.level() > 0) {
            int i = effect.level() + 1;
            if (!effectOpts.roman) {
                String string4 = effect.name();
                String string1 = String.valueOf(i);
                String string = String.valueOf(string4);
                return string + " " + string1;
            } else {
                String[] strings =
                        new String[] {
                            "", "I", "II", "III", "IV", "V", "VI", "VII",
                            "VIII", "IX", "X"
                        };
                String string5 = effect.name();
                String string3 =
                        String.valueOf(i < strings.length ? strings[i] : String.valueOf(i));
                String string2 = String.valueOf(string5);
                return string2 + " " + string3;
            }
        } else {
            return effect.name();
        }
    }

    public static void effects(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Effect> list,
            float f,
            float g,
            float h,
            float i) {
        effects(canvas, panel, colors, list, f, g, h, i, EFFECT_DEFAULT);
    }

    public static void effects(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Effect> list,
            float f,
            float g,
            float h,
            float i,
            HudCards.EffectOpts effectOpts) {
        float[] j = effectsSize(canvas, list, effectOpts);
        float k = j[0];
        float l = j[1];
        float m = effectOpts.padding;
        float n = effectRow(effectOpts);
        float o = effectOpts.textSize;
        float p = Math.max(7.0F, o - 0.5F);
        if (!effectOpts.split) {
            panel.paint(f, g, k, l, 14.0F, h);
        }

        float q = f;
        float r = effectOpts.split ? g : g + 4.0F;

        for (int s = 0; s < list.size(); s++) {
            HudCards.Effect effect = (HudCards.Effect) list.get(s);
            float t = k;
            if (effectOpts.split) {
                t = effectOpts.fit ? effectW(canvas, effect, effectOpts) : k;
                f = effectOpts.alignRight ? q + k - t : q;
                panel.paint(f, r, t, n, n * 0.5F, h);
            }

            float u = r + n * 0.5F;
            if (effectOpts.typeTint) {
                canvas.rect(
                        f + 3.0F,
                        r + 6.0F,
                        2.5F,
                        n - 12.0F,
                        1.25F,
                        a(effect.good() ? colors.good() : colors.bad(), 0.85F * h));
            }

            if (effectOpts.icons) {
                float v = effectOpts.iconSize + 8.0F;
                float w = f + m + v * 0.5F;
                canvas.circle(w, u, v * 0.5F, a(effect.rgb(), 0.16F * h));
                if (effect.icon() != null) {
                    effect.icon()
                            .draw(
                                    w - effectOpts.iconSize * 0.5F,
                                    u - effectOpts.iconSize * 0.5F,
                                    effectOpts.iconSize,
                                    h);
                } else {
                    canvas.circle(
                            w, u, Math.max(3.0F, effectOpts.iconSize * 0.28F), a(effect.rgb(), h));
                }
            }

            float bc = f + m + effectTextX(effectOpts);
            float bd = effectOpts.bar ? u - 3.5F : u;

            int x =
                    switch (effectOpts.nameColor) {
                        case "Effect Color" ->
                                effect.rgb();
                        case "Accent" ->
                                colors.accent();
                        default ->
                                effect.good()
                                        ? colors.text()
                                        : mix(colors.text(), colors.bad(), 0.45F);
                    };
            float be = f + t - m;
            float bf = canvas.numberWidth("inter-sb", p, effectKey(effect), true, effect.time());
            canvas.text(
                    "inter-med",
                    o,
                    bc,
                    bd,
                    17,
                    a(x, h),
                    ellipsize(
                            canvas,
                            "inter-med",
                            o,
                            label(effect, effectOpts),
                            be - bc - bf - 10.0F));
            float y = effect.ending() && effectOpts.blink ? i : 1.0F;

            int z =
                    switch (effectOpts.timeColor) {
                        case "Effect Color" ->
                                effect.rgb();
                        case "Text" ->
                                effect.ending()
                                        ? mix(colors.bad(), colors.text(), y)
                                        : colors.text();
                        default ->
                                effect.ending()
                                        ? mix(
                                                colors.bad(),
                                                colors.text(),
                                                effectOpts.blink ? 0.5F + 0.5F * i : 0.0F)
                                        : colors.muted();
                    };
            float bg =
                    "Effect Color".equals(effectOpts.timeColor) && effect.ending() && effectOpts.blink
                            ? 0.45F + 0.55F * i
                            : 1.0F;
            canvas.number(
                    "inter-sb",
                    p,
                    be,
                    bd,
                    20,
                    a(z, bg * h),
                    effectKey(effect),
                    true,
                    effect.time());
            if (effectOpts.bar) {
                int bh = "Accent".equals(effectOpts.barColor) ? colors.accent() : effect.rgb();
                float ba = bc;
                float bb = be - bc;
                canvas.rect(ba, u + 7.0F, bb, 3.0F, 1.5F, a(colors.text(), 0.07F * h));
                if (effect.frac() > 0.002F) {
                    canvas.rect(
                            ba,
                            u + 7.0F,
                            Math.max(3.0F, bb * Math.min(1.0F, effect.frac())),
                            3.0F,
                            1.5F,
                            a(bh, 0.85F * h));
                }
            }

            r += n;
            if (effectOpts.split) {
                r += effectOpts.gap;
            } else if (s < list.size() - 1) {
                canvas.rect(bc, r + 0.5F, be - bc, 1.0F, 0.5F, a(colors.text(), 0.05F * h));
            }
        }
    }

    private static String slotKey(HudCards.Slot slot, int i) {
        String string = String.valueOf(slot.key() != null ? slot.key() : String.valueOf(i));
        return "armor." + string;
    }

    private static HudCards.ArmorLayout armorLayout(
            Canvas canvas, List<HudCards.Slot> list, HudCards.ArmorOpts armorOpts) {
        HudCards.ArmorLayout armorLayout = new HudCards.ArmorLayout();
        armorLayout.ring = !"None".equals(armorOpts.durability);
        armorLayout.label =
                "Number".equals(armorOpts.durability) || "Percent".equals(armorOpts.durability);
        armorLayout.ringR = armorOpts.iconSize * 0.5F + 3.0F + armorOpts.ringWidth * 0.5F;
        armorLayout.cell = armorLayout.ringR * 2.0F + 2.0F;
        boolean bl = armorLayout.label && "Right".equals(armorOpts.position);
        if (bl || armorOpts.showCount && "Right".equals(armorOpts.position)) {
            for (int i = 0; i < list.size(); i++) {
                HudCards.Slot slot = (HudCards.Slot) list.get(i);
                armorLayout.labelW =
                        Math.max(
                                armorLayout.labelW,
                                canvas.numberWidth(
                                        "inter-sb",
                                        armorOpts.textSize,
                                        slotKey(slot, i),
                                        true,
                                        armorLabel(slot, armorOpts)));
            }

            armorLayout.labelW += 5.0F;
        }

        if (armorOpts.enchants) {
            for (HudCards.Slot slot1 : (Iterable<HudCards.Slot>) list) {
                armorLayout.enchRows =
                        Math.max(
                                armorLayout.enchRows,
                                slot1.enchants() == null ? 0 : slot1.enchants().size());
            }
        }

        float g = armorLayout.enchRows * (armorOpts.textSize * 0.9F + 1.5F);
        boolean bl2 =
                armorLayout.label && "Bottom".equals(armorOpts.position)
                        || !armorLayout.label && hasCount(list, armorOpts);
        boolean bl1 = armorLayout.label && "Top".equals(armorOpts.position);
        float f = armorOpts.textSize + 6.0F;
        armorLayout.top = armorOpts.padding * 0.75F + g + (bl1 ? f : 0.0F);
        int j = list.size();
        armorLayout.w =
                armorOpts.split
                        ? j * (armorLayout.cell + armorLayout.labelW + armorOpts.padding)
                                + Math.max(0, j - 1) * armorOpts.gap
                        : armorOpts.padding * 2.0F
                                + j * (armorLayout.cell + armorLayout.labelW)
                                + Math.max(0, j - 1) * armorOpts.spacing;
        armorLayout.h =
                armorLayout.top + armorLayout.cell + (bl2 ? f : 0.0F) + armorOpts.padding * 0.75F;
        return armorLayout;
    }

    private static boolean hasCount(List<HudCards.Slot> list, HudCards.ArmorOpts armorOpts) {
        if (!armorOpts.showCount) {
            return false;
        }

        for (HudCards.Slot slot : (Iterable<HudCards.Slot>) list) {
            if (!slot.damageable() && slot.count() != null && !slot.count().isEmpty()) {
                return true;
            }
        }

        return false;
    }

    private static String armorLabel(HudCards.Slot slot, HudCards.ArmorOpts armorOpts) {
        if (slot.damageable()) {
            return switch (armorOpts.durability) {
                case "Number" -> {
                    if (slot.number() != null) {
                        yield slot.number();
                    } else {
                        String string = String.valueOf(Math.round(slot.durability() * 100.0F));
                        yield string + "%";
                    }
                }
                case "Percent" -> {
                    String string1 = String.valueOf(Math.round(slot.durability() * 100.0F));
                    yield string1 + "%";
                }
                default -> "";
            };
        } else {
            return armorOpts.showCount && slot.count() != null ? slot.count() : "";
        }
    }

    public static float[] armorSize(int i) {
        float f = ARMOR_DEFAULT.iconSize * 0.5F + 3.0F + ARMOR_DEFAULT.ringWidth * 0.5F;
        float g = f * 2.0F + 2.0F;
        float h = ARMOR_DEFAULT.textSize + 6.0F;
        return new float[] {
            24.0F + i * g + Math.max(0, i - 1) * ARMOR_DEFAULT.spacing, 18.0F + g + h
        };
    }

    public static float[] armorSize(Canvas canvas, List<HudCards.Slot> list, HudCards.ArmorOpts armorOpts) {
        HudCards.ArmorLayout armorLayout = armorLayout(canvas, list, armorOpts);
        return new float[] {armorLayout.w, armorLayout.h};
    }

    public static void armor(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Slot> list,
            float f,
            float g,
            float h) {
        armor(canvas, panel, colors, list, f, g, h, 1.0F, ARMOR_DEFAULT);
    }

    public static void armor(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            List<HudCards.Slot> list,
            float f,
            float g,
            float h,
            float i,
            HudCards.ArmorOpts armorOpts) {
        HudCards.ArmorLayout armorLayout = armorLayout(canvas, list, armorOpts);
        if (!armorOpts.split) {
            panel.paint(f, g, armorLayout.w, armorLayout.h, 14.0F, h);
        }

        float j = f + (armorOpts.split ? armorOpts.padding * 0.5F : armorOpts.padding);
        float k = armorOpts.textSize;
        float l = k + 6.0F;

        for (int m = 0; m < list.size(); m++) {
            HudCards.Slot slot = (HudCards.Slot) list.get(m);
            String string = slotKey(slot, m);
            if (armorOpts.split) {
                float n = armorLayout.cell + armorLayout.labelW + armorOpts.padding;
                panel.paint(
                        j - armorOpts.padding * 0.5F,
                        g,
                        n,
                        armorLayout.h,
                        Math.min(n, armorLayout.h) * 0.5F,
                        h);
            }

            float s = j + armorLayout.cell * 0.5F;
            float o = g + armorLayout.top + armorLayout.cell * 0.5F;
            boolean bl = slot.damageable() && slot.durability() <= armorOpts.lowAt;
            float p = bl && armorOpts.blinkLow ? h * (0.45F + 0.55F * i) : h;

            int q =
                    switch (armorOpts.barColor) {
                        case "Accent", "Custom" ->
                                colors.accent();
                        default -> healthColour(slot.durability(), colors);
                    };
            if (armorLayout.ring && slot.damageable()) {
                canvas.ring(
                        s, o, armorLayout.ringR, armorOpts.ringWidth, a(colors.text(), 0.08F * h));
                float t = (float) (-Math.PI / 2);
                float v = t + (float) ((Math.PI * 2) * Math.max(0.001F, slot.durability()));
                canvas.arc(s, o, armorLayout.ringR, t, v, armorOpts.ringWidth, a(q, p));
            } else {
                canvas.ring(s, o, armorLayout.ringR, 1.0F, a(colors.text(), 0.08F * h));
            }

            if (slot.item() != null) {
                slot.item()
                        .draw(
                                s - armorOpts.iconSize * 0.5F,
                                o - armorOpts.iconSize * 0.5F,
                                armorOpts.iconSize,
                                p);
            }

            if (armorOpts.enchants && slot.enchants() != null) {
                float u = k * 0.9F;
                float w = g + armorLayout.top - 2.0F - u * 0.5F;
                if (armorLayout.label && "Top".equals(armorOpts.position)) {
                    w -= l;
                }

                for (String string1 : slot.enchants()) {
                    canvas.text(
                            "inter-med",
                            u,
                            s,
                            w,
                            18,
                            a(mix(13215999, colors.text(), 0.25F), h),
                            string1);
                    w -= u + 1.5F;
                }
            }

            String string2 = armorLabel(slot, armorOpts);
            if (!string2.isEmpty() && (armorLayout.label || !slot.damageable())) {
                int y;
                if (!slot.damageable()) {
                    y = colors.muted();
                } else if (bl) {
                    y = colors.bad();
                } else {
                    switch (armorOpts.textColor) {
                        case "Accent":
                            y = colors.accent();
                            break;
                        case "Bar Color":
                            y = q;
                            break;
                        default:
                            y = colors.muted();
                    }
                }

                int x = y;
                String string3 =
                        slot.damageable()
                                ? armorOpts.position
                                : ("Right".equals(armorOpts.position) ? "Right" : "Bottom");
                switch (string3) {
                    case "Top":
                        canvas.number(
                                "inter-sb",
                                k,
                                s,
                                g + armorLayout.top - l * 0.5F,
                                18,
                                a(x, p),
                                string,
                                true,
                                string2);
                        break;
                    case "Right":
                        canvas.number(
                                "inter-sb",
                                k,
                                j + armorLayout.cell + 3.0F,
                                o,
                                17,
                                a(x, p),
                                string,
                                true,
                                string2);
                        break;
                    case "Overlay":
                        float r = o + armorOpts.iconSize * 0.5F - k * 0.35F;
                        canvas.number(
                                "inter-sb",
                                k,
                                s + 0.6F,
                                r + 0.6F,
                                18,
                                a(0, 0.75F * p),
                                string,
                                true,
                                string2);
                        canvas.number(
                                "inter-sb",
                                k,
                                s,
                                r,
                                18,
                                a(bl ? x : colors.text(), p),
                                string,
                                true,
                                string2);
                        break;
                    default:
                        canvas.number(
                                "inter-sb",
                                k,
                                s,
                                g + armorLayout.top + armorLayout.cell + l * 0.5F,
                                18,
                                a(x, p),
                                string,
                                true,
                                string2);
                }
            }

            j +=
                    armorLayout.cell
                            + armorLayout.labelW
                            + (armorOpts.split
                                    ? armorOpts.padding + armorOpts.gap
                                    : armorOpts.spacing);
        }
    }

    private static float labelSz(HudCards.InfoOpts infoOpts) {
        return infoOpts.textSize * 0.875F;
    }

    private static float valueSz(HudCards.InfoOpts infoOpts) {
        return infoOpts.textSize * 0.96F;
    }

    private static float brandSz(HudCards.InfoOpts infoOpts) {
        return infoOpts.textSize * 1.04F;
    }

    private static float markSz(HudCards.InfoOpts infoOpts) {
        return Math.min(16.0F, Math.max(8.0F, infoOpts.height - 12.0F));
    }

    public static float infoHeight(HudCards.InfoOpts infoOpts) {
        return Math.max(infoOpts.height, infoOpts.textSize + 6.0F);
    }

    public static float infoWidth(Canvas canvas, HudCards.Info info) {
        return infoWidth(canvas, info, INFO_DEFAULT);
    }

    public static float infoWidth(Canvas canvas, HudCards.Info info, HudCards.InfoOpts infoOpts) {
        boolean bl = info.brand() != null && !info.brand().isEmpty();
        if (!infoOpts.split) {
            float g = infoOpts.padding * 2.0F;
            int j = 0;
            if (bl) {
                g +=
                        markSz(infoOpts)
                                + 6.0F
                                + canvas.textWidth("inter-sb", brandSz(infoOpts), info.brand());
                j++;
            }

            for (String[] strings1 : info.stats()) {
                if (infoOpts.labels) {
                    g += canvas.textWidth("inter-med", labelSz(infoOpts), strings1[0]) + 5.0F;
                }

                g +=
                        canvas.numberWidth(
                                "inter-sb",
                                valueSz(infoOpts),
                                infoKey(strings1),
                                false,
                                strings1[1]);
                j++;
            }

            return g + Math.max(0, j - 1) * infoOpts.gap;
        } else {
            float f = 0.0F;
            int i = 0;
            if (bl) {
                f += infoBrandW(canvas, info, infoOpts) + infoOpts.padding * 2.0F;
                i++;
            }

            for (String[] strings : info.stats()) {
                f += infoStatW(canvas, strings, infoOpts) + infoOpts.padding * 2.0F;
                i++;
            }

            return f + Math.max(0, i - 1) * infoOpts.gap;
        }
    }

    private static float infoBrandW(Canvas canvas, HudCards.Info info, HudCards.InfoOpts infoOpts) {
        return markSz(infoOpts)
                + 6.0F
                + canvas.textWidth("inter-sb", brandSz(infoOpts), info.brand());
    }

    private static float infoStatW(Canvas canvas, String[] strings, HudCards.InfoOpts infoOpts) {
        return (infoOpts.labels
                        ? canvas.textWidth("inter-med", labelSz(infoOpts), strings[0]) + 5.0F
                        : 0.0F)
                + canvas.numberWidth(
                        "inter-sb", valueSz(infoOpts), infoKey(strings), false, strings[1]);
    }

    private static String infoKey(String[] strings) {
        String string = String.valueOf(strings[0]);
        return "info." + string;
    }

    public static void info(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Info info,
            float f,
            float g,
            float h) {
        info(canvas, panel, colors, info, f, g, h, INFO_DEFAULT);
    }

    public static void info(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Info info,
            float f,
            float g,
            float h,
            HudCards.InfoOpts infoOpts) {
        float i = infoWidth(canvas, info, infoOpts);
        float j = infoHeight(infoOpts);
        if (!infoOpts.split) {
            panel.paint(f, g, i, j, j * 0.5F, h);
        } else {
            float k = f;
            if (info.brand() != null && !info.brand().isEmpty()) {
                float l = infoBrandW(canvas, info, infoOpts) + infoOpts.padding * 2.0F;
                panel.paint(k, g, l, j, j * 0.5F, h);
                k += l + infoOpts.gap;
            }

            for (String[] strings : info.stats()) {
                float m = infoStatW(canvas, strings, infoOpts) + infoOpts.padding * 2.0F;
                panel.paint(k, g, m, j, j * 0.5F, h);
                k += m + infoOpts.gap;
            }
        }

        float p = infoOpts.split ? infoOpts.padding * 2.0F + infoOpts.gap : infoOpts.gap;
        float q = g + j * 0.5F;
        float r = f + infoOpts.padding;

        int s =
                switch (infoOpts.labelColor) {
                    case "Accent" ->
                            colors.accent();
                    case "Text" ->
                            colors.text();
                    default -> colors.muted();
                };

        int t =
                switch (infoOpts.valueColor) {
                    case "Accent" ->
                            colors.accent();
                    case "Secondary" ->
                            colors.muted();
                    default -> colors.text();
                };
        boolean bl = info.brand() != null && !info.brand().isEmpty();
        boolean bl1 = true;
        if (bl) {
            float n = markSz(infoOpts);
            canvas.gradient(
                    r,
                    q - n * 0.5F,
                    n,
                    n,
                    n * 0.5F,
                    a(colors.accent(), h),
                    a(colors.accent2(), h),
                    true);
            canvas.circle(r + n * 0.5F, q, n * 0.2F, a(16777215, 0.9F * h));
            r += n + 6.0F;
            float o = brandSz(infoOpts);
            switch (infoOpts.brandColor) {
                case "Accent":
                    canvas.text("inter-sb", o, r, q, 17, a(colors.accent(), h), info.brand());
                    break;
                case "Gradient":
                    gradientText(
                            canvas,
                            "inter-sb",
                            o,
                            r,
                            q,
                            1,
                            colors.accent(),
                            colors.accent2(),
                            h,
                            info.brand());
                    break;
                default:
                    canvas.text("inter-sb", o, r, q, 17, a(colors.text(), h), info.brand());
            }

            r += canvas.textWidth("inter-sb", o, info.brand());
            bl1 = false;
        }

        for (String[] strings1 : info.stats()) {
            if (!bl1) {
                if (infoOpts.separators && !infoOpts.split) {
                    canvas.rect(
                            r + infoOpts.gap * 0.5F - 0.5F,
                            q - j * 0.23F,
                            1.0F,
                            j * 0.46F,
                            0.5F,
                            a(colors.text(), 0.1F * h));
                }

                r += p;
            }

            bl1 = false;
            if (infoOpts.labels) {
                r =
                        textL(canvas, "inter-med", labelSz(infoOpts), r, q, 16, a(s, h), strings1[0])
                                + 5.0F;
            }

            r =
                    numL(
                            canvas,
                            "inter-sb",
                            valueSz(infoOpts),
                            r,
                            q,
                            16,
                            a(t, h),
                            infoKey(strings1),
                            false,
                            strings1[1]);
        }
    }

    public static void flag(
            Canvas canvas,
            HudCards.Panel panel,
            HudCards.Colors colors,
            HudCards.Flag flag,
            HudCards.Flag flag1,
            float f,
            float g,
            float h,
            float i) {
        float j = 300.0F;
        panel.paint(g, h, j, 112.0F, 14.0F, i);
        float k = flag1 == null ? 1.0F : clamp(f, 0.0F, 1.0F);
        float l = h + 54.0F;
        float m = g + 12.0F + 42.0F;
        float n = (j - 24.0F - 42.0F + 3.0F) / 24.0F;
        float o = 45.5F;
        boolean bl =
                flag1 != null
                        && flag1.check().equals(flag.check())
                        && flag.start() > flag1.start()
                        && flag.start() - flag1.start() <= 8L;
        long p = bl ? Math.min(flag1.start(), flag.start()) : 0L;
        float q =
                bl
                        ? (float) (flag1.start() - p) + (float) (flag.start() - flag1.start()) * k
                        : 0.0F;
        int r = flag1 == null ? -1 : flag1.hit();
        int s = flag.hit();
        float t = r < 0 ? 0.0F : (bl ? (float) (flag1.start() - p + r) - q : r);
        float u = s < 0 ? 0.0F : (bl ? (float) (flag.start() - p + s) - q : s);
        float v;
        float w;
        float x;
        int y;
        if (r >= 0 && s >= 0) {
            v = t + (u - t) * k;
            y = mix(markColor(colors, flag1), markColor(colors, flag), k);
            w = markFill(flag1) + (markFill(flag) - markFill(flag1)) * k;
            x = markStroke(flag1) + (markStroke(flag) - markStroke(flag1)) * k;
        } else if (s >= 0) {
            v = u;
            y = markColor(colors, flag);
            w = markFill(flag) * k;
            x = markStroke(flag) * k;
        } else if (r >= 0) {
            v = t;
            y = markColor(colors, flag1);
            w = markFill(flag1) * (1.0F - k);
            x = markStroke(flag1) * (1.0F - k);
        } else {
            v = 0.0F;
            y = 0;
            w = 0.0F;
            x = 0.0F;
        }

        float z = m + v * n - 1.5F;
        float ba = l - 3.0F;
        float bb = o + 6.0F;
        if (w > 0.002F) {
            canvas.rect(z, ba, n, bb, 3.0F, a(y, w * i));
        }

        for (int bc = 0; bc < 4; bc++) {
            float bd = l + bc * 12.5F;
            canvas.text(
                    "inter-med",
                    9.5F,
                    g + 12.0F,
                    bd + 4.0F,
                    17,
                    a(colors.muted(), i),
                    FLAG_LABELS[bc]);
        }

        if (bl) {
            canvas.save();
            canvas.scissor(m, l - 1.0F, 24.0F * n - 3.0F, o + 2.0F);
        }

        for (int bk = 0; bk < 4; bk++) {
            float bm = l + bk * 12.5F;
            if (!bl) {
                for (int bn = 0; bn < 24; bn++) {
                    int bp = bk * 24 + bn;
                    flagCell(
                            canvas,
                            colors,
                            m + bn * n,
                            bm,
                            n,
                            flag1 == null ? flag.cells()[bp] : flag1.cells()[bp],
                            flag.cells()[bp],
                            k,
                            i);
                }
            } else {
                int be = (int) (Math.max(flag1.start(), flag.start()) - p) + 24;

                for (int bf = 0; bf < be; bf++) {
                    float bg = bf - q;
                    float bh =
                            clamp(2.0F * bg + 1.0F, 0.0F, 1.0F)
                                    * clamp(2.0F * (23.5F - bg), 0.0F, 1.0F);
                    if (!(bh <= 0.002F)) {
                        int bi = (int) (p + bf - flag1.start());
                        int bj = (int) (p + bf - flag.start());
                        byte b = bi >= 0 && bi < 24 ? flag1.cells()[bk * 24 + bi] : -1;
                        byte c = bj >= 0 && bj < 24 ? flag.cells()[bk * 24 + bj] : -1;
                        if (b < 0) {
                            b = c;
                        }

                        if (c < 0) {
                            c = b;
                        }

                        flagCell(canvas, colors, m + bg * n, bm, n, b, c, k, bh * i);
                    }
                }
            }
        }

        if (bl) {
            canvas.restore();
        }

        if (x > 0.002F) {
            canvas.stroke(z, ba, n, bb, 3.0F, 1.0F, a(y, x * i));
        }

        HudCards.FlagLine flagLine = flagLine(canvas, flag, g, j);
        HudCards.FlagLine flagLine1 = flag1 == null ? flagLine : flagLine(canvas, flag1, g, j);
        float bo = h + 22.0F;
        float bq = h + 41.0F;
        boolean bl1 = flagLine1.title.equals(flagLine.title);
        boolean bl2 = flagLine1.lead.equals(flagLine.lead);
        fade(
                canvas,
                "inter-sb",
                13.5F,
                1,
                colors.text(),
                flagLine1.title,
                flagLine1.titleX,
                flagLine.title,
                flagLine.titleX,
                bo,
                k,
                i,
                bl1);
        if (bl1
                && !flagLine1.count.isEmpty()
                && !flagLine.count.isEmpty()
                && !flagLine1.count.equals(flagLine.count)) {
            float br =
                    Math.max(
                            canvas.textWidth("inter-med", 11.0F, flagLine1.count),
                            canvas.textWidth("inter-med", 11.0F, flagLine.count));
            float bs = 1.0F - smooth01(k / 0.6F);
            float bt = smooth01((k - 0.4F) / 0.6F);
            canvas.save();
            canvas.scissor(flagLine.countX - 1.0F, bo - 10.0F, br + 2.0F, 12.0F);
            if (bs > 0.002F) {
                canvas.text(
                        "inter-med",
                        11.0F,
                        flagLine1.countX,
                        bo - 12.0F * k,
                        65,
                        a(colors.muted(), bs * i),
                        flagLine1.count);
            }

            if (bt > 0.002F) {
                canvas.text(
                        "inter-med",
                        11.0F,
                        flagLine.countX,
                        bo + 12.0F * (1.0F - k),
                        65,
                        a(colors.muted(), bt * i),
                        flagLine.count);
            }

            canvas.restore();
        } else {
            fade(
                    canvas,
                    "inter-med",
                    11.0F,
                    1,
                    colors.muted(),
                    flagLine1.count,
                    flagLine1.countX,
                    flagLine.count,
                    flagLine.countX,
                    bo,
                    k,
                    i,
                    bl1);
        }

        fade(
                canvas,
                "inter-med",
                11.0F,
                1,
                colors.muted(),
                flagLine1.tag,
                flagLine1.tagX,
                flagLine.tag,
                flagLine.tagX,
                bo,
                k,
                i,
                bl1);
        fade(
                canvas,
                "inter-med",
                11.0F,
                4,
                colors.muted(),
                flagLine1.verbose,
                g + j - 12.0F,
                flagLine.verbose,
                g + j - 12.0F,
                bo,
                k,
                i,
                bl1);
        fade(
                canvas,
                "inter-med",
                11.5F,
                1,
                colors.muted(),
                flagLine1.prefix,
                g + 12.0F,
                flagLine.prefix,
                g + 12.0F,
                bq,
                k,
                i,
                bl2);
        fade(
                canvas,
                "inter-sb",
                11.5F,
                1,
                colors.accent(),
                flagLine1.lead,
                flagLine1.leadX,
                flagLine.lead,
                flagLine.leadX,
                bq,
                k,
                i,
                bl2);
        fade(
                canvas,
                "inter-med",
                11.5F,
                1,
                colors.muted(),
                flagLine1.rest,
                flagLine1.restX,
                flagLine.rest,
                flagLine.restX,
                bq,
                k,
                i,
                bl2);
    }

    private static void flagCell(
            Canvas canvas,
            HudCards.Colors colors,
            float f,
            float g,
            float h,
            int i,
            int j,
            float k,
            float l) {
        int m;
        float n;
        if (i == j) {
            m = j == 2 ? colors.accent() : colors.text();
            n = cellAlpha(j);
        } else {
            float o =
                    cellAlpha(j) < cellAlpha(i) ? smooth01(k / 0.5F) : smooth01((k - 0.5F) / 0.5F);
            m =
                    mix(
                            i == 2 ? colors.accent() : colors.text(),
                            j == 2 ? colors.accent() : colors.text(),
                            o);
            n = cellAlpha(i) + (cellAlpha(j) - cellAlpha(i)) * o;
        }

        canvas.rect(f, g, h - 3.0F, 8.0F, 2.0F, a(m, n * l));
    }

    private static int markColor(HudCards.Colors colors, HudCards.Flag flag) {
        return flag.alert() ? colors.bad() : colors.text();
    }

    private static float markFill(HudCards.Flag flag) {
        return flag.alert() ? 0.11F : 0.0F;
    }

    private static float markStroke(HudCards.Flag flag) {
        return flag.alert() ? 0.6F : 0.25F;
    }

    private static float cellAlpha(int i) {
        return i == 2 ? 1.0F : (i == 1 ? 0.24F : 0.06F);
    }

    private static HudCards.FlagLine flagLine(Canvas canvas, HudCards.Flag flag, float f, float g) {
        float h = f + 12.0F;
        float i = h + canvas.textWidth("inter-sb", 13.5F, flag.check()) + 6.0F;
        String string8;
        if (flag.vl().isEmpty()) {
            string8 = "";
        } else {
            String string6 = String.valueOf(flag.vl());
            string8 = "×" + string6;
        }

        String string = string8;
        float j = string.isEmpty() ? i : i + canvas.textWidth("inter-med", 11.0F, string) + 5.0F;
        String string1 = flag.setback() && flag.alert() ? "· setback" : "";
        float k = flag.alert() ? j + canvas.textWidth("inter-med", 11.0F, "· setback") : j - 6.0F;
        float l = f + g - 12.0F - k - 14.0F;
        String string2 =
                l > 24.0F && !flag.verbose().isEmpty()
                        ? ellipsize(canvas, "inter-med", 11.0F, flag.verbose(), l)
                        : "";
        float m = f + g - 12.0F;
        float n = f + 12.0F;
        String string3 = "";
        String string4 = "";
        float o = n;
        String string5;
        float p;
        if (flag.known()) {
            string3 = "Likely ";
            o = n + canvas.textWidth("inter-med", 11.5F, string3);
            string4 = ellipsize(canvas, "inter-sb", 11.5F, flag.lead(), (m - o) * 0.6F);
            p = o + canvas.textWidth("inter-sb", 11.5F, string4);
            if (flag.why().isEmpty()) {
                string8 = "";
            } else {
                String string9 = "inter-med";
                String string7 = String.valueOf(flag.why());
                string8 = ellipsize(canvas, string9, 11.5F, " · " + string7, m - p);
            }

            string5 = string8;
        } else {
            p = n;
            string5 = ellipsize(canvas, "inter-med", 11.5F, flag.why(), m - n);
        }

        return new HudCards.FlagLine(
                flag.check(), h, string, i, string1, j, string2, string3, string4, o, string5, p);
    }

    private static float smooth01(float f) {
        f = clamp(f, 0.0F, 1.0F);
        return f * f * f * (f * (f * 6.0F - 15.0F) + 10.0F);
    }

    private static void fade(
            Canvas canvas,
            String string,
            float f,
            int i,
            int j,
            String string1,
            float g,
            String string2,
            float h,
            float k,
            float l,
            float m,
            boolean bl) {
        if (string1.equals(string2)) {
            if (!string2.isEmpty()) {
                canvas.text(string, f, g + (h - g) * l, k, i | 64, a(j, m), string2);
            }
        } else {
            float n = bl && string2.isEmpty() ? 1.0F - l : 1.0F - smooth01(l / 0.55F);
            float o = bl && string1.isEmpty() ? l : smooth01((l - 0.45F) / 0.55F);
            if (!string1.isEmpty() && n > 0.002F) {
                canvas.text(string, f, g, k - 3.0F * l, i | 64, a(j, n * m), string1);
            }

            if (!string2.isEmpty() && o > 0.002F) {
                canvas.text(string, f, h, k + 3.0F * (1.0F - l), i | 64, a(j, o * m), string2);
            }
        }
    }

    static String ellipsize(Canvas canvas, String string, float f, String string1, float g) {
        if (string1 == null) {
            return "";
        }

        if (g <= 0.0F) {
            return "";
        }

        if (canvas.textWidth(string, f, string1) <= g) {
            return string1;
        }

        String string2 = "…";

        int i;
        for (i = string1.length(); i > 1; i--) {
            String string8 = string1.substring(0, i);
            String string4 = String.valueOf(string2);
            String string3 = String.valueOf(string8);
            if (!(canvas.textWidth(string, f, string3 + string4) > g)) {
                break;
            }
        }

        String string7 = string1.substring(0, i);
        String string6 = String.valueOf(string2);
        String string5 = String.valueOf(string7);
        return string5 + string6;
    }

    private static final class ArmorLayout {
        float ringR;
        float cell;
        float labelW;
        float top;
        float w;
        float h;
        boolean ring;
        boolean label;
        int enchRows;
    }

    public static final class ArmorOpts extends HudCards.Pieces {
        public boolean showCount = true;
        public String durability = "Percent";
        public String position = "Bottom";
        public boolean blinkLow = false;
        public float lowAt = 0.2F;
        public boolean enchants = false;
        public String barColor = "Auto";
        public String textColor = "Text";
        public float iconSize = 18.0F;
        public float spacing = 6.0F;
        public float padding = 12.0F;
        public float textSize = 9.5F;
        public float ringWidth = 2.0F;

    }

    public record Bind(String name, String key, boolean on, String mode, float onAmt) {
        public Bind(String string, String string1, boolean bl, String string2) {
            this(string, string1, bl, string2, bl ? 1.0F : 0.0F);
        }
    }

    private static final class BindLayout {
        float w;
        float h;
        float titleH;
        float rowsTop;
        float rowH;
        float keyBoxH;
        float keyPadX;
        float indSize;
        float indW;
        float keyColW;
        float nameColW;
        float modeSz;
        float gap;
        float titleW;
        float[] keyW;
        float[] nameW;
        float[] rowW;
        String[] keyLabel;
        boolean title;
        boolean boxed;
    }

    public static final class BindOpts extends HudCards.Pieces {
        public boolean title = true;
        public String titleText = "Keybinds";
        public String titleAlign = "Left";
        public String titleColor = "Text";
        public boolean titleSeparator = true;
        public String indicator = "Dot";
        public boolean indicatorRight = false;
        public boolean showWhenOff = true;
        public int onRgb = -1;
        public int offRgb = -1;
        public String enabledStyle = "Brighten";
        public float disabledOpacity = 1.0F;
        public String keyStyle = "Keycap";
        public String keyColor = "Text";
        public int keyCustomRgb = 8037111;
        public boolean keyLeft = false;
        public boolean keyUniform = false;
        public boolean dimKeys = true;
        public float nameSize = 11.5F;
        public float keySize = 10.0F;
        public float titleSize = 12.0F;
        public String nameFont = "inter-med";
        public float rowHeight = 22.0F;
        public float rowGap = 0.0F;
        public float padding = 12.0F;
        public float columnGap = 12.0F;
        public float minWidth = 150.0F;
        public String rowBackground = "None";
        public float rowRadius = 5.0F;
        public float rowOpacity = 0.12F;

    }

    public record Colors(
            int accent,
            int accent2,
            int text,
            int muted,
            int surface,
            int good,
            int bad,
            int warn) {}

    public record Effect(
            String name,
            int level,
            String time,
            float frac,
            int rgb,
            boolean good,
            boolean ending,
            HudCards.Picture icon) {}

    public static final class EffectOpts extends HudCards.Pieces {
        public boolean icons = true;
        public boolean showLevel = true;
        public boolean roman = true;
        public boolean bar = true;
        public boolean blink = true;
        public boolean typeTint = false;
        public String nameColor = "Text";
        public String timeColor = "Secondary";
        public String barColor = "Effect Color";
        public float minWidth = 176.0F;
        public float rowHeight = 36.0F;
        public float iconSize = 18.0F;
        public float textSize = 12.0F;
        public float padding = 12.0F;

    }

    public record Flag(
            String check,
            String vl,
            String verbose,
            String lead,
            String why,
            boolean known,
            boolean alert,
            boolean setback,
            byte[] cells,
            int hit,
            long start) {}

    private record FlagLine(
            String title,
            float titleX,
            String count,
            float countX,
            String tag,
            float tagX,
            String verbose,
            String prefix,
            String lead,
            float leadX,
            String rest,
            float restX) {}

    public record Info(String brand, List<String[]> stats) {}

    public static final class InfoOpts extends HudCards.Pieces {
        public boolean labels = true;
        public boolean separators = true;
        public String labelColor = "Secondary";
        public String valueColor = "Text";
        public String brandColor = "Text";
        public float textSize = 12.0F;
        public float height = 30.0F;
        public float padding = 12.0F;
        public float gap = 12.0F;

    }

    public record Note(String title, String subtitle, boolean positive, float remaining) {}

    public static final class NoteOpts {
        public int onRgb = -1;
        public int offRgb = -1;
        public boolean wash = false;
    }

    public interface Panel {
        void paint(float f, float g, float h, float i, float j, float k);
    }

    public interface Picture {
        void draw(float f, float g, float h, float i);
    }

    public static class Pieces {
        public boolean split = false;
        public float gap = 4.0F;
        public boolean fit = true;
        public boolean alignRight = false;
    }

    public record Slot(
            HudCards.Picture item,
            float durability,
            boolean damageable,
            String count,
            String number,
            List<String> enchants,
            String key) {
        public Slot(HudCards.Picture picture, float f, boolean bl, String string) {
            this(picture, f, bl, string, null, List.of(), null);
        }
    }

    public record Target(
            String name,
            float hp,
            float maxHp,
            float absorb,
            float shown,
            float ghost,
            float dist,
            int armor,
            String held,
            float selfHp,
            float hurt,
            HudCards.Picture head) {}

    public static final class TargetOpts {
        public boolean head = true;
        public float headRound = 0.24F;
        public boolean health = true;
        public boolean distance = true;
        public boolean gear = true;
        public boolean accentName = false;
        public String barMode = "Health Color";
        public int customRgb = 3921530;
        public float barHeight = 5.0F;
        public String healthText = "Number";
        public float width = 236.0F;

    }
}
