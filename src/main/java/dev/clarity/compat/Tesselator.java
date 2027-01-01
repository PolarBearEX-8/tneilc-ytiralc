package dev.clarity.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

public final class Tesselator {
    private static Tesselator instance;
    private final ByteBufferBuilder buffer = new ByteBufferBuilder(786432);

    private Tesselator() {}

    public static Tesselator getInstance() {
        if (instance == null) {
            instance = new Tesselator();
        }

        return instance;
    }

    public BufferBuilder begin(PrimitiveTopology primitiveTopology, VertexFormat vertexFormat) {
        return new BufferBuilder(this.buffer, primitiveTopology, vertexFormat);
    }
}
