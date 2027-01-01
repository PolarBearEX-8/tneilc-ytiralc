package dev.clarity.clickgui;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.nvg.HudStyle;
import dev.clarity.nvg.RichText;
import dev.clarity.util.ClResource;
import org.lwjgl.BufferUtils;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;

public final class NvgCanvas implements Canvas {
    private final long vg;
    private final NVGColor c1 = NVGColor.create();
    private final NVGColor c2 = NVGColor.create();
    private final NVGPaint paint = NVGPaint.create();
    private final Deque<Float> alphaStack = new ArrayDeque<>();
    private final float[] xf = new float[6];
    private float alpha = 1.0F;
    private int fbW;
    private int fbH;
    private int glassImg = 0;
    private int glassTex = 0;
    private int glassW = 0;
    private int glassH = 0;
    public Predicate<String> iconSource;
    private final List<NvgCanvas.Icon> icons = new ArrayList<>();
    private boolean crisp = true;
    private boolean hudStyled = false;
    private String famKey = "inter";
    private int snapImg = 0;
    private int snapTex = 0;
    private int snapW = 0;
    private int snapH = 0;
    GuiGlass liquid;
    private int glassSrcTex;
    private int glassSrcW;
    private int glassSrcH;
    private final Map<String, Integer> images = new HashMap<>();
    private final Map<String, int[]> byteImages = new HashMap<>();
    private final float[] bounds = new float[4];

    public NvgCanvas(long l) {
        this.vg = l;
    }

    public void begin(int i, int j) {
        this.fbW = i;
        this.fbH = j;
        this.alpha = 1.0F;
        this.alphaStack.clear();
        this.icons.clear();
    }

    public List<NvgCanvas.Icon> icons() {
        return this.icons;
    }

    public void recordStack(Object object, String string, float f, float g, float h, int i) {
        NanoVG.nvgCurrentTransform(this.vg, this.xf);
        float j = this.xf[0];
        float k = this.xf[3];
        float l = this.xf[4];
        float m = this.xf[5];
        this.icons.add(
                new NvgCanvas.Icon(
                        string,
                        object,
                        j * f + l,
                        k * g + m,
                        h * j,
                        -100000.0F,
                        -100000.0F,
                        100000.0F,
                        100000.0F,
                        this.alpha,
                        i));
    }

    public float[] toPixels(float f, float g, float h, float i) {
        NanoVG.nvgCurrentTransform(this.vg, this.xf);
        return new float[] {
            this.xf[0] * f + this.xf[4], this.xf[3] * g + this.xf[5], this.xf[0] * h, this.xf[3] * i
        };
    }

    @Override
    public boolean itemIcon(
            String string, float f, float g, float h, float i, float j, float k, float l) {
        Predicate<String> predicate = this.iconSource;
        if (predicate != null && predicate.test(string)) {
            NanoVG.nvgCurrentTransform(this.vg, this.xf);
            float m = this.xf[0];
            float n = this.xf[3];
            float o = this.xf[4];
            float p = this.xf[5];
            float q = m * f + o;
            float r = n * g + p;
            float s = Math.max(-100000.0F, m * i + o);
            float t = Math.max(-100000.0F, n * j + p);
            float u = Math.min(100000.0F, m * (i + k) + o);
            float v = Math.min(100000.0F, n * (j + l) + p);
            this.icons.add(
                    new NvgCanvas.Icon(string, null, q, r, h * m, s, t, u, v, this.alpha, -1));
            return true;
        } else {
            return false;
        }
    }

    public void setCrisp(boolean bl) {
        this.crisp = bl;
    }

    public void setHudStyled(boolean bl) {
        this.hudStyled = bl;
    }

    @Override
    public void setFontFamily(String string) {
        this.famKey = ClarityFonts.key(string);
    }

    private String face(String string) {
        if ("inter".equals(this.famKey)) {
            return string;
        } else if ("inter-med".equals(string)) {
            String string1 = String.valueOf(this.famKey);
            return string1 + "-med";
        } else if ("inter-sb".equals(string)) {
            String string2 = String.valueOf(this.famKey);
            return string2 + "-sb";
        } else {
            return "inter".equals(string) ? this.famKey : string;
        }
    }

    void setSnapshot(int i, int j, int k) {
        if (this.snapImg == 0 || this.snapTex != i || this.snapW != j || this.snapH != k) {
            if (this.snapImg != 0) {
                NanoVG.nvgDeleteImage(this.vg, this.snapImg);
            }

            this.snapImg =
                    i == 0 ? 0 : NanoVGGL3.nvglCreateImageFromHandle(this.vg, i, j, k, 65560);
            this.snapTex = i;
            this.snapW = j;
            this.snapH = k;
        }
    }

    void forgetSnapshot() {
        this.snapImg = 0;
        this.snapTex = 0;
    }

    @Override
    public boolean hasSnapshot() {
        return this.snapImg != 0;
    }

    @Override
    public void snapPiece(float[] f, float g, float h, float i) {
        if (this.snapImg != 0 && f.length >= 6) {
            NanoVG.nvgImagePattern(
                    this.vg,
                    0.0F,
                    0.0F,
                    g,
                    h,
                    0.0F,
                    this.snapImg,
                    Math.max(0.0F, Math.min(1.0F, i * this.alpha)),
                    this.paint);
            this.polyPath(f);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void snapHole(float f, float g, float h, float i, float j, float k) {
        if (this.snapImg != 0) {
            NanoVG.nvgImagePattern(
                    this.vg,
                    0.0F,
                    0.0F,
                    i,
                    j,
                    0.0F,
                    this.snapImg,
                    Math.max(0.0F, Math.min(1.0F, k * this.alpha)),
                    this.paint);
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgRect(this.vg, 0.0F, 0.0F, i, j);
            NanoVG.nvgCircle(this.vg, f, g, h);
            NanoVG.nvgPathWinding(this.vg, 2);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void strokePoly(float[] f, float g, int i) {
        if (f.length >= 6) {
            this.polyPath(f);
            NanoVG.nvgStrokeWidth(this.vg, g);
            NanoVG.nvgStrokeColor(this.vg, this.col(i, this.c1));
            NanoVG.nvgStroke(this.vg);
        }
    }

    @Override
    public void fillPoly(float[] f, int i) {
        if (f.length >= 6) {
            this.polyPath(f);
            NanoVG.nvgFillColor(this.vg, this.col(i, this.c1));
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void strokeLines(float[] f, boolean bl, float g, int i) {
        if (f.length >= 4) {
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgMoveTo(this.vg, f[0], f[1]);

            for (int b = 2; b + 1 < f.length; b += 2) {
                NanoVG.nvgLineTo(this.vg, f[b], f[b + 1]);
            }

            if (bl) {
                NanoVG.nvgClosePath(this.vg);
            }

            NanoVG.nvgLineCap(this.vg, 1);
            NanoVG.nvgLineJoin(this.vg, 1);
            NanoVG.nvgStrokeWidth(this.vg, g);
            NanoVG.nvgStrokeColor(this.vg, this.col(i, this.c1));
            NanoVG.nvgStroke(this.vg);
            NanoVG.nvgLineJoin(this.vg, 4);
        }
    }

    private void polyPath(float[] f) {
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgMoveTo(this.vg, f[0], f[1]);

        for (int b = 2; b + 1 < f.length; b += 2) {
            NanoVG.nvgLineTo(this.vg, f[b], f[b + 1]);
        }

        NanoVG.nvgClosePath(this.vg);
    }

    @Override
    public void rotate(float f) {
        NanoVG.nvgRotate(this.vg, f);
    }

    @Override
    public void scale2(float f, float g) {
        NanoVG.nvgScale(this.vg, f, g);
    }

    @Override
    public boolean logo(float f, float g, float h, int i, float j) {
        Integer integer = (Integer) this.images.get("clarity_logo");
        if (integer == null) {
            this.image("clarity_logo", f, g, 0.0F, 0.0F, 0.0F);
            integer = (Integer) this.images.get("clarity_logo");
        }

        if (integer != null && integer > 0) {
            NanoVG.nvgImagePattern(this.vg, f, g, h, h, 0.0F, integer, 1.0F, this.paint);
            this.paint.innerColor(this.col(Theme.a(i, j), this.c1));
            this.paint.outerColor(this.col(Theme.a(i, j), this.c2));
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgRect(this.vg, f, g, h, h);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
            return true;
        } else {
            return false;
        }
    }

    private NVGColor col(int i, NVGColor nVGColor) {
        float f = (i >>> 24 & 0xFF) / 255.0F * this.alpha;
        return NanoVG.nvgRGBAf(
                (i >> 16 & 0xFF) / 255.0F,
                (i >> 8 & 0xFF) / 255.0F,
                (i & 0xFF) / 255.0F,
                Math.max(0.0F, Math.min(1.0F, f)),
                nVGColor);
    }

    @Override
    public void save() {
        NanoVG.nvgSave(this.vg);
        this.alphaStack.push(this.alpha);
    }

    @Override
    public void restore() {
        NanoVG.nvgRestore(this.vg);
        this.alpha = this.alphaStack.isEmpty() ? 1.0F : (Float) this.alphaStack.pop();
    }

    @Override
    public void translate(float f, float g) {
        NanoVG.nvgTranslate(this.vg, f, g);
    }

    @Override
    public void scale(float f) {
        NanoVG.nvgScale(this.vg, f, f);
    }

    @Override
    public void alpha(float f) {
        this.alpha = this.alpha * Math.max(0.0F, Math.min(1.0F, f));
    }

    @Override
    public void scissor(float f, float g, float h, float i) {
        NanoVG.nvgIntersectScissor(this.vg, f, g, Math.max(0.0F, h), Math.max(0.0F, i));
    }

    private void path(float f, float g, float h, float i, float j) {
        NanoVG.nvgBeginPath(this.vg);
        j = Math.min(j, Math.min(h, i) / 2.0F);
        if (j <= 0.01F) {
            NanoVG.nvgRect(this.vg, f, g, h, i);
        } else {
            NanoVG.nvgRoundedRect(this.vg, f, g, h, i, j);
        }
    }

    @Override
    public void rect(float f, float g, float h, float i, float j, int k) {
        if (!(h <= 0.0F) && !(i <= 0.0F)) {
            this.path(f, g, h, i, j);
            NanoVG.nvgFillColor(this.vg, this.col(k, this.c1));
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void gradient(float f, float g, float h, float i, float j, int k, int l, boolean bl) {
        if (!(h <= 0.0F) && !(i <= 0.0F)) {
            NanoVG.nvgLinearGradient(
                    this.vg,
                    f,
                    g,
                    bl ? f + h : f,
                    bl ? g : g + i,
                    this.col(k, this.c1),
                    this.col(l, this.c2),
                    this.paint);
            this.path(f, g, h, i, j);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void stroke(float f, float g, float h, float i, float j, float k, int l) {
        this.path(f, g, h, i, j);
        NanoVG.nvgStrokeWidth(this.vg, k);
        NanoVG.nvgStrokeColor(this.vg, this.col(l, this.c1));
        NanoVG.nvgStroke(this.vg);
    }

    @Override
    public void strokeGradient(float f, float g, float h, float i, float j, float k, int l, int m) {
        NanoVG.nvgLinearGradient(
                this.vg,
                f,
                g,
                f + h,
                g + i,
                this.col(l, this.c1),
                this.col(m, this.c2),
                this.paint);
        this.path(f, g, h, i, j);
        NanoVG.nvgStrokeWidth(this.vg, k);
        NanoVG.nvgStrokePaint(this.vg, this.paint);
        NanoVG.nvgStroke(this.vg);
    }

    @Override
    public void radial(
            float f, float g, float h, float i, float j, float k, float l, float m, int n, int o) {
        if (!(h <= 0.0F) && !(i <= 0.0F) && !(m <= 0.0F)) {
            NanoVG.nvgRadialGradient(
                    this.vg, k, l, 0.0F, m, this.col(n, this.c1), this.col(o, this.c2), this.paint);
            this.path(f, g, h, i, j);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public void shadow(float f, float g, float h, float i, float j, float k, int l) {
        NanoVG.nvgBoxGradient(
                this.vg,
                f,
                g,
                h,
                i,
                j,
                k,
                this.col(l, this.c1),
                this.col(l & 16777215, this.c2),
                this.paint);
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgRect(this.vg, f - k * 1.5F, g - k * 1.5F, h + k * 3.0F, i + k * 3.0F);
        NanoVG.nvgFillPaint(this.vg, this.paint);
        NanoVG.nvgFill(this.vg);
    }

    @Override
    public void glass(float f, float g, float h, float i, float j, float k) {
        int l = this.glassImage();
        if (l != 0) {
            NanoVG.nvgCurrentTransform(this.vg, this.xf);
            float m = this.xf[0];
            float n = this.xf[3];
            float o = this.xf[4];
            float p = this.xf[5];
            if (!(Math.abs(m) < 1.0E-6F) && !(Math.abs(n) < 1.0E-6F)) {
                NanoVG.nvgImagePattern(
                        this.vg,
                        -o / m,
                        -p / n,
                        this.fbW / m,
                        this.fbH / n,
                        0.0F,
                        l,
                        Math.max(0.0F, Math.min(1.0F, k * this.alpha)),
                        this.paint);
                this.path(f, g, h, i, j);
                NanoVG.nvgFillPaint(this.vg, this.paint);
                NanoVG.nvgFill(this.vg);
            }
        }
    }

    @Override
    public void liquid(
            float f,
            float g,
            float h,
            float i,
            float j,
            int k,
            int l,
            float m,
            int n,
            float o,
            float[] p) {
        if (this.liquid == null
                || !this.liquid.add(
                        this.vg,
                        f,
                        g,
                        h,
                        i,
                        j,
                        k,
                        l,
                        m,
                        n,
                        o,
                        p[0],
                        p[1],
                        p[2],
                        p[3],
                        this.alpha,
                        this.paint)) {
            Canvas.super.liquid(f, g, h, i, j, k, l, m, n, o, p);
        }
    }

    void setGlassSource(int i, int j, int k) {
        this.glassSrcTex = i;
        this.glassSrcW = j;
        this.glassSrcH = k;
    }

    private int glassImage() {
        int i = this.glassSrcTex;
        if (i == 0) {
            return 0;
        }

        int j = this.glassSrcW;
        int k = this.glassSrcH;
        if (this.glassImg != 0 && this.glassTex == i && this.glassW == j && this.glassH == k) {
            return this.glassImg;
        }

        if (this.glassImg != 0) {
            NanoVG.nvgDeleteImage(this.vg, this.glassImg);
        }

        this.glassImg = NanoVGGL3.nvglCreateImageFromHandle(this.vg, i, j, k, 65544);
        this.glassTex = i;
        this.glassW = j;
        this.glassH = k;
        return this.glassImg;
    }

    void forgetImages() {
        this.glassImg = 0;
        this.glassTex = 0;
        this.forgetSnapshot();
    }

    @Override
    public void image(String string, float f, float g, float h, float i, float j) {
        Integer integer = (Integer) this.images.get(string);
        if (integer == null) {
            integer = 0;

            try {
                String string1 = String.valueOf(string);

                try (InputStream inputStream =
                        ClResource.stream(NvgCanvas.class, "/assets/clarity/textures/fx/" + string1 + ".png")) {
                    if (inputStream != null) {
                        byte[] b = inputStream.readAllBytes();
                        ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
                        byteBuffer.put(b).flip();
                        integer = NanoVG.nvgCreateImageMem(this.vg, 1, byteBuffer);
                    }
                }
            } catch (Throwable throwable1) {
            }

            this.images.put(string, integer);
        }

        if (integer != null && integer > 0 && !(h <= 0.0F) && !(i <= 0.0F)) {
            NanoVG.nvgImagePattern(
                    this.vg,
                    f,
                    g,
                    h,
                    i,
                    0.0F,
                    integer,
                    Math.max(0.0F, Math.min(1.0F, j * this.alpha)),
                    this.paint);
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgRect(this.vg, f, g, h, i);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
        }
    }

    @Override
    public boolean imageBytes(
            String string, byte[] b, float f, float g, float h, float i, float j, float k) {
        if (b != null && b.length != 0 && !(h <= 0.0F) && !(i <= 0.0F)) {
            int l = Arrays.hashCode(b);
            int[] m = (int[]) this.byteImages.get(string);
            if (m == null || m[1] != l) {
                if (m != null && m[0] > 0) {
                    NanoVG.nvgDeleteImage(this.vg, m[0]);
                }

                int n = 0;

                try {
                    ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
                    byteBuffer.put(b).flip();
                    n = NanoVG.nvgCreateImageMem(this.vg, 1, byteBuffer);
                } catch (Throwable throwable) {
                }

                m = new int[] {n, l};
                if (this.byteImages.size() > 256) {
                    for (int[] o : this.byteImages.values()) {
                        if (o[0] > 0) {
                            NanoVG.nvgDeleteImage(this.vg, o[0]);
                        }
                    }

                    this.byteImages.clear();
                }

                this.byteImages.put(string, m);
            }

            if (m[0] <= 0) {
                return false;
            }

            NanoVG.nvgImagePattern(
                    this.vg,
                    f,
                    g,
                    h,
                    i,
                    0.0F,
                    m[0],
                    Math.max(0.0F, Math.min(1.0F, k * this.alpha)),
                    this.paint);
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgRoundedRect(this.vg, f, g, h, i, j);
            NanoVG.nvgFillPaint(this.vg, this.paint);
            NanoVG.nvgFill(this.vg);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void circle(float f, float g, float h, int i) {
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgCircle(this.vg, f, g, h);
        NanoVG.nvgFillColor(this.vg, this.col(i, this.c1));
        NanoVG.nvgFill(this.vg);
    }

    @Override
    public void ring(float f, float g, float h, float i, int j) {
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgCircle(this.vg, f, g, h);
        NanoVG.nvgStrokeWidth(this.vg, i);
        NanoVG.nvgStrokeColor(this.vg, this.col(j, this.c1));
        NanoVG.nvgStroke(this.vg);
    }

    @Override
    public void arc(float f, float g, float h, float i, float j, float k, int l) {
        if (!(k <= 0.05F)) {
            NanoVG.nvgBeginPath(this.vg);
            NanoVG.nvgArc(this.vg, f, g, h, i, j, 2);
            NanoVG.nvgLineCap(this.vg, 1);
            NanoVG.nvgStrokeWidth(this.vg, k);
            NanoVG.nvgStrokeColor(this.vg, this.col(l, this.c1));
            NanoVG.nvgStroke(this.vg);
        }
    }

    @Override
    public void line(float f, float g, float h, float i, float j, int k) {
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgMoveTo(this.vg, f, g);
        NanoVG.nvgLineTo(this.vg, h, i);
        NanoVG.nvgLineCap(this.vg, 1);
        NanoVG.nvgStrokeWidth(this.vg, j);
        NanoVG.nvgStrokeColor(this.vg, this.col(k, this.c1));
        NanoVG.nvgStroke(this.vg);
    }

    @Override
    public void glow(float f, float g, float h, int i) {
        NanoVG.nvgRadialGradient(
                this.vg,
                f,
                g,
                0.0F,
                h,
                this.col(i, this.c1),
                this.col(i & 16777215, this.c2),
                this.paint);
        NanoVG.nvgBeginPath(this.vg);
        NanoVG.nvgCircle(this.vg, f, g, h);
        NanoVG.nvgFillPaint(this.vg, this.paint);
        NanoVG.nvgFill(this.vg);
    }

    @Override
    public float text(String string, float f, float g, float h, int i, int j, String string1) {
        if (string1 == null || string1.isEmpty()) {
            return 0.0F;
        }

        if (this.hudStyled && HudStyle.inElement()) {
            int k =
                    Math.round(
                            Math.max(0.0F, Math.min(1.0F, (j >>> 24 & 0xFF) / 255.0F * this.alpha))
                                    * 255.0F);
            return HudStyle.drawText(
                            this.vg,
                            this.face(string),
                            f,
                            0.0F,
                            k << 24 | j & 16777215,
                            i,
                            g,
                            h,
                            string1)
                    - g;
        }

        NanoVG.nvgFontFace(this.vg, this.face(string));
        NanoVG.nvgFontSize(this.vg, f);
        NanoVG.nvgTextAlign(this.vg, i);
        NanoVG.nvgFillColor(this.vg, this.col(j, this.c1));
        if (this.crisp) {
            NanoVG.nvgCurrentTransform(this.vg, this.xf);
            if (Math.abs(this.xf[1]) < 1.0E-5F
                    && Math.abs(this.xf[2]) < 1.0E-5F
                    && Math.abs(this.xf[0]) > 1.0E-4F
                    && Math.abs(this.xf[3]) > 1.0E-4F) {
                g = (Math.round(this.xf[0] * g + this.xf[4]) - this.xf[4]) / this.xf[0];
                h = (Math.round(this.xf[3] * h + this.xf[5]) - this.xf[5]) / this.xf[3];
            }
        }

        Object object = RichText.prepare(string1);
        if (object instanceof RichText.Layout layout) {
            try {
                return RichText.draw(
                                this.vg,
                                layout,
                                g,
                                h,
                                i,
                                f,
                                (j >>> 24 & 0xFF) / 255.0F * this.alpha)
                        - g;
            } catch (Throwable throwable) {
                RichText.emojiFailed(throwable);
                NanoVG.nvgFontFace(this.vg, this.face(string));
                NanoVG.nvgFontSize(this.vg, f);
                NanoVG.nvgTextAlign(this.vg, i);
                NanoVG.nvgFillColor(this.vg, this.col(j, this.c1));
                object = RichText.prepare(string1);
            }
        }

        float l =
                NanoVG.nvgText(this.vg, g, h, object instanceof String string2 ? string2 : string1);
        return l - g;
    }

    @Override
    public float number(
            String string,
            float f,
            float g,
            float h,
            int i,
            int j,
            String string1,
            boolean bl,
            String string2) {
        if (string2 == null || string2.isEmpty()) {
            return 0.0F;
        } else if (this.hudStyled && HudStyle.inElement()) {
            int k =
                    Math.round(
                            Math.max(0.0F, Math.min(1.0F, (j >>> 24 & 0xFF) / 255.0F * this.alpha))
                                    * 255.0F);
            return HudStyle.drawNumber(
                            this.vg,
                            this.face(string),
                            f,
                            0.0F,
                            k << 24 | j & 16777215,
                            i,
                            g,
                            h,
                            string1,
                            bl,
                            string2)
                    - g;
        } else {
            return this.text(string, f, g, h, i, j, string2);
        }
    }

    @Override
    public float numberWidth(String string, float f, String string1, boolean bl, String string2) {
        if (string2 == null || string2.isEmpty()) {
            return 0.0F;
        } else {
            return this.hudStyled && HudStyle.inElement()
                    ? HudStyle.numberWidth(
                            this.vg, this.face(string), f, 0.0F, string1, bl, string2)
                    : this.textWidth(string, f, string2);
        }
    }

    @Override
    public float textWidth(String string, float f, String string1) {
        if (string1 == null || string1.isEmpty()) {
            return 0.0F;
        }

        if (this.hudStyled && HudStyle.inElement()) {
            return HudStyle.textWidth(this.vg, this.face(string), f, 0.0F, string1);
        }

        NanoVG.nvgFontFace(this.vg, this.face(string));
        NanoVG.nvgFontSize(this.vg, f);
        NanoVG.nvgTextAlign(this.vg, 65);
        Object object = RichText.prepare(string1);
        if (object instanceof RichText.Layout layout) {
            try {
                return RichText.width(this.vg, layout, f);
            } catch (Throwable throwable) {
                RichText.emojiFailed(throwable);
                object = RichText.prepare(string1);
            }
        }

        return NanoVG.nvgTextBounds(
                this.vg,
                0.0F,
                0.0F,
                object instanceof String string2 ? string2 : string1,
                this.bounds);
    }

    public record Icon(
            String id,
            Object stack,
            float x,
            float y,
            float size,
            float cx0,
            float cy0,
            float cx1,
            float cy1,
            float alpha,
            int group) {}
}
