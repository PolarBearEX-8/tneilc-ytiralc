package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.modules.visual.CustomScoreboard;
import org.lwjgl.nanovg.NanoVG;

public final class ScoreboardHud {
    public static final String ID = "Custom Scoreboard";
    private static float shownH = -1.0F;
    private static float shownW = -1.0F;
    private static float alpha = 0.0F;
    private static long lastNanos = 0L;
    private static float targetH = 0.0F;
    private static CustomScoreboard.Snapshot last;

    private ScoreboardHud() {}

    public static boolean wanted() {
        return CustomScoreboard.active() && (CustomScoreboard.current() != null || alpha > 0.003F);
    }

    public static boolean animating() {
        return !CustomScoreboard.active()
                ? false
                : alpha > 0.003F && alpha < 0.997F
                        || CustomScoreboard.current() != null && Math.abs(shownH - targetH) > 0.3F;
    }

    public static void draw(long l, float f, float g) {
        if (!CustomScoreboard.active()) {
            alpha = 0.0F;
        } else {
            CustomScoreboard.Snapshot snapshot = CustomScoreboard.current();
            long m = System.nanoTime();
            float h = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float) (m - lastNanos) / 1.0E9F);
            lastNanos = m;
            float i = 1.0F - (float) Math.exp(-h * 12.0F);
            alpha = alpha + ((snapshot != null ? 1.0F : 0.0F) - alpha) * i;
            if (snapshot != null) {
                last = snapshot;
            }

            snapshot = last;
            if (snapshot != null && !(alpha < 0.003F)) {
                String[] strings = McText.faces(HudStyle.fontFamily());
                float j = Math.max(6.0F, Math.min(18.0F, CustomScoreboard.num("Text Size", 9.0F)));
                float k = Math.max(2.0F, Math.min(20.0F, CustomScoreboard.num("Padding", 7.0F)));
                float n = j * Math.max(1.0F, Math.min(2.2F, CustomScoreboard.num("Line Spacing", 1.37F)));
                boolean bl = !CustomScoreboard.bool("Hide Numbers", true);
                boolean bl1 = CustomScoreboard.bool("Minecraft Shadow", false);
                String string = CustomScoreboard.str("Accent", "Line");
                if (HudStyle.islands()) {
                    string = "None";
                    k = Math.max(k, 13.0F);
                    n = Math.max(n, j * 1.6F);
                }

                float o = HudStyle.islands() ? 20.0F : HudStyle.radius();
                int p = HudStyle.accent();
                int q = HudStyle.text();
                String string1 = CustomScoreboard.str("Title Color", "Server");
                String string2 = CustomScoreboard.str("Score Color", "Server");
                float r = j * 1.08F;
                List list = McText.runs(snapshot.title(), q);
                if ("Accent".equals(string1)) {
                    list = recolor(list, p);
                } else if ("Text".equals(string1)) {
                    list = recolor(list, q);
                }

                float s =
                        McText.width(l, new String[] {strings[2], strings[2], strings[2]}, r, list);
                ArrayList<List<Object>> arrayList = new ArrayList<>();
                ArrayList<List<Object>> arrayList1 = new ArrayList<>();
                float t = s;

                for (CustomScoreboard.Row row : snapshot.rows()) {
                    List list1 = McText.runs(row.name(), q);
                    List list2 = bl ? McText.runs(row.score(), 16733525) : List.of();
                    if ("Accent".equals(string2)) {
                        list2 = recolor(list2, p);
                    } else if ("Secondary".equals(string2)) {
                        list2 = recolor(list2, HudStyle.muted());
                    }

                    arrayList.add(list1);
                    arrayList1.add(list2);
                    float u =
                            McText.width(l, strings, j, list1)
                                    + (bl ? McText.width(l, strings, j, list2) + 10.0F : 0.0F);
                    t = Math.max(t, u);
                }

                float be = r * (HudStyle.islands() ? 1.35F : 1.5F) + k * 0.6F;
                float bf = Math.max(t + k * 2.0F, CustomScoreboard.num("Min Width", 0.0F));
                float bg = be + snapshot.rows().size() * n + k * 0.9F;
                targetH = bg;
                if (shownH < 0.0F) {
                    shownH = bg;
                    shownW = bf;
                } else {
                    shownH = shownH + (bg - shownH) * i;
                    shownW = shownW + (bf - shownW) * i;
                }

                float bh = shownW;
                float bi = shownH;
                boolean bl2 = "Left".equals(CustomScoreboard.str("Side", "Right"));
                float v = CustomScoreboard.num("X Offset", 6.0F);
                float w = CustomScoreboard.num("Y Offset", 0.0F);
                float x = Math.round(bl2 ? v : f - bh - v);
                float y = Math.round(g / 2.0F - bi / 2.0F + w);
                HudStyle.pivot(l, bl2 ? v : f - v, g / 2.0F + w);
                HudStyle.report("Custom Scoreboard", x, y, bh, bi);
                float z = alpha;
                NanoVG.nvgSave(l);
                NanoVG.nvgIntersectScissor(l, x - 2.0F, y - 2.0F, bh + 4.0F, bi + 4.0F);
                HudStyle.panel(l, x, y, bh, bi, o, z);
                if ("Bar".equals(string)) {
                    NanoVG.nvgSave(l);
                    NanoVG.nvgIntersectScissor(l, x, y, bh, 2.5F);
                    ClarityDraw.fillRRect(l, x, y, bh, o * 2.0F + 3.0F, o, tintA(p, z));
                    NanoVG.nvgRestore(l);
                }

                boolean bl3 = CustomScoreboard.bool("Center Title", true);
                float ba = bl3 ? x + bh / 2.0F - s / 2.0F : x + k;
                McText.draw(
                        l,
                        new String[] {strings[2], strings[2], strings[2]},
                        r,
                        list,
                        ba,
                        y + k * 0.6F + r * 0.75F,
                        z,
                        bl1,
                        null);
                if ("Line".equals(string)) {
                    ClarityDraw.fillRRect(
                            l,
                            x + k,
                            y + be - 2.0F,
                            bh - k * 2.0F,
                            1.0F,
                            0.5F,
                            tintA(p, 0.75F * z));
                }

                float bb = y + be + n / 2.0F;

                for (int bc = 0; bc < arrayList.size() && !(bb + n / 2.0F > y + bi); bc++) {
                    McText.draw(l, strings, j, arrayList.get(bc), x + k, bb, z, bl1, null);
                    if (bl) {
                        float bd = McText.width(l, strings, j, arrayList1.get(bc));
                        McText.draw(
                                l,
                                strings,
                                j,
                                arrayList1.get(bc),
                                x + bh - k - bd,
                                bb,
                                z,
                                bl1,
                                null);
                    }

                    bb += n;
                }

                NanoVG.nvgRestore(l);
            }
        }
    }

    private static List recolor(List list, int i) {
        ArrayList arrayList = new ArrayList<>(list.size());

        for (McText.Run run : (Iterable<McText.Run>) list) {
            arrayList.add(
                    new McText.Run(
                            run.text(),
                            i,
                            run.bold(),
                            run.italic(),
                            run.underline(),
                            run.strike(),
                            run.obfuscated(),
                            run.style()));
        }

        return arrayList;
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
}
