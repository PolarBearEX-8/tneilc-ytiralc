package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.visual.DynamicIsland;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

public final class DynamicIslandHud {
    private static final DateTimeFormatter H12 =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter H24 =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final long TOGGLE_NS = 1800000000L;
    private static final long EXPAND_NS = 5000000000L;
    private static final long CONTROL_NS = 3000000000L;
    private static final float[] BTN = new float[12];
    private static boolean btnLive;
    private static float lastCh = 1.0F;
    private static boolean animating;
    private static int lastSig;
    private static long timeSec = -1L;
    private static String timeStr12 = "";
    private static String timeStr24 = "";
    private static float curW;
    private static float curH;
    private static float velW;
    private static float velH;
    private static float alpha;
    private static long lastNs;
    private static String contentKey = "";
    private static float contentT;
    private static String songKey = "";
    private static long songChangedAt = -4611686018427387904L;
    private static final float ISL_INSET = 6.0F;
    private static final float ISL_ART = 36.0F;
    private static final float ISL_RING = 25.0F;
    private static final float EQ_W = 16.1F;
    private static float clockSz = 12.0F;
    private static float clockExtraSz = 10.5F;
    private static float clockGap = 12.0F;
    private static float infoTimeSz = 11.0F;
    private static float infoExtraSz = 10.0F;
    private static float islTextW;
    private static String islArtist = "";
    private static final float INFO_GAP = 8.0F;
    private static final float ART_INSET = 8.0F;
    private static final float ART_SIZE = 58.0F;
    private static final float[] PIV = new float[] {0.0F, 0.0F, 1.0F};

    private DynamicIslandHud() {}

    public static boolean wantsFrame(long l) {
        return animating && DynamicIsland.active() && l >= 11000000L;
    }

    public static int signature() {
        return DynamicIsland.active() ? lastSig : 0;
    }

    private static String clock(boolean bl) {
        long l = System.currentTimeMillis() / 1000L;
        if (l != timeSec) {
            timeSec = l;
            LocalTime localTime = LocalTime.now();
            timeStr12 = localTime.format(H12);
            timeStr24 = localTime.format(H24);
        }

        return bl ? timeStr24 : timeStr12;
    }

    public static void onContextDestroyed() {}

    public static void draw(long l, Minecraft minecraft, float f, float g) {
        DynamicIsland dynamicIsland = DynamicIsland.INSTANCE;
        if (dynamicIsland != null && dynamicIsland.isEnabled()) {
            long m = System.nanoTime();
            lastCh = g;
            btnLive = false;
            float h =
                    lastNs == 0L
                            ? 0.016666668F
                            : Math.max(0.0F, Math.min(0.05F, (float) (m - lastNs) / 1.0E9F));
            lastNs = m;
            boolean bl = HudLayout.isEditing();
            MediaBridge.Snapshot snapshot = dynamicIsland.showMusic() ? MediaBridge.get() : null;
            boolean bl1 =
                    snapshot != null
                            && snapshot.active
                            && snapshot.title != null
                            && !snapshot.title.isBlank();
            String string13;
            if (bl1) {
                string13 = snapshot.title;
                String string7 = String.valueOf(snapshot.artist == null ? "" : snapshot.artist);
                String string6 = String.valueOf(string13);
                string13 = string6 + "\u0000" + string7;
            } else {
                string13 = "";
            }

            String string = string13;
            if (!string.equals(songKey)) {
                if (!string.isEmpty()) {
                    songChangedAt = m;
                }

                songKey = string;
            }

            DynamicIsland.Toggle toggle = DynamicIsland.lastToggle();
            boolean bl2 = toggle != null && m - toggle.atNanos() < 1800000000L;
            String string1 = dynamicIsland.expandMusic();
            boolean bl3 =
                    bl1
                            && ("Always".equals(string1)
                                    || "On Song Change".equals(string1) && m - songChangedAt < 5000000000L
                                    || m - DynamicIsland.controlAt < 3000000000L
                                    || cursorFree(minecraft));
            List<String> list = extras(dynamicIsland, minecraft);
            DynamicIslandHud.Mode mode;
            if (bl2) {
                mode = DynamicIslandHud.Mode.TOGGLE;
            } else if (bl3) {
                mode = DynamicIslandHud.Mode.EXPANDED;
            } else if (bl1) {
                mode = DynamicIslandHud.Mode.MUSIC;
            } else if (!dynamicIsland.showTime() && list.isEmpty() && !bl) {
                mode = DynamicIslandHud.Mode.HIDDEN;
            } else {
                mode = DynamicIslandHud.Mode.CLOCK;
            }

            boolean bl4 = HudStyle.islands();
            boolean bl5 = !bl4 && !"HUD Style".equals(dynamicIsland.color());
            clockSz = bl4 ? 14.5F : 12.0F;
            clockExtraSz = bl4 ? 12.5F : 10.5F;
            clockGap = bl4 ? 14.0F : 12.0F;
            infoTimeSz = !bl4 ? 11.0F : (mode == DynamicIslandHud.Mode.EXPANDED ? 13.0F : 15.5F);
            infoExtraSz = !bl4 ? 10.0F : 11.5F;
            int i = bl5 ? HudStyle.textOr(16777215) : HudStyle.text();
            int j = bl5 ? HudStyle.mutedOr(10263718) : HudStyle.muted();
            int k = HudStyle.accent();
            String string2 =
                    !dynamicIsland.showTime() && !list.isEmpty()
                            ? null
                            : clock(dynamicIsland.clock24());
            lastSig = Objects.hash(mode, string2, list);
            String string3 = "";
            String string4 = dynamicIsland.showTime() ? string2 : null;
            float p = infoWidth(l, string4, list);
            float n;
            float o;
            switch (mode) {
                case CLOCK:
                    n = Math.max(84.0F, clockWidth(l, string2, list) + 28.0F);
                    o = bl4 ? 34.0F : 26.0F;
                    if (bl4) {
                        n += 6.0F;
                    }
                    break;
                case MUSIC:
                    if (bl4) {
                        string3 =
                                HudStyle.ellipsize(
                                        l, HudStyle.fontMedium(), 13.0F, snapshot.title, 150.0F);
                        islArtist =
                                HudStyle.ellipsize(
                                        l,
                                        HudStyle.fontRegular(),
                                        11.5F,
                                        artistOf(snapshot),
                                        150.0F);
                        islTextW =
                                Math.max(
                                        60.0F,
                                        Math.max(
                                                HudStyle.textWidth(
                                                        l,
                                                        HudStyle.fontMedium(),
                                                        13.0F,
                                                        0.0F,
                                                        string3),
                                                HudStyle.textWidth(
                                                        l,
                                                        HudStyle.fontRegular(),
                                                        11.5F,
                                                        0.0F,
                                                        islArtist)));
                        n =
                                52.0F
                                        + islTextW
                                        + (p > 0.0F ? 20.0F + p : 0.0F)
                                        + 14.0F
                                        + 16.1F
                                        + 11.0F
                                        + 25.0F
                                        + 11.0F;
                        o = 48.0F;
                    } else {
                        string3 =
                                HudStyle.ellipsize(
                                        l,
                                        HudStyle.fontBold(),
                                        11.5F,
                                        snapshot.title,
                                        p > 0.0F ? 110.0F : 130.0F);
                        float z = HudStyle.textWidth(l, HudStyle.fontBold(), 11.5F, 0.0F, string3);
                        n =
                                Math.max(
                                        150.0F,
                                        34.0F
                                                + z
                                                + 12.0F
                                                + (p > 0.0F ? 21.0F + p + 12.0F : 0.0F)
                                                + 16.0F
                                                + 12.0F);
                        o = 30.0F;
                    }
                    break;
                case EXPANDED:
                    n = Math.max(320.0F, 230.0F + p);
                    o = 122.0F;
                    break;
                case TOGGLE:
                    float q =
                            HudStyle.textWidth(l, HudStyle.fontBold(), 12.0F, 0.0F, toggle.name());
                    n = Math.max(170.0F, 30.0F + q + 16.0F + 28.0F + 12.0F);
                    o = bl4 ? 34.0F : 32.0F;
                    break;
                default:
                    n = Math.max(40.0F, curW * 0.6F);
                    o = 12.0F;
            }

            boolean bl6 = mode != DynamicIslandHud.Mode.HIDDEN;
            if (alpha < 0.02F && bl6) {
                curW = n * 0.45F;
                curH = o * 0.6F;
                velH = 0.0F;
                velW = 0.0F;
            }

            alpha = alpha + ((bl6 ? 1.0F : 0.0F) - alpha) * (1.0F - (float) Math.exp(-h * 12.0F));
            if (alpha < 0.01F && !bl6) {
                animating = false;
            } else {
                spring(n, o, h);
                string13 = String.valueOf(mode);
                String string14;
                if (mode == DynamicIslandHud.Mode.TOGGLE) {
                    String string9 = String.valueOf(toggle.on());
                    String string8 = String.valueOf(toggle.name());
                    string14 = ":" + string8 + string9;
                } else if (mode == DynamicIslandHud.Mode.CLOCK) {
                    string14 = "";
                } else {
                    String string10 = String.valueOf(songKey);
                    string14 = ":" + string10;
                }

                String string12 = String.valueOf(string14);
                String string11 = String.valueOf(string13);
                String string5 = string11 + string12;
                if (!string5.equals(contentKey)) {
                    contentKey = string5;
                    contentT = 0.0F;
                }

                contentT += h;
                float r = alpha * smooth((contentT - 0.06F) / 0.2F);
                animating =
                        curW != n
                                || curH != o
                                || Math.abs(alpha - (bl6 ? 1.0F : 0.0F)) > 0.005F
                                || contentT < 0.3F
                                || mode == DynamicIslandHud.Mode.MUSIC && snapshot.playing
                                || mode == DynamicIslandHud.Mode.EXPANDED
                                || mode == DynamicIslandHud.Mode.TOGGLE
                                || cursorFree(minecraft);
                float s = Math.max(10.0F, curW);
                float t = Math.max(8.0F, curH);
                float u = f * dynamicIsland.centerX();
                float v = dynamicIsland.offsetY();
                float w = u - s * 0.5F;
                w = Math.max(0.0F, Math.min(f - s, w));
                u = w + s * 0.5F;
                float x = Math.min(t * 0.5F, 26.0F);
                HudStyle.pivot(l, f * dynamicIsland.centerX(), dynamicIsland.offsetY());
                PIV[0] = f * dynamicIsland.centerX();
                PIV[1] = dynamicIsland.offsetY();
                PIV[2] = HudStyle.elementScale();
                HudStyle.report("Dynamic Island", w, v, s, t);
                if (bl5) {
                    ClarityDraw.fillRRect(
                            l, w, v, s, t, x, HudStyle.argb(0, dynamicIsland.bgOpacity() * alpha));
                    ClarityDraw.strokeRRect(
                            l, w, v, s, t, x, 1.0F, HudStyle.argb(16777215, 0.07F * alpha));
                } else {
                    HudStyle.panel(l, w, v, s, t, x, alpha);
                }

                if (!(r <= 0.01F)) {
                    float y = u - n * 0.5F;
                    double d = m / 1.0E9;
                    NanoVG.nvgSave(l);
                    NanoVG.nvgIntersectScissor(l, w, v, s, t);
                    switch (mode) {
                        case CLOCK:
                            drawClock(l, y, v, n, o, string2, list, i, j, r);
                            break;
                        case MUSIC:
                            if (bl4) {
                                drawIslandsMusic(
                                        l, snapshot, y, v, n, o, string3, string4, list, p, i, j, k,
                                        r, d);
                            } else {
                                drawCompactMusic(
                                        l, snapshot, y, v, n, o, string3, string4, list, p, i, j, k,
                                        r, d);
                            }
                            break;
                        case EXPANDED:
                            drawExpanded(
                                    l, minecraft, snapshot, y, v, n, o, string4, list, p, i, j, k,
                                    r, d, m);
                            break;
                        case TOGGLE:
                            drawToggle(l, toggle, y, v, n, o, i, r, m);
                    }

                    NanoVG.nvgRestore(l);
                }
            }
        } else {
            alpha = 0.0F;
            curH = 0.0F;
            curW = 0.0F;
            lastNs = 0L;
            animating = false;
        }
    }

    private static String artistOf(MediaBridge.Snapshot snapshot) {
        return snapshot.artist != null && !snapshot.artist.isBlank()
                ? snapshot.artist
                : (snapshot.app == null ? "" : snapshot.app);
    }

    private static void drawIslandsMusic(
            long l,
            MediaBridge.Snapshot snapshot,
            float f,
            float g,
            float h,
            float i,
            String string,
            String string1,
            List<String> list,
            float j,
            int k,
            int m,
            int n,
            float o,
            double d) {
        float p = snapshot.playing ? 1.0F : 0.6F;
        float q = g + i * 0.5F;
        art(l, snapshot, f + 6.0F, g + 6.0F, 36.0F, 18.0F, n, o * p);
        float r = f + 6.0F + 36.0F + 10.0F;
        boolean bl = !islArtist.isEmpty();
        HudStyle.drawText(
                l,
                HudStyle.fontMedium(),
                13.0F,
                0.0F,
                HudStyle.argb(k, o * (0.55F + 0.45F * p)),
                17,
                r,
                q + (bl ? -7.0F : 0.0F) + 0.5F,
                string);
        if (bl) {
            HudStyle.drawText(
                    l,
                    HudStyle.fontRegular(),
                    11.5F,
                    0.0F,
                    HudStyle.argb(m, o),
                    17,
                    r,
                    q + 8.0F,
                    islArtist);
        }

        if (j > 0.0F) {
            drawInfo(l, r + islTextW + 20.0F, q + 0.5F, string1, list, k, m, o);
        }

        float s = f + h - 11.0F - 25.0F;
        equalizer(l, s - 11.0F - 16.1F, q, 15.0F, n, o, snapshot.playing, d);
        IslandsHud.ring(
                l,
                s + 12.5F,
                q,
                11.0F,
                3.0F,
                snapshot.durSec > 0.0 ? (float) (snapshot.position() / snapshot.durSec) : 0.0F,
                n,
                o * p);
    }

    private static void spring(float f, float g, float h) {
        float i = 240.0F;
        float j = 2.0F * (float) Math.sqrt(240.0) * 0.7F;
        int k = Math.max(1, (int) Math.ceil(h / 0.006F));
        float l = h / k;

        for (int m = 0; m < k; m++) {
            velW = velW + (240.0F * (f - curW) - j * velW) * l;
            velH = velH + (240.0F * (g - curH) - j * velH) * l;
            curW = curW + velW * l;
            curH = curH + velH * l;
        }

        if (Math.abs(f - curW) < 0.05F && Math.abs(velW) < 0.05F) {
            curW = f;
            velW = 0.0F;
        }

        if (Math.abs(g - curH) < 0.05F && Math.abs(velH) < 0.05F) {
            curH = g;
            velH = 0.0F;
        }
    }

    private static float smooth(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * (3.0F - 2.0F * f);
    }

    private static List<String> extras(DynamicIsland dynamicIsland, Minecraft minecraft) {
        ArrayList<String> arrayList = new ArrayList<>(2);
        String string = dynamicIsland.extraInfo();
        if (string.contains("FPS")) {
            String string1 = String.valueOf(minecraft.getFps());
            arrayList.add(string1 + " fps");
        }

        if (string.contains("Ping")) {
            String string2 = String.valueOf(HudElements.ping(minecraft));
            arrayList.add(string2 + " ms");
        }

        return arrayList;
    }

    private static float clockWidth(long l, String string, List<String> list) {
        float f = 0.0F;
        int i = 0;
        if (string != null) {
            f += HudStyle.textWidth(l, HudStyle.fontBold(), clockSz, 0.0F, string);
            i++;
        }

        for (String string1 : (Iterable<String>) list) {
            f += slot(l, HudStyle.fontMedium(), clockExtraSz, string1);
            i++;
        }

        return f + Math.max(0, i - 1) * clockGap;
    }

    private static void drawClock(
            long l,
            float f,
            float g,
            float h,
            float i,
            String string,
            List<String> list,
            int j,
            int k,
            float m) {
        float n = g + i * 0.5F + 0.5F;
        ArrayList<String> arrayList = new ArrayList<>();
        if (list.size() == 2 && string != null) {
            arrayList.add((String) list.get(0));
            arrayList.add(string);
            arrayList.add((String) list.get(1));
        } else {
            if (string != null) {
                arrayList.add(string);
            }

            arrayList.addAll(list);
        }

        float o = f + (h - clockWidth(l, string, list)) * 0.5F;

        for (String string1 : (Iterable<String>) arrayList) {
            boolean bl = string1.equals(string);
            String string2 = bl ? HudStyle.fontBold() : HudStyle.fontMedium();
            float p = bl ? clockSz : clockExtraSz;
            float q =
                    bl
                            ? HudStyle.textWidth(l, string2, p, 0.0F, string1)
                            : slot(l, string2, p, string1);
            boolean bl1 =
                    !bl && string != null && arrayList.indexOf(string1) < arrayList.indexOf(string);
            HudStyle.drawText(
                    l,
                    string2,
                    p,
                    0.0F,
                    HudStyle.argb(bl ? j : k, m),
                    (bl1 ? 4 : 1) | 16,
                    bl1 ? o + q : o,
                    n,
                    string1);
            o += q + clockGap;
        }
    }

    private static float slot(long l, String string, float f, String string1) {
        String string2 = string1.replaceAll("\\d", "0");
        int i = string2.length() - string2.replace("0", "").length();
        if (i > 0 && i < 3) {
            String string5 = "0".repeat(3 - i);
            String string4 = String.valueOf(string2);
            String string3 = String.valueOf(string5);
            string2 = string3 + string4;
        }

        return Math.max(
                HudStyle.textWidth(l, string, f, 0.0F, string1),
                HudStyle.textWidth(l, string, f, 0.0F, string2));
    }

    private static float infoWidth(long l, String string, List<String> list) {
        float f = 0.0F;
        int i = 0;
        if (string != null) {
            f += HudStyle.textWidth(l, HudStyle.fontBold(), infoTimeSz, 0.0F, string);
            i++;
        }

        for (String string1 : (Iterable<String>) list) {
            f += slot(l, HudStyle.fontMedium(), infoExtraSz, string1);
            i++;
        }

        return i == 0 ? 0.0F : f + (i - 1) * 8.0F;
    }

    private static void drawInfo(
            long l, float f, float g, String string, List<String> list, int i, int j, float h) {
        if (string != null) {
            HudStyle.drawText(
                    l,
                    HudStyle.fontBold(),
                    infoTimeSz,
                    0.0F,
                    HudStyle.argb(i, h),
                    17,
                    f,
                    g,
                    string);
            f += HudStyle.textWidth(l, HudStyle.fontBold(), infoTimeSz, 0.0F, string) + 8.0F;
        }

        for (String string1 : (Iterable<String>) list) {
            float k = slot(l, HudStyle.fontMedium(), infoExtraSz, string1);
            HudStyle.drawText(
                    l,
                    HudStyle.fontMedium(),
                    infoExtraSz,
                    0.0F,
                    HudStyle.argb(j, h),
                    20,
                    f + k,
                    g,
                    string1);
            f += k + 8.0F;
        }
    }

    static void art(
            long l,
            MediaBridge.Snapshot snapshot,
            float f,
            float g,
            float h,
            float i,
            int j,
            float k) {
        if (!MediaArt.draw(l, snapshot, f, g, h, i, k)) {
            ClarityDraw.fillRRect(l, f, g, h, h, i, HudStyle.argb(j, 0.35F * k));
            float m = h * 0.32F;
            ClarityDraw.fillRRect(
                    l,
                    f + (h - m) * 0.5F,
                    g + (h - m) * 0.5F,
                    m,
                    m,
                    m * 0.5F,
                    HudStyle.argb(16777215, 0.85F * k));
        }
    }

    private static void equalizer(
            long l, float f, float g, float h, int i, float j, boolean bl, double d) {
        float k = 2.6F;
        float m = 1.9F;

        for (int n = 0; n < 4; n++) {
            float o =
                    bl
                            ? 0.28F
                                    + 0.72F
                                            * Math.abs(
                                                    (float)
                                                            Math.sin(
                                                                    d * (4.3 + n * 1.37) + n * 0.9))
                                            * (0.75F + 0.25F * (float) Math.sin(d * 1.7 + n))
                            : 0.22F;
            float p = Math.max(k, h * o);
            int q = HudStyle.mix(i, ThemeColors.getAccent2Rgb(), n / 3.0F * 0.6F);
            ClarityDraw.fillRRect(
                    l,
                    f + n * (k + m),
                    g - p * 0.5F,
                    k,
                    p,
                    k * 0.5F,
                    HudStyle.argb(q, j * (bl ? 1.0F : 0.6F)));
        }
    }

    private static void drawCompactMusic(
            long l,
            MediaBridge.Snapshot snapshot,
            float f,
            float g,
            float h,
            float i,
            String string,
            String string1,
            List<String> list,
            float j,
            int k,
            int m,
            int n,
            float o,
            double d) {
        float p = 20.0F;
        float q = f + 5.0F;
        float r = g + (i - p) * 0.5F;
        float s = snapshot.playing ? 1.0F : 0.6F;
        float t = q - f;
        art(
                l,
                snapshot,
                q,
                r,
                p,
                Math.max(2.0F, Math.min(p * 0.5F, Math.min(i * 0.5F, 26.0F) - t)),
                n,
                o * s);
        float u = q + p + 9.0F;
        float v = g + i * 0.5F + 0.5F;
        HudStyle.drawText(
                l,
                HudStyle.fontBold(),
                11.5F,
                0.0F,
                HudStyle.argb(k, o * (0.55F + 0.45F * s)),
                17,
                u,
                v,
                string);
        float w = f + h - 12.0F - 14.5F;
        equalizer(l, w, v, 13.0F, n, o, snapshot.playing, d);
        if (j > 0.0F) {
            float x = w - 12.0F - j;
            ClarityDraw.fillRRect(
                    l, x - 10.0F - 1.0F, v - 6.0F, 1.0F, 12.0F, 0.5F, HudStyle.argb(m, 0.35F * o));
            drawInfo(l, x, v, string1, list, k, m, o);
        }
    }

    private static void drawExpanded(
            long l,
            Minecraft minecraft,
            MediaBridge.Snapshot snapshot,
            float f,
            float g,
            float h,
            float i,
            String string,
            List<String> list,
            float j,
            int k,
            int m,
            int n,
            float o,
            double d,
            long p) {
        float q = 12.0F;
        float r = 52.0F;
        float s = snapshot.playing ? 1.0F : 0.7F;
        art(l, snapshot, f + 8.0F, g + 8.0F, 58.0F, Math.min(i * 0.5F, 26.0F) - 8.0F, n, o * s);
        float t = f + 8.0F + 58.0F + 12.0F;
        float u = f + h - 12.0F - 24.0F;
        String string1 = HudStyle.ellipsize(l, HudStyle.fontBold(), 13.5F, snapshot.title, u - t);
        String string2 =
                snapshot.artist != null && !snapshot.artist.isBlank()
                        ? snapshot.artist
                        : (snapshot.app == null ? "" : snapshot.app);
        float v = j > 0.0F ? f + h - 12.0F - j - 10.0F : u;
        if (j > 0.0F) {
            drawInfo(l, f + h - 12.0F - j, g + 12.0F + 34.0F, string, list, k, m, o);
        }

        string2 = HudStyle.ellipsize(l, HudStyle.fontMedium(), 11.5F, string2, v - t);
        HudStyle.drawText(
                l,
                HudStyle.fontBold(),
                13.5F,
                0.0F,
                HudStyle.argb(k, o),
                17,
                t,
                g + 12.0F + 15.0F,
                string1);
        HudStyle.drawText(
                l,
                HudStyle.fontMedium(),
                11.5F,
                0.0F,
                HudStyle.argb(m, o),
                17,
                t,
                g + 12.0F + 34.0F,
                string2);
        equalizer(l, f + h - 12.0F - 14.5F, g + 12.0F + 16.0F, 16.0F, n, o, snapshot.playing, d);
        float w = g + 12.0F + 52.0F + 12.0F;
        String string3 = fmt(snapshot.position());
        String string6;
        if (snapshot.durSec > 0.0) {
            String string5 = String.valueOf(fmt(snapshot.remaining()));
            string6 = "-" + string5;
        } else {
            string6 = "--:--";
        }

        String string4 = string6;
        HudStyle.drawText(
                l,
                HudStyle.fontMedium(),
                9.5F,
                0.0F,
                HudStyle.argb(m, o),
                17,
                f + 12.0F,
                w,
                string3);
        HudStyle.drawText(
                l,
                HudStyle.fontMedium(),
                9.5F,
                0.0F,
                HudStyle.argb(m, o),
                20,
                f + h - 12.0F,
                w,
                string4);
        float x = f + 12.0F + 38.0F;
        float y = h - 24.0F - 76.0F;
        float z = 4.0F;
        float ba =
                snapshot.durSec > 0.0
                        ? (float)
                                Math.max(0.0, Math.min(1.0, snapshot.position() / snapshot.durSec))
                        : 0.0F;
        ClarityDraw.fillRRect(l, x, w - z * 0.5F, y, z, z * 0.5F, HudStyle.argb(k, 0.18F * o));
        if (ba > 0.0F) {
            ClarityDraw.fillRRect(
                    l,
                    x,
                    w - z * 0.5F,
                    Math.max(z, y * ba),
                    z,
                    z * 0.5F,
                    HudStyle.argb(k, 0.9F * o * s));
        }

        float bb = w + 26.0F;
        float bc = f + h * 0.5F;
        float[] bd = cursorFree(minecraft) ? mouse(minecraft) : null;

        for (int be = 0; be < 3; be++) {
            float bf = bc + (be - 1) * 46.0F;
            float bg = be == 1 ? 36.0F : 32.0F;
            float bh = 28.0F;
            float bi = bf - bg * 0.5F;
            float bj = bb - bh * 0.5F;
            BTN[be * 4] = bi;
            BTN[be * 4 + 1] = bj;
            BTN[be * 4 + 2] = bg;
            BTN[be * 4 + 3] = bh;
            boolean bl =
                    bd != null
                            && bd[0] >= bi
                            && bd[0] <= bi + bg
                            && bd[1] >= bj
                            && bd[1] <= bj + bh;
            long bk = p - DynamicIsland.controlAt;
            float bm =
                    DynamicIsland.lastControl == be && bk >= 0L && bk < 260000000L
                            ? 1.0F - (float) bk / 2.6E8F
                            : 0.0F;
            float bn = Math.max(bl ? 0.12F : 0.0F, 0.22F * bm);
            if (bn > 0.003F) {
                ClarityDraw.fillRRect(l, bi, bj, bg, bh, bh * 0.5F, HudStyle.argb(k, bn * o));
            }

            float bo = 1.0F - 0.12F * bm;
            int bp = HudStyle.argb(k, (bl ? 1.0F : 0.88F) * o);
            switch (be) {
                case 0:
                    skipIcon(l, bf, bb, 11.0F * bo, false, bp);
                    break;
                case 2:
                    skipIcon(l, bf, bb, 11.0F * bo, true, bp);
                    break;
                default:
                    if (snapshot.playing) {
                        pauseIcon(l, bf, bb, 14.0F * bo, bp);
                    } else {
                        playIcon(l, bf, bb, 14.0F * bo, bp);
                    }
            }
        }

        btnLive = o > 0.5F;
    }

    private static boolean cursorFree(Minecraft minecraft) {
        return minecraft != null && minecraft.gui.screen() instanceof ChatScreen;
    }

    private static float[] mouse(Minecraft minecraft) {
        double d = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double e = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        float f = lastCh / Math.max(1, minecraft.getWindow().getGuiScaledHeight());
        float g = (float) d * f;
        float h = (float) e * f;
        float i = Math.max(0.05F, PIV[2]);
        return new float[] {PIV[0] + (g - PIV[0]) / i, PIV[1] + (h - PIV[1]) / i};
    }

    public static boolean mouseClicked() {
        if (btnLive && DynamicIsland.active()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!cursorFree(minecraft)) {
                return false;
            }

            float[] f = mouse(minecraft);

            for (int i = 0; i < 3; i++) {
                float g = BTN[i * 4];
                float h = BTN[i * 4 + 1];
                float j = BTN[i * 4 + 2];
                float k = BTN[i * 4 + 3];
                if (f[0] >= g && f[0] <= g + j && f[1] >= h && f[1] <= h + k) {
                    DynamicIsland.control(i);
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private static void poly(long l, int i, float... f) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGColor nVGColor = NVGColor.malloc(memoryStack);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgMoveTo(l, f[0], f[1]);

            for (int b = 2; b + 1 < f.length; b += 2) {
                NanoVG.nvgLineTo(l, f[b], f[b + 1]);
            }

            NanoVG.nvgClosePath(l);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(i, nVGColor));
            NanoVG.nvgFill(l);
        }
    }

    private static void playIcon(long l, float f, float g, float h, int i) {
        poly(l, i, f - h * 0.32F, g - h * 0.5F, f - h * 0.32F, g + h * 0.5F, f + h * 0.5F, g);
    }

    private static void pauseIcon(long l, float f, float g, float h, int i) {
        float j = h * 0.28F;
        float k = j * 0.35F;
        ClarityDraw.fillRRect(l, f - h * 0.38F, g - h * 0.5F, j, h, k, i);
        ClarityDraw.fillRRect(l, f + h * 0.1F, g - h * 0.5F, j, h, k, i);
    }

    private static void skipIcon(long l, float f, float g, float h, boolean bl, int i) {
        float j = bl ? 1.0F : -1.0F;
        float k = h * 0.5F;
        float m = h * 0.48F;
        float n = f - j * h * 0.55F;
        poly(l, i, n, g - k, n, g + k, n + j * m, g);
        poly(l, i, n + j * m, g - k, n + j * m, g + k, n + j * m * 2.0F, g);
        float o = n + j * m * 2.0F;
        float p = h * 0.16F;
        ClarityDraw.fillRRect(l, bl ? o : o - p, g - k, p, h, p * 0.4F, i);
    }

    private static String fmt(double d) {
        int i = (int) Math.max(0.0, Math.floor(d));
        int j = i / 3600;
        int k = i % 3600 / 60;
        int l = i % 60;
        return j > 0
                ? String.format(Locale.ROOT, "%d:%02d:%02d", j, k, l)
                : String.format(Locale.ROOT, "%d:%02d", k, l);
    }

    private static void drawToggle(
            long l,
            DynamicIsland.Toggle toggle,
            float f,
            float g,
            float h,
            float i,
            int j,
            float k,
            long m) {
        int n = toggle.on() ? 3921530 : 16733296;
        float o = g + i * 0.5F;
        float p = 4.0F;
        float q = f + 12.0F + p;
        ClarityDraw.fillRRect(
                l,
                q - p * 2.0F,
                o - p * 2.0F,
                p * 4.0F,
                p * 4.0F,
                p * 2.0F,
                HudStyle.argb(n, 0.18F * k));
        ClarityDraw.fillRRect(l, q - p, o - p, p * 2.0F, p * 2.0F, p, HudStyle.argb(n, k));
        HudStyle.drawText(
                l,
                HudStyle.fontBold(),
                12.0F,
                0.0F,
                HudStyle.argb(j, k),
                17,
                f + 12.0F + p * 2.0F + 10.0F,
                o + 0.5F,
                toggle.name());
        float r = 28.0F;
        float s = 16.0F;
        float t = f + h - 12.0F - r;
        float u = o - s * 0.5F;
        float v = Math.min(1.0F, (float) (m - toggle.atNanos()) / 3.2E8F);
        v = 1.0F - (1.0F - v) * (1.0F - v) * (1.0F - v);
        float w = toggle.on() ? v : 1.0F - v;
        int x = HudStyle.mix(3816000, n, w);
        ClarityDraw.fillRRect(l, t, u, r, s, s * 0.5F, HudStyle.argb(x, k));
        float y = s - 4.0F;
        ClarityDraw.fillRRect(
                l, t + 2.0F + w * (r - s), u + 2.0F, y, y, y * 0.5F, HudStyle.argb(16777215, k));
    }

    private enum Mode {
        HIDDEN,
        CLOCK,
        MUSIC,
        EXPANDED,
        TOGGLE;

        private static DynamicIslandHud.Mode[] $values() {
            return new DynamicIslandHud.Mode[] {HIDDEN, CLOCK, MUSIC, EXPANDED, TOGGLE};
        }

    }
}
