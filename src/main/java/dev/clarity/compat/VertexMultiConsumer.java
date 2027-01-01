package dev.clarity.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class VertexMultiConsumer implements VertexConsumer {
    private final VertexConsumer first;
    private final VertexConsumer second;

    private VertexMultiConsumer(VertexConsumer vertexConsumer, VertexConsumer vertexConsumer1) {
        this.first = vertexConsumer;
        this.second = vertexConsumer1;
    }

    public static VertexConsumer create(
            VertexConsumer vertexConsumer, VertexConsumer vertexConsumer1) {
        return new VertexMultiConsumer(vertexConsumer, vertexConsumer1);
    }

    public VertexConsumer addVertex(float f, float g, float h) {
        this.first.addVertex(f, g, h);
        this.second.addVertex(f, g, h);
        return this;
    }

    public VertexConsumer setColor(int i, int j, int k, int l) {
        this.first.setColor(i, j, k, l);
        this.second.setColor(i, j, k, l);
        return this;
    }

    public VertexConsumer setColor(int i) {
        this.first.setColor(i);
        this.second.setColor(i);
        return this;
    }

    public VertexConsumer setUv(float f, float g) {
        this.first.setUv(f, g);
        this.second.setUv(f, g);
        return this;
    }

    public VertexConsumer setUv1(int i, int j) {
        this.first.setUv1(i, j);
        this.second.setUv1(i, j);
        return this;
    }

    public VertexConsumer setUv2(int i, int j) {
        this.first.setUv2(i, j);
        this.second.setUv2(i, j);
        return this;
    }

    public VertexConsumer setUv3(float f, float g) {
        this.first.setUv3(f, g);
        this.second.setUv3(f, g);
        return this;
    }

    public VertexConsumer setNormal(float f, float g, float h) {
        this.first.setNormal(f, g, h);
        this.second.setNormal(f, g, h);
        return this;
    }

    public VertexConsumer setLineWidth(float f) {
        this.first.setLineWidth(f);
        this.second.setLineWidth(f);
        return this;
    }

    public void addVertex(
            float f,
            float g,
            float h,
            int i,
            float j,
            float k,
            int l,
            int m,
            float n,
            float o,
            float p) {
        this.first.addVertex(f, g, h, i, j, k, l, m, n, o, p);
        this.second.addVertex(f, g, h, i, j, k, l, m, n, o, p);
    }
}
