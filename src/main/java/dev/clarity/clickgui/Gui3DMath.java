package dev.clarity.clickgui;

public final class Gui3DMath {
    private Gui3DMath() {}

    public static void place(
            Gui3DMath.Frame frame,
            float[] f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m) {
        float[] n = norm((float[]) f.clone());
        float[] o = new float[] {0.0F, 1.0F, 0.0F};
        float[] p = cross(n, o);
        if (len(p) < 1.0E-4F) {
            p = new float[] {1.0F, 0.0F, 0.0F};
        }

        norm(p);
        float[] q = norm(cross(p, n));
        double d = Math.toRadians(k);
        float r = (float) Math.cos(d);
        float s = (float) Math.sin(d);
        float[] t = add(scale(p, r), scale(n, s));
        float[] u = sub(scale(n, r), scale(p, s));
        double e = Math.toRadians(j);
        float v = (float) Math.cos(e);
        float w = (float) Math.sin(e);
        float[] x = add(scale(q, v), scale(u, w));
        float y = g + m;

        for (int z = 0; z < 3; z++) {
            frame.c[z] = n[z] * y + q[z] * l;
            frame.r[z] = t[z] * h * i;
            frame.u[z] = x[z] * h;
        }
    }

    public static float[] pick(float[] f, float g, float h, Gui3DMath.Frame frame) {
        float[] i = unproject(f, g, h, 1.0F);
        if (i == null) {
            return null;
        }

        float[] j = new float[] {0.0F, 0.0F, 0.0F};
        float[] k = cross(frame.r, frame.u);
        float l = dot(i, k);
        if (Math.abs(l) < 1.0E-9F) {
            return null;
        }

        float m = dot(sub(frame.c, j), k) / l;
        if (m <= 0.0F) {
            return null;
        }

        float[] n = add(j, scale(i, m));
        float[] o = sub(n, frame.c);
        float p = dot(frame.r, frame.r);
        float q = dot(frame.r, frame.u);
        float r = dot(frame.u, frame.u);
        float s = dot(o, frame.r);
        float t = dot(o, frame.u);
        float u = p * r - q * q;
        return Math.abs(u) < 1.0E-12F
                ? null
                : new float[] {(s * r - t * q) / u, (t * p - s * q) / u};
    }

    public static float[] project(float[] f, float[] g) {
        float h = f[0] * g[0] + f[4] * g[1] + f[8] * g[2] + f[12];
        float i = f[1] * g[0] + f[5] * g[1] + f[9] * g[2] + f[13];
        float j = f[3] * g[0] + f[7] * g[1] + f[11] * g[2] + f[15];
        return j <= 1.0E-6F ? null : new float[] {h / j, i / j};
    }

    private static float[] unproject(float[] f, float g, float h, float i) {
        float j = f[0] * g + f[4] * h + f[8] * i + f[12];
        float k = f[1] * g + f[5] * h + f[9] * i + f[13];
        float l = f[2] * g + f[6] * h + f[10] * i + f[14];
        float m = f[3] * g + f[7] * h + f[11] * i + f[15];
        return Math.abs(m) < 1.0E-12F ? null : new float[] {j / m, k / m, l / m};
    }

    public static float[] invert(float[] f) {
        double[] d = new double[16];

        for (int i = 0; i < 16; i++) {
            d[i] = f[i];
        }

        double[] h = new double[16];
        h[0] =
                d[5] * d[10] * d[15]
                        - d[5] * d[11] * d[14]
                        - d[9] * d[6] * d[15]
                        + d[9] * d[7] * d[14]
                        + d[13] * d[6] * d[11]
                        - d[13] * d[7] * d[10];
        h[4] =
                -d[4] * d[10] * d[15]
                        + d[4] * d[11] * d[14]
                        + d[8] * d[6] * d[15]
                        - d[8] * d[7] * d[14]
                        - d[12] * d[6] * d[11]
                        + d[12] * d[7] * d[10];
        h[8] =
                d[4] * d[9] * d[15]
                        - d[4] * d[11] * d[13]
                        - d[8] * d[5] * d[15]
                        + d[8] * d[7] * d[13]
                        + d[12] * d[5] * d[11]
                        - d[12] * d[7] * d[9];
        h[12] =
                -d[4] * d[9] * d[14]
                        + d[4] * d[10] * d[13]
                        + d[8] * d[5] * d[14]
                        - d[8] * d[6] * d[13]
                        - d[12] * d[5] * d[10]
                        + d[12] * d[6] * d[9];
        h[1] =
                -d[1] * d[10] * d[15]
                        + d[1] * d[11] * d[14]
                        + d[9] * d[2] * d[15]
                        - d[9] * d[3] * d[14]
                        - d[13] * d[2] * d[11]
                        + d[13] * d[3] * d[10];
        h[5] =
                d[0] * d[10] * d[15]
                        - d[0] * d[11] * d[14]
                        - d[8] * d[2] * d[15]
                        + d[8] * d[3] * d[14]
                        + d[12] * d[2] * d[11]
                        - d[12] * d[3] * d[10];
        h[9] =
                -d[0] * d[9] * d[15]
                        + d[0] * d[11] * d[13]
                        + d[8] * d[1] * d[15]
                        - d[8] * d[3] * d[13]
                        - d[12] * d[1] * d[11]
                        + d[12] * d[3] * d[9];
        h[13] =
                d[0] * d[9] * d[14]
                        - d[0] * d[10] * d[13]
                        - d[8] * d[1] * d[14]
                        + d[8] * d[2] * d[13]
                        + d[12] * d[1] * d[10]
                        - d[12] * d[2] * d[9];
        h[2] =
                d[1] * d[6] * d[15]
                        - d[1] * d[7] * d[14]
                        - d[5] * d[2] * d[15]
                        + d[5] * d[3] * d[14]
                        + d[13] * d[2] * d[7]
                        - d[13] * d[3] * d[6];
        h[6] =
                -d[0] * d[6] * d[15]
                        + d[0] * d[7] * d[14]
                        + d[4] * d[2] * d[15]
                        - d[4] * d[3] * d[14]
                        - d[12] * d[2] * d[7]
                        + d[12] * d[3] * d[6];
        h[10] =
                d[0] * d[5] * d[15]
                        - d[0] * d[7] * d[13]
                        - d[4] * d[1] * d[15]
                        + d[4] * d[3] * d[13]
                        + d[12] * d[1] * d[7]
                        - d[12] * d[3] * d[5];
        h[14] =
                -d[0] * d[5] * d[14]
                        + d[0] * d[6] * d[13]
                        + d[4] * d[1] * d[14]
                        - d[4] * d[2] * d[13]
                        - d[12] * d[1] * d[6]
                        + d[12] * d[2] * d[5];
        h[3] =
                -d[1] * d[6] * d[11]
                        + d[1] * d[7] * d[10]
                        + d[5] * d[2] * d[11]
                        - d[5] * d[3] * d[10]
                        - d[9] * d[2] * d[7]
                        + d[9] * d[3] * d[6];
        h[7] =
                d[0] * d[6] * d[11]
                        - d[0] * d[7] * d[10]
                        - d[4] * d[2] * d[11]
                        + d[4] * d[3] * d[10]
                        + d[8] * d[2] * d[7]
                        - d[8] * d[3] * d[6];
        h[11] =
                -d[0] * d[5] * d[11]
                        + d[0] * d[7] * d[9]
                        + d[4] * d[1] * d[11]
                        - d[4] * d[3] * d[9]
                        - d[8] * d[1] * d[7]
                        + d[8] * d[3] * d[5];
        h[15] =
                d[0] * d[5] * d[10]
                        - d[0] * d[6] * d[9]
                        - d[4] * d[1] * d[10]
                        + d[4] * d[2] * d[9]
                        + d[8] * d[1] * d[6]
                        - d[8] * d[2] * d[5];
        double e = d[0] * h[0] + d[1] * h[4] + d[2] * h[8] + d[3] * h[12];
        if (Math.abs(e) < 1.0E-30) {
            return null;
        }

        float[] g = new float[16];

        for (int j = 0; j < 16; j++) {
            g[j] = (float) (h[j] / e);
        }

        return g;
    }

    static float[] cross(float[] f, float[] g) {
        return new float[] {
            f[1] * g[2] - f[2] * g[1], f[2] * g[0] - f[0] * g[2], f[0] * g[1] - f[1] * g[0]
        };
    }

    static float dot(float[] f, float[] g) {
        return f[0] * g[0] + f[1] * g[1] + f[2] * g[2];
    }

    static float len(float[] f) {
        return (float) Math.sqrt(dot(f, f));
    }

    static float[] norm(float[] f) {
        float g = len(f);
        if (g > 1.0E-9F) {
            f[0] /= g;
            f[1] /= g;
            f[2] /= g;
        }

        return f;
    }

    static float[] add(float[] f, float[] g) {
        return new float[] {f[0] + g[0], f[1] + g[1], f[2] + g[2]};
    }

    static float[] sub(float[] f, float[] g) {
        return new float[] {f[0] - g[0], f[1] - g[1], f[2] - g[2]};
    }

    static float[] scale(float[] f, float g) {
        return new float[] {f[0] * g, f[1] * g, f[2] * g};
    }

    public static final class Frame {
        public final float[] c = new float[3];
        public final float[] r = new float[3];
        public final float[] u = new float[3];
    }
}
