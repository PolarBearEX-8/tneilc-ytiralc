package dev.clarity.util;

import java.nio.ByteBuffer;

public final class Packed {
    private Packed() {}

    public static int[] ints(ByteBuffer byteBuffer, int i) {
        int[] j = new int[i];
        int k = byteBuffer.position();

        for (int l = 0; l < i; l++) {
            j[l] =
                    byteBuffer.get(k + l) & 255
                            | (byteBuffer.get(k + i + l) & 255) << 8
                            | (byteBuffer.get(k + 2 * i + l) & 255) << 16;
        }

        byteBuffer.position(k + 3 * i);
        return j;
    }

    public static float[] floats(ByteBuffer byteBuffer, int i) {
        float f = byteBuffer.getFloat();
        float g = byteBuffer.getFloat();
        int[] j = ints(byteBuffer, i);
        float[] h = new float[i];
        int k = 0;
        int l = 0;

        while (k < i) {
            l += j[k] >>> 1 ^ -(j[k] & 1);
            h[k] = f + l * g;
            k++;
        }

        return h;
    }

    public static int[] indices(ByteBuffer byteBuffer, int i) {
        int[] j = ints(byteBuffer, i);
        int k = 0;
        int l = 0;

        while (k < i) {
            j[k] = l - j[k];
            if (j[k] == l) {
                l++;
            }

            k++;
        }

        return j;
    }
}
