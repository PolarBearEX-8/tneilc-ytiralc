package dev.clarity.audio;

public final class VocalOnsets {
    public static final int RING = 16384;
    private static final int MED = 9;
    private static final long[] times = new long[16384];
    private static final float[] values = new float[16384];
    private static final float[] energy = new float[16384];
    private static long seq = 0L;
    private static int k0 = -1;
    private static int k1;
    private static float[][] hist;
    private static int histAt = 0;
    private static int histN = 0;
    private static float[] prevLog;
    private static final float[] tmp = new float[9];

    private VocalOnsets() {}

    public static synchronized void feed(float[] f, float[] g, int i, float h, long l, float j) {
        if (k0 < 0 || hist == null || hist[0].length != k1 - k0) {
            k0 = Math.max(1, Math.round(250.0F * i / h));
            k1 = Math.min(i / 2, Math.round(3500.0F * i / h));
            hist = new float[9][k1 - k0];
            prevLog = new float[k1 - k0];
            histAt = 0;
            histN = 0;
        }

        int k = k1 - k0;
        float[] m = hist[histAt];

        for (int n = 0; n < k; n++) {
            float o = f[k0 + n];
            float p = g[k0 + n];
            m[n] = (float) Math.sqrt(o * o + p * p);
        }

        histAt = (histAt + 1) % 9;
        histN = Math.min(9, histN + 1);
        if (histN >= 9) {
            float t = 0.0F;
            float u = 0.0F;

            for (int v = 0; v < k; v++) {
                for (int q = 0; q < 9; q++) {
                    tmp[q] = hist[q][v];
                }

                float x = median9(tmp);
                u += x;
                float r = (float) Math.log1p(x * 40.0F);
                float s = r - prevLog[v];
                if (s > 0.0F) {
                    t += s;
                }

                prevLog[v] = r;
            }

            long w = l - (long) (4.0F * j * 1.0E9) - (long) (i * 0.5 / h * 1.0E9);
            int y = (int) (seq % 16384L);
            times[y] = w;
            values[y] = t / k;
            energy[y] = (float) Math.log1p(u / k * 40.0F);
            seq++;
        }
    }

    public static synchronized long sequence() {
        return seq;
    }

    public static synchronized long read(long l, long[] m, float[] f, float[] g, int[] i) {
        long n = Math.max(l, seq - 16384L);
        int j = (int) Math.min(m.length, seq - n);

        for (int k = 0; k < j; k++) {
            int o = (int) ((n + k) % 16384L);
            m[k] = times[o];
            f[k] = values[o];
            if (g != null) {
                g[k] = energy[o];
            }
        }

        i[0] = j;
        return n + j;
    }

    public static synchronized void reset() {
        seq = 0L;
        histN = 0;
        histAt = 0;
        k0 = -1;
    }

    private static float median9(float[] f) {
        for (int i = 1; i < 9; i++) {
            float g = f[i];

            int j;
            for (j = i - 1; j >= 0 && f[j] > g; j--) {
                f[j + 1] = f[j];
            }

            f[j + 1] = g;
        }

        return f[4];
    }

    public static void fft(float[] f, float[] g) {
        int i = f.length;
        int j = 1;
        int k = 0;

        while (j < i) {
            int l;
            for (l = i >> 1; (k & l) != 0; l >>= 1) {
                k ^= l;
            }

            k ^= l;
            if (j < k) {
                float h = f[j];
                f[j] = f[k];
                f[k] = h;
                h = g[j];
                g[j] = g[k];
                g[k] = h;
            }

            j++;
        }

        for (int c = 2; c <= i; c <<= 1) {
            double d = (-Math.PI * 2) / c;
            float v = (float) Math.cos(d);
            float m = (float) Math.sin(d);

            for (int b = 0; b < i; b += c) {
                float n = 1.0F;
                float o = 0.0F;

                for (int p = 0; p < c / 2; p++) {
                    int q = b + p;
                    int r = q + c / 2;
                    float s = f[r] * n - g[r] * o;
                    float t = f[r] * o + g[r] * n;
                    f[r] = f[q] - s;
                    g[r] = g[q] - t;
                    f[q] += s;
                    g[q] += t;
                    float u = n * v - o * m;
                    o = n * m + o * v;
                    n = u;
                }
            }
        }
    }
}
