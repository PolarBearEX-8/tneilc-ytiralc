package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;

public interface Canvas {
    int LEFT = 1;
    int CENTER = 2;
    int RIGHT = 4;
    int TOP = 8;
    int MIDDLE = 16;
    int BASELINE = 64;
    String REGULAR = "inter";
    String MEDIUM = "inter-med";
    String SEMIBOLD = "inter-sb";

    void save();

    void restore();

    void translate(float f, float g);

    void scale(float f);

    void alpha(float f);

    void scissor(float f, float g, float h, float i);

    void rect(float f, float g, float h, float i, float j, int k);

    void gradient(float f, float g, float h, float i, float j, int k, int l, boolean bl);

    void stroke(float f, float g, float h, float i, float j, float k, int l);

    void strokeGradient(float f, float g, float h, float i, float j, float k, int l, int m);

    void shadow(float f, float g, float h, float i, float j, float k, int l);

    void glass(float f, float g, float h, float i, float j, float k);

    default void liquid(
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
        this.glass(f, g, h, i, j, 1.0F);
        this.rect(f, g, h, i, j, Theme.a(n, 0.3F + 0.62F * o));
        if (m > 0.01F) {
            this.gradient(f, g, h, i, j, Theme.a(k, m), Theme.a(l, m), true);
        }

        this.strokeGradient(f + 0.5F, g + 0.5F, h - 1.0F, i - 1.0F, j, 1.0F, 1728053247, 452984831);
    }

    void circle(float f, float g, float h, int i);

    void ring(float f, float g, float h, float i, int j);

    void arc(float f, float g, float h, float i, float j, float k, int l);

    void line(float f, float g, float h, float i, float j, int k);

    void glow(float f, float g, float h, int i);

    void radial(
            float f, float g, float h, float i, float j, float k, float l, float m, int n, int o);

    void image(String string, float f, float g, float h, float i, float j);

    float text(String string, float f, float g, float h, int i, int j, String string1);

    float textWidth(String string, float f, String string1);

    default float number(
            String string,
            float f,
            float g,
            float h,
            int i,
            int j,
            String string2,
            boolean bl,
            String string1) {
        return this.text(string, f, g, h, i, j, string1);
    }

    default float numberWidth(String string, float f, String string2, boolean bl, String string1) {
        return this.textWidth(string, f, string1);
    }

    default void rotate(float f) {}

    default void scale2(float f, float g) {
        this.scale((f + g) / 2.0F);
    }

    default boolean logo(float f, float g, float h, int i, float j) {
        return false;
    }

    default boolean hasSnapshot() {
        return false;
    }

    default void snapPiece(float[] f, float g, float h, float i) {}

    default void snapHole(float f, float g, float h, float i, float j, float k) {}

    default void strokePoly(float[] f, float g, int i) {}

    default boolean itemIcon(
            String string, float f, float g, float h, float i, float j, float k, float l) {
        return false;
    }

    default void fillPoly(float[] f, int i) {}

    default void strokeLines(float[] f, boolean bl, float g, int i) {
        for (int b = 0; b + 3 < f.length; b += 2) {
            this.line(f[b], f[b + 1], f[b + 2], f[b + 3], g, i);
        }

        if (bl && f.length >= 6) {
            this.line(f[f.length - 2], f[f.length - 1], f[0], f[1], g, i);
        }
    }

    default void setFontFamily(String string) {}

    default boolean imageBytes(
            String string, byte[] b, float f, float g, float h, float i, float j, float k) {
        return false;
    }
}
