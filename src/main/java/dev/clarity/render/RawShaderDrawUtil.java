package dev.clarity.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.renderpearl.api.GpuFormat.ComponentType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public final class RawShaderDrawUtil {
    private static int vertexArray = -1;
    private static int vertexBuffer = -1;
    private static int indexBuffer = -1;
    private static int indexedQuadCapacity = 0;

    private RawShaderDrawUtil() {}

    public static void draw(MeshData meshData, VertexFormat vertexFormat) {
        RenderSystem.assertOnRenderThread();
        ensureBuffers();
        ByteBuffer byteBuffer = meshData.vertexBuffer();
        DrawState drawState = meshData.drawState();
        PrimitiveTopology primitiveTopology = drawState.primitiveTopology();
        int i = drawState.vertexCount();
        GL30.glBindVertexArray(vertexArray);
        GL15.glBindBuffer(34962, vertexBuffer);
        GL15.glBufferData(34962, byteBuffer, 35040);
        configureAttributes(vertexFormat);
        drawArrays(primitiveTopology, i);
        List<VertexFormatElement> list = vertexFormat.getElements();

        for (int j = 0; j < list.size(); j++) {
            GL20.glDisableVertexAttribArray(j);
        }

        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(34962, 0);
        meshData.close();
    }

    private static void ensureBuffers() {
        if (vertexArray == -1) {
            vertexArray = GL30.glGenVertexArrays();
            vertexBuffer = GL15.glGenBuffers();
            indexBuffer = GL15.glGenBuffers();
        }
    }

    private static void configureAttributes(VertexFormat vertexFormat) {
        List<VertexFormatElement> list = vertexFormat.getElements();
        int i = vertexFormat.getVertexSize();

        for (VertexFormatElement vertexFormatElement :
                (Iterable<VertexFormatElement>) list) {
            int j = resolveAttributeLocation(vertexFormatElement.name());
            if (j >= 0) {
                GL20.glEnableVertexAttribArray(j);
                GL20.glVertexAttribPointer(
                        j,
                        vertexFormatElement.format().componentCount(),
                        toGlType(vertexFormatElement.format().componentType()),
                        shouldNormalize(vertexFormatElement.name()),
                        i,
                        vertexFormatElement.offset());
            }
        }
    }

    private static int resolveAttributeLocation(String string) {
        return switch (string) {
            case "Position" -> 0;
            case "UV0" -> 1;
            case "Color" -> 2;
            case "Normal" -> 3;
            default -> GL20.glGetAttribLocation(GL11.glGetInteger(35725), string);
        };
    }

    private static void drawArrays(PrimitiveTopology primitiveTopology, int i) {
        if (primitiveTopology == PrimitiveTopology.QUADS) {
            int j = i / 4;
            ensureQuadIndices(j);
            GL15.glBindBuffer(34963, indexBuffer);
            GL11.glDrawElements(4, j * 6, 5125, 0L);
            GL15.glBindBuffer(34963, 0);
        } else {
            byte b =
                    switch (primitiveTopology) {
                        case TRIANGLES -> 4;
                        case TRIANGLE_STRIP -> 5;
                        case TRIANGLE_FAN -> 6;
                        case LINES -> 1;
                        default -> 4;
                    };
            GL11.glDrawArrays(b, 0, i);
        }
    }

    private static void ensureQuadIndices(int i) {
        if (i > indexedQuadCapacity) {
            int j = Math.max(i, indexedQuadCapacity * 2);
            IntBuffer intBuffer = MemoryUtil.memAllocInt(j * 6);

            for (int k = 0; k < j; k++) {
                int l = k * 4;
                intBuffer.put(l);
                intBuffer.put(l + 1);
                intBuffer.put(l + 2);
                intBuffer.put(l + 2);
                intBuffer.put(l + 3);
                intBuffer.put(l);
            }

            intBuffer.flip();
            GL15.glBindBuffer(34963, indexBuffer);
            GL15.glBufferData(34963, intBuffer, 35044);
            GL15.glBindBuffer(34963, 0);
            MemoryUtil.memFree(intBuffer);
            indexedQuadCapacity = j;
        }
    }

    private static int toGlType(ComponentType componentType) {
        return switch (componentType) {
            case UNORM_8, UINT_8, SNORM_8, SINT_8 -> 5121;
            case UNORM_16, UINT_16, SNORM_16, SINT_16 -> 5123;
            case UINT_32, SINT_32 -> 5125;
            default -> 5126;
        };
    }

    private static boolean shouldNormalize(String string) {
        return string.equals("Color") || string.equals("Normal");
    }
}
