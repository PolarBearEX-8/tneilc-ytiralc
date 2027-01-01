package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import dev.clarity.audio.BeatAnalyzer;
import dev.clarity.audio.VocalOnsets;
import dev.clarity.media.LyricAutoSync;
import dev.clarity.media.LyricClock;
import dev.clarity.media.LyricOffsets;
import dev.clarity.media.LyricsStore;
import dev.clarity.media.MediaBridge;
import dev.clarity.media.SpotifyApi;
import dev.clarity.modules.visual.Lyrics;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

public final class LyricsHud {
    private static float anim = 0.0F;
    private static String clockKey = "";
    private static double clock = 0.0;
    private static double dispY = Double.NaN;
    private static long lastFrameNs = 0L;
    private static int artImg = 0;
    private static int artVer = -1;
    private static int coverRgb = -1;
    private static int coverVer = -1;
    private static List<LyricsStore.Line> wrapFor;
    private static String wrapSig = "";
    private static String[][] rows;
    private static float[][] rowW;
    private static float[] blockH;
    private static float[] blockTop;
    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();
    private static final float[] B4 = new float[4];
    private static final double LEAD = 0.15;
    private static final LyricClock CLOCK = new LyricClock();
    private static final Map<String, Long> pendingStarts = new HashMap<>();
    private static int lastLocalSeq = -1;
    private static int lastApiSeq = -1;
    private static final LyricAutoSync SYNC = new LyricAutoSync();
    private static long onsetCursor = -1L;
    private static long nextSyncEval = 0L;
    private static final long[] onT = new long[4096];
    private static final float[] onV = new float[4096];
    private static final float[] onE = new float[4096];
    private static final int[] onN = new int[1];
    private static String songKey = "";
    private static double autoShown = 0.0;
    private static float islW;
    private static Object islFor;

    private LyricsHud() {}

    public static void onContextDestroyed() {
        artImg = 0;
        artVer = -1;
    }

    public static boolean wants() {
        return Lyrics.active();
    }

    static String norm(String string) {
        return string == null ? "" : string.trim().toLowerCase(Locale.ROOT);
    }

    private static double tick(MediaBridge.Snapshot snapshot, double d) {
        long l = System.nanoTime();
        if (Lyrics.simpleSync()) {
            MediaBridge.Snapshot snapshot1 = MediaBridge.local();
            double f = snapshot1.reportPos;
            if (snapshot1.playing) {
                f += Math.max(0L, l - snapshot1.reportNanos) / 1.0E9;
            }

            if (snapshot1.durSec > 0.0) {
                f = Math.min(f, snapshot1.durSec);
            }

            clock = Math.max(0.0, f) + d;
            return clock;
        } else {
            String string = norm(snapshot.title);
            if (CLOCK.track(string)) {
                dispY = Double.NaN;
                lastLocalSeq = -1;
                lastApiSeq = -1;
                Long long1 = (Long) pendingStarts.get(string);
                if (long1 != null && l - long1 < 20000000000L) {
                    CLOCK.started(long1);
                }
            }

            for (MediaBridge.Event event : MediaBridge.drainEvents()) {
                String string1 = norm(event.title());
                if (event.kind() == 0) {
                    if (pendingStarts.size() > 16) {
                        pendingStarts.clear();
                    }

                    pendingStarts.put(string1, event.nanos());
                    if (string1.equals(string)) {
                        CLOCK.started(event.nanos());
                    }
                } else if (string1.equals(string)) {
                    if (event.kind() == 1) {
                        CLOCK.paused(event.nanos());
                    } else {
                        CLOCK.resumed(event.nanos());
                    }
                }
            }

            MediaBridge.Snapshot snapshot2 = MediaBridge.local();
            if (snapshot2.active
                    && norm(snapshot2.title).equals(string)
                    && snapshot2.reportSeq != lastLocalSeq) {
                lastLocalSeq = snapshot2.reportSeq;
                CLOCK.report(
                        2, snapshot2.reportPos, snapshot2.reportNanos, -1.0, snapshot2.playing);
            }

            MediaBridge.Snapshot snapshot3 = Lyrics.wantsSpotify() ? SpotifyApi.fresh() : null;
            if (snapshot3 != null
                    && norm(snapshot3.title).equals(string)
                    && snapshot3.reportSeq != lastApiSeq) {
                lastApiSeq = snapshot3.reportSeq;
                CLOCK.report(
                        1,
                        snapshot3.reportPos,
                        snapshot3.reportNanos,
                        snapshot3.reportErr,
                        snapshot3.playing);
            }

            double g = CLOCK.position(l);
            if (Double.isNaN(g)) {
                g = snapshot.playing ? snapshot.position() : snapshot.reportPos;
            }

            double e = g + d + Lyrics.leadSeconds();
            if (snapshot.durSec > 0.0) {
                e = Math.min(e, snapshot.durSec + d);
            }

            clock = e;
            return e;
        }
    }

    private static double autoSync(
            Lyrics lyrics, String string, LyricsStore.Song song, boolean bl, float f) {
        LyricOffsets.flush();
        if (lyrics.autoSync() && !string.isEmpty()) {
            if (!string.equals(songKey)) {
                songKey = string;
                double d = LyricOffsets.auto(string);
                SYNC.song(string, d);
                autoShown = Double.isNaN(d) ? 0.0 : -d;
                onsetCursor = -1L;
            }

            if (BeatAnalyzer.capturingDesktop() && bl && song.status == LyricsStore.Status.SYNCED) {
                if (onsetCursor < 0L) {
                    onsetCursor = VocalOnsets.sequence();
                }

                onsetCursor = VocalOnsets.read(onsetCursor, onT, onV, onE, onN);
                SYNC.add(onT, onV, onE, onN[0], CLOCK.anchor(), CLOCK.playing());
                long l = System.nanoTime();
                if (l >= nextSyncEval) {
                    nextSyncEval = l + 4000000000L;
                    List<LyricsStore.Line> list = song.lines;
                    double[] e = new double[list.size()];
                    int i = 0;

                    for (LyricsStore.Line line : (Iterable<LyricsStore.Line>) list) {
                        if (!line.isBreak && !line.text.isEmpty()) {
                            e[i++] = line.start;
                        }
                    }

                    if (SYNC.evaluate(Arrays.copyOf(e, i), CLOCK.anchor())) {
                        LyricOffsets.setAuto(string, SYNC.shift());
                    }
                }
            }

            double g = Double.isNaN(SYNC.shift()) ? 0.0 : -SYNC.shift();
            autoShown = autoShown + (g - autoShown) * (1.0 - Math.exp(-f * 2.5));
            return autoShown;
        } else {
            autoShown = 0.0;
            return 0.0;
        }
    }

    private static String autoSyncInfo(Lyrics lyrics) {
        if (!lyrics.autoSync()) {
            return "";
        } else if (!BeatAnalyzer.capturingDesktop()) {
            return Double.isNaN(SYNC.shift())
                    ? "  ·  auto sync: no desktop audio"
                    : String.format(Locale.ROOT, "  ·  auto %+.2fs (saved)", -SYNC.shift());
        } else {
            return Double.isNaN(SYNC.shift())
                    ? "  ·  auto sync: listening"
                    : String.format(Locale.ROOT, "  ·  auto %+.2fs", -SYNC.shift());
        }
    }

    private static String clockSource() {
        if (Lyrics.simpleSync()) {
            return "simple (raw media session)";
        }

        return switch (CLOCK.quality()) {
            case 1 -> {
                String string2 =
                        String.format(
                                Locale.ROOT,
                                "Spotify API (lag %+.2fs%s)",
                                CLOCK.apiLag(),
                                CLOCK.apiLagMeasured() ? "" : " typical");
                String string1 =
                        String.valueOf(MediaBridge.liveEventsAvailable() ? "" : ", no live player events");
                String string = String.valueOf(string2);
                yield string + string1;
            }
            case 2 -> "media session";
            case 3 -> "live (song start)";
            default -> "estimating";
        };
    }

    public static void draw(long l, Minecraft minecraft, float f, float g) {
        Lyrics lyrics = Lyrics.INSTANCE;
        WorldLyrics.feed(null, 0, 0.0, false, 0, 0, 0, "", "", 0.0F, 0.0F);
        if (lyrics != null && lyrics.isEnabled()) {
            MediaBridge.Snapshot snapshot = MediaBridge.get();
            boolean bl = !snapshot.active;
            boolean bl1 = !bl && !snapshot.playing;
            LyricsStore.Song song =
                    bl
                            ? null
                            : LyricsStore.get(
                                    snapshot.title,
                                    snapshot.artist,
                                    snapshot.album,
                                    snapshot.durSec,
                                    lyrics.estimateUnsynced(),
                                    lyrics.showBreaks() ? lyrics.breakThreshold() : 0.0);
            boolean bl2 =
                    song != null
                            && (song.status == LyricsStore.Status.SYNCED
                                    || song.status == LyricsStore.Status.ESTIMATED)
                            && !song.lines.isEmpty();
            boolean bl3 =
                    (!bl || !lyrics.hideWhenIdle())
                            && (!bl1 || !lyrics.hideWhenPaused())
                            && (bl2 || !lyrics.hideWhenNoLyrics());
            boolean bl4 = HudLayout.isEditing();
            if (bl4) {
                bl3 = true;
            }

            long m = System.nanoTime();
            float h =
                    lastFrameNs == 0L ? 0.016F : Math.min(0.1F, (float) (m - lastFrameNs) / 1.0E9F);
            lastFrameNs = m;
            anim = anim + ((bl3 ? 1.0F : 0.0F) - anim) * (1.0F - (float) Math.exp(-h * 10.0F));
            if (!(anim < 0.01F)) {
                float i = lyrics.scale();
                float j = lyrics.opacity() * anim;
                float k = bl1 && lyrics.dimWhenPaused() ? 0.6F : 1.0F;
                String string = lyrics.layout();
                boolean bl5 = "Scroll".equals(string);
                boolean bl6 = "Two Lines".equals(string);
                float n = lyrics.padding() * i;
                float o = lyrics.textSize() * i;
                float p = o * 1.28F;
                float q = lyrics.lineSpacing() * i;
                boolean bl7 = HudStyle.islands();
                boolean bl8 = !bl7 && lyrics.showTrack() && !bl;
                boolean bl9 = !bl7 && lyrics.showProgress() && !bl;
                float r = bl8 ? 13.0F * i + 6.0F * i : 0.0F;
                float s = bl9 ? 3.0F * i + 7.0F * i : 0.0F;
                float t = lyrics.width() * i;
                float u =
                        bl5
                                ? Math.max(p, lyrics.height() * i - n * 2.0F - r - s)
                                : (bl6 ? p * 2.0F + q : p);
                float v = o * 1.14F;
                float w = o * 0.84F;
                float x = v * 1.88F;
                float y = w * 1.84F;
                boolean bl10 = !"Single Line".equals(string);
                float z = bl7 ? x + (bl10 ? 5.0F * i + y : 0.0F) : n * 2.0F + r + u + s;
                float ba = lyrics.offsetX();
                float bb = lyrics.offsetY();
                float bc;
                float bd;
                switch (lyrics.anchor()) {
                    case "Top Left":
                        bc = ba;
                        bd = bb;
                        break;
                    case "Top Right":
                        bc = f - t - ba;
                        bd = bb;
                        break;
                    case "Top Center":
                        bc = (f - t) * 0.5F;
                        bd = bb;
                        break;
                    case "Bottom Left":
                        bc = ba;
                        bd = g - z - bb;
                        break;
                    case "Bottom Right":
                        bc = f - t - ba;
                        bd = g - z - bb;
                        break;
                    default:
                        bc = (f - t) * 0.5F;
                        bd = g - z - bb;
                }

                bc = Math.round(bc);
                bd = Math.round(bd);
                HudStyle.pivotAnchor(l, lyrics.anchor(), ba, bb, f, g);
                HudStyle.report("Lyrics", bc, bd, t, z);
                float cd = Math.min(z * 0.5F, HudStyle.radius() + 4.0F);
                int ce = HudStyle.accent();
                int be = HudStyle.accent2();
                int bf = HudStyle.text();
                int bg;
                int bh;
                switch (lyrics.colorMode()) {
                    case "Gradient":
                        bg = ce;
                        bh = be;
                        break;
                    case "Cover Art":
                        bg = coverColor(snapshot, ce);
                        bh = mix(bg, 16777215, 0.35F);
                        break;
                    default:
                        bg = ce;
                        bh = ce;
                }

                if (!bl7) {
                    HudStyle.panel(l, bc, bd, t, z, cd, j);
                }

                String string5 = String.valueOf(ClarityFonts.key(lyrics.font()));
                String string15 = string5 + "-sb";
                String string6 = String.valueOf(ClarityFonts.key(lyrics.font()));
                String string16 = string6 + "-med";
                String string1 = lyrics.textAlign();
                float bi = bc + n;
                float bj = bc + t - n;
                float bk = bj - bi;
                float bm =
                        "Left".equals(string1)
                                ? bi
                                : ("Right".equals(string1) ? bj : bc + t * 0.5F);
                int bn = ("Left".equals(string1) ? 1 : ("Right".equals(string1) ? 4 : 2)) | 16;
                float bo = bd + n;
                if (bl8) {
                    String string23 = snapshot.title == null ? "" : snapshot.title;
                    String string24;
                    if (snapshot.artist != null && !snapshot.artist.isEmpty()) {
                        String string7 = String.valueOf(snapshot.artist);
                        string24 = "  ·  " + string7;
                    } else {
                        string24 = "";
                    }

                    String string9 = String.valueOf(string24);
                    String string8 = String.valueOf(string23);
                    String string2 = string8 + string9;
                    string2 = ellipsize(l, string16, 10.5F * i, string2, bk);
                    ClarityDraw.text(
                            l,
                            string16,
                            10.5F * i,
                            0.0F,
                            tintA(HudStyle.muted(), j),
                            bn,
                            bm,
                            bo + 6.5F * i,
                            string2);
                    bo += r;
                }

                float cf = bo;
                float bp = bo + u;
                String string3 = bl ? "" : LyricOffsets.key(snapshot.title, snapshot.artist);
                double d =
                        lyrics.syncOffset()
                                + (bl ? 0.0 : LyricOffsets.manual(string3))
                                + autoSync(lyrics, string3, song, bl2, h);
                double e = bl ? 0.0 : tick(snapshot, d);
                if (bl7) {
                    String string22;
                    if (bl2) {
                        string22 = null;
                    } else if (bl) {
                        string22 = bl4 ? "Lyrics" : "Nothing playing";
                    } else if (song == null) {
                        string22 = bl4 ? "Lyrics" : "";
                    } else {
                        switch (song.status) {
                            case LOADING:
                                string22 = "Finding lyrics…";
                                break;
                            case INSTRUMENTAL:
                                string22 = "Instrumental";
                                break;
                            case ERROR:
                                string22 = "Lyrics unavailable";
                                break;
                            default:
                                string22 = "No lyrics found";
                        }
                    }

                    String string19 = string22;
                    if (string19 != null && !lyrics.showStatus() && !bl4) {
                        string19 = "";
                    }

                    islands(
                            l,
                            lyrics,
                            song,
                            string19,
                            e,
                            snapshot.playing,
                            bc,
                            bd,
                            t,
                            string1,
                            v,
                            w,
                            x,
                            y,
                            bl10,
                            j * k,
                            i,
                            m,
                            bg,
                            bh);
                    nudge(l, string3, m, j, i, bc, bd, t, HudStyle.fontMedium());
                } else {
                    if (!bl2) {
                        String string4;
                        if (bl
                                && Lyrics.wantsSpotify()
                                && SpotifyApi.status() != SpotifyApi.Status.CONNECTED
                                && !SpotifyApi.statusText().isEmpty()) {
                            string4 = SpotifyApi.statusText();
                        } else if (bl) {
                            string4 = snapshot.error != null ? snapshot.error : "Nothing playing";
                        } else if (song == null) {
                            string4 = "";
                        } else {
                            string4 =
                                    switch (song.status) {
                                        case LOADING -> "Finding lyrics…";
                                        case INSTRUMENTAL -> "♪  Instrumental";
                                        case ERROR -> "Lyrics unavailable (offline?)";
                                        default -> lyrics.estimateUnsynced() ? "No lyrics found" : "No synced lyrics";
                                    };
                        }

                        if (bl4 && string4.isEmpty()) {
                            string4 = "Lyrics";
                        }

                        if (lyrics.showStatus() || bl4) {
                            float bq =
                                    song != null && song.status == LyricsStore.Status.LOADING
                                            ? 0.65F + 0.35F * (float) Math.sin(m / 1.0E9 * 4.0)
                                            : 1.0F;
                            ClarityDraw.text(
                                    l,
                                    string16,
                                    o * 0.82F,
                                    0.0F,
                                    tintA(bf, 0.62F * j * bq),
                                    bn,
                                    bm,
                                    (cf + bp) * 0.5F,
                                    ellipsize(l, string16, o * 0.82F, string4, bk));
                        }
                    } else {
                        List<LyricsStore.Line> list = song.lines;
                        boolean bl11 = bl5;
                        ensureWrap(l, list, string15, o, bk, bl11, p, q, song.key);
                        int br = song.indexAt(e);
                        WorldLyrics.feed(
                                list,
                                br,
                                e,
                                snapshot.playing,
                                bg,
                                bh,
                                bf,
                                string15,
                                lyrics.activeEffect(),
                                lyrics.glowStrength(),
                                anim * k);
                        int bs = bl5 ? lyrics.linesBefore() : 0;
                        int bt = bl5 ? lyrics.linesAfter() : (bl6 ? 1 : 0);
                        float bu =
                                bl5 ? (bs + 0.5F) / (bs + bt + 1.0F) : (bl6 ? 0.5F * p / u : 0.5F);
                        float bv = cf + u * bu;
                        float bw = Math.max(0.08F, 3.4F / lyrics.scrollSpeed());
                        double bx = 1.0;
                        if (br >= 0) {
                            double by =
                                    br > 0
                                            ? ((LyricsStore.Line) list.get(br - 1)).start
                                            : ((LyricsStore.Line) list.get(br)).start - 1.0;
                            double ca =
                                    Math.min(
                                            bw,
                                            Math.max(
                                                    0.06,
                                                    0.6
                                                            * (((LyricsStore.Line) list.get(br))
                                                                            .start
                                                                    - by)));
                            bx =
                                    ease(
                                            Math.max(
                                                    0.0,
                                                    Math.min(
                                                            1.0,
                                                            (e
                                                                            - ((LyricsStore.Line)
                                                                                            list
                                                                                                    .get(
                                                                                                            br))
                                                                                    .start)
                                                                    / ca)));
                        }

                        boolean bl13 = "Fade".equals(lyrics.transition());
                        NanoVG.nvgSave(l);
                        NanoVG.nvgIntersectScissor(
                                l,
                                bc + 1.0F,
                                cf - (bl5 ? 0.0F : 2.0F * i),
                                t - 2.0F,
                                u + (bl5 ? 0.0F : 4.0F * i));
                        float bz = Math.max(6.0F, o * 0.9F);
                        float cj = centerOf(br - 1, p);
                        float cb = centerOf(br, p);
                        if (bl13) {
                            dispY = cb;
                            if (bx < 1.0 && br >= 0) {
                                pass(
                                        l,
                                        lyrics,
                                        list,
                                        br,
                                        cj,
                                        bv,
                                        cf,
                                        bp,
                                        bl5,
                                        j * k * (float) (1.0 - bx),
                                        e,
                                        string15,
                                        o,
                                        p,
                                        bm,
                                        bn,
                                        bf,
                                        bg,
                                        bh,
                                        bz,
                                        i,
                                        m);
                            }

                            pass(
                                    l,
                                    lyrics,
                                    list,
                                    br,
                                    cb,
                                    bv,
                                    cf,
                                    bp,
                                    bl5,
                                    j * k * (float) bx,
                                    e,
                                    string15,
                                    o,
                                    p,
                                    bm,
                                    bn,
                                    bf,
                                    bg,
                                    bh,
                                    bz,
                                    i,
                                    m);
                        } else {
                            float cc = (float) (cj + (cb - cj) * bx);
                            if (!Double.isNaN(dispY) && !(Math.abs(cc - dispY) > p * 14.0F)) {
                                dispY =
                                        dispY
                                                + (cc - dispY)
                                                        * (1.0F - (float) Math.exp(-h * 28.0F));
                            } else {
                                dispY = cc;
                            }

                            pass(
                                    l,
                                    lyrics,
                                    list,
                                    br,
                                    (float) dispY,
                                    bv,
                                    cf,
                                    bp,
                                    bl5,
                                    j * k,
                                    e,
                                    string15,
                                    o,
                                    p,
                                    bm,
                                    bn,
                                    bf,
                                    bg,
                                    bh,
                                    bz,
                                    i,
                                    m);
                        }

                        NanoVG.nvgRestore(l);
                    }

                    if (bl9) {
                        float cg = bp + 7.0F * i;
                        float ch = 3.0F * i;
                        float ci =
                                snapshot.durSec > 0.0
                                        ? (float)
                                                Math.max(
                                                        0.0,
                                                        Math.min(
                                                                1.0,
                                                                snapshot.position()
                                                                        / snapshot.durSec))
                                        : 0.0F;
                        ClarityDraw.fillRRect(
                                l,
                                bi,
                                cg,
                                bk,
                                ch,
                                ch * 0.5F,
                                tintA(mix(ThemeColors.getBorderRgb(), bf, 0.15F), 0.85F * j));
                        if (ci > 0.0F) {
                            ClarityDraw.fillRRect(
                                    l,
                                    bi,
                                    cg,
                                    Math.max(ch, bk * ci),
                                    ch,
                                    ch * 0.5F,
                                    tintA(bg, j * k));
                        }
                    }

                    if ((lyrics.showSyncInfo() || bl4) && !bl) {
                        String string17 = clockSource();
                        String string20 = "no lyrics";
                        if (bl2) {
                            boolean bl12 = false;

                            for (LyricsStore.Line line : song.lines) {
                                if (line.kc != null) {
                                    bl12 = true;
                                    break;
                                }
                            }

                            string20 =
                                    song.status == LyricsStore.Status.ESTIMATED
                                            ? "unsynced"
                                            : (bl12 ? "word-timed" : "line-timed, words guessed");
                        }

                        String string25 = String.format(Locale.ROOT, "%+.2fs", d);
                        String string13 = String.valueOf(autoSyncInfo(lyrics));
                        String string12 = String.valueOf(string25);
                        String string11 = String.valueOf(string20);
                        String string10 = String.valueOf(string17);
                        String string21 =
                                string10 + "  ·  " + string11 + "  ·  " + string12 + string13;
                        ClarityDraw.text(
                                l,
                                string16,
                                8.5F * i,
                                0.0F,
                                tintA(HudStyle.muted(), 0.9F * j),
                                33,
                                bc + 7.0F * i,
                                bd + z - 3.0F * i,
                                ellipsize(l, string16, 8.5F * i, string21, t - 14.0F * i));
                    }

                    if (!bl
                            && snapshot.reportErr < 0.0
                            && Lyrics.wantsSpotify()
                            && "Spotify".equals(snapshot.app)
                            && SpotifyApi.status() != SpotifyApi.Status.CONNECTED
                            && lyrics.showStatus()) {
                        String string18 = SpotifyApi.statusText();
                        float ck = 8.5F * i;
                        int cl = tintA(HudStyle.muted(), 0.85F * j);
                        float cm = bc + 7.0F * i;
                        float cn = bd + 5.0F * i;
                        float co = 8.5F * i;
                        String string14 = String.valueOf(string18.isEmpty() ? "Spotify not connected" : string18);
                        ClarityDraw.text(
                                l,
                                string16,
                                ck,
                                0.0F,
                                cl,
                                9,
                                cm,
                                cn,
                                ellipsize(l, string16, co, "approx. timing · " + string14, t * 0.7F));
                    }

                    if (bl2 && song.status == LyricsStore.Status.ESTIMATED) {
                        ClarityDraw.text(
                                l,
                                string16,
                                8.5F * i,
                                0.0F,
                                tintA(HudStyle.muted(), 0.8F * j),
                                12,
                                bc + t - 7.0F * i,
                                bd + 5.0F * i,
                                "unsynced · timing estimated");
                    }

                    nudge(l, string3, m, j, i, bc, bd, t, string16);
                }
            }
        } else {
            anim = 0.0F;
        }
    }

    private static void islands(
            long l,
            Lyrics lyrics,
            LyricsStore.Song song,
            String string,
            double d,
            boolean bl,
            float f,
            float g,
            float h,
            String string1,
            float i,
            float j,
            float k,
            float m,
            boolean bl1,
            float n,
            float o,
            long p,
            int q,
            int r) {
        String string2 = HudStyle.fontMedium();
        String string3 = HudStyle.fontRegular();
        int s = HudStyle.text();
        if ("Theme".equals(lyrics.colorMode())) {
            q = s;
            r = s;
        }

        float t = i;
        float u = j;
        float v = Math.max(200.0F, h * 1.6F);
        float w = "Left".equals(string1) ? 0.0F : ("Right".equals(string1) ? 1.0F : 0.5F);
        if (string != null) {
            if (!string.isEmpty()) {
                float bd = HudStyle.textWidth(l, string3, j, 0.0F, string) + u * 2.0F;
                float be = f + (h - bd) * w;
                HudStyle.panel(l, be, g + (k - m) * 0.5F, bd, m, m * 0.5F, n);
                HudStyle.drawText(
                        l,
                        string3,
                        j,
                        0.0F,
                        tintA(HudStyle.muted(), n),
                        18,
                        be + bd * 0.5F,
                        g + k * 0.5F + 0.5F,
                        string);
            }
        } else {
            List<LyricsStore.Line> list = song.lines;
            float bh = v - t * 2.0F;
            float bi = k * 4.0F;
            String string4 = String.valueOf(song.key);
            ensureWrap(l, list, string2, i, bh, false, k, bi, string4 + "|isl");
            int x = song.indexAt(d);
            WorldLyrics.feed(
                    list,
                    x,
                    d,
                    bl,
                    q,
                    r,
                    s,
                    string2,
                    lyrics.activeEffect(),
                    lyrics.glowStrength(),
                    anim);
            if (x >= 0 && x < list.size()) {
                LyricsStore.Line line = (LyricsStore.Line) list.get(x);
                float y = line.isBreak ? i * 4.2F : rowW[x][0] + t * 2.0F;
                if (islFor != list || islW <= 0.0F) {
                    islW = y;
                    islFor = list;
                }

                islW = islW + (y - islW) * 0.22F;
                if (Math.abs(y - islW) < 0.3F) {
                    islW = y;
                }

                float z = f + (h - islW) * w;
                float ba = (float) Math.max(0.0, Math.min(1.0, (d - line.start) / 0.22));
                HudStyle.panel(l, z, g, islW, k, k * 0.5F, n);
                NanoVG.nvgSave(l);
                NanoVG.nvgIntersectScissor(l, z + 3.0F, g, Math.max(0.0F, islW - 6.0F), k);
                pass(
                        l,
                        lyrics,
                        list,
                        x,
                        centerOf(x, k),
                        g + k * 0.5F + 0.5F,
                        g,
                        g + k,
                        false,
                        n * (0.25F + 0.75F * ba),
                        d,
                        string2,
                        i,
                        k,
                        z + islW * 0.5F,
                        18,
                        s,
                        q,
                        r,
                        Math.max(6.0F, i * 0.9F),
                        o,
                        p);
                NanoVG.nvgRestore(l);
            }

            if (bl1) {
                for (int bf = Math.max(0, x + 1); bf < list.size(); bf++) {
                    LyricsStore.Line line1 = (LyricsStore.Line) list.get(bf);
                    if (!line1.isBreak && line1.text != null && !line1.text.isBlank()) {
                        String string5 = HudStyle.ellipsize(l, string3, j, line1.text, v);
                        float bg = HudStyle.textWidth(l, string3, j, 0.0F, string5) + u * 2.0F;
                        float bb = f + (h - bg) * w;
                        float bc = g + k + 5.0F * o;
                        HudStyle.panel(l, bb, bc, bg, m, m * 0.5F, n);
                        HudStyle.drawText(
                                l,
                                string3,
                                j,
                                0.0F,
                                tintA(HudStyle.muted(), n),
                                18,
                                bb + bg * 0.5F,
                                bc + m * 0.5F + 0.5F,
                                string5);
                        return;
                    }
                }
            }
        }
    }

    private static void nudge(
            long l,
            String string,
            long m,
            float f,
            float g,
            float h,
            float i,
            float j,
            String string1) {
        long n = m - Lyrics.offsetNudgedAt;
        if (Lyrics.offsetNudgedAt != 0L && n < 1400000000L) {
            float k = (float) Math.min(1.0, (1.4 - n / 1.0E9) * 3.0) * f;
            String string2 = String.format(Locale.ROOT, "This song %+.2fs", LyricOffsets.manual(string));
            float o = ClarityDraw.textWidth(l, string1, 9.5F * g, 0.0F, string2) + 12.0F * g;
            float p = h + j - o - 6.0F * g;
            float q = i + 6.0F * g;
            ClarityDraw.fillRRect(l, p, q, o, 15.0F * g, 7.5F * g, tintA(0, 0.55F * k));
            ClarityDraw.text(
                    l,
                    string1,
                    9.5F * g,
                    0.0F,
                    tintA(16777215, k),
                    18,
                    p + o * 0.5F,
                    q + 7.5F * g,
                    string2);
        }
    }

    private static void pass(
            long l,
            Lyrics lyrics,
            List<LyricsStore.Line> list,
            int i,
            float f,
            float g,
            float h,
            float j,
            boolean bl,
            float k,
            double d,
            String string,
            float m,
            float n,
            float o,
            int p,
            int q,
            int r,
            int s,
            float t,
            float u,
            long v) {
        if (!(k <= 0.003F)) {
            int w = list.size();
            float x = bl ? lyrics.inactiveScale() : 1.0F;
            float y = lyrics.inactiveAlpha();
            float z = bl && lyrics.fadeEdges() ? Math.min(26.0F * u, (j - h) * 0.3F) : 0.0F;
            String string1 = lyrics.activeEffect();
            boolean bl1 = string1.startsWith("Sweep");
            boolean bl2 = string1.contains("Glow") && !HudStyle.islands();
            float ba = lyrics.blurInactive();
            int bb = Math.max(0, i - 7);
            int bc = Math.min(w - 1, i + 9);

            for (int bd = bb; bd <= bc; bd++) {
                float be = g + (blockTop[bd] - f);
                float bf = blockH[bd];
                if (!(be > j + n) && !(be + bf < h - n)) {
                    float bg = bf + 1.0F;
                    float bh = Math.abs(blockTop[bd] + bf * 0.5F - f);
                    float bi = Math.max(0.0F, 1.0F - bh / Math.max(bg, n));
                    if (!bl) {
                        bi = bd == i ? 1.0F : bi;
                    }

                    float bj = x + (1.0F - x) * bi;
                    float bk = k * (y + (1.0F - y) * bi);
                    LyricsStore.Line line = (LyricsStore.Line) list.get(bd);
                    boolean bl3 = bd == i;
                    double e = bl3 ? line.progress(d - 0.15) : (bd < i ? 1 : 0);
                    if (line.isBreak) {
                        float by = be + bf * 0.5F;
                        float bz = edge(by, h, j, z) * bk;
                        drawBreak(
                                l, o, p, by, m * bj, bl3 ? e : (bd < i ? 1 : 0), bl3, q, r, bz, v);
                    } else {
                        String[] strings = rows[bd];
                        float[] bm = rowW[bd];
                        float bn = 0.0F;

                        for (float bo : bm) {
                            bn += bo;
                        }

                        float ca = 0.0F;

                        for (int cb = 0; cb < strings.length; cb++) {
                            float cc = be + n * (cb + 0.5F);
                            float cd = edge(cc, h, j, z) * bk;
                            if (cd <= 0.003F) {
                                ca += bm[cb];
                            } else {
                                float bp = bn > 0.0F ? ca / bn : 0.0F;
                                float bq = bn > 0.0F ? (ca + bm[cb]) / bn : 1.0F;
                                ca += bm[cb];
                                double br =
                                        bl3
                                                ? Math.max(
                                                        0.0,
                                                        Math.min(
                                                                1.0,
                                                                (e - bp)
                                                                        / Math.max(
                                                                                1.0E-4, bq - bp)))
                                                : (bd < i ? 1 : 0);
                                NanoVG.nvgSave(l);
                                float bs = be + bf * 0.5F;
                                NanoVG.nvgTranslate(l, o, bs);
                                NanoVG.nvgScale(l, bj, bj);
                                NanoVG.nvgTranslate(l, 0.0F, cc - bs);
                                float bt =
                                        (p & 1) != 0
                                                ? 0.0F
                                                : ((p & 4) != 0 ? -bm[cb] : -bm[cb] * 0.5F);
                                float bu = !bl3 && ba > 0.0F ? ba * (1.0F - bi) * 2.2F * u : 0.0F;
                                if (lyrics.textShadow()) {
                                    textSolid(
                                            l,
                                            string,
                                            m,
                                            p,
                                            0.0F,
                                            1.2F * u,
                                            strings[cb],
                                            0,
                                            0.42F * cd,
                                            1.6F * u + bu);
                                }

                                if (bl3 && bl2) {
                                    float bv =
                                            cd
                                                    * 0.55F
                                                    * lyrics.glowStrength()
                                                    * (bl1
                                                            ? (float) Math.min(1.0, br * 1.4 + 0.15)
                                                            : 1.0F);
                                    textSolid(
                                            l,
                                            string,
                                            m,
                                            p,
                                            0.0F,
                                            0.0F,
                                            strings[cb],
                                            r,
                                            bv,
                                            7.0F * u * lyrics.glowStrength());
                                }

                                if (bl3 && bl1) {
                                    int ce = q;
                                    textSolid(
                                            l,
                                            string,
                                            m,
                                            p,
                                            0.0F,
                                            0.0F,
                                            strings[cb],
                                            ce,
                                            cd * 0.42F,
                                            bu);
                                    if (br >= 1.0) {
                                        textGradient(
                                                l,
                                                string,
                                                m,
                                                p,
                                                strings[cb],
                                                bt,
                                                bt + Math.max(1.0F, bm[cb]),
                                                r,
                                                s,
                                                cd);
                                    } else if (br > 0.0) {
                                        float bw = bt + (float) br * bm[cb];
                                        NanoVG.nvgSave(l);
                                        NanoVG.nvgIntersectScissor(
                                                l,
                                                bt - m,
                                                -n,
                                                Math.max(0.0F, bw - t * 0.5F - bt + m),
                                                n * 2.0F);
                                        textGradient(
                                                l,
                                                string,
                                                m,
                                                p,
                                                strings[cb],
                                                bt,
                                                bt + Math.max(1.0F, bm[cb]),
                                                r,
                                                s,
                                                cd);
                                        NanoVG.nvgRestore(l);
                                        NanoVG.nvgSave(l);
                                        NanoVG.nvgIntersectScissor(
                                                l, bw - t * 0.5F, -n, t * 1.5F, n * 2.0F);
                                        int bx =
                                                mix(
                                                        r,
                                                        s,
                                                        bm[cb] > 0.0F
                                                                ? Math.max(
                                                                        0.0F,
                                                                        Math.min(
                                                                                1.0F,
                                                                                (bw - bt) / bm[cb]))
                                                                : 0.0F);
                                        textFade(
                                                l,
                                                string,
                                                m,
                                                p,
                                                strings[cb],
                                                bw - t * 0.5F,
                                                bw + t,
                                                bx,
                                                cd);
                                        NanoVG.nvgRestore(l);
                                    }
                                } else if (bl3) {
                                    if ("None".equals(lyrics.activeEffect())) {
                                        textSolid(
                                                l,
                                                string,
                                                m,
                                                p,
                                                0.0F,
                                                0.0F,
                                                strings[cb],
                                                q,
                                                cd,
                                                0.0F);
                                    } else {
                                        textGradient(
                                                l,
                                                string,
                                                m,
                                                p,
                                                strings[cb],
                                                bt,
                                                bt + Math.max(1.0F, bm[cb]),
                                                r,
                                                s,
                                                cd);
                                    }
                                } else {
                                    textSolid(l, string, m, p, 0.0F, 0.0F, strings[cb], q, cd, bu);
                                }

                                NanoVG.nvgRestore(l);
                            }
                        }
                    }
                }
            }

            NanoVG.nvgFontBlur(l, 0.0F);
        }
    }

    private static float centerOf(int i, float f) {
        if (blockTop == null || blockTop.length == 0) {
            return 0.0F;
        }

        if (i < 0) {
            return blockTop[0] - f * 0.5F - 6.0F;
        }

        if (i >= blockTop.length) {
            i = blockTop.length - 1;
        }

        return blockTop[i] + blockH[i] * 0.5F;
    }

    private static float edge(float f, float g, float h, float i) {
        if (i <= 0.0F) {
            return 1.0F;
        }

        float j = Math.min((f - g) / i, (h - f) / i);
        j = Math.max(0.0F, Math.min(1.0F, j));
        return j * j * (3.0F - 2.0F * j);
    }

    static double ease(double d) {
        double e = d * d * (3.0 - 2.0 * d);
        double f = 1.0 - d;
        double g = 1.0 - f * f * f * f;
        return e * 0.35 + g * 0.65;
    }

    private static void drawBreak(
            long l,
            float f,
            int i,
            float g,
            float h,
            double d,
            boolean bl,
            int j,
            int k,
            float m,
            long n) {
        float o = h * 0.16F;
        float p = h * 0.55F;
        float q = p * 2.0F;
        float r = (i & 1) != 0 ? f + o : ((i & 4) != 0 ? f - q - o : f - q * 0.5F);
        float s = bl ? 1.0F + 0.12F * (float) Math.sin(n / 1.0E9 * 3.2) : 1.0F;

        for (int t = 0; t < 3; t++) {
            float u = (float) Math.max(0.0, Math.min(1.0, d * 3.0 - t));
            float v = o * s * (0.85F + 0.3F * u);
            int w = mix(j, k, u);
            float x = m * (0.35F + 0.65F * u);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, r + p * t, g, v);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(tintA(w, x), C1));
            NanoVG.nvgFill(l);
        }
    }

    private static void font(long l, String string, float f, int i, float g) {
        NanoVG.nvgFontFace(l, string);
        NanoVG.nvgFontSize(l, f);
        NanoVG.nvgTextLetterSpacing(l, 0.0F);
        NanoVG.nvgTextAlign(l, i);
        NanoVG.nvgFontBlur(l, g);
    }

    static void textSolid(
            long l,
            String string,
            float f,
            int i,
            float g,
            float h,
            String string1,
            int j,
            float k,
            float m) {
        if (!(k <= 0.003F)) {
            font(l, string, f, i, m);
            NanoVG.nvgFillColor(l, ClarityNvg.argb(tintA(j, k), C1));
            NanoVG.nvgText(l, g, h, string1);
        }
    }

    static void textGradient(
            long l,
            String string,
            float f,
            int i,
            String string1,
            float g,
            float h,
            int j,
            int k,
            float m) {
        if (!(m <= 0.003F)) {
            font(l, string, f, i, 0.0F);
            if (j == k) {
                NanoVG.nvgFillColor(l, ClarityNvg.argb(tintA(j, m), C1));
                NanoVG.nvgText(l, 0.0F, 0.0F, string1);
            } else {
                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    NanoVG.nvgLinearGradient(
                            l,
                            g,
                            0.0F,
                            h,
                            0.0F,
                            ClarityNvg.argb(tintA(j, m), C1),
                            ClarityNvg.argb(tintA(k, m), C2),
                            nVGPaint);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgText(l, 0.0F, 0.0F, string1);
                }
            }
        }
    }

    static void textFade(
            long l,
            String string,
            float f,
            int i,
            String string1,
            float g,
            float h,
            int j,
            float k) {
        if (!(k <= 0.003F)) {
            font(l, string, f, i, 0.0F);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgLinearGradient(
                        l,
                        g,
                        0.0F,
                        h,
                        0.0F,
                        ClarityNvg.argb(tintA(j, k), C1),
                        ClarityNvg.argb(tintA(j, 0.0F), C2),
                        nVGPaint);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgText(l, 0.0F, 0.0F, string1);
            }
        }
    }

    static float measure(long l, String string, float f, String string1) {
        NanoVG.nvgFontFace(l, string);
        NanoVG.nvgFontSize(l, f);
        NanoVG.nvgTextLetterSpacing(l, 0.0F);
        NanoVG.nvgTextAlign(l, 9);
        return NanoVG.nvgTextBounds(l, 0.0F, 0.0F, string1, B4);
    }

    private static void ensureWrap(
            long l,
            List<LyricsStore.Line> list,
            String string,
            float f,
            float g,
            boolean bl,
            float h,
            float i,
            String string1) {
        String string9 = String.valueOf(list.size());
        String string8 = String.valueOf(i);
        String string7 = String.valueOf(bl);
        String string6 = String.valueOf(g);
        String string5 = String.valueOf(f);
        String string4 = String.valueOf(string);
        String string3 = String.valueOf(string1);
        String string2 =
                string3 + "|" + string4 + "|" + string5 + "|" + string6 + "|"
                        + string7 + "|" + string8 + "|" + string9;
        if (list != wrapFor || !string2.equals(wrapSig)) {
            wrapFor = list;
            wrapSig = string2;
            int j = list.size();
            rows = new String[j][];
            rowW = new float[j][];
            blockH = new float[j];
            blockTop = new float[j];
            float k = 0.0F;

            for (int m = 0; m < j; m++) {
                LyricsStore.Line line = (LyricsStore.Line) list.get(m);
                ArrayList<String> arrayList = new ArrayList<>();
                if (line.isBreak) {
                    arrayList.add("");
                } else if (bl) {
                    wrapText(l, string, f, line.text, g, arrayList);
                } else {
                    arrayList.add(fit(l, string, f, line.text, g));
                }

                rows[m] = arrayList.toArray(new String[0]);
                rowW[m] = new float[rows[m].length];

                for (int n = 0; n < rows[m].length; n++) {
                    rowW[m][n] = measure(l, string, f, rows[m][n]);
                }

                blockH[m] = h * rows[m].length;
                blockTop[m] = k;
                k += blockH[m] + i;
            }
        }
    }

    private static void wrapText(
            long l, String string, float f, String string1, float g, List<String> list) {
        if (measure(l, string, f, string1) <= g) {
            list.add(string1);
        } else {
            String[] strings = string1.split(" ");
            StringBuilder stringBuilder = new StringBuilder();

            for (String string2 : strings) {
                String string9;
                if (stringBuilder.length() == 0) {
                    string9 = string2;
                } else {
                    string9 = String.valueOf(stringBuilder);
                    String string6 = String.valueOf(string2);
                    String string5 = String.valueOf(string9);
                    string9 = string5 + " " + string6;
                }

                String string3 = string9;
                if (measure(l, string, f, string3) <= g) {
                    stringBuilder.setLength(0);
                    stringBuilder.append(string3);
                } else {
                    if (stringBuilder.length() > 0) {
                        list.add(stringBuilder.toString());
                        stringBuilder.setLength(0);
                    }

                    if (measure(l, string, f, string2) <= g) {
                        stringBuilder.append(string2);
                    } else {
                        StringBuilder stringBuilder1 = new StringBuilder();
                        int i = 0;

                        while (i < string2.length()) {
                            int j = string2.codePointAt(i);
                            string9 = String.valueOf(stringBuilder1);
                            String string8 = String.valueOf(new String(Character.toChars(j)));
                            String string7 = String.valueOf(string9);
                            String string4 = string7 + string8;
                            if (stringBuilder1.length() > 0 && measure(l, string, f, string4) > g) {
                                list.add(stringBuilder1.toString());
                                stringBuilder1.setLength(0);
                            }

                            stringBuilder1.appendCodePoint(j);
                            i += Character.charCount(j);
                        }

                        stringBuilder.append(stringBuilder1);
                    }
                }
            }

            if (stringBuilder.length() > 0) {
                list.add(stringBuilder.toString());
            }
        }
    }

    private static String fit(long l, String string, float f, String string1, float g) {
        return measure(l, string, f, string1) <= g ? string1 : ellipsize(l, string, f, string1, g);
    }

    private static String ellipsize(long l, String string, float f, String string1, float g) {
        if (measure(l, string, f, string1) <= g) {
            return string1;
        }

        int i = string1.length();

        while (i > 1) {
            String string3 = String.valueOf(string1.substring(0, --i).stripTrailing());
            String string2 = string3 + "…";
            if (measure(l, string, f, string2) <= g) {
                return string2;
            }
        }

        return "…";
    }

    private static void ensureArt(long l, MediaBridge.Snapshot snapshot) {
        if (snapshot.artVersion != artVer) {
            if (artImg > 0) {
                NanoVG.nvgDeleteImage(l, artImg);
            }

            artImg = 0;
            artVer = snapshot.artVersion;
            if (snapshot.art != null && snapshot.art.length > 0) {
                try {
                    ByteBuffer byteBuffer = BufferUtils.createByteBuffer(snapshot.art.length);
                    byteBuffer.put(snapshot.art).flip();
                    int i = NanoVG.nvgCreateImageMem(l, 1, byteBuffer);
                    artImg = Math.max(0, i);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private static void drawCover(
            long l,
            MediaBridge.Snapshot snapshot,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        if (!(k <= 0.003F)) {
            long m = l;
            ensureArt(m, snapshot);
            if (artImg > 0) {
                float n;
                float o;
                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    IntBuffer intBuffer = memoryStack.mallocInt(1);
                    IntBuffer intBuffer1 = memoryStack.mallocInt(1);
                    NanoVG.nvgImageSize(l, artImg, intBuffer, intBuffer1);
                    n = Math.max(1, intBuffer.get(0));
                    o = Math.max(1, intBuffer1.get(0));
                }

                float p = Math.max(h / n, i / o) * 1.15F;
                float q = n * p;
                float r = o * p;

                try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack1);
                    NanoVG.nvgImagePattern(
                            l,
                            f - (q - h) * 0.5F,
                            g - (r - i) * 0.5F,
                            q,
                            r,
                            0.0F,
                            artImg,
                            Math.min(1.0F, k),
                            nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRoundedRect(l, f, g, h, i, j);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                    NanoVG.nvgLinearGradient(
                            l,
                            f,
                            g,
                            f,
                            g + i,
                            ClarityNvg.argb(0, C1),
                            ClarityNvg.argb(tintA(0, k * 0.9F), C2),
                            nVGPaint);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgRoundedRect(l, f, g, h, i, j);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                }
            }
        }
    }

    private static int coverColor(MediaBridge.Snapshot snapshot, int i) {
        if (snapshot.art == null) {
            return i;
        }

        if (coverVer == snapshot.artVersion) {
            return coverRgb < 0 ? i : coverRgb;
        }

        coverVer = snapshot.artVersion;
        coverRgb = -1;

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(snapshot.art.length);
            byteBuffer.put(snapshot.art).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 3);
            if (byteBuffer1 == null) {
                return i;
            }

            try {
                int j = intBuffer.get(0);
                int k = intBuffer1.get(0);
                int l = Math.max(1, (int) Math.sqrt((double) j * k / 4096.0));
                double d = 0.0;
                double e = 0.0;
                double f = 0.0;
                double g = 0.0;

                for (int m = 0; m < k; m += l) {
                    for (int n = 0; n < j; n += l) {
                        int o = (m * j + n) * 3;
                        float h = (byteBuffer1.get(o) & 0xFF) / 255.0F;
                        float p = (byteBuffer1.get(o + 1) & 0xFF) / 255.0F;
                        float q = (byteBuffer1.get(o + 2) & 0xFF) / 255.0F;
                        float r = Math.max(h, Math.max(p, q));
                        float s = Math.min(h, Math.min(p, q));
                        float t = r <= 0.0F ? 0.0F : (r - s) / r;
                        double u = 0.02 + t * t * r;
                        d += h * u;
                        e += p * u;
                        f += q * u;
                        g += u;
                    }
                }

                float v = (float) (d / g);
                float w = (float) (e / g);
                float x = (float) (f / g);
                float y = Math.max(v, Math.max(w, x));
                if (y < 0.75F && y > 0.001F) {
                    float z = 0.75F / y;
                    v *= z;
                    w *= z;
                    x *= z;
                }

                coverRgb =
                        Math.min(255, (int) (v * 255.0F)) << 16
                                | Math.min(255, (int) (w * 255.0F)) << 8
                                | Math.min(255, (int) (x * 255.0F));
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } catch (Throwable throwable) {
        }

        return coverRgb < 0 ? i : coverRgb;
    }

    static int tintA(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    static int mix(int i, int j, float f) {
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
