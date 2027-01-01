package dev.clarity.audio.spatial;

public final class PuddleField {
    private PuddleField() {}

    private static float fract(float f) {
        return f - (float) Math.floor(f);
    }

    static float hash12(float f, float g) {
        float h = fract(f * 0.1031F);
        float i = fract(g * 0.1031F);
        float j = fract(f * 0.1031F);
        float k = h * (i + 33.33F) + i * (j + 33.33F) + j * (h + 33.33F);
        h += k;
        i += k;
        j += k;
        return fract((h + i) * j);
    }

    static float vnoise2(float f, float g) {
        float h = (float) Math.floor(f);
        float i = (float) Math.floor(g);
        float j = f - h;
        float k = g - i;
        j = j * j * (3.0F - 2.0F * j);
        k = k * k * (3.0F - 2.0F * k);
        float l = hash12(h, i);
        float m = hash12(h + 1.0F, i);
        float n = hash12(h, i + 1.0F);
        float o = hash12(h + 1.0F, i + 1.0F);
        float p = l + (m - l) * j;
        float q = n + (o - n) * j;
        return p + (q - p) * k;
    }

    public static float puddleAt(
            double d, double e, double f, double g, float h, float i, float j) {
        if (!(h <= 0.001F) && !(i <= 0.001F)) {
            float k = (float) (d - f + f % 2048.0);
            float l = (float) (e - g + g % 2048.0);
            float m = vnoise2(k * 0.37F + 3.1F, l * 0.37F + 3.1F) - 0.5F;
            float n = vnoise2(k * 0.37F + 8.7F, l * 0.37F + 8.7F) - 0.5F;
            float o = k + m * 1.6F;
            float p = l + n * 1.6F;
            float q =
                    vnoise2(o * 0.15F, p * 0.15F) * 0.6F
                            + vnoise2(o * 0.47F + 4.2F, p * 0.47F + 4.2F) * 0.3F
                            + vnoise2(o * 1.9F, p * 1.9F) * 0.1F;
            q += j * 0.22F;
            float r = 1.0F - h * 0.62F;
            float s = smooth(r - 0.02F, r + 0.02F, q);
            return s * smooth(0.0F, 0.25F, i);
        } else {
            return 0.0F;
        }
    }

    public static float depthAt(double d, double e, double f, double g, float h, float i) {
        float j = (float) (d - f + f % 2048.0);
        float k = (float) (e - g + g % 2048.0);
        float l = vnoise2(j * 0.37F + 3.1F, k * 0.37F + 3.1F) - 0.5F;
        float m = vnoise2(j * 0.37F + 8.7F, k * 0.37F + 8.7F) - 0.5F;
        float n = j + l * 1.6F;
        float o = k + m * 1.6F;
        float p =
                vnoise2(n * 0.15F, o * 0.15F) * 0.6F
                        + vnoise2(n * 0.47F + 4.2F, o * 0.47F + 4.2F) * 0.3F
                        + vnoise2(n * 1.9F, o * 1.9F) * 0.1F
                        + i * 0.22F;
        float q = 1.0F - h * 0.62F;
        return smooth(q, q + 0.12F, p);
    }

    private static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }
}
