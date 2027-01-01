package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;

public final class Reel {
    private static final float DURATION = 0.12F;
    private static final long BURST_NS = 45000000L;
    private static final long STALE_NS = 250000000L;
    private static final long SWEEP_NS = 5000000000L;
    private static final long EXPIRE_NS = 30000000000L;
    private static final Map<String, Reel> REELS = new HashMap<>();
    private static long sweptAt;
    private final ArrayList<Reel.Place> left = new ArrayList<>();
    private final ArrayList<Reel.Place> right = new ArrayList<>();
    private final ArrayList<String> toks = new ArrayList<>();
    private String text;
    private double value = Double.NaN;
    private long changed;
    private long stepped;
    private long seen;
    private boolean moving;
    private int chars;
    private static final String[] ASCII = new String[128];
    private static final Reel.Metrics[] METRICS = new Reel.Metrics[32];
    private static int metricsNext;

    public static Reel of(String string) {
        Reel reel = (Reel) REELS.get(string);
        if (reel == null) {
            reel = new Reel();
            REELS.put(string, reel);
        }

        long l = System.nanoTime();
        if (l - sweptAt > 5000000000L) {
            sweptAt = l;
            Iterator<Reel> iterator = REELS.values().iterator();

            while (iterator.hasNext()) {
                if (l - ((Reel) iterator.next()).seen > 30000000000L) {
                    iterator.remove();
                }
            }
        }

        return reel;
    }

    private Reel() {}

    public boolean moving() {
        return this.moving;
    }

    public void sync(String string, boolean bl) {
        long l = System.nanoTime();
        boolean bl1 = l - this.seen < 250000000L;
        this.seen = l;
        if (string.equals(this.text)) {
            this.step(l, bl1);
        } else {
            double d = parse(string);
            int i = !Double.isNaN(d) && !Double.isNaN(this.value) && !(d >= this.value) ? -1 : 1;
            boolean bl2 = bl && this.text != null && bl1 && l - this.changed >= 45000000L;
            this.tokenize(string);
            int j = this.anchor();
            this.apply(this.left, j, -1, i, bl2);
            this.apply(this.right, j, 1, i, bl2);
            this.text = string;
            this.value = d;
            this.changed = l;
            this.chars = string.length();
            if (bl2 && !this.moving) {
                this.stepped = l;
            }

            this.moving |= bl2;
            if (!this.moving) {
                trim(this.left);
                trim(this.right);
            }

            this.step(l, true);
        }
    }

    private void apply(ArrayList<Reel.Place> arrayList, int i, int j, int k, boolean bl) {
        int l = j < 0 ? i : this.toks.size() - i;
        int m = Math.max(l, arrayList.size());

        for (int n = 0; n < m; n++) {
            String string = n < l ? (String) this.toks.get(j < 0 ? i - 1 - n : i + n) : "";
            Reel.Place place;
            if (n < arrayList.size()) {
                place = (Reel.Place) arrayList.get(n);
            } else {
                place = new Reel.Place();
                place.lab[0] = "";
                arrayList.add(place);
            }

            if (!string.equals(place.label(place.t))) {
                place.set(string, k, bl);
            }
        }
    }

    private void step(long l, boolean bl) {
        if (this.moving) {
            float f = (float) (l - this.stepped) / 1.0E9F;
            this.stepped = l;
            boolean bl1 = !bl;
            boolean bl2 = false;
            if (f > 0.0F) {
                bl2 |= stepSide(this.left, f, bl1);
                bl2 |= stepSide(this.right, f, bl1);
            } else {
                bl2 = true;
            }

            if (!bl2) {
                this.moving = false;
                trim(this.left);
                trim(this.right);
            }
        }
    }

    private static boolean stepSide(ArrayList<Reel.Place> arrayList, float f, boolean bl) {
        boolean bl1 = false;
        int i = 0;

        for (int j = arrayList.size(); i < j; i++) {
            Reel.Place place = (Reel.Place) arrayList.get(i);
            if (!place.settled()) {
                if (bl) {
                    place.s = place.t;
                    place.u = 1.0F;
                } else {
                    place.step(f);
                    bl1 |= !place.settled();
                }
            }
        }

        return bl1;
    }

    private static void trim(ArrayList<Reel.Place> arrayList) {
        for (int i = arrayList.size() - 1;
                i >= 0
                        && ((Reel.Place) arrayList.get(i))
                                .label(((Reel.Place) arrayList.get(i)).t)
                                .isEmpty();
                i--) {
            arrayList.remove(i);
        }
    }

    private void tokenize(String string) {
        this.toks.clear();
        int i = string.length();
        int j = 0;

        while (j < i) {
            char c = string.charAt(j);
            if (c >= '0' && c <= '9') {
                this.toks.add(glyph(c));
                j++;
            } else {
                int k = j + 1;

                while (k < i && (string.charAt(k) < '0' || string.charAt(k) > '9')) {
                    k++;
                }

                this.toks.add(k - j == 1 ? glyph(c) : string.substring(j, k));
                j = k;
            }
        }
    }

    private int anchor() {
        int i = 1;

        for (int j = this.toks.size() - 1; i < j; i++) {
            if (".".equals(this.toks.get(i))
                    && digit((String) this.toks.get(i - 1))
                    && digit((String) this.toks.get(i + 1))) {
                return i;
            }
        }

        return this.toks.size();
    }

    private static boolean digit(String string) {
        return string.length() == 1 && string.charAt(0) >= '0' && string.charAt(0) <= '9';
    }

    static double parse(String string) {
        int i = string.length();
        int j = 0;

        while (j < i && (string.charAt(j) < '0' || string.charAt(j) > '9')) {
            j++;
        }

        if (j >= i) {
            return Double.NaN;
        }

        boolean bl = j > 0 && string.charAt(j - 1) == '-';
        double d = 0.0;
        double e = 0.0;
        double f = 0.0;

        while (j < i) {
            char c = string.charAt(j);
            if (c >= '0' && c <= '9') {
                if (f > 0.0) {
                    e += (c - '0') / f;
                    f *= 10.0;
                } else {
                    e = e * 10.0 + (c - '0');
                }
            } else if (c == '.'
                    && f == 0.0
                    && j + 1 < i
                    && Character.isDigit(string.charAt(j + 1))) {
                f = 10.0;
            } else {
                if (c != ':'
                        || f != 0.0
                        || j + 1 >= i
                        || !Character.isDigit(string.charAt(j + 1))) {
                    break;
                }

                d = (d + e) * 60.0;
                e = 0.0;
            }

            j++;
        }

        d += e;
        return bl ? -d : d;
    }

    static String glyph(char c) {
        if (c >= 128) {
            return String.valueOf(c);
        }

        String string = ASCII[c];
        if (string == null) {
            ASCII[c] = string = String.valueOf(c);
        }

        return string;
    }

    private static float fade(float f) {
        float g = Math.min(1.0F, Math.abs(f));
        return 1.0F - g * g * (3.0F - 2.0F * g);
    }

    private static float placeWidth(Reel.Place place, Reel.Metrics metrics) {
        if (place.settled()) {
            return metrics.width(place.label(place.t));
        }

        int i = (int) Math.floor(place.s);
        float f = place.s - i;
        return metrics.width(place.label(i)) * (1.0F - f) + metrics.width(place.label(i + 1)) * f;
    }

    public float width(Reel.Metrics metrics) {
        float f = 0.0F;
        int i = 0;

        for (int j = this.left.size(); i < j; i++) {
            f += placeWidth((Reel.Place) this.left.get(i), metrics);
        }

        i = 0;

        for (int k = this.right.size(); i < k; i++) {
            f += placeWidth((Reel.Place) this.right.get(i), metrics);
        }

        return f;
    }

    public void paint(
            long l,
            Reel.Metrics metrics,
            float f,
            float g,
            float h,
            float i,
            int j,
            Reel.Tint tint,
            NVGColor nVGColor) {
        int k = 0;

        for (int m = this.left.size() - 1; m >= 0; m--) {
            Reel.Place place = (Reel.Place) this.left.get(m);
            float n = placeWidth(place, metrics);
            k = this.paintPlace(l, metrics, place, f, n, g, h, i, j, tint, nVGColor, k);
            f += n;
        }

        int p = 0;

        for (int q = this.right.size(); p < q; p++) {
            Reel.Place place1 = (Reel.Place) this.right.get(p);
            float o = placeWidth(place1, metrics);
            k = this.paintPlace(l, metrics, place1, f, o, g, h, i, j, tint, nVGColor, k);
            f += o;
        }
    }

    private int paintPlace(
            long l,
            Reel.Metrics metrics,
            Reel.Place place,
            float f,
            float g,
            float h,
            float i,
            float j,
            int k,
            Reel.Tint tint,
            NVGColor nVGColor,
            int m) {
        String string = place.label(place.t);
        if (place.settled()) {
            if (!string.isEmpty()) {
                this.glyph(
                        l,
                        metrics,
                        string,
                        f + (g - metrics.advance(string)) * 0.5F,
                        h,
                        0.0F,
                        k,
                        1.0F,
                        tint,
                        nVGColor,
                        m);
            }
        } else {
            int n = (int) Math.floor(place.s);

            for (int o = n; o <= n + 1; o++) {
                String string1 = place.label(o);
                if (string1 != null && !string1.isEmpty()) {
                    float p = o - place.s;
                    float q = fade(p);
                    if (!(q <= 0.002F)) {
                        float r = metrics.width(string1);
                        this.glyph(
                                l,
                                metrics,
                                string1,
                                f + (g - r) * j + (r - metrics.advance(string1)) * 0.5F,
                                h,
                                p * i,
                                k,
                                q,
                                tint,
                                nVGColor,
                                m);
                    }
                }
            }
        }

        return m + string.length();
    }

    private void glyph(
            long l,
            Reel.Metrics metrics,
            String string,
            float f,
            float g,
            float h,
            int i,
            float j,
            Reel.Tint tint,
            NVGColor nVGColor,
            int k) {
        if (h != 0.0F) {
            NanoVG.nvgTranslate(l, 0.0F, h);
        }

        if (tint != null && string.length() > 1 && ascii(string)) {
            int m = 0;

            for (int n = string.length(); m < n; m++) {
                String string1 = glyph(string.charAt(m));
                draw(l, metrics, string1, f, g, tint.argb(k + m, this.chars), j, nVGColor);
                f += metrics.advance(string1);
            }
        } else {
            draw(
                    l,
                    metrics,
                    string,
                    f,
                    g,
                    tint != null ? tint.argb(k, this.chars) : i,
                    j,
                    nVGColor);
        }

        if (h != 0.0F) {
            NanoVG.nvgTranslate(l, 0.0F, -h);
        }
    }

    private static void draw(
            long l,
            Reel.Metrics metrics,
            String string,
            float f,
            float g,
            int i,
            float h,
            NVGColor nVGColor) {
        float j = (i >>> 24 & 0xFF) / 255.0F * h;
        if (!(j <= 0.002F)) {
            if (!ascii(string)) {
                int k = Math.round(j * 255.0F) << 24 | i & 16777215;
                ClarityDraw.text(
                        l,
                        metrics.face,
                        metrics.size,
                        metrics.spacing,
                        k,
                        metrics.align,
                        f,
                        g,
                        string,
                        j);
                metrics.bind(l);
            } else {
                NanoVG.nvgFillColor(
                        l,
                        NanoVG.nvgRGBAf(
                                (i >> 16 & 0xFF) / 255.0F,
                                (i >> 8 & 0xFF) / 255.0F,
                                (i & 0xFF) / 255.0F,
                                j,
                                nVGColor));
                NanoVG.nvgText(l, f, g, string);
            }
        }
    }

    private static boolean ascii(String string) {
        int i = 0;

        for (int j = string.length(); i < j; i++) {
            if (string.charAt(i) >= 128) {
                return false;
            }
        }

        return true;
    }

    public static Reel.Metrics metrics(long l, String string, float f, float g, int i) {
        Reel.Metrics metrics = null;

        for (Reel.Metrics metrics1 : METRICS) {
            if (metrics1 == null) {
                break;
            }

            if (metrics1.size == f && metrics1.spacing == g && metrics1.face.equals(string)) {
                metrics = metrics1;
                break;
            }
        }

        if (metrics == null) {
            metrics = new Reel.Metrics(string, f, g);
            NanoVG.nvgFontFace(l, string);
            NanoVG.nvgFontSize(l, f);
            NanoVG.nvgTextLetterSpacing(l, g);
            NanoVG.nvgTextAlign(l, 65);
            float[] h = ClarityDraw.BOUNDS;

            for (int j = 0; j < 10; j++) {
                metrics.digit[j] = NanoVG.nvgTextBounds(l, 0.0F, 0.0F, glyph((char) (48 + j)), h);
                metrics.cell = Math.max(metrics.cell, metrics.digit[j]);
            }

            float[] k = new float[1];
            float[] m = new float[1];
            float[] n = new float[1];
            NanoVG.nvgTextMetrics(l, k, m, n);
            metrics.asc = k[0];
            metrics.desc = m[0];
            METRICS[metricsNext] = metrics;
            metricsNext = (metricsNext + 1) % METRICS.length;
        }

        metrics.vg = l;
        metrics.align = 1 | i;
        return metrics;
    }

    public static void onContextDestroyed() {
        Arrays.fill(METRICS, null);
        metricsNext = 0;
    }

    public static final class Metrics {
        final String face;
        final float size;
        final float spacing;
        final float[] digit = new float[10];
        final HashMap<String, Float> runs = new HashMap<>();
        float cell;
        float asc;
        float desc;
        int align;
        private long vg;

        private Metrics(String string, float f, float g) {
            this.face = string;
            this.size = f;
            this.spacing = g;
        }

        void bind(long l) {
            NanoVG.nvgFontFace(l, this.face);
            NanoVG.nvgFontSize(l, this.size);
            NanoVG.nvgTextLetterSpacing(l, this.spacing);
            NanoVG.nvgTextAlign(l, this.align);
        }

        private float measure(long l, String string) {
            Float float_ = (Float) this.runs.get(string);
            if (float_ != null) {
                return float_;
            }

            if (this.runs.size() > 96) {
                this.runs.clear();
            }

            float f = ClarityDraw.textWidth(l, this.face, this.size, this.spacing, string);
            this.runs.put(string, f);
            this.bind(l);
            return f;
        }

        float advance(String string) {
            if (string.length() == 1) {
                char c = string.charAt(0);
                if (c >= '0' && c <= '9') {
                    return this.digit[c - '0'];
                }
            }

            return this.measure(this.vg, string);
        }

        float width(String string) {
            if (string != null && !string.isEmpty()) {
                if (string.length() == 1) {
                    char c = string.charAt(0);
                    if (c >= '0' && c <= '9') {
                        return HudStyle.islands() ? this.digit[c - '0'] : this.cell;
                    }
                }

                return this.measure(this.vg, string);
            } else {
                return 0.0F;
            }
        }

        public float baseline(int i, float f) {
            if ((i & 8) != 0) {
                return f + this.asc;
            } else if ((i & 16) != 0) {
                return f + (this.asc + this.desc) * 0.5F;
            } else {
                return (i & 32) != 0 ? f + this.desc : f;
            }
        }
    }

    private static final class Place {
        final String[] lab = new String[4];
        int t;
        float s;
        float from;
        float u = 1.0F;

        String label(int i) {
            return this.lab[i & 3];
        }

        boolean settled() {
            return this.s == this.t;
        }

        void set(String string, int i, boolean bl) {
            if (!bl) {
                this.lab[this.t & 3] = string;
                this.s = this.t;
                this.u = 1.0F;
            } else {
                int j = i;
                float f = this.t - this.s;
                if (Math.abs(f) > 1.0E-4F) {
                    j = f > 0.0F ? 1 : -1;
                }

                this.t += j;
                this.lab[this.t & 3] = string;
                if (Math.abs(this.t - this.s) > 2.0F) {
                    this.s = this.t;
                    this.u = 1.0F;
                } else {
                    this.from = this.s;
                    this.u = 0.0F;
                }
            }
        }

        void step(float f) {
            this.u += f / 0.12F;
            if (this.u >= 1.0F) {
                this.u = 1.0F;
                this.s = this.t;
            } else {
                float g = 1.0F - this.u;
                this.s = this.from + (this.t - this.from) * (1.0F - g * g * g);
            }
        }
    }

    public interface Tint {
        int argb(int i, int j);
    }
}
