package dev.clarity.render.gothic;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class GothicTextures {
    private static final float[] LIN = new float[256];
    private static final byte[] ENC = new byte[4096];

    public static boolean isColor(String string) {
        return string.contains("albedo")
                || string.contains("emissive")
                || string.startsWith("fx_");
    }

    public static List<byte[]> mips(byte[] b, int i, int j, boolean bl) {
        ArrayList<byte[]> arrayList = new ArrayList<>();
        byte[] c = b;

        while (i > 1 || j > 1) {
            int k = Math.max(1, i >> 1);
            int l = Math.max(1, j >> 1);
            int m = i > 1 ? 4 : 0;
            int n = j > 1 ? i * 4 : 0;
            byte[] d = new byte[k * l * 4];

            for (int o = 0; o < l; o++) {
                for (int p = 0; p < k; p++) {
                    int q = (o * 2 * i + p * 2) * 4;
                    int r = (o * k + p) * 4;

                    for (int s = 0; s < 4; s++) {
                        int t = c[q + s] & 255;
                        int u = c[q + m + s] & 255;
                        int v = c[q + n + s] & 255;
                        int w = c[q + m + n + s] & 255;
                        d[r + s] =
                                bl && s < 3
                                        ? ENC[
                                                Math.round(
                                                        (LIN[t] + LIN[u] + LIN[v] + LIN[w])
                                                                * 1023.75F)]
                                        : (byte) (t + u + v + w + 2 >> 2);
                    }
                }
            }

            arrayList.add(d);
            c = d;
            i = k;
            j = l;
        }

        return arrayList;
    }

    static {
        for (int i = 0; i < 256; i++) {
            double d = i / 255.0;
            LIN[i] = (float) (d <= 0.04045 ? d / 12.92 : Math.pow((d + 0.055) / 1.055, 2.4));
        }

        for (int j = 0; j < 4096; j++) {
            double e = j / 4095.0;
            ENC[j] =
                    (byte)
                            Math.round(
                                    255.0
                                            * (e <= 0.0031308
                                                    ? e * 12.92
                                                    : 1.055 * Math.pow(e, 0.4166666666666667)
                                                            - 0.055));
        }
    }
}
