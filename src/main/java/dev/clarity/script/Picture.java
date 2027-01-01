package dev.clarity.script;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import need.clarity.lib.luau.LuaError;
import dev.clarity.util.ClResource;
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class Picture {
    static final int MAX = 2048;
    private static final Map<String, Picture.Face> FACES = new HashMap<>();
    final int w;
    final int h;
    final int[] px;
    boolean smooth = true;
    boolean dirty = true;
    boolean closed;
    private boolean checked;
    private boolean see;
    int tex;
    int nvg;
    long nvgOwner;

    Picture(int i, int j) {
        if (i >= 1 && j >= 1 && i <= 2048 && j <= 2048) {
            this.w = i;
            this.h = j;
            this.px = new int[i * j];
        } else {
            throw new LuaError("An image can be 1 to 2048 pixels wide and tall");
        }
    }

    static Picture decode(byte[] b) {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);
        ByteBuffer byteBuffer1 = null;

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(byteBuffer, intBuffer, intBuffer1, intBuffer2)) {
                throw new LuaError("That is not a PNG or JPG image");
            }

            if (intBuffer.get(0) > 2048 || intBuffer1.get(0) > 2048) {
                int j = intBuffer.get(0);
                String string1 = String.valueOf(intBuffer1.get(0));
                String string = String.valueOf(j);
                throw new LuaError("The image is " + string + " by " + string1 + ". It can be at most 2048 by 2048");
            }

            byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                throw new LuaError("The image could not be read");
            }

            Picture picture = new Picture(intBuffer.get(0), intBuffer1.get(0));

            for (int i = 0; i < picture.px.length; i++) {
                picture.px[i] =
                        (byteBuffer1.get(i * 4 + 3) & 255) << 24
                                | (byteBuffer1.get(i * 4) & 255) << 16
                                | (byteBuffer1.get(i * 4 + 1) & 255) << 8
                                | byteBuffer1.get(i * 4 + 2) & 255;
            }

            return picture;
        } finally {
            if (byteBuffer1 != null) {
                STBImage.stbi_image_free(byteBuffer1);
            }

            MemoryUtil.memFree(byteBuffer);
        }
    }

    int get(int i, int j) {
        return i >= 0 && j >= 0 && i < this.w && j < this.h ? this.px[j * this.w + i] : 0;
    }

    void set(int i, int j, int k) {
        if (i >= 0 && j >= 0 && i < this.w && j < this.h) {
            this.px[j * this.w + i] = k;
            this.dirty = true;
            this.checked = false;
        }
    }

    boolean clearPixels() {
        if (!this.checked) {
            this.see = false;

            for (int i : this.px) {
                int j = i >>> 24;
                if (j > 5 && j < 250) {
                    this.see = true;
                    break;
                }
            }

            this.checked = true;
        }

        return this.see;
    }

    void fill(int i) {
        Arrays.fill(this.px, i);
        this.dirty = true;
        this.checked = false;
    }

    void blend(int i, int j, int k, double d) {
        if (i >= 0 && j >= 0 && i < this.w && j < this.h && !(d <= 0.0)) {
            double e = (k >>> 24) / 255.0 * Math.min(1.0, d);
            int l = this.px[j * this.w + i];
            double f = (l >>> 24) / 255.0 * (1.0 - e);
            double g = e + f;
            if (!(g <= 0.0)) {
                int m = (int) Math.round(((k >> 16 & 0xFF) * e + (l >> 16 & 0xFF) * f) / g);
                int n = (int) Math.round(((k >> 8 & 0xFF) * e + (l >> 8 & 0xFF) * f) / g);
                int o = (int) Math.round(((k & 0xFF) * e + (l & 0xFF) * f) / g);
                this.px[j * this.w + i] = (int) Math.round(g * 255.0) << 24 | m << 16 | n << 8 | o;
            }
        }
    }

    void shape(double d, double e, double f, double g, int i, Picture.Shape shape) {
        int j = (int) Math.max(0.0, Math.floor(d - 1.0));
        int k = (int) Math.max(0.0, Math.floor(e - 1.0));
        int l = (int) Math.min(this.w - 1, Math.ceil(f + 1.0));
        int m = (int) Math.min(this.h - 1, Math.ceil(g + 1.0));

        for (int n = k; n <= m; n++) {
            for (int o = j; o <= l; o++) {
                this.blend(o, n, i, 0.5 - shape.at(o + 0.5, n + 0.5));
            }
        }

        this.dirty = true;
        this.checked = false;
    }

    void rect(double d, double e, double f, double g, int i, double h) {
        double j = d + f / 2.0;
        double k = e + g / 2.0;
        double l = Math.max(0.0, Math.min(h, Math.min(f, g) / 2.0));
        this.shape(
                d,
                e,
                d + f,
                e + g,
                i,
                (r, s) -> {
                    double t = Math.abs(r - j) - f / 2.0 + l;
                    double u = Math.abs(s - k) - g / 2.0 + l;
                    return Math.hypot(Math.max(t, 0.0), Math.max(u, 0.0))
                            + Math.min(Math.max(t, u), 0.0)
                            - l;
                });
    }

    void circle(double d, double e, double f, int i) {
        this.shape(d - f, e - f, d + f, e + f, i, (k, l) -> Math.hypot(k - d, l - e) - f);
    }

    void line(double d, double e, double f, double g, double h, int i) {
        double j = f - d;
        double k = g - e;
        double l = Math.max(1.0E-9, j * j + k * k);
        double m = h / 2.0;
        this.shape(
                Math.min(d, f) - m,
                Math.min(e, g) - m,
                Math.max(d, f) + m,
                Math.max(e, g) + m,
                i,
                (t, u) -> {
                    double v = Math.max(0.0, Math.min(1.0, ((t - d) * j + (u - e) * k) / l));
                    return Math.hypot(t - d - j * v, u - e - k * v) - m;
                });
    }

    void polygon(double[] d, int i) {
        double e = 1.0E9;
        double f = 1.0E9;
        double g = -1.0E9;
        double hx = -1.0E9;

        for (int b = 0; b < d.length; b += 2) {
            e = Math.min(e, d[b]);
            g = Math.max(g, d[b]);
            f = Math.min(f, d[b + 1]);
            hx = Math.max(hx, d[b + 1]);
        }

        this.shape(
                e,
                f,
                g,
                hx,
                i,
                (k, l) -> {
                    double m = 1.0E18;
                    boolean bl = false;
                    int c = 0;
                    int n = d.length - 2;

                    while (c < d.length) {
                        double o = d[n] - d[c];
                        double p = d[n + 1] - d[c + 1];
                        double q = k - d[c];
                        double r = l - d[c + 1];
                        double s =
                                Math.max(
                                        0.0,
                                        Math.min(
                                                1.0,
                                                (q * o + r * p)
                                                        / Math.max(1.0E-12, o * o + p * p)));
                        m = Math.min(m, (q - o * s) * (q - o * s) + (r - p * s) * (r - p * s));
                        if (d[c + 1] > l != d[n + 1] > l
                                && k
                                        < (d[n] - d[c]) * (l - d[c + 1]) / (d[n + 1] - d[c + 1])
                                                + d[c]) {
                            bl = !bl;
                        }

                        n = c;
                        c += 2;
                    }

                    return (bl ? -1 : 1) * Math.sqrt(m);
                });
    }

    private static Picture.Face face(String string) {
        String string1 =
                switch (string) {
                    case "regular" ->
                            "Inter-Regular";
                    case "medium" ->
                            "Inter-Medium";
                    case "bold" ->
                            "Inter-SemiBold";
                    case "mono" ->
                            "JetBrainsMono-SemiBold";
                    default -> throw new LuaError("Fonts for images are regular, medium, bold and mono");
                };
        return FACES.computeIfAbsent(
                string1,
                string2 -> {
                    try {
                        String string3 = String.valueOf(string2);

                        try (InputStream inputStream =
                                ClResource.stream(
                                        Picture.class, "/assets/clarity/fonts/" + string3 + ".ttf")) {
                            byte[] b = inputStream.readAllBytes();
                            ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length).put(b).flip();
                            STBTTFontinfo sTBTTFontinfo = STBTTFontinfo.create();
                            if (!STBTruetype.stbtt_InitFont(sTBTTFontinfo, byteBuffer)) {
                                throw new LuaError("The font could not be read");
                            } else {
                                return new Picture.Face(sTBTTFontinfo, byteBuffer);
                            }
                        }
                    } catch (IOException | NullPointerException iOException) {
                        throw new LuaError("The font could not be read");
                    }
                });
    }

    double text(double d, double e, String string, double f, int i, String string1, boolean bl) {
        if (string.length() > 200) {
            throw new LuaError("The text can be at most 200 letters long");
        }

        if (!(f < 2.0) && !(f > 1024.0)) {
            STBTTFontinfo sTBTTFontinfo = face(string1).info;
            float g = STBTruetype.stbtt_ScaleForPixelHeight(sTBTTFontinfo, (float) f);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.mallocInt(1);
                IntBuffer intBuffer1 = memoryStack.mallocInt(1);
                IntBuffer intBuffer2 = memoryStack.mallocInt(1);
                IntBuffer intBuffer3 = memoryStack.mallocInt(1);
                IntBuffer intBuffer4 = memoryStack.mallocInt(1);
                IntBuffer intBuffer5 = memoryStack.mallocInt(1);
                STBTruetype.stbtt_GetFontVMetrics(sTBTTFontinfo, intBuffer, null, null);
                double hx = e + intBuffer.get(0) * g;
                int[] j = string.codePoints().toArray();

                for (int k = 0; k < j.length; k++) {
                    STBTruetype.stbtt_GetCodepointHMetrics(
                            sTBTTFontinfo, j[k], intBuffer, intBuffer1);
                    if (bl) {
                        int l = (int) Math.floor(d);
                        int m = (int) Math.floor(hx);
                        float n = (float) (d - l);
                        float o = (float) (hx - m);
                        STBTruetype.stbtt_GetCodepointBitmapBoxSubpixel(
                                sTBTTFontinfo,
                                j[k],
                                g,
                                g,
                                n,
                                o,
                                intBuffer2,
                                intBuffer3,
                                intBuffer4,
                                intBuffer5);
                        int p = intBuffer4.get(0) - intBuffer2.get(0);
                        int q = intBuffer5.get(0) - intBuffer3.get(0);
                        if (p > 0 && q > 0) {
                            ByteBuffer byteBuffer = MemoryUtil.memAlloc(p * q);

                            try {
                                STBTruetype.stbtt_MakeCodepointBitmapSubpixel(
                                        sTBTTFontinfo, byteBuffer, p, q, p, g, g, n, o, j[k]);

                                for (int r = 0; r < q; r++) {
                                    for (int s = 0; s < p; s++) {
                                        this.blend(
                                                l + intBuffer2.get(0) + s,
                                                m + intBuffer3.get(0) + r,
                                                i,
                                                (byteBuffer.get(r * p + s) & 0xFF) / 255.0);
                                    }
                                }
                            } finally {
                                MemoryUtil.memFree(byteBuffer);
                            }
                        }
                    }

                    d += intBuffer.get(0) * g;
                    if (k + 1 < j.length) {
                        d +=
                                STBTruetype.stbtt_GetCodepointKernAdvance(
                                                sTBTTFontinfo, j[k], j[k + 1])
                                        * g;
                    }
                }

                if (bl) {
                    this.dirty = true;
                    this.checked = false;
                }

                return d;
            }
        } else {
            throw new LuaError("The text size should be 2 to 1024");
        }
    }

    @Override
    public String toString() {
        int i = this.w;
        String string1 = String.valueOf(this.h);
        String string = String.valueOf(i);
        return "Image(" + string + " by " + string1 + ")";
    }

    private record Face(STBTTFontinfo info, ByteBuffer data) {}

    interface Shape {
        double at(double d, double e);
    }
}
