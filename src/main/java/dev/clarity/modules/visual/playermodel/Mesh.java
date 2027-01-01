package dev.clarity.modules.visual.playermodel;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class Mesh {
    public static final Mesh EMPTY = new Mesh(new float[0], new int[0]);
    final int count;
    final float[] pos;
    final int[] col;

    Mesh(float[] f, int[] i) {
        this.count = i.length;
        this.pos = f;
        this.col = i;
    }

    public int vertexCount() {
        return this.count;
    }

    public void emit(VertexConsumer vertexConsumer, double[] d, float f) {
        if (this.count != 0) {
            float g = (float) d[0];
            float h = (float) d[1];
            float i = (float) d[2];
            float j = (float) d[3];
            float k = (float) d[4];
            float l = (float) d[5];
            float m = (float) d[6];
            float n = (float) d[7];
            float o = (float) d[8];
            float p = (float) d[9];
            float q = (float) d[10];
            float r = (float) d[11];
            float[] s = this.pos;
            int[] t = this.col;
            boolean bl = f < 0.999F;
            int u = 0;

            for (int b = 0; u < this.count; b += 3) {
                float v = s[b];
                float w = s[b + 1];
                float x = s[b + 2];
                int y = t[u];
                if (bl) {
                    y = (int) ((y >>> 24 & 0xFF) * f) << 24 | y & 16777215;
                }

                vertexConsumer
                        .addVertex(
                                g * v + h * w + i * x + j,
                                k * v + l * w + m * x + n,
                                o * v + p * w + q * x + r)
                        .setColor(y);
                u++;
            }
        }
    }
}
